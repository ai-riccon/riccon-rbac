---
code: CR-20270101-004
template_version: v4.0
version: v1.0
title: IF-MENU-06 全量菜单节点查询公开接口补齐与 TASK-ROLE-02-01 写域变更申请
目标文档: TASK-ROLE-02-01
目标章节: TASK-ROLE-02-01 第 1 节任务说明、第 4 节开发任务清单、第 5 节实现约束（write_scope）、第 6 节自测要求、第 7 节依赖与风险
提出时间: 2027-01-01
优先级: P1
---

# IF-MENU-06 全量菜单节点查询公开接口补齐与 TASK-ROLE-02-01 写域变更申请

> 本文档由 Agent 生成，依据：TASK-ROLE-02-01 v1.1（docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-02-01-authorization.md）、API-RBAC-003 v1.1 §2.2/§2.3 API-RBAC-003-09 至 API-RBAC-003-13、TD-RBAC-001 v1.7 §4.2/§4.3/§7 IF-MENU-06、API-RBAC-004 v1.1 §1、DB-RBAC-001 v1.10 §4.2 DQ-06/DQ-08、ADR-0005、ADR-0008 与《Agent 协作与交付规约》《文档与知识管理规范》。

## 1. 问题

1. **IF-ROLE-09 权限集合查询缺少全量节点枚举能力**：`API-RBAC-003-09` 与 `TASK-ROLE-02-01` 要求内置超级管理员角色返回全部生效菜单与按钮权限标识；当前 `MOD-MENU` 公开接口 `MenuQueryApi`（`backend/src/main/java/com/riccon/rbac/menu/api/MenuQueryApi.java`）仅提供 `isEffective(long)`、`findEffectiveMenuIdsByPermissionCodes`（入参为权限标识字符串集合）与 `findPermissionNodesByIds`（入参为菜单标识 Long 集合），后两者均需调用方先给出权限标识或菜单标识集合，无法枚举系统中全部未删除菜单节点及其生效状态与权限标识；`TASK-MENU-01-01` 交付的 `MenuPermissionNode` 仅覆盖 MENU/BUTTON 且不含目录与排序/版本/创建时间元数据。
2. **IF-ROLE-13 可见菜单与按钮树缺少目录与节点元数据**：`API-RBAC-003-13` 要求返回 `MenuTreeNode`（menuId、parentId、menuName、menuType 含 DIRECTORY/MENU/BUTTON、permissionCode、displayOrder、enableStatus、version、createTime、children），并保留可见菜单与按钮的全部生效祖先目录/菜单节点维持树层级，同级按 displayOrder 升序、createTime 升序、menuId 升序排序；现有 `MenuQueryApi` 既不返回 DIRECTORY 节点，也不返回 displayOrder/createTime/version/enableStatus，MOD-ROLE 无法在不直接读写 `menu_node` 的前提下构造该树。
3. **任务写域缺口**：`TASK-ROLE-02-01 v1.1` 的 `write_scope` 仅包含 `backend/src/main/java/com/riccon/rbac/role/**`、`backend/src/test/java/com/riccon/rbac/role/**` 等路径，不包含 `backend/src/main/java/com/riccon/rbac/menu/api/**`、`backend/src/main/java/com/riccon/rbac/menu/application/EffectiveMenuQueryService.java` 与菜单模块测试路径；按 TD-RBAC-001 §4.2/§4.3 与 `TRACE` 模块边界约束，MOD-ROLE 不得跨模块直接读写 `menu_node` 或依赖 `menu.application/domain/infra/interfaces` 内部包，只能经公开 `api` 包调用（`RoleModuleBoundaryArchTest`、`ModuleBoundaryArchTest` 强制校验）。
4. **上游基线核对**：TD-RBAC-001 v1.7 §7 登记的 IF-MENU-06 能力为“生效菜单与按钮权限项查询/校验（内部能力：判定节点自身及全部上级启用状态，返回可分配/生效权限项集合）”，API-RBAC-003 v1.1 §2.2/§2.3 已明确定义 IF-ROLE-09 与 IF-ROLE-13 的响应字段与排序口径；本次补齐的 `MenuQueryApi.findAllNodes()` 为 IF-MENU-06 的内部公开实现方法：其返回的未删除节点清单（含目录、停用节点及排序/版本/创建时间元数据与 `effective` 标记）仅用于实时计算节点自身及祖先启用状态、返回生效权限项集合与构造可见树所需祖先层级；对调用方有效的权限项仍限定为 `effective=true` 且类型为 MENU/BUTTON、权限标识非空的节点，目录与停用/非生效节点不得作为可分配或生效权限项（MOD-ROLE 严格按该口径过滤），因此不超出 IF-MENU-06 登记能力边界。本次仅补齐公开接口实现与任务写域，并同步 TASK-ROLE-02-01 上游引用为当前活动基线（API-RBAC-001 v1.2、API-RBAC-003 v1.1、API-RBAC-006 v1.2、DB-RBAC-001 v1.10），不改变需求、接口 HTTP 契约、数据表结构或业务语义，因此不修订、不归档 TD-RBAC-001、API-RBAC-003/004、OpenAPI 与 DB-RBAC-001 基线文档，仅按下述方案修订任务包并按关联文档清单评估影响。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270101-004-if-menu-06-full-node-query-scope.md --json` 自动计算目标文档、实际变更文档、全部被引用关联文档与缺失项；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 校验。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TASK-ROLE-02-01 | 本CR修订 | 已同步 | 替代版本 `docs/tasks/rbac/rbac-task-role-02-01-authorization-revised.md`（v1.2，frontmatter 含 version/原文档版本/变更来源/替代文档及 change-map）；原 v1.1 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-02-01-authorization.md`；write_scope 增补 `backend/src/main/java/com/riccon/rbac/menu/api/**`、`backend/src/main/java/com/riccon/rbac/menu/application/EffectiveMenuQueryService.java`、`backend/src/test/java/com/riccon/rbac/menu/application/EffectiveMenuQueryServiceNodeCatalogTest.java`；明确 IF-MENU-06 新增 `MenuNodeDetails` 与 `MenuQueryApi.findAllNodes()`、补充 §1/§4/§5/§6/§7 实现要求，并将上游引用同步为当前活动基线（API-RBAC-001 v1.2、API-RBAC-003 v1.1、API-RBAC-006 v1.2、DB-RBAC-001 v1.10）；AC/FR/TC 与业务口径不变 |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 更新 TASK-ROLE-02-01 任务包链接为 `rbac-task-role-02-01-authorization-revised.md`，登记版本 v2.5 与 CR-20270101-004 变更记录；AC/TC/进度计数与执行顺序不变 |
| docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md | 下游 | 核对无需修改 | 核对仅以 TASK-ROLE-02-01 为依赖（权限校验与完整账号权限），本 CR 仅扩展 IF-MENU-06 公开接口实现写域，不改变 IF-ROLE-09 至 IF-ROLE-13 HTTP 契约、权限语义与依赖关系；未改写该 TASK |
| docs/tasks/rbac/rbac-task-config-01-01-dictionary.md | 下游 | 核对无需修改 | 核对仅以 TASK-ROLE-02-01 为依赖（IF-ROLE-12 权限校验），本 CR 不改变权限校验接口语义、错误码与任务边界；未改写该 TASK |
| docs/tasks/rbac/rbac-task-config-02-01-parameter.md | 下游 | 核对无需修改 | 核对仅以 TASK-ROLE-02-01 为依赖（IF-ROLE-12 权限校验），本 CR 不改变权限校验接口语义、错误码与任务边界；未改写该 TASK |
| docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup-revised.md | 下游 | 核对无需修改 | 核对仅以 TASK-ROLE-02-01 为串行调度约束并依赖 MOD-ROLE 写域；本 CR 增补的菜单公开接口补齐路径（menu/api/**、EffectiveMenuQueryService.java、menu 模块测试）位于其已声明的 `backend/src/main/java/com/riccon/rbac/menu/**` 与 `backend/src/test/java/com/riccon/rbac/menu/**` 写域内，写域存在重叠；task-list 已将 TASK-ROLE-02-01（执行顺序 4）与 TASK-MENU-01-02（执行顺序 5，已交付）串行调度，不产生并行冲突，IF-ROLE-15 语义与执行顺序不变；未改写该 TASK |
| docs/tasks/rbac/rbac-task-menu-01-03-menu-status-nav.md | 下游 | 核对无需修改 | 核对仅以 TASK-ROLE-02-01 为依赖/权限导航联动前置，本 CR 不改变菜单启停生效口径、IF-ROLE-09/12/13 契约与导航语义；未改写该 TASK |
| docs/tasks/rbac/rbac-task-role-02-02-console-enforcement.md | 下游 | 核对无需修改 | 核对以 TASK-ROLE-02-01 交付的 IF-ROLE-09 至 IF-ROLE-13 与 P12 为集成前提，本 CR 仅补齐 IF-MENU-06 全量节点查询实现方式，接口路径/响应字段/错误码/页面契约与依赖关系不变；未改写该 TASK |
| docs/tasks/rbac/rbac-task-user-01-01-user.md | 下游 | 核对无需修改 | 核对以 TASK-ROLE-02-01 的 IF-ROLE-10/11 数据范围能力为依赖，本 CR 不改变数据范围合并/判定算法、公开接口签名或表结构；未改写该 TASK |

## 3. 建议

- **方案 A（采用）**：仅修订 `TASK-ROLE-02-01` 替代版本与任务清单，不修改 TD-RBAC-001 / API-RBAC-003 / API-RBAC-004 文档。
  - 原 `docs/tasks/rbac/rbac-task-role-02-01-authorization.md`（v1.1）原样归档到 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-02-01-authorization.md`；新文件 `docs/tasks/rbac/rbac-task-role-02-01-authorization-revised.md`（v1.2）frontmatter 增加 `原文档版本: v1.1`、`变更来源: CR-20270101-004`、`替代文档: docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-02-01-authorization.md`，并按 `LINEAGE-ARCHIVE-TRACE` 填写 change-map。
  - `write_scope` 增补 MOD-MENU 公开接口补齐路径：`backend/src/main/java/com/riccon/rbac/menu/api/**`（新增公开记录 `MenuNodeDetails`、扩展 `MenuQueryApi.findAllNodes()`）、`backend/src/main/java/com/riccon/rbac/menu/application/EffectiveMenuQueryService.java`（实现 `findAllNodes`，复用 `MenuNodeRepository.findAllActive()` 一次加载实时计算节点自身与全部祖先启用状态，不缓存）、`backend/src/test/java/com/riccon/rbac/menu/application/EffectiveMenuQueryServiceNodeCatalogTest.java`（菜单模块单元测试）。
  - 公开接口形态（保持既有 `isEffective`、`findEffectiveMenuIdsByPermissionCodes` 与 `findPermissionNodesByIds` 语义与兼容）：新增 `com.riccon.rbac.menu.api.MenuNodeDetails`（`menuId`、`parentId`、`menuName`、`menuType` 为 `DIRECTORY`/`MENU`/`BUTTON` 字符串编码、`permissionCode` 可为空、`displayOrder`、`enableStatus` 为 `ENABLED`/`DISABLED` 字符串编码、`version`、`createTime` 为 UTC+8 ISO 8601 字符串、`effective` 为节点自身及全部祖先启用）；`MenuQueryApi.findAllNodes()` 返回全部未删除菜单节点（含目录/菜单/按钮）的上述元数据与当前 `effective`。`findAllNodes()` 是 IF-MENU-06 的内部实现方法，不代表全部节点均可作为权限项：调用方必须仅将 `effective=true` 且类型为 MENU/BUTTON、`permissionCode` 非空的节点作为生效/可分配权限项，目录与停用/非生效节点仅用于祖先层级保留与实时生效计算，不纳入 IF-ROLE-09 权限标识集合、不作为 IF-ROLE-12 放行依据；角色模块仅依赖 `menu/api`，不出现 `menu_node` 表访问、menu 内部层依赖或跨模块 Mapper。
  - 不修改菜单 HTTP 接口（API-RBAC-004-01 至 05）、OpenAPI、数据库表/索引、权限标识与错误码；AC-ROLE-02-01 至 21、TC-ROLE-02-001 至 025、前端 P12 范围与 task-list 状态计数不变。
- **不采用方案 B**：不改写 TD-RBAC-001 / API-RBAC-003 / API-RBAC-004 文档版本；理由为现行 IF-MENU-06 能力描述已覆盖“返回可分配/生效权限项集合”与菜单/按钮生效查询，调整文档版本会引入无关基线替代与更大范围关联文档同步，不改变本次实现语义。
- **采用同 code 的 TASK 替代版本而非新建新编号 TASK**：本次不新增 AC/FR/功能范围，仅调整 TASK-ROLE-02-01 对 IF-MENU-06 全量节点查询公开接口的实现写域与任务要求；原地改写被 `BASELINE-IMMUTABLE` 阻断，若新建新编号 TASK 会重复覆盖同一 AC/TC 并造成 task-list 任务索引与执行顺序分叉，因此按方案采用 `TASK-ROLE-02-01 v1.2` 新文件名替代并原样归档 v1.1，下游 TASK 对 `TASK-ROLE-02-01` 的引用按 code 解析至新活动版本，依赖顺序与 AC 映射不变。
- CR 与替代 TASK 落盘并完成 `change impact` 全量登记后，运行 `lint`、`docpack verify`、`trace`、`stage-check G3/G4 --task TASK-ROLE-02-01` 并对 CR 与替代 TASK 执行独立 Critic 审查；通过后再返回用户确认更新后的 TASK-ROLE-02-01 实现计划，不先开始实现代码。

## 4. 处置

处置结论：已实施文件变更（本 CR、`docs/tasks/rbac/rbac-task-role-02-01-authorization-revised.md` v1.2、原 v1.1 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-02-01-authorization.md`、`docs/tasks/rbac/task-list.md` v2.5）。机器门禁与独立 Critic 审查结果以实际执行记录为准，当前不预填通过结论。遗留项：TASK-ROLE-02-01 实现代码、测试、JUnit 证据、DELIVERY 与 G5 门禁尚未开始，待 CR 与替代 TASK 通过门禁及独立 Critic 并确认更新后的实现计划后按 sdlc-implement/TDD 实施。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-01 | Agent（用户确认） | 初始起草：记录 IF-MENU-06 全量节点查询公开接口缺口、TASK-ROLE-02-01 写域扩展与 v1.2 替代版本方案、原 v1.1 归档及关联文档影响评估计划 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-ROLE-02-01 | v1.1 | 修改 | TASK-ROLE-02-01 | 扩展 write_scope 至 MOD-MENU IF-MENU-06 全量菜单节点查询公开接口补齐路径并明确全量节点元数据/生效性查询；原 v1.1 原样归档，AC/FR/TC 沿用 |
