---
code: API-RBAC-002
template_version: v4.0
version: v1.1
title: 用户管理接口文档
关联接口项: IF-USER-01、IF-USER-02、IF-USER-03、IF-USER-04、IF-USER-05、IF-USER-06、IF-USER-07、IF-USER-08、IF-USER-09、IF-USER-10、IF-USER-11、IF-USER-12
所属技术方案: TD-RBAC-001
原文档版本: v1.0
变更来源: CR-20270101-001
替代文档: docs/.archive/20270101/docs/design/rbac/rbac-api-002-user.md
---

# 用户管理接口文档

> 本文档由 Agent 生成，依据：TD-RBAC-001 §7（IF-USER-01 至 IF-USER-12）、§4.5、§5.2、§8；FEAT-USER-01；MOD-USER 第 6、7、10 节；ADR-0003、ADR-0005、ADR-0006、ADR-0007；DB-RBAC-001（v1.10）user_account、user_role、user_init_marker 定义；2026-12-30 API 设计 grilling 记录（Q-API-01 至 Q-API-08）。本文档覆盖 MOD-USER 的 HTTP 接口契约与同目录 OpenAPI 3.1 文件，遵守统一响应信封、六位整数错误码、camelCase 字段命名与幂等契约；不重写需求规则或数据库表结构。本版（v1.1，CR-20270101-001）仅同步 DB-RBAC-001 v1.10 引用与绑定 OpenAPI 文件名/版本，接口契约语义不变。

## 1. 接口总览

<!-- table:api-overview -->

| 接口编号 | 接口项编号 | 方法 | 路径 | operationId | 用途 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| API-RBAC-002-01 | IF-USER-01 | GET | /v1/users | listUsers | 用户列表分页查询 | 设计中 |
| API-RBAC-002-02 | IF-USER-02 | GET | /v1/users/{userId} | getUserDetail | 用户详情查询 | 设计中 |
| API-RBAC-002-03 | IF-USER-03 | POST | /v1/users | createUser | 新增用户 | 设计中 |
| API-RBAC-002-04 | IF-USER-04 | PUT | /v1/users/{userId} | updateUser | 编辑用户 | 设计中 |
| API-RBAC-002-05 | IF-USER-05 | PUT | /v1/users/{userId}/status | updateUserStatus | 用户启用或停用 | 设计中 |
| API-RBAC-002-06 | IF-USER-06 | POST | /v1/users/{userId}/password-reset | resetUserPassword | 管理员重置用户密码 | 设计中 |
| API-RBAC-002-07 | IF-USER-07 | DELETE | /v1/users/{userId} | deleteUser | 删除用户 | 设计中 |
| API-RBAC-002-08 | IF-USER-08 | POST | /v1/users/{userId}/full-info | getUserFullInfo | 查看用户完整姓名与登录账号 | 设计中 |

契约文件绑定表：

| 文件 | 说明 |
| --- | --- |
| rbac-api-002-user-revised.openapi.yaml | 与本文档同目录的 OpenAPI 3.1 契约文件（openapi: 3.1.0），覆盖本模块公开 HTTP 接口 |

错误码登记表：

