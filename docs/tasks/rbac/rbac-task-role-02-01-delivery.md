---
template_version: v4.0
version: v1.0
title: 权限实时校验、数据范围判定与接入规范交付说明
任务包: TASK-ROLE-02-01
提交范围: backend/src/main/java/com/riccon/rbac/menu/api/**、backend/src/main/java/com/riccon/rbac/menu/application/EffectiveMenuQueryService.java、backend/src/main/java/com/riccon/rbac/role/**、backend/src/test/java/com/riccon/rbac/menu/application/EffectiveMenuQueryServiceNodeCatalogTest.java、backend/src/test/java/com/riccon/rbac/role/**、backend/src/test/java/com/riccon/rbac/docs/IntegrationGuideContractTest.java、frontend/src/views/forbidden/**、frontend/src/router/modules/forbidden.ts、frontend/tests/unit/forbidden/**、docs/operations/rbac-integration-guide.md、docs/tasks/rbac/rbac-task-role-02-01-delivery.md、docs/tasks/rbac/task-list.md
---

# 权限实时校验、数据范围判定与接入规范交付说明

> 本文档由 Agent 生成，依据：TASK-ROLE-02-01 v1.2（docs/tasks/rbac/rbac-task-role-02-01-authorization-revised.md，CR-20270101-004 替代版本）、FEAT-ROLE-02 v1.0、MOD-ROLE v1.0、TD-RBAC-001 v1.7、ADR-0005 v1.0、ADR-0008 v1.1、当前活动 API-RBAC-003 v1.1（docs/design/rbac/rbac-api-003-role-revised.md）、API-RBAC-001 v1.2、API-RBAC-006 v1.2、DB-RBAC-001 v1.10、UIUX-RBAC-001 v1.4 及适用编码、接口、数据库、安全与测试规范。

## 1. 改动摘要

- 后端 MOD-MENU IF-MENU-06 全量节点查询补齐（按 CR-20270101-004）：新增公开记录 `MenuNodeDetails`（menuId、parentId、menuName、menuType 含 DIRECTORY/MENU/BUTTON、permissionCode 可为空、displayOrder、enableStatus、version、createTime（UTC+8 ISO 8601）、effective），`MenuQueryApi` 新增 `findAllNodes()`，`EffectiveMenuQueryService` 一次加载全部未删除节点并在内存中按父链实时计算节点自身及全部祖先启用状态，不缓存授权结果；既有 `isEffective`、`findEffectiveMenuIdsByPermissionCodes` 与 `findPermissionNodesByIds` 语义保持兼容；角色模块不直接读写 `menu_node`。
- 后端 MOD-ROLE 权限实时求值与拒绝指标：新增 `PermissionEvaluationService`（每次请求实时读取用户启用状态、用户角色、启用角色、`role_menu` 与 IF-MENU-06 全量节点，计算去重升序生效权限标识，内置超级管理员返回全部生效 MENU/BUTTON 权限标识，权限集合/单权限校验/可见菜单树共用同一快照口径）、`PermissionSnapshot` 与 `PermissionDeniedMetrics`（Micrometer Counter `riccon_rbac_permission_denied_total`）；`PermissionCheckServiceImpl` 重构为复用实时求值服务并在无权限时记录拒绝指标，删除不再使用的 `PermissionQueryMapper`；`RoleRepository`/`RoleMapper`/`RolePermissionMapper`/`RoleRepositoryImpl` 增加按角色批量查询角色与 `role_menu` 关联（IN ≤1000、参数化 SQL、显式列）。
- 后端数据范围领域与授权查询接口：新增 `EffectiveDataScope` 与 `DataScopeEvaluator`（启用角色数据范围并集、ALL/内置超级管理员短路为全部、DEPT/DEPT_AND_CHILDREN 经 IF-DEPT-05 子树、CUSTOM 仅所选部门、并集去重升序、SELF 与包含本人部门的部门范围合并时收敛为 deptIds、ownerDeptId 与 ownerUserId 同时为 0 最高优先级拒绝）；新增 `AuthorizationController` 与 `AuthorizationQueryService`/`AuthorizationRequestParser`/`MenuTreeAssembler` 及视图/响应 record，交付 API-RBAC-003-09 至 13：`GET /v1/authz/permissions`、`GET /v1/authz/data-scope`、`GET /v1/authz/data-scope/check`、`GET /v1/authz/permission-check`、`GET /v1/authz/menus`，均声明仅登录权限、统一信封、参数不合法 100001、权限校验拒绝返回 HTTP 403 与 100003 且 data=null；可见菜单树按权限集合过滤生效 MENU/BUTTON，保留生效祖先目录/菜单，空目录不返回，同级按 displayOrder/createTime/menuId 升序，内置超级管理员返回全部生效菜单与按钮及其生效祖先。
- 前端 P12 无权限 403 页面与路由模块：新增 `forbiddenFormat.ts`（返回目标优先级与说明文案）、`ForbiddenPage.vue`（加载态「正在校验访问权限…」、默认无权限说明与缺失权限示例、无可见菜单全屏态与说明、返回按钮禁用原因与 aria-disabled/aria-describedby、修改密码入口、退出登录入口、无内部堆栈/路径）、`ForbiddenLogoutDialog.vue`（退出确认框标题/正文/按钮、默认焦点取消、Tab 焦点陷阱、Esc 关闭并恢复焦点）、`styles/` 设计令牌样式与独立路由模块 `frontend/src/router/modules/forbidden.ts`（path=/forbidden、name=Forbidden、requiresAuth=true、title=无权限访问、不设置固定 permissionCode）；未修改 `router/index.ts` 与 layout。
- 接入规范与初始化说明：新增 `docs/operations/rbac-integration-guide.md`，覆盖登录认证、权限校验、菜单与按钮控制、数据范围判定、系统参数读取五类场景的接入步骤、IF 编号与 API 文档映射、请求头与失败处理、根部门/内置超级管理员角色/初始超级管理员账号幂等初始化与部署密钥注入要求，以及 ADR-0008 接入方清单、来源地址白名单、CORS 来源白名单、可调用接口范围、令牌仅内存与 Authorization 传递、异常与越权上报渠道。
- 自动化测试与证据：后端新增/更新 6 个测试类共 37 个 JUnit 用例（`AuthorizationApiIT` 19、`DataScopeEvaluatorTest` 12、`EffectiveMenuQueryServiceNodeCatalogTest` 3、`PermissionDeniedMetricsTest` 1、`PermissionSnapshotTest` 1、`IntegrationGuideContractTest` 1），覆盖本任务 14 条 AC 与 TC-ROLE-02-002/007/008/009/010/011/012/013/014/015/016/019/020/023/024/025，包含未登录 100002、无权限 100003、菜单停用免重登即时拒绝、权限集合过滤/去重/内置超管全量生效、权限取消即时失效、数据范围并集与判定边界、可见菜单树过滤/祖先保留/排序、权限拒绝计数指标与接入规范契约；全量后端 65 个 testsuite、376 个 testcase 全部通过；前端新增 3 个 Vitest 文件共 8 个用例（`forbiddenFormat.spec.ts`、`forbiddenRouter.spec.ts`、`ForbiddenPage.spec.ts`），全量 45 个测试文件、274 个用例全部通过；JUnit 证据归档 `.sdlc/evidence/TASK-ROLE-02-01-junit.xml`（真实 Surefire 报告聚合，65 suites / 376 testcases，0 failure/error/skipped）。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 输入边界、上游依据、证据分级、改动清单、禁止事项 | 符合 | 按 CR-20270101-004（已通过门禁与独立 Critic 并提交基线 a4345c4）与 TASK-ROLE-02-01 v1.2、已确认计划 `.sdlc/plans/TASK-ROLE-02-01.json` 实施；改动均在 TASK v1.2 write_scope/doc_scope 内；计划外新增 `PermissionSnapshotTest.java` 已在 §3 偏差 5 登记；未修改模板/契约/门禁脚本/TASK §3 生成区/历史证据；未追复审 minor（Api006ConfigContractTest 待 TASK-CONFIG-01-01 落项，已列 §4） |
| Java 后端编码规范 2、4、7、9、11、12 章 | DDD 分层、目录命名、事务边界、异常、单元测试与注释 | 符合（删除 `PermissionQueryMapper` 在写域计划内并已登记计划文件） | `menu/api` 仅新增公开记录与查询方法；`role/domain` 不依赖框架/外层；`role/application` 不依赖 infra/interfaces，仅经 `menu/api`、`dept/api`、`user/api` 访问公开接口；SQL 全部参数化、显式列、IN 分 500 批；实时求值不缓存；新增 Java 文件均 ≤500 行（`AuthorizationApiIT` 496 行，其余更小）；`./backend/mvnw -q test` 退出码 0，65 suites/376 tests |
| 前端编码规范 2–13 章 | 目录组织、组件/函数规模、状态与接口、样式令牌、类型、错误处理、可访问性、组件测试 | 符合（P12 路由未全局挂载见 §3 偏差 3） | `frontend/src/views/forbidden` 直接文件 3 个（≤20），组件 ≤300 行（ForbiddenPage 133 行、ForbiddenLogoutDialog 119 行），TS 31 行；样式使用 `--ric-*` 令牌、无行内静态样式、响应式与长文本换行；页面有 h1/语义按钮/aria-live/aria-busy/aria-describedby/焦点陷阱与关闭恢复焦点；`pnpm --dir frontend test` 退出码 0（45 文件 274 用例），`pnpm --dir frontend build` 退出码 0 |
| 安全开发规范 2.1–2.3、2.5、3.1–3.5、4.1/4.4、5.1/5.4、7.1/7.4、9.1/9.2 | 认证上下文身份、服务端默认拒绝、数据归属、敏感信息与凭据、依赖、日志与审计、Agent 禁止项 | 符合（渗透测试未执行见 §4） | 5 个授权接口均 `@RequiresPermission(AUTHENTICATED)`，未认证由平台返回 401/100002；身份仅取 `AuthContext`，不信任请求参数用户标识；权限校验对缺失/列表不匹配/异常默认拒绝，无权限返回 403/100003 且 data=null；数据范围拒绝与双 0 哨兵默认拒绝；SQL 参数化且错误不回显敏感信息；前端令牌仅内存与 Authorization 头，不写持久存储/URL/日志；接入规范明确禁止明文初始密码/密钥且契约测试校验无明文凭据；未新增依赖 |
| 测试规范 3.1–3.5、4–7、11 章 | 分层测试、数据隔离、真实 JUnit 证据、断言具体值、AC 绑定、Agent 约束 | 符合（性能/端到端/渗透未执行见 §4） | 后端 6 类 37 个新增用例绑定 AC 标签与 TC 方法名，领域单测 + Testcontainers MySQL/Redis 集成 + ArchUnit 边界回归 + 文档契约测试；先编写失败测试并实跑红灯（后端 testCompile 缺少 MenuNodeDetails/PermissionDeniedMetrics 失败，前端缺 forbidden 模块解析失败），实现后转绿；断言精确 HTTP 状态/业务码/message/data=null/字段集合/指标增量；JUnit XML 来自真实 Surefire 报告，65 suites/376 testcases 无 failure/error/skipped；前端 3 文件 8 用例覆盖加载态、默认/缺失权限说明、返回优先级、无可见菜单禁用原因、修改密码/退出事件、退出确认框默认焦点取消与 Tab 陷阱 |
| MySQL 数据库设计规范 2–9 章（经任务上下文引用，活动版本 v1.10） | 仅读写既有 role_info/role_menu/role_data_scope_dept，无新增 DDL；参数化 SQL、显式列、逻辑删除与批量 IN | 符合 | 未修改迁移脚本；角色侧新增查询仅访问本模块 `role_info`/`role_menu` 与既有 `role_data_scope_dept`，`#{...}` 绑定、显式列、IN 按 500 分片；菜单数据仅经 IF-MENU-06 公开接口读取，不跨模块查表；数据库基线迁移与约束测试随全量测试通过 |
| API 设计规范 2–6 章（活动 API-RBAC-003 v1.1、API-RBAC-001 v1.2、API-RBAC-006 v1.2） | 统一信封、camelCase、六位错误码、仅登录接口、参数校验与授权 | 符合 | 5 个接口路径/方法/operationId/字段与 OpenAPI 3.1 一致；成功 `code=0`/`message=success`，失败使用统一错误码与 data=null；`/v1/authz/permission-check` 拒绝返回 403/100003；`/v1/authz/data-scope/check` 校验 ownerDeptId/ownerUserId 数字格式并返回 allowed；`/v1/authz/menus` 字段含 null permissionCode 与 children 数组；`Api003RoleContractTest` 既有契约测试回归通过 |
| UI/UX 规范 6–9 章（P12 任务上下文投影） | P12 页面结构、文案、状态、确认框、可访问性、设计令牌 | 部分偏离（真实浏览器人工走查见 §4；路由未挂载见 §3 偏差 3） | P12 实现加载态「正在校验访问权限…」、默认说明「当前账号缺少访问该页面所需的权限{，例如 …}。如需访问，请联系管理员为你的角色授予对应权限。」、无可见菜单全屏态与说明、主按钮「返回上一个可用页面」及禁用原因「当前账号暂无可访问的管理页面」、链接「修改密码」、危险文字按钮「退出登录」，退出确认框标题「退出登录？」正文与按钮与 C-G-08 一致，默认焦点取消、Tab 陷阱、Esc 关闭恢复焦点；不展示堆栈/内部信息；长文本换行与移动端布局；Vitest 覆盖主要交互，真实浏览器/axe 未执行 |
| 上游门禁与上下文 | TASK §2/§3、G3/G4、无未关闭开放问题、docpack verify | 符合 | CR-20270101-004 与替代 TASK v1.2 已通过 lint/docpack verify/trace/change impact 与独立 Critic（`.sdlc/reviews/07ee2c7762538929.json`、`.sdlc/reviews/05f3747c3d57f07c.json`），已提交 `a4345c4`；`docpack verify --task TASK-ROLE-02-01` 退出码 0（ok=true；生成区 143.4KB 超 64KB 软预算告警沿用风险与 DIFF-TASKLIST-001 登记）；无未关闭开放问题 |
| 编写/构建/测试命令 | TASK §6 与计划 `verification` | 实测通过（trace 全量因后续任务 TC 缺失 exit 1、guide 非受管路径 lint 见偏差） | 见 §5 命令记录，实际退出码逐项记录；未执行项在 §4 标注未验证；最终 G5 门禁与独立 Critic 记录以 `.sdlc/reviews/` 与门禁实际输出为准，不预填通过结论 |

## 3. 偏差与处理

1. **IF-MENU-06 全量节点查询公开接口扩展（CR-20270101-004）**：原因：`TASK-ROLE-02-01 v1.1` 写域不含 `menu/api`，而 IF-ROLE-09 内置超管全量权限标识与 IF-ROLE-13 可见菜单树（含目录/排序/版本/创建时间）无法仅靠既有 `MenuQueryApi` 获取且角色模块禁止直读 `menu_node`；处理：按 CR-20270101-004 修订替代 TASK v1.2 并归档 v1.1，新增 `MenuNodeDetails` 与 `MenuQueryApi.findAllNodes()` 并在 `EffectiveMenuQueryService` 实现，仅返回实时 `effective` 标记；角色模块仅过滤 `effective=true` 且 MENU/BUTTON 权限标识非空节点作为生效权限项，目录与停用节点只用于祖先层级与生效计算，不改变菜单 HTTP 接口、上游设计文档与数据库结构；验证：`EffectiveMenuQueryServiceNodeCatalogTest` 3 用例、`AuthorizationApiIT` 19 用例、`RoleModuleBoundaryArchTest`/`ModuleBoundaryArchTest` 通过；回滚方式：回退 menu/api 与 EffectiveMenuQueryService 新增方法及角色侧调用到 CR 前基线并停止实现。
2. **JUnit 证据聚合与历史证据保护（backend/pom.xml 写域边界）**：原因：`backend/pom.xml` 不在 write_scope，其 maven-antrun-plugin 聚合目标硬编码输出 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`；处理：未修改 pom.xml；执行 `./backend/mvnw -q test` 与 `./backend/mvnw -q verify` 后，以等价聚合逻辑从真实 `backend/target/surefire-reports/TEST-*.xml`（去除各文件 XML 声明、以 testsuites 根节点包裹、保留全部 testsuite/testcase 与状态）生成 `.sdlc/evidence/TASK-ROLE-02-01-junit.xml`（65 suites / 376 testcases，其中本任务 6 个测试类 37 个 testcase），并 `git restore .sdlc/evidence/TASK-AUTH-01-01-junit.xml` 恢复历史证据基线；未虚构/改写 testcase；验证：`lint --path delivery --junit` 与 JUnit 文件结构校验通过；回滚方式：删除本任务 XML 后重新执行测试与聚合，历史证据以 git 基线为准。
3. **P12 路由未全局挂载与导航接线交接（router/index.ts、layout 写域边界）**：原因：`frontend/src/router/index.ts`、`frontend/src/layout/**` 不在本任务 write_scope；处理：仅交付独立路由模块 `frontend/src/router/modules/forbidden.ts`（path=/forbidden、name=Forbidden、requiresAuth=true、title=无权限访问）与 P12 页面组件，页面提供 `loading`、`missingPermission`、`hasVisibleMenus`、`lastAvailableRoute`、`firstVisibleLeafRoute` 属性及 `back`、`logout`、`change-password` 事件出口；由 TASK-ROLE-02-02 在全局路由/布局/路由守卫中挂载并绑定事件与返回目标；影响：当前 `pnpm --dir frontend build` 入口包未包含动态导入的 P12 页面分包，P12 由 Vitest 组件测试编译执行验证；验证：`forbiddenRouter.spec.ts` 与 `ForbiddenPage.spec.ts` 通过；回滚方式：移除 views/forbidden、router/modules/forbidden.ts 与 tests/unit/forbidden/**。
4. **接入规范文档路径与 22 类受管文档契约不一致**：原因：TASK 指定交付路径 `docs/operations/rbac-integration-guide.md`（write_scope/doc_scope 与契约测试路径一致），该文件名不匹配受管类型 RUNBOOK/INCIDENT/SECURITY 的命名/模板契约；处理：未移动文件、未改写契约/模板/门禁、未将接入规范伪装为运维 runbook；`node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/operations/rbac-integration-guide.md` 退出码 2（GATE-ENV-UNRECOGNIZED）且 `lint --repo-root .` 仅对该路径报 LINT-TYPE-UNRECOGNIZED；交付内容改由 `IntegrationGuideContractTest#integrationGuideCoversFiveScenarios` 与人工逐项核对验证（AC-ROLE-02-18）；本任务 DELIVERY/task-list 的 lint 与 G5 目标文档 lint 不受影响；影响：整仓 lint 仍存在该非受管路径 1 条 error，需后续由契约/文档治理任务决定将接入规范纳入受管类型或以 CR 调整路径；回滚方式：移除该文档与契约测试（会丢失 AC-ROLE-02-18 交付物，不推荐）。
5. **计划外新增单元测试文件（写域内）**：原因：为满足 Java 后端编码规范 11.4 对新增公开方法 `PermissionSnapshot.allows`/`inactive` 的单元测试覆盖，新增 `backend/src/test/java/com/riccon/rbac/role/application/PermissionSnapshotTest.java`（1 个用例），该路径在 TASK v1.2 write_scope `backend/src/test/java/com/riccon/rbac/role/**` 内但未列入计划 `files`；处理：已在 DELIVERY §3 登记计划偏差，未改动计划/任务包；验证：`./backend/mvnw -q test` 与 verify 全绿；回滚方式：删除该测试文件并保留集成测试覆盖（不推荐，会降低新增公开方法单测覆盖）。

## 4. 遗留清单

- **后续任务范围**：AC-ROLE-02-01、03、04、05、16、17、20（含用户查询/删除受保护操作联动、P03/P04 管理端导航/按钮显示、路由守卫与布局接线、Playwright E2E）由 TASK-ROLE-02-02 在 TASK-USER-01-01 交付后承接；P12 路由需在 TASK-ROLE-02-02 挂载到 `router/index.ts` 并绑定 `lastAvailableRoute`/`firstVisibleLeafRoute`/`back`/`logout`/`change-password`。
- **复审 minor 遗留**：CR 复审记录 1 条不阻断 minor：TASK §4 第 7 项提及当前不存在的 `Api006ConfigContractTest`（由 TASK-CONFIG-01-01 交付），待 TASK-CONFIG-01-01 交付后落项回归；本任务未为追该 minor 修改 TASK/CR 或开启新审查周期。
- **测试执行阶段**：本任务 14 条 AC 仅标记开发完成，测试状态仍为未测试；TR/BUG 属 G6 阶段产物；FEAT-ROLE-02 全量 trace 因 TASK-ROLE-02-02 的 9 条 TC（TC-ROLE-02-001、003 至 006、017、018、021、022）尚未实现而返回 exit 1，待后续任务交付后清零。
- **未执行验证**：性能压测（1,000 权限项、50 并发用户权限集合与数据范围查询平均响应≤2 秒、失败率<1%）、Playwright 端到端用例、真实浏览器键盘走查与 axe/读屏可访问性人工验证、渗透测试均未执行（allowed_commands 仅含 Maven 与 pnpm 测试构建命令，项目未引入 axe-core 依赖）；组件级键盘/焦点/aria 交互已通过 Vitest 验证，真实浏览器走查与渗透测试按安全开发规范 6.3 遗留，责任阶段为 G6 测试执行阶段，关闭条件为取得报告、发现缺陷登记 BUG 并修复回归关闭。
- **接入规范文档受管类型**：见 §3 偏差 4，整仓 lint 对该非受管路径保留 1 条 `LINT-TYPE-UNRECOGNIZED`，待后续文档治理/契约变更关闭。

## 5. 验证记录

> 以下命令均在仓库根目录实际执行，退出码为真实退出码；红阶段因缺少新增类/前端模块分别出现后端 testCompile 失败与前端 Vitest 模块解析失败，实现后转绿；JUnit XML 来自真实 Surefire 报告聚合，65 个 testsuite、376 个 testcase 全部通过（0 failure/error/skipped），其中本任务 6 个测试类 37 个 testcase。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack verify --task TASK-ROLE-02-01` | 0 | ok=true tasks=1；TASK-CONTEXT-INCOMPLETE 与 TASK-SLICE-SET-MATCH 为零；生成区 143.4KB 超 64KB 软预算告警沿用登记 |
| 2 | `./backend/mvnw -q test` | 0 | 65 个测试类 376 个测试全部通过；新增 6 类 37 用例覆盖本任务 14 条 AC 与 16 条映射 TC、IF-MENU-06 全量节点查询、数据范围领域与集成边界、权限拒绝指标与接入规范契约；红阶段保留 testCompile 缺少 MenuNodeDetails/PermissionDeniedMetrics 的真实失败 |
| 3 | `./backend/mvnw -q verify` | 0 | 完整构建、测试与打包通过；Surefire 65 suites/376 testcases，0 failure/error/skipped；JUnit XML 聚合至 `.sdlc/evidence/TASK-ROLE-02-01-junit.xml` 并 `git restore .sdlc/evidence/TASK-AUTH-01-01-junit.xml` 恢复历史基线 |
| 4 | `pnpm --dir frontend test` | 0 | 45 个测试文件、274 个用例全部通过（新增 3 个 forbidden 测试文件 8 用例；红阶段因缺少 forbidden 模块解析失败保留真实退出码 1，实现后转绿） |
| 5 | `pnpm --dir frontend build` | 0 | `vue-tsc --noEmit` 严格类型检查与 Vite 生产构建通过（P12 路由未全局挂载，页面分包未进入当前入口构建，见 §3 偏差 3） |
| 6 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/rbac-task-role-02-01-delivery.md --junit .sdlc/evidence/TASK-ROLE-02-01-junit.xml` | 0 | DELIVERY 与 JUnit 证据结构校验零 error（整改后复跑实测） |
| 7 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/task-list.md --junit .sdlc/evidence/TASK-ROLE-02-01-junit.xml` | 0 | 任务清单结构与一致性校验零 error（整改后复跑实测） |
| 8 | `node docs/00-governance/scripts/sdlc-gate.cjs trace --path docs/testing/rbac/role-feat-02-test-cases.md --junit .sdlc/evidence/TASK-ROLE-02-01-junit.xml` | 1 | 本任务覆盖的 16 条 TC（002/007/008/009/010/011/012/013/014/015/016/019/020/023/024/025）自动化标识均在 JUnit 存在且通过；缺失项仅为 TC-ROLE-02-001、003 至 006、017、018、021、022（15 个标识，归属 TASK-ROLE-02-02 后续实现），属本任务范围外实测结果 |
| 9 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/operations/rbac-integration-guide.md` | 2 | 非 22 类受管文档识别失败 GATE-ENV-UNRECOGNIZED；`lint --repo-root .` 退出码 1 仅该路径 LINT-TYPE-UNRECOGNIZED，见 §3 偏差 4；文档内容由 `IntegrationGuideContractTest` 实测通过 |
| 10 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-ROLE-02-01` | 待独立 Critic 通过后校验 | 由独立只读 Critic 审查通过并 `review submit` 后执行并校验计划/证据哈希/独立 Critic 记录与改动范围，结果以门禁实际输出为准 |

- **JUnit 证据**：`.sdlc/evidence/TASK-ROLE-02-01-junit.xml`（真实 Surefire 报告聚合，证据等级：实测；65 个 testsuite、376 个 testcase，0 failure/error/skipped；本任务 6 个测试类 37 个 testcase）。
- **代码与计划证据哈希**：evidence_hash 为 `sha256:30ec5a58d00b93d4827d44d3052c88a2fbf4277112232a2f21a0d9250efd44ea`（由 `review pack` 对当前交付物、计划 `.sdlc/plans/TASK-ROLE-02-01.json`、全部变更代码/测试文件与上述 JUnit XML 计算；审查后修改代码、JUnit 或计划会使证据哈希失效并须重新审查）。
- **独立 Critic 记录**：以 `.sdlc/reviews/` 中与当前 DELIVERY `target_hash` 绑定且 verdict=pass 的独立只读审查记录为准（由 `review pack` → 全新隔离 Critic 子会话 → `review submit --file docs/tasks/rbac/rbac-task-role-02-01-delivery.md` 生成，含真实 `critic_session.isolated`、`standards_checked`、`verification_runs` 与 `evidence_hash`）；未以自检替代独立审查，未在交付前预填通过结论。
- **证据等级说明**：第 1–9 项为实测（含红阶段失败与整改复跑）；第 10 项交付后由门禁实测；未执行项（性能压测、Playwright 端到端、渗透测试、真实浏览器/axe/读屏人工走查）已在 §4 标注未验证。

## 6. Agent 参与情况

- 本任务 CR-20270101-004、TASK v1.2、实现、测试、计划、JUnit 聚合、DELIVERY 与 task-list 更新均由 Agent 按用户确认的 CR 方向与计划执行；`sdlc-implement`、`sdlc-test-driven-development` 与 `sdlc-change-request` 技能已实际加载并执行。
- 前置 CR 与 TASK v1.2 经首轮独立 Critic（verdict=revise，1 major/3 minor）逐项整改并复检通过（verdict=pass，1 不影响交付的 minor 已按用户指示不追），`review submit` 记录于 `.sdlc/reviews/07ee2c7762538929.json` 与 `.sdlc/reviews/05f3747c3d57f07c.json`，CR 基线提交 `a4345c4`。
- TDD 执行：先编写后端单测/集成/契约测试与前端 forbidden 测试并实跑确认红灯（后端 testCompile 缺少新增类失败，前端缺少 forbidden 模块解析失败），再实现生产代码并修复编译/测试失败（`EffectiveDataScope.full()` 命名冲突、权限拒绝指标初始计数断言、`PermissionSnapshot.allows` 对空权限标识的默认拒绝），执行 `./backend/mvnw -q test`、`./backend/mvnw -q verify`、`pnpm --dir frontend test`、`pnpm --dir frontend build` 全部退出码 0；随后按真实 Surefire 报告聚合本任务独立 JUnit 并恢复历史证据。
- 人工输入：用户确认 CR-20270101-004 方向与实现计划，要求严格在 write_scope/doc_scope 内执行真实 TDD、真实证据与独立 Critic，不追复审 minor；业务口径与契约均来自已评审上游文档，Agent 未自行新增需求、未改动上游基线、未修改 platform/audit/router-index/layout/pom.xml/contracts/模板/门禁脚本/TASK §3 生成区或历史证据。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent | 初始交付：实现 TASK-ROLE-02-01 v1.2（IF-MENU-06 全量节点查询、IF-ROLE-09 至 13、权限拒绝指标、数据范围、P12 页面与路由模块、接入规范与契约测试），记录红/绿证据、偏差、遗留与验证记录 |
