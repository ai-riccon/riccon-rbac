---
template_version: v4.0
version: v1.1
title: 部门删除引用约束与用户角色联动交付说明
任务包: TASK-DEPT-01-02
提交范围: backend/src/main/java/com/riccon/rbac/dept/application/DeptManagementService.java, backend/src/main/java/com/riccon/rbac/user/api/DeptUserQueryApi.java, backend/src/main/java/com/riccon/rbac/user/application/DeptUserQueryService.java, backend/src/main/java/com/riccon/rbac/user/infra/DeptUserQueryMapper.java, backend/src/main/java/com/riccon/rbac/role/api/DeptDataScopeReferenceApi.java, backend/src/main/java/com/riccon/rbac/role/application/DeptDataScopeReferenceService.java, backend/src/main/java/com/riccon/rbac/role/domain/DeptDataScopeReferenceRepository.java, backend/src/main/java/com/riccon/rbac/role/infra/DeptDataScopeReferenceMapper.java, backend/src/main/java/com/riccon/rbac/role/infra/DeptDataScopeReferenceRepositoryImpl.java, backend/src/test/java/com/riccon/rbac/dept/DeptApiIT.java, backend/src/test/java/com/riccon/rbac/dept/DeptDeleteReferenceIT.java, backend/src/test/java/com/riccon/rbac/dept/DeptDeleteReferenceTestSupport.java, backend/src/test/java/com/riccon/rbac/dept/DeptManagementServiceTest.java, backend/src/test/java/com/riccon/rbac/user/application/DeptUserQueryServiceTest.java, backend/src/test/java/com/riccon/rbac/role/application/DeptDataScopeReferenceServiceTest.java, docs/tasks/rbac/rbac-task-dept-01-02-delivery.md, docs/tasks/rbac/task-list.md
---

# 部门删除引用约束与用户角色联动交付说明

> 本文档由 Agent 生成，依据：TASK-DEPT-01-02 v1.3（docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs-revised.md，CR-20270102-002）、FEAT-DEPT-01 v1.0、MOD-DEPT v1.0、TD-RBAC-001 v1.8、ADR-0007 v1.3、API-RBAC-002 v1.1、API-RBAC-003 v1.1、API-RBAC-005 v1.1、DB-RBAC-001 v1.10、UIUX-RBAC-001 v1.4 及适用编码、接口、数据库、安全与测试规范。

## 1. 改动摘要

