---
code: TR-RBAC-v1.0.0
template_version: v4.0
version: v1.3
原文档版本: v1.2
变更来源: CR-20270102-008
替代文档: docs/.archive/20270101/docs/testing/rbac/rbac-tr-v1.0.0.md
title: 企业级 RBAC 权限底座系统 v1.0.0 测试报告
被测版本: v1.0.0
---

# 企业级 RBAC 权限底座系统 v1.0.0 测试报告

> 本文档由 Agent 在 G6 集成测试与验收阶段按真实执行结果生成，依据：TP-RBAC-001 v1.1（`docs/testing/rbac/rbac-tp-001-test-plan-revised.md`）、10 份 TC 用例集 v1.1、10 份 FEAT v1.0、PRD-100 v1.0、TD-RBAC-001 v1.8、DB-RBAC-001 v1.10、UIUX-RBAC-001 v1.4、CR-20270102-006/CR-20270102-007/CR-20270102-008、`docs/testing/rbac/rbac-bugs.md`、`docs/testing/rbac/rbac-20270102-bugs.md` 与《测试规范》；所有统计数字均来自仓库内真实命令输出、JUnit XML、Playwright trace/截图与 axe 报告。

## 1. 测试范围与被测版本

**被测版本：** v1.0.0（仓库基线 commit `a94c6f7` 上应用 G6 缺陷修复 TASK-DEPT-01-03、TASK-AUDIT-01-03 与 CR-20270102-008 遗留 minor 修复 TASK-AUDIT-01-04、TASK-CONFIG-01-02、TASK-CONFIG-02-02 的代码变更并完成 G6 文档回填；本轮变更已完成本地提交、未推送，实际提交以 `git log` 为准）。测试对象为 riccon-rbac-server（Java 21 / Spring Boot 4.2.1）与 riccon-rbac 管理端 SPA（Vue 3 + TypeScript + Element Plus）。

**本期包含：**

- 对 10 个特性（FEAT-AUTH-01、FEAT-AUTH-02、FEAT-USER-01、FEAT-ROLE-01、FEAT-ROLE-02、FEAT-MENU-01、FEAT-DEPT-01、FEAT-CONFIG-01、FEAT-CONFIG-02、FEAT-AUDIT-01）共 57 条 FR、173 条 AC、291 条 TC 执行并回填结果：接口测试 261 条、契约测试 7 条、集成测试 19 条、系统/端到端测试 3 条、静态文档核验 1 条；每条 AC 至少被一条 TC 引用，每条 TC 关联至少 1 条真实 AC。
- 对 API-RBAC-001 至 API-RBAC-007 的 61 个 HTTP 接口与 7 份 OpenAPI 3.1 契约执行路径、方法、operationId、统一信封、六位错误码、幂等键与重放、乐观锁 version、分页/游标、脱敏与导出并发/超时验证；对 17 个内部应用接口（IF-AUTH-10 至 13、IF-USER-09 至 12、IF-ROLE-14 至 17、IF-MENU-06、IF-DEPT-05 至 06、IF-AUDIT-06 至 07）通过跨模块集成与行为测试验证。
- 对 TD-RBAC-001 关键链路、DB-RBAC-001 的 17 张业务表数据约束、Flyway 迁移、MySQL 8.4 事务与逻辑删除、Redis 会话索引与失败关闭执行集成验证；对 P01–P12 页面的默认可达状态/抽屉/弹窗/提示执行真实 Chromium + axe-core 4.14.0 可访问性与键盘/焦点检查；对管理端导航/按钮权限与无权限直达路由执行 5 条 Playwright 端到端用例（`rbac\authorization.spec.ts` 3 条覆盖 TC-ROLE-02-017/018/022，`menu\menu-status-nav.spec.ts` 2 条补充覆盖 TC-MENU-01-012/013），其余页面交互由前端 Vitest 组件测试与后端接口/集成测试组合覆盖。
- 对 G6 实际发现的 3 个缺陷执行 BUG 登记、CR 授权、TDD 红→绿修复、回归验证与关闭：BUG-RBAC-001（严重，根部门并发初始化死锁）、BUG-RBAC-002/003（一般，P11 审计页面可访问性）；并对 CR-20270102-008 授权的 G5/G6 遗留 minor 缺陷 BUG-RBAC-004 至 011 执行补充登记、TDD/覆盖补齐、真实回归与关闭（一般 4 项、提示 4 项）。

**本期不包含：**

- 性能压测与容量专项（1,000 部门/10 万审计日志/1,800 万保留量/50 并发场景的平均响应时间、失败率与 MySQL `EXPLAIN` 分区裁剪抽样）、独立渗透测试、人工读屏软件（NVDA/VoiceOver 等）验证、跨浏览器兼容矩阵与生产发布部署验证（G7）未执行；这些活动由 TP-RBAC-001 专项计划与后续 G7 发布阶段承载，本报告不将其写成通过。
- PRD-100 第 2 节本期范围外的能力（多租户、单点登录、第三方登录、自助注册、短信/邮件找回密码、多因素认证、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）。
- 未对真实后端全链路执行浏览器端到端：Playwright E2E 与 axe 扫描使用 `page.route` 构造确定性 `/v1/**` 响应与构造测试数据，接口/集成链路由后端 Testcontainers 测试独立验证。

