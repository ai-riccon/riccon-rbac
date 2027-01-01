---
code: CR-20270102-001
template_version: v4.0
version: v1.1
title: 补齐 MOD-USER 依赖的内部公开应用接口与 TASK-USER-01-01 写域变更申请
目标文档: TASK-USER-01-01、TD-RBAC-001
目标章节: TD-RBAC-001 第 7 节接口清单（IF-ROLE-16、IF-ROLE-17、IF-DEPT-05）；TASK-USER-01-01 第 1 节任务说明、第 4 节开发任务清单、第 5 节实现约束（write_scope）、第 6 节自测要求、第 7 节依赖与风险
提出时间: 2027-01-02
优先级: P1
---

# 补齐 MOD-USER 依赖的内部公开应用接口与 TASK-USER-01-01 写域变更申请

> 本文档由 Agent 生成，依据：TASK-USER-01-01 v1.1（docs/.archive/20270101/docs/tasks/rbac/rbac-task-user-01-01-user.md）、TD-RBAC-001 v1.7（docs/.archive/20270101/docs/design/rbac/rbac-td-001-architecture-revised-v2.md）与 v1.8、API-RBAC-002 v1.1 §1/§2、API-RBAC-003 v1.1 §1/§2、API-RBAC-005 v1.1 §1/§2、DB-RBAC-001 v1.10 §2/§4/§6、ADR-0003 v1.3、ADR-0005 v1.0、ADR-0007 v1.3 与《Agent 协作与交付规约》《文档与知识管理规范》。

## 1. 问题

1. **IF-ROLE-10/11 数据范围能力缺少公开 `api` 接口**：`TASK-USER-01-01` §4 第 3–5 项与 §7 要求通过 IF-ROLE-10/11 实时计算当前用户数据范围并按目标归属部门/归属用户判定数据范围，但仓库 `backend/src/main/java/com/riccon/rbac/role/api/` 仅有 `PermissionCheckService`（IF-ROLE-12）与 `RoleMenuCleanupService`（IF-ROLE-15），不存在 IF-ROLE-10/11 公开 `api` 接口或实现；现有数据范围计算与判定逻辑仅位于 `role.application.AuthorizationQueryService` 的 HTTP 接口路径与私有方法中，MOD-USER 按 `ModuleBoundaryArchTest`/`RoleModuleBoundaryArchTest` 不得依赖 `role.application` 内部包，也不得直读 `role_info`/`role_data_scope_dept`。
2. **IF-ROLE-16/17 角色校验与内置角色初始化能力缺失**：仓库无 IF-ROLE-16（用户分配角色前校验角色存在且启用并去重，且用户列表/详情需返回 `roles[].roleName`）与 IF-ROLE-17（幂等创建或校验内置超级管理员角色及其固定属性）的公开 `api` 接口与实现；`TASK-ROLE-01-01`/`TASK-ROLE-02-01` 任务包未要求交付该两项内部接口，`role.api` 中无对应定义，MOD-USER 无法在不直接访问 `role_info` 的情况下完成 AC-USER-01-03/07/08/19。
3. **IF-AUTH-11/12/13 凭证与会话内部能力缺失**：`backend/src/main/java/com/riccon/rbac/auth/api/` 仅有 `PasswordPolicyApi`（IF-AUTH-10）与 `SessionValidator`（IF-AUTH-09）；仓库不存在 IF-AUTH-11（用户会话失效数据库部分+提交后 Redis 清理编排）、IF-AUTH-12（凭证初始化/重置写入、密码策略校验、BCrypt 散列、强制改密标记、失败计数清零与 `auth_credential.version` 递增）、IF-AUTH-13（用户删除时不可逆清除凭证）的公开 `api` 接口与实现；现有 `SessionRepository`/`CredentialRepository` 为 `auth.domain` 内部接口且缺少凭证创建/重置/清除方法，`ForceOfflineService` 属 `auth.application` 且会额外写登录日志与操作审计，不能作为 MOD-USER 停用/删除/重置密码的凭证与会话协作实现。
4. **IF-DEPT-05 缺少部门名称批量查询能力**：`UserItem`/`UserPage` 契约（API-RBAC-002 v1.1 §2.2）要求返回 `deptName`，但 `dept.api.DeptQueryApi` 仅提供 `existsActive`、`isSelfOrDescendant`、`listSelfAndDescendantIds`，无按部门标识批量获取未删除部门名称的方法；MOD-USER 不得直读 `dept_node`。
5. **任务写域与模块边界缺口**：`TASK-USER-01-01 v1.1` 的 `write_scope` 仅包含 `backend/src/main/java/com/riccon/rbac/user/**`、`backend/src/test/java/com/riccon/rbac/user/**`、`backend/src/test/java/com/riccon/rbac/contract/Api002UserContractTest.java`、前端 `user` 相关路径，不含上述 MOD-ROLE/MOD-AUTH/MOD-DEPT 公开接口实现路径；若不扩展写域，实现将越界或违反 TD-RBAC-001 §4.2/§4.3 的数据主权与“仅经公开 `api` 接口跨模块协作”硬约束。
6. **上游 TD 内部接口语义缺口（首轮 Critic 发现）**：TD-RBAC-001 v1.7 §7 虽登记 IF-ROLE-16 为“角色存在性与启用状态校验（用户分配角色前校验角色存在且启用并去重）”、IF-DEPT-05 为“部门存在性、父子层级与子树查询”，但未登记 IF-ROLE-16 按角色标识集合批量返回角色名称/状态/内置标记、IF-DEPT-05 按部门标识集合批量返回未删除部门名称，也未定义 IF-ROLE-17 内置超级管理员角色的规范固定属性、幂等识别键与冲突失败关闭口径；TASK-USER-01-01 实现 AC-USER-01-03/07/08/19 与 `UserItem.deptName`/`roles[].roleName` 无法在不访问他模块表的前提下完成。按《Agent 协作与交付规约》4.2 与《文档与知识管理规范》4.3，先由本 CR 修订 TD-RBAC-001 §7 为 v1.8（归档 v1.7），再同步 TASK-USER-01-01 v1.2 引用；不改变 HTTP 接口、OpenAPI、数据库结构、错误码与业务口径，API-RBAC-002/003/005 的接口契约与 OpenAPI 不变（API-RBAC-003/005 仅登记内部接口项摘要，详细语义以 TD v1.8 §7 为准）。