| 错误码 | 含义 | HTTP 状态 |
| --- | --- | --- |
| 0 | 成功 | 200 |
| 100001 | 请求参数不合法（通用参数校验失败） | 400 |
| 100002 | 未认证或凭证已过期（未登录、会话过期、已退出或被强制下线） | 401 |
| 100003 | 无操作权限（已认证但缺少权限标识、敏感数据查看权限、导出权限或目标数据超出数据范围） | 403 |
| 100004 | 资源不存在（目标资源不存在或已删除） | 404 |
| 100005 | 资源状态冲突（并发修改版本冲突、状态不允许该操作或并发幂等处理冲突） | 409 |
| 100006 | 幂等键对应的请求参数不一致（同一接口同一 Idempotency-Key 对应的请求指纹不一致（含同键不同请求参数或不同认证用户复用同键）；跨用户复用同键按冲突拒绝且不重放他人响应） | 409 |
| 100007 | 系统繁忙，请稍后重试（Redis 等认证依赖不可用时认证入口失败关闭） | 500 |
| 100008 | 审计记录写入失败，操作未完成（独立审计留痕写入经有限重试后仍失败时按失败关闭处理，不返回敏感数据、不写入幂等快照，并记录 ERROR 日志与 P1 告警） | 500 |
| 100500 | 系统内部错误（未预期服务端异常） | 500 |
| 110006 | 密码已过期，请先修改密码（密码达到有效期，仅允许修改本人密码、退出登录与会话上下文查询） | 403 |
| 110007 | 须先修改密码（首次登录或管理员重置密码后尚未完成强制改密） | 403 |
| 110008 | 密码长度不满足要求（密码长度小于当前安全策略的最小长度） | 400 |
| 110009 | 密码长度超出上限（密码长度大于当前安全策略的最大长度） | 400 |
| 110010 | 密码字符类别数量不足（密码包含的大写字母、小写字母、数字、特殊字符类别数不足） | 400 |
| 120001 | 登录账号已存在（新增用户登录账号与未删除用户重复） | 409 |
| 120002 | 登录账号不可修改（编辑用户请求尝试变更登录账号） | 400 |
| 120003 | 初始超级管理员账号不可停用（停用初始超级管理员账号被保护规则拒绝） | 409 |
| 120004 | 初始超级管理员账号不可删除（删除初始超级管理员账号被保护规则拒绝） | 409 |
| 120005 | 不可删除当前登录用户（删除目标为当前认证用户） | 409 |
| 120006 | 归属部门必填（新增或编辑用户缺少归属部门） | 400 |
| 120007 | 归属部门不存在（提交的归属部门标识不存在或已删除） | 400 |
| 120008 | 角色已停用（分配的角色处于停用状态） | 400 |
| 120009 | 角色不存在（分配的角色标识不存在或已删除） | 400 |

权限标识与访问控制登记表：

| 权限标识 | 访问级别 | 适用接口 | 说明 |
| --- | --- | --- | --- |
| sys:sensitive-data:view | 权限标识校验 | API-RBAC-002-08 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:user:create | 权限标识校验 | API-RBAC-002-03 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:user:delete | 权限标识校验 | API-RBAC-002-07 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:user:list | 权限标识校验 | API-RBAC-002-01、API-RBAC-002-02 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:user:reset-password | 权限标识校验 | API-RBAC-002-06 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:user:status | 权限标识校验 | API-RBAC-002-04（请求 enableStatus 与当前状态不同时）、API-RBAC-002-05 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:user:update | 权限标识校验 | API-RBAC-002-04 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |

内部应用接口登记表（进程内公开应用接口，不暴露 HTTP 与 OpenAPI 路径；不要求幂等键与 HTTP 信封）：

| 接口项编号 | 提供方 | 调用方 | 能力边界与数据语义 |
| --- | --- | --- | --- |
| IF-USER-09 | MOD-USER | 部署初始化任务（受控执行，非公开接口） | 幂等系统初始化：经 IF-DEPT-06、IF-ROLE-17、IF-AUTH-12 创建根部门、内置超级管理员角色、初始超级管理员账号与凭证，写 user_init_marker；重复执行不产生重复数据；不暴露 HTTP 与 OpenAPI 路径 |
| IF-USER-10 | MOD-USER | MOD-ROLE | 进程内公开应用接口：按角色统计关联用户数或校验是否存在关联用户（删除角色前置校验与列表计数） |
| IF-USER-11 | MOD-USER | MOD-DEPT | 进程内公开应用接口：判断部门下是否存在归属用户（删除部门前置校验） |
| IF-USER-12 | MOD-USER | MOD-AUTH、MOD-ROLE | 进程内公开应用接口：按用户标识读取账号存在性、启用状态与角色集合，供认证与权限、数据范围实时计算 |

契约约定与差异登记：

