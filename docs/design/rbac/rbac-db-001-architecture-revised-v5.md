---
code: DB-RBAC-001
template_version: v4.0
version: v1.10
title: 企业级 RBAC 权限底座数据库设计
所属技术方案: TD-RBAC-001
原文档版本: v1.9
变更来源: CR-20270101-001
替代文档: docs/.archive/20270101/docs/design/rbac/rbac-db-001-architecture-revised-v4.md
---

# 企业级 RBAC 权限底座数据库设计

> 本文档由 Agent 生成，依据：TD-RBAC-001（v1.7）§4.2、§4.4、§4.5、§5.2、§6、§7、§8、§12；PRD-100 第 5、8 节；MOD-AUTH、MOD-USER、MOD-ROLE、MOD-MENU、MOD-DEPT、MOD-CONFIG、MOD-AUDIT 第 7、10 节；FEAT-AUTH-01、FEAT-AUTH-02、FEAT-USER-01、FEAT-ROLE-01、FEAT-ROLE-02、FEAT-MENU-01、FEAT-DEPT-01、FEAT-CONFIG-01、FEAT-CONFIG-02、FEAT-AUDIT-01；ADR-0003、ADR-0004、ADR-0005、ADR-0006、ADR-0007、ADR-0009；《MySQL 数据库设计规范》《安全开发规范》《文档与知识管理规范》《Agent 协作与交付规约》；2026-12-30 数据库设计 grilling 记录（`.sdlc/grilling/2026-12-30-rbac-database-design.json`）Q-DB-01 至 Q-DB-04；2026-12-30 第三方评审整改 grilling 记录（`.sdlc/grilling/2026-12-30-rbac-database-design-remediation.json`）Q-DB-R-01 至 Q-DB-R-04；2026-12-30 第三方复审整改 grilling 记录（`.sdlc/grilling/2026-12-30-rbac-database-design-recheck-remediation.json`）Q-DB-R-05、Q-DB-R-06；2026-12-30 L1 评审整改 grilling 记录（`.sdlc/grilling/2026-12-30-rbac-database-design-l1-remediation.json`）Q-DB-R-07 至 Q-DB-R-09（原始第三方与 L1 评审报告未随仓库留存，引用仅以实际存在的 grilling 结论与审查记录为准）；2026-12-30 G2 Critic 阻断整改（`.sdlc/reviews/85c53ca266d6622f.json`）及 grilling 记录 `.sdlc/grilling/2026-12-30-rbac-database-design-g2c-remediation.json` Q-DB-R-10、Q-DB-R-11 与变更申请 CR-20261230-001（原 v1.5 归档 `docs/.archive/20261230/docs/design/rbac/rbac-db-001-architecture.md`）；2026-12-31 L2 评审上游同步（CR-20261231-001，TD-RBAC-001 v1.6、ADR-0006 v1.3）及 grilling 记录（`.sdlc/grilling/2026-12-31-rbac-api-l2-remediation.json`）：澄清 platform_idempotency_record.request_hash 业务请求指纹可容纳 loginAccount/realName 的服务端受控密钥 HMAC-SHA-256 摘要口径，不新增字段；2026-12-31 API L1 评审上游同步（CR-20261231-002，TD-RBAC-001 v1.7）及 grilling 记录（`.sdlc/grilling/2026-12-31-rbac-tech-design-l1-remediation.json`）：明确幂等键接口级共享与认证用户标识纳入请求指纹摘要（跨用户复用同键按冲突拒绝，无需新增 user_id 列）、重置密码 user_account.version 与 auth_credential.version 同步递增、审计偏移超限拒绝不自动切换游标、菜单删除清理递增受影响角色 role_info.version；2026-12-31 UIUX 筛选缺口整改上游同步（CR-20261231-003，API-RBAC-001/006 v1.1）及 grilling 记录（`.sdlc/grilling/2026-12-31-rbac-uiux-design.json`、`.sdlc/grilling/2026-12-31-rbac-database-filter-sync-remediation.json`）：补充字典项管理列表 IF-CONFIG-06 的 itemLabel 应用层包含筛选、itemValue 精确等值筛选与筛选后 total 口径，不新增/删除表、字段或索引；原 v1.8 归档 `docs/.archive/20261231/docs/design/rbac/rbac-db-001-architecture-revised-v3.md`。2027-01-01 依据证据路径整改（CR-20270101-001）：移除原引用的不存在评审报告路径，仅保留仓库真实存在的 grilling 记录与审查记录（如 `.sdlc/reviews/85c53ca266d6622f.json`），表/字段/索引与其余设计口径不变。本文档范围限定为数据库表结构、字段精度、索引、参照关系、容量、保留、回滚与数据库权限，不定义 HTTP 接口、OpenAPI 契约或业务验收标准。

## 1. 设计前评估（基线引用与差异）

### 1.1 上游基线与范围核对

- 所属技术方案：TD-RBAC-001（v1.7）。表范围引用 §6.1（17 张新增表、数据主权模块、数据级别、业务唯一键与逻辑删除基线、容量与保留基线），架构约束引用 §4.2（模块与数据主权）、§4.4（运行与部署约束）、§4.5（登录/权限/数据范围/审计/初始化/删除链路）、§5.2（聚合与不变量）、§7（接口项）、§8（非功能与安全）、§12（发布与回滚）。
- 上游状态：G1 需求基线（PRD-100、7 个 MOD、10 个 FEAT）与 G2 技术方案基线（TD-RBAC-001、ADR-0001 至 ADR-0009）已通过门禁与独立 Critic；TD §14 无未关闭开放问题；本 DB 未发现需要反向修改上游的缺口，不新增或删除表、不改变数据主权/数据级别/保留期限/月度分区基线。
- 服务与数据库边界：单一部署单元 `riccon-rbac-server` 独占数据库 `riccon_rbac`；17 张表分属 7 个业务模块与平台支撑层，跨模块不直接读写他方数据表，跨模块协作只经 TD §7 登记的公开接口项。
- 需求追溯落点：表结构支撑的 FR/BR/AC 见 TD §3.1/§3.2；本 DB 只细化字段、精度、索引、DDL、容量、保留与回滚，不重写业务规则与验收标准。

### 1.2 与 TD-RBAC-001 §6 基线的细化与差异

| 维度 | TD-RBAC-001 基线（引用） | 本 DB 细化与差异 | 依据 |
| --- | --- | --- | --- |
| 表范围与数据主权 | TD §6.1 列 17 张新增表及数据主权模块 | 表名、数量（17）、数据主权与 TD §6.1 逐项一致；无新增/删除/修改既有表；所有表落位 `riccon_rbac` 单库 | TD §6.1、§4.2 |
| 数据级别 | TD §6.1 四级分类（公开/内部/敏感/高敏感） | 沿用 TD §6.1 对每张表的级别标注并在 §6.1 容量表与 DDL 注释中逐表落位；无级别变更 | TD §6.1、《安全开发规范》3.1 |
| 数据库与字符集 | TD §4.4 要求 utf8mb4、InnoDB、严格模式、统一时区 | 库名 `riccon_rbac`；全库与全部表显式 `utf8mb4` + `utf8mb4_0900_as_cs`（大小写敏感、重音敏感，与账号/编码“按文本精确比较”口径一致）；`ENGINE=InnoDB`；SQL 模式 `STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,ONLY_FULL_GROUP_BY,NO_ENGINE_SUBSTITUTION`；服务器、连接会话与应用时区统一 `+08:00`；时间字段统一 `DATETIME(3)` | TD §4.4、Q-DB-R-01、《MySQL 数据库设计规范》3.3、12.3–12.5 |
| 金额与精确数值 | 无金额类需求 | 本库无金额、比例、费率字段，不使用 FLOAT/DOUBLE/DECIMAL；该项不适用 | 《MySQL 数据库设计规范》3.1 |
| 主键与标识 | TD §6.2 日志主键为 BIGINT UNSIGNED 且由雪花算法生成 | 业务表主键 `BIGINT UNSIGNED AUTO_INCREMENT`；`audit_operation_log`、`audit_login_log` 主键为应用雪花 ID 并采用含分区列的复合主键 `(id, operate_time)`；无业务字段主键、无字符串主键 | TD §6.2、ADR-0009、《MySQL 数据库设计规范》4.1 |
| 逻辑删除 | TD §6.2 业务主数据与关联表 `is_deleted` + `delete_token`；日志/临时表等例外 | 10 张表（`user_account`、`user_role`、`role_info`、`role_menu`、`role_data_scope_dept`、`menu_node`、`dept_node`、`config_dict_type`、`config_dict_item`、`config_param`）使用 `is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0` + `delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0`，业务唯一索引均包含 `delete_token`；7 张表（`auth_credential`、`auth_session`、`auth_security_policy`、`user_init_marker`、`audit_operation_log`、`audit_login_log`、`platform_idempotency_record`）不设逻辑删除字段，按保留/物理清理语义执行，属 ADR-0007 与 Q-DB-02 确认的例外；逻辑删除行清理策略见 §7 | TD §6.2、ADR-0007、Q-DB-02、《MySQL 数据库设计规范》5.4 |
| 字段精度 | TD 仅定义字段语义与部分存储形式，不定义长度 | 细化 `VARCHAR` 长度、`DATETIME(3)`、状态/类型 `TINYINT UNSIGNED`、计数 `SMALLINT/INT UNSIGNED`、哈希 `CHAR(64)`；布尔含义标志统一 `is_` 前缀（`is_password_change_required`、`is_redis_cleanup_pending`、`is_deleted` 等）；所有被索引的字符串列长度不超过 100 字符（`permission_code`、`item_value`、`param_code`、`interface_code`、`idempotency_key` 均为 `VARCHAR(100)`），无需前缀索引；必填业务键不使用空串默认值，标志/状态/类型/时间/版本/可选备注均有默认值（审计/菜单类型默认值仅兜底，应用必须显式取值）；可空字段仅限 `lock_until_time`、`invalid_time`、`permission_code`（目录为 NULL）且逐项注明空值含义 | Q-DB-01、Q-DB-R-01、Q-DB-04、《MySQL 数据库设计规范》2.3、3、5.1、5.3、6.3 |
| 字段命名与引用约定 | TD §6.1/§6.2 按业务实体定义数据；规范 2.3 默认引用字段以被引用表名单数_id 命名 | 按《MySQL 数据库设计规范》1.1 项目现状优先登记统一命名约定：引用字段采用业务语义名 `user_id`（`user_account.id`）、`role_id`（`role_info.id`）、`menu_id`（`menu_node.id`）、`dept_id`（`dept_node.id`）、`dict_type_id`（`config_dict_type.id`）、`operator_id`/`operator_account`（操作人用户）；同一语义跨表同名同类型；与 Java 小驼峰映射统一，不改变表间参照关系 | TD §6.1、《MySQL 数据库设计规范》1.1、2.3、2.5 |
| 筛选与模糊查询策略 | TD §7 IF-USER-01 等与 FR-USER-01-01/BR-USER-01-06 要求账号/姓名包含筛选；规范 8.5 要求分页、8.6 禁止索引字段左/全模糊、8.7 禁止无索引 OR | 采用应用层包含匹配 + 有界分批（Q-DB-R-07，撤销参数化模糊 SQL 方案）：SQL 不在 `login_account`/`real_name`/`item_label` 或其他列使用左/全模糊 `LIKE` 或函数，不登记对 8.6 的偏离。用户列表分两条路径且对外均为 `pageNum/pageSize`（单页≤200）：①无账号/姓名包含筛选时数据库侧确定性分页：`WHERE is_deleted=0 [AND enable_status=?] [AND dept_id IN ...] ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?`，部门集合≤1,000 单查询，>1,000 时按每批≤1,000 拆为互斥分支的 `UNION ALL` 派生表，外层统一 `ORDER BY ... LIMIT ? OFFSET ?` 并 `COUNT(*)`；②有包含筛选时 SQL 仅含 `is_deleted=0`、可选状态、数据范围（仅本人 `id=?` 主键；部门范围部门≤1,000 时 `dept_id IN`、>1,000 时 SQL 不构造超限 `IN` 由应用层过滤；空范围不查询直接空分页）与键集条件 `(create_time, id) < (?, ?)`，按 `ORDER BY create_time DESC, id DESC LIMIT 200` 分批读取，应用层对 `login_account`/`real_name` 做包含匹配（两参数同时传入按 AND 组合）、统计 total 并截取请求页；正常规模≤10,000 用户，超过 10,000 时继续按每批≤200 键集分批读取直至候选耗尽并输出 WARN、触发容量/监控告警，禁止静默截断或固定 50 批截断（响应 G2 Critic Minor 2）。字典项管理列表（IF-CONFIG-06，Q-DB-UIUX-01）同样按两条路径：无 `itemLabel` 包含筛选时数据库侧按 `dict_type_id` 与可选 `item_value` 精确谓词分页并用同条件 `COUNT(*)` 统计 total；有 `itemLabel` 包含筛选时 SQL 仅按 `is_deleted=0`、`dict_type_id` 与可选 `item_value` 精确谓词加键集 `(display_order, id) > (?, ?)` 并按 `ORDER BY display_order ASC, id ASC LIMIT 200` 分批读取，应用层对 `item_label` 做包含匹配（与 `itemValue` 精确条件按 AND 组合）、统计 total 并截取请求页；单字典类型候选受字典项总量上限 20,000 约束（约 100 批×200），超过 20,000 时继续键集分批至耗尽并输出 WARN/触发容量告警，禁止静默截断；4 个新增可选筛选参数与列长度一致：`loginAccount`/`sourceIp` ≤64、`itemLabel` ≤128、`itemValue` ≤100，空串或纯空白视同未传，超长由 API 层按 100001 拒绝。其余角色/菜单/部门/字典类型/参数列表与审计查询按精确等值或时间范围（详见 §4.2、§6.2）；其余批量 `IN`≤1,000、批量写入单批≤500 | Q-DB-R-07、Q-DB-R-03、Q-DB-UIUX-01、《MySQL 数据库设计规范》8.4、8.5、8.6、8.7 |
| 树查询分页边界 | TD §7 IF-MENU-01/IF-DEPT-01 返回完整树；《MySQL 数据库设计规范》8.5 要求返回多行查询分页（必须） | 按 8.5 边界说明登记：菜单树/部门树查询（IF-MENU-01/IF-DEPT-01）需返回完整层级结构，一次加载全部匹配未删除节点（菜单/按钮≤5,000、部门≤2,000，均为低增长基线）并在内存构树、按 `display_order, create_time, id` 排序，不按分页列表处理且无深翻页需求；其余列表/分页接口严格每页≤200 | TD §7、FR-MENU-01-01、FR-DEPT-01-01、《MySQL 数据库设计规范》8.5 |
| 规范偏离记录（执行计划与评审提交物） | 《MySQL 数据库设计规范》6.1（索引依据/执行计划必须）、11.3（提交评审前接近预期数据量执行计划必须）、15.1（评审提交物含建表与变更脚本、核心查询执行计划分析结果必须）、15.3/15.4（评审结论与偏离登记） | 明示偏离：G2 阶段仓库无接近预期数据量的 MySQL 8.x 实例与规模数据（上游 TD §10.2 约定 G3 前提供开发测试实例），核心查询的 MySQL 执行计划/压测与独立 Flyway 迁移脚本文件未在本次评审前齐备；已在临时空数据容器完成 17 表 DDL/结构与单分区 EXPLAIN 抽样（§6.3），但不等价于 6.1/11.3/15.1 要求的规模执行计划与脚本提交物。影响：核心查询索引、分页、分区与总量封顶查询在峰值数据量（在线窗口约 2,150 万条）下的性能/扫描行数未经数据量验证，评审提交物在 G2 阶段不齐。验证依据与补偿：G3 前提供 MySQL 8.x 测试实例后按测试计划回填核心查询 EXPLAIN/执行计划分析（含单分区、多分区默认查询、游标分页、用户列表应用层包含筛选与 UNION ALL、审计封顶 total）与 50 并发压测，留存命令/退出码/结果；首个实施数据任务落盘按部署月动态分区的 Flyway 基线脚本并完成 17 张业务表 + 1 张元数据表对象核对；G7 前运维手册与隐私运维说明承接数据库层审计与运维演练。复审条件：G3 执行计划/压测不达标或脚本对象核对不一致时按 CR/ADR 调整索引、分页或分区口径，不得在未验证前将性能指标写为通过 | TD §10.2、TD §12、《MySQL 数据库设计规范》6.1、11.3、15.1、15.3、15.4、《Agent 协作与交付规约》4.2 |
| 大字段与审计快照 | TD §6.1 操作审计含变更前后值、失败原因、导出条件；未定列类型 | 为保持 17 张表基线且不引入需拆表的 TEXT/BLOB/JSON，审计表使用有界 `VARCHAR`：`change_before`、`change_after`、`extra_info` 各 `VARCHAR(4000)`，`failure_reason` `VARCHAR(500)`；应用写入紧凑 JSON 文本，超长按字段级摘要加截断标记存储，禁写密码、验证码、令牌等敏感值；导出条件写入 `extra_info` | Q-DB-04、《MySQL 数据库设计规范》3.2、3.4、11.2 |
| 审计分区 | TD §6.2 与 ADR-0009：按操作时间自然月 RANGE 分区、在线分区总数不超过 10、雪花主键、游标分页 | 语法细化为 `PARTITION BY RANGE COLUMNS(operate_time)`、分区名 `pYYYYMM`、上界为次月 1 日 `00:00:00.000`；初始基线示例为 6 个完整月 + 当月 + 3 个缓冲分区共 10 个（按单表计，每表≤10、两表合计≤20）；每月 1 日先归档核对后 `DROP PARTITION` 再补充缓冲分区；未指定时间范围的查询扫描当前全部在线分区，时间范围查询由分区裁剪定位命中分区；连续归档失败时按 Q-DB-R-09 应急合并相邻最旧历史月分区腾槽（不删除行、单表在线分区≤10 且两表合计≤20、分区键不变），正常成立前提与月度基线不变 | TD §6.2、ADR-0009、Q-DB-R-09 |
| 审计 total 统计口径 | TD §6.2 与 ADR-0009 §5：MySQL 在命中在线分区集合内完成分页与 total 统计，同时不在在线接口做全量跨分区聚合；规范 8.8：大表汇总统计必须使用汇总表或离线计算 | 采用封顶计数（Q-DB-R-10）：`SELECT COUNT(*) FROM (SELECT 1 FROM audit_operation_log WHERE operate_time >= ? AND operate_time < ? AND operator_account = ? LIMIT 10001) t`（按实际筛选条件与列表查询保持一致，登录日志同构替换表名与账号条件，无时间范围时不加时间谓词）；计数≤10,000 返回精确 total，超过返回 10,001（表示 10000+），不做无界全量 `COUNT(*)`、不扫描超过 10,001 个匹配行、不新增汇总表、不改上游 TD/ADR-0009、不登记 8.8 偏离；满足 AC-AUDIT-01-11 小数据集精确断言，G3 验证执行计划/扫描行数与 50 并发性能 | Q-DB-R-10、TD §6.2、ADR-0009 §5、《MySQL 数据库设计规范》8.8 |
| 索引 | TD 要求匹配查询、避免 N+1；未定义索引 | 每表二级索引不超过 5 个；唯一业务键索引含 `delete_token`（逻辑删除表）；引用字段均有索引覆盖；核心查询与索引对应见 §4.2；无单列低区分度索引、无重复索引；审计表含 `(operate_time, id)` 游标索引与过滤组合索引 | TD §8.1、ADR-0009、《MySQL 数据库设计规范》第 6 章 |
| 外键与完整性 | TD §6.1 不建数据库外键 | 17 张表全部无 `FOREIGN KEY`、无级联更新/删除；参照完整性由应用层事务与公开接口校验保证，参照关系见 §5 | TD §6.1、《MySQL 数据库设计规范》4.3 |
| 用户删除清除 | TD §4.5/§6.2：逻辑删除用户并覆盖/移除个人信息、清除凭证、会话失效 | `user_account` 逻辑删除并覆盖 `login_account=''`、`real_name=''`、`dept_id=0`、`enable_status=2`、`delete_token=id`；`user_role` 逻辑删除并覆盖 `user_id=0`、`role_id=0`、`delete_token=id`；`auth_credential` 物理删除行；`auth_session` 更新为失效状态（保留 7 天后清理）；审计保留删除前值快照（展示层脱敏） | TD §4.5、§6.2、ADR-0007、Q-DB-02、Q-DB-R-08 |
| 敏感数据存储 | TD §6.1/§8.2：密码 BCrypt、令牌摘要、验证码不落 MySQL、姓名/账号脱敏与查看审计 | `auth_credential.password_hash VARCHAR(100)` 仅存 BCrypt 散列；`auth_session.token_digest CHAR(64)` 仅存 SHA-256 摘要；无验证码表；`user_account.real_name`/`login_account` 明文存储以支持包含筛选与授权完整查看，依靠最小权限账号、展示层脱敏、查看审计与删除清空保护；审计快照 `target_name`（用户对象）、`change_before`、`change_after`、`extra_info` 按上游 BR-AUDIT-01-02/AC-USER-01-08 记录真实非凭据业务值（密码、密码散列、验证码、令牌严禁写入），姓名/登录账号默认在审计查询/详情展示层按 PRD-100 §8 脱敏，查看完整账号需单独权限并写审计，导出按权限与导出审计规则执行（Q-DB-R-08） | TD §6.1、§8.2、ADR-0003、ADR-0004、Q-DB-03、Q-DB-R-08 |
| 保留与归档 | TD §6.2 会话失效保留 7 天、审计不少于 180 天、幂等 24 小时物理清理 | 逐表策略见 §7；`auth_session` 到期/失效后 7 天清理（含未访问已到期会话的批量标记与清理机制，见 §6.3、§7.1）；审计日志在线保留不少于 180 天且仅整月均超过 180 天后由运维归档清理；`platform_idempotency_record` 24 小时物理删除；逻辑删除业务行清理/归档方案与量化触发见 §7.1、§7.4 | TD §6.2、ADR-0007、ADR-0009、Q-DB-02 |
| 迁移元数据表 | TD §12 要求 Flyway 迁移与“应用启动只校验迁移版本、不自动迁移”；TD §6.1 表清单为 17 张业务表 | 明确 `riccon_rbac.flyway_schema_history` 为 Flyway 迁移元数据表（位于同一库、非业务表、不纳入 17 张业务表清单与业务数据主权）；由迁移账号在发布流水线创建与维护；应用账号仅 SELECT 只读用于启动时校验迁移版本；对象核对按“17 张业务表 + 1 张 Flyway 迁移元数据表”判定；备份与首次发布回滚脚本同步纳入该表（详见 §8、§9） | TD §12、《MySQL 数据库设计规范》9.1、10.1 |
| 规范偏离记录 | 《安全开发规范》3.2 要求高敏感数据加密存储；《MySQL 数据库设计规范》10.2 要求敏感信息加密存储 | 明示偏离对象清单：`user_account.real_name`/`login_account`（敏感表）；`audit_operation_log.operator_account`/`target_name`/`change_before`/`change_after`/`extra_info`、`audit_login_log.login_account`/`operator_account`（高敏感审计表的真实账号、对象名与变更前后值快照，不含密码/验证码/令牌等凭据）。原因：上游 BR-AUDIT-01-02/AC-USER-01-08 与 PRD-100 GBR-02 要求审计记录真实操作事实与变更前后值，PRD-100 §8 脱敏要求作用于展示/查询层而非落库销毁字段值（Q-DB-R-08 撤回原写入前掩码方案）。影响：数据库文件、备份或高权限误用可能暴露真实姓名字段/账号与变更前后值；补偿控制：数据库仅内网可达、应用账号表级最小权限、备份加密与访问控制、审计查询/详情界面默认脱敏、查看完整账号需单独权限并写审计、导出需导出权限并写审计且记录条件、审计表应用账号仅 INSERT/SELECT、快照仅记录变化字段与必要对象且禁写密码/密码散列/验证码/令牌、删除用户清空 user_account 个人信息、审计记录与归档按不少于 180 天保留并受加密访问控制（§7.2）。验证：安全测试覆盖审计响应默认脱敏、无权限查看完整账号被拒绝并记失败审计、导出权限与导出审计、密码/验证码/令牌不出现在任何审计字段、快照真实值仅经授权接口可见、数据库权限核对；残余风险为保留期内审计请求/详情在授权下可见真实值且按合规保留。复审条件：要求字段级加密或管理后台对外网暴露时按 CR/ADR 复审 | Q-DB-03、Q-DB-R-08、TD §6.1/§8.2、BR-AUDIT-01-02、AC-USER-01-08、《安全开发规范》3.2、《MySQL 数据库设计规范》10.2 |

