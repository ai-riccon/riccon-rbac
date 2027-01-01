---
code: API-RBAC-001
template_version: v4.0
version: v1.2
title: 认证与会话接口文档
关联接口项: IF-AUTH-01、IF-AUTH-02、IF-AUTH-03、IF-AUTH-04、IF-AUTH-05、IF-AUTH-06、IF-AUTH-07、IF-AUTH-08、IF-AUTH-09、IF-AUTH-10、IF-AUTH-11、IF-AUTH-12、IF-AUTH-13
所属技术方案: TD-RBAC-001
原文档版本: v1.1
变更来源: CR-20270101-001
替代文档: docs/.archive/20270101/docs/design/rbac/rbac-api-001-auth-revised.md
---

# 认证与会话接口文档

> 本文档由 Agent 生成，依据：TD-RBAC-001 v1.7 §7（IF-AUTH-01 至 IF-AUTH-13）、§4.5、§6.2、§8；FEAT-AUTH-01、FEAT-AUTH-02；MOD-AUTH 第 6、7、10 节；ADR-0003、ADR-0004、ADR-0006、ADR-0008；DB-RBAC-001（v1.10）auth_credential、auth_session、auth_security_policy 定义；2026-12-30 API 设计 grilling 记录（.sdlc/grilling/2026-12-30-rbac-api-design.json Q-API-01 至 Q-API-08）；2026-12-31 UIUX 筛选缺口整改 grilling 记录（.sdlc/grilling/2026-12-31-rbac-uiux-design.json Q-UIUX-04/09/10 与 .sdlc/grilling/2026-12-31-rbac-api-filter-params-remediation.json）；变更申请 CR-20261231-003（原 v1.0 归档 `docs/.archive/20261231/docs/design/rbac/rbac-api-001-auth.md`）。本文档覆盖 MOD-AUTH 的 HTTP 接口契约与同目录 OpenAPI 3.1 文件，遵守统一响应信封、六位整数错误码、camelCase 字段命名与幂等契约；不重写需求规则或数据库表结构。v1.1 仅对 API-RBAC-001-04 新增可选查询参数（向后兼容），不改变接口路径、响应结构、权限标识与错误码。本版（v1.2，CR-20270101-001）仅同步 DB-RBAC-001 v1.10 引用与绑定 OpenAPI 文件名/版本，接口契约语义不变。

## 1. 接口总览

<!-- table:api-overview -->

| 接口编号 | 接口项编号 | 方法 | 路径 | operationId | 用途 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| API-RBAC-001-01 | IF-AUTH-01 | POST | /v1/auth/captcha | createCaptcha | 生成一次性图形验证码 | 设计中 |
| API-RBAC-001-02 | IF-AUTH-02 | POST | /v1/auth/login | login | 登录认证 | 设计中 |
| API-RBAC-001-03 | IF-AUTH-03 | POST | /v1/auth/logout | logout | 退出登录 | 设计中 |
| API-RBAC-001-04 | IF-AUTH-04 | GET | /v1/auth/online-sessions | listOnlineSessions | 在线会话列表查询 | 设计中 |
| API-RBAC-001-05 | IF-AUTH-05 | POST | /v1/auth/force-offline | forceOfflineUser | 按用户强制下线 | 设计中 |
| API-RBAC-001-06 | IF-AUTH-06 | GET | /v1/auth/security-policy | getSecurityPolicy | 查询安全策略 | 设计中 |
| API-RBAC-001-07 | IF-AUTH-07 | PUT | /v1/auth/security-policy | updateSecurityPolicy | 修改安全策略 | 设计中 |
| API-RBAC-001-08 | IF-AUTH-08 | POST | /v1/auth/password/change | changeOwnPassword | 修改本人密码 | 设计中 |
| API-RBAC-001-09 | IF-AUTH-09 | GET | /v1/auth/session | getSessionContext | 会话校验与认证上下文解析 | 设计中 |

契约文件绑定表：

