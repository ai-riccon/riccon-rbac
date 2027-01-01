---
template_version: v4.0
version: v1.1
title: 会话有效期、退出登录与在线会话强制下线交付说明
任务包: TASK-AUTH-01-02
提交范围: backend/**、frontend/src/api/auth-session.ts、frontend/src/stores/auth-session.ts、frontend/src/router/modules/auth-session.ts、frontend/src/views/sessions/**、frontend/tests/unit/auth-session/**、docs/tasks/rbac/task-list.md、docs/tasks/rbac/rbac-task-auth-01-02-delivery.md
---

# 会话有效期、退出登录与在线会话强制下线交付说明

> 本文档由 Agent 生成，依据：TASK-AUTH-01-02 v1.1（docs/tasks/rbac/rbac-task-auth-01-02-session-online.md）、FEAT-AUTH-01 v1.0、MOD-AUTH v1.0、TD-RBAC-001 v1.7、ADR-0003 v1.3、API-RBAC-001 v1.1、DB-RBAC-001 v1.9、UIUX-RBAC-001 v1.4 及适用编码、安全、测试与接口规范。

## 1. 改动摘要

- 会话校验（IF-AUTH-09）：`SessionValidationService` 在 Redis 活跃索引命中或未命中时识别空闲/绝对过期，按乐观锁将 `auth_session` 更新为 `EXPIRED` 并写 `invalid_time`、清理 Redis 索引；命中有效会话时按不超过 60 秒节流写回最后活动时间并刷新活跃索引 TTL，同时从凭证与当前策略解析 `passwordChangeRequired`/`passwordExpired` 写入认证上下文；`AuthenticationFilter` 对非 `/v1/auth/session`、`/v1/auth/logout` 受保护请求按 110006（密码已过期）/110007（须先修改密码）失败拒绝，`AuthorizationInterceptor` 支持已认证即可访问的 `AUTHENTICATED` 声明。
- 退出登录（API-RBAC-001-03）：新增 `LogoutService`，在单一 MySQL 本地事务内查询并乐观锁更新当前会话为 `LOGOUT`、写退出登录登录日志（eventType=LOGOUT、resultStatus=SUCCESS、operator 为空）；事务提交后由 `SessionCleanupService` 清理 Redis 活跃索引。
- 按用户强制下线（API-RBAC-001-05）：新增 `ForceOfflineService`，校验目标用户存在且存在 ACTIVE 会话后，在同一 MySQL 本地事务内锁定并失效其全部会话为 `FORCED_OFFLINE`，同时写一条强制下线登录日志（目标账号、操作人/操作时间/来源地址）与一条操作审计（moduleType=AUTH、operationType=FORCE_LOGOUT、targetType=USER、targetId 为目标用户标识），任一写入异常整体回滚；复用 `IdempotencyService` 要求 `Idempotency-Key`（缺失或长度非法 400/100001），请求指纹白名单仅 `userId` 并纳入认证用户标识，响应快照白名单 `userId`/`invalidatedSessionCount`，同键同参重放返回首次响应并带 `Idempotent-Replay: true`，同键异参或跨用户复用返回 409/100006；目标不存在或不在线返回 404/100004，目标标识非法返回 400/100001。
- Redis 清理失败补偿（ADR-0003 §3）：`SessionCleanupService` 在 MySQL 事务提交后按共享重试轮次清理，最多 3 轮、所有待清理会话共享全局 100ms/200ms 指数退避与不超过 10 秒的总截止时间（预留给单次 Redis 调用超时的 2 秒预算，超时即停止后续调用），每轮对所有待清理令牌摘要批量删除；到期仍失败时输出含 `P1-ALERT` 的 ERROR 日志（不输出令牌或摘要）、将 `auth_session.is_redis_cleanup_pending` 单条/批量置 1，不阻断已提交的退出登录与强制下线成功响应；会话校验每次按令牌摘要复核 `auth_session` 状态，使失效令牌立即被 100002 拒绝。
- 在线会话列表（API-RBAC-001-04）：新增 `OnlineSessionService`，以 Redis 活跃会话索引为数据来源，过滤过期与停用/删除用户，支持 `loginAccount` 对原始账号应用层包含匹配与 `sourceIp` 精确匹配（空串/纯空白视同未传、最大 64 超过返回 400/100001、AND 组合、筛选后分页前统计 total），按登录时间倒序、userId 升序稳定排序，默认 pageNum=1/pageSize=20、pageSize 最大 200、偏移量超过 10000 返回 400/100001；响应账号脱敏，权限 `sys:session:list` 校验，Redis 不可用失败关闭返回 100007；请求参数非法返回 100001。
- 会话上下文（API-RBAC-001-09）：新增 `SessionContextService` 与 `GET /v1/auth/session`，返回脱敏 `userId`/`loginAccount`/`realName`/`deptId` 与 `passwordChangeRequired`/`passwordExpired`，允许密码过期/强制改密状态下获取标记。
- 数据访问：`ActiveSessionRedisStore` 通过 SCAN 分批扫描活跃会话索引；`AuthSessionMapper`/`AuthSessionRepositoryImpl` 新增用户 ACTIVE 会话锁定查询、状态迁移、待补偿单条/批量标记；`AuthSession` 补全会话状态常量。
- 前端 P07：新增 `frontend/src/api/auth-session.ts`（zod 边界 Schema 与在线会话查询/强制下线调用，透传 camelCase 与 Idempotency-Key）、`frontend/src/stores/auth-session.ts`（筛选/分页/加载/错误状态、强制下线幂等键生成与网络失败同键重试、递增请求序号丢弃乱序旧响应）、`frontend/src/router/modules/auth-session.ts`（`/sessions` 路由与 `sys:session:list` 元数据）、`frontend/src/views/sessions/**`（页头、筛选与 chips、排序说明、脱敏列表、分页与偏移量拦截、只读模式、空态/5 行表格骨架加载态/100003/100007/100001 偏移超限错误态、筛选超长字段错误摘要与 `aria-describedby`/`aria-errormessage` 关联、失焦校验、强制下线二次确认框默认焦点取消与 Esc/焦点陷阱、成功/100004/100005/100006/网络失败反馈与同键重试）；筛选 chip 移除按钮在加载中禁用。
- 自动化测试：后端新增 43 个 JUnit 用例（全量 24 个 testsuite、137 个 testcase、0 failure/error/skipped），覆盖 AC-AUTH-01-12 至 AC-AUTH-01-18、TC-AUTH-01-022 至 027 的幂等/回滚、110006/110007 密码标记拒绝与 `/v1/auth/session`/`/v1/auth/logout` 豁免、强制下线非法目标/不存在目标、多会话共享重试窗口与批量待补偿（`AuthSessionApiIT`、`AuthSessionFaultIT`、`AuthSessionPasswordFlagIT`、`AuthSessionForceOfflineValidationIT`、`SessionValidationServiceTest`、`SessionCleanupServiceTest`、`LogoutServiceTest`、`ForceOfflineServiceTest`、`OnlineSessionServiceTest`、`SessionContextServiceTest` 等）；前端新增 5 个 Vitest 文件 24 个用例（全量 11 文件 68 用例），覆盖 P07 页面、确认框、API、store（含乱序响应）、格式化（含 100001 与非法参数分支）与 100002 跳转 P01；JUnit XML 归档 `.sdlc/evidence/TASK-AUTH-01-02-junit.xml`。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 输入边界、证据分级、改动清单、禁止事项 | 符合 | 计划 `.sdlc/plans/TASK-AUTH-01-02.json` 经用户确认后实施，文件清单与实际改动一致且均在 write_scope/doc_scope 内；未手改门禁/模板/契约/TASK §3；未绕过 guard；首轮 Critic 4 major/5 minor 已逐项整改并复检；证据见 §5 |
| Java 后端编码规范 2、4–12 章 | DDD 分层与端口、幂等、并发/乐观锁、事务边界（事务内不访问 Redis）、缓存与失效、异常、测试、注释 | 符合 | 新增应用服务均位于 `auth/application` 并经 domain 端口访问持久化/Redis，ArchUnit 4 项规则通过；会话校验/退出/强制下线优化锁与单事务，Redis 清理仅在提交后执行且共享 3 轮重试与 10 秒总窗口；`./backend/mvnw -q test` 退出码 0（24 suites、137 用例 0 failure/error） |
| 前端编码规范 2–13 章 | 目录/命名、组件规模（单文件 ≤300 行）、状态、样式令牌、类型、API 模块、错误处理、竞态、可访问性、组件测试 | 部分偏离（共享集成边界与 11.6 可访问性人工/axe 验证见 §3；未做真实浏览器走查见 §4） | `OnlineSessionsPage.vue` 270 行、`OnlineSessionsFilterPanel.vue` 295 行、`OnlineSessionsTable.vue` 197 行、`SessionsConfirmDialog.vue` 202 行；`pnpm --dir frontend test` 退出码 0（11 文件 68 用例）；`pnpm --dir frontend build` 退出码 0；错误文案与 UIUX-RBAC-001 §2.3/§4.2/§5.4 对应；已实现请求序号防乱序、chip 加载禁用、aria-describedby 字段错误关联与 5 行骨架 |
| 安全开发规范 2.1/2.2/2.5、3.2/3.4/3.5、4.1、5.1、7.1、9.1/9.2 | 认证会话失效、服务端授权默认拒绝、按 ID 操作、敏感信息脱敏、凭据不入库、日志与测试安全 | 部分偏离（未执行渗透测试见 §3/§4） | 会话令牌仅存 SHA-256 摘要，Redis 键值仅摘要索引；退出/强制下线写日志不含令牌/摘要；在线会话账号脱敏返回；`@RequiresPermission` 默认拒绝，无权限返回 403/100003 且 data=null；Redis 不可用 100007 失败关闭；代码与测试无明文凭据（测试 HMac/数据库凭据为运行时随机值） |
| 测试规范 3.1–3.7、4–7、11 章 | 分层、数据隔离、环境、断言具体值、真实 JUnit 证据 | 符合（性能/端到端未执行见 §4） | 后端真实 Testcontainers MySQL 8.4/Redis 7.4 接口与故障注入测试、纯内存单元测试与 ArchUnit；每个用例独立清理数据、无固定 sleep 等待；前端 Vitest 组件/模块测试使用真实组件与模拟网络；JUnit XML 含 137 个真实 testcase，110006/110007、多会话批量待补偿与非法目标分支均有用例 |
| MySQL 数据库设计规范 2–9 章（经任务上下文引用） | 仅使用既有 auth_session/auth_credential/auth_security_policy 表与索引，无新增 DDL；乐观锁 version 条件更新 | 符合 | 本任务未修改迁移脚本；`updateStatus`/`markExpired`/`markRedisCleanupPending`/`markRedisCleanupPendingBatch`/`selectActiveByUserIdForUpdate` 均按主键+version+状态条件；`./backend/mvnw -q test` 中 `V1BaselineMigrationIT` 通过 |
| API 设计规范 2–6 章 | 统一信封、camelCase、六位错误码、幂等键/重放、分页与参数校验 | 符合 | 新增接口返回统一 `code/message/data/traceId`；错误码 100001/100002/100003/100004/100006/100007/100500/110006/110007；强制下线 `Idempotent-Replay: true` 仅重放返回；分页 `pageNum/pageSize/total/list` 与偏移量上限按契约；`Api001AuthContractTest` 通过 |
| 上游门禁与上下文 | TASK §2/§3、G3/G4、无开放问题 | 符合 | `docpack verify --task TASK-AUTH-01-02` 退出码 0（ok=true，TASK-CONTEXT-INCOMPLETE/TASK-SLICE-SET-MATCH 为零，生成区 125.1KB 软告警已登记）；G3/G4 stage-check 退出码 0；无未关闭开放问题；未修改上游 |
| 编写/构建/测试命令 | TASK §6 与计划 `verification` | 实测通过 | 见 §5 命令记录，第 1–8 项实际退出码均为 0；第 9 项交付后由门禁校验 |

## 3. 偏差与处理

1. **前端共享集成边界与下游交接（write_scope 限制）**：原因：TASK-AUTH-01-02 `write_scope` 仅包含 `frontend/src/views/sessions/**`、`frontend/src/api/auth-session.ts`、`frontend/src/stores/auth-session.ts`、`frontend/src/router/modules/auth-session.ts` 与 `frontend/tests/unit/auth-session/**`，未包含 `frontend/src/router/index.ts`、`frontend/src/layout/**`、`frontend/src/stores/auth.ts`、`frontend/src/api/http.ts`、`frontend/src/views/login/**`，与任务 §4 第 6 步“退出登录入口与 P07 页面在会话失效后跳转 P01”的全局集成存在写域边界；处理：在写域内交付独立 P07 路由模块、页面/筛选/表格/确认框、在线会话 API 与 store，复用现有全局 `installUnauthorizedHandler` 处理 100002 清理认证状态并跳转 `/login` 保留 redirect 来源地址，页面 403 状态提供“退出登录”事件出口；未修改任何写域外文件；影响与明确交接：P07 路由尚未在 `router/index.ts` 全局挂载、`canForceLogout` 默认 false 需由集成方传入，后续 TASK-ROLE-02-02 在 `frontend/src/router/index.ts` 导入 `authSessionRoutes`、为 `/sessions` 增加 `sys:session:list` 路由准入与页面挂载测试，并依据当前用户权限集合（`sys:session:force-logout`）通过 props 传入 `canForceLogout`（不得修改本任务视图或经 CR 扩展写域；如必须修改 `views/sessions/**` 应先走 CR）；关闭条件为 P07 路由可达、列表权限拦截与强制下线按钮按权限显示/隐藏的路由与页面测试通过；验证：`frontend/tests/unit/auth-session/authSessionRouter.spec.ts` 断言 `/sessions` 路由元数据与 100002 跳转 P01 行为，`pnpm --dir frontend test`/`build` 退出码 0。
2. **JUnit 证据聚合方式偏离（pom.xml 写域限制）**：原因：`backend/pom.xml` 不在 TASK-AUTH-01-02 `write_scope`，其既有 `maven-antrun-plugin` 聚合目标硬编码为 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`；处理：未修改 `backend/pom.xml`，在完成 `./backend/mvnw -q verify` 后以 Maven Antrun 等价聚合（剔除各 Surefire XML 头并包入 testsuites 根元素）从真实 Surefire 报告（24 个 suite、137 个 testcase）生成 `.sdlc/evidence/TASK-AUTH-01-02-junit.xml`，临时聚合配置位于 `backend/target/` 并在生成后清理；每次运行 Maven 后以 `git restore` 恢复既有 `TASK-AUTH-01-01-junit.xml` 基线内容，未改动其历史证据；影响：仅构建聚合配置位置不同，证据内容全部来自真实 Surefire 执行结果（0 failure/error/skipped）；验证：`node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/rbac-task-auth-01-02-delivery.md --junit .sdlc/evidence/TASK-AUTH-01-02-junit.xml` 退出码 0。
3. **登录日志账号与操作人存储口径说明**：按 DB-RBAC-001 与 TASK-AUTH-01-01 既有 `LoginService` 口径，`audit_login_log.login_account`/`operator_account` 与 `audit_operation_log.operator_account`/`target_name` 落库保存真实非凭据值，脱敏在查询/展示层执行；本任务集成测试按落库真实值（`zhangsan`/`admin`）断言；TC-AUTH-01-015/017 描述的 `z***n`/`a***n` 为查询展示层脱敏结果，不在本任务写域（审计查询接口由 TASK-AUDIT-01-01 交付），未修改上游 TC 文档。
4. **前端可访问性自动/人工验证偏离（前端编码规范 11.6）**：原因：任务 `allowed_commands` 仅包含 Maven/Vitest 构建测试命令，项目未引入 axe-core 等自动可访问性依赖且本任务不得修改依赖清单/锁文件，本次未执行真实浏览器键盘与读屏人工走查；处理：已实现并组件级验证 label 关联、`aria-invalid`/`aria-describedby`/`aria-errormessage` 字段错误关联、错误摘要、失焦校验、确认框默认焦点取消/Tab 焦点陷阱/Esc/焦点返回、5 行表格骨架与 100002 跳转，偏差仅限 11.6 要求的真实浏览器/axe/读屏验证；影响：可访问性最终人工结论未验证；复审条件：G6 测试执行或上线前在允许浏览器/自动化环境完成键盘全流程与 axe/读屏走查并记录结果，在此之前保持“未验证”标注，不宣称 11.6 已全部通过；验证：`OnlineSessionsPage.spec.ts` 相关结构/键盘/聚焦用例通过、`pnpm --dir frontend build` 退出码 0。

## 4. 遗留清单

- **跨页面共享集成（见 §3 偏差 1）**：P07 路由全局挂载、侧边栏导航项、顶栏用户菜单（修改密码/退出登录确认框调用退出接口）由 TASK-ROLE-02-02 统一接入；交接清单：在 `frontend/src/router/index.ts` 导入并挂载 `authSessionRoutes`，路由准入校验 `sys:session:list`，为 P07 传入基于 `sys:session:force-logout` 的 `canForceLogout` props，并补充路由可达与按钮按权限显示/隐藏测试；若需调整 `views/sessions/**` 应先走 CR。
- **后续任务范围**：安全策略配置（TASK-AUTH-02-01）、修改本人密码/强制改密页面与接口（TASK-AUTH-02-02）、其他业务模块页面与接口不在本任务 `covers_ac` 范围内。
- **未执行验证**：性能压测（50 并发登录/管理列表场景）、Playwright 端到端用例与真实浏览器/axe/读屏可访问性人工走查未执行（`allowed_commands` 仅包含 Maven/Vitest 构建测试命令），标注为未验证，留待 G6 测试执行与性能用例阶段。
- **渗透测试未执行（安全开发规范 6.3 遗留，需跟踪关闭）**：责任阶段与角色为 G6 测试执行阶段由安全测试负责人/项目负责人组织独立渗透测试（覆盖对外认证/会话接口 captcha/login/logout/session/online-sessions/force-offline）；关闭条件：取得渗透测试报告、发现缺陷全部登记 BUG 并修复回归关闭、安全评审确认并归档问题处理记录；在此之前该项保持“未执行/未验证”，不得作为上线放行依据；现有自动化测试已覆盖越权默认拒绝、幂等冲突、事务回滚、Redis 故障失败关闭与敏感日志不泄漏，但不能替代渗透测试。
- **登录日志展示层脱敏**：本任务按上游 DB 口径保存真实账号，审计查询/详情与导出接口的默认脱敏由 TASK-AUDIT-01-01/02 承接（见 §3 偏差 3）。
- **真实浏览器/axe 可访问性验证**：见 §3 偏差 4，由 G6/上线前在允许浏览器/自动化环境完成并留存记录。

## 5. 验证记录

> 以下第 1–8 项命令均在仓库根目录实际执行，退出码为真实退出码；第 9 项为交付后独立审查通过后由门禁校验，不在本表预填通过结果。后端 JUnit XML 来自真实 Surefire 报告聚合，137 个 testcase 全部通过，无 failure/error/skipped 标签。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack verify --task TASK-AUTH-01-02` | 0 | ok=true tasks=1；TASK-CONTEXT-INCOMPLETE/TASK-SLICE-SET-MATCH 为零；生成区 125.1KB 软告警已登记 |
| 2 | `./backend/mvnw -q test` | 0 | 24 个测试类 137 个测试全部通过（新增 43 个用例覆盖 AC-AUTH-01-12 至 AC-AUTH-01-18、TC-AUTH-01-022 至 027、110006/110007 与豁免、非法目标、多会话共享重试窗口与批量待补偿）；初始红测阶段新增用例因缺功能失败（Vitest 5 suites unresolved；后端 3 个过期校验断言失败） |
| 3 | `./backend/mvnw -q verify` | 0 | 完整构建、测试与打包通过；Surefire 24 suites/137 testcases，0 failure/error/skipped；JUnit XML 聚合至 `.sdlc/evidence/TASK-AUTH-01-02-junit.xml`（实测） |
| 4 | `pnpm --dir frontend test` | 0 | 11 个测试文件、68 个用例全部通过（新增 5 文件 24 用例覆盖 P07 页面/确认框/API/store 乱序响应/格式化分支/100002 路由跳转） |
| 5 | `pnpm --dir frontend build` | 0 | `vue-tsc --noEmit` 严格类型检查与 Vite 生产构建通过 |
| 6 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/rbac-task-auth-01-02-delivery.md --junit .sdlc/evidence/TASK-AUTH-01-02-junit.xml` | 0 | DELIVERY 与 JUnit 证据结构校验零 error（实测） |
| 7 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/task-list.md` | 0 | 任务清单结构校验零 error（实测） |
| 8 | `node docs/00-governance/scripts/sdlc-gate.cjs trace --path docs/testing/rbac/auth-feat-01-test-cases.md --junit .sdlc/evidence/TASK-AUTH-01-02-junit.xml` | 0 | FEAT-AUTH-01 范围追溯检查 TC↔AC↔JUnit 清零（实测）；全库 `trace` 因其他未交付任务 270 条 TC 标识尚未实现返回 exit 1（非本任务范围） |
| 9 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-AUTH-01-02` | 待独立审查后校验 | 由独立 Critic 审查通过并 review submit 后执行并校验计划/证据哈希/独立 Critic 记录与改动范围，结果以门禁实际输出为准 |

- **JUnit 证据**：`.sdlc/evidence/TASK-AUTH-01-02-junit.xml`（真实执行生成，证据等级：实测；24 个 testsuite、137 个 testcase，0 failure/error/skipped）。
- **代码与计划证据哈希**：`evidence_hash=sha256:f520ce47103cbc898bf1d628e2c02070fdc79562e18a88b8c354b3b70bfde2e9`（review pack 输出当前交付证据哈希，绑定计划哈希、变更代码/测试文件内容哈希与上述 JUnit XML 内容哈希；最终以当前 DELIVERY 的独立 Critic 审查记录 `.sdlc/reviews/` 为准）。
- **独立 Critic 记录**：首轮审查记录（4 major/5 minor，verdict=revise）与复检记录由 `review pack`/`review submit` 生成并保存于 `.sdlc/reviews/`（只读新子会话，`critic_session` 与作者会话隔离），最终状态以对应当前 `target_hash` 的通过记录为准，未以自检冒充独立审查。
- **证据等级说明**：第 1–8 项为实测；第 9 项交付后由门禁实测；未执行项（性能压测、Playwright 端到端、渗透测试、真实浏览器/axe 可访问性人工走查）已在 §4 标注未验证。

## 6. Agent 参与情况

- 本任务实现、测试、计划与交付文档均由 Agent 按 TASK-AUTH-01-02、适用规范与 `sdlc-implement`/`sdlc-test-driven-development` 技能生成；编码前完成 `docpack verify` 并创建 `.sdlc/plans/TASK-AUTH-01-02.json`，经用户确认选择“确认计划并开始实现”后写入 `.sdlc/active-task.json` 并执行 TDD 红→绿→重构。
- 人工输入：用户确认计划与前端共享写域边界处理方式、JUnit 聚合偏差登记方式；业务口径与契约来自已评审上游文档（TASK/FEAT/MOD/TD/API/DB/UIUX/ADR），Agent 未自行新增需求、变更上游或越界改写文件。
- 复核方式：门禁机器检查（docpack/lint/trace/G5 stage-check）与独立只读 Critic 子会话（新上下文、仅读取 review pack 材料）审查；首轮 Critic 4 major/5 minor 已逐项整改（含 110006/110007 与豁免测试、共享重试窗口与多会话批量待补偿、前端请求序号与 chip 禁用、5 行骨架/aria 关联/100001 文案、DELIVERY G5 记录如实化、遗留交接与渗透测试关闭条件），修复后按预算执行独立复检（全新子会话，不复用首轮上下文），记录保存于 `.sdlc/review-packs/` 与 `.sdlc/reviews/`。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-01 | Agent | 初始交付说明：记录会话有效期与退出/强制下线、在线会话列表与会话上下文、Redis 清理待补偿、前端 P07、测试与验证证据，登记共享集成边界与 JUnit 聚合偏差 |
| v1.1 | 2027-01-01 | Agent | 响应首轮独立 Critic 4 major/5 minor：补 110006/110007 与豁免集成测试、非法目标/并发冲突/批量待补偿与前端分支测试；Redis 清理改为共享 3 轮重试与 10 秒总窗口并补多会话故障注入；修复前端乱序响应与 chip 并发并补测试；补字段错误 aria 关联/错误摘要/失焦校验/5 行骨架/100001 偏移文案；如实修正 G5 stage-check 记录；补前端共享集成交接清单、11.6 可访问性偏差与渗透测试关闭条件 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-AUTH-01-02 | v1.0 | 修订 | TASK-AUTH-01-02 | 响应首轮 Critic findings 整改并更新交付说明与证据绑定 |