- 统一响应信封固定四字段：`code`（integer，成功 0，失败为六位整数错误码）、`message`（string）、`data`（object 或 null，失败时为 null）、`traceId`（string，与响应头 X-Trace-Id 一致）；禁止 `trace_id`、`requestId`、`x-request-id` 别名。
- 请求与响应字段、查询参数统一 camelCase；资源标识符统一为十进制数字字符串（正向标识匹配 `^[1-9][0-9]*$`，哨兵 0 匹配 `^(0|[1-9][0-9]*)$`）；时间使用带时区偏移的 ISO 8601 格式（业务时区 UTC+8）；状态与类型枚举使用大写字符串编码。
- 除公开接口外均需在请求头传递 `Authorization: Bearer` 不透明令牌；令牌不得放入 URL、查询参数或请求体；可选请求头 `X-Trace-Id` 与响应头 `X-Trace-Id`、响应体 `traceId` 指向同一链路追踪标识。
- 跨域请求仅允许已登记接入方来源（CORS 来源白名单，禁止通配来源），底座业务项目接入接口仅对企业内网开放并维护来源地址白名单与接入方清单（ADR-0008）；调用方身份只取自认证上下文令牌，不接受用户标识参数替代认证。
- 非豁免写接口必须提供请求头 `Idempotency-Key`（8 至 64 字符）；幂等键空间按接口维度全局共享（`interface_code` + `Idempotency-Key`，不按用户隔离），同一接口同一幂等键至多一条幂等记录；请求指纹以认证用户标识与 §2.3 逐接口列出的业务字段白名单共同计算服务端受控密钥 HMAC-SHA-256（认证用户身份仅进入摘要，不单独落列、不保存明文；密码、验证码、令牌、密钥始终排除；loginAccount、realName 仅在 API-RBAC-002-03、API-RBAC-002-04 以摘要参与比较且不保存明文；未列入白名单的字段差异不参与同键异参判定，仍按同键重放首次响应）；同一接口同一幂等键跨用户复用必然指纹不一致，返回 409 与 100006 冲突拒绝且不重放他人响应；同一用户同键同参重放首次 HTTP 状态码与响应体并返回响应头 `Idempotent-Replay: true`，同键异参返回 409 与 100006，并发处理冲突返回 409 与 100005；首次响应快照仅保存逐接口列出的非敏感白名单字段，不保存登录账号、姓名、密码等敏感值；所有写接口（含带密码字段的 API-RBAC-002-03 initialPassword 与 API-RBAC-002-06 newPassword）客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试相同请求体时复用原键；同键重放不再次执行新增、编辑或重置密码，返回带 Idempotent-Replay: true 的首次响应（重置密码 data 为 userId 与更新后的 version），客户端必须检查 Idempotent-Replay 且不得将重放视为本次提交已生效或新密码已生效；豁免接口不写入幂等记录；幂等记录保留 24 小时。
- 修改主数据的编辑、状态、分配、数据范围与删除操作携带 `version`（integer）乐观锁：PUT/POST 请求体字段或 DELETE 查询参数；版本不一致返回 409 与 100005；状态类接口目标状态与当前状态相同时不改变数据并返回当前 version，发生状态变化时 version 加 1；user_account.version 为用户模块对外乐观锁版本（新增初始为 0，编辑、启停、删除、重置密码等成功写操作递增 1）。分页接口使用 `pageNum`（默认 1）与 `pageSize`（默认 20、最大 200），响应 data 包含 `total` 与 `list`；非审计列表偏移量 (pageNum-1)*pageSize 不得超过 10000，超限返回 HTTP 400 与 100001；审计查询浅翻页使用 pageNum/pageSize 且偏移量不得超过 10000，超过时返回 HTTP 400 与 170002、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用 (operateTime,logId) 复合游标，响应包含 `nextCursor`（camelCase，Q-API-06 登记与接口设计规范 2.5 字面 next_cursor 的差异；偏移 >10000 不自动切换由 CR-20261231-002 覆盖 Q-API-06 原表述）与 `totalCapped`。
- 文档拆分与内部接口处理按 Q-API-01、Q-API-02：本模块关联接口项共 12 个，其中 8 个公开/接入接口项落入 OpenAPI，4 个内部应用接口仅在本表登记。查看完整信息（IF-USER-08）使用 POST 并显式 x-idempotent: false（每次请求独立审计、响应含敏感信息不进入幂等快照）；删除用户版本号通过必填查询参数 version 传递；登录账号与姓名在列表与详情默认脱敏，完整值仅经 IF-USER-08 授权接口返回；enableStatus 枚举 ENABLED/DISABLED 对应 DB-RBAC-001 数字编码 1/2。差异与约束登记（CR-20261231-001 上游同步）：①API-RBAC-002-03、API-RBAC-002-04 幂等请求指纹白名单纳入 loginAccount、realName，但二者仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参比较、不保存明文，首次响应快照仍只保存 userId 与 version；密码、验证码、令牌、密钥始终排除；API-RBAC-002-06 的 newPassword 始终排除；所有写接口（含带密码字段的 API-RBAC-002-03 initialPassword 与 API-RBAC-002-06 newPassword）客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放不再次执行新增、编辑或重置密码并返回带 Idempotent-Replay: true 的首次响应，客户端必须检查 Idempotent-Replay 且不得将重放视为本次提交已生效或新密码已生效（已同步 TD-RBAC-001 v1.6 §6.1/§7/§8；HMAC 密钥由部署密钥配置注入，不写入数据库、日志、文档或代码仓库，轮换须保证幂等记录 24 小时存续期内旧记录可校验，详见 TD-RBAC-001 §6.1/§7）；②API-RBAC-002-08 查看完整信息先以独立 MySQL 事务写审计成功后再返回敏感数据，独立审计写入最多重试 3 次仍失败按失败关闭返回 HTTP 500 与 100008 且不返回 UserFullInfo，失败路径审计写入失败不改变原 403/404 错误且不返回敏感数据，所有独立留痕失败记录 ERROR 日志并触发 P1 告警（已由 CR-20261231-001 同步 ADR-0006 v1.3 §3 与 TD-RBAC-001 v1.6 §4.5/§7 IF-USER-08/IF-AUDIT-07）。③CR-20261231-002 上游同步：幂等键空间按接口维度全局共享，请求指纹含认证用户标识摘要且不单独落列，跨用户复用同键按 409 与 100006 冲突拒绝不重放；API-RBAC-002-05 启停先经 IF-ROLE-11 判定数据范围（范围外 403/100003），判定顺序与 002-04 一致；API-RBAC-002-06 重置密码以 user_account.version 为对外乐观锁版本，成功同事务递增 user_account.version 与 auth_credential.version 并返回 userId 与更新后的 user_account.version（首次响应快照同为 userId、version），newPassword 仍不进入指纹/快照；roleIds 上限 1,000 个含重复元素（超限 100001），非审计列表偏移量 ≤10,000（超限 100001）。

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

