---
code: API-RBAC-006
template_version: v4.0
version: v1.2
title: 系统配置接口文档
关联接口项: IF-CONFIG-01、IF-CONFIG-02、IF-CONFIG-03、IF-CONFIG-04、IF-CONFIG-05、IF-CONFIG-06、IF-CONFIG-07、IF-CONFIG-08、IF-CONFIG-09、IF-CONFIG-10、IF-CONFIG-11、IF-CONFIG-12、IF-CONFIG-13、IF-CONFIG-14、IF-CONFIG-15、IF-CONFIG-16、IF-CONFIG-17
所属技术方案: TD-RBAC-001
原文档版本: v1.1
变更来源: CR-20270101-001
替代文档: docs/.archive/20270101/docs/design/rbac/rbac-api-006-config-revised.md
---

# 系统配置接口文档

> 本文档由 Agent 生成，依据：TD-RBAC-001 v1.7 §7（IF-CONFIG-01 至 IF-CONFIG-17）、§4.6、§5.2、§8；FEAT-CONFIG-01、FEAT-CONFIG-02；MOD-CONFIG 第 6、7、10 节；ADR-0005、ADR-0006、ADR-0008；DB-RBAC-001（v1.10）config_dict_type、config_dict_item、config_param 定义；2026-12-30 API 设计 grilling 记录（Q-API-01 至 Q-API-08）；2026-12-31 UIUX 筛选缺口整改 grilling 记录（.sdlc/grilling/2026-12-31-rbac-uiux-design.json Q-UIUX-04/09/10 与 .sdlc/grilling/2026-12-31-rbac-api-filter-params-remediation.json）；变更申请 CR-20261231-003（原 v1.0 归档 `docs/.archive/20261231/docs/design/rbac/rbac-api-006-config.md`）。本文档覆盖 MOD-CONFIG 的 HTTP 接口契约与同目录 OpenAPI 3.1 文件，遵守统一响应信封、六位整数错误码、camelCase 字段命名与幂等契约；不重写需求规则或数据库表结构。v1.1 仅对 API-RBAC-006-06 新增可选查询参数（向后兼容），不改变接口路径、响应结构、权限标识与错误码。本版（v1.2，CR-20270101-001）仅同步 DB-RBAC-001 v1.10 引用与绑定 OpenAPI 文件名/版本，接口契约语义不变。

## 1. 接口总览

<!-- table:api-overview -->

| 接口编号 | 接口项编号 | 方法 | 路径 | operationId | 用途 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| API-RBAC-006-01 | IF-CONFIG-01 | GET | /v1/dict-types | listDictTypes | 字典类型列表分页查询 | 设计中 |
| API-RBAC-006-02 | IF-CONFIG-02 | GET | /v1/dict-types/{dictTypeId} | getDictTypeDetail | 字典类型详情查询 | 设计中 |
| API-RBAC-006-03 | IF-CONFIG-03 | POST | /v1/dict-types | createDictType | 新增字典类型 | 设计中 |
| API-RBAC-006-04 | IF-CONFIG-04 | PUT | /v1/dict-types/{dictTypeId} | updateDictType | 编辑字典类型 | 设计中 |
| API-RBAC-006-05 | IF-CONFIG-05 | DELETE | /v1/dict-types/{dictTypeId} | deleteDictType | 删除字典类型 | 设计中 |
| API-RBAC-006-06 | IF-CONFIG-06 | GET | /v1/dict-types/{dictTypeId}/items | listDictItems | 字典项列表查询 | 设计中 |
| API-RBAC-006-07 | IF-CONFIG-07 | POST | /v1/dict-types/{dictTypeId}/items | createDictItem | 新增字典项 | 设计中 |
| API-RBAC-006-08 | IF-CONFIG-08 | PUT | /v1/dict-items/{dictItemId} | updateDictItem | 编辑字典项 | 设计中 |
| API-RBAC-006-09 | IF-CONFIG-09 | DELETE | /v1/dict-items/{dictItemId} | deleteDictItem | 删除字典项 | 设计中 |
| API-RBAC-006-10 | IF-CONFIG-10 | GET | /v1/dictionaries/{dictTypeCode}/items | getEnabledDictItems | 按字典类型编码获取启用字典项 | 设计中 |
| API-RBAC-006-11 | IF-CONFIG-11 | GET | /v1/params | listParams | 参数列表分页查询 | 设计中 |
| API-RBAC-006-12 | IF-CONFIG-12 | GET | /v1/params/{paramId} | getParamDetail | 参数详情查询 | 设计中 |
| API-RBAC-006-13 | IF-CONFIG-13 | POST | /v1/params | createParam | 新增参数 | 设计中 |
| API-RBAC-006-14 | IF-CONFIG-14 | PUT | /v1/params/{paramId} | updateParam | 编辑参数 | 设计中 |
| API-RBAC-006-15 | IF-CONFIG-15 | PUT | /v1/params/{paramId}/status | updateParamStatus | 参数启用或停用 | 设计中 |
| API-RBAC-006-16 | IF-CONFIG-16 | DELETE | /v1/params/{paramId} | deleteParam | 删除参数 | 设计中 |
| API-RBAC-006-17 | IF-CONFIG-17 | GET | /v1/params/by-code/{paramCode} | getParamByCode | 按参数编码读取参数值 | 设计中 |

