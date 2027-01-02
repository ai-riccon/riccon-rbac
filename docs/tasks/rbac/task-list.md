---
template_version: v4.0
version: v3.17
title: 任务开发与测试清单
清单模式: 明细
---

# 任务开发与测试清单

> 本文档由 Agent 生成，依据：docs/tasks/rbac/ 22 个 TASK 任务包、PRD-100、10 份 FEAT、TD-RBAC-001、API/DB/UIUX 上游基线、既有 TP-RBAC-001 与 10 份 TC 用例集，以及《Agent 协作与交付规约》《文档与知识管理规范》。

## 1. 使用说明

本文件是 RBAC 权限底座任务开发与测试状态的唯一活文档，与 `docs/tasks/rbac/` 任务包同目录维护，随开发与测试进度更新，不替代已定稿需求、设计或任务包。开发状态取值为 未开始、开发中、开发完成、阻塞、不适用；测试状态取值为 未测试、测试中、测试通过、测试失败、阻塞、不适用。状态更新必须基于真实交付物、测试用例结果与证据；追溯链固定为 TASK→AC→FR→FEAT→MOD，由第 5 节任务执行索引自下而上反查。开发人员以第 2 节作为调度入口，按执行顺序与并行组调度 Agent；同执行顺序任务写域互不重叠，可在独立 git worktree/会话中并行执行，单个工作区须串行并各自维护 `.sdlc/plans/`、`.sdlc/active-task.json` 与 JUnit 证据。

## 2. 任务执行顺序与并行调度

按任务依赖给出执行顺序与并行调度表：先按执行顺序从小到大调度，同号任务互不依赖且 write_scope/doc_scope 互不重叠，可并行调度；依赖任务列与 TASK frontmatter `blocked_by` 一致。

<!-- table:task-order -->

