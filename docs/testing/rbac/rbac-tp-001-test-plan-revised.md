---
code: TP-RBAC-001
template_version: v4.0
version: v1.1
title: 企业级 RBAC 权限底座系统测试计划
对应需求: FEAT-AUTH-01、FEAT-AUTH-02、FEAT-USER-01、FEAT-ROLE-01、FEAT-ROLE-02、FEAT-MENU-01、FEAT-DEPT-01、FEAT-CONFIG-01、FEAT-CONFIG-02、FEAT-AUDIT-01
被测版本: v1.0.0
原文档版本: v1.0
变更来源: CR-20270101-001
替代文档: docs/.archive/20270101/docs/testing/rbac/rbac-tp-001-test-plan.md
---

# 企业级 RBAC 权限底座系统测试计划

> 本文档由 Agent 生成，依据：PRD-100 v1.0、10 份 FEAT（FEAT-AUTH-01、FEAT-AUTH-02、FEAT-USER-01、FEAT-ROLE-01、FEAT-ROLE-02、FEAT-MENU-01、FEAT-DEPT-01、FEAT-CONFIG-01、FEAT-CONFIG-02、FEAT-AUDIT-01）、TD-RBAC-001 v1.7、ADR-0001 至 ADR-0009、API-RBAC-001 至 API-RBAC-007 及配套 OpenAPI 3.1、DB-RBAC-001 v1.10、UIUX-RBAC-001 v1.4 与《测试规范》。本文件只定义测试计划与用例设计；不包含测试代码实现、测试执行结果、TR、BUG、TASK 或 TASKLIST。本版（v1.1，CR-20270101-001）仅将 G3 阶段 TASK/TASKLIST 缺口表述更新为已产出并通过 G3 门禁的仓库事实（17 个 TASK 与 docs/tasks/rbac/task-list.md），并同步 DB-RBAC-001 v1.10 引用；测试范围、用例映射、阈值与证据口径不变。

## 1. 测试范围

**本期包含：**

- 对 MOD-AUTH（FEAT-AUTH-01、FEAT-AUTH-02）、MOD-USER（FEAT-USER-01）、MOD-ROLE（FEAT-ROLE-01、FEAT-ROLE-02）、MOD-MENU（FEAT-MENU-01）、MOD-DEPT（FEAT-DEPT-01）、MOD-CONFIG（FEAT-CONFIG-01、FEAT-CONFIG-02）、MOD-AUDIT（FEAT-AUDIT-01）共 10 个特性、57 条 FR、173 条 AC 设计测试用例，覆盖正向、边界、异常、权限四类场景，其中每条 AC 至少被一条 TC 的“关联验收标准”列引用。
- 对 API-RBAC-001 至 API-RBAC-007 登记的 61 个公开/接入 HTTP 接口及配套 OpenAPI 3.1 契约进行路径、方法、operationId、请求参数、响应信封、状态码、六位业务错误码、幂等键与重放、乐观锁版本、敏感字段排除与脱敏断言；包含 7 条契约测试用例（每份 API 文档 1 条）与覆盖 100001、100002、100003、100005、100006、100007、100008、100500、170001、170002、170003、170004 等错误码及同键同参重放、同键异参、跨用户复用同键、缺失幂等键的接口/集成用例。对 17 个内部应用接口（IF-AUTH-10 至 13、IF-USER-09 至 12、IF-ROLE-14 至 17、IF-MENU-06、IF-DEPT-05 至 06、IF-AUDIT-06 至 07）通过跨模块行为用例与 19 条集成测试用例验证调用边界、事务一致性与失败回滚，映射见第 3 节。
- 对 TD-RBAC-001 第 4.5 节关键链路、DB-RBAC-001 的 17 张业务表数据约束、Flyway 迁移脚本、MySQL 8.x 事务与逻辑删除、Redis 安全状态键（验证码、登录频率、活跃会话索引）进行集成测试设计；Flyway 全新库迁移与重复迁移、强制下线审计写入失败回滚、删除用户凭证清除失败回滚、完整信息审计写入失败 100008、审计导出时间条件 170001、深翻页游标 170002、导出留痕失败 170003、导出并发超限 170004、流中断追加失败审计均有用例。
- 对 UIUX-RBAC-001 的 P01 至 P12 页面中与 AC 直接关联的导航菜单显示、按钮显示、直接访问 /users 与 /forbidden 无权限结果页进行 3 条系统/端到端测试设计；对“其它项目接入规范与初始化说明”交付物进行 1 条文档核验设计（AC-ROLE-02-18）。
- 对非功能约束中的安全基线、会话失效、审计留痕、幂等并发与导出并发边界设计验证点；性能与容量指标作为系统测试专项基线，执行时按 TD-RBAC-001 第 8 节与各 MOD 第 9 节记录实测值。

**本期不包含：**