## 2. 影响

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TD-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-td-001-architecture-revised-v3.md`（v1.8，frontmatter 含 version/原文档版本/变更来源/替代文档及 change-map）；§7 细化 IF-ROLE-16 批量角色摘要查询与调用方去重校验、IF-ROLE-17 内置超级管理员角色固定属性/未删除 is_builtin=1 唯一识别/冲突失败关闭/幂等/逻辑删除后重建、IF-DEPT-05 批量未删除部门名称查询；原 v1.7 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-td-001-architecture-revised-v2.md`；HTTP/OpenAPI/DDL/需求口径不变 |
| TASK-USER-01-01 | 本CR修订 | 已同步 | 替代版本 `docs/tasks/rbac/rbac-task-user-01-01-user-revised.md`（v1.2，含 change-map）；write_scope 增补 MOD-ROLE/MOD-AUTH/MOD-DEPT 内部公开应用接口路径与同包测试路径，§2 引用 TD-RBAC-001 v1.8 并按必需子节收窄至生成区 ≤64KB，补充 IF-ROLE-16 去重、IF-ROLE-17 固定属性与既有 `RoleRepository.findActivePage` 扫描、§6 单元/集成测试边界；原 v1.1 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-user-01-01-user.md`；AC/FR/TC/blocked_by 与业务口径不变 |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 更新 TASK-USER-01-01 链接为 `rbac-task-user-01-01-user-revised.md`，任务清单升级 v2.8：TASK-MENU-01-02 执行顺序 5、TASK-USER-01-01 执行顺序 6 串行，后续执行顺序顺延；记录同包模块测试写域与 TD v1.8 引用；AC/TC/进度计数不变；`lint --path docs/tasks/rbac/task-list.md` 以实际执行为准 |
| ADR-0001 | 同级 | 核对无需修改 | 核对 ADR 决策与约束：TD v1.8 仅细化 §7 IF-ROLE-16/17、IF-DEPT-05 内部公开接口语义与内置超管角色固定属性，不改变 ADR 记录的架构/安全/保留决策；未改写该文档 |
| ADR-0002 | 同级 | 核对无需修改 | 核对 ADR 决策与约束：TD v1.8 仅细化 §7 IF-ROLE-16/17、IF-DEPT-05 内部公开接口语义与内置超管角色固定属性，不改变 ADR 记录的架构/安全/保留决策；未改写该文档 |
| ADR-0003 | 同级 | 核对无需修改 | 核对 ADR 决策与约束：TD v1.8 仅细化 §7 IF-ROLE-16/17、IF-DEPT-05 内部公开接口语义与内置超管角色固定属性，不改变 ADR 记录的架构/安全/保留决策；未改写该文档 |
| ADR-0004 | 同级 | 核对无需修改 | 核对 ADR 决策与约束：TD v1.8 仅细化 §7 IF-ROLE-16/17、IF-DEPT-05 内部公开接口语义与内置超管角色固定属性，不改变 ADR 记录的架构/安全/保留决策；未改写该文档 |
| ADR-0005 | 同级 | 核对无需修改 | 核对 ADR 决策与约束：TD v1.8 仅细化 §7 IF-ROLE-16/17、IF-DEPT-05 内部公开接口语义与内置超管角色固定属性，不改变 ADR 记录的架构/安全/保留决策；未改写该文档 |
| ADR-0006 | 同级 | 核对无需修改 | 核对 ADR 决策与约束：TD v1.8 仅细化 §7 IF-ROLE-16/17、IF-DEPT-05 内部公开接口语义与内置超管角色固定属性，不改变 ADR 记录的架构/安全/保留决策；未改写该文档 |
| ADR-0007 | 同级 | 核对无需修改 | 核对 ADR 决策与约束：TD v1.8 仅细化 §7 IF-ROLE-16/17、IF-DEPT-05 内部公开接口语义与内置超管角色固定属性，不改变 ADR 记录的架构/安全/保留决策；未改写该文档 |
| ADR-0008 | 同级 | 核对无需修改 | 核对 ADR 决策与约束：TD v1.8 仅细化 §7 IF-ROLE-16/17、IF-DEPT-05 内部公开接口语义与内置超管角色固定属性，不改变 ADR 记录的架构/安全/保留决策；未改写该文档 |
| ADR-0009 | 同级 | 核对无需修改 | 核对 ADR 决策与约束：TD v1.8 仅细化 §7 IF-ROLE-16/17、IF-DEPT-05 内部公开接口语义与内置超管角色固定属性，不改变 ADR 记录的架构/安全/保留决策；未改写该文档 |
| API-RBAC-001 | 同级 | 核对无需修改 | 核对接口文档：TD v1.8 仅细化内部公开接口语义；HTTP/OpenAPI 契约与权限/错误码不变；未改写该文档与 OpenAPI |
| API-RBAC-002 | 同级 | 核对无需修改 | 核对接口文档：TD v1.8 仅细化内部公开接口语义；HTTP/OpenAPI 契约与权限/错误码不变；未改写该文档与 OpenAPI |
| API-RBAC-003 | 同级 | 核对无需修改 | 核对接口文档：TD v1.8 仅细化内部公开接口语义；API-RBAC-003/005 §1 仅登记内部接口项摘要（IF-ROLE-16/17 与 IF-DEPT-05），HTTP/OpenAPI 路径、请求响应、权限与错误码不变，详细语义以 TD v1.8 §7 为准；未改写该文档与 OpenAPI |
| API-RBAC-004 | 同级 | 核对无需修改 | 核对接口文档：TD v1.8 仅细化内部公开接口语义；HTTP/OpenAPI 契约与权限/错误码不变；未改写该文档与 OpenAPI |
| API-RBAC-005 | 同级 | 核对无需修改 | 核对接口文档：TD v1.8 仅细化内部公开接口语义；API-RBAC-003/005 §1 仅登记内部接口项摘要（IF-ROLE-16/17 与 IF-DEPT-05），HTTP/OpenAPI 路径、请求响应、权限与错误码不变，详细语义以 TD v1.8 §7 为准；未改写该文档与 OpenAPI |
| API-RBAC-006 | 同级 | 核对无需修改 | 核对接口文档：TD v1.8 仅细化内部公开接口语义；HTTP/OpenAPI 契约与权限/错误码不变；未改写该文档与 OpenAPI |
| API-RBAC-007 | 同级 | 核对无需修改 | 核对接口文档：TD v1.8 仅细化内部公开接口语义；HTTP/OpenAPI 契约与权限/错误码不变；未改写该文档与 OpenAPI |
| DB-RBAC-001 | 同级 | 核对无需修改 | 核对数据库设计：TD v1.8 不改变表结构、字段/索引、逻辑删除或数据主权口径；未改写该文档 |
| TASK-AUDIT-01-01 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-AUDIT-01-02 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-AUTH-01-01 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-AUTH-01-02 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-AUTH-02-01 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-AUTH-02-02 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-CONFIG-01-01 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-CONFIG-02-01 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-DEPT-01-01 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-DEPT-01-02 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-MENU-01-01 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-MENU-01-02 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-MENU-01-03 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-ROLE-01-01 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-ROLE-02-01 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| TASK-ROLE-02-02 | 下游 | 核对无需修改 | 核对该 TASK 依赖/引用：TD v1.8 仅细化 IF-ROLE-16/17 与 IF-DEPT-05 内部公开接口语义，不改变其 HTTP 契约、AC/FR/TC、blocked_by 或写域；历史任务包引用路径无需回写，未改写该 TASK |
| docs/testing/rbac/audit-feat-01-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |
| docs/testing/rbac/auth-feat-01-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |
| docs/testing/rbac/auth-feat-02-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |
| docs/testing/rbac/config-feat-01-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |
| docs/testing/rbac/config-feat-02-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |
| docs/testing/rbac/dept-feat-01-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |
| docs/testing/rbac/menu-feat-01-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |
| TP-RBAC-001 | 同级 | 核对无需修改 | 核对测试计划：TASK-USER-01-01 覆盖的 20 条 AC 与 38 条 TC 映射、阶段门禁口径不变；未改写该文档 |
| docs/testing/rbac/role-feat-01-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |
| docs/testing/rbac/role-feat-02-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |
| docs/testing/rbac/user-feat-01-test-cases.md | 同级 | 核对无需修改 | 核对测试用例集：对应 TASK/AC/TC 编号与预期结果不变，TD v1.8 仅细化内部接口实现语义不改变验收口径；未改写该文档 |

## 3. 建议

- **方案 A（采用）**：按 CR 流程先修订 `TD-RBAC-001` 为 v1.8 替代版本，再修订 `TASK-USER-01-01`（v1.2），保持 `covers_ac`、`blocked_by`、业务口径与全部 AC/FR/TC 映射不变：
  - **上游 TD 修订**：原 `docs/design/rbac/rbac-td-001-architecture-revised-v2.md`（v1.7）原样归档到 `docs/.archive/20270101/docs/design/rbac/rbac-td-001-architecture-revised-v2.md`；新文件 `docs/design/rbac/rbac-td-001-architecture-revised-v3.md`（v1.8）frontmatter 填写 `version: v1.8`、`原文档版本: v1.7`、`变更来源: CR-20270102-001`、`替代文档` 与 change-map；§7 明确 IF-ROLE-16 批量角色摘要查询与调用方去重校验、IF-ROLE-17 内置超级管理员角色固定属性（角色名称「超级管理员」、角色编码「SUPER_ADMIN」、启用状态、数据范围全部、`is_builtin=1`、说明为空）、未删除角色 `is_builtin=1` 唯一识别且至多一条、属性不符/多条/名称或编码被其他未删除角色占用失败关闭、重复执行不新增不改写、逻辑删除不占用名称/编码；IF-DEPT-05 增加按部门标识集合批量查询未删除部门名称；不改变 HTTP 接口、OpenAPI、DDL 与业务 AC/FR。
  - **TASK 替代版本**：原 `docs/tasks/rbac/rbac-task-user-01-01-user.md`（v1.1）原样归档到 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-user-01-01-user.md`；新文件 `docs/tasks/rbac/rbac-task-user-01-01-user-revised.md`（v1.2）frontmatter 增加 `原文档版本: v1.1`、`变更来源: CR-20270102-001`、`替代文档`，change-map 填写；同步 §2 上游引用为当前活动基线（TD-RBAC-001 v1.8、API-RBAC-002 v1.1、DB-RBAC-001 v1.10），§2 需读章节按任务必需子节收窄使生成区 ≤64KB。
  - `write_scope` 增补最小必要路径：MOD-ROLE 公开接口与实现（`backend/src/main/java/com/riccon/rbac/role/api/` 新增 DataScopeApi/EffectiveDataScopeInfo/RoleAssignmentApi/RoleAssignmentInfo/BuiltinRoleInfo；`backend/src/main/java/com/riccon/rbac/role/application/UserDataScopeApiService.java`、`RoleAssignmentApiService.java`）、MOD-AUTH 公开接口与实现（`backend/src/main/java/com/riccon/rbac/auth/api/` 新增 SessionInvalidationApi/SessionInvalidationResult/CredentialAdminApi；`backend/src/main/java/com/riccon/rbac/auth/application/SessionInvalidationService.java`、`CredentialAdminService.java`；`backend/src/main/java/com/riccon/rbac/auth/domain/CredentialAdminRepository.java`；`backend/src/main/java/com/riccon/rbac/auth/infra/AuthCredentialAdminMapper.java`、`AuthCredentialAdminRepositoryImpl.java`）与 MOD-DEPT IF-DEPT-05 批量名称查询（`backend/src/main/java/com/riccon/rbac/dept/api/DeptQueryApi.java`、`backend/src/main/java/com/riccon/rbac/dept/application/DeptQueryService.java`）；按《Java 后端编码规范》11.2/11.8 在同包测试路径新增纯单元测试（`backend/src/test/java/com/riccon/rbac/role/application/UserDataScopeApiServiceTest.java`、`RoleAssignmentApiServiceTest.java`；`auth/application/SessionInvalidationServiceTest.java`、`CredentialAdminServiceTest.java`；`dept/application/DeptQueryServiceNameLookupTest.java`），真实事务/Redis 协作归入用户模块 Testcontainers 集成测试；IF-ROLE-17 复用既有 `RoleRepository.findActivePage(..., limit 1000)` 扫描，不修改 role/domain/infra；其余原写域与 doc_scope 不变。
  - 任务步骤补充：先在各自模块实现并验证上述内部公开接口（复用既有仓储与领域规则，不新增 DDL、不改变既有 HTTP 接口行为），再由 MOD-USER 仅经公开 `api` 接口编排用户管理、初始化、凭证与会话协作；任务顺序调整为 TASK-MENU-01-02 执行顺序 5、TASK-USER-01-01 执行顺序 6 串行，后续执行顺序顺延以消除角色测试写域重叠。
  - 不修订/归档上游 `API-RBAC-002/003/005/007`、`DB-RBAC-001`、`UIUX-RBAC-001` 与 ADR：HTTP/OpenAPI/DB/UI 契约及业务口径不变；API-RBAC-003/005 的内部接口项摘要保持兼容，详细语义以 TD v1.8 §7 为准。
