---
code: CR-20270102-006
template_version: v4.0
version: v1.3
title: G6 真实执行发现的根部门并发死锁与审计页面可访问性缺陷修复申请
目标文档: TASK-DEPT-01-01、TASK-AUDIT-01-01
目标章节: TASK-DEPT-01-01 §4 开发任务清单/§6 自测要求（IF-DEPT-06 并发初始化）；TASK-AUDIT-01-01 §4 开发任务清单/§6 自测要求（P11A/P11B 可访问性）
提出时间: 2027-01-02
优先级: P1
---

# G6 真实执行发现的根部门并发死锁与审计页面可访问性缺陷修复申请

> 本文档由 Agent 生成，依据：G6 测试执行真实输出（`.sdlc/evidence/g6/backend-verify-failure.log`、`.sdlc/evidence/e2e/a11y/a11y-report.json`）、docs/testing/rbac/rbac-bugs.md（BUG-RBAC-001 至 003）、TASK-DEPT-01-01 v1.1、TASK-AUDIT-01-01 v1.2、UIUX-RBAC-001 v1.4 §5.4 C-A-07、前端编码规范 11.1/11.3/11.6、Java 后端编码规范 11.4、测试规范第 8.4/10 章与《文档与知识管理规范》4.3（变更流自上而下、活文档与已定稿基线保护；本 CR 无规格/接口/表结构变化）。

## 1. 问题