### 1.3 设计前评估五项覆盖

| 评估项（《MySQL 数据库设计规范》1.3） | 本 DB 落点 | 说明 |
| --- | --- | --- |
| 表业务用途与所属功能域 | §2 表清单与逐表 DDL、§6.1 模块/级别列 | 17 张表逐表标注用途、所属模块与数据级别 |
| 上线后一年内预计行数、日增量、单行大小与总存储量 | §6.1 容量估算表、§6.4 总容量与扩容复核 | 业务表按 TD 规模基线估算；审计表按每日 10 万条共享上限、180 天 1,800 万条与在线窗口峰值约 2,150 万条估算 |
| 核心查询/更新语句及过滤条件、关联字段、排序字段 | §4.2 核心查询与索引对应表、§6.2 查询与事务约束 | 逐场景列出参数化过滤、关联与排序字段及预期索引 |
| 数据保留期限与归档、清理方式 | §7.1 保留清理矩阵、§7.2 审计分区归档、§7.3 个人信息清除范围、§7.4 逻辑删除行清理归档 | 覆盖只追加日志、会话、幂等、凭证、逻辑删除行 |
| 与其他表的参照关系 | §5 参照关系表 | 全部逻辑参照、无数据库外键、删除/失效联动与跨模块校验接口 |

### 1.4 澄清结论与未验证项

| 编号 | 结论摘要 | 决策人/日期 | 落盘证据 |
| --- | --- | --- | --- |
| Q-DB-01 | 库 `riccon_rbac`、`utf8mb4_0900_as_cs`、InnoDB、`DATETIME(3)`、UTC+8，创建/更新时间默认 `CURRENT_TIMESTAMP(3)` | 用户/2026-12-30 | `.sdlc/grilling/2026-12-30-rbac-database-design.json` |
| Q-DB-02 | 10 张逻辑删除表清单与 7 张例外表；删用户覆盖 PII、逻辑删 user_role、物理删 auth_credential、失效 auth_session | 用户/2026-12-30 | 同上 |
| Q-DB-03 | 姓名/账号明文存储并靠权限与脱敏审计保护；密码 BCrypt、令牌摘要、验证码不落 MySQL | 用户/2026-12-30 | 同上 |
| Q-DB-04 | 审计大字段用 `VARCHAR(4000)` 有界列，不引 TEXT/BLOB/JSON 与扩展表，导出条件写 `extra_info` | 用户/2026-12-30 | 同上 |
| Q-DB-R-01 | 响应第三方评审 M2：全局排序规则由 `utf8mb4_0900_ai_ci` 修订为 `utf8mb4_0900_as_cs`（大小写/重音敏感），同步修订 Q-DB-01 与全库 DDL | 用户/2026-12-30 | `.sdlc/grilling/2026-12-30-rbac-database-design-remediation.json` |
| Q-DB-R-02 | 响应 M1：原选择应用层包含筛选；复审 Q-DB-R-05 曾改为参数化 LIKE，已由 L1 评审整改 Q-DB-R-07 恢复应用层包含匹配并加有界分批（见下） | 用户/2026-12-30 | 同上 |
| Q-DB-R-03 | 响应 M1 补充/S8：仅用户账号/姓名包含匹配，其余列表与审计筛选均为精确等值或时间范围（操作人按 `operator_account`）；v1.9 由 Q-DB-UIUX-01 扩展字典项 `itemLabel` 亦按应用层包含筛选、`itemValue` 精确，其余列表与审计不变 | 用户/2026-12-30 | 同上 |
| Q-DB-R-04 | 响应 M4：原写入前脱敏方案与上游 BR-AUDIT-01-02/AC-USER-01-08 冲突，已由 L1 评审整改 Q-DB-R-08 撤回；改为快照保存真实非凭据值、展示层脱敏 | 用户/2026-12-30 | 同上 |
| Q-DB-R-05 | 响应复审 M5：原参数化 LIKE 方案违反规范 8.6 禁止级条款，已由 L1 评审整改 Q-DB-R-07 废止，改为应用层包含匹配与有界分批 | 用户/2026-12-30 | `.sdlc/grilling/2026-12-30-rbac-database-design-recheck-remediation.json` |
| Q-DB-R-06 | 响应复审 S12：逻辑删除行清理使用独立账号 `riccon_rbac_cleaner`，默认锁定/无权限，按清理 CR 临时授予指定表 SELECT/DELETE，窗口结束由外部定时任务自动回收锁定并留审批/执行记录 | 用户/2026-12-30 | 同上 |
| Q-DB-R-07 | 响应 L1 评审 blocker：撤销索引列全模糊 SQL，恢复应用层包含匹配；无包含筛选用 SQL 分页（部门>1,000 用 ≤1,000 分支 UNION ALL 外层分页），有包含筛选用 `(create_time,id)` 键集每批 `LIMIT 200` 分批过滤/统计，候选≤10,000，不一次读全表（v1.6 响应 G2 Critic Minor 2 补充：正常规模≤10,000，超过时继续键集分批并 WARN/告警，不静默截断，见 §1.2、§6.2） | 用户/2026-12-30 | `.sdlc/grilling/2026-12-30-rbac-database-design-l1-remediation.json` |
| Q-DB-R-08 | 响应 L1 评审：`target_name`/`change_before`/`change_after`/`extra_info` 保存真实非凭据业务值满足变更前后值要求；姓名/账号在查询/详情展示层脱敏，查看完整账号与导出按权限与审计控制；真实快照明文纳入安全偏离 | 用户/2026-12-30 | 同上 |
| Q-DB-R-09 | 响应 L1 评审：连续归档失败时在无损且≤10 在线分区前提下用 `REORGANIZE PARTITION` 合并相邻最旧历史月分区腾槽并补下月分区；缓冲<2 提前 P1 告警；启动仅当前月缺失阻断，下一月/缓冲不足触发告警与应急流程 | 用户/2026-12-30 | 同上 |
| Q-DB-R-10 | 响应 G2 Critic 阻断 Major 1：审计查询 total 采用封顶计数（`COUNT(*) FROM (SELECT 1 ... LIMIT 10001) t`，≤10,000 精确，超过返回 10,001 表示 10000+）；不做在线全量跨分区聚合，不新增汇总表，不改 ADR-0009/TD，不登记 8.8 偏离，G3 验证 | 用户/2026-12-30 | `.sdlc/grilling/2026-12-30-rbac-database-design-g2c-remediation.json` |
| Q-DB-R-11 | 响应 G2 Critic 阻断 Major 2：`riccon_rbac_migrator`/`archiver`/`backup` 与 `cleaner` 全部窗口化临时授权 + 外部定时到期自动 `KILL`/`REVOKE`/`ACCOUNT LOCK` 与授权回收记录，失败 P1 告警人工兜底；无长期常驻临时作业授权，不登记 10.3 偏离 | 用户/2026-12-30 | 同上 |
| Q-DB-R-12 | 响应 2026-12-31 API L1 评审上游同步（CR-20261231-002）：维持 `platform_idempotency_record` 唯一键与表结构不新增 user_id，请求指纹纳入认证用户标识摘要使跨用户复用同键按冲突拒绝；重置密码以 user_account.version 为对外乐观锁版本并同事务递增 user_account.version 与 auth_credential.version；审计偏移超限拒绝不自动切换游标；菜单删除清理同事务递增受影响角色 role_info.version | 用户/2026-12-31 | `.sdlc/grilling/2026-12-31-rbac-tech-design-l1-remediation.json` |
| Q-DB-UIUX-01 | 响应 CR-20261231-003 与 UIUX 筛选缺口整改：IF-CONFIG-06 新增可选 `itemLabel`（应用层包含匹配，按 `(display_order, id)` 键集每批 `LIMIT 200` 分批过滤/统计，SQL 不在索引列使用 `LIKE`/函数）与 `itemValue`（精确等值谓词），两参数按 AND 组合、未传保持全量分页；筛选后分页前统计 total，单页≤200、偏移≤10,000；总量上限 20,000，超限继续分批并 WARN/告警，不静默截断；不新增/删除表、字段或索引（`config_dict_item` 列 `item_value VARCHAR(100)`、`item_label VARCHAR(128)` 与既有索引满足） | 用户/2026-12-31 | `.sdlc/grilling/2026-12-31-rbac-database-filter-sync-remediation.json` |
| Q-DB-UIUX-02 | 响应 Critic minor：4 个新增查询参数边界与列定义一致（`loginAccount`/`sourceIp` ≤64、`itemLabel` ≤128、`itemValue` ≤100）；空串或纯空白视同未传（不筛选），超长由 API 层返回 400/100001；`sourceIp` 不做 IPv4/IPv6 格式校验（按字符串精确匹配） | 用户/2026-12-31 | `.sdlc/grilling/2026-12-31-rbac-database-filter-sync-remediation.json` |

未验证项（如实标注，并已在 §1.2 规范偏离记录登记对《MySQL 数据库设计规范》6.1、11.3、15.1、15.3/15.4 的偏离及 G3 回填责任）：本阶段仓库无 MySQL 开发测试实例与业务规模数据，**峰值容量（在线窗口约 2,150 万条）压测与 50 并发执行计划实测尚未执行**；**未指定时间范围时跨 7 至 10 个在线分区的默认查询与游标分页执行计划（含多分区 `ORDER BY operate_time DESC, id DESC LIMIT`、封顶 total 统计）未验证**；**用户列表应用层包含筛选（有包含筛选时 `(create_time,id)` 键集每批 `LIMIT 200` 分批读取，以及部门>1,000 的 UNION ALL 外层分页）在 10,000 用户边界、超过 10,000 继续分批告警场景与 50 并发下的执行计划、P95 与失败率未验证**；**字典项列表应用层 itemLabel 包含筛选（`(display_order,id)` 键集每批 `LIMIT 200` 分批过滤/统计，含 `itemValue` 精确谓词组合）在字典项上限 20,000（约 100 批）与 50 并发下的执行计划、P95 与失败率未验证**；**审计分区应急合并（`REORGANIZE PARTITION`）生产规模耗时/锁/写阻塞演练与归档连续失败恢复演练未验证**；**跨月零点当前月分区缺失的写入前校验/1526 告警处置演练未验证**；**仓库尚无落盘 Flyway 迁移脚本文件**（当前 DDL 与动态分区规则内嵌本文档），首个实施数据任务须按 §6.3 动态分区规则落盘脚本并核对 17 张业务表 + 1 张元数据表（G3 前）。上述项按 TD §10.2 在 G3 前提供 MySQL 8.x 开发测试实例后按测试计划回填。设计期已在临时 MySQL 8.0.40 容器执行 17 张业务表 DDL 语法/结构验证与单分区裁剪抽样 `EXPLAIN`（命令摘要、退出码与结果见 §6.3）；该抽样只证明语法、对象结构与单分区索引可用，不构成峰值容量、多分区默认排序或并发性能结论，容器数据不保留。

残余风险与下游约束（响应评审 S11，CR-20261231-002 收敛）：`platform_idempotency_record` 唯一键 `(interface_code, idempotency_key)` 不含用户身份列（继承 TD-RBAC-001 §6.1 基线）；API 文档与实现按该唯一键以接口维度全局共享幂等键空间（不按用户隔离），请求指纹以认证用户标识与接口白名单业务字段共同计算 HMAC-SHA-256（认证用户标识仅进入摘要、不单独落列也不保存明文）：同一接口同一幂等键被不同用户复用时指纹必不一致，返回冲突（409/100006）且不重放他人响应，同一用户同键同参重放首次响应，无需新增 user_id 列。API 须维护非敏感首次响应快照字段白名单；`platform_idempotency_record` 的请求指纹与首次响应快照不保存姓名、登录账号、密码、令牌、验证码等敏感值明文；其中 `request_hash` 仅保存业务请求参数与认证用户标识的 HMAC-SHA-256 摘要（64 位十六进制），loginAccount、realName 经服务端受控密钥摘要参与异参判定、不保存明文，密钥配置与轮换约束见 TD-RBAC-001 §6.1/§7。该事项已在 API 契约与安全测试闭环，与 TD-RBAC-001 v1.7 对齐。

## 2. 表清单

全部 17 张表均为首版新增业务表；每张表仅由所属模块读写，无数据库外键与级联。DDL 中的表/字段注释与 §3、§4 保持一致。数据库 `riccon_rbac` 另由 Flyway 迁移工具创建 1 张迁移元数据表 `flyway_schema_history`（非业务表，结构由 Flyway 管理，不纳入本表清单与 17 张业务表 DDL；权限与回滚见 §8、§9）。

<!-- table:db-tables -->

| 表名 | 用途 |
| --- | --- |
| auth_credential | MOD-AUTH；用户凭证与登录失败锁定状态（高敏感） |
| auth_session | MOD-AUTH；会话持久事实源，支持失效复核、Redis 活跃索引重建、失效后 7 天保留与待补偿标记（高敏感） |
| auth_security_policy | MOD-AUTH；安全策略 9 项可配置参数当前值，未保存时按应用默认值生效，当前值长期保留（内部） |
| user_account | MOD-USER；用户主数据、状态、初始超级管理员标记与归属部门（敏感） |
| user_role | MOD-USER；用户与角色关联关系（敏感） |
| user_init_marker | MOD-USER；系统初始化一次性标记，保障重复初始化不产生重复数据（内部） |
| role_info | MOD-ROLE；角色主数据、内置标记与数据范围类型（内部） |
| role_menu | MOD-ROLE；角色与菜单/按钮权限项关联（内部） |
| role_data_scope_dept | MOD-ROLE；角色自定义数据范围部门集合（内部） |
| menu_node | MOD-MENU；目录、菜单与按钮权限项树节点（内部） |
| dept_node | MOD-DEPT；部门树节点，根部门受保护（内部） |
| config_dict_type | MOD-CONFIG；字典类型（内部） |
| config_dict_item | MOD-CONFIG；字典项（内部） |
| config_param | MOD-CONFIG；系统参数配置（内部） |
| audit_operation_log | MOD-AUDIT；操作审计记录，只追加，按操作时间月度分区（高敏感） |
| audit_login_log | MOD-AUDIT；登录日志记录，只追加，按操作时间月度分区（高敏感） |
| platform_idempotency_record | 平台支撑层；写接口幂等键与首次非敏感响应快照，物理清理（高敏感） |

### auth_credential 表结构

```sql
CREATE TABLE auth_credential (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id',
  password_hash VARCHAR(100) NOT NULL COMMENT '密码 BCrypt 加盐散列，不可逆存储，禁止存明文或可逆加密',
  password_changed_time DATETIME(3) NOT NULL COMMENT '密码最近设置或修改时间（UTC+8）',
  failed_attempt_count SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '连续密码失败次数，仅账号启用且密码不匹配时累计',
  lock_until_time DATETIME(3) NULL DEFAULT NULL COMMENT '锁定截止时间（UTC+8），NULL 表示未锁定',
  is_password_change_required TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否强制改密：0 否，1 是',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_auth_credential_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='用户凭证与登录失败锁定状态（MOD-AUTH，高敏感）';
```

### auth_session 表结构

```sql
CREATE TABLE auth_session (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id',
  token_digest CHAR(64) NOT NULL COMMENT '会话令牌 SHA-256 摘要（64 位十六进制），不保存令牌明文',
  login_time DATETIME(3) NOT NULL COMMENT '登录成功时间（UTC+8）',
  last_active_time DATETIME(3) NOT NULL COMMENT '最后活动时间（UTC+8），按不超过 60 秒节流写回',
  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '登录来源地址，IPv4/IPv6 或可信代理解析后的来源地址',
  absolute_expire_time DATETIME(3) NOT NULL COMMENT '绝对失效时间（UTC+8），登录时间加绝对有效期',
  session_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '会话状态：1 有效 ACTIVE，2 到期失效 EXPIRED，3 主动退出 LOGOUT，4 强制下线 FORCED_OFFLINE，5 其他失效 INVALIDATED',
  invalid_time DATETIME(3) NULL DEFAULT NULL COMMENT '失效时间（UTC+8），有效会话为 NULL',
  is_redis_cleanup_pending TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Redis 活跃索引清理待补偿标志：0 否，1 是',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_auth_session_token_digest (token_digest),
  KEY idx_auth_session_user_id_session_status_invalid_time (user_id, session_status, invalid_time),
  KEY idx_auth_session_session_status_invalid_time (session_status, invalid_time),
  KEY idx_auth_session_session_status_absolute_expire_time (session_status, absolute_expire_time),
  KEY idx_auth_session_session_status_last_active_time (session_status, last_active_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='会话持久事实源（MOD-AUTH，高敏感，失效后保留 7 天）';
```

### auth_security_policy 表结构

```sql
CREATE TABLE auth_security_policy (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  policy_key VARCHAR(64) NOT NULL COMMENT '策略项编码，9 项：password_min_length、password_max_length、password_required_categories、password_expire_days、session_idle_minutes、session_absolute_hours、captcha_expire_minutes、login_fail_threshold、login_lock_minutes',
  policy_value INT UNSIGNED NOT NULL COMMENT '策略当前值，整数，单位与合法范围由应用按 BR-AUTH-01-12 校验，默认值见 §3.2',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_auth_security_policy_policy_key (policy_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='安全策略参数当前值（MOD-AUTH，内部，当前值长期保留）';
```

### user_account 表结构

```sql
CREATE TABLE user_account (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  login_account VARCHAR(64) NOT NULL COMMENT '登录账号，创建后不可修改，未删除记录全局唯一，删除时置为空串',
  real_name VARCHAR(64) NOT NULL COMMENT '姓名，删除时置为空串',
  dept_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '归属部门标识，逻辑关联 dept_node.id，正常用户必填大于 0，删除时置为 0',
  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '账号状态：1 启用，2 停用',
  is_initial_admin TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否初始超级管理员：0 否，1 是',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_account_login_account_delete_token (login_account, delete_token),
  KEY idx_user_account_dept_id_create_time_id (dept_id, create_time, id),
  KEY idx_user_account_create_time_id (create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='用户主数据与状态（MOD-USER，敏感）';
```

### user_role 表结构

```sql
CREATE TABLE user_role (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id，删除用户时置为 0',
  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色标识，逻辑关联 role_info.id，删除用户时置为 0',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role_user_id_role_id_delete_token (user_id, role_id, delete_token),
  KEY idx_user_role_role_id_is_deleted (role_id, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='用户与角色关联（MOD-USER，敏感）';
```

### user_init_marker 表结构

```sql
CREATE TABLE user_init_marker (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  marker_code VARCHAR(64) NOT NULL COMMENT '初始化标记编码，固定唯一标识系统初始化批次',
  initialized_time DATETIME(3) NOT NULL COMMENT '初始化完成时间（UTC+8）',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_init_marker_marker_code (marker_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='系统初始化一次性标记（MOD-USER，内部，单记录长期保留）';
```

### role_info 表结构

```sql
CREATE TABLE role_info (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  role_name VARCHAR(64) NOT NULL COMMENT '角色名称，未删除记录全局唯一',
  role_code VARCHAR(64) NOT NULL COMMENT '角色编码，未删除记录全局唯一，创建后不可修改',
  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '角色状态：1 启用，2 停用',
  data_scope_type TINYINT UNSIGNED NOT NULL DEFAULT 4 COMMENT '数据范围类型：1 全部，2 本部门及子部门，3 本部门，4 仅本人，5 自定义部门',
  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '角色说明或备注',
  is_builtin TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否内置超级管理员角色：0 否，1 是',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_info_role_name_delete_token (role_name, delete_token),
  UNIQUE KEY uk_role_info_role_code_delete_token (role_code, delete_token),
  KEY idx_role_info_create_time_id (create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='角色主数据与数据范围类型（MOD-ROLE，内部）';
```

### role_menu 表结构

```sql
CREATE TABLE role_menu (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色标识，逻辑关联 role_info.id',
  menu_id BIGINT UNSIGNED NOT NULL COMMENT '菜单或按钮节点标识，逻辑关联 menu_node.id',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_menu_role_id_menu_id_delete_token (role_id, menu_id, delete_token),
  KEY idx_role_menu_menu_id_is_deleted (menu_id, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='角色与菜单按钮权限项关联（MOD-ROLE，内部）';
```

### role_data_scope_dept 表结构

