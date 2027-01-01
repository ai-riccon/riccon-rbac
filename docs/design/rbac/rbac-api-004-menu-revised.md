---
code: API-RBAC-004
template_version: v4.0
version: v1.1
title: 菜单与权限项接口文档
关联接口项: IF-MENU-01、IF-MENU-02、IF-MENU-03、IF-MENU-04、IF-MENU-05、IF-MENU-06
所属技术方案: TD-RBAC-001
原文档版本: v1.0
变更来源: CR-20270101-001
替代文档: docs/.archive/20270101/docs/design/rbac/rbac-api-004-menu.md
---

# 菜单与权限项接口文档

> 本文档由 Agent 生成，依据：TD-RBAC-001 §7（IF-MENU-01 至 IF-MENU-06）、§5.2、§8；FEAT-MENU-01；MOD-MENU 第 6、7、10 节；ADR-0005、ADR-0006；DB-RBAC-001（v1.10）menu_node、role_menu 定义；2026-12-30 API 设计 grilling 记录（Q-API-01 至 Q-API-08）。本文档覆盖 MOD-MENU 的 HTTP 接口契约与同目录 OpenAPI 3.1 文件，遵守统一响应信封、六位整数错误码、camelCase 字段命名与幂等契约；不重写需求规则或数据库表结构。本版（v1.1，CR-20270101-001）仅同步 DB-RBAC-001 v1.10 引用与绑定 OpenAPI 文件名/版本，接口契约语义不变。

## 1. 接口总览

<!-- table:api-overview -->

| 接口编号 | 接口项编号 | 方法 | 路径 | operationId | 用途 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| API-RBAC-004-01 | IF-MENU-01 | GET | /v1/menus | getMenuTree | 菜单树查询 | 设计中 |
| API-RBAC-004-02 | IF-MENU-02 | POST | /v1/menus | createMenu | 新增菜单节点 | 设计中 |
| API-RBAC-004-03 | IF-MENU-03 | PUT | /v1/menus/{menuId} | updateMenu | 编辑菜单节点 | 设计中 |
| API-RBAC-004-04 | IF-MENU-04 | PUT | /v1/menus/{menuId}/status | updateMenuStatus | 启用或停用菜单节点 | 设计中 |
| API-RBAC-004-05 | IF-MENU-05 | DELETE | /v1/menus/{menuId} | deleteMenu | 删除菜单节点 | 设计中 |

契约文件绑定表：

| 文件 | 说明 |
| --- | --- |
| rbac-api-004-menu-revised.openapi.yaml | 与本文档同目录的 OpenAPI 3.1 契约文件（openapi: 3.1.0），覆盖本模块公开 HTTP 接口 |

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
| 140001 | 权限标识必填（菜单或按钮节点未填写权限标识） | 400 |
| 140002 | 权限标识已存在（权限标识与未删除菜单/按钮节点重复（含停用节点）） | 409 |
| 140003 | 同级名称已存在（同一上级下节点名称重复） | 409 |
| 140004 | 显示顺序必须为正整数（显示顺序不是正整数） | 400 |
| 140005 | 上级节点不存在（指定的上级菜单节点不存在或已删除） | 400 |
| 140006 | 按钮上级必须为菜单（按钮节点的上级不是菜单类型） | 400 |
| 140007 | 节点类型与上级层级不匹配（目录或菜单的上级类型不符合层级约束） | 400 |
| 140008 | 节点类型不可修改（编辑菜单节点尝试修改节点类型） | 400 |
| 140009 | 不可移动到自身或下级节点（调整上级导致移动到自身或下级节点） | 400 |
| 140010 | 存在子节点，不可删除（删除仍有子节点的菜单节点被拒） | 409 |
| 140011 | 按钮不可包含子节点（在按钮节点下新增或移动子节点） | 400 |
| 140012 | 目录不得设置权限标识（目录节点传入了非空权限标识） | 400 |

权限标识与访问控制登记表：

| 权限标识 | 访问级别 | 适用接口 | 说明 |
| --- | --- | --- | --- |
| sys:menu:create | 权限标识校验 | API-RBAC-004-02 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:menu:delete | 权限标识校验 | API-RBAC-004-05 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:menu:list | 权限标识校验 | API-RBAC-004-01 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:menu:status | 权限标识校验 | API-RBAC-004-03（请求 enableStatus 与当前状态不同时）、API-RBAC-004-04 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:menu:update | 权限标识校验 | API-RBAC-004-03 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |

