---
template_version: v4.0
version: v1.3
title: RBAC 权限底座缺陷登记（G6 执行）
适用域: RBAC 权限底座（MOD-DEPT 部门管理、MOD-AUDIT 审计日志）
变更来源: CR-20270102-006
---

# RBAC 权限底座缺陷登记（G6 执行）

> 本文档由 Agent 在 G6 测试执行阶段按真实执行结果登记，依据《测试规范》第 10 章、CR-20270102-006 与 TP-RBAC-001；缺陷详情、验证证据与修复回归记录均来自仓库内真实命令输出与证据文件。

## 1. 缺陷索引

<!-- table:bug-list -->

| 缺陷编号 | 标题 | 严重级别 | 优先级 | 关联需求或用例 | 当前状态 |
| --- | --- | --- | --- | --- | --- |
| BUG-RBAC-001 | 根部门并发初始化偶发 MySQL 死锁导致第二个调用失败（IF-DEPT-06 并发幂等失效） | 严重 | P1 | FEAT-DEPT-01、AC-DEPT-01-01、IF-DEPT-06、DeptConcurrencyIT#concurrentEnsureRootDepartmentCreatesSingleRootAndBothCallsSucceed | 已关闭 |
| BUG-RBAC-002 | 审计日志筛选“已选条件”容器在无 role 的 div 上使用 aria-label，axe 报 serious aria-prohibited-attr | 一般 | P2 | FEAT-AUDIT-01、AC-AUDIT-01-01/02、TASK-AUDIT-01-01、UIUX-RBAC-001 §5.4、前端编码规范 11.1/11.6 | 已关闭 |
| BUG-RBAC-003 | 审计详情抽屉关闭/复制按钮与复制提示关闭按钮可访问名称未包含可见文本，axe 报 serious label-content-name-mismatch | 一般 | P2 | FEAT-AUDIT-01、AC-AUDIT-01-01/02、TASK-AUDIT-01-01、UIUX-RBAC-001 §5.4 C-A-07、前端编码规范 11.3/11.6 | 已关闭 |

## 2. 缺陷详情

### BUG-RBAC-001 根部门并发初始化偶发 MySQL 死锁导致第二个调用失败

