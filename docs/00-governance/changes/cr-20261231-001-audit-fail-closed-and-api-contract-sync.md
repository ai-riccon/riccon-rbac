---
code: CR-20261231-001
template_version: v4.0
version: v1.0
title: 独立审计留痕失败关闭与 API 契约一致性变更申请
目标文档: ADR-0006、TD-RBAC-001、DB-RBAC-001
目标章节: ADR-0006 §3、§5、§6；TD-RBAC-001 §4.5、§5.3、§6.1、§7、§8、§10、§11、§15；DB-RBAC-001 §1.1、§1.4、§2、§3.1、§7、§8、§15
提出时间: 2026-12-31
优先级: P1
---

# 独立审计留痕失败关闭与 API 契约一致性变更申请

## 1. 问题

L2 第三方评审 `.sdlc/review-packs/API-RBAC-001-L2-critic-report.json`、`API-RBAC-002-L2-critic-report.json`、`API-RBAC-007-L2-critic-report.json` 指出 API-RBAC-001/002/007 的以下上游或契约口径缺口，经核对上游 ADR/TD 与 API 文档确认真实存在：

- 上游 ADR-0006 v1.2 §3 与 TD-RBAC-001 v1.5 §7 IF-AUDIT-07 仅覆盖“管理写成功随业务事务、失败独立事务重试告警”，未覆盖无业务事务的独立留痕（查看用户完整信息/完整审计账号、审计导出开始即留痕、导出失败与查看失败审计）写入失败的处置；API-RBAC-002-08、API-RBAC-007-03/04/05 未定义敏感数据返回/导出开始与审计写入的先后顺序及写入失败行为，敏感数据存在无留痕返回或导出的风险（L2 major）。
- ADR-0006 v1.2 §5 对强制下线的登录日志与操作审计要求“分别落库、单方失败补偿”，与 ADR-0003 §3 会话失效协议及 API-RBAC-001-05 的同一 MySQL 本地事务原子提交口径不一致（L2 minor）。
- ADR-0006 v1.2 与 TD-RBAC-001 v1.5 §7 IF-AUDIT-03/04 未约束同步流式导出的时间跨度、并发上限、超时与客户端中断资源释放，叠加筛选条件全可选在 50 并发基线下存在连接池/数据库资源耗尽风险（L2 minor）。
- TD-RBAC-001 v1.5 §7 IF-AUTH-01 “同一来源在有效期内可复用未过期验证码”未界定复用主体；IF-AUTH-08 未写明客户端幂等键生成约束；§6.1/§7/§8 幂等指纹口径未覆盖 loginAccount、realName 以加盐摘要参与异参判定的实现可能（L2 major/minor 的契约依据缺口）。

## 2. 影响