```sql
CREATE TABLE role_data_scope_dept (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色标识，逻辑关联 role_info.id',
  dept_id BIGINT UNSIGNED NOT NULL COMMENT '自定义数据范围部门标识，逻辑关联 dept_node.id',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_data_scope_dept_role_id_dept_id_delete_token (role_id, dept_id, delete_token),
  KEY idx_role_data_scope_dept_dept_id_is_deleted (dept_id, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='角色自定义数据范围部门集合（MOD-ROLE，内部）';
```

### menu_node 表结构

```sql
CREATE TABLE menu_node (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  parent_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '上级节点标识，0 表示根级，逻辑关联 menu_node.id',
  menu_name VARCHAR(64) NOT NULL COMMENT '节点名称，同一上级下未删除记录唯一',
  menu_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '节点类型：1 目录，2 菜单，3 按钮（应用必须显式写入，默认 1 仅兜底）',
  permission_code VARCHAR(100) NULL DEFAULT NULL COMMENT '权限标识，格式 模块:资源:操作；菜单与按钮必填且在未删除记录全局唯一，目录为 NULL',
  display_order INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '同级显示顺序，正整数，同序按创建时间升序',
  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '节点状态：1 启用，2 停用',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_menu_node_permission_code_delete_token (permission_code, delete_token),
  UNIQUE KEY uk_menu_node_parent_id_menu_name_delete_token (parent_id, menu_name, delete_token),
  KEY idx_menu_node_parent_id_display_order_create_time_id (parent_id, display_order, create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='菜单目录与按钮权限项树节点（MOD-MENU，内部）';
```

### dept_node 表结构

```sql
CREATE TABLE dept_node (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  parent_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '上级部门标识，0 表示根部门无上级，逻辑关联 dept_node.id',
  dept_name VARCHAR(64) NOT NULL COMMENT '部门名称，同一上级下未删除记录唯一',
  display_order INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '同级显示顺序，正整数，同序按创建时间升序',
  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '部门备注',
  is_root TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否根部门：0 否，1 是',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_dept_node_parent_id_dept_name_delete_token (parent_id, dept_name, delete_token),
  KEY idx_dept_node_parent_id_display_order_create_time_id (parent_id, display_order, create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='部门树节点（MOD-DEPT，内部）';
```

### config_dict_type 表结构

```sql
CREATE TABLE config_dict_type (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  dict_code VARCHAR(64) NOT NULL COMMENT '字典类型编码，未删除记录全局唯一，创建后不可修改',
  dict_name VARCHAR(128) NOT NULL COMMENT '字典类型名称',
  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用，2 停用',
  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_dict_type_dict_code_delete_token (dict_code, delete_token),
  KEY idx_config_dict_type_create_time_id (create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='字典类型（MOD-CONFIG，内部）';
```

### config_dict_item 表结构

```sql
CREATE TABLE config_dict_item (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  dict_type_id BIGINT UNSIGNED NOT NULL COMMENT '字典类型标识，逻辑关联 config_dict_type.id',
  item_value VARCHAR(100) NOT NULL COMMENT '字典项值，同一字典类型下未删除记录唯一',
  item_label VARCHAR(128) NOT NULL COMMENT '字典项标签',
  display_order INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '显示顺序，正整数',
  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用，2 停用',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_dict_item_dict_type_id_item_value_delete_token (dict_type_id, item_value, delete_token),
  KEY idx_config_dict_item_dict_type_id_display_order_id (dict_type_id, display_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='字典项（MOD-CONFIG，内部）';
```

### config_param 表结构

```sql
CREATE TABLE config_param (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  param_code VARCHAR(100) NOT NULL COMMENT '参数编码，未删除记录全局唯一，创建后不可修改',
  param_name VARCHAR(128) NOT NULL COMMENT '参数名称',
  param_value VARCHAR(2000) NOT NULL COMMENT '参数值，必填，业务按参数编码读取',
  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用，2 停用',
  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_param_param_code_delete_token (param_code, delete_token),
  KEY idx_config_param_create_time_id (create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='系统参数配置（MOD-CONFIG，内部）';
```

### audit_operation_log 表结构

```sql
CREATE TABLE audit_operation_log (
  id BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花算法生成，跨分区全局唯一',
  operate_time DATETIME(3) NOT NULL COMMENT '操作时间（UTC+8），分区键',
  operator_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '操作人用户标识，系统或未登录场景为 0',
  operator_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '操作人账号快照，导出保留完整账号，查询界面默认脱敏',
  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '来源地址',
  module_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '模块类型：1 认证与会话 auth，2 用户管理 user，3 角色与授权 role，4 菜单与权限项 menu，5 部门管理 dept，6 系统配置 config，7 操作审计 audit（应用必须显式写入，默认值仅兜底）',
  operation_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '操作类型：1 新增，2 修改，3 删除，4 启用，5 停用，6 授权变更，7 数据范围变更，8 重置密码，9 安全策略变更，10 强制下线，11 修改本人密码，12 查看用户完整信息，13 审计导出（应用必须显式写入，默认值仅兜底）',
  target_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '操作对象类型：1 用户 user，2 角色 role，3 菜单或按钮权限项 menu，4 部门 dept，5 字典类型 dict_type，6 字典项 dict_item，7 参数 param，8 安全策略 security_policy，9 审计日志 audit_log，10 会话 session（应用必须显式写入，默认值仅兜底）',
  target_id VARCHAR(64) NOT NULL DEFAULT '' COMMENT '操作对象标识',
  target_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '操作对象名称快照；对象为 user 时记录真实姓名/登录账号（展示层脱敏），禁写密码、验证码、令牌等凭据',
  result_status TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '结果：1 成功，2 失败（应用必须显式写入，默认值 2 仅防误记成功）',
  change_before VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '变更前值快照，紧凑 JSON 文本，仅记录发生变化字段的真实业务值，超长按字段级摘要加截断标记，禁写密码、密码散列、验证码、令牌等凭据',
  change_after VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '变更后值快照，口径同 change_before（记录真实非凭据值，展示层脱敏）',
  extra_info VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '扩展信息快照，如导出查询条件 JSON 文本（记录真实条件，展示层脱敏），禁写密码、验证码、令牌等凭据',
  failure_reason VARCHAR(500) NOT NULL DEFAULT '' COMMENT '失败原因，仅失败记录填写',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8），仅插入时写入',
  PRIMARY KEY (id, operate_time),
  KEY idx_audit_operation_log_operate_time_id (operate_time, id),
  KEY idx_audit_operation_log_operator_account_operate_time_id (operator_account, operate_time, id),
  KEY idx_audit_operation_log_operation_type_operate_time_id (operation_type, operate_time, id),
  KEY idx_audit_operation_log_module_type_operate_time_id (module_type, operate_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='操作审计记录（MOD-AUDIT，高敏感，只追加，按操作时间月度分区）'
PARTITION BY RANGE COLUMNS(operate_time) (
  PARTITION p202606 VALUES LESS THAN ('2026-07-01 00:00:00.000'),
  PARTITION p202607 VALUES LESS THAN ('2026-08-01 00:00:00.000'),
  PARTITION p202608 VALUES LESS THAN ('2026-09-01 00:00:00.000'),
  PARTITION p202609 VALUES LESS THAN ('2026-10-01 00:00:00.000'),
  PARTITION p202610 VALUES LESS THAN ('2026-11-01 00:00:00.000'),
  PARTITION p202611 VALUES LESS THAN ('2026-12-01 00:00:00.000'),
  PARTITION p202612 VALUES LESS THAN ('2027-01-01 00:00:00.000'),
  PARTITION p202701 VALUES LESS THAN ('2027-02-01 00:00:00.000'),
  PARTITION p202702 VALUES LESS THAN ('2027-03-01 00:00:00.000'),
  PARTITION p202703 VALUES LESS THAN ('2027-04-01 00:00:00.000')
);
```

### audit_login_log 表结构

```sql
CREATE TABLE audit_login_log (
  id BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花算法生成，跨分区全局唯一',
  operate_time DATETIME(3) NOT NULL COMMENT '操作时间（UTC+8），分区键',
  login_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '登录账号快照，含被强制下线账号，查询界面默认脱敏，导出保留完整账号',
  event_type TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '事件类型：1 登录成功，2 登录失败，3 退出登录，4 强制下线（应用必须显式写入，默认值 2 仅防误记成功）',
  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '来源地址',
  result_status TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '结果：1 成功，2 失败（应用必须显式写入，默认值 2 仅防误记成功）',
  failure_reason VARCHAR(500) NOT NULL DEFAULT '' COMMENT '失败原因，仅失败记录填写',
  operator_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '强制下线操作人用户标识，其他事件为 0',
  operator_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '强制下线操作人账号快照，其他事件为空串',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8），仅插入时写入',
  PRIMARY KEY (id, operate_time),
  KEY idx_audit_login_log_operate_time_id (operate_time, id),
  KEY idx_audit_login_log_login_account_event_type_operate_time_id (login_account, event_type, operate_time, id),
  KEY idx_audit_login_log_source_ip_operate_time_id (source_ip, operate_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='登录日志记录（MOD-AUDIT，高敏感，只追加，按操作时间月度分区）'
PARTITION BY RANGE COLUMNS(operate_time) (
  PARTITION p202606 VALUES LESS THAN ('2026-07-01 00:00:00.000'),
  PARTITION p202607 VALUES LESS THAN ('2026-08-01 00:00:00.000'),
  PARTITION p202608 VALUES LESS THAN ('2026-09-01 00:00:00.000'),
  PARTITION p202609 VALUES LESS THAN ('2026-10-01 00:00:00.000'),
  PARTITION p202610 VALUES LESS THAN ('2026-11-01 00:00:00.000'),
  PARTITION p202611 VALUES LESS THAN ('2026-12-01 00:00:00.000'),
  PARTITION p202612 VALUES LESS THAN ('2027-01-01 00:00:00.000'),
  PARTITION p202701 VALUES LESS THAN ('2027-02-01 00:00:00.000'),
  PARTITION p202702 VALUES LESS THAN ('2027-03-01 00:00:00.000'),
  PARTITION p202703 VALUES LESS THAN ('2027-04-01 00:00:00.000')
);
```

### platform_idempotency_record 表结构

```sql
CREATE TABLE platform_idempotency_record (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  interface_code VARCHAR(100) NOT NULL COMMENT '接口标识',
  idempotency_key VARCHAR(100) NOT NULL COMMENT '幂等键，请求头 Idempotency-Key 归一化值',
  request_hash CHAR(64) NOT NULL COMMENT '业务请求指纹（HMAC-SHA-256，64 位十六进制；以认证用户标识与接口白名单业务字段共同计算，认证用户标识仅进入摘要不单独落列；loginAccount/realName 经服务端受控密钥摘要参与比较且不保存明文；密码、验证码、令牌、密钥始终排除；密钥配置与轮换见 TD-RBAC-001 §6.1/§7）',
  response_status SMALLINT UNSIGNED NOT NULL DEFAULT 200 COMMENT '首次响应 HTTP 状态码',
  response_snapshot VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '首次响应快照，仅非敏感业务响应字段，紧凑 JSON 文本',
  expire_time DATETIME(3) NOT NULL COMMENT '物理清理时间（UTC+8），创建时间加 24 小时',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_platform_idempotency_record_interface_code_idempotency_key (interface_code, idempotency_key),
  KEY idx_platform_idempotency_record_expire_time (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='写接口幂等键与首次响应快照（平台支撑层，高敏感，24 小时物理清理）';
```

说明：两张审计日志表的分区示例以 2026-12 为当前月，包含 6 个完整月（2026-06 至 2026-11）+ 当月（2026-12）+ 3 个缓冲分区（2027-01 至 2027-03）共 10 个；实际部署由迁移脚本按部署当月生成同构分区并保持每张审计表在线分区总数不超过 10 个（两表合计不超过 20 个，见 §6.3、§7.2）。

## 3. 字段定义

本节逐表列出全部字段的名称、类型、可空性、默认值与含义，字段定义与 §2 DDL 完全一致；所有表与字段均有注释，状态/类型/标志字段注释列全取值；可空字段仅 `auth_credential.lock_until_time`（未锁定）、`auth_session.invalid_time`（会话仍有效）、`menu_node.permission_code`（目录无权限标识，MySQL 唯一索引允许多个 NULL 但相同非 NULL 权限标识仅允许一条未删除记录）。密码、验证码、令牌明文不落库；审计表不存储密码、验证码、令牌等敏感值；审计快照记录真实非凭据业务值，姓名/登录账号在查询、详情展示层按 §7.3 脱敏；布尔含义字段统一 `is_` 前缀。

### 3.1 全部表字段定义

| 表 | 字段 | 类型 | 可空 | 默认值 | 说明 |
| --- | --- | --- | --- | --- | --- |
| auth_credential | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| auth_credential | user_id | BIGINT UNSIGNED | 否 | 无 | 用户标识，逻辑关联 user_account.id |
| auth_credential | password_hash | VARCHAR(100) | 否 | 无 | 密码 BCrypt 加盐散列，不可逆存储，禁止存明文或可逆加密 |
| auth_credential | password_changed_time | DATETIME(3) | 否 | 无 | 密码最近设置或修改时间（UTC+8） |
| auth_credential | failed_attempt_count | SMALLINT UNSIGNED | 否 | 0 | 连续密码失败次数，仅账号启用且密码不匹配时累计 |
| auth_credential | lock_until_time | DATETIME(3) | 是 | NULL | 锁定截止时间（UTC+8），NULL 表示未锁定 |
| auth_credential | is_password_change_required | TINYINT UNSIGNED | 否 | 0 | 是否强制改密：0 否，1 是 |
| auth_credential | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| auth_credential | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| auth_credential | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| auth_session | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| auth_session | user_id | BIGINT UNSIGNED | 否 | 无 | 用户标识，逻辑关联 user_account.id |
| auth_session | token_digest | CHAR(64) | 否 | 无 | 会话令牌 SHA-256 摘要（64 位十六进制），不保存令牌明文 |
| auth_session | login_time | DATETIME(3) | 否 | 无 | 登录成功时间（UTC+8） |
| auth_session | last_active_time | DATETIME(3) | 否 | 无 | 最后活动时间（UTC+8），按不超过 60 秒节流写回 |
| auth_session | source_ip | VARCHAR(64) | 否 | 空串 | 登录来源地址，IPv4/IPv6 或可信代理解析后的来源地址 |
| auth_session | absolute_expire_time | DATETIME(3) | 否 | 无 | 绝对失效时间（UTC+8），登录时间加绝对有效期 |
| auth_session | session_status | TINYINT UNSIGNED | 否 | 1 | 会话状态：1 有效 ACTIVE，2 到期失效 EXPIRED，3 主动退出 LOGOUT，4 强制下线 FORCED_OFFLINE，5 其他失效 INVALIDATED |
| auth_session | invalid_time | DATETIME(3) | 是 | NULL | 失效时间（UTC+8），有效会话为 NULL |
| auth_session | is_redis_cleanup_pending | TINYINT UNSIGNED | 否 | 0 | Redis 活跃索引清理待补偿标志：0 否，1 是 |
| auth_session | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| auth_session | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| auth_session | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| auth_security_policy | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| auth_security_policy | policy_key | VARCHAR(64) | 否 | 无 | 策略项编码，9 项：password_min_length、password_max_length、password_required_categories、password_expire_days、session_idle_minutes、session_absolute_hours、captcha_expire_minutes、login_fail_threshold、login_lock_minutes |
| auth_security_policy | policy_value | INT UNSIGNED | 否 | 无 | 策略当前值，整数，单位与合法范围由应用按 BR-AUTH-01-12 校验，默认值见 §3.2 |
| auth_security_policy | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| auth_security_policy | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| auth_security_policy | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| user_account | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| user_account | login_account | VARCHAR(64) | 否 | 无 | 登录账号，创建后不可修改，未删除记录全局唯一，删除时置为空串 |
| user_account | real_name | VARCHAR(64) | 否 | 无 | 姓名，删除时置为空串 |
| user_account | dept_id | BIGINT UNSIGNED | 否 | 0 | 归属部门标识，逻辑关联 dept_node.id，正常用户必填大于 0，删除时置为 0 |
| user_account | enable_status | TINYINT UNSIGNED | 否 | 1 | 账号状态：1 启用，2 停用 |
| user_account | is_initial_admin | TINYINT UNSIGNED | 否 | 0 | 是否初始超级管理员：0 否，1 是 |
| user_account | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| user_account | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| user_account | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| user_account | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| user_account | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| user_role | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| user_role | user_id | BIGINT UNSIGNED | 否 | 无 | 用户标识，逻辑关联 user_account.id，删除用户时置为 0 |
| user_role | role_id | BIGINT UNSIGNED | 否 | 无 | 角色标识，逻辑关联 role_info.id，删除用户时置为 0 |
| user_role | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| user_role | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| user_role | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| user_role | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| user_role | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| user_init_marker | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| user_init_marker | marker_code | VARCHAR(64) | 否 | 无 | 初始化标记编码，固定唯一标识系统初始化批次 |
| user_init_marker | initialized_time | DATETIME(3) | 否 | 无 | 初始化完成时间（UTC+8） |
| user_init_marker | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| user_init_marker | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| user_init_marker | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| role_info | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| role_info | role_name | VARCHAR(64) | 否 | 无 | 角色名称，未删除记录全局唯一 |
| role_info | role_code | VARCHAR(64) | 否 | 无 | 角色编码，未删除记录全局唯一，创建后不可修改 |
| role_info | enable_status | TINYINT UNSIGNED | 否 | 1 | 角色状态：1 启用，2 停用 |
| role_info | data_scope_type | TINYINT UNSIGNED | 否 | 4 | 数据范围类型：1 全部，2 本部门及子部门，3 本部门，4 仅本人，5 自定义部门 |
| role_info | remark | VARCHAR(500) | 否 | 空串 | 角色说明或备注 |
| role_info | is_builtin | TINYINT UNSIGNED | 否 | 0 | 是否内置超级管理员角色：0 否，1 是 |
| role_info | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| role_info | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| role_info | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| role_info | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| role_info | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| role_menu | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| role_menu | role_id | BIGINT UNSIGNED | 否 | 无 | 角色标识，逻辑关联 role_info.id |
| role_menu | menu_id | BIGINT UNSIGNED | 否 | 无 | 菜单或按钮节点标识，逻辑关联 menu_node.id |
| role_menu | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| role_menu | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| role_menu | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| role_menu | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| role_menu | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| role_data_scope_dept | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| role_data_scope_dept | role_id | BIGINT UNSIGNED | 否 | 无 | 角色标识，逻辑关联 role_info.id |
| role_data_scope_dept | dept_id | BIGINT UNSIGNED | 否 | 无 | 自定义数据范围部门标识，逻辑关联 dept_node.id |
| role_data_scope_dept | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| role_data_scope_dept | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| role_data_scope_dept | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| role_data_scope_dept | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| role_data_scope_dept | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| menu_node | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| menu_node | parent_id | BIGINT UNSIGNED | 否 | 0 | 上级节点标识，0 表示根级，逻辑关联 menu_node.id |
| menu_node | menu_name | VARCHAR(64) | 否 | 无 | 节点名称，同一上级下未删除记录唯一 |
| menu_node | menu_type | TINYINT UNSIGNED | 否 | 1 | 节点类型：1 目录，2 菜单，3 按钮（应用必须显式写入，默认 1 仅兜底） |
| menu_node | permission_code | VARCHAR(100) | 是 | NULL | 权限标识，格式 模块:资源:操作；菜单与按钮必填且在未删除记录全局唯一，目录为 NULL |
| menu_node | display_order | INT UNSIGNED | 否 | 1 | 同级显示顺序，正整数，同序按创建时间升序 |
| menu_node | enable_status | TINYINT UNSIGNED | 否 | 1 | 节点状态：1 启用，2 停用 |
| menu_node | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| menu_node | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| menu_node | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| menu_node | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| menu_node | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| dept_node | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| dept_node | parent_id | BIGINT UNSIGNED | 否 | 0 | 上级部门标识，0 表示根部门无上级，逻辑关联 dept_node.id |
| dept_node | dept_name | VARCHAR(64) | 否 | 无 | 部门名称，同一上级下未删除记录唯一 |
| dept_node | display_order | INT UNSIGNED | 否 | 1 | 同级显示顺序，正整数，同序按创建时间升序 |
| dept_node | remark | VARCHAR(500) | 否 | 空串 | 部门备注 |
| dept_node | is_root | TINYINT UNSIGNED | 否 | 0 | 是否根部门：0 否，1 是 |
| dept_node | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| dept_node | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| dept_node | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| dept_node | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| dept_node | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| config_dict_type | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| config_dict_type | dict_code | VARCHAR(64) | 否 | 无 | 字典类型编码，未删除记录全局唯一，创建后不可修改 |
| config_dict_type | dict_name | VARCHAR(128) | 否 | 无 | 字典类型名称 |
| config_dict_type | enable_status | TINYINT UNSIGNED | 否 | 1 | 状态：1 启用，2 停用 |
| config_dict_type | remark | VARCHAR(500) | 否 | 空串 | 备注 |
| config_dict_type | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| config_dict_type | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| config_dict_type | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| config_dict_type | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| config_dict_type | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| config_dict_item | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| config_dict_item | dict_type_id | BIGINT UNSIGNED | 否 | 无 | 字典类型标识，逻辑关联 config_dict_type.id |
| config_dict_item | item_value | VARCHAR(100) | 否 | 无 | 字典项值，同一字典类型下未删除记录唯一 |
| config_dict_item | item_label | VARCHAR(128) | 否 | 无 | 字典项标签 |
| config_dict_item | display_order | INT UNSIGNED | 否 | 1 | 显示顺序，正整数 |
| config_dict_item | enable_status | TINYINT UNSIGNED | 否 | 1 | 状态：1 启用，2 停用 |
| config_dict_item | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| config_dict_item | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| config_dict_item | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| config_dict_item | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| config_dict_item | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| config_param | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| config_param | param_code | VARCHAR(100) | 否 | 无 | 参数编码，未删除记录全局唯一，创建后不可修改 |
| config_param | param_name | VARCHAR(128) | 否 | 无 | 参数名称 |
| config_param | param_value | VARCHAR(2000) | 否 | 无 | 参数值，必填，业务按参数编码读取 |
| config_param | enable_status | TINYINT UNSIGNED | 否 | 1 | 状态：1 启用，2 停用 |
| config_param | remark | VARCHAR(500) | 否 | 空串 | 备注 |
| config_param | version | INT UNSIGNED | 否 | 0 | 乐观锁版本号 |
| config_param | is_deleted | TINYINT UNSIGNED | 否 | 0 | 逻辑删除标志：0 未删除，1 已删除 |
| config_param | delete_token | BIGINT UNSIGNED | 否 | 0 | 删除令牌：未删除为 0，删除时写入本行主键 id |
| config_param | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| config_param | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |
| audit_operation_log | id | BIGINT UNSIGNED | 否 | 无 | 主键，雪花算法生成，跨分区全局唯一 |
| audit_operation_log | operate_time | DATETIME(3) | 否 | 无 | 操作时间（UTC+8），分区键 |
| audit_operation_log | operator_id | BIGINT UNSIGNED | 否 | 0 | 操作人用户标识，系统或未登录场景为 0 |
| audit_operation_log | operator_account | VARCHAR(64) | 否 | 空串 | 操作人账号快照，导出保留完整账号，查询界面默认脱敏 |
| audit_operation_log | source_ip | VARCHAR(64) | 否 | 空串 | 来源地址 |
| audit_operation_log | module_type | TINYINT UNSIGNED | 否 | 1 | 模块类型：1 认证与会话 auth，2 用户管理 user，3 角色与授权 role，4 菜单与权限项 menu，5 部门管理 dept，6 系统配置 config，7 操作审计 audit（应用必须显式写入，默认值仅兜底） |
| audit_operation_log | operation_type | TINYINT UNSIGNED | 否 | 1 | 操作类型：1 新增，2 修改，3 删除，4 启用，5 停用，6 授权变更，7 数据范围变更，8 重置密码，9 安全策略变更，10 强制下线，11 修改本人密码，12 查看用户完整信息，13 审计导出（应用必须显式写入，默认值仅兜底） |
| audit_operation_log | target_type | TINYINT UNSIGNED | 否 | 1 | 操作对象类型：1 用户 user，2 角色 role，3 菜单或按钮权限项 menu，4 部门 dept，5 字典类型 dict_type，6 字典项 dict_item，7 参数 param，8 安全策略 security_policy，9 审计日志 audit_log，10 会话 session（应用必须显式写入，默认值仅兜底） |
| audit_operation_log | target_id | VARCHAR(64) | 否 | 空串 | 操作对象标识 |
| audit_operation_log | target_name | VARCHAR(128) | 否 | 空串 | 操作对象名称快照；对象为 user 时记录真实姓名/登录账号（展示层脱敏），禁写密码、验证码、令牌等凭据 |
| audit_operation_log | result_status | TINYINT UNSIGNED | 否 | 2 | 结果：1 成功，2 失败（应用必须显式写入，默认值 2 仅防误记成功） |
| audit_operation_log | change_before | VARCHAR(4000) | 否 | 空串 | 变更前值快照，紧凑 JSON 文本，仅记录发生变化字段的真实业务值，超长按字段级摘要加截断标记，禁写密码、密码散列、验证码、令牌等凭据 |
| audit_operation_log | change_after | VARCHAR(4000) | 否 | 空串 | 变更后值快照，口径同 change_before（记录真实非凭据值，展示层脱敏） |
| audit_operation_log | extra_info | VARCHAR(4000) | 否 | 空串 | 扩展信息快照，如导出查询条件 JSON 文本（记录真实条件，展示层脱敏），禁写密码、验证码、令牌等凭据 |
| audit_operation_log | failure_reason | VARCHAR(500) | 否 | 空串 | 失败原因，仅失败记录填写 |
| audit_operation_log | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| audit_operation_log | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8），仅插入时写入 |
| audit_login_log | id | BIGINT UNSIGNED | 否 | 无 | 主键，雪花算法生成，跨分区全局唯一 |
| audit_login_log | operate_time | DATETIME(3) | 否 | 无 | 操作时间（UTC+8），分区键 |
| audit_login_log | login_account | VARCHAR(64) | 否 | 空串 | 登录账号快照，含被强制下线账号，查询界面默认脱敏，导出保留完整账号 |
| audit_login_log | event_type | TINYINT UNSIGNED | 否 | 2 | 事件类型：1 登录成功，2 登录失败，3 退出登录，4 强制下线（应用必须显式写入，默认值 2 仅防误记成功） |
| audit_login_log | source_ip | VARCHAR(64) | 否 | 空串 | 来源地址 |
| audit_login_log | result_status | TINYINT UNSIGNED | 否 | 2 | 结果：1 成功，2 失败（应用必须显式写入，默认值 2 仅防误记成功） |
| audit_login_log | failure_reason | VARCHAR(500) | 否 | 空串 | 失败原因，仅失败记录填写 |
| audit_login_log | operator_id | BIGINT UNSIGNED | 否 | 0 | 强制下线操作人用户标识，其他事件为 0 |
| audit_login_log | operator_account | VARCHAR(64) | 否 | 空串 | 强制下线操作人账号快照，其他事件为空串 |
| audit_login_log | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| audit_login_log | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8），仅插入时写入 |
| platform_idempotency_record | id | BIGINT UNSIGNED | 否 | 无 | 主键 |
| platform_idempotency_record | interface_code | VARCHAR(100) | 否 | 无 | 接口标识 |
| platform_idempotency_record | idempotency_key | VARCHAR(100) | 否 | 无 | 幂等键，请求头 Idempotency-Key 归一化值 |
| platform_idempotency_record | request_hash | CHAR(64) | 否 | 无 | 业务请求指纹（HMAC-SHA-256，64 位十六进制；以认证用户标识与接口白名单业务字段共同计算，认证用户标识仅进入摘要不单独落列；loginAccount/realName 经服务端受控密钥摘要参与比较且不保存明文；密码、验证码、令牌、密钥始终排除；密钥配置与轮换见 TD-RBAC-001 §6.1/§7） |
| platform_idempotency_record | response_status | SMALLINT UNSIGNED | 否 | 200 | 首次响应 HTTP 状态码 |
| platform_idempotency_record | response_snapshot | VARCHAR(4000) | 否 | 空串 | 首次响应快照，仅非敏感业务响应字段，紧凑 JSON 文本 |
| platform_idempotency_record | expire_time | DATETIME(3) | 否 | 无 | 物理清理时间（UTC+8），创建时间加 24 小时 |
| platform_idempotency_record | create_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 创建时间（UTC+8） |
| platform_idempotency_record | update_time | DATETIME(3) | 否 | CURRENT_TIMESTAMP(3) | 更新时间（UTC+8） |