| 项目 | 内容 |
| --- | --- |
| 唯一编号 | BUG-RBAC-001 |
| 标题 | 根部门并发初始化偶发 MySQL 死锁导致第二个调用失败（IF-DEPT-06 并发幂等失效） |
| 严重级别 | 严重（判定依据：《测试规范》10.2 核心流程结果错误——系统初始化/根部门确保在并发调用下失败，非界面提示问题） |
| 优先级 | P1 |
| 发现环境 | 仓库基线 commit `a94c6f7`，Windows 11，Java 21.0.13（Temurin），Maven Wrapper，Testcontainers MySQL 8.4 + Redis 7.4-alpine，Docker Desktop 29.10.2；证据等级：实测 |
| 复现步骤 | 1) 在仓库根执行 `.\backend\mvnw.cmd -q verify`（G6 全量后端回归，2027-01-02 15:39 执行）；2) 或在 DinD/Testcontainers 环境重复执行 `.\backend\mvnw.cmd -q -Dtest=DeptConcurrencyIT test` 5 次（2027-01-02 15:46 实测第 5 次失败）；3) 观察 `DeptConcurrencyIT#concurrentEnsureRootDepartmentCreatesSingleRootAndBothCallsSucceed` 第 101 行断言 `outcomes[1].success()` 为 false；4) 临时探针（已清理）20 轮并发确保根部门复现 6 轮 `DeadlockLoserDataAccessException: Deadlock found when trying to get lock; try restarting transaction`（`DeptNodeMapper.insert`） |
| 预期结果 | 并发两次调用 `DeptRootApi.ensureRootDepartment("根部门")` 均成功返回；返回相同 `deptId`；`created()` 恰有一次为 true；`dept_node` 中未删除 `is_root=1` 行数为 1、总行数为 1（IF-DEPT-06 幂等确保根部门） |
| 实际结果 | `mvnw -q verify` exit 1：`Tests run: 671, Failures: 1, Errors: 0, Skipped: 0`，失败为 `DeptConcurrencyIT.concurrentEnsureRootDepartmentCreatesSingleRootAndBothCallsSucceed:101 Expecting value to be true but was false`；探针中失败调用抛出 `DeadlockLoserDataAccessException`（`PessimisticLockingFailureException` 子类），未被 `DeptRootService` 的 `catch (DuplicateKeyException)` 捕获，也未重试 |
| 附件 | 失败日志 `.sdlc/evidence/g6/backend-verify-failure.log`；失败 Surefire 报告 `.sdlc/evidence/g6/TEST-com.riccon.rbac.dept.DeptConcurrencyIT-failure.xml`；定向复跑失败日志 `.sdlc/evidence/g6/dept-concurrency-run5-failure.log`；复现探针日志 `.sdlc/evidence/g6/dept-root-probe.log` |
| 关联需求或用例 | FEAT-DEPT-01；AC-DEPT-01-01；IF-DEPT-06；TASK-DEPT-01-01；`DeptConcurrencyIT#concurrentEnsureRootDepartmentCreatesSingleRootAndBothCallsSucceed`（TASK-DEPT-01-01 交付的并发回归测试，未单独登记 TC 编号，AC-DEPT-01-01 的 TC 为 TC-DEPT-01-001/TC-DEPT-01-020） |
| 发现人 | Agent（G6 测试执行，sdlc-test-execution） |
| 当前状态 | 已关闭（修复任务：TASK-DEPT-01-03；CR：CR-20270102-006；2027-01-02 回归验证：红阶段 `DeptRootConcurrencyIT` 第 7 轮复现同一 `DeadlockLoserDataAccessException`（`.sdlc/evidence/g6/TASK-DEPT-01-03-red-target.log`，exit 1）；修复后 `DeptRootConcurrencyIT` 5 个用例（20 轮双线程并发 + 唯一键竞争幂等/两类异常重试耗尽/线程中断 4 个分支单测）与 `DeptConcurrencyIT`/`DeptInternalApiIT` 通过（`.sdlc/evidence/g6/TASK-DEPT-01-03-green-target.log`，exit 0）；最终 `./backend/mvnw -q clean verify`/`-q test` exit 0，Surefire 109 suites/676 testcases、0 failure/error/skipped（已剔除已删除探针 `DeptRootProbeIT` 的旧报告并执行 clean 重建），真实聚合 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`，日志 `.sdlc/evidence/g6/backend-verify-final.log`、`backend-test-after-fix.log`；修复后重跑 Playwright E2E 5/5 通过（`.sdlc/evidence/E2E-RBAC-junit.xml` timestamp 2027-01-02T09:36:29Z、`.sdlc/evidence/e2e/e2e-run.log`，晚于本次修复完成）作为核心流程回归冒烟证据；交付说明 `docs/tasks/rbac/rbac-task-dept-01-03-delivery.md` v1.2；独立 Critic 与 G5 阶段总体以 `.sdlc/reviews/` 记录为准） |

### BUG-RBAC-002 审计日志筛选“已选条件”容器使用 aria-prohibited-attr

| 项目 | 内容 |
| --- | --- |
| 唯一编号 | BUG-RBAC-002 |
| 标题 | 审计日志筛选“已选条件”容器在无 role 的 div 上使用 aria-label，axe 报 serious aria-prohibited-attr |
| 严重级别 | 一般（判定依据：《测试规范》10.2 非核心功能错误/界面语义问题，有可见替代信息；axe impact=serious 按 WCAG 规则记录） |
| 优先级 | P2 |
| 发现环境 | 仓库基线 commit `a94c6f7`，Windows 11，Vite dev server `http://127.0.0.1:5173`，Playwright 1.65.1 Chromium headless，`@axe-core/playwright`/`axe-core` 4.14.0，页面登录账号 superadmin 全权限；证据等级：实测 |
| 复现步骤 | 1) 受控启动前端 Vite dev server；2) 使用受控 `E2E_PASSWORD` 环境变量运行 `.sdlc/evidence/e2e/a11y/a11y-check.cjs`（Playwright 真实 Chromium，page.route 构造确定性 API 响应）；3) 登录后进入 `/audit`（操作审计标签）与切换到「登录日志」标签；4) axe 扫描页面、详情抽屉与导出弹窗；5) 观察 `.audit-filter__chips` 容器（div 元素，aria-label=已选条件，无合法 role）触发 `aria-prohibited-attr` serious 违规 |
| 预期结果 | 具有可访问名称的容器具有合法 role（如 `role="group"`），axe 扫描无 serious/critical 违规（前端编码规范 11.1、11.6） |
| 实际结果 | axe-core 4.14 报 `aria-prohibited-attr`（impact=serious）：`aria-label attribute cannot be used on "div" elements with no valid role attribute`；具体为 OperationAuditFilter/LoginAuditFilter 的 .audit-filter__chips 容器（div 元素，aria-label=已选条件，无合法 role）；P11A 操作审计、P11B 登录日志、详情抽屉打开与导出弹窗打开扫描均命中，共 7 条 serious 违规中的 5 条来自该缺陷（两筛选组件同一模式） |
| 附件 | 修复前 axe/键盘检查报告 `.sdlc/evidence/e2e/a11y/a11y-report-before-fix.json` 与修复前截图目录 `.sdlc/evidence/e2e/a11y/before-fix/`；修复后报告 `.sdlc/evidence/e2e/a11y/a11y-report.json`（30 次扫描 0 违规）与日志 `.sdlc/evidence/e2e/a11y/a11y-run-after-fix.log`；页面截图 `.sdlc/evidence/e2e/a11y/P11-audit.png`、`P11-audit-login-tab.png`、`P11-audit-detail-drawer-open.png`、`P11-audit-export-dialog-open.png`、`P11-audit-filter-chips-active.png`、`P11-audit-login-filter-chips-active.png` |
| 关联需求或用例 | FEAT-AUDIT-01；AC-AUDIT-01-01、AC-AUDIT-01-02；TASK-AUDIT-01-01；UIUX-RBAC-001 §5.4 C-A-07；前端编码规范 11.1/11.6 |
| 发现人 | Agent（G6 测试执行，真实浏览器 axe-core） |
| 当前状态 | 已关闭（修复任务：TASK-AUDIT-01-03；CR：CR-20270102-006；2027-01-02 回归验证：红阶段 `AuditAccessibilityFix.spec.ts` 断言 `.audit-filter__chips` 需 `role="group"` 失败（`.sdlc/evidence/g6/TASK-AUDIT-01-03-red-target.log`，exit 1）；修复后目标 4 用例通过（`.sdlc/evidence/g6/TASK-AUDIT-01-03-green-target.log`，exit 0），全量 Vitest 94 文件/513 用例通过并产出 `.sdlc/evidence/TASK-AUDIT-01-03-junit.xml`（0 failure/error/skipped），真实 Chromium axe 复扫 30 次 0 违规且 14 项键盘/焦点检查通过（`.sdlc/evidence/e2e/a11y/a11y-report.json`、`.sdlc/evidence/e2e/a11y/a11y-run-after-fix.log`，exit 0）；修复后重跑 Playwright E2E 5/5 通过（`.sdlc/evidence/E2E-RBAC-junit.xml` timestamp 2027-01-02T09:36:29Z、`.sdlc/evidence/e2e/e2e-run.log`）作为核心流程回归冒烟证据；交付说明 `docs/tasks/rbac/rbac-task-audit-01-03-delivery.md` v1.1；独立 Critic 与 G5 以 `.sdlc/reviews/` 记录为准） |

