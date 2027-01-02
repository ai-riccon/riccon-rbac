# 需求追溯矩阵

**版本**：v4.27
**说明**：本文件由 kit 提供最小 v4 基线，初始不带示例数据行；新增特性时填写真实编号与证据路径，发布前逐项核对。`sdlc-gate trace` 校验结构与证据链。

## 1. 主追溯表

<!-- table:traceability-main -->

| 模块 | 特性 | 功能需求 | 业务规则 | 验收标准 | 技术方案/设计（TD/UIUX/ADR） | 接口 | 数据表 | 任务包 | 代码提交 | 用例 | 测试报告 | 缺陷 | 发布版本 | 状态 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| MOD-AUTH | FEAT-AUTH-01 | FR-AUTH-01-01 至 FR-AUTH-01-07 | BR-AUTH-01-01 至 BR-AUTH-01-06、BR-AUTH-01-13 | AC-AUTH-01-01 至 AC-AUTH-01-20 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-AUTH-01 至 IF-AUTH-05、IF-AUTH-09、IF-AUTH-11、IF-AUDIT-06、IF-AUDIT-07 | auth_credential、auth_session、auth_security_policy、user_account、user_role、user_init_marker、role_info、role_menu、role_data_scope_dept、menu_node、dept_node、config_dict_type、config_dict_item、config_param、audit_operation_log、audit_login_log、platform_idempotency_record | TASK-AUTH-01-01、TASK-AUTH-01-02 | 本地 main 提交（含 G5 交付与 G6 修复，未推送） | TC-AUTH-01-001 至 TC-AUTH-01-027 | TR-RBAC-v1.0.0 | — | — | 已验收 | docs/requirements/rbac/auth/auth-feat-01-login-session.md |
| MOD-AUTH | FEAT-AUTH-02 | FR-AUTH-02-01 至 FR-AUTH-02-05 | BR-AUTH-01-02、BR-AUTH-01-03、BR-AUTH-01-04、BR-AUTH-01-07 至 BR-AUTH-01-12 | AC-AUTH-02-01 至 AC-AUTH-02-19 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-AUTH-02、IF-AUTH-06 至 IF-AUTH-08、IF-AUTH-10、IF-AUTH-12、IF-AUDIT-07 | auth_credential、auth_session、auth_security_policy、user_account | TASK-AUTH-02-01、TASK-AUTH-02-02 | 本地 main 提交（含 G5 交付与 G6 修复，未推送） | TC-AUTH-02-001 至 TC-AUTH-02-026 | TR-RBAC-v1.0.0 | — | — | 已验收 | docs/requirements/rbac/auth/auth-feat-02-password-policy.md |
| MOD-USER | FEAT-USER-01 | FR-USER-01-01 至 FR-USER-01-08 | BR-USER-01-01 至 BR-USER-01-09、BR-AUTH-01-07、BR-AUTH-01-10、BR-AUTH-01-11 | AC-USER-01-01 至 AC-USER-01-20 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-USER-01 至 IF-USER-12、IF-AUTH-10 至 IF-AUTH-13、IF-ROLE-10、IF-ROLE-11、IF-ROLE-16、IF-ROLE-17、IF-DEPT-05、IF-DEPT-06、IF-AUDIT-07 | user_account、user_role、user_init_marker、auth_credential、auth_session | TASK-USER-01-01 | 本地 main 提交（含 G5 交付与 G6 修复，未推送） | TC-USER-01-001 至 TC-USER-01-038 | TR-RBAC-v1.0.0 | — | — | 已验收 | docs/requirements/rbac/user/user-feat-01-user-management.md |
| MOD-ROLE | FEAT-ROLE-01 | FR-ROLE-01-01 至 FR-ROLE-01-06 | BR-ROLE-01-01 至 BR-ROLE-01-07、BR-ROLE-01-12 | AC-ROLE-01-01 至 AC-ROLE-01-16 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-ROLE-01 至 IF-ROLE-08、IF-ROLE-16、IF-ROLE-17、IF-MENU-06、IF-DEPT-05、IF-USER-10、IF-AUDIT-07 | user_role、role_info、role_menu、role_data_scope_dept、menu_node | TASK-ROLE-01-01 | 本地 main 提交（含 G5 交付与 G6 修复，未推送） | TC-ROLE-01-001 至 TC-ROLE-01-030 | TR-RBAC-v1.0.0 | — | — | 已验收 | docs/requirements/rbac/role/role-feat-01-role-management.md |
| MOD-ROLE | FEAT-ROLE-02 | FR-ROLE-02-01 至 FR-ROLE-02-06 | BR-ROLE-01-04、BR-ROLE-01-06、BR-ROLE-01-08 至 BR-ROLE-01-11 | AC-ROLE-02-01 至 AC-ROLE-02-21 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-ROLE-09、IF-ROLE-10、IF-ROLE-11、IF-ROLE-13、IF-USER-12、IF-DEPT-05、IF-MENU-06、IF-CONFIG-10、IF-CONFIG-17 | user_account、user_role、role_info、role_menu、role_data_scope_dept、menu_node、dept_node | TASK-ROLE-02-01、TASK-ROLE-02-02 | 本地 main 提交（含 G5 交付与 G6 修复，未推送） | TC-ROLE-02-001 至 TC-ROLE-02-025 | TR-RBAC-v1.0.0 | — | — | 已验收 | docs/requirements/rbac/role/role-feat-02-permission-data-scope.md |
| MOD-MENU | FEAT-MENU-01 | FR-MENU-01-01 至 FR-MENU-01-05 | BR-MENU-01-01 至 BR-MENU-01-07 | AC-MENU-01-01 至 AC-MENU-01-17 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-MENU-01 至 IF-MENU-06、IF-ROLE-15、IF-AUDIT-07 | user_role、role_info、role_menu、menu_node | TASK-MENU-01-01、TASK-MENU-01-02、TASK-MENU-01-03 | 本地 main 提交（含 G5 交付与 G6 修复，未推送） | TC-MENU-01-001 至 TC-MENU-01-029 | TR-RBAC-v1.0.0 | — | — | 已验收 | docs/requirements/rbac/menu/menu-feat-01-menu-permission.md |
| MOD-DEPT | FEAT-DEPT-01 | FR-DEPT-01-01 至 FR-DEPT-01-04 | BR-DEPT-01-01 至 BR-DEPT-01-05 | AC-DEPT-01-01 至 AC-DEPT-01-14 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-DEPT-01 至 IF-DEPT-06、IF-USER-11、IF-ROLE-14、IF-AUDIT-07 | user_account、role_data_scope_dept、dept_node | TASK-DEPT-01-01、TASK-DEPT-01-02、TASK-DEPT-01-03 | 本地 main 提交（含 G5 交付与 G6 修复，未推送） | TC-DEPT-01-001 至 TC-DEPT-01-026 | TR-RBAC-v1.0.0 | BUG-RBAC-001 | — | 已验收 | docs/requirements/rbac/dept/dept-feat-01-department.md |
| MOD-CONFIG | FEAT-CONFIG-01 | FR-CONFIG-01-01 至 FR-CONFIG-01-05 | BR-CONFIG-01-01 至 BR-CONFIG-01-04、BR-CONFIG-01-07、BR-CONFIG-01-08 | AC-CONFIG-01-01 至 AC-CONFIG-01-16 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-CONFIG-01 至 IF-CONFIG-10、IF-AUDIT-07 | config_dict_type、config_dict_item | TASK-CONFIG-01-01、TASK-CONFIG-01-02 | 本地 main 提交（含 G5 交付、G6 修复与 CR-20270102-008 遗留整改，未推送） | TC-CONFIG-01-001 至 TC-CONFIG-01-031 | TR-RBAC-v1.0.0 | BUG-RBAC-008、BUG-RBAC-009、BUG-RBAC-011 | — | 已验收 | docs/requirements/rbac/config/config-feat-01-dictionary.md |
| MOD-CONFIG | FEAT-CONFIG-02 | FR-CONFIG-02-01 至 FR-CONFIG-02-05 | BR-CONFIG-01-05 至 BR-CONFIG-01-08 | AC-CONFIG-02-01 至 AC-CONFIG-02-12 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-CONFIG-11 至 IF-CONFIG-17、IF-AUDIT-07 | config_param | TASK-CONFIG-02-01、TASK-CONFIG-02-02 | 本地 main 提交（含 G5 交付、G6 修复与 CR-20270102-008 遗留整改，未推送） | TC-CONFIG-02-001 至 TC-CONFIG-02-022 | TR-RBAC-v1.0.0 | BUG-RBAC-010、BUG-RBAC-011 | — | 已验收 | docs/requirements/rbac/config/config-feat-02-parameter.md |
| MOD-AUDIT | FEAT-AUDIT-01 | FR-AUDIT-01-01 至 FR-AUDIT-01-06 | BR-AUDIT-01-01 至 BR-AUDIT-01-07 | AC-AUDIT-01-01 至 AC-AUDIT-01-18 | TD-RBAC-001、ADR-0001、ADR-0002、ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0008、ADR-0009、UIUX-RBAC-001 | IF-AUDIT-01 至 IF-AUDIT-07 | audit_operation_log、audit_login_log | TASK-AUDIT-01-01、TASK-AUDIT-01-02、TASK-AUDIT-01-03、TASK-AUDIT-01-04 | 本地 main 提交（含 G5 交付、G6 修复与 CR-20270102-008 遗留整改，未推送） | TC-AUDIT-01-001 至 TC-AUDIT-01-037 | TR-RBAC-v1.0.0 | BUG-RBAC-002、BUG-RBAC-003、BUG-RBAC-004、BUG-RBAC-005、BUG-RBAC-006、BUG-RBAC-007、BUG-RBAC-011 | — | 已验收 | docs/requirements/rbac/audit/audit-feat-01-audit-log.md |