- **MOD-USER IF-USER-11（部门归属用户校验）**：新增 `backend/src/main/java/com/riccon/rbac/user/api/DeptUserQueryApi.java`（`boolean existsActiveUserByDeptId(long deptId)`）、`user/application/DeptUserQueryService.java`（`@Service`，`@Transactional(readOnly = true)`，部门标识非正返回 `false`，否则按 Mapper 计数大于 0 判定）与 `user/infra/DeptUserQueryMapper.java`（参数化 `SELECT COUNT(*) FROM user_account WHERE dept_id = #{deptId} AND is_deleted = 0`，仅访问 `user_account`）；仅过滤 `is_deleted = 0`，停用但未删除用户仍计为部门归属用户，逻辑删除用户不阻塞删除。
- **MOD-ROLE IF-ROLE-14（部门被角色自定义数据范围引用校验）**：新增 `role/api/DeptDataScopeReferenceApi.java`（`boolean existsActiveReferenceByDeptId(long deptId)`）、`role/application/DeptDataScopeReferenceService.java`（`@Service`，`@Transactional(readOnly = true)`，部门标识非正返回 `false`）、`role/domain/DeptDataScopeReferenceRepository.java`（应用层仅依赖领域仓储接口，不依赖 `role/infra`）、`role/infra/DeptDataScopeReferenceMapper.java`（参数化 `SELECT COUNT(*) FROM role_data_scope_dept WHERE dept_id = #{deptId} AND is_deleted = 0`，仅访问 `role_data_scope_dept`）与 `role/infra/DeptDataScopeReferenceRepositoryImpl.java`；不按角色启用状态过滤，任何未删除角色记录的未删除自定义数据范围引用均拒绝删除，逻辑删除引用不阻塞删除。
- **部门删除引用约束接入（API-RBAC-005-04）**：`dept/application/DeptManagementService.java` 构造器注入 `DeptUserQueryApi` 与 `DeptDataScopeReferenceApi`；在既有 `executeDelete` 中保留 `DeptTree.validateDelete`（根部门 150004、存在下级部门 150006），其后依次调用 IF-USER-11（存在归属用户抛 `DeptRuleException(DeptError.USERS_EXIST)` 映射 150007）与 IF-ROLE-14（存在数据范围引用抛 `DeptRuleException(DeptError.ROLE_DATA_SCOPE_REFERENCED)` 映射 150008）；校验与逻辑删除仍处于 `IdempotencyService` 同一本地事务并受根部门行锁串行化，任何拒绝/异常回滚且部门保留，失败经 `deleteDept` catch 走既有 `DeptAuditLogger` 独立 REQUIRES_NEW 事务最多重试 3 次记录失败操作审计（含失败原因、操作者、来源地址、模块/对象/结果字段）。跨模块仅调用公开 `api` 接口，未直接读写他模块表。
- **前端 P06 核对（未改动）**：核对既有 `frontend/src/views/dept/**`、`frontend/src/api/dept.ts` 与 `frontend/src/stores/dept.ts` 已实现删除二次确认（标题/正文/取消默认焦点/Esc/提交禁用与 aria-busy）、根部门与存在下级部门禁用原因、150007「存在关联用户，不可删除」与 150008「被角色数据范围引用，不可删除」页内持久提示（`role="alert"`）、列表保持不变与重放/网络重试逻辑；既有前端测试已覆盖上述用例，本次未修改前端文件，回归测试与构建通过。
- **自动化测试与 TDD 证据**：先写失败测试并实跑红灯（`./backend/mvnw -q test` 退出码 1，因缺少 `DeptUserQueryApi`/`DeptDataScopeReferenceApi`/`DeptDataScopeReferenceRepository`/`DeptUserQueryService`/`DeptDataScopeReferenceService`/`DeptUserQueryMapper` 编译失败，日志 `.sdlc/review-packs/TASK-DEPT-01-02-red.log`）；实现后全绿：新增同包单元测试 `user/application/DeptUserQueryServiceTest.java`（4 用例：存在/不存在/0/负数部门标识且非正不调用 Mapper）与 `role/application/DeptDataScopeReferenceServiceTest.java`（4 用例：存在/不存在/0/负数且非正不调用仓储）；更新 `dept/DeptManagementServiceTest.java`（9 用例，新增 150007/150008 拒绝、不逻辑删除、失败审计原因、150006 先于引用校验且不调用跨模块接口）；`dept/DeptApiIT.java` 新增 TC-DEPT-01-010 `deleteDeptWithUsersRejected` 与 TC-DEPT-01-011 `deleteDeptUsedByDataScopeRejected`（真实写入 `user_account.dept_id`/`role_data_scope_dept`，断言 409、错误码、message、data=null、部门保留、失败审计字段完整），保留 TC-DEPT-01-009 `deleteDeptWithChildrenRejected` 与 TC-DEPT-01-012 `deleteUnusedDeptSucceedsAndAudits` 回归；新增 `dept/DeptDeleteReferenceIT.java`（4 边界用例：停用未删除用户仍 150007、逻辑删除用户允许删除、停用角色未删除引用仍 150008、逻辑删除引用允许删除）与 `dept/DeptDeleteReferenceTestSupport.java` 测试夹具；整体后端 `83 suites / 496 testcases` 全部通过（0 failure/error/skipped），前端 `61 files / 353 tests` 通过、生产构建通过。
- **证据与文档**：基于真实 `backend/target/surefire-reports/TEST-*.xml` 等价聚合 `.sdlc/evidence/TASK-DEPT-01-02-junit.xml`（83 suites、496 testcases，0 failure/error/skipped；未修改 `backend/pom.xml`，未改写历史 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml` 基线，详见 §3 偏差 1）；更新 `docs/tasks/rbac/task-list.md`（v3.2：AC-DEPT-01-07 开发完成、FEAT-DEPT-01 14/14 开发 AC、TASK-DEPT-01-02 索引交付说明与证据、差异与变更记录）；CR-20270102-002 与替代 TASK/归档/审查记录已先作为独立基线提交 `e910ba7`，实现代码与计划未混入该基线提交。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 输入边界、上游依据、证据分级、改动清单、禁止事项 | 符合 | 先完成 CR-20270102-002 与 TASK-DEPT-01-02 v1.3 门禁及独立 Critic 后单独提交基线 `e910ba7`；计划 `.sdlc/plans/TASK-DEPT-01-02.json` 经用户确认并写入 `.sdlc/active-task.json`；实际改动均在 TASK `write_scope`/`doc_scope` 与计划覆盖内（计划增补 2 个测试文件见 §3 偏差 3），未修改模板/契约/门禁/TASK §3 生成区；DELIVERY 独立 Critic 结果以 `.sdlc/reviews/` 当前 `target_hash` 通过记录为准 |
| Java 后端编码规范 2、4–12 章 | DDD 分层与依赖方向、命名、参数化数据访问、事务边界与异常、代码注释、单元测试与文件规模 | 部分偏离（用户只读查询 application→infra Mapper 沿用既有模式见 §3 偏差 2；其余符合） | `user.api.DeptUserQueryApi`/`role.api.DeptDataScopeReferenceApi` 为公开应用接口；`role/application` 仅依赖 `role/domain` 仓储接口，`role/infra` 实现仓储并访问自有表；`user/application.DeptUserQueryService` 沿用既有 `UserRoleQueryService` 直接注入只读 Mapper 项目约定（TASK CR 指定最小路径）；`DeptManagementService` 保留领域规则校验并仅编排公开接口调用；两个新服务 `@Transactional(readOnly = true)` 参与删除本地事务，失败抛带错误码业务类型 `DeptRuleException`/`DeptOperationException`，失败审计复用现有 `PROPAGATION_REQUIRES_NEW` 并注释原因；全部 SQL `#{}` 参数绑定、显式 `COUNT(*)`、单表无 `SELECT *`、无循环查询；类/方法/仓储/Mapper 均含中文 Javadoc；新增生产文件均 ≤500 行、`DeptManagementService` 物理行数 490 行、`DeptApiIT` 物理行数 498 行（均 ≤500；`Measure-Object -Line` 非空行口径为 463/496 行）；`./backend/mvnw -q test` 退出码 0（83 suites/496 testcases，0 failure/error/skipped），`./backend/mvnw -q verify` 退出码 0 |
| 前端编码规范 2–13 章 | 组件/状态/API/可访问性/测试 | 符合（本任务未改动前端代码） | 核对既有 P06 代码与 `frontend/tests/unit/dept/DeptManagementDelete.spec.ts`、`deptFormat.spec.ts` 已覆盖删除确认、禁用原因、150007/150008 持久提示与重试复用幂等键；`pnpm --dir frontend test` 退出码 0（61 files/353 tests 全通过）、`pnpm --dir frontend build` 退出码 0 |
| 安全开发规范 2.1/2.2/2.3、3.2/3.4/3.5、4.1/4.4、9.1/9.2 | 认证与授权、数据归属、数据保护、凭据、Agent 安全约束 | 符合（未执行渗透测试见 §4） | 对外 HTTP 接口仍由既有 `DeptController` + `@RequiresPermission`（`sys:dept:delete` 等）与 `AuthorizationInterceptor` 服务端实时鉴权；新增 IF-USER-11/IF-ROLE-14 为进程内公开应用接口，不暴露 HTTP/OpenAPI；跨模块仅经公开 `api` 包，无跨模块 SQL/表直读；SQL 参数化；审计仅记录操作事实与失败原因，不含凭据、令牌或密码；未新增依赖或凭据；无权限/未认证拒绝仍由既有链路返回且不改变部门数据 |
| 测试规范 3.1/3.4/3.5、4–7、9、11 章 | 分层测试、真实数据隔离、断言具体值、TDD 红绿、JUnit 证据、Agent 约束 | 符合（性能/端到端/渗透未执行见 §4） | 红阶段实测 `./backend/mvnw -q test` 退出码 1（缺失新类型编译错误日志保留）；绿阶段同命令与 `verify` 退出码 0；单元测试使用 Mockito 隔离 Mapper/仓储不连数据库（11.8），断言覆盖存在/不存在/零/负值与调用隔离；集成测试基于 Testcontainers 真实 MySQL 8.4/Redis 7.4 写入 `user_account`/`role_info`/`role_data_scope_dept`，断言 HTTP 409 + 150007/150008 + message + data=null、部门保留、失败审计字段完整及逻辑删除边界；`trace --path docs/testing/rbac/dept-feat-01-test-cases.md --junit .sdlc/evidence/TASK-DEPT-01-02-junit.xml` 退出码 0（TC-DEPT-01-009 至 012 全部匹配通过）；JUnit 仅聚合真实 Surefire 结果，无虚构用例 |
| MySQL 数据库设计规范 2–9 章（按任务上下文） | 仅使用既有 `user_account`/`role_data_scope_dept`/`dept_node`，无新增 DDL；参数化 SQL 与索引匹配；逻辑删除过滤 | 符合 | 未新增迁移脚本或修改 DDL；`DeptUserQueryMapper` 查询 `user_account WHERE dept_id = ? AND is_deleted = 0`（命中 `idx_user_account_dept_id_create_time_id`）；`DeptDataScopeReferenceMapper` 查询 `role_data_scope_dept WHERE dept_id = ? AND is_deleted = 0`（命中 `idx_role_data_scope_dept_dept_id_is_deleted`）；无 `SELECT *`、无跨模块关联、无缓存/Redis 访问；`DeptApiIT`/`DeptDeleteReferenceIT` 验证逻辑删除行不阻塞、有效行拒绝 |
| API 设计规范 2–6 章 | 统一信封、camelCase、六位错误码、幂等/重放、授权、乐观锁、兼容性 | 符合 | 未修改任何 HTTP 路径/方法/请求响应/OpenAPI 契约；删除接口仍为 `DELETE /v1/depts/{deptId}?version=` + `Idempotency-Key`，引用约束分支使用既有错误码 150004/150006/150007/150008（HTTP 409）与统一信封；`Api005DeptContractTest` 随全量测试通过；新增内部应用接口 IF-USER-11/IF-ROLE-14 仅进程内调用，符合 API-RBAC-002/003 §1 登记 |
| UI/UX 规范 6–9 章（按 P06 任务上下文投影） | 删除确认、禁用原因、错误提示、可访问性与令牌 | 符合（真实浏览器/axe 人工走查未执行见 §4） | 既有 P06 已实现删除确认框标题「删除部门「{deptName}」？」、正文、确认「删除部门」、取消固定默认焦点与 Esc/Tab 焦点管理、根部门禁用原因「根部门不可删除」、存在下级禁用原因「存在下级部门，不可删除」、150007「存在关联用户，不可删除。」与 150008「被角色数据范围引用，不可删除。」页内持久提示且列表保持不变；既有 Vitest 用例通过 |
| 上游门禁与上下文 | TASK §2/§3、G3/G4、无未关闭开放问题、docpack verify | 符合 | `docpack verify --task TASK-DEPT-01-02` 退出码 0（生成区 60,146 字节/渲染 61.8KB ≤64KB、无超限告警、coverage.complete=true）；`stage-check --phase G3`/`G4` 退出码 0；无未关闭开放问题；未修改上游需求/设计文档 |
| 编写/构建/测试命令 | TASK §6 与计划 `verification` | 实测通过 | 见 §5 命令记录，第 1–8 项退出码均为 0；第 9 项 G5 与 DELIVERY 独立 Critic 在交付审查后由门禁与 `.sdlc/reviews/` 记录校验，不预填通过结论 |

