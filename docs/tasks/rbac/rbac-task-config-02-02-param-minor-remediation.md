---
code: TASK-CONFIG-02-02
template_version: v4.0
version: v1.1
title: 参数管理遗留 minor 缺陷修复与测试补齐任务包
所属特性: FEAT-CONFIG-02
所属模块: MOD-CONFIG
变更来源: CR-20270102-008
write_scope:
  - frontend/src/views/config/param/ParamFormDrawer.vue
  - frontend/tests/unit/config-param/ParamOverlays.spec.ts
doc_scope:
  - docs/tasks/rbac/task-list.md
  - docs/tasks/rbac/rbac-task-config-02-02-delivery.md
  - docs/testing/rbac/rbac-20270102-bugs.md
  - docs/testing/rbac/rbac-tr-v1.0.0-revised.md
allowed_commands:
  - pnpm --dir frontend test
  - pnpm --dir frontend build
  - pnpm --dir frontend test -- tests/unit/config-param
environment: local-dev-container
blocked_by:
  - TASK-CONFIG-02-01
covers_ac:
  - AC-CONFIG-02-02
  - AC-CONFIG-02-03
  - AC-CONFIG-02-04
slice_focus: focused
---

# 参数管理遗留 minor 缺陷修复与测试补齐任务包

## 1. 任务说明

修复 `TASK-CONFIG-02-01` 交付遗留清单与独立 Critic minor findings（BUG-RBAC-010、011 中参数部分）：① `ParamFormDrawer.vue` 编辑态状态只读提示对齐 UIUX-RBAC-001 §5.4 C-PARAM-02 固定文案「状态变更可在列表通过停用或启用操作完成」（UIUX §2.3 重复表述差异不修改上游，在 DELIVERY 记录）；② 为 `ParamFormDrawer.vue` 已有 `watch(() => [props.submitError, props.fieldErrors])` 聚焦错误摘要分支补齐 Vitest 断言，覆盖服务端 100005 `submitError` 与 160009 `fieldErrors` 后 `[role="alert"].form-error-summary` 存在且 `document.activeElement` 为摘要、字段错误文案与输入保留。本任务不改变 HTTP/OpenAPI、DDL、权限、审计、AC/FR。

本任务覆盖 FEAT-CONFIG-02 的 AC-CONFIG-02-02、AC-CONFIG-02-03、AC-CONFIG-02-04，修复 P10 编辑抽屉文案与错误摘要焦点回归证据。

## 2. 引用区（上游引用与章节声明）

引用区声明本任务需核对的上游文档、版本与章节；`slice_focus: focused` 时第 3 节由 docpack 按任务范围（frontmatter `covers_ac` 与任务正文）投影生成，提交实现前须确认第 3 节已刷新且校验值一致。

<!-- table:task-refs -->

| 引用的文档 | 来源 | 定位 | 版本 | 需读章节 | 校验值 |
| --- | --- | --- | --- | --- | --- |
| PRD-100 | 需求总纲 | docs/requirements/rbac/prd-100-rbac-framework.md | v1.0 | 5、6、8 | 7141a636aaaf |
| MOD-CONFIG | 模块需求文档 | docs/requirements/rbac/config/config-mod.md | v1.0 | 4、7、9、11 | 0926c414be01 |
| FEAT-CONFIG-02 | 特性卡 | docs/requirements/rbac/config/config-feat-02-parameter.md | v1.0 | 4、6、7 | 35709cf3dffd |
| TD-RBAC-001 | 技术方案 | docs/design/rbac/rbac-td-001-architecture-revised-v3.md | v1.8 | 4.2、6.1、8.2 | ad6a92cc69af |
| ADR-0007 | 架构决策 | docs/design/rbac/rbac-adr-0007-deletion-retention.md | v1.3 | 3 | 1b87861995bb |
| API-RBAC-006 | 接口文档 | docs/design/rbac/rbac-api-006-config-revised-v2.md | v1.2 | 1-3 | a67dc9765c1d |
| DB-RBAC-001 | 数据库设计 | docs/design/rbac/rbac-db-001-architecture-revised-v5.md | v1.10 | 2、4.1 | b64a41c065f7 |
| UIUX-RBAC-001 | UI/UX 交互规范 | docs/design/rbac/rbac-uiux-001-admin-console.md | v1.4 | 2.3、4.2、5.4、7.1、7.2 | d5f64138b692 |

## 3. 生成区（工具写入，禁止手改）

生成区由 `docpack build` 写入上游上下文投影与校验值，禁止手工修改；上游变化后执行 `docpack refresh` 重建。

### 机器生成切片快照

