---
code: CR-20270102-005
template_version: v4.0
version: v1.0
title: TASK-CONFIG-02-01 增补 P10 参数路由注册、导航权限映射与接口测试类写域变更申请
目标文档: TASK-CONFIG-02-01
目标章节: TASK-CONFIG-02-01 第 1 节任务说明、第 4 节开发任务清单、第 5 节实现约束（write_scope）、第 6 节自测要求、第 7 节依赖与风险
提出时间: 2027-01-02
优先级: P1
---

# TASK-CONFIG-02-01 增补 P10 参数路由注册、导航权限映射与接口测试类写域变更申请

> 本文档由 Agent 生成，依据：TASK-CONFIG-02-01 v1.0（docs/tasks/rbac/rbac-task-config-02-01-parameter.md）、UIUX-RBAC-001 v1.4 §1.1/§1.3/§2.3/§4.2/§5.4、TD-RBAC-001 v1.7 §4.2、API-RBAC-006 v1.2 §1/§2、docs/testing/rbac/config-feat-02-test-cases.md §1、docs/standards/AGENTS.md 任务类型映射、《Agent 协作与交付规约》2.3/4.2 与《文档与知识管理规范》2.4/3.1/4.3。

## 1. 问题

1. **P10 参数管理路由未挂载导致页面不可达**：`TASK-CONFIG-02-01 v1.0` 的 `write_scope` 包含 `frontend/src/router/modules/config-param.ts`，要求交付 P10 参数管理页面与路由模块，但当前 `frontend/src/router/index.ts` 未导入/展开 `configParamRoutes`；访问 UIUX-RBAC-001 v1.4 §1.1 定义的 P10 路径 `/params` 将落空并命中 `/:pathMatch(.*)*` 重定向到 `/`，P10 页面无法从浏览器路由进入。
2. **参数管理菜单权限缺少路由映射导致主导航不显示 P10**：当前 `frontend/src/layout/navigation.ts` 的 `ROUTE_GROUPS` 不包含参数路由模块，`collectPermissionRoutes()` 不含 UIUX-RBAC-001 v1.4 §1.3 定义的 `sys:param:list` → `/params` 映射；API-RBAC-003-13 返回的参数管理菜单节点（权限标识 `sys:param:list`）在 `buildNavItems` 中因无路由映射被判不可达，侧栏导航不显示参数管理入口，`firstVisibleLeafRoute` 也不会选择 `/params`，与 UIUX-RBAC-001 §1.3/§2.3 不符。
3. **写域缺口无法在现任务内合规实现**：`TASK-CONFIG-02-01 v1.0` 的 `write_scope` 与 §5 写域表不含 `frontend/src/router/index.ts` 与 `frontend/src/layout/navigation.ts`；直接修改将越界。
4. **接口测试类包路径与写域不一致导致 TC 自动化标识不可落地**：`docs/testing/rbac/config-feat-02-test-cases.md` 为 `TC-CONFIG-02-001` 至 `TC-CONFIG-02-022` 登记的自动化测试标识均为 `com.riccon.rbac.config.ParamApiIT#方法名`，该类的源文件须位于 `backend/src/test/java/com/riccon/rbac/config/ParamApiIT.java`；但 `TASK-CONFIG-02-01 v1.0` 的 `write_scope` 仅含 `backend/src/test/java/com/riccon/rbac/config/param/**`（包 `com.riccon.rbac.config.param`），按现有写域无法放置 `com.riccon.rbac.config.ParamApiIT`，`trace --junit` 精确匹配自动化标识时将全部报缺失。需最小增补该单一测试类文件路径，辅助测试夹具与支撑类仍放在 `backend/src/test/java/com/riccon/rbac/config/param/**`。
5. **上游契约无变化**：UIUX-RBAC-001 v1.4 §1.1 已定义 P10 页面路径 `/params`，§1.3 已定义 P10 页面权限 `sys:param:list` 与写权限映射，API-RBAC-006 v1.2 §1/§2 与 OpenAPI 3.1 契约已覆盖 API-RBAC-006-11 至 17，本次仅补齐 P10 路由挂载、权限→路由映射与接口测试类写域，不改变任何 HTTP/OpenAPI/DB/UIUX 契约、AC、FR、TC、blocked_by 或既有业务口径。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270102-005-param-scope-and-route-wiring.md --json` 自动计算目标文档、实际变更文档、全部被引用关联文档与缺失项；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 校验。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TASK-CONFIG-02-01 | 本CR修订 | 已同步 | 替代版本 `docs/tasks/rbac/rbac-task-config-02-01-parameter-revised.md`（v1.1，frontmatter 含原文档版本 v1.0、变更来源 CR-20270102-005、替代文档及 change-map）；原 v1.0 原样归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-config-02-01-parameter.md`；`write_scope` 与 §5 写域表增补 `backend/src/test/java/com/riccon/rbac/config/ParamApiIT.java`、`frontend/src/router/index.ts`、`frontend/src/layout/navigation.ts`，同步 §1/§4/§6/§7 任务说明、步骤、自测与风险；按 docpack refresh 刷新 §3 生成区；AC/FR/TC/blocked_by 与上游业务口径不变 |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 更新 TASK-CONFIG-02-01 任务包链接为 `rbac-task-config-02-01-parameter-revised.md`，因与已交付 TASK-CONFIG-01-01 共享 `frontend/src/router/index.ts` 与 `frontend/src/layout/navigation.ts` 写域，将 TASK-CONFIG-02-01 调整至执行顺序 11 串行、TASK-AUDIT-01-02 顺延至执行顺序 12；登记 CR-20270102-005 与版本变更记录，并在 §6 说明写域增补与 docpack 刷新结果；AC/TC/blocked_by/进度计数不变 |
| TASK-AUDIT-01-02 | 下游 | 核对无需修改 | 核对该任务依赖 TASK-AUDIT-01-01、TASK-CONFIG-01-01 与 TASK-CONFIG-02-01（配置类审计）；本 CR 不改变 API-RBAC-006 参数接口、IF-AUDIT-07 写入接口、AC/TC/blocked_by 与 TASK-AUDIT-01-02 写域，核对无需修改 |

