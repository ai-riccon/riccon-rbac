---
code: API-RBAC-003
template_version: v4.0
version: v1.1
title: 角色与授权接口文档
关联接口项: IF-ROLE-01、IF-ROLE-02、IF-ROLE-03、IF-ROLE-04、IF-ROLE-05、IF-ROLE-06、IF-ROLE-07、IF-ROLE-08、IF-ROLE-09、IF-ROLE-10、IF-ROLE-11、IF-ROLE-12、IF-ROLE-13、IF-ROLE-14、IF-ROLE-15、IF-ROLE-16、IF-ROLE-17
所属技术方案: TD-RBAC-001
原文档版本: v1.0
变更来源: CR-20270101-001
替代文档: docs/.archive/20270101/docs/design/rbac/rbac-api-003-role.md
---

# 角色与授权接口文档

> 本文档由 Agent 生成，依据：TD-RBAC-001 §7（IF-ROLE-01 至 IF-ROLE-17）、§4.5、§4.6、§5.2、§8；FEAT-ROLE-01、FEAT-ROLE-02；MOD-ROLE 第 6、7、10 节；ADR-0005、ADR-0006、ADR-0008；DB-RBAC-001（v1.10）role_info、role_menu、role_data_scope_dept 定义；2026-12-30 API 设计 grilling 记录（Q-API-01 至 Q-API-08）。本文档覆盖 MOD-ROLE 的 HTTP 接口契约与同目录 OpenAPI 3.1 文件，遵守统一响应信封、六位整数错误码、camelCase 字段命名与幂等契约；不重写需求规则或数据库表结构。本版（v1.1，CR-20270101-001）仅同步 DB-RBAC-001 v1.10 引用与绑定 OpenAPI 文件名/版本，接口契约语义不变。

## 1. 接口总览

<!-- table:api-overview -->

| 接口编号 | 接口项编号 | 方法 | 路径 | operationId | 用途 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| API-RBAC-003-01 | IF-ROLE-01 | GET | /v1/roles | listRoles | 角色列表分页查询 | 设计中 |
| API-RBAC-003-02 | IF-ROLE-02 | GET | /v1/roles/{roleId} | getRoleDetail | 角色详情查询 | 设计中 |
| API-RBAC-003-03 | IF-ROLE-03 | POST | /v1/roles | createRole | 新增角色 | 设计中 |
| API-RBAC-003-04 | IF-ROLE-04 | PUT | /v1/roles/{roleId} | updateRole | 编辑角色 | 设计中 |
| API-RBAC-003-05 | IF-ROLE-05 | PUT | /v1/roles/{roleId}/menus | assignRoleMenus | 角色权限项分配或取消 | 设计中 |
| API-RBAC-003-06 | IF-ROLE-06 | PUT | /v1/roles/{roleId}/data-scope | updateRoleDataScope | 角色数据范围配置 | 设计中 |
| API-RBAC-003-07 | IF-ROLE-07 | PUT | /v1/roles/{roleId}/status | updateRoleStatus | 角色启用或停用 | 设计中 |
| API-RBAC-003-08 | IF-ROLE-08 | DELETE | /v1/roles/{roleId} | deleteRole | 删除角色 | 设计中 |
| API-RBAC-003-09 | IF-ROLE-09 | GET | /v1/authz/permissions | getCurrentPermissions | 当前用户权限标识集合查询 | 设计中 |
| API-RBAC-003-10 | IF-ROLE-10 | GET | /v1/authz/data-scope | getCurrentDataScope | 当前用户数据范围计算 | 设计中 |
| API-RBAC-003-11 | IF-ROLE-11 | GET | /v1/authz/data-scope/check | checkDataScope | 数据范围判定 | 设计中 |
| API-RBAC-003-12 | IF-ROLE-12 | GET | /v1/authz/permission-check | checkPermission | 服务端权限校验 | 设计中 |
| API-RBAC-003-13 | IF-ROLE-13 | GET | /v1/authz/menus | getCurrentMenus | 当前用户可见菜单与按钮树查询 | 设计中 |

契约文件绑定表：