- **不采用方案 B（分别修订 TASK-ROLE-01-01/TASK-ROLE-02-01/TASK-AUTH-01-02/TASK-AUTH-02-01 并要求重交付）**：上述任务均已交付并通过 G5，若分别重开将产生多次基线替代、重复交付与串行阻塞，且不改变最终接口语义；按 CR-20270101-004 与 CR-20270101-003 先例，由消费方任务在同一垂直切片内补齐全链路更可控。
- **不采用方案 C（在 MOD-USER 内直读角色/凭证/会话/部门表或依赖其他模块 `application/domain/infra`）**：违反 TD-RBAC-001 §4.2/§4.3 数据主权与公开接口调用边约束，且被 ArchUnit 测试阻断，不采用。

## 4. 处置

处置结论：已实施文件变更（本 CR、`docs/design/rbac/rbac-td-001-architecture-revised-v3.md` v1.8、原 TD v1.7 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-td-001-architecture-revised-v2.md`、`docs/tasks/rbac/rbac-task-user-01-01-user-revised.md` v1.2、原 TASK v1.1 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-user-01-01-user.md`、`docs/tasks/rbac/task-list.md` v2.8）；机器门禁与独立 Critic 审查结果以实际执行记录为准，当前不预填通过结论。首轮 Critic 发现的上游 TD 语义缺口、IF-ROLE-17 固定属性与查询可行性、测试包路径/单元测试边界、§2 生成区超 64KB 与 IF-ROLE-16 去重口径均已在本轮整改：TD v1.8 明确 IF 语义与固定属性并在 change-map 登记；TASK §2 收窄为 PRD §5、MOD §7、FEAT §4/§6、TD §4.2、API §2、DB §2、UIUX §2.3/4.2/5.6，生成区刷新后 ≤64KB 且 coverage.complete=true；角色/认证/部门内部接口测试移至对应 `application` 同包并区分单元测试与集成测试；TASK 显式要求角色标识去重后校验并复用既有 `RoleRepository.findActivePage` 扫描。归档目录沿用既有 `docs/.archive/20270101/` 批次（受保护路径约束无法新建 `docs/.archive/20270102/`，归档文件与 HEAD 原文件字节一致；该 minor 按现有批次目录说明保留）。遗留项：TASK-USER-01-01 实现代码、测试、JUnit 证据、DELIVERY 与 G5 门禁尚未开始，待 CR 与替代 TASK 通过门禁及独立 Critic 并确认更新后的实现计划后按 sdlc-implement/TDD 实施。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：记录 IF-ROLE-10/11/16/17、IF-AUTH-11/12/13、IF-DEPT-05 名称查询缺口，TASK-USER-01-01 写域扩展与 v1.2 替代版本方案、原 v1.1 归档及关联文档影响评估 |
| v1.1 | 2027-01-02 | Agent（用户确认 CR 方向，按独立 Critic 整改） | 首轮 Critic 整改：将 TD-RBAC-001 纳入 CR 目标并修订为 v1.8（归档 v1.7，明确 IF-ROLE-16/17 与 IF-DEPT-05 语义及固定属性）；TASK v1.2 增补同包模块测试路径、测试执行顺序 6、IF-ROLE-17 既有仓储扫描与 IF-ROLE-16 去重口径、§2 收窄至生成区 ≤64KB；task-list 升级 v2.8；补齐 CR 影响表全部依赖文档评估；归档目录沿用既有 20270101 批次并在 §4 登记 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TD-RBAC-001 | v1.7 | 修改 | TD-RBAC-001 | §7 细化 IF-ROLE-16 角色摘要批量查询与调用方去重校验、IF-ROLE-17 内置超级管理员角色固定属性/唯一识别/冲突失败关闭/幂等/逻辑删除后重建语义、IF-DEPT-05 批量未删除部门名称查询；原 v1.7 原样归档，HTTP/OpenAPI/DDL/需求口径不变 |
| TASK-USER-01-01 | v1.1 | 修改 | TASK-USER-01-01 | 扩展 write_scope 至 MOD-ROLE/MOD-AUTH/MOD-DEPT 内部公开应用接口补齐路径及同包模块测试路径并补充任务步骤/自测/风险；同步 TD v1.8，收窄 §2 使生成区 ≤64KB；原 v1.1 原样归档，AC/FR/TC/blocked_by 沿用 |