- 测试代码、测试夹具脚本与自动化流水线的实现；测试执行、TR 测试报告与 BUG 缺陷登记（由后续 sdlc-implement 与 sdlc-test-execution 按独立 TASK 完成）。
- TASK 任务包与 TASKLIST 任务清单的编写：按 G3 双技能边界，该部分由独立 sdlc-to-tasks 会话产出，本会话不创建、不代写；当前仓库已包含独立 sdlc-to-tasks 会话产出的 17 个 TASK 与 docs/tasks/rbac/task-list.md（v1.5），覆盖 10 个 FEAT 的 173 条 AC 并通过 G3 门禁。
- PRD-100 第 2 节本期范围外能力：多租户与租户隔离、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多因素认证、用户/部门/字典批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关。
- 独立的性能压测实施、浏览器兼容矩阵、可访问性专项走查与渗透测试执行；这些活动由发布前专项计划承载，但其结果必须满足本计划第 7 节的准出阈值后才能发布。

**边界理由：** G3 阶段交付物为测试计划、测试用例设计与任务拆解；测试实现、执行与缺陷记录属于后续阶段，避免在测试设计中伪造执行证据。TASK/TASKLIST 与 TP/TC 共同构成 G3 交付，由独立技能维护并已产出（17 个 TASK 与 task-list.md）；本计划仅说明边界与追溯关系。性能、兼容与安全专项不在 173 条 AC 逐条验收范围内，单独执行并纳入准出。

## 2. 测试类型与覆盖对象

**覆盖 AC：** 10 个 FEAT 共 173 条 AC，范围为 AC-AUTH-01-01 至 AC-AUTH-01-20（20 条）、AC-AUTH-02-01 至 AC-AUTH-02-19（19 条）、AC-USER-01-01 至 AC-USER-01-20（20 条）、AC-ROLE-01-01 至 AC-ROLE-01-16（16 条）、AC-ROLE-02-01 至 AC-ROLE-02-21（21 条）、AC-MENU-01-01 至 AC-MENU-01-17（17 条）、AC-DEPT-01-01 至 AC-DEPT-01-14（14 条）、AC-CONFIG-01-01 至 AC-CONFIG-01-16（16 条）、AC-CONFIG-02-01 至 AC-CONFIG-02-12（12 条）、AC-AUDIT-01-01 至 AC-AUDIT-01-18（18 条）。对应 10 份 TC 用例集共 291 条用例（P0 143 条、P1 148 条；正向 124 条、边界 34 条、异常 109 条、权限 24 条；按层级为接口测试 261 条、契约测试 7 条、集成测试 19 条、端到端测试 3 条、静态文档核验 1 条）。

**测试层级与覆盖对象：**

| 测试层级 | 覆盖对象 | 本计划中的主要用例/验证点 | 执行环境 |
| --- | --- | --- | --- |
| 契约测试 | 7 份 OpenAPI 3.1 契约与 API 文档（TC-AUTH-01-021、TC-USER-01-027、TC-ROLE-01-021、TC-MENU-01-023、TC-DEPT-01-020、TC-CONFIG-01-024、TC-AUDIT-01-037） | 61 个 HTTP 接口的路径、方法、operationId、请求/响应结构、统一信封、错误码枚举、幂等与版本语义一致性，内部接口不出现在 OpenAPI paths | 集成环境 |
| 接口测试 | API-RBAC-001 至 API-RBAC-007 的全部 61 个 HTTP 接口 | 10 份 TC 中标记为“接口-*”的 261 条用例：输入校验 100001、成功与业务错误码、字段值、分页、筛选、脱敏、权限拒绝、幂等缺失/重放/同键异参/跨用户复用、乐观锁 100005 | 集成环境 |
| 集成测试 | 7 个业务模块、MySQL 8.x、Redis、审计留痕、幂等记录、Flyway 迁移（19 条集成用例） | TC-AUTH-01-026 Redis 失败关闭 100007、TC-AUTH-01-027 强制下线事务回滚 100500、TC-AUTH-02-026 安全策略幂等矩阵、TC-USER-01-034 完整信息审计失败 100008、TC-USER-01-035 删除用户事务回滚、TC-USER-01-036 Flyway 迁移、TC-USER-01-037 用户凭证与审计协作、TC-USER-01-038 用户写接口幂等矩阵、TC-ROLE-01-029 角色删除守卫、TC-ROLE-01-030 角色写接口幂等矩阵、TC-ROLE-02-025 权限与数据范围口径一致、TC-MENU-01-029 菜单写接口幂等矩阵、TC-DEPT-01-026 部门写接口幂等矩阵、TC-CONFIG-01-031 字典写接口幂等矩阵、TC-CONFIG-02-022 参数写接口幂等矩阵、TC-AUDIT-01-022 审计日志无修改删除接口且应用账号更新删除被拒绝、TC-AUDIT-01-033 导出留痕失败 170003、TC-AUDIT-01-034 完整账号审计失败 100008、TC-AUDIT-01-035 导出流中断与失败审计 | 集成环境 |
| 系统测试 | 管理端 SPA 与后端完整部署、UIUX-RBAC-001 页面、接入规范文档 | TC-ROLE-02-017（导航与按钮显示）、TC-ROLE-02-018（/users 直达拒绝并呈现 /forbidden 无权限页与 GET /v1/users 403/100003）、TC-ROLE-02-022（超级管理员全部生效节点）、TC-ROLE-02-019（接入规范文档核验） | 系统测试环境 |
| 端到端测试 | 核心用户流程 | TC-ROLE-02-017、TC-ROLE-02-018、TC-ROLE-02-022 三条 Playwright 端到端用例验证登录后导航、按钮显示、无权限直达拒绝与超级管理员可见性；其余核心流程（登录→首次改密→恢复权限→用户/角色/菜单管理与审计查询导出）由接口/集成/系统用例组合覆盖，端到端不重复字段级断言 | 系统测试环境 |

