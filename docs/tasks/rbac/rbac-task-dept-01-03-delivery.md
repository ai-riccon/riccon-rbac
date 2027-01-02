---
template_version: v4.0
version: v1.2
title: 根部门并发初始化死锁缺陷修复交付说明
任务包: TASK-DEPT-01-03
变更来源: CR-20270102-006
提交范围: backend/src/main/java/com/riccon/rbac/dept/application/DeptRootService.java、backend/src/test/java/com/riccon/rbac/dept/DeptRootConcurrencyIT.java、.sdlc/plans/TASK-DEPT-01-03.json、.sdlc/evidence/TASK-DEPT-01-03-junit.xml、docs/tasks/rbac/rbac-task-dept-01-03-delivery.md、docs/tasks/rbac/task-list.md、docs/testing/rbac/rbac-bugs.md
---

# 根部门并发初始化死锁缺陷修复交付说明

> 本文档由 Agent 生成，依据：TASK-DEPT-01-03 v1.1（docs/tasks/rbac/rbac-task-dept-01-03-root-concurrency-fix.md）、CR-20270102-006、BUG-RBAC-001、FEAT-DEPT-01 v1.0、TD-RBAC-001 v1.8、API-RBAC-005 v1.1、DB-RBAC-001 v1.10、ADR-0007 v1.3、Java 后端编码规范、测试规范与《文档与知识管理规范》4.3；计划 `.sdlc/plans/TASK-DEPT-01-03.json` 已获用户确认（用户确认 G6 缺陷按 BUG + CR/TDD 合规修复）。

## 1. 改动摘要

- **上游与任务边界**：按 TASK-DEPT-01-03 v1.1、CR-20270102-006 与 BUG-RBAC-001 修复 IF-DEPT-06 根部门并发初始化偶发死锁；本任务直接修改/新增文件仅 `backend/src/main/java/com/riccon/rbac/dept/application/DeptRootService.java` 与 `backend/src/test/java/com/riccon/rbac/dept/DeptRootConcurrencyIT.java`（及本 DELIVERY、task-list、BUG 登记），未修改 HTTP/OpenAPI、DDL、`DeptNodeMapper`、`DeptManagementService`、其他模块或既有测试 `DeptConcurrencyIT.java`；未修改旧 TASK/DELIVERY/历史 JUnit 基线。同一 G6 共享工作区同时包含 TASK-AUDIT-01-03 修复与 G6 活文档回填，跨任务统一 diff 与 G5 --task 机器校验口径见 §3 偏差 5。
- **实现（`DeptRootService.java`）**：
  - 构造器新增 `PlatformTransactionManager` 并创建 `TransactionTemplate`，传播行为固定 `PROPAGATION_REQUIRES_NEW` 并注释原因；每次 `ensureRootDepartment` 尝试在独立短事务中执行「`findRoot` 或插入根部门」，确保死锁/唯一键冲突导致事务回滚后可在新事务重新读取当前已提交状态；对外接口签名 `DeptRootInfo ensureRootDepartment(String rootDeptName)` 不变，Spring 构造器注入调用方 `SystemInitializationService` 无需改动。
  - 保留原有名称解析/校验（`resolveRootName`，非法名称抛出 `BusinessException(COMMON_INVALID_PARAM)`）与 `validateRootInvariant`（`is_root=1` 且 `parent_id=0`）；`DuplicateKeyException` 在事务内按当前读 `lockRootForUpdate` 重查既有根部门并校验不变量后幂等返回 `created=false`。
  - 外层对 `DuplicateKeyException` 与 `PessimisticLockingFailureException`（含 MySQL 并发唯一键插入返回的 `DeadlockLoserDataAccessException`）统一有限重试：最多尝试 5 次（首次 + 最多 4 次重试），每次重试前依次等待 20/40/80/160ms（累计退避上限 300ms）；第 5 次失败直接抛出原异常；名称/不变量等非并发异常不重试；`Thread.sleep` 被中断时恢复中断标志并抛出原异常；类/常量/公开方法及事务边界均有中文注释。
