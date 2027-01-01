---
code: API-RBAC-007
template_version: v4.0
version: v1.1
title: 操作审计接口文档
关联接口项: IF-AUDIT-01、IF-AUDIT-02、IF-AUDIT-03、IF-AUDIT-04、IF-AUDIT-05、IF-AUDIT-06、IF-AUDIT-07
所属技术方案: TD-RBAC-001
原文档版本: v1.0
变更来源: CR-20270101-001
替代文档: docs/.archive/20270101/docs/design/rbac/rbac-api-007-audit.md
---

# 操作审计接口文档

> 本文档由 Agent 生成，依据：TD-RBAC-001 §7（IF-AUDIT-01 至 IF-AUDIT-07）、§6.2、§8；FEAT-AUDIT-01；MOD-AUDIT 第 6、7、10 节；ADR-0006、ADR-0009、ADR-0008；DB-RBAC-001（v1.10）audit_operation_log、audit_login_log 定义与 §6.2/DQ-13 封顶计数口径；2026-12-30 API 设计 grilling 记录（Q-API-01 至 Q-API-08）。本文档覆盖 MOD-AUDIT 的 HTTP 接口契约与同目录 OpenAPI 3.1 文件，遵守统一响应信封、六位整数错误码、camelCase 字段命名与幂等契约；不重写需求规则或数据库表结构。本版（v1.1，CR-20270101-001）仅同步 DB-RBAC-001 v1.10 引用与绑定 OpenAPI 文件名/版本，接口契约语义不变。

## 1. 接口总览

<!-- table:api-overview -->

| 接口编号 | 接口项编号 | 方法 | 路径 | operationId | 用途 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| API-RBAC-007-01 | IF-AUDIT-01 | GET | /v1/audit/operation-logs | listOperationLogs | 操作审计查询 | 设计中 |
| API-RBAC-007-02 | IF-AUDIT-02 | GET | /v1/audit/login-logs | listLoginLogs | 登录日志查询 | 设计中 |
| API-RBAC-007-03 | IF-AUDIT-03 | POST | /v1/audit/operation-logs/export | exportOperationLogs | 操作审计导出（同步流式 CSV） | 设计中 |
| API-RBAC-007-04 | IF-AUDIT-04 | POST | /v1/audit/login-logs/export | exportLoginLogs | 登录日志导出（同步流式 CSV） | 设计中 |
| API-RBAC-007-05 | IF-AUDIT-05 | POST | /v1/audit/full-accounts | viewFullAuditAccounts | 查看完整操作人或登录账号 | 设计中 |

契约文件绑定表：

| 文件 | 说明 |
| --- | --- |
| rbac-api-007-audit-revised.openapi.yaml | 与本文档同目录的 OpenAPI 3.1 契约文件（openapi: 3.1.0），覆盖本模块公开 HTTP 接口 |

错误码登记表：

| 错误码 | 含义 | HTTP 状态 |
| --- | --- | --- |
| 0 | 成功 | 200 |
| 100001 | 请求参数不合法（通用参数校验失败） | 400 |
| 100002 | 未认证或凭证已过期（未登录、会话过期、已退出或被强制下线） | 401 |
| 100003 | 无操作权限（已认证但缺少权限标识、敏感数据查看权限、导出权限或目标数据超出数据范围） | 403 |
| 100004 | 资源不存在（目标资源不存在或已删除） | 404 |
| 100007 | 系统繁忙，请稍后重试（Redis 等认证依赖不可用时认证入口失败关闭） | 500 |
| 100008 | 审计记录写入失败，操作未完成（独立审计留痕写入经有限重试后仍失败时按失败关闭处理，不返回敏感数据、不写入幂等快照，并记录 ERROR 日志与 P1 告警） | 500 |
| 100500 | 系统内部错误（未预期服务端异常） | 500 |
| 110006 | 密码已过期，请先修改密码（密码达到有效期，仅允许修改本人密码、退出登录与会话上下文查询） | 403 |
| 110007 | 须先修改密码（首次登录或管理员重置密码后尚未完成强制改密） | 403 |
| 170001 | 时间范围不合法（审计查询 startTime 晚于或等于 endTime，或审计导出仅提供 startTime/endTime 之一，或导出时间跨度超过 366 天） | 400 |
| 170002 | 分页参数不合法（审计查询分页参数不合法：cursor 无法解析或与排序键不匹配、未提供 cursor 时 (pageNum-1)*pageSize 超过 10000、或 cursor 与 pageNum 大于 1 同时传入；服务端不自动切换为游标查询，深翻页须从浅页响应 nextCursor 获取 cursor） | 400 |
| 170003 | 导出失败（审计导出预检或开始流式输出前的导出审计留痕写入经有限重试后仍失败，按失败关闭不输出文件并记录 ERROR 日志与 P1 告警） | 500 |
| 170004 | 导出并发超限，请稍后重试（同一用户同一时刻进行中的审计导出达到 1 个，或单实例全局进行中的审计导出达到 10 个） | 429 |

权限标识与访问控制登记表：