| 文件 | 说明 |
| --- | --- |
| rbac-api-003-role-revised.openapi.yaml | 与本文档同目录的 OpenAPI 3.1 契约文件（openapi: 3.1.0），覆盖本模块公开 HTTP 接口 |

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
| 130001 | 角色名称已存在（角色名称与未删除角色重复） | 409 |
| 130002 | 角色编码已存在（角色编码与未删除角色重复） | 409 |
| 130003 | 角色编码不可修改（编辑角色请求尝试变更角色编码） | 400 |
| 130004 | 内置角色不可修改（编辑内置超级管理员角色被拒） | 409 |
| 130005 | 内置角色不可停用（停用内置超级管理员角色被拒） | 409 |
| 130006 | 内置角色不可删除（删除内置超级管理员角色被拒） | 409 |
| 130007 | 内置角色不可修改其权限项（修改内置超级管理员角色权限项被拒） | 409 |
| 130008 | 角色存在关联用户，不可删除（删除仍有用户关联的角色被拒） | 409 |
| 130009 | 仅可分配生效状态的权限项（分配了停用、非生效、不存在或目录（DIRECTORY）类型的节点；角色权限项仅接受菜单（MENU）或按钮（BUTTON）） | 400 |
| 130010 | 自定义数据范围至少选择一个部门（数据范围类型为 CUSTOM 但部门集合为空） | 400 |
| 130011 | 自定义数据范围部门不存在（自定义数据范围选择部门不存在或已删除） | 400 |
| 130012 | 数据范围类型不合法（数据范围类型不在 ALL/DEPT_AND_CHILDREN/DEPT/SELF/CUSTOM 内） | 400 |
| 130013 | 角色名称必填（角色名称为空） | 400 |
| 130014 | 角色编码必填（角色编码为空） | 400 |

权限标识与访问控制登记表：

| 权限标识 | 访问级别 | 适用接口 | 说明 |
| --- | --- | --- | --- |
| AUTHENTICATED | 仅登录 | API-RBAC-003-09、API-RBAC-003-10、API-RBAC-003-11、API-RBAC-003-12、API-RBAC-003-13 | 需要有效登录会话，不要求固定权限标识（本人能力或通用接入判定） |
| sys:role:assign-permissions | 权限标识校验 | API-RBAC-003-05 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:role:create | 权限标识校验 | API-RBAC-003-03 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:role:data-scope | 权限标识校验 | API-RBAC-003-06 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:role:delete | 权限标识校验 | API-RBAC-003-08 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:role:list | 权限标识校验 | API-RBAC-003-01、API-RBAC-003-02 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:role:status | 权限标识校验 | API-RBAC-003-07 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |
| sys:role:update | 权限标识校验 | API-RBAC-003-04 | 服务端按当前用户生效权限校验，无权限返回 403 与 100003 |

内部应用接口登记表（进程内公开应用接口，不暴露 HTTP 与 OpenAPI 路径；不要求幂等键与 HTTP 信封）：

| 接口项编号 | 提供方 | 调用方 | 能力边界与数据语义 |
| --- | --- | --- | --- |
| IF-ROLE-14 | MOD-ROLE | MOD-DEPT | 进程内公开应用接口：判断部门是否被角色自定义数据范围引用或返回引用角色数 |
| IF-ROLE-15 | MOD-ROLE | MOD-MENU | 进程内公开应用接口：菜单节点删除时清理全部角色对该节点的授权，返回受影响角色数，并在同一事务内将受影响角色（去重）的 role_info.version 各加 1 |
| IF-ROLE-16 | MOD-ROLE | MOD-USER | 进程内公开应用接口：角色存在性与启用状态校验（用户分配角色前置校验） |
| IF-ROLE-17 | MOD-ROLE | MOD-USER | 进程内公开应用接口：幂等创建或校验内置超级管理员角色及其固定属性 |

契约约定与差异登记：

