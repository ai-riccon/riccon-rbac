---
code: CR-20270101-003
template_version: v4.0
version: v1.0
title: TASK-MENU-01-02 增补 MOD-ROLE IF-ROLE-15 公开应用接口实现写域与步骤变更申请
目标文档: TASK-MENU-01-02
目标章节: TASK-MENU-01-02 第 1 节任务说明、第 4 节开发任务清单、第 5 节实现约束（write_scope）、第 6 节自测要求、第 7 节依赖与风险
提出时间: 2027-01-01
优先级: P1
---

# TASK-MENU-01-02 增补 MOD-ROLE IF-ROLE-15 公开应用接口实现写域与步骤变更申请

> 本文档由 Agent 生成，依据：TASK-MENU-01-02 v1.2（docs/.archive/20270101/docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md）、TASK-ROLE-01-01 v1.2 交付说明、TD-RBAC-001 v1.7 §4.2/§4.3/§7、API-RBAC-003 v1.1 §1、API-RBAC-004 v1.0 §2、DB-RBAC-001 v1.10 §4.2 DQ-10、ADR-0005、ADR-0007 与《Agent 协作与交付规约》《文档与知识管理规范》。

## 1. 问题

1. **IF-ROLE-15 实现缺口**：`TD-RBAC-001 v1.7 §7` 与 `API-RBAC-003 v1.1 §1` 将 IF-ROLE-15 登记为 MOD-ROLE 提供给 MOD-MENU 的进程内公开应用接口：菜单节点删除时清理全部角色对该节点的授权，返回受影响角色数，并在同一事务内将受影响角色（去重）的 `role_info.version` 各加 1。当前仓库 `backend/src/main/java/com/riccon/rbac/role/api/` 仅有 `PermissionCheckService`（IF-ROLE-12），`role/application`、`role/domain`、`role/infra` 中不存在 IF-ROLE-15 公开接口或 `role_menu` 按菜单节点清理、受影响角色版本递增实现；`TASK-ROLE-01-01` 交付说明 §4 明确未实现菜单删除清理角色授权范围，仅在衔接点说明由 `TASK-MENU-01-02` 调用 IF-ROLE-15。
2. **TASK-MENU-01-02 写域与任务依赖缺口**：`TASK-MENU-01-02 v1.2` 要求删除菜单/按钮节点时在同一本地事务调用 IF-ROLE-15 并递增受影响角色版本，且规定菜单模块只调用 `IF-ROLE-15` 公开应用接口、不直接读写 `role_menu`/`role_info` 表；但该任务 `write_scope` 仅含 `menu/**` 与前端菜单路径，不含 MOD-ROLE 公开接口/应用/仓储实现与测试路径。若不扩展写域，直接实现 IF-ROLE-15 将越界；若在菜单模块直接访问 `role_menu`/`role_info` 则违反 TD-RBAC-001 §4.2/§4.3 模块数据主权与跨模块调用边约束。
3. **依赖说明与仓库状态不一致**：`TASK-MENU-01-02 v1.2` 第 7 节称依赖“TASK-ROLE-01-01 的角色授权数据与 IF-ROLE-15 真实实现”，但 `TASK-ROLE-01-01` 已交付基线未包含 IF-ROLE-15；`TASK-ROLE-02-01` 任务范围也不含 IF-ROLE-15 实现。需按方案 A 由 `TASK-MENU-01-02` 在同一服务内同时实现 MOD-ROLE IF-ROLE-15 公开接口并完成菜单删除联动，保持 `AC-MENU-01-10`、`blocked_by` 与既有业务口径不变。
4. **调度写域冲突**：扩展后 `TASK-MENU-01-02` 与 `TASK-ROLE-02-01` 的 `write_scope` 均覆盖 `role/**` 相关路径，按同执行顺序写域不得重叠的约束，需调整 task-list 执行顺序使二者串行。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270101-003-if-role-15-task-scope.md --json` 自动计算目标文档、实际变更文档、全部被引用关联文档与缺失项；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 校验。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TASK-MENU-01-02 | 本CR修订 | 已同步 | 替代版本 `docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup-revised.md`（v1.3，frontmatter 含原文档版本 v1.2、变更来源 CR-20270101-003、替代文档及完整 change-map）；原 v1.2 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md`；write_scope 增补 MOD-ROLE IF-ROLE-15 公开接口/应用/仓储/测试路径并同步 §1/§4/§5/§6/§7；实测 `docpack verify --task TASK-MENU-01-02` exit 0 ok=true（生成区 100.2KB 软预算告警、coverage.complete=true、TASK-CONTEXT-INCOMPLETE/TASK-SLICE-SET-MATCH 清零） |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 更新 TASK-MENU-01-02 链接为 `rbac-task-menu-01-02-menu-role-cleanup-revised.md`、版本 v2.3，执行顺序 5 与 TASK-USER-01-01 并行、TASK-ROLE-02-01 执行顺序 4 串行，登记 CR-20270101-003；AC/TC/进度计数与 blocked_by 不变；实测 `lint --path docs/tasks/rbac/task-list.md` exit 0 findings=0、`trace --repo-root .` exit 0 findings=0 |