## 3. 建议

- **方案 A（推荐）**：按 CR 流程以替代版本修订 `TASK-CONFIG-02-01`，保持 `covers_ac`（AC-CONFIG-02-01 至 AC-CONFIG-02-12）、`blocked_by`、`doc_scope`、`allowed_commands`、上游引用与既有业务口径不变：
  - 原 `docs/tasks/rbac/rbac-task-config-02-01-parameter.md`（v1.0）原样归档到 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-config-02-01-parameter.md`；新文件 `docs/tasks/rbac/rbac-task-config-02-01-parameter-revised.md`（v1.1；frontmatter 增加 `原文档版本: v1.0`、`变更来源: CR-20270102-005`、`替代文档: docs/.archive/20270101/docs/tasks/rbac/rbac-task-config-02-01-parameter.md`），并按 `LINEAGE-ARCHIVE-TRACE` 填写 change-map。
  - `write_scope` 增补三项最小写域：`frontend/src/router/index.ts`（导入并挂载参数路由到 `AdminLayout` 子路由）、`frontend/src/layout/navigation.ts`（将参数路由纳入 `ROUTE_GROUPS`，使 `collectPermissionRoutes()` 包含 `sys:param:list` → `/params`）、`backend/src/test/java/com/riccon/rbac/config/ParamApiIT.java`（承载 TC-CONFIG-02 规格要求的 `com.riccon.rbac.config.ParamApiIT` 集成测试类，辅助夹具与幂等矩阵支撑类可置于既有 `config/param/**` 写域）。
  - 同步 TASK §1 任务说明、§4 第 6/7 条开发任务、§5 写域表、§6 自测要求与 §7 依赖风险，明确仅新增 P10 路由注册、权限→路由映射与接口测试类文件路径；按 `docpack refresh --task TASK-CONFIG-02-01` 刷新第 3 节生成区与引用校验值，上游文档版本与业务口径不变。
  - 不修改 `frontend/src/router/index.ts` 既有登录/改密/授权守卫逻辑与 `frontend/src/layout/navigation.ts` 既有排序/过滤/面包屑规则，不新增依赖、不修改 `frontend/package.json`/锁文件、不触碰 `frontend/src/main.ts`；P10 页面仍通过 `/params` 延迟加载分包。
  - task-list 将 `TASK-CONFIG-02-01` 任务包链接更新为 `rbac-task-config-02-01-parameter-revised.md`，登记 CR-20270102-005、版本变更与调度说明；AC/TC/blocked_by/进度计数/证据列不变。
- **不采用方案 B（不改写域仅登记偏差）**：P10 页面虽可实现但无法通过路由访问、主导航无参数管理入口，不满足 TASK §1「交付 P10 参数管理页面」与 UIUX-RBAC-001 §1.1/§1.3/§2.3；且 `com.riccon.rbac.config.ParamApiIT` 无法在写域内创建，TC-CONFIG-02 自动化标识无法通过 `trace --junit` 校验。
- **不采用方案 C（修改 TC 自动化标识包名）**：修改 `config-feat-02-test-cases.md` 需要测试设计 CR 且影响既有 TC 基线；最小补齐 TASK 写域并在 `com.riccon.rbac.config.ParamApiIT` 实现测试更符合既有 TC 基线。
- 不修改 TD-RBAC-001、API-RBAC-006、DB-RBAC-001、UIUX-RBAC-001 等上游基线：页面路径 `/params`、权限标识 `sys:param:*`、状态码与错误码均已在现行基线定义，本次仅补齐实现写域与任务步骤，不改变对外契约。

## 4. 处置

处置结论：已实施文件变更（本 CR、`docs/tasks/rbac/rbac-task-config-02-01-parameter-revised.md` v1.1、原 v1.0 归档 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-config-02-01-parameter.md`、`docs/tasks/rbac/task-list.md`）；机器门禁与独立 Critic 审查结果以实际执行记录为准，当前不预填通过结论。遗留项：TASK-CONFIG-02-01 实现代码、测试、JUnit 证据、DELIVERY 与 G5 门禁尚未开始，待 CR 与替代 TASK 通过门禁及独立 Critic 并确认更新后的实现计划后按 sdlc-implement/TDD 实施。

归档路径偏差说明：原 v1.0 原样归档至 `docs/.archive/20270101/docs/tasks/rbac/rbac-task-config-02-01-parameter.md`，归档文件与 HEAD 原文件字节一致且镜像保留原相对路径；因 `docs/.archive` 属 `.opencode/plugins/sdlc-guard.js` 的 `DEFAULT_PROTECTED_WRITE` 与 `.opencode/opencode.json` edit deny 受保护路径，本工作区无法新建 `docs/.archive/20270102/`，故沿用仓库已有 `docs/.archive/20270101/` 批次并登记该批次偏差（不影响 `LINEAGE-ARCHIVE-TRACE` 与 `BASELINE-IMMUTABLE` 校验）；后续具备权限的人工/工具可迁移至 `docs/.archive/20270102/` 并同步 TASK frontmatter `替代文档` 路径。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：记录 P10 参数路由未挂载/导航权限映射缺失与 TC 接口测试类包路径写域缺口，扩展 TASK-CONFIG-02-01 write_scope 至 frontend/src/router/index.ts、frontend/src/layout/navigation.ts 与 backend/src/test/java/com/riccon/rbac/config/ParamApiIT.java，原 v1.0 归档与 v1.1 替代版本方案、任务清单链接同步与关联文档影响评估 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-CONFIG-02-01 | v1.0 | 修改 | TASK-CONFIG-02-01 | CR-20270102-005：扩展 write_scope 至 frontend/src/router/index.ts、frontend/src/layout/navigation.ts 与 backend/src/test/java/com/riccon/rbac/config/ParamApiIT.java，补充 P10 路由注册/导航映射与接口测试类步骤、自测与风险说明；原 v1.0 归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-config-02-01-parameter.md，AC/FR/TC/blocked_by/既有业务口径沿用 |
