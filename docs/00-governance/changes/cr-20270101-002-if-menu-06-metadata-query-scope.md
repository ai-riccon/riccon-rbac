---
code: CR-20270101-002
template_version: v4.0
version: v1.0
title: IF-MENU-06 菜单权限项元数据查询公开接口补齐与角色任务写域变更申请
目标文档: TASK-ROLE-01-01
目标章节: TASK-ROLE-01-01 第 1 节任务说明、第 4 节开发任务清单、第 5 节实现约束（write_scope）、第 6 节自测要求、第 7 节依赖与风险、第 8 节完成判据
提出时间: 2027-01-01
优先级: P1
---

# IF-MENU-06 菜单权限项元数据查询公开接口补齐与角色任务写域变更申请

> 本文档由 Agent 生成，依据：TASK-ROLE-01-01 v1.1（docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-01-01-role.md）、API-RBAC-003 v1.1、TD-RBAC-001 v1.7 §4.2/§4.3/§7、API-RBAC-004 v1.1 §1、DB-RBAC-001 v1.10 与《Agent 协作与交付规约》《文档与知识管理规范》。

## 1. 问题

1. **IF-MENU-06 公开接口实现缺口**：`TD-RBAC-001 v1.7 §7` 与 `API-RBAC-004 v1.1 §1` 登记的 `IF-MENU-06`（MOD-MENU 提供、MOD-ROLE 调用）能力为“判定节点自身及全部上级启用状态，返回可分配或生效的菜单与按钮权限项集合”。但 `TASK-MENU-01-01` 交付的 `backend/src/main/java/com/riccon/rbac/menu/api/MenuQueryApi.java` 仅有 `isEffective(long)` 与 `findEffectiveMenuIdsByPermissionCodes(Collection)` 两个方法，无法按菜单标识批量返回节点元数据（`menuId`、`parentId`、`menuName`、`menuType`、`permissionCode`）及自身与祖先的生效状态。
2. **角色任务需求明确依赖该能力**：`TASK-ROLE-01-01 v1.1` 需实现 API-RBAC-003-02 角色详情的 `permissionItems`（含 `menuId`、`parentId`、`menuName`、`menuType`（仅 MENU/BUTTON）、`permissionCode`），以及 API-RBAC-003-03/05 分配权限项时仅接受生效的 MENU/BUTTON、目录（DIRECTORY）、停用/非生效/不存在节点拒绝并返回 `130009`；任务包 §4/§5 已要求权限项校验经 `IF-MENU-06` 公开接口完成，同时角色模块不得直接读写 `menu_node`（TD-RBAC-001 §4.2/§4.3 明确禁止跨模块 Mapper/实体/表访问，只能经对方 `api` 包公开接口）。
3. **任务写域缺口**：`TASK-ROLE-01-01 v1.1` 的 `write_scope` 仅包含 `backend/src/main/java/com/riccon/rbac/role/**`、`user/api/**`、`UserRoleQueryService.java`、`UserRoleQueryMapper.java` 及对应测试；不包含 `backend/src/main/java/com/riccon/rbac/menu/api/**`、`backend/src/main/java/com/riccon/rbac/menu/application/EffectiveMenuQueryService.java` 与菜单模块测试路径，无法合规补齐 MOD-MENU 公开接口实现。
4. **上游文档基线核对**：`TD-RBAC-001 v1.7 §7` 与 `API-RBAC-004 v1.1 §1` 对 `IF-MENU-06` 的既有能力描述已覆盖“返回可分配或生效的菜单与按钮权限项集合”，本次仅为补齐公开接口实现与任务写域，不改变需求、接口 HTTP 契约、数据表结构或业务语义；因此不修订、不归档 TD-RBAC-001、API-RBAC-004、API-RBAC-003、OpenAPI 与 DB-RBAC-001 基线文档，仅按下述方案修订任务包并按关联文档清单评估影响。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270101-002-if-menu-06-metadata-query-scope.md --json` 自动计算：目标文档 1 份（TASK-ROLE-01-01）、实际变更文档 1 份（TASK-ROLE-01-01 替代版本）、被引用关联文档 7 份（6 份引用 TASK-ROLE-01-01 的下游 TASK 与 1 份任务清单 TASKLIST），关联文档缺失 6 项补齐如下；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 校验。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TASK-ROLE-01-01 | 本CR修订 | 已同步 | 替代版本 `docs/tasks/rbac/rbac-task-role-01-01-role-revised.md`（v1.2），原 v1.1 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-01-01-role.md`（归档内容与 git 基线原文件一致）；frontmatter 含 version/原文档版本/变更来源/替代文档；write_scope 增补 `backend/src/main/java/com/riccon/rbac/menu/api/**`、`backend/src/main/java/com/riccon/rbac/menu/application/EffectiveMenuQueryService.java`、`backend/src/test/java/com/riccon/rbac/menu/application/EffectiveMenuQueryServicePermissionNodeTest.java`；明确经 IF-MENU-06 补齐 `MenuQueryApi.findPermissionNodesByIds` 与 `MenuPermissionNode`（元数据/类型/生效性）且角色模块不直读 `menu_node`；AC/FR/TC 与前端范围不变；实测 `lint --path rbac-task-role-01-01-role-revised.md` exit 0 findings=0、`docpack verify --task TASK-ROLE-01-01` exit 0 ok=true（生成区 132.3KB 软预算告警沿用既有登记） |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 更新 TASK-ROLE-01-01 任务包链接为 `rbac-task-role-01-01-role-revised.md`，登记版本 v2.1 与 CR-20270101-002 变更记录；AC/TC/进度计数不变；实测 `lint --path docs/tasks/rbac/task-list.md` exit 0 findings=0、仓库级 `lint --repo-root .` exit 0 findings=0、`trace --repo-root .` exit 0 findings=0 |
| docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md`：仅引用 TASK-ROLE-01-01 作为依赖/审计对象来源，任务包按规则不改不删；本 CR 仅扩展 TASK-ROLE-01-01 写域与 IF-MENU-06 元数据查询实现方式，AC/接口/表结构/依赖顺序与审计任务接线不变；未改写该文档 |
| docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md`：仅引用 TASK-ROLE-01-01 的 IF-ROLE-14/角色数据范围能力，TASK 按规则不改不删；本 CR 不改变角色数据范围语义、接口与任务边界；未改写该文档 |
| docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md`：仅引用 TASK-ROLE-01-01 的 IF-ROLE-15 角色授权清理能力与依赖关系，TASK 按规则不改不删；本 CR 不影响 IF-ROLE-15、role_menu/role_info 语义与菜单删除流程；未改写该文档 |
| docs/tasks/rbac/rbac-task-menu-01-03-menu-status-nav.md | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-menu-01-03-menu-status-nav.md`：仅引用 TASK-ROLE-01-01 作为权限/导航联动依赖，TASK 按规则不改不删；本 CR 仅补齐 IF-MENU-06 元数据批量查询，不改变菜单启停生效口径、权限校验与导航语义；未改写该文档 |
| docs/tasks/rbac/rbac-task-role-02-01-authorization.md | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-role-02-01-authorization.md`：仅以 TASK-ROLE-01-01 为前置依赖，TASK 按规则不改不删；本 CR 不改变角色授权、数据范围、权限集合接口（API-RBAC-003-09 至 13）与 IF-MENU-06 既有生效判定方法语义；未改写该文档 |
| docs/tasks/rbac/rbac-task-user-01-01-user.md | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-user-01-01-user.md`：仅以 TASK-ROLE-01-01 为前置依赖，TASK 按规则不改不删；本 CR 不影响用户模块依赖的角色存在性校验、角色菜单接口契约与数据范围接口；未改写该文档 |