| 权限标识 | 访问级别 | 适用接口 | 说明 |
| --- | --- | --- | --- |
| sys:audit:export | 权限标识校验 | API-RBAC-007-03、API-RBAC-007-04 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:audit:query | 权限标识校验 | API-RBAC-007-01、API-RBAC-007-02 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:sensitive-data:view | 权限标识校验 | API-RBAC-007-05 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |

内部应用接口登记表（进程内公开应用接口，不暴露 HTTP 与 OpenAPI 路径；不要求幂等键与 HTTP 信封）：

| 接口项编号 | 提供方 | 调用方 | 能力边界与数据语义 |
| --- | --- | --- | --- |
| IF-AUDIT-06 | MOD-AUDIT | MOD-AUTH | 进程内公开应用接口：记录登录成功、登录失败、退出登录、强制下线登录日志（账号、事件类型、操作时间、来源地址、结果、失败原因与强制下线操作人），不记录密码与验证码 |
| IF-AUDIT-07 | MOD-AUDIT | MOD-AUTH、MOD-USER、MOD-ROLE、MOD-MENU、MOD-DEPT、MOD-CONFIG、MOD-AUDIT | 进程内公开应用接口：记录操作审计（管理写操作成功与失败、修改本人密码含强制改密、查看完整信息、查看完整账号、审计导出）；①管理写成功随业务本地事务提交，管理写失败回滚后由独立事务写入失败审计并最多重试 3 次，仍失败记录 ERROR 日志并触发 P1 告警；②敏感读取成功审计（查看完整信息/完整账号）与导出开始即留痕（预检通过后、流式输出前）在独立 MySQL 事务写入并最多重试 3 次，仍失败按失败关闭：查看完整信息/完整账号返回 HTTP 500 与 100008 且不返回敏感数据，导出返回 HTTP 500 与 170003 且不开始流式输出，均记录 ERROR 日志并触发 P1 告警；③拒绝类请求（无权限、参数非法、资源不存在、并发超限等）的失败审计写入失败不改变原 4xx/429 响应且不返回敏感数据，流异常/超时/客户端中断后追加的导出失败审计写入失败不再改变已开始的流式导出响应，两类失败均记录 ERROR 日志并触发 P1 告警；不记录密码、密码散列、验证码、令牌等敏感值 |

契约约定与差异登记：

