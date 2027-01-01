---
template_version: v4.0
version: v1.0
title: 菜单删除角色授权清理与联动实现交付说明
任务包: TASK-MENU-01-02
提交范围: backend/src/main/java/com/riccon/rbac/menu/application/MenuManagementService.java、backend/src/main/java/com/riccon/rbac/role/api/RoleMenuCleanupService.java、backend/src/main/java/com/riccon/rbac/role/application/RoleMenuCleanupServiceImpl.java、backend/src/main/java/com/riccon/rbac/role/domain/RoleRepository.java、backend/src/main/java/com/riccon/rbac/role/infra/RoleMapper.java、backend/src/main/java/com/riccon/rbac/role/infra/RolePermissionMapper.java、backend/src/main/java/com/riccon/rbac/role/infra/RoleRepositoryImpl.java、backend/src/test/java/com/riccon/rbac/menu/AbstractMenuIntegrationTest.java、backend/src/test/java/com/riccon/rbac/menu/MenuApiIT.java、backend/src/test/java/com/riccon/rbac/menu/MenuDeleteRoleCleanupIT.java、backend/src/test/java/com/riccon/rbac/role/RoleMenuCleanupServiceIT.java、docs/tasks/rbac/rbac-task-menu-01-02-delivery.md、docs/tasks/rbac/task-list.md
---

# 菜单删除角色授权清理与联动实现交付说明

> 本文档由 Agent 生成，依据：TASK-MENU-01-02 v1.3（docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup-revised.md，CR-20270101-003 替代版本）、FEAT-MENU-01 v1.0、MOD-MENU v1.0、TD-RBAC-001 v1.7 §4/§5/§6/§7、ADR-0005 v1.0、ADR-0007 v1.3、API-RBAC-004 v1.0/v1.1 §1-3、API-RBAC-003 v1.1 §1、DB-RBAC-001 v1.9/v1.10 §2-4/§6/§8、UIUX-RBAC-001 v1.4 §1-5 及适用 Java 后端、前端、接口、数据库、安全与测试规范。

## 1. 改动摘要

- **MOD-ROLE IF-ROLE-15 公开应用接口（CR-20270101-003 写域扩展）**：新增 `role/api/RoleMenuCleanupService.java`（`cleanupMenuRoleAssignments(long menuId)` 公开契约）与 `role/application/RoleMenuCleanupServiceImpl.java`（`@Transactional` 加入调用方本地事务，按 Clock 截断毫秒时间调用仓储）；扩展 `role/domain/RoleRepository.java` 与 `role/infra/RoleRepositoryImpl.java`（`cleanupRoleMenusByMenuId` 查询受影响角色、逻辑删除 `role_menu`、去重分批递增角色版本并返回受影响角色数，每批不超过 500）；扩展 `role/infra/RolePermissionMapper.java`（`selectActiveRoleIdsByMenuId` 通过 `role_menu` 与 `role_info` 关联查询未删除受影响角色并去重，`logicalDeleteRoleMenusByMenuId` 写入 `is_deleted=1`、`delete_token=id`、`version=version+1`、`update_time`）与 `role/infra/RoleMapper.java`（`incrementVersionByIds` 对 `role_info WHERE is_deleted=0 AND id IN (...)` 批量 `version=version+1` 并更新 `update_time`）。全部 SQL 参数化、显式列名，无 `SELECT *`/LIKE/函数，不访问 MOD-ROLE 之外的数据表，不新增 DDL，不缓存授权结果。
- **MOD-MENU 删除联动与审计**：`MenuManagementService.deleteMenu` 在同一本地事务经 `RoleMenuCleanupService` 公开接口调用 IF-ROLE-15（依赖仅 `role/api`，不直接读写 `role_menu`/`role_info`），按返回结果写入删除审计 `changeAfter` 的 `affectedRoleCount` 并返回 `DeleteMenuResult.affectedRoleCount`；保留存在子节点 140010 拒绝、无权限 100003、乐观锁 100005、幂等键重放与同键异参 100006、失败审计独立事务重试语义；IF-ROLE-15 失败（测试以受影响角色版本溢出触发数据库异常）时菜单节点逻辑删除与角色授权清理整体回滚，失败审计记录 `result_status=2`。
- **前端 P05 删除交互核对**：未修改前端生产代码；现有 `frontend/src/views/menu/**`、`api/menu.ts`、`stores/menu.ts`（TASK-MENU-01-01 交付）已实现删除二次确认、存在子节点禁用与原因提示、删除成功按响应 `affectedRoleCount` 提示「已删除菜单节点「{menuName}」，同步清理 {affectedRoleCount} 个角色的授权。」、C-G-11 重放提示、删除后重新加载菜单树与 100002 跳转；本轮以现有 Vitest 页面/操作/store/API 用例回归验证，未引入前端授权缓存（全局权限/导航刷新入口交接见 §3 偏差 2）。
- **自动化测试**：在 `MenuApiIT` 增加 `deleteButtonRemovesRoleAssignmentsAndAuditsAffectedTwo`（TC-MENU-01-015，`@Tag("AC-MENU-01-10")`）；新增 `MenuDeleteRoleCleanupIT` 4 个集成用例（子节点 140010 保留、删除幂等重放不重复清理/版本不重复递增、无权限 100003 不改数据、IF-ROLE-15 失败回滚且记录失败审计）；新增 `RoleMenuCleanupServiceIT` 5 个集成用例（两角色授权逻辑删除与版本递增/保留其他菜单授权/重复调用返回 0、无授权返回 0、非正菜单标识返回 0、501 个受影响角色跨 500 分批边界全部递增版本并正确计数、调用方事务抛出异常时 IF-ROLE-15 授权清理与版本递增整体回滚不提交）；`AbstractMenuIntegrationTest` 增加登录指定角色与查询/更新辅助方法。后端最终真实执行 59 suites / 339 testcases，0 failure/error/skipped；前端 `pnpm --dir frontend test` 42 文件 / 266 用例通过。