<!-- SDLC:GENERATED:BEGIN -->
ctx: §1、§2、§2.3、§3、§4、§4.1、§4.2、§5、§5.4、§6、§6.1、§7、§7.1、§7.2、§8、§8.2、§9、§11
> 离线可执行层：已内嵌上游上下文投影。
> 紧凑投影：按任务范围投影（AC/FR/规则/接口/表/页面/约束），去重去噪；完整上游见 §2。
> 受控追读层：仅 frontmatter `allow_upstream_read: true` 时可只读核对 §2 白名单；上游与快照不一致须立即停止并请求刷新，不得按新上游直接编码。
<!-- ctx:manifest
v=1 mode=focused scope=covers_ac complete=true budget=65536 total_bytes=30874
doc=PRD-100 path=docs/requirements/rbac/prd-100-rbac-framework.md v=v1.0 decl=5,6,8 sections=5 omitted=1,2,3,4,6,7,8,9,10,11,变更记录 doc_hash=62b25a8093862be3 slice_hash=bc9f257225bc841d bytes=1810
doc=MOD-CONFIG path=docs/requirements/rbac/config/config-mod.md v=v1.0 decl=4,7,9,11 sections=7,9 omitted=1,2,3,4,5,6,8,10,11,12,13,14,15,16,17,18,附录：业务侧验收核对要点 doc_hash=ae4c22e365d60329 slice_hash=abeccc40de2c80f7 bytes=2051
doc=FEAT-CONFIG-02 path=docs/requirements/rbac/config/config-feat-02-parameter.md v=v1.0 decl=4,6,7 sections=4,6 omitted=1,2,3,5,7,8,变更记录 doc_hash=ec7fd80959501c31 slice_hash=e5b11b67aeac841d bytes=1306
doc=TD-RBAC-001 path=docs/design/rbac/rbac-td-001-architecture-revised-v3.md v=v1.8 decl=4.2,6.1,8.2 sections=4.2,6.1 omitted=1,2,3,3.1,3.2,4,4.1,4.3,4.4,4.5,4.6,5,5.1,5.2,5.3,6,6.2,7,8,8.1,8.2,8.3,9,10,10.1,10.2,11,12,13,14,15,附录：设计核对清单 doc_hash=6e11a10d4fee0d5d slice_hash=99fdbf72e7a69541 bytes=1510
doc=ADR-0007 path=docs/design/rbac/rbac-adr-0007-deletion-retention.md v=v1.3 decl=3 sections=3 omitted=1,2,4,5,6,变更记录 doc_hash=1da6f606213cb312 slice_hash=3515ac92b399414c bytes=4621
doc=API-RBAC-006 path=docs/design/rbac/rbac-api-006-config-revised-v2.md v=v1.2 decl=1,2,3 sections=2,2.1,CreateParamRequest,UpdateParamRequest,ParamIdVersion omitted=1,2.2,DictTypeItem,DictTypePage,CreateDictTypeRequest,UpdateDictTypeRequest,DictTypeIdVersion,DictItemItem,DictItemPage,CreateDictItemRequest,UpdateDictItemRequest,DictItemIdVersion,EnabledDictItem,EnabledDictItemPage,ParamItem,ParamPage,UpdateParamStatusRequest,ParamStatusResult,ParamValueResult,2.3,3,4,变更记录 doc_hash=ab9f04bcefd18062 slice_hash=cd3bd42b304a524e bytes=4953
doc=DB-RBAC-001 path=docs/design/rbac/rbac-db-001-architecture-revised-v5.md v=v1.10 decl=2,4.1 sections=2,4.1 omitted=1,1.1,1.2,1.3,1.4,3,3.1,3.2,4,4.2,5,6,6.1,6.2,6.3,6.4,7,7.1,7.2,7.3,7.4,8,8.1,8.2,8.3,9,9.1,9.2,9.3,9.4,9.5,10,变更记录 doc_hash=b2f62b881ec0d8f3 slice_hash=b653184718e6779e bytes=5363
doc=UIUX-RBAC-001 path=docs/design/rbac/rbac-uiux-001-admin-console.md v=v1.4 decl=2.3,4.2,5.4,7.1,7.2 sections=2.3,4.2,5.4,7.1,7.2 omitted=1,1.1,1.2,1.3,1.4,1.5,2,2.1,2.2,2.4,3,3.1,3.2,3.3,3.4,3.5,3.6,3.7,4,4.1,4.3,4.4,4.5,5,5.1,5.2,5.3,5.5,5.6,5.7,6,7,7.3,7.4,8,9,9.1,9.2,9.3,9.4,变更记录 doc_hash=819ca9410daf9c8d slice_hash=f9a658c5b45612f4 bytes=9260
-->
<!-- ctx:PRD-100 -->
## 5. 全局业务规则
|编号|条件|结果|适用模块|
|---|---|---|---|
|GBR-01|已登录用户访问受保护操作，且当前用户未被授予对应权限标识，也不具有内置超级管理员角色|拒绝该操作并提示无权限，不返回目标数据|全部模块|
|GBR-02|发生登录成功、登录失败、退出登录、强制下线、管理写操作（含失败）、用户修改本人密码（含强制改密）、查看用户完整信息或审计日志导出|生成登录日志或操作审计记录，记录操作人、时间、来源地址、模块、操作类型、操作对象、结果、变更前后值或失败原因；强制下线同时生成一条登录日志与一条操作审计记录；日志保留不少于 180 天且不可通过管理界面修改或删除|全部模块|
|GBR-03|用户拥有一个或多个启用角色|用户数据范围为各启用角色数据范围的并集；任一启用角色数据范围为全部时用户数据范围为全部；无启用角色时数据范围为无|MOD-ROLE、MOD-DEPT|
|GBR-04|管理员修改安全策略参数并保存|新策略立即对新登录、新改密与新设置密码生效并记录审计；未配置时使用系统默认策略|MOD-AUTH、MOD-USER|
|GBR-05|发生密码设置、修改、重置或图形验证码生成与校验等敏感操作|登录日志与操作审计仅记录操作事实与结果，不记录密码明文、密文或哈希、图形验证码等敏感值|全部模块|
|GBR-06|系统完成初始化|存在根部门、内置超级管理员角色与初始超级管理员账号；内置超级管理员角色拥有全部权限且不可编辑、停用、删除；初始超级管理员账号归属根部门、关联内置超级管理员角色且不可删除、停用|MOD-AUTH、MOD-USER、MOD-ROLE、MOD-DEPT|
<!-- ctx:end -->
<!-- ctx:MOD-CONFIG -->
## 7. 业务规则清单
|编号|条件|结果|公式/精度/时区|
|---|---|---|---|
|BR-CONFIG-01-05|新增或编辑参数|参数编码全局唯一且创建后不可修改；参数名称与参数值必填；状态取值为启用或停用，新增未指定状态时默认启用；编码重复、必填项为空、状态非法或修改编码被拒绝并提示原因|编码与名称按文本精确比较，时区 UTC+8|
|BR-CONFIG-01-06|按参数编码读取参数值|启用参数返回参数值；停用参数返回参数已停用结果且不返回参数值；参数不存在返回未找到结果|时间按操作时刻记录，时区 UTC+8|
|BR-CONFIG-01-07|字典类型、字典项或参数发生新增、编辑、删除或状态变更|记录操作审计，包含操作人、时间、来源地址、模块、操作类型、操作对象、结果与变更前后值；失败操作同样记录失败原因|时间按操作时刻记录，时区 UTC+8|
|BR-CONFIG-01-08|业务项目或用户调用按字典类型编码获取字典项，或按参数编码读取参数值|调用方身份来自当前登录用户；获取字典项须具备字典读取权限项，读取参数值须具备参数读取权限项；具备对应权限项时按 BR-CONFIG-01-03 或 BR-CONFIG-01-06 返回结果；未授权调用被拒绝并提示无权限且不返回数据；内置超级管理员角色放行|权限判断默认拒绝，时区 UTC+8|
## 9. 非功能需求（业务口径）
- 安全：字典与参数管理写操作须校验权限并记录审计；字典与参数读取按当前登录用户权限标识校验，未授权调用被拒绝且不返回数据；字典与参数编码全局唯一且不可修改。
- 性能：在 1000 条字典项或参数、50 个并发用户查询列表或按编码读取的场景下，平均响应时间不超过 2 秒，失败率低于 1%（测量条件：压测统计平均耗时与失败比例）。
- 一致性：按编码读取的启用结果与停用状态即时一致，状态变更后下一次读取立即反映最新结果。
<!-- ctx:end -->
<!-- ctx:FEAT-CONFIG-02 -->
## 4. 功能需求
|编号|功能需求|优先级|
|---|---|---|
|FR-CONFIG-02-02|系统应支持新增与编辑参数，校验编码全局唯一且创建后不可修改、名称与参数值必填、状态取值为启用或停用，新增未指定状态时默认启用|P0|
## 6. 验收标准
|编号|对应 FR|前提|操作|预期结果|类型|
|---|---|---|---|---|---|
|AC-CONFIG-02-02|FR-CONFIG-02-02|操作者具备参数管理权限|新增参数，编码 sys.upload.limit、名称上传限制、参数值 10，未指定状态|创建成功，状态为启用，列表返回该参数，审计记录新增操作|正向|
|AC-CONFIG-02-03|FR-CONFIG-02-02|已存在参数编码 sys.upload.limit|新增参数使用编码 sys.upload.limit；新增参数值为空；新增参数名称为空；新增参数状态为非法值；编辑参数时修改编码|重复编码被拒绝并提示参数编码已存在；参数值为空被拒绝并提示参数值必填；名称为空被拒绝并提示名称必填；状态非法被拒绝并提示状态取值非法；修改编码被拒绝并提示参数编码不可修改|异常|
|AC-CONFIG-02-04|FR-CONFIG-02-02|存在参数 sys.upload.limit|编辑参数名称、参数值与备注后保存|保存成功，详情返回更新后的值，审计记录变更前后值|正向|
<!-- ctx:end -->
<!-- ctx:TD-RBAC-001 -->
### 4.2 模块（限界上下文）到部署单元映射与数据主权
|模块|部署单元|职责边界|独占数据主权（仅本模块可读写）|
|---|---|---|---|
|MOD-CONFIG 系统配置|riccon-rbac-server|字典类型/字典项与参数维护、状态与唯一性规则、按编码读取启用字典项与参数值|config_dict_type、config_dict_item、config_param|
部署单元为单一后端服务，不按模块拆分为独立服务，因此由 TD-RBAC-001 统一承载服务边界；后续数据库设计 DB 文档与 API 文档均以本方案单一服务为边界。所有数据表按上述模块独占，任何模块不得通过 SQL、Mapper 或实体直接读写其他模块的数据表；跨模块只能调用对方公开应用接口。
### 6.1 表清单与数据主权
全部 17 张表均为首版新增，无既有表修改；每张表仅由所属模块读写，其他模块经公开接口协作：
数据分级依据《安全开发规范》3.1：公开、内部、敏感、高敏感四级；敏感与高敏感表在界面与导出按规则脱敏或校验单独权限，密码只存 BCrypt 散列、令牌与验证码只存摘要，高敏感审计日志按只追加与最小权限访问控制；系统不采集证件号、手机号、银行卡号等额外敏感信息，高敏感表存储保护结论为密码仅存不可逆 BCrypt 散列、会话令牌与验证码仅存摘要；数据库设计文档须在数据字典逐表标注并沿用本级别，细化存储保护与访问控制。
<!-- ctx:end -->
<!-- ctx:ADR-0007 -->
## 3. 选定方案
选定方案 A：业务表逻辑删除（is_deleted + delete_token）+ 用户个人信息立即清除 + 审计与登录日志 180 天只追加保留；状态：已采纳；决策日期：2026-12-30（Q-TD-08）。
- 逻辑删除基线：user_account、user_role、role_info、role_menu、role_data_scope_dept、menu_node、dept_node、config_dict_type、config_dict_item、config_param 均使用 is_deleted（0 未删除、1 已删除）与 delete_token（未删除恒为 0，删除时写入该行主键 id 或全局唯一删除令牌）；业务唯一键唯一索引包含 delete_token，从而未删除记录保持业务唯一且删除后允许按规则重建；应用查询默认过滤 is_deleted=0，不做物理删除；具体字段类型、索引与清理脚本由数据库设计文档细化。
- 用户删除：IF-USER-07 在单一 MySQL 本地数据库事务内校验操作者数据范围与保护规则（当前登录用户与初始超级管理员不可删除），逻辑删除用户行并覆盖/清除登录账号、姓名、归属部门关联与 user_role 关联等个人信息，使通过用户表无法再检索或识别该自然人，调用 IF-AUTH-13 不可逆清除 auth_credential 凭证数据，并在同一数据库事务内调用 IF-AUTH-11 的数据库部分将该用户全部 auth_session 标记失效，同时记录删除操作与删除前值成功审计；该数据库事务内只包含 MySQL 操作，禁止访问 Redis 或其他缓存（MySQL 数据库设计规范 7.1）。事务提交后按 ADR-0003 §3 清理该用户 Redis 活跃会话索引，若清理失败则进行有限重试、记录 ERROR 日志并触发 P1 告警与待补偿，由运维按用户重试补偿；同时 IF-AUTH-09 每次请求复核 auth_session 状态并经 IF-USER-12 校验用户存在且启用，确保即使会话索引未及时清除，已删除用户后续请求仍默认拒绝。被删除用户不可再登录。审计与登录日志中的历史操作事实（操作人/账号快照、操作对象）按不少于 180 天审计保留要求独立于用户表存续，超期后随归档清理；备份中的历史个人信息按备份周期滚动覆盖并受访问控制。
- 其他业务主数据删除：角色删除仅在无关联用户时允许，同步移除 role_menu 与 role_data_scope_dept 关联；菜单/按钮节点删除需无子节点，并通过 IF-ROLE-15 同步清理 role_menu 授权；部门删除需非根部门、无下级部门、无归属用户且未被角色自定义数据范围引用；字典项删除记录删除前值审计；字典类型存在字典项时不可删除；参数删除后按编码读取返回未找到。所有删除均记录操作审计，失败删除同样记录失败审计。
- 日志只追加与保留：audit_login_log 与 audit_operation_log 不定义修改/删除接口，应用账号仅 INSERT/SELECT 权限；数据库层面通过账号权限限制 UPDATE/DELETE；日志按操作时间月度分区，保留不少于 180 天，产生满 180 天（含）仍在线可查询导出；记录超过 180 天且整月记录均超过 180 天后，由运维使用独立归档账号每月归档至企业内网受控归档存储的加密文件、核对成功后清理对应分区，归档存储位置、归档频率与归档数据查询恢复方式见 ADR-0009，应用与普通管理员不可执行；登录与操作审计的查询、导出、脱敏与完整账号查看规则见 ADR-0006。
- 会话与临时数据：auth_session 失效后保留 7 天再由应用惰性清理或运维清理；platform_idempotency_record 采用物理清理口径（不设 is_deleted/delete_token，按幂等键与接口标识唯一）保留 24 小时后删除，快照仅保存非敏感业务响应字段；Redis 键（验证码、频率限制、活跃会话索引）按各自 TTL 自动过期，不作为长期事实源；auth_credential 随用户删除与个人信息清除流程一并清除或不可恢复地覆盖凭证敏感信息，避免残留可登录凭据。
- 个人信息清除范围：清除范围清单包括 user_account、user_role、auth_credential、auth_session、审计快照、幂等快照、Redis 键与备份，具体清除与保留边界由隐私与运维说明承载（在 TD-RBAC-001 §2 与 §10.2 登记为交付物与依赖）。
- 初始化数据保护：根部门、内置超级管理员角色、初始超级管理员账号通过固定标记保护，不可删除/停用（初始账号不可停用/删除，内置角色不可编辑/停用/删除，根部门不可删除/调整上级），其删除请求被拒绝并记录失败审计。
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
#### API-RBAC-006-13 新增参数
- 接口项：IF-CONFIG-13；方法与路径：POST /v1/params；operationId：createParam
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：paramCode、paramName、paramValue、enableStatus、remark；首次响应快照白名单：paramId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：CreateParamRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：ParamIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160008（400 状态取值非法）、160009（409 参数编码已存在）、160011（400 参数名称必填）、160012（400 参数值必填）
- 行为说明：校验编码全局唯一且不可修改、名称与参数值必填、状态合法（缺省启用）；记录新增审计。
#### API-RBAC-006-14 编辑参数
- 接口项：IF-CONFIG-14；方法与路径：PUT /v1/params/{paramId}；operationId：updateParam
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：paramId(path)、paramCode、paramName、paramValue、remark、version；首次响应快照白名单：paramId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|paramId|path|string（十进制数字标识）|是|参数标识|
- 请求体：UpdateParamRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：ParamIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160010（400 参数编码不可修改）、160011（400 参数名称必填）、160012（400 参数值必填）
- 行为说明：编码不可修改；更新名称、参数值与备注；记录变更前后值审计；状态变更使用 IF-CONFIG-15。
#### CreateParamRequest
新增参数请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|paramCode|string|否|是|参数编码，全局唯一且创建后不可修改|
|paramName|string|否|是|参数名称，必填；空白返回 160011|
|paramValue|string|否|是|参数值，必填；空白返回 160012|
|enableStatus|string|否|否|状态：ENABLED 或 DISABLED；缺省为 ENABLED；非法值由业务校验返回 160008|
|remark|string|否|否|备注|
#### UpdateParamRequest
编辑参数请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|paramCode|string|否|否|只读字段：传入值且与当前编码不一致时返回 160010；相同值忽略|
|paramName|string|否|是|参数名称，必填；空白返回 160011|
|paramValue|string|否|是|参数值，必填；空白返回 160012|
|remark|string|否|否|备注|
|version|integer|否|是|乐观锁版本号，必须等于当前参数 version|
#### ParamIdVersion
参数新增/编辑结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|paramId|string|否|是|参数标识|
|version|integer|否|是|更新后的乐观锁版本号|
<!-- ctx:end -->
<!-- ctx:DB-RBAC-001 -->
## 2. 表清单
全部 17 张表均为首版新增业务表；每张表仅由所属模块读写，无数据库外键与级联。DDL 中的表/字段注释与 §3、§4 保持一致。数据库 riccon_rbac 另由 Flyway 迁移工具创建 1 张迁移元数据表 flyway_schema_history（非业务表，结构由 Flyway 管理，不纳入本表清单与 17 张业务表 DDL；权限与回滚见 §8、§9）。
|表名|用途|
|---|---|
|config_dict_type|MOD-CONFIG；字典类型（内部）|
|config_dict_item|MOD-CONFIG；字典项（内部）|
|config_param|MOD-CONFIG；系统参数配置（内部）|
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
### 4.1 索引清单
|索引名|表|字段|类型|
|---|---|---|---|
|uk_config_dict_type_dict_code_delete_token|config_dict_type|dict_code, delete_token|唯一索引|
|idx_config_dict_type_create_time_id|config_dict_type|create_time, id|普通索引|
|uk_config_dict_item_dict_type_id_item_value_delete_token|config_dict_item|dict_type_id, item_value, delete_token|唯一索引|
|idx_config_dict_item_dict_type_id_display_order_id|config_dict_item|dict_type_id, display_order, id|普通索引|
|uk_config_param_param_code_delete_token|config_param|param_code, delete_token|唯一索引|
|idx_config_param_create_time_id|config_param|create_time, id|普通索引|
<!-- ctx:end -->
<!-- ctx:UIUX-RBAC-001 -->
### 2.3 逐页交互规则
#### P10 参数管理
- 页面结构：页头「参数管理」+ 说明 + 主按钮「新增参数」；筛选区：参数名称（paramName，精确匹配）、参数编码（paramCode，精确匹配）、状态（enableStatus）；已选 chips、排序「排序：创建时间降序」；表格列：参数（paramName + paramCode 等宽辅助行）、参数值（paramValue，自动换行完整展示）、状态、备注、操作（编辑、停用/启用、删除）；分页默认 20 条。
- 新增参数抽屉：字段参数编码（必填，全局唯一且创建后不可修改）、参数名称（必填）、参数值（必填，多行文本输入，允许较长字符串并自动换行）、备注（选填）、状态（仅新建可设，默认启用）；提交 API-RBAC-006-13（paramCode、paramName、paramValue、enableStatus、remark）；该新增操作无 version，100005 按 §5.5 ② 提示并保留输入，不显示「刷新数据」按钮。编辑抽屉：参数编码只读并提示「参数编码创建后不可修改」，参数名称、参数值、备注可编辑；状态只读并提示「状态变更请在列表中通过停用或启用操作完成」；提交 API-RBAC-006-14（省略 paramCode 或提交相同值，携带 paramName、paramValue、remark、version，不提交状态字段）；该编辑操作携带 version，100005 按 §5.5 ① 提示并保留输入、提供「刷新数据」按钮。
- 启停与删除：停用使用确认框，说明「停用后按编码读取将返回参数已停用且不返回参数值；可稍后重新启用。」确认「停用参数」，默认焦点取消；启用不弹确认框，点击后按钮加载并直接调用 API-RBAC-006-15 提交 enableStatus=ENABLED 与 version，成功给出轻提示。停用同样调用 API-RBAC-006-15（enableStatus=DISABLED、version）。删除确认框标题「删除参数「{paramName}」？」，正文「删除后按编码读取该参数将返回未找到结果，此操作不可撤销。」确认「删除参数」；调用 API-RBAC-006-16（version 查询参数 + 幂等键）。停用/启用与删除等无输入确认类、带 version 操作返回 100005 时按 §5.5 ① 提示刷新列表确认最新状态后重试。
- 错误映射：160008 状态取值非法、160009 参数编码已存在、160010 参数编码不可修改、160011 参数名称必填、160012 参数值必填；按字段或页内提示展示并保留输入。100005 按操作类型分别适用 §5.5 场景①（编辑、启停、删除）与场景②（新增参数）。
### 4.2 页面 10 状态标注表
|页面|初始加载|加载中|空数据|部分数据|加载失败|无权限|只读|禁用|长文本|超长列表|
|---|---|---|---|---|---|---|---|---|---|---|
|P10 参数管理|元素：内容区启动态；操作：无；文案：「正在校验会话并加载权限…」|元素：筛选禁用，表格 6 行骨架；操作：等待；文案：无障碍文本「正在加载参数列表…」|元素：空状态卡；无筛选操作「新增参数」；有筛选操作「清除全部筛选」；文案：「暂无参数」+「创建参数后可供业务按编码读取。」或「没有符合筛选条件的参数」|不适用：单次分页查询整体返回，无独立局部数据块；失败按加载失败处理。|元素：整页错误状态卡；操作：「重试」「返回上一个可用页面」；文案：「参数列表加载失败。请稍后重试，或检查网络连接。」|元素：403 状态视图；操作：「返回上一个可用页面」「退出登录」；文案：「无权限访问。当前账号缺少参数管理查询权限（sys:param:list）。」|元素：顶部只读提示条 + 表格；写操作隐藏；操作：筛选、分页；文案：「只读模式：仅可查看参数列表。」|不适用：参数无业务禁用态（写操作受权限控制，启停与删除无保护限制）。|元素：超长参数值与备注在表格与抽屉内自动换行；操作：同默认；文案：不截断，完整展示。|元素：分页器（默认 20 条，可选 10/20/50/100），仅渲染当前页；操作：页码、每页条数、筛选；文案：「共 {total} 条」。|
### 5.4 在线会话、安全策略、字典、参数与审计文案
|编号|场景|文案|关联需求/错误码|
|---|---|---|---|
|C-PARAM-01|标签与空态|H1「参数管理」；说明「按参数编码维护配置值；停用后按编码读取将返回参数已停用且不返回值。名称、编码筛选为精确匹配。」；主按钮「新增参数」；筛选「参数名称」「参数编码」（精确匹配）、「状态」；排序「排序：创建时间降序」；表头「参数」「参数值」「状态」「备注」「操作」；空态「暂无参数」+「创建参数后可供业务按编码读取。」或「没有符合筛选条件的参数」+「清除全部筛选」|FR-CONFIG-02-01/02、BR-CONFIG-01-05|
|C-PARAM-02|字段与按钮|新增「新增参数」；编辑「编辑参数「{paramName}」」；「参数编码 *」占位「例如 sys.upload.limit，创建后不可修改」，编辑只读提示「参数编码创建后不可修改」；「参数名称 *」占位「请输入参数名称」；「参数值 *」占位「请输入参数值」；「备注」占位「选填」；「状态」（仅新建可设，默认启用）；编辑提示「状态变更可在列表通过停用或启用操作完成」；按钮「创建参数」「保存修改」「取消」|BR-CONFIG-01-05、API-RBAC-006-13/14|
|C-PARAM-03|错误与确认|「请输入参数编码。」「参数编码已存在，请更换。」「请输入参数名称。」「请输入参数值。」；删除确认标题「删除参数「{paramName}」？」正文「删除后按编码读取该参数将返回未找到结果，此操作不可撤销。」确认「删除参数」；停用确认标题「停用参数「{paramName}」？」正文「停用后按编码读取将返回参数已停用且不返回参数值；可稍后重新启用。」确认「停用参数」；成功「已创建参数」「已保存参数」「已停用参数，按编码读取将不再返回参数值。」「已启用参数」|API-RBAC-006-15/16、BR-CONFIG-01-06、6.3|
### 7.1 六项标注逐页表
所有页面 lang="zh-CN"；每页有且仅有一个 H1；标题层级不跳级；装饰性图形 aria-hidden="true"，有信息的图形提供可见文字或可访问名称。页面动效遵循 §3.5，动态提示与焦点管理遵循 §2.1、§2.3。
|页面|标题层级|地标区域|阅读顺序与焦点顺序|图标/控件可访问名称|动态提示通知方式|图片替代文本|
|---|---|---|---|---|---|---|
|P10 参数管理|H1「参数管理」；表格视觉隐藏 caption；抽屉 H2|同 P03|H1 → 页头主操作 → 筛选 → 表格 → 分页 → 抽屉|关闭抽屉/对话框；顶部菜单按钮|同 P03|无信息图片|
### 7.2 键盘与焦点
- 全局：页面第一个可聚焦元素为「跳到主要内容」链接（仅聚焦时可见），其后依次为顶栏菜单按钮（小于 --ric-breakpoint-desktop 显示）、面包屑、用户菜单、侧栏导航、主内容（页面 H1、页头主操作、筛选或内容区）；侧栏分组为按钮（aria-expanded），Enter/Space 展开收起，叶子项为链接，Enter 激活后焦点移至页面 H1（tabindex="-1"）并设置 aria-current="page"。
- 筛选区：按视觉顺序 Tab 经过全部条件输入 → 查询 → 清除；输入框内 Enter 提交查询；chips 的移除按钮可聚焦且可访问名称含条件；清除全部后焦点回到筛选区或结果提示。
- 表格行操作：Tab 顺序按列从左到右、行从上到下；不使用正 tabindex；行操作按钮可聚焦；禁用按钮不可聚焦但旁附原因文本并通过 aria-describedby 关联；危险操作与普通操作间距明确。
- 抽屉与模态：打开时记录触发元素；焦点移入（确认框聚焦取消按钮或「继续编辑」；普通表单抽屉聚焦标题或首个字段；详情抽屉聚焦标题）；Tab 与 Shift+Tab 在覆盖层内循环；Esc 仅在非提交中关闭；关闭后焦点返回触发按钮；背景内容 inert 或 aria-hidden；提交中禁止关闭；关闭后滚动位置保持。
- 下拉与用户菜单：触发按钮带 aria-haspopup="menu" 与 aria-expanded；打开后焦点移入首项；上下方向键移动，Esc 关闭并返回触发按钮；点击外部关闭。
- 标签页（审计日志、角色抽屉）：role="tablist"、角色为 tab 与 tabpanel、左右方向键、Home、End 切换；Enter/Space 激活；aria-selected、aria-controls 关联面板。
- 树（菜单/部门/权限树）：展开收起按钮可聚焦并带 aria-expanded；节点主操作按钮可聚焦；层级通过嵌套列表与辅助文字表达；不依赖拖拽；搜索过滤保留祖先路径。
- 动态提示：成功/普通信息 Toast 为 role="status" 与 aria-live="polite" 不抢焦点；错误/需处理信息为 role="alert" 或页内持久提示；提交失败后焦点移至错误摘要（tabindex="-1"）；骨架容器带 aria-busy="true" 与视觉隐藏文本「正在加载…」。
<!-- ctx:end -->
<!-- SDLC:GENERATED:END -->