- 统一响应信封固定四字段：`code`（integer，成功 0，失败为六位整数错误码）、`message`（string）、`data`（object 或 null，失败时为 null）、`traceId`（string，与响应头 X-Trace-Id 一致）；禁止 `trace_id`、`requestId`、`x-request-id` 别名。
- 请求与响应字段、查询参数统一 camelCase；资源标识符统一为十进制数字字符串（正向标识匹配 `^[1-9][0-9]*$`，哨兵 0 匹配 `^(0|[1-9][0-9]*)$`）；时间使用带时区偏移的 ISO 8601 格式（业务时区 UTC+8）；状态与类型枚举使用大写字符串编码。
- 除公开接口外均需在请求头传递 `Authorization: Bearer` 不透明令牌；令牌不得放入 URL、查询参数或请求体；可选请求头 `X-Trace-Id` 与响应头 `X-Trace-Id`、响应体 `traceId` 指向同一链路追踪标识。
- 跨域请求仅允许已登记接入方来源（CORS 来源白名单，禁止通配来源），底座业务项目接入接口仅对企业内网开放并维护来源地址白名单与接入方清单（ADR-0008）；调用方身份只取自认证上下文令牌，不接受用户标识参数替代认证。
- 非豁免写接口必须提供请求头 `Idempotency-Key`（8 至 64 字符）；幂等键空间按接口维度全局共享（`interface_code` + `Idempotency-Key`，不按用户隔离），同一接口同一幂等键至多一条幂等记录；请求指纹以认证用户标识与 §2.3 接口明细及 OpenAPI 扩展中逐接口列出的业务字段白名单共同计算服务端受控密钥 HMAC-SHA-256（认证用户标识仅进入摘要，不单独落列、不保存明文；排除全部密码、验证码、令牌、密钥及未列入白名单的个人敏感字段；未列入白名单的字段差异不参与同键异参判定，仍按同键重放首次响应）；同一接口同一幂等键跨用户复用必然指纹不一致，返回 409 与 100006 冲突拒绝且不重放他人响应；同一用户同键同参重放首次 HTTP 状态码与响应体并返回响应头 `Idempotent-Replay: true`，同键异参返回 409 与 100006，并发处理冲突返回 409 与 100005；首次响应快照仅保存逐接口列出的非敏感白名单字段；豁免接口不写入幂等记录；幂等记录保留 24 小时。
- 修改主数据的编辑、状态、分配、数据范围与删除操作携带 `version`（integer）乐观锁：PUT/POST 请求体字段或 DELETE 查询参数；版本不一致返回 409 与 100005；状态类接口目标状态与当前状态相同时不改变数据并返回当前 version，发生状态变化时 version 加 1；user_account.version 为用户模块对外乐观锁版本（新增初始为 0，编辑、启停、删除、重置密码等成功写操作递增 1）。分页接口使用 `pageNum`（默认 1）与 `pageSize`（默认 20、最大 200），响应 data 包含 `total` 与 `list`；非审计列表偏移量 (pageNum-1)*pageSize 不得超过 10000，超限返回 HTTP 400 与 100001；审计查询浅翻页使用 pageNum/pageSize 且偏移量不得超过 10000，超过时返回 HTTP 400 与 170002、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用 (operateTime,logId) 复合游标，响应包含 `nextCursor`（camelCase，Q-API-06 登记与接口设计规范 2.5 字面 next_cursor 的差异；偏移 >10000 不自动切换由 CR-20261231-002 覆盖 Q-API-06 原表述）与 `totalCapped`。
- 文档拆分与内部接口处理按 Q-API-01、Q-API-02：本模块关联接口项共 7 个，其中 5 个公开/接入接口项落入 OpenAPI，2 个内部应用接口仅在本表登记。审计查询响应中的登录账号与操作人账号按登录账号脱敏规则（保留首末字符、中间替换为 ***，长度不足 3 全部为 ***，如 z***n、ab 显示为 ***）处理；姓名按姓名脱敏规则（保留姓氏（首字符）、其余字符替换为 *，如 张*）处理；OperationLogItem.targetName 在对象为 USER 时统一为姓名快照按姓名脱敏规则展示（如 张*），仅当姓名快照为空时回退为账号快照并按登录账号规则展示（如 z***n），非 USER 对象返回名称原值；changeBefore、changeAfter、extraInfo 快照 JSON 内 loginAccount、operatorAccount 按账号规则脱敏，realName、targetName 按姓名规则脱敏；完整账号仅经 IF-AUDIT-05 授权接口或具备导出权限的导出文件返回；审计查询响应字段 nextCursor 采用 camelCase（Q-API-06：P0 camelCase 契约优先于《接口设计规范》2.5 字面 next_cursor，已按接口规范 1.1 记录差异）；审计查询分页错误统一返回 HTTP 400 与 170002（含未传 cursor 且 (pageNum-1)*pageSize 大于 10000、cursor 与 pageNum 大于 1 同传、cursor 无法解析或不匹配排序键）；审计日志不提供任何修改或删除 HTTP 接口，对日志资源发起未定义方法由平台拒绝且不改变日志内容；导出与完整账号查看使用 POST 并显式 x-idempotent: false；审计枚举与 DB-RBAC-001 数字编码映射：moduleType AUTH/USER/ROLE/MENU/DEPT/CONFIG/AUDIT 对应 1 至 7，operationType CREATE/UPDATE/DELETE/ENABLE/DISABLE/ASSIGN_PERMISSION/UPDATE_DATA_SCOPE/RESET_PASSWORD/UPDATE_SECURITY_POLICY/FORCE_LOGOUT/CHANGE_PASSWORD/VIEW_FULL_INFO/EXPORT 对应 1 至 13，targetType USER/ROLE/MENU/DEPT/DICT_TYPE/DICT_ITEM/PARAM/SECURITY_POLICY/AUDIT_LOG/SESSION 对应 1 至 10，resultStatus SUCCESS/FAILURE 对应 1/2，eventType LOGIN_SUCCESS/LOGIN_FAILURE/LOGOUT/FORCE_LOGOUT 对应 1 至 4。差异与约束登记（CR-20261231-001 上游同步）：①独立留痕失败关闭：查看完整账号（API-RBAC-007-05）与导出开始即留痕（API-RBAC-007-03/04）先以独立 MySQL 事务写审计成功后再返回完整账号/开始流式输出；独立审计写入最多重试 3 次仍失败时按失败关闭，查看完整账号返回 HTTP 500 与 100008 且不返回完整账号，导出返回 HTTP 500 与 170003 且不开始流式输出；拒绝类请求的失败审计写入失败不改变原 403/400/429 响应且不返回敏感数据；所有独立留痕失败记录 ERROR 日志并触发 P1 告警；②导出约束：单次导出 startTime 与 endTime 须同时提供或同时省略，同时提供时 startTime 早于 endTime 且跨度不超过 366 天，否则返回 HTTP 400 与 170001；单用户同一时刻进行中的导出最多 1 个（操作审计导出与登录日志导出合并计数），单实例全局同时进行中的导出最多 10 个，超限返回 HTTP 429 与 170004 且不开始导出；单次导出总时长上限 300 秒，超时或客户端中断时中止查询、关闭游标并立即归还数据库连接，随后追加 FAILURE 导出审计（追加失败记录 ERROR 日志与 P1 告警）；③以上口径已由 CR-20261231-001 同步 ADR-0006 v1.3 §3/§5 与 TD-RBAC-001 v1.6 §4.5/§7 IF-AUDIT-03/04/05/07。④CR-20261231-002 上游同步：浅翻页偏移量≤10000；未传 cursor 且偏移 >10000 返回 HTTP 400 与 170002，服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 继续（覆盖 Q-API-06 原“偏移>10000 自动改用游标”表述，已由 Q-API-L1-03 重新确认并同步 TD-RBAC-001 v1.7 §6.2/§7 IF-AUDIT-01/02/§8.1 与 DB-RBAC-001 v1.10 §6.2）；导出请求体对象必填，无筛选条件时须传空对象 {}；幂等键空间按接口维度全局共享，请求指纹含认证用户标识摘要，跨用户同键按 409/100006 冲突拒绝不重放。

