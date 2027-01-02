---
code: TASK-DEPT-01-03
template_version: v4.0
version: v1.1
title: 根部门并发初始化死锁缺陷修复任务包
所属特性: FEAT-DEPT-01
所属模块: MOD-DEPT
变更来源: CR-20270102-006
write_scope:
  - backend/src/main/java/com/riccon/rbac/dept/application/DeptRootService.java
  - backend/src/test/java/com/riccon/rbac/dept/DeptRootConcurrencyIT.java
doc_scope:
  - docs/tasks/rbac/task-list.md
  - docs/tasks/rbac/rbac-task-dept-01-03-delivery.md
  - docs/testing/rbac/rbac-bugs.md
allowed_commands:
  - ./backend/mvnw -q -Dtest=DeptRootConcurrencyIT test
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
  - TASK-DEPT-01-01
covers_ac:
  - AC-DEPT-01-01
slice_focus: focused
---

# 根部门并发初始化死锁缺陷修复任务包

## 1. 任务说明

修复 G6 全量回归中发现的 IF-DEPT-06 根部门并发初始化缺陷（BUG-RBAC-001）：`DeptRootService.ensureRootDepartment` 在并发调用时仅捕获 `DuplicateKeyException` 并在同一事务内重查根部门，但 MySQL 并发插入同一唯一键可能以 `DeadlockLoserDataAccessException`（`PessimisticLockingFailureException`）返回，导致其中一个并发调用失败，违反「并发确保根部门均成功返回且仅创建一条根部门记录」的幂等语义。本任务仅修改 `DeptRootService` 与新增并发回归测试，不改变 HTTP/OpenAPI、DDL、AC/FR 或对外业务口径。

本任务覆盖 FEAT-DEPT-01 的 AC-DEPT-01-01（沿用既有 `DeptConcurrencyIT` 对根部门并发初始化测试的 `@Tag("AC-DEPT-01-01")` 绑定口径，因 FEAT-DEPT-01 未单独定义「根部门初始化」AC），并修复 IF-DEPT-06 并发幂等实现缺陷。

## 2. 引用区（上游引用与章节声明）

引用区声明本任务需核对的上游文档、版本与章节；`slice_focus: focused` 时第 3 节由 docpack 按任务范围（frontmatter `covers_ac` 与任务正文）做语义投影，提交实现前须确认第 3 节已刷新且校验值一致。

<!-- table:task-refs -->

| 引用的文档 | 来源 | 定位 | 版本 | 需读章节 | 校验值 |
| --- | --- | --- | --- | --- | --- |
| PRD-100 | 需求总纲 | docs/requirements/rbac/prd-100-rbac-framework.md | v1.0 | 5、6、8 | 64db4e241b4d |
| MOD-DEPT | 模块需求文档 | docs/requirements/rbac/dept/dept-mod.md | v1.0 | 4、7、9、11 | 3769f25d0281 |
| FEAT-DEPT-01 | 特性卡 | docs/requirements/rbac/dept/dept-feat-01-department.md | v1.0 | 4、6、7 | 366c3cb36d4b |
| TD-RBAC-001 | 技术方案 | docs/design/rbac/rbac-td-001-architecture-revised-v3.md | v1.8 | 4.2、5.2、6.1 | 323a6027354f |
| ADR-0007 | 架构决策 | docs/design/rbac/rbac-adr-0007-deletion-retention.md | v1.3 | 3 | 1b87861995bb |
| API-RBAC-005 | 接口文档 | docs/design/rbac/rbac-api-005-dept-revised.md | v1.1 | 1-3 | 9d1c55d27812 |
| DB-RBAC-001 | 数据库设计 | docs/design/rbac/rbac-db-001-architecture-revised-v5.md | v1.10 | 2、4.1 | c2a1666a0578 |

## 3. 生成区（工具写入，禁止手改）

生成区由 `docpack build` 写入上游上下文投影与校验值，禁止手工修改；上游变化后执行 `docpack refresh` 重建。

### 机器生成切片快照