契约文件绑定表：

| 文件 | 说明 |
| --- | --- |
| rbac-api-006-config-revised-v2.openapi.yaml | 与本文档同目录的 OpenAPI 3.1 契约文件（openapi: 3.1.0），覆盖本模块公开 HTTP 接口；info.version 1.2.0（1.1.0 起含 CR-20261231-003 可选筛选参数；1.2.0 按 CR-20270101-001 同步 DB-RBAC-001 v1.10 引用与文档路径） |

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
| 110006 | 密码已过期，请先修改密码（密码达到有效期，仅允许修改本人密码、退出登录与会话上下文查询） | 403 |
| 110007 | 须先修改密码（首次登录或管理员重置密码后尚未完成强制改密） | 403 |
| 160001 | 字典类型编码已存在（字典类型编码与未删除类型重复） | 409 |
| 160002 | 字典类型编码不可修改（编辑字典类型请求尝试变更编码） | 400 |
| 160003 | 字典项值已存在（同一字典类型下字典项值重复） | 409 |
| 160004 | 字典项值必填（字典项值为空） | 400 |
| 160005 | 标签必填（字典项标签为空） | 400 |
| 160006 | 显示顺序必须为正整数（字典项显示顺序不是正整数） | 400 |
| 160007 | 存在字典项，不可删除（删除仍有字典项的字典类型被拒） | 409 |
| 160008 | 状态取值非法（状态取值不在 ENABLED/DISABLED 内） | 400 |
| 160009 | 参数编码已存在（参数编码与未删除参数重复） | 409 |
| 160010 | 参数编码不可修改（编辑参数请求尝试变更编码） | 400 |
| 160011 | 参数名称必填（参数名称为空） | 400 |
| 160012 | 参数值必填（参数值为空） | 400 |
| 160013 | 参数已停用（按编码读取停用参数，不返回参数值） | 409 |
| 160014 | 名称必填（字典类型名称为空） | 400 |

权限标识与访问控制登记表：

| 权限标识 | 访问级别 | 适用接口 | 说明 |
| --- | --- | --- | --- |
| sys:dict:create | 权限标识校验 | API-RBAC-006-03、API-RBAC-006-07 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:dict:delete | 权限标识校验 | API-RBAC-006-05、API-RBAC-006-09 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:dict:list | 权限标识校验 | API-RBAC-006-01、API-RBAC-006-02、API-RBAC-006-06 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:dict:read | 权限标识校验 | API-RBAC-006-10 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:dict:update | 权限标识校验 | API-RBAC-006-04、API-RBAC-006-08 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:param:create | 权限标识校验 | API-RBAC-006-13 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:param:delete | 权限标识校验 | API-RBAC-006-16 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:param:list | 权限标识校验 | API-RBAC-006-11、API-RBAC-006-12 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:param:read | 权限标识校验 | API-RBAC-006-17 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:param:status | 权限标识校验 | API-RBAC-006-15 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:param:update | 权限标识校验 | API-RBAC-006-14 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |

契约约定与差异登记：