内部应用接口登记表（进程内公开应用接口，不暴露 HTTP 与 OpenAPI 路径；不要求幂等键与 HTTP 信封）：

| 接口项编号 | 提供方 | 调用方 | 能力边界与数据语义 |
| --- | --- | --- | --- |
| IF-MENU-06 | MOD-MENU | MOD-ROLE | 进程内公开应用接口：判定节点自身及全部上级启用状态，返回可分配或生效的菜单与按钮权限项集合 |

契约约定与差异登记：

- 统一响应信封固定四字段：`code`（integer，成功 0，失败为六位整数错误码）、`message`（string）、`data`（object 或 null，失败时为 null）、`traceId`（string，与响应头 X-Trace-Id 一致）；禁止 `trace_id`、`requestId`、`x-request-id` 别名。
- 请求与响应字段、查询参数统一 camelCase；资源标识符统一为十进制数字字符串（正向标识匹配 `^[1-9][0-9]*$`，哨兵 0 匹配 `^(0|[1-9][0-9]*)$`）；时间使用带时区偏移的 ISO 8601 格式（业务时区 UTC+8）；状态与类型枚举使用大写字符串编码。
- 除公开接口外均需在请求头传递 `Authorization: Bearer` 不透明令牌；令牌不得放入 URL、查询参数或请求体；可选请求头 `X-Trace-Id` 与响应头 `X-Trace-Id`、响应体 `traceId` 指向同一链路追踪标识。
- 跨域请求仅允许已登记接入方来源（CORS 来源白名单，禁止通配来源），底座业务项目接入接口仅对企业内网开放并维护来源地址白名单与接入方清单（ADR-0008）；调用方身份只取自认证上下文令牌，不接受用户标识参数替代认证。
- 非豁免写接口必须提供请求头 `Idempotency-Key`（8 至 64 字符）；幂等键空间按接口维度全局共享（`interface_code` + `Idempotency-Key`，不按用户隔离），同一接口同一幂等键至多一条幂等记录；请求指纹以认证用户标识与 §2.3 接口明细及 OpenAPI 扩展中逐接口列出的业务字段白名单共同计算服务端受控密钥 HMAC-SHA-256（认证用户标识仅进入摘要，不单独落列、不保存明文；排除全部密码、验证码、令牌、密钥及未列入白名单的个人敏感字段；未列入白名单的字段差异不参与同键异参判定，仍按同键重放首次响应）；同一接口同一幂等键跨用户复用必然指纹不一致，返回 409 与 100006 冲突拒绝且不重放他人响应；同一用户同键同参重放首次 HTTP 状态码与响应体并返回响应头 `Idempotent-Replay: true`，同键异参返回 409 与 100006，并发处理冲突返回 409 与 100005；首次响应快照仅保存逐接口列出的非敏感白名单字段；豁免接口不写入幂等记录；幂等记录保留 24 小时。
- 修改主数据的编辑、状态、分配、数据范围与删除操作携带 `version`（integer）乐观锁：PUT/POST 请求体字段或 DELETE 查询参数；版本不一致返回 409 与 100005；状态类接口目标状态与当前状态相同时不改变数据并返回当前 version，发生状态变化时 version 加 1；user_account.version 为用户模块对外乐观锁版本（新增初始为 0，编辑、启停、删除、重置密码等成功写操作递增 1）。分页接口使用 `pageNum`（默认 1）与 `pageSize`（默认 20、最大 200），响应 data 包含 `total` 与 `list`；非审计列表偏移量 (pageNum-1)*pageSize 不得超过 10000，超限返回 HTTP 400 与 100001；审计查询浅翻页使用 pageNum/pageSize 且偏移量不得超过 10000，超过时返回 HTTP 400 与 170002、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用 (operateTime,logId) 复合游标，响应包含 `nextCursor`（camelCase，Q-API-06 登记与接口设计规范 2.5 字面 next_cursor 的差异；偏移 >10000 不自动切换由 CR-20261231-002 覆盖 Q-API-06 原表述）与 `totalCapped`。
- 文档拆分与内部接口处理按 Q-API-01、Q-API-02：本模块关联接口项共 6 个，其中 5 个公开/接入接口项落入 OpenAPI，1 个内部应用接口仅在本表登记。菜单树为层级全量返回（按 DB-RBAC-001 §1.2 对《MySQL 数据库设计规范》8.5 的边界说明，节点规模不超过 5,000，不按分页列表处理）；删除菜单节点通过 version 查询参数携带乐观锁版本；enableStatus 对应 DB-RBAC-001 数字编码 1/2，menuType 的 DIRECTORY/MENU/BUTTON 依次对应数字编码 1 至 3。差异与约束登记（CR-20261231-002 上游同步）：parentId="0" 为虚拟根级（menu_node 不存在 id=0），004-02/004-03 在 parentId="0" 时跳过上级存在性 140005 与 140011，按根级处理层级（目录/菜单允许、按钮返回 140006）；删除菜单清理角色授权时同事务递增受影响角色（去重）role_info.version；幂等键空间按接口维度全局共享，请求指纹含认证用户标识摘要，跨用户同键按 409/100006 冲突拒绝不重放。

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

