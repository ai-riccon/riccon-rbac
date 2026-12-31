---
code: TASK-ROLE-02-01
template_version: v4.0
version: v1.1
title: 权限实时校验、数据范围判定与接入规范实现任务包
所属特性: FEAT-ROLE-02
所属模块: MOD-ROLE
write_scope:
  - backend/src/main/java/com/riccon/rbac/role/**
  - backend/src/test/java/com/riccon/rbac/role/**
  - backend/src/test/java/com/riccon/rbac/docs/IntegrationGuideContractTest.java
  - frontend/src/views/forbidden/**
  - frontend/src/router/modules/forbidden.ts
  - frontend/tests/unit/forbidden/**
  - docs/operations/rbac-integration-guide.md
doc_scope:
  - docs/tasks/rbac/task-list.md
  - docs/tasks/rbac/rbac-task-role-02-01-delivery.md
  - docs/operations/rbac-integration-guide.md
allowed_commands:
  - ./backend/mvnw -q test
  - ./backend/mvnw -q verify
  - pnpm --dir frontend test
  - pnpm --dir frontend build
denied_actions:
  - production-deploy
  - credential-access
  - force-push
  - protected-path
  - db-destructive
environment: local-dev-container
blocked_by:
  - TASK-ROLE-01-01
  - TASK-MENU-01-01
  - TASK-DEPT-01-01
  - TASK-AUTH-01-02
covers_ac:
  - AC-ROLE-02-02
  - AC-ROLE-02-06
  - AC-ROLE-02-07
  - AC-ROLE-02-08
  - AC-ROLE-02-09
  - AC-ROLE-02-10
  - AC-ROLE-02-11
  - AC-ROLE-02-12
  - AC-ROLE-02-13
  - AC-ROLE-02-14
  - AC-ROLE-02-15
  - AC-ROLE-02-18
  - AC-ROLE-02-19
  - AC-ROLE-02-21
slice_focus: focused
---

# 权限实时校验、数据范围判定与接入规范实现任务包

> 本文档由 Agent 生成，依据：PRD-100 第 2、5、6、8 节（GBR-01、GBR-03）；MOD-ROLE 第 4、7、9、11 节；FEAT-ROLE-02 第 4、6、7 节；TD-RBAC-001 第 4 至 8 节；ADR-0005、ADR-0008；API-RBAC-001 v1.1 第 1 至 3 节；API-RBAC-003 v1.0 第 1 至 3 节；API-RBAC-006 v1.1 第 1 至 3 节；DB-RBAC-001 v1.9 第 2 至 4、6、8 节；UIUX-RBAC-001 v1.4 第 1 至 5 节。本任务按 frontmatter `covers_ac`、`write_scope` 与第 2 节上游引用声明执行，不包含代码实现或测试执行结果。

## 1. 任务说明

交付服务端权限实时校验与默认拒绝、当前用户权限标识集合查询、数据范围并集计算与判定、可见菜单与按钮树查询接口、P12 无权限 403 页面，以及其它项目接入规范与初始化说明：受保护操作未登录返回 100002、无权限返回 100003 且不返回目标数据；权限集合仅返回启用角色在生效菜单/按钮上的并集，内置超级管理员返回全部生效节点并放行全部生效权限项；数据范围支持全部、本部门及子部门、本部门、仅本人、自定义部门与无范围，任一启用角色为全部或内置超级管理员为全部；数据范围判定按归属部门/归属用户返回允许或拒绝；交付 API-RBAC-003-09 至 API-RBAC-003-13、API-RBAC-001-01/02/03/09 与 API-RBAC-006-10/17 的接入规范说明（含接入方清单维护方式、令牌仅存内存与 Authorization 传递、异常上报渠道、按 IF 编号/API 文档映射的可调用接口范围、根部门/内置超级管理员角色/初始超级管理员账号初始化说明、来源地址与 CORS 白名单）。本任务覆盖 AC-ROLE-02-02、06、07、08、09 至 15、18、19、21；依赖 USER-01-01 的用户查询/删除受保护操作联动及 P03 管理端导航/按钮显示验收由 TASK-ROLE-02-02 承接，保证本任务可独立端到端验证。

本任务覆盖 FEAT-ROLE-02 的 14 条验收标准（AC-ROLE-02-02 至 AC-ROLE-02-21，逐条见 frontmatter `covers_ac`）：接口：API-RBAC-003-09、API-RBAC-003-10、API-RBAC-003-11、API-RBAC-003-12、API-RBAC-003-13、API-RBAC-001-01、API-RBAC-001-02、API-RBAC-001-03、API-RBAC-001-09、API-RBAC-006-10、API-RBAC-006-17；数据表：role_info、role_menu、role_data_scope_dept、menu_node、dept_node、user_role、user_account；页面：P12。

## 2. 引用区（上游引用与章节声明）

引用区声明本任务需核对的上游文档、版本与章节；`slice_focus: focused` 时第 3 节由 `docpack build/refresh` 按 `covers_ac` 与任务正文投影生成，提交实现前须确认第 3 节已刷新且校验值一致。

<!-- table:task-refs -->

| 引用的文档 | 来源 | 定位 | 版本 | 需读章节 | 校验值 |
| --- | --- | --- | --- | --- | --- |
| PRD-100 | 需求总纲 | docs/requirements/rbac/prd-100-rbac-framework.md | v1.0 | 2、5、6、8 | b6726a45295a |
| MOD-ROLE | 模块需求文档 | docs/requirements/rbac/role/role-mod.md | v1.0 | 4、7、9、11 | a6148e0c41d1 |
| FEAT-ROLE-02 | 特性卡 | docs/requirements/rbac/role/role-feat-02-permission-data-scope.md | v1.0 | 4、6、7 | 44cb8f8ac943 |
| TD-RBAC-001 | 技术方案 | docs/design/rbac/rbac-td-001-architecture-revised-v2.md | v1.7 | 4-8 | 074e78b5265b |
| ADR-0005 | 架构决策 | docs/design/rbac/rbac-adr-0005-permission-live-evaluation.md | v1.0 | 3、5 | 8d79fb53c48d |
| ADR-0008 | 架构决策 | docs/design/rbac/rbac-adr-0008-integration-identity.md | v1.1 | 3、5 | 9af1e716c024 |
| API-RBAC-001 | 接口文档 | docs/design/rbac/rbac-api-001-auth-revised.md | v1.1 | 1-3 | b045f170dd42 |
| API-RBAC-003 | 接口文档 | docs/design/rbac/rbac-api-003-role.md | v1.0 | 1-3 | a3f60858bc05 |
| API-RBAC-006 | 接口文档 | docs/design/rbac/rbac-api-006-config-revised.md | v1.1 | 1-3 | 5565e334d7c4 |
| DB-RBAC-001 | 数据库设计 | docs/design/rbac/rbac-db-001-architecture-revised-v4.md | v1.9 | 2-4、6、8 | e80c486d75df |
| UIUX-RBAC-001 | UI/UX 交互规范 | docs/design/rbac/rbac-uiux-001-admin-console.md | v1.4 | 1-5 | cd2fc32de403 |

## 3. 生成区（工具写入，禁止手改）

生成区由 `docpack build` 写入上游上下文投影与校验值，禁止手工修改；上游变化后执行 `docpack refresh` 重建。

### 机器生成切片快照

<!-- SDLC:GENERATED:BEGIN -->
ctx: §1、§2、§3、§4、§5、§6、§7、§8、§9、§11
> 离线可执行层：已内嵌上游上下文投影。
> 紧凑投影：按任务范围投影（AC/FR/规则/接口/表/页面/约束），去重去噪；完整上游见 §2。
> 受控追读层：仅 frontmatter `allow_upstream_read: true` 时可只读核对 §2 白名单；上游与快照不一致须立即停止并请求刷新，不得按新上游直接编码。
<!-- ctx:manifest
v=1 mode=focused scope=covers_ac complete=true budget=65536 total_bytes=163198
doc=PRD-100 path=docs/requirements/rbac/prd-100-rbac-framework.md v=v1.0 decl=2,5,6,8 sections=5 omitted=1,2,3,4,6,7,8,9,10,11,变更记录 doc_hash=62b25a8093862be3 slice_hash=594ea93ebdc2a7ee bytes=524
doc=MOD-ROLE path=docs/requirements/rbac/role/role-mod.md v=v1.0 decl=4,7,9,11 sections=7,9,11,12 omitted=1,2,3,4,5,6,8,10,13,14,15,16,17,18,附录：业务侧验收核对要点 doc_hash=4d0c2c66a933af19 slice_hash=a6844297ccdfcc6c bytes=3902
doc=FEAT-ROLE-02 path=docs/requirements/rbac/role/role-feat-02-permission-data-scope.md v=v1.0 decl=4,6,7 sections=4,5,6 omitted=1,2,3,7,8,变更记录 doc_hash=f1ac7ce7f1d17d03 slice_hash=6c9aee8ec7a290cb bytes=5109
doc=TD-RBAC-001 path=docs/design/rbac/rbac-td-001-architecture-revised-v2.md v=v1.7 decl=4,5,6,7,8 sections=4,4.1,4.2,5,5.2,5.3,6,6.1,6.2,8,8.1,8.2 omitted=1,2,3,3.1,3.2,4.3,4.4,4.5,4.6,5.1,7,8.3,9,10,10.1,10.2,11,12,13,14,15,附录：设计核对清单 doc_hash=d0ef9cf1d63565e2 slice_hash=80369b0a22783e2f bytes=19050
doc=ADR-0005 path=docs/design/rbac/rbac-adr-0005-permission-live-evaluation.md v=v1.0 decl=3,5 sections=3,5 omitted=1,2,4,6,变更记录 doc_hash=ef8539aa03056d3b slice_hash=d5ff19094e3b862d bytes=3824
doc=ADR-0008 path=docs/design/rbac/rbac-adr-0008-integration-identity.md v=v1.1 decl=3,5 sections=3,5 omitted=1,2,4,6,变更记录 doc_hash=bc17c816bb0db6a4 slice_hash=6bb59dd67fb6a7ef bytes=4012
doc=API-RBAC-001 path=docs/design/rbac/rbac-api-001-auth-revised.md v=v1.1 decl=1,2,3 sections=2,2.1,CaptchaResponse,LoginRequest,LoginUser,LoginResponse,SessionContext omitted=1,2.2,OnlineSessionItem,OnlineSessionPage,ForceLogoutRequest,ForceLogoutResult,SecurityPolicy,UpdateSecurityPolicyRequest,ChangePasswordRequest,2.3,3,4,变更记录 doc_hash=2f1e3d8ce213e371 slice_hash=641c40cc9a054722 bytes=7533
doc=API-RBAC-003 path=docs/design/rbac/rbac-api-003-role.md v=v1.0 decl=1,2,3 sections=2,2.1,CurrentPermissions,CurrentDataScope,DataScopeCheckResult,PermissionCheckResult,MenuTreeNode,CurrentMenus omitted=1,2.2,RoleItem,PermissionItem,RoleDetail,RolePage,CreateRoleRequest,UpdateRoleRequest,AssignRoleMenusRequest,UpdateRoleDataScopeRequest,UpdateRoleStatusRequest,RoleIdVersion,RoleDataScopeResult,RoleStatusResult,2.3,3,4,变更记录 doc_hash=02714e3bfdd919bb slice_hash=6b2b182b9aff680c bytes=9418
doc=API-RBAC-006 path=docs/design/rbac/rbac-api-006-config-revised.md v=v1.1 decl=1,2,3 sections=2,2.1,EnabledDictItem,EnabledDictItemPage,ParamValueResult omitted=1,2.2,DictTypeItem,DictTypePage,CreateDictTypeRequest,UpdateDictTypeRequest,DictTypeIdVersion,DictItemItem,DictItemPage,CreateDictItemRequest,UpdateDictItemRequest,DictItemIdVersion,ParamItem,ParamPage,CreateParamRequest,UpdateParamRequest,UpdateParamStatusRequest,ParamIdVersion,ParamStatusResult,2.3,3,4,变更记录 doc_hash=d9e60493a95c1431 slice_hash=5534352e4e64615d bytes=3454
doc=DB-RBAC-001 path=docs/design/rbac/rbac-db-001-architecture-revised-v4.md v=v1.9 decl=2,3,4,6,8 sections=2,3,3.1,4,4.1,4.2,5,8,8.1,8.2 omitted=1,1.1,1.2,1.3,1.4,3.2,6,6.1,6.2,6.3,6.4,7,7.1,7.2,7.3,7.4,8.3,9,9.1,9.2,9.3,9.4,9.5,10,变更记录 doc_hash=fc4beb8660065471 slice_hash=b2be7cb01b30fb5a bytes=36999
doc=UIUX-RBAC-001 path=docs/design/rbac/rbac-uiux-001-admin-console.md v=v1.4 decl=1,2,3,4,5 sections=1,1.2,2,2.1,2.2,2.3,2.4,3,3.1,3.2,3.3,3.4,3.5,3.6,3.7,4,4.1,4.2,5,5.1,5.2,5.3,5.4,5.5,5.6,6,7,7.1,7.2,7.3,7.4 omitted=1.1,1.3,1.4,1.5,4.3,4.4,4.5,5.7,8,9,9.1,9.2,9.3,9.4,变更记录 doc_hash=819ca9410daf9c8d slice_hash=4b0f1c1a17692f0e bytes=69373
-->
<!-- ctx:PRD-100 -->
## 5. 全局业务规则
|编号|条件|结果|适用模块|
|---|---|---|---|
|GBR-01|已登录用户访问受保护操作，且当前用户未被授予对应权限标识，也不具有内置超级管理员角色|拒绝该操作并提示无权限，不返回目标数据|全部模块|
|GBR-03|用户拥有一个或多个启用角色|用户数据范围为各启用角色数据范围的并集；任一启用角色数据范围为全部时用户数据范围为全部；无启用角色时数据范围为无|MOD-ROLE、MOD-DEPT|
<!-- ctx:end -->
<!-- ctx:MOD-ROLE -->
## 7. 业务规则清单
|编号|条件|结果|公式/精度/时区|
|---|---|---|---|
|BR-ROLE-01-04|角色被停用或重新启用|停用后该角色不再授予任何权限与数据范围，关联用户后续权限与数据范围判断立即失去该角色效果；重新启用后恢复；变更无需用户重新登录|权限变更即时生效，时区 UTC+8|
|BR-ROLE-01-06|为角色分配或取消菜单与按钮权限项|仅可分配生效状态的菜单或按钮权限项（生效条件为自身状态为启用且全部上级节点为启用，定义见 MOD-MENU BR-MENU-01-05）；分配或取消保存后对关联用户后续权限判断立即生效，无需重新登录；分配停用、非生效或不存在的权限项被拒绝且原权限保持不变|权限集合按去重集合计，时区 UTC+8|
|BR-ROLE-01-08|计算用户权限标识集合|用户权限标识集合为所有启用角色权限项的并集，仅包含生效节点（自身及全部上级节点均启用）；无启用角色时权限集合为空；拥有内置超级管理员角色的用户直接拥有全部生效菜单与按钮的权限标识|集合并集运算，结果去重，时区 UTC+8|
|BR-ROLE-01-09|计算用户数据范围|用户数据范围为所有启用角色数据范围的并集；任一启用角色为全部时结果为全部；拥有内置超级管理员角色的用户数据范围固定为全部；多个部门范围合并去重；本部门及子部门包含本部门与全部下级部门；无启用角色时数据范围为无|集合并集运算，结果去重，时区 UTC+8|
|BR-ROLE-01-10|对给定数据执行数据范围判定|输入为数据归属部门与归属用户及当前登录用户身份；数据范围为全部时允许；部门范围在部门集合内允许，否则拒绝；仅本人且归属用户为当前用户时允许，否则拒绝；数据范围为无时拒绝|判定结果为允许或拒绝，时区 UTC+8|
|BR-ROLE-01-11|用户访问管理端界面或受保护操作|服务端按当前登录用户权限标识集合校验受保护操作，未登录要求登录，无对应权限标识拒绝且不返回数据；管理端按权限标识集合显示菜单与按钮，无权限菜单不显示且直接访问被拒绝，无权限按钮不显示；内置超级管理员角色放行全部生效权限项并显示全部生效菜单与按钮|权限判断默认拒绝，时区 UTC+8|
## 9. 非功能需求（业务口径）
- 安全：服务端权限校验默认拒绝，身份仅取自当前登录用户；权限变更、角色停用、菜单停用后对后续请求立即生效（验证方式：变更成功后立即发起访问验证，无需重新登录）。
- 性能：用户权限集合查询与数据范围计算在 1000 个权限项、50 个并发用户场景下平均响应时间不超过 2 秒，失败率低于 1%（测量条件：压测统计平均耗时与失败比例）。
- 一致性：权限并集与数据范围并集结果在相同输入下可重复得到相同结果，不依赖请求参数中的用户身份。
## 11. 权限矩阵
|角色|权限项|数据范围|说明|
|---|---|---|---|
|超级管理员|全部角色与授权权限项|全部|内置角色拥有全部权限，不可编辑、停用或删除|
|具备角色管理权限的管理员|角色查询、新增、编辑、启停、删除、分配权限项、配置数据范围|按角色数据范围|不可编辑内置超级管理员角色；不可删除存在关联用户的角色|
|普通用户|无角色管理权限项；按启用角色权限项访问受保护操作|启用角色数据范围并集|权限与数据范围变更无需重新登录即时生效|
## 12. 外部交互需求
不涉及外部系统交互。向业务项目接入方提供权限校验、权限集合查询、数据范围计算与判定能力，以及管理端菜单与按钮显示控制；调用方身份来自当前登录用户。
<!-- ctx:end -->
<!-- ctx:FEAT-ROLE-02 -->
## 4. 功能需求
|编号|功能需求|优先级|
|---|---|---|
|FR-ROLE-02-01|系统应对受保护操作按当前登录用户权限标识执行服务端校验，未登录要求登录，无权限默认拒绝且不返回数据，内置超级管理员角色放行全部生效权限项，权限与启停变更对后续请求立即生效|P0|
|FR-ROLE-02-02|系统应提供当前用户权限标识集合查询，返回全部启用角色权限项并集中的生效节点，内置超级管理员角色返回全部生效菜单与按钮权限标识|P0|
|FR-ROLE-02-03|系统应计算当前用户数据范围，按启用角色数据范围并集计算，任一角色为全部或拥有内置超级管理员角色时结果为全部，无启用角色时数据范围为无|P0|
|FR-ROLE-02-04|系统应提供数据范围判定能力，根据数据归属部门、归属用户与当前用户数据范围返回允许或拒绝，覆盖全部、本部门及子部门、本部门、仅本人、自定义部门与无范围|P0|
|FR-ROLE-02-06|交付方应提供其它项目接入规范与初始化说明，覆盖登录认证、权限校验、菜单与按钮控制、数据范围判定与系统参数读取五类场景的接入步骤及初始化数据说明|P0|
## 5. 业务规则
本特性执行 MOD-ROLE 第 7 节 BR-ROLE-01-04、BR-ROLE-01-06、BR-ROLE-01-08、BR-ROLE-01-09、BR-ROLE-01-10、BR-ROLE-01-11，不新增其他业务规则。对应关系：FR-ROLE-02-01 对应 BR-ROLE-01-04、BR-ROLE-01-06、BR-ROLE-01-11，FR-ROLE-02-02 对应 BR-ROLE-01-08，FR-ROLE-02-03 对应 BR-ROLE-01-09，FR-ROLE-02-04 对应 BR-ROLE-01-10，FR-ROLE-02-05 对应 BR-ROLE-01-11，FR-ROLE-02-06 对应 PRD-100 第 2 节范围与 MOD-ROLE 第 4 节范围（无新增业务规则）。规则条件、结果与正反例详见 MOD-ROLE 第 7 节。
## 6. 验收标准
|编号|对应 FR|前提|操作|预期结果|类型|
|---|---|---|---|---|---|
|AC-ROLE-02-02|FR-ROLE-02-01|用户未登录|访问受保护操作|访问被拒绝并要求登录，不返回数据|异常|
|AC-ROLE-02-06|FR-ROLE-02-01|用户已登录并通过角色获得某菜单权限项，该菜单节点随后被停用|用户无需重新登录访问该菜单对应的受保护操作|访问被拒绝并提示无权限，不返回数据|正向|
|AC-ROLE-02-07|FR-ROLE-02-02|被测用户关联停用角色、启用角色 A 与启用角色 B；角色 A 包含用户查询按钮权限项与停用菜单下自身启用的按钮权限项，角色 B 包含角色查询按钮权限项与停用按钮权限项|查询当前用户权限集合|仅返回用户查询与角色查询两项生效权限标识，不包含停用角色、停用按钮权限项及停用菜单下启用按钮的权限标识|正向|
|AC-ROLE-02-08|FR-ROLE-02-02|用户拥有内置超级管理员角色|查询当前用户权限集合|返回全部生效菜单与按钮的权限标识，不包含停用或非生效节点|正向|
|AC-ROLE-02-09|FR-ROLE-02-03|用户拥有角色 A 数据范围本部门、角色 B 数据范围仅本人|计算当前用户数据范围|返回本部门范围|正向|
|AC-ROLE-02-10|FR-ROLE-02-03|用户任一启用角色数据范围为全部|计算当前用户数据范围|返回全部|正向|
|AC-ROLE-02-11|FR-ROLE-02-03|用户角色 A 数据范围为自定义部门 A、B，角色 B 数据范围为本部门及子部门|计算当前用户数据范围|返回部门 A、部门 B 与用户所属部门及其全部下级部门的并集且不重复|正向|
|AC-ROLE-02-12|FR-ROLE-02-03|用户唯一角色被停用|计算当前用户数据范围并执行数据范围判定|数据范围返回空范围，数据范围判定返回拒绝|边界|
|AC-ROLE-02-13|FR-ROLE-02-04|当前用户数据范围为本部门及子部门|分别判定归属下级部门的数据与归属其他无关部门的数据|下级部门数据判定返回允许，其他无关部门数据判定返回拒绝|正向|
|AC-ROLE-02-14|FR-ROLE-02-04|当前用户数据范围为仅本人|分别判定归属当前用户的数据与归属同部门其他用户的数据|当前用户数据判定返回允许，同部门其他用户数据判定返回拒绝|边界|
|AC-ROLE-02-15|FR-ROLE-02-04|当前用户数据范围为全部|判定任意部门与任意用户归属的数据|判定返回允许|正向|
|AC-ROLE-02-18|FR-ROLE-02-06|首版交付物已准备完成|核对其它项目接入规范与初始化说明文档|文档包含登录认证、权限校验、菜单与按钮控制、数据范围判定、系统参数读取五类场景的接入步骤与初始化数据说明|正向|
|AC-ROLE-02-19|FR-ROLE-02-04|当前用户数据范围为自定义部门且仅选择部门 A|分别判定归属部门 A、部门 A 的下级部门与无关部门的数据|部门 A 数据判定返回允许；部门 A 的下级部门与无关部门数据判定均返回拒绝|边界|
|AC-ROLE-02-21|FR-ROLE-02-04|当前用户数据范围为本部门|分别判定归属本部门的数据与归属其他部门（含下级部门）的数据|归属本部门数据判定返回允许；归属其他部门（含下级部门）数据判定返回拒绝|边界|
<!-- ctx:end -->
<!-- ctx:TD-RBAC-001 -->
## 4. 模块划分与限界上下文
### 4.1 系统上下文与容器边界
riccon-rbac 为全新绿地系统，无外部系统、短信、邮件或第三方身份服务依赖（PRD-100 第 10 节）。容器与信任边界如下：
- 管理端 Web SPA：运行于管理端用户浏览器，经 HTTPS 调用 riccon-rbac-server；仅在内存持有不透明会话令牌并经 Authorization 请求头传递，不写入浏览器持久存储。
- 底座后端 riccon-rbac-server：单个 Java 21 / Spring Boot 4.2.1 部署单元，包含 7 个业务模块与平台支撑层（统一响应与异常、统一认证过滤与授权拦截、请求追踪、幂等处理、参数校验）。所有受保护操作只能在服务端完成认证与授权，前端隐藏按钮不是安全边界。
- MySQL 8.x：业务主数据、凭证、会话持久记录、安全策略与只追加审计/登录日志的持久事实源；由后端独占访问，业务项目不得直连。
- Redis：存放带 TTL 的活跃会话索引、图形验证码摘要与登录频率限制滑动窗口计数；不存放明文密码，不承载授权结果缓存。
- 业务项目接入方：其它业务项目的后端经企业内部网络以 HTTPS 调用底座会话校验、权限校验、数据范围判定、菜单按钮与系统参数读取接口（IF-AUTH-09、IF-ROLE-09 至 IF-ROLE-13、IF-CONFIG-10、IF-CONFIG-17），不共享数据库、不内嵌底座模块；业务项目后端位于底座信任边界内但属于不同安全域，其用户令牌不可与服务身份（后续版本引入）互换；业务项目前端不在底座信任边界内。
- 运维与部署：Docker Compose 编排后端、管理端、MySQL、Redis；运维人员通过受控环境变量与密钥注入配置，不接触或写入明文凭据到仓库与文档；备份恢复与审计归档由运维手册承载。
### 4.2 模块（限界上下文）到部署单元映射与数据主权
|模块|部署单元|职责边界|独占数据主权（仅本模块可读写）|
|---|---|---|---|
|MOD-USER 用户管理|riccon-rbac-server|用户查询/新增/编辑/启停/重置密码/删除、部门与角色归属、初始化数据与幂等初始化、脱敏展示与完整信息查看控制|user_account、user_role、user_init_marker|
|MOD-ROLE 角色与授权|riccon-rbac-server|角色维护、权限项分配、数据范围配置、启停与删除、权限集合计算、数据范围计算与判定、服务端权限校验、菜单按钮显示控制、接入规范交付|role_info、role_menu、role_data_scope_dept|
|MOD-MENU 菜单与按钮权限|riccon-rbac-server|目录/菜单/按钮节点树维护、层级约束、权限标识与同级名称唯一、启停级联生效、删除清理角色授权协作|menu_node|
|MOD-DEPT 部门管理|riccon-rbac-server|部门树维护、层级防循环、根部门保护、删除引用校验、同级排序|dept_node|
部署单元为单一后端服务，不按模块拆分为独立服务，因此由 TD-RBAC-001 统一承载服务边界；后续数据库设计 DB 文档与 API 文档均以本方案单一服务为边界。所有数据表按上述模块独占，任何模块不得通过 SQL、Mapper 或实体直接读写其他模块的数据表；跨模块只能调用对方公开应用接口。
## 5. 领域模型
### 5.2 聚合、边界与不变量
|聚合根|所属模块|聚合边界与内部实体|核心不变量|跨聚合/多聚合事务取舍|
|---|---|---|---|---|
|UserAccount|MOD-USER|用户资料、归属部门、状态、初始超级管理员标记、用户角色关联|登录账号全局唯一且创建后不可改；归属部门必须存在且在操作者数据范围内；按标识操作先经 IF-ROLE-11 判定目标用户数据范围，目标归属为空或判定失败一律拒绝；分配角色必须存在且启用并去重；初始超级管理员不可停用/删除；删除时清除个人信息并保留审计快照；user_account.version 为用户模块对外乐观锁版本（新增初始为 0，编辑、启停、删除、重置密码等成功写操作递增 1）|用户新增/编辑涉及部门、角色、密码策略与凭证写入，通过公开接口校验，用户主数据与关联关系及成功审计在同一本地事务；失败审计独立事务；重置密码在更新 auth_credential 的同一本地事务内校验并递增 user_account.version，auth_credential.version 同步递增|
|Role|MOD-ROLE|角色信息、角色权限项关联、数据范围类型与自定义部门集合|名称与编码唯一且编码不可改；内置超级管理员角色不可编辑/停用/删除/改权限项；默认启用且仅本人；仅可分配生效权限项；存在关联用户不可删除|删除角色需校验关联用户并清理本聚合权限/数据范围关联；菜单删除清理授权由 MOD-MENU 在同事务调用 IF-ROLE-15 完成；成功审计同事务|
|MenuNode|MOD-MENU|菜单树节点（目录/菜单/按钮）|类型不可改且层级合法；菜单/按钮权限标识全局唯一（停用节点同样占用）；同级名称唯一；按钮无子节点；不可移动到自身或下级；存在子节点不可删除；停用使自身及下级不生效|删除节点需清理角色授权并返回受影响角色数，跨模块调用 IF-ROLE-15 与本地删除在同一事务；成功审计同事务|
|DeptNode|MOD-DEPT|部门树节点|根部门不可删除、不可调整上级；同级名称唯一；显示顺序正整数；移动不成环；删除前校验无下级、无归属用户、未被角色自定义数据范围引用|删除校验跨模块调用 IF-USER-11 与 IF-ROLE-14，校验与本地删除在同一事务；成功审计同事务|
### 5.3 上下文交互
- 模块间交互全部为同进程同步调用，无消息队列；调用均通过 §7 登记的公开接口项（应用服务接口），失败处理遵循所在业务事务边界：校验型查询失败则拒绝当前操作并返回明确失败原因；审计写入失败按 ADR-0006 处理（管理写成功路径随事务回滚，失败路径重试后仍失败则记录 ERROR 日志并告警，不静默丢失；无业务事务的独立留痕重试 3 次仍失败按失败关闭处理，不返回敏感数据、不开始流式输出，并记录 ERROR 日志与 P1 告警；拒绝类请求的失败审计写入失败不改变原 4xx/429 响应；流异常/超时/客户端中断后追加的失败审计写入失败不再改变已开始的流式导出响应，仅记录 ERROR 日志与 P1 告警）；权限/数据范围查询失败时默认拒绝（fail closed）；会话失效类交互的 Redis 侧失败按 ADR-0003 §3 处理（MySQL 状态为准、Redis 删除失败不阻断已提交业务写操作、有限重试与 P1 告警、待补偿标记与 IF-AUTH-09 回源复核）。
- 与业务项目的交互为同步 HTTPS REST 调用：业务项目后端携带用户令牌调用底座，底座认证后返回权限、数据范围或配置结果；首版身份限制、来源地址白名单与审计补偿见 ADR-0008；底座不可用或返回拒绝时业务项目按默认拒绝处理，不缓存授权结果。
## 6. 数据模型
### 6.1 表清单与数据主权
全部 17 张表均为首版新增，无既有表修改；每张表仅由所属模块读写，其他模块经公开接口协作：
|表名|用途|数据主权模块|数据级别|业务唯一键、逻辑删除与保留基线|参照关系基线与备注|
|---|---|---|---|---|---|
|user_account|用户主数据与状态、初始超级管理员标记|MOD-USER|敏感|登录账号未删除记录唯一，逻辑删除（is_deleted+delete_token），唯一键含 delete_token；删除时覆盖/清除账号、姓名、部门关联等个人信息|逻辑关联 dept_node；删除用户后审计日志保留历史快照|
|user_role|用户与角色关联|MOD-USER|敏感|用户与角色组合未删除唯一，逻辑删除（is_deleted+delete_token）；删除用户时立即移除|逻辑关联 user_account、role_info|
|role_info|角色主数据、内置标记与数据范围类型|MOD-ROLE|内部|角色名称、角色编码未删除记录唯一（含 delete_token）；逻辑删除；主数据长期保留、删除后移除|逻辑关联关联用户经 user_role；不建外键|
|role_menu|角色与菜单/按钮权限项关联|MOD-ROLE|内部|角色与菜单节点组合未删除唯一，逻辑删除；删除角色或菜单时清理|逻辑关联 role_info、menu_node|
|role_data_scope_dept|角色自定义数据范围部门集合|MOD-ROLE|内部|角色与部门组合未删除唯一，逻辑删除；删除角色时清理|逻辑关联 role_info、dept_node|
|menu_node|菜单、目录与按钮权限项树节点|MOD-MENU|内部|权限标识未删除记录全局唯一（停用节点同样占用；含 delete_token），同级名称未删除唯一，逻辑删除；主数据长期保留、删除后移除|自引用父子树；删除前校验无子节点并清理 role_menu|
|dept_node|部门树节点|MOD-DEPT|内部|同级名称未删除唯一，逻辑删除；根部门固定标记保护；主数据长期保留、删除后移除|自引用父子树；删除前校验 user_account 与 role_data_scope_dept 引用|
数据分级依据《安全开发规范》3.1：公开、内部、敏感、高敏感四级；敏感与高敏感表在界面与导出按规则脱敏或校验单独权限，密码只存 BCrypt 散列、令牌与验证码只存摘要，高敏感审计日志按只追加与最小权限访问控制；系统不采集证件号、手机号、银行卡号等额外敏感信息，高敏感表存储保护结论为密码仅存不可逆 BCrypt 散列、会话令牌与验证码仅存摘要；数据库设计文档须在数据字典逐表标注并沿用本级别，细化存储保护与访问控制。
### 6.2 容量、保留与分区约束基线
- 规模基线（PRD-100 第 8 节与各 MOD 第 10 节）：单实例用户≤10,000、角色≤1,000、角色权限关联≤20,000、菜单与按钮权限项≤5,000、部门≤2,000、字典类型≤1,000、字典项≤20,000、参数≤2,000、安全策略≤50 项、同时在线会话≤1,000；登录日志与操作审计合计每日新增≤100,000 条、180 天累计≤18,000,000 条（超出 MySQL 规范 11.1 的 500 万行阈值，须在设计阶段确定分区/归档方案）。
- 个人信息删除与保留：用户删除时在同一 MySQL 本地数据库事务清除/覆盖 user_account 中登录账号与姓名等个人信息、移除 user_role 与部门归属关联、经 IF-AUTH-13 不可逆清除 auth_credential 凭证数据，并调用 IF-AUTH-11 数据库部分将 user_id 关联的 auth_session 全部标记失效；事务内禁止访问 Redis，事务提交后按 ADR-0003 §3 清理 Redis 活跃索引、进入重试/P1 告警/待补偿；审计日志按 180 天法定审计保留期存放历史操作事实（含操作人/账号快照），超过保留期后随归档清理；个人信息清除范围清单（user_account、user_role、auth_credential、auth_session、审计快照、幂等快照、Redis 键、备份）与边界由隐私与运维说明承载；备份中个人信息的访问受运维权限控制并按备份周期滚动覆盖。
- 逻辑删除基线：全部业务主数据与关联表采用 is_deleted（0 未删除、1 已删除）+ delete_token（未删除为 0，删除时写入主键或全局唯一删除令牌），业务唯一索引包含 delete_token；日志与幂等临时表为只追加或短期清理表（platform_idempotency_record 物理删除，不设 is_deleted/delete_token），auth_session 为失效后保留 7 天的会话持久记录，auth_credential 随用户删除不可逆清除，均按 MySQL 规范 5.4 例外与安全要求说明；不建立数据库外键与级联，同一数据库事务内参照完整性由应用层保证，事务内禁止访问 Redis 等缓存。
## 8. 非功能方案
### 8.1 性能与容量
以下指标来自各 MOD 第 9 节与 PRD-100 第 8 节；未被上游单独量化的管理类查询与写操作按默认目标 P95 响应时间≤3 秒、失败率<1%（首版容量基线内、50 并发用户）验证；导出采用流式响应，首个数据块返回时间≤3 秒且不因全量记录一次性加载导致内存溢出。
|场景与规模|指标要求|实现方式|验证方式|
|---|---|---|---|
|用户列表：1,000 条用户、50 并发、每页 20 条|95% 请求≤3 秒，失败率<1%（MOD-USER 第 9 节）|数据库设计为账号/姓名/部门/状态筛选与分页排序建立匹配索引；数据范围过滤以集合条件查询；分页参数 pageNum/pageSize；避免 N+1 查询|50 并发压测分页查询并采集 P95 与失败率；检查执行计划|
|权限集合与数据范围：1,000 权限项、50 并发|平均响应时间≤2 秒，失败率<1%（MOD-ROLE 第 9 节）|每请求实时查询数据库并按角色/菜单/部门批量加载与内存合并；角色权限项与菜单生效状态查询走索引；禁止逐节点循环查询|50 并发压测权限集合查询与数据范围计算；校验结果可重复一致|
|菜单树查询：1,000 节点、50 并发|平均响应时间≤2 秒，失败率<1%（MOD-MENU 第 9 节）|一次加载符合条件节点后内存构树并按显示顺序、创建时间排序；避免递归逐层查询|50 并发压测菜单树接口并记录平均耗时与失败率|
|部门树查询：1,000 节点、50 并发|平均响应时间≤2 秒，失败率<1%（MOD-DEPT 第 9 节）|部门节点批量加载与内存构树排序；子树展开使用预计算或批量查询避免逐层递归|50 并发压测部门树接口并记录平均耗时与失败率|
|默认管理查询与写操作|P95≤3 秒、失败率<1%（50 并发、首版容量内）|分页、批量查询、唯一索引校验、乐观锁 version 控制并发修改、事务只包含数据库操作|交付前按 TP 性能用例验证并留存记录|
### 8.2 安全方案与威胁建模
保护资产：用户凭证与 BCrypt 散列、不透明会话令牌及摘要、图形验证码、权限标识与角色数据范围配置、个人姓名与登录账号、安全策略配置、审计与登录日志、系统配置与初始超级管理员身份。
信任边界与入口：
- 用户浏览器/业务项目到 riccon-rbac-server 的 HTTPS 入口：登录、验证码、所有管理与查询接口、业务项目接入接口；身份只来自认证上下文，禁止信任请求参数中的用户标识。
- riccon-rbac-server 到 MySQL/Redis 的内网边界：应用账号按最小权限访问数据库；Redis 仅内网可达；数据库/Redis 凭据来自受控环境变量，不写入仓库与文档。
- 部署初始化入口：初始化任务只在部署环境受控执行，不暴露匿名初始化接口；初始超级管理员初始密码由部署密钥注入，满足密码策略、首次登录强制改密且禁止写入日志与文档。
- 运维与备份边界：备份、审计清理使用独立账号与受控流程，日志与备份访问按最小权限管理。
- 业务项目边界：业务项目后端位于底座信任边界内但属于不同安全域，其用户令牌不与服务身份（后续版本）互换；业务项目前端不在底座信任边界内；首版服务身份缺失偏离与补偿见 ADR-0008。
|威胁类别|具体威胁|缓解措施|落点模块|
|---|---|---|---|
|数据篡改|修改角色权限、数据范围、菜单状态后权限未及时失效；篡改审计日志；越权修改他人数据；并发修改覆盖|每请求实时查询数据库当前授权状态，禁止授权缓存；所有按标识操作校验数据归属与数据范围；写接口幂等键与乐观锁 version 防重复/并发覆盖；业务写操作成功与审计同事务提交；审计表仅 INSERT/SELECT、应用账号无 UPDATE/DELETE 权限且不提供修改删除接口；审计失败路径重试与告警|MOD-ROLE、MOD-AUTH、各业务模块、MOD-AUDIT、平台支撑层|
|信息泄露|密码或验证码进入日志/响应/审计/导出；姓名与账号明文展示；敏感错误信息泄露内部细节；跨模块越权读表|密码仅 BCrypt 散列且不返回任何密码字段；日志与审计仅记录操作事实、结果与失败原因，不记录密码明文/密文/哈希与验证码；界面默认按规则脱敏，完整信息查看需单独权限并审计，审计查询默认脱敏，导出保留完整账号但需导出权限并审计；错误响应不含 SQL/堆栈/内部路径；跨模块禁止直接表访问并由 ArchUnit 校验；日志使用 trace_id 关联但输出过滤敏感字段|MOD-AUTH、MOD-USER、MOD-AUDIT、平台支撑层|
|权限提升|普通用户访问管理接口、修改角色权限或查看他人敏感信息；前端隐藏按钮被绕过；初始超级管理员或内置角色被删除/停用/改权|每个受保护操作服务端校验权限标识，默认拒绝；内置超级管理员角色放行全部生效权限项；初始超级管理员与内置角色保护规则（不可停用/删除/编辑/改权）；数据范围过滤用户查询与写操作；完整信息查看与审计导出单独权限；前端按钮隐藏仅作体验控制，服务端始终复核；未授权与失败请求返回无权限且不返回目标数据并记审计|MOD-ROLE、MOD-USER、MOD-MENU、MOD-DEPT、MOD-CONFIG、MOD-AUDIT|
补充安全控制：
- 传输与会话：HTTPS 加密传输；令牌仅存于管理端内存，不写入 localStorage/sessionStorage；会话令牌高熵随机、数据库与 Redis 仅存 SHA-256 摘要；服务端配置安全响应头，前端输出编码防止 XSS，SQL 全部参数化防止注入（由 Java/前端编码规范与测试用例覆盖）。
- 数据保护与合规：仅采集账号、姓名、归属部门、角色、状态等必需信息，不采集手机号、证件号、银行卡号；密码只存 BCrypt 散列，会话令牌与验证码只存摘要；密码与验证码不落日志和导出；审计与登录日志保留不少于 180 天并禁止修改删除；用户删除时立即清除个人信息；个人信息不出境、不向第三方提供（无外部依赖）。
- 依赖与凭据：依赖版本锁定，构建执行依赖漏洞扫描；仅引入 MIT/Apache-2.0/BSD 等宽松许可证依赖；凭据经受控环境变量或密钥管理注入，至少每 180 天轮换，支持新旧凭据并存；流水线与文档凭据扫描禁止明文凭据入库。
- 业务项目接入身份偏离记录（按《接口设计规范》5.1）：首版业务项目后端调用底座仅携带用户令牌，不引入服务身份、接入方登记与接口白名单；详见 ADR-0008；补偿为仅企业内网开放、来源地址白名单、令牌仅经 HTTPS 请求头与前端内存/后端请求上下文持有（不写浏览器持久存储、不入 URL/日志）、接入规范维护接入方清单与可调用范围、来源地址与用户标识写入访问/审计日志、异常调用与越权尝试告警；下一版本评估补齐服务身份与接口白名单。
<!-- ctx:end -->
<!-- ctx:ADR-0005 -->
## 3. 选定方案
选定方案 A：每请求实时查询数据库计算，无授权缓存；状态：已采纳；决策日期：2026-12-30（Q-TD-04）。
- 权限校验：IF-ROLE-12 接收认证上下文中的当前用户身份与接口声明的权限标识；未登录由 IF-AUTH-09 拒绝；无权限默认拒绝且不返回业务数据；拥有内置超级管理员角色直接放行全部生效权限项；普通用户按“用户启用角色 → 角色权限项 → 菜单节点及全部上级节点状态为启用”实时判定是否存在对应权限标识。权限校验不信任请求参数中的用户标识、角色或权限声明。
- 权限集合计算：IF-ROLE-09 实时查询用户所有启用角色并集，过滤停用角色、停用按钮权限项、停用菜单下自身启用的按钮及非生效节点；内置超级管理员返回全部生效菜单与按钮权限标识；无启用角色返回空集合。
- 数据范围计算与判定：IF-ROLE-10 实时计算启用角色数据范围并集：任一启用角色为全部或用户拥有内置超级管理员角色则为全部；多个部门范围合并去重；本部门及子部门通过 IF-DEPT-05 获取部门子树（含本部门与全部下级）；自定义部门仅包含所选部门本身、不含下级；无启用角色时为空范围。IF-ROLE-11 按数据归属部门与归属用户在空范围一律拒绝、全部一律允许、部门范围判定归属部门是否在集合内、本部门及子部门按子树集合判定、仅本人按归属用户是否等于当前用户判定、自定义部门按所选部门集合判定。业务项目调用同一接口，不共享底座表。
- 菜单与按钮显示控制：IF-ROLE-13 复用 IF-ROLE-09 的权限标识集合生成当前用户可见菜单与按钮树，仅作管理端显示控制；直接访问无权限菜单页面或受保护操作仍由服务端 IF-ROLE-12 拒绝，前端隐藏不构成安全边界。
- 性能实现约束：数据库设计为 user_role、role_info、role_menu、menu_node、dept_node、role_data_scope_dept 的角色/用户/状态查询建立匹配索引；权限与数据范围计算以批量查询加载后在内存合并，禁止逐节点/逐角色循环查询；每次请求的模块间调用通过公开接口一次获取所需数据；在 1,000 权限项、50 并发场景下压测验证平均≤2 秒、失败率<1%。权限与数据范围不写入 Redis 缓存；Redis 仅用于会话、验证码与频率限制。
- 失败处理：数据库或模块接口异常时默认拒绝（fail closed），不返回业务数据；权限查询异常记录 ERROR 日志并告警。
## 5. 影响与约束
- 正确性提升：权限与数据范围始终反映数据库最新状态，角色停用、权限取消、菜单停用、用户角色与数据范围变化对后续请求立即生效，不依赖会话刷新或缓存失效；相同输入结果确定可重复。
- 性能与容量：每次受保护请求增加数据库查询次数与连接压力，必须通过索引、批量查询、连接池与压测验证性能基线；若未来需要缓存优化，必须新 ADR 并保持即时一致性。
- 可用性：授权判断依赖 MySQL 可用性，数据库故障时默认拒绝受保护操作，符合安全优先原则；健康检查与告警覆盖数据库连接与慢查询。
- 模块边界：权限与数据范围计算由 MOD-ROLE 通过 IF 接口调用 MOD-USER（用户角色）、MOD-MENU（菜单生效状态）、MOD-DEPT（部门层级）与本地表完成，不跨模块直接查表；所有调用必须登记在 TD-RBAC-001 §7。
- 前端约束：菜单与按钮显示使用 IF-ROLE-13 返回集合，前端 v-permission 指令与路由守卫只负责显示与导航控制，不代替服务端校验；无权限页面显示无权限结果。
<!-- ctx:end -->
<!-- ctx:ADR-0008 -->
## 3. 选定方案
选定方案 B：首版仅使用用户令牌接入并记录对《接口设计规范》5.1 的偏离与补偿控制，状态：已采纳；决策日期：2026-12-30。
- 接入方式与身份：业务项目前端经底座登录接口获取用户令牌并在内存持有；业务项目后端携带 Authorization 请求头用户令牌调用底座能力接口（IF-AUTH-09、IF-ROLE-09 至 IF-ROLE-13、IF-CONFIG-10、IF-CONFIG-17），调用方身份只来自认证上下文中的用户令牌，不得由业务项目传用户标识替代认证。
- 首版限制：不提供服务身份、接入方自助登记、接口白名单与按接入方限流；所有对业务项目开放的接口均可被内网中持有有效用户令牌的调用方访问，前提是该用户自身拥有相应权限与数据范围。
- 偏离记录（《接口设计规范》5.1，必须条款）：偏离点为“服务之间的调用使用项目约定的服务身份标识”。原因：首版范围以用户认证与 RBAC 闭环为主，上游明确排除接口级独立授权配置界面，单人加 Agent 交付且无运营多接入方管理诉求；新增接入方登记与凭证管理会扩展首版数据模型、管理端与运维流程。影响：无法按接入方吊销或收窄可调用接口集合，审计只能归因到用户、来源地址与操作时间，无法直接归因到接入方应用。补偿控制：底座接入接口仅对企业内网开放；由接入规范与运维配置维护接入方清单、来源地址白名单与可调用接口范围；用户令牌不落地浏览器持久存储、不入 URL 与日志、不放入查询参数；来源地址与用户标识写入访问/操作/登录日志；对同一来源地址的异常调用量、未授权尝试与高频失败触发告警；结合 RBAC 默认拒绝、数据范围判定与全量审计约束越权风险。验证依据：接入规范评审核对可调用接口范围与安全约束；安全测试覆盖内网未登记来源、无效/越权用户令牌、来源地址与用户标识审计日志记录及异常调用告警触发；运维演练核对接入方清单、来源地址白名单与 CORS 来源白名单配置；下一版本按方案 A 补齐服务身份与接口白名单时补充对应验证记录。复审与补齐条件：引入第二个及以上外部业务项目、需要按接入方授权/限流/吊销或下一版本规划时，按方案 A 补齐服务身份与接口白名单并更新本 ADR。
- 信任边界：业务项目前端不在底座信任边界内；业务项目后端位于底座信任边界内但属于不同安全域，其用户令牌不与将来引入的服务身份互换；底座不共享数据库、不内嵌模块。
- 跨域边界：仅允许已登记接入方来源的跨域请求，CORS 来源白名单随接入登记维护并由运维配置，禁止通配来源。
## 5. 影响与约束
- 安全影响：接入接口必须仅在企业内网暴露，来源地址白名单与可信代理配置需正确落地，防止任意内网主机调用；令牌不得写入 URL、日志、浏览器持久存储或跨系统长期保存；对异常调用与越权尝试配置告警并纳入运维巡检。
- 接入规范约束：交付的接入规范与初始化说明必须包含接入方清单维护方式、来源地址白名单、可调用接口范围（按 IF 编号与 API 文档映射）、CORS 来源白名单、令牌传递与内存保存要求及异常上报渠道；可调用接口范围不得超出 TD-RBAC-001 §4.6 定义的五类场景。
- 审计约束：首版操作审计不记录 app_id；来源地址与用户标识必须进入登录/操作审计与访问日志，供异常追溯；后续引入服务身份时需同步扩展审计字段与错误语义。
- 版本与评审约束：本 ADR 记录的偏离在下一版本或接入项目超过一个时必须复审；若变更为引入服务身份/接口白名单，须新建替代 ADR 并同步接口、数据、运维与测试设计。
<!-- ctx:end -->
<!-- ctx:API-RBAC-001 -->
## 2. 接口详情
### 2.1 统一响应信封
|字段|类型|可空|说明|
|---|---|---|---|
|code|integer|否|业务结果码：0 表示成功，非 0 为六位整数错误码（如 100001）|
|message|string|否|结果说明，成功时为 success；失败时为具体失败原因|
|data|object\|null|是|业务数据载荷，失败或无数据时为 null|
|traceId|string|否|链路追踪标识，与响应头 X-Trace-Id 关联|
#### API-RBAC-001-01 生成一次性图形验证码
- 接口项：IF-AUTH-01；方法与路径：POST /v1/auth/captcha；operationId：createCaptcha
- 幂等：豁免幂等键（路径包含契约豁免关键字 captcha；响应为一次性验证码图片与标识，不可重放缓存）
- 请求参数：无
- 请求体：无
- 响应 data：CaptchaResponse（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110005（429 请求过于频繁，请稍后重试）
- 行为说明：按来源地址限流 30 次/分钟并限制单实例生成并发上限 20；服务端每次请求生成新的 captchaId 与图形验证码图片，不按来源地址去重；同一 captchaId 仅可提交一次登录（无论成功或失败立即失效并删除）；客户端可在有效期内持有同一 captchaId 用于一次登录提交，共享同一来源地址的多个登录者各自获得独立 captchaId 且互不消费（TD-RBAC-001 v1.7 §7 IF-AUTH-01 已明确该口径为客户端持有未过期 captchaId 用于一次登录提交，服务端不按来源去重）；Redis 不可用时失败关闭返回 100007；成功返回一次性验证码标识与 PNG Base64 图片，TTL 为当前安全策略 captchaExpireMinutes。
#### API-RBAC-001-02 登录认证
- 接口项：IF-AUTH-02；方法与路径：POST /v1/auth/login；operationId：login
- 幂等：豁免幂等键（路径包含契约豁免关键字 login；登录为一次性认证动作，不重放首次响应）
- 请求参数：无
- 请求体：LoginRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：LoginResponse（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110001（400 验证码无效或已过期）、110002（401 账号或密码错误）、110003（401 账号已停用）、110004（401 账号已锁定，剩余 {remainingMinutes} 分钟）、110005（429 请求过于频繁，请稍后重试）
- 行为说明：依次执行频率限制、验证码校验、账号存在且启用、锁定状态与密码匹配校验；密码到期或需强制改密时仍登录成功并在响应 flags 中返回 passwordExpired 或 passwordChangeRequired；失败响应不返回令牌与用户数据。
#### API-RBAC-001-03 退出登录
- 接口项：IF-AUTH-03；方法与路径：POST /v1/auth/logout；operationId：logout
- 幂等：豁免幂等键（路径包含契约豁免关键字 logout；退出为会话状态迁移，原会话失效后重复调用返回 401）
- 请求参数：无
- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）
- 行为说明：在单一 MySQL 本地事务将当前会话状态更新为 LOGOUT 并写退出登录日志；事务提交后清理 Redis 活跃索引，失败按 ADR-0003 重试、告警与待补偿，不阻断退出成功响应。
#### API-RBAC-001-09 会话校验与认证上下文解析
- 接口项：IF-AUTH-09；方法与路径：GET /v1/auth/session；operationId：getSessionContext
- 幂等：GET 查询接口不要求幂等键；按令牌摘要校验并刷新最后活动时间 TTL（节流写回 auth_session）
- 请求参数：无
- 请求体：无
- 响应 data：SessionContext（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）
- 行为说明：校验 Authorization 中的不透明令牌摘要、Redis 活跃会话索引与空闲/绝对有效期，并复核 auth_session 为 ACTIVE 且未过期、用户存在且启用；返回当前用户身份与强制改密/密码过期标记；未登录、过期、失效或 Redis 不可用拒绝。密码过期或强制改密状态下仍允许调用本接口获取标记，便于跳转改密页面；业务受保护操作仍按 110006/110007 拒绝。本接口按令牌摘要刷新最后活动时间 TTL 并按不超过 60 秒节流写回 auth_session，属于《接口设计规范》2.2“GET 不得产生副作用”的已知例外，不修改业务数据。
#### CaptchaResponse
图形验证码响应
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|captchaId|string|否|是|图形验证码标识，一次性使用，登录时回传|
|imageBase64|string|否|是|PNG 图形验证码图片的 Base64 内容，不带 data URI 前缀|
|expireSeconds|integer|否|是|验证码有效秒数（captchaExpireMinutes 乘以 60）|
#### LoginRequest
登录请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|loginAccount|string|否|是|登录账号|
|password|string|否|是|登录密码（仅当次校验使用，不写入日志、审计与幂等快照）|
|captchaId|string|否|否|IF-AUTH-01 返回的图形验证码标识；未提交、为空或不匹配时由业务校验返回 110001|
|captchaCode|string|否|否|用户输入的图形验证码文本；未提交、为空、不匹配或重复使用时由业务校验返回 110001|
#### LoginUser
当前登录用户摘要
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|userId|string|否|是|用户标识|
|loginAccount|string|否|是|登录账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***）|
|realName|string|否|是|姓名（姓名默认脱敏：保留姓氏（首字符），其余字符替换为 *，如 张*）|
|deptId|string|否|是|归属部门标识|
#### LoginResponse
登录成功响应；token 不进入日志和幂等快照
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|token|string|否|是|高熵随机不透明会话令牌；仅本次响应返回，客户端仅存内存并放入 Authorization 请求头，不写入 URL、日志或浏览器持久存储|
|expiresAt|string|否|是|会话绝对失效时间（ISO 8601 带 +08:00 偏移）|
|passwordChangeRequired|boolean|否|是|是否须先修改密码（首次登录或管理员重置密码后为 true）|
|passwordExpired|boolean|否|是|密码是否已过期|
|user|LoginUser|否|是||
#### SessionContext
当前会话认证上下文
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|userId|string|否|是|当前用户标识|
|loginAccount|string|否|是|当前登录账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***）|
|realName|string|否|是|当前用户姓名（姓名默认脱敏：保留姓氏（首字符），其余字符替换为 *，如 张*）|
|deptId|string|否|是|当前用户归属部门标识|
|passwordChangeRequired|boolean|否|是|是否须先修改密码|
|passwordExpired|boolean|否|是|密码是否已过期|
<!-- ctx:end -->
<!-- ctx:API-RBAC-003 -->
## 2. 接口详情
### 2.1 统一响应信封
|字段|类型|可空|说明|
|---|---|---|---|
|code|integer|否|业务结果码：0 表示成功，非 0 为六位整数错误码（如 100001）|
|message|string|否|结果说明，成功时为 success；失败时为具体失败原因|
|data|object\|null|是|业务数据载荷，失败或无数据时为 null|
|traceId|string|否|链路追踪标识，与响应头 X-Trace-Id 关联|
#### API-RBAC-003-09 当前用户权限标识集合查询
- 接口项：IF-ROLE-09；方法与路径：GET /v1/authz/permissions；operationId：getCurrentPermissions
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：CurrentPermissions（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：实时查询启用角色权限项并集并只返回生效节点；内置超级管理员返回全部生效菜单与按钮权限标识；无启用角色返回空数组；供管理端与业务项目使用。
#### API-RBAC-003-10 当前用户数据范围计算
- 接口项：IF-ROLE-10；方法与路径：GET /v1/authz/data-scope；operationId：getCurrentDataScope
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：CurrentDataScope（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按启用角色数据范围并集实时计算，完整算法与用例见 API-RBAC-003 §2.2：任一启用角色为 ALL 或拥有内置超级管理员角色时 all=true、includeSelf=true、deptIds=[]（对有效归属判定允许）；否则 deptIds 为 DEPT_AND_CHILDREN（经 IF-DEPT-05 展开用户所属部门及全部下级）、DEPT（用户所属部门）与 CUSTOM（仅所选部门本身）部门集合的并集去重；存在启用角色范围为 SELF 且最终 deptIds 不含当前用户所属部门时 includeSelf=true，若 SELF 与包含本人所属部门的部门范围合并则收敛为 deptIds 且 includeSelf=false；无启用角色返回 all=false、includeSelf=false、deptIds=[]。SELF+DEPT 返回本部门范围（all=false、includeSelf=false、deptIds=[用户所属部门]，AC-ROLE-02-09）。
#### API-RBAC-003-11 数据范围判定
- 接口项：IF-ROLE-11；方法与路径：GET /v1/authz/data-scope/check；operationId：checkDataScope
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|ownerDeptId|query|string（十进制数字标识）|是|数据归属部门标识；无归属时传 0；与 ownerUserId 同时为 0 时无论数据范围均判定拒绝|
|ownerUserId|query|string（十进制数字标识）|是|数据归属用户标识；无归属时传 0；与 ownerDeptId 同时为 0 时无论数据范围均判定拒绝|
- 请求体：无
- 响应 data：DataScopeCheckResult（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按当前用户数据范围返回 allowed，判定公式与真值规则见 API-RBAC-003 §2.2：若 ownerDeptId 与 ownerUserId 同时为 "0"，无论 all 取何值均为 allowed=false（最高优先级）；否则 allowed = all || (includeSelf && ownerUserId 等于当前用户标识) || (ownerDeptId 不等于 "0" 且 deptIds 包含 ownerDeptId)；任一条件成立为 true，否则 false。ownerUserId="0" 时本人条件不成立，ownerDeptId="0" 时部门条件不成立。供 MOD-USER 按标识写操作前置校验及业务项目后端过滤业务数据；MOD-USER 须在目标用户归属为空或判定失败时拒绝；身份只取自认证上下文，拒绝不返回目标数据。
#### API-RBAC-003-12 服务端权限校验
- 接口项：IF-ROLE-12；方法与路径：GET /v1/authz/permission-check；operationId：checkPermission
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|permissionCode|query|string|是|待校验的权限标识（模块:资源:操作）|
- 请求体：无
- 响应 data：PermissionCheckResult（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按权限标识实时校验当前用户权限，默认拒绝：拥有对应生效权限或内置超级管理员角色返回 200 与 allowed=true；无权限返回 HTTP 403 与 100003，不返回业务数据。
#### API-RBAC-003-13 当前用户可见菜单与按钮树查询
- 接口项：IF-ROLE-13；方法与路径：GET /v1/authz/menus；operationId：getCurrentMenus
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：CurrentMenus（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按当前用户权限标识集合过滤生效菜单与按钮并构造树，同级按 displayOrder 升序、createTime 升序、menuId 升序；可见菜单与按钮的全部生效祖先目录/菜单节点一并保留以维持树层级（目录 permissionCode 为 null、不作为权限项且不计入 IF-ROLE-09 权限标识集合）；无任何可见后代且自身无权限的空目录不返回；无可见节点返回 menus=[]；内置超级管理员显示全部生效菜单与按钮（含其生效祖先目录）；仅作显示控制，受保护操作仍由 IF-ROLE-12 校验。
#### CurrentPermissions
当前用户权限标识集合
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|permissionCodes|array<string>|否|是|当前用户生效权限标识集合（去重）；无启用角色为空数组；内置超级管理员返回全部生效菜单与按钮权限标识|
#### CurrentDataScope
当前用户合并后的数据范围
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|all|boolean|否|是|数据范围是否为全部；为 true 时 includeSelf 固定为 true、deptIds 为空数组且对有效归属（ownerDeptId 与 ownerUserId 不同时为 0）判定一律允许|
|includeSelf|boolean|否|是|归属用户为当前用户的数据是否允许；all=true 时为 true；仅当存在启用角色范围为 SELF 且最终 deptIds 不含当前用户所属部门时为 true（SELF 与包含本人所属部门的部门范围合并时收敛为 deptIds，不应再置 true）|
|deptIds|array<string>|否|是|允许的归属部门标识集合（ALL 以外各启用角色部门范围并集去重：DEPT_AND_CHILDREN 为用户所属部门及全部下级、DEPT 为用户所属部门、CUSTOM 为所选部门本身）；all=true 时为空数组|
#### DataScopeCheckResult
数据范围判定结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|allowed|boolean|否|是|判定结果：true 允许，false 拒绝|
#### PermissionCheckResult
权限校验通过结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|permissionCode|string|否|是|被校验的权限标识|
|allowed|boolean|否|是|校验结果；仅允许时返回 200，拒绝时返回 HTTP 403 与 100003|
#### MenuTreeNode
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|menuId|string|否|是|菜单节点标识|
|parentId|string|否|是|上级节点标识，根级为 0|
|menuName|string|否|是|节点名称|
|menuType|string(DIRECTORY/MENU/BUTTON)|否|是|节点类型：DIRECTORY 目录、MENU 菜单、BUTTON 按钮|
|permissionCode|string\|null|是|是|权限标识（模块:资源:操作）；目录为 null，菜单与按钮必填|
|displayOrder|integer|否|是|同级显示顺序，正整数|
|enableStatus|string(ENABLED/DISABLED)|否|是|节点状态|
|version|integer|否|是|乐观锁版本号|
|createTime|string|否|是|创建时间|
|children|array<MenuTreeNode>|否|是|子节点列表，无子节点为空数组|
#### CurrentMenus
当前用户可见菜单与按钮树（含维持层级的生效祖先目录）
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|menus|array<MenuTreeNode>|否|是|当前用户可见且生效的菜单与按钮树；包含维持层级所需的全部生效祖先目录/菜单节点（目录 permissionCode 为 null 且权限集合不含目录）；无可见后代且无权限的空目录不返回；无可见节点为空数组|
<!-- ctx:end -->
<!-- ctx:API-RBAC-006 -->
## 2. 接口详情
### 2.1 统一响应信封
|字段|类型|可空|说明|
|---|---|---|---|
|code|integer|否|业务结果码：0 表示成功，非 0 为六位整数错误码（如 100001）|
|message|string|否|结果说明，成功时为 success；失败时为具体失败原因|
|data|object\|null|是|业务数据载荷，失败或无数据时为 null|
|traceId|string|否|链路追踪标识，与响应头 X-Trace-Id 关联|
#### API-RBAC-006-10 按字典类型编码获取启用字典项
- 接口项：IF-CONFIG-10；方法与路径：GET /v1/dictionaries/{dictTypeCode}/items；operationId：getEnabledDictItems
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictTypeCode|path|string|是|字典类型编码|
|pageNum|query|integer|否|页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001|
|pageSize|query|integer|否|每页条数，默认 20，最大 200|
- 请求体：无
- 响应 data：EnabledDictItemPage（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：仅返回启用字典类型下的启用字典项，按 displayOrder 升序、dictItemId 升序分页；字典类型停用或不存在时返回 total=0 与空列表；供管理端与业务项目使用。
#### API-RBAC-006-17 按参数编码读取参数值
- 接口项：IF-CONFIG-17；方法与路径：GET /v1/params/by-code/{paramCode}；operationId：getParamByCode
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|paramCode|path|string|是|参数编码|
- 请求体：无
- 响应 data：ParamValueResult（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160013（409 参数已停用）
- 行为说明：启用参数返回参数值；停用参数返回 HTTP 409 与 160013（参数已停用）且不返回参数值；不存在返回 HTTP 404 与 100004；供管理端与业务项目使用。
#### EnabledDictItem
启用字典项
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|itemValue|string|否|是|字典项值|
|itemLabel|string|否|是|字典项标签|
|displayOrder|integer|否|是|显示顺序|
#### EnabledDictItemPage
按字典类型编码读取启用字典项响应
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|total|integer|否|是|启用字典项总数|
|list|array<EnabledDictItem>|否|是|启用字典项列表；类型停用或不存在时为空数组|
#### ParamValueResult
按参数编码读取结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|paramCode|string|否|是|参数编码|
|paramName|string|否|是|参数名称|
|paramValue|string|否|是|参数值（仅启用参数返回）|
<!-- ctx:end -->
<!-- ctx:DB-RBAC-001 -->
## 2. 表清单
全部 17 张表均为首版新增业务表；每张表仅由所属模块读写，无数据库外键与级联。DDL 中的表/字段注释与 §3、§4 保持一致。数据库 riccon_rbac 另由 Flyway 迁移工具创建 1 张迁移元数据表 flyway_schema_history（非业务表，结构由 Flyway 管理，不纳入本表清单与 17 张业务表 DDL；权限与回滚见 §8、§9）。
|表名|用途|
|---|---|
|user_account|MOD-USER；用户主数据、状态、初始超级管理员标记与归属部门（敏感）|
|user_role|MOD-USER；用户与角色关联关系（敏感）|
|role_info|MOD-ROLE；角色主数据、内置标记与数据范围类型（内部）|
|role_menu|MOD-ROLE；角色与菜单/按钮权限项关联（内部）|
|role_data_scope_dept|MOD-ROLE；角色自定义数据范围部门集合（内部）|
|menu_node|MOD-MENU；目录、菜单与按钮权限项树节点（内部）|
|dept_node|MOD-DEPT；部门树节点，根部门受保护（内部）|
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
## 3. 字段定义
本节逐表列出全部字段的名称、类型、可空性、默认值与含义，字段定义与 §2 DDL 完全一致；所有表与字段均有注释，状态/类型/标志字段注释列全取值；可空字段仅 auth_credential.lock_until_time（未锁定）、auth_session.invalid_time（会话仍有效）、menu_node.permission_code（目录无权限标识，MySQL 唯一索引允许多个 NULL 但相同非 NULL 权限标识仅允许一条未删除记录）。密码、验证码、令牌明文不落库；审计表不存储密码、验证码、令牌等敏感值；审计快照记录真实非凭据业务值，姓名/登录账号在查询、详情展示层按 §7.3 脱敏；布尔含义字段统一 is_ 前缀。
### 3.1 全部表字段定义
|表|字段|类型|可空|默认值|说明|
|---|---|---|---|---|---|
|auth_credential|user_id|BIGINT UNSIGNED|否|无|用户标识，逻辑关联 user_account.id|
|auth_session|user_id|BIGINT UNSIGNED|否|无|用户标识，逻辑关联 user_account.id|
|user_account|id|BIGINT UNSIGNED|否|无|主键|
|user_account|login_account|VARCHAR(64)|否|无|登录账号，创建后不可修改，未删除记录全局唯一，删除时置为空串|
|user_account|real_name|VARCHAR(64)|否|无|姓名，删除时置为空串|
|user_account|dept_id|BIGINT UNSIGNED|否|0|归属部门标识，逻辑关联 dept_node.id，正常用户必填大于 0，删除时置为 0|
|user_account|enable_status|TINYINT UNSIGNED|否|1|账号状态：1 启用，2 停用|
|user_account|is_initial_admin|TINYINT UNSIGNED|否|0|是否初始超级管理员：0 否，1 是|
|user_account|version|INT UNSIGNED|否|0|乐观锁版本号|
|user_account|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|user_account|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|user_account|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|user_account|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|user_role|id|BIGINT UNSIGNED|否|无|主键|
|user_role|user_id|BIGINT UNSIGNED|否|无|用户标识，逻辑关联 user_account.id，删除用户时置为 0|
|user_role|role_id|BIGINT UNSIGNED|否|无|角色标识，逻辑关联 role_info.id，删除用户时置为 0|
|user_role|version|INT UNSIGNED|否|0|乐观锁版本号|
|user_role|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|user_role|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|user_role|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|user_role|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|role_info|id|BIGINT UNSIGNED|否|无|主键|
|role_info|role_name|VARCHAR(64)|否|无|角色名称，未删除记录全局唯一|
|role_info|role_code|VARCHAR(64)|否|无|角色编码，未删除记录全局唯一，创建后不可修改|
|role_info|enable_status|TINYINT UNSIGNED|否|1|角色状态：1 启用，2 停用|
|role_info|data_scope_type|TINYINT UNSIGNED|否|4|数据范围类型：1 全部，2 本部门及子部门，3 本部门，4 仅本人，5 自定义部门|
|role_info|remark|VARCHAR(500)|否|空串|角色说明或备注|
|role_info|is_builtin|TINYINT UNSIGNED|否|0|是否内置超级管理员角色：0 否，1 是|
|role_info|version|INT UNSIGNED|否|0|乐观锁版本号|
|role_info|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|role_info|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|role_info|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|role_info|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|role_menu|id|BIGINT UNSIGNED|否|无|主键|
|role_menu|role_id|BIGINT UNSIGNED|否|无|角色标识，逻辑关联 role_info.id|
|role_menu|menu_id|BIGINT UNSIGNED|否|无|菜单或按钮节点标识，逻辑关联 menu_node.id|
|role_menu|version|INT UNSIGNED|否|0|乐观锁版本号|
|role_menu|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|role_menu|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|role_menu|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|role_menu|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|role_data_scope_dept|id|BIGINT UNSIGNED|否|无|主键|
|role_data_scope_dept|role_id|BIGINT UNSIGNED|否|无|角色标识，逻辑关联 role_info.id|
|role_data_scope_dept|dept_id|BIGINT UNSIGNED|否|无|自定义数据范围部门标识，逻辑关联 dept_node.id|
|role_data_scope_dept|version|INT UNSIGNED|否|0|乐观锁版本号|
|role_data_scope_dept|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|role_data_scope_dept|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|role_data_scope_dept|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|role_data_scope_dept|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|menu_node|id|BIGINT UNSIGNED|否|无|主键|
|menu_node|parent_id|BIGINT UNSIGNED|否|0|上级节点标识，0 表示根级，逻辑关联 menu_node.id|
|menu_node|menu_name|VARCHAR(64)|否|无|节点名称，同一上级下未删除记录唯一|
|menu_node|menu_type|TINYINT UNSIGNED|否|1|节点类型：1 目录，2 菜单，3 按钮（应用必须显式写入，默认 1 仅兜底）|
|menu_node|permission_code|VARCHAR(100)|是|NULL|权限标识，格式 模块:资源:操作；菜单与按钮必填且在未删除记录全局唯一，目录为 NULL|
|menu_node|display_order|INT UNSIGNED|否|1|同级显示顺序，正整数，同序按创建时间升序|
|menu_node|enable_status|TINYINT UNSIGNED|否|1|节点状态：1 启用，2 停用|
|menu_node|version|INT UNSIGNED|否|0|乐观锁版本号|
|menu_node|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|menu_node|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|menu_node|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|menu_node|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|dept_node|id|BIGINT UNSIGNED|否|无|主键|
|dept_node|parent_id|BIGINT UNSIGNED|否|0|上级部门标识，0 表示根部门无上级，逻辑关联 dept_node.id|
|dept_node|dept_name|VARCHAR(64)|否|无|部门名称，同一上级下未删除记录唯一|
|dept_node|display_order|INT UNSIGNED|否|1|同级显示顺序，正整数，同序按创建时间升序|
|dept_node|remark|VARCHAR(500)|否|空串|部门备注|
|dept_node|is_root|TINYINT UNSIGNED|否|0|是否根部门：0 否，1 是|
|dept_node|version|INT UNSIGNED|否|0|乐观锁版本号|
|dept_node|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|dept_node|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|dept_node|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|dept_node|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
## 4. 索引设计
全库索引名遵循 uk_字段名、idx_字段名 命名（含表名与字段顺序），索引名长度均不超过 64 个字符；主键约束统一为 PRIMARY KEY (id)，两张审计日志分区表为 PRIMARY KEY (id, operate_time)。每表二级索引不超过 5 个；唯一索引均基于业务唯一键（逻辑删除表包含 delete_token），无 is_deleted 唯一索引；引用其他表标识的字段均有索引覆盖；未在区分度低的单列上建立索引。所有被索引的字符串列长度均不超过 100 字符（permission_code、item_value、param_code、interface_code、idempotency_key 为 VARCHAR(100)，其余索引字符串列更短），满足《MySQL 数据库设计规范》6.3 对超过 100 字符字段使用前缀索引的前置条件不成立，故使用完整列索引保持唯一性语义。
### 4.1 索引清单
|索引名|表|字段|类型|
|---|---|---|---|
|uk_user_account_login_account_delete_token|user_account|login_account, delete_token|唯一索引|
|idx_user_account_dept_id_create_time_id|user_account|dept_id, create_time, id|普通索引|
|idx_user_account_create_time_id|user_account|create_time, id|普通索引|
|uk_user_role_user_id_role_id_delete_token|user_role|user_id, role_id, delete_token|唯一索引|
|idx_user_role_role_id_is_deleted|user_role|role_id, is_deleted|普通索引|
|uk_role_info_role_name_delete_token|role_info|role_name, delete_token|唯一索引|
|uk_role_info_role_code_delete_token|role_info|role_code, delete_token|唯一索引|
|idx_role_info_create_time_id|role_info|create_time, id|普通索引|
|uk_role_menu_role_id_menu_id_delete_token|role_menu|role_id, menu_id, delete_token|唯一索引|
|idx_role_menu_menu_id_is_deleted|role_menu|menu_id, is_deleted|普通索引|
|uk_role_data_scope_dept_role_id_dept_id_delete_token|role_data_scope_dept|role_id, dept_id, delete_token|唯一索引|
|idx_role_data_scope_dept_dept_id_is_deleted|role_data_scope_dept|dept_id, is_deleted|普通索引|
|uk_menu_node_permission_code_delete_token|menu_node|permission_code, delete_token|唯一索引|
|uk_menu_node_parent_id_menu_name_delete_token|menu_node|parent_id, menu_name, delete_token|唯一索引|
|idx_menu_node_parent_id_display_order_create_time_id|menu_node|parent_id, display_order, create_time, id|普通索引|
|uk_dept_node_parent_id_dept_name_delete_token|dept_node|parent_id, dept_name, delete_token|唯一索引|
|idx_dept_node_parent_id_display_order_create_time_id|dept_node|parent_id, display_order, create_time, id|普通索引|
### 4.2 核心查询与索引对应
所有 SQL 均使用参数绑定（? 占位），禁止拼接外部输入、禁止 SELECT *、单条 SQL 关联表不超过 3 张、IN 元素不超过 1,000 个、批量插入/更新单批不超过 500 条；**列表与分页接口**返回多行查询单页不超过 200 条；菜单树/部门树按 §1.2 的 8.5 边界说明全量加载≤5,000/≤2,000 低增长节点在内存构树，不按列表分页。禁止在索引列使用左/全模糊 LIKE 或函数。筛选语义统一：用户列表 login_account/real_name 与字典项列表 item_label 按包含关系筛选，且由应用层执行包含匹配（SQL 不在任何列使用 LIKE/函数，不登记 8.6 偏离）；字典项列表 item_value 按精确等值筛选；数据范围由应用层按 IF-ROLE-10/IF-ROLE-11 合并后转换为可索引条件：全部/部门集合走可选 dept_id IN，仅本人（data_scope_type=4）走主键 id = ?，空范围（无启用角色）不发起查询直接返回空分页与 total=0。无账号/姓名包含筛选时使用数据库侧确定性分页 WHERE is_deleted = 0 [AND enable_status = ?] [AND id = ? 或 dept_id IN ...] ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?（pageSize≤200，total 用同条件 COUNT(*)；部门集合≤1,000 单查询，>1,000 时按每批≤1,000 拆为互斥分支的 UNION ALL 派生表，外层统一 ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ? 并用外层 SELECT COUNT(*)）；有账号/姓名包含筛选时 SQL 仅含 is_deleted = 0、可选 enable_status、仅本人 id = ?、部门≤1,000 时的 dept_id IN（部门>1,000 时不构造超限 IN，部门归属在应用层过滤）及键集条件 (create_time, id) < (?, ?)，按 ORDER BY create_time DESC, id DESC LIMIT 200 全局分批读取，应用层做包含匹配（账号/姓名同时传入时按 AND 组合）、统计 total 并截取请求页；正常规模按 TD §6.2 用户≤10,000（约 50 批×200），**超过 10,000 时继续按每批≤200 键集读取直至候选耗尽并输出 WARN/触发容量告警，禁止静默截断或固定 50 批截断**；每批 SQL 返回≤200 行、不一次性读取全表。角色、菜单、部门、字典类型、参数列表的 name/code/status 等字段按精确等值，字典项列表按 DQ-18（item_value 精确等值、item_label 应用层包含匹配），用户状态等值；审计日志操作人按 operator_account 精确等值（不按 operator_id 筛选），登录日志账号按 login_account 精确等值，来源地址精确等值，模块类型/操作类型/结果状态/事件类型按枚举编码等值，时间范围为 operate_time 区间；审计查询 total 采用 §6.2 封顶计数口径。下表为设计期静态核对结果；峰值数据量的单分区 EXPLAIN 抽样、多分区默认查询、用户列表应用层包含筛选分批路径、封顶 total 与 50 并发压测阶段见 §6.3。
|编号|场景与接口项|过滤条件|排序/分页|预期使用索引|设计核对|
|---|---|---|---|---|---|
|DQ-01|登录账号查询与用户状态复核|user_account WHERE login_account = ? AND is_deleted = 0|单行|uk_user_account_login_account_delete_token（前缀 login_account）|唯一键兜底重复创建；查询只取 id、enable_status、real_name、dept_id|
|DQ-02|凭证读取、失败计数、锁定更新与重置密码|auth_credential WHERE user_id = ?；凭证更新 WHERE id = ? AND version = ?；重置密码在同一本地事务按 user_account WHERE id = ? AND version = ? 校验并更新 user_account.version = version + 1，同时更新 auth_credential 并 auth_credential.version = version + 1|单行|uk_auth_credential_user_id；主键|失败计数与状态按主键加 version 乐观锁更新；重置密码以 user_account.version 作为对外乐观锁版本并返回更新后的 version，auth_credential.version 同步递增|
|DQ-05|用户列表与数据范围过滤|数据范围先由应用层按 IF-ROLE-10/11 合并：全部/部门集合→可选 dept_id IN；仅本人（data_scope_type=4）→AND id = ?（主键）；空范围（无启用角色）→不发起查询直接空分页 total=0。无包含筛选：user_account WHERE is_deleted = 0 [AND enable_status = ?] [AND id = ? 或 dept_id IN (≤1,000)] ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?；部门集合>1,000 按每批≤1,000 拆为互斥分支 UNION ALL 派生表，外层同排序分页；有账号/姓名包含筛选：SQL 仅按 is_deleted=0/可选状态/id = ?（仅本人）/可选 dept_id IN≤1,000/(create_time, id) < (?, ?) 键集条件 ORDER BY create_time DESC, id DESC LIMIT 200 分批读取，应用层包含匹配（账号、姓名参数按 AND 组合，无 SQL LIKE/函数/OR）并统计 total|无包含筛选 LIMIT ? OFFSET ?（pageSize≤200，offset≤10,000）；有包含筛选内部键集每批 LIMIT 200（非外部 API 游标）|无包含筛选：idx_user_account_dept_id_create_time_id（部门过滤）、idx_user_account_create_time_id（数据范围全部/排序）、主键（仅本人）；有包含筛选：idx_user_account_create_time_id（全局排序与键集）、主键（仅本人）|SQL 不使用模糊匹配或函数、无 OR 跨无索引列、不设上游未定义的创建时间下界条件；所有 SQL 返回≤200 行，禁止一次性读取全表；正常用户规模≤10,000（约 50 批×200），超过 10,000 时继续键集分批至耗尽并 WARN/容量告警、禁止静默截断；G3 以 10,000 用户边界、超限行为与 50 并发验证 P95/失败率，不达标按 CR/ADR 引入外部游标或检索服务；仅本人与空范围口径响应 G2 Critic Minor 3|
|DQ-06|用户角色与权限集合实时计算|user_role WHERE user_id = ? AND is_deleted = 0；角色按主键批量；role_menu WHERE role_id IN (...) AND is_deleted = 0；menu_node WHERE id IN (...) AND is_deleted = 0|批加载，无 N+1|uk_user_role_user_id_role_id_delete_token、主键、uk_role_menu_role_id_menu_id_delete_token、主键|每请求实时查询，禁止授权缓存；批查询关联表不超过 3 张；菜单生效状态按父子链在应用内存合并|
|DQ-07|数据范围计算与判定|user_role 按用户取启用角色；role_info 按主键取数据范围；role_data_scope_dept WHERE role_id IN (...) AND is_deleted = 0；dept_node WHERE is_deleted = 0 取子树|批加载|主键、uk_role_data_scope_dept_role_id_dept_id_delete_token、idx_dept_node_parent_id_display_order_create_time_id|部门树按 parent_id 与 display_order, create_time 排序；自定义部门仅含所选 DeptId 本身|
|DQ-08|菜单树与部门树查询|WHERE is_deleted = 0；按节点 ID 校验父子链；权限标识唯一性校验按 permission_code 查未删除节点|ORDER BY parent_id, display_order, create_time, id 后在内存构树|uk_menu_node_permission_code_delete_token、idx_menu_node_parent_id_display_order_create_time_id、idx_dept_node_parent_id_display_order_create_time_id|按 §1.2 8.5 边界说明：完整层级树一次加载全部匹配节点（菜单/按钮≤5,000、部门≤2,000，低增长基线），不递归逐层查询、不按列表分页；is_deleted 在扫描时过滤|
|DQ-09|角色列表、详情与删除关联校验|role_info WHERE is_deleted = 0；名称/编码精确查唯一键；user_role WHERE role_id = ? AND is_deleted = 0|ORDER BY create_time DESC, id DESC|uk_role_info_role_code_delete_token、uk_role_info_role_name_delete_token、idx_role_info_create_time_id、idx_user_role_role_id_is_deleted|角色表 ≤1,000 行为小表；关联用户计数按 role_id 索引统计|
|DQ-10|菜单删除清理与部门删除引用校验|menu_node WHERE parent_id = ? AND is_deleted = 0；role_menu WHERE menu_id = ? AND is_deleted = 0；受影响角色 role_info WHERE id IN (...) AND is_deleted = 0；dept_node WHERE parent_id = ? AND is_deleted = 0；user_account WHERE dept_id = ? AND is_deleted = 0；role_data_scope_dept WHERE dept_id = ? AND is_deleted = 0|计数/批量逻辑删除/受影响角色版本递增|uk_menu_node_parent_id_menu_name_delete_token、idx_role_menu_menu_id_is_deleted、uk_dept_node_parent_id_dept_name_delete_token、idx_user_account_dept_id_create_time_id、idx_role_data_scope_dept_dept_id_is_deleted|有下级/归属/引用即拒绝删除；菜单删除经 IF-ROLE-15 清理 role_menu 时在同一事务内将受影响角色（去重）的 role_info.version 加 1 并记录受影响角色数审计；逻辑删除按条件更新并写审计|
上述组合索引均为等值/范围查询路径而非低区分度单列索引，选择性、执行计划与多分区默认查询效果在 G3 以代表性数据与 EXPLAIN 复核，如不满足再按变更流程评估其他组合索引或调整索引清单。
## 5. 参照关系
全库不建立数据库外键与级联；下表参照关系均由应用层在事务或公开接口（TD §7）中校验并维护，禁止跨模块直接表访问（TD §4.2、§4.3）。
|来源表.字段|目标表.字段|关系|删除/变更联动|完整性保障方式|
|---|---|---|---|---|
|auth_credential.user_id|user_account.id|1 对 1（随用户存续）|删除用户时同一本地事务经 IF-AUTH-13 物理删除凭证行；新增/改密经 IF-AUTH-10、IF-AUTH-12 更新凭证；重置密码由 IF-USER-06 在同一事务校验并递增 user_account.version，同时经 IF-AUTH-12 更新凭证并递增 auth_credential.version|MOD-AUTH 独占读写；凭证唯一键 user_id；应用校验用户存在|
|auth_session.user_id|user_account.id|1 对 N|停用/删除/重置密码经 IF-AUTH-11 同一事务标记会话失效；删除用户后 7 天内由会话清理物理删除|MOD-AUTH 独占读写；session_status 与 invalid_time 复核；应用校验用户状态|
|user_account.dept_id|dept_node.id|N 对 1|部门有归属用户时经 IF-USER-11 拒绝删除；删除用户时 dept_id 置 0 清空归属|MOD-USER 只存标识；部门存在性经 IF-DEPT-05 校验|
|user_role.user_id|user_account.id|N 对 1|删除用户时同一事务逻辑删除关联行并覆盖 user_id=0、role_id=0、delete_token=id；编辑用户替换角色时逻辑删除旧关联|MOD-USER 独占读写；唯一键 (user_id, role_id, delete_token)；角色校验经 IF-ROLE-16|
|user_role.role_id|role_info.id|N 对 1|角色存在关联用户时经 IF-USER-10 拒绝删除；角色停用不删除关联但权限计算忽略停用角色|MOD-USER 存标识，MOD-ROLE 按 IF-USER-12 读取；无跨模块 SQL|
|role_menu.role_id|role_info.id|N 对 1|删除角色时同一事务逻辑删除角色菜单关联；内置角色禁止删除|MOD-ROLE 独占读写；唯一键 (role_id, menu_id, delete_token)|
|role_menu.menu_id|menu_node.id|N 对 1|删除菜单/按钮时经 IF-ROLE-15 同一事务逻辑删除关联、将受影响角色（去重）role_info.version 加 1 并返回受影响角色数；菜单停用时权限计算忽略其及下级|MOD-MENU 调用 IF-ROLE-15；菜单生效性经 IF-MENU-06 校验|
|role_data_scope_dept.role_id|role_info.id|N 对 1|删除角色时同一事务逻辑删除其自定义部门关联|MOD-ROLE 独占读写；唯一键 (role_id, dept_id, delete_token)|
|role_data_scope_dept.dept_id|dept_node.id|N 对 1|部门被自定义数据范围引用时经 IF-ROLE-14 拒绝删除|MOD-ROLE 存标识；部门存在性经 IF-DEPT-05 校验|
|menu_node.parent_id|menu_node.id|自引用树 N 对 1（根级为 0）|有子节点拒绝删除；禁止移动到自身或下级，父节点须满足类型约束|MOD-MENU 独占读写；应用循环校验与层级校验；parent_id=0 表示根级|
|dept_node.parent_id|dept_node.id|自引用树 N 对 1（根部门为 0）|根部门不可删除、不可调整上级；有下级拒绝删除；禁止成环|MOD-DEPT 独占读写；应用循环校验；is_root=1 保护根部门|
## 8. 变更与回滚
### 8.1 变更触发条件与执行方式
- 触发条件：首版基线初始化（V1 基线迁移脚本由 Flyway 版本化迁移管理，发布流水线在应用启动前执行）；任何表结构、字段、索引、分区或权限变更；测试/预发环境迁移失败、发布冒烟失败、核心流程异常、数据错误、初始化数据异常或核心接口错误率超过日常水平 2 倍且持续 5 分钟。
- 迁移规范：脚本纳入版本管理并按顺序编号，已执行脚本不得修改，修正以新脚本追加；建库前置由迁移账号在发布流水线执行显式建库语句 CREATE DATABASE IF NOT EXISTS riccon_rbac DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs;（禁止继承服务器默认排序规则）；首版基线迁移按 §6.3 使用 Flyway Java 迁移按部署当月动态生成审计分区（禁止使用静态过期分区基线），发布前在测试环境演练并校验当前月已覆盖（按上界覆盖口径）、单表在线分区总数≤10（两表合计≤20），检查下一月已覆盖与剩余缓冲分区数并将剩余缓冲<2 或下一月未覆盖触发 P1 告警与应急流程；riccon_rbac_migrator 按 §9.1/§9.4 默认锁定、仅发布单窗口临时解锁授权并到期自动 KILL/REVOKE/ACCOUNT LOCK 与留存授权回收记录；Flyway 迁移元数据表 riccon_rbac.flyway_schema_history 由迁移账号在发布流水线创建并维护，属迁移元数据而非业务表，应用账号仅 SELECT 只读用于启动时校验迁移版本、不自动建表/改表；应用账号与迁移账号分离；执行前完成全量备份或确认可恢复备份，评估受影响行数与锁表时间，预计锁表超过 1 秒或数据超过 500 万行时使用在线变更方式；生产变更须独立评审并留存执行、核对记录（《MySQL 数据库设计规范》第 9、10.3 章）。
- 发布顺序：发布前配置快照与 MySQL 全量备份及恢复校验 → 启动 MySQL → 发布流水线执行 Flyway 迁移（创建/更新 flyway_schema_history 并按部署月动态生成审计分区后执行基线迁移）并核对 17 张业务表、1 张迁移元数据表、权限初始化以及按上界覆盖口径当前月已覆盖（未覆盖则阻断）与单表在线分区总数≤10（两表合计≤20）；下一月已覆盖与剩余缓冲分区数≥1 纳入发布前检查与 P1 告警，未覆盖/不足时先按 §6.3 应急流程补齐再发布 → 启动 Redis → 部署后端（启动校验迁移版本与当前月分区自检，执行 IF-USER-09 幂等初始化，校验根部门/内置角色/初始账号及凭证）→ 部署管理端 → 发布后冒烟；失败即停止后续步骤（TD §12）。
### 8.2 回滚步骤与数据恢复
1. 触发回滚后停止发布流水线与流量接入，按发布前配置快照恢复环境变量、密钥版本引用、HTTPS 证书与连接池/线程池配置并逐项核对生效值；本项目无特性开关，不涉及开关恢复。
3. 若为首次发布失败且确认无需保留本次业务数据，可使用与迁移脚本同版本管理的回滚脚本（由迁移账号执行）在维护窗口删除本 DB 的 17 张业务表及 Flyway 迁移元数据表（无外键，按模块分组逆序执行 DROP TABLE IF EXISTS：audit_operation_log、audit_login_log、platform_idempotency_record、role_data_scope_dept、role_menu、role_info、menu_node、dept_node、user_role、user_account、user_init_marker、auth_credential、auth_session、auth_security_policy、config_dict_item、config_dict_type、config_param，最后删除 flyway_schema_history）；执行前必须已完成备份并确认不影响其他库；禁止在生产保留业务数据时直接执行删除。
5. 若存在上一构建版本则重新部署上一版本并重新执行初始化校验与验收冒烟；回滚过程与结果写入发布记录，记录操作者、时间、命令、备份位置、恢复结果与剩余风险。归档清理不可逆，执行前必须完成归档文件校验与备份，归档失败不执行清理。
<!-- ctx:end -->
<!-- ctx:UIUX-RBAC-001 -->
## 1. 信息架构
### 1.2 导航结构与访问控制
- 一级导航共 7 项、最多 2 级：用户管理、角色管理、菜单管理、部门管理、认证与会话（在线会话、安全策略）、系统配置（字典管理、参数管理）、审计日志（页内「操作审计 / 登录日志」双标签）。审计日志两个标签共用页面访问权限 sys:audit:query，因此合并为一个一级导航与一个页面（Q-UIUX-06）。
- 导航树由当前用户可见菜单与按钮树接口（API-RBAC-003-13 menus）生成：只显示生效节点及其生效祖先目录；无可见后代且自身无权限的空目录不显示；菜单与按钮同级按 displayOrder 升序、createTime 升序、menuId 升序。按钮显示由当前用户权限集合（API-RBAC-003-09 permissionCodes）与路由守卫控制，服务端权限校验与数据范围判定始终是最终边界。
- 不设仪表盘首页：登录成功且无强制改密要求时进入第一个可见叶子菜单；无任何可见菜单时显示 P12 无权限页（Q-UIUX-06）。
- 当前位置同时用侧边栏高亮（左侧 --ric-nav-indicator-width 指示条 + 浅底 + 字重 + aria-current="page"）与顶栏面包屑「Riccon RBAC / 一级项 / 当前页面」标识；点击叶子菜单后焦点移动到页面 H1。
- 路由守卫顺序：先调用会话上下文校验会话；未登录或返回 100002 时清空内存令牌，跳转 P01 并提示「会话已过期或已失效，请重新登录。」（保留原目标前端路由，不携带令牌）；若 passwordChangeRequired 或 passwordExpired 为 true，仅允许访问 P02 与退出登录，访问其他路由重定向 P02 并提示对应强制改密原因；路由权限不满足时进入 P12；业务接口返回 100003 时，在页面内给出持久无权限提示并保留当前数据（若为路由级直达则显示 P12）。
- 权限实时生效：角色停用、权限项取消、菜单停用、用户角色变更后无需重新登录；下一次接口返回 100003 或导航请求返回后，前端重新加载权限集合与可见菜单并更新导航与按钮显示（不缓存授权结果）。
- 顶栏包含当前位置面包屑、用户菜单（修改密码、退出登录）；首版仅亮色主题，不提供主题切换（Q-UIUX-07）。
## 2. 交互稿
### 2.1 全局交互规则
- **页面结构与主操作**：每页有且只有一个 H1 与一个主要操作按钮（位于页头右侧；无权限时主操作隐藏，此时页面无主按钮）；每页顶部先说明页面目的，再展示与当前任务直接相关的信息和操作；危险操作使用危险色且不与主操作相邻；行内操作使用文字按钮并始终可见，不依赖悬停出现。
- **反馈时限**：任何操作触发后 100 毫秒内出现可见状态变化（按下、聚焦、选中、加载指示）；预计超过 1 秒的异步动作显示加载指示并禁用重复触发；预计超过 3 秒的动作（导出 CSV、超大列表加载）显示进度或说明文字；成功结果使用 4 秒自动消失的轻提示（role="status"）并同步界面变化；失败与需要用户处理的信息使用页内或弹窗内的持久提示（role="alert"），说明发生了什么与下一步动作，不自动消失。加载期间禁止重复触发并保留用户输入。
- **表单规则**：标签统一置于字段上方并始终可见，必填字段使用星号标记（aria-hidden="true"）并设置 required / aria-required="true"；失焦执行单字段校验，提交执行全量校验；错误显示在对应字段旁并说明修正方法，同时在错误摘要中汇总；提交失败保留全部输入并将焦点移至错误摘要；离开有未保存修改的抽屉、页面或切换角色抽屉标签前弹出确认框「放弃未保存的修改？」（默认焦点「继续编辑」）；密码字段使用 type="password" 与正确的 autocomplete，允许密码管理器与粘贴，禁止回显到提示、URL、日志或浏览器存储。
- **防重复提交、幂等与并发**：所有写操作提交期间按钮禁用并带加载指示与 aria-busy="true"，提交中不可通过 Esc 或遮罩关闭弹窗；非豁免写接口携带请求头 Idempotency-Key（8 至 64 字符），每次用户新提交生成新键（如随机 UUID 或等长随机串），仅网络失败重试同一请求体时复用原键，成功后清理；前端不得将幂等键展示在界面或写入 URL。若响应头 Idempotent-Replay: true，视为重放响应而非本次新操作生效：普通写操作提示「该请求已处理（重放响应），未重复执行操作。」并刷新数据；修改密码/重置密码/新增用户的重放提示「本次提交此前已处理，未再次执行该操作；密码类操作请以重新登录验证结果为准。」且不得宣称新密码已生效。编辑、状态、分配、数据范围与删除请求携带当前 version；409 且错误码 100005 统一按资源状态冲突处理：带 version 的表单/列表写操作提示「数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。」并提供「刷新数据」按钮（刷新后重新回填最新值）；无编辑输入的确认类操作（删除、停用等）去掉「你的输入已保留」并提示刷新列表确认最新状态；无 version 的写操作（新增表单、强制下线、修改密码等）按各页专用文案处理，其中新增表单提示「请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。」且不显示「刷新数据」按钮；409 且错误码 100006 时提示「请求参数与上次提交不一致，请关闭后重新操作。」；网络异常或超时提示「网络异常，未能完成请求。请检查网络后重试。」并提供重试。
- **时间与显示格式**：界面时间统一按 UTC+8 显示为 YYYY-MM-DD HH:mm:ss；提交接口时转换为带 +08:00 偏移的 ISO 8601 字符串；时间范围筛选的开始时间包含、结束时间不包含，界面在筛选区说明「开始时间（含）」「结束时间（不含）」；未指定时间范围时按接口口径查询当前全部在线日志分区，界面提示「未指定时间范围时查询当前全部在线日志分区；结束时间不包含在本查询内。」。
- **数据掩码与敏感信息**：用户姓名、登录账号与审计账号在列表与详情中默认脱敏：登录账号保留首字符与末字符、中间替换为 ***，长度不足 3 时全部显示 ***（如 z***n、ab 显示为 ***）；姓名保留首字符、其余替换为 *（如 张*）；审计操作审计 targetName 对象为用户时按姓名脱敏（如 张*），姓名为空时回退为账号脱敏；变更前后值与扩展信息由服务端脱敏后返回，前端只读展示不还原。完整信息/完整账号仅在用户主动点击具备权限的按钮后经授权接口获取，仅显示在弹窗/抽屉内且关闭即清除，不缓存、不写入本地存储、不进入日志或 Toast；查看动作自带审计提示。密码、验证码、令牌永远不以明文显示、不回显、不写入前端日志或持久存储。
- **确认对话框统一规则（Q-UIUX-08）**：删除用户/角色/菜单节点/部门/字典类型/字典项/参数、停用用户/角色/菜单节点/参数、重置用户密码、强制下线、导出 CSV、退出登录、放弃未保存修改均使用模态确认；标题包含操作对象名称，正文说明后果与是否可恢复；确认按钮使用动词（如「删除用户」「停用角色」「重置密码」「强制下线」「导出 CSV」「退出登录」），危险或不可逆操作使用危险色；取消按钮固定为「取消」（放弃未保存场景为「继续编辑」）；打开时默认焦点在取消/继续编辑按钮，Tab 在弹窗内循环，Esc 仅在非提交中可关闭，关闭后焦点返回触发元素；启用、保存、查询类操作不弹确认框，提交后给出加载与结果反馈。
### 2.2 核心业务流程
```mermaid
flowchart TD
  A["打开登录页 P01"] --> B["请求图形验证码"]
  B -->|失败| B1["页内错误条与重新加载按钮"]
  B --> C["输入登录账号、密码、图形验证码并勾选个人信息处理告知"]
  C --> D{"前端必填与告知勾选校验"}
  D -->|未通过| D1["字段旁错误与错误摘要，保留输入"]
  D -->|通过| E["提交登录，按钮加载并禁用"]
  E -->|110001| E1["提示验证码无效或已过期，清空验证码并刷新"]
  E -->|110002| E2["提示账号或密码错误，清空密码与验证码并刷新"]
  E -->|110003/110004| E3["提示账号已停用/账号已锁定剩余分钟，清空验证码并刷新（captchaId 已消耗）"]
  E -->|110005| E4["提示请求过于频繁，保留账号、密码、验证码输入与当前 captchaId（未消耗）"]
  E -->|成功且 passwordChangeRequired 或 passwordExpired| F["进入修改密码 P02 强制模式"]
  E -->|成功| G["加载当前用户权限集合与可见菜单"]
  G -->|无可见菜单| H["显示无权限页 P12"]
  G -->|有可见菜单| I["进入第一个可见叶子菜单"]
  F --> J["修改密码成功，恢复已授权功能并进入首个可见菜单或原目标页"]
```
```mermaid
flowchart TD
  A["P03 用户管理"] --> B["输入筛选项并查询，显示已选条件与排序说明"]
  A --> C["新增用户抽屉"]
  C --> D["失焦单字段校验与提交全量校验"]
  D -->|失败| D1["字段旁错误与错误摘要，保留输入"]
  D -->|通过| E["提交成功，关闭抽屉，轻提示并刷新列表"]
  A --> G["编辑用户抽屉：登录账号只读，状态只读并提交当前状态"]
  A --> H["停用用户确认框，默认焦点取消"]
  A --> I["重置密码弹窗：新密码与确认密码，成功提示会话失效与首次改密"]
  A --> J["删除用户确认框：说明个人信息清除与会话失效且不可恢复"]
  A --> K["查看完整信息：仅具备敏感数据查看权限时显示，成功显示完整信息与审计提示"]
```
```mermaid
flowchart TD
  A["P04 角色管理"] --> B["新增角色抽屉：基本信息、权限项、数据范围"]
  A --> C["配置已有角色抽屉：基本信息、权限项、数据范围三个标签独立保存"]
  C --> C1["权限项：仅生效菜单与按钮可勾选，目录不参与授权"]
  C --> C2["数据范围：全部、本部门及子部门、本部门、仅本人、自定义部门"]
  C2 --> C21["自定义部门至少选择一个部门，保存后对关联用户后续访问立即生效"]
  A --> D["停用角色确认框：关联用户无需重新登录即时失去该角色效果"]
  A --> E["删除角色：关联用户数大于 0 时禁用并说明；内置角色全部操作禁用"]
```
```mermaid
flowchart TD
  A["P11 审计日志"] --> B{"标签页"}
  B -->|操作审计| C["按时间范围、操作人、模块、操作类型、结果筛选"]
  B -->|登录日志| D["按账号、时间范围、来源地址、结果、事件类型筛选"]
  C --> E["列表倒序分页：浅翻页偏移不超过 10000，封顶或超限时使用 nextCursor 游标继续"]
  D --> E
  E --> F["详情抽屉只读展示；查看完整账号需敏感数据查看权限并留痕"]
  E --> G["导出 CSV 确认框：展示筛选摘要、完整账号与留痕说明"]
  G --> H["流式下载；失败保留筛选并提示失败原因与重试入口"]
```
### 2.3 逐页交互规则
#### P03 用户管理
- 筛选区：登录账号（loginAccount，包含筛选，输入最大长度 64）、姓名（realName，包含筛选，最大长度 64）、归属部门（deptId，树下拉，选项包含所选部门及全部下级部门，默认「全部部门」）、状态（enableStatus，全部/启用/停用）；「查询」「清除全部筛选」、已选条件 chips、排序说明「排序：创建时间降序」。部门选项由部门树接口（API-RBAC-005-01，需 sys:dept:list）加载；若无该权限或加载失败，部门筛选禁用并显示占位「部门选项加载失败/无权限，已显示用户列表。」提供「重试加载」。
- 列表：列「用户」（realName 脱敏 + loginAccount 脱敏 + isInitialAdmin=true 时显示「初始超级管理员」徽标）、「归属部门」（deptName）、「角色」（roles[].roleName，空时显示「—」）、「状态」（enableStatus 徽标：启用/停用）、「操作」。行操作：查看完整信息（仅 sys:sensitive-data:view 显示）、编辑（sys:user:update）、重置密码（sys:user:reset-password）、停用/启用（sys:user:status）、删除（sys:user:delete）；无写权限时隐藏写操作并进入只读模式。
- 受保护禁用：isInitialAdmin=true 的行「停用」「删除」禁用并显示原因「初始超级管理员不可停用、不可删除」；当前登录用户对应行「删除」禁用并显示原因「当前登录用户不可删除」；禁用按钮通过 aria-describedby 关联原因文本。
- 新增用户抽屉：标题「新增用户」；字段：登录账号（必填，唯一）、姓名（必填）、归属部门（必填，部门树选择，需 sys:dept:list）、角色（多选，仅可选启用角色，零个或多个；选项来自角色列表 API-RBAC-003-01 需 sys:role:list，按 enableStatus=ENABLED、pageSize=200 循环翻页加载全部启用角色（以返回 total 判断结束，容量 ≤1,000，最多 5 次请求），加载中角色选择器禁用并显示「正在加载角色选项…」，无启用角色显示「暂无可分配角色」并允许零个角色提交；缺少 sys:role:list 时禁用选择并显示「缺少角色查询权限，暂不可选择角色」（不显示重试按钮，重试无法改变权限）；有权限但加载失败时禁用选择并显示「角色选项加载失败，请重试。」与「重试加载」）、初始密码 + 确认初始密码（客户端只校验必填与两次一致，不发确认密码字段）；状态仅显示「启用」默认值（新增默认启用）；按钮「创建用户」/「取消」。若归属部门选项不可用，归属部门字段禁用并说明原因且「创建用户」按钮禁用；若仅角色选项不可用，提示原因并以空 roleIds 集合提交。提交 API-RBAC-002-03 字段：loginAccount、realName、deptId、roleIds、initialPassword。成功关闭抽屉，轻提示「用户已创建，首次登录须修改密码。」并刷新列表；失败保留输入并按字段显示 120001/120006/120007/120008/120009/110008/110009/110010；该新增操作无 version，100005 按 §5.5 ② 提示「请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。」并保留输入，不显示「刷新数据」按钮。
- 编辑用户抽屉：标题「编辑用户”；字段：登录账号只读并提示「登录账号创建后不可修改」；姓名、归属部门、角色可编辑（角色选项加载方式同新增）；状态只读显示当前 enableStatus 并提示「状态变更请在列表中通过启用或停用操作完成」；归属部门或角色选项不可用时保留当前 deptId 与当前 roleIds 原值回显并禁用对应选择器，保存时原样提交当前 deptId 与 roleIds；编辑提交时原样携带当前 enableStatus 与 version（loginAccount 可省略），调用 API-RBAC-002-04；成功轻提示「用户信息已保存。」并刷新。若服务端返回 120002（传入登录账号与当前不一致）按提示处理；正常界面不提交变更后的登录账号。
- 重置密码弹窗：标题「重置用户「{realName}」的密码」；说明「重置后该用户全部在线会话立即失效，下次登录须先修改密码；此操作将记录操作审计（不含密码值）。」；字段新密码 newPassword、确认新密码（客户端校验必填与一致），按钮「取消」「重置密码」（默认焦点取消）；提交 API-RBAC-002-06 字段 newPassword、version（行当前 version）；成功轻提示「已重置用户「{realName}」的密码，其全部在线会话已失效，下次登录须先修改密码。」并用响应 userId、version 更新行版本；110008/110009/110010 字段提示，失败保留输入。
- 停用/启用：停用使用确认框，标题「停用用户「{realName}」？」，正文「停用后该用户将无法登录，其全部在线会话立即失效。你可以在之后重新启用该账号。」确认「停用用户」，默认焦点取消；启用不弹确认框，点击后按钮加载并直接提交。两者均调用 API-RBAC-002-05 携带 enableStatus 与 version，成功更新行状态与版本并给出轻提示；停用成功提示包含会话已失效，启用成功提示「已启用用户「{realName}」，该用户可恢复登录。」；120003 停用初始超级管理员时按服务端拒绝提示。
- 删除用户：确认框标题「删除用户「{realName}」？」，正文「删除后该用户的账号、姓名、部门与角色关联将被清除，全部在线会话立即失效且不可恢复；历史审计记录按保留要求留存。」确认「删除用户」；调用 API-RBAC-002-07，携带 version 查询参数与幂等键；120004/120005 显示服务端保护原因；成功后轻提示并刷新列表。
- 查看完整信息：仅当具备 sys:sensitive-data:view 时显示按钮；点击调用 API-RBAC-002-08（豁免幂等键，不发送幂等头），弹窗标题「用户完整信息」，加载中显示「正在获取完整信息…」，说明「本次查看将记录操作审计（操作类型：查看完整信息）。」，成功显示 loginAccount、realName 完整值与持久提示「本次查看已记录操作审计（操作类型：查看完整信息）。」；100003 显示「无权限查看完整信息，本次尝试将记录失败操作审计。」；100008 显示「操作审计记录写入失败，未返回完整信息，请稍后重试。」且不显示完整值；404 提示目标不存在并刷新列表。
#### P12 无权限 403
- 页面结构：应用外壳内主内容区居中卡片（宽 --ric-layout-result-card-width；无任何可见菜单时全屏显示，保留退出登录入口，不显示侧栏导航）；标题「无权限访问」；说明「当前账号缺少访问该页面所需的权限{，例如 sys:user:list}。如需访问，请联系管理员为你的角色授予对应权限。」；主按钮「返回上一个可用页面」，危险文字按钮「退出登录」（确认框）；无可见菜单时显示说明与链接「修改密码」。不提供自动重试，权限判定失败按默认拒绝呈现。
- 返回规则与无可用页：「返回上一个可用页面」的确定性落点按以下优先级：①本次浏览器会话内最近一次通过路由守卫且当前仍在可见菜单/可访问路由集合内的非 P01/P02/P12 站内页面（仅保存在会话内存状态）；②否则为当前账号第一个可见叶子菜单（按 §1.2 导航排序）。不使用 history.back()，不返回被拒绝路由或站外页面。无任何可见菜单时显示说明「当前账号暂无可访问的管理菜单。你仍可修改本人密码或退出登录。」与链接「修改密码」；此时主按钮「返回上一个可用页面」保持可见但禁用（disabled 且 aria-disabled="true"）并附原因「当前账号暂无可访问的管理页面」，仅保留「修改密码」链接与「退出登录」。403 页面不显示具体服务端堆栈或内部信息。
### 2.4 字段与契约映射表
下表列出界面字段与上游 camelCase 契约字段的对应关系；接口来源以 API 编号登记，不列 HTTP 路径或数据库结构。显示时按 §2.1 与 §5.6 的脱敏、时间与枚举规则处理。
|范围|界面字段/位置|契约字段（camelCase）|类型、枚举或格式|接口来源（API 编号）|说明|
|---|---|---|---|---|---|
|公共请求|分页参数|pageNum、pageSize|integer；pageNum 默认 1 从 1 开始；pageSize 默认 20、最大 200|API-RBAC-001-04、002-01、003-01、006-01/06/11、007-01/02|非审计列表偏移量 (pageNum-1)*pageSize 不超过 10000；审计查询另支持 cursor、nextCursor|
|公共请求|令牌与追踪|Authorization: Bearer 请求头、Idempotency-Key 请求头、可选 X-Trace-Id|令牌仅内存持有；Idempotency-Key 8 至 64 字符，非豁免写接口必填|全部接口|不将令牌或幂等键拼入 URL 或请求体；响应 traceId 仅用于排障展示，不展示给用户为主信息|
|公共响应|统一响应信封|code、message、data、traceId|code integer，成功 0，失败为六位错误码；message string；data object 或 null；traceId string|全部接口|失败时 data 为 null；界面按 code 映射文案，message 用于服务端细化原因展示|
|P03 用户|列表筛选|loginAccount、realName、deptId、enableStatus|账号/姓名包含筛选（最大长度 64）；deptId 为十进制字符串且包含下级；enableStatus 枚举 ENABLED/DISABLED|API-RBAC-002-01|数据范围外用户不返回|
|P03 用户|列表与详情字段|userId、loginAccount、realName、deptId、deptName、roles、roleId、roleName、enableStatus、isInitialAdmin、version、createTime、updateTime|roles 为数组；账号与姓名默认脱敏；version integer；时间为 ISO 8601|API-RBAC-002-01、002-02|列表按 createTime 降序、userId 降序稳定分页；界面不展示密码字段|
|P03 用户|新增用户请求|loginAccount、realName、deptId、roleIds、initialPassword|deptId 字符串必填；roleIds 为字符串数组可空，上限 1000；initialPassword writeOnly|API-RBAC-002-03|确认初始密码仅为前端校验字段，不提交；roleIds 选项来自 API-RBAC-003-01 按 enableStatus=ENABLED、pageSize=200 循环翻页全量加载（容量 ≤1,000，最多 5 页）；响应 userId、version|
|P03 用户|编辑/启停请求|loginAccount（只读）、realName、deptId、roleIds、enableStatus、version|编辑请求 enableStatus 必填（提交当前值不变）；启停请求 enableStatus、version|API-RBAC-002-04、002-05|启停响应 userId、enableStatus、version；编辑响应 userId、version|
|P03 用户|重置密码请求|newPassword、version|newPassword writeOnly；version 为用户当前记录乐观锁版本|API-RBAC-002-06|确认密码不提交；响应 userId、version|
|P03 用户|查看完整信息|userId、loginAccount、realName|响应为完整明文；需 sys:sensitive-data:view；成功与失败均审计|API-RBAC-002-08|豁免幂等键；100008 表示审计写入失败、不返回完整信息|
|全局枚举映射|界面状态、类型与范围标签|ENABLED/DISABLED；DIRECTORY/MENU/BUTTON；ALL/DEPT_AND_CHILDREN/DEPT/SELF/CUSTOM；SUCCESS/FAILURE；AUTH/USER/ROLE/MENU/DEPT/CONFIG/AUDIT；CREATE/UPDATE/DELETE/ENABLE/DISABLE/ASSIGN_PERMISSION/UPDATE_DATA_SCOPE/RESET_PASSWORD/UPDATE_SECURITY_POLICY/FORCE_LOGOUT/CHANGE_PASSWORD/VIEW_FULL_INFO/EXPORT；LOGIN_SUCCESS/LOGIN_FAILURE/LOGOUT/FORCE_LOGOUT；OPERATION_LOG/LOGIN_LOG；USER/ROLE/MENU/DEPT/DICT_TYPE/DICT_ITEM/PARAM/SECURITY_POLICY/AUDIT_LOG/SESSION|枚举值为大写字符串编码，界面仅显示中文标签并保留原值用于请求与筛选|各模块 API|具体中文标签见 §5.6；界面不向用户展示枚举英文原值|
## 3. 视觉稿
### 3.1 视觉方向
采用 Data-Dense Dashboard 与 Swiss 克制的管理后台视觉方向：浅灰画布、白色内容表面、深色窄侧栏、清晰的网格与对齐，以字号、字重、边框与留白表达层级；不使用渐变背景、玻璃拟态、装饰性插画、营销式 Hero、超大圆角、重阴影、emoji 图标或无意义动效。首版仅亮色主题，不支持暗色主题与主题切换；无位图、无插画、无海报（Q-UIUX-07）。视觉稿以本规范 §3 的令牌化样式规则、§3.6 低保真结构与 §4 标注/状态表共同交付，不产出 Figma/Sketch 源文件或海报插画；可交互原型参考目录不属于受管交付物。
### 3.2 布局与断点
|断点|宽度范围|布局规则|导航与操作可达性|防溢出策略|
|---|---|---|---|---|
|桌面端|大于等于 --ric-breakpoint-desktop|左侧固定 --ric-layout-sidebar-width 侧栏 + 顶部 --ric-layout-header-height 顶栏；主内容区最大宽 --ric-layout-content-max、左右内边距 --ric-space-24；筛选区多列排布；表格展示完整列；抽屉宽 --ric-layout-drawer-width（角色配置等宽抽屉 --ric-layout-drawer-wide）；模态框宽 --ric-layout-dialog-width 居中|全部操作可见；主操作固定页头右侧；行内操作文字按钮高 --ric-control-height-sm，可点击区不小于 --ric-hit-target-min 见方；危险操作在操作列右侧并用间距隔离|表格内容自动换行，长文本 overflow-wrap 换行不撑破布局；抽屉/弹窗内容区独立滚动，底部按钮固定且保留内边距|
|平板端|--ric-breakpoint-tablet 至 --ric-breakpoint-desktop 以下（不含桌面端下界）|侧栏收为抽屉式（带遮罩），内容区边距 --ric-space-16；筛选字段 2 列网格；表格隐藏次要列并在首列副行或详情抽屉展示；字典主从在小于 --ric-breakpoint-split 时上下堆叠，大于等于 --ric-breakpoint-split 左右排布（左栏 --ric-layout-dict-list-width-compact）；安全策略表单 2 列；抽屉宽不超过视口宽或 --ric-layout-drawer-wide|顶栏显示菜单按钮；主操作保持在页头右侧；操作列按钮可换行；控件高度不小于 --ric-control-height（触控设备不小于 --ric-touch-min）|表头不换行，正文可换行；隐藏列信息可在副行/详情查看；无页面级横向滚动|
|移动端|小于 --ric-breakpoint-tablet|侧栏为 off-canvas 抽屉（宽取 --ric-layout-mobile-nav-width 与 --ric-layout-dict-list-width-compact 的较小值）；内容区边距 --ric-space-12；筛选字段单列全宽；表格转卡片列表（每行一张卡，字段为标签+值）；字典主从上下堆叠；安全策略单列；抽屉/弹窗全屏或近全屏（宽度为视口宽减 --ric-space-24）|主操作在页头保持可见并可换行；行操作在卡片底部换行排列，每按钮高度不小于 --ric-touch-min、间距不小于 --ric-space-8；分页按钮不小于 --ric-touch-min|文本 overflow-wrap 自动换行；卡片模式消除横向滚动；弹窗内容可滚动，底部按钮固定并留滚动内边距|
200% 缩放与重排：在 --ric-breakpoint-desktop 宽桌面窗口缩放至 200% 时，等效 CSS 视口约 --ric-layout-drawer-wide 量级，切换为移动/小平板流式布局（侧栏抽屉、表格卡片化、表单单列、抽屉全屏或近全屏），内容完整可用、无重叠、无固定高度截断；设计最小宽度为 --ric-layout-min-width，更长文本容器高度自适应。
### 3.3 色彩与对比度（亮色主题）
|角色|令牌示例|颜色值|对比度或用途说明|
|---|---|---|---|
|主色|--ric-color-primary-default、--ric-color-primary-hover、--ric-color-primary-active、--ric-color-primary-subtle|#0369A1、#075985、#0C4A6E、#E0F2FE|主按钮白字对 #0369A1 为 5.93:1；悬停 #075985；按下 #0C4A6E；浅底配文字 #075985|
|主色文字与危险实底文字|--ric-color-on-primary、--ric-color-on-danger|#FFFFFF、#FFFFFF|主按钮文字 5.93:1；危险实底按钮 #DC2626 上白字 4.83:1|
|文字|--ric-color-text-primary、--ric-color-text-secondary、--ric-color-text-muted、--ric-color-text-disabled|#0F172A、#475569、#5B6B7F、#7A889B|主文字对白 17.85:1、对画布 16.49:1；次级文字对白 7.58:1、对画布 7.00:1；弱化文字对白 5.45:1、对画布 5.03:1；禁用文字 #7A889B 对禁用底 #EEF2F6 为 3.21:1，仅用于非必要信息且旁附正常文字原因|
|背景与边框|--ric-color-bg-canvas、--ric-color-bg-surface、--ric-color-bg-subtle、--ric-color-bg-sunken、--ric-color-bg-hover、--ric-color-bg-disabled、--ric-color-border-subtle、--ric-color-border-default、--ric-color-border-control|#F4F6F9、#FFFFFF、#F8FAFC、#EEF2F6、#EEF4FA、#EEF2F6；#E2E8F0、#CBD5E1、#7B8A9E|可交互控件边界 #7B8A9E 对白 3.52:1、对画布 3.25:1，满足非文本 3:1；#E2E8F0 与 #CBD5E1 仅用于分隔与非交互容器边框|
|导航|--ric-color-nav-bg、--ric-color-nav-active、--ric-color-nav-text、--ric-color-nav-muted、--ric-color-nav-accent|#0F172A、#1E3A5F、#CBD5E1、#94A3B8、#7DD3FC|侧栏文字 #CBD5E1 对 #0F172A 为 12.02:1；分组弱化文字 #94A3B8 为 6.96:1；当前项白字对 #1E3A5F 为 11.50:1；指示条 #7DD3FC 对侧栏底 10.71:1|
|语义色|--ric-color-success-default/subtle/text、--ric-color-warning-default/subtle/text、--ric-color-danger-default/hover/subtle/text、--ric-color-info-default/subtle/text|成功 #15803D/#ECFDF3/#166534；警告 #B45309/#FFFBEB/#92400E；危险 #DC2626/#B91C1C/#FEF2F2/#991B1B；信息 #0369A1/#E0F2FE/#075985|成功图标对白 5.02:1、成功文字对浅底 6.76:1；警告对白 5.02:1、警告文字对浅底 6.84:1；危险对白 4.83:1、危险文字对浅底 7.60:1；信息文字对浅底 6.59:1；状态均同时使用文字或形状，不以颜色为唯一载体|
|焦点与遮罩|--ric-color-focus-ring、--ric-color-overlay|#0369A1；rgba(15,23,42,.48)|焦点环对画布 5.48:1（不低于 3:1）；遮罩用于模态与抽屉背景隔离|
颜色不单独承载信息：状态徽标使用文字加图形/形状；导航当前项同时使用左侧指示条、加粗文字与背景；错误字段同时使用边框、图标/文本与 aria-invalid；标签页当前项同时使用下划线、字重与 aria-selected。本系统无涨跌数据，涨跌色规则不适用。
### 3.4 字体与排版
|令牌|值|用途|
|---|---|---|
|--ric-font-family-sans|system-ui, -apple-system, "Segoe UI", "PingFang SC", "Microsoft YaHei", "Noto Sans SC", sans-serif|全站界面文本；不打包字体文件，不请求外部字体，依赖系统字体回退栈|
|--ric-font-family-mono|ui-monospace, "Cascadia Code", Consolas, "Courier New", monospace|权限标识、编码、标识符、JSON 快照|
|--ric-font-size-12/14/16/20/24/32|12、14、16、20、24、32px，最小 12px|辅助与表头、正文与控件、分组标题、模态标题、页面 H1、品牌标题；仅此六档|
|--ric-font-letter-spacing-tag|0.02em|小标签字距；不改变字号档位|
|--ric-font-weight-regular/medium/semibold|400、500、600，单页不超过 3 种|正文、标签/表头/强调、标题/按钮|
|--ric-line-height-body/heading/control|1.5、1.25、1.25|正文与表格、标题（1.2 至 1.3 范围内）、单行控件与按钮|
排版规则：正文不设固定高度，长文本自动换行；表格与编码类数字使用等宽并启用等宽数字；不人为增加过宽字距；小标签可使用 --ric-font-letter-spacing-tag 字距但不改变字号档位；页面 H1 使用 --ric-font-size-24 与 --ric-font-weight-semibold，模态标题 --ric-font-size-20 与 --ric-font-weight-semibold，分组标题 --ric-font-size-16 与 --ric-font-weight-semibold，表头 --ric-font-size-12 与 --ric-font-weight-medium，正文 --ric-font-size-14 与 --ric-font-weight-regular，辅助信息 --ric-font-size-12。正文行高 --ric-line-height-body，标题行高 --ric-line-height-heading。
### 3.5 间距、圆角、阴影、布局与动效令牌
|类别|令牌与值|用途|
|---|---|---|
|间距|--ric-space-4/8/12/16/24/32/48/64（4、8、12、16、24、32、48、64px）|全部内外边距与元素间距；不使用梯度外数值|
|圆角|--ric-radius-sm 4px、--ric-radius-md 8px、--ric-radius-pill 999px|控件与标签 4px；卡片、抽屉、模态 8px；状态徽标胶囊形|
|阴影|--ric-shadow-sm 0 1px 2px rgba(15,23,42,.06)、--ric-shadow-md 0 4px 12px rgba(15,23,42,.10)、--ric-shadow-overlay 0 12px 32px rgba(15,23,42,.18)|卡片轻量区分、下拉与轻提示、模态与抽屉；表格不叠阴影|
|边框|--ric-border-width 1px、--ric-focus-width 2px、--ric-focus-offset 2px|控件与容器边框、焦点环宽度与外偏移；焦点环不得移除且对比度不低于 3:1|
|布局|--ric-layout-sidebar-width 240px、--ric-layout-header-height 56px、--ric-layout-content-max 1440px、--ric-layout-drawer-width 480px、--ric-layout-drawer-wide 640px、--ric-layout-dialog-width 480px、--ric-layout-auth-card-width 400px、--ric-layout-result-card-width 560px、--ric-layout-dict-list-width 340px、--ric-layout-dict-list-width-compact 280px、--ric-layout-mobile-nav-width 86vw、--ric-layout-tree-scroll-max 520px、--ric-layout-permission-tree-max 320px、--ric-layout-min-width 360px|外壳、抽屉、模态与卡片宽度、字典主从左栏宽度、移动端抽屉宽度上限、树滚动容器最大高度、最小设计宽度；移动端为视口宽或视口宽减 --ric-space-24|
|断点|--ric-breakpoint-tablet 768px、--ric-breakpoint-split 1024px、--ric-breakpoint-desktop 1280px|以 Sass 常量与构建配置定义用于媒体查询；移动端小于 tablet、平板为 tablet 至 desktop 以下、桌面端大于等于 desktop；字典主从左右分栏在 split 及以上成立|
|导航与标记|--ric-nav-indicator-width 3px、--ric-badge-padding-y 2px|侧栏当前项左侧指示条宽度、状态徽标垂直内边距|
|控件|--ric-control-height 36px、--ric-control-height-sm 32px、--ric-touch-min 44px、--ric-hit-target-min 24px|桌面默认控件高、紧凑控件高、移动端最小触控目标、桌面最小可点击目标|
|图标|--ric-icon-sm 16px、--ric-icon-md 20px、--ric-icon-lg 24px|状态图标、辅助图标与装饰图形的尺寸；首版无独立图标素材，引入 Element Plus 图标组件时须引用对应令牌尺寸，不硬编码|
|动效|--ric-motion-fast 150ms、--ric-motion-base 200ms、--ric-motion-slow 300ms、--ric-motion-ease cubic-bezier(0.2,0,0,1)|悬停/按下/聚焦 150ms；抽屉滑入与模态出现 200ms；Toast 进入 200ms、退出 150ms；不使用超过 500ms 的过渡；配合 prefers-reduced-motion: reduce 将时长降为 0.01ms 并停止骨架闪烁，动效不阻塞操作|
### 3.6 低保真结构示意
```text
桌面端应用外壳（宽度 >= --ric-breakpoint-desktop）
+--------------------------+--------------------------------------------------------+
| RICCON RBAC              | 面包屑：Riccon RBAC / 一级项 / 当前页        用户菜单 |
| 导航（<=7 项）           |--------------------------------------------------------|
|  - 用户管理              | H1 页面标题 + 一句目的说明                    [主操作] |
|  - 角色管理              |--------------------------------------------------------|
|  - 菜单管理              | 筛选区（条件 / 查询 / 清除 / 已选条件 / 排序说明）    |
|  - 部门管理              |--------------------------------------------------------|
|  - 认证与会话            | 数据区（表格卡片：表头浅底 + 行分隔 + 状态徽标 + 操作）|
|     在线会话             |                                                        |
|     安全策略             |                                                        |
|  - 系统配置              |                                           分页条      |
|     字典管理             +--------------------------------------------------------+
|     参数管理             |                                                        |
|  - 审计日志              |                                                        |
+--------------------------+--------------------------------------------------------+

抽屉/弹窗（右侧 --ric-layout-drawer-width 或 --ric-layout-drawer-wide / 居中 --ric-layout-dialog-width）
+--------------------------------------------------+
| 标题（对象明确）                            [关闭] |
| 分组/标签页内容（每组字段 <=8 个，标签置顶）       |
| 错误摘要 / 字段内联错误（持久，不截断）           |
| [取消/次要操作]                       [主操作按钮] |
+--------------------------------------------------+
```
### 3.7 Element Plus 主题映射
项目技术栈固定为 Vue 3 + TypeScript + Element Plus 2.14.10 + Sass 变量覆盖。设计令牌通过 CSS 自定义属性与 Sass 变量落地，并映射到 Element Plus 主题变量：--el-color-primary 对应 --ric-color-primary-default；--el-color-success/warning/danger/info 对应同名语义色；--el-bg-color、--el-bg-color-page、--el-bg-color-overlay 对应 surface、canvas、surface；--el-text-color-primary/regular/secondary 对应 text-primary、text-secondary、text-muted；--el-border-color 对应 --ric-color-border-control（控件），--el-border-color-light/lighter 对应 border-default、border-subtle；--el-font-family 与 --el-font-size-base 对应字体令牌；--el-border-radius-base 对应 --ric-radius-sm；--el-box-shadow-light 与 --el-box-shadow 对应 --ric-shadow-sm 与 --ric-shadow-md；--el-mask-color 对应 --ric-color-overlay。组件仅引用语义令牌，不直接引用色值；不新增字体、图标或主题切换依赖。
## 4. 标注稿
### 4.1 标注规则
所有标注使用令牌名称而非裸数值；复用 Element Plus 组件时标注组件名称，不在既有组件中的业务封装列入 §4.4 新组件清单并说明用途与状态。标注覆盖尺寸、间距、字号、字重、颜色、圆角与阴影；页面/组件状态按 §4.2 的 10 列逐项覆盖，不适用项在单元格写明原因，不删列或改列名。组件级状态按《UI/UX 设计规范》附录 B 在 §4.3 逐项核对。
### 4.2 页面 10 状态标注表
|页面|初始加载|加载中|空数据|部分数据|加载失败|无权限|只读|禁用|长文本|超长列表|
|---|---|---|---|---|---|---|---|---|---|---|
|P03 用户管理|元素：内容区启动态（品牌文本 + 加载指示）；操作：无；文案：「正在校验会话并加载权限…」|元素：页头可见，筛选控件禁用，表格 6 行骨架；操作：等待；文案：无障碍文本「正在加载用户列表…」|元素：表格区域空状态卡；无筛选操作「新增用户」；有筛选操作「清除全部筛选」；文案：「暂无用户」或「没有符合筛选条件的用户」+「调整筛选条件，或清除全部筛选后重试。」|元素：页内警告提示条 + 已返回表格数据；部门选项加载失败时部门筛选禁用并显示占位；抽屉内角色选项加载失败显示局部错误与重试，缺少 sys:role:list 显示缺少权限原因且不提供重试；操作：「重试加载」；文案：「部分数据加载失败：归属部门选项暂不可用，已显示用户列表。」；抽屉角色加载失败「角色选项加载失败，请重试。」或缺少权限「缺少角色查询权限，暂不可选择角色」|元素：整页错误状态卡；操作：「重试」「返回上一个可用页面」；文案：「用户列表加载失败。请检查网络连接，或稍后重试。」|元素：403 状态视图；操作：「返回上一个可用页面」「退出登录」；文案：「无权限访问。当前账号缺少用户管理查询权限（sys:user:list），如需访问请联系管理员授权。」|元素：顶部只读提示条 + 表格；筛选、分页与查看完整信息（若有敏感权限）可用，写操作入口隐藏；文案：「只读模式：当前账号仅可查看用户列表，新增、编辑、启停、重置密码与删除入口已隐藏。」|元素：受保护行操作按钮禁用并附原因文本；操作：其余可行操作可用；文案：初始超级管理员行「初始超级管理员不可停用、不可删除」；当前登录用户行「当前登录用户不可删除」。|元素：姓名、部门名、角色名、备注在单元格与抽屉自动换行，操作列不溢出；操作：同默认；文案：完整展示不截断。|元素：分页器显示总数与每页条数（默认 20，可选 10/20/50/100），表格仅渲染当前页；操作：页码、上一页、下一页、每页条数、筛选；文案：「共 {total} 条」；偏移超 10000 时提示「分页偏移量超出上限，请缩小筛选范围或减少每页条数。」|
|P12 无权限 403|元素：内容区启动态（路由守卫首次解析时）；操作：无；文案：「正在校验访问权限…」|不适用：无权限页为静态判定结果，无需加载数据。|不适用：无权限页无列表或集合数据。|不适用：无权限页为单条判定结果，无局部异步数据。|不适用：权限判定失败按默认拒绝直接呈现无权限状态，不提供重试（GBR-01 默认拒绝）。|元素：403 卡片（标题、说明、缺失权限示例或通用原因、操作按钮）；操作：「返回上一个可用页面」「退出登录」，无可见菜单时「修改密码」链接；文案：「无权限访问。当前账号缺少访问该页面所需的权限。如需访问，请联系管理员为你的角色授予对应权限。」|不适用：本页即无权限结果，无只读数据。|元素：无可用目标时「返回上一个可用页面」按钮禁用并附原因；可用操作：「修改密码」链接（无可见菜单时）、「退出登录」；文案：「当前账号暂无可访问的管理页面」|元素：超长权限标识或原因说明完整换行；操作：同默认；文案：不截断。|不适用：无权限页无列表。|
## 5. 界面文案清单
### 5.1 文案原则
文案说明发生了什么以及用户下一步可以做什么；不使用绝对化用语，不暴露堆栈、SQL、内部路径、令牌、密码或验证码；错误提示保留用户输入；术语与需求一致；服务端返回的 message 用于补充具体字段原因时需按本表语义展示，不直接拼接未过滤的 HTML；时间与枚举按 §5.6 转换后展示。
### 5.2 全局、登录、修改密码与 403 文案
|编号|场景|文案|关联需求/错误码|
|---|---|---|---|
|C-G-03|页面内 403 操作拒绝|「无权限执行该操作。」；敏感查看/导出场景用 C-U-14、C-A-08 等专用文案|GBR-01、100003|
|C-G-04|资源状态冲突 100005|带 version 的表单/列表写操作：「数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。」+ 按钮「刷新数据」；无编辑输入的确认类操作（删除、停用等）去掉「你的输入已保留」；无 version 的写操作（新增表单、强制下线、修改密码等）：「请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试。」（新增表单与修改密码保留输入且不显示「刷新数据」按钮；强制下线刷新列表确认）；不宣称「其他管理员修改」|100005|
|C-G-05|幂等键请求冲突 100006|「请求参数与上次提交不一致，请关闭后重新操作。」|100006|
|C-G-06|网络异常或超时|「网络异常，未能完成请求。请检查网络后重试。」+ 按钮「重试」|2.2、6.1|
|C-G-07|系统错误 100500 或系统繁忙 100007|「服务暂时不可用，请稍后重试；若持续出现请联系管理员。」；100007 可用「系统繁忙，请稍后重试。」|100007、100500|
|C-G-08|退出登录菜单与确认框|菜单「修改密码」「退出登录」；确认框标题「退出登录？」、正文「退出后当前会话将立即失效，需要重新登录才能继续使用。」、确认「退出登录」、取消「取消」|BR-AUTH-01-05、6.3|
|C-G-09|离开未保存修改|标题「放弃未保存的修改？」正文「你在此页面有尚未保存的内容，离开后将丢失。」确认「放弃修改」取消「继续编辑」|6.2、6.3|
|C-G-10|复制操作反馈|轻提示「已复制到剪贴板」；失败「复制失败，请手动选择文本复制。」|2.2|
|C-G-11|幂等重放提示|普通写操作「该请求已处理（重放响应），未重复执行操作。」；密码类操作「本次提交此前已处理，未再次执行该操作；密码类操作请以重新登录验证结果为准。」|幂等契约|
|C-G-12|排序状态说明|「排序：创建时间降序」「排序：登录时间倒序，其次用户标识升序」「排序：显示顺序升序」「排序：操作时间降序，最新在前」|4.4|
|C-F-01|无权限|标题「无权限访问」；说明「当前账号缺少访问该页面所需的权限。如需访问，请联系管理员为你的角色授予对应权限。」（能定位缺失权限时展示例如 sys:user:list）；主按钮「返回上一个可用页面」（按 §2.3 返回规则落点；无可用目标时禁用并附原因「当前账号暂无可访问的管理页面」）；次按钮「退出登录」|GBR-01、FR-ROLE-02-05|
|C-F-02|说明|「当前账号暂无可访问的管理菜单。你仍可修改本人密码或退出登录。」+ 链接「修改密码」；「返回上一个可用页面」保持可见但禁用并附原因「当前账号暂无可访问的管理页面」|BR-ROLE-01-11|
|C-F-03|路由守卫|「正在校验访问权限…」|6.4|
### 5.3 用户、角色、菜单与部门文案
|编号|场景|文案|关联需求/错误码|
|---|---|---|---|
|C-U-01|默认|H1「用户管理」；说明「维护用户账号、归属部门与角色；仅显示当前数据范围内的用户。」；主按钮「新增用户」|FR-USER-01-01/02|
|C-U-02|标签与提示|「登录账号」（占位「按登录账号包含筛选」）、「姓名」（占位「按姓名包含筛选」）、「归属部门」（默认「全部部门」，提示「含下级部门」）、「状态」（全部状态/启用/停用）；按钮「查询」；已选条件「已选条件」；chips 移除可访问名称「移除筛选：{条件}」；「清除全部筛选」；排序「排序：创建时间降序」；依赖不可用提示「部门选项加载失败或缺少部门查询权限，已显示用户列表。」|FR-USER-01-01、BR-USER-01-06|
|C-U-03|表头与空态|列「用户」「归属部门」「角色」「状态」「操作」；徽标「初始超级管理员」；空态「暂无用户」+「新增用户」；筛选空态「没有符合筛选条件的用户」+「调整筛选条件，或清除全部筛选后重试。」|6.4、8.3|
|C-U-04|操作|「查看完整信息」「编辑」「重置密码」「启用」「停用」「删除」；禁用原因「初始超级管理员不可停用、不可删除」「当前登录用户不可删除」|BR-USER-01-02/05/08|
|C-U-05|标题与说明|新增标题「新增用户」，说明「创建账号、指定归属部门与角色，并设置初始密码。」；编辑标题「编辑用户「{realName}」」，说明「登录账号不可修改；如需调整状态，请在列表使用启用或停用。」|FR-USER-01-02/03|
|C-U-06|字段|「登录账号 *」占位「请输入登录账号」，编辑只读提示「登录账号创建后不可修改」；「姓名 *」占位「请输入姓名」；「归属部门 *」默认「请选择归属部门」；「角色」提示「可分配零个或多个启用角色；已停用角色不可分配」；「状态」提示「状态变更请在列表中通过启用或停用操作完成」；新增「初始密码 *」「确认初始密码 *」；角色选项加载中提示「正在加载角色选项…」，空选项提示「暂无可分配角色」；缺少 sys:role:list 时提示「缺少角色查询权限，暂不可选择角色」且不显示重试按钮；有权限但接口/网络加载失败时提示「角色选项加载失败，请重试。」与按钮「重试加载」|BR-USER-01-01/03/04、BR-AUTH-01-07|
|C-U-07|字段校验|「请输入登录账号。」「登录账号已存在，请更换后重试。」「请输入姓名。」「请选择归属部门。」「归属部门不存在，请重新选择。」「角色已停用，不可分配。」「角色不存在，请重新选择。」「两次输入的初始密码不一致，请重新确认。」；密码规则错误见 C-P-04|120001 至 120009、110008 至 110010|
|C-U-08|保存|按钮「创建用户」或「保存修改」或加载「正在保存…」；成功「用户已创建，首次登录须修改密码。」或「用户信息已保存。」；错误摘要「请修正以下 {n} 项后再提交」并可跳转字段；服务端失败页内提示保留输入|6.2、2.2|
|C-U-09|停用|标题「停用用户「{realName}」？」正文「停用后该用户将无法登录，其全部在线会话立即失效。你可以在之后重新启用该账号。」确认「停用用户」；取消「取消」；启用不弹确认框，提交后按 C-U-10 反馈|FR-USER-01-04、BR-USER-01-02、6.3|
|C-U-10|成功|轻提示「已启用用户「{realName}」，该用户可恢复登录。」|FR-USER-01-04|
|C-U-11|标题与字段|标题「重置用户「{realName}」的密码」；说明「重置后该用户全部在线会话立即失效，下次登录须先修改密码；此操作将记录操作审计（不含密码值）。」；字段「新密码 *」「确认新密码 *」；按钮「取消」「重置密码」/加载「正在重置…」；默认焦点取消|FR-USER-01-05、BR-AUTH-01-10、GBR-05|
|C-U-12|成功或失败|成功「已重置用户「{realName}」的密码，其全部在线会话已失效，下次登录须先修改密码。」；失败保留输入并显示字段或页内错误|6.2、110008 至 110010|
|C-U-13|删除|标题「删除用户「{realName}」？」正文「删除后该用户的账号、姓名、部门与角色关联将被清除，全部在线会话立即失效且不可恢复；历史审计记录按保留要求留存。」确认「删除用户」|FR-USER-01-06、BR-USER-01-05、6.3|
|C-U-14|查看完整信息|标题「用户完整信息」；说明「本次查看将记录操作审计（操作类型：查看完整信息）。」；字段「登录账号」「姓名」；按钮「关闭」；加载「正在获取完整信息…」；成功「本次查看已记录操作审计（操作类型：查看完整信息）。」；无权限「无权限查看完整信息，本次尝试将记录失败操作审计。」；审计写入失败「操作审计记录写入失败，未返回完整信息，请稍后重试。」|FR-USER-01-08、BR-USER-01-09、100003、100008|
|C-U-15|说明|「登录账号与姓名默认脱敏展示；具备敏感数据查看权限的管理员可查看完整信息。」|PRD-100 第 8 节、BR-USER-01-09|
### 5.4 在线会话、安全策略、字典、参数与审计文案
|编号|场景|文案|关联需求/错误码|
|---|---|---|---|
### 5.5 错误码与界面文案映射
|错误码|上游含义（API 文档登记）|界面提示文案与落点|
|---|---|---|
|0|成功|按接口具体成功反馈处理（轻提示、关闭弹窗或跳转）|
|100001|请求参数不合法|字段级错误按接口 message 展示；无法定位字段时页内提示「请求参数不合法，请检查输入后重试。」；超长筛选参数对应字段提示最大长度；分页偏移超限提示「分页偏移量超出上限，请缩小筛选范围或减少每页条数。」|
|100003|无操作权限（含数据范围外）|页内持久提示「无权限执行该操作。」；敏感查看/导出/完整账号使用对应专用文案并提示「本次尝试将记录失败操作审计」（不宣称必然已记录；失败审计写入失败不改变原拒绝响应）|
|100004|资源不存在|「目标资源不存在或已被删除，请刷新列表后重试。」；在线会话强制下线提示「该用户已不在线，列表已刷新。」并刷新；审计无需重复弹窗时可显示「未找到对应日志，可能已超出在线查询范围。」|
|100005|资源状态冲突（并发修改版本冲突、状态不允许该操作或并发幂等处理冲突）|按场景区分且不宣称「其他管理员修改」：①带 version 的表单/列表写操作：「数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。」+「刷新数据」按钮（无编辑输入的确认类操作如删除、停用去掉「你的输入已保留」，提示刷新列表确认最新状态后重试）；②无 version 的写操作（新增表单、强制下线、修改密码等）：「请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试。」（新增表单与修改密码保留输入且不显示「刷新数据」按钮；强制下线刷新列表确认最新状态）；确认框不显示「刷新数据」按钮|
|100006|幂等键请求参数不一致|「请求参数与上次提交不一致，请关闭后重新操作。」|
|100008|审计记录写入失败，操作未完成|「操作审计记录写入失败，操作未完成，请稍后重试。」；用户完整信息不展示；审计完整账号不展示|
|100500|系统内部错误|「服务暂时不可用，请稍后重试；若持续出现请联系管理员。」|
|110008|密码长度不满足要求|密码字段旁展示服务端具体 message（说明最小长度）并提示修正|
|110009|密码长度超出上限|密码字段旁展示服务端具体 message（说明最大长度）并提示缩短|
|110010|密码字符类别数量不足|密码字段旁展示服务端具体 message（说明类别数要求）并提示补充字符类别|
|120001|登录账号已存在|P03 登录账号字段「登录账号已存在，请更换后重试。」|
|120002|登录账号不可修改|P03 页内提示「登录账号创建后不可修改。」（界面正常不提交变更）|
|120003|初始超级管理员账号不可停用|P03 页内提示「初始超级管理员不可停用。」并恢复状态显示|
|120004|初始超级管理员账号不可删除|P03 页内提示「初始超级管理员不可删除。」|
|120005|不可删除当前登录用户|P03 页内提示「当前登录用户不可删除。」|
|120006|归属部门必填|P03 归属部门字段「请选择归属部门。」|
|120007|归属部门不存在|P03 归属部门字段「归属部门不存在，请重新选择。」|
|120008|角色已停用|P03 角色字段「角色已停用，不可分配。」|
|120009|角色不存在|P03 角色字段「角色不存在，请重新选择。」|
|160013|参数已停用|业务读取接口错误，管理端无独立页面；如页面透传读取结果时显示「参数已停用，不返回参数值。」|
### 5.6 字段显示与脱敏规则
- **账号脱敏**：登录账号默认脱敏保留首字符与末字符、中间替换为 ***；长度不足 3 时全部显示 ***（例如 zhangsan 显示为 z***n，ab 显示为 ***）；适用于用户列表与详情、登录响应 user、在线会话、操作审计 operatorAccount、登录日志 loginAccount/operatorAccount、审计 targetName 在姓名为空时的回退以及变更快照中的账号字段（服务端已处理）。完整账号仅经授权接口返回，前端不自行拼接或猜测。
- **姓名脱敏**：保留姓氏（首字符），其余字符替换为 *（例如 张三 显示为 张*）；适用于用户列表与详情、登录响应 user、操作审计 targetName（对象为 USER 时；姓名为空回退账号脱敏）；服务端返回的脱敏字符串直接展示。
- **查看完整信息/完整账号**：用户完整信息（姓名与登录账号）与审计完整账号只在用户点击按钮后通过 API-RBAC-002-08 / API-RBAC-007-05 获取并展示，关闭弹窗/抽屉即丢弃；不缓存、不写入本地存储或控制台；成功路径先写审计后返回敏感数据，成功提示已记录操作审计；失败路径提示「本次尝试将记录失败操作审计」，不宣称必然已记录；无权限、审计写入失败（100008）不展示任何完整值。
- **枚举中文标签**：ENABLED→启用、DISABLED→停用；DIRECTORY→目录、MENU→菜单、BUTTON→按钮；ALL→全部、DEPT_AND_CHILDREN→本部门及子部门、DEPT→本部门、SELF→仅本人、CUSTOM→自定义部门；SUCCESS→成功、FAILURE→失败；AUTH→认证与会话、USER→用户管理、ROLE→角色管理、MENU→菜单管理、DEPT→部门管理、CONFIG→系统配置、AUDIT→审计日志；CREATE→新增、UPDATE→修改、DELETE→删除、ENABLE→启用、DISABLE→停用、ASSIGN_PERMISSION→分配权限、UPDATE_DATA_SCOPE→配置数据范围、RESET_PASSWORD→重置密码、UPDATE_SECURITY_POLICY→修改安全策略、FORCE_LOGOUT→强制下线、CHANGE_PASSWORD→修改密码、VIEW_FULL_INFO→查看完整信息、EXPORT→导出；LOGIN_SUCCESS→登录成功、LOGIN_FAILURE→登录失败、LOGOUT→退出登录、FORCE_LOGOUT→强制下线；OPERATION_LOG→操作审计、LOGIN_LOG→登录日志；USER→用户、ROLE→角色、MENU→菜单、DEPT→部门、DICT_TYPE→字典类型、DICT_ITEM→字典项、PARAM→参数、SECURITY_POLICY→安全策略、AUDIT_LOG→审计日志、SESSION→在线会话。
- **时间与排序**：所有界面时间显示 YYYY-MM-DD HH:mm:ss（UTC+8）；请求时间为带 +08:00 偏移的 ISO 8601；列表排序按接口稳定排序并显示说明；无数据的标量字段显示「—」，空数组显示「—」或空状态，不显示 null 字样。
- **颜色与状态映射**：启用/成功使用成功色与文字；停用/中性使用中性色；失败/危险使用危险色与文字；警告使用警告色与文字；所有状态徽标均带文字与图标/形状，不仅依赖颜色。
## 6. 设计令牌变更清单
|令牌名/组|原值|新值/新增|影响范围|是否破坏既有页面|迁移/回退说明|
|---|---|---|---|---|---|
|--ric-color-primary-default/hover/active/subtle、--ric-color-on-primary、--ric-color-on-primary-subtle、--ric-color-on-danger|无|新增：亮色主色 #0369A1、#075985、#0C4A6E、#E0F2FE，配套文字 #FFFFFF、#075985 等|主操作、链接、焦点、选中与信息提示、危险实底文字|否（绿地新增）|映射 Element Plus --el-color-primary*；回退时移除覆盖还原默认|
|--ric-color-secondary-default|无|新增 #334155|次级强调与次级按钮文字|否|回退使用 --ric-color-text-secondary|
|--ric-color-bg-canvas/surface/subtle/sunken/hover/disabled|无|新增亮色背景梯度 #F4F6F9、#FFFFFF、#F8FAFC、#EEF2F6、#EEF4FA、#EEF2F6|画布、卡片、表头、只读区、悬停、禁用底|否|映射 Element Plus 背景与填充变量；回退移除主题覆盖|
|--ric-color-nav-bg/active/text/muted/accent|无|新增侧栏配色 #0F172A、#1E3A5F、#CBD5E1、#94A3B8、#7DD3FC|侧边栏、移动抽屉导航|否|组件仅引用导航令牌；回退使用通用背景与文字令牌|
|--ric-color-text-primary/secondary/muted/link/inverse/disabled|无|新增亮色文本层级 #0F172A、#475569、#5B6B7F、#0369A1、#FFFFFF、#7A889B|全站文字与链接、禁用文字|否|映射 Element Plus 文本变量|
|--ric-color-border-subtle/default/strong/control|无|新增亮色边框 #E2E8F0、#CBD5E1、#94A3B8、#7B8A9E|分隔线、容器边框、控件边界；控件边界满足 3:1|否|可交互控件必须使用 control 边界；回退不得移除控件边界|
|--ric-color-success/warning/danger/info-*|无|新增语义色组（亮色）：成功 #15803D/#ECFDF3/#166534；警告 #B45309/#FFFBEB/#92400E；危险 #DC2626/#B91C1C/#FEF2F2/#991B1B；信息 #0369A1/#E0F2FE/#075985|状态徽标、提示条、错误与确认框|否|映射 Element Plus 语义色变量；颜色始终配合文字/图标|
|--ric-color-focus-ring、--ric-color-overlay|无|新增焦点环 #0369A1 与遮罩 rgba(15,23,42,.48)|全局焦点与模态/抽屉遮罩|否|焦点环对比度不低于 3:1；回退不得移除焦点样式|
|--ric-font-family-sans/mono、--ric-font-size-12/14/16/20/24/32、--ric-font-letter-spacing-tag、--ric-font-weight-regular/medium/semibold、--ric-line-height-body/heading/control|无|新增系统字体回退栈、六档字号（最小 12px）、标签字距 0.02em、三种字重、行高 1.5/1.25/1.25|全站文字与表格、编码等宽展示、小标签|否|不打包字体文件，不引入外部字体；映射 Element Plus 字体变量|
|--ric-space-4/8/12/16/24/32/48/64|无|新增八档间距梯度|全部内外边距与元素间隔|否|禁止使用梯度外间距；回退至更小档位需评审|
|--ric-radius-sm/md/pill、--ric-border-width、--ric-focus-width、--ric-focus-offset|无|新增 4px/8px/999px、1px/2px/2px|控件、卡片、徽标、边框与焦点环|否|映射 Element Plus 圆角变量；焦点宽度与偏移使用令牌|
|--ric-shadow-sm/md/overlay|无|新增三档阴影|卡片、下拉/轻提示、模态/抽屉|否|暗色不适用（首版仅亮色）|
|--ric-layout-sidebar-width/header-height/content-max/drawer-width/drawer-wide/dialog-width/auth-card-width/result-card-width/dict-list-width/dict-list-width-compact/mobile-nav-width/tree-scroll-max/permission-tree-max/min-width、--ric-breakpoint-tablet/split/desktop、--ric-nav-indicator-width、--ric-badge-padding-y、--ric-control-height/control-height-sm/touch-min/hit-target-min、--ric-icon-sm/md/lg|无|新增 240/56/1440/480/640/480/400/560/340/280/86vw/520/320/360px；断点 768/1024/1280px；指示条 3px、徽标内边距 2px；36/32/44/24px；图标 16/20/24px|外壳、内容、卡片、抽屉、模态、移动端抽屉上限、断点媒体查询、侧栏指示条、状态徽标、控件高度与触控目标、图标尺寸|否|组件与媒体查询不硬编码数值，统一引用令牌或对应 Sass 常量；移动端按 §3.2 调整|
|--ric-motion-fast/base/slow、--ric-motion-ease|无|新增 150/200/300ms 与统一缓动|交互过渡、抽屉/模态、轻提示|否|prefers-reduced-motion: reduce 下时长降为 0.01ms|
本次无删除或重命名既有令牌（绿地无既有令牌）；不引入暗色令牌（首版不支持主题切换）；不引入外部字体、图标库或图片素材。
## 7. 可访问性标注
### 7.1 六项标注逐页表
所有页面 lang="zh-CN"；每页有且仅有一个 H1；标题层级不跳级；装饰性图形 aria-hidden="true"，有信息的图形提供可见文字或可访问名称。页面动效遵循 §3.5，动态提示与焦点管理遵循 §2.1、§2.3。
|页面|标题层级|地标区域|阅读顺序与焦点顺序|图标/控件可访问名称|动态提示通知方式|图片替代文本|
|---|---|---|---|---|---|---|
|P03 用户管理|H1「用户管理」；筛选区 H2（视觉隐藏「筛选条件」）；表格视觉隐藏 caption「用户列表」；抽屉/弹窗 H2|nav 侧栏、header 顶栏与面包屑、main、dialog、role="status" 轻提示区域|跳到主要内容 → 顶栏菜单按钮（小于 --ric-breakpoint-desktop 可见）→ 面包屑 → 用户菜单 → 侧栏导航 → H1 → 页头主操作 → 筛选（账号→姓名→部门→状态→查询→chips→清除）→ 表格行 → 分页；抽屉内：标题→字段→错误摘要→按钮；确认框：标题→正文→取消→确认|「打开导航菜单」「关闭导航」「用户菜单」「关闭抽屉」「关闭对话框」「移除筛选：{条件}」；行操作带文字|加载 sr-only 状态与 aria-busy；成功/失败 Toast role="status" 与页内 alert；错误摘要 role="alert" 聚焦；完整信息提示 role="status"|无信息图片；用户首字为装饰性文本 aria-hidden，姓名可读|
|P12 无权限 403|H1「无权限访问」|可见菜单时同 P03；无可见菜单时为 main + header|H1 → 说明 → 主按钮「返回上一个可用页面」（可用时）→「修改密码」链接（无可见菜单时）→「退出登录」；主按钮禁用时不可聚焦，原因经 aria-describedby 关联|「关闭对话框」；「退出登录」带文字|初始解析 role="status" 文案；错误为页内静态内容不自动消失|锁形装饰 aria-hidden；无信息图片|
### 7.2 键盘与焦点
- 全局：页面第一个可聚焦元素为「跳到主要内容」链接（仅聚焦时可见），其后依次为顶栏菜单按钮（小于 --ric-breakpoint-desktop 显示）、面包屑、用户菜单、侧栏导航、主内容（页面 H1、页头主操作、筛选或内容区）；侧栏分组为按钮（aria-expanded），Enter/Space 展开收起，叶子项为链接，Enter 激活后焦点移至页面 H1（tabindex="-1"）并设置 aria-current="page"。
- 筛选区：按视觉顺序 Tab 经过全部条件输入 → 查询 → 清除；输入框内 Enter 提交查询；chips 的移除按钮可聚焦且可访问名称含条件；清除全部后焦点回到筛选区或结果提示。
- 表格行操作：Tab 顺序按列从左到右、行从上到下；不使用正 tabindex；行操作按钮可聚焦；禁用按钮不可聚焦但旁附原因文本并通过 aria-describedby 关联；危险操作与普通操作间距明确。
- 抽屉与模态：打开时记录触发元素；焦点移入（确认框聚焦取消按钮或「继续编辑」；普通表单抽屉聚焦标题或首个字段；详情抽屉聚焦标题）；Tab 与 Shift+Tab 在覆盖层内循环；Esc 仅在非提交中关闭；关闭后焦点返回触发按钮；背景内容 inert 或 aria-hidden；提交中禁止关闭；关闭后滚动位置保持。
- 下拉与用户菜单：触发按钮带 aria-haspopup="menu" 与 aria-expanded；打开后焦点移入首项；上下方向键移动，Esc 关闭并返回触发按钮；点击外部关闭。
- 标签页（审计日志、角色抽屉）：role="tablist"、角色为 tab 与 tabpanel、左右方向键、Home、End 切换；Enter/Space 激活；aria-selected、aria-controls 关联面板。
- 树（菜单/部门/权限树）：展开收起按钮可聚焦并带 aria-expanded；节点主操作按钮可聚焦；层级通过嵌套列表与辅助文字表达；不依赖拖拽；搜索过滤保留祖先路径。
- 动态提示：成功/普通信息 Toast 为 role="status" 与 aria-live="polite" 不抢焦点；错误/需处理信息为 role="alert" 或页内持久提示；提交失败后焦点移至错误摘要（tabindex="-1"）；骨架容器带 aria-busy="true" 与视觉隐藏文本「正在加载…」。
### 7.3 其他可访问性要求
- 焦点样式：全局 :focus-visible 使用 --ric-focus-width 实线 --ric-color-focus-ring 与外偏移 --ric-focus-offset；导航内使用 --ric-color-nav-accent；对比度不低于 3:1；不得出现无替代样式的 outline: none。固定顶栏/侧栏不遮挡焦点，主内容设置 scroll-padding-top 容纳顶栏高度。
- 触控目标与点击区域：移动端按钮、输入、选择、复选框行、分页、标签关闭按钮高度不小于 --ric-touch-min；桌面控件高度为 --ric-control-height-sm 至 --ric-control-height，文字按钮可点击区不小于 --ric-hit-target-min 见方，相邻可点击元素间距不小于 --ric-space-8；仅图标按钮必须提供可访问名称（本设计以文字按钮为主，不依赖纯图标按钮）。
- 200% 缩放与重排：按 §3.2 的 200% 缩放等效视口（约 --ric-layout-drawer-wide 量级）切换流式布局；长文本容器不固定高度，文字放大不被截断；不产生页面级横向滚动（表格或代码块必要时仅内部局部滚动）。
- 动效偏好：prefers-reduced-motion: reduce 下过渡与动画时长降为 0.01ms，骨架停止闪烁改为静态色块与文字，不自动播放装饰动画；所有动效不超过 500ms 且不阻塞操作。
- 对比度：按 §3.3 验证的亮色令牌组合，正文文字不低于 4.5:1，大字号不低于 3:1，控件边界与焦点环不低于 3:1；颜色不是唯一信息载体（状态、选中、错误、当前标签均配文字/形状/字重/下划线等）。
- 表单与错误：所有控件通过 label 的 for 属性或包裹式标签关联；必填标记配合 required 或 aria-required="true"；错误通过 aria-invalid、aria-describedby 与字段旁文本提供，说明原因与修正方法；autocomplete 使用 username、current-password、new-password 等语义；不禁用密码管理器与粘贴。
- 图片与媒体：仅运行时图形验证码为信息性图片，提供 alt 与可刷新名称；无其他图片、图表或音视频；无外部字体/图标请求。
### 7.4 表单与敏感信息安全
- 密码输入均为 type="password"，只显示显示/隐藏文字按钮；不将密码或验证码值输出到 DOM 属性、URL、错误提示、Toast、控制台或浏览器存储；完整信息/完整账号关闭即清除且不缓存；脱敏值直接使用服务端返回值，不在前端反向还原。
- 令牌仅存放在内存，刷新页面或关闭标签页后需重新登录；跨标签页不共享持久令牌；401/100002 立即清理并按 §1.2 跳转；退出登录确认后清理内存令牌。
<!-- ctx:end -->
<!-- SDLC:GENERATED:END -->

## 4. 开发任务清单

1. 核对 frontmatter `covers_ac` 与 task-list.md 映射一致，阅读第 3 节紧凑上下文；按第 2 节引用追读缺失信息，不臆测上游未定义规则。
2. 编码前按 `docs/00-governance/plans/README.md` 创建 `.sdlc/plans/TASK-ROLE-02-01.json`（task-plan/v1，文件清单、步骤、风险与回滚、验证命令及期望结果；JUnit 证据声明为 `.sdlc/evidence/TASK-ROLE-02-01-junit.xml`），经人类确认并写入 `.sdlc/active-task.json`；完成后清理。
3. 实现 IF-ROLE-12 与 API-RBAC-003-12：每次请求实时查询数据库计算当前用户启用角色、角色权限项与菜单生效状态（自身及全部上级启用），默认拒绝，未登录 100002，无权限 100003；内置超级管理员放行全部生效权限项；角色停用、权限取消、菜单停用、用户角色变更后无需重新登录立即生效；补齐平台授权拦截器集成与权限拒绝计数指标（覆盖 AC-ROLE-02-02、06）。
4. 实现权限集合查询 API-RBAC-003-09：返回全部启用角色权限项并集中的生效节点/权限标识，过滤停用角色、停用按钮及停用菜单下按钮，内置超级管理员返回全部生效菜单与按钮权限标识；与权限校验共用同一计算口径（覆盖 AC-ROLE-02-07、08）。
5. 实现数据范围计算 API-RBAC-003-10 与判定 API-RBAC-003-11：按启用角色数据范围并集计算（任一为全部或内置超级管理员为全部；无启用角色为空范围；DEPT_AND_CHILDREN 经 IF-DEPT-05 展开子树并与 CUSTOM 部门去重），判定支持全部、本部门及子部门、本部门、仅本人、自定义部门与无范围（覆盖 AC-ROLE-02-09 至 15、19、21）。
6. 实现可见菜单与按钮树接口 API-RBAC-003-13（按权限集合过滤生效菜单与按钮、同级排序）并交付 P12 无权限 403 页面与路由模块；运行并回归既有契约测试（Api003RoleContractTest 由 TASK-ROLE-01-01 交付、Api001AuthContractTest 由 TASK-AUTH-01-01 交付、Api006ConfigContractTest 由 TASK-CONFIG-01-01 交付），本任务不写入契约测试文件；管理端导航渲染、按钮显示与路由守卫端到端联动由 TASK-ROLE-02-02 接入该接口并使用本任务页面（覆盖 AC-ROLE-02-02 相关路由拒绝场景的基础页面）。
7. 编写 `docs/operations/rbac-integration-guide.md`：覆盖登录认证、权限校验、菜单与按钮控制、数据范围判定、系统参数读取五类场景的接入步骤，根部门/内置超级管理员角色/初始超级管理员账号初始化说明，以及接入方清单维护方式、用户令牌仅经 Authorization 头传递与前端仅内存持有不得写入浏览器持久存储、异常调用与越权上报渠道、按 IF 编号与 API 文档映射的可调用接口范围、来源地址白名单与 CORS 来源白名单（ADR-0008），并编写 `IntegrationGuideContractTest#integrationGuideCoversFiveScenarios` 校验文档内容（覆盖 AC-ROLE-02-18）。
8. 编写权限/权限集合/数据范围/可见菜单接口集成测试与前端 P12 单测，覆盖本任务 14 条 AC；保留 JUnit XML 与测试日志证据，不越界修改 router/index.ts 与 layout 目录（由 TASK-ROLE-02-02 在 USER-01-01 交付后统一接入导航/按钮显示与路由守卫）。

## 5. 实现约束

write_scope 声明允许写入的路径 glob，与下表逐项一致；本任务为同一特性/功能的垂直切片，前端视图与接口调用、后端领域与应用服务及自动化测试在同一写域内；不得越界修改其他模块或共享底座文件，不得手改第 3 节生成区、门禁脚本、模板与契约，受保护路径及既有测试由执行期 guard 保护。

权限与数据范围每请求实时查库计算，禁止缓存授权结果（ADR-0005）；业务模块与平台只经公开 `api` 接口调用 IF-ROLE-09 至 IF-ROLE-13，不跨模块直接读表；数据范围判定由调用方传入目标归属部门与用户，不能信任前端传入的部门标识；前端隐藏按钮不是安全边界，所有接口服务端强制校验。接入规范沿用 ADR-0008 首版仅用户令牌接入与内网/来源白名单补偿边界；本任务不修改 AUTH-01-01 已交付的路由骨架与布局文件，P12 通过独立 `router/modules/forbidden.ts` 接入，导航/按钮显示与受保护用户/菜单操作端到端验收由 TASK-ROLE-02-02 承接。

本任务所需表结构由 TASK-AUTH-01-01 的 V1 基线迁移按 DB-RBAC-001 §2 至 §4、§8.1 统一创建并核对，本任务不新增 DDL 迁移，仅交付模块业务逻辑、前端、跨模块公开接口调用与数据库约束/接口自动化测试；前端、后端与测试处于同一写域，不按技术层拆分。

<!-- table:write-scope -->

| 允许写入路径（glob） | 说明 |
| --- | --- |
| backend/src/main/java/com/riccon/rbac/role/** | 角色与授权模块：权限实时校验、权限集合、数据范围并集计算与判定、可见菜单按钮树接口 |
| backend/src/test/java/com/riccon/rbac/role/** | 权限校验、权限集合、数据范围与可见菜单按钮集成测试 |
| backend/src/test/java/com/riccon/rbac/docs/IntegrationGuideContractTest.java | 接入规范与初始化说明文档契约测试（TC-ROLE-02-019） |
| frontend/src/views/forbidden/** | P12 无权限 403 页面 |
| frontend/src/router/modules/forbidden.ts | P12 路由模块 |
| frontend/tests/unit/forbidden/** | P12 无权限页面单测 |
| docs/operations/rbac-integration-guide.md | 其它项目接入规范与初始化说明交付物（FR-ROLE-02-06） |

## 6. 自测要求

覆盖未登录 100002、无权限 100003 且不返回数据、角色停用/权限取消/菜单停用后免重登即时拒绝（基于菜单/角色受保护操作）、权限集合过滤停用角色/按钮与停用菜单下按钮、内置超管返回全部生效节点、数据范围并集（DEPT+SELF、ALL、CUSTOM+DEPT_AND_CHILDREN 去重、唯一角色停用为空范围）、数据范围判定（本部门及子部门、仅本人、全部、本部门、自定义部门、无范围）、可见菜单按钮树接口过滤与排序、P12 无权限页展示、接入规范五类场景/初始化说明/接入方清单/令牌与异常上报/可调用接口映射核对（AC-ROLE-02-18 契约测试通过）。

- 后端测试使用 Maven Wrapper 执行 `./backend/mvnw -q test` 与 `./backend/mvnw -q verify`，JUnit XML 输出到 `.sdlc/evidence/TASK-ROLE-02-01-junit.xml`；前端执行 `pnpm --dir frontend test`、`pnpm --dir frontend build`；模块依赖规则由 ArchUnit 测试校验并在本节记录实际执行命令、退出码与报告路径，未执行不得写通过。

## 7. 依赖与风险

依赖 TASK-ROLE-01-01 角色/权限项/数据范围数据与 IF-ROLE-15/16/17；依赖 TASK-MENU-01-01 菜单节点与 IF-MENU-06 生效状态；依赖 TASK-DEPT-01-01 部门树与 IF-DEPT-05；依赖 TASK-AUTH-01-02 会话校验与认证上下文。用户查询/删除受保护操作与 P03 管理端导航/按钮显示、E2E（AC-ROLE-02-01、03、04、05、16、17、20）由 TASK-ROLE-02-02 在 TASK-USER-01-01 交付后承接，本任务不依赖 TASK-USER-01-01 即可独立完成其余 14 条 AC。接入规范的系统参数读取场景引用 TASK-CONFIG-02-01 的 API-RBAC-006-17 契约，文档交付不要求该任务先完成。

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| 权限实时求值性能不足或结果不一致 | 中/中 | 批量查询角色/菜单/部门关系并内存合并，禁止逐节点循环查询；权限集合与校验共用同一计算服务 | 1,000 权限项 50 并发压测与权限集合/校验一致性测试 |
| 数据范围并集或自定义部门边界计算错误 | 中/高 | 领域服务统一合并去重，DEPT_AND_CHILDREN 通过 IF-DEPT-05 子树展开，CUSTOM 仅含所选部门 | AC-ROLE-02-09 至 AC-ROLE-02-15、19、21 覆盖各范围边界 |
| 接入规范遗漏 ADR-0008 补偿控制要求 | 中/中 | 按 ADR-0008 明确接入方清单维护、令牌内存持有与 Authorization 传递、异常上报渠道、按 IF 编号映射的可调用接口与白名单，并以文档契约测试校验 | IntegrationGuideContractTest 与 AC-ROLE-02-18 核对 |
| 生成区超出 64KB 软预算（docpack 对 UIUX-RBAC-001 全局章节与必需上游上下文的固定投影） | 中/中 | 保留全部必需 UIUX/API/DB/TD 引用与 AC/页面/接口/表覆盖，按垂直切片控制范围并在交付说明记录 contextBytesBySource；不删引用或降覆盖规避告警，待投影优化或上游拆分后收窄至 ≤64KB | docpack build/verify 输出 coverage.complete=true、TASK-CONTEXT-INCOMPLETE 与 TASK-SLICE-SET-MATCH 为零，并记录生成区字节数 |

## 8. 完成判据（只读）

写域内编译与自测通过、全部 AC 有用例映射、`TASK-CONTEXT-INCOMPLETE` 与 `TASK-SLICE-SET-MATCH` 清零、`sdlc-gate lint` 与 `docpack verify` 零 error，并由独立 Critic 判定通过；未实际执行的验证项按未验证标注。

## 9. 开放问题

当前无未闭环开放问题；新增问题须登记影响、期限与状态，并在关闭后方可交付。

<!-- table:open-questions -->

| 序号 | 问题 | 影响 | 期限 | 结论 | 状态 |
| --- | --- | --- | --- | --- | --- |

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：基于 G1/G2 上游基线拆解本任务包 |
| v1.1 | 2026-12-31 | Agent | 响应 Critic 复检：拆分 ROLE-02-02 承接用户/菜单联动 7 条 AC；移除隐含的契约测试写入要求改为回归既有契约测试；统一 Maven Wrapper 路径与迁移写域表述，补充 PRD-100 §2 引用 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