- 统一响应信封固定四字段：`code`（integer，成功 0，失败为六位整数错误码）、`message`（string）、`data`（object 或 null，失败时为 null）、`traceId`（string，与响应头 X-Trace-Id 一致）；禁止 `trace_id`、`requestId`、`x-request-id` 别名。
- 请求与响应字段、查询参数统一 camelCase；资源标识符统一为十进制数字字符串（正向标识匹配 `^[1-9][0-9]*$`，哨兵 0 匹配 `^(0|[1-9][0-9]*)$`）；时间使用带时区偏移的 ISO 8601 格式（业务时区 UTC+8）；状态与类型枚举使用大写字符串编码。
- 除公开接口外均需在请求头传递 `Authorization: Bearer` 不透明令牌；令牌不得放入 URL、查询参数或请求体；可选请求头 `X-Trace-Id` 与响应头 `X-Trace-Id`、响应体 `traceId` 指向同一链路追踪标识。
- 跨域请求仅允许已登记接入方来源（CORS 来源白名单，禁止通配来源），底座业务项目接入接口仅对企业内网开放并维护来源地址白名单与接入方清单（ADR-0008）；调用方身份只取自认证上下文令牌，不接受用户标识参数替代认证。
- 非豁免写接口必须提供请求头 `Idempotency-Key`（8 至 64 字符）；幂等键空间按接口维度全局共享（`interface_code` + `Idempotency-Key`，不按用户隔离），同一接口同一幂等键至多一条幂等记录；请求指纹以认证用户标识与 §2.3 接口明细及 OpenAPI 扩展中逐接口列出的业务字段白名单共同计算服务端受控密钥 HMAC-SHA-256（认证用户标识仅进入摘要，不单独落列、不保存明文；排除全部密码、验证码、令牌、密钥及未列入白名单的个人敏感字段；未列入白名单的字段差异不参与同键异参判定，仍按同键重放首次响应）；同一接口同一幂等键跨用户复用必然指纹不一致，返回 409 与 100006 冲突拒绝且不重放他人响应；同一用户同键同参重放首次 HTTP 状态码与响应体并返回响应头 `Idempotent-Replay: true`，同键异参返回 409 与 100006，并发处理冲突返回 409 与 100005；首次响应快照仅保存逐接口列出的非敏感白名单字段；豁免接口不写入幂等记录；幂等记录保留 24 小时。
- 修改主数据的编辑、状态、分配、数据范围与删除操作携带 `version`（integer）乐观锁：PUT/POST 请求体字段或 DELETE 查询参数；版本不一致返回 409 与 100005；状态类接口目标状态与当前状态相同时不改变数据并返回当前 version，发生状态变化时 version 加 1；user_account.version 为用户模块对外乐观锁版本（新增初始为 0，编辑、启停、删除、重置密码等成功写操作递增 1）。分页接口使用 `pageNum`（默认 1）与 `pageSize`（默认 20、最大 200），响应 data 包含 `total` 与 `list`；非审计列表偏移量 (pageNum-1)*pageSize 不得超过 10000，超限返回 HTTP 400 与 100001；审计查询浅翻页使用 pageNum/pageSize 且偏移量不得超过 10000，超过时返回 HTTP 400 与 170002、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用 (operateTime,logId) 复合游标，响应包含 `nextCursor`（camelCase，Q-API-06 登记与接口设计规范 2.5 字面 next_cursor 的差异；偏移 >10000 不自动切换由 CR-20261231-002 覆盖 Q-API-06 原表述）与 `totalCapped`。
- 文档拆分与内部接口处理按 Q-API-01、Q-API-02：本模块关联接口项共 17 个，其中 17 个公开/接入接口项落入 OpenAPI，0 个内部应用接口仅在本表登记。字典类型与参数编码创建后不可修改；字典与参数更新通过 version 乐观锁控制并发；按编码读取不缓存，状态变更后下一次读取即时反映；停用参数读取以 160013 业务错误返回且不返回值；enableStatus 枚举 ENABLED/DISABLED 对应 DB-RBAC-001 数字编码 1/2。CR-20261231-003 上游同步（UIUX 筛选缺口整改）：API-RBAC-006-06（IF-CONFIG-06）新增可选查询参数 `itemLabel`（字典项标签包含筛选，应用层包含匹配，最大长度 128）与 `itemValue`（字典项值精确筛选，最大长度 100）；空串或纯空白视同未传（不筛选），超过最大长度返回 HTTP 400 与 100001；两参数可组合按 AND 生效，均未传时保持现有全量分页；响应 `total` 返回命中筛选条件的字典项总数；排序（displayOrder 升序、dictItemId 升序）与分页 pageNum/pageSize（默认 1/20、最大 200、偏移量≤10000）规则不变，偏移量超限仍返回 400/100001；参数非法按 100001 处理，不新增错误码；该变更为同版本向后兼容扩展（新增可选查询参数，符合《接口设计规范》6.2），TD-RBAC-001 v1.7 核对无需修改，DB-RBAC-001 v1.10 已同步（§1.2/§1.4/§4.2 DQ-18/§6.2 应用层 itemLabel 包含匹配与 itemValue 精确谓词、筛选后 total；v1.10 沿用 v1.9 设计口径）。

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