- **新增回归测试（`DeptRootConcurrencyIT.java`，共 5 个 `@Test` 均绑定 `@Tag("AC-DEPT-01-01")`）**：
  - `concurrentEnsureRootAlwaysCreatesSingleRootWithBothCallsSucceed`：继承 `AbstractDeptIntegrationTest`（真实 Testcontainers MySQL 8.4 + Redis 7.4），执行 20 轮「`DELETE FROM dept_node` → 双线程栅栏并发 `deptRootApi.ensureRootDepartment("根部门")`」，每轮断言两次调用均成功、返回同一 `deptId`、`created()` 恰有一次为 true、version 均为 0、未删除 `is_root=1` 行数=1、`dept_node` 总行数=1；失败信息包含轮次与异常。
  - `duplicateKeyRaceReturnsExistingRootIdempotently`：Mockito 仓储模拟并发唯一键冲突后 `lockRootForUpdate` 返回既有根部门，断言返回同一 `deptId`、`created=false`、version=0 且 `insert`/`lockRootForUpdate` 各调用 1 次。
  - `duplicateKeyRetryExhaustionThrowsOriginalAfterFiveAttempts`：模拟 `insert` 持续抛 `DuplicateKeyException` 且 `lockRootForUpdate` 返回空，断言第 5 次尝试后抛出原 `DuplicateKeyException`，`findRoot`/`insert`/`lockRootForUpdate` 各调用 5 次并覆盖 20/40/80/160ms 退避路径。
  - `pessimisticLockRetryExhaustionThrowsOriginalAfterFiveAttempts`：模拟 `insert` 持续抛 `PessimisticLockingFailureException("deadlock")`，断言第 5 次尝试后抛出原异常，`findRoot`/`insert` 各调用 5 次。
  - `interruptedRetryRestoresInterruptFlagAndThrowsOriginal`：预先中断当前线程并模拟首次 `PessimisticLockingFailureException`，断言退避等待立即响应中断、恢复中断标志、抛出原异常且 `insert` 仅调用 1 次，测试结束清除中断标志。
- **TDD 证据**：红阶段运行目标测试真实失败（第 7 轮第二次调用抛出 `DeadlockLoserDataAccessException: Deadlock found when trying to get lock; try restarting transaction`，日志 `.sdlc/evidence/g6/TASK-DEPT-01-03-red-target.log`，退出码 1）；绿阶段目标测试通过（日志 `.sdlc/evidence/g6/TASK-DEPT-01-03-green-target.log`，退出码 0）。
- **全量回归与证据**：`./backend/mvnw -q test`（新增 4 个分支单测后）退出码 0（日志 `.sdlc/evidence/g6/backend-test-after-fix.log`）；`./backend/mvnw -q clean verify` 退出码 0（日志 `.sdlc/evidence/g6/backend-verify-final.log`）；按清理后真实 `backend/target/surefire-reports/TEST-*.xml` 108+1=109 个报告聚合本任务独立 JUnit 证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases、0 failure/error/skipped，其中 `DeptRootConcurrencyIT` 1 suite/5 testcases）；前端回归 `pnpm --dir frontend test` 与 `pnpm --dir frontend build` 均退出码 0（见 audit 任务交付；本次代码未触及前端，回归日志 `.sdlc/evidence/g6/frontend-test-after-fix.log`、`frontend-build-after-fix.log`）。
- **文档与缺陷**：修复后 `docs/testing/rbac/rbac-bugs.md` 中 BUG-RBAC-001 记录回归验证并关闭；G6 阶段已将 10 份 TC 升 v1.1 回填 291/291 通过、task-list 升级为 19 个 TASK 且 173/173 AC 测试通过、追溯矩阵与 `docs/testing/rbac/rbac-tr-v1.0.0.md` 已出具（本次更正确认数字为 109 suites/676 testcases，见 §3 偏差 1）。

### 1.1 改动文件清单（按 Agent 协作与交付规约 4.1）

