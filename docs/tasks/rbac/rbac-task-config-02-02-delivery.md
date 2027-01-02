---
template_version: v4.0
version: v1.1
title: 参数管理遗留 minor 缺陷修复与测试补齐交付说明
任务包: TASK-CONFIG-02-02
提交范围: frontend/src/views/config/param/ParamFormDrawer.vue、frontend/tests/unit/config-param/ParamOverlays.spec.ts、.sdlc/plans/TASK-CONFIG-02-02.json、.sdlc/evidence/TASK-CONFIG-02-02-junit.xml、docs/tasks/rbac/rbac-task-config-02-02-delivery.md、docs/tasks/rbac/task-list.md、docs/testing/rbac/rbac-20270102-bugs.md
---

# 参数管理遗留 minor 缺陷修复与测试补齐交付说明

> 本文档由 Agent 生成，依据：TASK-CONFIG-02-02 v1.1（docs/tasks/rbac/rbac-task-config-02-02-param-minor-remediation.md）、CR-20270102-008、BUG-RBAC-010/011、FEAT-CONFIG-02 v1.0、UIUX-RBAC-001 v1.4 §5.4 C-PARAM-02 与独立 Critic 记录 `.sdlc/reviews/300503ecee0f338b.json`；计划 `.sdlc/plans/TASK-CONFIG-02-02.json` 已获用户确认。

## 1. 改动摘要