| 文件 | 说明 |
| --- | --- |
| rbac-api-001-auth-revised-v2.openapi.yaml | 与本文档同目录的 OpenAPI 3.1 契约文件（openapi: 3.1.0），覆盖本模块公开 HTTP 接口；info.version 1.2.0（1.1.0 起含 CR-20261231-003 可选筛选参数；1.2.0 按 CR-20270101-001 同步 DB-RBAC-001 v1.10 引用与文档路径） |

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
| 100500 | 系统内部错误（未预期服务端异常） | 500 |
| 110001 | 验证码无效或已过期（图形验证码缺失、不匹配、过期或重复使用） | 400 |
| 110002 | 账号或密码错误（登录账号不存在或密码不匹配（不区分两者）） | 401 |
| 110003 | 账号已停用（登录账号处于停用状态） | 401 |
| 110004 | 账号已锁定，剩余 {remainingMinutes} 分钟（连续密码失败达到阈值，锁定期内拒绝登录且不延长锁定，message 返回剩余分钟数） | 401 |
| 110005 | 请求过于频繁，请稍后重试（登录账号或来源地址 1 分钟频率超限，或图形验证码生成频率/并发超限） | 429 |
| 110006 | 密码已过期，请先修改密码（密码达到有效期，仅允许修改本人密码、退出登录与会话上下文查询） | 403 |
| 110007 | 须先修改密码（首次登录或管理员重置密码后尚未完成强制改密） | 403 |
| 110008 | 密码长度不满足要求（密码长度小于当前安全策略的最小长度） | 400 |
| 110009 | 密码长度超出上限（密码长度大于当前安全策略的最大长度） | 400 |
| 110010 | 密码字符类别数量不足（密码包含的大写字母、小写字母、数字、特殊字符类别数不足） | 400 |
| 110011 | 原密码不正确（修改本人密码时提交的原密码不匹配） | 400 |
| 110012 | 两次输入的新密码不一致（新密码与确认密码不一致） | 400 |
| 110013 | 安全策略参数不合法（安全策略取值越界、非整数或最小长度大于最大长度；message 指明具体非法参数） | 400 |

权限标识与访问控制登记表：

| 权限标识 | 访问级别 | 适用接口 | 说明 |
| --- | --- | --- | --- |
| PUBLIC | 公开 | API-RBAC-001-01、API-RBAC-001-02 | 无需认证，仅限验证码与登录接口 |
| AUTHENTICATED | 仅登录 | API-RBAC-001-03、API-RBAC-001-08、API-RBAC-001-09 | 需要有效登录会话，不要求固定权限标识（本人能力或通用接入判定） |
| sys:security-policy:update | 权限标识校验 | API-RBAC-001-07 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:security-policy:view | 权限标识校验 | API-RBAC-001-06 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:session:force-logout | 权限标识校验 | API-RBAC-001-05 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:session:list | 权限标识校验 | API-RBAC-001-04 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |

内部应用接口登记表（进程内公开应用接口，不暴露 HTTP 与 OpenAPI 路径；不要求幂等键与 HTTP 信封）：

| 接口项编号 | 提供方 | 调用方 | 能力边界与数据语义 |
| --- | --- | --- | --- |
| IF-AUTH-10 | MOD-AUTH | MOD-USER、MOD-AUTH | 进程内公开应用接口：按当前安全策略校验密码复杂度并生成/校验 BCrypt 散列，不返回密码值，不写入日志与幂等快照 |
| IF-AUTH-11 | MOD-AUTH | MOD-USER、MOD-AUTH | 使用户会话失效（支持排除当前会话）：调用方同一 MySQL 本地事务更新 auth_session 失效状态并写审计，提交后清理 Redis 活跃索引并有限重试、P1 告警与待补偿；不阻断已提交业务写操作 |
| IF-AUTH-12 | MOD-AUTH | MOD-USER | 用户凭证初始化/重置写入：校验密码策略、写 BCrypt 散列、设置强制改密标记、清零失败计数与锁定并递增 auth_credential.version；重置密码时与 IF-USER-06 在同一本地事务内递增 user_account.version |
| IF-AUTH-13 | MOD-AUTH | MOD-USER | 用户删除时不可逆清除 auth_credential 凭证行与凭证敏感信息，保留审计快照 |

契约约定与差异登记：