## 2. 逐章自检结果

| 核对项 | 适用条款/映射 | 结论 | 实际命令/证据 |
| --- | --- | --- | --- |
| Agent 协作与交付规约 2–4 章及附录 B | 输入边界、上游依据、证据分级、改动清单、禁止事项 | 符合 | 按 CR-20270101-003 与 TASK v1.3 实施，计划 `.sdlc/plans/TASK-MENU-01-02.json` 经用户确认后写入 `.sdlc/active-task.json`；实际改动均在计划文件与 write_scope/doc_scope 内，未修改平台/审计/构建配置/前端/模板/契约/门禁/TASK §3；未伪造测试或证据 |
| Java 后端编码规范 2、4–12 章 | DDD 分层、依赖方向、命名、幂等、并发、事务边界、异常、注释、单元测试与文件规模 | 符合 | `role/api` 仅接口；`role/application` 仅依赖 domain 仓储与 `role/api`；`role/infra` 实现 domain 仓储不含业务判断；`menu` 仅依赖 `role/api` 公开接口；集成与分层测试通过。文件行数核对：`MenuManagementService.java` 492 行、`MenuApiIT.java` 500 行、`MenuDeleteRoleCleanupIT.java` 182 行、`RoleMenuCleanupServiceIT.java` 144 行、其余新增/修改 Java 文件均 ≤500 行；新增方法均 ≤80 行；`./backend/mvnw -q test` 与 `verify` 退出码 0 |
| 前端编码规范 2–13 章（仅验证既有 P05 实现） | 目录命名、组件职责、状态、API 调用、错误处理、可访问性、组件测试 | 符合（无前端生产代码变更） | 本轮未修改 `frontend/**`；现有 P05 删除确认/子节点禁用/`affectedRoleCount` 结果与重放提示/菜单树重载已有测试覆盖；`pnpm --dir frontend test` 退出码 0（42 文件 266 用例）；`pnpm --dir frontend build` 退出码 0（vue-tsc --noEmit + Vite） |
| 安全开发规范 2.1/2.2/2.3、3.2、4.1/4.4、5.1、9.1/9.2 | 认证授权默认拒绝、身份来自认证上下文、审计、数据与凭据保护、Agent 约束 | 符合（渗透测试未执行见 §4） | 删除接口继续受 `@RequiresPermission("sys:menu:delete")` 保护，未认证/无权限返回 401/100003 且 data=null；操作人身份仅取 `AuthContext`；IF-ROLE-15 仅接收菜单标识与系统 Clock，不信任外部请求参数；SQL 全部 `#{}` 参数绑定、显式列名、无凭据/敏感数据写入日志或响应；未新增依赖或修改锁文件 |
| 测试规范 3.1–3.5、4–7、11 章 | 分层测试、独立数据、真实 JUnit 证据、断言具体值、TDD 红绿、Agent 约束 | 符合 | TDD 红阶段过程摘要（未单独归档红阶段命令原始日志）：`./backend/mvnw -q test` 退出码 1、3 failures（TC-015 affectedRoleCount 期望 2 实际 0、重放用例 affectedRoleCount 期望 1 实际 0、回滚用例 HTTP 状态期望 500 实际 200）；新增 `RoleMenuCleanupServiceIT` 后红灯因缺少 `RoleMenuCleanupService` testCompile 失败退出码 1；实现后 `./backend/mvnw -q test` 与 `verify` 退出码 0（59 suites/339 testcases，0 failure/error/skipped）；JUnit XML 来自真实 Surefire 报告聚合；断言具体状态码、业务码、版本、行状态、审计 JSON 字段；未执行性能/端到端/渗透见 §4 |
| MySQL 数据库设计规范 2–9 章（任务上下文引用） | 复用既有表/索引无 DDL；参数化 SQL、显式列名、逻辑删除 `delete_token=id`、版本递增与批量分片 | 符合 | 未修改迁移脚本/DDL；`RolePermissionMapper` 与 `RoleMapper` 全部 `#{}` 参数绑定且显式列名；`role_menu` 逻辑删除写 `is_deleted=1, delete_token=id, version=version+1, update_time`；受影响角色按 `role_info.is_deleted=0` 关联去重，`role_info.version` 按批 ≤500 递增；测试验证未关联角色版本不变、其他菜单授权保留、失败整体回滚 |
| API 设计规范 2–6 章 | 统一信封、camelCase、错误码、幂等重放、乐观锁、权限与接口契约 | 符合 | 删除接口响应继续为 `code/message/data/traceId` 且成功返回 `data.affectedRoleCount` 整数；140010/100003/100005/100006 语义保持；幂等快照白名单 `affectedRoleCount` 重放不重复清理与版本递增；无新增/修改 HTTP 路径、OpenAPI 或错误码；`MenuApiIT` 契约相关原有用例与 TC-015 通过 |
| UI/UX 规范 6–9 章（P05 既有实现验证） | 删除确认框、子节点禁用原因、成功/重放提示与刷新 | 符合（真实浏览器/axe 未执行见 §4） | 既有 `MenuConfirmDialog.vue` 按钮/菜单确认文案与「删除菜单节点」确认、`MenuTreeTable.vue` 子节点删除禁用与原因、`useMenuManagement.ts` 成功文案使用响应 `affectedRoleCount` 并在删除后 `loadTree`；`MenuManagementPage.spec.ts`/`MenuManagementActions.spec.ts`/`menuStore.spec.ts` 回归通过 |
| 上游门禁与上下文 | TASK §2/§3、G3/G4、开放问题、docpack verify | 符合 | CR-20270101-003 与 TASK-MENU-01-02 v1.3 经独立 Critic 通过并写入 `.sdlc/reviews/d87f2dade593451e.json`、`.sdlc/reviews/f42973c3f3e9104f.json`；`docpack verify --task TASK-MENU-01-02` 退出码 0（生成区 100.2KB 超 64KB 软预算告警按 TASK §7/task-list 登记）；无未关闭开放问题 |
| 编写/构建/测试命令 | TASK §6 与计划 `verification` | 实测 | 见 §5；后端 test/verify、前端 test/build 均真实执行退出码 0；trace 测试用例文件按分工保留 TASK-MENU-01-03 的 2 条缺失项退出码 1，已如实登记；G5 由独立 Critic 提交后门禁校验 |