#### DictTypeItem

字典类型项

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictTypeId | string | 否 | 是 | 字典类型标识 |
| dictCode | string | 否 | 是 | 字典类型编码，全局唯一且创建后不可修改 |
| dictName | string | 否 | 是 | 字典类型名称 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 状态 |
| remark | string | 否 | 是 | 备注 |
| version | integer | 否 | 是 | 乐观锁版本号 |

#### DictTypePage

字典类型分页响应

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| total | integer | 否 | 是 | 匹配字典类型总数 |
| list | array<DictTypeItem> | 否 | 是 | 当前页字典类型列表，无数据为空数组 |

#### CreateDictTypeRequest

新增字典类型请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictCode | string | 否 | 是 | 字典类型编码，全局唯一且创建后不可修改 |
| dictName | string | 否 | 是 | 字典类型名称，必填；空白返回 160014 |
| enableStatus | string | 否 | 否 | 状态：ENABLED 或 DISABLED；缺省为 ENABLED；非法值由业务校验返回 160008 |
| remark | string | 否 | 否 | 备注 |

#### UpdateDictTypeRequest

编辑字典类型请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictCode | string | 否 | 否 | 只读字段：传入值且与当前编码不一致时返回 160002；相同值忽略 |
| dictName | string | 否 | 是 | 字典类型名称，必填；空白返回 160014 |
| enableStatus | string | 否 | 是 | 状态：ENABLED 或 DISABLED；非法值由业务校验返回 160008 |
| remark | string | 否 | 否 | 备注 |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前字典类型 version |

#### DictTypeIdVersion

字典类型新增/编辑结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictTypeId | string | 否 | 是 | 字典类型标识 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### DictItemItem

字典项

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictItemId | string | 否 | 是 | 字典项标识 |
| dictTypeId | string | 否 | 是 | 所属字典类型标识 |
| itemValue | string | 否 | 是 | 字典项值 |
| itemLabel | string | 否 | 是 | 字典项标签 |
| displayOrder | integer | 否 | 是 | 显示顺序，正整数 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 状态 |
| version | integer | 否 | 是 | 乐观锁版本号 |

#### DictItemPage

字典项分页响应（含全部状态）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| total | integer | 否 | 是 | 命中筛选条件的字典项总数（未传筛选参数时为该字典类型下全部状态字典项总数） |
| list | array<DictItemItem> | 否 | 是 | 按 displayOrder 升序、dictItemId 升序排列的字典项列表，无数据为空数组 |

#### CreateDictItemRequest

新增字典项请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| itemValue | string | 否 | 是 | 字典项值，同一字典类型下唯一且必填；空白返回 160004 |
| itemLabel | string | 否 | 是 | 字典项标签，必填；空白返回 160005 |
| displayOrder | integer | 否 | 是 | 显示顺序，正整数；0 或负数由业务校验返回 160006 |
| enableStatus | string | 否 | 否 | 状态：ENABLED 或 DISABLED；缺省为 ENABLED；非法值由业务校验返回 160008 |

#### UpdateDictItemRequest

编辑字典项请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| itemValue | string | 否 | 是 | 字典项值，同一字典类型下唯一且必填；空白返回 160004 |
| itemLabel | string | 否 | 是 | 字典项标签，必填；空白返回 160005 |
| displayOrder | integer | 否 | 是 | 显示顺序，正整数；0 或负数由业务校验返回 160006 |
| enableStatus | string | 否 | 是 | 状态：ENABLED 或 DISABLED；非法值由业务校验返回 160008 |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前字典项 version |

#### DictItemIdVersion

字典项新增/编辑结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictItemId | string | 否 | 是 | 字典项标识 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### EnabledDictItem

启用字典项

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| itemValue | string | 否 | 是 | 字典项值 |
| itemLabel | string | 否 | 是 | 字典项标签 |
| displayOrder | integer | 否 | 是 | 显示顺序 |

#### EnabledDictItemPage

按字典类型编码读取启用字典项响应

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| total | integer | 否 | 是 | 启用字典项总数 |
| list | array<EnabledDictItem> | 否 | 是 | 启用字典项列表；类型停用或不存在时为空数组 |

#### ParamItem

参数项

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramId | string | 否 | 是 | 参数标识 |
| paramCode | string | 否 | 是 | 参数编码，全局唯一且创建后不可修改 |
| paramName | string | 否 | 是 | 参数名称 |
| paramValue | string | 否 | 是 | 参数值 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 状态 |
| remark | string | 否 | 是 | 备注 |
| version | integer | 否 | 是 | 乐观锁版本号 |