## 2. 接口详情

### 2.1 统一响应信封

<!-- table:api-response -->

| 字段 | 类型 | 可空 | 说明 |
| --- | --- | --- | --- |
| code | integer | 否 | 业务结果码：0 表示成功，非 0 为六位整数错误码（如 100001） |
| message | string | 否 | 结果说明，成功时为 success；失败时为具体失败原因 |
| data | object\|null | 是 | 业务数据载荷，失败或无数据时为 null |
| traceId | string | 否 | 链路追踪标识，与响应头 X-Trace-Id 关联 |

### 2.2 公共数据结构

本节列出本模块契约引用的全部请求与响应数据结构；各接口响应 `data` 结构与错误语义见 2.3 接口明细。密码字段标记 writeOnly 且不进入日志、审计与幂等快照；标记默认脱敏的账号与姓名字段在普通查询与详情响应中按规则脱敏。

#### OperationLogItem

操作审计列表项（账号与姓名默认脱敏）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| logId | string | 否 | 是 | 审计日志标识（雪花算法生成的十进制字符串） |
| operateTime | string | 否 | 是 | 操作时间 |
| operatorId | string | 否 | 是 | 操作人用户标识，系统或未登录场景为 0 |
| operatorAccount | string | 否 | 是 | 操作人账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***） |
| sourceIp | string | 否 | 是 | 来源地址 |
| moduleType | string(AUTH/USER/ROLE/MENU/DEPT/CONFIG/AUDIT) | 否 | 是 | 模块类型 |
| operationType | string(CREATE/UPDATE/DELETE/ENABLE/DISABLE/ASSIGN_PERMISSION/UPDATE_DATA_SCOPE/RESET_PASSWORD/UPDATE_SECURITY_POLICY/FORCE_LOGOUT/CHANGE_PASSWORD/VIEW_FULL_INFO/EXPORT) | 否 | 是 | 操作类型 |
| targetType | string(USER/ROLE/MENU/DEPT/DICT_TYPE/DICT_ITEM/PARAM/SECURITY_POLICY/AUDIT_LOG/SESSION) | 否 | 是 | 操作对象类型 |
| targetId | string | 否 | 是 | 操作对象标识 |
| targetName | string | 否 | 是 | 操作对象名称快照（对象为 USER 时统一为姓名快照并按姓名脱敏规则展示：保留姓氏、其余替换为 *，如 张*；仅当姓名快照为空字符串时回退为账号快照并按登录账号脱敏规则展示：保留首末字符、中间 ***，长度不足 3 全部 ***，如 z***n；非 USER 对象返回对象名称原值，空名称为空字符串） |
| resultStatus | string(SUCCESS/FAILURE) | 否 | 是 | 结果：SUCCESS 成功、FAILURE 失败 |
| changeBefore | string | 否 | 是 | 变更前值快照（紧凑 JSON 文本；其中姓名按姓名脱敏规则保留姓氏、其余 *，登录账号与操作人账号按账号脱敏规则保留首末字符、中间 ***，长度不足 3 全部 ***；不含密码、验证码、令牌；超长按字段级摘要加截断标记） |
| changeAfter | string | 否 | 是 | 变更后值快照（口径同 changeBefore） |
| extraInfo | string | 否 | 是 | 扩展信息快照（如导出查询条件；其中姓名与账号按上述两套默认脱敏规则处理） |
| failureReason | string | 否 | 是 | 失败原因，仅失败记录非空 |

#### OperationLogPage

操作审计分页或游标响应

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| total | integer | 否 | 是 | 匹配记录总数封顶计数：不超过 10000 返回精确值，超过返回 10001 |
| totalCapped | boolean | 否 | 是 | 是否超过 10000（true 表示实际匹配记录超过 10000，total 固定为 10001） |
| list | array<OperationLogItem> | 否 | 是 | 按 operateTime 降序、logId 降序排列的当前页记录，无数据为空数组 |
| nextCursor | string\|null | 是 | 是 | 下一页游标；无更多记录时为 null |

#### LoginLogItem

登录日志列表项（账号默认脱敏）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| logId | string | 否 | 是 | 登录日志标识（雪花算法生成的十进制字符串） |
| operateTime | string | 否 | 是 | 操作时间 |
| loginAccount | string | 否 | 是 | 登录账号（含被强制下线账号）（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***） |
| eventType | string(LOGIN_SUCCESS/LOGIN_FAILURE/LOGOUT/FORCE_LOGOUT) | 否 | 是 | 事件类型：LOGIN_SUCCESS 登录成功、LOGIN_FAILURE 登录失败、LOGOUT 退出登录、FORCE_LOGOUT 强制下线 |
| sourceIp | string | 否 | 是 | 来源地址 |
| resultStatus | string(SUCCESS/FAILURE) | 否 | 是 | 结果：SUCCESS 成功、FAILURE 失败 |
| failureReason | string | 否 | 是 | 失败原因，仅失败记录非空 |
| operatorId | string | 否 | 是 | 强制下线操作人用户标识，其他事件为 0 |
| operatorAccount | string | 否 | 是 | 强制下线操作人账号；其他事件为空字符串（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***） |

