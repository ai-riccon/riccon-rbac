---
template_version: v4.0
version: v1.1
title: 字典管理遗留 minor 缺陷修复与测试补齐交付说明
任务包: TASK-CONFIG-01-02
提交范围: frontend/src/views/config/dict/useDictWriteActions.ts、frontend/src/views/config/dict/DictItemPanel.vue、frontend/src/views/config/dict/DictItemTable.vue、frontend/src/views/config/dict/DictTypePanel.vue、frontend/tests/unit/config-dict/DictRemediation.spec.ts、.sdlc/plans/TASK-CONFIG-01-02.json、.sdlc/evidence/TASK-CONFIG-01-02-junit.xml、docs/tasks/rbac/rbac-task-config-01-02-delivery.md、docs/tasks/rbac/task-list.md、docs/testing/rbac/rbac-20270102-bugs.md
---

# 字典管理遗留 minor 缺陷修复与测试补齐交付说明

> 本文档由 Agent 生成，依据：TASK-CONFIG-01-02 v1.2（docs/tasks/rbac/rbac-task-config-01-02-dict-minor-remediation.md）、CR-20270102-008、BUG-RBAC-008/009/011、FEAT-CONFIG-01 v1.0、UIUX-RBAC-001 v1.4 §2.3/§4.2/§5.4/§7.1/§7.2、DB-RBAC-001 v1.10 容量基线与独立 Critic 记录 `.sdlc/reviews/80bba3d6e19862be.json`；计划 `.sdlc/plans/TASK-CONFIG-01-02.json` 已获用户确认。

## 1. 改动摘要