**通过阈值（执行阶段）：** P0 用例通过率 100%；全部计划用例执行率 100% 且通过率不低于 95%；致命与严重缺陷遗留 0 个；一般缺陷修复率不低于 90% 且未修复项有处理计划；契约测试与接口测试通过率 100%；回归测试通过；JUnit 证据中 failure=0、error=0、skipped=0；实现阶段要求新增/修改代码单元测试覆盖率不低于 80%（Java 后端第 11.4 条）。

**证据路径：** JUnit XML 固定输出到 `.sdlc/evidence/` 目录，文件按对应 TASK 编号命名并以 `-junit.xml` 结尾；测试执行日志、接口响应附件、Playwright trace 与截图归档同一目录的子路径并在 TC“证据”列回填路径；测试报告按 `docs/testing/rbac/` 下 `rbac-tr-v1.0.0.md` 输出（执行阶段生成）。当前 TP/TC 设计阶段无 JUnit 证据，全部用例结果为“未执行”、证据为“—”。

## 3. 需求覆盖映射

**需求到用例映射：**

| 模块 | 特性 | 功能需求范围 | AC 数量与范围 | TC 用例集 | TC 数 | 覆盖层级 |
| --- | --- | --- | --- | --- | --- | --- |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-01 至 FR-AUTH-01-07 | 20 条，AC-AUTH-01-01 至 AC-AUTH-01-20 | docs/testing/rbac/auth-feat-01-test-cases.md | 27 | 接口、契约、集成 |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-01 至 FR-AUTH-02-05 | 19 条，AC-AUTH-02-01 至 AC-AUTH-02-19 | docs/testing/rbac/auth-feat-02-test-cases.md | 26 | 接口、集成 |
| MOD-USER | FEAT-USER-01 | FR-USER-01-01 至 FR-USER-01-08 | 20 条，AC-USER-01-01 至 AC-USER-01-20 | docs/testing/rbac/user-feat-01-test-cases.md | 38 | 接口、契约、集成 |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-01 至 FR-ROLE-01-06 | 16 条，AC-ROLE-01-01 至 AC-ROLE-01-16 | docs/testing/rbac/role-feat-01-test-cases.md | 30 | 接口、契约、集成 |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-01 至 FR-ROLE-02-06 | 21 条，AC-ROLE-02-01 至 AC-ROLE-02-21 | docs/testing/rbac/role-feat-02-test-cases.md | 25 | 接口、集成、端到端、文档核验 |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-01 至 FR-MENU-01-05 | 17 条，AC-MENU-01-01 至 AC-MENU-01-17 | docs/testing/rbac/menu-feat-01-test-cases.md | 29 | 接口、契约、集成 |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-01 至 FR-DEPT-01-04 | 14 条，AC-DEPT-01-01 至 AC-DEPT-01-14 | docs/testing/rbac/dept-feat-01-test-cases.md | 26 | 接口、契约、集成 |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-01 至 FR-CONFIG-01-05 | 16 条，AC-CONFIG-01-01 至 AC-CONFIG-01-16 | docs/testing/rbac/config-feat-01-test-cases.md | 31 | 接口、契约、集成 |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-01 至 FR-CONFIG-02-05 | 12 条，AC-CONFIG-02-01 至 AC-CONFIG-02-12 | docs/testing/rbac/config-feat-02-test-cases.md | 22 | 接口、集成 |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-01 至 FR-AUDIT-01-06 | 18 条，AC-AUDIT-01-01 至 AC-AUDIT-01-18 | docs/testing/rbac/audit-feat-01-test-cases.md | 37 | 接口、契约、集成 |

**覆盖核对结论：** 57 条 FR 均在 FEAT 第 4 节与 173 条 AC 中映射；173 条 AC 均被对应 TC 用例集“关联验收标准”列引用，无孤立 AC；291 条 TC 全部关联至少 1 条真实 AC，无孤立用例。覆盖统计由 TC 各文件第 4 节逐特性给出，复核依据为 FEAT 第 4、6 节与 API/OpenAPI 契约。

**内部应用接口覆盖映射（17 个非 HTTP 接口）：**