### 1.1 分片索引（大项目可选）

> 小项目单根矩阵保持空表；大项目存在 `docs/00-governance/traceability/**` 分片时必填并列出全部分片（见 `docs/README.md`）。

<!-- table:traceability-index -->

| 清单范围 | 矩阵路径 | 类型 | 特性数 | 状态 | 最近更新 |
| --- | --- | --- | --- | --- | --- |

## 2. 双向追溯与覆盖检查

逐项核对并在判定方式列写明核验依据；结论只能填写「是」或「不适用」。

### 2.1 自上而下（需求 → 上线）

<!-- table:matrix-checks-21 -->

| 检查项 | 判定方式 | 结论 |
| --- | --- | --- |
| 每个需求总纲模块都在对应模块需求文档头部登记，模块有唯一主归属 | 按 PRD-100 第 6 节模块清单与 7 份 MOD 头部所属总纲核对 | 是 |
| 每个模块需求文档章节齐全且顺序与模板一致，且无表结构、接口字段、服务划分等技术内容 | 运行 G1 lint 核对 7 份 MOD 文档结构与需求分层规则 | 是 |
| 每条功能需求有实现归属（模块/接口/数据规则），且有技术方案覆盖 | G2 TD-RBAC-001 §3 覆盖 10 个 FEAT、57 条 FR 与全部 BR/GBR；§7 登记 78 个接口项，§6 列 17 张表数据主权与数据分类基线 | 是 |
| 验收标准均在特性卡标注对应 FR，且每条 FR 至少被一条验收标准覆盖 | 运行 G1 lint 核对 10 份 FEAT 的 FR 与 AC 表 | 是 |
| 每个界面相关功能需求都有 UI/UX 设计覆盖 | G2 已交付 UIUX-RBAC-001 `docs/design/rbac/rbac-uiux-001-admin-console.md`（v1.4；覆盖 10 个 FEAT / P01–P12 页面；§1.1 页面-需求映射、§4.2 逐页 10 状态表、§4.3 组件状态矩阵、§5 文案与字段映射、§7 可访问性；第三方评审报告 UIUX-RBAC-001-L1 的 3 项 major 及复审发现、UIUX-RBAC-001-L2 的 4 项 minor 与上轮遗留 minor 均已整改；lint exit 0；独立 Critic 审查通过记录 `.sdlc/reviews/ac30d6365a6e281d.json`，0 findings）；交互/视觉评审与实机走查待项目团队后续执行（见文档 §9.3/§9.4，不宣称已执行） | 是 |
| 每个特性都有任务包，任务包引用有效，无孤立代码 | G3 已创建 17 个 TASK，G6 经 CR-20270102-006 新增 TASK-DEPT-01-03 与 TASK-AUDIT-01-03，CR-20270102-008 新增 TASK-AUDIT-01-04、TASK-CONFIG-01-02、TASK-CONFIG-02-02 共 22 个 TASK，与 docs/tasks/rbac/task-list.md v3.17 及 173 条 AC 全量一致；docpack verify（TASK-DEPT-01-03 24.2KB、TASK-AUDIT-01-03 59.4KB、TASK-AUDIT-01-04 63.6KB、TASK-CONFIG-01-02 49.1KB、TASK-CONFIG-02-02 33.5KB）与 TASKLIST-CONSISTENCY 零 error；全部 TASK 已交付代码/测试/DELIVERY，无孤立代码 | 是 |
| 每条验收标准都有测试用例；每条业务规则都有正例与反例用例 | G3 已产出 TP-RBAC-001 v1.1（`docs/testing/rbac/rbac-tp-001-test-plan-revised.md`，CR-20270101-001 按 G3 已完成事实更新 TASK/TASKLIST 与准入表述，原 v1.0 归档 `docs/.archive/20270101/docs/testing/rbac/rbac-tp-001-test-plan.md`）与 10 份 TC 用例集：173 条 AC 均被 TC 关联验收标准列引用，61 条模块 BR 与 6 条 GBR 的正例/反例映射见 TP-RBAC-001 第 3 节；17 个 TASK 与 task-list.md v1.5 已产出并通过 G3 门禁；17 个 TASK docpack verify exit 0；仓库级 lint/trace exit 0（0 findings）；TASK 仅 §3 生成区/§2 校验值机器刷新按升级后 kit 门禁与 CR-IMPACT-SYNC 豁免不视为本次 CR 改写（TP 独立 Critic 审查通过记录 `.sdlc/reviews/d3dd29be383d6a66.json`，0 findings，独立 Critic 会话 `ses_d30daff28fferey4fBRV4UzmwZ`；`stage-check --phase G3` exit 0）；测试执行与 JUnit 证据待 G6 | 是 |
| 每个特性都有测试报告，测试计划/用例集/报告引用一致 | G6 已出具 TR-RBAC-v1.0.0（替代版本 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md` v1.3，原 v1.2 归档 `docs/.archive/20270101/docs/testing/rbac/rbac-tr-v1.0.0.md`），覆盖 TP-RBAC-001 v1.1 与 10 份 TC 用例集 v1.1、10 个 FEAT；10 条主追溯行测试报告列统一为 TR-RBAC-v1.0.0；本轮按真实全量测试刷新后端 111 suites/716 testcases、前端 95 文件/525 用例与 11 个缺陷全部关闭；lint/trace 退出码 0（291/291 TC 通过、173/173 AC 覆盖）；TR 独立 Critic 审查记录以 `.sdlc/reviews/` 为准 | 是 |
| 每个上线特性都关联发布计划与测试报告 | G7 阶段产出 RELEASE 后核对 | 不适用 |
| 每个接口都有文档与契约文件，每张表都有设计文档与注释 | G2 已交付 DB-RBAC-001 v1.10（CR-20270101-001 替代 v1.9，`docs/design/rbac/rbac-db-001-architecture-revised-v5.md`，原 v1.9 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-db-001-architecture-revised-v4.md`）：依据行仅引用真实存在的 grilling 记录与 `.sdlc/reviews/85c53ca266d6622f.json` 等证据，移除不存在的第三方/L1 报告路径；17 张业务表 + `flyway_schema_history` 元数据表 DDL/字段/索引/容量/保留/权限设计口径沿用 v1.9 未改变（change-map 18 项沿用）；此前 v1.9（CR-20261231-003）字典项筛选查询路径、v1.8（CR-20261231-002）幂等/版本/分页口径与 v1.7（CR-20261231-001）request_hash 口径保留。API 文档 7 份均已替代当前版本并引用 DB-RBAC-001 v1.10：API-RBAC-001 v1.2（`rbac-api-001-auth-revised-v2.md` / `.openapi.yaml` 1.2.0）、API-RBAC-002/003/004/005/007 v1.1（`rbac-api-00X-*-revised.md` / `.openapi.yaml` 1.1.0）、API-RBAC-006 v1.2（`rbac-api-006-config-revised-v2.md` / `.openapi.yaml` 1.2.0），原活动文档与 OpenAPI 均原样归档 `docs/.archive/20270101/docs/design/rbac/`；接口路径、请求响应、权限、错误码与幂等语义不变，change-map 覆盖各自全部 API 接口项沿用。TD-RBAC-001 v1.7、ADR-0006 v1.4 与 ADR-0009 v1.4 经 CR-20261231-002 同步口径保持有效（历史审查通过记录 `.sdlc/reviews/74a3d48556e882f5.json`、`.sdlc/reviews/3e08eca41f4b53c2.json`、`.sdlc/reviews/055e2dc56a80602b.json`，CR 记录 `.sdlc/reviews/d0ea30874e1bff84.json`）；DB-RBAC-001 v1.10 独立 Critic 审查通过记录 `.sdlc/reviews/f972a5341d353558.json`（0 findings）；API 替代版本独立 Critic 审查通过记录 API-RBAC-001 `.sdlc/reviews/1796299619c35e1b.json`、API-RBAC-002 `.sdlc/reviews/37e04b60d546b984.json`、API-RBAC-003 `.sdlc/reviews/772d6443e5163113.json`、API-RBAC-004 `.sdlc/reviews/94ef55bac336f8b0.json`、API-RBAC-005 `.sdlc/reviews/a6ea59aae2f34a1e.json`、API-RBAC-006 `.sdlc/reviews/dd1bfd585852903b.json`、API-RBAC-007 `.sdlc/reviews/baa91bd0d265ea7d.json`（均 0 findings）；TP-RBAC-001 v1.1 独立 Critic 审查通过记录 `.sdlc/reviews/d3dd29be383d6a66.json`（0 findings）；独立 Critic 会话 `ses_d30daff28fferey4fBRV4UzmwZ`；`stage-check --phase G2` exit 0；UIUX-RBAC-001 v1.4 审查通过记录 `.sdlc/reviews/ac30d6365a6e281d.json`；7 份 API 文档与 OpenAPI 无文档级 lint error；仓库级 lint/trace exit 0（0 findings）；TASK 仅 §3 生成区/§2 校验值机器刷新按升级后 kit 门禁与 CR-IMPACT-SYNC 豁免不视为本次 CR 改写（DB/API 替代文档独立 Critic 记录见上，均 0 findings） | 是 |