#### ParamPage

参数分页响应

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| total | integer | 否 | 是 | 匹配参数总数 |
| list | array<ParamItem> | 否 | 是 | 当前页参数列表，无数据为空数组 |

#### CreateParamRequest

新增参数请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramCode | string | 否 | 是 | 参数编码，全局唯一且创建后不可修改 |
| paramName | string | 否 | 是 | 参数名称，必填；空白返回 160011 |
| paramValue | string | 否 | 是 | 参数值，必填；空白返回 160012 |
| enableStatus | string | 否 | 否 | 状态：ENABLED 或 DISABLED；缺省为 ENABLED；非法值由业务校验返回 160008 |
| remark | string | 否 | 否 | 备注 |

#### UpdateParamRequest

编辑参数请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramCode | string | 否 | 否 | 只读字段：传入值且与当前编码不一致时返回 160010；相同值忽略 |
| paramName | string | 否 | 是 | 参数名称，必填；空白返回 160011 |
| paramValue | string | 否 | 是 | 参数值，必填；空白返回 160012 |
| remark | string | 否 | 否 | 备注 |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前参数 version |

#### UpdateParamStatusRequest

参数启用/停用请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| enableStatus | string | 否 | 是 | 目标参数状态：ENABLED 或 DISABLED；非法值由业务校验返回 160008 |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前参数 version |

#### ParamIdVersion

参数新增/编辑结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramId | string | 否 | 是 | 参数标识 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### ParamStatusResult

参数启停结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramId | string | 否 | 是 | 参数标识 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 更新后的参数状态 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### ParamValueResult

按参数编码读取结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramCode | string | 否 | 是 | 参数编码 |
| paramName | string | 否 | 是 | 参数名称 |
| paramValue | string | 否 | 是 | 参数值（仅启用参数返回） |

### 2.3 接口明细

所有接口均可携带可选请求头 `X-Trace-Id`（见 §1 契约约定）；下表请求参数仅列业务参数、路径参数与版本参数。

#### API-RBAC-006-01 字典类型列表分页查询

- 接口项：IF-CONFIG-01；方法与路径：`GET /v1/dict-types`；operationId：`listDictTypes`
- 权限：sys:dict:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictName | query | string | 否 | 字典类型名称精确筛选 |
| dictCode | query | string | 否 | 字典类型编码精确筛选 |
| enableStatus | query | string（ENABLED/DISABLED） | 否 | 状态精确筛选 |
| pageNum | query | integer | 否 | 页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001 |
| pageSize | query | integer | 否 | 每页条数，默认 20，最大 200 |

- 请求体：无
- 响应 data：`DictTypePage`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按 createTime 降序、dictTypeId 降序稳定分页；返回编码、名称、状态与备注。

#### API-RBAC-006-02 字典类型详情查询

- 接口项：IF-CONFIG-02；方法与路径：`GET /v1/dict-types/{dictTypeId}`；operationId：`getDictTypeDetail`
- 权限：sys:dict:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictTypeId | path | string（十进制数字标识） | 是 | 字典类型标识 |

- 请求体：无
- 响应 data：`DictTypeItem`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：返回字典类型编码、名称、状态、备注与版本号。

#### API-RBAC-006-03 新增字典类型

- 接口项：IF-CONFIG-03；方法与路径：`POST /v1/dict-types`；operationId：`createDictType`
- 权限：sys:dict:create
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictCode、dictName、enableStatus、remark；首次响应快照白名单：dictTypeId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：`CreateDictTypeRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`DictTypeIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160001（409 字典类型编码已存在）、160008（400 状态取值非法）、160014（400 名称必填）
- 行为说明：校验编码全局唯一且不可修改、名称必填、状态取值合法；未指定状态默认启用；记录新增审计。

#### API-RBAC-006-04 编辑字典类型

- 接口项：IF-CONFIG-04；方法与路径：`PUT /v1/dict-types/{dictTypeId}`；operationId：`updateDictType`
- 权限：sys:dict:update
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictTypeId(path)、dictCode、dictName、enableStatus、remark、version；首次响应快照白名单：dictTypeId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictTypeId | path | string（十进制数字标识） | 是 | 字典类型标识 |

- 请求体：`UpdateDictTypeRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`DictTypeIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160002（400 字典类型编码不可修改）、160008（400 状态取值非法）、160014（400 名称必填）
- 行为说明：编码不可修改；更新名称、状态与备注；校验版本与状态取值；记录变更前后值审计。