- **修复 BUG-RBAC-010**：`ParamFormDrawer.vue` 编辑态状态只读提示由「状态变更请在列表通过停用或启用操作完成」改为 UIUX-RBAC-001 §5.4 C-PARAM-02 固定文案「状态变更可在列表通过停用或启用操作完成」；未修改 UIUX 上游；§2.3 重复表述差异在 CR/DELIVERY 记录。
- **补齐 BUG-RBAC-011 参数部分回归测试**：`ParamOverlays.spec.ts` 更新状态只读文案断言；在新增参数 100005 场景补充断言 `[role="alert"].form-error-summary` 存在且 `document.activeElement` 为摘要容器；新增服务端 160009 字段错误用例，断言字段错误文案「参数编码已存在，请更换。」、错误摘要包含该文案并获得焦点、paramCode/paramName/paramValue 输入保留。
- **TDD 证据**：红阶段目标测试真实失败 1/6（退出码 1，日志 `.sdlc/evidence/g6/TASK-CONFIG-02-02-red-target.log`），失败点为状态提示固定文案断言不匹配；服务端错误摘要焦点断言在现有 `watch` 实现上直接通过并作为回归保护（未伪造红灯）。绿阶段目标 6/6 通过（退出码 0，日志 `.sdlc/evidence/g6/TASK-CONFIG-02-02-green-target.log`）。
- **全量回归与证据**：`pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-CONFIG-02-02-junit.xml` 退出码 0，95 个测试文件、525 个用例全部通过（0 failure/error/skipped；新增 1 个用例并扩展既有断言，零回归；日志 `.sdlc/evidence/g6/TASK-CONFIG-02-02-frontend-test.log`）；`pnpm --dir frontend build` 退出码 0（共享日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-build.log`）。

### 1.1 改动文件清单

- 修改生产代码：`frontend/src/views/config/param/ParamFormDrawer.vue`。
- 修改测试：`frontend/tests/unit/config-param/ParamOverlays.spec.ts`（修正过期固定文案断言并补服务端错误摘要焦点回归）。
- 计划与证据：`.sdlc/plans/TASK-CONFIG-02-02.json`、`.sdlc/evidence/TASK-CONFIG-02-02-junit.xml`、`.sdlc/evidence/g6/TASK-CONFIG-02-02-red-target.log`、`TASK-CONFIG-02-02-green-target.log`、`TASK-CONFIG-02-02-frontend-test.log`。
- 文档：`docs/tasks/rbac/rbac-task-config-02-02-delivery.md`、`docs/tasks/rbac/task-list.md`、`docs/testing/rbac/rbac-20270102-bugs.md`。
- 未修改：旧 TASK/DELIVERY/计划/历史 JUnit/审查记录、API/OpenAPI/DDL/后端、门禁/模板/契约、依赖与锁文件。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 输入边界、上游依据、改动清单、证据分级、禁止事项 | 符合 | 仅修改 TASK 写域内 1 个生产文件与 1 个既有测试文件；计划经用户确认并写 active-task；未改模板/契约/门禁/旧基线；红/绿日志真实留存 |
| 前端编码规范 2–13 章 | 文件规模、状态与数据流、错误处理、可访问性、组件测试 | 符合（真实浏览器/axe 未执行沿用既有 G6 边界） | `ParamFormDrawer.vue` 仍 ≤300 行、无 any/console.log/内联样式；错误摘要 `role="alert"` + 聚焦 + aria-invalid/aria-describedby 语义保持；`pnpm --dir frontend test` 95 文件/525 用例 exit 0、build exit 0 |
| UI/UX 设计规范（UIUX-RBAC-001 C-PARAM-02、§7.2） | 编辑抽屉固定文案、错误摘要聚焦与字段错误 | 符合 | 状态只读提示与 C-PARAM-02 固定文案逐字一致；服务端 100005/160009 后摘要聚焦且输入保留；Vitest 断言具体文案、role、activeElement 与输入值 |
| 测试规范 3–9、11 章 | 先红后绿、断言具体值、AC 绑定、JUnit 真实性 | 符合 | 红阶段 1/6 失败 exit 1，绿阶段 6/6 通过 exit 0；全量 95 文件/525 用例 JUnit 0 failure/error/skipped；修正过期断言而非降低覆盖，服务端焦点分支如实说明直接绿 |
| 上游门禁与上下文 | TASK 引用、docpack verify、G4/G5 | 符合（Critic/G5 以实际记录为准） | `docpack verify --task TASK-CONFIG-02-02` exit 0（生成区 33.5KB/总计 42.6KB，coverage.complete=true）；`stage-check --phase G4 --task TASK-CONFIG-02-02` 与独立 Critic 记录以 `.sdlc/reviews/` 为准 |

## 3. 偏差与处理

1. **UIUX 文案口径差异**：UIUX-RBAC-001 §2.3 P10 说明为「状态变更请在列表中通过停用或启用操作完成」，§5.4 C-PARAM-02 固定文案清单为「状态变更可在列表通过停用或启用操作完成」；处理：按固定文案清单 C-PARAM-02 对齐实现与测试，不修改 UIUX 上游，差异在 CR-20270102-008 与本 DELIVERY 登记；验证：目标测试与全量 Vitest 通过；回滚：恢复旧文案与旧断言（不推荐，会重新偏离 C-PARAM-02）。
2. **服务端错误摘要焦点测试为直接绿**：现有 `ParamFormDrawer.vue` 已含 `watch(() => [props.submitError, props.fieldErrors])` 聚焦摘要逻辑，新增断言直接通过；处理：如实记录为回归覆盖补齐而非伪造红灯；验证：红阶段仅固定文案断言失败，绿阶段连同 100005/160009 焦点断言 6/6 通过；回滚：不适用。
3. **计划外文件**：无；实际改动均在计划 `files` 与 TASK write_scope/doc_scope 内；`.sdlc/active-task.json` 交付前清理。

## 4. 遗留清单

- **未执行验证**：真实浏览器视觉走查/axe 与人工读屏未在本轮单独执行，沿用既有 G6 边界；本任务仅改固定文案与测试断言，由 Vitest 与 Vue 类型构建验证。
- **验证边界**：服务端错误响应以 axios adapter 模拟 409/100005 与 160009，验证前端错误映射、摘要聚焦与输入保留；后端参数错误码契约未变更。
- **非阻断事项**：无新增非阻断 finding；独立 Critic 记录以 `.sdlc/reviews/` 实际记录为准。

## 5. 验证记录

> 以下命令均在仓库根目录实际执行，退出码为真实退出码。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack build --task TASK-CONFIG-02-02` / `docpack verify --task TASK-CONFIG-02-02` | 0 / 0 | 生成区 33.5KB / 总计 42.6KB，coverage.complete=true |
| 2 | `pnpm --dir frontend test -- tests/unit/config-param/ParamOverlays.spec.ts`（红阶段） | 1 | 状态只读提示固定文案断言真实失败（1 failed / 5 passed）；日志 `.sdlc/evidence/g6/TASK-CONFIG-02-02-red-target.log` |
| 3 | `pnpm --dir frontend test -- tests/unit/config-param/ParamOverlays.spec.ts`（绿阶段） | 0 | 6/6 通过（含 100005/160009 错误摘要聚焦与输入保留）；日志 `.sdlc/evidence/g6/TASK-CONFIG-02-02-green-target.log` |
| 4 | `pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-CONFIG-02-02-junit.xml` | 0 | 全量 Vitest 95 文件/525 用例通过，JUnit `.sdlc/evidence/TASK-CONFIG-02-02-junit.xml`（95 suites、525 testcases、0 failure/error/skipped）；日志 `.sdlc/evidence/g6/TASK-CONFIG-02-02-frontend-test.log` |
| 5 | `pnpm --dir frontend build` | 0 | `vue-tsc --noEmit` 与 Vite 生产构建通过；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-build.log` |
| 6 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G4 --task TASK-CONFIG-02-02` | 以门禁实测为准 | TASK lint/引用切片校验通过后由独立 Critic 与 G4/G5 门禁实测 |
| 7 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-CONFIG-02-02` | 独立 Critic 通过并 review submit 后复跑 | 计划/证据哈希/write_scope/doc_scope 与 Critic 绑定以实际输出为准 |

- **JUnit 证据**：`.sdlc/evidence/TASK-CONFIG-02-02-junit.xml`（真实 Vitest JUnit，95 suites/525 testcases，0 failure/error/skipped）。
- **代码与计划证据哈希**：由 `review pack --file docs/tasks/rbac/rbac-task-config-02-02-delivery.md` 计算当前代码/计划/JUnit 证据哈希，独立 Critic 报告 `evidence_hash` 由 `review submit` 绑定至 `.sdlc/reviews/` 记录；审查后修改代码/测试/计划/JUnit 将使证据失效并须重新 pack/submit。
- **独立 Critic 记录**：由全新只读隔离 Critic 子会话按 `contracts/review/review.json` 输出报告并由 `review submit` 写入 `.sdlc/reviews/`，不预填通过结论。

## 6. Agent 参与情况

- 本任务计划、实现、测试更新、TDD 红绿执行、DELIVERY、task-list/BUG 更新与门禁/审查流程均由 Agent 按 TASK-CONFIG-02-02 v1.1、CR-20270102-008、适用规范及 `sdlc-implement`/`sdlc-test-driven-development` 生成；编码前获用户确认计划并写 active-task，完成后清理。
- 严格遵守 write_scope/doc_scope，仅更新过期文案断言并新增服务端错误摘要焦点断言，未削弱既有覆盖；未伪造红/绿结果或证据，未修改旧 TASK/DELIVERY/JUnit/审查记录基线。
- 人工输入：用户确认 CR-20270102-008 方案、3 个 remediation TASK、计划模式与 BUG 登记策略，并要求真实测试、独立 Critic、不推送；业务口径来自既有 UIUX/代码，Agent 未自行新增业务规则或接口/表结构。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始交付说明：记录 BUG-RBAC-010 状态只读固定文案对齐、BUG-RBAC-011 服务端错误摘要焦点回归、TDD 红绿与 95 文件/525 用例 JUnit、偏差与遗留 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应独立 Critic minor：依据更新为 TASK-CONFIG-02-02 v1.1，docpack verify 体积摘要更正为当前实测生成区 33.5KB/总计 42.6KB；实现与测试证据不变 |