**边界理由：** G6 以 TP/TC 与真实执行证据为验收依据；291 条 TC 全部执行并回填，非功能专项与 G7 发布活动不在 291 条 TC 内，按《测试规范》8.2/8.3 如实列为未完成验证与遗留风险，不混入通过统计。

## 2. 执行环境

| 项目 | 实测环境与配置 |
| --- | --- |
| 操作系统与 Shell | Windows 11，PowerShell 7（pwsh），仓库根 `D:\Development\riccon-rbac` |
| 后端运行时 | Temurin Java 21.0.13（OpenJDK 21.0.13+9-LTS），Maven Wrapper，Spring Boot 4.2.1 |
| 后端测试依赖 | Testcontainers MySQL 8.4 + Redis 7.4-alpine，Docker Desktop 29.10.2；本地 Docker 守护进程健康 |
| 前端运行时与构建 | Node.js v24.21.0，pnpm 12.31.0，Vue 3 + TypeScript + Element Plus 2.14.10，Vite |
| 前端单元测试 | Vitest 5.1.2 + jsdom，执行 `pnpm --dir frontend test` 与 `pnpm --dir frontend build`（`vue-tsc --noEmit && vite build`） |
| 端到端环境 | 真实 Vite dev server `http://127.0.0.1:5173`，Playwright 1.65.1 Chromium headless；受控离线 npm 缓存工具安装于临时未跟踪目录，未修改 `frontend/package.json`/锁文件；登录密码以每次随机生成的 `E2E_PASSWORD` 环境变量注入并在运行后移除 |
| 可访问性环境 | 真实 Chromium headless + `@axe-core/playwright`/`axe-core` 4.14.0；脚本 `.sdlc/evidence/e2e/a11y/a11y-check.cjs` 使用 `page.route` 构造确定性 `/v1/**` 响应，覆盖 P01–P12 默认可达状态、抽屉/弹窗、P11 两类筛选 chips/详情抽屉/复制提示/完整账号弹窗/导出弹窗 |
| 测试数据与凭据 | 构造数据与随机测试凭据，无生产数据、无真实个人敏感信息、无明文凭据入库；后端测试使用 Testcontainers 隔离数据库与 Redis；E2E/axe 使用超级管理员构造会话 |
| 环境偏差与清理 | 后端 `mvnw` 聚合插件写入历史 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`，每次执行后已 `git restore` 恢复并以真实 Surefire 报告聚合独立 JUnit；受控离线 Playwright/axe 工具目录、临时模块链接 `frontend/node_modules/@playwright/test`、后台 Vite 进程与 `.sdlc/active-task.json` 已在交付前全部清理，实测无临时工具/链接/进程残留；未修改 `frontend/package.json`/锁文件 |

## 3. 执行统计

**TC 执行统计（10 份 TC 用例集 v1.1）：**

| 特性 | TC 总数 | 已执行 | 通过 | 失败 | 阻塞 | 未执行 | 通过率 | P0 通过/总数 | P1 通过/总数 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-AUTH-01 | 27 | 27 | 27 | 0 | 0 | 0 | 100% | 21/21 | 6/6 |
| FEAT-AUTH-02 | 26 | 26 | 26 | 0 | 0 | 0 | 100% | 15/15 | 11/11 |
| FEAT-USER-01 | 38 | 38 | 38 | 0 | 0 | 0 | 100% | 23/23 | 15/15 |
| FEAT-ROLE-01 | 30 | 30 | 30 | 0 | 0 | 0 | 100% | 11/11 | 19/19 |
| FEAT-ROLE-02 | 25 | 25 | 25 | 0 | 0 | 0 | 100% | 22/22 | 3/3 |
| FEAT-MENU-01 | 29 | 29 | 29 | 0 | 0 | 0 | 100% | 9/9 | 20/20 |
| FEAT-DEPT-01 | 26 | 26 | 26 | 0 | 0 | 0 | 100% | 7/7 | 19/19 |
| FEAT-CONFIG-01 | 31 | 31 | 31 | 0 | 0 | 0 | 100% | 9/9 | 22/22 |
| FEAT-CONFIG-02 | 22 | 22 | 22 | 0 | 0 | 0 | 100% | 7/7 | 15/15 |
| FEAT-AUDIT-01 | 37 | 37 | 37 | 0 | 0 | 0 | 100% | 19/19 | 18/18 |
| **合计** | **291** | **291** | **291** | **0** | **0** | **0** | **100%** | **143/143** | **148/148** |

**自动化与专项执行统计：**

| 执行项 | 命令/方式 | 退出码 | 真实结果与证据 |
| --- | --- | --- | --- |
| 后端全量测试/构建 | `.\backend\mvnw.cmd -q clean verify`、`.\backend\mvnw.cmd -q test` | 0 / 0 | 本轮最终 clean 后 Surefire 111 suites、716 testcases、0 failure/error/skipped（含新增 `AuditExportStreamerLoginTest` 5 用例与 `AuditExportLoginFailureIT` 1 个新增用例及继承既有链 34 用例；不含已剔除探针 `DeptRootProbeIT` 旧报告）；真实 JUnit 证据 `.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`（111 suites/716 testcases）与历史 G6 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109/676）；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-backend-verify.log`、`TASK-AUDIT-01-04-backend-test.log`、历史 `backend-test-after-fix.log`、`backend-verify-final.log` |
| 后端缺陷回归 | `.\backend\mvnw.cmd -q -Dtest=DeptRootConcurrencyIT,DeptConcurrencyIT,DeptInternalApiIT test`（修复后最终）；红阶段 `-Dtest=DeptRootConcurrencyIT test` | 红 1 / 绿 0 | 红阶段第 7 轮复现 `DeadlockLoserDataAccessException`；绿阶段 `DeptRootConcurrencyIT` 5 个用例（20 轮双线程并发 + 唯一键竞争幂等/两类异常重试耗尽/线程中断 4 个分支单测）与既有并发/内部接口用例全部通过；日志 `.sdlc/evidence/g6/TASK-DEPT-01-03-red-target.log`、`TASK-DEPT-01-03-green-target.log` |
| 前端单元测试与构建 | `pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml`、`pnpm --dir frontend build` | 0 / 0 | 本轮最终 Vitest 95 个测试文件、525 个用例、0 failure/error/skipped（新增 `DictRemediation.spec.ts` 6 用例并在既有审计/参数测试补充回归，历史 G6 为 94 文件/513 用例）；`vue-tsc --noEmit` 与 Vite 生产构建通过；证据 `.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml`（95 suites/525 testcases）、`.sdlc/evidence/TASK-CONFIG-01-02-junit.xml`、`.sdlc/evidence/TASK-CONFIG-02-02-junit.xml`，日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-frontend-test.log`、`TASK-AUDIT-01-04-frontend-build.log`、`TASK-CONFIG-01-02-frontend-test.log`、`TASK-CONFIG-02-02-frontend-test.log` |
| 前端缺陷回归（红→绿，CR-20270102-008） | `pnpm --dir frontend test -- tests/unit/audit tests/unit/audit-export`、`tests/unit/config-dict/DictRemediation.spec.ts`、`tests/unit/config-param/ParamOverlays.spec.ts` | 红 1 / 绿 0 等 | TASK-AUDIT-01-04 红阶段 5 个缺陷断言失败（嵌套 Esc/滚动恢复直接绿）exit 1、绿阶段 12 文件/72 用例通过 exit 0；TASK-CONFIG-01-02 首轮 5/5 失败与增量空态断言 1/6 失败 exit 1、绿阶段目标 6/6 通过 exit 0；TASK-CONFIG-02-02 红阶段固定文案断言 1/6 失败 exit 1、绿阶段 6/6 通过 exit 0（服务端错误摘要焦点直接绿）；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-04-red-target.log`/`TASK-AUDIT-01-04-green-target.log`、`TASK-CONFIG-01-02-red-target.log`/`TASK-CONFIG-01-02-red-empty-target.log`/`TASK-CONFIG-01-02-green-target.log`、`TASK-CONFIG-02-02-red-target.log`/`TASK-CONFIG-02-02-green-target.log` |
| 前端缺陷回归（红→绿） | `pnpm --dir frontend test -- tests/unit/audit/AuditAccessibilityFix.spec.ts` | 红 1 / 绿 0 | 红阶段 4/4 失败复现 aria-prohibited-attr 与 label-content-name-mismatch 对应 DOM/名称缺陷；绿阶段 4/4 通过；日志 `.sdlc/evidence/g6/TASK-AUDIT-01-03-red-target.log`、`TASK-AUDIT-01-03-green-target.log` |
| Playwright 端到端（修复后复跑） | 受控离线 Playwright 1.65.1 CLI test（未改仓库依赖；临时工具/链接/配置已清理） | 0 | 修复后 2027-01-02 17:36 本地（09:36Z）复跑 5/5 通过：`menu\menu-status-nav.spec.ts` 2 条（TC-MENU-01-012/013 E2E 补充）与 `rbac\authorization.spec.ts` 3 条（TC-ROLE-02-017/018/022），执行时间晚于 BUG-RBAC-001/002/003 修复完成；证据 `.sdlc/evidence/E2E-RBAC-junit.xml`（timestamp 2027-01-02T09:36:29Z）、`.sdlc/evidence/e2e/e2e-run.log`（修复前日志保留 `.sdlc/evidence/e2e/e2e-run-before-fix.log`）、`.sdlc/evidence/e2e/artifacts/` 5 组新 trace.zip/截图 |
| 真实浏览器 axe/键盘可访问性 | 受控 Vite + 随机 `E2E_PASSWORD` + `node .sdlc/evidence/e2e/a11y/a11y-check.cjs`（`NODE_PATH` 指向受控离线工具） | 修复前 1 / 修复后 0 | 修复前 24 次 axe 扫描命中 7 条 serious 违规（`.sdlc/evidence/e2e/a11y/a11y-report-before-fix.json`）；修复后 30 次 axe 扫描 0 total/serious/critical 违规、14 项键盘/焦点/弹窗检查全部通过、`failedChecks=[]`、`consoleErrors=[]`，报告 `.sdlc/evidence/e2e/a11y/a11y-report.json`、日志 `.sdlc/evidence/e2e/a11y/a11y-run-after-fix.log`、截图 `.sdlc/evidence/e2e/a11y/*.png` |
| TC/AC 追溯校验 | `node docs/00-governance/scripts/sdlc-gate.cjs trace --repo-root . --junit .sdlc/evidence`（G6 最终校验） | 0 | 291 条 TC 自动化标识在真实 JUnit（后端 716 testcases + E2E 5 testcases）中全部匹配且 passed；173 条 AC 全部被 TC 引用；0 findings（最终以门禁实际输出为准） |
| 阶段门禁 | `stage-check --phase G5`、`stage-check --phase G6` | 以门禁实测为准 | 独立 Critic 审查记录绑定、TASK/DELIVERY 证据哈希、TR/BUG 审查覆盖与全部 AC 测试通过由门禁实测校验，不预填通过结论 |

