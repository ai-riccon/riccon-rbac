---
code: TASK-CONFIG-01-02
template_version: v4.0
version: v1.2
title: 字典管理遗留 minor 缺陷修复与测试补齐任务包
所属特性: FEAT-CONFIG-01
所属模块: MOD-CONFIG
变更来源: CR-20270102-008
write_scope:
  - frontend/src/views/config/dict/useDictWriteActions.ts
  - frontend/src/views/config/dict/DictItemPanel.vue
  - frontend/src/views/config/dict/DictItemTable.vue
  - frontend/src/views/config/dict/DictTypePanel.vue
  - frontend/tests/unit/config-dict/**
doc_scope:
  - docs/tasks/rbac/task-list.md
  - docs/tasks/rbac/rbac-task-config-01-02-delivery.md
  - docs/testing/rbac/rbac-20270102-bugs.md
  - docs/testing/rbac/rbac-tr-v1.0.0-revised.md
allowed_commands:
  - pnpm --dir frontend test
  - pnpm --dir frontend build
  - pnpm --dir frontend test -- tests/unit/config-dict
environment: local-dev-container
blocked_by:
  - TASK-CONFIG-01-01
covers_ac:
  - AC-CONFIG-01-01
  - AC-CONFIG-01-06
slice_focus: focused
---

# 字典管理遗留 minor 缺陷修复与测试补齐任务包

## 1. 任务说明

修复 `TASK-CONFIG-01-01` 交付遗留清单与独立 Critic minor findings（BUG-RBAC-008、009、011 中字典部分）：① 字典项编辑 100005「刷新数据」路径补齐 Vitest 回归（含记录不在当前筛选/分页时仍回填最新标签、显示顺序与 version 并以最新 version 提交成功）；② `findLatestItem` 优先按 `itemValue` 精确筛选定位覆盖 20,000 条容量（同类型值唯一键；API 分页偏移上限 10000 决定纯翻页最多 10,200 条，不能覆盖 20,000），找不到再按合法分页上限兜底扫描，仍未找到时显示明确错误并刷新列表，不静默保留旧 version；③ P09 右面板 section 声明 `aria-busy`（加载/提交中），编辑/停用/启用/删除类型与行内编辑/停用/启用/删除及空态新增按钮在提交中显示「处理中…」，并新增提交中态断言。本任务不改变 HTTP/OpenAPI、DDL、权限、审计、AC/FR。

本任务覆盖 FEAT-CONFIG-01 的 AC-CONFIG-01-01、AC-CONFIG-01-06，修复 P09 字典项 100005 刷新与维护区加载/提交态可访问性缺陷并补齐测试。

## 2. 引用区（上游引用与章节声明）

引用区声明本任务需核对的上游文档、版本与章节；`slice_focus: focused` 时第 3 节由 docpack 按任务范围（frontmatter `covers_ac` 与任务正文）投影生成，提交实现前须确认第 3 节已刷新且校验值一致。

<!-- table:task-refs -->

| 引用的文档 | 来源 | 定位 | 版本 | 需读章节 | 校验值 |
| --- | --- | --- | --- | --- | --- |
| PRD-100 | 需求总纲 | docs/requirements/rbac/prd-100-rbac-framework.md | v1.0 | 5、6、8 | 7141a636aaaf |
| MOD-CONFIG | 模块需求文档 | docs/requirements/rbac/config/config-mod.md | v1.0 | 4、7、9、11 | 48a734b2aa9c |
| FEAT-CONFIG-01 | 特性卡 | docs/requirements/rbac/config/config-feat-01-dictionary.md | v1.0 | 4、6、7 | be7f6e29eaa2 |
| TD-RBAC-001 | 技术方案 | docs/design/rbac/rbac-td-001-architecture-revised-v3.md | v1.8 | 4.2、6.1、8.2 | ad6a92cc69af |
| ADR-0007 | 架构决策 | docs/design/rbac/rbac-adr-0007-deletion-retention.md | v1.3 | 3 | 1b87861995bb |
| API-RBAC-006 | 接口文档 | docs/design/rbac/rbac-api-006-config-revised-v2.md | v1.2 | 1-3 | 3994f6270d9b |
| DB-RBAC-001 | 数据库设计 | docs/design/rbac/rbac-db-001-architecture-revised-v5.md | v1.10 | 2、4.1 | b64a41c065f7 |
| UIUX-RBAC-001 | UI/UX 交互规范 | docs/design/rbac/rbac-uiux-001-admin-console.md | v1.4 | 2.1、2.3、4.2、4.3、5.4、7.1、7.2 | 6c921d77a3ec |

## 3. 生成区（工具写入，禁止手改）

生成区由 `docpack build` 写入上游上下文投影与校验值，禁止手工修改；上游变化后执行 `docpack refresh` 重建。

### 机器生成切片快照

<!-- SDLC:GENERATED:BEGIN -->
ctx: §1、§2、§2.1、§2.3、§3、§4、§4.1、§4.2、§4.3、§5、§5.4、§6、§6.1、§7、§7.1、§7.2、§8、§8.2、§9、§11
> 离线可执行层：已内嵌上游上下文投影。
> 紧凑投影：按任务范围投影（AC/FR/规则/接口/表/页面/约束），去重去噪；完整上游见 §2。
> 受控追读层：仅 frontmatter `allow_upstream_read: true` 时可只读核对 §2 白名单；上游与快照不一致须立即停止并请求刷新，不得按新上游直接编码。
<!-- ctx:manifest
v=1 mode=focused scope=covers_ac complete=true budget=65536 total_bytes=46896
doc=PRD-100 path=docs/requirements/rbac/prd-100-rbac-framework.md v=v1.0 decl=5,6,8 sections=5 omitted=1,2,3,4,6,7,8,9,10,11,变更记录 doc_hash=62b25a8093862be3 slice_hash=bc9f257225bc841d bytes=1810
doc=MOD-CONFIG path=docs/requirements/rbac/config/config-mod.md v=v1.0 decl=4,7,9,11 sections=7,9 omitted=1,2,3,4,5,6,8,10,11,12,13,14,15,16,17,18,附录：业务侧验收核对要点 doc_hash=ae4c22e365d60329 slice_hash=95d34644975d9cf0 bytes=2726
doc=FEAT-CONFIG-01 path=docs/requirements/rbac/config/config-feat-01-dictionary.md v=v1.0 decl=4,6,7 sections=4,6 omitted=1,2,3,5,7,8,变更记录 doc_hash=72c5908c65fea8de slice_hash=18b94d2bac05131a bytes=1069
doc=TD-RBAC-001 path=docs/design/rbac/rbac-td-001-architecture-revised-v3.md v=v1.8 decl=4.2,6.1,8.2 sections=4.2,6.1 omitted=1,2,3,3.1,3.2,4,4.1,4.3,4.4,4.5,4.6,5,5.1,5.2,5.3,6,6.2,7,8,8.1,8.2,8.3,9,10,10.1,10.2,11,12,13,14,15,附录：设计核对清单 doc_hash=6e11a10d4fee0d5d slice_hash=99fdbf72e7a69541 bytes=1510
doc=ADR-0007 path=docs/design/rbac/rbac-adr-0007-deletion-retention.md v=v1.3 decl=3 sections=3 omitted=1,2,4,5,6,变更记录 doc_hash=1da6f606213cb312 slice_hash=3515ac92b399414c bytes=4621
doc=API-RBAC-006 path=docs/design/rbac/rbac-api-006-config-revised-v2.md v=v1.2 decl=1,2,3 sections=2,2.1,CreateDictTypeRequest,DictTypeIdVersion,CreateDictItemRequest,UpdateDictItemRequest,DictItemIdVersion omitted=1,2.2,DictTypeItem,DictTypePage,UpdateDictTypeRequest,DictItemItem,DictItemPage,EnabledDictItem,EnabledDictItemPage,ParamItem,ParamPage,CreateParamRequest,UpdateParamRequest,UpdateParamStatusRequest,ParamIdVersion,ParamStatusResult,ParamValueResult,2.3,3,4,变更记录 doc_hash=ab9f04bcefd18062 slice_hash=0be8e02888dee9f0 bytes=7732
doc=DB-RBAC-001 path=docs/design/rbac/rbac-db-001-architecture-revised-v5.md v=v1.10 decl=2,4.1 sections=2,4.1 omitted=1,1.1,1.2,1.3,1.4,3,3.1,3.2,4,4.2,5,6,6.1,6.2,6.3,6.4,7,7.1,7.2,7.3,7.4,8,8.1,8.2,8.3,9,9.1,9.2,9.3,9.4,9.5,10,变更记录 doc_hash=b2f62b881ec0d8f3 slice_hash=b653184718e6779e bytes=5363
doc=UIUX-RBAC-001 path=docs/design/rbac/rbac-uiux-001-admin-console.md v=v1.4 decl=2.1,2.3,4.2,4.3,5.4,7.1,7.2 sections=2.1,2.3,4.2,5.4,7.1,7.2 omitted=1,1.1,1.2,1.3,1.4,1.5,2,2.2,2.4,3,3.1,3.2,3.3,3.4,3.5,3.6,3.7,4,4.1,4.3,4.4,4.5,5,5.1,5.2,5.3,5.5,5.6,5.7,6,7,7.3,7.4,8,9,9.1,9.2,9.3,9.4,变更记录 doc_hash=819ca9410daf9c8d slice_hash=80145d63682374bd bytes=22065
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
|BR-CONFIG-01-01|新增或编辑字典类型|字典类型编码全局唯一且创建后不可修改；名称必填；状态取值为启用或停用，新增未指定状态时默认启用；编码重复、名称为空、状态非法或修改编码被拒绝并提示原因|编码与名称按文本精确比较，时区 UTC+8|
|BR-CONFIG-01-02|在同一字典类型下新增或编辑字典项|同一字典类型下字典项值不可重复且字典项值必填；字典项标签必填；显示顺序为正整数；状态取值为启用或停用，新增未指定状态时默认启用；违反时拒绝保存并提示原因|字典项值按文本精确比较，显示顺序按正整数计，时区 UTC+8|
|BR-CONFIG-01-03|按字典类型编码获取字典项|仅返回状态为启用的字典项并按显示顺序升序排列；字典类型停用或不存在时返回空列表；字典项停用后不出现在结果中；管理端可查询全部状态用于维护|显示顺序按正整数升序，时区 UTC+8|
|BR-CONFIG-01-04|删除字典类型或字典项|存在字典项的字典类型不可删除；删除无字典项的类型允许；删除字典项允许并记录审计含删除前值|时间按操作时刻记录，时区 UTC+8|
|BR-CONFIG-01-07|字典类型、字典项或参数发生新增、编辑、删除或状态变更|记录操作审计，包含操作人、时间、来源地址、模块、操作类型、操作对象、结果与变更前后值；失败操作同样记录失败原因|时间按操作时刻记录，时区 UTC+8|
|BR-CONFIG-01-08|业务项目或用户调用按字典类型编码获取字典项，或按参数编码读取参数值|调用方身份来自当前登录用户；获取字典项须具备字典读取权限项，读取参数值须具备参数读取权限项；具备对应权限项时按 BR-CONFIG-01-03 或 BR-CONFIG-01-06 返回结果；未授权调用被拒绝并提示无权限且不返回数据；内置超级管理员角色放行|权限判断默认拒绝，时区 UTC+8|
## 9. 非功能需求（业务口径）
- 安全：字典与参数管理写操作须校验权限并记录审计；字典与参数读取按当前登录用户权限标识校验，未授权调用被拒绝且不返回数据；字典与参数编码全局唯一且不可修改。
- 性能：在 1000 条字典项或参数、50 个并发用户查询列表或按编码读取的场景下，平均响应时间不超过 2 秒，失败率低于 1%（测量条件：压测统计平均耗时与失败比例）。
- 一致性：按编码读取的启用结果与停用状态即时一致，状态变更后下一次读取立即反映最新结果。
<!-- ctx:end -->
<!-- ctx:FEAT-CONFIG-01 -->
## 4. 功能需求
|编号|功能需求|优先级|
|---|---|---|
|FR-CONFIG-01-01|系统应支持按名称、编码、状态查询字典类型列表与详情，分页返回编码、名称、状态与备注|P0|
|FR-CONFIG-01-03|系统应支持维护字典项，校验同一字典类型下字典项值唯一、标签与值必填、显示顺序为正整数、状态取值为启用或停用且新增默认启用，列表按显示顺序升序返回|P0|
## 6. 验收标准
|编号|对应 FR|前提|操作|预期结果|类型|
|---|---|---|---|---|---|
|AC-CONFIG-01-01|FR-CONFIG-01-01|存在多个字典类型且操作者具备字典管理权限|查询字典类型列表，再按名称与状态筛选|返回分页数据，包含编码、名称、状态与备注；筛选仅返回匹配记录|正向|
|AC-CONFIG-01-06|FR-CONFIG-01-03|存在字典项|编辑字典项标签与显示顺序后保存；删除另一字典项|编辑成功，列表返回更新后的值，审计记录变更前后值；删除成功，列表不再返回被删除项，审计记录删除前值|正向|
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
#### API-RBAC-006-03 新增字典类型
- 接口项：IF-CONFIG-03；方法与路径：POST /v1/dict-types；operationId：createDictType
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictCode、dictName、enableStatus、remark；首次响应快照白名单：dictTypeId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：CreateDictTypeRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：DictTypeIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160001（409 字典类型编码已存在）、160008（400 状态取值非法）、160014（400 名称必填）
- 行为说明：校验编码全局唯一且不可修改、名称必填、状态取值合法；未指定状态默认启用；记录新增审计。
#### API-RBAC-006-07 新增字典项
- 接口项：IF-CONFIG-07；方法与路径：POST /v1/dict-types/{dictTypeId}/items；operationId：createDictItem
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictTypeId(path)、itemValue、itemLabel、displayOrder、enableStatus；首次响应快照白名单：dictItemId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictTypeId|path|string（十进制数字标识）|是|字典类型标识|
- 请求体：CreateDictItemRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：DictItemIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160003（409 字典项值已存在）、160004（400 字典项值必填）、160005（400 标签必填）、160006（400 显示顺序必须为正整数）、160008（400 状态取值非法）
- 行为说明：同类型下字典项值唯一、值与标签必填、显示顺序正整数、状态合法（缺省启用）；记录新增审计。
#### API-RBAC-006-08 编辑字典项
- 接口项：IF-CONFIG-08；方法与路径：PUT /v1/dict-items/{dictItemId}；operationId：updateDictItem
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictItemId(path)、itemValue、itemLabel、displayOrder、enableStatus、version；首次响应快照白名单：dictItemId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictItemId|path|string（十进制数字标识）|是|字典项标识|
- 请求体：UpdateDictItemRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：DictItemIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160003（409 字典项值已存在）、160004（400 字典项值必填）、160005（400 标签必填）、160006（400 显示顺序必须为正整数）、160008（400 状态取值非法）
- 行为说明：更新字典项值、标签、显示顺序与状态；校验同类型值唯一、必填与正整数；记录变更前后值审计。
#### CreateDictTypeRequest
新增字典类型请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|dictCode|string|否|是|字典类型编码，全局唯一且创建后不可修改|
|dictName|string|否|是|字典类型名称，必填；空白返回 160014|
|enableStatus|string|否|否|状态：ENABLED 或 DISABLED；缺省为 ENABLED；非法值由业务校验返回 160008|
|remark|string|否|否|备注|
#### DictTypeIdVersion
字典类型新增/编辑结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|dictTypeId|string|否|是|字典类型标识|
|version|integer|否|是|更新后的乐观锁版本号|
#### CreateDictItemRequest
新增字典项请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|itemValue|string|否|是|字典项值，同一字典类型下唯一且必填；空白返回 160004|
|itemLabel|string|否|是|字典项标签，必填；空白返回 160005|
|displayOrder|integer|否|是|显示顺序，正整数；0 或负数由业务校验返回 160006|
|enableStatus|string|否|否|状态：ENABLED 或 DISABLED；缺省为 ENABLED；非法值由业务校验返回 160008|
#### UpdateDictItemRequest
编辑字典项请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|itemValue|string|否|是|字典项值，同一字典类型下唯一且必填；空白返回 160004|
|itemLabel|string|否|是|字典项标签，必填；空白返回 160005|
|displayOrder|integer|否|是|显示顺序，正整数；0 或负数由业务校验返回 160006|
|enableStatus|string|否|是|状态：ENABLED 或 DISABLED；非法值由业务校验返回 160008|
|version|integer|否|是|乐观锁版本号，必须等于当前字典项 version|
#### DictItemIdVersion
字典项新增/编辑结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|dictItemId|string|否|是|字典项标识|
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
### 2.1 全局交互规则
- **页面结构与主操作**：每页有且只有一个 H1 与一个主要操作按钮（位于页头右侧；无权限时主操作隐藏，此时页面无主按钮）；每页顶部先说明页面目的，再展示与当前任务直接相关的信息和操作；危险操作使用危险色且不与主操作相邻；行内操作使用文字按钮并始终可见，不依赖悬停出现。
- **反馈时限**：任何操作触发后 100 毫秒内出现可见状态变化（按下、聚焦、选中、加载指示）；预计超过 1 秒的异步动作显示加载指示并禁用重复触发；预计超过 3 秒的动作（导出 CSV、超大列表加载）显示进度或说明文字；成功结果使用 4 秒自动消失的轻提示（role="status"）并同步界面变化；失败与需要用户处理的信息使用页内或弹窗内的持久提示（role="alert"），说明发生了什么与下一步动作，不自动消失。加载期间禁止重复触发并保留用户输入。
- **表单规则**：标签统一置于字段上方并始终可见，必填字段使用星号标记（aria-hidden="true"）并设置 required / aria-required="true"；失焦执行单字段校验，提交执行全量校验；错误显示在对应字段旁并说明修正方法，同时在错误摘要中汇总；提交失败保留全部输入并将焦点移至错误摘要；离开有未保存修改的抽屉、页面或切换角色抽屉标签前弹出确认框「放弃未保存的修改？」（默认焦点「继续编辑」）；密码字段使用 type="password" 与正确的 autocomplete，允许密码管理器与粘贴，禁止回显到提示、URL、日志或浏览器存储。
- **防重复提交、幂等与并发**：所有写操作提交期间按钮禁用并带加载指示与 aria-busy="true"，提交中不可通过 Esc 或遮罩关闭弹窗；非豁免写接口携带请求头 Idempotency-Key（8 至 64 字符），每次用户新提交生成新键（如随机 UUID 或等长随机串），仅网络失败重试同一请求体时复用原键，成功后清理；前端不得将幂等键展示在界面或写入 URL。若响应头 Idempotent-Replay: true，视为重放响应而非本次新操作生效：普通写操作提示「该请求已处理（重放响应），未重复执行操作。」并刷新数据；修改密码/重置密码/新增用户的重放提示「本次提交此前已处理，未再次执行该操作；密码类操作请以重新登录验证结果为准。」且不得宣称新密码已生效。编辑、状态、分配、数据范围与删除请求携带当前 version；409 且错误码 100005 统一按资源状态冲突处理：带 version 的表单/列表写操作提示「数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。」并提供「刷新数据」按钮（刷新后重新回填最新值）；无编辑输入的确认类操作（删除、停用等）去掉「你的输入已保留」并提示刷新列表确认最新状态；无 version 的写操作（新增表单、强制下线、修改密码等）按各页专用文案处理，其中新增表单提示「请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。」且不显示「刷新数据」按钮；409 且错误码 100006 时提示「请求参数与上次提交不一致，请关闭后重新操作。」；网络异常或超时提示「网络异常，未能完成请求。请检查网络后重试。」并提供重试。
- **分页与筛选**：列表数据量可能超过 20 条时均提供筛选或搜索（P07、P09 字典项因 CR-20261231-003 已支持服务端全量筛选）；筛选区显示已选条件标签（chips）、支持单个移除与「清除全部筛选」，并始终显示当前排序状态；普通列表默认每页 20 条，可选 10/20/50/100（均不超过最大值 200），切换筛选条件自动回到第 1 页；非审计列表偏移量 (pageNum-1)*pageSize 不得超过 10000，若请求页偏移将超过 10000，前端阻止提交并提示「分页偏移量超出上限，请缩小筛选范围或减少每页条数。」（若服务端仍返回 400 且错误码 100001，同样提示并保持当前页）。切换页码或每页条数时保留筛选条件。
- **时间与显示格式**：界面时间统一按 UTC+8 显示为 YYYY-MM-DD HH:mm:ss；提交接口时转换为带 +08:00 偏移的 ISO 8601 字符串；时间范围筛选的开始时间包含、结束时间不包含，界面在筛选区说明「开始时间（含）」「结束时间（不含）」；未指定时间范围时按接口口径查询当前全部在线日志分区，界面提示「未指定时间范围时查询当前全部在线日志分区；结束时间不包含在本查询内。」。
- **数据掩码与敏感信息**：用户姓名、登录账号与审计账号在列表与详情中默认脱敏：登录账号保留首字符与末字符、中间替换为 ***，长度不足 3 时全部显示 ***（如 z***n、ab 显示为 ***）；姓名保留首字符、其余替换为 *（如 张*）；审计操作审计 targetName 对象为用户时按姓名脱敏（如 张*），姓名为空时回退为账号脱敏；变更前后值与扩展信息由服务端脱敏后返回，前端只读展示不还原。完整信息/完整账号仅在用户主动点击具备权限的按钮后经授权接口获取，仅显示在弹窗/抽屉内且关闭即清除，不缓存、不写入本地存储、不进入日志或 Toast；查看动作自带审计提示。密码、验证码、令牌永远不以明文显示、不回显、不写入前端日志或持久存储。
- **确认对话框统一规则（Q-UIUX-08）**：删除用户/角色/菜单节点/部门/字典类型/字典项/参数、停用用户/角色/菜单节点/参数、重置用户密码、强制下线、导出 CSV、退出登录、放弃未保存修改均使用模态确认；标题包含操作对象名称，正文说明后果与是否可恢复；确认按钮使用动词（如「删除用户」「停用角色」「重置密码」「强制下线」「导出 CSV」「退出登录」），危险或不可逆操作使用危险色；取消按钮固定为「取消」（放弃未保存场景为「继续编辑」）；打开时默认焦点在取消/继续编辑按钮，Tab 在弹窗内循环，Esc 仅在非提交中可关闭，关闭后焦点返回触发元素；启用、保存、查询类操作不弹确认框，提交后给出加载与结果反馈。
### 2.3 逐页交互规则
#### P09 字典管理
- 页面结构：页头「字典管理」+ 说明 + 主按钮「新增字典类型」；类型筛选区：字典类型名称（dictName，精确匹配）、字典类型编码（dictCode，精确匹配）、状态（enableStatus）；已选 chips、排序「排序：创建时间降序」。主从结构：左侧字典类型列表（显示 dictName、dictCode 等宽辅助、状态徽标；当前选中项高亮带左侧指示条与 aria-current="true"；分页默认 20 条），右侧字典项面板（选中类型标题、dictCode、状态徽标；操作「编辑类型」「停用/启用类型」「删除类型」，以及次操作「新增字典项」；字典项筛选：标签 itemLabel（包含筛选，最大长度 128）、值 itemValue（精确筛选，最大长度 100），服务端全量筛选（API-RBAC-006 v1.1）；排序「排序：显示顺序升序」；表格列：标签 itemLabel、值 itemValue（等宽）、显示顺序 displayOrder、状态 enableStatus、操作（编辑、停用/启用、删除）；分页默认 20 条）。未选择类型时右侧显示「请从左侧选择字典类型，查看并维护字典项。」。
- 类型与字典项选中联动：点击类型后维护两个查询结果：①无筛选存在性查询，仅传 dictTypeId 与 pageSize=1（不传 itemLabel/itemValue），取返回的未筛选 total 并按类型缓存，用于判定该类型是否存在字典项；②界面字典项列表查询，携带当前标签/值筛选与分页，切换类型时清空字典项筛选并回到第 1 页。仅当无筛选 total=0 时启用「删除类型」；无筛选 total 大于 0 时禁用并说明「存在字典项，不可删除」（即使当前筛选条件无结果显示 total=0 也不得启用删除）；存在性查询未完成或失败时禁用「删除类型」并说明「正在确认字典项或字典项数量加载失败，请重试后再试」。新增或删除字典项成功后重新获取无筛选 total 并刷新当前列表与分页；删除时若因并发新增返回 160007，按服务端拒绝提示并刷新存在性计数。删除类型确认框标题「删除字典类型「{dictName}」？」，正文「删除后该类型将从列表移除，此操作不可撤销；存在字典项时不可删除。」确认「删除字典类型」，调用 API-RBAC-006-05（version 查询参数 + 幂等键）。
- 新增/编辑字典类型：新增抽屉字段：字典类型编码（必填，全局唯一，创建后不可修改）、字典类型名称（必填）、状态（仅新建可设，默认启用）、备注（选填）；提交 API-RBAC-006-03（dictCode、dictName、enableStatus、remark）；该新增操作无 version，100005 按 §5.5 ② 提示并保留输入，不显示「刷新数据」按钮。编辑抽屉：编码只读并提示「字典类型编码创建后不可修改」，名称、备注可编辑，状态只读并提示「状态变更请在列表通过停用或启用操作完成」；提交 API-RBAC-006-04 时携带当前 enableStatus（不变）与 version；编辑与启停类型等带 version 操作的 100005 按 §5.5 ① 处理（编辑保留输入并提供「刷新数据」；启停确认类提示刷新列表确认最新状态）。类型停用通过列表「停用类型」确认框（确认文案说明按编码读取将返回空列表）调用 API-RBAC-006-04 提交 dictCode（可省略）、dictName（当前值）、enableStatus=DISABLED、remark（当前值）、version；类型启用不弹确认框，点击「启用类型」后按钮加载并直接调用 API-RBAC-006-04 提交 enableStatus=ENABLED 与当前字段，成功提示按编码读取恢复。
- 字典项维护：新增字典项抽屉标题「新增字典项」并显示所属类型「所属类型：{dictName}（{dictCode}）」；字段：字典项标签（必填）、字典项值（必填，同类型下唯一）、显示顺序（正整数）、状态（仅新建可设，默认启用）；提交 API-RBAC-006-07（itemValue、itemLabel、displayOrder、enableStatus）；该新增操作无 version，100005 按 §5.5 ② 提示并保留输入，不显示「刷新数据」按钮。编辑抽屉：标签、值、显示顺序可编辑（API 支持更新值），状态只读并提交当前 enableStatus，调用 API-RBAC-006-08（itemValue、itemLabel、displayOrder、enableStatus、version）。字典项停用通过列表「停用」确认框调用 API-RBAC-006-08 提交当前值/标签/顺序与 enableStatus=DISABLED、version；字典项启用不弹确认框，点击「启用」后按钮加载并直接调用 API-RBAC-006-08 提交当前值/标签/顺序与 enableStatus=ENABLED、version，成功后刷新无筛选存在性计数（如涉及）与列表。删除字典项确认框标题「删除字典项「{itemLabel}」？」，正文「删除后按该字典项值读取时将不再返回此项，此操作不可撤销。」确认「删除字典项」，调用 API-RBAC-006-09（version 查询参数 + 幂等键），成功后刷新无筛选存在性计数与当前列表分页。编辑、启停与删除等带 version 操作返回 100005 时按 §5.5 ① 处理（编辑保留输入并提供「刷新数据」；启停/删除确认类提示刷新列表确认最新状态）。
- 错误映射：160001 字典类型编码已存在、160002 字典类型编码不可修改、160003 字典项值已存在、160004 字典项值必填、160005 标签必填、160006 显示顺序必须为正整数、160007 存在字典项不可删除、160008 状态取值非法、160014 名称必填；按对应字段或页内提示展示并保留输入。100005 按操作类型分别适用 §5.5 场景①（编辑、启停、删除）与场景②（新增字典类型/字典项）。
### 4.2 页面 10 状态标注表
|页面|初始加载|加载中|空数据|部分数据|加载失败|无权限|只读|禁用|长文本|超长列表|
|---|---|---|---|---|---|---|---|---|---|---|
|P09 字典管理|元素：内容区启动态；操作：无；文案：「正在校验会话并加载权限…」|元素：类型筛选禁用，左侧类型列表 5 行骨架，右侧字典项表格 5 行骨架；操作：等待；文案：无障碍文本「正在加载字典类型…」|元素：左侧「暂无字典类型」+「新增字典类型」，右侧「请从左侧选择字典类型查看字典项。」；选中类型无项时右侧「该字典类型下暂无字典项」+「新增字典项」；有筛选无结果时左侧「没有符合筛选条件的字典类型」+「清除全部筛选」|元素：类型列表加载成功但字典项加载失败时右侧显示局部错误 + 重试并保留选中类型；操作：「重试加载字典项」；文案：「字典项加载失败，已显示字典类型列表。」|元素：整页错误状态卡（类型列表失败）；操作：「重试」「返回上一个可用页面」；文案：「字典类型加载失败。请检查网络后重试。」|元素：403 状态视图；操作：「返回上一个可用页面」「退出登录」；文案：「无权限访问。当前账号缺少字典管理查询权限（sys:dict:list）。」|元素：顶部只读提示条 + 主从结构可查看；写操作入口隐藏；操作：选择类型、字典项筛选、分页；文案：「只读模式：仅可查看字典类型与字典项。」|元素：无筛选查询 total 大于 0 的字典类型「删除类型」禁用并说明「存在字典项，不可删除」；当前标签/值筛选无结果但无筛选 total 大于 0 时仍保持禁用；无筛选查询未完成或失败时「删除类型」禁用并说明原因；操作：其余可用；文案：禁用按钮旁附原因文本。|元素：类型名称、编码、字典项标签与值超长换行，左右栏不溢出；操作：同默认；文案：不截断，完整折行。|元素：左侧类型分页与右侧字典项分页独立（默认 20 条）；操作：两处分页、标签/值筛选（服务端全量）、切换类型清空字典项筛选回到第 1 页；文案：各自显示「共 {total} 条」。|
### 5.4 在线会话、安全策略、字典、参数与审计文案
|编号|场景|文案|关联需求/错误码|
|---|---|---|---|
|C-DICT-01|默认|H1「字典管理」；说明「按类型维护字典项；业务按类型编码读取时仅返回启用类型下的启用项。名称、编码筛选为精确匹配。」；主按钮「新增字典类型」|FR-CONFIG-01-01/02|
|C-DICT-02|标签与空态|筛选「字典类型名称」（占位「精确匹配，如 用户状态」）、「字典类型编码」（占位「精确匹配，如 user_status」）、「状态」；排序「排序：创建时间降序」；空态「暂无字典类型」或「没有符合筛选条件的字典类型」+「清除全部筛选」；未选择右侧提示「请从左侧选择字典类型，查看并维护字典项。」|FR-CONFIG-01-01、BR-CONFIG-01-01|
|C-DICT-03|标签与提示|类型标题与编码、状态徽标；按钮「编辑类型」「停用类型」「启用类型」「删除类型」「新增字典项」；字典项筛选「标签」（占位「按标签包含筛选，最多 128 个字符」）、「值」（占位「按值精确筛选，最多 100 个字符」）；排序「排序：显示顺序升序」；表头「标签」「值」「显示顺序」「状态」「操作」；空态「该字典类型下暂无字典项」+「新增字典项」；筛选空「没有符合筛选条件的字典项」+「清除全部筛选」|FR-CONFIG-01-03/04、API-RBAC-006 v1.1|
|C-DICT-04|字段与按钮|新增「新增字典类型」；编辑「编辑字典类型「{dictName}」」；「字典类型编码 *」占位「例如 user_status，创建后不可修改」，编辑只读提示「字典类型编码创建后不可修改」；「字典类型名称 *」占位「请输入字典类型名称」；「状态」（仅新建可设，默认启用）；「备注」占位「选填」；按钮「创建类型」「保存修改」「取消」|BR-CONFIG-01-01|
|C-DICT-05|字段与按钮|新增「新增字典项」，显示所属类型「所属类型：{dictName}（{dictCode}）」；「字典项标签 *」占位「例如 启用」；「字典项值 *」占位「例如 1」；「显示顺序 *」占位「正整数，例如 1」；「状态」（仅新建可设，默认启用）；编辑提示「状态变更可在列表通过停用或启用操作完成」；按钮「创建字典项」「保存修改」「取消」|FR-CONFIG-01-03、BR-CONFIG-01-02|
|C-DICT-06|错误与原因|「请输入字典类型编码。」「字典类型编码已存在，请更换。」「请输入字典类型名称。」「请输入字典项标签。」「请输入字典项值。」「字典项值已存在，请更换。」「显示顺序必须为正整数。」「状态取值非法，请重新选择。」；删除类型禁用原因「存在字典项，不可删除」（按无筛选字典项总数判定；数量未确认或加载失败显示「正在确认字典项或字典项数量加载失败，请重试后再试」）|160001 至 160008、160014、BR-CONFIG-01-01/02/04|
|C-DICT-07|确认与成功|删除类型标题「删除字典类型「{dictName}」？」正文「删除后该类型将从列表移除，此操作不可撤销；存在字典项时不可删除。」确认「删除字典类型」；删除字典项标题「删除字典项「{itemLabel}」？」正文「删除后按该字典项值读取时将不再返回此项，此操作不可撤销。」确认「删除字典项」；停用类型/字典项标题「停用字典类型「{dictName}」？」或「停用字典项「{itemLabel}」？」正文「停用后按编码读取将不再返回该类型或该项（类型停用时返回空列表）；可稍后重新启用。」确认「停用」；成功提示「已创建」「已保存」「已停用」「已启用」「已删除」加对象名称|FR-CONFIG-01-04/05、6.3|
### 7.1 六项标注逐页表
所有页面 lang="zh-CN"；每页有且仅有一个 H1；标题层级不跳级；装饰性图形 aria-hidden="true"，有信息的图形提供可见文字或可访问名称。页面动效遵循 §3.5，动态提示与焦点管理遵循 §2.1、§2.3。
|页面|标题层级|地标区域|阅读顺序与焦点顺序|图标/控件可访问名称|动态提示通知方式|图片替代文本|
|---|---|---|---|---|---|---|
|P09 字典管理|H1「字典管理」；左侧列表 H2「字典类型」；右侧面板 H2 为选中类型名；表格视觉隐藏 caption；抽屉 H2|同 P03；左列表区域带 aria-label="字典类型列表"；右面板 region|H1 → 页头主操作 → 类型筛选 → 左侧类型列表（当前项 aria-current）→ 分页 → 右侧标题与操作 → 字典项筛选 → 字典项表格 → 分页|关闭抽屉；移除筛选 chips；类型列表项可访问名称包含名称与编码|选择类型加载字典项：右面板 aria-busy + 骨架 + 无障碍文本「正在加载字典项」；Toast role="status"；局部失败右侧 role="alert" 带重试|无信息图片|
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

1. 核对 frontmatter `covers_ac`、`write_scope`、`blocked_by` 与 BUG-RBAC-008/009/011，确认不改变 HTTP/OpenAPI/DDL/AC/FR；编码前创建 `.sdlc/plans/TASK-CONFIG-01-02.json`（task-plan/v1，mode=bugfix，`new_test_files` 登记新增 `frontend/tests/unit/config-dict/DictRemediation.spec.ts`，含文件、步骤、风险与验证证据声明），经用户确认并写 `.sdlc/active-task.json`。
2. 红阶段：先新增 `frontend/tests/unit/config-dict/DictRemediation.spec.ts` 并实跑目标测试保留真实失败日志（`.sdlc/evidence/g6/TASK-CONFIG-01-02-red-target.log`，退出码 1）：覆盖字典项 100005 刷新（当前筛选/分页排除该记录，刷新后回填最新标签/显示顺序/version 并以最新 version 提交成功）、20,000 容量下按 `itemValue` 精确筛选定位成功、目标不存在时展示明确错误并刷新列表而非静默保留旧 version、P09 右面板加载态 `aria-busy="true"`、挂起写请求时各写按钮 disabled/`aria-busy="true"`/可见「处理中…」。
3. 绿阶段：修改 `useDictWriteActions.ts` 的 `findLatestItem`（先按 `itemValue` 精确筛选，未命中再按 pageSize=200 翻页至合法偏移上限 51 页兜底；返回 null 时 `refreshDrawerData` 设置「目标资源不存在或已被删除，请刷新列表后重试。」并清除刷新/重试标记、刷新列表，不静默保留旧 version）；修改 `DictItemPanel.vue`（section `aria-busy` 与全部写按钮提交中文案「处理中…」）、`DictItemTable.vue`（行内写按钮及空态「新增字典项」按钮提交中 disabled/`aria-busy`/文案「处理中…」）、`DictTypePanel.vue`（空态「新增字典类型」按钮提交中 disabled/`aria-busy`/文案「处理中…」）。既有测试文件不修改。
4. 回归与证据：实跑 `pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-CONFIG-01-02-junit.xml` 全量 Vitest、`pnpm --dir frontend build`，保留红/绿与全量日志于 `.sdlc/evidence/g6/`；不修改依赖、构建配置或后端。
5. 交付与门禁：编写 `docs/tasks/rbac/rbac-task-config-01-02-delivery.md`，更新 task-list 与 BUG 回归/关闭记录，运行 lint/trace/docpack verify/stage-check G4/G5/G6 与独立 Critic；完成后清理 `.sdlc/active-task.json` 与临时文件，不推送。

## 5. 实现约束

write_scope 声明允许写入的路径 glob，与下表逐项一致；本任务为无规格变化的 bugfix 计划切片并启用 `new_test_files`（既有测试文件不改、新增 `DictRemediation.spec.ts`），实际修复 4 个 P09 字典生产源文件（`useDictWriteActions.ts`、`DictItemPanel.vue`、`DictItemTable.vue`、`DictTypePanel.vue`）的刷新定位与提交中态缺陷，不越界修改 API/OpenAPI、后端实现、其他模块、共享底座、构建配置、模板、契约或门禁脚本；受保护路径及 `.sdlc/evidence`、`.sdlc/reviews` 由执行期 guard 保护，不得绕过；历史 TASK/DELIVERY/计划/JUnit/审查记录不修改。

<!-- table:write-scope -->

| 允许写入路径（glob） | 说明 |
| --- | --- |
| frontend/src/views/config/dict/useDictWriteActions.ts | 字典项 100005 刷新定位、20,000 容量精确查询、未找到明确提示 |
| frontend/src/views/config/dict/DictItemPanel.vue | 右面板 aria-busy 与面板写按钮加载文案 |
| frontend/src/views/config/dict/DictItemTable.vue | 行内写按钮与空态「新增字典项」按钮提交中 disabled/aria-busy/加载文案 |
| frontend/src/views/config/dict/DictTypePanel.vue | 空态「新增字典类型」按钮提交中 disabled/aria-busy/加载文案 |
| frontend/tests/unit/config-dict/** | 仅新增 `DictRemediation.spec.ts`（既有测试文件不改） |

## 6. 自测要求

- 红阶段新增 `DictRemediation.spec.ts` 先真实失败（退出码 1），修复后目标测试与全量 Vitest 通过（退出码 0）；测试断言具体请求参数（`itemValue`、`pageNum`、`pageSize`）、最新 version 提交值、错误文案「目标资源不存在或已被删除，请刷新列表后重试。」、按钮 `disabled`/`aria-busy`/「处理中…」与 section `aria-busy` 属性，不使用模糊断言。
- 100005 刷新用例构造当前筛选/分页列表不含目标记录，模拟精确 `itemValue` 查询返回最新标签/显示顺序/version=7，并断言后续 PUT 提交 `version: 7` 与最新字段成功。
- 20,000 容量用例模拟字典项 total=20000 且精确 `itemValue` 查询返回目标记录，断言无需遍历 >51 页即可定位；未找到用例模拟精确查询与兜底分页均无目标，断言错误提示、刷新列表调用与不把旧 version 当作刷新成功提交。
- 提交中态用例挂起写请求断言右面板 section `aria-busy="true"`、面板与行内写按钮及 `DictItemTable` 空态「新增字典项」、`DictTypePanel` 空态「新增字典类型」按钮 disabled/`aria-busy="true"`/可见「处理中…」（依据 UIUX-RBAC-001 §2.1/§4.3/§7.1）。
- 全量 `pnpm --dir frontend test`、`pnpm --dir frontend build` 实跑并记录真实退出码；不得把未执行写成通过；JUnit 归档 `.sdlc/evidence/TASK-CONFIG-01-02-junit.xml`。

## 7. 依赖与风险

依赖 `TASK-CONFIG-01-01` 已交付的 P09 字典管理页面、`useDictWriteActions` 与 Vitest 夹具；本任务由 CR-20270102-008 授权，修改旧 TASK 交付文件后原 TASK G5 证据由本任务新审查记录按门禁跨任务继承规则覆盖，不修改旧 TASK/DELIVERY/计划/JUnit/审查记录基线。风险：`findLatestItem` 兜底分页不能超过 API 偏移 10000 上限（page 52 非法），必须以精确 `itemValue` 查询覆盖 20,000 容量并明确未找到错误；写按钮统一在 `submitting` 时显示「处理中…」可能影响挂起请求期间按文字查找按钮的既有测试，须保证非提交态文案与既有测试完全一致。回滚：恢复 `useDictWriteActions.ts` 与 3 个组件原实现并删除新增测试（不推荐，会重现 BUG-RBAC-008/009/011）。

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| 翻页兜底超过 API 偏移上限 | 中/中 | 精确 `itemValue` 查询优先覆盖 20,000 容量；兜底循环限定 51 页并处理未找到错误 | 20,000 容量/未找到 Vitest 用例与既有全量回归 |
| 编辑抽屉键重建后输入回填 | 中/中 | 保留 `itemDrawerKey += 1` 重建抽屉与最新 target 回填；未找到时明确错误 | 100005 字典项刷新用例断言回填与提交 version |
| 提交中文案影响既有测试选择器 | 中/低 | 仅在 `submitting` 为 true 时切换为「处理中…」，非提交态文案不变 | 全量 Vitest + build |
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
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：CR-20270102-008 授权新增 TASK-CONFIG-01-02，修复字典项 100005 刷新/20,000 容量未找到提示与 P09 加载/提交中态遗留 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应基线独立 Critic：补充 `DictItemTable.vue` 空态「新增字典项」按钮提交中 disabled/aria-busy/「处理中…」修复与断言；UIUX 需读章节补 §2.1/§4.3 并刷新生成区；doc_scope 纳入 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md` 承接 G6 回填 |
| v1.2 | 2027-01-02 | Agent（用户确认） | 响应 CR-20270102-008 复检 minor：更正 §5 约束表述为 bugfix 计划 + `new_test_files`（不改既有测试、新增测试），并明确实际修复 4 个 P09 字典生产源文件；任务范围与写域不变 |