- 统一响应信封固定四字段：`code`（integer，成功 0，失败为六位整数错误码）、`message`（string）、`data`（object 或 null，失败时为 null）、`traceId`（string，与响应头 X-Trace-Id 一致）；禁止 `trace_id`、`requestId`、`x-request-id` 别名。
- 请求与响应字段、查询参数统一 camelCase；资源标识符统一为十进制数字字符串（正向标识匹配 `^[1-9][0-9]*$`，哨兵 0 匹配 `^(0|[1-9][0-9]*)$`）；时间使用带时区偏移的 ISO 8601 格式（业务时区 UTC+8）；状态与类型枚举使用大写字符串编码。
- 除公开接口外均需在请求头传递 `Authorization: Bearer` 不透明令牌；令牌不得放入 URL、查询参数或请求体；可选请求头 `X-Trace-Id` 与响应头 `X-Trace-Id`、响应体 `traceId` 指向同一链路追踪标识。
- 跨域请求仅允许已登记接入方来源（CORS 来源白名单，禁止通配来源），底座业务项目接入接口仅对企业内网开放并维护来源地址白名单与接入方清单（ADR-0008）；调用方身份只取自认证上下文令牌，不接受用户标识参数替代认证。
- 非豁免写接口必须提供请求头 `Idempotency-Key`（8 至 64 字符）；幂等键空间按接口维度全局共享（`interface_code` + `Idempotency-Key`，不按用户隔离），同一接口同一幂等键至多一条幂等记录；请求指纹以认证用户标识与 §2.3 接口明细及 OpenAPI 扩展中逐接口列出的业务字段白名单共同计算服务端受控密钥 HMAC-SHA-256（认证用户标识仅进入摘要，不单独落列、不保存明文；排除全部密码、验证码、令牌、密钥及未列入白名单的个人敏感字段；未列入白名单的字段差异不参与同键异参判定，仍按同键重放首次响应）；同一接口同一幂等键跨用户复用必然指纹不一致，返回 409 与 100006 冲突拒绝且不重放他人响应；同一用户同键同参重放首次 HTTP 状态码与响应体并返回响应头 `Idempotent-Replay: true`，同键异参返回 409 与 100006，并发处理冲突返回 409 与 100005；首次响应快照仅保存逐接口列出的非敏感白名单字段；豁免接口不写入幂等记录；幂等记录保留 24 小时。
- 修改主数据的编辑、状态、分配、数据范围与删除操作携带 `version`（integer）乐观锁：PUT/POST 请求体字段或 DELETE 查询参数；版本不一致返回 409 与 100005；状态类接口目标状态与当前状态相同时不改变数据并返回当前 version，发生状态变化时 version 加 1；user_account.version 为用户模块对外乐观锁版本（新增初始为 0，编辑、启停、删除、重置密码等成功写操作递增 1）。分页接口使用 `pageNum`（默认 1）与 `pageSize`（默认 20、最大 200），响应 data 包含 `total` 与 `list`；非审计列表偏移量 (pageNum-1)*pageSize 不得超过 10000，超限返回 HTTP 400 与 100001；审计查询浅翻页使用 pageNum/pageSize 且偏移量不得超过 10000，超过时返回 HTTP 400 与 170002、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用 (operateTime,logId) 复合游标，响应包含 `nextCursor`（camelCase，Q-API-06 登记与接口设计规范 2.5 字面 next_cursor 的差异；偏移 >10000 不自动切换由 CR-20261231-002 覆盖 Q-API-06 原表述）与 `totalCapped`。
- 文档拆分与内部接口处理按 Q-API-01、Q-API-02：本模块关联接口项共 17 个，其中 13 个公开/接入接口项落入 OpenAPI，4 个内部应用接口仅在本表登记。当前用户权限集合、数据范围计算、数据范围判定、权限校验与可见菜单按钮树（IF-ROLE-09 至 IF-ROLE-13）仅要求有效登录会话，不设置固定权限标识；IF-ROLE-11 判定拒绝以 200 返回 allowed=false，IF-ROLE-12 权限拒绝返回 HTTP 403 与 100003；IF-ROLE-13 可见菜单与按钮树为显示控制树全量返回（同 IF-MENU-01 树边界说明，节点规模不超过 5,000，不按分页列表处理）；enableStatus 对应 DB-RBAC-001 数字编码 1/2，dataScopeType 的 ALL/DEPT_AND_CHILDREN/DEPT/SELF/CUSTOM 依次对应数字编码 1 至 5。差异与约束登记（CR-20261231-002 上游同步）：①role menuIds 仅接受 MENU/BUTTON 生效节点，DIRECTORY 节点按 130009 拒绝且不改授权；②非 CUSTOM 数据范围忽略并清空 customDeptIds，不写入 role_data_scope_dept 且响应固定空数组；③IF-ROLE-15 清理授权时同事务递增受影响角色 role_info.version；④幂等键空间按接口维度全局共享，请求指纹含认证用户标识摘要，跨用户同键按 409/100006 冲突拒绝不重放。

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

#### RoleItem

角色列表项

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | string | 否 | 是 | 角色标识 |
| roleName | string | 否 | 是 | 角色名称 |
| roleCode | string | 否 | 是 | 角色编码，创建后不可修改 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 角色状态 |
| dataScopeType | string(ALL/DEPT_AND_CHILDREN/DEPT/SELF/CUSTOM) | 否 | 是 | 数据范围类型：ALL 全部、DEPT_AND_CHILDREN 本部门及子部门、DEPT 本部门、SELF 仅本人、CUSTOM 自定义部门 |
| customDeptIds | array<string> | 否 | 是 | 数据范围为 CUSTOM 时选中的部门标识集合（去重，不含下级）；其他类型为空数组 |
| remark | string | 否 | 是 | 角色说明或备注 |
| isBuiltin | boolean | 否 | 是 | 是否内置超级管理员角色 |
| userCount | integer | 否 | 是 | 关联用户数 |
| version | integer | 否 | 是 | 乐观锁版本号 |

#### PermissionItem

角色已分配权限项

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menuId | string | 否 | 是 | 菜单或按钮权限项标识 |
| parentId | string | 否 | 是 | 上级节点标识，根级为 0 |
| menuName | string | 否 | 是 | 节点名称 |
| menuType | string(MENU/BUTTON) | 否 | 是 | 节点类型（角色仅可分配菜单或按钮，因此仅 MENU 或 BUTTON） |
| permissionCode | string | 否 | 是 | 权限标识（模块:资源:操作） |

#### RoleDetail