- 修改生产代码：`backend/src/main/java/com/riccon/rbac/dept/application/DeptRootService.java`。
- 新增/扩展测试：`backend/src/test/java/com/riccon/rbac/dept/DeptRootConcurrencyIT.java`（新增文件，含 1 个 20 轮并发集成用例 + 4 个重试/中断分支单元用例）。
- 计划与证据：`.sdlc/plans/TASK-DEPT-01-03.json`（新增，已确认）、`.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（新增，真实 Surefire 聚合 109 suites/676 testcases）、`.sdlc/evidence/g6/TASK-DEPT-01-03-red-target.log`、`TASK-DEPT-01-03-green-target.log`、`backend-test-after-fix.log`、`backend-verify-final.log`（新增/最终版）；既有失败证据 `backend-verify-failure.log`、`TEST-com.riccon.rbac.dept.DeptConcurrencyIT-failure.xml`、`dept-concurrency-run5-failure.log`、`dept-root-probe.log` 保留。
- 文档：`docs/tasks/rbac/rbac-task-dept-01-03-delivery.md`（新增/整改）、`docs/testing/rbac/rbac-bugs.md`（BUG-RBAC-001 更新）、`docs/tasks/rbac/task-list.md`（新增任务索引/AC 引用并回填 G6）；`.sdlc/active-task.json` 为执行期控制文件，已在交付前清理。
- 未修改：`DeptConcurrencyIT.java`、`DeptInternalApiIT.java`、其他生产/测试代码、`backend/pom.xml`、`frontend/package.json`/锁文件、TASK §3 生成区、门禁/模板/契约、历史 TASK/DELIVERY/JUnit 基线。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 输入边界、上游依据、证据分级、改动清单、禁止事项 | 符合（共享工作区 G5 --task 口径偏差见 §3 偏差 5） | TASK §2 引用已更新为活动基线 TD v1.8/API-RBAC-005 v1.1/DB v1.10/ADR-0007 v1.3，docpack build 生成区 24.2KB（低于 64KB 建议上限）；本任务直接改动文件均在 TASK `write_scope`/`doc_scope` 与计划 `files` 内；未修改模板/契约/门禁/历史基线；红绿与全量证据真实留存 |
| Java 后端编码规范 9.9、11.4、12 章（及 DDD 分层/异常/事务/并发） | 重试有次数/间隔/总耗时上限、并发与事务正确性、可测试性、Javadoc/注释与文件规模 | 部分偏离（新增 9.9 重试与全部新增并发/重试/中断分支均有测试；既有 `resolveRootName` 64 字符非法名称 `BusinessException` 与 `validateRootInvariant` `IllegalStateException` 显式抛出分支未新增直接单测，见 §3 偏差 6/§4；12 章注释已补充类/常量/事务边界/退避，公开方法 Javadoc 尚未逐项列出异常与上限约束，列为非阻断遗留） | `DuplicateKeyException` 与 `PessimisticLockingFailureException` 均在独立 `REQUIRES_NEW` 事务外层统一最多 5 次尝试、20/40/80/160ms 退避（总 300ms）、第 5 次抛出原异常并覆盖中断分支；5 个 `DeptRootConcurrencyIT` 用例覆盖 20 轮并发、唯一键竞争幂等、两类异常重试耗尽与线程中断；SQL 经既有参数化 Mapper，无跨模块表访问或 DDL；未新增名称/不变量校验业务逻辑（沿用基线实现）；`./backend/mvnw -q test`、`clean verify` exit 0 |
| 测试规范 3.1/3.2/3.4/3.5、4–7、9、11 章 | 真实集成环境、断言具体值、缺陷回归用例、红→绿、JUnit 真实性 | 符合（复审整改后） | 红阶段 `DeptRootConcurrencyIT` 真实失败 exit 1 并复现死锁；绿阶段 5 个新用例与 `DeptConcurrencyIT`/`DeptInternalApiIT` 全部通过；全量 Surefire 109 suites/676 testcases、0 failure/error/skipped；JUnit 由清理后真实报告等价聚合，不含已删除探针 `DeptRootProbeIT`，未改写用例 |
| 安全开发规范 3.2/3.4/3.5、9.1/9.2 | 身份与授权边界不变、异常不泄漏内部细节、凭据不入库、数据一致性 | 符合 | 未改任何 HTTP/权限/审计路径，根部门初始化仍仅由受控内部应用接口 `DeptRootApi` 调用；异常语义保持原业务异常/不变量异常/数据库异常，不新增日志输出敏感数据；测试使用随机测试密码与 Testcontainers 隔离库，无真实凭据；未引入新依赖 |
| MySQL 数据库设计规范（按任务上下文） | 既有唯一索引 `uk_dept_node_parent_id_dept_name_delete_token`、事务边界、无新增 DDL | 符合 | 未新增/修改迁移或索引；并发唯一键冲突在独立新事务重试读取已提交根部门，未改变逻辑删除/唯一键语义；集成测试使用真实 MySQL 8.4 验证并发行数与不变量 |
| 上游门禁与上下文 | TASK §2/§3、docpack verify、G4 | 符合 | `docpack verify --task TASK-DEPT-01-03` exit 0（生成区 24.2KB）；§2 引用活动版本；无未关闭开放问题；`stage-check --phase G4 --task TASK-DEPT-01-03` 实测 exit 0（Critic pass 记录 `.sdlc/reviews/53ae5f12ec8d7f51.json`） |
| 编写/构建/测试命令 | TASK §6 与计划 `verification` | 实测通过 | 见 §5：红阶段 exit 1；实现后目标测试、全量 `mvnw test`/`clean verify`、前端 `test`/`build`、聚合脚本、lint/trace 均 exit 0；共享工作区 G5 --task 偏差见 §3 偏差 5 |

## 3. 偏差与处理

1. **JUnit 聚合口径与探针报告清理偏差（`backend/pom.xml` 不在 write_scope）**：原因：`backend/pom.xml` 的 `maven-antrun-plugin` 聚合目标硬编码输出 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`，本任务不得改构建配置；G6 调查阶段创建的临时探针测试已删除源码，但其旧 Surefire 报告 `TEST-com.riccon.rbac.dept.DeptRootProbeIT.xml`（15:49 遗留）仍留在 `backend/target/surefire-reports`，导致较早一次聚合误包含该探针成为 110 suites/673 testcases；处理：补充 4 个分支单测后执行 `.\backend\mvnw.cmd -q clean verify` 与 `.\backend\mvnw.cmd -q test` 重新生成干净 Surefire 报告（109 个 XML，无 Probe），再对同一最终代码版本执行定向绿阶段复跑 `-Dtest=DeptRootConcurrencyIT,DeptConcurrencyIT,DeptInternalApiIT test` 验证 5 个新用例（该复跑覆盖同目录 3 个测试类报告，均为通过），每次 Maven 执行后 `git restore -- .sdlc/evidence/TASK-AUTH-01-01-junit.xml` 恢复历史证据基线，最后从当前 109 个真实报告等价聚合 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases、0 failure/error/skipped；3 个 testsuite 来自最终定向复跑、其余来自最终全量 test/clean verify，全部属于同一最终代码版本且通过）；验证：JUnit 解析 109 suites/676 testcases/0 失败，`lint --junit`/`trace` 通过，TR/BUG/task-list/CR 数字同步更正；回滚：删除本任务 XML 后重新执行干净测试聚合，历史证据以 git 基线为准。
2. **重试上限与分支覆盖精确化**：原因：首轮 DELIVERY Critic 指出「最多重试 5 次（20/40/80/160ms）」缺总耗时上限且外层 `DuplicateKeyException` 重试无退避、重试耗尽/中断等分支缺少测试、注释不足；处理：外层异常统一为 `DuplicateKeyException | PessimisticLockingFailureException`，最多尝试 5 次（首次 + 最多 4 次重试），每次重试前 20/40/80/160ms 递增退避（总 300ms），第 5 次抛出原异常；移除不可达事务空结果分支；补充 4 个 Mockito 单元测试覆盖唯一键竞争幂等、两类异常重试耗尽、线程中断恢复；补充类/常量/方法/事务边界注释；同步计划/交付表述；验证：5 个 `DeptRootConcurrencyIT` 用例与全量 676 testcases 通过；回滚：不适用（缺陷修复与测试补强）。
3. **构造器新增 `PlatformTransactionManager` 依赖**：原因：`@Transactional` 单事务无法在死锁回滚后重试，需要 `TransactionTemplate(PROPAGATION_REQUIRES_NEW)` 让每次尝试独立事务；处理：仅调整 Spring 构造器注入签名，未改动对外方法签名或调用方代码；`SystemInitializationService.initialize` 外层事务内调用根部门确保时，根部门作为幂等引导数据在独立短事务提交，失败时原异常仍向上抛出；影响：若外层事务后续回滚，已提交的根部门初始化记录保留（幂等引导语义，符合 GBR-06 系统初始化需存在根部门）；验证：`SystemInitializationService` 相关全量测试与 `DeptInternalApiIT`/`DeptConcurrencyIT` 全部通过；回滚：恢复原 `@Transactional` 实现（会重新引入 BUG-RBAC-001，不推荐）。
4. **TASK §2 引用与上下文体积整改**：原因：首轮 Critic 指出原 TASK §2 引用已归档旧版本（TD v2/v1.7、API-005 v1.0、DB v4/v1.9）且生成区 89.3KB 超 64KB；处理：更新为活动基线 TD-RBAC-001 v1.8、API-RBAC-005 v1.1、DB-RBAC-001 v1.10、ADR-0007 v1.3，收窄需读章节并移除与后端修复无关的 UIUX 引用，docpack build 重新生成 §3（24.2KB，校验值自动刷新），并在 doc_scope 补充 `docs/testing/rbac/rbac-bugs.md`；同步 task-list 将 TASK-AUDIT-01-03 调整为执行顺序 14 串行消除共享 doc_scope 重叠；验证：`docpack verify` exit 0、`trace` exit 0；回滚：不适用。
5. **共享 G6 工作区 G5 --task 机器校验偏差（非本任务越界）**：原因：本会话在单一共享工作区同时完成 TASK-DEPT-01-03、TASK-AUDIT-01-03、CR-20270102-006/007、10 份 TC v1.1、TR/BUG/task-list/矩阵回填，`delivery_evidence.changed_files` 记录工作区全部改动；`stage-check --phase G5 --task TASK-DEPT-01-03` 的机器 scope/plan 校验将同工作区其他任务与 G6 活文档改动计入，报告 `TASK-SCOPE-DIFF`/`TASK-PLAN-MISMATCH`（实测退出码 1）；处理：本任务直接代码/测试/计划/证据改动严格限定在 TASK `write_scope`/`doc_scope`/计划清单（仅 `DeptRootService.java`、`DeptRootConcurrencyIT.java`、计划、独立 JUnit、DELIVERY、BUG 与 task-list），未修改其他生产代码；同工作区 5 个前端代码文件 `frontend/src/views/audit/OperationAuditFilter.vue`、`frontend/src/views/audit/LoginAuditFilter.vue`、`frontend/src/views/audit/OperationAuditDetailDrawer.vue`、`frontend/src/views/audit/LoginAuditDetailDrawer.vue`、`frontend/tests/unit/audit/AuditAccessibilityFix.spec.ts` 归属 TASK-AUDIT-01-03 写域/计划（其 DELIVERY 已单独审查），其余 G6 文档为活文档回填；跨任务文件归属由 TASK-AUDIT-01-03 DELIVERY、CR-006/007 与各自审查记录分摊；验证：`stage-check --phase G4 --task TASK-DEPT-01-03` exit 0，独立 Critic 对当前 DELIVERY 与证据哈希复核，G5 阶段总体门禁以所有 DELIVERY 审查通过后的实际输出为准；回滚：不适用（共享工作区验证口径说明，不改变代码/证据边界）。
6. **既有校验分支直接单测缺口（非阻断）**：原因：`DeptRootService` 的 `resolveRootName`（名称 >64 字符抛 `BusinessException(COMMON_INVALID_PARAM)`）与 `validateRootInvariant`（非根或 `parent_id!=0` 抛 `IllegalStateException`）属于 TASK-DEPT-01-01 既有实现校验，本任务未修改其业务逻辑且未为其新增直接单元测试；处理：在 §2 Java 后端编码规范 11.4/12 章结论如实标为「部分偏离」，不宣称全部显式分支均有本次单测；新增代码的并发/唯一键/重试耗尽/线程中断分支已由 4 个 Mockito 单测 + 20 轮并发集成用例覆盖，既有校验由全量 `DeptInternalApiIT`/`DeptConcurrencyIT`/`DeptApiIT` 行为测试覆盖；影响：上述两个显式异常分支缺少服务级直接断言，属非阻断测试覆盖遗留，已登记 §4；验证：全量 109 suites/676 testcases 通过、`DeptRootConcurrencyIT` 5 用例通过；回滚：不适用（仅交付说明如实标注偏差与遗留）。