## 3. 偏差与处理

1. **JUnit 证据聚合与历史证据保护（backend/pom.xml 写域边界）**：原因：`backend/pom.xml` 不在 TASK-MENU-01-02 `write_scope`，其 `maven-antrun-plugin` 聚合目标硬编码为 `.sdlc/evidence/TASK-AUTH-01-01-junit.xml`，且每次 `test/verify` 会覆盖该历史证据；处理：未修改 `pom.xml`，先执行 `./backend/mvnw -q test` 与 `./backend/mvnw -q verify`，再以等价 Antrun 逻辑（去除每个 `TEST-*.xml` XML 声明后以 testsuites 根元素包裹拼接）从真实 `backend/target/surefire-reports/TEST-*.xml` 生成 `.sdlc/evidence/TASK-MENU-01-02-junit.xml`（59 suites / 339 testcases / 0 failure/error/skipped），并使用 `git restore .sdlc/evidence/TASK-AUTH-01-01-junit.xml` 恢复历史证据基线；影响：仅证据聚合位置与生成方式不同，全部 testcase 来自真实 Surefire 执行结果，未虚构/改写；验证：`lint --path docs/tasks/rbac/rbac-task-menu-01-02-delivery.md --junit .sdlc/evidence/TASK-MENU-01-02-junit.xml` 退出码 0，`MenuApiIT#deleteButtonRemovesRoleAssignmentsAndAuditsAffectedTwo` 与新增测试均为 JUnit 中真实 testcase；回滚方式：删除本任务 XML 后重新运行测试聚合，历史证据以 git 基线为准。
2. **前端 P05 复用既有 TASK-MENU-01-01 实现及全局权限/导航刷新交接**：原因：本任务 `write_scope` 含 `frontend/src/views/menu/**`、`api/menu.ts`、`stores/menu.ts`、`frontend/tests/unit/menu/**`，不含 `frontend/src/layout/**`、`frontend/src/router/index.ts`、`frontend/src/stores/authz.ts`；现有 P05 删除确认、子节点禁用、`affectedRoleCount` 结果提示、重放提示、删除后 `store.loadTree()` 已满足本任务前端验收，前端无授权缓存；处理：未修改前端生产代码（避免无关改动），以现有 42 文件 266 用例回归验证 P05 删除交互与结果提示；删除后的全局权限/导航状态刷新及 P05 路由全局挂载由后续 **TASK-ROLE-02-02** 与 **TASK-MENU-01-03** 在各自写域接入（不缓存授权、按权限接口最新结果刷新）；影响：当前 P05 仅重载菜单树，全局导航/按钮权限刷新依赖后续任务接线；验证：`pnpm --dir frontend test` 与 `pnpm --dir frontend build` 退出码 0；回滚方式：无新增前端代码，无需回滚。
3. **计划文件清单与实际改动一致性**：实际改动均在 `.sdlc/plans/TASK-MENU-01-02.json` 的 `files` 与 TASK v1.3 `write_scope`/`doc_scope` 内；计划步骤 2 要求的 `RoleMenuCleanupServiceIT` 批量边界与事务内行为已通过 501 个受影响角色跨 500 分批用例与调用方事务回滚用例落实；计划中的 `frontend/src/views/menu/useMenuManagement.ts`、`frontend/src/api/menu.ts`、`frontend/src/stores/menu.ts`、`frontend/tests/unit/menu/MenuManagementActions.spec.ts`、`frontend/tests/unit/menu/MenuManagementPage.spec.ts` 与 `MenuDeleteService.java` 经核对无需改动（未产生文件改动，非计划外新增）；无计划外文件；未修改 `backend/pom.xml`、`platform/**`、`audit/**`、`frontend/**`、`contracts/**`、模板、门禁脚本与 TASK §3 生成区。
4. **上下文生成区超 64KB 软预算**：TASK-MENU-01-02 v1.3 生成区实测 100.2KB（主要来源 UIUX-RBAC-001 46.5KB、DB-RBAC-001 17.7KB、TD-RBAC-001 14.0KB、ADR-0007 6.8KB），按 TASK §7 与 task-list `DIFF-TASKLIST-001` 登记；保留全部必需上游上下文与覆盖，不删引用、不降覆盖，`docpack verify` 退出码 0 且 `TASK-CONTEXT-INCOMPLETE`/`TASK-SLICE-SET-MATCH` 清零。