**统计口径说明：** 后端 JUnit 包含本轮最终 `clean verify`/`test` 生成的 111 个 Surefire 测试套件/716 条 testcase（历史 G6 为 109/676；新增 `AuditExportStreamerLoginTest` 5 用例与 `AuditExportLoginFailureIT` 35 用例，其中 34 用例继承自 `AbstractAuditExportIT` 既有导出链；含 `DeptRootConcurrencyIT` 1 个套件/5 个用例：20 轮并发集成用例 + 4 个重试/中断分支单测；已剔除已删除探针 `DeptRootProbeIT` 的旧报告），前端 Vitest JUnit 为 95 文件/525 用例（历史 G6 为 94/513），Playwright JUnit 为 5 条修复后复跑（2027-01-02T09:36:29Z）E2E 用例（3 条 ROLE-02 TC 与 2 条 MENU E2E 补充）；TC 统计按 10 份 TC 的 291 行逐行计数，P0 143 条、P1 148 条全部通过，本轮新增补充回归测试不改变 TC 设计/编号/预期结果。

## 4. 缺陷统计

| 严重级别 | 发现数 | 已修复 | 已关闭 | 遗留 | 修复率 | 说明 |
| --- | --- | --- | --- | --- | --- | --- |
| 致命 | 0 | 0 | 0 | 0 | 不适用 | 无 |
| 严重 | 1 | 1 | 1 | 0 | 100% | 根部门并发初始化死锁，详见本节正文 |
| 一般 | 6 | 6 | 6 | 0 | 100% | BUG-RBAC-002/003 审计页面可访问性 2 项、BUG-RBAC-005/006/007/008 遗留行为缺陷 4 项，详见本节正文 |
| 提示 | 4 | 4 | 4 | 0 | 100% | BUG-RBAC-004/009/010/011 遗留文案/可访问性/测试证据 4 项，详见本节正文 |
| **合计** | **11** | **11** | **11** | **0** | **100%** | **11 个缺陷全部修复并关闭** |