## 3. 建议

- **方案 A（已确认）**：仅修订 `TASK-ROLE-01-01` 替代版本与任务清单，不修改 TD-RBAC-001 / API-RBAC-004 文档。
  - 原 `docs/tasks/rbac/rbac-task-role-01-01-role.md`（v1.1）原样归档到 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-01-01-role.md`；新文件 `docs/tasks/rbac/rbac-task-role-01-01-role-revised.md`（v1.2）frontmatter 增加 `原文档版本: v1.1`、`变更来源: CR-20270101-002`、`替代文档: docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-01-01-role.md`，并按 `LINEAGE-ARCHIVE-TRACE` 填写 change-map。
  - `write_scope` 增补 MOD-MENU 公开接口补齐路径：`backend/src/main/java/com/riccon/rbac/menu/api/**`（新增 `MenuPermissionNode`、扩展 `MenuQueryApi`）、`backend/src/main/java/com/riccon/rbac/menu/application/EffectiveMenuQueryService.java`（实现 `findPermissionNodesByIds`，复用 `MenuNodeRepository` 一次加载实时计算，不缓存）、`backend/src/test/java/com/riccon/rbac/menu/application/EffectiveMenuQueryServicePermissionNodeTest.java`（菜单模块测试）。
  - 公开接口形态（保持既有 `isEffective` 与 `findEffectiveMenuIdsByPermissionCodes` 语义与兼容）：新增 `com.riccon.rbac.menu.api.MenuPermissionNode`（`menuId`、`parentId`、`menuName`、`menuType` 为 `MENU`/`BUTTON` 字符串编码、`permissionCode`、`effective` 为节点自身及全部祖先启用）；`MenuQueryApi.findPermissionNodesByIds` 接收 Long 菜单标识集合，返回其中未删除且类型为 MENU/BUTTON 的节点元数据及当前 `effective`。角色分配权限项时缺失记录或 `effective=false`（含目录、停用节点、停用菜单下自身启用按钮、不存在节点）均返回 130009；角色详情 `permissionItems` 直接映射返回元数据；角色模块仅依赖 `menu/api`，不出现 `menu_node` 表访问、menu 内部层依赖或跨模块 Mapper。
  - 不修改菜单 HTTP 接口（API-RBAC-004-01 至 05）、OpenAPI、数据库表/索引、权限标识与错误码；AC-ROLE-01-01 至 16、TC-ROLE-01-001 至 030、前端 P04 范围与 task-list 状态计数不变。
- **不采用方案 B**：不改写 TD-RBAC-001 / API-RBAC-004 文档版本；理由为现行 IF-MENU-06 能力描述已覆盖“返回可分配或生效的菜单与按钮权限项集合”，调整文档版本会引入无关基线替代与更大范围关联文档同步，不改变本次实现语义。
- **采用同 code 的 TASK 替代版本而非新建新编号 TASK**：本次不新增 AC/FR/功能范围，仅调整 TASK-ROLE-01-01 对 IF-MENU-06 公开接口的实现写域与任务要求；原地改写被 `BASELINE-IMMUTABLE` 阻断，若新建新编号 TASK 会重复覆盖同一 AC/TC 并造成 task-list 任务索引与执行顺序分叉，因此按用户确认采用 `TASK-ROLE-01-01 v1.2` 新文件名替代并原样归档 v1.1，下游 TASK 对 `TASK-ROLE-01-01` 的引用按 code 解析至新活动版本，依赖顺序与 AC 映射不变。
- CR 与替代 TASK 落盘并完成 `change impact` 全量登记后，运行 `lint`、`docpack verify`、`trace`、`stage-check G3/G4 --task TASK-ROLE-01-01` 并对 CR 与替代 TASK 执行独立 Critic 审查；通过后再返回用户确认更新后的 TASK-ROLE-01-01 实现计划，不先开始实现代码。

## 4. 处置

处置结论：已实施文件变更（本 CR、`docs/tasks/rbac/rbac-task-role-01-01-role-revised.md` v1.2、原 v1.1 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-01-01-role.md`、`docs/tasks/rbac/task-list.md` v2.1）。已实测机器门禁：`lint --path docs/00-governance/changes/cr-20270101-002-if-menu-06-metadata-query-scope.md` exit 0 findings=0、`change impact --file docs/00-governance/changes/cr-20270101-002-if-menu-06-metadata-query-scope.md` exit 0 complete=true（changed=1、related=7、missing=0）、`docpack verify --task TASK-ROLE-01-01` exit 0 ok=true、`lint --path docs/tasks/rbac/rbac-task-role-01-01-role-revised.md --path docs/tasks/rbac/task-list.md` exit 0 findings=0、`lint --repo-root .` exit 0 checked=77 findings=0、`trace --repo-root .` exit 0 checked=77 findings=0；`stage-check --phase G3/G4 --task TASK-ROLE-01-01` 在独立 Critic 提交前因缺少本 CR 与替代 TASK 的审查通过记录返回 exit 1（待 `review pack`/独立 Critic/`review submit` 后复跑），不宣称通过。本 CR 与替代 TASK 的独立 Critic 审查记录以 `.sdlc/reviews/` 实际记录为准，未通过前不宣称 Critic 通过。遗留项：TASK-ROLE-01-01 实现代码与测试尚未开始（待 CR 与替代 TASK 通过门禁及独立 Critic 并确认更新后的实现计划后，按 sdlc-implement/TDD 实施）。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-01 | Agent（用户确认） | 初始起草：记录 IF-MENU-06 元数据查询公开接口缺口、TASK-ROLE-01-01 写域扩展与 v1.2 替代版本方案、原 v1.1 归档及关联文档影响评估计划 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-ROLE-01-01 | v1.1 | 修改 | TASK-ROLE-01-01 | 扩展 write_scope 至 MOD-MENU 公开接口补齐路径并明确 IF-MENU-06 元数据/类型/生效性批量查询；原 v1.1 原样归档，AC/FR/TC 沿用 |