### 3.2 安全策略项取值基线

`auth_security_policy` 按策略项编码存储当前值；未保存的策略项在表中无行，由应用按下列默认值生效（BR-AUTH-01-12）。保存时按 `policy_key` 更新或插入，使用 `version` 乐观锁，非法值拒绝且保持原值。

| 策略项编码（policy_key） | 含义 | 默认值 | 合法范围 | 单位 |
| --- | --- | --- | --- | --- |
| password_min_length | 密码最小长度 | 8 | 6 至 20 | 字符 |
| password_max_length | 密码最大长度 | 20 | 8 至 32 | 字符 |
| password_required_categories | 必需字符类别数 | 3 | 2 至 4 | 类 |
| password_expire_days | 密码有效期 | 90 | 1 至 365 | 天 |
| session_idle_minutes | 登录空闲有效期 | 30 | 5 至 120 | 分钟 |
| session_absolute_hours | 登录绝对有效期 | 8 | 1 至 24 | 小时 |
| captcha_expire_minutes | 图形验证码有效期 | 5 | 1 至 10 | 分钟 |
| login_fail_threshold | 连续登录失败锁定阈值 | 5 | 3 至 10 | 次 |
| login_lock_minutes | 登录锁定时长 | 15 | 1 至 60 | 分钟 |

## 4. 索引设计

全库索引名遵循 `uk_字段名`、`idx_字段名` 命名（含表名与字段顺序），索引名长度均不超过 64 个字符；主键约束统一为 `PRIMARY KEY (id)`，两张审计日志分区表为 `PRIMARY KEY (id, operate_time)`。每表二级索引不超过 5 个；唯一索引均基于业务唯一键（逻辑删除表包含 `delete_token`），无 `is_deleted` 唯一索引；引用其他表标识的字段均有索引覆盖；未在区分度低的单列上建立索引。所有被索引的字符串列长度均不超过 100 字符（`permission_code`、`item_value`、`param_code`、`interface_code`、`idempotency_key` 为 `VARCHAR(100)`，其余索引字符串列更短），满足《MySQL 数据库设计规范》6.3 对超过 100 字符字段使用前缀索引的前置条件不成立，故使用完整列索引保持唯一性语义。

### 4.1 索引清单

<!-- table:db-indexes -->

| 索引名 | 表 | 字段 | 类型 |
| --- | --- | --- | --- |
| uk_auth_credential_user_id | auth_credential | user_id | 唯一索引 |
| uk_auth_session_token_digest | auth_session | token_digest | 唯一索引 |
| idx_auth_session_user_id_session_status_invalid_time | auth_session | user_id, session_status, invalid_time | 普通索引 |
| idx_auth_session_session_status_invalid_time | auth_session | session_status, invalid_time | 普通索引 |
| idx_auth_session_session_status_absolute_expire_time | auth_session | session_status, absolute_expire_time | 普通索引 |
| idx_auth_session_session_status_last_active_time | auth_session | session_status, last_active_time | 普通索引 |
| uk_auth_security_policy_policy_key | auth_security_policy | policy_key | 唯一索引 |
| uk_user_account_login_account_delete_token | user_account | login_account, delete_token | 唯一索引 |
| idx_user_account_dept_id_create_time_id | user_account | dept_id, create_time, id | 普通索引 |
| idx_user_account_create_time_id | user_account | create_time, id | 普通索引 |
| uk_user_role_user_id_role_id_delete_token | user_role | user_id, role_id, delete_token | 唯一索引 |
| idx_user_role_role_id_is_deleted | user_role | role_id, is_deleted | 普通索引 |
| uk_user_init_marker_marker_code | user_init_marker | marker_code | 唯一索引 |
| uk_role_info_role_name_delete_token | role_info | role_name, delete_token | 唯一索引 |
| uk_role_info_role_code_delete_token | role_info | role_code, delete_token | 唯一索引 |
| idx_role_info_create_time_id | role_info | create_time, id | 普通索引 |
| uk_role_menu_role_id_menu_id_delete_token | role_menu | role_id, menu_id, delete_token | 唯一索引 |
| idx_role_menu_menu_id_is_deleted | role_menu | menu_id, is_deleted | 普通索引 |
| uk_role_data_scope_dept_role_id_dept_id_delete_token | role_data_scope_dept | role_id, dept_id, delete_token | 唯一索引 |
| idx_role_data_scope_dept_dept_id_is_deleted | role_data_scope_dept | dept_id, is_deleted | 普通索引 |
| uk_menu_node_permission_code_delete_token | menu_node | permission_code, delete_token | 唯一索引 |
| uk_menu_node_parent_id_menu_name_delete_token | menu_node | parent_id, menu_name, delete_token | 唯一索引 |
| idx_menu_node_parent_id_display_order_create_time_id | menu_node | parent_id, display_order, create_time, id | 普通索引 |
| uk_dept_node_parent_id_dept_name_delete_token | dept_node | parent_id, dept_name, delete_token | 唯一索引 |
| idx_dept_node_parent_id_display_order_create_time_id | dept_node | parent_id, display_order, create_time, id | 普通索引 |
| uk_config_dict_type_dict_code_delete_token | config_dict_type | dict_code, delete_token | 唯一索引 |
| idx_config_dict_type_create_time_id | config_dict_type | create_time, id | 普通索引 |
| uk_config_dict_item_dict_type_id_item_value_delete_token | config_dict_item | dict_type_id, item_value, delete_token | 唯一索引 |
| idx_config_dict_item_dict_type_id_display_order_id | config_dict_item | dict_type_id, display_order, id | 普通索引 |
| uk_config_param_param_code_delete_token | config_param | param_code, delete_token | 唯一索引 |
| idx_config_param_create_time_id | config_param | create_time, id | 普通索引 |
| idx_audit_operation_log_operate_time_id | audit_operation_log | operate_time, id | 普通索引 |
| idx_audit_operation_log_operator_account_operate_time_id | audit_operation_log | operator_account, operate_time, id | 普通索引 |
| idx_audit_operation_log_operation_type_operate_time_id | audit_operation_log | operation_type, operate_time, id | 普通索引 |
| idx_audit_operation_log_module_type_operate_time_id | audit_operation_log | module_type, operate_time, id | 普通索引 |
| idx_audit_login_log_operate_time_id | audit_login_log | operate_time, id | 普通索引 |
| idx_audit_login_log_login_account_event_type_operate_time_id | audit_login_log | login_account, event_type, operate_time, id | 普通索引 |
| idx_audit_login_log_source_ip_operate_time_id | audit_login_log | source_ip, operate_time, id | 普通索引 |
| uk_platform_idempotency_record_interface_code_idempotency_key | platform_idempotency_record | interface_code, idempotency_key | 唯一索引 |
| idx_platform_idempotency_record_expire_time | platform_idempotency_record | expire_time | 普通索引 |

### 4.2 核心查询与索引对应

所有 SQL 均使用参数绑定（`?` 占位），禁止拼接外部输入、禁止 `SELECT *`、单条 SQL 关联表不超过 3 张、`IN` 元素不超过 1,000 个、批量插入/更新单批不超过 500 条；**列表与分页接口**返回多行查询单页不超过 200 条；菜单树/部门树（IF-MENU-01/IF-DEPT-01）按 §1.2 的 8.5 边界说明全量加载≤5,000/≤2,000 低增长节点在内存构树，不按列表分页。禁止在索引列使用左/全模糊 `LIKE` 或函数（规范 8.6/8.7）。筛选语义统一：用户列表 `login_account`/`real_name` 与字典项列表 `item_label` 按包含关系筛选，且由应用层执行包含匹配（SQL 不在任何列使用 `LIKE`/函数，不登记 8.6 偏离）；字典项列表 `item_value` 按精确等值筛选；数据范围由应用层按 IF-ROLE-10/IF-ROLE-11 合并后转换为可索引条件：全部/部门集合走可选 `dept_id IN`，仅本人（data_scope_type=4）走主键 `id = ?`，空范围（无启用角色）不发起查询直接返回空分页与 total=0。无账号/姓名包含筛选时使用数据库侧确定性分页 `WHERE is_deleted = 0 [AND enable_status = ?] [AND id = ? 或 dept_id IN ...] ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?`（pageSize≤200，total 用同条件 `COUNT(*)`；部门集合≤1,000 单查询，>1,000 时按每批≤1,000 拆为互斥分支的 `UNION ALL` 派生表，外层统一 `ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?` 并用外层 `SELECT COUNT(*)`）；有账号/姓名包含筛选时 SQL 仅含 `is_deleted = 0`、可选 `enable_status`、仅本人 `id = ?`、部门≤1,000 时的 `dept_id IN`（部门>1,000 时不构造超限 `IN`，部门归属在应用层过滤）及键集条件 `(create_time, id) < (?, ?)`，按 `ORDER BY create_time DESC, id DESC LIMIT 200` 全局分批读取，应用层做包含匹配（账号/姓名同时传入时按 AND 组合）、统计 total 并截取请求页；正常规模按 TD §6.2 用户≤10,000（约 50 批×200），**超过 10,000 时继续按每批≤200 键集读取直至候选耗尽并输出 WARN/触发容量告警，禁止静默截断或固定 50 批截断**；每批 SQL 返回≤200 行、不一次性读取全表。角色、菜单、部门、字典类型、参数列表的 name/code/status 等字段按精确等值，字典项列表按 DQ-18（`item_value` 精确等值、`item_label` 应用层包含匹配），用户状态等值；审计日志操作人按 `operator_account` 精确等值（不按 `operator_id` 筛选），登录日志账号按 `login_account` 精确等值，来源地址精确等值，模块类型/操作类型/结果状态/事件类型按枚举编码等值，时间范围为 `operate_time` 区间；审计查询 total 采用 §6.2 封顶计数口径。下表为设计期静态核对结果；峰值数据量的单分区 `EXPLAIN` 抽样、多分区默认查询、用户列表应用层包含筛选分批路径、封顶 total 与 50 并发压测阶段见 §6.3。

