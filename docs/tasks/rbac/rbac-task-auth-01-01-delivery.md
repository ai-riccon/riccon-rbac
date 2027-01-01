---
template_version: v4.0
version: v1.1
title: 平台基座、数据库基线与登录认证交付说明
任务包: TASK-AUTH-01-01
提交范围: backend/**、frontend/**、docs/tasks/rbac/task-list.md、docs/tasks/rbac/rbac-task-auth-01-01-delivery.md
---

# 平台基座、数据库基线与登录认证交付说明

> 本文档由 Agent 生成，依据：TASK-AUTH-01-01 v1.1（docs/tasks/rbac/rbac-task-auth-01-01-platform-login.md）、FEAT-AUTH-01 v1.0、MOD-AUTH v1.0、TD-RBAC-001 v1.7、API-RBAC-001 v1.2、DB-RBAC-001 v1.10、UIUX-RBAC-001 v1.4、ADR-0001/0002/0003/0004/0006/0009 及适用的编码、安全、测试规范。

## 1. 改动摘要

- 后端平台基座：新增 Maven Wrapper 与 Spring Boot 4.2.1/Java 21 工程（`backend/pom.xml`、`backend/mvnw`、`backend/mvnw.cmd`、`backend/.mvn/**`），落地统一响应信封 `ApiResponse`、六位业务错误码 `ApiErrorCode`、`BusinessException`、`X-Trace-Id`/MDC 追踪过滤器、Jakarta Validation 异常转换、Actuator 健康检查、启动迁移版本与当前月审计分区自检，以及 Spring Security 无状态安全过滤链（BCrypt cost=10、安全响应头、默认 OAuth2/OIDC 端点关闭）。
- 幂等记录服务 `IdempotencyService`：以 HMAC-SHA-256 计算包含用户与白名单业务字段的请求指纹，24 小时保留；单实例内按接口+幂等键 64 段锁串行化事务执行，数据库唯一索引为跨实例最终防线，唯一键冲突转换为 409/100005 而非系统异常；并发同键同参只执行一次并重放首次响应，同键异参返回 409/100006；执行前按 `Clock` 判断并物理删除同键过期记录且允许过期后重新执行，`@Scheduled` 定时循环分批物理清理超过 24 小时的记录（每批 500 条，间隔由 `riccon.platform.idempotency-cleanup-interval-ms` 配置，启动类启用 `@EnableScheduling`）。
- 认证过滤与授权拦截最小通道：`AuthenticationFilter` 解析 Bearer 令牌并委托 `auth.api.SessionValidator`，`AuthorizationInterceptor` 按 `@RequiresPermission` 调用 `role.api.PermissionCheckService`（IF-ROLE-12）实时权限求值；`role/application/permission` 仅读取本模块 `role_info`/`role_menu`，经 `menu.api.MenuQueryApi`（IF-MENU-06）校验节点及全部祖先启用状态，经 `user.api.UserQueryApi`（IF-USER-12）读取用户存在性、启用状态与角色集合；缺少权限声明、缺少认证上下文或权限求值异常一律默认拒绝，分别返回 401/100002 或 403/100003。
- V1 数据库基线：`backend/src/main/java/db/migration` 下的 V1 Flyway Java 基线迁移类（`BaselineSchema` 及 `BaselineSchemaPartOne/Two/Three`）按 DB-RBAC-001 §2 至 §4 创建全部 17 张业务表、索引与约束（无外键、utf8mb4_0900_as_cs、InnoDB），两张审计日志表通过 Flyway Java 迁移按部署当月动态生成 6 个完整历史月 + 当月 + 3 个缓冲月共 10 个月度 RANGE 分区；`application-local.yml` 注释登记数据库账号最小权限与迁移/归档账号隔离口径；`V1BaselineMigrationIT` 实测表清单、字符集排序规则、唯一索引与分区上界覆盖。
- MOD-AUTH 登录链路与令牌：`auth/domain` 定义凭证、会话、策略、验证码/限流/令牌等聚合与网关端口，`auth/infra` 提供 MyBatis Mapper、Redis Lua 原子限流/验证码一次性消费、Java 2D headless 验证码渲染与 BCrypt 匹配实现；`SpringAuthorizationServerTokenGenerator` 实现 Spring Authorization Server 7.2.1 的 `OAuth2TokenGenerator` 扩展点（`OAuth2AccessToken` 泛型）并委托其 `OAuth2AccessTokenGenerator` 生成不透明会话令牌（保留默认 OAuth2/OIDC 端点关闭与不持久化令牌，移除未使用的自建 SecureRandom 令牌生成器）；`LoginService` 严格按频率限制→图形验证码→账号存在且启用→锁定状态→密码匹配顺序校验，实现默认 5 次失败锁定 15 分钟、锁定期不延长、成功/到期清零、账号 10 次/分钟与来源地址 20 次/分钟滑动窗口、1 次有效验证码、登录成功创建 Redis 活跃会话与 MySQL auth_session/登录日志（失败补偿删除 Redis）及独立事务登录失败日志；`SessionValidationService` 命中 Redis 活跃索引后复核 MySQL 会话状态、绝对有效期与用户启用状态，Redis 不可用时统一失败关闭返回 100007。
- Redis 活跃会话索引重建（ADR-0003）：新增 `ActiveSessionIndexRebuilder` 启动自检（顺序在基线自检之后），按 `auth_session` 中 `session_status=1`、`invalid_time IS NULL`、绝对有效期未过且 `last_active_time + session_idle_minutes - 60 秒节流余量 > now` 的候选记录补建缺失的 Redis 活跃索引，TTL 取空闲剩余与绝对剩余较小值（秒）；已有索引跳过，处于 60 秒余量内、空闲/绝对过期或失效记录保守跳过；Redis 不可用时记录错误并保持认证入口失败关闭。
- 审计写入内核：`audit/api` 定义登录日志/操作审计写入接口与命令，`audit/application/writer` 实现雪花主键（MyBatis-Plus `IdWorker`）、只追加 INSERT、独立事务/加入调用方事务边界及 `SensitiveDataSanitizer` 敏感键值过滤与字段截断。
- 前端管理端骨架与 P01：新增 Vue 3 + TypeScript 6 严格模式 + Vite 8 + Element Plus 2.14.10 + Pinia 4 + vue-router 5 + Axios 1.23.0 工程（`frontend/package.json`、`frontend/pnpm-lock.yaml`、`frontend/vite.config.ts`、`frontend/tsconfig.json`、`frontend/index.html`），落地亮色设计令牌（`frontend/src/styles/tokens.scss`、`global.scss`）、内存令牌认证 store、路由守卫与 P01 登录页（验证码加载/刷新/失败占位与重试、密码显示切换、未勾选告知禁用与原因、字段失焦/提交校验、错误摘要、110001/110002/110003/110004/110005/100007/100500/网络异常文案与 captchaId 保留/刷新策略、个人信息处理告知摘要弹窗、锁定时长提示与内存令牌）。
- 前端统一请求模块（`frontend/src/api/http.ts`）：按模板 `api-boundary-schema.template.ts` 实现 `createEnvelopeSchema`/`unwrapEnvelope`/`SDLC_STANDARD_CODES`/`SdlcApiError`（`code` 为 0 或六位正整数、`traceId` 非空、`data` 显式 union null，不转换 camelCase 字段）；超时通过 `VITE_API_TIMEOUT_MS` 配置管理（默认 15000ms，`resolveTimeoutMs` 校验非法值）；自动注入/透传 `X-Trace-Id`；对 POST/PUT/PATCH/DELETE 非豁免路径（排除 login/logout/captcha/refresh-token/callback）注入 `Idempotency-Key`，调用方可通过 `idempotencyKey`/请求头在同一业务重试中复用同键；`100002` 响应清空内存令牌并回调已注册的未认证处理器，由 `installUnauthorizedHandler(router)` 清理 Pinia 认证状态并 `router.replace` 跳转 `/login` 且将原完整地址写入 `redirect` 查询参数，登录成功后按 redirect 返回原地址。
- P01 可访问性：`LoginBrandPanel` 品牌标题改为非标题元素，准备态与表单态均仅有一个 `h1`（登录），弹窗 `h2` 顺序正确；账号/密码/验证码及告知勾选控件均具备 `required` 与 `aria-required="true"` 且有关联 label；`PrivacyNoticeDialog` 支持 Tab/Shift+Tab 焦点陷阱、Escape 关闭、关闭后恢复触发按钮焦点；打开时登录背景区域设置 `inert` 与 `aria-hidden="true"`，关闭后移除。
- 自动化测试：后端 16 个测试类共 94 个 JUnit 用例（50 个纯内存单元用例 + 39 个 Testcontainers MySQL 8.4/Redis 7.4 集成用例 + 4 个 ArchUnit + 1 个 OpenAPI 契约用例），包含新增的 `IdempotencyServiceTest`（7）、`LoginServiceTest`（14）、`CaptchaServiceTest`（7）、`SessionValidationServiceTest`（9）、`ActiveSessionIndexRebuilderTest`（3）、`AccountMaskerTest`（2）、`LoginFailureReasonTest`（1）、`SecurityPolicyTest`（4）、`TokenDigestTest`（1）、`AuthSessionSecurityIT`（6，覆盖 Redis 重建、SQL 注入、XSS、敏感数据响应/日志/数据库/Redis 不泄漏）与 `PlatformSecurityIT`（15，含并发同键同参/异参、过期清理）；前端 6 个 Vitest 文件 44 个用例覆盖表单校验、错误映射、统一请求模块（信封/令牌/幂等键/X-Trace-Id/配置化超时/100002）、认证 store、路由守卫、redirect 回跳、P01 交互与可访问性结构/键盘焦点测试；JUnit XML 归档 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 输入边界、证据分级、改动清单、禁止事项 | 符合 | 计划 `.sdlc/plans/TASK-AUTH-01-01.json` 经用户确认后实施，复核修复后文件清单同步为 156 项且与 `changed_files` 完全一致（全部在 write_scope/doc_scope）；未改门禁/模板/契约；首轮 Critic 9 major + 1 minor 已逐项修复；证据见 §5 |
| Java 后端编码规范 2、4–12 章 | 分层与跨模块边界、幂等、并发、事务、缓存、异常、测试、注释 | 部分偏离（见 §3） | `./backend/mvnw -q test` 退出码 0（94 个用例，0 failure/error/skipped）；`ModuleBoundaryArchTest` 4 项规则通过；幂等分段锁/唯一索引冲突 409/100005/24h 过期与定时清理、Redis 索引重建、SAS 令牌生成器扩展点均有代码与测试；异常与日志过滤见 `GlobalExceptionHandler`、`SensitiveDataSanitizer` |
| 前端编码规范 2–13 章 | 目录/命名、状态、样式令牌、类型、API 模块、错误处理、可访问性、组件测试 | 部分偏离（见 §3） | `pnpm --dir frontend test` 退出码 0（6 文件 44 用例）；`pnpm --dir frontend build` 退出码 0（`vue-tsc --noEmit` + Vite 构建）；请求模块已实现超时配置/幂等键/X-Trace-Id/模板信封/100002 跳转；P01 已实现单 h1、required/aria-required、弹窗焦点陷阱/背景 inert/焦点恢复，并有 Vitest 结构/键盘模拟测试；未安装 axe-core 且未做真实浏览器人工键盘/读屏走查（见 §4） |
| 安全开发规范 2.1/2.2/2.5、3.2/3.4/3.5、4.1/4.4、5.1/5.4、6.3、7.1/7.4、9.1/9.2 | 认证授权、密码散列、频率限制、敏感数据、凭据、日志保留、告知同意、安全测试 | 部分偏离（渗透测试未执行见 §4；ADR-0004 上游偏离除外） | BCrypt cost=10（`BCryptPasswordVerifier`、`SecurityConfig`）；令牌/验证码仅存 SHA-256 摘要；生产配置凭据均为环境变量占位（`${DB_USERNAME}`/`${DB_PASSWORD}`/`${REDIS_PASSWORD}`/`${IDEMPOTENCY_HMAC_SECRET}`），测试 DB 用户名与密码改为运行时 UUID 随机生成、测试 HMAC 密钥为运行时随机 UUID，代码无明文测试凭据；`AuthSessionSecurityIT` 覆盖 SQL 注入/XSS 载荷通用错误且无 SQL/脚本反射、响应/控制台日志/审计表/Redis 中密码/验证码码值/令牌/散列不泄漏；越权/默认拒绝/失败关闭由 `PlatformSecurityIT`、`AuthSessionApiIT` 覆盖；对外暴露登录/验证码接口的渗透测试未执行且无渗透报告，已在 §4 如实登记为未验证，不宣称 6.3 全部符合 |
| 测试规范 3.1–3.7、4–7、11 章 | 分层、数据隔离、环境、自动化执行、Agent 测试约束 | 符合（未执行性能/端到端见 §4） | 后端 94 个 JUnit 用例（50 个纯内存单元用例覆盖领域规则、服务分支、并发、过期、异常路径；39 个 Testcontainers MySQL/Redis 真实依赖集成用例；4 个 ArchUnit；1 个契约测试）与前端 44 个 Vitest 用例；每个用例独立准备数据、无固定等待（Redis 启停使用条件轮询）；JUnit XML 见 §5 |
| MySQL 数据库设计规范 2–9 章（经任务上下文引用） | 表结构、索引、字符集、分区、无外键、逻辑删除基线 | 符合 | V1 迁移测试校验 17 张业务表 + flyway_schema_history、InnoDB/utf8mb4_0900_as_cs、无外键、唯一索引和审计分区；DDL 与 DB-RBAC-001 §2 一致 |
| API 设计规范 2–6 章 | 统一信封、camelCase、六位错误码、契约一致性 | 符合 | `Api001AuthContractTest#openapiMatchesApiDoc` 校验 API-RBAC-001 v1.2 文档与 OpenAPI 3.1 的路径、operationId、错误码与 schema；`ApiErrorCode` 集中定义；幂等并发冲突按契约返回 409/100005、同键异参返回 409/100006、成功重放返回首次响应 |
| 上游门禁与上下文 | TASK §2/§3、G3/G4、无开放问题 | 符合 | `docpack verify --task TASK-AUTH-01-01` 退出码 0（软告警 193.6KB 已在任务 §7 与 task-list §6 登记）；G3/G4 `stage-check` 退出码 0；无未关闭开放问题；未修改上游文档 |
| 编写/构建/测试命令 | TASK §6 与计划 `verification` | 实测通过 | 见 §5 命令记录（均为实际执行）；`./backend/mvnw -q test`、`./backend/mvnw -q verify`、`pnpm --dir frontend test`、`pnpm --dir frontend build` 退出码均为 0 |

## 3. 偏差与处理

1. **前端接口类型生成方式偏离《前端编码规范》7.4（openapi-typescript 生成文件）**：原因：TASK `write_scope` 仅允许 `frontend/src/api/http.ts`、`frontend/src/api/auth.ts` 等固定文件，未包含独立的生成类型目录/文件，禁止越界写入；处理：在 `frontend/src/api/http.ts` 与 `frontend/src/api/auth.ts` 内使用模板同源的 zod 运行时边界 Schema（`createEnvelopeSchema`/`unwrapEnvelope`/`SdlcApiError`）并通过 `z.infer` 推导类型，字段与 API-RBAC-001 契约 camelCase 一一对应，无全局命名转换；影响：类型与 Schema 与接口模块同文件但运行期校验完整；验证：`pnpm --dir frontend test`（http/authApi/router/LoginPage 用例）与后端 `Api001AuthContractTest` 通过。
2. **Java 分层偏离《Java 后端编码规范》2.2/2.9（application 访问 infra/Mapper）**：原因：TASK `write_scope` 仅开放 `user/application/UserQueryService.java`、`user/infra/UserQueryMapper.java`、`menu/application/EffectiveMenuQueryService.java`、`menu/infra/MenuEffectiveQueryMapper.java`、`role/application/permission/**` 与 `audit/application/writer/**`，这些最小协作通道的仓储/写入实现无法另落到对应 `infra` 包；处理：auth 与 platform 已按 domain 端口 + infra 适配器实现（`ModuleBoundaryArchTest` 增加规则强制 `auth.application`/`platform.application` 不依赖各自 `infra`），受写域限制的 user/menu/role/audit 最小通道保持最小 SQL 读写并接受 ArchUnit 跨模块仅依赖 `api` 包约束；影响：限于任务明确要求的最小通道，不扩大跨模块表访问；验证：`ModuleBoundaryArchTest` 4 项规则通过、`./backend/mvnw -q test` 退出码 0。
3. **前端 pnpm 12 构建配置受写域限制**：原因：pnpm 12 将 `allowBuilds`/`verifyDepsBeforeRun` 等新设置迁移至 `pnpm-workspace.yaml`，但 TASK `write_scope` 未包含该文件；处理：已提交 `frontend/pnpm-lock.yaml` 与精确版本 `frontend/package.json`，本机以受控方式安装依赖后执行规定命令 `pnpm --dir frontend test`/`build`；影响：干净环境首次安装需在环境层允许 `@parcel/watcher` 构建脚本或使用 `pnpm install --ignore-scripts`，不影响已提交源代码与锁文件；验证：上述两条命令退出码 0。
4. **可访问性自动检查工具限制**：原因：`frontend/package.json` 与锁文件已固定依赖且未引入 axe-core（新增依赖会改变锁文件/超出本轮复核修复范围）；处理：以 Vitest 组件测试对 P01 做结构/键盘模拟检查（单 h1 标题层级、label 关联、required/aria-required、dialog aria-modal/labelledby、Tab/Shift+Tab 焦点陷阱、Escape 关闭、背景 inert/aria-hidden、关闭后焦点恢复）并全部通过；真实浏览器键盘与读屏人工走查未执行，已在 §4 登记为未验证；验证：`LoginPage.spec.ts` 相关用例通过、`pnpm --dir frontend build` 退出码 0。
5. **计划文件清单同步说明**：无计划外文件。首轮审查后按修复项新增 13 个文件（`ActiveSessionIndexRebuilder`、`SpringAuthorizationServerTokenGenerator` 及新增测试类等）并删除 1 个未再使用的 `SecureRandomTokenGenerator.java`，`.sdlc/plans/TASK-AUTH-01-01.json` 文件清单同步为 156 项（原 144 项 - 1 + 13），与 `review pack` 的 `changed_files` 完全一致，全部位于 TASK write_scope/doc_scope 内。

## 4. 遗留清单

- **后续任务范围**：修改本人密码/强制改密页面与接口（P02、IF-AUTH-08/10/11/12）、退出登录、在线会话列表与强制下线（TASK-AUTH-01-02）、安全策略配置与密码策略完整能力（TASK-AUTH-02-01/02）不在本任务 `covers_ac` 范围内，由后续任务交付；本任务已交付登录成功 flags、会话校验最小通道与管理端骨架。
- **未执行验证**：性能压测（50 并发登录场景）与 Playwright 端到端用例未在本任务执行（`allowed_commands` 仅包含 Maven/Vitest 构建测试命令），标注为未验证，留待 G6 测试执行阶段与性能用例验证。
- **渗透测试未执行（安全规范 6.3 遗留）**：对外暴露的登录/验证码接口未执行渗透测试，未取得渗透测试报告与问题处理记录；本任务已通过自动化测试覆盖 SQL 注入、XSS、越权/默认拒绝、敏感信息响应/日志/数据库/Redis 不泄漏与失败关闭，但不能替代渗透测试；标注为未验证，建议在 G6/上线前安排独立渗透测试并补齐报告。
- **可访问性人工与工具验证未执行**：未安装 axe-core 等自动扫描工具，未在真实浏览器中完成键盘全流程与读屏软件人工走查；当前仅以 Vitest 结构/键盘模拟测试验证 P01 关键可访问性属性与焦点行为，标注为未验证，建议在 G6 以浏览器自动化或人工走查补充。
- **管理端菜单与业务页面**：`AdminLayout.vue` 当前为壳层骨架（仅展示禁用菜单占位与退出登录），用户/角色/菜单/部门/配置/审计业务页面由后续任务接入。
- **pnpm 12 环境前置**：如 §3 偏差 3 所述，干净环境首次安装依赖需在环境层配置构建脚本审批或 `--ignore-scripts`；后续可在经 CR 扩写域时补充 `frontend/pnpm-workspace.yaml` 固化配置。

## 5. 验证记录

> 以下命令均在仓库根目录实际执行，退出码为真实退出码；后端 JUnit XML 由 `maven-antrun-plugin` 从 Surefire 报告聚合到 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`（16 个 testsuite、94 个 testcase 全部通过，无 failure/error/skipped 标签）。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack verify --task TASK-AUTH-01-01` | 0 | ok=true tasks=1；`TASK-CONTEXT-INCOMPLETE`/`TASK-SLICE-SET-MATCH` 为零；生成区 193.6KB 仅为任务 §7 与 task-list §6 已登记软告警 |
| 2 | `./backend/mvnw -q test` | 0 | 16 个测试类 94 个测试全部通过（50 个纯内存单元用例、39 个 Testcontainers 集成用例、4 个 ArchUnit、1 个契约测试；Surefire 报告与聚合 JUnit XML 均为 0 failure/error/skipped） |
| 3 | `./backend/mvnw -q verify` | 0 | 完整构建、测试与打包通过；JUnit XML 聚合至 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`（94 用例全部通过） |
| 4 | `pnpm --dir frontend test` | 0 | 6 个测试文件、44 个用例全部通过（含 HTTP 统一请求模块、100002 路由清理与跳转、P01 可访问性结构/焦点测试） |
| 5 | `pnpm --dir frontend build` | 0 | `vue-tsc --noEmit` 严格类型检查与 Vite 生产构建通过 |
| 6 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/rbac-task-auth-01-01-delivery.md --junit .sdlc/evidence/TASK-AUTH-01-01-junit.xml` | 0 | DELIVERY 与 JUnit 证据结构校验零 error（实测） |
| 7 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/task-list.md` | 0 | 任务清单结构校验零 error（实测） |
| 8 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-AUTH-01-01` | 交付后门禁校验 | 由 review submit 后执行并校验计划/证据哈希/独立 Critic 记录，结果以门禁实际输出为准 |

- **JUnit 证据**：`.sdlc/evidence/TASK-AUTH-01-01-junit.xml`（真实执行生成，证据等级：实测；16 个 testsuite、94 个 testcase，0 failure/error/skipped）。
- **代码与计划证据哈希**：`evidence_hash=sha256:2e1b5297053fa803fc73f667304795b1febdd1102003ea14d5ad04d964901ec4`，与 `.sdlc/plans/TASK-AUTH-01-01.json` 的计划哈希、156 个变更文件中的代码文件内容哈希及上述 JUnit XML 内容哈希绑定；首轮审查记录路径 `.sdlc/reviews/3e106d11f454f07e.json`（verdict=revise，9 major + 1 minor），复检记录由 `review submit` 绑定当前 `target_hash` 与 `evidence_hash` 存入 `.sdlc/reviews/`。
- **证据等级说明**：第 1–7 项为实测；第 8 项交付后由门禁实测；未执行项（性能压测、冒烟端到端、渗透测试、axe/真实浏览器人工可访问性走查）已列 §4 标注未验证。

## 6. Agent 参与情况

- 本任务实现、测试、计划与交付文档均由 Agent 按 TASK-AUTH-01-01、适用规范与 `sdlc-implement`/`sdlc-test-driven-development` 技能生成；实现前计划经用户确认（`.sdlc/plans/TASK-AUTH-01-01.json`），用户授权启动本地 Docker/WSL 测试环境并启用 pnpm 12.31.0 执行真实 Testcontainers 集成测试。
- 人工输入：用户确认计划与测试环境前置处理方式；业务口径与契约来自已评审上游文档（TASK/FEAT/MOD/TD/API/DB/UIUX/ADR），Agent 未自行新增需求或变更上游。
- 复核方式：门禁机器检查（docpack/lint/trace 适用检查/G5 stage-check）与独立只读 Critic 子会话（新上下文、仅读取 review pack 材料）审查；首轮 Critic 报告归档 `.sdlc/review-packs/TASK-AUTH-01-01-critic-report.json`、记录 `.sdlc/reviews/3e106d11f454f07e.json`；针对 9 major + 1 minor 修复后按预算执行第二轮独立 Critic 复检（全新子会话，复检报告归档 `.sdlc/review-packs/TASK-AUTH-01-01-critic-recheck-report.json`，记录由 `review submit` 存入 `.sdlc/reviews/`）；最终审查状态以对应当前 `target_hash` 的 review 记录为准，未以自检冒充独立审查。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-01 | Agent | 初始交付说明：记录平台基座、V1 迁移、登录认证、前端 P01、测试与验证证据，登记偏差与遗留 |
| v1.1 | 2027-01-01 | Agent | 响应首轮独立 Critic 9 major + 1 minor：补齐幂等并发与唯一键冲突/24h 过期清理、Redis 活跃会话索引重建、纯内存单元测试层、注入/XSS/敏感信息泄漏测试与渗透测试未执行登记、100002 前端状态清理与跳转、统一请求模块幂等键/X-Trace-Id/配置化超时/模板信封、P01 可访问性与键盘焦点测试、测试容器随机凭据、SAS 令牌生成器扩展点对齐；同步计划清单 156 项与证据哈希 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-AUTH-01-01 | v1.0 | 修订 | TASK-AUTH-01-01 | 复核修复后更新交付说明与证据绑定 |