- **修复 BUG-RBAC-008（字典项 100005 刷新定位与 20,000 容量）**：`useDictWriteActions.ts` 的 `findLatestItem` 先按目标 `itemValue` 调用 `listDictItems` 精确筛选（利用同类型字典项值唯一键，不受当前筛选/分页影响，覆盖 20,000 条容量），未命中再按 pageSize=200 翻页至合法偏移上限第 51 页兜底（API `(pageNum-1)*pageSize≤10000`，第 52 页非法，纯翻页最多覆盖 10,200 条，故精确查询为主）；`refreshDrawerData` 在仍未找到时设置 `mapDictWriteError(100004)` 固定文案「目标资源不存在或已被删除，请刷新列表后重试。」、清除刷新/重试标记并刷新列表，不再静默保留旧 version。
- **修复 BUG-RBAC-009（P09 加载/提交中态）**：`DictItemPanel.vue` 右面板 section 增加 `:aria-busy="loading || submitting ? 'true' : undefined"`；编辑类型/停用类型/启用类型/删除类型/新增字典项按钮提交中显示「处理中…」；`DictItemTable.vue` 行内编辑/停用/启用/删除按钮提交中显示「处理中…」；`DictTypePanel.vue` 空态新增字典类型按钮提交中显示「处理中…」并声明 `aria-busy`；所有写按钮保持 disabled/aria-busy。
- **补齐 BUG-RBAC-011 字典部分回归测试**：新增 `frontend/tests/unit/config-dict/DictRemediation.spec.ts`，覆盖字典项编辑 100005 刷新（当前筛选排除记录、20,000 容量精确 itemValue 查询一次定位、最新标签/显示顺序/version 回填并以 version=7 提交成功）、精确查询未命中兜底扫描至第 51 页定位、未找到明确错误并刷新列表、P09 右面板加载 aria-busy 与挂起 PUT 时全部写按钮 disabled/aria-busy/「处理中…」、空态新增字典类型按钮提交中态。
- **TDD 证据**：红阶段首轮新增 5 个用例真实全部失败（退出码 1，日志 `.sdlc/evidence/g6/TASK-CONFIG-01-02-red-target.log`）；基线 Critic 指出 `DictItemTable` 空态「新增字典项」按钮也需提交中态后，新增该断言并增量红阶段 1/6 失败（退出码 1，日志 `.sdlc/evidence/g6/TASK-CONFIG-01-02-red-empty-target.log`），补最小实现后绿阶段目标 6/6 通过（退出码 0，日志 `.sdlc/evidence/g6/TASK-CONFIG-01-02-green-target.log`）。
- **全量回归与证据**：`pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-CONFIG-01-02-junit.xml` 退出码 0，95 个测试文件、525 个用例全部通过（0 failure/error/skipped，新增 1 文件 6 用例，既有 94 文件 513 用例零回归；日志 `.sdlc/evidence/g6/TASK-CONFIG-01-02-frontend-test.log`）；`pnpm --dir frontend build` 退出码 0（`vue-tsc --noEmit` 与 Vite 构建通过，共享日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-build.log`）。

### 1.1 改动文件清单

- 修改生产代码：`frontend/src/views/config/dict/useDictWriteActions.ts`、`DictItemPanel.vue`、`DictItemTable.vue`（行内按钮与空态新增字典项按钮）、`DictTypePanel.vue`。
- 新增测试：`frontend/tests/unit/config-dict/DictRemediation.spec.ts`（既有 config-dict 测试文件未修改）。
- 计划与证据：`.sdlc/plans/TASK-CONFIG-01-02.json`、`.sdlc/evidence/TASK-CONFIG-01-02-junit.xml`、`.sdlc/evidence/g6/TASK-CONFIG-01-02-red-target.log`、`TASK-CONFIG-01-02-green-target.log`、`TASK-CONFIG-01-02-frontend-test.log`。
- 文档：`docs/tasks/rbac/rbac-task-config-01-02-delivery.md`、`docs/tasks/rbac/task-list.md`、`docs/testing/rbac/rbac-20270102-bugs.md`。
- 未修改：旧 TASK/DELIVERY/计划/历史 JUnit/审查记录、API/OpenAPI/DDL/后端、门禁/模板/契约、依赖与锁文件。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 输入边界、上游依据、改动清单、证据分级、禁止事项 | 符合 | 仅修改 TASK 写域内 4 个生产文件与新增 1 个测试文件；计划经用户确认并写 active-task；未改模板/契约/门禁/旧基线；红/绿日志真实留存 |
| 前端编码规范 2–13 章 | 文件规模、状态与数据流、错误处理、可访问性、组件测试 | 符合（真实浏览器/axe 未执行沿用既有 G6 边界） | 修改文件仍满足组件 ≤300、源文件 ≤500；无 any/console.log/内联样式；按 `itemValue` 精确筛选与合法分页上限兜底；aria-busy/disabled/「处理中…」完整；`pnpm --dir frontend test` 95 文件/525 用例 exit 0、build exit 0 |
| UI/UX 设计规范（UIUX-RBAC-001 P09、§7.1/§7.2） | 右面板 aria-busy、写按钮加载指示、错误文案、可访问名称 | 符合 | 右面板 section 加载/提交中 aria-busy；所有写按钮提交中 disabled/aria-busy/「处理中…」；未找到错误使用 100004 固定文案；Vitest 断言具体属性与文案 |
| 测试规范 3–9、11 章 | 先红后绿、断言具体值、AC 绑定、JUnit 真实性 | 符合 | 首轮新增 5 个用例红阶段 5/5 失败 exit 1；补充 `DictItemTable` 空态新增字典项提交中态断言后增量红阶段 1/6 失败 exit 1；绿阶段 6/6 通过 exit 0；全量 95 文件/525 用例 JUnit 0 failure/error/skipped；断言请求参数、最新 version、错误文案与 DOM 属性 |
| 上游门禁与上下文 | TASK 引用、docpack verify、G4/G5 | 符合（Critic/G5 以实际记录为准） | `docpack verify --task TASK-CONFIG-01-02` exit 0（生成区 49.1KB/总计 61KB，coverage.complete=true）；`stage-check --phase G4 --task TASK-CONFIG-01-02` 与独立 Critic 记录以 `.sdlc/reviews/` 为准 |

## 3. 偏差与处理

1. **`findLatestItem` 容量口径与 API 分页上限**：原因：API 偏移上限 `(pageNum-1)*pageSize≤10000` 且 pageSize≤200，纯翻页最多访问 10,200 条，不能覆盖 DB 容量 20,000 条；处理：优先按 `itemValue` 精确筛选（同类型值唯一键，可覆盖 20,000 条且不受当前筛选/分页影响），未命中再兜底扫描至合法第 51 页，仍未找到给出明确错误并刷新列表；验证：20,000 容量与第 51 页兜底、未找到用例全部通过；回滚：恢复原 50 页无筛选循环（不推荐，会重现 BUG-RBAC-008）。
2. **Plan `verification[].evidence` 单文件约定**：本任务仅前端变更，独立 JUnit 证据为 `.sdlc/evidence/TASK-CONFIG-01-02-junit.xml`（真实 Vitest JUnit，95 suites/525 testcases，0 failure/error/skipped）；共享全量 build 日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-build.log` 取自最终全量代码构建；无历史证据改写。
3. **计划外文件**：无；实际改动均在计划 `files`/`new_test_files` 与 TASK write_scope/doc_scope 内；`.sdlc/active-task.json` 为执行期控制文件，交付前清理。

## 4. 遗留清单