#### API-RBAC-006-05 删除字典类型

- 接口项：IF-CONFIG-05；方法与路径：`DELETE /v1/dict-types/{dictTypeId}`；operationId：`deleteDictType`
- 权限：sys:dict:delete
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictTypeId(path)、version；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictTypeId | path | string（十进制数字标识） | 是 | 字典类型标识 |
| version | query | integer | 是 | 乐观锁版本号，必须等于当前资源 version |

- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160007（409 存在字典项，不可删除）
- 行为说明：存在字典项拒绝删除（160007）；无字典项成功逻辑删除并记录删除操作审计。

#### API-RBAC-006-06 字典项列表查询

- 接口项：IF-CONFIG-06；方法与路径：`GET /v1/dict-types/{dictTypeId}/items`；operationId：`listDictItems`
- 权限：sys:dict:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictTypeId | path | string（十进制数字标识） | 是 | 字典类型标识 |
| itemLabel | query | string | 否 | 字典项标签包含筛选（应用层包含匹配）；最大长度 128；未传、空串或纯空白视同未传（不筛选）；超过 128 返回 HTTP 400 与 100001 |
| itemValue | query | string | 否 | 字典项值精确筛选；最大长度 100；未传、空串或纯空白视同未传（不筛选）；超过 100 返回 HTTP 400 与 100001 |
| pageNum | query | integer | 否 | 页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001 |
| pageSize | query | integer | 否 | 每页条数，默认 20，最大 200 |

- 请求体：无
- 响应 data：`DictItemPage`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：返回指定字典类型下全部状态字典项，按 displayOrder 升序、dictItemId 升序分页。支持 itemLabel（标签包含匹配，最大长度 128）与 itemValue（字典项值精确匹配，最大长度 100）可选筛选，空串或纯空白视同未传，参数同时传入按 AND 组合，均未传时保持全量分页；超过最大长度返回 HTTP 400 与 100001；响应 total 为命中筛选条件的字典项总数（在筛选后、分页前统计）；字典类型不存在返回 404/100004；pageNum/pageSize 默认 1/20、最大 200，偏移量 (pageNum-1)*pageSize 超过 10000 返回 HTTP 400 与 100001。

#### API-RBAC-006-07 新增字典项

- 接口项：IF-CONFIG-07；方法与路径：`POST /v1/dict-types/{dictTypeId}/items`；operationId：`createDictItem`
- 权限：sys:dict:create
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictTypeId(path)、itemValue、itemLabel、displayOrder、enableStatus；首次响应快照白名单：dictItemId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictTypeId | path | string（十进制数字标识） | 是 | 字典类型标识 |

- 请求体：`CreateDictItemRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`DictItemIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160003（409 字典项值已存在）、160004（400 字典项值必填）、160005（400 标签必填）、160006（400 显示顺序必须为正整数）、160008（400 状态取值非法）
- 行为说明：同类型下字典项值唯一、值与标签必填、显示顺序正整数、状态合法（缺省启用）；记录新增审计。

#### API-RBAC-006-08 编辑字典项

- 接口项：IF-CONFIG-08；方法与路径：`PUT /v1/dict-items/{dictItemId}`；operationId：`updateDictItem`
- 权限：sys:dict:update
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictItemId(path)、itemValue、itemLabel、displayOrder、enableStatus、version；首次响应快照白名单：dictItemId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictItemId | path | string（十进制数字标识） | 是 | 字典项标识 |

- 请求体：`UpdateDictItemRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`DictItemIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160003（409 字典项值已存在）、160004（400 字典项值必填）、160005（400 标签必填）、160006（400 显示顺序必须为正整数）、160008（400 状态取值非法）
- 行为说明：更新字典项值、标签、显示顺序与状态；校验同类型值唯一、必填与正整数；记录变更前后值审计。

#### API-RBAC-006-09 删除字典项

- 接口项：IF-CONFIG-09；方法与路径：`DELETE /v1/dict-items/{dictItemId}`；operationId：`deleteDictItem`
- 权限：sys:dict:delete
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictItemId(path)、version；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictItemId | path | string（十进制数字标识） | 是 | 字典项标识 |
| version | query | integer | 是 | 乐观锁版本号，必须等于当前资源 version |

- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：逻辑删除字典项并记录删除前值审计。

#### API-RBAC-006-10 按字典类型编码获取启用字典项