## 3. 偏差与处理

1. **JUnit 证据聚合偏差（pom.xml 写域边界）**：原因：`backend/pom.xml` 不在本 TASK `write_scope`，其 `maven-antrun-plugin` 聚合目标硬编码输出 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`，无法直接为 `TASK-DEPT-01-02-junit.xml` 生成独立报告；处理：未修改 `backend/pom.xml`，先执行 `./backend/mvnw -q test` 与 `./backend/mvnw -q verify`，再基于真实 `backend/target/surefire-reports/TEST-*.xml` 等价聚合生成 `.sdlc/evidence/TASK-DEPT-01-02-junit.xml`（根元素 `testsuites`，逐个原样保留真实 `testsuite` 与 `testcase` 元素，共 83 suites/496 testcases，0 failure/error/skipped；仅保留真实执行结果，未虚构或改写用例/状态），并以 `git checkout -- .sdlc/evidence/TASK-AUTH-01-01-junit.xml` 恢复历史证据基线；影响：仅证据输出位置/聚合方式不同，全部 testcase 来自真实 Surefire 执行结果；验证：`lint --path docs/tasks/rbac/rbac-task-dept-01-02-delivery.md --junit .sdlc/evidence/TASK-DEPT-01-02-junit.xml` 与 `trace --path docs/testing/rbac/dept-feat-01-test-cases.md --junit .sdlc/evidence/TASK-DEPT-01-02-junit.xml` 退出码 0；回滚方式：删除任务 XML 并重新执行测试聚合，历史证据以 git 基线为准。
2. **MOD-USER IF-USER-11 application 依赖 infra 只读 Mapper（Java 后端编码规范 2.2/2.9 偏差）**：原因：CR-20270102-002 指定的最小写域路径为 `user.api.DeptUserQueryApi`、`user.application.DeptUserQueryService`、`user.infra.DeptUserQueryMapper`，且项目既有 IF-USER-10 只读实现 `UserRoleQueryService` 同样由 `user/application` 直接注入 `user/infra/UserRoleQueryMapper`（项目现状优先 1.1）；处理：MOD-USER 沿用项目既有只读查询模式，仅通过参数化 Mapper 访问本模块独占表 `user_account`，`MOD-ROLE` 已按规范通过 `role/domain/DeptDataScopeReferenceRepository` 接口隔离 `role/application` 与 `role/infra`；影响：仅用户只读查询存在 application→infra 直接依赖，不涉及写路径或跨模块依赖，单元测试使用 Mockito 隔离 Mapper 不启动容器；验证：`DeptUserQueryServiceTest` 4 用例、`ModuleBoundaryArchTest` 与全量 83 suites/496 tests 通过；如后续统一收口可在用户模块新增 domain 仓储接口并替换注入（需扩展用户模块写域）。
3. **计划清单实施中增补 2 个同写域测试文件（计划文件更新）**：原因：按 Java 后端编码规范 4.5 单文件不超过 500 行要求，`DeptApiIT` 原始 465 行加上 TC-DEPT-01-010/011 集成用例后超出 500 行（曾达 620 行）；处理：将跨模块引用边界用例拆至 `backend/src/test/java/com/riccon/rbac/dept/DeptDeleteReferenceIT.java`（4 用例）并将种子/审计断言夹具拆至 `backend/src/test/java/com/riccon/rbac/dept/DeptDeleteReferenceTestSupport.java`，`DeptApiIT` 保留 TC-DEPT-01-009/010/011/012 对应方法并压缩至物理行数 498 行（≤500）；两文件均位于 TASK `write_scope` 的 `backend/src/test/java/com/riccon/rbac/dept/**`，同步将两文件加入 `.sdlc/plans/TASK-DEPT-01-02.json` 的 `files`；影响：较原确认计划增加 2 个测试辅助/边界测试文件，无生产行为差异；验证：`git diff --name-only` 与计划 `files` 对照无计划外文件，`stage-check --phase G5` 计划覆盖校验通过；回滚方式：将边界用例合并回 `DeptApiIT` 并删除两文件（不推荐，会超过 500 行阈值）。
4. **前端零改动说明（P06 既有交付已覆盖）**：原因：TASK-DEPT-01-01 已交付 P06 的删除确认、禁用原因与 150007/150008 错误码映射及对应 Vitest 用例，本任务 AC-DEPT-01-07 的前端可观察结果已由既有实现满足；处理：不重复修改前端文件，仅执行 `pnpm --dir frontend test`（61 files/353 tests 通过）与 `pnpm --dir frontend build`（通过）回归；影响：本任务 `git diff` 无前端文件变更，验收仍以服务端 150007/150008 实际失败响应与既有 P06 提示映射/测试共同保证；验证：`frontend/tests/unit/dept/DeptManagementDelete.spec.ts`（含 150007/150008 持久提示用例）通过。
5. **归档批次偏差引用 CR 登记**：原 TASK v1.2 原样归档至 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md`，沿用既有归档批次的原因、受保护路径约束与 HEAD 字节一致证据已登记在 `CR-20270102-002 §4`，本任务未重复移动归档文件。

## 4. 遗留清单

- **未执行验证**：性能压测（1,000 部门、50 并发查询平均响应 ≤2 秒、失败率 <1%；部门删除引用校验并发吞吐）未执行；Playwright 端到端测试未执行（TASK `allowed_commands` 仅含后端 Maven 测试/verify 与前端 Vitest/build，且本任务未修改前端文件）；真实浏览器键盘走查与 axe/读屏人工可访问性验证未执行（项目未引入 axe-core 依赖，且未修改前端）；上述项目按「未验证」处理，留待 G6 测试执行阶段与上线前验证关闭。
- **独立渗透测试未执行（安全开发规范 6.3）**：由 G6 测试执行阶段安全测试负责人/项目负责人组织，覆盖部门删除接口越权、跨模块公开接口误用、参数/错误信息泄漏等；现有自动化测试已覆盖未认证/无权限（既有 `DeptApiIT` 用例回归）、引用校验错误码/失败审计/边界，但不能替代渗透测试。
- **TASK v1.3 复检非阻断 minor**：独立 Critic 对 TASK-DEPT-01-02 v1.3 阻断复检 pass 后保留 1 条非阻断 minor（§4 第 4 步领域层/应用层校验分工表述可更清晰）；按用户指示不为已记录 minor 再开新周期，实际实现已明确 `DeptTree.validateDelete` 保留根部门（150004）与下级部门（150006）领域校验，IF-USER-11/IF-ROLE-14（150007/150008）在 `DeptManagementService.executeDelete` 应用层调用公开接口。
- **MOD-USER 只读查询依赖模式收口**：§3 偏差 2 所述 `user/application` 直接注入 `user/infra` 只读 Mapper 沿用既有 IF-USER-10 约定；后续如统一用户模块分层可在扩展写域后引入 domain 仓储接口替换，不影响本任务功能与契约。

## 5. 验证记录

> 以下命令均在仓库根目录实际执行，退出码为真实退出码；第 9 项 DELIVERY 独立 Critic 与 G5 在交付审查后由门禁校验并记录于 `.sdlc/reviews/`，本表不预填通过结论。后端 JUnit XML 来自真实 Surefire 报告等价聚合（83 suites/496 testcases，0 failure/error/skipped）。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack verify --task TASK-DEPT-01-02` | 0 | ok=true tasks=1；生成区 60,146 字节/渲染 61.8KB ≤64KB、无超限告警；TASK-CONTEXT-INCOMPLETE/TASK-SLICE-SET-MATCH 为零；coverage.complete=true |
| 2 | `./backend/mvnw -q test` | 0 | 红阶段首次执行退出码 1（缺失新增类型编译错误，日志 `.sdlc/review-packs/TASK-DEPT-01-02-red.log`）；实现后全绿 83 suites/496 testcases，0 failure/error/skipped（新增/更新部门引用约束、MOD-USER IF-USER-11、MOD-ROLE IF-ROLE-14 单元/集成/边界用例；既有全量回归通过） |
| 3 | `./backend/mvnw -q verify` | 0 | 完整构建、测试与打包通过；Surefire 83 suites/496 testcases，0 failure/error/skipped；真实报告聚合至 `.sdlc/evidence/TASK-DEPT-01-02-junit.xml`（实测；`git checkout` 恢复历史 `TASK-AUTH-01-01-junit.xml`） |
| 4 | `pnpm --dir frontend test` | 0 | 61 个测试文件、353 个用例全部通过（含 P06 删除确认/禁用原因/150007/150008 持久提示既有用例） |
| 5 | `pnpm --dir frontend build` | 0 | `vue-tsc` 严格类型检查与 Vite 生产构建通过 |
| 6 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/rbac-task-dept-01-02-delivery.md --junit .sdlc/evidence/TASK-DEPT-01-02-junit.xml` | 0 | DELIVERY 与 JUnit 证据结构校验零 error（实测） |
| 7 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/task-list.md --junit .sdlc/evidence/TASK-DEPT-01-02-junit.xml` | 0 | 任务清单结构与一致性校验零 error（实测） |
| 8 | `node docs/00-governance/scripts/sdlc-gate.cjs trace --path docs/testing/rbac/dept-feat-01-test-cases.md --junit .sdlc/evidence/TASK-DEPT-01-02-junit.xml` | 0 | FEAT-DEPT-01 全部 26 条 TC（含 TC-DEPT-01-009 至 012）在真实 JUnit 中匹配通过，零 error（实测）；全仓 `trace --repo-root .` 无 JUnit 校验零 error |
| 9 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-DEPT-01-02` | 交付后由独立审查与门禁校验 | 由独立只读 Critic 审查 DELIVERY 通过并 `review submit` 后执行，校验计划/证据哈希/write_scope/DELIVERY 独立 Critic 记录，结果以门禁实际输出为准 |

- **JUnit 证据**：`.sdlc/evidence/TASK-DEPT-01-02-junit.xml`（真实执行生成，证据等级：实测；83 suites/496 testcases，0 failure/error/skipped；含 TC-DEPT-01-009 `deleteDeptWithChildrenRejected`、TC-DEPT-01-010 `deleteDeptWithUsersRejected`、TC-DEPT-01-011 `deleteDeptUsedByDataScopeRejected`、TC-DEPT-01-012 `deleteUnusedDeptSucceedsAndAudits` 及 4 条边界集成用例、4+4 条新增单元用例）。
- **代码与计划证据哈希**：`evidence_hash=sha256:2b268ed9dafd15cbd1cfb636ec0775d8cf7b79a2b80336f6370403d007ddfe2b`（`review pack --file docs/tasks/rbac/rbac-task-dept-01-02-delivery.md` 对应当前代码/测试/计划/JUnit 输出；审查后修改代码、JUnit 或计划会使证据哈希失效并须重新 pack/submit）。
- **独立 Critic 记录**：CR-20270102-002 与 TASK-DEPT-01-02 v1.3 审查记录已随基线提交 `e910ba7`（`.sdlc/reviews/7d7c8bc9facc080a.json`、`b2dbd77df37976e7.json`）；本 DELIVERY 审查由全新只读独立 Critic 子会话按 `contracts/review/review.json` 输出 `critic-report/v1`（含隔离会话、真实条款 evidence、verification_runs 与当前 evidence_hash），由 `review submit` 写入 `.sdlc/reviews/`，最终以对应当前 DELIVERY `target_hash` 且 verdict=pass 的审查记录为准，未以自检替代独立审查。
- **证据等级说明**：第 1–8 项为实测（其中红阶段退出码 1 已如实列明）；第 9 项交付后由门禁实测；未执行项（性能压测、Playwright 端到端、真实浏览器/axe 人工可访问性、独立渗透测试）已在 §4 标注未验证。

## 6. Agent 参与情况

- 本任务实现、测试、计划与交付文档均由 Agent 按 TASK-DEPT-01-02 v1.3、CR-20270102-002、适用规范与 `sdlc-implement`/`sdlc-test-driven-development` 技能生成；上游缺口先按 `sdlc-change-request`/`sdlc-to-tasks` 经用户确认方案 A 完成 CR、替代 TASK 与基线提交 `e910ba7`，再写入 `.sdlc/active-task.json` 按计划执行 TDD：先写失败测试并实跑确认红灯（编译错误退出码 1），再实现最小代码至绿并重构拆分超标测试文件，聚合真实 JUnit 与更新交付/task-list，最后提交独立 Critic 审查。
- 人工输入：用户确认 CR 方案 A（扩展本任务写域补齐 IF-USER-11/IF-ROLE-14）、确认实现计划并指示先单独提交 CR/TASK 基线、不得为已记录 minor 再开新周期；业务口径与契约均来自已评审上游文档（TASK/FEAT/MOD/TD/API/DB/UIUX/ADR），Agent 未自行新增需求、变更上游或越界改写文件；未修改 `platform/**`、`backend/pom.xml`、`frontend/**`、`docs/00-governance/scripts/**`、`contracts/**`、`docs/00-governance/templates/**` 与 TASK §3 生成区。
- 复核方式：机器门禁（docpack verify、lint DELIVERY/JUnit、lint task-list、trace 部门用例范围、stage-check G5）与独立只读 Critic 子会话审查 DELIVERY（全新上下文，读取 review pack 与仓库证据，报告保存于 `.sdlc/review-packs/`，由 `review submit` 记录到 `.sdlc/reviews/`）；未复用历史 Critic 会话上下文，未以自检冒充独立审查。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent | 初始交付说明：记录 MOD-USER IF-USER-11、MOD-ROLE IF-ROLE-14 最小只读公开应用接口实现、部门删除引用约束接入（150007/150008）、P06 零改动核对、TDD 红绿执行、真实 JUnit 聚合与偏差/遗留/验证记录 |
| v1.1 | 2027-01-02 | Agent | 按 G5 要求清理 `.sdlc/active-task.json` 后重新绑定 evidence_hash，并按 DELIVERY 首轮 Critic 非阻断 minor 修正 Java 自检结论与物理行数口径（代码/测试/JUnit/计划未变更） |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-DEPT-01-02 | v1.0 | 新增 | TASK-DEPT-01-02 | 初始 DELIVERY 交付说明 |