#### MenuTreeNode

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menuId | string | 否 | 是 | 菜单节点标识 |
| parentId | string | 否 | 是 | 上级节点标识，根级为 0 |
| menuName | string | 否 | 是 | 节点名称 |
| menuType | string(DIRECTORY/MENU/BUTTON) | 否 | 是 | 节点类型：DIRECTORY 目录、MENU 菜单、BUTTON 按钮 |
| permissionCode | string\|null | 是 | 是 | 权限标识（模块:资源:操作）；目录为 null，菜单与按钮必填 |
| displayOrder | integer | 否 | 是 | 同级显示顺序，正整数 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 节点状态 |
| version | integer | 否 | 是 | 乐观锁版本号 |
| createTime | string | 否 | 是 | 创建时间 |
| children | array<MenuTreeNode> | 否 | 是 | 子节点列表，无子节点为空数组 |

#### MenuTreeResult

菜单树查询结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menus | array<MenuTreeNode> | 否 | 是 | 菜单树根节点列表；空树为空数组 |

#### CreateMenuRequest

新增菜单节点请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| parentId | string | 否 | 是 | 上级节点标识，根级传 0（虚拟根级，不存在 id=0 的 menu_node 行；parentId="0" 跳过上级存在性校验与 140011，按根级处理；按钮不可位于根级） |
| menuName | string | 否 | 是 | 节点名称，同一上级下唯一 |
| menuType | string(DIRECTORY/MENU/BUTTON) | 否 | 是 | 节点类型：DIRECTORY 目录、MENU 菜单、BUTTON 按钮 |
| permissionCode | string\|null | 是 | 否 | 权限标识（模块:资源:操作）；菜单与按钮必填且全局唯一，目录必须为 null 或省略 |
| displayOrder | integer | 否 | 是 | 同级显示顺序，正整数；0 或负数由业务校验返回 140004 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 否 | 节点状态；缺省为 ENABLED |

#### UpdateMenuRequest

编辑菜单节点请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| parentId | string | 否 | 是 | 上级节点标识，根级为 0（虚拟根级，不存在 id=0 的 menu_node 行；parentId="0" 跳过上级存在性校验与 140011，移回根级时目录/菜单允许、按钮返回 140006） |
| menuName | string | 否 | 是 | 节点名称，同一上级下唯一 |
| menuType | string(DIRECTORY/MENU/BUTTON) | 否 | 是 | 节点类型；只读：传入值且与当前类型不一致时返回 140008 |
| permissionCode | string\|null | 是 | 是 | 权限标识；菜单与按钮必填且全局唯一，目录必须为 null |
| displayOrder | integer | 否 | 是 | 同级显示顺序，正整数；0 或负数由业务校验返回 140004 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 节点状态；与当前状态不同时除 sys:menu:update 外还须具备 sys:menu:status |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前节点 version |

#### UpdateMenuStatusRequest

菜单节点启停请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 目标节点状态 |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前节点 version |

#### MenuIdVersion

菜单节点新增/编辑结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menuId | string | 否 | 是 | 菜单节点标识 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### MenuStatusResult

