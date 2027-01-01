---
code: CR-20270102-002
template_version: v4.0
version: v1.0
title: TASK-DEPT-01-02 增补 MOD-USER IF-USER-11 与 MOD-ROLE IF-ROLE-14 公开应用接口实现写域与步骤变更申请
目标文档: TASK-DEPT-01-02
目标章节: TASK-DEPT-01-02 第 1 节任务说明、第 4 节开发任务清单、第 5 节实现约束（write_scope）、第 6 节自测要求、第 7 节依赖与风险
提出时间: 2027-01-02
优先级: P1
---

# TASK-DEPT-01-02 增补 MOD-USER IF-USER-11 与 MOD-ROLE IF-ROLE-14 公开应用接口实现写域与步骤变更申请

> 本文档由 Agent 生成，依据：TASK-DEPT-01-02 v1.2（docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md）、TASK-DEPT-01-01 v1.1 交付说明、TASK-USER-01-01 v1.2 交付说明、TASK-ROLE-01-01 v1.2 交付说明、TD-RBAC-001 v1.8 §4.2/§4.3/§5.2/§7、API-RBAC-002 v1.1 §1、API-RBAC-003 v1.1 §1、API-RBAC-005 v1.1 §2.1/§2.3、DB-RBAC-001 v1.10 §4.2 DQ-10、ADR-0007、UIUX-RBAC-001 v1.4 §2.3/§5.3/§5.5 与《Agent 协作与交付规约》《文档与知识管理规范》。

## 1. 问题

1. **IF-USER-11 实现缺口**：`TD-RBAC-001 v1.8 §7` 与 `API-RBAC-002 v1.1 §1` 将 IF-USER-11 登记为 MOD-USER 提供给 MOD-DEPT 的进程内公开应用接口（判断部门下是否存在归属用户，用于删除部门前置校验）。当前 `backend/src/main/java/com/riccon/rbac/user/api/` 仅存在 `SystemInitializationApi`（IF-USER-09）、`UserRoleQueryApi`（IF-USER-10）与 `UserQueryApi`（IF-USER-12），`user/application` 与 `user/infra` 中不存在 IF-USER-11 接口、实现或按 `dept_id` 统计未删除用户的查询；`TASK-USER-01-01` 的写域与交付说明也不含 IF-USER-11。`TASK-DEPT-01-02` 第 7 节声明的“依赖 TASK-USER-01-01 的 IF-USER-11 真实实现”在当前基线不成立。
2. **IF-ROLE-14 实现缺口**：`TD-RBAC-001 v1.8 §7` 与 `API-RBAC-003 v1.1 §1` 将 IF-ROLE-14 登记为 MOD-ROLE 提供给 MOD-DEPT 的进程内公开应用接口（判断部门是否被角色自定义数据范围引用或返回引用角色数）。当前 `backend/src/main/java/com/riccon/rbac/role/api/` 仅存在 `DataScopeApi`（IF-ROLE-10/11）、`PermissionCheckService`（IF-ROLE-12）、`RoleMenuCleanupService`（IF-ROLE-15）与 `RoleAssignmentApi`（IF-ROLE-16/17），`role/application`、`role/domain` 与 `role/infra` 中不存在 IF-ROLE-14 接口、实现或按 `dept_id` 查询 `role_data_scope_dept` 未删除引用的能力；`TASK-ROLE-01-01` 与 `TASK-ROLE-02-01` 的任务范围与交付均不含 IF-ROLE-14。`TASK-DEPT-01-02` 第 7 节声明的“依赖 TASK-ROLE-01-01 的 IF-ROLE-14 真实实现”在当前基线不成立。
3. **TASK-DEPT-01-02 写域与数据主权约束冲突**：`TASK-DEPT-01-02 v1.2` 第 4 节要求部门删除接入 IF-USER-11 返回 150007、接入 IF-ROLE-14 返回 150008，并规定跨模块只调用公开接口、不直接读写 `user_account`/`role_data_scope_dept` 表（TD-RBAC-001 §4.2/§4.3 数据主权与调用边、`DeptModuleBoundaryArchTest`、`ModuleBoundaryArchTest`）。但该任务 `write_scope` 仅含 `dept/**`、前端部门路径与 `dept` 测试路径，不含 MOD-USER/MOD-ROLE 公开接口、应用/仓储实现与测试路径；若直接实现将越界，若在部门模块直接查询他模块表则违反模块数据主权与 ArchUnit 约束。
4. **并行调度写域冲突**：按方案扩展 `TASK-DEPT-01-02` 写域至 MOD-ROLE `role/api`、`role/application`、`role/domain`、`role/infra` 与 `role` 测试路径后，与同处执行顺序 7 的 `TASK-ROLE-02-02`（`backend/src/main/java/com/riccon/rbac/role/**`、`backend/src/test/java/com/riccon/rbac/role/**`）写域重叠，违反同执行顺序任务写域不得重叠的调度约束，须调整为串行。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270102-002-dept-delete-reference-apis.md --json` 自动计算目标文档、实际变更文档、全部被引用关联文档与缺失项；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 校验。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TASK-DEPT-01-02 | 本CR修订 | 已同步 | 替代版本 `docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs-revised.md`（v1.3，frontmatter 含原文档版本 v1.2、变更来源 CR-20270102-002、替代文档及完整 change-map）；原 v1.2 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md`；write_scope 增补 MOD-USER IF-USER-11 与 MOD-ROLE IF-ROLE-14 最小只读公开应用接口/应用/仓储实现与测试路径并同步 §1/§4/§5/§6/§7；§2 需读章节按必需小节收窄使生成区 60,146 字节（渲染 61.8KB ≤64KB）、无超限告警，`docpack verify --task TASK-DEPT-01-02` exit 0 ok=true coverage.complete=true |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 更新 TASK-DEPT-01-02 链接为 `rbac-task-dept-01-02-dept-delete-refs-revised.md`、版本 v3.1，执行顺序由 7 调整为 8 与 TASK-ROLE-02-02 串行（同序与 TASK-AUDIT-01-01、TASK-MENU-01-03 写域互不重叠可并行），登记 CR-20270102-002；AC/TC/blocked_by/进度计数不变；实测 `lint --path docs/tasks/rbac/task-list.md` exit 0 findings=0 |