## 4. 遗留清单

- **未执行验证**：性能压测与 MySQL `EXPLAIN`（TP 性能用例）、独立渗透测试、人工读屏软件验证、跨浏览器矩阵未执行；前端真实浏览器 axe/键盘检查与 E2E 已在 G6 由同批工作完成（见 `docs/tasks/rbac/rbac-task-audit-01-03-delivery.md`），本任务仅做前端全量回归；这些未执行项在 `docs/testing/rbac/rbac-tr-v1.0.0.md` §6 如实列为未验证与风险，不写成通过。
- **后续阶段**：G6 已回填 10 份 TC（291/291 通过）、task-list（173/173 AC 测试通过、19 个 TASK）、追溯矩阵、BUG 登记与 TR-RBAC-v1.0.0；剩余为 G7 发布准备阶段（按 TR 准出建议先补齐性能/EXPLAIN/渗透/人工读屏等专项，不推送、不部署）。
- **验证边界**：`DeptRootConcurrencyIT` 的 20 轮并发与 4 个分支单测在本地 Testcontainers MySQL 8.4/受控 Mockito 环境验证死锁重试语义与边界；极端数据库长时间不可用或锁等待超过 5 次尝试/300ms 退避窗口时仍按原异常失败，不做无限重试。前端 `pnpm --dir frontend test`/`build` 仅作为跨端回归，不替代前端 axe/E2E 证据。
- **非阻断测试覆盖遗留（对应 §3 偏差 6）**：`resolveRootName` 64 字符上限/非法名称 `BusinessException` 与 `validateRootInvariant` `IllegalStateException` 两个既有显式异常分支未新增服务级直接单测；公开方法 Javadoc 尚未逐项列出异常类型、返回值非空与名称上限约束、常量注释未标明来源（沿用既有业务约束）。后续迭代补充直接断言与 Javadoc 后可关闭，不影响本次并发死锁缺陷修复验收。

