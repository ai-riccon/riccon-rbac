---
code: CR-20261230-001
template_version: v4.0
version: v1.0
title: DB-RBAC-001 G2 独立 Critic 阻断整改替代版本变更申请
目标文档: DB-RBAC-001
目标章节: 1.2、1.4、4.2、6.2、6.3、6.4、8.1、8.3、9
提出时间: 2026-12-30
优先级: P1
---

# DB-RBAC-001 G2 独立 Critic 阻断整改替代版本变更申请

## 1. 问题

`docs/design/rbac/rbac-db-001-architecture.md`（DB-RBAC-001 v1.5）已提交为 `main` 基线，独立 Critic 记录 `.sdlc/reviews/85c53ca266d6622f.json` 判定 `revise`（3 major、6 minor），导致 `stage-check --phase G2` 以 `REVIEW-BLOCKING-FINDINGS` 阻断：

- Major 1（consistency-traceability）：审计查询 IF-AUDIT-01/02 的 `total` 统计口径在 DQ-13/§6.2 缺失；上游 TD §6.2 与 ADR-0009 要求 MySQL 在命中在线分区内返回 total，同时 ADR-0009 §5 明确不在在线接口做全量跨分区聚合；若直接在线全量 `COUNT(*)` 违反《MySQL 数据库设计规范》8.8（大表汇总统计必须使用汇总表或离线计算），文档既未给出合规机制也未登记偏离/CR。
- Major 2（security-readability）：`riccon_rbac_migrator`、`riccon_rbac_archiver`、`riccon_rbac_backup` 为长期常驻授权，未按《MySQL 数据库设计规范》10.3 按有效期授予、到期自动回收并保留授权记录；§9.1 对 migrator 的“非维护窗口执行变更被拒绝”承诺缺少技术机制。
- Major 3（tests-evidence）：核心查询执行计划分析（11.3、6.1）与评审必备提交物（15.1：执行计划分析结果、建表与变更脚本）未齐备，且未按《Agent 协作与交付规约》4.2 与《MySQL 数据库设计规范》15.4 在 §1.2 登记偏离条款编号、原因、影响与验证依据。
- Minor 1：§4.2/§6.2 全量分页约束与 DQ-08 菜单树/部门树全量加载矛盾，未对 8.5 登记树查询边界说明。
- Minor 2：用户列表包含筛选候选总量硬上限 10,000 未定义超限行为与监控不变量。
- Minor 3：DQ-05 未给出“仅本人”（data_scope_type=4）与“无启用角色空范围”数据库侧口径。
- Minor 4：分区自检/发布核对/监控未定义按 `information_schema.PARTITIONS` RANGE 上界计算口径，应急合并分区名非 `pYYYYMM` 会导致按名解析失效。
- Minor 5：跨自然月零点长运行服务缺少当前月分区缺失的运行时防护、告警时限与生产规模 `REORGANIZE PARTITION` 演练项。
- Minor 6：未承接《MySQL 数据库设计规范》10.4 对生产库登录、结构变更、批量数据变更与授权操作的可审计追溯与不少于 180 天保留要求。

依据：Critic 记录 `.sdlc/reviews/85c53ca266d6622f.json`；上游 TD-RBAC-001 §6.2/§10.2、ADR-0009 §5；《MySQL 数据库设计规范》6.1、8.8、10.3、10.4、11.3、15.1、15.3、15.4；《Agent 协作与交付规约》4.2；grilling 记录 `.sdlc/grilling/2026-12-30-rbac-database-design-g2c-remediation.json`（Q-DB-R-10、Q-DB-R-11）。

## 2. 影响