#### UserRoleRef

用户关联角色摘要

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | string | 否 | 是 | 角色标识 |
| roleName | string | 否 | 是 | 角色名称 |

#### UserItem

用户列表与详情项（登录账号与姓名默认脱敏；version 为 user_account.version）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | string | 否 | 是 | 用户标识 |
| loginAccount | string | 否 | 是 | 登录账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***） |
| realName | string | 否 | 是 | 姓名（姓名默认脱敏：保留姓氏（首字符），其余字符替换为 *，如 张*） |
| deptId | string | 否 | 是 | 归属部门标识 |
| deptName | string | 否 | 是 | 归属部门名称 |
| roles | array<UserRoleRef> | 否 | 是 | 关联角色列表，无角色为空数组 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 账号状态 |
| isInitialAdmin | boolean | 否 | 是 | 是否初始超级管理员账号 |
| version | integer | 否 | 是 | user_account.version 乐观锁版本号（用户新增/编辑/启停/删除/重置密码成功时递增） |
| createTime | string | 否 | 是 | 创建时间 |
| updateTime | string | 否 | 是 | 更新时间 |

#### UserPage

用户分页响应

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| total | integer | 否 | 是 | 匹配用户总数 |
| list | array<UserItem> | 否 | 是 | 当前页用户列表，无数据为空数组 |

#### CreateUserRequest

新增用户请求；客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回 Idempotent-Replay: true，客户端必须检查 Idempotent-Replay 且不得将重放视为本次提交已生效

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| loginAccount | string | 否 | 是 | 登录账号，全局唯一且创建后不可修改 |
| realName | string | 否 | 是 | 姓名 |
| deptId | string\|null | 是 | 否 | 归属部门标识，业务必填；缺省、空串、null 或 0 返回 120006，存在性校验失败返回 120007；须在操作者数据范围内 |
| roleIds | array<string> | 否 | 否 | 关联角色标识列表；角色必须存在且启用，允许重复元素并由业务去重；缺省为空数组；上限 1,000 个（maxItems=1000，含重复元素计数，与角色容量基线一致），超限返回 HTTP 400 与 100001 |
| initialPassword | string | 否 | 是 | 初始密码，按当前安全策略校验复杂度；不写入日志、审计与幂等快照 |

#### UpdateUserRequest