- 统一响应信封固定四字段：`code`（integer，成功 0，失败为六位整数错误码）、`message`（string）、`data`（object 或 null，失败时为 null）、`traceId`（string，与响应头 X-Trace-Id 一致）；禁止 `trace_id`、`requestId`、`x-request-id` 别名。
- 请求与响应字段、查询参数统一 camelCase；资源标识符统一为十进制数字字符串（正向标识匹配 `^[1-9][0-9]*$`，哨兵 0 匹配 `^(0|[1-9][0-9]*)$`）；时间使用带时区偏移的 ISO 8601 格式（业务时区 UTC+8）；状态与类型枚举使用大写字符串编码。
- 除公开接口外均需在请求头传递 `Authorization: Bearer` 不透明令牌；令牌不得放入 URL、查询参数或请求体；可选请求头 `X-Trace-Id` 与响应头 `X-Trace-Id`、响应体 `traceId` 指向同一链路追踪标识。
- 跨域请求仅允许已登记接入方来源（CORS 来源白名单，禁止通配来源），底座业务项目接入接口仅对企业内网开放并维护来源地址白名单与接入方清单（ADR-0008）；调用方身份只取自认证上下文令牌，不接受用户标识参数替代认证。
- 非豁免写接口必须提供请求头 `Idempotency-Key`（8 至 64 字符）；幂等键空间按接口维度全局共享（`interface_code` + `Idempotency-Key`，不按用户隔离），同一接口同一幂等键至多一条幂等记录；请求指纹以认证用户标识与 §2.3 逐接口列出的业务字段白名单共同计算服务端受控密钥 HMAC-SHA-256（认证用户标识仅进入摘要，不单独落列、不保存明文；密码、验证码、令牌、密钥始终排除；未列入白名单的字段差异不参与同键异参判定，仍按同键重放首次响应）；同一接口同一幂等键跨用户复用必然指纹不一致，返回 409 与 100006 冲突拒绝且不重放他人响应；同一用户同键同参重放首次 HTTP 状态码与响应体并返回响应头 `Idempotent-Replay: true`，同键异参返回 409 与 100006，并发处理冲突返回 409 与 100005；首次响应快照仅保存逐接口列出的非敏感白名单字段；含密码字段的写接口（API-RBAC-001-08）客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试相同请求体时复用原键，同键重放不再次修改密码并返回带 Idempotent-Replay: true 的首次响应（data 为 null），客户端必须检查 Idempotent-Replay 且不得将重放视为新密码已生效；豁免接口不写入幂等记录；幂等记录保留 24 小时。
- 修改主数据的编辑、状态、分配、数据范围与删除操作携带 `version`（integer）乐观锁：PUT/POST 请求体字段或 DELETE 查询参数；版本不一致返回 409 与 100005；状态类接口目标状态与当前状态相同时不改变数据并返回当前 version，发生状态变化时 version 加 1；user_account.version 为用户模块对外乐观锁版本（新增初始为 0，编辑、启停、删除、重置密码等成功写操作递增 1）。分页接口使用 `pageNum`（默认 1）与 `pageSize`（默认 20、最大 200），响应 data 包含 `total` 与 `list`；非审计列表偏移量 (pageNum-1)*pageSize 不得超过 10000，超限返回 HTTP 400 与 100001；审计查询浅翻页使用 pageNum/pageSize 且偏移量不得超过 10000，超过时返回 HTTP 400 与 170002、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用 (operateTime,logId) 复合游标，响应包含 `nextCursor`（camelCase，Q-API-06 登记与接口设计规范 2.5 字面 next_cursor 的差异；偏移 >10000 不自动切换由 CR-20261231-002 覆盖 Q-API-06 原表述）与 `totalCapped`。
- 文档拆分与内部接口处理按 Q-API-01、Q-API-02：本模块关联接口项共 13 个，其中 9 个公开/接入接口项落入 OpenAPI，4 个内部应用接口仅在本表登记。验证码、登录、退出接口按契约路径关键字豁免幂等键并在 OpenAPI 声明 x-idempotent: false，不写入幂等记录；修改本人密码与安全策略保存需要 Idempotency-Key；GET /v1/auth/session 用于平台认证过滤器与业务项目后端解析认证上下文（业务项目可调用范围按 ADR-0008），其刷新最后活动时间 TTL 并节流写回 auth_session 的行为属于《接口设计规范》2.2“GET 不得产生副作用”的已知例外（依据 Q-API-07、TD-RBAC-001 §7 IF-AUTH-09 与 ADR-0003，仅影响会话活动时间与 TTL，不修改业务数据）。安全策略字段与 DB-RBAC-001 auth_security_policy.policy_key 映射：passwordMinLength=password_min_length、passwordMaxLength=password_max_length、passwordRequiredCategories=password_required_categories、passwordExpireDays=password_expire_days、sessionIdleMinutes=session_idle_minutes、sessionAbsoluteHours=session_absolute_hours、captchaExpireMinutes=captcha_expire_minutes、loginFailThreshold=login_fail_threshold、loginLockMinutes=login_lock_minutes。差异与约束登记（CR-20261231-001 上游同步）：①强制下线在同一 MySQL 本地事务内更新 auth_session 状态并写登录日志与操作审计，任一写入失败整体回滚并返回 HTTP 500 与 100500（强制下线不生效）；该口径已由 CR-20261231-001 对齐 ADR-0006 v1.3 §3/§5 与 TD-RBAC-001 v1.6 §7 IF-AUTH-05，采用 ADR-0003 §3 会话失效协议原子提交，消除单边日志与单方补偿需求；Redis 活跃索引仍在提交后按 ADR-0003 §3 清理、重试、告警与待补偿；②含密码字段的写接口客户端每次用户提交必须生成新的 Idempotency-Key，仅在网络失败重试相同请求体时复用原键；同键重放不再次修改密码，返回带 Idempotent-Replay: true 的首次响应（data 为 null），客户端必须检查 Idempotent-Replay 且不得据此认为新密码已生效；③服务端每次请求生成新的 captchaId，不按来源地址去重；同一 captchaId 仅可提交一次登录（无论成功或失败立即失效并删除），客户端可在有效期内持有同一 captchaId 用于一次登录提交；该口径已由 CR-20261231-001 同步至 TD-RBAC-001 v1.6 §7 IF-AUTH-01。CR-20261231-002 上游同步：幂等键空间按接口维度全局共享（interface_code + Idempotency-Key），请求指纹含认证用户标识摘要且不单独落列；同一接口同键跨用户复用按 409 与 100006 冲突拒绝且不重放他人响应（TD-RBAC-001 v1.7 与 DB-RBAC-001 v1.10 沿用该口径）。CR-20261231-003 上游同步（UIUX 筛选缺口整改）：API-RBAC-001-04（IF-AUTH-04）新增可选查询参数 `loginAccount`（登录账号包含筛选，针对原始登录账号应用层包含匹配，最大长度 64）与 `sourceIp`（来源地址精确筛选，最大长度 64，不校验 IPv4/IPv6 格式）；空串或纯空白视同未传（不筛选），超过最大长度返回 HTTP 400 与 100001；两参数可组合按 AND 生效，均未传时保持现有全量分页；响应 `total` 返回命中筛选条件的在线会话总数，响应字段与默认脱敏规则不变；排序（登录时间倒序、userId 升序）与分页 pageNum/pageSize（默认 1/20、最大 200、偏移量≤10000）规则不变，偏移量超限仍返回 400/100001；参数非法按 100001 处理，不新增错误码；该变更为同版本向后兼容扩展（新增可选查询参数，符合《接口设计规范》6.2），TD-RBAC-001 v1.7 核对无需修改，DB-RBAC-001 v1.10 已同步（在线会话来自 Redis 活跃索引，无需表结构变更；v1.10 沿用 v1.9 表/字段/索引设计）。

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

