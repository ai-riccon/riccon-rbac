---
template_version: v4.0
version: v1.1
title: 用户管理、系统初始化与敏感信息脱敏交付说明
任务包: TASK-USER-01-01
提交范围: backend/src/main/java/com/riccon/rbac/user/**、backend/src/main/java/com/riccon/rbac/role/api/**、backend/src/main/java/com/riccon/rbac/role/application/UserDataScopeApiService.java、backend/src/main/java/com/riccon/rbac/role/application/RoleAssignmentApiService.java、backend/src/main/java/com/riccon/rbac/auth/api/**、backend/src/main/java/com/riccon/rbac/auth/application/SessionInvalidationService.java、backend/src/main/java/com/riccon/rbac/auth/application/CredentialAdminService.java、backend/src/main/java/com/riccon/rbac/auth/domain/CredentialAdminRepository.java、backend/src/main/java/com/riccon/rbac/auth/infra/AuthCredentialAdmin*.java、backend/src/main/java/com/riccon/rbac/dept/api/DeptQueryApi.java、backend/src/main/java/com/riccon/rbac/dept/application/DeptQueryService.java、backend/src/test/java/com/riccon/rbac/user/**、backend/src/test/java/com/riccon/rbac/contract/Api002UserContractTest.java、backend/src/test/java/com/riccon/rbac/role/application/*.java、backend/src/test/java/com/riccon/rbac/auth/application/*Test.java、backend/src/test/java/com/riccon/rbac/dept/application/DeptQueryServiceNameLookupTest.java、frontend/src/api/user.ts、frontend/src/stores/user.ts、frontend/src/router/modules/user.ts、frontend/src/views/user/**、frontend/tests/unit/user/**、.sdlc/evidence/TASK-USER-01-01-junit.xml、docs/tasks/rbac/rbac-task-user-01-01-delivery.md、docs/tasks/rbac/task-list.md
---

# 用户管理、系统初始化与敏感信息脱敏交付说明

> 本文档由 Agent 生成，依据：TASK-USER-01-01 v1.2（docs/tasks/rbac/rbac-task-user-01-01-user-revised.md，CR-20270102-001 替代版本）、TD-RBAC-001 v1.8（docs/design/rbac/rbac-td-001-architecture-revised-v3.md）、FEAT-USER-01 v1.0、MOD-USER v1.0、API-RBAC-002 v1.1 与同目录 OpenAPI、DB-RBAC-001 v1.10、UIUX-RBAC-001 v1.4、CR-20270102-001 与已确认计划 `.sdlc/plans/TASK-USER-01-01.json`。
>
> 本版 v1.1 已按首轮 DELIVERY 独立 Critic 报告（`.sdlc/review-packs/TASK-USER-01-01-delivery-report.json`，10 major / 4 minor）逐项整改：文件规模拆分、审计快照按 DB-RBAC-001 v1.10 Q-DB-R-08 记录真实非凭据业务值、>1,000 部门集合按 DQ-05 分批/应用过滤、更新判定顺序与脱敏姓名保护、受控初始化部署入口、前端编辑姓名保护/部门角色降级/焦点管理/幂等重试/字段级错误/放弃确认/作用域样式/10 状态补齐。

## 1. 改动摘要

- **跨模块内部公开应用接口补齐（CR-20270102-001）**：
  - MOD-ROLE：新增 `role.api.DataScopeApi`/`EffectiveDataScopeInfo`（IF-ROLE-10 实时并集数据范围、IF-ROLE-11 按归属部门与归属用户判定，复用既有 `DataScopeEvaluator`，用户停用/不存在/无启用角色默认空范围）与 `role.api.RoleAssignmentApi`/`RoleAssignmentInfo`/`BuiltinRoleInfo`（IF-ROLE-16 批量未删除角色摘要查询；IF-ROLE-17 固定属性内置超级管理员角色 `超级管理员`/`SUPER_ADMIN`/启用/数据范围全部/`is_builtin=1`/说明为空，按未删除 `is_builtin=1` 唯一识别，属性不符/多条/名称或编码被其他未删除角色占用失败关闭，重复执行不新增不改写，复用既有 `RoleRepository.findActivePage(null, null, null, 0, 1000)`，未修改 role/domain/infra）；实现 `UserDataScopeApiService`、`RoleAssignmentApiService`。
  - MOD-AUTH：新增 `auth.api.SessionInvalidationApi`/`SessionInvalidationResult`（IF-AUTH-11 同事务将用户 ACTIVE 会话置 INVALIDATED，支持排除当前会话，事务提交后复用 `SessionCleanupService` 清理 Redis 活跃索引/重试/待补偿）与 `auth.api.CredentialAdminApi`（IF-AUTH-12 校验密码策略、BCrypt 散列、强制改密标记、清零失败计数/锁定、重置递增 version；IF-AUTH-13 物理删除 `auth_credential`）；新增 `CredentialAdminRepository`、`AuthCredentialAdminMapper`/`AuthCredentialAdminRepositoryImpl`、`CredentialAdminService`、`SessionInvalidationService`。
  - MOD-DEPT：扩展 `DeptQueryApi.findActiveDeptNames` 与 `DeptQueryService` 批量未删除部门名称查询。
- **MOD-USER 后端**：
  - 领域层 `UserError`（120001 至 120009）、`UserRuleException`、`UserEnableStatus`、`UserAccount`、`UserQueryCriteria`、`UserFieldMasker` 及仓储接口；基础设施层 `UserAccountMapper`/Repository（参数化显式列、无 SQL LIKE/函数，账号/姓名包含筛选按每批 200 键集扫描并在应用层匹配、超过 10,000 继续读取并 WARN；无包含筛选且部门集合 >1,000 时按每批 ≤1,000 互斥分支 `UNION ALL` 统一排序分页/COUNT，有包含筛选且部门集合 >1,000 时 SQL 不构造超限 `IN`、移除部门条件并由应用层按允许部门集合与自身范围内过滤；`logicalDelete` 覆盖 `login_account=''`、`real_name=''`、`dept_id=0`、`enable_status=2`、`delete_token=id` 并递增 version）、`UserRoleAdminMapper`/Repository（逻辑替换与删除清理）、`UserInitMarkerMapper`/Repository。
  - 应用层拆分与职责：`UserLifecycleService`（新增/编辑的幂等键白名单、权限与数据范围、乐观锁、初始超管保护、字段/角色/部门校验、凭证/会话协作与审计编排；编辑按 API-RBAC-002-04 固定顺序判定：权限含状态权限补查 → 目标存在性 → 数据范围 → version → 初始超管保护 → 字段/角色/部门，未修改的脱敏姓名保持真实姓名不变）、`UserSecurityLifecycleService`（启停/重置密码/删除的幂等、权限范围、保护规则、凭证/会话协作与审计）、`UserLifecycleSupport`（公共权限/角色校验、异常翻译、审计失败原因、当前时间、脱敏姓名保留与账号掩码助手）；`UserManagementQueryService`（权限/数据范围/部门子树/分页与脱敏装配）、`UserFullInfoService`（先独立事务审计成功再返回明文，最多 4 次尝试失败关闭 100008 + P1-ALERT）、`UserAuditLogger`（成功审计同事务、失败审计独立事务重试、完整信息安全审计独立事务；快照按 DB-RBAC-001 v1.10 Q-DB-R-08 写入真实非凭据业务值，密码/散列/验证码/令牌从不写入，审计查询/展示层脱敏留给 TASK-AUDIT-01-01）、`UserResponseAssembler`（响应默认脱敏且不含密码字段）、`SystemInitializationService`（IF-USER-09 以 `user_init_marker` 保证根部门/内置角色/初始超管/凭证仅首次创建）与受控部署入口 `SystemInitializationRunner`（仅 `riccon.user.system-initialization.enabled=true` 时启用，默认关闭；校验受控管理员配置完整，调用 IF-USER-09 并仅记录结果标识与 `initialized`，不记录密码明文；不暴露 HTTP/OpenAPI）。
  - 接口层 `UserController` 8 个 HTTP 接口（API-RBAC-002-01 至 08），`@RequiresPermission(AUTHENTICATED)` 后由服务层实时校验具体权限并写失败审计；`UserExceptionHandler` 映射 120001 至 120009 统一信封；请求/响应记录与 OpenAPI 字段一致。
  - 审计失败审计操作类型口径：审计枚举仅有 1 至 13（含 VIEW_FULL_INFO=12），无通用查询类型；列表/详情失败审计使用 `operationType=12`（VIEW_FULL_INFO）并写 `failureReason=无操作权限`，写操作使用各自操作类型；该口径在 §3 偏差 2 登记。
- **前端 P03**（全部组件/组合函数拆分至规范上限内，全部组件样式采用 scoped 外链 SCSS 且无全局裸元素污染）：
  - `frontend/src/api/user.ts`（Zod 边界校验、camelCase 直通、写请求 `Idempotency-Key`/`Idempotent-Replay`、删除 data=null、full-info 不发送幂等键）、`stores/user.ts`（筛选分页、403 状态、网络失败保留同幂等键重试与行版本刷新）、`router/modules/user.ts`（`/users`、requiresAuth、`sys:user:list`）。
  - `UserManagementPage.vue` 组合 `UserFilterBar.vue`、`UserTable.vue`、`UserFormDrawer.vue`、`UserFormFields.vue`、`UserConfirmDialog.vue`、`UserResetPasswordDialog.vue`、`UserFullInfoDialog.vue`、`UserDiscardDialog.vue`；组合函数 `useUserManagement.ts`（列表/筛选/分页/权限/依赖选项）、`useUserActions.ts`（新增/编辑/启停/重置/删除/完整信息/重试/字段错误状态）、`useUserForm.ts`（弹窗/抽屉焦点捕获、打开聚焦、默认焦点取消、Tab 圈定、Esc 关闭、关闭后焦点返回触发元素）、`useUserReferenceOptions.ts`、`userFormat.ts`；样式 `styles/UserManagementPage.scss`、`UserFilterBar.scss`、`UserTable.scss`、`UserFormDrawer.scss`、`UserFormFields.scss`、`UserConfirmDialog.scss`、`UserFullInfoDialog.scss`。
  - 功能完整：页面 10 状态（初始「正在校验会话并加载权限…」、加载、空/筛选空、部分依赖失败、整页失败含「返回上一个可用页面」、403 含返回/退出、只读、受保护行禁用原因、长文本换行、分页）；脱敏展示、部门含下级筛选与状态筛选、已选条件 chips/清除/排序说明；新增加载部门树与启用角色全量（权限缺失/失败降级、角色失败局部重试）；编辑模式保留并原样提交当前 deptId/roleIds、脱敏姓名默认值提示与服务端保留；服务端 120001/120006/120007/120008/120009/110008/110009/110010 按字段展示（`aria-invalid`/`aria-describedby`）并保留输入；未保存修改触发放弃确认；停用/删除确认默认焦点取消；重置密码弹窗字段错误与默认焦点取消；完整信息 100003/100008 文案且失败不展示明文、404 刷新列表；全部写操作网络失败展示重试入口并调用 `retryPendingWrite` 复用原 Idempotency-Key；表格/抽屉/弹窗键盘与焦点管理、响应式与 `--ric-*` 令牌样式。
- **测试与证据**：后端新增 64 个 JUnit 用例（`UserApiIT` 37 个用例覆盖 TC-USER-01-001 至 038 对应接口/集成方法，按文件上限拆分为 `AbstractUserApiIT` 基类与 `UserApiIT` 并以 `UserApiIT` 类名报告；`Api002UserContractTest#openapiMatchesApiDoc`；role/auth/dept 同包纯单元测试 5 个文件；user 域/应用单元测试 3 个文件；`UserInternalApiIT` 3 个用例覆盖 >1,000 部门非包含/包含路径、更新判定顺序/脱敏姓名保留、受控初始化入口默认关闭；`SystemInitializationRunnerTest` 2 个单元测试）；前端 7 个 Vitest 文件 24 个用例（首轮 Critic 后新增 10 个用例）；后端全量 77 suites/440 tests 全部通过，前端 52 文件/298 用例全部通过；JUnit 证据 `.sdlc/evidence/TASK-USER-01-01-junit.xml`（真实 Surefire 报告聚合，77 suites/440 testcases，0 failure/error/skipped）。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 上游依据、证据分级、改动清单、禁止事项 | 符合 | CR-20270102-001、TD-RBAC-001 v1.8、TASK-USER-01-01 v1.2 已通过门禁与独立 Critic（`.sdlc/reviews/1f83833c3afcee40.json`、`ac0290807023b6c8.json`、`d3aa3d4aafdfc82a.json`）；改动均在 TASK write_scope/doc_scope 内；先写失败测试并实跑红灯再实现；未修改模板/契约/门禁脚本/TASK §3 生成区/历史证据；首轮 DELIVERY Critic 10 major/4 minor 已逐项整改并以代码、测试、DELIVERY 证据闭环 |
| Java 后端编码规范 2、4、7、9、11、12 章 | DDD 分层、依赖方向、事务、异常、单元测试、幂等 | 符合（查询失败审计操作类型见 §3 偏差 2；计划外拆分文件见 §3 偏差 4–5） | 跨模块仅依赖各模块 `api` 包；`ModuleBoundaryArchTest`/`RoleModuleBoundaryArchTest` 通过；实测改动 Java 文件均 ≤500 行、单方法 ≤80 行、嵌套 ≤4 层（`UserLifecycleService` 275 行、`UserSecurityLifecycleService` 294 行、`UserLifecycleSupport` 99 行、`UserApiIT` 322 行、`AbstractUserApiIT` 485 行、`AbstractUserIntegrationTest` 357 行）；SQL 参数化/显式列/无 LIKE/无 SELECT *；业务与成功审计同事务、失败审计独立事务、full-info 审计独立事务 4 次尝试失败关闭；同包 Mockito 纯单元测试与 `user/**` Testcontainers 集成测试分离 |
| 测试规范 3–7、11 章 | 分层测试、数据隔离、真实 JUnit 证据、断言具体值 | 符合（性能压测/Playwright 未执行见 §4） | 红阶段：`./backend/mvnw -q test` 退出码 1（缺少新增类编译失败）、`pnpm --dir frontend test` 退出码 1（缺少 user 模块解析失败）；绿阶段后端 77 suites/440 tests、前端 52 文件/298 用例全部通过；断言精确 HTTP 状态/业务码/message/data=null/字段值、数据库行与审计真实非凭据业务值（不含密码/散列）；JUnit 证据与真实 Surefire 报告逐一聚合一致 |
| 前端编码规范 2–13 章 | 组件规模、状态、Zod 边界、样式令牌、可访问性、组件测试 | 符合（真实浏览器/axe 未执行见 §4） | 实测 Vue 组件均 ≤300 行（`UserManagementPage.vue` 263 行、`UserFormDrawer.vue` 227 行、`UserFormFields.vue` 183 行、`UserTable.vue` 154 行、`UserFilterBar.vue` 101 行、`UserDialogs` 等均更小），非组件源文件均 ≤500 行（`useUserActions.ts` 412 行、`useUserManagement.ts` 193 行、`api/user.ts` 358 行）；全部组件样式使用 scoped 标记与 lang=scss、src 外链文件，无 script 全局 import 与无作用域裸元素选择器；`user.ts` 使用 Zod 解析响应并保留错误码；语义化标题/标签/按钮、role=alert/status、aria-busy/aria-describedby/aria-invalid；焦点管理、重试、字段错误、放弃确认均有 Vitest 断言；`pnpm --dir frontend build` 退出码 0 |
| MySQL 数据库设计规范 2–9 章 | 既有表读写、参数化 SQL、逻辑删除、批量限制 | 符合 | 未修改 DDL/迁移；`user_account` 逻辑删除覆盖登录账号/姓名/部门/`enable_status=2`/`delete_token=id`/删除标记并递增 version；`user_role` 删除置 0 并逻辑删除；`auth_credential` 物理删除；所有集合条件 ≤1,000（role IN 批 500；用户部门集合 ≤1,000 单查询，>1,000 无包含筛选按 ≤1,000 互斥批次 `UNION ALL` 统一排序分页/COUNT，>1,000 有包含筛选移除超限 IN 并在应用层过滤）；包含筛选不在 SQL 使用 LIKE/函数；`UserInternalApiIT` 覆盖 1,001 个部门集合的真实数据库边界 |
| 安全开发规范 2.1–2.3、2.5、3.1–3.5、4.1/4.4、5.1/5.4、7.1/7.4、9.1/9.2 | 认证授权、数据归属、脱敏、凭据、日志与审计 | 符合（审计真实值/展示层脱敏口径冲突见 §3 偏差 3；渗透测试未执行见 §4） | 身份仅取认证上下文；服务层逐端点实时权限校验并记录失败审计；数据范围判定默认拒绝；列表/详情默认脱敏；审计快照按 DB-RBAC-001 v1.10 记录真实非凭据业务值且从不写入密码/散列/验证码/令牌；完整信息仅经 `sys:sensitive-data:view` 且先审计后返回；密码仅 BCrypt 散列且不出现在响应/日志/审计/幂等快照；受控初始化入口默认关闭且不记录密码；日志失败告警 `[P1-ALERT]` |
| API/DB/UIUX 契约（任务上下文投影） | API-RBAC-002 v1.1、DB-RBAC-001 v1.10、UIUX-RBAC-001 v1.4 P03 | 符合（测试用例旧脱敏断言冲突见 §3 偏差 3；查询失败审计类型见 §3 偏差 2） | 8 个接口路径/方法/权限/错误码/幂等指纹白名单/响应字段与 OpenAPI 3.1 一致（`Api002UserContractTest#openapiMatchesApiDoc` 通过）；编辑固定判定顺序与脱敏姓名保护有集成测试；P03 页面/抽屉/弹窗/10 状态/焦点/字段错误/重试/放弃确认/作用域样式按 TASK §3 投影与 UIUX 实现并有 Vitest 断言 |
| 上游门禁与上下文 | `docpack verify --task TASK-USER-01-01`、`lint`、`trace`、`change impact`、G3/G4 | 符合 | 文档基线提交 `456fcce`；TASK 生成区 63.3KB ≤64KB，`coverage.complete=true`，无超限 warning；CR/TD/TASK/task-list lint exit 0；G3/G4 exit 0；首轮 Critic 后全部改动仍在写域与登记的计划外文件清单内 |

## 3. 偏差与处理

1. **JUnit 证据聚合与历史证据保护（backend/pom.xml 不在 write_scope）**：原因：`backend/pom.xml` 的 maven-antrun 目标硬编码输出 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`，本任务不得修改构建配置。处理：未修改 pom.xml；执行 `./backend/mvnw -q test` 与 `./backend/mvnw -q verify` 后，以等价聚合逻辑从真实 `backend/target/surefire-reports/TEST-*.xml` 聚合生成 `.sdlc/evidence/TASK-USER-01-01-junit.xml`（保留全部 testsuite/testcase，不虚构/改写），并 `git checkout -- .sdlc/evidence/TASK-AUTH-01-01-junit.xml` 恢复历史证据；验证：JUnit XML 77 suites/440 testcases，0 failure/error/skipped；回滚：删除本任务 XML 后重新执行测试与聚合。
2. **用户查询失败审计操作类型口径**：原因：`audit_operation_log.operation_type` 枚举为 1 至 13，无通用查询类型；AC-USER-01-17/TC-019 要求无权限查询用户列表/详情也记录失败审计。处理：列表/详情权限拒绝失败审计使用 `operationType=12`（VIEW_FULL_INFO，最接近查看类操作）并写 `failureReason=无操作权限`，不改变成功查询不写审计、完整信息成功/失败使用 12 的既有口径；影响：审计查询中无权限列表/详情失败会归类至“查看完整信息”操作类型，需在 G6/审计查询任务按需确认是否扩展枚举（需上游 CR）；验证：`UserApiIT#userOperationsForbiddenWithoutPermission` 断言失败审计存在；回滚：停用列表/详情失败审计调用并调整 TC-019 预期（不推荐）。
3. **审计快照写入真实业务值与测试用例旧脱敏断言的上游冲突**：原因：DB-RBAC-001 v1.10（Q-DB-R-08）明确撤回写入前掩码方案，要求审计快照 `target_name`（用户对象）、`change_before`、`change_after`、`extra_info` 记录真实非凭据业务值，姓名/登录账号默认在审计查询/详情展示层脱敏，密码/密码散列/验证码/令牌严禁写入；而现行测试用例文档 `docs/testing/rbac/user-feat-01-test-cases.md`（v1.9）中 TC-USER-01-003/009/016 的旧标题/断言仍含“记录脱敏审计”/脱敏快照值。处理：实现按更高优先级的当前 DB-RBAC-001 v1.10 执行，`UserAuditLogger.snapshot`/`targetName` 及删除前值审计记录真实非凭据业务值（不写入密码/散列/令牌）；列表/详情响应仍由 `UserResponseAssembler` 默认脱敏；`UserApiIT` 保留原 TC 自动化测试标识不变（`AbstractUserApiIT` 继承执行，JUnit 报告类名仍为 `com.riccon.rbac.user.UserApiIT`，trace 38 条 TC 全部可解析通过），但 TC-003 断言创建审计含 `测试用户甲`/`test_user_003`、TC-009 断言变更前后含 `张三`/`李四`、TC-016 断言删除前值含 `targetuser016`/`目标十六` 及删除行已清空且 `enable_status=2`；`UserAuditLoggerTest` 断言快照保留真实值且不含密码键；影响：审计查询/详情展示层脱敏需由 TASK-AUDIT-01-01 落实，TC-USER-01-003/009/016 的用例文档标题/期望需在 G6 通过 CR/测试文档更新对齐；未修改 TASK/TD/DB/TC 文档；验证：`./backend/mvnw -q test` 与 `./backend/mvnw -q verify` 全绿；回滚：若上游经 CR 改回写入前掩码，恢复 `UserAuditLogger` 掩码并同步调整测试与 DB 文档，不推荐。
4. **计划外补充实现文件（文件规模拆分、公共助手与测试组织）**：原因：为满足 Java 后端编码规范 4.5（单文件 ≤500 行、单方法 ≤80 行、嵌套 ≤4 层）、前端编码规范 2.2（组件 ≤300 行、其他源文件 ≤500 行）及首轮 Critic 文件规模/测试可维护性要求，在不修改计划 JSON 与 TASK 的前提下新增以下文件（全部位于 TASK write_scope 内）：`backend/src/main/java/com/riccon/rbac/user/application/UserLifecycleSupport.java`（`UserLifecycleService` 公共校验/异常翻译/审计助手）、`backend/src/main/java/com/riccon/rbac/user/application/UserSecurityLifecycleService.java`（启停/重置密码/删除从 `UserLifecycleService` 拆分）、`backend/src/main/java/com/riccon/rbac/user/application/SystemInitializationRunner.java`（受控部署初始化入口，见偏差 5）、`backend/src/test/java/com/riccon/rbac/user/AbstractUserApiIT.java`（`UserApiIT` 继承基类，JUnit 仍以 `UserApiIT` 类名报告 37 个用例且 TC 标识不变）、`backend/src/test/java/com/riccon/rbac/user/application/SystemInitializationRunnerTest.java`（受控入口单元测试）、`frontend/src/views/user/useUserActions.ts`（写操作/弹窗/重试状态从 `useUserManagement.ts` 拆分）、`frontend/src/views/user/styles/UserFormFields.scss`（`UserFormFields.vue` 作用域样式，避免子组件 fragment 与父级作用域样式泄漏）。处理：所有其他计划文件均已实现，无计划文件遗漏；上述 7 个文件已在本偏差逐一路径登记以供 G5 `TASK-PLAN-MISMATCH` 核验；回滚：可按需将助手/测试/样式合并回原文件（会超行数上限，不推荐）。
5. **受控系统初始化部署入口（IF-USER-09）**：原因：首轮 Critic 指出 IF-USER-09 仅有内部 Spring Bean、全新部署无可操作执行入口。处理：新增 `SystemInitializationRunner`（`ApplicationRunner`，`@ConditionalOnProperty(name="riccon.user.system-initialization.enabled", havingValue="true")` 默认关闭），要求部署通过受控配置/环境变量提供 `riccon.user.system-initialization.root-dept-name`、`admin-login-account`、`admin-real-name`、`admin-initial-password`，缺失管理员账号/姓名/初始密码时阻断启动；成功仅记录 `rootDeptId`/`builtinRoleId`/`adminUserId`/`initialized`，不记录密码明文；未暴露 HTTP/OpenAPI；未修改 `application.yml`/部署脚本（不在 write_scope）。验证：`SystemInitializationRunnerTest` 验证调用 IF-USER-09 与日志不含密码、缺配置阻断；`UserInternalApiIT#controlledInitializationRunnerIsDisabledByDefaultAndGuardedByProperty` 在真实 Spring 上下文断言默认无 Bean 且条件属性为 `riccon.user.system-initialization.enabled=true`；部署流水线/运维文档配置登记与真实部署执行验证因无部署文件写域遗留至 §4 由部署/运维任务承接。
6. **非阻断 minor 登记**：CR/TD/TASK 独立 Critic 审查遗留的非阻断 minor（归档目录沿用 `docs/.archive/20270101/`、API-RBAC-003/005 内部接口摘要未改仅引用 TD v1.8 §7 详细语义、IF-ROLE-17 `findActivePage` 1000 条边界说明、TASK §2 对 TD 引用说明）按用户要求不再开启新审查周期，在本节与 §4 登记。

## 4. 遗留清单

- **后续任务范围**：AC-USER-01-01 至 20 已标记开发完成；测试状态按 task-list 仍为未测试，TR/BUG 属 G6 阶段；TASK-ROLE-02-02 承接 P03 导航/按钮接线与受保护操作联动；TASK-AUTH-02-02 承接密码有效期/强制改密界面闭环；TASK-AUDIT-01-01 承接审计查询界面、审计查询/详情展示层脱敏与失败审计展示口径核对，并处理 TC-USER-01-003/009/016 旧脱敏断言与 DB-RBAC-001 v1.10 的测试用例文档对齐（经 CR/G6）。
- **部署配置承接**：`SystemInitializationRunner` 的受控配置/环境变量注入与全新环境首次初始化执行验证需在部署配置或运维任务中落地（本任务写域不含 `application.yml`/部署脚本）；默认关闭保证不改变既有启动行为。
- **未执行验证**：Playwright 端到端、真实浏览器/axe/读屏可访问性人工走查、1,000 项角色/部门或 10,000 用户性能压测、渗透测试均未执行（allowed_commands 仅含 Maven 与 pnpm 测试构建命令）；Vitest 已覆盖弹窗/抽屉焦点默认位置、Tab 圈定、Esc 关闭与焦点返回、字段级错误、网络失败同幂等键重试、放弃确认与 10 状态关键文案；按安全/测试规范遗留至 G6 或在对应任务关闭条件中记录。
- **非阻断 minor**：归档目录批次差异与 API-RBAC-003/005 内部接口摘要同步问题见 §3 偏差 6；不阻断本任务正确性与交付。
- **验收状态**：本轮未写 TR/未修改测试用例状态文档；最终 G5 门禁与独立 Critic 审查记录以 `.sdlc/reviews/` 与门禁实际输出为准；DELIVERY 提交后不再修改。

## 5. 验证记录

> 以下命令均在仓库根目录执行，退出码为真实退出码；JUnit XML 由真实 Surefire 报告聚合。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack verify --task TASK-USER-01-01` | 0 | 生成区 63.3KB ≤64KB，`coverage.complete=true`，无 warning |
| 2 | `./backend/mvnw -q test`（红阶段） | 1 | 新增测试先实跑失败：缺少 Role/Auth/Dept 内部公开接口与 User 模块类导致 testCompile 失败（红证据） |
| 3 | `./backend/mvnw -q test` | 0 | 全量后端测试通过；77 suites / 440 testcases（本任务新增 64 个用例；首轮 Critic 后新增 5 个用例），0 failure/error/skipped |
| 4 | `./backend/mvnw -q verify` | 0 | 完整构建、测试与打包通过；Surefire 77 suites/440 testcases，0 failure/error/skipped |
| 5 | `pnpm --dir frontend test`（红阶段） | 1 | 新增 user 单元测试先实跑失败：缺少 `@/stores/user`、`@/router/modules/user`、`@/views/user/*` 模块解析失败 |
| 6 | `pnpm --dir frontend test` | 0 | 52 个测试文件、298 个用例全部通过（本任务新增 7 文件 24 用例；首轮 Critic 后新增 10 个用例） |
| 7 | `pnpm --dir frontend build` | 0 | `vue-tsc --noEmit` 与 Vite 生产构建通过 |
| 8 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/rbac-task-user-01-01-delivery.md --junit .sdlc/evidence/TASK-USER-01-01-junit.xml` | 0 | DELIVERY 与 JUnit 证据结构校验零 error zero warning |
| 9 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/task-list.md --junit .sdlc/evidence/TASK-USER-01-01-junit.xml` | 0 | 任务清单结构与一致性校验零 error zero warning |
| 10 | `node docs/00-governance/scripts/sdlc-gate.cjs trace --repo-root . --junit .sdlc/evidence/TASK-USER-01-01-junit.xml` | 1 | 本任务 38 条 TC 绑定标识均存在于 JUnit 且通过（`user-feat-01-test-cases.md` 0 条 finding）；剩余 125 条 TRACE-COVERAGE-JUNIT 均为其他未交付任务（AUDIT/CONFIG/AUTH-02-02/ROLE-02-02/DEPT 等）的 TC 标识，属范围外，待对应任务交付后清零 |
| 11 | `git diff --exit-code -- .sdlc/evidence/TASK-AUTH-01-01-junit.xml backend/pom.xml` | 0 | 退出码 0，无差异；历史 TASK-AUTH-01-01 JUnit 证据未被覆盖、`backend/pom.xml` 未被修改，与 §3 偏差 1 一致 |
| 12 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-USER-01-01` | 待独立 Critic 通过后实测 | 在提交绑定当前 `evidence_hash` 的独立 Critic pass 记录后执行，以门禁实际输出为准（不修改本文档） |

- **JUnit 证据**：`.sdlc/evidence/TASK-USER-01-01-junit.xml`（真实 Surefire 报告聚合，77 个 testsuite、440 个 testcase，0 failure/error/skipped；本任务新增 64 个用例，覆盖 38 条映射 TC 与内部公开接口；`UserApiIT` 37 个用例含从 `AbstractUserApiIT` 继承的用例且报告类名保持 `com.riccon.rbac.user.UserApiIT`）。
- **前端测试证据**：`frontend` Vitest 52 文件 298 用例全部通过（本任务新增 7 文件 24 用例；首轮 Critic 后新增 10 个用例）。
- **证据等级说明**：第 1–11 项为实测（含红阶段失败与绿阶段通过）；第 12 项在独立 Critic 通过后由门禁实测；未执行项已在 §4 标注未验证。

## 6. Agent 参与情况

- 本任务 CR-20270102-001、TD-RBAC-001 v1.8、TASK-USER-01-01 v1.2、实现计划、后端/前端实现、测试、JUnit 聚合、DELIVERY 与 task-list 更新均由 Agent 按用户确认后的计划执行；已加载并执行 `sdlc-test-driven-development`。
- 独立 Critic 已完成 CR/TD/TASK 审查：TD-RBAC-001 v1.8 pass（`.sdlc/reviews/ac0290807023b6c8.json`）、CR-20270102-001 复检 pass（`.sdlc/reviews/1f83833c3afcee40.json`）、TASK-USER-01-01 v1.2 复检 pass（`.sdlc/reviews/d3aa3d4aafdfc82a.json`）；DELIVERY 首轮独立 Critic `revise`（`.sdlc/review-packs/TASK-USER-01-01-delivery-report.json`，10 major/4 minor）已逐项整改；复检 pass 记录以 `.sdlc/reviews/` 中绑定当前 `evidence_hash` 的记录为准。
- 人工输入：用户确认 CR/TD/TASK 整改基线通过后选择“确认计划并开始实现”，要求严格在 TASK v1.2 write_scope/doc_scope 内执行 TDD 红→绿→重构、真实证据聚合、DELIVERY/task-list 更新与 G5/独立 Critic；业务口径与契约均来自上游文档，未自行发明未登记规则，未修改模板/契约/门禁脚本/TASK §3 生成区/历史证据。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent | 初始交付：跨模块内部公开接口补齐、MOD-USER 8 接口与初始化/脱敏、P03 前端、59 个后端新用例与 14 个前端新用例、JUnit 证据与偏差登记 |
| v1.1 | 2027-01-02 | Agent | 首轮 DELIVERY 独立 Critic 整改：按文件规模拆分服务/测试/前端组件与组合函数、审计快照按 DB v1.10 记录真实非凭据业务值并登记 TC 冲突、>1,000 部门集合按 DQ-05 分批与应用过滤、编辑固定判定顺序与脱敏姓名保护、受控初始化部署入口、前端焦点/字段错误/幂等重试/放弃确认/部门角色降级/作用域样式/10 状态补齐；新增 5 后端与 10 前端测试，JUnit 更新为 77 suites/440 testcases、前端 52 文件/298 用例 |