#### LoginLogPage

登录日志分页或游标响应

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| total | integer | 否 | 是 | 匹配记录总数封顶计数：不超过 10000 返回精确值，超过返回 10001 |
| totalCapped | boolean | 否 | 是 | 是否超过 10000（true 表示实际匹配记录超过 10000，total 固定为 10001） |
| list | array<LoginLogItem> | 否 | 是 | 按 operateTime 降序、logId 降序排列的当前页记录，无数据为空数组 |
| nextCursor | string\|null | 是 | 是 | 下一页游标；无更多记录时为 null |

#### OperationLogExportRequest

操作审计导出筛选条件；请求体对象必填，全部字段可选，无筛选条件时须传空对象 {}（省略请求体按请求体缺失返回 400 与 100001）；省略 startTime 与 endTime 表示当前全部在线分区；startTime 与 endTime 须同时提供或同时省略，同时提供时 startTime 早于 endTime 且跨度不超过 366 天，否则返回 HTTP 400 与 170001

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| startTime | string | 否 | 否 | 起始操作时间（含，ISO 8601 带 +08:00 偏移）；须与 endTime 同时提供或同时省略，仅提供其一时返回 HTTP 400 与 170001 |
| endTime | string | 否 | 否 | 结束操作时间（不含，ISO 8601 带 +08:00 偏移）；须与 startTime 同时提供或同时省略，同时提供时 startTime 必须早于 endTime 且时间跨度不超过 366 天，否则返回 HTTP 400 与 170001 |
| operatorAccount | string | 否 | 否 | 操作人账号精确筛选 |
| moduleType | string(AUTH/USER/ROLE/MENU/DEPT/CONFIG/AUDIT) | 否 | 否 | 模块类型筛选 |
| operationType | string(CREATE/UPDATE/DELETE/ENABLE/DISABLE/ASSIGN_PERMISSION/UPDATE_DATA_SCOPE/RESET_PASSWORD/UPDATE_SECURITY_POLICY/FORCE_LOGOUT/CHANGE_PASSWORD/VIEW_FULL_INFO/EXPORT) | 否 | 否 | 操作类型筛选 |
| resultStatus | string(SUCCESS/FAILURE) | 否 | 否 | 结果筛选 |

#### LoginLogExportRequest

登录日志导出筛选条件；请求体对象必填，全部字段可选，无筛选条件时须传空对象 {}（省略请求体按请求体缺失返回 400 与 100001）；省略 startTime 与 endTime 表示当前全部在线分区；startTime 与 endTime 须同时提供或同时省略，同时提供时 startTime 早于 endTime 且跨度不超过 366 天，否则返回 HTTP 400 与 170001

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| startTime | string | 否 | 否 | 起始操作时间（含，ISO 8601 带 +08:00 偏移）；须与 endTime 同时提供或同时省略，仅提供其一时返回 HTTP 400 与 170001 |
| endTime | string | 否 | 否 | 结束操作时间（不含，ISO 8601 带 +08:00 偏移）；须与 startTime 同时提供或同时省略，同时提供时 startTime 必须早于 endTime 且时间跨度不超过 366 天，否则返回 HTTP 400 与 170001 |
| loginAccount | string | 否 | 否 | 登录账号精确筛选 |
| sourceIp | string | 否 | 否 | 来源地址精确筛选 |
| resultStatus | string(SUCCESS/FAILURE) | 否 | 否 | 结果筛选 |
| eventType | string(LOGIN_SUCCESS/LOGIN_FAILURE/LOGOUT/FORCE_LOGOUT) | 否 | 否 | 事件类型筛选 |

#### FullAccountRequest

查看完整审计账号请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| logType | string(OPERATION_LOG/LOGIN_LOG) | 否 | 是 | 日志类型：OPERATION_LOG 操作审计、LOGIN_LOG 登录日志 |
| logId | string | 否 | 是 | 日志标识 |
| operateTime | string | 否 | 是 | 操作时间（与 logId 共同定位分区记录） |

#### FullAccountResult

完整审计账号（敏感响应，不进入幂等快照）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| logType | string(OPERATION_LOG/LOGIN_LOG) | 否 | 是 | 日志类型 |
| logId | string | 否 | 是 | 日志标识 |
| operateTime | string | 否 | 是 | 操作时间 |
| operatorAccount | string\|null | 是 | 是 | 完整操作人账号；操作审计为操作人账号，登录日志为强制下线操作人账号（无则为 null） |
| loginAccount | string\|null | 是 | 是 | 完整登录账号；仅登录日志返回，操作审计为 null |

### 2.3 接口明细