#### CaptchaResponse

图形验证码响应

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| captchaId | string | 否 | 是 | 图形验证码标识，一次性使用，登录时回传 |
| imageBase64 | string | 否 | 是 | PNG 图形验证码图片的 Base64 内容，不带 data URI 前缀 |
| expireSeconds | integer | 否 | 是 | 验证码有效秒数（captchaExpireMinutes 乘以 60） |

#### LoginRequest

登录请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| loginAccount | string | 否 | 是 | 登录账号 |
| password | string | 否 | 是 | 登录密码（仅当次校验使用，不写入日志、审计与幂等快照） |
| captchaId | string | 否 | 否 | IF-AUTH-01 返回的图形验证码标识；未提交、为空或不匹配时由业务校验返回 110001 |
| captchaCode | string | 否 | 否 | 用户输入的图形验证码文本；未提交、为空、不匹配或重复使用时由业务校验返回 110001 |

#### LoginUser

当前登录用户摘要

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | string | 否 | 是 | 用户标识 |
| loginAccount | string | 否 | 是 | 登录账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***） |
| realName | string | 否 | 是 | 姓名（姓名默认脱敏：保留姓氏（首字符），其余字符替换为 *，如 张*） |
| deptId | string | 否 | 是 | 归属部门标识 |

#### LoginResponse

登录成功响应；token 不进入日志和幂等快照

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| token | string | 否 | 是 | 高熵随机不透明会话令牌；仅本次响应返回，客户端仅存内存并放入 Authorization 请求头，不写入 URL、日志或浏览器持久存储 |
| expiresAt | string | 否 | 是 | 会话绝对失效时间（ISO 8601 带 +08:00 偏移） |
| passwordChangeRequired | boolean | 否 | 是 | 是否须先修改密码（首次登录或管理员重置密码后为 true） |
| passwordExpired | boolean | 否 | 是 | 密码是否已过期 |
| user | LoginUser | 否 | 是 |  |