角色详情

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | string | 否 | 是 | 角色标识 |
| roleName | string | 否 | 是 | 角色名称 |
| roleCode | string | 否 | 是 | 角色编码，创建后不可修改 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 角色状态 |
| dataScopeType | string(ALL/DEPT_AND_CHILDREN/DEPT/SELF/CUSTOM) | 否 | 是 | 数据范围类型 |
| customDeptIds | array<string> | 否 | 是 | 数据范围为 CUSTOM 时选中的部门标识集合；其他类型为空数组 |
| remark | string | 否 | 是 | 角色说明或备注 |
| isBuiltin | boolean | 否 | 是 | 是否内置超级管理员角色 |
| userCount | integer | 否 | 是 | 关联用户数 |
| version | integer | 否 | 是 | 乐观锁版本号 |
| permissionItems | array<PermissionItem> | 否 | 是 | 角色已分配权限项列表，无分配为空数组 |

#### RolePage

角色分页响应

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| total | integer | 否 | 是 | 匹配角色总数 |
| list | array<RoleItem> | 否 | 是 | 当前页角色列表，无数据为空数组 |

#### CreateRoleRequest

新增角色请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleName | string | 否 | 是 | 角色名称，必填，未删除角色内唯一；空白返回 130013 |
| roleCode | string | 否 | 是 | 角色编码，必填，未删除角色内唯一且创建后不可修改；空白返回 130014 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 否 | 角色状态；缺省为 ENABLED |
| dataScopeType | string | 否 | 否 | 数据范围类型：ALL/DEPT_AND_CHILDREN/DEPT/SELF/CUSTOM；缺省为 SELF；非法值由业务校验返回 130012 |
| customDeptIds | array<string> | 否 | 否 | 自定义部门标识集合（数据范围配置集合，非逐项批量对象操作）；允许重复元素并由业务去重；dataScopeType 为 CUSTOM 时至少 1 个且部门必须存在；非 CUSTOM 类型时忽略 customDeptIds（即使显式传入非空数组也不写入 role_data_scope_dept，响应固定返回空数组）；上限 2,000 个（maxItems=2000，与部门容量基线一致） |
| remark | string | 否 | 否 | 角色说明或备注 |
| menuIds | array<string> | 否 | 否 | 初始分配的生效权限项标识列表，缺省为空数组；允许重复元素并由业务去重；上限 5,000 个（maxItems=5000，与菜单与按钮权限项容量基线一致）；仅接受类型为 MENU 或 BUTTON 的生效节点，存在停用、非生效、不存在或目录（DIRECTORY）类型节点返回 130009 且不创建角色 |

#### UpdateRoleRequest

编辑角色请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleName | string | 否 | 是 | 角色名称，必填，未删除角色内唯一；空白返回 130013 |
| roleCode | string | 否 | 否 | 只读字段：传入值且与当前角色编码不一致时返回 130003；相同值忽略 |
| remark | string | 否 | 否 | 角色说明或备注 |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前角色 version |

#### AssignRoleMenusRequest

角色权限项分配请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menuIds | array<string> | 否 | 是 | 角色权限项全量集合，允许重复元素并由业务去重；可为空数组表示清空；仅接受类型为 MENU 或 BUTTON 的生效节点；传入目录（DIRECTORY）类型节点、停用、非生效或不存在节点返回 130009 且不改变原授权；本字段为角色权限集合原子替换（非逐项批量对象操作，不返回逐项结果），上限 5,000 个（maxItems=5000，受权限项容量基线约束） |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前角色 version |

#### UpdateRoleDataScopeRequest

角色数据范围配置请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| dataScopeType | string | 否 | 是 | 数据范围类型：ALL/DEPT_AND_CHILDREN/DEPT/SELF/CUSTOM；非法值由业务校验返回 130012 |
| customDeptIds | array<string> | 否 | 否 | 自定义部门标识集合（数据范围配置集合，非逐项批量对象操作）；允许重复元素并由业务去重；dataScopeType 为 CUSTOM 时至少 1 个且部门必须存在；非 CUSTOM 类型时忽略 customDeptIds（即使显式传入非空数组也不写入 role_data_scope_dept，响应固定返回空数组）；上限 2,000 个（maxItems=2000，与部门容量基线一致） |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前角色 version |

#### UpdateRoleStatusRequest

角色启用/停用请求

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 目标角色状态 |
| version | integer | 否 | 是 | 乐观锁版本号，必须等于当前角色 version |

#### RoleIdVersion

角色新增/编辑/权限分配结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | string | 否 | 是 | 角色标识 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### RoleDataScopeResult

角色数据范围配置结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | string | 否 | 是 | 角色标识 |
| dataScopeType | string(ALL/DEPT_AND_CHILDREN/DEPT/SELF/CUSTOM) | 否 | 是 | 更新后的数据范围类型 |
| customDeptIds | array<string> | 否 | 是 | 更新后的自定义部门标识集合；dataScopeType 非 CUSTOM 时固定为空数组 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### RoleStatusResult

角色启停结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | string | 否 | 是 | 角色标识 |
| enableStatus | string(ENABLED/DISABLED) | 否 | 是 | 更新后的角色状态 |
| version | integer | 否 | 是 | 更新后的乐观锁版本号 |