所有接口均可携带可选请求头 `X-Trace-Id`（见 §1 契约约定）；下表请求参数仅列业务参数、路径参数与版本参数。

#### API-RBAC-007-01 操作审计查询

- 接口项：IF-AUDIT-01；方法与路径：`GET /v1/audit/operation-logs`；operationId：`listOperationLogs`
- 权限：sys:audit:query
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| startTime | query | string（date-time） | 否 | 起始操作时间（含，ISO 8601 带 +08:00 偏移） |
| endTime | query | string（date-time） | 否 | 结束操作时间（不含，ISO 8601 带 +08:00 偏移）；与 startTime 同时传入时 startTime 必须早于 endTime |
| operatorAccount | query | string | 否 | 操作人账号精确筛选（不按 operatorId 筛选） |
| moduleType | query | string（AUTH/USER/ROLE/MENU/DEPT/CONFIG/AUDIT） | 否 | 模块类型精确筛选 |
| operationType | query | string（CREATE/UPDATE/DELETE/ENABLE/DISABLE/ASSIGN_PERMISSION/UPDATE_DATA_SCOPE/RESET_PASSWORD/UPDATE_SECURITY_POLICY/FORCE_LOGOUT/CHANGE_PASSWORD/VIEW_FULL_INFO/EXPORT） | 否 | 操作类型精确筛选 |
| resultStatus | query | string（SUCCESS/FAILURE） | 否 | 结果精确筛选 |
| pageNum | query | integer | 否 | 页码，从 1 开始，默认 1；未传 cursor 时须满足 (pageNum-1)*pageSize 不超过 10000，超限返回 HTTP 400 与 170002（服务端不自动切换游标，深翻页须从浅页响应 nextCursor 读取 cursor 继续） |
| pageSize | query | integer | 否 | 每页条数，默认 20，最大 200 |
| cursor | query | string | 否 | 游标分页令牌（基于 operateTime、logId 复合键）；传入 cursor 时不得同时传 pageNum 大于 1（否则返回 HTTP 400 与 170002）；cursor 无法解析或与排序键不匹配返回 HTTP 400 与 170002；未传 cursor 且偏移量超过 10000 时服务端不自动切换游标，须从浅页响应 nextCursor 读取 cursor 配合 pageSize 继续深翻页 |

- 请求体：无
- 响应 data：`OperationLogPage`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、170001（400 时间范围不合法）、170002（400 分页参数不合法）
- 行为说明：未指定时间范围时扫描当前全部在线分区，不做 180 天过滤；时间范围查询按 operateTime 裁剪分区；按 operateTime 降序、logId 降序排序。分页规则与错误语义：未传 cursor 时使用 pageNum/pageSize 浅翻页（pageNum 默认 1、pageSize 默认 20 最大 200），且 (pageNum-1)*pageSize 必须不超过 10000，超过时返回 HTTP 400 与 170002（服务端不自动切换到游标查询，须从浅页响应 nextCursor 获取 cursor 继续深翻页）；传入 cursor 时必须仅使用 cursor 与 pageSize，若同时传 pageNum 大于 1 返回 HTTP 400 与 170002；cursor 无法解析或与排序键不匹配返回 HTTP 400 与 170002；需要深翻页时从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 继续查询，服务端按 (operateTime,logId) 复合游标返回下一页。total 采用封顶计数（不超过 10000 返回精确值，超过返回 10001 并置 totalCapped=true）；查询结果账号按登录账号脱敏规则、姓名按姓名脱敏规则默认脱敏。

#### API-RBAC-007-02 登录日志查询

- 接口项：IF-AUDIT-02；方法与路径：`GET /v1/audit/login-logs`；operationId：`listLoginLogs`
- 权限：sys:audit:query
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| startTime | query | string（date-time） | 否 | 起始操作时间（含，ISO 8601 带 +08:00 偏移） |
| endTime | query | string（date-time） | 否 | 结束操作时间（不含，ISO 8601 带 +08:00 偏移）；与 startTime 同时传入时 startTime 必须早于 endTime |
| loginAccount | query | string | 否 | 登录账号精确筛选 |
| sourceIp | query | string | 否 | 来源地址精确筛选 |
| resultStatus | query | string（SUCCESS/FAILURE） | 否 | 结果精确筛选 |
| eventType | query | string（LOGIN_SUCCESS/LOGIN_FAILURE/LOGOUT/FORCE_LOGOUT） | 否 | 事件类型精确筛选 |
| pageNum | query | integer | 否 | 页码，从 1 开始，默认 1；未传 cursor 时须满足 (pageNum-1)*pageSize 不超过 10000，超限返回 HTTP 400 与 170002（服务端不自动切换游标，深翻页须从浅页响应 nextCursor 读取 cursor 继续） |
| pageSize | query | integer | 否 | 每页条数，默认 20，最大 200 |
| cursor | query | string | 否 | 游标分页令牌（基于 operateTime、logId 复合键）；传入 cursor 时不得同时传 pageNum 大于 1（否则返回 HTTP 400 与 170002）；cursor 无法解析或与排序键不匹配返回 HTTP 400 与 170002；未传 cursor 且偏移量超过 10000 时服务端不自动切换游标，须从浅页响应 nextCursor 读取 cursor 配合 pageSize 继续深翻页 |