## 4. 开发任务清单

1. 核对 frontmatter `covers_ac`、`write_scope`、`blocked_by` 与 BUG-RBAC-010/011，确认不改变 HTTP/OpenAPI/DDL/AC/FR；编码前创建 `.sdlc/plans/TASK-CONFIG-02-02.json`（task-plan/v1，mode=feature，含文件、步骤、风险与验证证据声明），经用户确认并写 `.sdlc/active-task.json`。
2. 红阶段：先修改 `ParamOverlays.spec.ts` 状态只读提示断言为 UIUX C-PARAM-02 固定文案「状态变更可在列表通过停用或启用操作完成」并实跑目标测试保留真实失败日志（`.sdlc/evidence/g6/TASK-CONFIG-02-02-red-target.log`，退出码 1）；同时新增/扩展服务端错误摘要焦点用例：模拟创建参数 POST 返回 409/100005（`submitError`）与 400/160009（`fieldErrors` paramCode），断言 `[role="alert"].form-error-summary` 存在、`document.activeElement` 为摘要容器、错误文案/字段错误与输入保留。
3. 绿阶段：最小修改 `ParamFormDrawer.vue` 编辑态状态只读提示为「状态变更可在列表通过停用或启用操作完成」；不改变既有错误映射/请求逻辑。服务端错误摘要焦点 watch 若现有实现满足断言则直接保持（如实记录该部分测试为已存在分支的直接回归、不伪造红灯）；若断言失败则补最小修复并保留红绿证据。
4. 回归与证据：实跑 `pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-CONFIG-02-02-junit.xml` 全量 Vitest、`pnpm --dir frontend build`，保留红/绿与全量日志于 `.sdlc/evidence/g6/`；不修改依赖、构建配置或后端。
5. 交付与门禁：编写 `docs/tasks/rbac/rbac-task-config-02-02-delivery.md`，更新 task-list 与 BUG 回归/关闭记录，运行 lint/trace/docpack verify/stage-check G4/G5/G6 与独立 Critic；完成后清理 `.sdlc/active-task.json` 与临时文件，不推送。