编辑用户请求；客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回 Idempotent-Replay: true，客户端必须检查 Idempotent-Replay 且不得将重放视为本次提交已生效

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| loginAccount | string | 否 | 否 | 只读字段：传入值且与当前登录账号不一致时返回 120002；相同值忽略 |
| realName | string | 否 | 是 | 姓名 |
| deptId | string\|null | 是 | 否 | 归属部门标识，业务必填；缺省、空串、null 或 0 返回 120006，存在性校验失败返回 120007；须在操作者数据范围内 |
| roleIds | array<string> | 否 | 是 | 关联角色标识列表（全量替换），角色必须存在且启用，允许重复元素并由业务去重；上限 1,000 个（maxItems=1000，含重复元素计数，与角色容量基线一致），超限返回 HTTP 400 与 100001 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 账号状态；与当前状态不同时除 sys:user:update 外还须具备 sys:user:status；停用须遵循初始超级管理员保护并触发全部会话失效 |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前用户 version |

#### UpdateUserStatusRequest

用户启用/停用请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 目标账号状态 |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前用户 version |

#### ResetUserPasswordRequest

管理员重置用户密码请求；request.version 为 user_account.version 乐观锁；幂等请求指纹排除 newPassword，客户端每次用户提交重置密码必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放不再次重置密码

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| newPassword | string | 否 | 是 | 新临时密码，按当前安全策略校验复杂度；不写入日志、审计与幂等快照 |
| version | integer | 否 | 是 | user_account.version 乐观锁版本号（与用户详情/列表返回的 version 一致），必须等于当前 user_account.version；成功后 user_account.version 加 1 并随响应返回新 version |

#### UserIdVersion

用户新增/编辑/重置密码结果（version 为更新后的 user_account.version）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | string | 否 | 是 | 用户标识 |
| version | integer | 否 | 是 | 更新后的 user_account.version 乐观锁版本号 |

#### UserStatusResult

用户启停结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | string | 否 | 是 | 用户标识 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 更新后的账号状态 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### UserFullInfo

用户完整姓名与登录账号（敏感响应，不进入幂等快照）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | string | 否 | 是 | 用户标识 |
| loginAccount | string | 否 | 是 | 完整登录账号（明文，敏感数据查看权限校验通过后返回） |
| realName | string | 否 | 是 | 完整姓名（明文，敏感数据查看权限校验通过后返回） |

### 2.3 接口明细

所有接口均可携带可选请求头 `X-Trace-Id`（见 §1 契约约定）；下表请求参数仅列业务参数、路径参数与版本参数。

#### API-RBAC-002-01 用户列表分页查询

- 接口项：IF-USER-01；方法与路径：`GET /v1/users`；operationId：`listUsers`
- 权限：sys:user:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| loginAccount | query | string | 否 | 登录账号包含筛选（SQL 不使用索引列模糊匹配，由应用层包含匹配） |
| realName | query | string | 否 | 姓名包含筛选（与 loginAccount 同时传入按 AND 组合） |
| deptId | query | string（十进制数字标识） | 否 | 归属部门筛选（包含所选部门及全部下级部门） |
| enableStatus | query | string（ENABLED/DISABLED） | 否 | 账号状态精确筛选 |
| pageNum | query | integer | 否 | 页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001 |
| pageSize | query | integer | 否 | 每页条数，默认 20，最大 200 |

- 请求体：无
- 响应 data：`UserPage`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按当前用户数据范围过滤，按 createTime 降序、userId 降序稳定分页；分页偏移量 (pageNum-1)*pageSize 不超过 10,000，超限返回 HTTP 400 与 100001；返回结果不含密码字段，登录账号与姓名默认脱敏；数据范围外用户不出现在列表。

#### API-RBAC-002-02 用户详情查询

- 接口项：IF-USER-02；方法与路径：`GET /v1/users/{userId}`；operationId：`getUserDetail`
- 权限：sys:user:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | path | string（十进制数字标识） | 是 | 目标用户标识 |

- 请求体：无
- 响应 data：`UserItem`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：受当前用户数据范围约束；数据范围外返回 100003 且不返回用户数据；响应默认脱敏展示登录账号与姓名，不返回密码字段。

#### API-RBAC-002-03 新增用户