## 5. 验证记录

> 以下命令均在仓库根目录实际执行，退出码为真实退出码；红阶段日志与全量最终日志归档于 `.sdlc/evidence/g6/`。JUnit XML 来自 `mvnw clean verify`/`test` 后真实 Surefire 报告等价聚合（109 suites/676 testcases，0 failure/error/skipped，不含已删除探针），未修改 `backend/pom.xml` 与历史 `TASK-AUTH-01-01-junit.xml` 证据。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack verify --task TASK-DEPT-01-03` | 0 | 生成区 24.2KB / 总计 34KB，低于 64KB 建议上限；§2 引用活动基线 TD v1.8/API-RBAC-005 v1.1/DB v1.10/ADR-0007 v1.3；coverage.complete=true |
| 2 | `./backend/mvnw -q -Dtest=DeptRootConcurrencyIT test`（红阶段） | 1 | 新增测试先失败：第 7 轮第二次调用抛出 `DeadlockLoserDataAccessException: Deadlock found when trying to get lock; try restarting transaction`（`DeptNodeMapper.insert`），复现 BUG-RBAC-001；日志 `.sdlc/evidence/g6/TASK-DEPT-01-03-red-target.log` |
| 3 | `./backend/mvnw -q -Dtest=DeptRootConcurrencyIT,DeptConcurrencyIT,DeptInternalApiIT test`（绿阶段最终） | 0 | 修复后 5 个 `DeptRootConcurrencyIT` 用例（20 轮并发 + 4 个重试/中断分支单测）与既有并发/内部接口用例全部通过；日志 `.sdlc/evidence/g6/TASK-DEPT-01-03-green-target.log` |
| 4 | `./backend/mvnw -q test`（最终） | 0 | 全量后端单元/集成/契约/ArchUnit 测试通过：109 suites/676 testcases、0 failure/error/skipped；日志 `.sdlc/evidence/g6/backend-test-after-fix.log` |
| 5 | `./backend/mvnw -q clean verify`（最终） | 0 | 清理 target 后完整构建、测试与打包通过，Surefire 109 suites/676 testcases；日志 `.sdlc/evidence/g6/backend-verify-final.log`；`git restore` 恢复历史 `TASK-AUTH-01-01-junit.xml` |
| 6 | `node .sdlc/review-packs/tools/aggregate-surefire.cjs .sdlc/evidence/TASK-DEPT-01-03-junit.xml`（临时聚合脚本） | 0 | 从真实 Surefire 报告聚合：109 suites、676 testcases、0 failures、0 errors、0 skipped；证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml` |
| 7 | `pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-AUDIT-01-03-junit.xml`（跨端回归） | 0 | 94 个测试文件、513 个用例通过；日志 `.sdlc/evidence/g6/frontend-test-after-fix.log` |
| 8 | `pnpm --dir frontend build`（跨端回归） | 0 | `vue-tsc --noEmit` 与 Vite 生产构建通过；日志 `.sdlc/evidence/g6/frontend-build-after-fix.log` |
| 9 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/rbac-task-dept-01-03-delivery.md --junit .sdlc/evidence/TASK-DEPT-01-03-junit.xml` | 0 | DELIVERY 与 JUnit 证据结构校验零 error（实测） |
| 10 | `node docs/00-governance/scripts/sdlc-gate.cjs trace --repo-root . --junit .sdlc/evidence` | 0 | 291 条 TC 自动化标识在真实 JUnit 中匹配通过，173 条 AC 覆盖、0 findings |
| 11 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G4 --task TASK-DEPT-01-03` | 0 | findings=0；Critic 审查记录 `.sdlc/reviews/53ae5f12ec8d7f51.json` 通过 |
| 12 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-DEPT-01-03` | 共享工作区实测 1（见 §3 偏差 5） | 机器 scope 校验将同工作区 TASK-AUDIT-01-03/G6 活文档 diff 计入导致跨任务 TASK-SCOPE-DIFF；本任务直接改动均在写域/计划内；G5 阶段总体门禁以所有 DELIVERY 独立 Critic pass 记录提交后实际输出为准，不预填通过结论 |

- **JUnit 证据**：`.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（真实 Surefire 报告等价聚合，实测；109 suites、676 testcases、0 failure/error/skipped；含 `DeptRootConcurrencyIT` 5 个用例及全量回归；已剔除旧探针报告）。
- **红绿与最终日志**：`.sdlc/evidence/g6/TASK-DEPT-01-03-red-target.log`（exit 1）、`TASK-DEPT-01-03-green-target.log`（exit 0）、`backend-test-after-fix.log`、`backend-verify-final.log`（实测最终版）。
- **失败复现证据**：`.sdlc/evidence/g6/backend-verify-failure.log`、`TEST-com.riccon.rbac.dept.DeptConcurrencyIT-failure.xml`、`dept-concurrency-run5-failure.log`、`dept-root-probe.log`（保留）。
- **代码与计划证据哈希**：由 `review pack --file docs/tasks/rbac/rbac-task-dept-01-03-delivery.md` 对当前代码/测试/计划/JUnit 与变更文件集合计算并写入独立 Critic 报告 `evidence_hash`，`review submit` 绑定至 `.sdlc/reviews/` 下以哈希命名的审查记录 JSON；审查后修改代码/测试/计划/JUnit 将使证据失效并须重新 pack/submit。
- **独立 Critic 记录**：由只读全新上下文 Critic 子会话按 `contracts/review/review.json` 输出 `critic-report/v1`（真实隔离 `critic_session`、`standards_checked`、`verification_runs`、`evidence_hash`），由 `review submit` 写入 `.sdlc/reviews/`；未预填通过结论。
- **证据等级说明**：第 1–11 项为实测（红阶段失败与共享工作区 G5 --task 退出码 1 如实列明）；独立 Critic 与 G5 阶段总体结果以实际提交记录为准；性能压测/EXPLAIN/渗透测试/人工读屏/跨浏览器未执行，已在 §4 标注未验证。