## 4. 遗留清单

- **非本任务测试范围**：`docs/testing/rbac/menu-feat-01-test-cases.md` 中 TC-MENU-01-012、TC-MENU-01-013（AC-MENU-01-07/08）归属 TASK-MENU-01-03 未实现，`trace --path ... --junit .sdlc/evidence/TASK-MENU-01-02-junit.xml` 实测退出码 1 且仅这两项缺失（本任务 TC-MENU-01-015 已存在且通过）；待 TASK-MENU-01-03 交付后全特性 trace 收敛。
- **前端共享集成（见 §3 偏差 2）**：P05 路由未在 `frontend/src/router/index.ts` 全局挂载；删除后的全局权限集合/导航状态刷新与按钮权限显示由 TASK-ROLE-02-02 与 TASK-MENU-01-03 接线，当前前端无授权缓存；不影响本轮后端接口与既有 P05 删除交互验收。
- **未执行验证**：性能压测（1,000 菜单节点/50 并发查询菜单树平均响应≤2 秒、失败率<1%；权限校验/角色授权清理压测）、Playwright 端到端用例、真实浏览器键盘走查与 axe/读屏可访问性人工验证未执行（`allowed_commands` 仅包含 Maven 与 pnpm 测试构建命令）；标注为未验证，留待 G6 与性能/上线前验证关闭。
- **渗透测试未执行（安全开发规范 6.3 遗留）**：责任阶段与角色为 G6 测试执行阶段由安全测试负责人/项目负责人组织独立渗透测试（覆盖菜单删除越权、角色授权清理绕过、输入注入与并发/幂等绕过）；关闭条件：取得渗透测试报告、发现缺陷登记 BUG 并修复回归关闭、安全评审确认归档；在此之前保持未执行/未验证，不作为上线放行依据。
- **上游基线版本映射**：TASK-MENU-01-02 v1.3 §2 引用 API-RBAC-004 v1.0 路径在当前仓库已按 CR-20270101-001 归档，活动版本为 `docs/design/rbac/rbac-api-004-menu-revised.md`/`.openapi.yaml`（v1.1，契约语义不变）；本任务未修改 TASK 引用区与上游文档，接口行为与既有 `Api004MenuContractTest` 通过，版本映射沿用既有偏差说明。