| 内部接口 | 覆盖方式与主要 TC |
| --- | --- |
| IF-AUTH-10 | 密码策略校验与 BCrypt 散列：TC-AUTH-02-005 至 TC-AUTH-02-009、TC-USER-01-014、TC-USER-01-015、TC-USER-01-037 |
| IF-AUTH-11 | 会话失效（可排除当前会话）：TC-AUTH-01-017、TC-AUTH-02-013、TC-USER-01-011、TC-USER-01-014、TC-USER-01-016、TC-USER-01-035 |
| IF-AUTH-12 | 凭证初始化/重置写入与强制改密标记：TC-USER-01-013、TC-AUTH-02-015、TC-AUTH-02-016、TC-AUTH-02-017、TC-USER-01-037 |
| IF-AUTH-13 | 删除用户不可逆清除凭证：TC-USER-01-016、TC-USER-01-035、TC-USER-01-037 |
| IF-USER-09 | 初始化幂等入口与事务：TC-USER-01-023、TC-USER-01-036 |
| IF-USER-10 | 角色关联用户计数/删除校验：TC-ROLE-01-001、TC-ROLE-01-016、TC-ROLE-01-029 |
| IF-USER-11 | 部门存在归属用户校验：TC-DEPT-01-010 |
| IF-USER-12 | 登录与权限计算读取账号启用状态与角色：TC-AUTH-01-007、TC-AUTH-01-008、TC-ROLE-02-005、TC-ROLE-02-006、TC-ROLE-02-025 |
| IF-ROLE-14 | 部门被角色自定义数据范围引用校验：TC-DEPT-01-011 |
| IF-ROLE-15 | 菜单删除清理角色授权并递增角色版本：TC-MENU-01-015 |
| IF-ROLE-16 | 用户分配角色存在性与启用校验：TC-USER-01-007、TC-USER-01-008、TC-USER-01-009 |
| IF-ROLE-17 | 内置超级管理员角色幂等创建/固定属性校验：TC-USER-01-023、TC-ROLE-01-007、TC-ROLE-01-017 |
| IF-MENU-06 | 节点生效状态判定与可分配权限项：TC-ROLE-01-008、TC-ROLE-01-010、TC-ROLE-02-008、TC-MENU-01-012、TC-MENU-01-013 |
| IF-DEPT-05 | 部门存在性与子树展开：TC-USER-01-006、TC-USER-01-007、TC-ROLE-02-010、TC-ROLE-02-011、TC-ROLE-02-014、TC-ROLE-02-025 |
| IF-DEPT-06 | 根部门幂等创建/校验：TC-USER-01-023、TC-USER-01-036 |
| IF-AUDIT-06 | 登录日志记录：TC-AUDIT-01-001 至 TC-AUDIT-01-004、TC-AUDIT-01-023 |
| IF-AUDIT-07 | 操作审计记录（成功/失败/密码重置/策略变更/导出/完整信息）：TC-AUDIT-01-004 至 TC-AUDIT-01-010、TC-AUDIT-01-016、TC-AUDIT-01-023、TC-AUDIT-01-024、TC-AUDIT-01-026、TC-AUDIT-01-033、TC-AUDIT-01-034、TC-USER-01-025、TC-USER-01-026、TC-AUTH-02-001、TC-ROLE-01-008 |

**业务规则与全局规则覆盖：**

| 规则范围 | 正例覆盖（代表 TC） | 反例/权限覆盖（代表 TC） |
| --- | --- | --- |
| BR-AUTH-01-01 至 BR-AUTH-01-13、GBR-02、GBR-04、GBR-05 | TC-AUTH-01-001、005、011、014、015、016、017、019；TC-AUTH-02-001、005、009、011、013、015、016、017、019 | TC-AUTH-01-002、003、004、006、007、008、009、010、012、013、018、020；TC-AUTH-02-003、004、006、007、008、010、014、018 |
| BR-USER-01-01 至 BR-USER-01-09、GBR-06 | TC-USER-01-001、002、003、008、009、010、011、012、013、014、015、016、023、024、025 | TC-USER-01-004、005、006、007、011、012、014、017、018、019、020、021、022、026 |
| BR-ROLE-01-01 至 BR-ROLE-01-12、GBR-01、GBR-03、GBR-06 | TC-ROLE-01-001、002、005、008、009、012、015、018；TC-ROLE-02-001、004、008、010、011、012、013、014、015、016、017、019、020、021、022、023 | TC-ROLE-01-003、004、006、007、010、011、013、014、016、017、019、020；TC-ROLE-02-002、003、005、006、007、013、018、024 |
| BR-MENU-01-01 至 BR-MENU-01-07 | TC-MENU-01-001、002、003、009、012、013、015、020、021、022 | TC-MENU-01-004、005、006、007、008、010、011、014、016、017、018、019 |
| BR-DEPT-01-01 至 BR-DEPT-01-05 | TC-DEPT-01-001、002、006、012、016、018、019 | TC-DEPT-01-003、004、005、007、008、009、010、011、013、014、015、017 |
| BR-CONFIG-01-01 至 BR-CONFIG-01-08 | TC-CONFIG-01-001、002、007、012、013、014、015、018、021、022、023；TC-CONFIG-02-001、002、008、009、010、012、014、015、016 | TC-CONFIG-01-003、004、005、006、008、009、010、011、017、019、020、022、023；TC-CONFIG-02-003、004、005、006、007、009、011、013、015、016 |
| BR-AUDIT-01-01 至 BR-AUDIT-01-07、GBR-02、GBR-05 | TC-AUDIT-01-001、003、004、005、006、007、008、010、011、012、013、014、015、017、018、019、021、023、024、025、026 | TC-AUDIT-01-002、009、016、020、022、027、028 |