- 接口项：IF-USER-03；方法与路径：`POST /v1/users`；operationId：`createUser`
- 权限：sys:user:create
- 幂等：必须提供 Idempotency-Key；幂等请求指纹白名单取 deptId、roleIds、loginAccount、realName，其中 loginAccount、realName 仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参比较且不保存明文，initialPassword 始终排除；首次响应快照仅保存 userId 与 version；客户端每次用户提交新增必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参（含 loginAccount、realName 不同）返回 409 与 100006；同键重放不代表本次新提交已生效，客户端必须检查 Idempotent-Replay
- 幂等指纹白名单：deptId、roleIds、loginAccount、realName；首次响应快照白名单：userId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，loginAccount、realName 仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参比较、不保存明文；initialPassword 等密码字段与验证码、令牌、密钥始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应；客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回带 Idempotent-Replay: true 的首次响应，客户端必须检查 Idempotent-Replay 且不得将重放视为本次新提交已生效
- 请求参数：无
- 请求体：`CreateUserRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`UserIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、110008（400 密码长度不满足要求）、110009（400 密码长度超出上限）、110010（400 密码字符类别数量不足）、120001（409 登录账号已存在）、120006（400 归属部门必填）、120007（400 归属部门不存在）、120008（400 角色已停用）、120009（400 角色不存在）
- 行为说明：校验登录账号唯一、归属部门存在且在当前用户数据范围内、角色存在且启用、初始密码满足当前安全策略；默认启用并置首次登录强制改密；成功审计与业务数据同事务提交；幂等指纹对 loginAccount、realName 以服务端受控密钥的 HMAC-SHA-256 摘要参与异参判定且不落明文，initialPassword 不进入指纹与快照；客户端每次用户提交新增必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回带 Idempotent-Replay: true 的首次响应，客户端必须检查 Idempotent-Replay 且不得将重放视为本次新提交已生效。

#### API-RBAC-002-04 编辑用户

- 接口项：IF-USER-04；方法与路径：`PUT /v1/users/{userId}`；operationId：`updateUser`
- 权限：sys:user:update（enableStatus 与当前状态不同时同时校验 sys:user:status）
- 幂等：必须提供 Idempotency-Key；幂等请求指纹白名单取路径 userId 与请求体 deptId、roleIds、enableStatus、version、loginAccount、realName，其中 loginAccount、realName 仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参比较且不保存明文；首次响应快照仅保存 userId 与 version；客户端每次用户提交编辑必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参（含 loginAccount、realName 不同）返回 409 与 100006；同键重放不代表本次新提交已生效，客户端必须检查 Idempotent-Replay
- 幂等指纹白名单：userId(path)、deptId、roleIds、enableStatus、version、loginAccount、realName；首次响应快照白名单：userId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，loginAccount、realName 仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参比较、不保存明文；initialPassword 等密码字段与验证码、令牌、密钥始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应；客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回带 Idempotent-Replay: true 的首次响应，客户端必须检查 Idempotent-Replay 且不得将重放视为本次新提交已生效
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | path | string（十进制数字标识） | 是 | 目标用户标识 |

- 请求体：`UpdateUserRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`UserIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、120002（400 登录账号不可修改）、120003（409 初始超级管理员账号不可停用）、120006（400 归属部门必填）、120007（400 归属部门不存在）、120008（400 角色已停用）、120009（400 角色不存在）
- 行为说明：修改姓名、归属部门、角色与状态；登录账号不可修改；判定顺序固定：权限校验（enableStatus 与当前状态不同时同时校验 sys:user:update 与 sys:user:status，403/100003）→ 目标用户存在性（404/100004）→ 按 TD §5.2 经 IF-ROLE-11 传入目标归属部门与归属用户判定数据范围（目标归属为空或判定失败一律拒绝，范围外 403/100003）→ 请求 version 与当前 user_account.version 一致性（409/100005）→ 初始超级管理员停用保护（enableStatus 变为 DISABLED 时 409/120003）→ 字段与状态变更及角色/部门校验；停用状态触发全部会话失效；记录变更前后值审计；幂等指纹对 loginAccount、realName 以服务端受控密钥的 HMAC-SHA-256 摘要参与异参判定且不落明文，首次响应快照不保存敏感值；客户端每次用户提交编辑必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回带 Idempotent-Replay: true 的首次响应，客户端必须检查 Idempotent-Replay 且不得将重放视为本次新提交已生效。

#### API-RBAC-002-05 用户启用或停用