菜单节点启停结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menuId | string | 否 | 是 | 菜单节点标识 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 更新后的节点状态 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### DeleteMenuResult

删除菜单节点结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| affectedRoleCount | integer | 否 | 是 | 因删除节点被清理授权的角色数量（去重） |

### 2.3 接口明细

所有接口均可携带可选请求头 `X-Trace-Id`（见 §1 契约约定）；下表请求参数仅列业务参数、路径参数与版本参数。

#### API-RBAC-004-01 菜单树查询

- 接口项：IF-MENU-01；方法与路径：`GET /v1/menus`；operationId：`getMenuTree`
- 权限：sys:menu:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：`MenuTreeResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：一次加载全部未删除节点并按层级构树；同级按 displayOrder 升序、createTime 升序、menuId 升序；空树返回 menus 为空数组。

#### API-RBAC-004-02 新增菜单节点

- 接口项：IF-MENU-02；方法与路径：`POST /v1/menus`；operationId：`createMenu`
- 权限：sys:menu:create
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：parentId、menuName、menuType、permissionCode、displayOrder、enableStatus；首次响应快照白名单：menuId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：`CreateMenuRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`MenuIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、140001（400 权限标识必填）、140002（409 权限标识已存在）、140003（409 同级名称已存在）、140004（400 显示顺序必须为正整数）、140005（400 上级节点不存在）、140006（400 按钮上级必须为菜单）、140007（400 节点类型与上级层级不匹配）、140011（400 按钮不可包含子节点）、140012（400 目录不得设置权限标识）
- 行为说明：校验顺序固定：parentId="0" 表示虚拟根级，跳过上级节点存在性查询（不触发 140005）与目标上级 BUTTON 校验（不触发 140011），按根级处理层级（目录/菜单允许，按钮位于根级返回 140006）；parentId 非 "0" 时：上级节点存在性（不存在返回 140005）→ 目标上级节点为 BUTTON 时优先返回 140011（按钮不可包含子节点，优先于 140006/140007）→ 类型与上级层级约束（按钮上级必须为菜单 140006；目录上级为目录、菜单上级为目录或根 140007）→ 权限标识（菜单与按钮必填 140001；目录不得设置 140012；全局唯一且停用节点同样占用 140002）→ 同级名称唯一（140003）→ 显示顺序正整数（140004）；成功审计与业务同事务。

#### API-RBAC-004-03 编辑菜单节点

- 接口项：IF-MENU-03；方法与路径：`PUT /v1/menus/{menuId}`；operationId：`updateMenu`
- 权限：sys:menu:update（enableStatus 与当前状态不同时同时校验 sys:menu:status）
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：menuId(path)、parentId、menuName、menuType、permissionCode、displayOrder、enableStatus、version；首次响应快照白名单：menuId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menuId | path | string（十进制数字标识） | 是 | 菜单节点标识 |

- 请求体：`UpdateMenuRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`MenuIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、140001（400 权限标识必填）、140002（409 权限标识已存在）、140003（409 同级名称已存在）、140004（400 显示顺序必须为正整数）、140005（400 上级节点不存在）、140006（400 按钮上级必须为菜单）、140007（400 节点类型与上级层级不匹配）、140008（400 节点类型不可修改）、140009（400 不可移动到自身或下级节点）、140011（400 按钮不可包含子节点）、140012（400 目录不得设置权限标识）
- 行为说明：校验顺序固定：节点存在（100004）→ 节点类型不可修改（140008）→ parentId 非 "0" 且目标上级为自身或下级节点返回 140009 → parentId="0" 表示虚拟根级，跳过上级节点存在性（不触发 140005）与目标上级 BUTTON 校验（不触发 140011），按根级处理层级（目录/菜单移回根级允许，按钮位于根级返回 140006）；parentId 非 "0" 时：上级节点存在性（140005）→ 目标上级节点为 BUTTON 时优先返回 140011（按钮不可包含子节点，优先于 140006/140007）→ 类型与层级约束（140006/140007）→ 权限标识（140001/140012/140002）→ 同级名称唯一（140003）→ 显示顺序正整数（140004）；请求 enableStatus 与当前状态不同时除 sys:menu:update 外还须具备 sys:menu:status（否则返回 403 与 100003）；记录变更前后值审计。

#### API-RBAC-004-04 启用或停用菜单节点

- 接口项：IF-MENU-04；方法与路径：`PUT /v1/menus/{menuId}/status`；operationId：`updateMenuStatus`
- 权限：sys:menu:status
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：menuId(path)、enableStatus、version；首次响应快照白名单：menuId、enableStatus、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menuId | path | string（十进制数字标识） | 是 | 菜单节点标识 |

- 请求体：`UpdateMenuStatusRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`MenuStatusResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：停用使节点自身及全部下级不生效；重新启用后自身及下级中状态为启用的节点恢复生效；记录状态变更审计。

#### API-RBAC-004-05 删除菜单节点

- 接口项：IF-MENU-05；方法与路径：`DELETE /v1/menus/{menuId}`；operationId：`deleteMenu`
- 权限：sys:menu:delete
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：menuId(path)、version；首次响应快照白名单：affectedRoleCount；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menuId | path | string（十进制数字标识） | 是 | 菜单节点标识 |
| version | query | integer | 是 | 乐观锁版本号，必须等于当前资源 version |

- 请求体：无
- 响应 data：`DeleteMenuResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、140010（409 存在子节点，不可删除）
- 行为说明：存在子节点不可删除（140010）；删除菜单或按钮时经 IF-ROLE-15 同步清理全部角色授权，在同一事务内将受影响角色（去重）的 role_info.version 各加 1，并在同事务逻辑删除节点，返回受影响角色数并记录审计。