- **BUG-RBAC-001（严重）**：G6 全量 `mvnw verify`（修复前）exit 1，`DeptConcurrencyIT#concurrentEnsureRootDepartmentCreatesSingleRootAndBothCallsSucceed` 第 101 行失败，671 个测试中 1 个失败；20 轮探针复现 6 轮 `DeadlockLoserDataAccessException`（`DeptNodeMapper.insert`）。根因：`DeptRootService.ensureRootDepartment` 仅捕获 `DuplicateKeyException` 且在单事务内重查，未处理 MySQL 并发唯一键插入返回的死锁/`PessimisticLockingFailureException` 与独立事务重试。修复：CR-20270102-006 授权 TASK-DEPT-01-03，使用 `TransactionTemplate(PROPAGATION_REQUIRES_NEW)` 每次尝试独立事务，捕获 `DuplicateKeyException` 当前读幂等返回，对 `DuplicateKeyException`/`PessimisticLockingFailureException` 统一最多尝试 5 次（首次 + 最多 4 次重试，20/40/80/160ms 递增退避，累计上限 300ms）；新增 `DeptRootConcurrencyIT` 5 个用例（20 轮并发 + 4 个唯一键竞争/重试耗尽/线程中断分支单测）。回归：红阶段真实复现 exit 1；绿阶段目标回归 exit 0；当时最终 `mvnw clean verify`/`mvnw test` exit 0（109 suites/676 testcases，不含已删除探针旧报告）；本轮最终全量复跑 111 suites/716 testcases 见 §3；BUG 已关闭。证据：`.sdlc/evidence/g6/backend-verify-failure.log`、`.sdlc/evidence/g6/TEST-com.riccon.rbac.dept.DeptConcurrencyIT-failure.xml`、`.sdlc/evidence/g6/dept-root-probe.log`、`.sdlc/evidence/g6/TASK-DEPT-01-03-red-target.log`、`.sdlc/evidence/g6/TASK-DEPT-01-03-green-target.log`、`.sdlc/evidence/TASK-DEPT-01-03-junit.xml`。
- **BUG-RBAC-002（一般）**：真实 Chromium + axe-core 4.14.0 在 P11A/P11B 命中 `aria-prohibited-attr`（serious），`OperationAuditFilter.vue`/`LoginAuditFilter.vue` 的 `.audit-filter__chips` 为无 role 的 `div` 却设置 `aria-label="已选条件"`，修复前 7 条 serious 违规中 5 条来自该缺陷。修复：CR-20270102-006 授权 TASK-AUDIT-01-03，为两容器增加 `role="group"` 保留 `aria-label`；新增 Vitest 断言。回归：目标 Vitest 4/4 通过，全量 94 文件/513 用例通过；axe 修复后 30 次扫描 0 违规；BUG 已关闭。
- **BUG-RBAC-003（一般）**：axe-core 在操作审计详情抽屉命中 `label-content-name-mismatch`（serious）5 个节点，登录日志抽屉与复制提示存在同模式；关闭按钮/复制按钮可访问名称与可见文本不一致，复制提示关闭按钮可见文本「×」不包含于 `aria-label="关闭复制提示"`。修复：TASK-AUDIT-01-03 将两抽屉关闭按钮可访问名称与可见文本统一为 UIUX-RBAC-001 §5.4 C-A-07 的「关闭详情抽屉」；操作审计三复制按钮保留既有 `aria-label` 并使可见文本一致；复制提示关闭按钮可见文本改为「关闭」；新增 Vitest 断言。回归：目标 Vitest 4/4 通过，全量 513 用例通过；axe 30 次扫描 0 违规且键盘/焦点 14 项检查通过；BUG 已关闭。
- **BUG-RBAC-004（提示）**：`AuditExportDialog.vue` 进度态标题沿用确认标题；TASK-AUDIT-01-04 按 UIUX C-A-11 改为「正在导出 CSV」，红阶段断言失败 exit 1、绿阶段目标 12 文件/72 用例与全量 95 文件/525 用例通过，已关闭。
- **BUG-RBAC-005（一般）**：`AuditLogPage.vue` 导出成功提示卸载未清理全局 store 且重入不自动消失；TASK-AUDIT-01-04 增加 watch immediate、卸载清理定时器与 `store.clearExportNotice()` 并补重入计时测试，已关闭。
- **BUG-RBAC-006（一般）**：审计详情抽屉复制失败提示 4 秒自动消失；TASK-AUDIT-01-04 将失败分支持久 `role="alert"`（成功仍 4 秒关闭、手动关闭/卸载清理）并补两个抽屉 fake timers 断言，已关闭。
- **BUG-RBAC-007（一般）**：100002 跳转登录后 audit Pinia store 残留；TASK-AUDIT-01-04 在 100002/退出时 `$reset()` 并补重登返回 `/audit` 自动重载且无残留弹窗测试，已关闭。
- **BUG-RBAC-008（一般）**：字典项 100005 刷新 `findLatestItem` 仅扫描 50 页×200=10,000 条且未覆盖 20,000 容量、未找到静默保留旧 version；TASK-CONFIG-01-02 改为按 `itemValue` 精确筛选优先（覆盖 20,000 容量且不受当前筛选/分页影响）、合法偏移上限第 51 页兜底、未找到显示 100004 固定错误并刷新列表；红阶段 5/5 失败、增量 1/6 失败、绿阶段 6/6 通过，已关闭。
- **BUG-RBAC-009（提示）**：P09 右面板缺 `aria-busy` 且非新增写按钮/空态新增按钮无可见加载指示；TASK-CONFIG-01-02 为右面板 section 与全部写按钮（含 `DictItemTable`/`DictTypePanel` 空态新增按钮）补 disabled/aria-busy/「处理中…」及挂起请求断言，已关闭。
- **BUG-RBAC-010（提示）**：P10 参数编辑状态只读提示偏离 UIUX C-PARAM-02 固定文案；TASK-CONFIG-02-02 对齐「状态变更可在列表通过停用或启用操作完成」并更新断言，已关闭。
- **BUG-RBAC-011（提示）**：遗留测试证据缺口（登录日志导出超时/失败、嵌套覆盖层 Esc/滚动恢复、字典项 100005 刷新、参数服务端错误摘要焦点）；三任务分别补齐：新增 `AuditExportStreamerLoginTest` 5 用例、`AuditExportLoginFailureIT` 1 个新增+34 继承用例、嵌套 Esc/滚动恢复断言（直接绿）、字典项刷新/未找到/aria-busy/提交中态 6 用例、参数服务端 100005/160009 摘要聚焦断言（直接绿），均已关闭。
- 缺陷详情、复现步骤、严重级别判定依据与回归记录见 `docs/testing/rbac/rbac-bugs.md` v1.3（BUG-RBAC-001 至 003）与 `docs/testing/rbac/rbac-20270102-bugs.md` v1.1（BUG-RBAC-004 至 011，含红/绿日志、JUnit 与交付说明引用）；修复后 Playwright E2E 5/5 复跑通过（`E2E-RBAC-junit.xml` timestamp 2027-01-02T09:36:29Z，见 §3）作为 G6 核心流程回归冒烟证据；本轮遗留 minor 修复交付与偏差见 `docs/tasks/rbac/rbac-task-audit-01-04-delivery.md`、`docs/tasks/rbac/rbac-task-config-01-02-delivery.md`、`docs/tasks/rbac/rbac-task-config-02-02-delivery.md`；所有 291 条 TC 结果均为通过，无失败用例需关联未关闭缺陷。