## 3. 建议

- **方案 A（用户确认）**：按 CR 流程以替代版本修订 `TASK-DEPT-01-02`，保持 `AC-DEPT-01-07`、`blocked_by`、上游引用与既有业务口径不变：
  - 原 `docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md`（v1.2）原样归档到 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md`；新文件 `docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs-revised.md`（v1.3；归档基线为 v1.2，按门禁版本规则新版本须不同于归档版本）frontmatter 增加 `原文档版本: v1.2`、`变更来源: CR-20270102-002`、`替代文档: docs/.archive/20270101/docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md`，并按 `LINEAGE-ARCHIVE-TRACE` 填写 change-map。
  - `write_scope` 增补实现 IF-USER-11 与 IF-ROLE-14 所需的最小只读公开应用接口、实现与测试路径：
    - `backend/src/main/java/com/riccon/rbac/user/api/DeptUserQueryApi.java`（IF-USER-11 公开接口：判断部门下是否存在未删除归属用户）
    - `backend/src/main/java/com/riccon/rbac/user/application/DeptUserQueryService.java`（IF-USER-11 实现，只读事务、参数非正默认无归属）
    - `backend/src/main/java/com/riccon/rbac/user/infra/DeptUserQueryMapper.java`（仅查询 `user_account`：`WHERE dept_id = ? AND is_deleted = 0`）
    - `backend/src/test/java/com/riccon/rbac/user/application/DeptUserQueryServiceTest.java`（与实现同包单元测试）
    - `backend/src/main/java/com/riccon/rbac/role/api/DeptDataScopeReferenceApi.java`（IF-ROLE-14 公开接口：判断部门是否被角色自定义数据范围引用）
    - `backend/src/main/java/com/riccon/rbac/role/application/DeptDataScopeReferenceService.java`（IF-ROLE-14 实现，只读事务、参数非正默认无引用）
    - `backend/src/main/java/com/riccon/rbac/role/domain/DeptDataScopeReferenceRepository.java`（角色模块领域仓储接口，避免 `role/application` 直接依赖 `role/infra`）
    - `backend/src/main/java/com/riccon/rbac/role/infra/DeptDataScopeReferenceMapper.java`（仅查询 `role_data_scope_dept`：`WHERE dept_id = ? AND is_deleted = 0`）
    - `backend/src/main/java/com/riccon/rbac/role/infra/DeptDataScopeReferenceRepositoryImpl.java`（领域仓储实现）
    - `backend/src/test/java/com/riccon/rbac/role/application/DeptDataScopeReferenceServiceTest.java`（与实现同包单元测试）
  - 部门模块仅经 `user/api` 与 `role/api` 公开接口调用 IF-USER-11/IF-ROLE-14，不直接读写 `user_account`/`role_data_scope_dept`；IF-USER-11/IF-ROLE-14 实现仅访问各自模块独占表，不新增 DDL、不改变 HTTP 接口/OpenAPI 契约；删除校验与逻辑删除保持同一本地事务，校验失败保留部门并记录失败操作审计。
  - 同步 TASK §1、§4、§6、§7 明确跨模块公开接口补齐、校验顺序（150004 根部门 → 150006 存在下级 → 150007 存在关联用户 → 150008 被角色数据范围引用）与单元/集成测试要求；`dept_node` 仍沿用 V1 基线逻辑删除与 `delete_token` 唯一键方案（ADR-0007）。
  - task-list 将 `TASK-DEPT-01-02` 任务包链接更新为 `rbac-task-dept-01-02-dept-delete-refs-revised.md`，执行顺序由 7 调整为 8（与执行顺序 7 的 `TASK-ROLE-02-02` 串行，避免共享 MOD-ROLE 写域重叠），与同执行顺序 `TASK-AUDIT-01-01`、`TASK-MENU-01-03` 写域互不重叠可并行调度；`blocked_by`、AC/TC/进度计数与证据列不变，同步版本与变更记录。
- **不采用方案 B（修订 TASK-USER-01-01 与 TASK-ROLE-01-01 重新交付）**：两项任务已通过 G5 并提交基线，重新打开需分别重走 G5 与 Critic，且与当前同一部署单元的部门删除引用约束垂直切片拆散；由 `TASK-DEPT-01-02` 在同一服务内按最小只读接口补齐与 CR-20270101-003、CR-20270102-001 先例一致。
- **不采用方案 C（部门模块直接查询其他模块表）**：违反 TD-RBAC-001 §4.2/§4.3 模块数据主权与公开调用边约束，且 ArchUnit/module boundary 测试禁止。
- 不修改 TD-RBAC-001、API-RBAC-002/003/005、DB-RBAC-001、UIUX-RBAC-001、ADR-0007 等上游基线：IF-USER-11 与 IF-ROLE-14 的能力、接口归属与数据语义已在现行基线定义，本次仅补齐实现写域与任务步骤，不改变任何对外契约。

## 4. 处置

处置结论：已实施文件变更（本 CR、`docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs-revised.md` v1.3、原 v1.2 归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md`、`docs/tasks/rbac/task-list.md`）；机器门禁与独立 Critic 审查结果以实际执行记录为准，当前不预填通过结论。遗留项：TASK-DEPT-01-02 实现代码、测试、JUnit 证据、DELIVERY 与 G5 门禁尚未开始，待 CR 与替代 TASK 通过门禁及独立 Critic 并确认更新后的实现计划后按 sdlc-implement/TDD 实施。