**依据与引用：** PRD-100 第 5 节（GBR-01 至 GBR-06）、第 9 节；各 MOD 第 7 节规则清单；10 份 FEAT 第 4、6 节；TD-RBAC-001 第 3.1 节 FR 实现归属映射。

**可核对证据或未验证说明：** 当前仅完成静态覆盖设计，未执行 TC，无 JUnit、接口日志或系统测试截图；TASK/TASKLIST 已由独立 sdlc-to-tasks 会话产出并通过 G3 阶段门禁（17 个 TASK、docs/tasks/rbac/task-list.md，10 个 FEAT 173 条 AC 全覆盖），G3 阶段交付齐备。

## 4. 测试环境与数据

**环境划分：**

| 环境 | 用途 | 配置基线 | 与生产差异声明 |
| --- | --- | --- | --- |
| 本地环境 | 单元测试、组件测试（Vitest）、纯逻辑测试 | Java 21、Maven Wrapper、pnpm 12.31.0；不连接外部服务 | 不产生集成/系统测试结论 |
| 集成环境 | 契约测试、接口测试、集成测试 | Docker Compose 启动 MySQL 8.x 与 Redis 实例；后端按 Spring Boot 4.2.1 配置启动；Flyway 迁移版本与生产一致；时区 UTC+8；字符集 utf8mb4 | 允许测试专用时钟控制与验证码读写夹具；其余依赖与生产一致，无外部第三方系统 |
| 系统测试环境 | 系统测试、Playwright 端到端测试、文档核验 | 完整部署后端与管理端 SPA，版本号 v1.0.0；HTTPS 入口；浏览器使用 Chromium 稳定版；配置与生产一致 | 仅测试账号、测试数据集与验证码夹具为测试专用；无短信/邮件/外部身份服务依赖 |

**测试数据：**

- 数据来源：由版本化测试夹具脚本与 SQL/Flyway 测试迁移创建根部门、内置超级管理员角色、初始超级管理员账号、测试部门树、菜单/按钮权限项、角色、用户、字典类型/字典项、参数与审计记录；禁止依赖环境中无记录的手工数据，禁止使用生产数据。
- 隔离与清理：每条用例使用独立命名空间前缀（由用例编号与运行批次生成，如 `TC-AUTH-01-001` 加批次标识），用例结束按名称空间清理自己创建的记录与 Redis 键；共享只读基础数据由初始化脚本创建；用例可独立重复执行。
- 敏感值：测试账号密码使用环境变量/CI 密钥注入的夹具（PWD_VALID_8、PWD_VALID_10、PWD_OLD_VALID、PWD_NEW_VALID、PWD_WRONG_8、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21 等），文档、脚本、报告与日志中不出现明文；图形验证码通过仅测试环境启用的夹具按 captchaId 注入匹配值；测试数据不含真实姓名、手机号、证件号、银行卡号或真实密钥。
- 时间相关数据：验证码过期、失败锁定、会话空闲/绝对过期、密码有效期、日志 180 天保留等场景通过可注入测试时钟与夹具回填时间戳实现，不使用固定 sleep 等待；生产环境禁止此类直接写库操作。
- 数据量：分页与导出场景按 AC 要求构造 25 条日志、180 天日志等；性能基线场景使用版本化数据生成脚本构造 1,000 个权限项、50 并发用户、菜单节点等规模数据。

**依据与引用：** 《测试规范》第 5、6 章；TD-RBAC-001 第 4.1、4.4 节；ADR-0002、ADR-0003；UIUX-RBAC-001 第 1 节。

**可核对证据或未验证说明：** 环境与数据方案为设计约定，尚未创建实际测试环境或夹具代码；执行前需由实现任务按此落地并在执行记录登记环境版本与健康检查结果。

## 5. 进度安排