<!-- SDLC:GENERATED:BEGIN -->
ctx: §1、§2、§3、§4、§4.1、§4.2、§5、§5.2、§6、§6.1、§7、§8、§9、§11
> 离线可执行层：已内嵌上游上下文投影。
> 紧凑投影：按任务范围投影（AC/FR/规则/接口/表/页面/约束），去重去噪；完整上游见 §2。
> 受控追读层：仅 frontmatter `allow_upstream_read: true` 时可只读核对 §2 白名单；上游与快照不一致须立即停止并请求刷新，不得按新上游直接编码。
<!-- ctx:manifest
v=1 mode=focused scope=covers_ac complete=true budget=65536 total_bytes=22166
doc=PRD-100 path=docs/requirements/rbac/prd-100-rbac-framework.md v=v1.0 decl=5,6,8 sections=5 omitted=1,2,3,4,6,7,8,9,10,11,变更记录 doc_hash=62b25a8093862be3 slice_hash=5608f92bdf3b11f8 bytes=652
doc=MOD-DEPT path=docs/requirements/rbac/dept/dept-mod.md v=v1.0 decl=4,7,9,11 sections=7,9,11 omitted=1,2,3,4,5,6,8,10,12,13,14,15,16,17,18,附录：业务侧验收核对要点 doc_hash=861d360a60b80073 slice_hash=fbf14de95d90731d bytes=2297
doc=FEAT-DEPT-01 path=docs/requirements/rbac/dept/dept-feat-01-department.md v=v1.0 decl=4,6,7 sections=4,6 omitted=1,2,3,5,7,8,变更记录 doc_hash=cd74860089f507c4 slice_hash=10d40bff3bd639b5 bytes=658
doc=TD-RBAC-001 path=docs/design/rbac/rbac-td-001-architecture-revised-v3.md v=v1.8 decl=4.2,5.2,6.1 sections=4.2,5.2,6.1 omitted=1,2,3,3.1,3.2,4,4.1,4.3,4.4,4.5,4.6,5,5.1,5.3,6,6.2,7,8,8.1,8.2,8.3,9,10,10.1,10.2,11,12,13,14,15,附录：设计核对清单 doc_hash=6e11a10d4fee0d5d slice_hash=dffbf55eb18cdb83 bytes=2339
doc=ADR-0007 path=docs/design/rbac/rbac-adr-0007-deletion-retention.md v=v1.3 decl=3 sections=3 omitted=1,2,4,5,6,变更记录 doc_hash=1da6f606213cb312 slice_hash=3515ac92b399414c bytes=4621
doc=API-RBAC-005 path=docs/design/rbac/rbac-api-005-dept-revised.md v=v1.1 decl=1,2,3 sections=2,2.1,DeptTreeNode,DeptTreeResult,CreateDeptRequest,UpdateDeptRequest,DeptIdVersion omitted=1,2.2,2.3,3,4,变更记录 doc_hash=feb80b2984c4f4f8 slice_hash=53c417321780e8ee bytes=9300
doc=DB-RBAC-001 path=docs/design/rbac/rbac-db-001-architecture-revised-v5.md v=v1.10 decl=2,4.1 sections=2,4.1 omitted=1,1.1,1.2,1.3,1.4,3,3.1,3.2,4,4.2,5,6,6.1,6.2,6.3,6.4,7,7.1,7.2,7.3,7.4,8,8.1,8.2,8.3,9,9.1,9.2,9.3,9.4,9.5,10,变更记录 doc_hash=b2f62b881ec0d8f3 slice_hash=3559d2d2545ed9d1 bytes=2299
-->
<!-- ctx:PRD-100 -->
## 5. 全局业务规则
|编号|条件|结果|适用模块|
|---|---|---|---|
|GBR-03|用户拥有一个或多个启用角色|用户数据范围为各启用角色数据范围的并集；任一启用角色数据范围为全部时用户数据范围为全部；无启用角色时数据范围为无|MOD-ROLE、MOD-DEPT|
|GBR-06|系统完成初始化|存在根部门、内置超级管理员角色与初始超级管理员账号；内置超级管理员角色拥有全部权限且不可编辑、停用、删除；初始超级管理员账号归属根部门、关联内置超级管理员角色且不可删除、停用|MOD-AUTH、MOD-USER、MOD-ROLE、MOD-DEPT|
<!-- ctx:end -->
<!-- ctx:MOD-DEPT -->
## 7. 业务规则清单
|编号|条件|结果|公式/精度/时区|
|---|---|---|---|
|BR-DEPT-01-01|系统初始化或删除、编辑根部门|系统初始化创建根部门，根部门无上级部门、不可删除、不可调整上级；根部门名称、显示顺序与备注可编辑|初始化仅执行一次，时间按操作时刻记录，时区 UTC+8|
|BR-DEPT-01-02|在同一上级部门下新增或编辑部门名称|同一上级部门下部门名称不可重复，重复时拒绝保存并提示同级部门名称已存在|名称按文本精确比较，时区 UTC+8|
|BR-DEPT-01-03|新增部门或调整部门上级|新增部门必须选择已存在上级部门；不可将部门移动到自身或其下级部门下；上级部门不存在或形成循环时拒绝保存并保持原层级|层级关系为树形，时区 UTC+8|
|BR-DEPT-01-04|删除部门|存在下级部门的部门不可删除；存在归属用户的部门不可删除；被任何角色自定义数据范围引用的部门不可删除；根部门不可删除；拒绝时提示对应原因且部门保留|时间按操作时刻记录，时区 UTC+8|
|BR-DEPT-01-05|查询同级部门或保存部门显示顺序|同级部门按显示顺序升序排列，顺序相同按创建时间升序排列；显示顺序为正整数，非正整数时拒绝保存|显示顺序按正整数计，时间按创建时刻记录，时区 UTC+8|
## 9. 非功能需求（业务口径）
- 安全：部门树层级无循环，根部门受保护；删除前校验关联用户避免悬空归属。
- 性能：在 1000 个部门、50 个并发用户查询部门树的场景下，平均响应时间不超过 2 秒，失败率低于 1%（测量条件：压测统计平均耗时与失败比例）。
- 一致性：同级排序结果稳定可重复，部门树在新增、编辑、删除后立即反映最新结构。
## 11. 权限矩阵
|角色|权限项|数据范围|说明|
|---|---|---|---|
|超级管理员|全部部门管理权限项|全部部门|内置角色拥有全部权限，不可编辑、停用或删除|
|具备部门管理权限的管理员|部门树查询、新增、编辑、删除|全部部门|不可删除根部门及存在下级部门或关联用户的部门|
|普通用户|无部门管理权限项|无|仅可作为被归属对象|
<!-- ctx:end -->
<!-- ctx:FEAT-DEPT-01 -->
## 4. 功能需求
|编号|功能需求|优先级|
|---|---|---|
|FR-DEPT-01-01|系统应支持查询部门树，返回按层级组织且同级按显示顺序升序、显示顺序相同按创建时间升序排列的部门列表，包含名称、上级部门、显示顺序与备注|P0|
## 6. 验收标准
|编号|对应 FR|前提|操作|预期结果|类型|
|---|---|---|---|---|---|
|AC-DEPT-01-01|FR-DEPT-01-01|存在多层级部门且操作者具备部门管理权限|查询部门树|返回按层级组织且同级按显示顺序升序、显示顺序相同按创建时间升序的部门列表，包含名称、上级部门、显示顺序与备注|正向|
<!-- ctx:end -->
<!-- ctx:TD-RBAC-001 -->
### 4.2 模块（限界上下文）到部署单元映射与数据主权
|模块|部署单元|职责边界|独占数据主权（仅本模块可读写）|
|---|---|---|---|
|MOD-DEPT 部门管理|riccon-rbac-server|部门树维护、层级防循环、根部门保护、删除引用校验、同级排序|dept_node|
部署单元为单一后端服务，不按模块拆分为独立服务，因此由 TD-RBAC-001 统一承载服务边界；后续数据库设计 DB 文档与 API 文档均以本方案单一服务为边界。所有数据表按上述模块独占，任何模块不得通过 SQL、Mapper 或实体直接读写其他模块的数据表；跨模块只能调用对方公开应用接口。
### 5.2 聚合、边界与不变量
|聚合根|所属模块|聚合边界与内部实体|核心不变量|跨聚合/多聚合事务取舍|
|---|---|---|---|---|
|DeptNode|MOD-DEPT|部门树节点|根部门不可删除、不可调整上级；同级名称唯一；显示顺序正整数；移动不成环；删除前校验无下级、无归属用户、未被角色自定义数据范围引用|删除校验跨模块调用 IF-USER-11 与 IF-ROLE-14，校验与本地删除在同一事务；成功审计同事务|
### 6.1 表清单与数据主权
全部 17 张表均为首版新增，无既有表修改；每张表仅由所属模块读写，其他模块经公开接口协作：
|表名|用途|数据主权模块|数据级别|业务唯一键、逻辑删除与保留基线|参照关系基线与备注|
|---|---|---|---|---|---|
|dept_node|部门树节点|MOD-DEPT|内部|同级名称未删除唯一，逻辑删除；根部门固定标记保护；主数据长期保留、删除后移除|自引用父子树；删除前校验 user_account 与 role_data_scope_dept 引用|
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
<!-- ctx:API-RBAC-005 -->
## 2. 接口详情
### 2.1 统一响应信封
|字段|类型|可空|说明|
|---|---|---|---|
|code|integer|否|业务结果码：0 表示成功，非 0 为六位整数错误码（如 100001）|
|message|string|否|结果说明，成功时为 success；失败时为具体失败原因|
|data|object\|null|是|业务数据载荷，失败或无数据时为 null|
|traceId|string|否|链路追踪标识，与响应头 X-Trace-Id 关联|
#### API-RBAC-005-01 部门树查询
- 接口项：IF-DEPT-01；方法与路径：GET /v1/depts；operationId：getDeptTree
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：DeptTreeResult（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：一次加载全部未删除部门按层级构树；同级按 displayOrder 升序、createTime 升序、deptId 升序；包含名称、上级、显示顺序、备注与是否根部门。
#### API-RBAC-005-02 新增部门
- 接口项：IF-DEPT-02；方法与路径：POST /v1/depts；operationId：createDept
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：parentId、deptName、displayOrder、remark；首次响应快照白名单：deptId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：CreateDeptRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：DeptIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、150001（409 同级部门名称已存在）、150002（400 上级部门不存在）、150003（400 显示顺序必须为正整数）
- 行为说明：校验顺序固定：parentId 有效性（parentId="0" 或指向不存在/已删除部门返回 HTTP 400 与 150002；根部门仅由系统初始化创建，禁止新增第二根）→ 同级名称唯一（150001）→ 显示顺序为正整数（150003）→ 创建并写审计同事务；成功返回 deptId 与初始 version。
#### API-RBAC-005-03 编辑部门
- 接口项：IF-DEPT-03；方法与路径：PUT /v1/depts/{deptId}；operationId：updateDept
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：deptId(path)、parentId、deptName、displayOrder、remark、version；首次响应快照白名单：deptId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|deptId|path|string（十进制数字标识）|是|部门标识|
- 请求体：UpdateDeptRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：DeptIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、150001（409 同级部门名称已存在）、150002（400 上级部门不存在）、150003（400 显示顺序必须为正整数）、150005（409 根部门不可调整上级）、150009（400 不可移动到自身或下级部门）
- 行为说明：修改名称、上级、显示顺序与备注；判定顺序固定：节点存在（100004）→ 目标为根部门且 parentId 不为 "0" 返回 150005（优先于上级存在性校验）→ 目标为非根部门且 parentId 为 "0" 返回 150002（禁止非根节点落库为 parent_id=0）→ 目标非根部门且 parentId 为自身或下级返回 150009 → parentId 指向不存在部门返回 150002 → 同级名称重复返回 150001 → 显示顺序非正整数返回 150003；记录变更前后值审计。
#### API-RBAC-005-04 删除部门
- 接口项：IF-DEPT-04；方法与路径：DELETE /v1/depts/{deptId}；operationId：deleteDept
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：deptId(path)、version；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|deptId|path|string（十进制数字标识）|是|部门标识|
|version|query|integer|是|乐观锁版本号，必须等于当前资源 version|
- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、150004（409 根部门不可删除）、150006（409 存在下级部门，不可删除）、150007（409 存在关联用户，不可删除）、150008（409 被角色数据范围引用，不可删除）
- 行为说明：根部门、存在下级部门、存在归属用户（经 IF-USER-11）、被角色自定义数据范围引用（经 IF-ROLE-14）均拒绝删除；成功逻辑删除并记录审计。
#### DeptTreeNode
部门树节点
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|deptId|string|否|是|部门标识|
|parentId|string|否|是|上级部门标识，根部门为 0|
|deptName|string|否|是|部门名称|
|displayOrder|integer|否|是|同级显示顺序，正整数|
|remark|string|否|是|部门备注|
|isRoot|boolean|否|是|是否根部门|
|version|integer|否|是|乐观锁版本号|
|createTime|string|否|是|创建时间|
|children|array<DeptTreeNode>|否|是|下级部门列表，无下级为空数组|
#### DeptTreeResult
部门树查询结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|depts|array<DeptTreeNode>|否|是|部门树根节点列表（含根部门）；空树为空数组|
#### CreateDeptRequest
新增部门请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|parentId|string|否|是|上级部门标识，必须为已存在的部门 ID；根部门仅由系统初始化创建，新增部门 parentId 不得为 0，传 0 或指向不存在部门均返回 HTTP 400 与 150002|
|deptName|string|否|是|部门名称，同一上级下唯一|
|displayOrder|integer|否|是|同级显示顺序，正整数；0 或负数由业务校验返回 150003|
|remark|string|否|否|部门备注|
#### UpdateDeptRequest
编辑部门请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|parentId|string|否|是|上级部门标识；根部门不可调整上级，必须为 0（保持无上级）；非根部门传 0 视为上级部门不存在并返回 400 与 150002，禁止非根节点落库为 parent_id=0；非根部门可改为其它已存在部门 ID|
|deptName|string|否|是|部门名称，同一上级下唯一|
|displayOrder|integer|否|是|同级显示顺序，正整数；0 或负数由业务校验返回 150003|
|remark|string|否|否|部门备注|
|version|integer|否|是|乐观锁版本号，必须等于当前部门 version|
#### DeptIdVersion
部门新增/编辑结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|deptId|string|否|是|部门标识|
|version|integer|否|是|更新后的乐观锁版本号|
<!-- ctx:end -->
<!-- ctx:DB-RBAC-001 -->
## 2. 表清单
全部 17 张表均为首版新增业务表；每张表仅由所属模块读写，无数据库外键与级联。DDL 中的表/字段注释与 §3、§4 保持一致。数据库 riccon_rbac 另由 Flyway 迁移工具创建 1 张迁移元数据表 flyway_schema_history（非业务表，结构由 Flyway 管理，不纳入本表清单与 17 张业务表 DDL；权限与回滚见 §8、§9）。
|表名|用途|
|---|---|
|dept_node|MOD-DEPT；部门树节点，根部门受保护（内部）|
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
### 4.1 索引清单
|索引名|表|字段|类型|
|---|---|---|---|
|uk_dept_node_parent_id_dept_name_delete_token|dept_node|parent_id, dept_name, delete_token|唯一索引|
|idx_dept_node_parent_id_display_order_create_time_id|dept_node|parent_id, display_order, create_time, id|普通索引|
<!-- ctx:end -->
<!-- SDLC:GENERATED:END -->