#### CurrentPermissions

当前用户权限标识集合

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| permissionCodes | array<string> | 否 | 是 | 当前用户生效权限标识集合（去重）；无启用角色为空数组；内置超级管理员返回全部生效菜单与按钮权限标识 |

#### CurrentDataScope

当前用户合并后的数据范围（完整合并算法见 API-RBAC-003 §2.2）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| all | boolean | 否 | 是 | 数据范围是否为全部；为 true 时 includeSelf 固定为 true、deptIds 为空数组且对有效归属（ownerDeptId 与 ownerUserId 不同时为 0）判定一律允许 |
| includeSelf | boolean | 否 | 是 | 归属用户为当前用户的数据是否允许；all=true 时为 true；仅当存在启用角色范围为 SELF 且最终 deptIds 不含当前用户所属部门时为 true（SELF 与包含本人所属部门的部门范围合并时收敛为 deptIds，不应再置 true） |
| deptIds | array<string> | 否 | 是 | 允许的归属部门标识集合（ALL 以外各启用角色部门范围并集去重：DEPT_AND_CHILDREN 为用户所属部门及全部下级、DEPT 为用户所属部门、CUSTOM 为所选部门本身）；all=true 时为空数组 |

#### DataScopeCheckResult

数据范围判定结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| allowed | boolean | 否 | 是 | 判定结果：true 允许，false 拒绝 |

#### PermissionCheckResult

权限校验通过结果

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| permissionCode | string | 否 | 是 | 被校验的权限标识 |
| allowed | boolean | 否 | 是 | 校验结果；仅允许时返回 200，拒绝时返回 HTTP 403 与 100003 |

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

#### CurrentMenus

当前用户可见菜单与按钮树（含维持层级的生效祖先目录）

| 属性 | 类型 | 可空 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| menus | array<MenuTreeNode> | 否 | 是 | 当前用户可见且生效的菜单与按钮树；包含维持层级所需的全部生效祖先目录/菜单节点（目录 permissionCode 为 null 且权限集合不含目录）；无可见后代且无权限的空目录不返回；无可见节点为空数组 |

#### 数据范围合并与判定算法（IF-ROLE-10 与 IF-ROLE-11）

合并口径依据 PRD-100 GBR-03、MOD-ROLE BR-ROLE-01-09/01-10 与 FEAT-ROLE-02 AC-ROLE-02-09/11/12：启用角色数据范围取并集；SELF 与包含本人所属部门的部门范围合并时按上游正例收敛为本部门范围。

| 来源类型 | 对 all 的贡献 | 对 deptIds 的贡献 | 对 includeSelf 的贡献 |
| --- | --- | --- | --- |
| ALL 或内置超级管理员角色 | 任一存在即 all=true 并短路 | all=true 时固定为空数组 | all=true 时固定为 true |
| DEPT_AND_CHILDREN | 无 | 并入当前用户所属部门及其全部下级部门 ID（IF-DEPT-05 子树，去重） | 不单独贡献（所属部门已在 deptIds 中） |
| DEPT | 无 | 并入当前用户所属部门 ID | 不单独贡献（所属部门已在 deptIds 中） |
| CUSTOM | 无 | 并入所选部门 ID（仅所选部门本身，不含下级，去重） | 不单独贡献 |
| SELF | 无 | 无 | 若最终 deptIds 不含当前用户所属部门 ID 则置 true；若 deptIds 已含本人所属部门（如与 DEPT、DEPT_AND_CHILDREN 或含本人部门的 CUSTOM 合并）则为 false |
| 无启用角色（空范围） | false | 空数组 | false |

- 合并规则：先判 ALL/内置角色（结果固定为 all=true、includeSelf=true、deptIds=[]）；否则 deptIds 为全部启用角色的 DEPT_AND_CHILDREN、DEPT、CUSTOM 部门集合并集去重；includeSelf 仅当存在 SELF 角色且最终 deptIds 不含当前用户所属部门时为 true，否则为 false。SELF 与 DEPT 合并时 deptIds=[用户所属部门]、includeSelf=false（返回本部门范围，AC-ROLE-02-09）；SELF 单独存在时 deptIds=[]、includeSelf=true；SELF 与不含本人所属部门的 CUSTOM 合并时 deptIds=所选部门并集、includeSelf=true。
- 判定公式（ownerDeptId 与 ownerUserId 均为十进制字符串，0 为无归属哨兵）：① 若 ownerDeptId="0" 且 ownerUserId="0"，无论 all 取何值均返回 allowed=false；② 否则 allowed = all || (includeSelf && ownerUserId == 当前用户标识) || (ownerDeptId != "0" && deptIds 包含 ownerDeptId)；③ 任一项为 true 即 allowed=true，否则 allowed=false。
- 结果可重复：相同启用角色与部门树输入得到相同 (all, includeSelf, deptIds) 与 allowed 结果，不依赖请求参数中的用户标识（当前用户身份只取自认证上下文）。