## 5. 需求覆盖情况

| 特性 | FR 数 | AC 总数 | AC 已覆盖数 | TC 数 | TC 通过数 | 特性测试状态 | 关联缺陷 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-AUTH-01 | 7 | 20 | 20 | 27 | 27 | 测试通过（已完成） | 无 |
| FEAT-AUTH-02 | 5 | 19 | 19 | 26 | 26 | 测试通过（已完成） | 无 |
| FEAT-USER-01 | 8 | 20 | 20 | 38 | 38 | 测试通过（已完成） | 无 |
| FEAT-ROLE-01 | 6 | 16 | 16 | 30 | 30 | 测试通过（已完成） | 无 |
| FEAT-ROLE-02 | 6 | 21 | 21 | 25 | 25 | 测试通过（已完成） | 无 |
| FEAT-MENU-01 | 5 | 17 | 17 | 29 | 29 | 测试通过（已完成） | 无 |
| FEAT-DEPT-01 | 4 | 14 | 14 | 26 | 26 | 测试通过（已完成） | BUG-RBAC-001（已关闭） |
| FEAT-CONFIG-01 | 5 | 16 | 16 | 31 | 31 | 测试通过（已完成） | BUG-RBAC-008、BUG-RBAC-009、BUG-RBAC-011（已关闭） |
| FEAT-CONFIG-02 | 5 | 12 | 12 | 22 | 22 | 测试通过（已完成） | BUG-RBAC-010、BUG-RBAC-011（已关闭） |
| FEAT-AUDIT-01 | 6 | 18 | 18 | 37 | 37 | 测试通过（已完成） | BUG-RBAC-002/003/004/005/006/007/011（已关闭） |
| **合计** | **57** | **173** | **173** | **291** | **291** | **10/10 已完成** | **11 个全部关闭** |