#### OnlineSessionItem

在线会话列表项

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | string | 否 | 是 | 在线用户标识 |
| loginAccount | string | 否 | 是 | 在线用户登录账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***） |
| loginTime | string | 否 | 是 | 登录成功时间 |
| lastActiveTime | string | 否 | 是 | 最后活动时间 |
| sourceIp | string | 否 | 是 | 登录来源地址 |

#### OnlineSessionPage

在线会话分页响应

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| total | integer | 否 | 是 | 命中筛选条件的在线会话总数（未传筛选参数时为全部在线会话总数） |
| list | array<OnlineSessionItem> | 否 | 是 | 在线会话列表，无数据为空数组 |

#### ForceLogoutRequest

强制下线请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | string | 否 | 是 | 被强制下线的目标用户标识 |

#### ForceLogoutResult

强制下线结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | string | 否 | 是 | 被强制下线的目标用户标识 |
| invalidatedSessionCount | integer | 否 | 是 | 本次标记失效的会话数量 |

#### SecurityPolicy

安全策略参数与集合版本

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| passwordMinLength | integer | 否 | 是 | 密码最小长度 |
| passwordMaxLength | integer | 否 | 是 | 密码最大长度（须不小于 passwordMinLength） |
| passwordRequiredCategories | integer | 否 | 是 | 必需字符类别数（大写字母、小写字母、数字、特殊字符） |
| passwordExpireDays | integer | 否 | 是 | 密码有效期（天） |
| sessionIdleMinutes | integer | 否 | 是 | 会话空闲有效期（分钟） |
| sessionAbsoluteHours | integer | 否 | 是 | 会话绝对有效期（小时） |
| captchaExpireMinutes | integer | 否 | 是 | 图形验证码有效期（分钟） |
| loginFailThreshold | integer | 否 | 是 | 连续登录失败锁定阈值（次） |
| loginLockMinutes | integer | 否 | 是 | 登录锁定时长（分钟） |
| version | integer | 否 | 是 | 安全策略集合乐观锁版本号（与 9 项策略行 version 一致）；未保存过为 0，每次保存成功后加 1 |

#### UpdateSecurityPolicyRequest

安全策略保存请求（全量 9 项参数加版本号；范围与交叉校验由业务执行并返回 110013）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| passwordMinLength | integer | 否 | 是 | 密码最小长度，合法范围 6 至 20 字符；越界或最小长度大于最大长度返回 110013 |
| passwordMaxLength | integer | 否 | 是 | 密码最大长度，合法范围 8 至 32 字符且不小于 passwordMinLength；越界返回 110013 |
| passwordRequiredCategories | integer | 否 | 是 | 必需字符类别数，合法范围 2 至 4；越界返回 110013 |
| passwordExpireDays | integer | 否 | 是 | 密码有效期（天），合法范围 1 至 365；越界返回 110013 |
| sessionIdleMinutes | integer | 否 | 是 | 会话空闲有效期（分钟），合法范围 5 至 120；越界返回 110013 |
| sessionAbsoluteHours | integer | 否 | 是 | 会话绝对有效期（小时），合法范围 1 至 24；越界返回 110013 |
| captchaExpireMinutes | integer | 否 | 是 | 图形验证码有效期（分钟），合法范围 1 至 10；越界返回 110013 |
| loginFailThreshold | integer | 否 | 是 | 连续登录失败锁定阈值（次），合法范围 3 至 10；越界返回 110013 |
| loginLockMinutes | integer | 否 | 是 | 登录锁定时长（分钟），合法范围 1 至 60；越界返回 110013 |
| version | integer | 否 | 是 | 安全策略集合乐观锁版本号 |

#### ChangePasswordRequest

修改本人密码请求；幂等请求指纹排除三个密码字段

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| oldPassword | string | 否 | 是 | 原密码 |
| newPassword | string | 否 | 是 | 新密码（按当前安全策略校验长度与字符类别） |
| confirmPassword | string | 否 | 是 | 确认新密码（必须与 newPassword 相同） |

#### SessionContext

当前会话认证上下文

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| userId | string | 否 | 是 | 当前用户标识 |
| loginAccount | string | 否 | 是 | 当前登录账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***） |
| realName | string | 否 | 是 | 当前用户姓名（姓名默认脱敏：保留姓氏（首字符），其余字符替换为 *，如 张*） |
| deptId | string | 否 | 是 | 当前用户归属部门标识 |
| passwordChangeRequired | boolean | 否 | 是 | 是否须先修改密码 |
| passwordExpired | boolean | 否 | 是 | 密码是否已过期 |

