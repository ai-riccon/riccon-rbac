---
code: CR-20270102-007
template_version: v4.0
version: v1.1
title: G6 测试执行 TC 结果证据回填与自动化标识证据绑定规范化
目标文档: TP-RBAC-001 配套 10 份 RBAC TC 测试用例集
目标章节: §1 用例索引/§4 覆盖统计/§5 未覆盖项/变更记录
提出时间: 2027-01-02
优先级: P2
---

# G6 测试执行 TC 结果证据回填与自动化标识证据绑定规范化

> 本文档由 Agent 在 G6 测试执行阶段生成，依据：TP-RBAC-001 v1.1、10 份 TC 用例集 v1.0、G6 真实测试执行结果（后端 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`、前端 `.sdlc/evidence/TASK-AUDIT-01-03-junit.xml`、E2E `.sdlc/evidence/E2E-RBAC-junit.xml`、axe 报告 `.sdlc/evidence/e2e/a11y/a11y-report.json`）及《文档与知识管理规范》4.3。

## 1. 问题

G6 测试执行已按 TP-RBAC-001 实际执行 291 条 TC：后端 109 suites/676 testcases 全部通过、前端 Vitest 94 文件/513 用例通过且构建通过、Playwright E2E 5/5 通过、真实 Chromium+axe-core 30 次扫描 0 违规且 14 项键盘/焦点检查全部通过；BUG-RBAC-001/002/003 已修复回归关闭。依据《文档与知识管理规范》4.3「G6 测试执行可原地回填 TC 结果/证据与执行统计（测试设计变更仍须 CR）」，10 份 TC 用例集需将 §1 用例索引「结果」由「未执行」回填为「通过」、「证据」由「—」回填为真实 JUnit/E2E/axe 证据路径，更新 §4 覆盖统计/执行统计、§5 未覆盖项与变更记录。

同时，TC-ROLE-02-017/018/022 原自动化标识格式为 `e2e/rbac/authorization.spec.ts › 具体测试名`，`trace` 按 `›` 拆分后无法匹配真实 Playwright JUnit 测试名；本 CR 将其规范化为单 token 真实测试名 `menuAndButtonVisibilityMatchesPermissions`、`hiddenMenuAndDirectRouteDenied`、`superAdminUiShowsAllEffectiveNodesOnly`。该变更仅修正证据绑定格式，不改变用例名称、类型、优先级、关联 AC、前置条件、操作步骤、预期结果、设计方法与任何需求/设计文档，不属于测试设计变更；依据 4.3 可原地更新活文档，不产生 TC 替代文件。

## 2. 影响

依据《文档与知识管理规范》4.3，G6 原地回填 TC 结果/证据/执行统计仅影响 10 份 TC 用例集自身及引用其执行结论的 task-list、TR、追溯矩阵与缺陷登记；不修改 TP、FEAT、AC、FR 或任何上游需求/设计/任务包基线。已运行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270102-007-g6-tc-backfill.md --json` 自动计算目标/实际变更/关联文档与缺失行，逐项登记如下（最终以门禁实际输出为准）。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| docs/testing/rbac/audit-feat-01-test-cases.md | 下游 | 新增 | G6 活文档原地回填 37/37 用例通过、真实 JUnit/E2E/axe 证据与执行统计，不改变测试设计（前置声明：按无替代文件变更文档校验口径登记） |
| docs/testing/rbac/auth-feat-01-test-cases.md | 下游 | 新增 | G6 活文档原地回填 27/27 用例通过、真实 JUnit 证据与执行统计，不改变测试设计 |
| docs/testing/rbac/auth-feat-02-test-cases.md | 下游 | 新增 | G6 活文档原地回填 26/26 用例通过、真实 JUnit 证据与执行统计，不改变测试设计 |
| docs/testing/rbac/config-feat-01-test-cases.md | 下游 | 新增 | G6 活文档原地回填 31/31 用例通过、真实 JUnit 证据与执行统计，不改变测试设计 |
| docs/testing/rbac/config-feat-02-test-cases.md | 下游 | 新增 | G6 活文档原地回填 22/22 用例通过、真实 JUnit 证据与执行统计，不改变测试设计 |
| docs/testing/rbac/dept-feat-01-test-cases.md | 下游 | 新增 | G6 活文档原地回填 26/26 用例通过、真实 JUnit 证据与执行统计，不改变测试设计 |
| docs/testing/rbac/menu-feat-01-test-cases.md | 下游 | 新增 | G6 活文档原地回填 29/29 用例通过、真实 JUnit/E2E 证据与执行统计，不改变测试设计 |
| docs/testing/rbac/role-feat-01-test-cases.md | 下游 | 新增 | G6 活文档原地回填 30/30 用例通过、真实 JUnit 证据与执行统计，不改变测试设计 |
| docs/testing/rbac/role-feat-02-test-cases.md | 下游 | 新增 | G6 活文档原地回填 25/25 用例通过、真实 JUnit/E2E 证据与执行统计；TC-ROLE-02-017/018/022 自动化标识规范化为真实 Playwright 单 token 测试名（仅证据绑定，测试设计不变） |
| docs/testing/rbac/user-feat-01-test-cases.md | 下游 | 新增 | G6 活文档原地回填 38/38 用例通过、真实 JUnit 证据与执行统计，不改变测试设计 |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 活文档同步 291/291 TC 通过、173/173 AC 测试通过、10 特性已完成与 G6 真实证据（TASKLIST-CONSISTENCY 与 lint/trace 以实际输出为准） |
| docs/testing/rbac/rbac-tp-001-test-plan-revised.md | 同级 | 核对无需修改 | TP-RBAC-001 v1.1 仅定义测试计划/用例设计与证据路径约定，本次仅回填 TC 执行结果/证据与统计（291/291 通过），计划范围/阈值/用例映射未变，不修改 TP 基线 |
| docs/tasks/rbac/rbac-task-audit-01-01-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 audit-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-audit-01-02-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 audit-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-auth-01-02-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 auth-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-auth-02-01-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 auth-feat-02 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-auth-02-02-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 auth-feat-02 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-config-01-01-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 config-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-config-02-01-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 config-feat-02 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-dept-01-01-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 dept-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-dept-01-02-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 dept-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-menu-01-01-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 menu-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-menu-01-02-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 menu-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-menu-01-03-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 menu-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-role-01-01-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 role-feat-01 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-role-02-01-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 role-feat-02 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |
| docs/tasks/rbac/rbac-task-role-02-02-delivery.md | 下游 | 核对无需修改 | 既有交付说明引用 role-feat-02 TC 文件；G6 回填 TC 执行结果不改变其已定稿交付内容，不修改基线 |