- 173 条 AC 均在对应 FEAT 第 6 节定义并被 TC「关联验收标准」列有效引用；TC 自动化标识与真实 JUnit 测试名逐条对应，后端 288 条 Java/契约/集成/文档核验 TC 在 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（历史 G6）及本轮 `.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`（111 suites/716 testcases，全量复跑）中存在且通过，3 条 E2E TC（TC-ROLE-02-017/018/022）在 `.sdlc/evidence/E2E-RBAC-junit.xml` 中存在且通过；menu E2E 补充覆盖 TC-MENU-01-012/013。
- 10 份 TC 用例集升 v1.1 记录 G6 真实回填结果/证据/执行统计；TC-ROLE-02-017/018/022 自动化标识由 `e2e/rbac/authorization.spec.ts › 具体测试名` 规范化为真实 Playwright 单 token 测试名（仅证据绑定，用例设计未变），依据《文档与知识管理规范》4.3 与 CR-20270102-007 记录；CR-20270102-008 仅新增补充回归测试映射 AC，不改变 TC 编号/步骤/预期结果，10 份 TC 文件不修改。
- 追溯关系与 17 项检查见 `docs/00-governance/traceability-matrix.md`；任务与 AC 测试状态见 `docs/tasks/rbac/task-list.md`（173/173 AC 测试通过、22 个 TASK 全部交付，含 CR-20270102-008 新增 3 个 remediation TASK）。

## 6. 未覆盖项与风险

**未覆盖项（未执行，不写成通过）：**

- 性能压测与容量专项：1,000 个部门树 50 并发查询（平均响应 ≤2 秒、失败率 <1%）、10 万条审计日志 50 并发查询/导出（平均响应 ≤3 秒、失败率 <1%）、首版容量基线内默认管理查询与写操作 P95≤3 秒/失败率 <1%、1,800 万保留量与导出首块 ≤3 秒等指标未执行压测。
- MySQL `EXPLAIN` 抽样：峰值数据量单分区/多分区默认查询、审计封顶 total 与 50 并发压测阶段的执行计划验证未执行（DB-RBAC-001 §4.2/§6.3 登记为 G6 阶段专项）。
- 独立渗透测试未执行；当前仅有功能级权限/越权/幂等/脱敏自动化用例与安全规范静态核对。
- 人工读屏软件（NVDA/VoiceOver 等）验证、跨浏览器兼容矩阵（仅 Chromium headless）与视觉像素对比未执行。
- 真实后端全链路浏览器端到端与真实 300 秒长流中断演练未执行：Playwright E2E/axe 使用 mock `/v1/**` 响应；300 秒导出超时采用注入时钟/查询超时模拟测试验证，非真实等待 300 秒。
- 生产发布部署冒烟与 G7 发布计划/RUNBOOK/ITER/RELEASE 未执行（属 G7 阶段交付）。

**风险评估与处理：**

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| 非功能性能指标未实测，发布后可能出现高负载响应超阈值或导出慢查询 | 中/高 | 在 G7 发布前按 TP-RBAC-001 性能专项与 DB-RBAC-001 §6.3 执行压测与 `EXPLAIN` 抽样，记录真实平均响应、P95、失败率与执行计划；未满足阈值不发布或按《测试规范》8.3 走偏离准出审批 | 发布前专项压测记录、`EXPLAIN` 输出、G7 发布门禁与 RELEASE 检查 |
| 独立渗透测试缺失，认证/授权/导入导出/会话链路可能存在人工用例未覆盖的绕过面 | 中/高 | 发布前安排独立渗透测试与安全评审，覆盖鉴权、越权、幂等重放、注入、敏感信息与导出文件访问控制；发现严重/致命缺陷即阻断发布 | 独立渗透测试报告与安全事件/缺陷登记、G7 发布门禁 |
| 人工读屏与跨浏览器矩阵未验证，无障碍体验在非 Chromium 或读屏软件下可能仍有差异 | 中/中 | axe 已覆盖 30 个可达页面/抽屉/弹窗/提示状态且 14 项键盘/焦点检查通过；上线前补充目标浏览器矩阵与人工读屏走查并归档记录 | 后续人工可访问性走查记录与跨浏览器测试结果 |
| E2E/axe 基于 mock `/v1/**`，真实后端与前端联调可能出现契约/状态差异 | 中/中 | 后端 61 个接口+7 契约+集成用例已覆盖真实 Testcontainers 链路；G7 发布前在集成/预发环境执行真实后端 E2E 冒烟 | 预发环境真实 E2E 记录与发布冒烟结果 |
| 根部门并发死锁修复采用最多尝试 5 次、累计退避 300ms；数据库不可用或锁等待超过重试窗口时仍抛出原异常 | 低/中 | 持续监控初始化失败/死锁日志与告警；代码已保留原异常语义与不变量校验，避免无限重试；如生产出现超窗口异常按应急流程处理并评估调整策略 | 生产监控告警、`DeptConcurrencyIT`/`DeptRootConcurrencyIT` 多轮回归与后续压测 |
| 既有 15 个 TASK 的 docpack 生成区超 64KB 软预算（仅影响阅读成本，不影响上下文完整性） | 低/低 | 新增 TASK-DEPT-01-03（24.2KB）、TASK-AUDIT-01-03（59.4KB）、TASK-AUDIT-01-04（63.6KB）、TASK-CONFIG-01-02（49.1KB）与 TASK-CONFIG-02-02（33.5KB）均控制在预算内；后续经 CR 收窄历史任务 §2 需读章节 | `docpack verify` 与 task-list §6 差异登记 |