## 5. 验证记录

> 以下除第 10 项外均在本轮最终代码状态实际执行，退出码为真实退出码；第 10 项在独立 Critic 审查通过并 `review submit` 后由门禁实际执行，本表不预填通过结果。JUnit XML 来自真实 Surefire 报告聚合：59 suites / 339 testcases，0 failure/error/skipped。

| 序号 | 命令 | 退出码 | 结果摘要与证据 |
| --- | --- | --- | --- |
| 1 | `node docs/00-governance/scripts/sdlc-gate.cjs docpack verify --task TASK-MENU-01-02` | 0 | ok=true tasks=1；`TASK-CONTEXT-INCOMPLETE`/`TASK-SLICE-SET-MATCH` 清零；生成区 100.2KB 软预算告警已登记 |
| 2 | `./backend/mvnw -q test` | 0 | 59 suites / 339 testcases 全部通过；含新增/修改 `MenuApiIT`（26 用例，含 TC-015）、`MenuDeleteRoleCleanupIT`（4 用例）、`RoleMenuCleanupServiceIT`（5 用例，含 501 角色跨批与调用方事务回滚）；红阶段过程摘要（未单独归档原始日志）：同名命令退出码 1（3 failures：TC-015 affectedRoleCount、重放 affectedRoleCount、回滚期望状态）与新增接口测试 testCompile 失败退出码 1 |
| 3 | `./backend/mvnw -q verify` | 0 | 完整构建、测试与打包通过；Surefire 59 suites / 339 testcases，0 failure/error/skipped；`.sdlc/evidence/TASK-MENU-01-02-junit.xml` 由真实 Surefire 报告经等价聚合生成，`git restore` 恢复 `TASK-AUTH-01-01-junit.xml` 历史基线 |
| 4 | `pnpm --dir frontend test` | 0 | 42 个测试文件、266 个用例全部通过（含 P05 删除确认/子节点禁用/affectedRoleCount 结果与重放提示/树重载/错误处理回归） |
| 5 | `pnpm --dir frontend build` | 0 | `vue-tsc --noEmit` 与 Vite 生产构建通过 |
| 6 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/rbac-task-menu-01-02-delivery.md --junit .sdlc/evidence/TASK-MENU-01-02-junit.xml` | 0 | DELIVERY 与 JUnit 证据结构校验零 error（以交付前门禁复跑实测为准） |
| 7 | `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/tasks/rbac/task-list.md --junit .sdlc/evidence/TASK-MENU-01-02-junit.xml` | 0 | task-list 结构、AC/TC/证据一致性与开发状态校验零 error |
| 8 | `node docs/00-governance/scripts/sdlc-gate.cjs trace --path docs/testing/rbac/menu-feat-01-test-cases.md --junit .sdlc/evidence/TASK-MENU-01-02-junit.xml` | 1 | 本任务 TC-MENU-01-015 自动化标识在 JUnit 中存在且通过；仅 TC-MENU-01-012/013（AC-MENU-01-07/08，归属 TASK-MENU-01-03）缺失，按 TASK 分工待后续任务补齐，未宣称全特性追溯通过 |
| 9 | `node docs/00-governance/scripts/sdlc-gate.cjs trace --repo-root .` / `lint --repo-root .` | 0 / 0 | 全库追溯与文档/CR/任务清单一致性校验零 error（80 项检查，含本 DELIVERY，实测） |
| 10 | `node docs/00-governance/scripts/sdlc-gate.cjs stage-check --phase G5 --task TASK-MENU-01-02` | 待独立审查后校验 | 由独立只读 Critic 审查通过并 `review submit` 后执行，校验计划/证据哈希/改动范围/Critic 记录，结果以门禁实际输出为准 |

- **JUnit 证据**：`.sdlc/evidence/TASK-MENU-01-02-junit.xml`（真实执行生成，证据等级：实测；59 suites、339 testcases、0 failure/error/skipped；含 `com.riccon.rbac.menu.MenuApiIT#deleteButtonRemovesRoleAssignmentsAndAuditsAffectedTwo` 及新增 IF-ROLE-15/菜单删除联动集成用例）。
- **代码与计划证据哈希**：`evidence_hash=sha256:6dd11065d953baf6e0ddd58bec2fa86a3c66ce514d22f4cda3e87210cdfa5b56`（`review pack` 绑定 `.sdlc/plans/TASK-MENU-01-02.json`、实际代码/测试文件内容与上述 JUnit XML 内容哈希；审查后修改代码、JUnit 或计划会使证据哈希失效并须重新审查）。
- **独立 Critic 记录**：按 `contracts/review/review.json` 与 `.sdlc/review-policy.json` 由全新只读独立 Critic 子会话审查（isolated=true、standards_checked 实际核对规范条款、verification_runs 复跑 exit_code=0、报告绑定当前 evidence_hash），`review submit` 记入 `.sdlc/reviews/`；最终以对应当前 DELIVERY `target_hash` 且 verdict=pass 的审查记录为准，未以自检替代独立审查。
- **证据等级说明**：第 1–9 项为实测（第 8 项实测退出码 1 原因已列明）；第 10 项交付后由门禁实测；未执行项（性能压测、Playwright/真实浏览器/axe、渗透测试）已在 §4 标注未验证。

