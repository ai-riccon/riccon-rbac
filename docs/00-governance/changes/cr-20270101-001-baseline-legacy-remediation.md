---
code: CR-20270101-001
template_version: v4.0
version: v1.0
title: 基线遗留问题整改：TP 状态更新、DB 证据路径修正与 API DB 引用同步申请
目标文档: TP-RBAC-001、DB-RBAC-001、API-RBAC-001、API-RBAC-002、API-RBAC-003、API-RBAC-004、API-RBAC-005、API-RBAC-006、API-RBAC-007
目标章节: TP-RBAC-001 §1、§3、§5、§6、§8、变更记录；DB-RBAC-001 §1 依据行、变更记录；API-RBAC-001 至 API-RBAC-007 §1 依据行与契约文件、变更记录
提出时间: 2027-01-01
优先级: P1
---

# 基线遗留问题整改：TP 状态更新、DB 证据路径修正与 API DB 引用同步申请

## 1. 问题

基线遗留问题整改涉及以下真实存在的事实差异，均经核对仓库内容确认：

1. **TP-RBAC-001 v1.0 过时陈述**：`docs/.archive/20270101/docs/testing/rbac/rbac-tp-001-test-plan.md`（原 v1.0）§1 第 27/31 行称“当前仓库未包含 TASK/TASKLIST，列为 G3 待补项”，§3 称“G3 完整门禁的 TASK/TASKLIST 缺失”，§5、§6、§8 进一步称 G3 完整门禁未满足、系统测试准入被阻断；而仓库实际已产出 17 个 TASK 与 `docs/tasks/rbac/task-list.md`（v1.5），10 个 FEAT 173 条 AC 全覆盖，基线自检 `stage-check --phase G3` exit 0。原表述已与仓库事实不符，须以替代版本按 G3 已完成事实更新，且不得虚构 G4–G8 已完成内容。
2. **DB-RBAC-001 v1.9 依据引用不存在证据路径**：`docs/.archive/20270101/docs/design/rbac/rbac-db-001-architecture-revised-v4.md`（原 v1.9）§1 依据行引用 `.sdlc/review-packs/rbac-db-independent-review-report.md`、`.sdlc/review-packs/rbac-db-independent-review-recheck-report.md` 与 `docs/00-governance/reviews/DB-RBAC-001-L1-critic-report.json`，三者在仓库中均不存在；核查全文其余路径引用均真实存在（如 `.sdlc/reviews/85c53ca266d6622f.json`、各 `.sdlc/grilling/*.json` 与归档路径）。须以替代版本 v1.10 仅修正证据引用，不改变表/字段/索引设计口径。
3. **活动 API 文档 DB 版本引用过期**：`docs/design/rbac/rbac-api-002-user.md`、`rbac-api-003-role.md`、`rbac-api-004-menu.md`、`rbac-api-005-dept.md`、`rbac-api-007-audit.md`（原 v1.0）的文档依据行与同目录 `.openapi.yaml` description 均引用已归档的 DB-RBAC-001（v1.8）；同时 API-RBAC-001/006（原 v1.1）依据引用 DB-RBAC-001（v1.9），本次 DB 升 v1.10 后 v1.9 亦归档，故一并替代为 v1.2 以统一引用当前有效 DB-RBAC-001 v1.10。该整改不改变任何接口路径、请求/响应结构、权限、错误码与幂等语义。
4. **历史 CR 元数据差异（评估登记）**：`CR-20261231-001` frontmatter `version: v1.0` 落后于其变更记录 v1.2；`CR-20261231-002` frontmatter `version: v1.0` 落后于其变更记录 v1.3。经评估 CR 为历史轻量快照，CR 契约目标文档类型不含 CR，替换/归档历史 CR 会破坏既有活动文档“变更来源”引用与历史快照语义，无法按合规替代流程修正；不原地修改、不绕过门禁，在本 CR §4 遗留项登记为“历史元数据差异，已评估无法合规原地修改”。
5. **历史审查记录缺 coverage 字段（登记限制）**：`.sdlc/reviews/` 共 81 份记录中 64 份无 `coverage` 字段（17 份为 gate 升级后新提交记录含 coverage）；历史记录不得追溯篡改或伪造，保留现状并在 §4 遗留项登记为历史证据限制，新记录由新 gate 持久化。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270101-001-baseline-legacy-remediation.md --json` 自动计算目标文档 9 份、实际变更文档 9 份（本 CR 替代版本：API-RBAC-001 至 007、DB-RBAC-001、TP-RBAC-001）与被引用关联文档 28 份（UIUX-RBAC-001、17 个 TASK、10 份 G3 TC 用例集），逐项登记如下；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 与自动清单校验。追溯矩阵与活文档 `docs/00-governance/traceability-matrix.md` 已更新至 v4.22（活文档更新）；`docs/tasks/rbac/task-list.md` 保持 v1.5 未修改。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| API-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-api-001-auth-revised-v2.md`（v1.2）与同目录 `rbac-api-001-auth-revised-v2.openapi.yaml`（OpenAPI info.version 1.2.0）；原 v1.1 文档与 OpenAPI 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-api-001-auth-revised.md` 与 `rbac-api-001-auth-revised.openapi.yaml`；frontmatter 含 version/原文档版本/变更来源/替代文档；依据仅同步 DB-RBAC-001 v1.10（接口路径、请求响应、权限、错误码与幂等语义不变）；change-map 覆盖 API-RBAC-001-01 至 09 全部沿用；独立 Critic 审查记录待协调者安排，未提交前不宣称通过 |
| API-RBAC-002 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-api-002-user-revised.md`（v1.1）与同目录 `rbac-api-002-user-revised.openapi.yaml`（OpenAPI info.version 1.1.0）；原 v1.0 文档与 OpenAPI 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-api-002-user.md` 与 `rbac-api-002-user.openapi.yaml`；frontmatter 含 version/原文档版本/变更来源/替代文档；依据仅同步 DB-RBAC-001 v1.10（接口契约语义不变）；change-map 覆盖 API-RBAC-002-01 至 08 全部沿用；独立 Critic 审查记录待协调者安排，未提交前不宣称通过 |
| API-RBAC-003 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-api-003-role-revised.md`（v1.1）与同目录 `rbac-api-003-role-revised.openapi.yaml`（OpenAPI info.version 1.1.0）；原 v1.0 文档与 OpenAPI 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-api-003-role.md` 与 `rbac-api-003-role.openapi.yaml`；frontmatter 含 version/原文档版本/变更来源/替代文档；依据仅同步 DB-RBAC-001 v1.10（接口契约语义不变）；change-map 覆盖 API-RBAC-003-01 至 13 全部沿用；独立 Critic 审查记录待协调者安排，未提交前不宣称通过 |
| API-RBAC-004 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-api-004-menu-revised.md`（v1.1）与同目录 `rbac-api-004-menu-revised.openapi.yaml`（OpenAPI info.version 1.1.0）；原 v1.0 文档与 OpenAPI 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-api-004-menu.md` 与 `rbac-api-004-menu.openapi.yaml`；frontmatter 含 version/原文档版本/变更来源/替代文档；依据仅同步 DB-RBAC-001 v1.10（接口契约语义不变）；change-map 覆盖 API-RBAC-004-01 至 05 全部沿用；独立 Critic 审查记录待协调者安排，未提交前不宣称通过 |
| API-RBAC-005 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-api-005-dept-revised.md`（v1.1）与同目录 `rbac-api-005-dept-revised.openapi.yaml`（OpenAPI info.version 1.1.0）；原 v1.0 文档与 OpenAPI 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-api-005-dept.md` 与 `rbac-api-005-dept.openapi.yaml`；frontmatter 含 version/原文档版本/变更来源/替代文档；依据仅同步 DB-RBAC-001 v1.10（接口契约语义不变）；change-map 覆盖 API-RBAC-005-01 至 04 全部沿用；独立 Critic 审查记录待协调者安排，未提交前不宣称通过 |
| API-RBAC-006 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-api-006-config-revised-v2.md`（v1.2）与同目录 `rbac-api-006-config-revised-v2.openapi.yaml`（OpenAPI info.version 1.2.0）；原 v1.1 文档与 OpenAPI 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-api-006-config-revised.md` 与 `rbac-api-006-config-revised.openapi.yaml`；frontmatter 含 version/原文档版本/变更来源/替代文档；依据仅同步 DB-RBAC-001 v1.10（接口路径、请求响应、权限、错误码与幂等语义不变）；change-map 覆盖 API-RBAC-006-01 至 17 全部沿用；独立 Critic 审查记录待协调者安排，未提交前不宣称通过 |
| API-RBAC-007 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-api-007-audit-revised.md`（v1.1）与同目录 `rbac-api-007-audit-revised.openapi.yaml`（OpenAPI info.version 1.1.0）；原 v1.0 文档与 OpenAPI 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-api-007-audit.md` 与 `rbac-api-007-audit.openapi.yaml`；frontmatter 含 version/原文档版本/变更来源/替代文档；依据仅同步 DB-RBAC-001 v1.10 并清除正文已归档 DB v1.8 引用（接口契约语义不变）；change-map 覆盖 API-RBAC-007-01 至 05 全部沿用；独立 Critic 审查记录待协调者安排，未提交前不宣称通过 |
| DB-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-db-001-architecture-revised-v5.md`（v1.10），原 v1.9 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-db-001-architecture-revised-v4.md`；frontmatter 含 version/原文档版本/变更来源/替代文档；§1 依据行移除 3 处不存在路径（原第三方评审/复审/L1 报告路径），改为仅引用真实存在的 `.sdlc/grilling/*.json` 与 `.sdlc/reviews/85c53ca266d6622f.json` 等证据；change-map 覆盖 17 张业务表与 `flyway_schema_history` 元数据表共 18 项全部沿用；表/字段/索引与全部设计口径未变更；独立 Critic 审查记录待协调者安排，未提交前不宣称通过 |
| TP-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/testing/rbac/rbac-tp-001-test-plan-revised.md`（v1.1），原 v1.0 原样归档 `docs/.archive/20270101/docs/testing/rbac/rbac-tp-001-test-plan.md`；frontmatter 含 version/原文档版本/变更来源/替代文档；§1/§3/§5/§6/§8 将 TASK/TASKLIST 缺失与 G3 准入阻断过时表述更新为 17 个 TASK 与 docs/tasks/rbac/task-list.md（v1.5）已产出并通过 G3 门禁的事实，保留 G5/G6 未执行口径不虚构 G4–G8；同步 DB-RBAC-001 v1.10 引用；测试范围、291 条 TC 映射、阈值与证据口径不变；change-map 覆盖 5 项；独立 Critic 审查记录待协调者安排，未提交前不宣称通过 |
| UIUX-RBAC-001 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-uiux-001-admin-console.md`（v1.4）：其 DB-RBAC-001 v1.9 引用为 G2 UIUX 设计基线历史版本；本次 DB v1.10 仅修正依据证据路径、不改变表/字段/索引与接口契约语义，UIUX 页面/交互/文案无需变更；未改写该文档 |
| TASK-AUDIT-01-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-audit-01-01-audit-query.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-AUDIT-01-02 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-audit-01-02-export-retention.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-AUTH-01-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-auth-01-01-platform-login.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-AUTH-01-02 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-auth-01-02-session-online.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-AUTH-02-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-auth-02-01-security-policy.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-AUTH-02-02 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-auth-02-02-password-policy.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-CONFIG-01-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-config-01-01-dictionary.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-CONFIG-02-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-config-02-01-parameter.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-DEPT-01-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-dept-01-01-department.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-DEPT-01-02 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-dept-01-02-dept-delete-refs.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-MENU-01-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-menu-01-01-menu.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-MENU-01-02 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-menu-01-02-menu-role-cleanup.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-MENU-01-03 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-menu-01-03-menu-status-nav.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-ROLE-01-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-role-01-01-role.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-ROLE-02-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-role-02-01-authorization.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-ROLE-02-02 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-role-02-02-console-enforcement.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| TASK-USER-01-01 | 下游 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-user-01-01-user.md`：TASK 按规则不改不删；其 §2 原路径定位由归档旧版本解析，任务 write_scope/covers_ac/blocked_by 不因本次依据引用与证据路径修正而改变；未改写该 TASK |
| docs/testing/rbac/audit-feat-01-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/audit-feat-01-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |
| docs/testing/rbac/auth-feat-01-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/auth-feat-01-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |
| docs/testing/rbac/auth-feat-02-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/auth-feat-02-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |
| docs/testing/rbac/config-feat-01-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/config-feat-01-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |
| docs/testing/rbac/config-feat-02-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/config-feat-02-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |
| docs/testing/rbac/dept-feat-01-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/dept-feat-01-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |
| docs/testing/rbac/menu-feat-01-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/menu-feat-01-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |
| docs/testing/rbac/role-feat-01-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/role-feat-01-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |
| docs/testing/rbac/role-feat-02-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/role-feat-02-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |
| docs/testing/rbac/user-feat-01-test-cases.md | 下游 | 核对无需修改 | 核对 `docs/testing/rbac/user-feat-01-test-cases.md`：G3 TC 用例依据中 DB-RBAC-001 v1.9/API 版本的引用为测试设计基线历史版本；本次替代不改变表/字段/索引、接口语义与 173 AC/291 TC 映射，未改写该用例集；历史版本引用已在 CR §4 遗留项登记 |

## 3. 建议

- **TP-RBAC-001 v1.1**：新文件名 `docs/testing/rbac/rbac-tp-001-test-plan-revised.md`，原 v1.0 原样归档 `docs/.archive/20270101/docs/testing/rbac/rbac-tp-001-test-plan.md`；按 G3 已完成事实更新 §1/§3/§5/§6/§8 的 TASK/TASKLIST 与 G3 准入表述（17 个 TASK、task-list.md v1.5、G3 阶段门禁通过），保留 G5/G6 未执行与准入第 4–7 项未满足的事实，不虚构 G4–G8；同步 DB-RBAC-001 v1.10 引用；测试范围、291 条 TC 映射、阈值与证据口径不变。
- **DB-RBAC-001 v1.10**：新文件名 `docs/design/rbac/rbac-db-001-architecture-revised-v5.md`，原 v1.9 原样归档 `docs/.archive/20270101/docs/design/rbac/rbac-db-001-architecture-revised-v4.md`；§1 依据行移除 3 处不存在路径，仅保留真实存在的 grilling 记录与 `.sdlc/reviews/85c53ca266d6622f.json` 等证据并说明原始第三方/L1 报告未随仓库留存；change-map 覆盖 17 张业务表与 flyway 元数据表共 18 项全部沿用；表/字段/索引与其余设计口径不变。
- **API-RBAC-002/003/004/005/007 v1.1（并同步 API-RBAC-001/006 v1.2）**：分别新建保留原编号段的替代文件 `rbac-api-00X-*-revised.md`（API-001/006 为 `rbac-api-001-auth-revised-v2.md`、`rbac-api-006-config-revised-v2.md`）与同名 `.openapi.yaml`，原活动文档与同名 OpenAPI 原样归档到 `docs/.archive/20270101/docs/design/rbac/`；frontmatter 填 `version`/`原文档版本`/`变更来源`/`替代文档`；文档依据行与 OpenAPI description 同步 DB-RBAC-001 v1.10，OpenAPI info.version 按版本惯例升为 1.1.0（API-001/006 为 1.2.0），更新 x-api-doc 与文档绑定/校验命令路径；change-map 完整覆盖各自 API 接口项（全部沿用）；接口契约语义不变。
- **门禁与追溯**：按替代/归档链路运行 lint、trace、change impact 与 17 个 TASK docpack verify；更新追溯矩阵 v4.22 并说明新替代文档待协调者安排独立 Critic 评审；历史 CR 与既有 `.sdlc/reviews` 记录不做修改。

## 4. 处置

处置结论：已实施（TP-RBAC-001 v1.1、DB-RBAC-001 v1.10、API-RBAC-001 v1.2、API-RBAC-002/003/004/005/007 v1.1 替代版本与同名 OpenAPI 已落盘，原活动文档及 OpenAPI 已原样归档至 `docs/.archive/20270101/`，frontmatter/change-map 与追溯矩阵 v4.22 已更新；机器门禁结果以实际命令退出码为准，本 CR 与全部新替代文档的独立 Critic 审查记录待协调者组织全新评审提交，未提交前不得宣称 Critic 通过）。遗留项：

1. **历史元数据差异（已评估无法合规原地修改）**：CR-20261231-001 变更记录已至 v1.2 而 frontmatter version 为 v1.0；CR-20261231-002 变更记录已至 v1.3 而 frontmatter version 为 v1.0。依据：CR 为历史轻量快照，模板/契约不允许以 CR 作为目标文档替换历史 CR，替换/归档会使既有文档 `变更来源` 指向的历史 CR 失效并破坏快照语义；按规则不原地修改、不绕过门禁，保留原样并登记。证据：`docs/00-governance/changes/cr-20261231-001-audit-fail-closed-and-api-contract-sync.md`（frontmatter v1.0，变更记录末行 v1.2）与 `cr-20261231-002-api-contract-l1-upstream-sync.md`（frontmatter v1.0，变更记录末行 v1.3）。
2. **历史审查记录缺 coverage 字段（历史证据限制）**：`.sdlc/reviews/` 既有 81 份记录中 64 份无 `coverage` 字段；不追溯篡改或伪造历史记录，保留现状；新提交记录按新 gate 自动持久化 coverage。
3. **待协调者安排新 Critic 评审**：本次新建/替代的 CR-20270101-001、TP-RBAC-001 v1.1、DB-RBAC-001 v1.10、API-RBAC-001 v1.2、API-RBAC-002/003/004/005/007 v1.1 尚无本版本对应的独立 Critic 通过记录，暂缺以实际提交的 `.sdlc/reviews` 记录为准，不伪造或用旧报告顶替。
4. **下游历史版本引用说明**：UIUX-RBAC-001 v1.4 与 10 份 G3 TC 用例集仍保留 DB-RBAC-001 v1.9（及部分 API 旧版本）的基线依据引用；因 DB-RBAC-001 v1.10 仅修正依据证据路径、不改变表/字段/索引与接口契约语义，且二者不在本次指定整改范围，未改写；如需统一版本号引用可另行发起变更，在本 CR 中如实登记。
5. **工作区基线说明（协调者修复门禁后复核通过）**：协调者修复 `CR-IMPACT-SYNC` 与 `BASELINE-IMMUTABLE` 判定不一致缺陷并升级 kit 门禁后复跑：`lint --repo-root .`、`trace --repo-root .` 均 exit 0（0 findings），`change impact --file 本CR --json` exit 0、`complete=true`、`changed=9`、`related=28`、`missing=0`。当前工作区仍包含上一轮未提交的 17 个 TASK 生成区机器刷新与 task-list v1.5（本 CR 未修改/未回退 TASK，所有 TASK §2 旧路径可解析归档旧版本，17 个 TASK `docpack verify` 实测 exit 0）。本 CR 未修改门禁/脚本/契约，门禁差异由协调者通过 `sdlc-skills` 修复并升级 kit 解决。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-01 | Agent（用户确认） | 初始起草：记录 TP-RBAC-001 过时陈述、DB-RBAC-001 不存在证据路径、API 文档 DB 引用同步（含 API-001/006 一并同步至 v1.10）、历史 CR 元数据差异与历史 review coverage 限制的处置与影响评估 |