## 5. 实现约束

write_scope 声明允许写入的路径 glob，与下表逐项一致；本任务为无规格变化的缺陷与测试补齐切片，仅改动参数编辑抽屉文案与对应 Vitest，不越界修改 API/OpenAPI、后端实现、其他模块、共享底座、构建配置、模板、契约或门禁脚本；受保护路径及 `.sdlc/evidence`、`.sdlc/reviews` 由执行期 guard 保护，不得绕过；历史 TASK/DELIVERY/计划/JUnit/审查记录不修改。

<!-- table:write-scope -->

| 允许写入路径（glob） | 说明 |
| --- | --- |
| frontend/src/views/config/param/ParamFormDrawer.vue | 编辑态状态只读提示对齐 C-PARAM-02 固定文案 |
| frontend/tests/unit/config-param/ParamOverlays.spec.ts | 文案断言更新与服务端错误摘要焦点回归测试 |

## 6. 自测要求

- 红阶段目标测试真实失败（退出码 1，状态提示断言不匹配），修复后目标测试与全量 Vitest 通过（退出码 0）；测试断言具体文案、`form-error-summary` role=alert 与 `tabindex=-1`、`document.activeElement` 等于摘要元素、字段错误文案「参数编码已存在，请更换。」与输入保留，不使用模糊断言。
- 服务端 100005 场景断言不显示「刷新数据」按钮且保留输入并聚焦摘要；160009 场景断言 `#paramCodeError` 或 drawer 文本含字段错误并聚焦摘要。
- 全量 `pnpm --dir frontend test`、`pnpm --dir frontend build` 实跑并记录真实退出码；不得把未执行写成通过；JUnit 归档 `.sdlc/evidence/TASK-CONFIG-02-02-junit.xml`。