| 编号 | 场景与接口项 | 过滤条件 | 排序/分页 | 预期使用索引 | 设计核对 |
| --- | --- | --- | --- | --- | --- |
| DQ-01 | 登录账号查询与用户状态复核（IF-AUTH-02、IF-USER-12） | `user_account WHERE login_account = ? AND is_deleted = 0` | 单行 | `uk_user_account_login_account_delete_token`（前缀 login_account） | 唯一键兜底重复创建；查询只取 id、enable_status、real_name、dept_id |
| DQ-02 | 凭证读取、失败计数、锁定更新与重置密码（IF-AUTH-02、IF-AUTH-10、IF-AUTH-12、IF-USER-06） | `auth_credential WHERE user_id = ?`；凭证更新 `WHERE id = ? AND version = ?`；重置密码在同一本地事务按 `user_account WHERE id = ? AND version = ?` 校验并更新 `user_account.version = version + 1`，同时更新 `auth_credential` 并 `auth_credential.version = version + 1` | 单行 | `uk_auth_credential_user_id`；主键 | 失败计数与状态按主键加 version 乐观锁更新；重置密码以 user_account.version 作为对外乐观锁版本并返回更新后的 version，auth_credential.version 同步递增 |
| DQ-03 | 会话校验、活动刷新与失效复核（IF-AUTH-09、IF-AUTH-11） | `auth_session WHERE token_digest = ?`；按令牌摘要唯一命中 | 单行 | `uk_auth_session_token_digest` | 每次请求复核 `session_status = 1 AND absolute_expire_time > ?`；最后活动时间按 60 秒节流更新 |
| DQ-04 | 按用户失效会话与在线会话关联（IF-AUTH-03、IF-AUTH-05、IF-AUTH-11、IF-USER-07） | `WHERE user_id = ? AND session_status = 1` | 批处理 | `idx_auth_session_user_id_session_status_invalid_time` | 用户停用/删除/重置或修改密码/强制下线时在调用方事务内批量置失效并写 `invalid_time`；随后按 7 天规则由 DQ-17 清理 |
| DQ-05 | 用户列表与数据范围过滤（IF-USER-01、IF-USER-02） | 数据范围先由应用层按 IF-ROLE-10/11 合并：全部/部门集合→可选 `dept_id IN`；仅本人（data_scope_type=4）→`AND id = ?`（主键）；空范围（无启用角色）→不发起查询直接空分页 total=0。无包含筛选：`user_account WHERE is_deleted = 0 [AND enable_status = ?] [AND id = ? 或 dept_id IN (≤1,000)] ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?`；部门集合>1,000 按每批≤1,000 拆为互斥分支 `UNION ALL` 派生表，外层同排序分页；有账号/姓名包含筛选：SQL 仅按 `is_deleted=0`/可选状态/`id = ?`（仅本人）/可选 `dept_id IN≤1,000`/`(create_time, id) < (?, ?)` 键集条件 `ORDER BY create_time DESC, id DESC LIMIT 200` 分批读取，应用层包含匹配（账号、姓名参数按 AND 组合，无 SQL `LIKE`/函数/OR）并统计 total | 无包含筛选 `LIMIT ? OFFSET ?`（pageSize≤200，offset≤10,000）；有包含筛选内部键集每批 `LIMIT 200`（非外部 API 游标） | 无包含筛选：`idx_user_account_dept_id_create_time_id`（部门过滤）、`idx_user_account_create_time_id`（数据范围全部/排序）、主键（仅本人）；有包含筛选：`idx_user_account_create_time_id`（全局排序与键集）、主键（仅本人） | SQL 不使用模糊匹配或函数、无 OR 跨无索引列、不设上游未定义的创建时间下界条件；所有 SQL 返回≤200 行，禁止一次性读取全表；正常用户规模≤10,000（约 50 批×200），超过 10,000 时继续键集分批至耗尽并 WARN/容量告警、禁止静默截断；G3 以 10,000 用户边界、超限行为与 50 并发验证 P95/失败率，不达标按 CR/ADR 引入外部游标或检索服务；仅本人与空范围口径响应 G2 Critic Minor 3 |
| DQ-06 | 用户角色与权限集合实时计算（IF-ROLE-09、IF-ROLE-12、IF-USER-12） | `user_role WHERE user_id = ? AND is_deleted = 0`；角色按主键批量；`role_menu WHERE role_id IN (...) AND is_deleted = 0`；`menu_node WHERE id IN (...) AND is_deleted = 0` | 批加载，无 N+1 | `uk_user_role_user_id_role_id_delete_token`、主键、`uk_role_menu_role_id_menu_id_delete_token`、主键 | 每请求实时查询，禁止授权缓存；批查询关联表不超过 3 张；菜单生效状态按父子链在应用内存合并 |
| DQ-07 | 数据范围计算与判定（IF-ROLE-10、IF-ROLE-11） | `user_role` 按用户取启用角色；`role_info` 按主键取数据范围；`role_data_scope_dept WHERE role_id IN (...) AND is_deleted = 0`；`dept_node WHERE is_deleted = 0` 取子树 | 批加载 | 主键、`uk_role_data_scope_dept_role_id_dept_id_delete_token`、`idx_dept_node_parent_id_display_order_create_time_id` | 部门树按 `parent_id` 与 `display_order, create_time` 排序；自定义部门仅含所选 DeptId 本身 |
| DQ-08 | 菜单树与部门树查询（IF-MENU-01、IF-DEPT-01、IF-MENU-06） | `WHERE is_deleted = 0`；按节点 ID 校验父子链；权限标识唯一性校验按 `permission_code` 查未删除节点 | `ORDER BY parent_id, display_order, create_time, id` 后在内存构树 | `uk_menu_node_permission_code_delete_token`、`idx_menu_node_parent_id_display_order_create_time_id`、`idx_dept_node_parent_id_display_order_create_time_id` | 按 §1.2 8.5 边界说明：完整层级树一次加载全部匹配节点（菜单/按钮≤5,000、部门≤2,000，低增长基线），不递归逐层查询、不按列表分页；`is_deleted` 在扫描时过滤 |
| DQ-09 | 角色列表、详情与删除关联校验（IF-ROLE-01、IF-ROLE-02、IF-ROLE-08、IF-ROLE-16） | `role_info WHERE is_deleted = 0`；名称/编码精确查唯一键；`user_role WHERE role_id = ? AND is_deleted = 0` | `ORDER BY create_time DESC, id DESC` | `uk_role_info_role_code_delete_token`、`uk_role_info_role_name_delete_token`、`idx_role_info_create_time_id`、`idx_user_role_role_id_is_deleted` | 角色表 ≤1,000 行为小表；关联用户计数按 role_id 索引统计 |
| DQ-10 | 菜单删除清理与部门删除引用校验（IF-MENU-05、IF-ROLE-15、IF-DEPT-04、IF-ROLE-14） | `menu_node WHERE parent_id = ? AND is_deleted = 0`；`role_menu WHERE menu_id = ? AND is_deleted = 0`；受影响角色 `role_info WHERE id IN (...) AND is_deleted = 0`；`dept_node WHERE parent_id = ? AND is_deleted = 0`；`user_account WHERE dept_id = ? AND is_deleted = 0`；`role_data_scope_dept WHERE dept_id = ? AND is_deleted = 0` | 计数/批量逻辑删除/受影响角色版本递增 | `uk_menu_node_parent_id_menu_name_delete_token`、`idx_role_menu_menu_id_is_deleted`、`uk_dept_node_parent_id_dept_name_delete_token`、`idx_user_account_dept_id_create_time_id`、`idx_role_data_scope_dept_dept_id_is_deleted` | 有下级/归属/引用即拒绝删除；菜单删除经 IF-ROLE-15 清理 `role_menu` 时在同一事务内将受影响角色（去重）的 `role_info.version` 加 1 并记录受影响角色数审计；逻辑删除按条件更新并写审计 |
| DQ-11 | 字典类型管理列表与详情（IF-CONFIG-01、IF-CONFIG-02） | `config_dict_type WHERE is_deleted = 0 [AND dict_name = ?] [AND dict_code = ?] [AND enable_status = ?]`（名称/编码/状态按精确等值筛选）；详情 `WHERE id = ? AND is_deleted = 0` | `ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?`（pageSize≤200，total 用同条件 `COUNT(*)`） | `uk_config_dict_type_dict_code_delete_token`、`idx_config_dict_type_create_time_id` | 字典类型 ≤1,000 低增长配置表；明确排序与分页消除顺序不稳定与跨页重复/遗漏（规范 6.5） |
| DQ-18 | 字典项管理列表（IF-CONFIG-06） | 筛选语义：不传 `itemLabel`/`itemValue` 或空串/纯空白时视为未传；`itemValue` 精确等值；`itemLabel` 应用层包含匹配（SQL 不在任何列使用 `LIKE`/函数）；两参数同时传入按 AND 组合；不加 `enable_status` 过滤，返回全部状态供维护。①无 `itemLabel` 包含筛选：`config_dict_item WHERE is_deleted = 0 AND dict_type_id = ? [AND item_value = ?]`，total 用同条件 `COUNT(*)`；②有 `itemLabel` 包含筛选：SQL 仅按 `is_deleted = 0 AND dict_type_id = ? [AND item_value = ?]` 与键集 `(display_order, id) > (?, ?)` 读取，应用层对 `item_label` 做包含匹配、统计 total 并截取请求页（同时传入 `itemValue` 时在 SQL 侧精确过滤，与 `itemLabel` 按 AND 组合） | 无 `itemLabel`：`ORDER BY display_order ASC, id ASC LIMIT ? OFFSET ?`（pageSize≤200，offset≤10,000，total 用同条件 `COUNT(*)`）；有 `itemLabel`：内部键集 `ORDER BY display_order ASC, id ASC LIMIT 200` 分批（非外部 API 游标） | 无 `itemLabel`：`idx_config_dict_item_dict_type_id_display_order_id`（排序分页）、`uk_config_dict_item_dict_type_id_item_value_delete_token`（item_value 精确等值）；有 `itemLabel`：`idx_config_dict_item_dict_type_id_display_order_id`（类型过滤、显示顺序+主键唯一排序与键集） | 每批 SQL 返回≤200 行，不一次性读全表；字典项容量上限 20,000（约 100 批×200），超过时继续键集分批至耗尽并 WARN/容量告警，禁止静默截断；与管理端全部状态查询一致；`itemValue` 长度上限 100、`itemLabel` 长度上限 128，空串/纯空白视同未传，超长由 API 层 100001 拒绝；G3 验证 20,000 边界与 50 并发执行计划/P95/失败率 |
| DQ-19 | 按字典类型编码读取启用字典项（IF-CONFIG-10） | 先查 `config_dict_type WHERE dict_code = ? AND is_deleted = 0 AND enable_status = 1`，未命中返回空列表；命中后 `config_dict_item WHERE is_deleted = 0 AND dict_type_id = ? AND enable_status = 1` | `ORDER BY display_order ASC, id ASC LIMIT ? OFFSET ?`（pageSize≤200） | `uk_config_dict_type_dict_code_delete_token`、`idx_config_dict_item_dict_type_id_display_order_id` | 仅返回启用类型下启用项；管理列表与业务读取 SQL 分离；索引覆盖排序；停用类型/不存在类型返回空列表 |
| DQ-12 | 参数列表分页（IF-CONFIG-11） | `config_param WHERE is_deleted = 0 [AND param_name = ?] [AND param_code = ?] [AND enable_status = ?]`（精确等值筛选） | `ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?`（pageSize≤200，total 用同条件 `COUNT(*)`） | `uk_config_param_param_code_delete_token`、`idx_config_param_create_time_id` | 参数 ≤2,000 低增长配置表；补充唯一确定排序与匹配索引满足规范 6.5/6.1 |
| DQ-20 | 参数详情与按编码读取（IF-CONFIG-12、IF-CONFIG-17） | `config_param WHERE id = ? AND is_deleted = 0`；按编码 `WHERE param_code = ? AND is_deleted = 0`（返回停用状态或未找到，不返回值） | 单行 | 主键、`uk_config_param_param_code_delete_token` | 读取不缓存，状态变更即时反映；停用参数不返回值、不存在返回未找到 |
| DQ-13 | 审计查询、游标分页与流式导出（IF-AUDIT-01 至 IF-AUDIT-04） | `operate_time` 范围裁剪分区；操作审计可选 `operator_account = ?`（精确）、`module_type = ?`、`operation_type = ?`、`result_status = ?`（精确枚举编码）；登录日志可选 `login_account = ?`（精确）、`source_ip = ?`、`event_type = ?`、`result_status = ?`（精确）；**total 封顶计数**：与列表同筛选条件下执行 `SELECT COUNT(*) FROM (SELECT 1 FROM audit_operation_log WHERE operate_time >= ? AND operate_time < ? AND operator_account = ? LIMIT 10001) t`（登录日志同构替换表名与账号条件，按实际筛选条件增减谓词并按分区裁剪与索引条件执行），≤10,000 返回精确 total，超过返回 10,001 表示 10000+（Q-DB-R-10） | `ORDER BY operate_time DESC, id DESC`；浅翻页 `LIMIT ?, ?`；深翻页 `(operate_time, id) < (?, ?)` | `idx_audit_operation_log_operate_time_id`、`idx_audit_operation_log_operator_account_operate_time_id`、`idx_audit_operation_log_module_type_operate_time_id`、`idx_audit_operation_log_operation_type_operate_time_id`；登录日志 `idx_audit_login_log_operate_time_id`、`idx_audit_login_log_login_account_event_type_operate_time_id`、`idx_audit_login_log_source_ip_operate_time_id` | 未指定时间范围时扫描当前全部在线分区，不做 180 天过滤；指定范围时分区裁剪；操作人按 `operator_account` 索引精确匹配，不按 `operator_id` 筛选；`result_status` 为低区分度剩余条件；账号/模块/操作类型枚举组合索引口径见 §4.2 低区分度组合索引说明；total 不做无界全量跨分区聚合、扫描匹配行上限 10,001，契合 ADR-0009 §5 且不触发 8.8 大表汇总；导出按游标分批读取，不一次载入内存 |
| DQ-14 | 幂等记录查询与过期清理（平台支撑层） | `platform_idempotency_record WHERE interface_code = ? AND idempotency_key = ?`；清理 `WHERE expire_time < ? ORDER BY expire_time, id LIMIT 500` | 按主键/唯一键；清理分批 `LIMIT 500` | `uk_platform_idempotency_record_interface_code_idempotency_key`、`idx_platform_idempotency_record_expire_time` | 同一接口同一幂等键全局至多一条记录；同键同请求指纹返回首次快照；请求指纹含认证用户标识摘要，同一接口同键跨用户复用必异指纹并按冲突（409/100006）拒绝且不重放他人响应；过期 24 小时物理删除，按索引时间顺序分批推进 |
| DQ-15 | 初始化幂等标记（IF-USER-09） | `user_init_marker WHERE marker_code = ?`；初始化插入按唯一键冲突查重 | 单行 | `uk_user_init_marker_marker_code` | 仅在 user_init_marker 不存在时执行初始化；重复执行不产生新数据 |
| DQ-16 | 安全策略查询与保存（IF-AUTH-06、IF-AUTH-07） | `auth_security_policy WHERE policy_key = ?`；保存按 `policy_key` 更新或插入 | 单行/9 项小结果集 | `uk_auth_security_policy_policy_key` | 表 ≤50 行，缺行返回应用默认值；更新带 `version` 乐观锁，非法值拒绝且保持原值 |
| DQ-17 | 会话到期标记与 7 天清理（应用惰性清理/运维脚本；不新增定时任务表） | 绝对到期 `WHERE session_status = 1 AND absolute_expire_time < ? ORDER BY absolute_expire_time, id LIMIT 500`；空闲到期 `WHERE session_status = 1 AND last_active_time < ? ORDER BY last_active_time, id LIMIT 500`（空闲 cutoff 为当前时间减当前 `session_idle_minutes`）；失效清理 `DELETE WHERE session_status IN (2,3,4,5) AND invalid_time < ? ORDER BY invalid_time, id LIMIT 500` | 批处理，单批≤500 条，按时间+主键确定推进 | `idx_auth_session_session_status_absolute_expire_time`、`idx_auth_session_session_status_last_active_time`、`idx_auth_session_session_status_invalid_time` | 等值列 `session_status` 在前、范围列 `absolute_expire_time`/`last_active_time`/`invalid_time` 在后，符合《MySQL 数据库设计规范》6.2；覆盖从未再访问但已到期（绝对或空闲）的 `session_status=1` 记录：先批量更新为 `session_status=2`、`invalid_time=?`、`version=version+1`，保留 7 天后再物理删除；清理不在 Redis 访问，仅更新 MySQL 状态，不推翻 §6.1 会话行数估算 |

低区分度组合索引说明（响应评审 S3）：`auth_session` 的 `session_status` 为等值/`IN` 条件、时间字段为范围列，按《MySQL 数据库设计规范》6.2 等值列必须在前；`session_status=1` 仅对应活动会话（≤1,000，相对失效保留集合为高选择性小集合），`session_status IN (2,3,4,5)` 配合 `invalid_time < ?` 按时间范围分批推进。`audit_operation_log` 的 `module_type`（7 个值）、`operation_type`（13 个值）等枚举列仅在组合索引中作为等值过滤列与高区分度时间列组合使用，不建立低区分度单列索引；`idx_audit_operation_log_module_type_operate_time_id` 支撑“模块类型等值 + 时间范围/倒序”按 `ORDER BY operate_time DESC, id DESC` 的分页与游标，`result_status` 作为剩余条件下推；`idx_audit_login_log_login_account_event_type_operate_time_id` 以高区分度账号前导并覆盖事件类型与时间排序。上述组合索引均为等值/范围查询路径而非低区分度单列索引，选择性、执行计划与多分区默认查询效果在 G3 以代表性数据与 `EXPLAIN` 复核，如不满足再按变更流程评估其他组合索引或调整索引清单。

## 5. 参照关系

全库不建立数据库外键与级联；下表参照关系均由应用层在事务或公开接口（TD §7）中校验并维护，禁止跨模块直接表访问（TD §4.2、§4.3）。

| 来源表.字段 | 目标表.字段 | 关系 | 删除/变更联动 | 完整性保障方式 |
| --- | --- | --- | --- | --- |
| auth_credential.user_id | user_account.id | 1 对 1（随用户存续） | 删除用户时同一本地事务经 IF-AUTH-13 物理删除凭证行；新增/改密经 IF-AUTH-10、IF-AUTH-12 更新凭证；重置密码由 IF-USER-06 在同一事务校验并递增 user_account.version，同时经 IF-AUTH-12 更新凭证并递增 auth_credential.version（DQ-02） | MOD-AUTH 独占读写；凭证唯一键 user_id；应用校验用户存在 |
| auth_session.user_id | user_account.id | 1 对 N | 停用/删除/重置密码经 IF-AUTH-11 同一事务标记会话失效；删除用户后 7 天内由会话清理物理删除 | MOD-AUTH 独占读写；`session_status` 与 `invalid_time` 复核；应用校验用户状态 |
| user_account.dept_id | dept_node.id | N 对 1 | 部门有归属用户时经 IF-USER-11 拒绝删除；删除用户时 dept_id 置 0 清空归属 | MOD-USER 只存标识；部门存在性经 IF-DEPT-05 校验 |
| user_role.user_id | user_account.id | N 对 1 | 删除用户时同一事务逻辑删除关联行并覆盖 user_id=0、role_id=0、delete_token=id；编辑用户替换角色时逻辑删除旧关联 | MOD-USER 独占读写；唯一键 `(user_id, role_id, delete_token)`；角色校验经 IF-ROLE-16 |
| user_role.role_id | role_info.id | N 对 1 | 角色存在关联用户时经 IF-USER-10 拒绝删除；角色停用不删除关联但权限计算忽略停用角色 | MOD-USER 存标识，MOD-ROLE 按 IF-USER-12 读取；无跨模块 SQL |
| role_menu.role_id | role_info.id | N 对 1 | 删除角色时同一事务逻辑删除角色菜单关联；内置角色禁止删除 | MOD-ROLE 独占读写；唯一键 `(role_id, menu_id, delete_token)` |
| role_menu.menu_id | menu_node.id | N 对 1 | 删除菜单/按钮时经 IF-ROLE-15 同一事务逻辑删除关联、将受影响角色（去重）role_info.version 加 1 并返回受影响角色数；菜单停用时权限计算忽略其及下级 | MOD-MENU 调用 IF-ROLE-15；菜单生效性经 IF-MENU-06 校验 |
| role_data_scope_dept.role_id | role_info.id | N 对 1 | 删除角色时同一事务逻辑删除其自定义部门关联 | MOD-ROLE 独占读写；唯一键 `(role_id, dept_id, delete_token)` |
| role_data_scope_dept.dept_id | dept_node.id | N 对 1 | 部门被自定义数据范围引用时经 IF-ROLE-14 拒绝删除 | MOD-ROLE 存标识；部门存在性经 IF-DEPT-05 校验 |
| menu_node.parent_id | menu_node.id | 自引用树 N 对 1（根级为 0） | 有子节点拒绝删除；禁止移动到自身或下级，父节点须满足类型约束 | MOD-MENU 独占读写；应用循环校验与层级校验；`parent_id=0` 表示根级 |
| dept_node.parent_id | dept_node.id | 自引用树 N 对 1（根部门为 0） | 根部门不可删除、不可调整上级；有下级拒绝删除；禁止成环 | MOD-DEPT 独占读写；应用循环校验；`is_root=1` 保护根部门 |
| config_dict_item.dict_type_id | config_dict_type.id | N 对 1 | 字典类型存在字典项时拒绝删除；删除字典项为逻辑删除并审计 | MOD-CONFIG 独占读写；唯一键 `(dict_type_id, item_value, delete_token)` |
| auth_security_policy.policy_key | 无跨表引用 | 独立配置 | 当前值长期保留，按 key 幂等更新；非法值拒绝保存 | MOD-AUTH 独占读写；唯一键 policy_key |
| user_init_marker.marker_code | 无跨表引用 | 独立标记 | 单记录长期保留，重复初始化不新增 | MOD-USER 独占读写；唯一键 marker_code |
| config_param.param_code | 无跨表引用 | 独立配置 | 逻辑删除；按编码读取启用值或返回未找到 | MOD-CONFIG 独占读写；唯一键 `(param_code, delete_token)` |
| audit_operation_log.operator_id / target_id | 无数据库外键（快照字段） | 审计快照 | 日志只追加；用户/角色等删除后仍保留历史快照，超 180 天按 §7.2 归档清理 | MOD-AUDIT 独占读写；应用账号仅 INSERT/SELECT |
| audit_login_log.operator_id / login_account | 无数据库外键（快照字段） | 审计快照 | 日志只追加；强制下线同时记录操作人快照；超 180 天按 §7.2 归档清理 | MOD-AUDIT 独占读写；应用账号仅 INSERT/SELECT |
| platform_idempotency_record | 无跨表引用 | 独立临时记录 | 保留 24 小时后物理删除；不设逻辑删除 | 平台支撑层独占读写；唯一键 `(interface_code, idempotency_key)` |

## 6. 容量与性能

### 6.1 一年内容量估算

估算口径：依据 TD §6.2 与各 MOD 第 10 节规模基线（用户≤10,000、角色≤1,000、角色权限关联≤20,000、菜单与按钮≤5,000、部门≤2,000、字典类型≤1,000、字典项≤20,000、参数≤2,000、安全策略≤50 项、同时在线会话≤1,000、审计与登录日志合计每日新增≤100,000 条且 180 天≤18,000,000 条）。单行大小为平均估算（含变长字段平均占用），总存储含数据页与索引页并预留 30% 余量；标注“低增长表”的字典/配置表按固定小数据集评估。以下为静态估算，实际以运维容量监控为准。

| 表名 | 所属模块/数据级别 | 上线后一年内预计行数 | 日增量/年增量 | 单行大小估算 | 年总存储估算（含索引） |
| --- | --- | --- | --- | --- | --- |
| auth_credential | MOD-AUTH/高敏感 | ≤10,000 | 随用户新增，约 10 至 30 行/日 | 约 0.3 KB | 约 4 MB |
| auth_session | MOD-AUTH/高敏感 | 存活≤1,000；到期/失效保留 7 天（含未再访问但已到期会话按 DQ-17 每日批量标记后清理），按 10,000 用户每日各登录 1 次规划约 70,000 行，容量预留 100,000 行 | 按登录量波动，规划约 10,000 行/日 | 约 0.35 KB | 约 50 MB |
| auth_security_policy | MOD-AUTH/内部 | ≤50 行（当前 9 项） | 0 至 9 行/日（首次保存） | 约 0.2 KB | 小于 1 MB（低增长表） |
| user_account | MOD-USER/敏感 | ≤10,000 | 约 10 至 30 行/日 | 约 0.5 KB | 约 7 MB |
| user_role | MOD-USER/敏感 | 规划 50,000（10,000 用户，平均每用户约 5 条含历史删除行） | 约 100 行/日 | 约 0.15 KB | 约 11 MB |
| user_init_marker | MOD-USER/内部 | 1 | 仅首次初始化 1 行 | 约 0.2 KB | 小于 1 MB（低增长表） |
| role_info | MOD-ROLE/内部 | ≤1,000 | 约 1 至 5 行/日 | 约 0.5 KB | 约 1 MB |
| role_menu | MOD-ROLE/内部 | ≤20,000（含删除行预留 30,000） | 约 50 行/日 | 约 0.15 KB | 约 7 MB |
| role_data_scope_dept | MOD-ROLE/内部 | 按角色≤1,000、每角色自定义部门平均≤10 规划 10,000 行 | 约 20 行/日 | 约 0.15 KB | 约 3 MB |
| menu_node | MOD-MENU/内部 | ≤5,000 | 约 5 行/日（初始化与配置期集中） | 约 0.4 KB | 约 3 MB |
| dept_node | MOD-DEPT/内部 | ≤2,000 | 约 5 行/日 | 约 0.4 KB | 约 1.5 MB |
| config_dict_type | MOD-CONFIG/内部 | ≤1,000 | 约 1 行/日 | 约 0.35 KB | 小于 1 MB（低增长表） |
| config_dict_item | MOD-CONFIG/内部 | ≤20,000 | 约 20 行/日 | 约 0.35 KB | 约 11 MB |
| config_param | MOD-CONFIG/内部 | ≤2,000 | 约 2 行/日 | 约 0.6 KB（参数值上限 2000 字符） | 约 2 MB（低增长表） |
| audit_operation_log | MOD-AUDIT/高敏感 | 规划 18,250,000 行/年（按两表各 50,000 条/日规划拆分）；两表合计共享上限 36,500,000 行/年 | 规划 50,000 条/日；两表共享上限 100,000 条/日（单表倾斜上界受合计约束） | 约 1.5 KB（含变更快照平均占用） | 规划年写入约 40 GB（含索引）；在线窗口峰值规划约 10,750,000 行、数据+索引约 24 GB |
| audit_login_log | MOD-AUDIT/高敏感 | 规划 18,250,000 行/年（按两表各 50,000 条/日规划拆分）；两表合计共享上限 36,500,000 行/年 | 规划 50,000 条/日；两表共享上限 100,000 条/日（单表倾斜上界受合计约束） | 约 0.5 KB | 规划年写入约 14 GB（含索引）；在线窗口峰值规划约 10,750,000 行、数据+索引约 8 GB |
| platform_idempotency_record | 平台支撑层/高敏感 | 24 小时留存峰值≤100,000 行 | 按写接口请求，≤100,000 行/日（24 小时后物理删除，不累计） | 约 1 至 4 KB | 峰值约 0.15 至 0.4 GB |

容量结论：14 张非审计业务表（含 `auth_*`、MOD-USER/ROLE/MENU/DEPT/CONFIG 表）逐年估算合计约 103 MB（按 150 MB 以内规划）；`platform_idempotency_record` 24 小时留存峰值另计约 150 至 400 MB，业务与平台在线存储峰值合计约 0.5 GB 以内（不含审计日志与 Flyway 元数据表）。两张审计日志按“两表各 50,000 条/日”规划拆分估算：规划年写入合计约 54 GB；在线窗口峰值合计约 2,150 万行，按各自平均行大小估算在线数据+索引约 32 GB（含 30% 余量约 42 GB，规划上限 55 GB）；该 50,000 条/日/表仅为规划拆分，100,000 条/日与在线窗口 2,150 万行/55 GB 为两表合计约束，单表倾斜时仍受合计上限约束。保留与归档按 §7.2 执行；全库在线存储规划小于 60 GB（另计 Flyway 元数据表，体积可忽略），按每日全量备份与 binlog 归档另行规划备份存储。仅两张审计日志表超过《MySQL 数据库设计规范》11.1 的 500 万行阈值，已按 ADR-0009 实施月度分区与超 180 天归档；其余表均在阈值内，若后续监控显示单表超过 500 万行或 2 GB，须先按技术方案/ADR 变更流程评估后再调整。

### 6.2 查询与事务约束