| 阶段 | 活动 | 进入条件 | 完成判据 |
| --- | --- | --- | --- |
| G3 测试设计 | 编写 TP 与 10 份 TC 用例集，运行 lint、trace 与独立 Critic 审查 | G2 阶段门禁通过且上游开放问题关闭 | TP/TC 门禁零 error 且独立 Critic 通过；TASK/TASKLIST 由独立 sdlc-to-tasks 会话补齐（已产出 17 个 TASK 与 task-list.md）；`stage-check --phase G3` 通过（已通过） |
| G3 任务补齐 | 独立 sdlc-to-tasks 会话产出 TASK 与 TASKLIST，逐条绑定 AC 与 TC | TP/TC 可用，上游 FEAT/TD/API/DB/UIUX 齐备 | 已产出 17 个 TASK 与 docs/tasks/rbac/task-list.md，覆盖全部 AC 与 TASK，任务包通过 docpack/lint 与 Critic，G3 阶段门禁通过 |
| G5 实现与自测 | 按 TASK 实现代码与测试代码，运行单元、组件、契约、接口测试，归档 JUnit | G3 与实现任务计划获批 | 各 TASK DELIVERY 通过 G5 检查，JUnit 证据写入 `.sdlc/evidence/` |
| G6 测试执行 | 按本计划执行 291 条 TC，登记 TR 与 BUG，回归验证 | 系统测试环境版本 v1.0.0 就绪，准入条件全部满足 | TR 按模板产出，全部计划用例有结果，缺陷关闭或登记处理计划 |
| 发布前专项 | 性能、兼容性、可访问性与安全专项验证 | 功能测试准出 | 专项报告指标满足第 7 节与 TD 第 8 节要求 |

**依据与引用：** `docs/README.md` 阶段门禁与 G3 双技能边界；AGENTS.md 工作顺序；《测试规范》第 7、8 章。

**可核对证据或未验证说明：** 本表为阶段计划；截至本版，G3 测试设计与任务拆解均已产出（TP/TC 与 17 个 TASK、docs/tasks/rbac/task-list.md 已通过 G3 阶段门禁），G5/G6 及发布前专项尚未执行，不得在 TR 中记作通过。

## 6. 准入条件

开始系统测试与端到端测试前必须同时满足以下条件，逐项留存记录：

1. 需求与验收标准明确且可追溯：10 份 FEAT 的 57 条 FR、173 条 AC 已通过 G1 门禁与独立 Critic，上游开放问题状态全部为已关闭且结论非空；上游发生变更时已按 CR 流程修订并同步。
2. 设计契约齐备：G2 `stage-check` 通过，TD-RBAC-001、ADR-0001 至 ADR-0009、API-RBAC-001 至 API-RBAC-007 与 OpenAPI 3.1、DB-RBAC-001、UIUX-RBAC-001 均为当前有效版本且 Critic 审查通过。
3. G3 交付齐备：TP-RBAC-001 与 10 份 TC 通过门禁与 Critic；独立 sdlc-to-tasks 会话产出的 17 个 TASK 与 docs/tasks/rbac/task-list.md 已通过 G3 门禁，10 个 FEAT 的 173 条 AC 全覆盖，G3 阶段交付已齐备；系统测试准入的其他条件（第 4 至 7 项）在实现与测试准备完成后核对。
4. 版本与自检：待测版本已部署到集成/系统测试环境且版本号均为 v1.0.0；实现交付的单元测试、组件测试、契约测试与接口测试全部通过，静态检查与类型检查通过，TASK DELIVERY 交付说明齐全，JUnit 证据无 failure/error/skipped。
5. 缺陷准入：不存在未修复的致命或严重级别缺陷；一般缺陷有处理结论。
6. 环境与数据就绪：环境健康检查通过，MySQL/Redis 可用，测试数据夹具与密码/验证码注入完成，测试账号与角色权限配置符合本计划第 4 节。
7. 测试实现就绪：本计划 291 条 TC 已映射到自动化测试标识与可执行测试代码，文档核验用例具备可读取的接入规范与初始化说明交付物。

**依据与引用：** 《测试规范》8.1；AGENTS.md G3/G5/G6 门禁；PRD-100 第 9 节。

**可核对证据或未验证说明：** 截至本版，第 1、2 项由既有 G1/G2 门禁证据支持；第 3 项 TASK/TASKLIST 已产出并通过 G3 门禁（17 个 TASK、docs/tasks/rbac/task-list.md）；第 4 至 7 项尚未发生，不满足准入，故当前不启动系统测试执行。

## 7. 准出条件

