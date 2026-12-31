---
code: CR-20261231-003
template_version: v4.0
version: v1.2
title: 在线会话与字典项列表筛选查询参数补齐申请
目标文档: API-RBAC-001、API-RBAC-006、DB-RBAC-001
目标章节: API-RBAC-001 §1、§2.2、§2.3、§4、变更记录；API-RBAC-006 §1、§2.2、§2.3、§4、变更记录；DB-RBAC-001 §1.2、§1.4、§4.2、§6.2、§6.3、§6.4、变更记录
提出时间: 2026-12-31
优先级: P1
---

# 在线会话与字典项列表筛选查询参数补齐申请

## 1. 问题

在 `sdlc-to-uiux` 设计管理端界面时（`Q-UIUX-04`，`.sdlc/grilling/2026-12-31-rbac-uiux-design.json`），发现 UI/UX 设计规范 4.4「列表数据可能超过 20 条时必须提供筛选或搜索」与两处上游接口能力存在缺口：

- 在线会话列表 API-RBAC-001-04（IF-AUTH-04，`GET /v1/auth/online-sessions`）当前仅支持 `pageNum`/`pageSize` 分页，无按登录账号或来源地址筛选参数；而在线会话容量基线为 1,000 个，默认每页 20 条，无法在界面上按账号/来源地址查询目标会话（`docs/design/rbac/rbac-api-001-auth.md` v1.0 §2.3）。
- 字典项列表 API-RBAC-006-06（IF-CONFIG-06，`GET /v1/dict-types/{dictTypeId}/items`）当前仅支持 `pageNum`/`pageSize` 分页，无按字典项标签或值筛选参数；字典项总量上限 20,000 个，单个类型下可能超过 20 条，无法在界面上按标签/值查询目标字典项（`docs/design/rbac/rbac-api-006-config.md` v1.0 §2.3）。