## 6. Agent 参与情况

- 本任务计划、实现、回归测试、JUnit 聚合、DELIVERY、BUG 更新与门禁/审查流程均由 Agent 按 TASK-DEPT-01-03 v1.1、CR-20270102-006、适用规范及 `sdlc-implement`/`sdlc-test-driven-development` 技能生成；编码前创建计划并获用户确认（用户确认按 BUG+CR/TDD 合规修复），写 `.sdlc/active-task.json` 并在完成后清理；实现严格遵守 write_scope/doc_scope，红阶段先写并实跑失败测试，绿阶段最小实现后全量回归，未伪造执行结果或证据。
- 首轮 CR/TASK Critic 阻断已整改（活动基线引用/上下文体积/doc_scope/重试语义），DELIVERY 首轮 Critic 新增阻断已整改：剔除已删除探针的旧 Surefire 报告并以 `mvnw clean verify` 重建真实 109 suites/676 testcases JUnit、补充 4 个重试/中断分支单测、为外层 `DuplicateKeyException` 重试统一递增退避、补充代码注释、更新 task-list/TR/数字口径与共享工作区 G5 --task 说明；复检使用全新只读子会话，不修改旧 TASK/DELIVERY/JUnit 基线。
- 人工输入：用户确认实现计划与缺陷修复路径，要求真实执行、未执行不写成通过、不推送、完成后清理临时工具链接与后台进程；业务口径与契约均来自已评审上游文档、现有代码与 TASK v1.1，Agent 未自行新增或修改业务规则、接口契约、表结构、AC/FR/TC；未修改 TASK §3 生成区、门禁脚本、模板、契约、历史证据基线或 `backend/pom.xml`/`frontend/package.json`/锁文件；未越界修改其他 TASK 写域。
- 复核方式：机器门禁（docpack verify、lint DELIVERY、trace、stage-check G4/G5）与独立只读 Critic 子会话审查（新上下文只读 review pack，报告保存于 `.sdlc/review-packs/` 并由 `review submit` 记录到 `.sdlc/reviews/`）；未复用历史 Critic 会话上下文，未以自检冒充独立审查。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始交付说明：记录 TASK-DEPT-01-03 修复 BUG-RBAC-001 的 TDD 红/绿、REQUIRES_NEW 事务与死锁重试实现、20 轮并发回归、Surefire 聚合 JUnit、偏差/遗留与验证记录 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应 DELIVERY 首轮独立 Critic：执行 `mvnw clean verify` 剔除已删除探针旧报告并补充 4 个重试/中断分支单测，JUnit 更正为 109 suites/676 testcases；外层 `DuplicateKeyException`/`PessimisticLockingFailureException` 统一有限退避重试；补齐类/常量/方法/事务边界注释；同步 task-list/TR/G6 状态、补充共享工作区 G5 --task 偏差说明与最终验证记录 |
| v1.2 | 2027-01-02 | Agent（用户确认） | 响应 DELIVERY 第二轮独立 Critic：将 Java 后端编码规范 11.4/12 章结论如实改为「部分偏离」并登记既有 64 字符名称/根部门不变量显式异常分支的直接单测缺口与 Javadoc 约束（§3 偏差 6/§4 遗留）；更正 §3 偏差 1 旧探针聚合数字为 110 suites/673 与最终 109 suites/676 并说明 3 个 testsuite 来自最终定向复跑；在偏差 5 显式登记同工作区 5 个前端文件路径；固定最终 `./backend/mvnw -q clean verify`/`-q test` 与 `DeptRootConcurrencyIT` 5 用例证据 |