已执行 `sdlc-gate change impact --file docs/00-governance/changes/cr-20261231-001-audit-fail-closed-and-api-contract-sync.md --json` 自动计算目标文档（ADR-0006、TD-RBAC-001、DB-RBAC-001）、全部被引用关联文档（ADR-0001 至 ADR-0005、ADR-0007 至 ADR-0009）与缺失行后逐项回填本表；CR-IMPACT-SYNC 按 Git 基线实际 diff 校验。下游 API-RBAC-001 至 API-RBAC-007（其中 001/002/007 同步语义与错误码，003 至 006 仅同步 DB 版本引用）与 `docs/00-governance/error-codes.yaml` 的新增版本同步修订列于 §3 建议及 API 文档 §1 差异登记，均为未提交新文档，不在 Git 基线关联方清单内。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| ADR-0006 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-adr-0006-audit-consistency-revised.md`（v1.3），原 v1.2 原样归档 `docs/.archive/20261231/docs/design/rbac/rbac-adr-0006-audit-consistency.md`；frontmatter 含原文档版本/变更来源/替代文档，change-map 登记 §3/§5 修改；lint exit 0；独立 Critic 审查记录以 `.sdlc/reviews/` 中本版本 target_hash 对应的实际记录为准（未通过前不得宣称通过） |
| TD-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-td-001-architecture-revised.md`（v1.6），原 v1.5 原样归档 `docs/.archive/20261231/docs/design/rbac/rbac-td-001-architecture.md`；change-map 覆盖 78 个接口项（8 项修改、70 项沿用）；lint exit 0；独立 Critic 审查记录以 `.sdlc/reviews/` 中本版本 target_hash 对应的实际记录为准（未通过前不得宣称通过） |
| ADR-0001 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0001-modular-monolith.md`：本次 CR 仅调整审计独立留痕失败处置、强制下线事务口径、导出约束、验证码复用主体与幂等指纹口径，不改变模块划分、部署单元与架构边界；引用 TD-RBAC-001 编号不变；lint 通过 |
| ADR-0002 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0002-tech-stack.md`：未变更技术栈、依赖版本或构建约束；引用 TD-RBAC-001 编号不变；lint 通过 |
| ADR-0003 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0003-session-state-store.md` §3：TD-RBAC-001 v1.6 强制下线改为同一 MySQL 本地事务原子提交并与 ADR-0003 §3 会话失效协议对齐，Redis 活跃索引提交后清理、重试、告警与待补偿口径未变；ADR-0003 无需修改；lint 通过 |
| ADR-0004 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0004-password-hashing-mfa.md`：未变更密码散列、MFA 偏离或密码复杂度策略；改密幂等键客户端约束与密码策略无关；引用 TD-RBAC-001 编号不变；lint 通过 |
| ADR-0005 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0005-permission-live-evaluation.md`：未变更权限实时求值、数据范围与菜单可见性规则；引用 TD-RBAC-001 编号不变；lint 通过 |
| ADR-0007 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0007-deletion-retention.md`：未变更逻辑删除、个人信息清除、会话保留或审计保留规则；引用 TD-RBAC-001 编号不变；lint 通过 |
| ADR-0008 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0008-integration-identity.md`：未变更接入方身份、CORS 来源或业务项目调用边界；引用 TD-RBAC-001 编号不变；lint 通过 |
| ADR-0009 | 同级 | 核对无需修改 | 核对 `docs/design/rbac/rbac-adr-0009-audit-partition-archive.md`：导出 366 天跨度上限覆盖在线分区窗口（约 215 天）且不改变分区、归档、保留与容量基线；月度分区与在线分区≤10 口径未变；lint 通过 |
| DB-RBAC-001 | 下游 | 已同步 | 替代版本 `docs/design/rbac/rbac-db-001-architecture-revised-v2.md`（v1.7），原 v1.6 原样归档 `docs/.archive/20261231/docs/design/rbac/rbac-db-001-architecture-revised.md`；§1.1 上游基线更新为 TD-RBAC-001（v1.6），§1.4 残余风险、§2 DDL 与 §3.1 数据字典同步 `platform_idempotency_record.request_hash` 为业务请求参数 HMAC-SHA-256 摘要口径（覆盖接口白名单业务字段，loginAccount/realName 经服务端受控密钥摘要参与异参比较且不保存明文，密码/验证码/令牌/密钥始终排除，密钥配置与轮换见 TD-RBAC-001 §6.1/§7）；不新增/删除表与字段、索引/分区/权限基线沿用；change-map 覆盖 18 项（platform_idempotency_record 修改、其余沿用）；lint exit 0；独立 Critic 审查记录以 `.sdlc/reviews/` 中本版本 target_hash 对应的实际记录为准（未通过前不得宣称通过） |

## 3. 建议

- ADR-0006 v1.3：新增无业务事务独立留痕“先留痕成功再返回敏感数据/开始流式输出”；独立 MySQL 事务写入最多重试 3 次，仍失败按失败关闭（不返回敏感数据、不开始流式导出）并记录 ERROR 日志与 P1 告警；拒绝类请求失败审计写入失败不改变原拒绝响应；强制下线的 auth_session 状态、登录日志与操作审计同一 MySQL 本地事务原子提交，任一失败整体回滚并删除分别落库/单方补偿口径；导出增加 366 天跨度、startTime/endTime 同时提供或同时省略、单用户 1 个/单实例 10 个并发、300 秒总时长与中断释放连接约束；错误码由 API 文档登记。
- TD-RBAC-001 v1.6：§4.5/§5.3/§6.1/§7/§8（含 8.1 性能容量、8.2 威胁建模、8.3 可用性与交付前验证）/§10/§11/§15 同步上述语义；明确 IF-AUTH-01 服务端每次生成新 captchaId 不按来源去重、同一 captchaId 仅可使用一次、客户端可在有效期内持有用于一次登录提交；IF-AUTH-08 客户端每次改密提交生成新 Idempotency-Key 且同键重放不再次改密；IF-USER-08/IF-AUDIT-05 成功路径先留痕后返回；IF-AUDIT-07 按管理写失败、敏感读取/导出开始即留痕失败关闭、拒绝类与流中断失败审计三类分别定义且不写具体错误码/HTTP 状态；幂等指纹中 loginAccount/realName 仅以服务端受控密钥的 HMAC-SHA-256 摘要参与判定不保存明文（密钥由部署密钥配置注入、不落库/日志/文档/代码，轮换须保证 24 小时存续记录可校验）；导出 366 天跨度、单用户 1/单实例 10 并发、300 秒超时与中断释放连接同步至 §8.1/§8.2/§8.3。
- 下游 DB-RBAC-001 v1.7 同步 `request_hash` 业务请求指纹口径与 TD v1.6 上游基线；API-RBAC-001 至 API-RBAC-007 更新 DB-RBAC-001 版本引用，其中 API-RBAC-001/002/007 同步上述语义与 `docs/00-governance/error-codes.yaml`（100008、170004 等）修订并在 §1 登记差异；DB 不新增字段。

## 4. 处置

处置结论：已实施（ADR-0006 替代版本 v1.3、TD-RBAC-001 替代版本 v1.6 与 DB-RBAC-001 替代版本 v1.7 已落盘，原 v1.2/v1.5/v1.6 已归档，change-map 与 grilling 记录已登记；API-RBAC-001 至 API-RBAC-007 与错误码同步修订；机器门禁与独立 Critic 审查记录以 `.sdlc/reviews/` 实际记录为准，未通过前不得宣称通过）。遗留项：无。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent（用户确认） | 初始起草：记录 L2 第三方评审发现的上游语义缺口与 API 契约整改范围 |
| v1.1 | 2026-12-31 | Agent（用户确认） | 响应独立 Critic 首轮审查：纳入 DB-RBAC-001 v1.7 影响与修订（request_hash HMAC-SHA-256 口径与上游基线）；补充 TD §5.3、§8.1/§8.2/§8.3 范围；将变更影响证据改为如实指向审查记录、不提前宣称通过；明确 HMAC 密钥配置/轮换与流中断失败审计处置 |
| v1.2 | 2026-12-31 | Agent（用户确认） | 响应独立 Critic 第二轮 minor：DB-RBAC-001 目标章节与影响表残余风险引用更正为 §1.4；DB v1.7 残余风险限定为 platform_idempotency_record 快照范围，消除与 §1.2 明文存储偏离记录矛盾 |