## 3. 消息契约

不涉及消息队列与异步消息契约：TD-RBAC-001 §7 明确 MSG 不涉及，§5.3 规定模块间交互均为同进程同步调用；本版不定义消息主题、消息头、分区键或死信队列。跨模块能力通过 TD §7 登记的公开应用接口（IF）同步调用，外部接入通过本文档与同目录 OpenAPI 契约的 HTTPS REST 接口完成。依据：TD-RBAC-001 §4.3、§5.3、§7。

## 4. 契约文件

契约文件为与本文件同目录的 `rbac-api-004-menu-revised.openapi.yaml`，OpenAPI 版本 3.1.0，paths、HTTP 方法、operationId、请求参数、请求体、响应结构、响应头与错误码枚举与本文档 §1 接口总览及 §2 接口详情一致；安全方案统一为 bearerAuth（不透明令牌），公开接口显式 `security: []`，失败的幂等请求以 409 与 100005/100006 返回，重放成功返回首次状态码与响应体并带 `Idempotent-Replay: true`。

覆盖范围：OpenAPI 仅包含本模块 5 个公开/接入 HTTP 接口项；1 个内部应用接口（IF-MENU-06）按 Q-API-02 仅在 §1 内部应用接口登记表登记，不创建 HTTP 路径。

校验命令：`node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/design/rbac/rbac-api-004-menu-revised.md --openapi docs/design/rbac/rbac-api-004-menu-revised.openapi.yaml`。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草（G2 API 与 OpenAPI 3.1 契约：覆盖 MOD-MENU 的 6 个接口项，其中公开/接入 HTTP 接口 5 个、内部应用接口 1 个；落盘 grilling 决策 Q-API-01 至 Q-API-08 相关约定） |
| v1.1 | 2027-01-01 | Agent（用户确认） | CR-20270101-001：仅将依据中的 DB-RBAC-001 引用同步为 v1.10，绑定契约文件更新为 rbac-api-004-menu-revised.openapi.yaml（OpenAPI info.version 1.1.0）；接口路径、请求响应、权限、错误码与幂等语义不变；原文档与 OpenAPI 原样归档 docs/.archive/20270101/docs/design/rbac/rbac-api-004-menu.md 与 docs/.archive/20270101/docs/design/rbac/rbac-api-004-menu.openapi.yaml |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| API-RBAC-004-01 | v1.0 | 沿用 | API-RBAC-004-01 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-004-02 | v1.0 | 沿用 | API-RBAC-004-02 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-004-03 | v1.0 | 沿用 | API-RBAC-004-03 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-004-04 | v1.0 | 沿用 | API-RBAC-004-04 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-004-05 | v1.0 | 沿用 | API-RBAC-004-05 | 接口定义沿用 v1.0，未变更 |