1. **根部门并发初始化死锁（BUG-RBAC-001）**：G6 真实执行 `.\backend\mvnw.cmd -q verify`（commit `a94c6f7`）退出码 1，`671` 个测试中 1 个失败：`DeptConcurrencyIT#concurrentEnsureRootDepartmentCreatesSingleRootAndBothCallsSucceed:101` 断言第二个并发调用成功失败。定向重复 `DeptConcurrencyIT` 5 次第 5 次复现；20 轮探针复现 6 轮失败为 `DeadlockLoserDataAccessException: Deadlock found when trying to get lock; try restarting transaction`（`DeptNodeMapper.insert`）。根因：`DeptRootService.ensureRootDepartment` 仅捕获 `DuplicateKeyException` 并在同一事务内重查根部门，未处理 MySQL 并发唯一键插入可返回的 `PessimisticLockingFailureException`（死锁），也未在独立事务中重试，导致 IF-DEPT-06「并发确保根部门均成功且仅创建一条根部门记录」不成立。`DeptRootService.java` 已在 TASK-DEPT-01-01 `write_scope` 内，不需要修改 TASK 基线或上游规格。
2. **审计筛选已选条件容器 ARIA 属性非法（BUG-RBAC-002）**：G6 使用真实 Chromium + axe-core 4.14.0 对 P11A/P11B 扫描，`OperationAuditFilter.vue` 与 `LoginAuditFilter.vue` 的 .audit-filter__chips 容器（div 元素，aria-label=已选条件，无合法 role）使用 `aria-label`，触发 axe `aria-prohibited-attr`（serious）共 5 条违规实例；`frontend/src/views/audit/**` 已在 TASK-AUDIT-01-01 `write_scope` 内。
3. **审计详情抽屉/复制提示可访问名称不包含可见文本（BUG-RBAC-003）**：`OperationAuditDetailDrawer.vue` 头部/底部关闭按钮 `aria-label="关闭操作审计详情"` 与可见文本「关闭抽屉」不一致，3 个复制按钮 `aria-label="复制变更前值/后值/扩展信息 JSON"` 与可见文本「复制 JSON」不一致；`LoginAuditDetailDrawer.vue` 关闭按钮存在同模式问题，复制提示关闭按钮 `aria-label="关闭复制提示"` 与可见文本「×」存在同模式风险；axe 报 `label-content-name-mismatch`（serious），与 UIUX-RBAC-001 §5.4 C-A-07「关闭按钮可访问名称『关闭详情抽屉』」不一致。相关视图均在 TASK-AUDIT-01-01 `write_scope` 内。
4. **无规格/接口/表结构变化与基线保护**：两项缺陷均属无规格变化的实现缺陷，按《测试规范》8.4 回归范围与第 10 章缺陷管理（TDD 红→绿、回归与关闭证据）及《文档与知识管理规范》4.3（活文档更新与已定稿基线保护）处理：登记 BUG/CR、失败复现测试、TDD 修复、独立 Critic、门禁与 BASELINE-IMMUTABLE；不改 PRD/MOD/FEAT/TD/API/DB/UIUX 上游文档，不原地改写已定稿 TASK/DELIVERY/历史 JUnit 基线，由新增 bugfix TASK 承接修复与证据；原 TASK-DEPT-01-01 与 TASK-AUDIT-01-01 的 G5 证据由后续新审查记录按跨任务继承规则校验。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270102-006-g6-defect-remediation.md --json` 自动计算目标文档、实际变更文档与关联文档（最终结果以门禁实际输出为准）；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 校验：本 CR 新增 `TASK-DEPT-01-03`、`TASK-AUDIT-01-03`（frontmatter 变更来源 CR-20270102-006）及对应新 DELIVERY，登记 `docs/testing/rbac/rbac-bugs.md`，同步活文档 `docs/tasks/rbac/task-list.md`；既有 TASK-DEPT-01-01/TASK-AUDIT-01-01 基线文档不修改。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TASK-DEPT-01-01 | 本CR修订 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-dept-01-01-department.md`（v1.1）：`write_scope` 已含 `backend/src/main/java/com/riccon/rbac/dept/application/DeptRootService.java` 与 `backend/src/test/java/com/riccon/rbac/dept/**`，IF-DEPT-06 幂等语义已由任务/上游定义；不原地改写 TASK 基线，修复由新增 `TASK-DEPT-01-03` 承接，BUG-RBAC-001 与验证证据见 `docs/testing/rbac/rbac-bugs.md` 与 `.sdlc/evidence/g6/` |
| TASK-AUDIT-01-01 | 本CR修订 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-audit-01-01-audit-query-revised.md`（v1.2）：`write_scope` 已含 `frontend/src/views/audit/**` 与 `frontend/tests/unit/audit/**`；可访问性要求来自前端编码规范 11.1/11.3/11.6 与 UIUX-RBAC-001 §5.4 C-A-07，不原地改写 TASK 基线，修复由新增 `TASK-AUDIT-01-03` 承接，BUG-RBAC-002/003 见 `docs/testing/rbac/rbac-bugs.md` 与 `.sdlc/evidence/e2e/a11y/a11y-report.json` |
| TASK-DEPT-01-03 | 新增 | 新增 | 新增 `docs/tasks/rbac/rbac-task-dept-01-03-root-concurrency-fix.md`（v1.1，frontmatter 变更来源 CR-20270102-006）：窄写域仅含 `DeptRootService.java` 与新增 `DeptRootConcurrencyIT.java`，covers_ac AC-DEPT-01-01，blocked_by TASK-DEPT-01-01；docpack build/verify 生成区 24.2KB，独立 Critic 审查与 G4/G5 门禁结果以 `.sdlc/reviews/` 与实际门禁输出为准，不预填通过结论 |
| TASK-AUDIT-01-03 | 新增 | 新增 | 新增 `docs/tasks/rbac/rbac-task-audit-01-03-a11y-fix.md`（v1.1，frontmatter 变更来源 CR-20270102-006）：窄写域仅含 4 个审计前端组件与新增 `AuditAccessibilityFix.spec.ts`，covers_ac AC-AUDIT-01-01/02，blocked_by TASK-AUDIT-01-01；docpack build/verify 生成区 59.4KB，独立 Critic 审查与 G4/G5 门禁结果以 `.sdlc/reviews/` 与实际门禁输出为准，不预填通过结论 |
| docs/testing/rbac/rbac-bugs.md | 新增 | 新增 | 新增缺陷登记文档（frontmatter 适用域 + 变更来源 CR-20270102-006），登记 BUG-RBAC-001/002/003 的复现步骤、环境、预期/实际、附件、关联需求、发现人与修复任务；修复回归后状态更新为已关闭并回填真实回归证据；lint/独立 Critic 以实际记录为准 |
| docs/tasks/rbac/rbac-task-dept-01-03-delivery.md | 新增 | 新增 | 新增 TASK-DEPT-01-03 DELIVERY（frontmatter 变更来源 CR-20270102-006），记录 TDD 红/绿、REQUIRES_NEW 死锁重试实现、20 轮并发回归、真实 Surefire 聚合 JUnit（109 suites/676 testcases）、偏差与遗留；独立 Critic 审查与 G5 门禁结果以 `.sdlc/reviews/` 与实际门禁输出为准，不预填通过结论 |
| docs/tasks/rbac/rbac-task-audit-01-03-delivery.md | 新增 | 新增 | 新增 TASK-AUDIT-01-03 DELIVERY（frontmatter 变更来源 CR-20270102-006），记录 TDD 红/绿、4 组件可访问语义/文案修复、Vitest 94 文件/513 用例 JUnit、真实 Chromium axe 30 次扫描 0 违规与 14 项键盘/焦点检查通过、偏差与遗留；独立 Critic 审查与 G5 门禁结果以 `.sdlc/reviews/` 与实际门禁输出为准，不预填通过结论 |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 活文档登记 TASK-DEPT-01-03、TASK-AUDIT-01-03 任务执行顺序/任务索引/清单开发任务引用与交付证据，并在 G6 回填测试状态、测试报告与版本变更记录；TASKLIST-CONSISTENCY 以实际 lint 输出为准 |

## 3. 建议

- **方案 A（采用，用户已确认 G6 缺陷按 BUG + CR/TDD 合规修复）**：
  - **BUG-RBAC-001**：新增 `TASK-DEPT-01-03`（v1.0，mode=bugfix 计划 `.sdlc/plans/TASK-DEPT-01-03.json`）仅修改 `DeptRootService.java` 与新增 `DeptRootConcurrencyIT.java`；先以 20 轮并发测试真实红灯复现死锁，再以 `TransactionTemplate(PROPAGATION_REQUIRES_NEW)` 每次尝试独立事务、捕获 `DuplicateKeyException` 当前读幂等返回及 `PessimisticLockingFailureException` 有限退避重试最多 5 次，最后运行目标测试、全量 `./backend/mvnw -q test`/`verify` 与前端回归并归档真实 JUnit。
  - **BUG-RBAC-002/003**：新增 `TASK-AUDIT-01-03`（v1.0，mode=bugfix 计划 `.sdlc/plans/TASK-AUDIT-01-03.json`）仅修改 4 个审计前端组件并新增 `AuditAccessibilityFix.spec.ts`；先写失败 Vitest 复现两个 axe 严重违规对应的 DOM/可访问名称缺陷，再最小修改：筛选 `.audit-filter__chips` 增加 `role="group"`；详情抽屉关闭按钮统一可访问名称和可见文本为「关闭详情抽屉」（UIUX C-A-07），操作审计复制按钮保留既有 `aria-label` 并使可见文本一致，复制提示关闭按钮使可见文本包含于名称；再运行 Vitest、build、后端回归与真实 Chromium axe 复扫，保存报告与截图。
  - 两个新 TASK 均在现 TASK write_scope 覆盖范围内执行，不修改上游文档/旧 TASK/旧 DELIVERY/旧 JUnit 基线；通过独立 Critic 与 G4/G5/G6 门禁，原 TASK 证据按跨任务继承规则复核（`stage-check --phase G5` 实测退出码为准）。
  - BUG 登记 `docs/testing/rbac/rbac-bugs.md`，关闭前必须有真实回归验证记录；TASK 完成后更新 task-list 与 TR，`TR` 如实披露仍未执行的性能压测/EXPLAIN/渗透测试/读屏人工验证与风险。
- **不采用方案 B（仅登记 BUG 不修复）**：BUG-RBAC-001 会导致全量后端 verify 失败并违反 IF-DEPT-06 并发幂等；BUG-RBAC-002/003 违反前端编码规范 11.6 与 UIUX C-A-07，均可在现有 write_scope 内合规修复，不满足「有缺陷即修复回归」的测试执行要求。
- **不采用方案 C（原地改写 TASK/DELIVERY/旧 JUnit）**：违反 BASELINE-IMMUTABLE 与已定稿基线保护；采用新增 bugfix TASK + 独立审查记录的方式保持历史基线可追溯。
- 不修改 PRD/MOD/FEAT/TD/API/DB/UIUX/ADR 上游基线：两项缺陷均不改变接口、表结构、权限或业务口径。

## 4. 处置

处置结论：已创建本 CR、BUG 登记（BUG-RBAC-001/002/003 已修复并回归关闭）、TASK-DEPT-01-03、TASK-AUDIT-01-03 及对应计划、实现、真实测试证据与最终交付说明（TASK-DEPT-01-03：最终 clean verify/test 后 109 suites/676 testcases 全部通过，含 `DeptRootConcurrencyIT` 5 个用例；TASK-AUDIT-01-03：前端 94 文件/513 用例通过、真实 Chromium axe 30 次扫描 0 违规与 14 项键盘/焦点检查通过；详见两份 DELIVERY 与 `.sdlc/evidence/`）。独立 Critic 复检与 G4/G5 门禁通过记录以 `.sdlc/reviews/` 与实际门禁输出为准，不预填通过结论。遗留项：性能压测/EXPLAIN/渗透测试/读屏软件人工验证仍未执行，将在 G6 TR 中如实列为未验证与风险，不阻断本次缺陷修复按测试规范审慎给出准出建议；TASK-DEPT-01-01/TASK-AUDIT-01-01 旧证据以跨任务继承复核实际输出为准。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：记录 G6 真实执行发现 BUG-RBAC-001/002/003，按缺陷修复与文档基线保护要求新增 TASK-DEPT-01-03、TASK-AUDIT-01-03 承接 TDD 修复，登记缺陷与关联活文档影响评估 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应首轮独立 Critic：更正规范依据为《测试规范》8.4/第 10 章与《文档与知识管理规范》4.3（移除未定义的“小修复快车道”引用）；处置结论更新为实际落盘实现/证据/最终交付说明并如实说明未执行项与独立 Critic 记录以 `.sdlc/reviews/` 为准；同步 TASK-DEPT-01-03/TASK-AUDIT-01-03 v1.1 与 BUG 关闭状态 |
| v1.2 | 2027-01-02 | Agent（用户确认） | 响应复检 Critic：移除 §2 中对独立 Critic/TASK 复检与 G5 门禁“已通过”的预填表述，改为以 `.sdlc/reviews/` 与实际门禁输出为准；与已落盘的 TR-RBAC-v1.0.0、task-list v3.13 及计划整改保持一致 |
| v1.3 | 2027-01-02 | Agent（用户确认） | 响应 TR/BUG/DELIVERY 首轮 Critic：更正 BACKEND JUnit 统计为最终 `mvnw clean verify` 后 109 suites/676 testcases（剔除已删除探针旧报告、补充 4 个重试/中断分支单测后 `DeptRootConcurrencyIT` 共 5 用例）；同步 TASK-DEPT-01-03/TASK-AUDIT-01-03 DELIVERY v1.1、BUG v1.2、TR v1.1、task-list v3.14 与 CR-20270102-007 v1.1 |