### 2.2 自下而上（提交/缺陷/事件 → 需求）

<!-- table:matrix-checks-22 -->

| 检查项 | 判定方式 | 结论 |
| --- | --- | --- |
| 每个代码提交都能映射到任务包，任务包能映射到特性，特性有唯一主归属模块与总纲 | G5 各 TASK 交付、G6 修复 TASK-DEPT-01-03/TASK-AUDIT-01-03 与 CR-20270102-008 遗留整改 TASK-AUDIT-01-04/TASK-CONFIG-01-02/TASK-CONFIG-02-02 均通过本地 main 提交对应各自 TASK、DELIVERY、计划与 JUnit 证据（未推送）；CR-20270102-006/007/008 记录缺陷修复、TC 回填与遗留整改影响链路 | 是 |
| 每个测试用例都能映射到验收标准/功能需求与特性，无孤立用例 | G6 已执行 291 条 TC（接口 261、契约 7、集成 19、E2E/系统 3、文档核验 1），每条均在“关联验收标准”列引用所属 FEAT 的真实 AC，173 条 AC 全部被引用；10 份 TC 升 v1.1 回填结果「通过」与真实 JUnit/E2E/axe 证据（TC-ROLE-02-017/018/022 证据绑定规范化），CR-20270102-007 记录活文档回填；CR-20270102-008 新增补充回归测试映射 AC 不改变 TC 设计；trace --repo-root . --junit .sdlc/evidence 退出码 0 findings=0 | 是 |
| 每份测试报告都能映射到测试计划、测试用例集、特性，失败用例关联缺陷 | TR-RBAC-v1.0.0 v1.3 明确依据 TP-RBAC-001 v1.1 与 10 份 TC 用例集 v1.1，覆盖 10 个 FEAT 的 291 条 TC/173 条 AC；11 个缺陷 BUG-RBAC-001 至 011 均修复关闭并在 TR §4 关联回归证据；无失败用例需关联未关闭缺陷 | 是 |
| 每个缺陷都能映射到特性/验收标准/用例，并有修复任务包与回归验证 | docs/testing/rbac/rbac-bugs.md v1.3 登记 BUG-RBAC-001（FEAT-DEPT-01、AC-DEPT-01-01、TASK-DEPT-01-03，严重）与 BUG-RBAC-002/003（FEAT-AUDIT-01、AC-AUDIT-01-01/02、TASK-AUDIT-01-03，一般）；新增周期缺陷登记 `docs/testing/rbac/rbac-20270102-bugs.md` v1.1 登记 BUG-RBAC-004 至 011（FEAT-AUDIT-01/FEAT-CONFIG-01/FEAT-CONFIG-02 对应 AC 与 TASK-AUDIT-01-04/TASK-CONFIG-01-02/TASK-CONFIG-02-02，一般 4、提示 4）；均经 CR-20270102-006/008、TDD 红→绿或如实直接绿覆盖与真实回归验证；独立 Critic 审查与关闭结论以 `.sdlc/reviews/` 实际记录为准，回归证据见 BUG 文档与五份修复 DELIVERY | 是 |
| 每个发布计划都能映射到测试报告、特性、任务包，发布范围无未验证项 | G7 阶段产出 RELEASE 并校验范围 | 不适用 |
| 每个故障复盘/安全事件都能映射到发布版本（如相关）、涉及特性/任务包，改进项落到任务包或文档并登记在本表 §4 | G7/G8 阶段按需产出 INCIDENT/SECURITY 并登记 | 不适用 |
| 代码/配置/数据库变更均有可反查的任务包；任务包完成不代表特性已验收 | G5/G6 代码与测试变更均可反查至 22 个 TASK（含缺陷修复 TASK-DEPT-01-03/TASK-AUDIT-01-03 与 CR-20270102-008 新增 TASK-AUDIT-01-04/TASK-CONFIG-01-02/TASK-CONFIG-02-02）、DELIVERY 与计划；数据库无新增/修改 DDL，配置无变更；task-list v3.17 与追溯矩阵主表任务包列一致；任务包完成不代表特性已验收，最终准入由 TR-RBAC-v1.0.0 §7 给出 | 是 |