### 2.3 接口明细

所有接口均可携带可选请求头 `X-Trace-Id`（见 §1 契约约定）；下表请求参数仅列业务参数、路径参数与版本参数。

#### API-RBAC-001-01 生成一次性图形验证码

- 接口项：IF-AUTH-01；方法与路径：`POST /v1/auth/captcha`；operationId：`createCaptcha`
- 权限：公开
- 幂等：豁免幂等键（路径包含契约豁免关键字 captcha；响应为一次性验证码图片与标识，不可重放缓存）
- 请求参数：无
- 请求体：无
- 响应 data：`CaptchaResponse`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110005（429 请求过于频繁，请稍后重试）
- 行为说明：按来源地址限流 30 次/分钟并限制单实例生成并发上限 20；服务端每次请求生成新的 captchaId 与图形验证码图片，不按来源地址去重；同一 captchaId 仅可提交一次登录（无论成功或失败立即失效并删除）；客户端可在有效期内持有同一 captchaId 用于一次登录提交，共享同一来源地址的多个登录者各自获得独立 captchaId 且互不消费（TD-RBAC-001 v1.7 §7 IF-AUTH-01 已明确该口径为客户端持有未过期 captchaId 用于一次登录提交，服务端不按来源去重）；Redis 不可用时失败关闭返回 100007；成功返回一次性验证码标识与 PNG Base64 图片，TTL 为当前安全策略 captchaExpireMinutes。

#### API-RBAC-001-02 登录认证

- 接口项：IF-AUTH-02；方法与路径：`POST /v1/auth/login`；operationId：`login`
- 权限：公开
- 幂等：豁免幂等键（路径包含契约豁免关键字 login；登录为一次性认证动作，不重放首次响应）
- 请求参数：无
- 请求体：`LoginRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`LoginResponse`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110001（400 验证码无效或已过期）、110002（401 账号或密码错误）、110003（401 账号已停用）、110004（401 账号已锁定，剩余 {remainingMinutes} 分钟）、110005（429 请求过于频繁，请稍后重试）
- 行为说明：依次执行频率限制、验证码校验、账号存在且启用、锁定状态与密码匹配校验；密码到期或需强制改密时仍登录成功并在响应 flags 中返回 passwordExpired 或 passwordChangeRequired；失败响应不返回令牌与用户数据。

#### API-RBAC-001-03 退出登录

- 接口项：IF-AUTH-03；方法与路径：`POST /v1/auth/logout`；operationId：`logout`
- 权限：仅登录（无固定权限标识）
- 幂等：豁免幂等键（路径包含契约豁免关键字 logout；退出为会话状态迁移，原会话失效后重复调用返回 401）
- 请求参数：无
- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）
- 行为说明：在单一 MySQL 本地事务将当前会话状态更新为 LOGOUT 并写退出登录日志；事务提交后清理 Redis 活跃索引，失败按 ADR-0003 重试、告警与待补偿，不阻断退出成功响应。

#### API-RBAC-001-04 在线会话列表查询

- 接口项：IF-AUTH-04；方法与路径：`GET /v1/auth/online-sessions`；operationId：`listOnlineSessions`
- 权限：sys:session:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| loginAccount | query | string | 否 | 登录账号包含筛选：针对原始登录账号（脱敏前）应用层包含匹配；最大长度 64；未传、空串或纯空白视同未传（不筛选）；超过 64 返回 HTTP 400 与 100001 |
| sourceIp | query | string | 否 | 来源地址精确筛选；最大长度 64；未传、空串或纯空白视同未传（不筛选）；不校验 IPv4/IPv6 格式（按字符串精确匹配）；超过 64 返回 HTTP 400 与 100001 |
| pageNum | query | integer | 否 | 页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001 |
| pageSize | query | integer | 否 | 每页条数，默认 20，最大 200 |

- 请求体：无
- 响应 data：`OnlineSessionPage`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：以 Redis 活跃会话索引返回在线用户账号、登录时间、最后活动时间与来源地址，按登录时间倒序、userId 升序稳定排序；Redis 不可用时失败关闭。支持 loginAccount（原始登录账号包含匹配，最大长度 64）与 sourceIp（来源地址精确匹配，最大长度 64，不校验 IPv4/IPv6 格式）可选筛选，空串或纯空白视同未传，参数同时传入按 AND 组合，均未传时保持全量分页；超过最大长度返回 HTTP 400 与 100001；响应 total 为命中筛选条件的在线会话总数（在筛选后、分页前统计）；筛选不改变响应字段与默认脱敏规则；pageNum/pageSize 默认 1/20、最大 200，偏移量 (pageNum-1)*pageSize 超过 10000 返回 HTTP 400 与 100001。

#### API-RBAC-001-05 按用户强制下线

- 接口项：IF-AUTH-05；方法与路径：`POST /v1/auth/force-offline`；operationId：`forceOfflineUser`
- 权限：sys:session:force-logout
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：userId；首次响应快照白名单：userId、invalidatedSessionCount；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：`ForceLogoutRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`ForceLogoutResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：使目标用户全部在线会话立即失效：同一 MySQL 本地事务更新 auth_session 状态并写登录日志与操作审计，任一写入失败整体回滚并返回 HTTP 500 与 100500（强制下线不生效），提交后按 ADR-0003 清理 Redis 活跃索引并重试、告警与待补偿。

#### API-RBAC-001-06 查询安全策略

- 接口项：IF-AUTH-06；方法与路径：`GET /v1/auth/security-policy`；operationId：`getSecurityPolicy`
- 权限：sys:security-policy:view
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：`SecurityPolicy`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：返回 9 项安全策略当前值；未保存的策略项按系统默认值返回，version 为策略集合乐观锁版本（未保存过为 0）。

#### API-RBAC-001-07 修改安全策略

- 接口项：IF-AUTH-07；方法与路径：`PUT /v1/auth/security-policy`；operationId：`updateSecurityPolicy`
- 权限：sys:security-policy:update
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：passwordMinLength、passwordMaxLength、passwordRequiredCategories、passwordExpireDays、sessionIdleMinutes、sessionAbsoluteHours、captchaExpireMinutes、loginFailThreshold、loginLockMinutes、version；首次响应快照白名单：passwordMinLength、passwordMaxLength、passwordRequiredCategories、passwordExpireDays、sessionIdleMinutes、sessionAbsoluteHours、captchaExpireMinutes、loginFailThreshold、loginLockMinutes、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：`UpdateSecurityPolicyRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`SecurityPolicy`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、110013（400 安全策略参数不合法）
- 行为说明：全量保存 9 项策略并按 version 乐观锁校验；非法参数返回 110013 且保持原值；保存成功后立即对新登录、新改密与新设置密码生效并记录变更前后值审计。