### BUG-RBAC-003 审计详情抽屉与复制提示按钮可访问名称不包含可见文本

| 项目 | 内容 |
| --- | --- |
| 唯一编号 | BUG-RBAC-003 |
| 标题 | 审计详情抽屉关闭/复制按钮与复制提示关闭按钮可访问名称未包含可见文本，axe 报 serious label-content-name-mismatch |
| 严重级别 | 一般（判定依据：《测试规范》10.2 非核心功能错误/无障碍界面文案语义问题，有可见文本与可操作按钮；axe impact=serious 按 WCAG 2.5.3 规则记录） |
| 优先级 | P2 |
| 发现环境 | 仓库基线 commit `a94c6f7`，Windows 11，Vite dev server `http://127.0.0.1:5173`，Playwright 1.65.1 Chromium headless，`@axe-core/playwright`/`axe-core` 4.14.0；证据等级：实测 |
| 复现步骤 | 1) 受控启动前端并运行 `.sdlc/evidence/e2e/a11y/a11y-check.cjs`；2) 进入 `/audit` 操作审计标签，点击列表「详情」打开操作审计详情抽屉；3) 运行 axe 扫描；4) 切换「登录日志」打开登录日志详情抽屉并运行 axe；5) 观察关闭按钮 `aria-label="关闭操作审计详情"`/`"关闭登录日志详情"` 与可见文本「关闭抽屉」不一致；操作审计详情复制按钮 `aria-label="复制变更前值 JSON"` 等与可见文本「复制 JSON」不一致；复制提示关闭按钮 `aria-label="关闭复制提示"` 与可见文本「×」不一致 |
| 预期结果 | 可见文本包含在可访问名称中；关闭按钮可访问名称按 UIUX-RBAC-001 §5.4 C-A-07 为「关闭详情抽屉」（前端编码规范 11.3、11.6） |
| 实际结果 | axe-core 4.14 报 `label-content-name-mismatch`（impact=serious）：操作审计详情抽屉命中 5 个节点（头部/底部关闭按钮「关闭操作审计详情」与可见「关闭抽屉」、3 个复制按钮「复制变更前值/后值/扩展信息 JSON」与可见「复制 JSON」）；登录日志详情抽屉存在同模式关闭按钮，复制提示关闭按钮存在同模式风险 |
| 附件 | 修复前报告 `.sdlc/evidence/e2e/a11y/a11y-report-before-fix.json` 与修复前截图 `.sdlc/evidence/e2e/a11y/before-fix/`；修复后报告 `.sdlc/evidence/e2e/a11y/a11y-report.json`（操作审计/登录日志详情抽屉、复制提示、完整账号弹窗均 0 违规）与日志 `.sdlc/evidence/e2e/a11y/a11y-run-after-fix.log`；截图 `.sdlc/evidence/e2e/a11y/P11-audit-detail-drawer-open.png`、`P11-audit-login-detail-drawer-open.png`、`P11-audit-copy-toast.png`、`P11-audit-login-copy-toast.png`、`P11-full-account-dialog.png`、`P11-audit-login-full-account-dialog.png` |
| 关联需求或用例 | FEAT-AUDIT-01；AC-AUDIT-01-01、AC-AUDIT-01-02；TASK-AUDIT-01-01；UIUX-RBAC-001 §5.4 C-A-07；前端编码规范 11.3/11.6 |
| 发现人 | Agent（G6 测试执行，真实浏览器 axe-core） |
| 当前状态 | 已关闭（修复任务：TASK-AUDIT-01-03；CR：CR-20270102-006；2027-01-02 回归验证：红阶段 `AuditAccessibilityFix.spec.ts` 断言关闭按钮名称与可见文本「关闭详情抽屉」及复制按钮可见文本包含于可访问名称失败（`.sdlc/evidence/g6/TASK-AUDIT-01-03-red-target.log`，exit 1）；修复后目标 4 用例通过（`.sdlc/evidence/g6/TASK-AUDIT-01-03-green-target.log`，exit 0），全量 Vitest 94 文件/513 用例通过并产出 `.sdlc/evidence/TASK-AUDIT-01-03-junit.xml`（0 failure/error/skipped），真实 Chromium axe 复扫 30 次 0 违规且 14 项键盘/焦点检查通过（`.sdlc/evidence/e2e/a11y/a11y-report.json`、`.sdlc/evidence/e2e/a11y/a11y-run-after-fix.log`，exit 0）；修复后重跑 Playwright E2E 5/5 通过（`.sdlc/evidence/E2E-RBAC-junit.xml` timestamp 2027-01-02T09:36:29Z、`.sdlc/evidence/e2e/e2e-run.log`）作为核心流程回归冒烟证据；交付说明 `docs/tasks/rbac/rbac-task-audit-01-03-delivery.md` v1.1；独立 Critic 与 G5 以 `.sdlc/reviews/` 记录为准） |