- 接口项：IF-USER-05；方法与路径：`PUT /v1/users/{userId}/status`；operationId：`updateUserStatus`
- 权限：sys:user:status
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：userId(path)、enableStatus、version；首次响应快照白名单：userId、enableStatus、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | path | string（十进制数字标识） | 是 | 目标用户标识 |

- 请求体：`UpdateUserStatusRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`UserStatusResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、120003（409 初始超级管理员账号不可停用）
- 行为说明：先校验目标用户数据范围/归属：判定顺序固定：权限校验（sys:user:status，403/100003）→ 目标用户存在性（404/100004）→ 按 TD §5.2 经 IF-ROLE-11 传入目标用户归属部门与归属用户判定数据范围（归属为空或判定失败一律拒绝，数据范围外 403/100003，与 002-04 顺序一致）→ 请求 version 与当前 user_account.version 一致性（409/100005）→ 停用初始超级管理员返回 409 与 120003 → 目标状态与当前状态相同返回当前 version 且不写库 → 停用普通用户在同一 MySQL 本地事务立即失效其全部在线会话并使其不可登录（user_account.version 加 1，成功审计同事务；提交后按 ADR-0003 §3 清理 Redis 活跃索引）；启用恢复登录能力并递增 user_account.version；记录状态变更前后值审计。

#### API-RBAC-002-06 管理员重置用户密码

- 接口项：IF-USER-06；方法与路径：`POST /v1/users/{userId}/password-reset`；operationId：`resetUserPassword`
- 权限：sys:user:reset-password
- 幂等：必须提供 Idempotency-Key；幂等请求指纹白名单取路径 userId 与请求体 version，newPassword 始终排除且不写入幂等记录与响应快照；首次响应快照仅保存路径 userId 与更新后的 version；客户端每次用户提交重置密码必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键重放不再次重置密码并返回带 Idempotent-Replay: true 的首次响应（含首次 userId 与 version），客户端必须检查 Idempotent-Replay 且不得将重放视为新密码已生效
- 幂等指纹白名单：userId(path)、version；首次响应快照白名单：userId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，newPassword 等密码字段与验证码、令牌、密钥始终排除，同键重放不再次重置密码；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应；客户端每次用户提交重置密码必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | path | string（十进制数字标识） | 是 | 目标用户标识 |

- 请求体：`ResetUserPasswordRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`UserIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、110008（400 密码长度不满足要求）、110009（400 密码长度超出上限）、110010（400 密码字符类别数量不足）
- 行为说明：判定顺序固定：权限校验（sys:user:reset-password，403/100003）→ 目标用户存在性（404/100004）→ 按 TD §5.2 经 IF-ROLE-11 传入目标归属部门与归属用户判定数据范围（归属为空或判定失败一律拒绝，范围外 403/100003）→ 请求 version 与当前 user_account.version 一致性（409/100005）→ 新密码满足当前安全策略（110008/110009/110010）→ 同一 MySQL 本地事务写入 auth_credential 的 BCrypt 散列与强制改密标记并递增 auth_credential.version、将 user_account.version 加 1、立即失效该用户全部在线会话、写审计（不记录密码值）；成功响应返回 userId 与更新后的 user_account.version；提交后按 ADR-0003 §3 清理 Redis 活跃索引；同键重放不再次重置密码并返回首次响应，客户端不得将重放响应视为新密码已生效。

#### API-RBAC-002-07 删除用户

- 接口项：IF-USER-07；方法与路径：`DELETE /v1/users/{userId}`；operationId：`deleteUser`
- 权限：sys:user:delete
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：userId(path)、version；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | path | string（十进制数字标识） | 是 | 目标用户标识 |
| version | query | integer | 是 | 乐观锁版本号，必须等于当前资源 version |

- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、120004（409 初始超级管理员账号不可删除）、120005（409 不可删除当前登录用户）
- 行为说明：校验数据范围与版本；删除当前登录用户返回 120005，删除初始超级管理员返回 120004；同一 MySQL 本地事务逻辑删除账号并覆盖清空登录账号、姓名、部门与角色关联，调用 IF-AUTH-13 不可逆清除凭证并调用 IF-AUTH-11 数据库部分标记该用户全部 auth_session 失效，写删除前值审计；事务提交后按 ADR-0003 清理 Redis 活跃索引。