## 4. 开发任务清单

1. 核对 frontmatter `covers_ac`、`blocked_by`、`write_scope` 与 task-list 映射；读取第 3 节上下文与 BUG-RBAC-001、CR-20270102-006，确认修复不改变 HTTP/OpenAPI/DDL 与既有业务口径。
2. 编码前创建 `.sdlc/plans/TASK-DEPT-01-03.json`（task-plan/v1，mode=bugfix，`new_test_files` 登记 `backend/src/test/java/com/riccon/rbac/dept/DeptRootConcurrencyIT.java`，`verification[].evidence` 声明 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`），经人类确认后写入 `.sdlc/active-task.json`，完成后清理。
3. 红阶段：先新增 `DeptRootConcurrencyIT#concurrentEnsureRootAlwaysCreatesSingleRootWithBothCallsSucceed`（绑定 AC-DEPT-01-01、@Tag("AC-DEPT-01-01") 并在注释关联 BUG-RBAC-001），循环执行 20 轮「清空 `dept_node` → 双线程并发 `ensureRootDepartment("根部门")`」，断言每轮两次调用均成功、返回同一 deptId、`created()` 异或为 true、未删除根部门行数=1、总行数=1；实跑 `./backend/mvnw -q -Dtest=DeptRootConcurrencyIT test` 保留真实红灯日志（预期在并发死锁轮次失败）。
4. 绿阶段：最小修改 `DeptRootService.ensureRootDepartment`，将每次尝试放入独立事务（通过 `TransactionTemplate`，传播行为 `PROPAGATION_REQUIRES_NEW`），对 `DuplicateKeyException` 按当前读重查既有根部门并校验 `is_root=1 且 parent_id=0` 不变量；对 `PessimisticLockingFailureException`（含 MySQL 并发唯一键插入死锁）最多尝试 5 次（首次 + 最多 4 次重试，重试前依次等待 20/40/80/160ms，累计退避上限 300ms），重试重新执行 `findRoot()` 或创建；名称校验与不变量校验失败不重试；不修改 `DeptManagementService`、Mapper、DDL、API 或其他模块。
5. 绿阶段回归：重跑目标并发测试、`./backend/mvnw -q test`、`./backend/mvnw -q verify`、`pnpm --dir frontend test`、`pnpm --dir frontend build` 记录真实退出码；按真实 Surefire 报告聚合本任务独立 JUnit 证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（保留全部真实 testsuite/testcase 与状态，不虚构），更新 BUG-RBAC-001 回归验证与状态、task-list 与本任务 DELIVERY，执行 lint/trace/stage-check G4/G5/G6 与独立 Critic。