## 7. 准出建议

**准出判定依据（《测试规范》8.2）：** 计划内 291 条 TC 全部执行且全部通过（P0 143/143=100%，全部 291/291=100%≥95%）；契约测试与接口测试通过；回归测试（后端 111 suites/716 testcases、前端 95 文件/525 用例、Playwright E2E 修复后复跑 5/5）通过；致命与严重缺陷遗留 0 个（BUG-RBAC-001 已修复关闭），一般缺陷修复率 100%（BUG-RBAC-002/003/005/006/007/008 已修复关闭），提示缺陷修复率 100%（BUG-RBAC-004/009/010/011 已修复关闭）；TR 已按模板出具；未执行专项与遗留风险已在 §6 列明。按功能验收维度满足《测试规范》8.2 的通过率与缺陷关闭要求。

**建议：** 建议本项目进入 G7 发布准备阶段（可按本报告与 TP-RBAC-001 编制 RELEASE/ITER/RUNBOOK），但**不建议在当前状态直接宣告生产发布验收通过或直接上线**：性能压测/容量指标、MySQL `EXPLAIN` 抽样、独立渗透测试、人工读屏与跨浏览器验证尚未执行，非功能要求尚未达到可判定状态。发布前须完成上述专项并满足 TP-RBAC-001 阈值；若项目负责人决定按《测试规范》8.3 偏离准出标准发布，须书面确认偏离项、风险、缓解措施与责任人，并保留本报告 §6 未执行项与处理计划，不得将未执行项记录为通过。本次不执行推送与生产部署。

## 8. Agent 参与情况