- 事务与隔离级别：全库统一 MySQL 默认隔离级别 `REPEATABLE READ`，应用不得在连接或语句级别修改隔离级别。管理写操作成功与操作审计在同一本地事务提交，失败审计使用独立新事务（ADR-0006）；事务内只包含 MySQL 操作，禁止 Redis 访问、远程调用、消息发送、文件操作与人工等待；单事务目标耗时不超过 1 秒；批量写入单批不超过 500 条（`IN` 条件元素不超过 1,000 个）；失败审计重试受限于有限次数并告警。
- 并发控制与锁：可变数据优先使用 `version` 乐观锁（`UPDATE ... SET version = version + 1 WHERE id = ? AND version = ?` 并校验影响行数）；登录失败计数、锁定、策略保存、会话失效等按主键或高区分度唯一键更新，避免全表锁。会话失效先在同一本地事务提交 `auth_session` 状态与审计，提交后按 ADR-0003 §3 清理 Redis（不在数据库事务内访问 Redis）。需要显式加锁读时仅允许按主键/唯一索引 `FOR UPDATE` 且限定单行或单用户记录范围，不允许多表无顺序加锁；多表/多记录更新按固定表顺序、主键升序执行并有限重试死锁；重置密码在更新 `auth_credential` 的同一本地事务内校验 `user_account.version` 并递增 `user_account.version` 与 `auth_credential.version`，成功响应返回更新后的 `user_account.version`；菜单删除清理角色授权同事务递增受影响角色 `role_info.version`。
- 更新与删除约束：所有 `UPDATE`/`DELETE` 必须带命中索引的条件（主键/唯一键，或已建组合索引的等值列加范围/时间列条件），禁止无 WHERE 或全表扫描/锁全表；业务数据只做逻辑删除（`UPDATE` 置 `is_deleted=1`、`delete_token=id`），物理删除仅限 `auth_credential` 清除、`auth_session` 到期/失效清理与 `platform_idempotency_record` 24 小时清理，且均按索引条件分批执行（单批≤500），批量清理 SQL 使用 `ORDER BY 时间列, id LIMIT 500` 保证推进确定；禁止 `REPLACE INTO`；不使用 `INSERT IGNORE` 吞并异常，初始化幂等通过唯一键冲突判断与事务回滚实现。
- 分页、批量与模糊查询：**列表与分页接口**返回多行的查询必须分页，单页不超过 200 条；菜单树/部门树（IF-MENU-01/IF-DEPT-01）按 §1.2 8.5 边界说明全量加载低增长层级节点（≤5,000/≤2,000）内存构树，不作为分页列表；审计日志查询（IF-AUDIT-01/02）浅翻页偏移量不超过 10,000；未提供 `cursor` 且偏移将超过 10,000 时返回分页参数错误、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 `cursor` 配合 `pageSize` 使用 `(operate_time, id)` 复合游标；非审计列表不支持外部 cursor 参数，按各自唯一确定排序列 `create_time DESC, id DESC`（字典项列表为 `display_order ASC, id ASC`）分页，偏移量 (pageNum-1)*pageSize ≤10,000（超限由 API 层以参数错误拒绝）；导出同步流式按批查询，不一次载入全量。用户列表账号/姓名包含筛选采用应用层包含匹配（SQL 不在任何列使用 `LIKE`/函数/OR；账号、姓名参数同时传入按 AND 组合；数据范围按 §4.2 DQ-05：全部/部门走可选 `dept_id IN`，仅本人走 `id = ?`，空范围不查询直接空分页）：无包含筛选时数据库侧分页（`ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?`，pageSize≤200，total 同条件 `COUNT(*)`；部门集合≤1,000 单查询，>1,000 按每批≤1,000 拆为互斥分支 `UNION ALL` 派生表，外层统一排序分页与 `COUNT(*)`）；有包含筛选时 SQL 仅按 `is_deleted=0`、可选状态、`id = ?`（仅本人）、部门≤1,000 时 `dept_id IN` 与键集 `(create_time, id) < (?, ?)` 按 `ORDER BY create_time DESC, id DESC LIMIT 200` 分批读取（部门>1,000 不构造超限 `IN`，部门归属在应用层过滤），应用层过滤包含并累计 total 与请求页；正常规模≤10,000 用户（约 50 批×200），**超过 10,000 时继续按每批≤200 键集读取直至候选耗尽并输出 WARN/触发容量告警，禁止静默截断或固定 50 批截断**，每批≤200 行、不一次读取全表；字典项列表 `itemLabel` 包含筛选采用同一应用层策略：无 `itemLabel` 时数据库侧按 `dict_type_id` 与可选 `item_value = ?` 精确谓词分页并 `COUNT(*)` 统计 total，有 `itemLabel` 时 SQL 仅含 `dict_type_id`/可选 `item_value = ?`/键集 `(display_order, id) > (?, ?)` 按 `ORDER BY display_order ASC, id ASC LIMIT 200` 分批读取，应用层过滤 `item_label` 包含（与 `itemValue` 精确条件按 AND 组合）并统计 total 与截取请求页，候选受字典项总量上限 20,000 约束（约 100 批×200），超限继续分批并 WARN/告警、禁止静默截断；其余列表与审计日志筛选均为精确等值或时间范围，空串/纯空白筛选参数视同未传；批量 `IN` 不超过 1,000、批量写入单批不超过 500；精确查询与排序使用 §4.2 索引。
- 审计 total 统计口径（Q-DB-R-10，响应 G2 Critic Major 1）：审计查询 total 使用有界封顶计数 SQL `SELECT COUNT(*) FROM (SELECT 1 FROM audit_operation_log WHERE operate_time >= ? AND operate_time < ? AND operator_account = ? LIMIT 10001) t`（登录日志同构替换表名与账号条件；谓词按实际筛选条件与列表查询保持一致，无时间范围时不加时间谓词，仍按分区裁剪与索引条件执行）；计数 ≤10,000 返回精确 total（AC-AUDIT-01-11 等普通数据集精确），超过返回 10,001 表示 10000+（具体响应字段由 API 文档按本口径定义）；不执行无界全量 `COUNT(*)`、不做全量在线跨分区聚合、不新增汇总表、不改上游 TD/ADR-0009，符合 ADR-0009 §5“不在在线接口做全量跨分区聚合”，不登记 8.8 偏离；封顶计数的执行计划/扫描行数与 50 并发性能在 G3 验证。
- 幂等记录与快照约束：`platform_idempotency_record` 唯一键 `(interface_code, idempotency_key)` 不含用户身份列（继承 TD §6.1）；幂等键空间按接口维度全局共享（不按用户隔离）；请求指纹以认证用户标识与接口白名单业务字段共同计算 HMAC-SHA-256（认证用户标识仅进入摘要、不单独落列/不保存明文），同一接口同键跨用户复用必异指纹并按冲突（409/100006）拒绝且不重放他人响应，同一用户同键同参重放首次响应；仅保存非敏感首次响应白名单字段；`platform_idempotency_record` 的请求指纹与首次响应快照不保存姓名、登录账号、密码、令牌、验证码等敏感值明文；该口径与 TD-RBAC-001 v1.7 对齐并在 API 设计与安全测试闭环。
- SQL 与存储程序：全部 SQL 参数化，禁止把外部输入拼接进 SQL；禁止 `SELECT *`；单条语句关联不超过 3 张表；禁止存储过程、触发器、自定义函数与事件定时器；数据库仅负责存取，权限与数据范围合并等业务规则由应用实现；不依赖数据库服务器默认时区换算，时间统一以 UTC+8 写入 `DATETIME(3)`。

### 6.3 分区维护与容量验证

两张审计日志表按 `operate_time` 月度 `RANGE COLUMNS` 分区，分区维护只允许运维归档账号（月度归档清理）与迁移账号（发布流水线基线迁移）执行（见 §9），应用账号无 DDL 权限。

- Flyway 动态分区生成（响应评审 S1）：首版基线由 Flyway Java 迁移（`BaseJavaMigration`）在发布时按 `Asia/Shanghai` 当前月 `M0` 动态计算并生成 6 个完整历史月（`M0-6` 至 `M0-1`）+ 当月 `M0` + 3 个未来缓冲月（`M0+1` 至 `M0+3`）共 10 个分区，分区名 `pYYYYMM`、上界为次月 1 日 `00:00:00.000`（示例见 §2，以 2026-12 为部署月）；不设置 `MAXVALUE` 兜底分区，避免突破 10 个在线分区上限或让错月写入静默落入兜底分区；迁移生成的分区 DDL 仅由日期计算分区名/边界并套用固定模板，不拼接外部输入。
- 分区自检与覆盖判定口径（响应 L1 与 G2 Critic）：每张审计表的当前月/下一月/剩余缓冲判定**按 `information_schema.PARTITIONS` 的 RANGE 上界（`PARTITION_DESCRIPTION`，即 `VALUES LESS THAN`）形成的连续区间覆盖关系计算，不依赖分区名格式**（兼容应急合并生成的 `p202606_202607` 等非 `pYYYYMM` 命名分区）；一个合并区间分区计 1 个在线分区并按其连续区间覆盖相应历史自然月。计算口径：`当前月已覆盖`=当前自然月整月区间被某分区覆盖；`下一月已覆盖`=下一自然月被覆盖；`剩余缓冲分区数`=严格晚于下一月的未来自然月已被现有分区完整覆盖的月份数量（正常 10 分区基线：当前月+下一月+2 个未来缓冲月，剩余缓冲=2）；`单表在线分区数`=对 `audit_operation_log`、`audit_login_log` 分别统计各自 `information_schema.PARTITIONS` 中 `PARTITION_NAME IS NOT NULL` 的分区数量（合并区间分区计 1）；两张审计表分别满足单表在线分区数≤10（两表合计≤20，正常基线每表 10 个），全文“在线分区总数/在线分区数”均按单表口径理解。应用启动自检必须校验两张审计表**当前月已覆盖**，缺失时启动失败并触发告警阻断写入；**下一月已覆盖、剩余缓冲分区数≥1、在线分区总数≤10** 纳入发布核对与每日监控；剩余缓冲分区数<2 即触发 P1 告警（提前于 <1），下一月缺失或缓冲<1 时触发 P1 告警并立即进入应急合并/补分区流程，但不得仅因未来缓冲不足阻断当前已运行服务（当前月分区仍可写入）；发布前若当前月缺失则阻断发布，若下一月/缓冲不足先按应急流程补齐再发布。
- 分区监控告警与处置时限：每日监控两张审计表按上界覆盖口径的当前月/下一月覆盖状态、剩余缓冲分区数（<2 即 P1 告警）、单表在线分区数（合并分区计 1；单表超过 10 或两表合计超过 20 立即 P1 告警并阻断继续补分区，须先清理或应急合并；正常基线每表 10 个、两表合计 20 个）、归档任务结果与最老在线记录时间；**缓冲<2 的 P1 告警由 DBA 值班按应急预案负责，必须在告警后 24 小时内且不迟于当月最后一日 00:00 前完成补分区或应急合并并复核，未完成则升级 P1 值班负责人/阻断发布并启动应急**；归档失败时暂停补充缓冲分区并告警，保留待归档分区，任意时刻单表在线分区总数不超过 10 个（两表合计≤20）。
- 跨月零点运行时防护与写入失败处置（响应 G2 Critic）：应用启动强制校验当前月分区已覆盖；长运行服务在跨月后首次审计写入前（可用短期缓存，但跨月必须强制刷新）校验两张审计表当前月分区已覆盖，缺失时拒绝进入写事务、返回可判定的系统繁忙/维护错误并触发 P1 告警与人工补分区/应急合并；若审计 INSERT 仍因无匹配分区返回 MySQL 错误码 1526，应用捕获后触发 P1 告警、回滚当前业务事务并返回明确失败（不得吞并审计错误、不得丢弃日志或降级跳过审计），分区补齐后由调用方重试；G3 与运维演练须覆盖当前月缺失拒绝、1526 告警处置以及生产规模 `REORGANIZE PARTITION` 的耗时、锁表与写阻塞评估。

```sql
-- 示例：归档校验通过后清理最旧可归档分区（记录均超过 180 天且整月均超期）
ALTER TABLE audit_operation_log DROP PARTITION p202606;
ALTER TABLE audit_login_log DROP PARTITION p202606;
-- 示例：补充后续月份缓冲分区（清理后单表分区数仍不超过 10 个）
ALTER TABLE audit_operation_log ADD PARTITION (PARTITION p202704 VALUES LESS THAN ('2027-05-01 00:00:00.000'));
ALTER TABLE audit_login_log ADD PARTITION (PARTITION p202704 VALUES LESS THAN ('2027-05-01 00:00:00.000'));
-- 应急：连续归档失败导致槽位不足时，合并两个相邻最旧历史月分区（不删除任何行、释放 1 个槽位）
ALTER TABLE audit_operation_log REORGANIZE PARTITION p202606, p202607 INTO (PARTITION p202606_202607 VALUES LESS THAN ('2026-08-01 00:00:00.000'));
ALTER TABLE audit_login_log REORGANIZE PARTITION p202606, p202607 INTO (PARTITION p202606_202607 VALUES LESS THAN ('2026-08-01 00:00:00.000'));
-- 随后立即补齐缺失的下一月分区（单表在线分区数仍保持≤10，两表合计≤20）
ALTER TABLE audit_operation_log ADD PARTITION (PARTITION p202704 VALUES LESS THAN ('2027-05-01 00:00:00.000'));
ALTER TABLE audit_login_log ADD PARTITION (PARTITION p202704 VALUES LESS THAN ('2027-05-01 00:00:00.000'));
```

- 每月 1 日归档窗口：先由归档账号读取并归档最旧可归档分区、核对归档文件行数与校验和后执行 `DROP PARTITION`，再补充下月缓冲分区；归档失败或核对不一致时停止创建缓冲分区并告警，保留待归档分区，任意时刻单表在线分区总数不超过 10 个、两表合计不超过 20 个（清理前最多 8 个数据分区 + 2 个缓冲，清理后 7 个数据分区 + 3 个缓冲）。
- 连续归档失败应急恢复（Q-DB-R-09，响应 L1 评审）：剩余缓冲分区<2 提前 P1 告警；若归档连续失败导致下一月分区即将/已经缺失且无空槽位，运维按预案完成审批与全量备份后，在业务低峰使用归档账号对两张审计表分别将两个相邻最旧历史月分区用 `REORGANIZE PARTITION` 合并为一个连续区间分区（如 `p202606` + `p202607` 合并为 `p202606_202607`，合并保留全部行、数据零删除、分区键 `operate_time` 与 RANGE COLUMNS 类型不变、单表在线分区总数减少 1；MySQL 8.0 语法支持，生产规模应急合并演练列入 G3/运维未验证项）；不得合并当前月、未来月或含未满 180 天记录的分区，不得为腾槽删除任何行；合并后立即 `ADD PARTITION` 补齐下一月分区，当前月与下一月可用、总分区数≤10；合并操作前必须完成备份（合并不可原地回滚，如异常按备份恢复），执行后校验合并前后两分区合计行数相等（数据零丢失）、合并分区最新记录时间早于当前时间减 180 天（即全部分区记录满 180 天在线保留，与不得合并含未满 180 天记录分区的要求一致）、单表在线分区总数≤10 且两表合计≤20（合并分区计 1）、按上界覆盖口径当前月与下一月已覆盖；归档恢复后待合并区间全部记录超过 180 天时按归档流程整分区归档清理；若后续需将应急合并常态化，走 CR 修订 ADR-0009/TD 分区基线。正常月度分区基线、分区键与 `MAXVALUE` 禁止规则不变。
- 应用层清理：`auth_session` 到期标记与失效清理、`platform_idempotency_record` 24 小时清理均在应用/运维清理组件中执行，不触碰审计日志，不在数据库事务内访问 Redis。会话过期标记与清理使用下列按索引条件的分批语句（单批 500 条，循环执行至影响行数为 0；空闲 cutoff 由应用按当前 `session_idle_minutes` 计算为参数绑定，不依赖数据库服务器时区）；`WHERE session_status = 1 AND time_col < ?` 及 `session_status IN (2,3,4,5) AND invalid_time < ?` 的等值状态列在前、时间范围列在后，与 `idx_auth_session_session_status_absolute_expire_time`、`idx_auth_session_session_status_last_active_time`、`idx_auth_session_session_status_invalid_time` 列顺序一致，避免批量清理反复扫描已标记保留行：

```sql
-- 绝对到期：批量标记为 EXPIRED（session_status=2）并写入失效时间
UPDATE auth_session SET session_status = 2, invalid_time = ?, version = version + 1
WHERE session_status = 1 AND absolute_expire_time < ?
ORDER BY absolute_expire_time, id LIMIT 500;
-- 空闲到期：批量标记为 EXPIRED，适用于从未再访问的会话
UPDATE auth_session SET session_status = 2, invalid_time = ?, version = version + 1
WHERE session_status = 1 AND last_active_time < ?
ORDER BY last_active_time, id LIMIT 500;
-- 失效满 7 天后分批物理删除
DELETE FROM auth_session
WHERE session_status IN (2, 3, 4, 5) AND invalid_time < ?
ORDER BY invalid_time, id LIMIT 500;
-- 幂等记录 24 小时物理清理
DELETE FROM platform_idempotency_record WHERE expire_time < ?
ORDER BY expire_time, id LIMIT 500;
```

- 设计期验证记录（临时 MySQL 8.0.40 容器，非生产、非峰值压测；容器已销毁，数据不保留）：

| 验证项 | 命令/操作摘要 | 退出码与结果摘要 |
| --- | --- | --- |
| 17 张业务表 DDL 执行 | 按 §8.1 显式建库语句 `CREATE DATABASE IF NOT EXISTS riccon_rbac DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs` 建库，再从本文档抽取 17 条 `CREATE TABLE` 经标准输入执行 `docker exec -i rbac-db-verify mysql --default-character-set=utf8mb4 riccon_rbac`（容器 `mysql:8.0.40`，测试用一次性口令不写入仓库/文档） | 退出码 0；17 张业务表创建成功 |
| 结构核对 | 查询 `information_schema.TABLES`、`COLUMNS`、`STATISTICS`、`TABLE_CONSTRAINTS`、`PARTITIONS` | 17 张业务表；表注释缺失 0；列注释缺失 0；外键 0；全部 `InnoDB` + `utf8mb4_0900_as_cs`；二级索引合计 40 个且每表不超过 5 个；两张审计日志表各 10 个分区 |
| 排序规则抽样 | 执行 `SELECT 'Admin' = 'admin' COLLATE utf8mb4_0900_as_cs` 并核对库表排序规则 | 退出码 0；等值结果为 0（大小写敏感）；库与全部表排序规则统一 `utf8mb4_0900_as_cs` |
| 约束抽样 | 插入 2 个目录节点（`permission_code` 为 NULL）；`role_info` 按 `role_code` 逻辑删除后以同一编码重建 | 退出码 0；目录 2 行可共存；删除后同编码可重建 |
| 分区裁剪与索引抽样 | 对 `audit_login_log` 与 `audit_operation_log` 分别执行 `EXPLAIN SELECT id, operate_time FROM audit_login_log WHERE operate_time >= '2026-12-01 00:00:00.000' AND operate_time < '2027-01-01 00:00:00.000' ORDER BY operate_time DESC, id DESC LIMIT 10`（另一表同构） | 退出码 0；`partitions=p202612`；`key=idx_audit_operation_log_operate_time_id` / `idx_audit_login_log_operate_time_id`；`Extra` 含 `Using where; Backward index scan; Using index` |

- 待验证项（如实标注；已在 §1.2 登记对《MySQL 数据库设计规范》6.1、11.3、15.1、15.3/15.4 的偏离）：上述实测仅验证 DDL 语法/结构、约束与单分区索引可用性，不代表峰值数据性能结论；峰值容量（在线窗口约 2,150 万条）压测与 50 并发执行计划、**未指定时间范围时跨 7 至 10 个在线分区的默认查询、封顶 total 计数与游标分页执行计划（含多分区 `ORDER BY operate_time DESC, id DESC LIMIT` 与 `COUNT(*) ... LIMIT 10001`，存在合并排序/filesort 风险）**、**用户列表应用层包含筛选键集分批路径（正常≤50 批×200；超过 10,000 继续分批并告警）与部门>1,000 UNION ALL 外层分页在 10,000 边界、超限场景与 50 并发下的执行计划与 P95/失败率**、**字典项列表应用层 itemLabel 包含筛选（`(display_order, id)` 键集每批 `LIMIT 200` 分批过滤/统计，含 `itemValue` 精确谓词组合）在字典项上限 20,000（约 100 批×200）与 50 并发下的执行计划、P95 与失败率**、**审计分区应急 `REORGANIZE PARTITION` 生产规模耗时/锁/写阻塞演练与归档连续失败恢复演练**、**跨月零点当前月分区缺失写入前校验与 1526 告警处置演练**按 TD §10.2 与测试计划在 G3 提供 MySQL 8.x 开发测试实例后验证，当前标记为**未验证**；首个实施数据任务须在 G3 测试前落盘按部署月动态分区的 Flyway 基线脚本并完成 17 张业务表 + 1 张元数据表对象核对；若多分区/封顶计数执行计划不可接受，按 ADR/CR 流程评估默认时间口径或应用层分区归并。实施阶段不得在未验证前将性能指标写为通过。

### 6.4 扩容与复核

每季度与每年结合容量监控复核各表行数、单行大小、索引数量与备份体积；将**未删除用户数 ≤10,000**、**未删除角色≤1,000、菜单≤5,000、部门≤2,000、字典项≤20,000、参数≤2,000、同时在线会话≤1,000** 作为容量不变量纳入季度复核与监控预警（接近阈值 80% 预警、超过阈值即告警；用户数超过 10,000 时用户列表包含筛选路径按 §6.2 继续分批读取并 WARN/告警，禁止静默截断；字典项超过 20,000 时字典项包含筛选路径按 §6.2 继续分批读取并 WARN/告警，禁止静默截断）；审计日志月度按 `information_schema.PARTITIONS` 上界覆盖口径按单表核对在线分区数量（每表≤10、两表合计≤20，合并分区计 1）、当前/下一月覆盖、剩余缓冲分区数（<2 告警）、最老在线记录时间与归档文件；业务表新增功能导致表结构或字段变化时走数据库设计评审与迁移评审。任何分片键调整、分区策略调整或单表超过 500 万行/2 GB 均须先经技术方案/ADR 变更并重新评审。

## 7. 保留期限与归档

### 7.1 逐表保留与清理矩阵