- 请求体：无
- 响应 data：`LoginLogPage`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、170001（400 时间范围不合法）、170002（400 分页参数不合法）
- 行为说明：未指定时间范围时扫描当前全部在线分区；按 operateTime 降序、logId 降序排序。分页规则与错误语义同 IF-AUDIT-01：未传 cursor 且 (pageNum-1)*pageSize 超过 10000 返回 HTTP 400 与 170002（服务端不自动切换游标）；cursor 与 pageNum 大于 1 同传返回 HTTP 400 与 170002；cursor 无法解析或不匹配返回 HTTP 400 与 170002；深翻页从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 继续查询。total 封顶 10001 并置 totalCapped；查询结果账号按登录账号脱敏规则默认脱敏。

#### API-RBAC-007-03 操作审计导出（同步流式 CSV）

- 接口项：IF-AUDIT-03；方法与路径：`POST /v1/audit/operation-logs/export`；operationId：`exportOperationLogs`
- 权限：sys:audit:export
- 幂等：豁免幂等键（x-idempotent: false）：同步流式 CSV 文件下载不可重放，且导出前必须先写一条导出成功审计记录作为开始即留痕
- 请求参数：无
- 请求体：`OperationLogExportRequest`（字段见 2.2；Content-Type: application/json）
- 响应：响应 HTTP 200，Content-Type 为 text/csv; charset=UTF-8，Content-Disposition 为 attachment; filename="operation-logs.csv"；非统一 JSON 信封（接口设计规范 3.1 文件下载例外）。CSV 首行为表头，操作人账号保留完整值。权限与查询预检通过后、开始流式输出前，先以独立 MySQL 事务写入一条 operationType=EXPORT、resultStatus=SUCCESS、extraInfo 含导出条件的审计记录（最多重试 3 次）；该审计写入仍失败时不得开始流式输出，返回 HTTP 500 JSON 信封与 170003，并记录 ERROR 日志与 P1 告警；无权限、参数非法或并发超限等预检拒绝返回对应 4xx/429 JSON 信封并尝试写一条 FAILURE 导出审计（写入失败不改变原拒绝响应，记录 ERROR 日志与 P1 告警）；流异常、超时或客户端中断追加一条 FAILURE 导出审计（追加失败记录 ERROR 日志与 P1 告警）。
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、170001（400 时间范围不合法）、170003（500 导出失败）、170004（429 导出并发超限，请稍后重试）
- 行为说明：同步流式导出符合筛选条件的操作审计记录；边查询边写出，不将全量记录一次性载入内存。导出约束：startTime 与 endTime 须同时提供或同时省略（仅提供其一、startTime 不早于 endTime 或跨度超过 366 天返回 HTTP 400 与 170001），两者均省略表示当前全部在线分区；单用户同一时刻进行中的导出最多 1 个（操作审计导出与登录日志导出合并计数），单实例全局同时进行中的导出最多 10 个，超限返回 HTTP 429 与 170004 且不开始导出；单次导出总时长上限 300 秒，超时或客户端中断时中止查询、关闭游标并立即归还数据库连接，随后追加 FAILURE 导出审计。操作审计导出文件保留完整操作人账号，导出条件写入 extraInfo。请求体对象必填，无筛选条件（全部字段省略）时须传空对象 {}（不得省略请求体）。

#### API-RBAC-007-04 登录日志导出（同步流式 CSV）

- 接口项：IF-AUDIT-04；方法与路径：`POST /v1/audit/login-logs/export`；operationId：`exportLoginLogs`
- 权限：sys:audit:export
- 幂等：豁免幂等键（x-idempotent: false）：同步流式 CSV 文件下载不可重放，且导出前必须先写一条导出成功审计记录作为开始即留痕
- 请求参数：无
- 请求体：`LoginLogExportRequest`（字段见 2.2；Content-Type: application/json）
- 响应：响应 HTTP 200，Content-Type 为 text/csv; charset=UTF-8，Content-Disposition 为 attachment; filename="login-logs.csv"；非统一 JSON 信封（接口设计规范 3.1 文件下载例外）。CSV 首行为表头，登录账号保留完整值。权限与查询预检通过后、开始流式输出前，先以独立 MySQL 事务写入一条 operationType=EXPORT、resultStatus=SUCCESS、extraInfo 含导出条件的审计记录（最多重试 3 次）；该审计写入仍失败时不得开始流式输出，返回 HTTP 500 JSON 信封与 170003，并记录 ERROR 日志与 P1 告警；无权限、参数非法或并发超限等预检拒绝返回对应 4xx/429 JSON 信封并尝试写一条 FAILURE 导出审计（写入失败不改变原拒绝响应，记录 ERROR 日志与 P1 告警）；流异常、超时或客户端中断追加一条 FAILURE 导出审计（追加失败记录 ERROR 日志与 P1 告警）。
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、170001（400 时间范围不合法）、170003（500 导出失败）、170004（429 导出并发超限，请稍后重试）
- 行为说明：同步流式导出符合筛选条件的登录日志记录；边查询边写出，不将全量记录一次性载入内存。导出约束：startTime 与 endTime 须同时提供或同时省略（仅提供其一、startTime 不早于 endTime 或跨度超过 366 天返回 HTTP 400 与 170001），两者均省略表示当前全部在线分区；单用户同一时刻进行中的导出最多 1 个（操作审计导出与登录日志导出合并计数），单实例全局同时进行中的导出最多 10 个，超限返回 HTTP 429 与 170004 且不开始导出；单次导出总时长上限 300 秒，超时或客户端中断时中止查询、关闭游标并立即归还数据库连接，随后追加 FAILURE 导出审计。导出文件保留完整登录账号与强制下线操作人账号，导出条件写入 extraInfo。请求体对象必填，无筛选条件（全部字段省略）时须传空对象 {}（不得省略请求体）。