- 本报告由 Agent 按 `sdlc-test-execution` 流程在 G6 阶段生成：实际执行后端 `mvnw test`/`verify`、前端 Vitest/build、Playwright E2E（修复后于 2027-01-02T09:36:29Z 复跑 5/5 通过）与真实 Chromium axe/键盘检查，审计真实 JUnit/日志/报告并据实回填 10 份 TC 用例集（v1.1）、task-list（当前 v3.17）、追溯矩阵、BUG 登记（`rbac-bugs.md` v1.3 与 `rbac-20270102-bugs.md` v1.1）与 TR；未伪造任何测试结果、截图、trace 或证据文件。
- 缺陷处理遵循 BUG→CR（CR-20270102-006）→TDD 红→绿→回归→独立 Critic 流程：TASK-DEPT-01-03 修复 BUG-RBAC-001，TASK-AUDIT-01-03 修复 BUG-RBAC-002/003；两任务均保留红阶段真实失败日志与绿阶段回归/JUnit/E2E/axe 证据，未修改旧 TASK/DELIVERY/JUnit 基线，未修改门禁、模板、契约、`backend/pom.xml` 或 `frontend/package.json`/锁文件。
- TC 结果/证据/执行统计的原地回填按《文档与知识管理规范》4.3 与 CR-20270102-007 记录；TC-ROLE-02-017/018/022 自动化标识仅做单 token 证据绑定规范化，未改变用例设计；3 条 E2E TC 证据绑定到真实 Playwright JUnit 测试名与 trace。
- 独立 Critic 审查：TR（本文件）与 BUG 登记（`docs/testing/rbac/rbac-bugs.md`、`docs/testing/rbac/rbac-20270102-bugs.md`）须使用全新只读隔离 Critic 子会话按 `contracts/review/review.json` 审核并由 `review submit` 写入 `.sdlc/reviews/`；TASK/DELIVERY/CR 审查记录与最终通过结论以 `.sdlc/reviews/` 实际记录为准，不预填通过结论。用户确认 G6 计划、受控离线 Playwright/axe 验证方式、缺陷修复路径与不推送要求；Agent 在交付前清理 `.sdlc/active-task.json`、临时模块链接与后台 Vite 进程。
- 首轮独立 Critic 对 TR/BUG 提出阻断 finding（后端 JUnit 含已删除探针 `DeptRootProbeIT` 旧报告且缺新增 4 个分支测试、临时工具/链接/Vite 未清理、TR 预称本地提交未推送而实际未提交/G5 审查未完、P01–P12 E2E 表述过宽、BUG 关闭验证与规范条款引用不准），均已整改：执行 `mvnw clean verify`/`test` 重建 109 suites/676 testcases 并剔除探针；补充 4 个重试/中断分支单测；完成临时工具/链接/Vite 清理；本地提交 G6 交付（未推送）；澄清 E2E 仅 5 条覆盖导航/权限路由、axe/键盘覆盖 P01–P12；更正 BUG 关闭证据与规范引用；使用全新只读 Critic 重新审查后由 `review submit` 写入 `.sdlc/reviews/`。
- 证据等级说明：§3/§4/§5 的 291 条 TC、JUnit、E2E、axe/键盘检查与缺陷回归均为实测；§6 未执行专项为"未验证"，未写成通过；`trace`/`stage-check` 最终结果以门禁实际输出与 `.sdlc/reviews/` 记录为准。
- 第二轮独立 Critic 整改：按《测试规范》8.4 回归范围在 BUG-RBAC-001/002/003 修复完成后重新执行 Playwright E2E 5/5 通过（timestamp 2027-01-02T09:36:29Z，晚于后端/axe 修复；修复前日志保留 `e2e-run-before-fix.log`），并在 TR §3/§4/§7/§8 与 BUG v1.3 关闭记录中引用该修复后回归证据；同步 BUG v1.3、task-list 版本引用（当前 v3.17）与 E2E 覆盖范围表述，复跑后再次清理临时工具/链接/Vite。
- 第三轮（CR-20270102-008 遗留 minor 整改）回填：TASK-AUDIT-01-04、TASK-CONFIG-01-02、TASK-CONFIG-02-02 真实执行完成后，前端全量 Vitest 95 文件/525 用例、`pnpm --dir frontend build`、后端 `mvnw clean verify`/`test` 111 suites/716 testcases 均 exit 0；BUG-RBAC-004 至 011 全部修复关闭；TR 按替代版本 v1.3 刷新 §3/§4/§5/§7/§8 统计与证据，新增周期缺陷登记 `rbac-20270102-bugs.md` v1.1，旧 `rbac-bugs.md` v1.3 保持原路径未归档、未修改，原 TR v1.2 原样归档至 `docs/.archive/20270101/docs/testing/rbac/rbac-tr-v1.0.0.md` 保持历史基线；CR-20270102-008、三份 TASK/DELIVERY 与 TR/BUG 替代/新增文档的独立 Critic 审查记录与最终结论以 `.sdlc/reviews/` 实际记录为准（本报告不预填通过结论）；引用 task-list v3.17。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（G6 测试执行，用户确认） | 初始测试报告：汇总 291/291 TC 通过、173/173 AC 覆盖、后端 109 suites/676 testcases、前端 94 文件/513 用例、E2E 5/5、axe 30 次扫描 0 违规与 14 项键盘检查，3 个缺陷全部修复关闭，如实披露性能/EXPLAIN/渗透/人工读屏/跨浏览器/真实后端 E2E 未执行与遗留风险，给出 G7 发布准备与上线前专项建议 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应首轮独立 Critic：执行 `mvnw clean verify` 剔除已删除探针 `DeptRootProbeIT` 旧报告并更正后端统计为 109 suites/676 testcases（补充 4 个重试/中断分支单测，`DeptRootConcurrencyIT` 共 5 用例）；完成并实测清理临时工具/链接/后台 Vite；本地提交 G6 交付（未推送）；澄清 E2E 仅 5 条覆盖导航/权限路由、axe/键盘覆盖 P01–P12；同步 BUG v1.2 关闭证据与发现；记录首轮 Critic 整改 |
| v1.2 | 2027-01-02 | Agent（用户确认） | 响应第二轮独立 Critic：按测试规范 8.4 在 BUG-RBAC-001/002/003 修复完成后重跑 Playwright E2E 5/5 通过（timestamp 2027-01-02T09:36:29Z），更新 §3/§4/§7/§8 回归证据并保留修复前 E2E 日志；修复后再次清理临时工具/链接/Vite；同步 BUG v1.3、task-list v3.14 版本引用与 E2E 覆盖表述 |
| v1.3 | 2027-01-02 | Agent（用户确认） | CR-20270102-008 遗留 minor 整改：替代版本刷新 §1/§2/§3/§4/§5/§6/§7/§8，登记 BUG-RBAC-004 至 011 全部修复关闭（一般 6、提示 4、合计 11 全部关闭）；更新本轮真实全量后端 111 suites/716 testcases、前端 95 文件/525 用例、三任务独立 JUnit/红绿日志与 DELIVERY 引用；保持 291/291 TC 与 173/173 AC 结果不变并说明补充回归测试不改 TC 设计；响应复检更正本地提交、独立 Critic 留证、旧 BUG 保留原路径与 task-list 版本引用表述（以仓库实际状态与 `.sdlc/reviews/` 记录为准） |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TR-RBAC-v1.0.0 | v1.2 | 修改 | TR-RBAC-v1.0.0 | CR-20270102-008：替代版本 v1.3，原 v1.2 原样归档 docs/.archive/20270101/docs/testing/rbac/rbac-tr-v1.0.0.md；按本轮真实全量测试（后端 111 suites/716 testcases、前端 95 文件/525 用例）与 BUG-RBAC-004 至 011 全部关闭结果刷新 §1–§8 统计、缺陷、证据与说明；291 条 TC 设计与结果不变 |