## 6. Agent 参与情况

- 本任务实现、测试、计划与交付文档均由 Agent 按 TASK-MENU-01-02 v1.3（CR-20270101-003）、适用规范与 `sdlc-implement`/`sdlc-test-driven-development` 技能生成。编码前核对 CR/TASK 已通过门禁与独立 Critic、docpack verify 与 G3/G4，创建 `.sdlc/plans/TASK-MENU-01-02.json` 并经用户确认“按计划开始实现”后写入 `.sdlc/active-task.json`；按红→绿→重构执行：先写并实跑失败测试（HTTP 集成用例断言 affectedRoleCount/角色版本/回滚失败，exit 1；新增 IF-ROLE-15 测试因接口缺失 testCompile 失败 exit 1），再实现 MOD-ROLE IF-ROLE-15 公开接口与 MOD-MENU 同事务联动至全绿，随后核对模块边界、SQL 参数化/批量分片、文件行数与注释并复跑全部测试与构建。
- 人工输入：用户确认上游缺口按方案 A 创建 CR-20270101-003 扩展 TASK-MENU-01-02 写域并保持 AC-MENU-01-10、blocked_by 与业务口径不变；用户确认更新后的实现计划并按 TDD 实现；业务口径与契约均来自已评审上游文档，Agent 未自行新增需求、变更上游、越界修改写域或伪造测试/证据；未修改 `backend/pom.xml`、`platform/**`、`audit/**`、`frontend/**`、`contracts/**`、模板、门禁脚本与 TASK §3 生成区。
- 复核方式：机器门禁（docpack verify、change impact、lint DELIVERY/JUnit、lint task-list、lint/trace 全库、stage-check G5）与独立只读 Critic 子会话审查；Critic 报告与 `review submit` 记录保存于 `.sdlc/review-packs/` 与 `.sdlc/reviews/`，未复用作者上下文或以自检替代独立审查。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-01 | Agent | 初始交付说明：记录 MOD-ROLE IF-ROLE-15 公开应用接口、MOD-MENU 删除同事务联动与审计、P05 既有删除交互回归、TDD 红绿测试、JUnit 聚合与前端交接等偏差、遗留与验证记录 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-MENU-01-02 | v1.3 | 新增 | TASK-MENU-01-02 | 初始交付菜单删除角色授权清理与 IF-ROLE-15 公开应用接口实现、测试、证据与交付说明 |