| 表名 | 保留期限 | 归档/清理方式与执行者 | 依据 |
| --- | --- | --- | --- |
| auth_credential | 随用户账号存续；用户删除即清除 | 用户删除时由应用在同一 MySQL 事务内经 IF-AUTH-13 物理 `DELETE` 该行（含散列、失败计数、锁定、强制改密标记）；无独立归档 | TD §4.5、§6.2、ADR-0007、Q-DB-02 |
| auth_session | 有效会话持续存在；到期/失效后保留 7 天 | 退出/强制下线/停用/删除/重置或修改密码在同一事务标记失效；未再访问但已到期会话（绝对到期或空闲到期）由应用惰性清理或运维脚本按 §4.2 DQ-17 与 §6.3 清理 SQL 每日批量置 `session_status=2` 并写 `invalid_time`；`invalid_time` 满 7 天后按 `invalid_time` 索引分批物理删除；不长期归档 | TD §6.2、ADR-0003、ADR-0007 |
| auth_security_policy | 当前值长期保留 | 不删除、不归档；按 `policy_key` 更新当前值并保留版本号；非法值拒绝 | TD §6.1、BR-AUTH-01-12 |
| user_account | 启用/停用期间保留；删除后覆盖 PII 并逻辑删除 | 删除用户时立即清空 `login_account`、`real_name`、`dept_id` 等个人信息并置 `is_deleted=1`、`delete_token=id`；其余逻辑删除行默认长期保留用于业务键释放与审计核对，清理/归档按 §7.4 量化触发条件与流程执行 | PRD-100 §8、MOD-USER §10、ADR-0007、Q-DB-02 |
| user_role | 关联有效期间保留；删除/替换后逻辑删除 | 删除用户时同一事务置 `is_deleted=1`、`delete_token=id` 并覆盖 `user_id=0`、`role_id=0` 清除关联；编辑角色分配时旧关联逻辑删除；逻辑删除行按 §7.4 处理 | ADR-0007、Q-DB-02 |
| user_init_marker | 长期保留（单记录） | 不清理、不归档；仅首次初始化写入 | MOD-USER §10、TD §6.1 |
| role_info | 长期保留，删除后逻辑移除 | 逻辑删除 `is_deleted=1`、`delete_token=id`；删除同时逻辑删除 `role_menu`、`role_data_scope_dept`；逻辑删除行默认长期保留，按 §7.4 量化触发与流程归档/清理 | ADR-0007 |
| role_menu | 长期保留，删除角色/菜单时逻辑移除 | 逻辑删除；随角色/菜单删除联动置 `is_deleted=1`、`delete_token=id`；按 §7.4 处理 | ADR-0007 |
| role_data_scope_dept | 长期保留，删除角色时逻辑移除 | 逻辑删除；随角色删除联动；按 §7.4 处理 | ADR-0007 |
| menu_node | 长期保留，删除后逻辑移除 | 逻辑删除；有子节点禁止删除；删除时经 IF-ROLE-15 逻辑删除 `role_menu` 关联；按 §7.4 处理 | ADR-0007 |
| dept_node | 长期保留，删除后逻辑移除 | 逻辑删除；根部门与有下级/用户/引用部门禁止删除；按 §7.4 处理 | ADR-0007 |
| config_dict_type | 长期保留，删除后逻辑移除 | 逻辑删除；存在字典项禁止删除；按 §7.4 处理 | ADR-0007 |
| config_dict_item | 长期保留，删除后逻辑移除 | 逻辑删除；审计记录删除前值；按 §7.4 处理 | ADR-0007 |
| config_param | 长期保留，删除后逻辑移除 | 逻辑删除；审计记录删除前值；按 §7.4 处理 | ADR-0007 |
| audit_operation_log | 不少于 180 天；满 180 天（含）在线可查可导出；超过 180 天且整月超期后归档清理 | 应用账号无 UPDATE/DELETE；每月 1 日由运维归档账号归档至企业内网受控归档存储的加密文件，核对成功后 `DROP PARTITION`；归档查询经运维受理恢复至临时查询环境并留访问记录 | PRD-100 §8、MOD-AUDIT §10、ADR-0006、ADR-0009 |
| audit_login_log | 不少于 180 天；满 180 天（含）在线可查可导出；超过 180 天且整月超期后归档清理 | 同 `audit_operation_log`；应用账号仅 INSERT/SELECT | 同上 |
| platform_idempotency_record | 24 小时 | 由应用或运维按 `expire_time` 索引 `ORDER BY expire_time, id LIMIT 500` 分批物理删除（单批≤500 条）；不设逻辑删除、不归档；不记录 login/logout/captcha 豁免接口 | TD §6.2、ADR-0007 |

说明：逻辑删除表已删除行不作为业务查询数据返回（应用查询统一过滤 `is_deleted=0`）；删除前值由操作审计留存不少于 180 天；若后续要求物理清理逻辑删除行，须按 §7.4 触发、备份与变更评审流程执行，不得未备份直接删除。

### 7.2 审计日志在线窗口与归档规则

- 在线窗口：当前月 + 6 个完整月 + 最多 3 个缓冲月，单表在线分区总数不超过 10 个（两表合计≤20）；未指定时间范围的查询默认覆盖当前全部在线分区（不做 180 天过滤），保证满 180 天（含）日志仍可查询与导出；指定时间范围时按分区裁剪只扫描命中分区。
- 归档条件：记录产生时间超过 180 天，且所在自然月分区全部记录均超过 180 天。清理前必须由归档账号校验该分区最晚记录时间早于当前时间减 180 天，并完成归档文件行数/校验和核对。
- 归档频率与执行：每月 1 日由运维执行一次；归档存储为企业内网受控归档存储中的加密归档文件，受最小权限和访问审批控制；归档失败时暂停补充缓冲分区并触发 P1 告警，按 §6.3 应急合并/补分区流程保证当前月与下一月可用、单表在线分区≤10（两表合计≤20）且不删除任何行。
- 归档数据查询：不提供在线管理界面查询归档数据；通过运维受理流程检索归档文件或恢复至临时归档查询环境，保留查询申请与访问记录；归档文件保留期限与备份周期由运维手册及隐私与运维说明承载。
- 日志不可篡改：应用账号对两张审计日志表仅 `INSERT`、`SELECT`，无 `UPDATE`/`DELETE`；数据库层不提供审计日志修改/删除接口；任何用户含超级管理员均不能通过应用修改或删除日志；归档清理只允许运维独立归档账号执行。

### 7.3 个人信息清除范围与保留边界

个人信息清除范围清单（与 ADR-0007、TD §6.2 一致）：`user_account`、`user_role`、`auth_credential`、`auth_session`、审计快照、幂等快照、Redis 键、备份。删除用户在单一 MySQL 本地事务内完成：用户行覆盖清空登录账号/姓名/部门并逻辑删除；`user_role` 逻辑删除并覆盖清空关联标识；`auth_credential` 物理删除行；`auth_session` 标记失效；写入成功审计（保留删除前真实值快照，展示层按权限脱敏）。事务提交后按 ADR-0003 §3 清理 Redis 活跃索引与重试告警；数据库事务内禁止 Redis 访问。审计日志与登录日志按不少于 180 天保留历史操作事实（真实账号/操作人/对象名与变更前后值快照，展示层脱敏），超过 180 天按 §7.2 归档清理；`platform_idempotency_record` 不保存姓名、登录账号、密码、令牌、验证码等敏感值且 24 小时物理删除；备份中历史个人信息按备份周期滚动覆盖并受访问控制。Redis 键（验证码、频率窗口、活跃会话索引）按各自 TTL 自动过期，不落 MySQL。

审计快照存储与展示脱敏规则（Q-DB-R-08，响应 L1 评审）：`audit_operation_log.target_name`（对象为用户时为真实姓名/账号）、`change_before`、`change_after`、`extra_info` 按上游 MOD-AUDIT BR-AUDIT-01-02、FEAT-USER-01 AC-USER-01-08 与 PRD-100 GBR-02 记录真实非凭据业务值，仅记录发生变化字段与必要操作对象，不写完整实体转储；严禁写入密码明文、密码散列、图形验证码、令牌等凭据。脱敏在展示/查询层执行：管理端审计查询、详情、日志列表默认按 PRD-100 §8 规则对登录账号/操作人/姓名脱敏展示（姓名保留姓氏其余字符 `*`，如 `张*`；登录账号保留首末字符中间 `***`，如 `z***n`，长度不足 3 全部 `***`）；具备敏感数据查看权限的管理员才可查看完整账号并记录操作审计（成功与失败均记）；导出必须校验导出权限并记录导出审计，操作审计导出保留完整操作人账号、登录日志导出保留完整账号（BR-AUDIT-01-06/07）。`operator_account`、`login_account`、`target_name`、`change_*`、`extra_info` 等真实值存入审计表，受 §1.2 高敏感明文偏离记录的最小权限、备份加密、内网隔离与 180 天归档控制；`target_id` 保留内部标识。安全测试须验证：审计查询响应与界面默认脱敏、无权限查看完整账号被拒绝并记失败审计、导出需权限且记导出审计、密码/密码散列/图形验证码/令牌不出现在任何审计字段、快照真实值仅经授权接口可见。

### 7.4 逻辑删除行清理与归档方案（响应评审 S7）

适用 10 张逻辑删除表（`user_account`、`user_role`、`role_info`、`role_menu`、`role_data_scope_dept`、`menu_node`、`dept_node`、`config_dict_type`、`config_dict_item`、`config_param`）；已删除行默认长期保留用于业务键释放与审计核对，删除用户时 PII 已在同一事务清空/覆盖。满足以下任一量化触发条件时启动清理/归档评估：

- 单表总行数达到 4,000,000 行（《MySQL 数据库设计规范》11.1 的 500 万行阈值 80%）或存储达到 1.6 GB（2 GB 阈值 80%）；
- 单表 `is_deleted=1` 行数达到 100,000 行，或 `is_deleted=1` 行数占该表总行数比例达到 30% 且逻辑删除行数达到 10,000 行；
- 年度容量评审发现逻辑删除行持续增长并影响查询、索引体积、备份窗口或还原时间。

执行流程（触发后由运维与产品/研发按变更评审闭环，禁止应用或运维无审批直接清理）：1）按表统计总行数、`is_deleted=1` 行数/占比、存储与最老删除时间（以 `update_time` 作为删除时间近似，删除操作会更新该字段）；2）提交清理/归档变更申请，列明表、范围、预计删除行数、锁与性能影响、备份位置、恢复方式并完成独立评审；3）执行前完成全量备份与 binlog 归档并验证可恢复；4）将待清理行归档至企业内网受控加密归档文件并记录行数/校验和（若该表删除行已清空 PII 且无恢复价值，需在申请中登记无需归档理由），归档文件访问按最小权限审批；5）在业务低峰期由按清理 CR 临时授权的独立清理账号 `riccon_rbac_cleaner`（默认锁定且无权限，仅在审批窗口内获得 CR 指定逻辑删除表的 SELECT/DELETE，见 §9.1、§9.3）按主键升序分批物理删除：以 `role_menu` 为例执行 `DELETE FROM role_menu WHERE id > ? AND is_deleted = 1 ORDER BY id LIMIT 500`（各逻辑删除表的表名由迁移脚本白名单枚举，不拼接外部输入；条件以主键范围推进，单批≤500 行，事务短小、可断点续跑且重复执行幂等，禁止按低区分度列全表删除）；6）清理后按以下可判定项核对并记录：① 清理前后对目标表（例如 `role_menu`）执行 `SELECT COUNT(*) FROM role_menu WHERE is_deleted = 0` 结果相等，活跃业务行数未变；② 对核心查询执行 `EXPLAIN` 确认命中设计索引且无全表扫描（小表按规范 11.3 豁免并在记录中说明）；③ 在事务中验证对刚清理的已删除行业务键重新插入同键未删除记录成功、再次插入同键相同业务键触发唯一索引冲突（验证后回滚，不留下测试数据）；④ 从备份恢复演练核对恢复后目标表行数与清理前基线相等、归档记录数/校验和与归档清单一致；⑤ 将上述结果写入执行记录并登记文档变更记录；7）未触发时保持长期保留，不做自动清理。

## 8. 变更与回滚

### 8.1 变更触发条件与执行方式

- 触发条件：首版基线初始化（V1 基线迁移脚本由 Flyway 版本化迁移管理，发布流水线在应用启动前执行）；任何表结构、字段、索引、分区或权限变更；测试/预发环境迁移失败、发布冒烟失败、核心流程异常、数据错误、初始化数据异常或核心接口错误率超过日常水平 2 倍且持续 5 分钟。
- 迁移规范：脚本纳入版本管理并按顺序编号，已执行脚本不得修改，修正以新脚本追加；建库前置由迁移账号在发布流水线执行显式建库语句 `CREATE DATABASE IF NOT EXISTS riccon_rbac DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs;`（禁止继承服务器默认排序规则）；首版基线迁移按 §6.3 使用 Flyway Java 迁移按部署当月动态生成审计分区（禁止使用静态过期分区基线），发布前在测试环境演练并校验当前月已覆盖（按上界覆盖口径）、单表在线分区总数≤10（两表合计≤20），检查下一月已覆盖与剩余缓冲分区数并将剩余缓冲<2 或下一月未覆盖触发 P1 告警与应急流程；`riccon_rbac_migrator` 按 §9.1/§9.4 默认锁定、仅发布单窗口临时解锁授权并到期自动 `KILL`/`REVOKE`/`ACCOUNT LOCK` 与留存授权回收记录；Flyway 迁移元数据表 `riccon_rbac.flyway_schema_history` 由迁移账号在发布流水线创建并维护，属迁移元数据而非业务表，应用账号仅 SELECT 只读用于启动时校验迁移版本、不自动建表/改表；应用账号与迁移账号分离；执行前完成全量备份或确认可恢复备份，评估受影响行数与锁表时间，预计锁表超过 1 秒或数据超过 500 万行时使用在线变更方式；生产变更须独立评审并留存执行、核对记录（《MySQL 数据库设计规范》第 9、10.3 章）。
- 发布顺序：发布前配置快照与 MySQL 全量备份及恢复校验 → 启动 MySQL → 发布流水线执行 Flyway 迁移（创建/更新 `flyway_schema_history` 并按部署月动态生成审计分区后执行基线迁移）并核对 17 张业务表、1 张迁移元数据表、权限初始化以及按上界覆盖口径当前月已覆盖（未覆盖则阻断）与单表在线分区总数≤10（两表合计≤20）；下一月已覆盖与剩余缓冲分区数≥1 纳入发布前检查与 P1 告警，未覆盖/不足时先按 §6.3 应急流程补齐再发布 → 启动 Redis → 部署后端（启动校验迁移版本与当前月分区自检，执行 IF-USER-09 幂等初始化，校验根部门/内置角色/初始账号及凭证）→ 部署管理端 → 发布后冒烟；失败即停止后续步骤（TD §12）。

### 8.2 回滚步骤与数据恢复

1. 触发回滚后停止发布流水线与流量接入，按发布前配置快照恢复环境变量、密钥版本引用、HTTPS 证书与连接池/线程池配置并逐项核对生效值；本项目无特性开关，不涉及开关恢复。
2. 数据恢复优先使用发布前全量备份与 binlog 归档恢复到发布前时间点（RPO≤24 小时、RTO≤4 小时，TD §4.4/§8.3）；恢复后核对数据库 `riccon_rbac` 对象清单、表行数、初始化数据（根部门、内置角色、初始超级管理员与 `user_init_marker`）及权限。
3. 若为首次发布失败且确认无需保留本次业务数据，可使用与迁移脚本同版本管理的回滚脚本（由迁移账号执行）在维护窗口删除本 DB 的 17 张业务表及 Flyway 迁移元数据表（无外键，按模块分组逆序执行 `DROP TABLE IF EXISTS`：`audit_operation_log`、`audit_login_log`、`platform_idempotency_record`、`role_data_scope_dept`、`role_menu`、`role_info`、`menu_node`、`dept_node`、`user_role`、`user_account`、`user_init_marker`、`auth_credential`、`auth_session`、`auth_security_policy`、`config_dict_item`、`config_dict_type`、`config_param`，最后删除 `flyway_schema_history`）；执行前必须已完成备份并确认不影响其他库；禁止在生产保留业务数据时直接执行删除。
4. Redis 与会话状态：按 ADR-0003 恢复策略处理（持久化数据仍在时按剩余 TTL 保留活跃索引并仅补建缺失有效会话索引；数据丢失时由受控启动自检任务按 `auth_session` 重建活跃会话索引，保守剔除空闲过期记录）；回滚涉及数据库恢复后须清理或重建 Redis 活跃索引并验证会话失效状态。
5. 若存在上一构建版本则重新部署上一版本并重新执行初始化校验与验收冒烟；回滚过程与结果写入发布记录，记录操作者、时间、命令、备份位置、恢复结果与剩余风险。归档清理不可逆，执行前必须完成归档文件校验与备份，归档失败不执行清理。

### 8.3 回滚验证点

| 验证项 | 验证内容 | 证据与判定 |
| --- | --- | --- |
| 对象结构 | 迁移完成后数据库 `riccon_rbac` 中存在且仅存在 17 张业务表 + 1 张 Flyway 迁移元数据表 `flyway_schema_history`（迁移前无业务表；无其他表/视图/存储过程）；字符集 `utf8mb4`、排序规则 `utf8mb4_0900_as_cs`、存储引擎 InnoDB；业务表无外键 | 查询 `information_schema.TABLES`、`COLUMNS`、`STATISTICS` 与设计清单一致；核对 `SHOW TABLES` 为 18 项（17 业务 + 1 元数据） |
| 审计分区 | Flyway Java 迁移按部署当月动态生成两张审计日志表各 10 个在线月分区（6 完整历史月 + 当月 + 3 缓冲；示例基线以 2026-12 为部署月），`PRIMARY KEY (id, operate_time)` 与分区键正确；无 `MAXVALUE` 兜底分区；**当前月/下一月覆盖、剩余缓冲分区数、单表在线分区数按 `information_schema.PARTITIONS` 的 `PARTITION_DESCRIPTION` RANGE 上界按表分别计算连续区间覆盖，不依赖分区名；合并分区（如 `p202606_202607`）计 1 个分区并按区间覆盖计入；剩余缓冲分区数=严格晚于下一月且已完整覆盖的未来自然月数（正常=2）；每表在线分区数≤10、两表合计≤20**；当前月未覆盖（缺失）则应用启动失败/阻断发布；下一月已覆盖、剩余缓冲≥1、单表在线分区数≤10（两表合计≤20）为发布核对与每日监控项（缓冲<2 P1 告警须在 24 小时内且不迟于当月最后一日前处置，下一月缺失或缓冲<1 触发 P1 及应急合并/补分区，不因仅未来缓冲不足阻断当前月已运行服务）；长运行服务跨月首次写入前强制校验当前月覆盖，缺失/1526 错误按 §6.3 告警回滚处置 | 查询 `information_schema.PARTITIONS`（`PARTITION_DESCRIPTION`/`PARTITION_NAME`）、`SHOW CREATE TABLE`、应用启动自检日志、发布核对清单与监控告警记录；测试环境演练动态迁移、应急 `REORGANIZE PARTITION` 合并（行数不变、按上界覆盖校验当前/下一月、分区数减少 1、补分区后≤10）、跨月缺失拒绝与 1526 告警处置及生产规模耗时/锁评估 |
| 初始化数据 | `user_init_marker` 单行；根部门 `is_root=1`；内置超级管理员角色 `is_builtin=1` 且启用；初始超级管理员账号 `is_initial_admin=1` 且启用并归属根部门，凭证存在且强制改密 | 按受控初始化脚本核对，不输出初始密码明文 |
| 权限 | 应用账号对审计表仅 INSERT/SELECT，对 10 张逻辑删除表无 DELETE，对 `flyway_schema_history` 仅 SELECT，无 DDL/GRANT/SUPER；迁移、归档、备份、清理账号各自独立且默认 `ACCOUNT LOCK` 无权限、仅按窗口临时最小授权并由外部定时任务到期自动 `KILL`/`REVOKE`/`ACCOUNT LOCK` 回收、留存审批与回收记录；应用账号按最小权限与 180 天凭据轮换并纳入季度授权复核 | `SHOW GRANTS`、账号锁定状态、授权/回收记录与 §9 权限矩阵、发布单/归档 CR/备份作业/清理 CR 审批记录一致；外部定时回收演练与失败 P1 告警记录 |
| 数据库层审计 | 生产库登录、结构变更、批量数据变更（归档清理/逻辑删除清理等）与授权操作（GRANT/REVOKE/账号解锁锁定）可通过数据库审计采集记录追溯，保留不少于 180 天；与 binlog 归档、Flyway 迁移日志、审批/执行记录关联；由运维手册与隐私运维说明按 TD §10.2 在 G3 前交付文档、G7 前演练验证 | 抽查审计采集记录/日志与 binlog、审批单、授权回收记录可对应到操作人/时间/操作；保留期配置与归档检查记录；运维演练记录（未演练前标注未验证） |
| 业务冒烟 | 登录、验证码、强制改密、权限校验、数据范围判定、审计写入、审计查询与导出按发布前检查项执行 | 按发布清单与测试计划执行并记录；未执行项标注未验证 |
| 备份恢复 | 发布前备份可恢复至独立环境，恢复后结构与数据核对一致 | 备份恢复演练记录；未演练不得标注已验证 |

## 9. 权限

### 9.1 数据库账号与职责