必须评估全部关联文档：先运行 `sdlc-gate change impact --file 本CR路径` 自动得到目标/实际变更文档、全部被引用关联文档与缺失/无效行，再在 change-impact 表逐项登记关系、处置与依据；CR-IMPACT-SYNC 同时按 Git 基线实际 diff 校验（核对无需修改/不适用 与实际改写冲突即报错）。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| DB-RBAC-001 | 本CR修订 | 已同步 | 替代版本 `docs/design/rbac/rbac-db-001-architecture-revised.md`（v1.6），原 v1.5 原样归档 `docs/.archive/20261230/docs/design/rbac/rbac-db-001-architecture.md`；frontmatter 含原文档版本/变更来源/替代文档与 change-map；`change impact --file 本CR` exit 0（complete=true，1 变更/0 关联/0 缺失）；`lint --repo-root .` exit 0（0 error/0 warning）；`trace --repo-root .` exit 1 仅 173 条 G2 允许的 `TRACE-COVERAGE-JUNIT`（0 warning，无其他规则）；`stage-check --phase G2` exit 0；DB 替代版本独立 Critic 通过记录 `.sdlc/reviews/dd3e44a6087083fd.json` |

## 3. 建议

采用 DB 替代版本方式（保留原编号 `DB-RBAC-001` 与文件名编号段，新文件名加 `-revised`，原 v1.5 原样归档）落实整改，不修改上游 TD/ADR 与需求文档：

- 审计 total：采用封顶计数（`SELECT COUNT(*) FROM (SELECT 1 FROM audit_operation_log 或 audit_login_log WHERE 与列表相同的筛选条件且按分区裁剪 LIMIT 10001) t`，按分区裁剪与索引条件执行），≤10,000 返回精确 total，超过返回 10,001 表示 10000+；不做全量在线聚合、不新增表、不登记 8.8 偏离，符合 ADR-0009 §5；G3 验证性能与执行计划（Q-DB-R-10）。
- 账号权限：`riccon_rbac_migrator`、`riccon_rbac_archiver`、`riccon_rbac_backup` 与 `riccon_rbac_cleaner` 统一窗口化临时授权 + 外部定时 `KILL`/`REVOKE`/`ACCOUNT LOCK` 自动回收与审批/回收记录，失败 P1 告警人工兜底；无长期常驻授权，不留 10.3 偏离（Q-DB-R-11）。
- 评估偏离：在 §1.2 登记对《MySQL 数据库设计规范》6.1、11.3、15.1（及 15.3/15.4 评审记录要求）的偏离（条款编号、原因：G2 无接近预期数据量实例/规模数据，上游 TD §10.2 约定 G3 前提供；影响：核心查询执行计划与评审提交物尚未齐备；验证依据：G3 按测试计划回填 MySQL 8.x 执行计划/压测与落盘 Flyway 脚本对象核对；复审条件：G3 不达标按 CR/ADR 调整）。
- 6 项 minor 同步修订：树查询 8.5 边界说明；候选用户超过 10,000 继续分批并告警不静默截断、纳入 §6.4 监控；DQ-05 补“仅本人 `id = ?`”与“空范围不查询直接空分页”；分区自检/监控按 `information_schema.PARTITIONS` RANGE 上界覆盖关系判定（不依赖分区名），明确合并分区按区间覆盖与计入总分区数；缓冲<2 P1 处置时限（当月最后一日前完成）、跨月零点当前月分区自检/写入前校验与 1526 告警处置；§9 增加数据库层 10.4 审计口径与运维手册承接。
- 表结构与 DDL 不新增/删除/修改表（维持 17 张业务表、174 字段、40 个二级索引、既有逻辑删除与分区基线），因此 change-map 对 17 张表标注沿用。

## 4. 处置

处置结论：已实施（替代版本 DB-RBAC-001 v1.6、原文档归档、change-map/变更来源/替代文档字段与 grilling 记录已落盘；机器门禁与独立 Critic 审查记录以 `.sdlc/reviews/` 实际记录为准，未通过前不得宣称通过）。遗留项：无。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草：记录 G2 Critic 3 major/6 minor 整改与 DB-RBAC-001 替代版本变更评估 |
