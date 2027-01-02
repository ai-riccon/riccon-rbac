---
template_version: v4.0
version: v1.0
title: 审计日志遗留 minor 缺陷修复与测试证据补齐交付说明
任务包: TASK-AUDIT-01-04
提交范围: frontend/src/views/audit/AuditExportDialog.vue、frontend/src/views/audit/AuditLogPage.vue、frontend/src/views/audit/OperationAuditDetailDrawer.vue、frontend/src/views/audit/LoginAuditDetailDrawer.vue、frontend/tests/unit/audit/AuditPanels.spec.ts、frontend/tests/unit/audit/AuditLogPage.spec.ts、frontend/tests/unit/audit-export/AuditExportDialog.spec.ts、frontend/tests/unit/audit-export/AuditLogPageExport.spec.ts、backend/src/test/java/com/riccon/rbac/audit/application/export/AuditExportStreamerLoginTest.java、backend/src/test/java/com/riccon/rbac/audit/AuditExportLoginFailureIT.java、.sdlc/plans/TASK-AUDIT-01-04.json、.sdlc/evidence/TASK-AUDIT-01-04-junit.xml、.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml、docs/tasks/rbac/rbac-task-audit-01-04-delivery.md、docs/tasks/rbac/task-list.md、docs/testing/rbac/rbac-20270102-bugs.md
---

# 审计日志遗留 minor 缺陷修复与测试证据补齐交付说明

> 本文档由 Agent 生成，依据：TASK-AUDIT-01-04 v1.1（docs/tasks/rbac/rbac-task-audit-01-04-minor-remediation.md）、CR-20270102-008、BUG-RBAC-004/005/006/007/011、FEAT-AUDIT-01 v1.0、UIUX-RBAC-001 v1.4 §2.1/§4.2/§4.3/§5.4 C-A-11/§7.2、API-RBAC-007 v1.1 与独立 Critic 记录 `.sdlc/reviews/861a50052eb53b8e.json`、`71f22b92168e1651.json`；计划 `.sdlc/plans/TASK-AUDIT-01-04.json` 已获用户确认。

## 1. 改动摘要