| 账号角色 | 使用者与用途 | 数据范围与权限 | 凭据与轮换 | 拒绝场景 |
| --- | --- | --- | --- | --- |
| `riccon_rbac_app` | `riccon-rbac-server` 运行时专用独立账号 | 仅 `riccon_rbac` 库内按 §9.2 表级授权，另对 `flyway_schema_history` 仅 SELECT 只读用于启动校验迁移版本；连接来源限制为服务部署网段/容器网络；无 DDL、无 GRANT、无 SUPER、无跨库访问；常驻运行时授权按最小权限授予并由运维每季度复核、留存授权复核记录（不含临时作业权限） | 部署环境受控环境变量/密钥注入，禁止写入仓库、镜像、文档与日志；至少每 180 天轮换且支持新旧凭据并存 | 尝试 UPDATE/DELETE 审计日志、DELETE 逻辑删除业务表、修改 `flyway_schema_history`、执行 DDL/GRANT、访问其他库或系统库均被拒绝 |
| `riccon_rbac_migrator` | 发布流水线 Flyway 迁移专用账号 | 默认 `ACCOUNT LOCK` 且无权限；仅按批准发布单在迁移窗口内由外部定时任务临时解锁并授予 `riccon_rbac` 库最小 DDL（CREATE/ALTER/DROP/INDEX 等结构变更）与 `flyway_schema_history` 读写；窗口结束由外部定时任务自动 `KILL` 活动连接、`REVOKE`、`ACCOUNT LOCK`，核对并落盘授权/回收记录，失败 P1 告警人工兜底（§9.4）；不用于应用运行时 | 发布系统受控密钥/临时凭据注入，凭据有效期与窗口一致，每 180 天轮换并留审批与自动回收记录 | 应用运行连接、跨库 DDL、窗口外连接（账号锁定/凭据过期/无权）被拒绝；自动回收失败未处置告警 |
| `riccon_rbac_archiver` | 运维每月审计归档与分区维护专用账号 | 默认 `ACCOUNT LOCK` 且无权限；仅按归档/应急 CR 在窗口内临时解锁并授予 `audit_operation_log`、`audit_login_log` 的 `SELECT` 与 `ALTER`（DROP/ADD/REORGANIZE PARTITION）；无 UPDATE/DELETE、无 INSERT，不访问业务表；`REORGANIZE PARTITION` 仅用于审批后的应急合并/拆分恢复并先完成备份；窗口结束外部定时任务自动 `KILL`/`REVOKE`/`ACCOUNT LOCK` 并留存记录，失败 P1 人工兜底（§9.4） | 运维受控密钥/临时凭据注入，凭据有效期与窗口一致，每 180 天轮换并留审批与自动回收记录 | 尝试 UPDATE/DELETE 日志、修改业务数据、未审批合并分区、访问其他表或窗口外连接/回收后操作均被拒绝 |
| `riccon_rbac_backup` | 每日全量备份与 binlog 归档任务 | 默认 `ACCOUNT LOCK` 且无权限；仅按每日备份作业窗口由外部定时任务临时解锁并授予备份所需只读/一致性快照权限（如 SELECT、LOCK TABLES、SHOW VIEW 等按备份工具最小化授予，对 17 张业务表 + `flyway_schema_history` 只读）；无 DML/DDL；窗口结束自动 `KILL`/`REVOKE`/`ACCOUNT LOCK` 并留存授权与回收记录，失败 P1 告警人工兜底（§9.4） | 备份系统受控密钥/临时凭据注入，凭据有效期与窗口一致，独立账号，每 180 天轮换并留授权与回收记录 | 执行写操作、结构变更、跨库访问、窗口外连接或授权回收后操作被拒绝 |
| `riccon_rbac_cleaner` | 逻辑删除行物理清理专用独立账号（按清理 CR 临时启用，见 §7.4、§9.3） | 默认 `ACCOUNT LOCK` 且无任何权限；仅在清理 CR 经独立评审批准后的执行窗口内临时解锁，仅授予 CR 指定逻辑删除表的 `SELECT`/`DELETE`（无 DDL、无其他业务表、无审计表、无跨库权限）；窗口结束由外部定时任务自动 REVOKE 并锁定、终止活动连接，失败立即 P1 告警并人工兜底 | 运维受控密钥/临时凭据注入，仅清理窗口使用，凭据有效期与窗口一致并按需轮换，留存审批与自动回收记录 | 未获 CR 授权、超出指定表范围、超出窗口有效期、执行 DDL、访问审计表或其他表、将权限授予应用账号、自动回收失败未处置等场景均按失败关闭与告警处理 |

禁止多应用共用账号、禁止使用管理员账号连接业务库、禁止 Agent 接触生产凭据；开发、测试、预发与生产环境大版本一致且凭据隔离（《MySQL 数据库设计规范》10.1–10.3、《安全开发规范》4.1–4.4）。

### 9.2 应用账号表级权限矩阵

| 表名 | SELECT | INSERT | UPDATE | DELETE | 权限说明与拒绝场景 |
| --- | --- | --- | --- | --- | --- |
| auth_credential | 是 | 是 | 是 | 是 | 仅用于凭证校验、失败计数/锁定更新与删除用户时 IF-AUTH-13 物理删除清除；禁止存其他数据 |
| auth_session | 是 | 是 | 是 | 是 | 会话持久化、失效状态更新、7 天过期清理；禁止 Redis 键写入数据库 |
| auth_security_policy | 是 | 是 | 是 | 否 | 仅查询与保存策略当前值；无删除路径 |
| user_account | 是 | 是 | 是 | 否 | 逻辑删除与 PII 覆盖使用 UPDATE；禁止物理删除 |
| user_role | 是 | 是 | 是 | 否 | 逻辑删除与覆盖关联标识使用 UPDATE；禁止物理删除 |
| user_init_marker | 是 | 是 | 否 | 否 | 仅初始化读取/写入一次性标记；无更新删除路径 |
| role_info | 是 | 是 | 是 | 否 | 逻辑删除使用 UPDATE；禁止物理删除 |
| role_menu | 是 | 是 | 是 | 否 | 逻辑删除使用 UPDATE；禁止物理删除 |
| role_data_scope_dept | 是 | 是 | 是 | 否 | 逻辑删除使用 UPDATE；禁止物理删除 |
| menu_node | 是 | 是 | 是 | 否 | 逻辑删除使用 UPDATE；禁止物理删除 |
| dept_node | 是 | 是 | 是 | 否 | 逻辑删除使用 UPDATE；禁止物理删除 |
| config_dict_type | 是 | 是 | 是 | 否 | 逻辑删除使用 UPDATE；禁止物理删除 |
| config_dict_item | 是 | 是 | 是 | 否 | 逻辑删除使用 UPDATE；禁止物理删除 |
| config_param | 是 | 是 | 是 | 否 | 逻辑删除使用 UPDATE；禁止物理删除 |
| audit_operation_log | 是 | 是 | 否 | 否 | 只追加；UPDATE/DELETE 被拒绝，任何用户不可篡改 |
| audit_login_log | 是 | 是 | 否 | 否 | 只追加；UPDATE/DELETE 被拒绝，任何用户不可篡改 |
| platform_idempotency_record | 是 | 是 | 否 | 是 | 写入首次幂等快照、查询重放、24 小时物理清理；无更新路径 |
| flyway_schema_history（迁移元数据表） | 是 | 否 | 否 | 否 | 仅应用启动时只读校验迁移版本；写入与结构维护由 `riccon_rbac_migrator` 在发布流水线执行，应用账号尝试写入/修改/删除被拒绝 |

补充：应用账号对上述 17 张业务表以外仅拥有 `riccon_rbac.flyway_schema_history` 的 SELECT 权限，无其他任何对象权限（不授予 `*.*`、不授予其他 schema、不授予 `mysql` 系统库）；所有业务连接使用该账号，审计日志导出由应用账号 SELECT 流式读取后输出，导出行为写审计；归档账号、备份账号与清理账号权限独立，互不复用。

### 9.3 逻辑删除清理临时账号权限（响应评审 S12/L1 评审）

逻辑删除行清理仅使用独立账号 `riccon_rbac_cleaner`（默认锁定且无任何权限），不扩展应用、迁移、归档或备份账号权限。批准流程与权限边界：1）按 §7.4 提交清理 CR，经独立评审与运维/产品批准，列明目标逻辑删除表、清理范围（主键区间或过滤条件）、预计行数、窗口起止时间、备份与恢复方案；2）DBA 在清理窗口开始前临时解锁账号，按最小权限原则执行表级授权：仅对 CR 指定的逻辑删除表（例如 `riccon_rbac.role_menu`）授予 `SELECT`、`DELETE`，并将账号连接来源限制为部署文档规定的受控主机或网段；表名来自 CR 白名单枚举，不授予 `*.*` 或通配表；不授予 DDL、INSERT、UPDATE、其他业务表、审计表 `audit_operation_log`/`audit_login_log`、`flyway_schema_history` 或跨库权限；3）窗口开始时由运维/发布流水线同步登记与操作人解耦的外部定时回收任务（外部调度器/运维作业系统，截止时间=授权窗口结束时刻，带独立超时监控与双人值班告警）；到期自动执行 `KILL` 该账号全部活动连接、`REVOKE` 全部已授予表权限、`ALTER USER ... ACCOUNT LOCK`，并查询 `SHOW GRANTS` 与账号锁定状态确认无权限且锁定后落盘记录；若回收任务失败、超时或无法确认，立即触发 P1 告警并通知 DBA 人工立即回收（不得继续执行清理）；4）仅在窗口内执行 §7.4 的主键分批删除 SQL（单批≤500，`ORDER BY id`），执行完成后操作人亦立即执行一次手工 `REVOKE`/`ACCOUNT LOCK` 作为双保险并核对；5）凭据由受控密钥注入且有效期与窗口一致，窗口外账号处于锁定不可用状态，重新启用须新 CR 审批；MySQL 原生授权无 TTL，本方案以“外部定时任务到期自动回收 + 人工双保险 + 失败 P1 告警”满足规范 10.3 到期自动回收要求，若外部调度能力未就绪不得解锁该账号（失败关闭）。拒绝场景：应用账号 `riccon_rbac_app` 对 10 张逻辑删除表始终保持无 DELETE，尝试 DELETE 被拒绝；清理账号在授权回收后或窗口外连接被账号锁定与凭据过期拒绝，尝试 DDL、UPDATE、读取或写入审计表、访问未授权表/其他 schema/系统库被权限拒绝；清理账号不得授予应用账号或其他账号权限。

### 9.4 窗口化临时账号与到期自动回收机制（riccon_rbac_migrator、archiver、backup、cleaner）

以下临时作业账号统一遵循"默认锁定无权限、按单/窗口临时最小授权、外部定时任务到期自动回收、全程留痕"：`riccon_rbac_migrator`（发布迁移窗口）、`riccon_rbac_archiver`（月度归档/应急窗口）、`riccon_rbac_backup`（每日备份窗口）、`riccon_rbac_cleaner`（逻辑删除清理 CR 窗口）。

1. 默认状态：四个账号均 `ACCOUNT LOCK` 且无任何对象权限，无任务窗口时不可连接；凭据由受控密钥/临时凭据注入，有效期与窗口一致，留存审批单。
2. 窗口开启：由对应审批单（发布单/归档或应急 CR/每日备份作业计划/清理 CR）驱动 DBA 临时解锁并按最小权限授予该窗口唯一所需权限（migrator 仅 DDL+`flyway_schema_history`；archiver 仅两审计表 SELECT+ALTER；backup 仅只读/一致性快照权限；cleaner 仅 CR 指定逻辑删除表 SELECT/DELETE）；连接来源限制为受控主机/网段；表名/权限由白名单枚举，禁止 `*.*` 与跨库权限。
3. 到期自动回收：窗口开始时由运维/发布流水线同步在外部调度器或运维作业系统登记与操作人解耦的到期任务（截止时刻=窗口结束，带独立超时监控与双人值班告警）；到期无条件执行 `KILL` 该账号全部活动连接、`REVOKE` 该账号全部权限、`ALTER USER ... ACCOUNT LOCK`，并查询 `SHOW GRANTS` 与账号锁定状态确认无权限且锁定后落盘记录；MySQL 原生授权无 TTL，以上机制构成规范 10.3 要求的“按有效期授予、到期自动回收并保留授权记录”。
4. 失败兜底：自动回收任务失败、超时或核对不一致时立即触发 P1 告警并通知 DBA 人工立即回收；未确认回收前禁止继续执行对应作业或开启新窗口；外部调度能力未就绪时不得解锁任何临时账号（失败关闭）。
5. 记录与复核：授权/回收记录、审批单、执行批次结果与核对记录留存不少于 180 天；运维每季度复核账号权限为空/锁定状态与外部调度任务有效性，记录留存；应用账号 `riccon_rbac_app` 为 24×7 常驻运行时账号，不参与窗口化，凭据每 180 天轮换并纳入季度授权复核，不共享/转借给临时作业。

### 9.5 数据库层审计与保留（响应 G2 Critic Minor 10.4）

为满足《MySQL 数据库设计规范》10.4（生产库登录、结构变更、批量数据变更、授权操作可追溯且保留不少于 180 天）：1）生产 MySQL 启用数据库审计采集（采用 MySQL 企业审计插件或部署层数据库审计代理/受控审计日志采集，记录数据库登录/连接、DDL 结构变更、批量 DML/归档与清理批次、GRANT/REVOKE/账号解锁锁定等授权操作，不记录密码/令牌明文）；2）审计采集记录独立安全存储并保留不少于 180 天，与 binlog 归档、Flyway 迁移日志、发布/归档/清理/授权审批单和 §9.4 授权回收记录相互关联可追溯；3）运维人员与账号操作遵循最小权限、审批与双人复核；4）由运维手册与隐私运维说明承接具体采集工具配置、存储位置、访问审批、留存与恢复步骤（TD §10.2 依赖，G3 前完成文档交付、G7 前完成运维演练）；5）发布后验收/季度检查抽查登录、DDL、批量清理/归档与授权回收事件可追溯到操作人、时间、对象与结果，保留期≥180 天，未验证前标注未验证。

## 10. 废弃标记

首版基线为全新绿地设计，17 张表均为新增表，无既有表、无既有字段、无废弃表或废弃字段需要标记删除计划；无历史数据迁移。后续如发生表/字段废弃，须按《MySQL 数据库设计规范》9.4：先停止全部引用并经过不少于 7 天且覆盖完整业务周期的观察期，备份后按变更流程执行删除；废弃对象在本节登记对象名、原用途、停止使用时间、计划删除时间与引用清理证据。当前无废弃项。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草（G2 数据库设计基线）：覆盖 17 张表 DDL/字段/索引、参照关系、容量估算、保留归档、回滚与数据库权限；落盘 Q-DB-01 至 Q-DB-04 grilling 结论 |
| v1.1 | 2026-12-30 | Agent（用户确认） | 响应第三方独立评审报告整改：M1 应用层包含筛选与筛选语义统一、M2 全局排序规则改 `utf8mb4_0900_as_cs`、M3 部门 IN>1,000 拆批归并与候选读取索引、M4 审计快照姓名/账号写入脱敏与偏离范围扩大；S1 Flyway 动态分区与监控/发布核对、S2 多分区查询未验证项、S3 组合索引低区分度说明、S4 索引改名、S5 `is_` 前缀字段、S6 命名约定登记、S7 逻辑删除清理触发与流程、S8 审计操作人筛选口径、S9 容量口径与倾斜上界、S10 更新删除索引条件与分批 ORDER BY、S11 幂等键归属残余风险 |
| v1.2 | 2026-12-30 | Agent（用户确认） | 复核清理 minor：移除正文中未在仓库受管文档定义的评审编号字面量以消除 trace 警告；修正 §7.1 对 DQ-17 的章节交叉引用（DQ-17 定义在 §4.2，清理 SQL 在 §6.3）；无设计口径变更 |
| v1.3 | 2026-12-30 | Agent（用户确认） | 响应第三方复审报告整改：M5 按用户确认改为参数化 LIKE 包含筛选并登记规范 8.6 偏离（Q-DB-R-05）；用户列表 SQL 分页每页≤200，部门>1,000 分块后以 `(create_time, id)` 键集 `LIMIT 200` 归并分页，移除应用层全量候选读取；S12 新增 §9.3 与 `riccon_rbac_cleaner` 独立清理账号（按清理 CR 临时最小授权，默认锁定，执行后回收），§7.4 执行账号同步；更新 v1.3 变更记录 |
| v1.4 | 2026-12-30 | Agent（用户确认） | 响应 L1 独立评审报告整改：撤销索引列全模糊 SQL 与 8.6 偏离，恢复应用层包含匹配（有包含筛选 `(create_time,id)` 键集每批 `LIMIT 200` 分批读取与统计，无包含筛选数据库侧分页，部门>1,000 改 UNION ALL 派生表外层分页，移除 OR/无依据时间条件）；统一批量阈值 500 与审计专用游标限定；拆分 DQ-11 字典管理/启用读取并补全 DQ-11/DQ-12/DQ-18/DQ-19/DQ-20 排序分页与索引；补齐分区连续归档失败应急合并/提前告警/自检口径与归档账号权限；撤销快照写入前脱敏，改为真实非凭据值入库+展示层脱敏并扩展偏离；清理账号增加外部定时自动回收与 P1 兜底；§7.4 核对判据量化；§8.1/§6.3 补显式建库语句与证据一致 |
| v1.5 | 2026-12-30 | Agent（用户确认） | L1 复检整改：修正应急合并校验判据为“合并前后两分区合计行数相等、合并分区最新记录时间早于当前时间减 180 天（全部记录满 180 天）”；移除与未验证声明冲突的实测表述，生产规模应急合并演练保留 G3/运维未验证项 |
| v1.6 | 2026-12-30 | Agent（用户确认） | 响应 G2 Critic 3 major/6 minor 与 CR-20261230-001 替代版本：审计 total 改封顶计数（Q-DB-R-10）；migrator/archiver/backup 窗口化临时授权与外部自动回收（Q-DB-R-11、§9.4）；§1.2 登记 6.1/11.3/15.1/15.3/15.4 执行计划与评审提交物偏离；树查询 8.5 边界说明；候选用户超 10,000 继续分批告警不静默截断；DQ-05 补仅本人/空范围口径；分区自检按 RANGE 上界覆盖（单表≤10、两表合计≤20）并明确告警阈值、缓冲<2 处置时限、跨月运行时校验与 1526 告警；§9.5 数据库层 10.4 审计与 180 天保留；原 v1.5 归档 docs/.archive/20261230/ |
| v1.7 | 2026-12-31 | Agent（用户确认） | CR-20261231-001（L2 评审上游同步）：§1.1 上游基线更新为 TD-RBAC-001（v1.6）；§1.4 残余风险、§2 platform_idempotency_record DDL 注释与 §3.1 数据字典将 request_hash 同步为业务请求参数 HMAC-SHA-256 摘要口径（覆盖接口白名单业务字段，loginAccount/realName 经服务端受控密钥摘要参与异参比较且不保存明文，密码/验证码/令牌/密钥始终排除，密钥配置与轮换见 TD-RBAC-001 §6.1/§7）；不新增字段；原 v1.6 归档 docs/.archive/20261231/ |
| v1.8 | 2026-12-31 | Agent（用户确认） | CR-20261231-002（API L1 评审上游同步）：§1.1 上游基线更新为 TD-RBAC-001（v1.7）；§1.4 残余风险与 Q-DB-R-12、§2 request_hash 注释、§3.1 数据字典、DQ-14 与 §6.2 明确幂等键接口级共享、认证用户标识纳入 HMAC-SHA-256 指纹摘要、跨用户同键按冲突拒绝不重放（不新增 user_id 列）；DQ-02/§5/§6.2 明确重置密码以 user_account.version 为对外乐观锁版本并同事务递增 user_account.version 与 auth_credential.version；§6.2 明确审计偏移 >10000 返回分页参数错误不自动切换游标；DQ-10/§5/§6.2 明确菜单删除清理同事务递增受影响角色 role_info.version；原 v1.7 归档 docs/.archive/20261231/ |
| v1.9 | 2026-12-31 | Agent（用户确认） | CR-20261231-003（UIUX 字典项筛选缺口整改）：§1.2 筛选策略、§1.4 Q-DB-UIUX-01/02、§4.2 DQ-18、§6.2、§6.3/§6.4 补充字典项列表 itemLabel 应用层包含筛选（SQL 不使用 LIKE/函数，按 `(display_order, id)` 键集每批 LIMIT 200 分批过滤/统计，超 20,000 继续分批告警）与 itemValue 精确谓词、两参数 AND 组合、筛选后 total 与单页≤200/偏移≤10,000 口径；明确 4 个新增查询参数长度上限（64/64/128/100）与空串视同未传；不新增/删除表、字段或索引（config_dict_item 表结构与索引沿用 v1.8，仅查询路径细化）；原 v1.8 归档 docs/.archive/20261231/ |
| v1.10 | 2027-01-01 | Agent（用户确认） | CR-20270101-001：仅修正依据行证据引用，移除不存在的第三方/L1 评审报告路径（改为引用实际存在的 grilling 整改记录与 .sdlc/reviews/85c53ca266d6622f.json），补充说明与替代归档；表/字段/索引与全部设计口径沿用 v1.9，未变更；原 v1.9 归档 docs/.archive/20270101/docs/design/rbac/rbac-db-001-architecture-revised-v4.md |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| auth_credential | v1.9 | 沿用 | auth_credential | 表定义/字段/索引沿用 v1.9，未变更 |
| auth_session | v1.9 | 沿用 | auth_session | 表定义/字段/索引沿用 v1.9，未变更 |
| auth_security_policy | v1.9 | 沿用 | auth_security_policy | 表定义/字段/索引沿用 v1.9，未变更 |
| user_account | v1.9 | 沿用 | user_account | 表定义/字段/索引沿用 v1.9，未变更 |
| user_role | v1.9 | 沿用 | user_role | 表定义/字段/索引沿用 v1.9，未变更 |
| user_init_marker | v1.9 | 沿用 | user_init_marker | 表定义/字段/索引沿用 v1.9，未变更 |
| role_info | v1.9 | 沿用 | role_info | 表定义/字段/索引沿用 v1.9，未变更 |
| role_menu | v1.9 | 沿用 | role_menu | 表定义/字段/索引沿用 v1.9，未变更 |
| role_data_scope_dept | v1.9 | 沿用 | role_data_scope_dept | 表定义/字段/索引沿用 v1.9，未变更 |
| menu_node | v1.9 | 沿用 | menu_node | 表定义/字段/索引沿用 v1.9，未变更 |
| dept_node | v1.9 | 沿用 | dept_node | 表定义/字段/索引沿用 v1.9，未变更 |
| config_dict_type | v1.9 | 沿用 | config_dict_type | 表定义/字段/索引沿用 v1.9，未变更 |
| config_dict_item | v1.9 | 沿用 | config_dict_item | 表定义/字段/索引沿用 v1.9，未变更 |
| config_param | v1.9 | 沿用 | config_param | 表定义/字段/索引沿用 v1.9，未变更 |
| audit_operation_log | v1.9 | 沿用 | audit_operation_log | 表定义/字段/索引沿用 v1.9，未变更 |
| audit_login_log | v1.9 | 沿用 | audit_login_log | 表定义/字段/索引沿用 v1.9，未变更 |
| platform_idempotency_record | v1.9 | 沿用 | platform_idempotency_record | 表定义/字段/索引沿用 v1.9，未变更 |
| flyway_schema_history（迁移元数据表） | v1.9 | 沿用 | flyway_schema_history（迁移元数据表） | 表定义/字段/索引沿用 v1.9，未变更 |