### 2.3 接口明细

所有接口均可携带可选请求头 `X-Trace-Id`（见 §1 契约约定）；下表请求参数仅列业务参数、路径参数与版本参数。

#### API-RBAC-003-01 角色列表分页查询

- 接口项：IF-ROLE-01；方法与路径：`GET /v1/roles`；operationId：`listRoles`
- 权限：sys:role:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleName | query | string | 否 | 角色名称精确筛选 |
| roleCode | query | string | 否 | 角色编码精确筛选 |
| enableStatus | query | string（ENABLED/DISABLED） | 否 | 角色状态精确筛选 |
| pageNum | query | integer | 否 | 页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001 |
| pageSize | query | integer | 否 | 每页条数，默认 20，最大 200 |

- 请求体：无
- 响应 data：`RolePage`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按 createTime 降序、roleId 降序稳定分页；返回名称、编码、状态、数据范围类型、自定义部门标识、关联用户数与说明。

#### API-RBAC-003-02 角色详情查询

- 接口项：IF-ROLE-02；方法与路径：`GET /v1/roles/{roleId}`；operationId：`getRoleDetail`
- 权限：sys:role:list
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | path | string（十进制数字标识） | 是 | 角色标识 |

- 请求体：无
- 响应 data：`RoleDetail`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：返回角色字段、已分配权限项列表与数据范围配置。

#### API-RBAC-003-03 新增角色

- 接口项：IF-ROLE-03；方法与路径：`POST /v1/roles`；operationId：`createRole`
- 权限：sys:role:create
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：roleName、roleCode、enableStatus、dataScopeType、customDeptIds、remark、menuIds；首次响应快照白名单：roleId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：`CreateRoleRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`RoleIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、130001（409 角色名称已存在）、130002（409 角色编码已存在）、130009（400 仅可分配生效状态的权限项）、130010（400 自定义数据范围至少选择一个部门）、130011（400 自定义数据范围部门不存在）、130012（400 数据范围类型不合法）、130013（400 角色名称必填）、130014（400 角色编码必填）
- 行为说明：校验名称与编码必填、唯一；缺省状态启用、数据范围为仅本人，显式传入状态或数据范围时按对应规则校验；非 CUSTOM 数据范围时忽略 customDeptIds 且不写入 role_data_scope_dept（响应固定空数组）；校验并分配生效权限项：仅接受类型为 MENU 或 BUTTON 的生效节点，传入目录（DIRECTORY）类型节点或停用/非生效/不存在节点返回 130009 且不创建角色；成功审计与业务数据同事务提交。

#### API-RBAC-003-04 编辑角色

- 接口项：IF-ROLE-04；方法与路径：`PUT /v1/roles/{roleId}`；operationId：`updateRole`
- 权限：sys:role:update
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：roleId(path)、roleName、roleCode、remark、version；首次响应快照白名单：roleId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | path | string（十进制数字标识） | 是 | 角色标识 |

- 请求体：`UpdateRoleRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`RoleIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、130001（409 角色名称已存在）、130003（400 角色编码不可修改）、130004（409 内置角色不可修改）、130013（400 角色名称必填）
- 行为说明：修改角色名称与说明；角色编码不可修改；内置超级管理员角色不可编辑；记录变更前后值审计。

#### API-RBAC-003-05 角色权限项分配或取消

- 接口项：IF-ROLE-05；方法与路径：`PUT /v1/roles/{roleId}/menus`；operationId：`assignRoleMenus`
- 权限：sys:role:assign-permissions
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：roleId(path)、menuIds、version；首次响应快照白名单：roleId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | path | string（十进制数字标识） | 是 | 角色标识 |

- 请求体：`AssignRoleMenusRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`RoleIdVersion`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、130007（409 内置角色不可修改其权限项）、130009（400 仅可分配生效状态的权限项）
- 行为说明：以全量集合替换角色权限项；仅接受类型为 MENU 或 BUTTON 的生效节点，传入目录（DIRECTORY）类型节点或停用/非生效/不存在节点返回 130009 且不改变原授权；内置角色不可修改；保存后对关联用户后续请求即时生效并记录授权变更审计。

#### API-RBAC-003-06 角色数据范围配置

- 接口项：IF-ROLE-06；方法与路径：`PUT /v1/roles/{roleId}/data-scope`；operationId：`updateRoleDataScope`
- 权限：sys:role:data-scope
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：roleId(path)、dataScopeType、customDeptIds、version；首次响应快照白名单：roleId、dataScopeType、customDeptIds、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | path | string（十进制数字标识） | 是 | 角色标识 |

- 请求体：`UpdateRoleDataScopeRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`RoleDataScopeResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、130004（409 内置角色不可修改）、130010（400 自定义数据范围至少选择一个部门）、130011（400 自定义数据范围部门不存在）、130012（400 数据范围类型不合法）
- 行为说明：配置全部、本部门及子部门、本部门、仅本人或自定义部门；CUSTOM 至少选择一个已存在部门；非 CUSTOM 类型时忽略 customDeptIds（即使显式传入非空数组也不写入 role_data_scope_dept，响应固定返回空数组）；内置超级管理员角色数据范围固定为全部，不可修改其数据范围（返回 409 与 130004）；保存后即时影响数据范围计算与判定并记录审计。

#### API-RBAC-003-07 角色启用或停用

- 接口项：IF-ROLE-07；方法与路径：`PUT /v1/roles/{roleId}/status`；operationId：`updateRoleStatus`
- 权限：sys:role:status
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：roleId(path)、enableStatus、version；首次响应快照白名单：roleId、enableStatus、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | path | string（十进制数字标识） | 是 | 角色标识 |

- 请求体：`UpdateRoleStatusRequest`（字段见 2.2；Content-Type: application/json）
- 响应 data：`RoleStatusResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、130005（409 内置角色不可停用）
- 行为说明：内置角色不可停用；停用后该角色不再授予权限与数据范围，启用后恢复，无需用户重新登录即生效；记录状态变更前后值审计。