## 3. 建议

- **方案 A（用户确认）**：按 CR 流程以替代版本修订 `TASK-MENU-01-02`，保持 `AC-MENU-01-10`、`blocked_by`、上游引用与既有业务口径不变：
  - 原 `docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md`（v1.2）原样归档到 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md`；新文件 `docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup-revised.md`（v1.3；归档基线实际为 v1.2，按门禁版本规则新版本须不同于归档版本）frontmatter 增加 `原文档版本: v1.2`、`变更来源: CR-20270101-003`、`替代文档: docs/.archive/20270101/docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md`，并按 `LINEAGE-ARCHIVE-TRACE` 填写 change-map。
  - `write_scope` 增补 MOD-ROLE 实现 IF-ROLE-15 所需路径：`backend/src/main/java/com/riccon/rbac/role/api/RoleMenuCleanupService.java`、`backend/src/main/java/com/riccon/rbac/role/application/RoleMenuCleanupServiceImpl.java`、`backend/src/main/java/com/riccon/rbac/role/domain/RoleRepository.java`、`backend/src/main/java/com/riccon/rbac/role/infra/RoleMapper.java`、`backend/src/main/java/com/riccon/rbac/role/infra/RolePermissionMapper.java`、`backend/src/main/java/com/riccon/rbac/role/infra/RoleRepositoryImpl.java`、`backend/src/test/java/com/riccon/rbac/role/**`；并同步 §1/§4/§5/§6/§7 明确 IF-ROLE-15 同事务实现、角色版本递增、测试与风险。
  - 菜单模块仅经 `role/api` 调用 IF-ROLE-15，不直接读写 `role_menu`/`role_info`；IF-ROLE-15 实现仅访问 MOD-ROLE 自有表，不新增 DDL，不改变 API/DB/UIUX 上游文档语义。
  - task-list 将 `TASK-MENU-01-02` 调整至执行顺序 5 与 `TASK-USER-01-01` 并行（写域互不重叠），`TASK-ROLE-02-01` 保留执行顺序 4 串行，二者共享 MOD-ROLE 写域不再并行；`blocked_by` 不变，AC/TC/进度计数不变。
- **不采用方案 B（新建独立 TASK）**：不新建额外 TASK，避免同一 `AC-MENU-01-10` 被重复覆盖、任务索引与 `blocked_by` 链分叉及交付周期增加；本任务在同一部署单元内端到端交付 IF-ROLE-15 与菜单清理联动符合垂直切片要求。
- 不修改 TD-RBAC-001、API-RBAC-003、API-RBAC-004、DB-RBAC-001、UIUX-RBAC-001 等上游基线：IF-ROLE-15 能力与 HTTP/数据库/UI 契约语义已在现行基线定义，本次仅补齐实现写域与任务步骤。

## 4. 处置

处置结论：已实施文件变更（本 CR、`docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup-revised.md` v1.3、原 v1.2 归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md`、`docs/tasks/rbac/task-list.md` v2.3）；机器门禁与独立 Critic 审查结果以实际执行记录为准，当前不预填通过结论。遗留项：TASK-MENU-01-02 实现代码、测试、JUnit 证据、DELIVERY 与 G5 门禁尚未开始，待 CR 与替代 TASK 通过门禁及独立 Critic 并确认更新后的实现计划后按 sdlc-implement/TDD 实施。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-01 | Agent（用户确认） | 初始起草：记录 IF-ROLE-15 实现缺口、TASK-MENU-01-02 write_scope 扩展、原 v1.2 归档与 v1.3 替代版本方案、任务清单调度调整与关联文档影响评估 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-MENU-01-02 | v1.2 | 修改 | TASK-MENU-01-02 | CR-20270101-003：扩展 write_scope 至 MOD-ROLE IF-ROLE-15 公开接口/应用/仓储实现与测试路径，补充任务步骤与自测；原 v1.2 原样归档，AC/FR/TC/blocked_by 与业务口径沿用 |
