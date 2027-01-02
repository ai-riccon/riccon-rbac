---
code: CR-20270102-003
template_version: v4.0
version: v1.0
title: TASK-AUDIT-01-01 增补 P11 审计路由注册与导航权限映射写域变更申请
目标文档: TASK-AUDIT-01-01
目标章节: TASK-AUDIT-01-01 第 1 节任务说明、第 4 节开发任务清单、第 5 节实现约束（write_scope）、第 6 节自测要求、第 7 节依赖与风险
提出时间: 2027-01-02
优先级: P1
---

# TASK-AUDIT-01-01 增补 P11 审计路由注册与导航权限映射写域变更申请

> 本文档由 Agent 生成，依据：TASK-AUDIT-01-01 v1.1（docs/.archive/20270101/docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md）、UIUX-RBAC-001 v1.4 §1.2/§2.3/§4.2/§5.2/§5.4、TD-RBAC-001 v1.7 §4.2/§5.3/§7、API-RBAC-007 v1.0 §1/§2、docs/standards/AGENTS.md 任务类型映射、《Agent 协作与交付规约》2.3/4.2 与《文档与知识管理规范》2.4/3.1/4.3。

## 1. 问题

1. **P11A/P11B 路由未挂载导致页面不可达**：`TASK-AUDIT-01-01 v1.1` 的 `write_scope` 包含 `frontend/src/router/modules/audit.ts`，要求交付 P11A/P11B 审计日志页面与路由模块，但当前 `frontend/src/router/index.ts` 仅导入并挂载 `authLoginRoutes`、`passwordRoutes`、`userRoutes`、`roleRoutes`、`menuRoutes`、`deptRoutes`、`authSessionRoutes`、`securityPolicyRoutes` 与 `forbiddenRoutes`，未导入/展开 `auditRoutes`；访问 `/audit` 将落空并命中 `/:pathMatch(.*)*` 重定向到 `/`，P11 页面无法从浏览器路由进入。
2. **审计菜单权限缺少路由映射导致主导航不显示 P11**：当前 `frontend/src/layout/navigation.ts` 的 `ROUTE_GROUPS` 仅包含 `userRoutes`、`roleRoutes`、`menuRoutes`、`deptRoutes`、`authSessionRoutes`、`securityPolicyRoutes`，`collectPermissionRoutes()` 不包含 `sys:audit:query` → `/audit` 映射；API-RBAC-003-13 返回的审计日志菜单节点（权限标识 `sys:audit:query`）在 `buildNavItems` 中因无路由映射被判定不可达，侧栏导航不显示审计日志入口，`firstVisibleLeafRoute` 也不会选择 `/audit`，与 UIUX-RBAC-001 §1.2/§2.3 的 P11 页面访问要求不符。
3. **写域缺口无法在现任务内合规实现**：`TASK-AUDIT-01-01 v1.1` 的 `write_scope` 与 §5 写域表仅含 `frontend/src/views/audit/**`、`frontend/src/api/audit.ts`、`frontend/src/stores/audit.ts`、`frontend/src/router/modules/audit.ts`、`frontend/tests/unit/audit/**` 等路径，不含 `frontend/src/router/index.ts` 与 `frontend/src/layout/navigation.ts`；直接修改将违反任务写域与 `.opencode/plugins/sdlc-guard.js` 写域护栏。后续 `TASK-AUDIT-01-02` 的 `write_scope` 同样不含这两个共享路由/布局文件，`TASK-ROLE-02-02` 已通过 G5 交付路由与导航基础能力并提交基线，不应重新打开。
4. **上游契约无变化**：UIUX-RBAC-001 v1.4 §1.2/§2.3 已将「审计日志」定为一级导航项、两标签共用 `sys:audit:query` 页面访问权限；API-RBAC-003-13 可见菜单树已返回 `permissionCode` 与节点层级；本次仅补齐 P11 页面路由挂载与权限→路由映射的实现写域，不改变任何 HTTP/OpenAPI/DB/UIUX 契约、AC、FR、TC、blocked_by 或既有业务口径。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270102-003-audit-route-navigation-wiring-scope.md --json` 自动计算目标文档、实际变更文档、全部被引用关联文档与缺失项；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 校验。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TASK-AUDIT-01-01 | 本CR修订 | 已同步 | 替代版本 `docs/tasks/rbac/rbac-task-audit-01-01-audit-query-revised.md`（v1.2，frontmatter 含原文档版本 v1.1、变更来源 CR-20270102-003、替代文档及 change-map）；原 v1.1 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md`；`write_scope` 与 §5 写域表增补 `frontend/src/router/index.ts`、`frontend/src/layout/navigation.ts`，同步 §1/§4/§6/§7 任务说明、步骤、自测与风险；按 docpack refresh 刷新 §3 生成区与 UIUX 校验值（生成区 136.3KB 超 64KB 软告警沿用 TASK §7 风险，coverage.complete=true）；AC/FR/TC/blocked_by 与上游业务口径不变 |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 更新 TASK-AUDIT-01-01 任务包链接为 `rbac-task-audit-01-01-audit-query-revised.md`，登记版本 v3.5 与 CR-20270102-003 变更记录；因扩展后的 `frontend/src/layout/navigation.ts` 与 TASK-MENU-01-03 的 `frontend/src/layout/**` 写域重叠，将 TASK-AUDIT-01-01 调整至执行顺序 9 串行，TASK-CONFIG-01-01 与 TASK-CONFIG-02-01 顺延至 10、TASK-AUDIT-01-02 顺延至 11；同步 §6 DIFF-TASKLIST-001 生成区合计为 2,016,218 字节（TASK-AUDIT-01-01 刷新为 136,199 字节）；AC/TC/blocked_by/进度计数不变 |
| TASK-AUDIT-01-02 | 下游 | 核对无需修改 | 核对该任务依赖 TASK-AUDIT-01-01、TASK-CONFIG-01-01 与 TASK-CONFIG-02-01（覆盖 AC-AUDIT-01-05/08/12/13/14 与导出接口）；本 CR 不改变 API-RBAC-007、DB、UIUX 契约、权限标识及 TASK-AUDIT-01-02 的 write_scope/AC/TC/blocked_by；P11 路由挂载后其 views/audit/** 导出交互可直接复用 `/audit` 路由，核对无需修改 |
| TASK-CONFIG-01-01 | 下游 | 核对无需修改 | 核对该任务以 TASK-AUDIT-01-01 为依赖（IF-AUDIT-07 审计写入接口）及 TASK-ROLE-02-01/TASK-AUTH-01-02 依赖；本 CR 不改变审计写入接口、模块边界、AC/TC/blocked_by 与 TASK-CONFIG-01-01 写域，仅调整 task-list 调度顺序顺延至执行顺序 10 以保持依赖顺序 |
| TASK-CONFIG-02-01 | 下游 | 核对无需修改 | 核对该任务以 TASK-AUDIT-01-01 为依赖（IF-AUDIT-07 审计写入接口）及 TASK-ROLE-02-01/TASK-AUTH-01-02 依赖；本 CR 不改变审计写入接口、模块边界、AC/TC/blocked_by 与 TASK-CONFIG-02-01 写域，仅调整 task-list 调度顺序顺延至执行顺序 10 以保持依赖顺序 |

## 3. 建议

- **方案 A（用户确认）**：按 CR 流程以替代版本修订 `TASK-AUDIT-01-01`，保持 `covers_ac`（AC-AUDIT-01-01/02/03/04/06/07/09/10/11/15/16/17/18）、`blocked_by`、`doc_scope`、`allowed_commands`、上游引用与既有业务口径不变：
  - 原 `docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md`（v1.1）原样归档到 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md`；新文件 `docs/tasks/rbac/rbac-task-audit-01-01-audit-query-revised.md`（v1.2；归档基线为 v1.1，新版本不同于归档版本）frontmatter 增加 `原文档版本: v1.1`、`变更来源: CR-20270102-003`、`替代文档: docs/.archive/20270101/docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md`，并按 `LINEAGE-ARCHIVE-TRACE` 填写 change-map。
  - `write_scope` 增补两项最小写域：`frontend/src/router/index.ts`（导入并挂载 `auditRoutes` 到 `AdminLayout` 子路由）与 `frontend/src/layout/navigation.ts`（将 `auditRoutes` 纳入 `ROUTE_GROUPS`，使 `collectPermissionRoutes()` 包含 `sys:audit:query` → `/audit`，参与可见菜单/首个叶子/面包屑计算）。
  - 同步 TASK §1 任务说明、§4 第 7 条开发任务、§5 写域表、§6 自测要求与 §7 依赖说明，明确仅新增 P11 路由注册与权限→路由映射及对应前端单测；按 `docpack refresh --task TASK-AUDIT-01-01` 刷新第 2 节 UIUX 校验值与第 3 节生成区（新增路由/导航关键词触发的 P11 必需投影，生成区 136.3KB 超 64KB 软告警沿用 TASK §7 风险，coverage.complete=true），上游文档版本与业务口径不变。
  - 不修改 `frontend/src/router/index.ts` 既有登录/改密/授权守卫逻辑与 `frontend/src/layout/navigation.ts` 既有排序/过滤/面包屑规则，不新增依赖、不修改 `frontend/package.json`/锁文件、不触碰 `frontend/src/main.ts`；P11 页面仍通过 `/audit` 延迟加载分包。
  - task-list 将 `TASK-AUDIT-01-01` 任务包链接更新为 `rbac-task-audit-01-01-audit-query-revised.md`，登记 CR-20270102-003 与版本 v3.5 变更记录；因扩展后的 `frontend/src/layout/navigation.ts` 与 TASK-MENU-01-03 的 `frontend/src/layout/**` 写域重叠，将 TASK-AUDIT-01-01 调整至执行顺序 9 串行，依赖 TASK-AUDIT-01-01 的 TASK-CONFIG-01-01 与 TASK-CONFIG-02-01 顺延至执行顺序 10、TASK-AUDIT-01-02 顺延至执行顺序 11；AC/TC/blocked_by/进度计数/证据列不变。
- **不采用方案 B（不改写域仅登记偏差）**：P11 页面虽可实现但无法通过路由访问、主导航无审计日志入口，不满足 TASK §1「交付 P11A/P11B 页面」与 UIUX-RBAC-001 §1.2/§2.3 页面访问要求，且没有后续 TASK 承接这两个共享文件写域。
- **不采用方案 C（修订 TASK-ROLE-02-02 或 TASK-AUDIT-01-02 写域）**：`TASK-ROLE-02-02` 已通过 G5 并提交，重开会扩大范围并重审既有路由与授权实现；`TASK-AUDIT-01-02` 依赖本任务且同样不含这两个文件，拆分会导致 P11 路由由非页面任务零散修改；由 `TASK-AUDIT-01-01` 垂直切片内补齐最符合既有 `TASK-MENU-01-03`/`TASK-DEPT-01-02` CR 先例。
- 不修改 TD-RBAC-001、ADR-0005、API-RBAC-003、UIUX-RBAC-001、DB-RBAC-001 等上游基线：页面路径 `/audit`、权限标识 `sys:audit:query`、路由守卫与导航规则均已在现行基线定义，本次仅补齐实现写域与任务步骤，不改变对外契约。

## 4. 处置

处置结论：已实施文件变更（本 CR、`docs/tasks/rbac/rbac-task-audit-01-01-audit-query-revised.md` v1.2、原 v1.1 归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md`、`docs/tasks/rbac/task-list.md`）；机器门禁与独立 Critic 审查结果以实际执行记录为准，当前不预填通过结论。遗留项：TASK-AUDIT-01-01 实现代码、测试、JUnit 证据、DELIVERY 与 G5 门禁尚未开始，待 CR 与替代 TASK 通过门禁及独立 Critic 并确认更新后的实现计划后按 sdlc-implement/TDD 实施。

归档路径偏差说明：原 v1.1 原样归档至 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md`，归档文件与 HEAD 原文件字节一致（blob 保持原文件内容）且镜像保留原相对路径；因 `docs/.archive` 属 `.opencode/plugins/sdlc-guard.js` 的 `DEFAULT_PROTECTED_WRITE` 与 `.opencode/opencode.json` edit deny 受保护路径，本工作区无法新建 `docs/.archive/20270102/`，故沿用仓库已有 `docs/.archive/20270101/` 批次并登记该批次偏差（不影响 `LINEAGE-ARCHIVE-TRACE` 与 `BASELINE-IMMUTABLE` 校验）；后续具备权限的人工/工具可迁移至 `docs/.archive/20270102/` 并同步 TASK frontmatter `替代文档` 路径。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：记录 P11 审计路由未挂载/导航权限映射缺失问题、TASK-AUDIT-01-01 write_scope 扩展至 frontend/src/router/index.ts 与 frontend/src/layout/navigation.ts、原 v1.1 归档与 v1.2 替代版本方案、任务清单链接同步与关联文档影响评估 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-AUDIT-01-01 | v1.1 | 修改 | TASK-AUDIT-01-01 | CR-20270102-003：扩展 write_scope 至 frontend/src/router/index.ts 与 frontend/src/layout/navigation.ts，补充 P11 路由注册/导航映射步骤、自测与风险说明；原 v1.1 归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md，AC/FR/TC/blocked_by/既有业务口径沿用 |