- 接口项：IF-CONFIG-10；方法与路径：`GET /v1/dictionaries/{dictTypeCode}/items`；operationId：`getEnabledDictItems`
- 权限：sys:dict:read
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dictTypeCode | path | string | 是 | 字典类型编码 |
| pageNum | query | integer | 否 | 页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001 |
| pageSize | query | integer | 否 | 每页条数，默认 20，最大 200 |

- 请求体：无
- 响应 data：`EnabledDictItemPage`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：仅返回启用字典类型下的启用字典项，按 displayOrder 升序、dictItemId 升序分页；字典类型停用或不存在时返回 total=0 与空列表；供管理端与业务项目使用（ADR-0008）。

#### API-RBAC-006-11 参数列表分页查询

- 接口项：IF-CONFIG-11；方法与路径：`GET /v1/params`；operationId：`listParams`
- 权限：sys:param:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramName | query | string | 否 | 参数名称精确筛选 |
| paramCode | query | string | 否 | 参数编码精确筛选 |
| enableStatus | query | string（ENABLED/DISABLED） | 否 | 状态精确筛选 |
| pageNum | query | integer | 否 | 页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001 |
| pageSize | query | integer | 否 | 每页条数，默认 20，最大 200 |

- 请求体：无
- 响应 data：`ParamPage`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按 createTime 降序、paramId 降序稳定分页；返回编码、名称、参数值、状态与备注。

#### API-RBAC-006-12 参数详情查询

- 接口项：IF-CONFIG-12；方法与路径：`GET /v1/params/{paramId}`；operationId：`getParamDetail`
- 权限：sys:param:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramId | path | string（十进制数字标识） | 是 | 参数标识 |

- 请求体：无
- 响应 data：`ParamItem`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：返回参数编码、名称、参数值、状态、备注与版本号。

#### API-RBAC-006-13 新增参数

- 接口项：IF-CONFIG-13；方法与路径：`POST /v1/params`；operationId：`createParam`
- 权限：sys:param:create
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：paramCode、paramName、paramValue、enableStatus、remark；首次响应快照白名单：paramId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：`CreateParamRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`ParamIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160008（400 状态取值非法）、160009（409 参数编码已存在）、160011（400 参数名称必填）、160012（400 参数值必填）
- 行为说明：校验编码全局唯一且不可修改、名称与参数值必填、状态合法（缺省启用）；记录新增审计。

#### API-RBAC-006-14 编辑参数

- 接口项：IF-CONFIG-14；方法与路径：`PUT /v1/params/{paramId}`；operationId：`updateParam`
- 权限：sys:param:update
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：paramId(path)、paramCode、paramName、paramValue、remark、version；首次响应快照白名单：paramId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramId | path | string（十进制数字标识） | 是 | 参数标识 |

- 请求体：`UpdateParamRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`ParamIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160010（400 参数编码不可修改）、160011（400 参数名称必填）、160012（400 参数值必填）
- 行为说明：编码不可修改；更新名称、参数值与备注；记录变更前后值审计；状态变更使用 IF-CONFIG-15。

#### API-RBAC-006-15 参数启用或停用

- 接口项：IF-CONFIG-15；方法与路径：`PUT /v1/params/{paramId}/status`；operationId：`updateParamStatus`
- 权限：sys:param:status
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：paramId(path)、enableStatus、version；首次响应快照白名单：paramId、enableStatus、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramId | path | string（十进制数字标识） | 是 | 参数标识 |

- 请求体：`UpdateParamStatusRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`ParamStatusResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160008（400 状态取值非法）
- 行为说明：停用后按编码读取返回 160013 且不返回参数值；启用后恢复读取；记录状态变更前后值审计。

#### API-RBAC-006-16 删除参数

- 接口项：IF-CONFIG-16；方法与路径：`DELETE /v1/params/{paramId}`；operationId：`deleteParam`
- 权限：sys:param:delete
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：paramId(path)、version；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramId | path | string（十进制数字标识） | 是 | 参数标识 |
| version | query | integer | 是 | 乐观锁版本号，必须等于当前资源 version |

- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：逻辑删除参数并记录删除前值审计；删除后按编码读取返回 100004。

#### API-RBAC-006-17 按参数编码读取参数值

- 接口项：IF-CONFIG-17；方法与路径：`GET /v1/params/by-code/{paramCode}`；operationId：`getParamByCode`
- 权限：sys:param:read
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| paramCode | path | string | 是 | 参数编码 |

