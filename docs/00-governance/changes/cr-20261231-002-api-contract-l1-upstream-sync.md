---
code: CR-20261231-002
template_version: v4.0
version: v1.0
title: API L1 评审整改与上游幂等/版本/分页口径同步变更申请
目标文档: TD-RBAC-001、DB-RBAC-001、ADR-0006、ADR-0009
目标章节: TD-RBAC-001 §5.2、§6.1、§6.2、§7、§8、§11、§14、§15；DB-RBAC-001 §1.1、§1.4、§2、§3.1、§4.2、§5、§6.2、变更记录；ADR-0006 §3、§5、§6；ADR-0009 §3、§5、§6
提出时间: 2026-12-31
优先级: P1
---

# API L1 评审整改与上游幂等/版本/分页口径同步变更申请

## 1. 问题

2026-12-31 七份 API L1 第三方评审报告（`.sdlc/review-packs/2026-12-31-API-RBAC-001-L1-critic-report.json` 至 `2026-12-31-API-RBAC-007-L1-critic-report.json`）指出以下上游或契约口径缺口，经核对 TD-RBAC-001 v1.6、DB-RBAC-001 v1.7 与 API 文档确认真实存在：

- 幂等键跨用户冲突（001 至 006 共同 major）：API §1 承诺“幂等键按当前认证用户 + 接口隔离、不同用户互不影响”，但 TD §6.1 与 DB `platform_idempotency_record` 唯一键为 `(interface_code, idempotency_key)`、无用户标识列且 DQ-14 仅按接口 + 键查询，承诺无法落库实现。
- 重置密码版本语义冲突（002-06 major）：API 要求 `version` 等于“当前用户 version”（user_account.version），但密码写入 auth_credential 且 DB DQ-02 使用 auth_credential.version 乐观锁，响应 data 为 null 无法返回新版本，导致并发校验失效或客户端误冲突。
- 审计深翻页口径矛盾（007 major）：API-RBAC-007 规定未传 cursor 且偏移 >10000 返回 400/170002 且不自动切换，而 TD §6.2/§7 IF-AUDIT-01/02/§8.1、DB §6.2 与 Q-API-06 原表述为“偏移超过 10000 或提供 cursor 时改用游标分页”，未通过 CR 对齐。
- 审计分页旧口径残留：ADR-0006 v1.3 §3/§5 与 ADR-0009 v1.3 §3/§5 仍写“偏移量超过 10000 或提供 cursor 时改用游标分页 / 前端在深度超过 10000 时切换游标翻页”，与 Q-API-L1-03 重新确认的“偏移 >10000 拒绝且不自动切换游标”口径冲突，需同步修订。
- 菜单删除清理角色授权后角色权限集合版本未递增（004 minor）：IF-ROLE-15 清理 role_menu 是否递增受影响角色 role_info.version 未在 TD/DB/API 闭环。
- 另需同步：API-RBAC-002-05 启停补数据范围/归属前置校验（TD §5.2 与 IF-ROLE-11/IF-USER-05 已要求），API 侧按上游补齐，不改变上游实体基线。

## 2. 影响