经用户 2026-12-31 grilling 确认（`Q-UIUX-04`、`Q-UIUX-09`、`Q-UIUX-10`）：不采用前端拉取全部页或仅筛选当前页的降级方案，先由本 CR 修订两份 API 文档与同目录 OpenAPI 契约，增加可选筛选查询参数并保持向后兼容；不改动路径、响应结构、权限标识与错误码。独立 Critic 首轮审查发现 DB-RBAC-001 v1.8 §1.2/§4.2 明确“仅用户列表按包含筛选、字典列表按精确等值”，DQ-18 查询无 `item_label`/`item_value` 谓词，与新增 `itemLabel` 包含筛选和 `itemValue` 精确筛选冲突；经用户 2026-12-31 grilling 确认（`Q-DB-UIUX-01`、`Q-DB-UIUX-02`，`.sdlc/grilling/2026-12-31-rbac-database-filter-sync-remediation.json`），本 CR 同步将 DB-RBAC-001 替代修订为 v1.9（原 v1.8 归档），补充字典项筛选查询路径、键集分批与筛选后 total 口径，不新增/删除表、字段或索引；并明确 4 个新增查询参数长度上限（`loginAccount`/`sourceIp` 64、`itemLabel` 128、`itemValue` 100）、空串或纯空白视同未传、超长返回 400/100001、`sourceIp` 不校验 IP 格式。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20261231-003-online-session-dict-item-filter-params.md --json` 自动计算目标文档（API-RBAC-001、API-RBAC-006、DB-RBAC-001）、实际变更文档（两份替代版本 API 文档与一份替代版本 DB 文档）与全部被引用关联文档，并按结果逐项登记本表；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 校验。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| API-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-api-001-auth-revised.md`（v1.1）与同目录 `rbac-api-001-auth-revised.openapi.yaml`（1.1.0），原 v1.0 文档与 OpenAPI 原样归档 `docs/.archive/20261231/docs/design/rbac/`；API-RBAC-001-04 新增可选查询参数 `loginAccount`（登录账号包含筛选，≤64）与 `sourceIp`（来源地址精确筛选，≤64，不校验 IP 格式），空串或纯空白视同未传，超长返回 400/100001；同传按 AND，未传保持全量分页，`total` 为命中筛选条件总数；路径/权限/错误码/响应结构不变；引用 DB-RBAC-001 v1.9；change-map 覆盖 API-RBAC-001-01 至 09；lint 与独立 Critic 审查记录以 `.sdlc/reviews/` 实际记录为准（未通过前不得宣称通过） |
| API-RBAC-006 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-api-006-config-revised.md`（v1.1）与同目录 `rbac-api-006-config-revised.openapi.yaml`（1.1.0），原 v1.0 文档与 OpenAPI 原样归档 `docs/.archive/20261231/docs/design/rbac/`；API-RBAC-006-06 新增可选查询参数 `itemLabel`（字典项标签包含筛选，≤128）与 `itemValue`（字典项值精确筛选，≤100），空串或纯空白视同未传，超长返回 400/100001；同传按 AND，未传保持全量分页，`total` 为命中筛选条件总数；路径/权限/错误码/响应结构不变；引用 DB-RBAC-001 v1.9；change-map 覆盖 API-RBAC-006-01 至 17；lint 与独立 Critic 审查记录以 `.sdlc/reviews/` 实际记录为准（未通过前不得宣称通过） |
| DB-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-db-001-architecture-revised-v4.md`（v1.9），原 v1.8 原样归档 `docs/.archive/20261231/docs/design/rbac/rbac-db-001-architecture-revised-v3.md`；§1.2 筛选策略、§1.4 Q-DB-UIUX-01/02、§4.2 DQ-18、§6.2、§6.3/§6.4 明确字典项列表 itemLabel 应用层包含匹配（键集 `(display_order, id)` 每批 LIMIT 200，SQL 不使用 LIKE/函数）与 itemValue 精确谓词、AND 组合、筛选后分页前 total、单页≤200/偏移≤10,000、总量 20,000 超限继续分批并 WARN/告警；4 个新增查询参数长度上限 64/64/128/100 与空串视同未传；不新增/删除表、字段或索引（config_dict_item 修改查询路径，其余 16 表沿用）；change-map 覆盖 17 张表 + flyway 元数据表；lint 与独立 Critic 审查记录以 `.sdlc/reviews/` 实际记录为准（未通过前不得宣称通过） |
| TD-RBAC-001 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-td-001-architecture-revised-v2.md`（v1.7）§7 IF-AUTH-04 与 IF-CONFIG-06 条目：接口项归属、提供方、调用方与能力边界未变，仅同版本向后兼容新增可选查询参数（API 设计规范 6.2），不改变接口项定义、领域模型、数据表或非功能基线；未改写 TD 文档 |
| FEAT-AUTH-01 | 同级 | 核对无需修改 | 核对 `docs/requirements/rbac/auth/auth-feat-01-login-session.md` v1.0 FR-AUTH-01-06 与 AC-AUTH-01-16：在线会话列表仍返回在线用户账号、登录时间、最后活动时间与来源地址，新增可选筛选不改变业务规则与验收口径；未改写 FEAT |
| FEAT-CONFIG-01 | 同级 | 核对无需修改 | 核对 `docs/requirements/rbac/config/config-feat-01-dictionary.md` v1.0 FR-CONFIG-01-03 与 AC-CONFIG-01-04/05/06：字典项维护与列表按显示顺序升序返回的口径不变，新增可选筛选不改变业务规则与验收口径；未改写 FEAT |
| API-RBAC-002 | 同级 | 核对无需修改 | 活动文档 `docs/design/rbac/rbac-api-002-user.md` 与其 OpenAPI 的 DB-RBAC-001 引用仍写 v1.8；本 CR 替代的 v1.9 仅调整字典项列表查询路径与筛选策略（不新增/删除表、字段或索引，17 张表结构不变），不影响用户接口契约。按基线不原地改写原则本 CR 未修改该文档，历史版本引用登记为已知追溯遗留，建议后续 CR 统一同步引用至 DB-RBAC-001 v1.9 |
| API-RBAC-003 | 同级 | 核对无需修改 | 活动文档 `docs/design/rbac/rbac-api-003-role.md` 与其 OpenAPI 的 DB-RBAC-001 引用仍写 v1.8；v1.9 对角色相关表结构/字段/索引无变更，角色接口契约不受影响。本 CR 未原地改写该基线文档，历史版本引用登记为已知追溯遗留，建议后续 CR 统一同步引用至 DB-RBAC-001 v1.9 |
| API-RBAC-004 | 同级 | 核对无需修改 | 活动文档 `docs/design/rbac/rbac-api-004-menu.md` 与其 OpenAPI 的 DB-RBAC-001 引用仍写 v1.8；v1.9 对菜单相关表结构/字段/索引无变更，菜单接口契约不受影响。本 CR 未原地改写该基线文档，历史版本引用登记为已知追溯遗留，建议后续 CR 统一同步引用至 DB-RBAC-001 v1.9 |
| API-RBAC-005 | 同级 | 核对无需修改 | 活动文档 `docs/design/rbac/rbac-api-005-dept.md` 与其 OpenAPI 的 DB-RBAC-001 引用仍写 v1.8；v1.9 对部门相关表结构/字段/索引无变更，部门接口契约不受影响。本 CR 未原地改写该基线文档，历史版本引用登记为已知追溯遗留，建议后续 CR 统一同步引用至 DB-RBAC-001 v1.9 |
| API-RBAC-007 | 同级 | 核对无需修改 | 活动文档 `docs/design/rbac/rbac-api-007-audit.md` 与其 OpenAPI 的 DB-RBAC-001 引用仍写 v1.8；v1.9 对审计相关表结构/字段/索引无变更，审计接口契约不受影响。本 CR 未原地改写该基线文档，历史版本引用登记为已知追溯遗留，建议后续 CR 统一同步引用至 DB-RBAC-001 v1.9 |

## 3. 建议

- API-RBAC-001 v1.1：IF-AUTH-04（API-RBAC-001-04）新增可选查询参数 `loginAccount`（针对原始登录账号应用层包含匹配，最大长度 64）与 `sourceIp`（来源地址精确筛选，最大长度 64，不校验 IPv4/IPv6 格式）；空串或纯空白视同未传；超过最大长度返回 400/100001；两参数可组合按 AND 过滤；均未传保持现有全量分页；响应 `total` 返回命中筛选条件的总数（筛选后、分页前统计）；排序（登录时间倒序、userId 升序）、分页 `pageNum`/`pageSize`（默认 1/20、最大 200、偏移≤10000）、默认脱敏、权限 `sys:session:list` 与错误码均不变；Redis 不可用仍失败关闭。
- API-RBAC-006 v1.1：IF-CONFIG-06（API-RBAC-006-06）新增可选查询参数 `itemLabel`（标签应用层包含匹配，最大长度 128）与 `itemValue`（字典项值精确筛选，最大长度 100）；空串或纯空白视同未传；超过最大长度返回 400/100001；两参数可组合按 AND 过滤；均未传保持现有全量分页；响应 `total` 返回命中筛选条件的字典项总数（筛选后、分页前统计）；排序（displayOrder 升序、dictItemId 升序）、分页 `pageNum`/`pageSize`（默认 1/20、最大 200、偏移≤10000）、权限 `sys:dict:list` 与错误码均不变。
- DB-RBAC-001 v1.9：同步字典项列表筛选查询策略，不新增/删除表、字段或索引；§1.2/§1.4/§4.2 DQ-18/§6.2/§6.3/§6.4 明确 `itemLabel` 应用层包含匹配（SQL 不使用 `LIKE`/函数，按 `(display_order, id)` 键集每批 `LIMIT 200` 分批过滤/统计，候选受字典项总量上限 20,000 约束，超限继续分批并 WARN/告警）与 `itemValue` 精确等值谓词（列 `item_label VARCHAR(128)`/`item_value VARCHAR(100)` 既有定义满足长度上限）；无 `itemLabel` 时按 `dict_type_id` + 可选 `item_value` 精确谓词数据库侧分页与 `COUNT(*)` 统计 total；有 `itemLabel` 时应用层过滤后统计 total 并截取请求页；单页≤200、偏移≤10,000；`config_dict_item` 在 change-map 标记修改查询路径、表结构沿用，其余 16 张表沿用；TD-RBAC-001 v1.7 核对无需修改。
- 三份替代版本均采用新文件名并保留原编号段与 `code`，原文档分别原样归档到 `docs/.archive/20261231/docs/design/rbac/`；新文档 frontmatter 填 `version`/`原文档版本`/`变更来源`/`替代文档` 并在变更记录章节放置 `change-map` 表；UIUX 定稿引用修订后的 API 文档（API-RBAC-001 v1.1、API-RBAC-006 v1.1）与 DB-RBAC-001 v1.9，并同步追溯矩阵。

## 4. 处置

处置结论：已实施（API-RBAC-001 替代版本 v1.1、API-RBAC-006 替代版本 v1.1 与 DB-RBAC-001 替代版本 v1.9 已落盘并同步同名 OpenAPI 1.1.0 与字典项筛选查询设计，原 v1.0 API 文档/OpenAPI 与 DB v1.8 已原样归档；`change impact` 影响评估已登记；机器门禁与独立 Critic 审查记录以 `.sdlc/reviews/` 实际记录为准，未通过前不得宣称通过）。遗留项：界面交互规范文档按修订后的 API 文档同步全量筛选交互（待办，由后续 UIUX 交付完成）。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent（用户确认） | 初始起草：记录 UIUX 设计 Q-UIUX-04/09/10 触发的在线会话与字典项列表筛选参数补齐范围、影响与上游替代版本处置 |
| v1.1 | 2026-12-31 | Agent（用户确认） | 响应独立 Critic 首轮审查（2 major/2 minor）：纳入 DB-RBAC-001 v1.9 替代修订（字典项应用层包含筛选/精确谓词/筛选后 total/键集分批与容量告警，不新增表字段索引）；补充 4 个查询参数长度上限 64/64/128/100、空串视同未传与超长 100001 边界；更新 API/DB 文档引用；如实登记 UIUX 同步遗留项并移除未定义编号字面量；同步追溯矩阵引用 |
| v1.2 | 2026-12-31 | Agent（用户确认） | 响应独立 Critic 非阻断 minor：在 §2 change-impact 表登记仍引用已归档 DB-RBAC-001 v1.8 的 5 份活动兄弟 API 文档（API-RBAC-002/003/004/005/007）及其 OpenAPI，说明 v1.9 表结构未变更、接口契约不受影响，按基线不原地改写并登记为后续 CR 统一同步的追溯遗留；同步 frontmatter 版本号 |