## 3. 建议

- 采用方案 A（已执行）：保持 10 份 TC 文件路径、编号、用例设计内容不变，仅在 frontmatter 记录 `变更来源: CR-20270102-007`，原地回填结果/证据/执行统计/变更记录，并规范化 3 条 Playwright 自动化标识；同步更新 task-list、TR-RBAC-v1.0.0、追溯矩阵与 BUG 登记，不改任何上游文档或已定稿 TASK/DELIVERY/JUnit 基线。
- 不采用方案 B（为 TC 创建替代文件）：TC 为 G6 允许原地回填的测试执行记录，291 条用例设计未变更，创建替代文件会破坏 TP/矩阵既有 TC 路径引用并引入无意义版本分叉。
- 不修改 PRD/MOD/FEAT/TD/API/DB/UIUX/TASK/TP 或门禁/模板/契约；不推送代码。

## 4. 处置

处置结论：已按方案 A 完成 10 份 TC 用例集原地回填（v1.1）与 task-list/TR/矩阵/BUG 同步；`trace --repo-root . --junit .sdlc/evidence`、`lint` 与 `stage-check --phase G6` 以实际门禁输出与 `.sdlc/reviews/` 记录为准，不预填通过结论。遗留项：性能压测/EXPLAIN/渗透测试/人工读屏/跨浏览器矩阵未执行，已在 TR-RBAC-v1.0.0 §6 如实列为未验证与风险。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：记录 G6 测试执行 TC 结果/证据/执行统计活文档原地回填与 TC-ROLE-02-017/018/022 自动化标识证据绑定规范化，评估受影响文档与处置 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应 G6 后端最终统计口径修正：将 G6 执行结果数字更正为最终 `mvnw clean verify`/`test` 后 109 suites/676 testcases（剔除已删除探针旧报告、补充 4 个重试/中断分支单测），同步 TR/BUG/两份 DELIVERY/CR-006/task-list v3.14；TC 回填范围与测试设计不变 |