## 3. 缺陷分析

- **BUG-RBAC-001**：根因阶段为「实现（兼测试覆盖不足）」；逃逸的上游文档或任务为 TASK-DEPT-01-01 实现与并发测试；本应拦截的检查项为 Java 后端编码规范 9.9（重试次数/间隔与总耗时上限）、10.2（并发验证）、11.1（缺陷复现测试）、11.4（方法/分支/异常/边界覆盖目标）与《测试规范》第 10 章（缺陷管理与回归验证）；改进动作为 TASK-DEPT-01-03 以独立 `REQUIRES_NEW` 事务重试 `DuplicateKeyException`/`PessimisticLockingFailureException`（最多 5 次尝试、20/40/80/160ms 递增退避共 300ms），新增 20 轮并发回归与 4 个重试/中断分支单测，执行 `mvnw clean verify` 重建 109 suites/676 testcases 真实 JUnit 并在修复后重跑 E2E 5/5 验证稳定。
- **BUG-RBAC-002**：根因阶段为「实现（模板语义错误）」；逃逸的上游文档或任务为 TASK-AUDIT-01-01 前端视图；本应拦截的检查项为前端编码规范 11.1/11.6、G5 真实浏览器 axe 自动检查；改进动作为 TASK-AUDIT-01-03 为 chips 容器补 `role="group"`，并将真实 Chromium axe 扫描纳入 G6 证据。
- **BUG-RBAC-003**：根因阶段为「实现（可访问名称未对齐 UIUX C-A-07 与可见文本）」；逃逸的上游文档或任务为 TASK-AUDIT-01-01 前端视图；本应拦截的检查项为前端编码规范 11.3/11.6、UIUX-RBAC-001 §5.4 C-A-07 与 axe `label-content-name-mismatch`；改进动作为 TASK-AUDIT-01-03 统一关闭按钮名称/可见文本为「关闭详情抽屉」、复制按钮可见文本对齐既有 aria-label、复制提示关闭按钮可见文本包含于名称，并新增 Vitest 与 axe 复扫。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent | 初始登记：G6 全量后端 verify 发现 BUG-RBAC-001，真实浏览器 axe-core 发现 BUG-RBAC-002/003，记录复现步骤、证据、根因与修复任务/回归条件 |
| v1.1 | 2027-01-02 | Agent | TASK-DEPT-01-03 与 TASK-AUDIT-01-03 修复回归完成：BUG-RBAC-001 经 20 轮并发回归与全量 `mvnw verify` exit 0 关闭；BUG-RBAC-002/003 经 Vitest 94 文件/513 用例与真实 Chromium axe 30 次扫描 0 违规、14 项键盘/焦点检查通过关闭，回填回归证据 |
| v1.2 | 2027-01-02 | Agent | 响应 TR/BUG 首轮独立 Critic：修正 BUG-RBAC-001 关闭验证为最终 clean 后 109 suites/676 testcases（剔除已删除探针旧报告、补充 4 个重试/中断分支单测使 DeptRootConcurrencyIT 共 5 用例）；更正缺陷分析引用为 Java 后端编码规范 9.9/11.4 与测试规范第 10 章（移除不可命中的 3.5/10.5 括注） |
| v1.3 | 2027-01-02 | Agent | 响应 TR/BUG 第二轮独立 Critic：3 个缺陷关闭记录补充修复后重跑 Playwright E2E 5/5 通过（timestamp 2027-01-02T09:36:29Z）作为核心流程回归冒烟证据，满足测试规范 8.4/10.5；更正 BUG-RBAC-001 分析条款为 Java 后端编码规范 9.9/10.2/11.1/11.4（11.4 为方法/分支/异常/边界覆盖目标）与测试规范第 10 章；同步交付说明版本引用 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