| 执行顺序 | 任务包 | 依赖任务 | 可并行任务 | 调度说明 |
| --- | --- | --- | --- | --- |
| 1 | [TASK-AUTH-01-01](rbac-task-auth-01-01-platform-login.md) | 无 | 无 | 无前置依赖；先交付平台基座、V1 数据库基线与登录认证链路，为后续任务提供平台支撑、会话与权限校验基础 |
| 2 | [TASK-AUTH-01-02](rbac-task-auth-01-02-session-online.md) | TASK-AUTH-01-01 | TASK-DEPT-01-01、TASK-MENU-01-01 | 待依赖任务完成后启动；与同执行顺序任务写域互不重叠，可并行调度多个 Agent 执行 |
| 2 | [TASK-DEPT-01-01](rbac-task-dept-01-01-department.md) | TASK-AUTH-01-01 | TASK-AUTH-01-02、TASK-MENU-01-01 | 待依赖任务完成后启动；与同执行顺序任务写域互不重叠，可并行调度多个 Agent 执行 |
| 2 | [TASK-MENU-01-01](rbac-task-menu-01-01-menu.md) | TASK-AUTH-01-01 | TASK-AUTH-01-02、TASK-DEPT-01-01 | 待依赖任务完成后启动；与同执行顺序任务写域互不重叠，可并行调度多个 Agent 执行 |
| 3 | [TASK-AUTH-02-01](rbac-task-auth-02-01-security-policy.md) | TASK-AUTH-01-02 | TASK-ROLE-01-01 | 待依赖任务完成后启动；与同执行顺序任务写域互不重叠，可并行调度多个 Agent 执行 |
| 3 | [TASK-ROLE-01-01](rbac-task-role-01-01-role-revised.md) | TASK-MENU-01-01、TASK-DEPT-01-01、TASK-AUTH-01-02 | TASK-AUTH-02-01 | 待依赖任务完成后启动；与同执行顺序任务写域互不重叠，可并行调度多个 Agent 执行 |
| 4 | [TASK-ROLE-02-01](rbac-task-role-02-01-authorization-revised.md) | TASK-ROLE-01-01、TASK-MENU-01-01、TASK-DEPT-01-01、TASK-AUTH-01-02 | 无 | 待依赖任务完成后启动；本执行顺序仅此任务，串行执行；按 CR-20270101-003 与 TASK-MENU-01-02 共享 MOD-ROLE 写域，二者不再并行；按 CR-20270101-004 增补 MOD-MENU IF-MENU-06 全量节点查询公开接口补齐写域 |
| 5 | [TASK-MENU-01-02](rbac-task-menu-01-02-menu-role-cleanup-revised.md) | TASK-MENU-01-01、TASK-ROLE-01-01、TASK-AUTH-01-02 | 无 | 待依赖任务完成后启动；按 CR-20270101-003 扩展 MOD-ROLE IF-ROLE-15 写域并与 TASK-ROLE-02-01 串行；按 CR-20270102-001 与 TASK-USER-01-01 测试写域存在重叠，改为本执行顺序串行单独执行 |
| 6 | [TASK-USER-01-01](rbac-task-user-01-01-user-revised.md) | TASK-ROLE-01-01、TASK-ROLE-02-01、TASK-DEPT-01-01、TASK-AUTH-02-01、TASK-AUTH-01-02 | 无 | 待依赖任务完成后启动；按 CR-20270102-001 增补 MOD-ROLE/MOD-AUTH/MOD-DEPT 内部公开应用接口补齐写域与同包模块测试路径，与 TASK-MENU-01-02 串行以消除角色测试写域重叠 |
| 7 | [TASK-AUTH-02-02](rbac-task-auth-02-02-password-policy.md) | TASK-AUTH-02-01、TASK-USER-01-01、TASK-AUTH-01-02 | TASK-ROLE-02-02 | 待依赖任务完成后启动；与同执行顺序任务写域互不重叠，可并行调度多个 Agent 执行 |
| 7 | [TASK-ROLE-02-02](rbac-task-role-02-02-console-enforcement.md) | TASK-ROLE-02-01、TASK-USER-01-01、TASK-MENU-01-01、TASK-AUTH-01-02 | TASK-AUTH-02-02 | 待依赖任务完成后启动；按 CR-20270102-002 与 TASK-DEPT-01-02 共享 MOD-ROLE 写域，二者串行（本任务执行顺序 7 先于其执行顺序 8）；与同执行顺序 TASK-AUTH-02-02 写域互不重叠 |
| 8 | [TASK-DEPT-01-02](rbac-task-dept-01-02-dept-delete-refs-revised.md) | TASK-DEPT-01-01、TASK-USER-01-01、TASK-ROLE-01-01、TASK-AUTH-01-02 | TASK-MENU-01-03 | 待依赖任务完成后启动；按 CR-20270102-002 扩展写域至 MOD-USER/MOD-ROLE 公开应用接口，与 TASK-ROLE-02-02（执行顺序 7）共享 MOD-ROLE 写域不再并行；与同执行顺序 TASK-MENU-01-03 写域互不重叠，可并行调度多个 Agent 执行 |
| 8 | [TASK-MENU-01-03](rbac-task-menu-01-03-menu-status-nav.md) | TASK-MENU-01-01、TASK-ROLE-01-01、TASK-ROLE-02-01、TASK-ROLE-02-02、TASK-AUTH-01-02 | TASK-DEPT-01-02 | 待依赖任务完成后启动；与同执行顺序任务写域互不重叠，可并行调度多个 Agent 执行 |
| 9 | [TASK-AUDIT-01-01](rbac-task-audit-01-01-audit-query-revised.md) | TASK-AUTH-01-02、TASK-USER-01-01、TASK-ROLE-01-01、TASK-ROLE-02-01、TASK-DEPT-01-01、TASK-MENU-01-01、TASK-AUTH-02-01、TASK-AUTH-02-02 | 无 | 待依赖任务完成后启动；按 CR-20270102-003 扩展写域至 frontend/src/router/index.ts 与 frontend/src/layout/navigation.ts（P11 路由注册与导航权限映射），与 TASK-MENU-01-03 的 frontend/src/layout/** 共享布局写域，故调整至执行顺序 9 串行（TASK-MENU-01-03 已交付于执行顺序 8） |
| 10 | [TASK-CONFIG-01-01](rbac-task-config-01-01-dictionary-revised.md) | TASK-AUDIT-01-01、TASK-ROLE-02-01、TASK-AUTH-01-02 | 无 | 待依赖任务完成后启动；按 CR-20270102-004 增补 P09 路由注册/导航映射与 DictApiIT 写域；已交付，本执行顺序仅此任务 |
| 11 | [TASK-CONFIG-02-01](rbac-task-config-02-01-parameter-revised.md) | TASK-AUDIT-01-01、TASK-ROLE-02-01、TASK-AUTH-01-02 | 无 | 待依赖任务完成后启动；按 CR-20270102-005 增补 P10 路由注册/导航映射与 ParamApiIT 写域；因与 TASK-CONFIG-01-01 共享 frontend/src/router/index.ts 与 frontend/src/layout/navigation.ts 写域，调整至执行顺序 11 串行（TASK-CONFIG-01-01 已交付后执行） |
| 12 | [TASK-AUDIT-01-02](rbac-task-audit-01-02-export-retention.md) | TASK-AUDIT-01-01、TASK-CONFIG-01-01、TASK-CONFIG-02-01 | 无 | 待依赖任务完成后启动；因 TASK-CONFIG-02-01 顺延至执行顺序 11，本任务顺延至执行顺序 12，串行执行以免共享模块写域冲突 |
| 13 | [TASK-DEPT-01-03](rbac-task-dept-01-03-root-concurrency-fix.md) | TASK-DEPT-01-01 | 无 | 待依赖任务完成后启动；CR-20270102-006 授权的缺陷修复任务（BUG-RBAC-001），原与 TASK-AUDIT-01-03 同序并行，因两任务 doc_scope 均含共享缺陷登记 `docs/testing/rbac/rbac-bugs.md`，调整为执行顺序 13 单独执行（写域不与后续任务重叠） |
| 14 | [TASK-AUDIT-01-03](rbac-task-audit-01-03-a11y-fix.md) | TASK-AUDIT-01-01 | 无 | 待依赖任务完成后启动；CR-20270102-006 授权的缺陷修复任务（BUG-RBAC-002/003），因与 TASK-DEPT-01-03 共享 doc_scope `docs/testing/rbac/rbac-bugs.md` 调整为执行顺序 14 串行（TASK-DEPT-01-03 已交付） |
| 15 | [TASK-AUDIT-01-04](rbac-task-audit-01-04-minor-remediation.md) | TASK-AUDIT-01-01、TASK-AUDIT-01-02 | 无 | 待依赖任务完成后启动；CR-20270102-008 授权的审计遗留 minor 缺陷与测试补齐任务（BUG-RBAC-004/005/006/007/011），因共享 task-list 与缺陷登记活文档写域，按执行顺序 15 串行执行 |
| 16 | [TASK-CONFIG-01-02](rbac-task-config-01-02-dict-minor-remediation.md) | TASK-CONFIG-01-01 | 无 | 待依赖任务完成后启动；CR-20270102-008 授权的字典遗留修复任务（BUG-RBAC-008/009/011），与 TASK-AUDIT-01-04 共享 task-list/缺陷登记写域，按执行顺序 16 串行执行 |
| 17 | [TASK-CONFIG-02-02](rbac-task-config-02-02-param-minor-remediation.md) | TASK-CONFIG-02-01 | 无 | 待依赖任务完成后启动；CR-20270102-008 授权的参数遗留修复任务（BUG-RBAC-010/011），与前述任务共享 task-list/缺陷登记写域，按执行顺序 17 串行执行 |

## 3. 进度总览

按活动特性汇总需求与测试进度：FR 数与 AC 总数等于该特性当前有效数量，开发完成 AC 数只统计开发状态为开发完成的 AC 行，测试通过 AC 数只统计测试状态为测试通过的 AC 行；当前 TASK-AUTH-01-01 与 TASK-AUTH-01-02 已交付 FEAT-AUTH-01 全部 20 条 AC 开发，TASK-DEPT-01-01 与 TASK-DEPT-01-02 已交付 FEAT-DEPT-01 全部 14 条 AC 开发，TASK-MENU-01-01、TASK-MENU-01-02 与 TASK-MENU-01-03 已交付 FEAT-MENU-01 全部 17 条 AC 开发，TASK-AUTH-02-01 与 TASK-AUTH-02-02 已交付 FEAT-AUTH-02 全部 19 条 AC 开发（AC-AUTH-02-01 至 04、19 由 TASK-AUTH-02-01 交付，AC-AUTH-02-05 至 18 由 TASK-AUTH-02-02 交付），TASK-ROLE-01-01 已交付 FEAT-ROLE-01 全部 16 条 AC 开发，TASK-ROLE-02-01 与 TASK-ROLE-02-02 已交付 FEAT-ROLE-02 全部 21 条 AC 开发（AC-ROLE-02-01、03、04、05、16、17、20 由 TASK-ROLE-02-02 交付），TASK-USER-01-01 已交付 FEAT-USER-01 全部 20 条 AC 开发，TASK-AUDIT-01-01 已交付 FEAT-AUDIT-01 的 13 条 AC 开发（AC-AUDIT-01-01、02、03、04、06、07、09、10、11、15、16、17、18 由 TASK-AUDIT-01-01 交付），TASK-AUDIT-01-02 已交付 FEAT-AUDIT-01 的其余 5 条 AC 开发（AC-AUDIT-01-05、08、12、13、14 由 TASK-AUDIT-01-02 交付），TASK-CONFIG-01-01 已交付 FEAT-CONFIG-01 全部 16 条 AC 开发（AC-CONFIG-01-01 至 AC-CONFIG-01-16 由 TASK-CONFIG-01-01 交付），TASK-CONFIG-02-01 已交付 FEAT-CONFIG-02 全部 12 条 AC 开发（AC-CONFIG-02-01 至 AC-CONFIG-02-12 由 TASK-CONFIG-02-01 交付），全部 22 个任务已完成开发并交付（含 CR-20270102-008 新增的 3 个 remediation 任务），G6 已执行 291/291 TC 通过、173/173 AC 测试通过；测试报告 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md`（TR-RBAC-v1.0.0 v1.3）与缺陷登记 `docs/testing/rbac/rbac-bugs.md`（BUG-RBAC-001/002/003）、`docs/testing/rbac/rbac-20270102-bugs.md`（BUG-RBAC-004 至 011，已修复关闭）已登记。

<!-- table:task-progress -->

| 模块 | 特性 | FR 数 | AC 总数 | 开发完成 AC 数 | 测试通过 AC 数 | 特性状态 | 最近更新 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| MOD-AUTH | FEAT-AUTH-01 | 7 | 20 | 20 | 20 | 已完成 | 2027-01-02 |
| MOD-AUTH | FEAT-AUTH-02 | 5 | 19 | 19 | 19 | 已完成 | 2027-01-02 |
| MOD-USER | FEAT-USER-01 | 8 | 20 | 20 | 20 | 已完成 | 2027-01-02 |
| MOD-ROLE | FEAT-ROLE-01 | 6 | 16 | 16 | 16 | 已完成 | 2027-01-02 |
| MOD-ROLE | FEAT-ROLE-02 | 6 | 21 | 21 | 21 | 已完成 | 2027-01-02 |
| MOD-MENU | FEAT-MENU-01 | 5 | 17 | 17 | 17 | 已完成 | 2027-01-02 |
| MOD-DEPT | FEAT-DEPT-01 | 4 | 14 | 14 | 14 | 已完成 | 2027-01-02 |
| MOD-CONFIG | FEAT-CONFIG-01 | 5 | 16 | 16 | 16 | 已完成 | 2027-01-02 |
| MOD-CONFIG | FEAT-CONFIG-02 | 5 | 12 | 12 | 12 | 已完成 | 2027-01-02 |
| MOD-AUDIT | FEAT-AUDIT-01 | 6 | 18 | 18 | 18 | 已完成 | 2027-01-02 |

## 4. 需求开发与测试清单

逐条列出全部活动特性的全部有效验收标准，开发任务列填写覆盖该 AC 的全部 TASK 编号，测试用例列绑定现有 TC 用例集的真实 TC 编号；TASK-AUTH-01-01 与 TASK-AUTH-01-02 已标记 FEAT-AUTH-01 全部 20 条 AC 开发完成并回填 JUnit 证据，TASK-DEPT-01-01 与 TASK-DEPT-01-02 已标记 FEAT-DEPT-01 全部 14 条 AC 开发完成并回填 JUnit 证据，TASK-MENU-01-01、TASK-MENU-01-02 与 TASK-MENU-01-03 已标记 FEAT-MENU-01 全部 17 条 AC 开发完成并回填 JUnit 证据，TASK-AUTH-02-01 与 TASK-AUTH-02-02 已标记 FEAT-AUTH-02 全部 19 条 AC（AC-AUTH-02-01 至 19，其中 AC-AUTH-02-05 至 18 由 TASK-AUTH-02-02 交付）开发完成并回填 JUnit 证据，TASK-ROLE-01-01 已标记 FEAT-ROLE-01 全部 16 条 AC 开发完成并回填 JUnit 证据，TASK-ROLE-02-01 与 TASK-ROLE-02-02 已标记 FEAT-ROLE-02 全部 21 条 AC 开发完成并回填 JUnit 证据（AC-ROLE-02-01、03、04、05、16、17、20 由 TASK-ROLE-02-02 交付），TASK-USER-01-01 已标记 FEAT-USER-01 全部 20 条 AC 开发完成并回填 JUnit 证据，TASK-AUDIT-01-01 已标记 FEAT-AUDIT-01 的 13 条 AC（AC-AUDIT-01-01、02、03、04、06、07、09、10、11、15、16、17、18）开发完成并回填 JUnit 证据，TASK-AUDIT-01-02 已标记 FEAT-AUDIT-01 的其余 5 条 AC（AC-AUDIT-01-05、08、12、13、14）开发完成并回填 JUnit 证据（`.sdlc/evidence/TASK-AUDIT-01-02-junit.xml`），TASK-CONFIG-01-01 已标记 FEAT-CONFIG-01 全部 16 条 AC 开发完成并回填 JUnit 证据（`.sdlc/evidence/TASK-CONFIG-01-01-junit.xml`），TASK-CONFIG-02-01 已标记 FEAT-CONFIG-02 全部 12 条 AC 开发完成并回填 JUnit 证据（`.sdlc/evidence/TASK-CONFIG-02-01-junit.xml`），全部 22 个任务已完成开发并交付（CR-20270102-008 新增 TASK-AUDIT-01-04、TASK-CONFIG-01-02、TASK-CONFIG-02-02 承接遗留修复与测试补齐，受影响 AC 开发任务与证据列已回填）；G6 已回填 291/291 TC 通过、173/173 AC 测试通过（含 TASK-DEPT-01-03 修复 BUG-RBAC-001、TASK-AUDIT-01-03 修复 BUG-RBAC-002/003 与本轮 TASK-AUDIT-01-04/TASK-CONFIG-01-02/TASK-CONFIG-02-02 修复 BUG-RBAC-004 至 011 的真实回归证据：前端 95 文件/525 用例、后端 111 suites/716 testcases 全部通过），测试报告 TR-RBAC-v1.0.0（替代版本 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md` v1.3）与缺陷登记 `docs/testing/rbac/rbac-20270102-bugs.md` 已出具；独立 Critic 审查与最终通过结论以 `.sdlc/reviews/` 实际记录为准，不预填通过结论。

<!-- table:task-checklist -->

| 模块 | 特性 | 功能需求 | 验收标准 | 开发任务 | 开发状态 | 测试用例 | 测试状态 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-01 | AC-AUTH-01-01 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-001 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-01 | AC-AUTH-01-02 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-002 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-01 | AC-AUTH-01-03 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-003 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-01 | AC-AUTH-01-04 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-004 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-02 | AC-AUTH-01-05 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-005、TC-AUTH-01-021、TC-AUTH-01-026 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-02 | AC-AUTH-01-06 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-006 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-02 | AC-AUTH-01-07 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-007 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-02 | AC-AUTH-01-08 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-008 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-03 | AC-AUTH-01-09 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-009 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-03 | AC-AUTH-01-10 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-010 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-03 | AC-AUTH-01-11 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-011 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-04 | AC-AUTH-01-12 | TASK-AUTH-01-02 | 开发完成 | TC-AUTH-01-012 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-04 | AC-AUTH-01-13 | TASK-AUTH-01-02 | 开发完成 | TC-AUTH-01-013 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-04 | AC-AUTH-01-14 | TASK-AUTH-01-02 | 开发完成 | TC-AUTH-01-014 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-05 | AC-AUTH-01-15 | TASK-AUTH-01-02 | 开发完成 | TC-AUTH-01-015 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-06 | AC-AUTH-01-16 | TASK-AUTH-01-02 | 开发完成 | TC-AUTH-01-016 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-06 | AC-AUTH-01-17 | TASK-AUTH-01-02 | 开发完成 | TC-AUTH-01-017、TC-AUTH-01-022、TC-AUTH-01-023、TC-AUTH-01-024、TC-AUTH-01-025、TC-AUTH-01-027 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-06 | AC-AUTH-01-18 | TASK-AUTH-01-02 | 开发完成 | TC-AUTH-01-018 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-07 | AC-AUTH-01-19 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-019 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-07 | AC-AUTH-01-20 | TASK-AUTH-01-01 | 开发完成 | TC-AUTH-01-020 | 测试通过 | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-01 | AC-AUTH-02-01 | TASK-AUTH-02-01 | 开发完成 | TC-AUTH-02-001、TC-AUTH-02-023、TC-AUTH-02-024、TC-AUTH-02-025、TC-AUTH-02-026 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-01 | AC-AUTH-02-02 | TASK-AUTH-02-01 | 开发完成 | TC-AUTH-02-002 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-01 | AC-AUTH-02-03 | TASK-AUTH-02-01 | 开发完成 | TC-AUTH-02-003 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-01 | AC-AUTH-02-04 | TASK-AUTH-02-01 | 开发完成 | TC-AUTH-02-004 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-01-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-02 | AC-AUTH-02-05 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-005 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-02 | AC-AUTH-02-06 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-006 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-02 | AC-AUTH-02-07 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-007 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-02 | AC-AUTH-02-08 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-008 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-02 | AC-AUTH-02-09 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-009 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-03 | AC-AUTH-02-10 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-010 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-03 | AC-AUTH-02-11 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-011 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-03 | AC-AUTH-02-12 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-012 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-04 | AC-AUTH-02-13 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-013、TC-AUTH-02-021、TC-AUTH-02-022 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-04 | AC-AUTH-02-14 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-014 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-05 | AC-AUTH-02-15 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-015 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-05 | AC-AUTH-02-16 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-016 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-05 | AC-AUTH-02-17 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-017 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-05 | AC-AUTH-02-18 | TASK-AUTH-02-02 | 开发完成 | TC-AUTH-02-018 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-01 | AC-AUTH-02-19 | TASK-AUTH-02-01 | 开发完成 | TC-AUTH-02-019、TC-AUTH-02-020 | 测试通过 | .sdlc/evidence/TASK-AUTH-02-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-01 | AC-USER-01-01 | TASK-USER-01-01 | 开发完成 | TC-USER-01-001 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-01 | AC-USER-01-02 | TASK-USER-01-01 | 开发完成 | TC-USER-01-002 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-02 | AC-USER-01-03 | TASK-USER-01-01 | 开发完成 | TC-USER-01-003、TC-USER-01-027、TC-USER-01-028、TC-USER-01-029、TC-USER-01-030、TC-USER-01-031、TC-USER-01-033、TC-USER-01-038 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-02 | AC-USER-01-04 | TASK-USER-01-01 | 开发完成 | TC-USER-01-004 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-02 | AC-USER-01-05 | TASK-USER-01-01 | 开发完成 | TC-USER-01-005 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-02 | AC-USER-01-06 | TASK-USER-01-01 | 开发完成 | TC-USER-01-006 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-02 | AC-USER-01-07 | TASK-USER-01-01 | 开发完成 | TC-USER-01-007、TC-USER-01-008 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-03 | AC-USER-01-08 | TASK-USER-01-01 | 开发完成 | TC-USER-01-009、TC-USER-01-032 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-03 | AC-USER-01-09 | TASK-USER-01-01 | 开发完成 | TC-USER-01-010 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-04 | AC-USER-01-10 | TASK-USER-01-01 | 开发完成 | TC-USER-01-011 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-04 | AC-USER-01-11 | TASK-USER-01-01 | 开发完成 | TC-USER-01-012 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-04 | AC-USER-01-12 | TASK-USER-01-01 | 开发完成 | TC-USER-01-013 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-05 | AC-USER-01-13 | TASK-USER-01-01 | 开发完成 | TC-USER-01-014 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-05 | AC-USER-01-14 | TASK-USER-01-01 | 开发完成 | TC-USER-01-015 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-06 | AC-USER-01-15 | TASK-USER-01-01 | 开发完成 | TC-USER-01-016、TC-USER-01-035、TC-USER-01-037 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-06 | AC-USER-01-16 | TASK-USER-01-01 | 开发完成 | TC-USER-01-017、TC-USER-01-018 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-01 | AC-USER-01-17 | TASK-USER-01-01 | 开发完成 | TC-USER-01-019 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-01 | AC-USER-01-18 | TASK-USER-01-01 | 开发完成 | TC-USER-01-020、TC-USER-01-021、TC-USER-01-022 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-07 | AC-USER-01-19 | TASK-USER-01-01 | 开发完成 | TC-USER-01-023、TC-USER-01-036 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-USER | FEAT-USER-01 | FR-USER-01-01 | AC-USER-01-20 | TASK-USER-01-01 | 开发完成 | TC-USER-01-024、TC-USER-01-025、TC-USER-01-026、TC-USER-01-034 | 测试通过 | .sdlc/evidence/TASK-USER-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-01 | AC-ROLE-01-01 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-001、TC-ROLE-01-021 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-02 | AC-ROLE-01-02 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-002、TC-ROLE-01-024、TC-ROLE-01-025、TC-ROLE-01-026、TC-ROLE-01-028、TC-ROLE-01-030 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-02 | AC-ROLE-01-03 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-003、TC-ROLE-01-004 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-03 | AC-ROLE-01-04 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-005、TC-ROLE-01-027 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-03 | AC-ROLE-01-05 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-006、TC-ROLE-01-007 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-04 | AC-ROLE-01-06 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-008 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-04 | AC-ROLE-01-07 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-009 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-04 | AC-ROLE-01-08 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-010 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-04 | AC-ROLE-01-09 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-011 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-05 | AC-ROLE-01-10 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-012、TC-ROLE-01-022、TC-ROLE-01-023 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-05 | AC-ROLE-01-11 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-013、TC-ROLE-01-014 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-06 | AC-ROLE-01-12 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-015 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-06 | AC-ROLE-01-13 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-016、TC-ROLE-01-017、TC-ROLE-01-029 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-06 | AC-ROLE-01-14 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-018 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-02 | AC-ROLE-01-15 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-019 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-02 | AC-ROLE-01-16 | TASK-ROLE-01-01 | 开发完成 | TC-ROLE-01-020 | 测试通过 | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-01 | AC-ROLE-02-01 | TASK-ROLE-02-02 | 开发完成 | TC-ROLE-02-001 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-02-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-01 | AC-ROLE-02-02 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-002 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-01 | AC-ROLE-02-03 | TASK-ROLE-02-02 | 开发完成 | TC-ROLE-02-003 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-02-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-01 | AC-ROLE-02-04 | TASK-ROLE-02-02 | 开发完成 | TC-ROLE-02-004 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-02-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-01 | AC-ROLE-02-05 | TASK-ROLE-02-02 | 开发完成 | TC-ROLE-02-005、TC-ROLE-02-006 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-02-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-01 | AC-ROLE-02-06 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-007 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-02 | AC-ROLE-02-07 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-008、TC-ROLE-02-024、TC-ROLE-02-025 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-02 | AC-ROLE-02-08 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-009 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-03 | AC-ROLE-02-09 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-010 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-03 | AC-ROLE-02-10 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-011 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-03 | AC-ROLE-02-11 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-012 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-03 | AC-ROLE-02-12 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-013 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-04 | AC-ROLE-02-13 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-014 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-04 | AC-ROLE-02-14 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-015 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-04 | AC-ROLE-02-15 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-016 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-05 | AC-ROLE-02-16 | TASK-ROLE-02-02 | 开发完成 | TC-ROLE-02-017 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-02-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-05 | AC-ROLE-02-17 | TASK-ROLE-02-02 | 开发完成 | TC-ROLE-02-018 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-02-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-06 | AC-ROLE-02-18 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-019 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-04 | AC-ROLE-02-19 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-020 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-03 | AC-ROLE-02-20 | TASK-ROLE-02-02 | 开发完成 | TC-ROLE-02-021、TC-ROLE-02-022 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-02-junit.xml |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-04 | AC-ROLE-02-21 | TASK-ROLE-02-01 | 开发完成 | TC-ROLE-02-023 | 测试通过 | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-01 | AC-MENU-01-01 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-001、TC-MENU-01-023 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-01 | AC-MENU-01-02 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-002 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-02 | AC-MENU-01-03 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-003、TC-MENU-01-024、TC-MENU-01-025、TC-MENU-01-026、TC-MENU-01-028、TC-MENU-01-029 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-02 | AC-MENU-01-04 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-004、TC-MENU-01-005、TC-MENU-01-006、TC-MENU-01-007、TC-MENU-01-008 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-03 | AC-MENU-01-05 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-009、TC-MENU-01-027 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-03 | AC-MENU-01-06 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-010、TC-MENU-01-011 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-04 | AC-MENU-01-07 | TASK-MENU-01-03 | 开发完成 | TC-MENU-01-012 | 测试通过 | .sdlc/evidence/TASK-MENU-01-03-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-04 | AC-MENU-01-08 | TASK-MENU-01-03 | 开发完成 | TC-MENU-01-013 | 测试通过 | .sdlc/evidence/TASK-MENU-01-03-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-05 | AC-MENU-01-09 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-014 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-05 | AC-MENU-01-10 | TASK-MENU-01-02 | 开发完成 | TC-MENU-01-015 | 测试通过 | .sdlc/evidence/TASK-MENU-01-02-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-05 | AC-MENU-01-11 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-016 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-02 | AC-MENU-01-12 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-017 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-02 | AC-MENU-01-13 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-018 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-03 | AC-MENU-01-14 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-019 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-03 | AC-MENU-01-15 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-020 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-02 | AC-MENU-01-16 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-021 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-01 | AC-MENU-01-17 | TASK-MENU-01-01 | 开发完成 | TC-MENU-01-022 | 测试通过 | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-01 | AC-DEPT-01-01 | TASK-DEPT-01-01、TASK-DEPT-01-03 | 开发完成 | TC-DEPT-01-001、TC-DEPT-01-020 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml、.sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-02 | AC-DEPT-01-02 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-002、TC-DEPT-01-021、TC-DEPT-01-022、TC-DEPT-01-023、TC-DEPT-01-025、TC-DEPT-01-026 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-02 | AC-DEPT-01-03 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-003、TC-DEPT-01-004、TC-DEPT-01-005 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-03 | AC-DEPT-01-04 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-006、TC-DEPT-01-019、TC-DEPT-01-024 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-03 | AC-DEPT-01-05 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-007 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-03 | AC-DEPT-01-06 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-008 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-04 | AC-DEPT-01-07 | TASK-DEPT-01-02 | 开发完成 | TC-DEPT-01-009、TC-DEPT-01-010、TC-DEPT-01-011 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-02-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-04 | AC-DEPT-01-08 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-012 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-04 | AC-DEPT-01-09 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-013 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-03 | AC-DEPT-01-10 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-014 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-02 | AC-DEPT-01-11 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-015 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-03 | AC-DEPT-01-12 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-016 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-03 | AC-DEPT-01-13 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-017 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-01 | AC-DEPT-01-14 | TASK-DEPT-01-01 | 开发完成 | TC-DEPT-01-018 | 测试通过 | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-01 | AC-CONFIG-01-01 | TASK-CONFIG-01-01、TASK-CONFIG-01-02 | 开发完成 | TC-CONFIG-01-001、TC-CONFIG-01-024 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml、.sdlc/evidence/TASK-CONFIG-01-02-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-02 | AC-CONFIG-01-02 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-002、TC-CONFIG-01-025、TC-CONFIG-01-026、TC-CONFIG-01-027、TC-CONFIG-01-029、TC-CONFIG-01-031 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-02 | AC-CONFIG-01-03 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-003、TC-CONFIG-01-004、TC-CONFIG-01-005、TC-CONFIG-01-006、TC-CONFIG-01-028 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-03 | AC-CONFIG-01-04 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-007 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-03 | AC-CONFIG-01-05 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-008、TC-CONFIG-01-009、TC-CONFIG-01-010、TC-CONFIG-01-011 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-03 | AC-CONFIG-01-06 | TASK-CONFIG-01-01、TASK-CONFIG-01-02 | 开发完成 | TC-CONFIG-01-012、TC-CONFIG-01-013 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml、.sdlc/evidence/TASK-CONFIG-01-02-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-04 | AC-CONFIG-01-07 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-014、TC-CONFIG-01-030 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-04 | AC-CONFIG-01-08 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-015 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-04 | AC-CONFIG-01-09 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-016 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-05 | AC-CONFIG-01-10 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-017 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-05 | AC-CONFIG-01-11 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-018 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-05 | AC-CONFIG-01-12 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-019 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-02 | AC-CONFIG-01-13 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-020 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-01 | AC-CONFIG-01-14 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-021 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-02 | AC-CONFIG-01-15 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-022 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-04 | AC-CONFIG-01-16 | TASK-CONFIG-01-01 | 开发完成 | TC-CONFIG-01-023 | 测试通过 | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-01 | AC-CONFIG-02-01 | TASK-CONFIG-02-01 | 开发完成 | TC-CONFIG-02-001 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-02 | AC-CONFIG-02-02 | TASK-CONFIG-02-01、TASK-CONFIG-02-02 | 开发完成 | TC-CONFIG-02-002、TC-CONFIG-02-017、TC-CONFIG-02-018、TC-CONFIG-02-019、TC-CONFIG-02-021、TC-CONFIG-02-022 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml、.sdlc/evidence/TASK-CONFIG-02-02-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-02 | AC-CONFIG-02-03 | TASK-CONFIG-02-01、TASK-CONFIG-02-02 | 开发完成 | TC-CONFIG-02-003、TC-CONFIG-02-004、TC-CONFIG-02-005、TC-CONFIG-02-006、TC-CONFIG-02-007 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml、.sdlc/evidence/TASK-CONFIG-02-02-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-02 | AC-CONFIG-02-04 | TASK-CONFIG-02-01、TASK-CONFIG-02-02 | 开发完成 | TC-CONFIG-02-008、TC-CONFIG-02-020 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml、.sdlc/evidence/TASK-CONFIG-02-02-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-03 | AC-CONFIG-02-05 | TASK-CONFIG-02-01 | 开发完成 | TC-CONFIG-02-009 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-04 | AC-CONFIG-02-06 | TASK-CONFIG-02-01 | 开发完成 | TC-CONFIG-02-010 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-04 | AC-CONFIG-02-07 | TASK-CONFIG-02-01 | 开发完成 | TC-CONFIG-02-011 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-05 | AC-CONFIG-02-08 | TASK-CONFIG-02-01 | 开发完成 | TC-CONFIG-02-012 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-05 | AC-CONFIG-02-09 | TASK-CONFIG-02-01 | 开发完成 | TC-CONFIG-02-013 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-01 | AC-CONFIG-02-10 | TASK-CONFIG-02-01 | 开发完成 | TC-CONFIG-02-014 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-02 | AC-CONFIG-02-11 | TASK-CONFIG-02-01 | 开发完成 | TC-CONFIG-02-015 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-04 | AC-CONFIG-02-12 | TASK-CONFIG-02-01 | 开发完成 | TC-CONFIG-02-016 | 测试通过 | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-01 | AC-AUDIT-01-01 | TASK-AUDIT-01-01、TASK-AUDIT-01-03、TASK-AUDIT-01-04 | 开发完成 | TC-AUDIT-01-001、TC-AUDIT-01-037 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml、.sdlc/evidence/TASK-AUDIT-01-03-junit.xml、.sdlc/evidence/TASK-AUDIT-01-04-junit.xml、.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-01 | AC-AUDIT-01-02 | TASK-AUDIT-01-01、TASK-AUDIT-01-03、TASK-AUDIT-01-04 | 开发完成 | TC-AUDIT-01-002 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml、.sdlc/evidence/TASK-AUDIT-01-03-junit.xml、.sdlc/evidence/TASK-AUDIT-01-04-junit.xml、.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-01 | AC-AUDIT-01-03 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-003、TC-AUDIT-01-004 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-02 | AC-AUDIT-01-04 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-005 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-02 | AC-AUDIT-01-05 | TASK-AUDIT-01-02 | 开发完成 | TC-AUDIT-01-006、TC-AUDIT-01-007 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-02-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-02 | AC-AUDIT-01-06 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-008 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-02 | AC-AUDIT-01-07 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-009 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-02 | AC-AUDIT-01-08 | TASK-AUDIT-01-02 | 开发完成 | TC-AUDIT-01-010 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-02-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-03 | AC-AUDIT-01-09 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-011、TC-AUDIT-01-029 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-03 | AC-AUDIT-01-10 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-012、TC-AUDIT-01-013、TC-AUDIT-01-014、TC-AUDIT-01-015、TC-AUDIT-01-016 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-03 | AC-AUDIT-01-11 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-017、TC-AUDIT-01-031 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-04 | AC-AUDIT-01-12 | TASK-AUDIT-01-02、TASK-AUDIT-01-04 | 开发完成 | TC-AUDIT-01-018、TC-AUDIT-01-019、TC-AUDIT-01-030、TC-AUDIT-01-032、TC-AUDIT-01-033、TC-AUDIT-01-035、TC-AUDIT-01-036 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-02-junit.xml、.sdlc/evidence/TASK-AUDIT-01-04-junit.xml、.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-02 | AC-AUDIT-01-13 | TASK-AUDIT-01-02 | 开发完成 | TC-AUDIT-01-020 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-02-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-05 | AC-AUDIT-01-14 | TASK-AUDIT-01-02 | 开发完成 | TC-AUDIT-01-021、TC-AUDIT-01-022 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-02-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-01 | AC-AUDIT-01-15 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-023 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-02 | AC-AUDIT-01-16 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-024 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-02 | AC-AUDIT-01-17 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-025、TC-AUDIT-01-026、TC-AUDIT-01-027、TC-AUDIT-01-034 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-02 | AC-AUDIT-01-18 | TASK-AUDIT-01-01 | 开发完成 | TC-AUDIT-01-028 | 测试通过 | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |

## 5. 任务执行索引（自下而上）

按任务包反查覆盖 AC、由覆盖 AC 推导的 FR、特性与模块；覆盖 AC 与第 4 节开发任务列双向一致，交付说明与证据在对应 TASK 交付后回填。

<!-- table:task-index -->

| 任务包 | 交付说明/提交 | 覆盖 AC | 对应 FR | 对应特性 | 对应模块 | 证据 |
| --- | --- | --- | --- | --- | --- | --- |
| TASK-AUDIT-01-01 | docs/tasks/rbac/rbac-task-audit-01-01-delivery.md | AC-AUDIT-01-01、AC-AUDIT-01-02、AC-AUDIT-01-03、AC-AUDIT-01-04、AC-AUDIT-01-06、AC-AUDIT-01-07、AC-AUDIT-01-09、AC-AUDIT-01-10、AC-AUDIT-01-11、AC-AUDIT-01-15、AC-AUDIT-01-16、AC-AUDIT-01-17、AC-AUDIT-01-18 | FR-AUDIT-01-01、FR-AUDIT-01-02、FR-AUDIT-01-03、FR-AUDIT-01-06 | FEAT-AUDIT-01 | MOD-AUDIT | .sdlc/evidence/TASK-AUDIT-01-01-junit.xml |
| TASK-AUDIT-01-02 | docs/tasks/rbac/rbac-task-audit-01-02-delivery.md | AC-AUDIT-01-05、AC-AUDIT-01-08、AC-AUDIT-01-12、AC-AUDIT-01-13、AC-AUDIT-01-14 | FR-AUDIT-01-02、FR-AUDIT-01-04、FR-AUDIT-01-05 | FEAT-AUDIT-01 | MOD-AUDIT | .sdlc/evidence/TASK-AUDIT-01-02-junit.xml |
| TASK-DEPT-01-03 | docs/tasks/rbac/rbac-task-dept-01-03-delivery.md | AC-DEPT-01-01 | FR-DEPT-01-01 | FEAT-DEPT-01 | MOD-DEPT | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TASK-AUDIT-01-03 | docs/tasks/rbac/rbac-task-audit-01-03-delivery.md | AC-AUDIT-01-01、AC-AUDIT-01-02 | FR-AUDIT-01-01 | FEAT-AUDIT-01 | MOD-AUDIT | .sdlc/evidence/TASK-AUDIT-01-03-junit.xml |
| TASK-AUDIT-01-04 | docs/tasks/rbac/rbac-task-audit-01-04-delivery.md | AC-AUDIT-01-01、AC-AUDIT-01-02、AC-AUDIT-01-12 | FR-AUDIT-01-01、FR-AUDIT-01-04 | FEAT-AUDIT-01 | MOD-AUDIT | .sdlc/evidence/TASK-AUDIT-01-04-junit.xml、.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml |
| TASK-CONFIG-01-02 | docs/tasks/rbac/rbac-task-config-01-02-delivery.md | AC-CONFIG-01-01、AC-CONFIG-01-06 | FR-CONFIG-01-01、FR-CONFIG-01-03 | FEAT-CONFIG-01 | MOD-CONFIG | .sdlc/evidence/TASK-CONFIG-01-02-junit.xml |
| TASK-CONFIG-02-02 | docs/tasks/rbac/rbac-task-config-02-02-delivery.md | AC-CONFIG-02-02、AC-CONFIG-02-03、AC-CONFIG-02-04 | FR-CONFIG-02-02 | FEAT-CONFIG-02 | MOD-CONFIG | .sdlc/evidence/TASK-CONFIG-02-02-junit.xml |
| TASK-AUTH-01-01 | docs/tasks/rbac/rbac-task-auth-01-01-delivery.md | AC-AUTH-01-01、AC-AUTH-01-02、AC-AUTH-01-03、AC-AUTH-01-04、AC-AUTH-01-05、AC-AUTH-01-06、AC-AUTH-01-07、AC-AUTH-01-08、AC-AUTH-01-09、AC-AUTH-01-10、AC-AUTH-01-11、AC-AUTH-01-19、AC-AUTH-01-20 | FR-AUTH-01-01、FR-AUTH-01-02、FR-AUTH-01-03、FR-AUTH-01-07 | FEAT-AUTH-01 | MOD-AUTH | .sdlc/evidence/TASK-AUTH-01-01-junit.xml |
| TASK-AUTH-01-02 | docs/tasks/rbac/rbac-task-auth-01-02-delivery.md | AC-AUTH-01-12、AC-AUTH-01-13、AC-AUTH-01-14、AC-AUTH-01-15、AC-AUTH-01-16、AC-AUTH-01-17、AC-AUTH-01-18 | FR-AUTH-01-04、FR-AUTH-01-05、FR-AUTH-01-06 | FEAT-AUTH-01 | MOD-AUTH | .sdlc/evidence/TASK-AUTH-01-02-junit.xml |
| TASK-AUTH-02-01 | docs/tasks/rbac/rbac-task-auth-02-01-delivery.md | AC-AUTH-02-01、AC-AUTH-02-02、AC-AUTH-02-03、AC-AUTH-02-04、AC-AUTH-02-19 | FR-AUTH-02-01 | FEAT-AUTH-02 | MOD-AUTH | .sdlc/evidence/TASK-AUTH-02-01-junit.xml |
| TASK-AUTH-02-02 | docs/tasks/rbac/rbac-task-auth-02-02-delivery.md | AC-AUTH-02-05、AC-AUTH-02-06、AC-AUTH-02-07、AC-AUTH-02-08、AC-AUTH-02-09、AC-AUTH-02-10、AC-AUTH-02-11、AC-AUTH-02-12、AC-AUTH-02-13、AC-AUTH-02-14、AC-AUTH-02-15、AC-AUTH-02-16、AC-AUTH-02-17、AC-AUTH-02-18 | FR-AUTH-02-02、FR-AUTH-02-03、FR-AUTH-02-04、FR-AUTH-02-05 | FEAT-AUTH-02 | MOD-AUTH | .sdlc/evidence/TASK-AUTH-02-02-junit.xml |
| TASK-CONFIG-01-01 | docs/tasks/rbac/rbac-task-config-01-01-delivery.md | AC-CONFIG-01-01、AC-CONFIG-01-02、AC-CONFIG-01-03、AC-CONFIG-01-04、AC-CONFIG-01-05、AC-CONFIG-01-06、AC-CONFIG-01-07、AC-CONFIG-01-08、AC-CONFIG-01-09、AC-CONFIG-01-10、AC-CONFIG-01-11、AC-CONFIG-01-12、AC-CONFIG-01-13、AC-CONFIG-01-14、AC-CONFIG-01-15、AC-CONFIG-01-16 | FR-CONFIG-01-01、FR-CONFIG-01-02、FR-CONFIG-01-03、FR-CONFIG-01-04、FR-CONFIG-01-05 | FEAT-CONFIG-01 | MOD-CONFIG | .sdlc/evidence/TASK-CONFIG-01-01-junit.xml |
| TASK-CONFIG-02-01 | docs/tasks/rbac/rbac-task-config-02-01-delivery.md | AC-CONFIG-02-01、AC-CONFIG-02-02、AC-CONFIG-02-03、AC-CONFIG-02-04、AC-CONFIG-02-05、AC-CONFIG-02-06、AC-CONFIG-02-07、AC-CONFIG-02-08、AC-CONFIG-02-09、AC-CONFIG-02-10、AC-CONFIG-02-11、AC-CONFIG-02-12 | FR-CONFIG-02-01、FR-CONFIG-02-02、FR-CONFIG-02-03、FR-CONFIG-02-04、FR-CONFIG-02-05 | FEAT-CONFIG-02 | MOD-CONFIG | .sdlc/evidence/TASK-CONFIG-02-01-junit.xml |
| TASK-DEPT-01-01 | docs/tasks/rbac/rbac-task-dept-01-01-delivery.md | AC-DEPT-01-01、AC-DEPT-01-02、AC-DEPT-01-03、AC-DEPT-01-04、AC-DEPT-01-05、AC-DEPT-01-06、AC-DEPT-01-08、AC-DEPT-01-09、AC-DEPT-01-10、AC-DEPT-01-11、AC-DEPT-01-12、AC-DEPT-01-13、AC-DEPT-01-14 | FR-DEPT-01-01、FR-DEPT-01-02、FR-DEPT-01-03、FR-DEPT-01-04 | FEAT-DEPT-01 | MOD-DEPT | .sdlc/evidence/TASK-DEPT-01-01-junit.xml |
| TASK-DEPT-01-02 | docs/tasks/rbac/rbac-task-dept-01-02-delivery.md | AC-DEPT-01-07 | FR-DEPT-01-04 | FEAT-DEPT-01 | MOD-DEPT | .sdlc/evidence/TASK-DEPT-01-02-junit.xml |
| TASK-MENU-01-01 | docs/tasks/rbac/rbac-task-menu-01-01-delivery.md | AC-MENU-01-01、AC-MENU-01-02、AC-MENU-01-03、AC-MENU-01-04、AC-MENU-01-05、AC-MENU-01-06、AC-MENU-01-09、AC-MENU-01-11、AC-MENU-01-12、AC-MENU-01-13、AC-MENU-01-14、AC-MENU-01-15、AC-MENU-01-16、AC-MENU-01-17 | FR-MENU-01-01、FR-MENU-01-02、FR-MENU-01-03、FR-MENU-01-04、FR-MENU-01-05 | FEAT-MENU-01 | MOD-MENU | .sdlc/evidence/TASK-MENU-01-01-junit.xml |
| TASK-MENU-01-02 | docs/tasks/rbac/rbac-task-menu-01-02-delivery.md | AC-MENU-01-10 | FR-MENU-01-05 | FEAT-MENU-01 | MOD-MENU | .sdlc/evidence/TASK-MENU-01-02-junit.xml |
| TASK-MENU-01-03 | docs/tasks/rbac/rbac-task-menu-01-03-delivery.md | AC-MENU-01-07、AC-MENU-01-08 | FR-MENU-01-04 | FEAT-MENU-01 | MOD-MENU | .sdlc/evidence/TASK-MENU-01-03-junit.xml |
| TASK-ROLE-01-01 | docs/tasks/rbac/rbac-task-role-01-01-delivery.md | AC-ROLE-01-01、AC-ROLE-01-02、AC-ROLE-01-03、AC-ROLE-01-04、AC-ROLE-01-05、AC-ROLE-01-06、AC-ROLE-01-07、AC-ROLE-01-08、AC-ROLE-01-09、AC-ROLE-01-10、AC-ROLE-01-11、AC-ROLE-01-12、AC-ROLE-01-13、AC-ROLE-01-14、AC-ROLE-01-15、AC-ROLE-01-16 | FR-ROLE-01-01、FR-ROLE-01-02、FR-ROLE-01-03、FR-ROLE-01-04、FR-ROLE-01-05、FR-ROLE-01-06 | FEAT-ROLE-01 | MOD-ROLE | .sdlc/evidence/TASK-ROLE-01-01-junit.xml |
| TASK-ROLE-02-01 | docs/tasks/rbac/rbac-task-role-02-01-delivery.md | AC-ROLE-02-02、AC-ROLE-02-06、AC-ROLE-02-07、AC-ROLE-02-08、AC-ROLE-02-09、AC-ROLE-02-10、AC-ROLE-02-11、AC-ROLE-02-12、AC-ROLE-02-13、AC-ROLE-02-14、AC-ROLE-02-15、AC-ROLE-02-18、AC-ROLE-02-19、AC-ROLE-02-21 | FR-ROLE-02-01、FR-ROLE-02-02、FR-ROLE-02-03、FR-ROLE-02-04、FR-ROLE-02-06 | FEAT-ROLE-02 | MOD-ROLE | .sdlc/evidence/TASK-ROLE-02-01-junit.xml |
| TASK-ROLE-02-02 | docs/tasks/rbac/rbac-task-role-02-02-delivery.md | AC-ROLE-02-01、AC-ROLE-02-03、AC-ROLE-02-04、AC-ROLE-02-05、AC-ROLE-02-16、AC-ROLE-02-17、AC-ROLE-02-20 | FR-ROLE-02-01、FR-ROLE-02-03、FR-ROLE-02-05 | FEAT-ROLE-02 | MOD-ROLE | .sdlc/evidence/TASK-ROLE-02-02-junit.xml |
| TASK-USER-01-01 | docs/tasks/rbac/rbac-task-user-01-01-delivery.md | AC-USER-01-01、AC-USER-01-02、AC-USER-01-03、AC-USER-01-04、AC-USER-01-05、AC-USER-01-06、AC-USER-01-07、AC-USER-01-08、AC-USER-01-09、AC-USER-01-10、AC-USER-01-11、AC-USER-01-12、AC-USER-01-13、AC-USER-01-14、AC-USER-01-15、AC-USER-01-16、AC-USER-01-17、AC-USER-01-18、AC-USER-01-19、AC-USER-01-20 | FR-USER-01-01、FR-USER-01-02、FR-USER-01-03、FR-USER-01-04、FR-USER-01-05、FR-USER-01-06、FR-USER-01-07、FR-USER-01-08 | FEAT-USER-01 | MOD-USER | .sdlc/evidence/TASK-USER-01-01-junit.xml |

## 6. 遗漏与差异

无遗漏：全部 10 个特性、173 条 AC 已由 22 个 TASK（既有 17 个 + G6 缺陷修复 TASK-DEPT-01-03、TASK-AUDIT-01-03 + CR-20270102-008 遗留修复 TASK-AUDIT-01-04、TASK-CONFIG-01-02、TASK-CONFIG-02-02）完整覆盖且无重复；TC 映射取自既有 TP-RBAC-001 与 10 份 TC 用例集（共 291 条）。G6 测试执行后全部 291 条 TC 结果为「通过」（P0 143/143、P1 148/148，失败 0、阻塞 0、未执行 0），全部 173 条 AC 测试状态为「测试通过」，10 个特性状态为「已完成」；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md`（TR-RBAC-v1.0.0 v1.3），既有缺陷登记见 `docs/testing/rbac/rbac-bugs.md`（BUG-RBAC-001/002/003），本轮遗留缺陷登记见 `docs/testing/rbac/rbac-20270102-bugs.md`（BUG-RBAC-004 至 011，已通过 TDD/补充测试真实回归关闭）。

**G6 真实执行证据：** 本轮 CR-20270102-008 最终复跑后端 `.\backend\mvnw.cmd -q clean verify` 与 `-q test` exit 0，最终 clean 后 Surefire 111 suites/716 testcases、0 failure/error/skipped（含新增 `AuditExportStreamerLoginTest` 5 用例与 `AuditExportLoginFailureIT` 35 用例；历史 G6 为 109 suites/676 testcases；聚合 JUnit `.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`；构建插件输出到历史 `TASK-AUTH-01-01-junit.xml` 后已 `git restore` 恢复基线）；前端 `pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml` exit 0，95 个测试文件/525 个用例、0 failure/error/skipped（三任务独立 JUnit `.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml`、`TASK-CONFIG-01-02-junit.xml`、`TASK-CONFIG-02-02-junit.xml`；历史 G6 为 94/513），`pnpm --dir frontend build` exit 0；Playwright 真实 Chromium 端到端 `.sdlc/evidence/E2E-RBAC-junit.xml` 5/5 通过（TC-ROLE-02-017/018/022 与 menu E2E 补充覆盖 TC-MENU-01-012/013，trace/截图见 `.sdlc/evidence/e2e/artifacts/`，日志 `.sdlc/evidence/e2e/e2e-run.log`）；真实 Chromium + axe-core 4.14.0 可访问性复扫 `.sdlc/evidence/e2e/a11y/a11y-report.json` 30 次扫描 0 total/serious/critical 违规、14 项键盘/焦点检查全部通过（修复前报告 `.sdlc/evidence/e2e/a11y/a11y-report-before-fix.json` 为 7 条 serious 违规）。

**缺陷与回归：** BUG-RBAC-001（严重，根部门并发初始化偶发 MySQL 死锁）由 CR-20270102-006 授权新增 TASK-DEPT-01-03 修复：红阶段 `DeptRootConcurrencyIT` 第 7 轮真实复现 deadlock（`.sdlc/evidence/g6/TASK-DEPT-01-03-red-target.log` exit 1），修复后 `DeptRootConcurrencyIT` 5 个用例（20 轮并发 + 唯一键竞争幂等/两类异常重试耗尽/线程中断 4 个分支单测）与最终 `mvnw clean verify`/`test` exit 0（109 suites/676 testcases），BUG 已关闭；BUG-RBAC-002/003（一般，P11 审计筛选容器 aria-prohibited-attr、详情抽屉/复制提示 label-content-name-mismatch）由 TASK-AUDIT-01-03 修复：红阶段新增 4 个 Vitest 用例全部失败（`.sdlc/evidence/g6/TASK-AUDIT-01-03-red-target.log` exit 1），绿阶段 4/4 通过、全量 513 用例通过、axe 30 次扫描 0 违规且键盘检查通过，BUG 已关闭。修复回归与偏差详见两份 TASK DELIVERY（`docs/tasks/rbac/rbac-task-dept-01-03-delivery.md`、`docs/tasks/rbac/rbac-task-audit-01-03-delivery.md`）。

**CR-20270102-008 遗留 minor 整改回填：** 新增 TASK-AUDIT-01-04、TASK-CONFIG-01-02、TASK-CONFIG-02-02 执行顺序 15/16/17 串行交付，修复 BUG-RBAC-004 至 011 并全部回归关闭：TASK-AUDIT-01-04 红阶段 5 个缺陷断言失败 exit 1、绿阶段目标 12 文件/72 用例通过，后端新增登录日志导出超时/失败测试后全量 `./backend/mvnw -q clean verify`/`test` exit 0（111 suites/716 testcases），前端全量 Vitest exit 0（95 文件/525 用例）且 build exit 0；TASK-CONFIG-01-02 首轮红阶段 5/5 失败、增量红阶段 1/6 失败，绿阶段 6/6 通过，覆盖 100005 刷新/20,000 容量精确 itemValue 定位/未找到明确错误/P09 aria-busy 与全部写按钮「处理中…」；TASK-CONFIG-02-02 红阶段固定文案断言 1/6 失败、绿阶段 6/6 通过（含服务端 100005/160009 错误摘要聚焦）；三任务 DELIVERY、独立 Critic、G4/G5 与 JUnit 证据见各自交付说明及 `.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`、`.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml`、`.sdlc/evidence/TASK-CONFIG-01-02-junit.xml`、`.sdlc/evidence/TASK-CONFIG-02-02-junit.xml`。

**TC 文档回填与自动化标识规范化说明：** 依据《文档与知识管理规范》4.3「G6 测试执行可原地回填 TC 结果/证据与执行统计（测试设计变更仍须 CR）」，10 份 TC 升 v1.1 仅回填结果「通过」、真实证据路径、执行统计与变更记录，未修改用例名称、类型、优先级、关联 AC、前置条件、操作步骤、预期结果或设计方法。TC-ROLE-02-017/018/022 原自动化标识 `e2e/rbac/authorization.spec.ts › 具体测试名` 被 trace 按 `›` 拆分为两个 token 导致 JUnit 匹配失败，本版规范化为真实 Playwright 单 token 测试名 `menuAndButtonVisibilityMatchesPermissions`、`hiddenMenuAndDirectRouteDenied`、`superAdminUiShowsAllEffectiveNodesOnly`（仅证据绑定规范化，不改变测试设计；按 4.3 活文档原地回填并由 CR-20270102-007 记录影响评估）；规范后 291 条 TC 自动化标识在真实 JUnit（后端全量 + E2E）中全部匹配通过。

**未执行项与遗留风险：** 性能压测（1,000 部门/10 万审计日志等 50 并发场景与平均响应/失败率指标）、MySQL `EXPLAIN` 抽样、独立渗透测试、人工读屏软件（NVDA/VoiceOver 等）走查、跨浏览器兼容矩阵未执行；Playwright E2E 与 axe 扫描使用 mock `/v1/**` 响应与构造数据，未对真实后端全链路做浏览器端到端；上述未执行项已在 TR-RBAC-v1.0.0 §6 如实列为未验证与风险并给出处理建议，不写成通过。历史既有 17 个 TASK 中 15 个生成区超 64KB 软告警仍按各自 DELIVERY §3/§7 登记；新增 TASK-DEPT-01-03（24.2KB）、TASK-AUDIT-01-03（59.4KB）、TASK-AUDIT-01-04（63.6KB）、TASK-CONFIG-01-02（49.1KB）与 TASK-CONFIG-02-02（33.5KB）均低于 64KB。既有交付偏差（各 TASK JUnit 聚合、路由/布局共享写域、300 秒超时模拟等）见各自 TASK DELIVERY §3，不在 G6 改写已定稿基线。共享工作区下 `stage-check --phase G5 --task` 的单任务 scope 机器校验会将同分支其他任务改动计入并出现 TASK-SCOPE-DIFF/TASK-PLAN-MISMATCH（与既有 TASK-DEPT-01-03/TASK-AUDIT-01-03 偏差相同；各 TASK 直接改动均在自身写域/计划内），阶段 G5 以全局 `stage-check --phase G5` 与三份 DELIVERY 独立 Critic pass 记录为准。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：拆解 RBAC 13 个 TASK，建立执行顺序与并行调度、173 条 AC 与 TC 映射及任务索引 |
| v1.1 | 2026-12-31 | Agent | 响应独立 Critic 首轮 finding：补充“由 Agent 生成”标注与依据说明，登记差异 DIFF-TASKLIST-001 的影响范围、处理结论与关闭条件 |
| v1.2 | 2026-12-31 | Agent | 响应 ROLE-02-01 Critic 阻断整改：拆分 TASK-ROLE-02-02 承接用户/菜单受保护操作联动与管理端导航按钮显示 AC，更新任务数、执行顺序、清单与索引，并同步 AUTH-01-01 上下文规模记录 |
| v1.3 | 2026-12-31 | Agent | 响应依赖顺序与跨模块边界核对：拆分 TASK-DEPT-01-02（部门删除引用约束 AC-DEPT-01-07）与 TASK-MENU-01-02（菜单删除角色授权清理 AC-MENU-01-10），TASK-ROLE-01-01 增加 IF-USER-10 最小只读实现写域；更新任务数、执行顺序、清单与索引 |
| v1.4 | 2026-12-31 | Agent | 响应第三方 L1 评审 bundle-03/04：新增 TASK-MENU-01-03（AC-MENU-01-07/08 权限生效与导航联动，依赖 TASK-ROLE-02-02）；TASK-AUDIT-01-01 增加 TASK-AUTH-02-02 依赖并调整执行顺序，同步更新清单与索引 |
| v1.5 | 2027-01-01 | Agent | G3 TASK 上下文机器刷新（新投影遵循 §2 需读章节硬上界并支持 §N.M 小数子节）：经 docpack refresh 刷新 17 个 TASK §3 生成区与 §2 校验值，逐任务 docpack verify 全部通过；更新差异 DIFF-TASKLIST-001 的真实生成区体积范围、超 64KB 数量（17 个）与关闭条件 |
| v1.6 | 2027-01-01 | Agent | TASK-AUTH-01-01 交付：13 条 AC 标记开发完成并回填交付说明与 JUnit 证据，更新 FEAT-AUTH-01 进度与任务索引 |
| v1.7 | 2027-01-01 | Agent | TASK-AUTH-01-02 交付：7 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-AUTH-01 进度更新为 20/20 AC 开发完成 |
| v1.8 | 2027-01-01 | Agent | TASK-DEPT-01-01 交付：13 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-DEPT-01 进度更新为 13/14 AC 开发完成（AC-DEPT-01-07 由 TASK-DEPT-01-02 承接） |
| v1.9 | 2027-01-01 | Agent | TASK-MENU-01-01 交付：14 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-MENU-01 进度更新为 14/17 AC 开发完成（AC-MENU-01-07/08 由 TASK-MENU-01-03 承接、AC-MENU-01-10 由 TASK-MENU-01-02 承接） |
| v2.0 | 2027-01-01 | Agent | TASK-AUTH-02-01 交付：AC-AUTH-02-01 至 04、19 共 5 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-AUTH-02 进度更新为 5/19 AC 开发完成（AC-AUTH-02-05 至 18 由 TASK-AUTH-02-02 承接），记录全特性 trace 仍待 TASK-AUTH-02-02 清零 |
| v2.1 | 2027-01-01 | Agent（用户确认） | 响应 CR-20270101-002：TASK-ROLE-01-01 采用 v1.2 替代版本并同步任务包链接为 rbac-task-role-01-01-role-revised.md（write_scope 增补 IF-MENU-06 元数据/类型/生效性公开接口补齐路径与菜单模块测试），原 v1.1 原样归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-01-01-role.md；AC/TC/进度计数不变 |
| v2.2 | 2027-01-01 | Agent | TASK-ROLE-01-01 交付：FEAT-ROLE-01 全部 16 条 AC 标记开发完成并回填交付说明与 JUnit 证据（8 个角色相关测试类 53 用例、前端 10 个 Vitest 文件 53 用例，JUnit 57 suites/329 testcases 全通过），进度更新为 16/16 AC 开发完成（特性仍为开发中，测试待 G6）；独立 Critic findings 已逐项整改并复跑验证 |
| v2.3 | 2027-01-01 | Agent（用户确认） | 响应 CR-20270101-003：TASK-MENU-01-02 采用 v1.3 替代版本并同步任务包链接为 rbac-task-menu-01-02-menu-role-cleanup-revised.md（write_scope 增补 MOD-ROLE IF-ROLE-15 公开接口/应用/仓储实现与测试路径），原 v1.2 原样归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md；因与 TASK-ROLE-02-01 共享 MOD-ROLE 写域，TASK-MENU-01-02 调整至执行顺序 5 与 TASK-USER-01-01 并行，TASK-ROLE-02-01 执行顺序 4 串行；AC/TC/进度计数与 blocked_by 不变 |
| v2.4 | 2027-01-01 | Agent | TASK-MENU-01-02 交付：AC-MENU-01-10 标记开发完成并回填交付说明与 JUnit 证据，FEAT-MENU-01 进度更新为 15/17 AC 开发完成（AC-MENU-01-07/08 待 TASK-MENU-01-03）；IF-ROLE-15 公开应用接口与菜单删除联动测试通过，证据由真实 Surefire 报告聚合（59 suites/339 testcases） |
| v2.5 | 2027-01-01 | Agent（用户确认） | 响应 CR-20270101-004：TASK-ROLE-02-01 采用 v1.2 替代版本并同步任务包链接为 rbac-task-role-02-01-authorization-revised.md（write_scope 增补 MOD-MENU IF-MENU-06 全量节点查询公开接口补齐路径与菜单模块测试），原 v1.1 原样归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-role-02-01-authorization.md；AC/TC/进度计数、blocked_by 与执行顺序不变 |
| v2.6 | 2027-01-02 | Agent | TASK-ROLE-02-01 交付：FEAT-ROLE-02 的 14 条 AC 标记开发完成并回填交付说明与 JUnit 证据，进度更新为 14/21 AC 开发完成（AC-ROLE-02-01、03、04、05、16、17、20 由 TASK-ROLE-02-02 承接）；交付 API-RBAC-003-09 至 13、IF-MENU-06 全量节点查询、权限拒绝指标、P12 页面/路由与接入规范，全特性 trace 仍待 TASK-ROLE-02-02 清零 |
| v2.7 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-001：TASK-USER-01-01 采用 v1.2 替代版本并同步任务包链接为 rbac-task-user-01-01-user-revised.md（write_scope 增补 MOD-ROLE IF-ROLE-10/11/16/17、MOD-AUTH IF-AUTH-11/12/13 与 MOD-DEPT IF-DEPT-05 批量名称查询内部公开应用接口补齐路径），原 v1.1 原样归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-user-01-01-user.md |
| v2.8 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-001 首轮独立 Critic 整改：TASK-USER-01-01 v1.2 增补 role/auth/dept 同包测试写域并同步 TD-RBAC-001 v1.8 引用/固定属性与按需 §2 子节；因与 TASK-MENU-01-02 角色测试写域重叠，调整 TASK-USER-01-01 至执行顺序 6 串行，TASK-MENU-01-02 执行顺序 5 单独执行，后续执行顺序 7–10 顺延；AC/TC/进度计数与 blocked_by 不变 |
| v2.9 | 2027-01-02 | Agent | TASK-USER-01-01 交付：FEAT-USER-01 全部 20 条 AC 标记开发完成并回填交付说明与 JUnit 证据（后端 77 suites/440 tests、前端 52 文件/298 用例全部通过），进度更新为 20/20 AC 开发完成（特性进入开发中，测试待 G6）；补齐跨模块内部公开接口、MOD-USER 8 接口/初始化/审计与 P03 页面，完成首轮 DELIVERY 独立 Critic 整改（审计真实值、>1,000 部门分批、文件拆分、前端焦点/重试/字段错误/放弃确认/作用域样式等），偏差与遗留见 DELIVERY |
| v3.0 | 2027-01-02 | Agent | TASK-AUTH-02-02 交付：FEAT-AUTH-02 剩余 14 条 AC（AC-AUTH-02-05 至 18）标记开发完成并回填交付说明与 JUnit 证据（后端 80 suites/479 tests、前端 61 文件/353 用例全部通过，含首轮独立 Critic 整改复测），进度更新为 19/19 AC 开发完成（特性进入开发中，测试待 G6）；交付密码有效期边界、修改本人密码 API-RBAC-001-08、强制改密闭环、P02 页面与密码策略提示/输入组件，局部错误码/第二安全过滤链、真实 Surefire 聚合 JUnit 与共享路由/P03 接入交接偏差、遗留见 DELIVERY |
| v3.1 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-002：TASK-DEPT-01-02 采用 v1.3 替代版本并同步任务包链接为 rbac-task-dept-01-02-dept-delete-refs-revised.md（write_scope 增补 MOD-USER IF-USER-11 与 MOD-ROLE IF-ROLE-14 最小只读公开应用接口/应用/仓储实现与测试路径），原 v1.2 原样归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md；因与 TASK-ROLE-02-02 共享 MOD-ROLE 写域，TASK-DEPT-01-02 调整至执行顺序 8 串行（同序与 TASK-AUDIT-01-01、TASK-MENU-01-03 写域互不重叠可并行），AC/TC/blocked_by/进度计数不变 |
| v3.2 | 2027-01-02 | Agent | TASK-DEPT-01-02 交付：AC-DEPT-01-07 标记开发完成并回填交付说明与 JUnit 证据，FEAT-DEPT-01 进度更新为 14/14 AC 开发完成（测试待 G6）；实现 MOD-USER IF-USER-11 与 MOD-ROLE IF-ROLE-14 最小只读公开应用接口并接入部门删除引用约束（150007/150008）、失败审计与边界测试，真实 Surefire 聚合 JUnit 83 suites/496 testcases 全通过，前端 61 文件/353 用例通过、构建通过；遗留见 DELIVERY |
| v3.3 | 2027-01-02 | Agent | TASK-ROLE-02-02 交付：AC-ROLE-02-01、03、04、05、16、17、20 共 7 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-ROLE-02 进度更新为 21/21 AC 开发完成（测试待 G6）；实现权限求值异常失败关闭与拒绝指标、受保护用户操作联动集成测试、授权 API/store、v-permission、可见菜单导航布局与路由/P12 守卫、E2E 规格与前端授权单测，真实 Surefire 聚合 JUnit 84 suites/504 testcases 全通过，前端 68 文件/381 用例通过、构建通过；Playwright 未安装导致 E2E 未执行等偏差与遗留见 DELIVERY |
| v3.4 | 2027-01-02 | Agent | TASK-MENU-01-03 交付：AC-MENU-01-07、AC-MENU-01-08 共 2 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-MENU-01 进度更新为 17/17 AC 开发完成（测试待 G6）；核对 IF-MENU-06/IF-ROLE 实时生效计算并新增 TC-MENU-01-012/013 集成测试、layout 菜单写操作成功后的权限/导航刷新订阅与 P05 只读/写权限联动、menu-nav 单测与 E2E 规格，真实 Surefire 聚合 JUnit 84 suites/506 testcases 全通过，前端 70 文件/387 用例通过、构建通过，FEAT-MENU-01 全特性 trace exit 0；Playwright 未安装导致 E2E 未执行等偏差与遗留见 DELIVERY |
| v3.5 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-003：TASK-AUDIT-01-01 采用 v1.2 替代版本并同步任务包链接为 rbac-task-audit-01-01-audit-query-revised.md（write_scope 增补 frontend/src/router/index.ts 与 frontend/src/layout/navigation.ts 用于 P11 路由挂载与 sys:audit:query 导航映射），原 v1.1 原样归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md；因与 TASK-MENU-01-03 的 frontend/src/layout/** 共享布局写域，TASK-AUDIT-01-01 调整至执行顺序 9 串行，TASK-CONFIG-01-01 与 TASK-CONFIG-02-01 顺延至 10、TASK-AUDIT-01-02 顺延至 11；同步 §6 DIFF-TASKLIST-001 生成区合计为 2,016,218 字节（含 TASK-AUDIT-01-01 刷新至 136,199 字节）；AC/TC/blocked_by/进度计数不变 |
| v3.6 | 2027-01-02 | Agent | TASK-AUDIT-01-01 交付：AC-AUDIT-01-01、02、03、04、06、07、09、10、11、15、16、17、18 共 13 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-AUDIT-01 进度更新为 13/18 AC 开发完成（AC-AUDIT-01-05、08、12、13、14 由 TASK-AUDIT-01-02 承接，测试待 G6）；实现 API-RBAC-007-01/02/05 审计查询与完整账号查看/失败关闭审计、IF-AUDIT-06/07 写入脱敏补充与 P11A/P11B 页面/路由/导航，真实 Surefire 聚合 JUnit 94 suites/555 testcases 全通过，前端 76 文件/420 用例通过且构建通过；`trace --path docs/testing/rbac/audit-feat-01-test-cases.md` 仍余 TASK-AUDIT-01-02 承接的 13 条 TC，JUnit 聚合偏差、计划外同写域拆分文件与写入内核说明见 DELIVERY §3 |
| v3.7 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-004：TASK-CONFIG-01-01 采用 v1.1 替代版本并同步任务包链接为 rbac-task-config-01-01-dictionary-revised.md（write_scope 增补 frontend/src/router/index.ts、frontend/src/layout/navigation.ts 与 backend/src/test/java/com/riccon/rbac/config/DictApiIT.java），原 v1.0 原样归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-config-01-01-dictionary.md；docpack refresh 后生成区 113,480 字节（§6 DIFF-TASKLIST-001 合计不变），AC/TC/blocked_by/执行顺序与进度计数不变 |
| v3.8 | 2027-01-02 | Agent | TASK-CONFIG-01-01 交付：AC-CONFIG-01-01 至 AC-CONFIG-01-16 共 16 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-CONFIG-01 进度更新为 16/16 AC 开发完成（测试待 G6）；实现 API-RBAC-006-01 至 10 字典类型/字典项维护与按编码读取启用项、IF-AUDIT-07 成功/失败审计、Idempotency-Key 幂等与 version 乐观锁、itemLabel 应用层键集分批筛选、P09 页面/路由/导航与单测，真实 Surefire 聚合 JUnit 100 suites/602 testcases 全通过，前端 82 文件/450 用例通过且构建通过，FEAT-CONFIG-01 config-feat-01 全部 31 条 TC trace exit 0；JUnit 聚合偏差、计划外同写域拆分/支撑文件、API 版本说明与 Playwright/真实浏览器可访问性未验证见 DELIVERY §3/§4 |
| v3.9 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-005：TASK-CONFIG-02-01 采用 v1.1 替代版本并同步任务包链接为 rbac-task-config-02-01-parameter-revised.md（write_scope 增补 frontend/src/router/index.ts、frontend/src/layout/navigation.ts 与 backend/src/test/java/com/riccon/rbac/config/ParamApiIT.java），原 v1.0 原样归档 docs/.archive/20270101/docs/tasks/rbac/rbac-task-config-02-01-parameter.md；因与 TASK-CONFIG-01-01 共享路由/布局写域，TASK-CONFIG-02-01 调整至执行顺序 11 串行（TASK-CONFIG-01-01 保留执行顺序 10 单独执行），TASK-AUDIT-01-02 顺延至执行顺序 12；docpack refresh 后生成区仍为 95.2KB 超 64KB 软告警（§6 DIFF-TASKLIST-001 合计不变，coverage.complete=true），AC/TC/blocked_by/进度计数不变 |
| v3.10 | 2027-01-02 | Agent | TASK-CONFIG-02-01 交付：AC-CONFIG-02-01 至 AC-CONFIG-02-12 共 12 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-CONFIG-02 进度更新为 12/12 AC 开发完成（测试待 G6）；实现参数管理 API-RBAC-006-11 至 17、按编码读取无缓存/停用 160013 不返回值、Idempotency-Key 幂等与 version 乐观锁、成功/失败操作审计、P10 页面/路由/导航与单测，真实 Surefire 聚合 JUnit 104 suites/642 testcases 全通过，前端 88 文件/479 用例通过且构建通过，FEAT-CONFIG-02 config-feat-02 全部 22 条 TC trace exit 0；JUnit 聚合偏差、API 版本说明、Playwright/真实浏览器可访问性未验证与 MySQL 执行计划/性能未执行见 `docs/tasks/rbac/rbac-task-config-02-01-delivery.md` §3/§4 |
| v3.11 | 2027-01-02 | Agent | TASK-AUDIT-01-02 交付：AC-AUDIT-01-05、AC-AUDIT-01-08、AC-AUDIT-01-12、AC-AUDIT-01-13、AC-AUDIT-01-14 共 5 条 AC 标记开发完成并回填交付说明与 JUnit 证据，FEAT-AUDIT-01 进度更新为 18/18 AC 开发完成（测试待 G6）；实现 API-RBAC-007-03/04 同步流式 CSV 导出（权限/时间范围 170001/并发 429-170004/开始即留痕 170003/300 秒超时与流中断追加失败审计）、保留与不可篡改/跨模块留痕核验、P11A/P11B 导出确认/进度/错误弹窗与下载提示，真实 Surefire 聚合 JUnit 108 suites/671 testcases 全通过，前端 93 文件/509 用例通过且构建通过，FEAT-AUDIT-01 audit-feat-01 全部 37 条 TC trace exit 0；JUnit 聚合偏差、CSV 列顺序按 OpenAPI 契约对齐、300 秒 JDBC 查询超时/全路径 deadline 复核与模拟超时测试口径、Playwright/真实浏览器可访问性未验证与 MySQL 执行计划/性能未执行见 `docs/tasks/rbac/rbac-task-audit-01-02-delivery.md` §3/§4 |
| v3.12 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-006：登记 G6 实际执行发现的 BUG-RBAC-001/002/003，新增 TASK-DEPT-01-03（IF-DEPT-06 并发根部门初始化死锁修复）与 TASK-AUDIT-01-03（P11 审计页面可访问性修复）执行顺序 13 并行（写域不重叠）、任务索引与 AC-DEPT-01-01/AC-AUDIT-01-01/02 开发任务引用；AC/FR/TC/进度计数不变，测试状态待修复回归与 G6 回填 |
| v3.13 | 2027-01-02 | Agent（用户确认） | G6 测试执行与验收回填：新增 TASK-DEPT-01-03 修复 BUG-RBAC-001（死锁重试/20 轮并发回归/全量 verify 676 testcases）、TASK-AUDIT-01-03 修复 BUG-RBAC-002/003（axe 30 次扫描 0 违规、14 项键盘检查、Vitest 513 用例），因两任务共享 `docs/testing/rbac/rbac-bugs.md` doc_scope，TASK-AUDIT-01-03 调整为执行顺序 14 串行；二者独立 Critic/G4/G5 以 `.sdlc/reviews/` 为准；10 份 TC 升 v1.1 回填 291/291 用例通过 + 真实证据/执行统计（TC-ROLE-02-017/018/022 自动化标识按证据绑定规范化为 Playwright 单 token 测试名），173/173 AC 标记测试通过、10 个特性状态已完成、任务清单升 19 个 TASK；出具 TR-RBAC-v1.0.0 与 BUG 登记并如实披露性能/EXPLAIN/渗透/人工读屏未执行及工具离线安装/JUnit 聚合等偏差 |
| v3.14 | 2027-01-02 | Agent（用户确认） | 响应 TR/BUG/DELIVERY 首轮独立 Critic 整改：后端执行 `mvnw clean verify`/`test` 剔除已删除探针 `DeptRootProbeIT` 旧 Surefire 报告并补充 4 个重试/中断分支单测，`DeptRootConcurrencyIT` 共 5 用例，真实 JUnit 更正为 109 suites/676 testcases 并同步 TR v1.1、BUG v1.2、两份修复 DELIVERY v1.1、CR-20270102-006 v1.3、CR-20270102-007 v1.1；TC 证据绑定规范化按 CR-20270102-007 记录活文档回填；工具/链接/Vite 清理完成；记录共享工作区 G5 --task scope 偏差；291/291 TC 与 173/173 AC 测试通过状态不变 |
| v3.15 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-008 遗留 minor 整改：登记新增 TASK-AUDIT-01-04、TASK-CONFIG-01-02、TASK-CONFIG-02-02 执行顺序 15/16/17 串行、任务索引、受影响 AC 开发任务与证据路径；登记 2027-01-02 周期缺陷 BUG-RBAC-004 至 011；TR 以替代版本 `rbac-tr-v1.0.0-revised.md`（v1.3）承接后续统计刷新，原 TR v1.2 与 BUG v1.3 原样归档；待各任务实现、真实回归与独立 Critic 后回填最终状态与计数 |
| v3.16 | 2027-01-02 | Agent（用户确认） | CR-20270102-008 三个 remediation TASK 交付与 G6 回填：受影响 8 条 AC 恢复开发完成/测试通过并附新 JUnit 证据，FEAT-CONFIG-01/02 与 FEAT-AUDIT-01 进度恢复 16/16、12/12、18/18 已完成；BUG-RBAC-004 至 011 全部修复关闭；真实全量前端 Vitest 95 文件/525 用例、后端 `mvnw clean verify`/`test` 111 suites/716 testcases、build exit 0；TR v1.3 按真实结果刷新统计与缺陷记录 |
| v3.17 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-008 复检 minor：更正 v3.15 关于 BUG 归档口径——仅原 TR v1.2 原样归档至 `docs/.archive/20270101/docs/testing/rbac/rbac-tr-v1.0.0.md`，旧 `docs/testing/rbac/rbac-bugs.md` v1.3 保持原路径未归档、未修改，新增周期缺陷登记 `docs/testing/rbac/rbac-20270102-bugs.md` v1.1；移除 TASK-AUDIT-01-02/TASK-CONFIG-01-01/TASK-CONFIG-02-01 过时“测试待 G6”括注；依据更新为 22 个 TASK 任务包；同步 TASK-CONFIG-01-02 v1.2 与 DELIVERY v1.1 版本引用，审查结论以 `.sdlc/reviews/` 与门禁实测为准 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