1. 计划内 291 条用例全部执行，执行率 100%；所有未执行或跳过用例均不存在（缺陷修复期间的跳过须按测试规范登记原因与处理时限）。
2. P0 用例通过率 100%；全部用例通过率不低于 95%；未通过用例均有缺陷编号或处理结论。
3. 致命与严重级别缺陷全部修复并回归验证通过，遗留 0 个；一般级别缺陷修复率不低于 90%，未修复项有处理计划并在 TR 列明。
4. 契约测试、接口测试与集成测试全部通过；覆盖 173 条 AC 的自动化用例均在真实 JUnit XML（Playwright 用例为 Playwright JSON/HTML 结果）中存在且 passed，无 failure/error/skipped；回归测试通过。
5. 安全基线指标满足：未授权访问与越权数据访问 100% 返回拒绝且不返回目标数据；日志中不出现密码明文、密码密文或哈希、图形验证码值；审计日志满 180 天可查询可导出；审计修改与删除被拒绝；敏感数据查询默认脱敏。
6. 非功能指标满足 TD-RBAC-001 第 8 节与各 MOD 第 9 节约定：权限集合查询与数据范围计算在 1,000 个权限项、50 并发用户下平均响应时间不超过 2 秒且失败率低于 1%；菜单树与部门树在约定节点规模与并发下满足对应平均响应时间与失败率指标；导出单次总时长不超过 300 秒且并发限制生效；可访问性、兼容性专项结果满足发布要求。
7. 测试报告已按模板出具到 docs/testing/rbac/rbac-tr-v1.0.0.md（报告编号在 G6 按 TR 编号契约分配），包含测试范围与被测版本、环境差异、执行统计、缺陷统计、需求覆盖情况、未覆盖项与风险、准出建议、Agent 参与情况；统计数字与执行记录一致。
8. 遗留风险已列明并记录处理结论与依据；未达到上述任一条件时不得建议准出，确需发布时按《测试规范》8.3 保留偏离说明、风险、缓解措施与后续计划并经独立 Critic 与门禁验证。

**依据与引用：** 《测试规范》8.2、8.3、9.1；TD-RBAC-001 第 8 节；各 MOD 第 9 节；PRD-100 第 9 节。

**可核对证据或未验证说明：** 当前未执行测试，未产生 TR 与 BUG 证据，因此不满足准出条件；本计划不预先填写任何通过结论。

## 8. 风险与应对

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| G3 TASK/TASKLIST 与 TP/TC 一致性漂移（原 TASK/TASKLIST 缺失风险已关闭） | 低／中 | TASK 与 TASKLIST 已由独立 sdlc-to-tasks 会话产出（17 个 TASK、task-list.md，10 个 FEAT/173 条 AC 全覆盖）；后续变更按 CR 流程并重跑 docpack verify 与 TASKLIST-CONSISTENCY | 运行 `node docs/00-governance/scripts/sdlc-gate.cjs docpack verify`、`trace --repo-root .` 与 `stage-check --phase G3` 核对零 error |
| 时间相关场景（验证码、锁定、会话空闲/绝对过期、密码 90 天、日志 180 天）使用真实等待导致不稳定或超时 | 中／高 | 在集成/系统环境使用可控测试时钟或夹具回填 auth_session.last_active_time、auth_credential.password_changed_time、auth_credential.lock_until_time、审计 operate_time 等时间戳；禁止固定 sleep；每条用例独立准备时间数据 | 同一用例连续执行两次结果一致；检查测试代码无固定等待；记录测试耗时 |
| 集成/系统测试依赖 Redis 与 MySQL，Redis 不可用、事务回滚或异步清理失败造成用例误判 | 中／高 | 使用 Testcontainers 2.0.5 启动真实 MySQL/Redis；故障注入场景按 AC 明确配置失败关闭断言；环境问题与产品缺陷分开记录 | 健康检查通过；检查失败分类记录；故障注入用例断言 100007、100008、100500、170003、170004 等契约错误码与无脏数据（TC-AUTH-01-026、TC-AUTH-01-027、TC-USER-01-034、TC-USER-01-035、TC-AUDIT-01-033、TC-AUDIT-01-034、TC-AUDIT-01-035） |
| 测试夹具密码、验证码、会话令牌写入文档、脚本或日志导致敏感信息泄漏 | 中／高 | 密码与验证码值通过环境变量或测试密钥注入；测试账号与令牌为构造值；日志断言排除密码与验证码；CI 执行凭据扫描 | 对文档与仓库运行凭据扫描规则；检查 TC/日志/报告无明文敏感值与真实个人信息 |
| Playwright 端到端用例定位脆弱或 25 条分页、数千节点性能数据构造不足导致覆盖失真 | 中／中 | 使用语义角色与可见文本定位、自动等待替代固定等待；分页与大数据量由版本化脚本生成并记录数据量；性能专项单独执行 | E2E 连续执行结果一致；核对生成脚本与数据量记录；性能报告记录平均耗时与失败率 |
| 上游 FEAT/TD/API/DB/UIUX 在实现阶段变更，TP/TC 与契约漂移 | 中／中 | 任何上游变更先走 sdlc-change-request 并同步刷新下游文档与 TC 映射；执行前重新运行 trace、lint 与 stage-check | 每次变更后运行门禁与 review，核对 AC 覆盖率与 TC 引用 |

**依据与引用：** 《测试规范》第 5、6、7、8 章；AGENTS.md 版本与门禁约束；TD-RBAC-001 第 4.5、8 节；ADR-0006、ADR-0009。

## 9. 测试工具与自动化策略