#### API-RBAC-001-08 修改本人密码

- 接口项：IF-AUTH-08；方法与路径：`POST /v1/auth/password/change`；operationId：`changeOwnPassword`
- 权限：仅登录（无固定权限标识）
- 幂等：必须提供 Idempotency-Key；幂等请求指纹白名单为空（oldPassword、newPassword、confirmPassword 全部排除，密码值不写入幂等记录与响应快照）；客户端每次用户提交改密必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键重放不再次修改密码并返回带 Idempotent-Replay: true 的首次响应（data 为 null）
- 幂等指纹白名单：无（密码字段全部排除，同键不同密码按同参重放首次响应）；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，oldPassword、newPassword、confirmPassword 等密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应；客户端每次用户提交改密必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键重放不再次改密并返回带 Idempotent-Replay: true 的首次响应，客户端不得将重放视为新密码已生效
- 请求参数：无
- 请求体：`ChangePasswordRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110008（400 密码长度不满足要求）、110009（400 密码长度超出上限）、110010（400 密码字符类别数量不足）、110011（400 原密码不正确）、110012（400 两次输入的新密码不一致）
- 行为说明：校验原密码、两次新密码一致性与密码复杂度后保存新密码；保持当前会话有效并失效该用户其他在线会话；记录操作审计且不记录任何密码值；强制改密与密码过期状态下允许调用；同键重放不再次改密，客户端不得将重放视为新密码已生效。

#### API-RBAC-001-09 会话校验与认证上下文解析

- 接口项：IF-AUTH-09；方法与路径：`GET /v1/auth/session`；operationId：`getSessionContext`
- 权限：仅登录（无固定权限标识）
- 幂等：GET 查询接口不要求幂等键；按令牌摘要校验并刷新最后活动时间 TTL（节流写回 auth_session）
- 请求参数：无
- 请求体：无
- 响应 data：`SessionContext`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）
- 行为说明：校验 Authorization 中的不透明令牌摘要、Redis 活跃会话索引与空闲/绝对有效期，并复核 auth_session 为 ACTIVE 且未过期、用户存在且启用；返回当前用户身份与强制改密/密码过期标记；未登录、过期、失效或 Redis 不可用拒绝。密码过期或强制改密状态下仍允许调用本接口获取标记，便于跳转改密页面；业务受保护操作仍按 110006/110007 拒绝。本接口按令牌摘要刷新最后活动时间 TTL 并按不超过 60 秒节流写回 auth_session，属于《接口设计规范》2.2“GET 不得产生副作用”的已知例外（依据 Q-API-07、TD-RBAC-001 §7 IF-AUTH-09、ADR-0003），不修改业务数据。

## 3. 消息契约

不涉及消息队列与异步消息契约：TD-RBAC-001 §7 明确 MSG 不涉及，§5.3 规定模块间交互均为同进程同步调用；本版不定义消息主题、消息头、分区键或死信队列。跨模块能力通过 TD §7 登记的公开应用接口（IF）同步调用，外部接入通过本文档与同目录 OpenAPI 契约的 HTTPS REST 接口完成。依据：TD-RBAC-001 §4.3、§5.3、§7。

## 4. 契约文件

契约文件为与本文件同目录的 `rbac-api-001-auth-revised-v2.openapi.yaml`，OpenAPI 版本 3.1.0，paths、HTTP 方法、operationId、请求参数、请求体、响应结构、响应头与错误码枚举与本文档 §1 接口总览及 §2 接口详情一致；安全方案统一为 bearerAuth（不透明令牌），公开接口显式 `security: []`，失败的幂等请求以 409 与 100005/100006 返回，重放成功返回首次状态码与响应体并带 `Idempotent-Replay: true`。

覆盖范围：OpenAPI 仅包含本模块 9 个公开/接入 HTTP 接口项；4 个内部应用接口（IF-AUTH-10、IF-AUTH-11、IF-AUTH-12、IF-AUTH-13）按 Q-API-02 仅在 §1 内部应用接口登记表登记，不创建 HTTP 路径。CR-20261231-003 仅调整 API-RBAC-001-04 的查询参数定义（新增 loginAccount、sourceIp 可选参数），不新增/删除接口项。

校验命令：`node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/design/rbac/rbac-api-001-auth-revised-v2.md --openapi docs/design/rbac/rbac-api-001-auth-revised-v2.openapi.yaml`。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草（G2 API 与 OpenAPI 3.1 契约：覆盖 MOD-AUTH 的 13 个接口项，其中公开/接入 HTTP 接口 9 个、内部应用接口 4 个；落盘 grilling 决策 Q-API-01 至 Q-API-08 相关约定） |
| v1.1 | 2026-12-31 | Agent（用户确认） | CR-20261231-003（UIUX 在线会话筛选缺口整改）：API-RBAC-001-04（IF-AUTH-04）新增可选查询参数 loginAccount（登录账号包含筛选，≤64）与 sourceIp（来源地址精确筛选，≤64，不校验 IP 格式），空串/纯空白视同未传，可组合按 AND，响应 total 为命中筛选条件总数；路径、响应结构、权限与错误码不变；同步 OpenAPI 1.1.0 与 DB-RBAC-001 v1.9 引用；原 v1.0 归档 docs/.archive/20261231/docs/design/rbac/rbac-api-001-auth.md |
| v1.2 | 2027-01-01 | Agent（用户确认） | CR-20270101-001：仅将依据中的 DB-RBAC-001 引用同步为 v1.10，绑定契约文件更新为 rbac-api-001-auth-revised-v2.openapi.yaml（OpenAPI info.version 1.2.0）；接口路径、请求响应、权限、错误码与幂等语义不变；原文档与 OpenAPI 原样归档 docs/.archive/20270101/docs/design/rbac/rbac-api-001-auth-revised.md 与 docs/.archive/20270101/docs/design/rbac/rbac-api-001-auth-revised.openapi.yaml |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| API-RBAC-001-01 | v1.1 | 沿用 | API-RBAC-001-01 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-001-02 | v1.1 | 沿用 | API-RBAC-001-02 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-001-03 | v1.1 | 沿用 | API-RBAC-001-03 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-001-04 | v1.1 | 沿用 | API-RBAC-001-04 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-001-05 | v1.1 | 沿用 | API-RBAC-001-05 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-001-06 | v1.1 | 沿用 | API-RBAC-001-06 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-001-07 | v1.1 | 沿用 | API-RBAC-001-07 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-001-08 | v1.1 | 沿用 | API-RBAC-001-08 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-001-09 | v1.1 | 沿用 | API-RBAC-001-09 | 接口定义沿用 v1.1，未变更 |