- **未执行验证**：真实浏览器视觉走查/axe 与人工读屏未在本轮单独执行，沿用既有 G6 记录与边界；本任务修改仅限状态属性/按钮文案/刷新定位逻辑，由 Vitest 与 Vue 类型构建验证。
- **验证边界**：Vitest jsdom 组件测试验证 DOM/请求参数；API 分页偏移上限为既有后端实现，本轮未改后端。
- **非阻断事项**：无新增非阻断 finding；独立 Critic 记录以 `.sdlc/reviews/` 实际记录为准。

## 5. 验证记录

> 以下命令均在仓库根目录实际执行，退出码为真实退出码。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack build --task TASK-CONFIG-01-02` / `docpack verify --task TASK-CONFIG-01-02` | 0 / 0 | 生成区 49.1KB / 总计 61KB，coverage.complete=true |
| 2 | `pnpm --dir frontend test -- tests/unit/config-dict/DictRemediation.spec.ts`（红阶段） | 1 | 首轮 5 个新增用例真实全部失败；日志 `.sdlc/evidence/g6/TASK-CONFIG-01-02-red-target.log` |
| 2.1 | `pnpm --dir frontend test -- tests/unit/config-dict/DictRemediation.spec.ts`（增量红阶段） | 1 | 补充 `DictItemTable` 空态新增字典项提交中态断言后 1 failed / 5 passed（期望按钮缺失状态）；日志 `.sdlc/evidence/g6/TASK-CONFIG-01-02-red-empty-target.log` |
| 3 | `pnpm --dir frontend test -- tests/unit/config-dict/DictRemediation.spec.ts`（绿阶段） | 0 | 6/6 通过；日志 `.sdlc/evidence/g6/TASK-CONFIG-01-02-green-target.log` |
| 4 | `pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-CONFIG-01-02-junit.xml` | 0 | 全量 Vitest 95 文件/525 用例通过，JUnit `.sdlc/evidence/TASK-CONFIG-01-02-junit.xml`（95 suites、525 testcases、0 failure/error/skipped）；日志 `.sdlc/evidence/g6/TASK-CONFIG-01-02-frontend-test.log` |
| 5 | `pnpm --dir frontend build` | 0 | `vue-tsc --noEmit` 与 Vite 生产构建通过；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-build.log` |
| 6 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G4 --task TASK-CONFIG-01-02` | 以门禁实测为准 | TASK lint/引用切片校验通过后由独立 Critic 与 G4/G5 门禁实测 |
| 7 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-CONFIG-01-02` | 独立 Critic 通过并 review submit 后复跑 | 计划/证据哈希/write_scope/doc_scope 与 Critic 绑定以实际输出为准 |

- **JUnit 证据**：`.sdlc/evidence/TASK-CONFIG-01-02-junit.xml`（真实 Vitest JUnit，95 suites/525 testcases，0 failure/error/skipped）。
- **代码与计划证据哈希**：由 `review pack --file docs/tasks/rbac/rbac-task-config-01-02-delivery.md` 计算当前代码/计划/JUnit 证据哈希，独立 Critic 报告 `evidence_hash` 由 `review submit` 绑定至 `.sdlc/reviews/` 记录；审查后修改代码/测试/计划/JUnit 将使证据失效并须重新 pack/submit。
- **独立 Critic 记录**：由全新只读隔离 Critic 子会话按 `contracts/review/review.json` 输出报告并由 `review submit` 写入 `.sdlc/reviews/`，不预填通过结论。

## 6. Agent 参与情况

- 本任务计划、实现、新增测试、TDD 红绿执行、DELIVERY、task-list/BUG 更新与门禁/审查流程均由 Agent 按 TASK-CONFIG-01-02 v1.2、CR-20270102-008、适用规范及 `sdlc-implement`/`sdlc-test-driven-development` 生成；编码前获用户确认计划并写 active-task，完成后清理。
- 严格遵守 write_scope/doc_scope，既有测试文件未修改（bugfix 保护）；未伪造红/绿结果或证据，未修改旧 TASK/DELIVERY/JUnit/审查记录基线。
- 人工输入：用户确认 CR-20270102-008 方案、3 个 remediation TASK、计划模式与 BUG 登记策略，并要求真实测试、独立 Critic、不推送；业务口径来自既有 UIUX/DB/代码，Agent 未自行新增业务规则或接口/表结构。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始交付说明：记录 BUG-RBAC-008/009/011 字典部分修复、20,000 容量 itemValue 精确刷新与未找到错误、P09 aria-busy/写按钮加载文案、TDD 红绿与 95 文件/525 用例 JUnit、偏差与遗留 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应独立 Critic minor：依据更新为 TASK-CONFIG-01-02 v1.2，docpack verify 体积摘要更正为当前实测生成区 49.1KB/总计 61KB；实现与测试证据不变 |