- **自动化框架：** 后端使用 Java 21、Maven Wrapper、JUnit 5 与 Spring Boot Test；集成测试使用 Testcontainers 2.0.5 启动 MySQL 8.x 与 Redis 真实容器；接口测试使用 JUnit 5 + Spring HTTP 测试客户端并读取 OpenAPI 3.1 契约校验请求/响应结构与错误码；契约测试为 JUnit 5 测试类（com.riccon.rbac.contract.*ContractTest）直接解析 API 文档与 OpenAPI 文件；管理端组件测试使用 Vitest 5.1.2，端到端使用 Playwright TypeScript 测试文件（e2e/rbac/authorization.spec.ts），自动化测试标识按“文件路径 › 测试名称”登记；契约、接口、集成测试与 3 条端到端用例全部自动化，291 条 TC 均登记计划自动化测试标识，不设置纯人工用例。
- **测试数据工具：** 版本化 SQL/Flyway 测试数据集与 Java 测试夹具类按命名空间创建/清理数据；敏感密码通过环境变量或 CI 密钥注入，验证码通过测试环境受控夹具注入；测试时钟通过可注入 Clock 或数据库/Redis 时间字段夹具控制；分页与性能数据由版本化生成脚本构造并在用例中记录数据量；故障注入通过测试环境专用故障钩子（审计写入失败、凭证清除异常、Redis 容器停止、导出慢流/连接断开）实现，不修改生产行为。执行命令在测试代码实现后由 TASK 与 DELIVERY 固化，后端使用 Maven Wrapper 的测试目标，前端使用 pnpm 的 Vitest 与 Playwright 目标，命令与退出码写入交付说明。
- **证据输出路径：** 后端 JUnit XML 输出至 `.sdlc/evidence/`，文件名由 TASK 编号加 `-junit.xml` 组成；Playwright 端到端结果以 JSON/HTML 报告、trace 与截图归档至 `.sdlc/evidence/` 下同一运行批次目录；接口失败响应与日志附件归档同目录；执行结果按《测试规范》7.5 保留不少于 90 天；测试报告输出到 `docs/testing/rbac/rbac-tr-v1.0.0.md`（报告编号在 G6 按 TR 编号契约分配），缺陷登记输出到 `docs/testing/rbac/` 指定 BUG 文档（如 rbac-bugs.md）。
- **执行策略：** 代码提交触发单元、组件、契约测试（总时长不超过 10 分钟）；部署到集成环境后执行接口与集成测试（总时长不超过 30 分钟）；迭代结束前与发布前执行系统与端到端测试；缺陷修复后按《测试规范》8.4 回归关联用例、同功能域高优先级用例、核心端到端冒烟与公共模块使用处高优先级用例；发布前在预发或与生产配置一致环境执行不超过 30 分钟的冒烟。
- **契约与证据校验：** 每次提交/交付运行 `node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/testing/rbac/...`、`trace --repo-root .` 与 `stage-check --phase G3`；G5 起 `trace --junit` 校验 TC 与 JUnit 证据，G6 后按测试执行报告核对 AC 覆盖与缺陷状态；当前阶段未执行测试代码，所有 TC 结果为“未执行”。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 10 个 FEAT、173 条 AC 与 291 条 TC（含 7 条契约、19 条集成、3 条端到端、1 条文档核验）的测试计划；登记 TASK/TASKLIST 为 G3 待补项 |
| v1.1 | 2027-01-01 | Agent（用户确认） | CR-20270101-001：按 G3 已完成事实更新 TASK/TASKLIST 表述（已产出 17 个 TASK 与 docs/tasks/rbac/task-list.md 并通过 G3 门禁），移除“TASK/TASKLIST 缺失/系统测试准入被阻断”等过时陈述；同步 DB-RBAC-001 v1.10 引用；测试范围、291 条 TC 映射、阈值与证据口径不变；原 v1.0 归档 docs/.archive/20270101/docs/testing/rbac/rbac-tp-001-test-plan.md |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| §1 测试范围与边界理由 | v1.0 | 修改 | §1 TASK/TASKLIST 待补项陈述 | 更新为 TASK/TASKLIST 已由独立 sdlc-to-tasks 会话产出（17 个 TASK、task-list.md）并通过 G3 门禁；测试范围与边界不变 |
| §3 可核对证据或未验证说明 | v1.0 | 修改 | G3 TASK/TASKLIST 缺失需要补齐的陈述 | 更新为 TASK/TASKLIST 已产出并通过 G3 阶段门禁；测试执行仍未开始、无 JUnit 证据的口径不变 |
| §5 进度安排、§6 准入条件、§8 风险与应对 | v1.0 | 修改 | G3 缺失导致准入阻断与补齐待办表述 | 更新为 G3 阶段交付已齐备并通过 G3 门禁；G5/G6 与发布前专项未执行及准入第 4 至 7 项未满足的口径不变 |
| 依据行 | v1.0 | 修改 | DB-RBAC-001 v1.9 引用 | 同步为 DB-RBAC-001 v1.10 引用，不改变测试范围、用例映射、阈值与证据口径 |
| 文档版本与归档 | v1.0 | 修改 | 原 v1.0 文档 | 版本升 v1.1；原文档原样归档 docs/.archive/20270101/docs/testing/rbac/rbac-tp-001-test-plan.md