归档路径偏差说明：原 v1.2 原样归档至 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md`，归档文件与 HEAD 原文件字节一致（blob `e12d35fdad41dcc2e34c810d1bab575dd30257ae`）且镜像保留原相对路径；因 `docs/.archive` 属 `.opencode/plugins/sdlc-guard.js` 的 `DEFAULT_PROTECTED_WRITE` 与 `.opencode/opencode.json` edit deny 受保护路径，本工作区无法新建 `docs/.archive/20270102/`，故沿用仓库已有 `docs/.archive/20270101/` 批次并登记该批次偏差（不影响 `LINEAGE-ARCHIVE-TRACE` 与 `BASELINE-IMMUTABLE` 校验）；后续具备权限的人工/工具可迁移至 `docs/.archive/20270102/` 并同步 TASK frontmatter `替代文档` 路径。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：记录 IF-USER-11/IF-ROLE-14 实现缺口、TASK-DEPT-01-02 write_scope 扩展、原 v1.2 归档与 v1.3 替代版本方案、任务清单调度调整与关联文档影响评估 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-DEPT-01-02 | v1.2 | 修改 | TASK-DEPT-01-02 | CR-20270102-002：扩展 write_scope 至 MOD-USER IF-USER-11 与 MOD-ROLE IF-ROLE-14 最小只读公开应用接口/应用/仓储实现与测试路径，补充任务步骤、自测与风险；原 v1.2 原样归档，AC/FR/TC/blocked_by 与业务口径沿用 |