#### API-RBAC-002-08 查看用户完整姓名与登录账号

- 接口项：IF-USER-08；方法与路径：`POST /v1/users/{userId}/full-info`；operationId：`getUserFullInfo`
- 权限：sys:sensitive-data:view
- 幂等：豁免幂等键（x-idempotent: false）：每次请求独立记录查看成功或失败审计，且响应含敏感个人信息，不得写入幂等快照
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | path | string（十进制数字标识） | 是 | 目标用户标识 |

- 请求体：无
- 响应 data：`UserFullInfo`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100008（500 审计记录写入失败，操作未完成）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：具备敏感数据查看权限且目标用户在数据范围内的管理员可获取完整姓名与登录账号；先写审计后返回敏感数据：成功路径以独立 MySQL 事务写入操作审计（操作类型 VIEW_FULL_INFO）成功后才返回 UserFullInfo，审计写入最多重试 3 次，仍失败按失败关闭不返回敏感数据并返回 HTTP 500 与 100008，同时记录 ERROR 日志与 P1 告警；无权限、资源不存在或数据范围外等失败路径同样记录操作审计（失败原因含无权限或资源不存在），失败审计写入重试后仍失败仍返回原 403/404 错误且不返回敏感数据，同时记录 ERROR 日志与 P1 告警；响应不落幂等快照。

## 3. 消息契约

不涉及消息队列与异步消息契约：TD-RBAC-001 §7 明确 MSG 不涉及，§5.3 规定模块间交互均为同进程同步调用；本版不定义消息主题、消息头、分区键或死信队列。跨模块能力通过 TD §7 登记的公开应用接口（IF）同步调用，外部接入通过本文档与同目录 OpenAPI 契约的 HTTPS REST 接口完成。依据：TD-RBAC-001 §4.3、§5.3、§7。

## 4. 契约文件

契约文件为与本文件同目录的 `rbac-api-002-user-revised.openapi.yaml`，OpenAPI 版本 3.1.0，paths、HTTP 方法、operationId、请求参数、请求体、响应结构、响应头与错误码枚举与本文档 §1 接口总览及 §2 接口详情一致；安全方案统一为 bearerAuth（不透明令牌），公开接口显式 `security: []`，失败的幂等请求以 409 与 100005/100006 返回，重放成功返回首次状态码与响应体并带 `Idempotent-Replay: true`。

覆盖范围：OpenAPI 仅包含本模块 8 个公开/接入 HTTP 接口项；4 个内部应用接口（IF-USER-09、IF-USER-10、IF-USER-11、IF-USER-12）按 Q-API-02 仅在 §1 内部应用接口登记表登记，不创建 HTTP 路径。

校验命令：`node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/design/rbac/rbac-api-002-user-revised.md --openapi docs/design/rbac/rbac-api-002-user-revised.openapi.yaml`。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草（G2 API 与 OpenAPI 3.1 契约：覆盖 MOD-USER 的 12 个接口项，其中公开/接入 HTTP 接口 8 个、内部应用接口 4 个；落盘 grilling 决策 Q-API-01 至 Q-API-08 相关约定） |
| v1.1 | 2027-01-01 | Agent（用户确认） | CR-20270101-001：仅将依据中的 DB-RBAC-001 引用同步为 v1.10，绑定契约文件更新为 rbac-api-002-user-revised.openapi.yaml（OpenAPI info.version 1.1.0）；接口路径、请求响应、权限、错误码与幂等语义不变；原文档与 OpenAPI 原样归档 docs/.archive/20270101/docs/design/rbac/rbac-api-002-user.md 与 docs/.archive/20270101/docs/design/rbac/rbac-api-002-user.openapi.yaml |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| API-RBAC-002-01 | v1.0 | 沿用 | API-RBAC-002-01 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-002-02 | v1.0 | 沿用 | API-RBAC-002-02 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-002-03 | v1.0 | 沿用 | API-RBAC-002-03 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-002-04 | v1.0 | 沿用 | API-RBAC-002-04 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-002-05 | v1.0 | 沿用 | API-RBAC-002-05 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-002-06 | v1.0 | 沿用 | API-RBAC-002-06 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-002-07 | v1.0 | 沿用 | API-RBAC-002-07 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-002-08 | v1.0 | 沿用 | API-RBAC-002-08 | 接口定义沿用 v1.0，未变更 |