## 7. 依赖与风险

依赖 `TASK-CONFIG-02-01` 已交付的 P10 参数管理页面、`ParamFormDrawer.vue` 与 `ParamOverlays.spec.ts`；本任务由 CR-20270102-008 授权，修改旧 TASK 交付文件后原 TASK G5 证据由本任务新审查记录按门禁跨任务继承规则覆盖，不修改旧 TASK/DELIVERY/计划/JUnit/审查记录基线。风险：修改既有测试断言属于纠正过期预期，不降低既有断言覆盖；参数服务端错误摘要焦点 watch 已存在，测试需异步等待 `nextTick`/`flushPromises` 后断言；UIUX §2.3 与 §5.4 固定文案表差异不修改上游，按 C-PARAM-02 固定文案清单并登记。回滚：恢复 `ParamFormDrawer.vue` 文案与原 `ParamOverlays.spec.ts` 断言（不推荐，会重新偏离固定文案）。

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| UIUX §2.3 与 C-PARAM-02 重复表述差异 | 中/低 | 按固定文案清单 C-PARAM-02 对齐并在 CR/DELIVERY 登记差异，不改上游基线 | 目标/全量 Vitest 与 Critic 核对 |
| 服务端错误摘要焦点断言受异步渲染影响 | 中/低 | 使用 `flushPromises`/`nextTick` 并断言具体摘要元素 | ParamOverlays 目标测试与全量 Vitest |
| 修改旧 TASK 文件使旧 G5 证据判定变化 | 中/低 | 新任务独立审查记录包含新 `code_files` 快照，旧 JUnit/计划不改 | 复跑 G5 全局与受影响旧 TASK 门禁 |

## 8. 完成判据（只读）

写域内编译与自测通过、全部 AC 有用例映射、`TASK-CONTEXT-INCOMPLETE` 清零、sdlc-gate 门禁零 error，由正确性门禁与独立 Critic 判定是否达标（本节不手写通过结论）。

## 9. 开放问题

当前无未闭环开放问题；新增问题须登记影响、期限与状态。

<!-- table:open-questions -->

| 序号 | 问题 | 影响 | 期限 | 结论 | 状态 |
| --- | --- | --- | --- | --- | --- |

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：CR-20270102-008 授权新增 TASK-CONFIG-02-02，对齐参数状态只读固定文案并补服务端错误摘要焦点测试 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应基线独立 Critic：doc_scope 纳入 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md` 承接 G6 回填，其余任务范围与步骤不变 |