已执行 `sdlc-gate change impact --file docs/00-governance/changes/cr-20261231-002-api-contract-l1-upstream-sync.md --json` 自动计算目标文档（TD-RBAC-001、DB-RBAC-001、ADR-0006、ADR-0009）、全部被引用关联文档（ADR-0001 至 ADR-0005、ADR-0007、ADR-0008）与缺失行后逐项回填本表；CR-IMPACT-SYNC 按 Git 基线实际 diff 校验。下游 API-RBAC-001 至 API-RBAC-007、`docs/00-governance/error-codes.yaml` 与 `docs/00-governance/traceability-matrix.md` 为未提交新文档/活文档，同步修订列于 §3 建议及 API 文档 §1 差异登记。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TD-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-td-001-architecture-revised-v2.md`（v1.7），原 v1.6 原样归档 `docs/.archive/20261231/docs/design/rbac/rbac-td-001-architecture-revised.md`；frontmatter 含原文档版本/变更来源/替代文档；change-map 覆盖 78 个接口项（7 项修改：IF-AUTH-12、IF-USER-05、IF-USER-06、IF-MENU-05、IF-ROLE-15、IF-AUDIT-01、IF-AUDIT-02；71 项沿用）；§11 ADR-0006/ADR-0009 引用同步为 v1.4（审计分页口径）；lint 与独立 Critic 记录以 `.sdlc/reviews/` 实际记录为准（未通过前不得宣称通过） |
| DB-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-db-001-architecture-revised-v3.md`（v1.8），原 v1.7 原样归档 `docs/.archive/20261231/docs/design/rbac/rbac-db-001-architecture-revised-v2.md`；同步 §1.1 TD v1.7、§1.4 残余风险与 Q-DB-R-12、§2 request_hash 注释、§3.1 数据字典、DQ-02/DQ-10/DQ-14、§5、§6.2 与变更记录；不新增/删除表或字段；change-map 覆盖 18 项（platform_idempotency_record、auth_credential、user_account、role_info 修改，其余沿用）；lint 与独立 Critic 记录以 `.sdlc/reviews/` 实际记录为准（未通过前不得宣称通过） |
| ADR-0006 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-adr-0006-audit-consistency-revised-v2.md`（v1.4），原 v1.3 原样归档 `docs/.archive/20261231/docs/design/rbac/rbac-adr-0006-audit-consistency-revised.md`；§3/§5/§6 审计分页口径改为浅翻页偏移≤10000、未传 cursor 且偏移 >10000 返回分页参数错误且不自动切换游标、深翻页须从浅页响应 nextCursor 读取 cursor；change-map 追加修改行；lint 与独立 Critic 记录以 `.sdlc/reviews/` 实际记录为准（未通过前不得宣称通过） |
| ADR-0009 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-adr-0009-audit-partition-archive-revised.md`（v1.4），原 v1.3 原样归档 `docs/.archive/20261231/docs/design/rbac/rbac-adr-0009-audit-partition-archive.md`；§3/§5/§6 同步浅翻页偏移≤10000、未传 cursor 且偏移 >10000 返回分页参数错误且不自动切换游标、前端须在接近上限前改用 nextCursor 游标翻页；change-map 登记修改行；lint 与独立 Critic 记录以 `.sdlc/reviews/` 实际记录为准（未通过前不得宣称通过） |
| ADR-0001 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0001-modular-monolith.md`：本次 CR 仅调整幂等键共享与指纹、重置密码版本、审计分页拒绝、菜单删除角色版本与数据范围校验口径，不改变模块划分与部署边界；lint 通过 |
| ADR-0002 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0002-tech-stack.md`：未变更技术栈或依赖版本；lint 通过 |
| ADR-0003 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0003-session-state-store.md`：重置密码/启停失效会话仍按 ADR-0003 §3 同一 MySQL 本地事务提交后清理 Redis，未改变会话状态与补偿协议；lint 通过 |
| ADR-0004 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0004-password-hashing-mfa.md`：密码仍只存 BCrypt 散列；重置密码版本递增不改变散列与密码策略；lint 通过 |
| ADR-0005 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0005-permission-live-evaluation.md`：权限实时求值与数据范围算法未变；菜单删除递增受影响角色 version 仅强化实时权限变更的并发版本表现；lint 通过 |
| ADR-0007 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0007-deletion-retention.md`：未改变逻辑删除、个人信息清除与保留策略；lint 通过 |
| ADR-0008 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0008-integration-identity.md`：未改变接入方身份与调用边界； lint 通过 |


## 3. 建议

- TD-RBAC-001 v1.7 / DB-RBAC-001 v1.8（替代版本，原 v1.6/v1.7 归档 `docs/.archive/20261231/`）：
  - 幂等：保持 `platform_idempotency_record` 表结构不变，明确幂等键空间按接口维度全局共享；请求指纹以认证用户标识 + 接口白名单业务字段共同计算服务端受控密钥 HMAC-SHA-256（认证用户标识仅进入摘要，不单独落列/不保存明文）；同一接口同键跨用户复用必异指纹，返回 409/100006 冲突拒绝且不重放他人响应，同一用户同键同参重放首次响应。
  - 重置密码：明确 `user_account.version` 为用户模块对外乐观锁版本；重置密码请求 `version` 校验 `user_account.version`，同一本地事务内递增 `user_account.version` 与 `auth_credential.version`、更新凭证、失效全部会话并写审计，响应返回 `userId` 与更新后的 `user_account.version`。
  - 审计分页：浅翻页偏移 ≤10000；未传 cursor 且偏移 >10000 返回分页参数错误、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor（覆盖 Q-API-06 原表述）。
  - 菜单删除：IF-ROLE-15 清理 role_menu 同事务将受影响角色（去重）的 `role_info.version` 各加 1；IF-MENU-05/IF-USER-05 同步明确。
- ADR-0006 v1.4 / ADR-0009 v1.4（替代版本，原 v1.3 归档 `docs/.archive/20261231/`）：同步审计深翻页口径为浅翻页偏移≤10000；未传 cursor 且偏移 >10000 返回分页参数错误、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize；前端须在接近上限前改用 nextCursor 游标翻页；清理 Q-API-06 原“偏移>10000 自动改用游标”在 ADR 中的残留表述。
- 下游 API-RBAC-001 至 API-RBAC-007、`docs/00-governance/error-codes.yaml` 与 `docs/00-governance/traceability-matrix.md` 按修订后的 TD/DB/ADR 同步（追溯矩阵已更新至 v4.9 登记 CR-20261231-002、替代版本与归档链）；API 侧其余 finding（002-05 数据范围、002 roleIds maxItems=1000、非审计列表偏移 ≤10000、003 menuIds DIRECTORY=130009、非 CUSTOM customDeptIds 忽略清空、004 parentId="0" 虚拟根跳过 140005/140011、005 CreateDept parentId="0" 返 150002、007 导出请求体空对象 {}）为契约层精确化，不改上游实体或表结构；API-RBAC-001/002/007 历史差异登记中的 CR-20261231-001 引用更正为 TD-RBAC-001 v1.6（v1.7 由本 CR 产生）。

## 4. 处置

处置结论：已实施（TD-RBAC-001 替代版本 v1.7、DB-RBAC-001 替代版本 v1.8、ADR-0006 替代版本 v1.4 与 ADR-0009 替代版本 v1.4 已落盘，原 v1.6/v1.7/v1.3 已归档，change-map 与 grilling 记录已登记；API-RBAC-001 至 API-RBAC-007、`docs/00-governance/error-codes.yaml` 与 `docs/00-governance/traceability-matrix.md`（v4.9）同步修订；机器门禁与独立 Critic 审查记录以 `.sdlc/reviews/` 实际记录为准，未通过前不得宣称通过）。遗留项：无。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent（用户确认） | 初始起草：记录 API L1 七份报告引发的上游口径同步与契约整改范围 |
| v1.1 | 2026-12-31 | Agent（用户确认） | 响应上游独立 Critic 首轮审查：纳入并修订 ADR-0006 v1.4 与 ADR-0009 v1.4 审计分页口径；更新 TD §11 ADR 引用；如实登记追溯矩阵 v4.9 同步；更正 API-RBAC-001/002/007 历史 CR-001 引用的 TD 版本为 v1.6 |
| v1.2 | 2026-12-31 | Agent（用户确认） | 响应上游独立 Critic 第二轮：ADR-0009 §3 删除“偏移超过 10000 或提供 cursor”旧触发条件残留；修正 ADR 目标章节（移除不存在的 §15）；追溯矩阵 v4.9 对尚未复检通过的 CR/ADR/TD/DB 记录改为以 `.sdlc/reviews/` 实际提交结果为准，不复述不存在的通过记录 |
| v1.3 | 2026-12-31 | Agent（用户确认） | 响应上游独立 Critic 第三轮 minor：将 CR 目标章节与 §2 DB-RBAC-001 行中的不存在 §15 更正为“变更记录”，与 DB 实际章节一致 |