## 3. 跨模块引用登记

<!-- table:traceability-cross-ref -->

| 特性 | 主归属模块 | 引用方模块 | 引用类型 | 说明 |
| --- | --- | --- | --- | --- |

## 4. 事件与改进项追溯

<!-- table:traceability-events -->

| 事件编号 | 类型 | 关联发布版本 / 发布计划 | 涉及特性 | 涉及任务包 | 改进项 | 落地文档 / 任务包 | 状态 | 备注 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v4.0 | 2026-12-26 | sdlc-kit | 最小 v4 基线：保留追溯主表、17 项覆盖检查与事件追溯，去除流程字段 |
| v4.1 | 2026-12-29 | Agent（用户确认） | G1 需求基线：填充 10 个 FEAT 主追溯行与 17 项检查阶段结论 |
| v4.2 | 2026-12-30 | Agent（用户确认） | G2 设计基线：回填 10 个 FEAT 的技术方案列 TD-RBAC-001，更新功能需求实现归属与接口/表基线阶段结论 |
| v4.3 | 2026-12-30 | Agent（用户确认） | 响应第三方评审 M1–M12：修正技术方案/设计列与接口列口径，补齐 TD-RBAC-001、ADR-0001 至 ADR-0009 与各 FEAT 接口项映射 |
| v4.4 | 2026-12-30 | Agent（用户确认） | 修复 minor R1：从 ROLE-02/CONFIG-01/CONFIG-02/AUDIT-01 接口列移除平台组件 IF-AUTH-09/IF-ROLE-12，与 TD §3.1/§4.3 口径一致 |
| v4.5 | 2026-12-30 | Agent（用户确认） | G2 数据库设计基线：回填 DB-RBAC-001 覆盖 17 张业务表设计文档与注释的核对证据；API/OpenAPI 仍按条件在后续设计任务产出后核对 |
| v4.6 | 2026-12-30 | Agent（用户确认） | G2 Critic 阻断整改（CR-20261230-001）：DB-RBAC-001 替代版本 v1.6 与原 v1.5 归档，同步更新表设计文档覆盖证据 |
| v4.7 | 2026-12-30 | Agent（用户确认） | G2 API 与 OpenAPI 3.1 契约基线：新增 API-RBAC-001 至 API-RBAC-007 与 7 份 `.openapi.yaml`、`docs/00-governance/error-codes.yaml` 及 API grilling 记录 Q-API-01 至 Q-API-08；回填接口/契约覆盖核对结论为“是”并登记独立 Critic 审查通过记录 |
| v4.8 | 2026-12-31 | Agent（用户确认） | G2 L2 第三方评审整改（CR-20261231-001）：ADR-0006 v1.3、TD-RBAC-001 v1.6、DB-RBAC-001 v1.7 替代版本发布与原版本归档；API-RBAC-001/002/007 按 L2 findings 修订、API-RBAC-003 至 006 同步 DB 版本引用；错误码补充 100008、170004；回填最新独立 Critic 审查通过记录 |
| v4.9 | 2026-12-31 | Agent（用户确认） | G2 API L1 第三方评审整改（CR-20261231-002）：TD-RBAC-001 v1.7、DB-RBAC-001 v1.8、ADR-0006 v1.4、ADR-0009 v1.4 替代版本发布与原版本归档；幂等键接口级共享+认证用户标识指纹、重置密码 user_account.version 响应、审计偏移超限拒绝不自动切换（覆盖 Q-API-06 原表述）、菜单删除递增角色版本；API-RBAC-001 至 007 与 OpenAPI、error-codes 100006/130009/150002/170002 同步；回填 L1 整改后独立 Critic 记录 |
| v4.10 | 2026-12-31 | Agent（用户确认） | G2 UIUX 筛选缺口整改上游同步（CR-20261231-003）：API-RBAC-001/006 v1.1 与 DB-RBAC-001 v1.9 替代版本发布并归档旧版本；更新 API/DB 文件路径、OpenAPI 名称与版本引用；新增筛选参数长度上限与空串视同未传口径；独立 Critic 审查记录以 `.sdlc/reviews/` 实际提交结果为准 |
| v4.11 | 2026-12-31 | Agent（用户确认） | G2 UIUX 交付（UIUX-RBAC-001）：10 个 FEAT 技术方案/设计列补充 UIUX-RBAC-001，回填 UIUX 设计覆盖结论为“是”；补登 CR-20261231-003 上游审查通过记录与 UIUX 审查通过记录 `.sdlc/reviews/ac30d6365a6e281d.json`（含 1 条非阻断 minor 遗留）；交互/视觉评审与实机走查仍待后续阶段执行 |
| v4.12 | 2026-12-31 | Agent（用户确认） | 关闭 G2 UIUX 与 CR-003 非阻断 minor：UIUX-RBAC-001 升 v1.1 增补 `--ric-icon-sm/md/lg` 图标尺寸令牌并同步自检；CR-20261231-003 升 v1.2 在 §2 登记 5 份活动兄弟 API 文档及 OpenAPI 对 DB-RBAC-001 v1.8 的历史引用遗留（同级/核对无需修改，后续 CR 统一同步）；两文档均重新经全新独立 Critic 复审通过（0 findings），更新审查记录描述 |
| v4.13 | 2026-12-31 | Agent（用户确认） | 响应第三方评审报告 UIUX-RBAC-001-L1（3 major）及复审问题：UIUX-RBAC-001 升 v1.2（P04 权限组合/只读判定/抽屉结构与依赖降级、P12 确定性返回规则与状态表、100005 按场景文案并区分新增无 version 与带 version 操作、统一返回入口命名、P04 焦点顺序与视觉一致）；独立 Critic 复审通过（record `ac30d6365a6e281d.json`，1 条非阻断 minor 遗留：P04 场景①括注未列「启用」） |
| v4.14 | 2026-12-31 | Agent（用户确认） | 响应第三方评审报告 UIUX-RBAC-001-L2（4 项 minor）并关闭上轮遗留 minor：UIUX-RBAC-001 升 v1.3（拆分 P11 查询/导出 170001 校验与文案；统一 P07 100007 三处文案；P03 角色选项按 enableStatus=ENABLED/pageSize=200 循环翻页全量加载并区分缺少 sys:role:list 与加载失败提示；P01 110003/110004 清空并刷新验证码、110005 保留当前 captchaId；P04 场景①括注补「启停」）；独立 Critic 复审通过（record `ac30d6365a6e281d.json`，0 findings） |
| v4.15 | 2026-12-31 | Agent（用户确认） | 提交前版本控制合规整改：UIUX-RBAC-001 升 v1.4 移除文档中第三方参考设计本地路径引用（grilling 记录 source 同步移除本地路径），设计口径与行为不变；独立 Critic 复审通过（record `ac30d6365a6e281d.json`，0 findings） |
| v4.16 | 2026-12-31 | Agent | G3 测试设计基线：产出 TP-RBAC-001 与 10 份 TC 用例集（173 条 AC 全覆盖、291 条 TC）；回填主表“用例”列与 2.1 第 7 项、2.2 第 2 项检查结论；TASK 与 TASKLIST 缺口登记为 G3 待补项，未代写 |
| v4.17 | 2026-12-31 | Agent | G3 任务拆解基线：新建 docs/tasks/rbac/ 14 个 TASK 与 task-list.md，回填主表“任务包”列（10 个特性全覆盖、173 条 AC 无遗漏）与 2.1 任务包覆盖检查结论为是；TP/TC 未修改 |
| v4.18 | 2026-12-31 | Agent | 响应 ROLE-02-01 独立 Critic 阻断整改：拆分 TASK-ROLE-02-02 承接用户/菜单受保护操作联动与管理端导航/按钮显示 AC-ROLE-02-01、03、04、05、16、17、20，更新主表 FEAT-ROLE-02 任务包列 |
| v4.19 | 2026-12-31 | Agent | 补充拆分 TASK-DEPT-01-02（AC-DEPT-01-07）与 TASK-MENU-01-02（AC-MENU-01-10），更新主表 FEAT-DEPT-01/FEAT-MENU-01 任务包列与任务总数 |
| v4.20 | 2026-12-31 | Agent | 响应第三方 L1 评审 bundle-03/04：新增 TASK-MENU-01-03 承接 AC-MENU-01-07/08 导航联动并更新 FEAT-MENU-01 任务包列与任务总数 |
| v4.21 | 2027-01-01 | Agent | G3 TASK 上下文机器刷新（新投影遵循 §2 需读章节硬上界并支持 §N.M 小数子节）与主表数据表列补齐：经 docpack refresh 刷新 17 个 TASK §3 生成区与 §2 校验值（逐任务 docpack verify 全部通过，覆盖完整）；依据 DB-RBAC-001 v1.9 的 17 张业务表、各 FEAT 关联 TASK §1 数据表列表与 TD-RBAC-001 §6 数据主权，补齐主表 10 个 FEAT 的“数据表”列；主表 16 列结构、锚点、17 项检查结论与证据列保持不变 |
| v4.22 | 2027-01-01 | Agent（用户确认） | 基线遗留问题整改（CR-20270101-001）：TP-RBAC-001 v1.1 按 G3 已完成事实更新 TASK/TASKLIST 与准入表述（17 个 TASK、task-list.md v1.5，原 v1.0 归档 docs/.archive/20270101/）；DB-RBAC-001 v1.10 修正依据证据路径仅引用真实存在记录、表/字段/索引不变（原 v1.9 归档 docs/.archive/20270101/）；API-RBAC-001/006 v1.2 与 API-RBAC-002/003/004/005/007 v1.1 同步 DB-RBAC-001 v1.10 引用并归档旧文档与同名 OpenAPI（接口契约语义不变）；登记历史 CR 元数据差异与历史 review 缺 coverage 限制；协调者修复 CR-IMPACT-SYNC/BASELINE-IMMUTABLE 判定不一致并升级 kit 门禁后 lint/trace/change impact 均 exit 0（0 findings），TASK 仅 §3 生成区/§2 校验值机器刷新按新门禁豁免不视为本次 CR 改写；新替代文档审查记录待协调者提交后回填 |
| v4.23 | 2027-01-01 | Agent（用户确认） | 回填 CR-20270101-001 系列 10 份新文档独立 Critic 评审通过记录（CR ce0d3fa03c164960、TP d3dd29be383d6a66、DB f972a5341d353558、7 份 API 1796299619c35e1b/37e04b60d546b984/772d6443e5163113/94ef55bac336f8b0/a6ea59aae2f34a1e/dd1bfd585852903b/baa91bd0d265ea7d），0 findings；复跑 lint/trace/stage-check G0–G3 全部 exit 0、17 个 TASK docpack verify exit 0、change impact complete=true |
| v4.24 | 2027-01-02 | Agent（用户确认） | G6 集成测试与验收回填：主追溯表 10 条 FEAT 行更新为已验收、测试报告 TR-RBAC-v1.0.0、FEAT-DEPT-01 任务包补 TASK-DEPT-01-03 并关联 BUG-RBAC-001、FEAT-AUDIT-01 任务包补 TASK-AUDIT-01-03 并关联 BUG-RBAC-002/003、代码提交列记录本地 main 提交（未推送）；17 项检查回填 2.1 第 7/8 项与 2.2 第 1–4/7 项为「是」并附 G6 真实执行证据（291/291 TC 通过、173/173 AC、3 个 BUG 关闭、trace/lint exit 0）；引用 CR-20270102-006/007、TR-RBAC-v1.0.0、rbac-bugs.md v1.1 |
| v4.25 | 2027-01-02 | Agent（用户确认） | 响应 TR/BUG 终审 minor 并同步最终证据：更新检查项引用 task-list v3.14 与 rbac-bugs.md v1.3；BUG-RBAC-001/002/003 关闭记录补充修复后 Playwright E2E 5/5 复跑（2027-01-02T09:36:29Z）；最终后端 JUnit 109 suites/676 testcases、前端 94/513、E2E 5/5、axe 30 次扫描 0 违规；本地提交 ce526c3 未推送 |
| v4.26 | 2027-01-02 | Agent（用户确认） | CR-20270102-008 遗留 minor 整改回填：主表 FEAT-CONFIG-01/02、FEAT-AUDIT-01 任务包列补 TASK-CONFIG-01-02/TASK-CONFIG-02-02/TASK-AUDIT-01-04 并关联 BUG-RBAC-004 至 011；TR 替代版本 v1.3 与新增周期缺陷登记 `rbac-20270102-bugs.md` v1.1 已创建；检查项更新任务数 22、task-list v3.16、后端 111 suites/716 testcases、前端 95 文件/525 用例与 11 个缺陷全部关闭；lint/trace/G0–G6 以实际门禁输出为准 |
| v4.27 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-008 复检 minor 与审查留证口径：task-list 引用更新为 v3.17；缺陷检查项不预填独立 Critic 关闭结论，改为以 `.sdlc/reviews/` 实际记录为准；同步 TASK-CONFIG-01-02 v1.2、DELIVERY v1.1 与 TR v1.3 归档/审查表述；代码与文档本地提交（未推送，仓库实际提交为准） |