#### API-RBAC-003-08 删除角色

- 接口项：IF-ROLE-08；方法与路径：`DELETE /v1/roles/{roleId}`；operationId：`deleteRole`
- 权限：sys:role:delete
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：roleId(path)、version；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| roleId | path | string（十进制数字标识） | 是 | 角色标识 |
| version | query | integer | 是 | 乐观锁版本号，必须等于当前资源 version |

- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、130006（409 内置角色不可删除）、130008（409 角色存在关联用户，不可删除）
- 行为说明：存在关联用户不可删除（130008）；内置角色不可删除（130006）；删除同步逻辑移除权限项与数据范围配置并记录审计。

#### API-RBAC-003-09 当前用户权限标识集合查询

- 接口项：IF-ROLE-09；方法与路径：`GET /v1/authz/permissions`；operationId：`getCurrentPermissions`
- 权限：仅登录（无固定权限标识）
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：`CurrentPermissions`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：实时查询启用角色权限项并集并只返回生效节点；内置超级管理员返回全部生效菜单与按钮权限标识；无启用角色返回空数组；供管理端与业务项目使用（ADR-0008）。

#### API-RBAC-003-10 当前用户数据范围计算

- 接口项：IF-ROLE-10；方法与路径：`GET /v1/authz/data-scope`；operationId：`getCurrentDataScope`
- 权限：仅登录（无固定权限标识）
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：`CurrentDataScope`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按启用角色数据范围并集实时计算，完整算法与用例见 API-RBAC-003 §2.2：任一启用角色为 ALL 或拥有内置超级管理员角色时 all=true、includeSelf=true、deptIds=[]（对有效归属判定允许）；否则 deptIds 为 DEPT_AND_CHILDREN（经 IF-DEPT-05 展开用户所属部门及全部下级）、DEPT（用户所属部门）与 CUSTOM（仅所选部门本身）部门集合的并集去重；存在启用角色范围为 SELF 且最终 deptIds 不含当前用户所属部门时 includeSelf=true，若 SELF 与包含本人所属部门的部门范围合并则收敛为 deptIds 且 includeSelf=false；无启用角色返回 all=false、includeSelf=false、deptIds=[]。SELF+DEPT 返回本部门范围（all=false、includeSelf=false、deptIds=[用户所属部门]，AC-ROLE-02-09）。

#### API-RBAC-003-11 数据范围判定

- 接口项：IF-ROLE-11；方法与路径：`GET /v1/authz/data-scope/check`；operationId：`checkDataScope`
- 权限：仅登录（无固定权限标识）
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| ownerDeptId | query | string（十进制数字标识） | 是 | 数据归属部门标识；无归属时传 0；与 ownerUserId 同时为 0 时无论数据范围均判定拒绝 |
| ownerUserId | query | string（十进制数字标识） | 是 | 数据归属用户标识；无归属时传 0；与 ownerDeptId 同时为 0 时无论数据范围均判定拒绝 |