- 请求体：无
- 响应 data：`ParamValueResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160013（409 参数已停用）
- 行为说明：启用参数返回参数值；停用参数返回 HTTP 409 与 160013（参数已停用）且不返回参数值；不存在返回 HTTP 404 与 100004；供管理端与业务项目使用（ADR-0008）。

## 3. 消息契约

不涉及消息队列与异步消息契约：TD-RBAC-001 §7 明确 MSG 不涉及，§5.3 规定模块间交互均为同进程同步调用；本版不定义消息主题、消息头、分区键或死信队列。跨模块能力通过 TD §7 登记的公开应用接口（IF）同步调用，外部接入通过本文档与同目录 OpenAPI 契约的 HTTPS REST 接口完成。依据：TD-RBAC-001 §4.3、§5.3、§7。

## 4. 契约文件

契约文件为与本文件同目录的 `rbac-api-006-config-revised-v2.openapi.yaml`，OpenAPI 版本 3.1.0，paths、HTTP 方法、operationId、请求参数、请求体、响应结构、响应头与错误码枚举与本文档 §1 接口总览及 §2 接口详情一致；安全方案统一为 bearerAuth（不透明令牌），公开接口显式 `security: []`，失败的幂等请求以 409 与 100005/100006 返回，重放成功返回首次状态码与响应体并带 `Idempotent-Replay: true`。

覆盖范围：OpenAPI 仅包含本模块 17 个公开/接入 HTTP 接口项；本模块无内部应用接口。CR-20261231-003 仅调整 API-RBAC-006-06 的查询参数定义（新增 itemLabel、itemValue 可选参数），不新增/删除接口项。

校验命令：`node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/design/rbac/rbac-api-006-config-revised-v2.md --openapi docs/design/rbac/rbac-api-006-config-revised-v2.openapi.yaml`。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草（G2 API 与 OpenAPI 3.1 契约：覆盖 MOD-CONFIG 的 17 个接口项，其中公开/接入 HTTP 接口 17 个、内部应用接口 0 个；落盘 grilling 决策 Q-API-01 至 Q-API-08 相关约定） |
| v1.1 | 2026-12-31 | Agent（用户确认） | CR-20261231-003（UIUX 字典项筛选缺口整改）：API-RBAC-006-06（IF-CONFIG-06）新增可选查询参数 itemLabel（字典项标签包含筛选，≤128）与 itemValue（字典项值精确筛选，≤100），空串/纯空白视同未传，可组合按 AND，响应 total 为命中筛选条件总数；路径、响应结构、权限与错误码不变；同步 OpenAPI 1.1.0 与 DB-RBAC-001 v1.9（DQ-18 应用层包含匹配/精确谓词/筛选后 total）；原 v1.0 归档 docs/.archive/20261231/docs/design/rbac/rbac-api-006-config.md |
| v1.2 | 2027-01-01 | Agent（用户确认） | CR-20270101-001：仅将依据中的 DB-RBAC-001 引用同步为 v1.10，绑定契约文件更新为 rbac-api-006-config-revised-v2.openapi.yaml（OpenAPI info.version 1.2.0）；接口路径、请求响应、权限、错误码与幂等语义不变；原文档与 OpenAPI 原样归档 docs/.archive/20270101/docs/design/rbac/rbac-api-006-config-revised.md 与 docs/.archive/20270101/docs/design/rbac/rbac-api-006-config-revised.openapi.yaml |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| API-RBAC-006-01 | v1.1 | 沿用 | API-RBAC-006-01 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-02 | v1.1 | 沿用 | API-RBAC-006-02 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-03 | v1.1 | 沿用 | API-RBAC-006-03 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-04 | v1.1 | 沿用 | API-RBAC-006-04 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-05 | v1.1 | 沿用 | API-RBAC-006-05 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-06 | v1.1 | 沿用 | API-RBAC-006-06 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-07 | v1.1 | 沿用 | API-RBAC-006-07 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-08 | v1.1 | 沿用 | API-RBAC-006-08 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-09 | v1.1 | 沿用 | API-RBAC-006-09 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-10 | v1.1 | 沿用 | API-RBAC-006-10 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-11 | v1.1 | 沿用 | API-RBAC-006-11 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-12 | v1.1 | 沿用 | API-RBAC-006-12 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-13 | v1.1 | 沿用 | API-RBAC-006-13 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-14 | v1.1 | 沿用 | API-RBAC-006-14 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-15 | v1.1 | 沿用 | API-RBAC-006-15 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-16 | v1.1 | 沿用 | API-RBAC-006-16 | 接口定义沿用 v1.1，未变更 |
| API-RBAC-006-17 | v1.1 | 沿用 | API-RBAC-006-17 | 接口定义沿用 v1.1，未变更 |