#### API-RBAC-007-05 查看完整操作人或登录账号

- 接口项：IF-AUDIT-05；方法与路径：`POST /v1/audit/full-accounts`；operationId：`viewFullAuditAccounts`
- 权限：sys:sensitive-data:view
- 幂等：豁免幂等键（x-idempotent: false）：每次请求独立记录成功或失败审计，且响应含完整账号敏感信息，不得写入幂等快照
- 请求参数：无
- 请求体：`FullAccountRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`FullAccountResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100008（500 审计记录写入失败，操作未完成）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：具备敏感数据查看权限的管理员按 logType、logId、operateTime 定位一条日志并返回完整操作人账号或登录账号；先写审计后返回敏感数据：成功路径以独立 MySQL 事务写入操作审计（操作类型 VIEW_FULL_INFO）成功后才返回 FullAccountResult，审计写入最多重试 3 次仍失败按失败关闭，不返回完整账号并返回 HTTP 500 与 100008，同时记录 ERROR 日志与 P1 告警；无权限、资源不存在或日志类型不匹配等失败路径同样记录操作审计（失败原因含无权限或资源不存在），失败审计写入重试后仍失败仍返回原 4xx 错误且不返回敏感数据，同时记录 ERROR 日志与 P1 告警；响应不落幂等快照。

## 3. 消息契约

不涉及消息队列与异步消息契约：TD-RBAC-001 §7 明确 MSG 不涉及，§5.3 规定模块间交互均为同进程同步调用；本版不定义消息主题、消息头、分区键或死信队列。跨模块能力通过 TD §7 登记的公开应用接口（IF）同步调用，外部接入通过本文档与同目录 OpenAPI 契约的 HTTPS REST 接口完成。依据：TD-RBAC-001 §4.3、§5.3、§7。

## 4. 契约文件

契约文件为与本文件同目录的 `rbac-api-007-audit-revised.openapi.yaml`，OpenAPI 版本 3.1.0，paths、HTTP 方法、operationId、请求参数、请求体、响应结构、响应头与错误码枚举与本文档 §1 接口总览及 §2 接口详情一致；安全方案统一为 bearerAuth（不透明令牌），公开接口显式 `security: []`，失败的幂等请求以 409 与 100005/100006 返回，重放成功返回首次状态码与响应体并带 `Idempotent-Replay: true`。

覆盖范围：OpenAPI 仅包含本模块 5 个公开/接入 HTTP 接口项；2 个内部应用接口（IF-AUDIT-06、IF-AUDIT-07）按 Q-API-02 仅在 §1 内部应用接口登记表登记，不创建 HTTP 路径。

校验命令：`node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/design/rbac/rbac-api-007-audit-revised.md --openapi docs/design/rbac/rbac-api-007-audit-revised.openapi.yaml`。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草（G2 API 与 OpenAPI 3.1 契约：覆盖 MOD-AUDIT 的 7 个接口项，其中公开/接入 HTTP 接口 5 个、内部应用接口 2 个；落盘 grilling 决策 Q-API-01 至 Q-API-08 相关约定） |
| v1.1 | 2027-01-01 | Agent（用户确认） | CR-20270101-001：仅将依据中的 DB-RBAC-001 引用同步为 v1.10，绑定契约文件更新为 rbac-api-007-audit-revised.openapi.yaml（OpenAPI info.version 1.1.0）；接口路径、请求响应、权限、错误码与幂等语义不变；原文档与 OpenAPI 原样归档 docs/.archive/20270101/docs/design/rbac/rbac-api-007-audit.md 与 docs/.archive/20270101/docs/design/rbac/rbac-api-007-audit.openapi.yaml |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| API-RBAC-007-01 | v1.0 | 沿用 | API-RBAC-007-01 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-007-02 | v1.0 | 沿用 | API-RBAC-007-02 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-007-03 | v1.0 | 沿用 | API-RBAC-007-03 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-007-04 | v1.0 | 沿用 | API-RBAC-007-04 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-007-05 | v1.0 | 沿用 | API-RBAC-007-05 | 接口定义沿用 v1.0，未变更 |