- 请求体：无
- 响应 data：`DataScopeCheckResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按当前用户数据范围返回 allowed，判定公式与真值规则见 API-RBAC-003 §2.2：若 ownerDeptId 与 ownerUserId 同时为 "0"，无论 all 取何值均为 allowed=false（最高优先级）；否则 allowed = all || (includeSelf && ownerUserId 等于当前用户标识) || (ownerDeptId 不等于 "0" 且 deptIds 包含 ownerDeptId)；任一条件成立为 true，否则 false。ownerUserId="0" 时本人条件不成立，ownerDeptId="0" 时部门条件不成立。供 MOD-USER 按标识写操作前置校验及业务项目后端过滤业务数据（ADR-0008）；MOD-USER 须在目标用户归属为空或判定失败时拒绝；身份只取自认证上下文，拒绝不返回目标数据。

#### API-RBAC-003-12 服务端权限校验

- 接口项：IF-ROLE-12；方法与路径：`GET /v1/authz/permission-check`；operationId：`checkPermission`
- 权限：仅登录（无固定权限标识）
- 幂等：GET 查询接口不要求幂等键
- 请求参数：

| 参数 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| permissionCode | query | string | 是 | 待校验的权限标识（模块:资源:操作） |

- 请求体：无
- 响应 data：`PermissionCheckResult`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按权限标识实时校验当前用户权限，默认拒绝：拥有对应生效权限或内置超级管理员角色返回 200 与 allowed=true；无权限返回 HTTP 403 与 100003，不返回业务数据。

#### API-RBAC-003-13 当前用户可见菜单与按钮树查询

- 接口项：IF-ROLE-13；方法与路径：`GET /v1/authz/menus`；operationId：`getCurrentMenus`
- 权限：仅登录（无固定权限标识）
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：`CurrentMenus`（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按当前用户权限标识集合过滤生效菜单与按钮并构造树，同级按 displayOrder 升序、createTime 升序、menuId 升序；可见菜单与按钮的全部生效祖先目录/菜单节点一并保留以维持树层级（目录 permissionCode 为 null、不作为权限项且不计入 IF-ROLE-09 权限标识集合）；无任何可见后代且自身无权限的空目录不返回；无可见节点返回 menus=[]；内置超级管理员显示全部生效菜单与按钮（含其生效祖先目录）；仅作显示控制，受保护操作仍由 IF-ROLE-12 校验。

## 3. 消息契约

不涉及消息队列与异步消息契约：TD-RBAC-001 §7 明确 MSG 不涉及，§5.3 规定模块间交互均为同进程同步调用；本版不定义消息主题、消息头、分区键或死信队列。跨模块能力通过 TD §7 登记的公开应用接口（IF）同步调用，外部接入通过本文档与同目录 OpenAPI 契约的 HTTPS REST 接口完成。依据：TD-RBAC-001 §4.3、§5.3、§7。

## 4. 契约文件

契约文件为与本文件同目录的 `rbac-api-003-role-revised.openapi.yaml`，OpenAPI 版本 3.1.0，paths、HTTP 方法、operationId、请求参数、请求体、响应结构、响应头与错误码枚举与本文档 §1 接口总览及 §2 接口详情一致；安全方案统一为 bearerAuth（不透明令牌），公开接口显式 `security: []`，失败的幂等请求以 409 与 100005/100006 返回，重放成功返回首次状态码与响应体并带 `Idempotent-Replay: true`。

覆盖范围：OpenAPI 仅包含本模块 13 个公开/接入 HTTP 接口项；4 个内部应用接口（IF-ROLE-14、IF-ROLE-15、IF-ROLE-16、IF-ROLE-17）按 Q-API-02 仅在 §1 内部应用接口登记表登记，不创建 HTTP 路径。

校验命令：`node docs/00-governance/scripts/sdlc-gate.cjs lint --path docs/design/rbac/rbac-api-003-role-revised.md --openapi docs/design/rbac/rbac-api-003-role-revised.openapi.yaml`。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草（G2 API 与 OpenAPI 3.1 契约：覆盖 MOD-ROLE 的 17 个接口项，其中公开/接入 HTTP 接口 13 个、内部应用接口 4 个；落盘 grilling 决策 Q-API-01 至 Q-API-08 相关约定） |
| v1.1 | 2027-01-01 | Agent（用户确认） | CR-20270101-001：仅将依据中的 DB-RBAC-001 引用同步为 v1.10，绑定契约文件更新为 rbac-api-003-role-revised.openapi.yaml（OpenAPI info.version 1.1.0）；接口路径、请求响应、权限、错误码与幂等语义不变；原文档与 OpenAPI 原样归档 docs/.archive/20270101/docs/design/rbac/rbac-api-003-role.md 与 docs/.archive/20270101/docs/design/rbac/rbac-api-003-role.openapi.yaml |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| API-RBAC-003-01 | v1.0 | 沿用 | API-RBAC-003-01 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-02 | v1.0 | 沿用 | API-RBAC-003-02 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-03 | v1.0 | 沿用 | API-RBAC-003-03 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-04 | v1.0 | 沿用 | API-RBAC-003-04 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-05 | v1.0 | 沿用 | API-RBAC-003-05 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-06 | v1.0 | 沿用 | API-RBAC-003-06 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-07 | v1.0 | 沿用 | API-RBAC-003-07 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-08 | v1.0 | 沿用 | API-RBAC-003-08 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-09 | v1.0 | 沿用 | API-RBAC-003-09 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-10 | v1.0 | 沿用 | API-RBAC-003-10 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-11 | v1.0 | 沿用 | API-RBAC-003-11 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-12 | v1.0 | 沿用 | API-RBAC-003-12 | 接口定义沿用 v1.0，未变更 |
| API-RBAC-003-13 | v1.0 | 沿用 | API-RBAC-003-13 | 接口定义沿用 v1.0，未变更 |