- **修复 BUG-RBAC-004（进度标题）**：`AuditExportDialog.vue` 进度态标题由确认标题切换为 UIUX-RBAC-001 §5.4 C-A-11 固定文案「正在导出 CSV」；确认态与错误态保持「导出操作审计记录？」/「导出登录日志？」。
- **修复 BUG-RBAC-005（成功轻提示生命周期）**：`AuditLogPage.vue` 的 `exportNotice` watch 增加 `{ immediate: true }`；`onBeforeUnmount` 清理本地定时器并调用 `store.clearExportNotice()`；已有提示重入挂载后重新 4 秒计时并清除。
- **修复 BUG-RBAC-006（复制失败持久 alert）**：`OperationAuditDetailDrawer.vue`、`LoginAuditDetailDrawer.vue` 的 `showCopyMessage` 在失败分支不启动 4000ms 定时器，保留持久 `role="alert"` 与手动关闭；成功提示保持 4 秒自动关闭；关闭抽屉/卸载清理定时器与提示。
- **修复 BUG-RBAC-007（100002 audit store 重置）**：`AuditLogPage.vue` 的 `redirectToLogin` 与退出登录在清理 auth/authz 后调用 `useAuditStore().$reset()`，重新登录返回 `/audit` 自动重新加载列表且无残留完整账号/导出弹窗与错误。
- **补齐 BUG-RBAC-011 审计部分测试**：新增 `AuditExportStreamerLoginTest.java`（登录日志导出 200 条复合游标分批与 300 秒查询超时传参、查询后 deadline 超时、空批次跨过 deadline、短末批跨过 deadline、`QueryTimeoutException` 映射导出超时）与 `AuditExportLoginFailureIT.java`（登录导出超时传参 300 秒、连接数回到基线、追加 FAILURE 导出审计且无 P1-ALERT）；嵌套覆盖层 Esc 仅关最上层/焦点返回与 `window.scrollTo` 滚动恢复为既有已实现分支的纯覆盖补齐，新增断言在红阶段即直接通过（未伪造红灯）。
- **TDD 证据**：红阶段目标前端测试 5 个缺陷断言真实失败（AuditExportDialog 标题、AuditPanels 复制失败持久、AuditLogPage 100002 重置、AuditLogPageExport 卸载清理与 100002 重置；退出码 1，日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-red-target.log`）；绿阶段目标前端测试 12 文件/72 用例通过（退出码 0，日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-green-target.log`）；后端新增覆盖测试实跑通过（退出码 0，日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-backend-target.log`）。
- **全量回归与证据**：前端全量 `pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml` 退出码 0，95 个测试文件、525 个用例全部通过（0 failure/error/skipped；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-test.log`）；`pnpm --dir frontend build` 退出码 0（日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-build.log`）；后端全量 `./backend/mvnw -q clean verify` 与 `./backend/mvnw -q test` 退出码 0，最终 Surefire 111 suites/716 testcases、0 failure/error/skipped（聚合 `.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`，日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-backend-verify.log`、`TASK-AUDIT-01-04-backend-test.log`）；构建插件覆盖的历史 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml` 已按既有先例 `git restore` 恢复基线。

### 1.1 改动文件清单

- 修改生产代码：`frontend/src/views/audit/AuditExportDialog.vue`、`frontend/src/views/audit/AuditLogPage.vue`、`frontend/src/views/audit/OperationAuditDetailDrawer.vue`、`frontend/src/views/audit/LoginAuditDetailDrawer.vue`。
- 修改测试：`frontend/tests/unit/audit/AuditPanels.spec.ts`、`AuditLogPage.spec.ts`、`frontend/tests/unit/audit-export/AuditExportDialog.spec.ts`、`AuditLogPageExport.spec.ts`。
- 新增测试：`backend/src/test/java/com/riccon/rbac/audit/application/export/AuditExportStreamerLoginTest.java`（5 用例）、`backend/src/test/java/com/riccon/rbac/audit/AuditExportLoginFailureIT.java`（1 个新增失败/超时用例，继承 `AbstractAuditExportIT` 既有 34 个用例）。
- 计划与证据：`.sdlc/plans/TASK-AUDIT-01-04.json`、`.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`、`.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml`、`.sdlc/evidence/g6/TASK-AUDIT-01-04-*.log`。
- 文档：`docs/tasks/rbac/rbac-task-audit-01-04-delivery.md`、`docs/tasks/rbac/task-list.md`、`docs/testing/rbac/rbac-20270102-bugs.md`。
- 未修改：`useAuditOverlayFocus.ts`、audit store 实现（使用既有 `$reset`/`clearExportNotice`）、API/OpenAPI/DDL/后端生产实现、旧 TASK/DELIVERY/计划/历史 JUnit/审查记录、门禁/模板/契约、依赖与锁文件。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 输入边界、上游依据、改动清单、证据分级、禁止事项 | 符合 | 仅改动 TASK 写域内 4 个审计前端组件、既有审计测试与新增后端测试；计划经用户确认并写 active-task；未改模板/契约/门禁/旧基线；红/绿/全量日志真实留存 |
| 前端编码规范 2–13 章 | 文件规模、状态与数据流、错误处理、可访问性、测试 | 符合（真实浏览器/axe 沿用既有 G6 边界） | 组件仍 ≤300 行、源文件 ≤500、无 any/console.log/内联样式；进度标题/持久 alert/notice 生命周期/store 重置按 UIUX 与编码规范实现；`pnpm --dir frontend test` 95 文件/525 用例 exit 0、build exit 0 |
| UI/UX 设计规范（UIUX-RBAC-001 §2.1/§4.3/§5.4 C-A-11、规范 6.5） | 进度标题、成功轻提示 4 秒自动关闭与持久 alert、状态清理 | 符合 | 进度态标题「正在导出 CSV」；复制失败 alert 4 秒后仍显示且可手动关闭；成功提示 4 秒关闭；卸载清理 store 并重入重新计时；100002 重置后重登返回重新加载无残留弹窗 |
| 测试规范 3–9、11 章 | 先红后绿、断言具体值、AC 绑定、JUnit 真实性 | 符合 | 前端红阶段 5 失败 exit 1、绿阶段 72/72 exit 0，嵌套 Esc/滚动恢复与后端导出覆盖如实记录直接绿；全量前端 95/525、后端 111/716 JUnit 均 0 failure/error/skipped；断言具体标题、role、timer 边界、activeElement、scrollTo 参数、store 状态与连接/审计字段 |
| 安全开发规范 2–3、4.1、7.4、9.1/9.2 | 不改变鉴权/脱敏/导出/审计边界、不记录凭据 | 符合 | 未改 API/权限/脱敏/审计规则；100002 仅清理内存态与 store 并跳转登录；测试使用构造数据与随机/固定测试凭据，无真实敏感数据 |
| 上游门禁与上下文 | TASK v1.1 §2/§3、docpack verify、G4/G5 | 符合（Critic/G5 以实际记录为准） | `docpack verify --task TASK-AUDIT-01-04` exit 0（生成区 63.6KB/总计 76.8KB，coverage.complete=true）；`stage-check --phase G4 --task TASK-AUDIT-01-04` 与独立 Critic 记录以 `.sdlc/reviews/` 为准 |

## 3. 偏差与处理

1. **纯覆盖测试直接绿口径**：嵌套覆盖层 Esc/滚动恢复与登录日志导出超时/失败测试针对既有已实现代码，红阶段直接通过（未伪造红灯）；缺陷项 5 个断言真实失败并保留日志；处理：DELIVERY/TR 如实区分缺陷红绿与纯覆盖直接绿；验证：红阶段日志含 5 failures、后端目标日志与全量通过；回滚：删除新增覆盖测试（不推荐，会重新产生 BUG-RBAC-011 测试缺口）。
2. **新增 `AuditExportLoginFailureIT` 继承既有抽象测试链**：原因：复用 `AbstractAuditExportIT` 真实 Testcontainers 夹具/HTTP 工具；影响：该测试类除新增 1 个登录导出超时用例继承执行 34 个既有导出测试（共 35 用例），后端全量由 109 suites/676 testcases 增至 111 suites/716 testcases；处理：未修改既有测试文件与 JUnit 历史基线，新增测试类纳入 `.sdlc/evidence/TASK-AUDIT-01-04-junit.xml` 真实聚合；验证：111 suites/716 testcases 全部通过；回滚：移除新增测试类（不推荐）。
3. **JUnit 证据形态**：本任务同时改 frontend 与新增 backend 测试，任务独立证据拆为 `.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`（真实 Surefire 报告等价聚合，111 suites/716 testcases，0 failure/error/skipped）与 `.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml`（真实 Vitest JUnit，95 suites/525 testcases，0 failure/error/skipped），均写入计划 `verification`；未修改 `backend/pom.xml`，构建插件覆盖的历史 `TASK-AUTH-01-01-junit.xml` 已 `git restore` 恢复。
4. **计划外文件**：无；实际改动均在计划 `files` 与 TASK write_scope/doc_scope 内；`.sdlc/active-task.json` 交付前清理。

## 4. 遗留清单

- **未执行验证**：真实浏览器视觉走查/axe/人工读屏与 Playwright E2E 未在本轮单独执行，沿用既有 G6 验证边界；本任务修改仅限审计前端交互与测试覆盖，由 Vitest/类型构建/后端集成回归验证。
- **验证边界**：登录日志导出超时/失败集成测试通过 Mockito spy 推进注入时钟 301 秒触发，未真实等待 300 秒；后端全量测试使用 Testcontainers MySQL 8.4/Redis 7.4 本地环境。
- **非阻断事项**：无新增非阻断 finding；独立 Critic 记录以 `.sdlc/reviews/` 实际记录为准。

## 5. 验证记录

> 以下命令均在仓库根目录实际执行，退出码为真实退出码。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack build --task TASK-AUDIT-01-04` / `docpack verify --task TASK-AUDIT-01-04` | 0 / 0 | 生成区 63.6KB / 总计 76.8KB（低于 64KB 软预算），coverage.complete=true |
| 2 | `pnpm --dir frontend test -- tests/unit/audit tests/unit/audit-export`（红阶段） | 1 | 5 个缺陷断言失败（进度标题、复制失败持久、100002 store 重置、卸载清理、100002 export 状态）；嵌套 Esc/滚动恢复直接通过；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-red-target.log` |
| 3 | `pnpm --dir frontend test -- tests/unit/audit tests/unit/audit-export`（绿阶段） | 0 | 12 文件/72 用例通过；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-green-target.log` |
| 4 | `.\backend\mvnw.cmd -q "-Dtest=AuditExportStreamerLoginTest,AuditExportLoginFailureIT" test`（目标后端） | 0 | 新增登录导出单元 5 用例与失败集成 1 用例（继承链执行）通过；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-backend-target.log` |
| 5 | `pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml` | 0 | 全量 Vitest 95 文件/525 用例通过，JUnit `.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml`（95 suites、525 testcases、0 failure/error/skipped）；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-test.log` |
| 6 | `pnpm --dir frontend build` | 0 | `vue-tsc --noEmit` 与 Vite 生产构建通过；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-build.log` |
| 7 | `.\backend\mvnw.cmd -q clean verify` | 0 | 后端全量构建/测试/打包通过；最终 Surefire 111 suites/716 testcases、0 failure/error/skipped；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-backend-verify.log` |
| 8 | `.\backend\mvnw.cmd -q test` | 0 | 后端全量测试复跑通过；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-backend-test.log` |
| 9 | `node .sdlc/review-packs/aggregate-task-audit-01-04-junit.cjs` | 0 | 真实 Surefire 报告等价聚合 `.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`（111 suites/716 testcases、0 failure/error/skipped）；历史 `TASK-AUTH-01-01-junit.xml` 已恢复基线 |
| 10 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G4 --task TASK-AUDIT-01-04` | 以门禁实测为准 | TASK lint/引用切片校验通过后由独立 Critic 与 G4/G5 门禁实测 |
| 11 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-AUDIT-01-04` | 独立 Critic 通过并 review submit 后复跑 | 计划/证据哈希/write_scope/doc_scope 与 Critic 绑定以实际输出为准 |

- **JUnit 证据**：`.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`（真实 Surefire 聚合，111 suites/716 testcases，0 failure/error/skipped）与 `.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml`（真实 Vitest JUnit，95 suites/525 testcases，0 failure/error/skipped）。
- **代码与计划证据哈希**：由 `review pack --file docs/tasks/rbac/rbac-task-audit-01-04-delivery.md` 计算当前代码/测试/计划/JUnit 证据哈希，独立 Critic 报告 `evidence_hash` 由 `review submit` 绑定至 `.sdlc/reviews/` 记录；审查后修改代码/测试/计划/JUnit 将使证据失效并须重新 pack/submit。
- **独立 Critic 记录**：由全新只读隔离 Critic 子会话按 `contracts/review/review.json` 输出报告并由 `review submit` 写入 `.sdlc/reviews/`，不预填通过结论。

## 6. Agent 参与情况

- 本任务计划、实现、测试修复/新增、TDD 红绿执行、后端全量回归、DELIVERY、task-list/BUG 更新与门禁/审查流程均由 Agent 按 TASK-AUDIT-01-04 v1.1、CR-20270102-008、适用规范及 `sdlc-implement`/`sdlc-test-driven-development` 生成；编码前获用户确认计划并写 active-task，完成后清理。
- 严格遵守 write_scope/doc_scope：仅修改 4 个审计前端组件与测试、新增 2 个后端测试类，未修改 `useAuditOverlayFocus.ts`、audit store 实现、后端生产实现、旧 TASK/DELIVERY/JUnit/审查记录基线；未伪造红/绿结果或证据。
- 人工输入：用户确认 CR-20270102-008 方案、3 个 remediation TASK、计划模式与 BUG 登记策略，并要求真实测试、独立 Critic、不推送；业务口径来自既有 UIUX/API/代码，Agent 未自行新增业务规则或接口/表结构。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始交付说明：记录 BUG-RBAC-004/005/006/007 修复、BUG-RBAC-011 登录导出超时/失败与嵌套 Esc/滚动恢复测试、TDD 红绿与直接绿口径、前端 95/525 与后端 111/716 JUnit、偏差与遗留 |