## 5. 实现约束

write_scope 声明允许写入的路径 glob，与下表逐项一致；本任务为无规格变化的缺陷修复小切片，仅改动根部门并发初始化实现与新增复现回归测试，不越界修改其他模块、共享底座、构建配置、模板、契约或门禁脚本；受保护路径及既有测试由执行期 guard 保护。

本任务不新增 DDL 迁移、不修改 `dept_node` 表结构与唯一索引 `uk_dept_node_parent_id_dept_name_delete_token`，不改变 `DeptRootService` 对外接口签名 `DeptRootInfo ensureRootDepartment(String rootDeptName)`，异常语义保持：名称非法仍抛出 `BusinessException(COMMON_INVALID_PARAM)`，不变量破坏仍抛出 `IllegalStateException`。

<!-- table:write-scope -->

| 允许写入路径（glob） | 说明 |
| --- | --- |
| backend/src/main/java/com/riccon/rbac/dept/application/DeptRootService.java | 根部门并发初始化幂等与死锁重试缺陷修复 |
| backend/src/test/java/com/riccon/rbac/dept/DeptRootConcurrencyIT.java | 并发根部门初始化回归复现测试（新增文件） |

## 6. 自测要求

新增 `DeptRootConcurrencyIT` 以 20 轮并发调用验证根部门确保成功且唯一；另回归 `DeptInternalApiIT`、`DeptConcurrencyIT` 既有并发/幂等/不变量用例。测试断言必须具体：两次调用均成功、同一 deptId、仅一次 created=true、未删除 `is_root=1` 行数=1、总行数=1；不能只断言不抛错。后端通过 `./backend/mvnw -q test` 与 `./backend/mvnw -q verify` 实跑，按真实 Surefire 报告等价聚合 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`；前端回归执行 `pnpm --dir frontend test` 与 `pnpm --dir frontend build`；未执行不得写成通过。

## 7. 依赖与风险

依赖 TASK-DEPT-01-01 已交付的 `dept_node` 表、`DeptRootService` 与并发测试夹具；本任务由 CR-20270102-006 授权，修复代码变更后原 TASK-DEPT-01-01 G5 证据由新审查记录跨任务继承，不修改旧 DELIVERY/计划/JUnit 基线。风险：重试事务若与调用方事务（`SystemInitializationService.initialize`）传播语义冲突可能影响初始化；缓解：使用 `PROPAGATION_REQUIRES_NEW` 独立短事务仅包裹根部门查找/插入/重查，根部门作为幂等引导数据独立提交，失败不静默；回滚：恢复原 `@Transactional` 单事务实现并删除新增测试（不推荐）。

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| 并发唯一键冲突偶发死锁 | 高/中 | 独立事务重试 PessimisticLockingFailureException 最多 5 次并保留 DuplicateKeyException 当前读幂等路径 | 20 轮并发回归 + `DeptConcurrencyIT` + 全量 `mvnw verify` |
| 事务传播改变调用方语义 | 中/中 | 仅根部门确保使用独立事务；不改变其他部门写操作与接口 | `SystemInitializationService`、`DeptInternalApiIT` 相关全量测试回归 |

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
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：CR-20270102-006 授权新增 TASK-DEPT-01-03，修复 G6 发现 IF-DEPT-06 并发根部门初始化死锁缺陷（BUG-RBAC-001） |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应首轮独立 Critic：§2 引用更新为活动基线 TD-RBAC-001 v1.8/API-RBAC-005 v1.1/DB-RBAC-001 v1.10/ADR-0007 v1.3 并收窄需读章节（docpack 生成区 89.3KB→24.2KB）；doc_scope 补充 `docs/testing/rbac/rbac-bugs.md`；重试策略明确“最多尝试 5 次（首次+最多 4 次重试，20/40/80/160ms，累计 300ms）”；补充 covers_ac 绑定口径；allowed_commands 增加定向并发测试命令 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
