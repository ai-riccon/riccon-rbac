---
code: TASK-USER-01-01
template_version: v4.0
version: v1.2
原文档版本: v1.1
变更来源: CR-20270102-001
替代文档: docs/.archive/20270101/docs/tasks/rbac/rbac-task-user-01-01-user.md
title: 用户管理、系统初始化与敏感信息脱敏实现任务包
所属特性: FEAT-USER-01
所属模块: MOD-USER
write_scope:
  - backend/src/main/java/com/riccon/rbac/user/**
  - backend/src/test/java/com/riccon/rbac/user/**
  - backend/src/test/java/com/riccon/rbac/contract/Api002UserContractTest.java
  - backend/src/main/java/com/riccon/rbac/role/api/DataScopeApi.java
  - backend/src/main/java/com/riccon/rbac/role/api/EffectiveDataScopeInfo.java
  - backend/src/main/java/com/riccon/rbac/role/api/RoleAssignmentApi.java
  - backend/src/main/java/com/riccon/rbac/role/api/RoleAssignmentInfo.java
  - backend/src/main/java/com/riccon/rbac/role/api/BuiltinRoleInfo.java
  - backend/src/main/java/com/riccon/rbac/role/application/UserDataScopeApiService.java
  - backend/src/main/java/com/riccon/rbac/role/application/RoleAssignmentApiService.java
  - backend/src/test/java/com/riccon/rbac/role/application/UserDataScopeApiServiceTest.java
  - backend/src/test/java/com/riccon/rbac/role/application/RoleAssignmentApiServiceTest.java
  - backend/src/main/java/com/riccon/rbac/auth/api/SessionInvalidationApi.java
  - backend/src/main/java/com/riccon/rbac/auth/api/SessionInvalidationResult.java
  - backend/src/main/java/com/riccon/rbac/auth/api/CredentialAdminApi.java
  - backend/src/main/java/com/riccon/rbac/auth/application/SessionInvalidationService.java
  - backend/src/main/java/com/riccon/rbac/auth/application/CredentialAdminService.java
  - backend/src/main/java/com/riccon/rbac/auth/domain/CredentialAdminRepository.java
  - backend/src/main/java/com/riccon/rbac/auth/infra/AuthCredentialAdminMapper.java
  - backend/src/main/java/com/riccon/rbac/auth/infra/AuthCredentialAdminRepositoryImpl.java
  - backend/src/test/java/com/riccon/rbac/auth/application/SessionInvalidationServiceTest.java
  - backend/src/test/java/com/riccon/rbac/auth/application/CredentialAdminServiceTest.java
  - backend/src/main/java/com/riccon/rbac/dept/api/DeptQueryApi.java
  - backend/src/main/java/com/riccon/rbac/dept/application/DeptQueryService.java
  - backend/src/test/java/com/riccon/rbac/dept/application/DeptQueryServiceNameLookupTest.java
  - frontend/src/views/user/**
  - frontend/src/api/user.ts
  - frontend/src/stores/user.ts
  - frontend/src/router/modules/user.ts
  - frontend/tests/unit/user/**
doc_scope:
  - docs/tasks/rbac/task-list.md
  - docs/tasks/rbac/rbac-task-user-01-01-delivery.md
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
  - TASK-ROLE-02-01
  - TASK-DEPT-01-01
  - TASK-AUTH-02-01
  - TASK-AUTH-01-02
covers_ac:
  - AC-USER-01-01
  - AC-USER-01-02
  - AC-USER-01-03
  - AC-USER-01-04
  - AC-USER-01-05
  - AC-USER-01-06
  - AC-USER-01-07
  - AC-USER-01-08
  - AC-USER-01-09
  - AC-USER-01-10
  - AC-USER-01-11
  - AC-USER-01-12
  - AC-USER-01-13
  - AC-USER-01-14
  - AC-USER-01-15
  - AC-USER-01-16
  - AC-USER-01-17
  - AC-USER-01-18
  - AC-USER-01-19
  - AC-USER-01-20
slice_focus: focused
---

# 用户管理、系统初始化与敏感信息脱敏实现任务包

> 本文档由 Agent 生成，依据：PRD-100 第 5 节（GBR-02、GBR-05、GBR-06）；MOD-USER 第 7 节；FEAT-USER-01 第 4、6 节；TD-RBAC-001 v1.8 第 4.2 节（CR-20270102-001 明确 IF-ROLE-16/17 与 IF-DEPT-05 能力语义及内置超级管理员角色固定属性）；ADR-0003、ADR-0007；API-RBAC-002 v1.1 第 2 节；DB-RBAC-001 v1.10 第 2 节；UIUX-RBAC-001 v1.4 第 2.3、4.2 节；§2 需读章节按任务必需范围收窄使生成区 ≤64KB，关键约定与自测口径见 §4–§7。本任务按 frontmatter `covers_ac`、`write_scope` 与第 2 节上游引用声明执行，不包含代码实现或测试执行结果。本版（v1.2，CR-20270102-001）按合规变更流程扩展 `write_scope` 至 MOD-ROLE IF-ROLE-10/11/16/17、认证模块 IF-AUTH-11/12/13 与 MOD-DEPT IF-DEPT-05 部门名称查询的内部公开应用接口补齐路径并补充任务步骤/自测/风险；用户模块仅经各模块 `api` 公开接口协作，不直接读写其他模块表；AC、FR、TC、blocked_by 与业务口径不变。

## 1. 任务说明

交付用户管理完整闭环与系统初始化：按数据范围查询/详情（账号/姓名包含筛选、部门含下级、状态精确匹配、分页、不返回密码字段）、新增/编辑（登录账号唯一且不可修改、归属部门存在且在数据范围内、角色存在且启用、初始密码满足当前策略、默认启用）、启停（初始超级管理员不可停用、停用即时失效全部在线会话）、重置密码（新密码满足策略、全部会话失效、触发首次登录强制改密、审计不含密码值）、删除（不可删除当前用户与初始超级管理员、即时失效会话、清除个人信息并保留删除前值审计）；幂等系统初始化仅执行一次创建根部门、内置超级管理员角色与初始超级管理员账号及凭证；姓名与登录账号默认脱敏展示，具备 `sys:sensitive-data:view` 的管理员查看完整信息并记录审计（成功/失败）。交付 P03 用户管理页面及 API-RBAC-002-01 至 API-RBAC-002-08，覆盖 AC-USER-01-01 至 AC-USER-01-20。按 CR-20270102-001，本任务在扩展写域内补齐 MOD-ROLE（IF-ROLE-10/11/16/17）、认证模块（IF-AUTH-11/12/13）与 MOD-DEPT（IF-DEPT-05 批量部门名称查询）的内部公开应用接口实现，供 MOD-USER 仅经公开 `api` 包调用。

本任务覆盖 FEAT-USER-01 的 20 条验收标准（AC-USER-01-01 至 AC-USER-01-20，逐条见 frontmatter `covers_ac`）：接口：API-RBAC-002-01、API-RBAC-002-02、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-05、API-RBAC-002-06、API-RBAC-002-07、API-RBAC-002-08；数据表：user_account、user_role、user_init_marker、auth_credential、auth_session；页面：P03。

## 2. 引用区（上游引用与章节声明）

引用区声明本任务需核对的上游文档、版本与章节；`slice_focus: focused` 时第 3 节由 `docpack build/refresh` 按 `covers_ac` 与任务正文投影生成，提交实现前须确认第 3 节已刷新且校验值一致。

<!-- table:task-refs -->

| 引用的文档 | 来源 | 定位 | 版本 | 需读章节 | 校验值 |
| --- | --- | --- | --- | --- | --- |
| PRD-100 | 需求总纲 | docs/requirements/rbac/prd-100-rbac-framework.md | v1.0 | 5 | e8976454f520 |
| MOD-USER | 模块需求文档 | docs/requirements/rbac/user/user-mod.md | v1.0 | 7 | e6da43d2285b |
| FEAT-USER-01 | 特性卡 | docs/requirements/rbac/user/user-feat-01-user-management.md | v1.0 | 4、6 | 58086173eab6 |
| TD-RBAC-001 | 技术方案 | docs/design/rbac/rbac-td-001-architecture-revised-v3.md | v1.8 | 4.2 | d1eff987e6a5 |
| API-RBAC-002 | 接口文档 | docs/design/rbac/rbac-api-002-user-revised.md | v1.1 | 2 | 05b6ade21883 |
| DB-RBAC-001 | 数据库设计 | docs/design/rbac/rbac-db-001-architecture-revised-v5.md | v1.10 | 2 | b18c03a12f2f |
| UIUX-RBAC-001 | UI/UX 交互规范 | docs/design/rbac/rbac-uiux-001-admin-console.md | v1.4 | 2.3、4.2 | 3d6b60ae4ec7 |

## 3. 生成区（工具写入，禁止手改）

生成区由 `docpack build` 写入上游上下文投影与校验值，禁止手工修改；上游变化后执行 `docpack refresh` 重建。

### 机器生成切片快照

<!-- SDLC:GENERATED:BEGIN -->
ctx: §2、§2.3、§4、§4.2、§5、§6、§7
> 离线可执行层：已内嵌上游上下文投影。
> 紧凑投影：按任务范围投影（AC/FR/规则/接口/表/页面/约束），去重去噪；完整上游见 §2。
> 受控追读层：仅 frontmatter `allow_upstream_read: true` 时可只读核对 §2 白名单；上游与快照不一致须立即停止并请求刷新，不得按新上游直接编码。
<!-- ctx:manifest
v=1 mode=focused scope=covers_ac complete=true budget=65536 total_bytes=62006
doc=PRD-100 path=docs/requirements/rbac/prd-100-rbac-framework.md v=v1.0 decl=5 sections=5 omitted=1,2,3,4,6,7,8,9,10,11,变更记录 doc_hash=62b25a8093862be3 slice_hash=e91c33f17d8d1860 bytes=1175
doc=MOD-USER path=docs/requirements/rbac/user/user-mod.md v=v1.0 decl=7 sections=7 omitted=1,2,3,4,5,6,8,9,10,11,12,13,14,15,16,17,18,附录：业务侧验收核对要点 doc_hash=fcbf8e203ec13197 slice_hash=8e000696a4abb0b2 bytes=3083
doc=FEAT-USER-01 path=docs/requirements/rbac/user/user-feat-01-user-management.md v=v1.0 decl=4,6 sections=4,6 omitted=1,2,3,5,7,8,变更记录 doc_hash=0152a61e82fc7aaf slice_hash=a9de09bd5143e930 bytes=7744
doc=TD-RBAC-001 path=docs/design/rbac/rbac-td-001-architecture-revised-v3.md v=v1.8 decl=4.2 sections=4.2 omitted=1,2,3,3.1,3.2,4,4.1,4.3,4.4,4.5,4.6,5,5.1,5.2,5.3,6,6.1,6.2,7,8,8.1,8.2,8.3,9,10,10.1,10.2,11,12,13,14,15,附录：设计核对清单 doc_hash=6e11a10d4fee0d5d slice_hash=7101ada1c12fed5d bytes=1631
doc=API-RBAC-002 path=docs/design/rbac/rbac-api-002-user-revised.md v=v1.1 decl=2 sections=2,2.1,UserRoleRef,UserItem,UserPage,CreateUserRequest,UpdateUserRequest,UpdateUserStatusRequest,ResetUserPasswordRequest,UserIdVersion,UserStatusResult,UserFullInfo omitted=1,2.2,2.3,3,4,变更记录 doc_hash=5cb77a7737c2dfde slice_hash=0e50f7cfb8879c7d bytes=25165
doc=DB-RBAC-001 path=docs/design/rbac/rbac-db-001-architecture-revised-v5.md v=v1.10 decl=2 sections=2 omitted=1,1.1,1.2,1.3,1.4,3,3.1,3.2,4,4.1,4.2,5,6,6.1,6.2,6.3,6.4,7,7.1,7.2,7.3,7.4,8,8.1,8.2,8.3,9,9.1,9.2,9.3,9.4,9.5,10,变更记录 doc_hash=b2f62b881ec0d8f3 slice_hash=fbad6c732c7e1986 bytes=13888
doc=UIUX-RBAC-001 path=docs/design/rbac/rbac-uiux-001-admin-console.md v=v1.4 decl=2.3,4.2 sections=2.3,4.2 omitted=1,1.1,1.2,1.3,1.4,1.5,2,2.1,2.2,2.4,3,3.1,3.2,3.3,3.4,3.5,3.6,3.7,4,4.1,4.3,4.4,4.5,5,5.1,5.2,5.3,5.4,5.5,5.6,5.7,6,7,7.1,7.2,7.3,7.4,8,9,9.1,9.2,9.3,9.4,变更记录 doc_hash=819ca9410daf9c8d slice_hash=126e89719ec3660a bytes=9320
-->
<!-- ctx:PRD-100 -->
## 5. 全局业务规则
|编号|条件|结果|适用模块|
|---|---|---|---|
|GBR-02|发生登录成功、登录失败、退出登录、强制下线、管理写操作（含失败）、用户修改本人密码（含强制改密）、查看用户完整信息或审计日志导出|生成登录日志或操作审计记录，记录操作人、时间、来源地址、模块、操作类型、操作对象、结果、变更前后值或失败原因；强制下线同时生成一条登录日志与一条操作审计记录；日志保留不少于 180 天且不可通过管理界面修改或删除|全部模块|
|GBR-05|发生密码设置、修改、重置或图形验证码生成与校验等敏感操作|登录日志与操作审计仅记录操作事实与结果，不记录密码明文、密文或哈希、图形验证码等敏感值|全部模块|
|GBR-06|系统完成初始化|存在根部门、内置超级管理员角色与初始超级管理员账号；内置超级管理员角色拥有全部权限且不可编辑、停用、删除；初始超级管理员账号归属根部门、关联内置超级管理员角色且不可删除、停用|MOD-AUTH、MOD-USER、MOD-ROLE、MOD-DEPT|
<!-- ctx:end -->
<!-- ctx:MOD-USER -->
## 7. 业务规则清单
|编号|条件|结果|公式/精度/时区|
|---|---|---|---|
|BR-USER-01-01|新增用户或编辑用户提交登录账号|登录账号全局唯一且创建后不可修改；重复新增或修改登录账号均被拒绝并提示对应原因|账号按文本精确比较，时区 UTC+8|
|BR-USER-01-02|用户被停用或启用|初始超级管理员账号不可停用；普通用户停用后不可登录且全部在线会话立即失效；启用后恢复登录能力；状态变更记录操作审计含变更前后值|状态取值启用或停用，时间按操作时刻记录，时区 UTC+8|
|BR-USER-01-03|新增或编辑用户提交归属部门|每个用户必须归属一个已存在部门，可为根部门；未选择部门或部门不存在时拒绝保存并提示原因|时间按操作时刻记录，时区 UTC+8|
|BR-USER-01-04|新增或编辑用户分配角色|一个用户可分配零个或多个角色；分配的角色必须存在且状态为启用；重复角色去重；不存在或停用的角色拒绝分配|角色集合按去重集合计，时区 UTC+8|
|BR-USER-01-05|删除用户|当前登录用户与初始超级管理员账号不可删除；删除成功后该用户全部在线会话立即失效且不可再登录；审计记录删除操作与删除前值|时间按操作时刻记录，时区 UTC+8|
|BR-USER-01-06|按条件查询用户列表|按部门筛选时返回所选部门及其全部下级部门的用户；账号与姓名按包含关系筛选，状态按精确匹配；结果分页返回且不包含密码字段|分页页码从 1 开始，每页条数由查询参数指定，时区 UTC+8|
|BR-USER-01-07|系统首次初始化|创建根部门、内置超级管理员角色与初始超级管理员账号；初始账号归属根部门、关联内置超级管理员角色、状态为启用；初始密码满足 BR-AUTH-01-07，首次登录执行 BR-AUTH-01-11；初始化仅执行一次，重复执行不产生重复数据|初始化仅执行一次，时区 UTC+8|
|BR-USER-01-08|管理员执行用户列表与详情查询、新增、编辑、启停、重置密码或删除|仅可查询与操作当前用户数据范围内的用户（数据范围判定按 MOD-ROLE BR-ROLE-01-10）；数据范围外用户在列表与详情中不可见，按标识对数据范围外用户执行写操作被拒绝并提示无权限，目标数据不变；新增用户的归属部门必须在数据范围内|判定结果按允许或拒绝，时区 UTC+8|
|BR-USER-01-09|管理端展示用户姓名或登录账号，或管理员查看完整信息|默认脱敏展示：姓名保留姓氏、其余字符替换为 *（如 张*）；登录账号保留首字符与末字符、中间替换为 ***（如 z***n），登录账号长度不足 3 时全部替换为 ***；具备敏感数据查看权限的管理员可查看完整姓名与登录账号，查看行为按 MOD-AUDIT BR-AUDIT-01-02 记录操作审计（操作人、操作时间、来源地址、模块、操作类型查看用户完整信息、操作对象、结果）|脱敏按字符替换，时区 UTC+8|
<!-- ctx:end -->
<!-- ctx:FEAT-USER-01 -->
## 4. 功能需求
|编号|功能需求|优先级|
|---|---|---|
|FR-USER-01-01|系统应支持在当前用户数据范围内按账号、姓名、部门、状态查询用户列表与详情，账号与姓名按包含关系筛选、状态精确匹配，结果分页返回且不包含密码字段，数据范围外用户不可见|P0|
|FR-USER-01-02|系统应支持在数据范围内新增用户，校验登录账号唯一、归属部门存在且在数据范围内、角色存在且启用、初始密码满足安全策略，默认状态为启用|P0|
|FR-USER-01-03|系统应支持编辑数据范围内用户的姓名、归属部门、角色与状态，登录账号不可修改，新增或编辑分配不存在或停用的角色均被拒绝|P0|
|FR-USER-01-04|系统应支持启用与停用数据范围内用户，初始超级管理员账号不可停用；停用后用户不可登录且全部在线会话立即失效，启用后恢复登录能力|P0|
|FR-USER-01-05|系统应支持管理员为数据范围内用户重置密码，新密码满足安全策略，重置后该用户全部在线会话立即失效并触发首次登录强制改密，审计不记录密码值|P0|
|FR-USER-01-06|系统应支持删除数据范围内用户，不可删除当前登录用户与初始超级管理员账号，删除后该用户在线会话立即失效并记录删除前值|P0|
|FR-USER-01-07|系统初始化应仅执行一次，创建根部门、内置超级管理员角色与初始超级管理员账号并建立归属与角色关联；初始密码满足密码策略，首次登录执行强制改密，重复初始化不产生重复数据|P0|
|FR-USER-01-08|管理端展示用户姓名与登录账号时默认按脱敏规则展示；具备敏感数据查看权限的管理员可查看完整信息且查看行为记录操作审计|P0|
## 6. 验收标准
|编号|对应 FR|前提|操作|预期结果|类型|
|---|---|---|---|---|---|
|AC-USER-01-01|FR-USER-01-01、FR-USER-01-08|存在多个用户且操作者具备用户管理权限，数据范围为全部|查询用户列表|返回分页数据，包含脱敏后的账号（如 z***n）、脱敏后的姓名（如 张*）、部门、角色与状态，不包含密码字段|正向|
|AC-USER-01-02|FR-USER-01-01|存在根部门、下级部门用户、停用用户，操作者数据范围为全部|按根部门筛选用户列表，再按停用状态筛选用户列表|按根部门筛选返回根部门及全部下级部门用户；按停用状态筛选仅返回停用用户|正向|
|AC-USER-01-03|FR-USER-01-02|管理员具备用户管理权限且数据范围为全部，存在根部门与启用角色|新增用户，填写唯一登录账号、姓名、归属根部门、分配启用角色、初始密码 Abcd1234|创建成功，状态为启用，列表返回该用户（姓名与账号脱敏），审计记录新增操作与变更后值|正向|
|AC-USER-01-04|FR-USER-01-02|已存在登录账号 zhangsan|新增用户使用登录账号 zhangsan|创建被拒绝并提示登录账号已存在，用户数据不变|异常|
|AC-USER-01-05|FR-USER-01-02|管理员具备用户管理权限，安全策略为默认值|新增用户设置初始密码 abcdefgh|创建被拒绝并提示密码不满足要求，用户不创建|异常|
|AC-USER-01-06|FR-USER-01-02|管理员具备用户管理权限|新增用户未选择归属部门|创建被拒绝并提示归属部门必填，用户不创建|异常|
|AC-USER-01-07|FR-USER-01-02、FR-USER-01-03|存在停用角色、不存在的角色与普通用户|新增用户分配停用角色；编辑用户分配不存在的角色|两次操作均被拒绝并提示对应原因，用户数据不变|异常|
|AC-USER-01-08|FR-USER-01-03|存在普通用户且操作者数据范围为全部|编辑该用户姓名、归属部门、角色与状态后保存|保存成功，详情返回更新后的值（姓名与账号脱敏），审计记录变更前后值|正向|
|AC-USER-01-09|FR-USER-01-03|存在普通用户|编辑该用户并修改登录账号|修改被拒绝并提示登录账号不可修改，原登录账号保持不变|异常|
|AC-USER-01-10|FR-USER-01-04|存在启用普通用户且该用户有在线会话，操作者数据范围为全部|管理员停用该用户，该用户随后尝试登录|停用后该用户全部在线会话立即失效，后续登录被拒绝并提示账号已停用|正向|
|AC-USER-01-11|FR-USER-01-04|存在初始超级管理员账号且当前管理员具备用户管理权限|管理员尝试停用初始超级管理员账号|停用被拒绝并提示初始超级管理员账号不可停用，账号保持启用|异常|
|AC-USER-01-12|FR-USER-01-04|存在停用普通用户|管理员启用该用户，该用户使用匹配密码与有效验证码登录|启用成功，该用户登录成功并生成会话|正向|
|AC-USER-01-13|FR-USER-01-05|存在启用普通用户且该用户有在线会话，管理员具备用户管理权限|管理员将该用户密码重置为符合策略的 Abcd5678，随后分别使用旧密码与 Abcd5678 登录|重置成功，该用户全部在线会话立即失效；旧密码登录失败；Abcd5678 登录成功但仅可修改密码与退出登录；审计记录重置密码且不包含密码值|正向|
|AC-USER-01-14|FR-USER-01-05|存在启用普通用户|管理员重置该用户密码为 abcdefgh|重置被拒绝并提示密码不满足要求，原密码保持可用|异常|
|AC-USER-01-15|FR-USER-01-06|存在无特殊保护的普通用户且其有在线会话，操作者数据范围为全部|管理员删除该用户|删除成功，该用户在线会话立即失效，列表不再返回该用户，审计记录删除操作与删除前值|正向|
|AC-USER-01-16|FR-USER-01-06|当前登录用户为普通管理员且具备用户管理权限，存在初始超级管理员账号|分别尝试删除当前登录用户与初始超级管理员账号|两次删除均被拒绝并提示不可删除，账号保留|异常|
|AC-USER-01-17|FR-USER-01-01、FR-USER-01-02、FR-USER-01-06|当前用户无用户管理权限|当前用户查询用户列表与详情、新增用户、删除用户|全部操作被拒绝，不返回用户数据且用户数据不变|权限|
|AC-USER-01-18|FR-USER-01-01、FR-USER-01-02、FR-USER-01-03、FR-USER-01-04、FR-USER-01-05、FR-USER-01-06|当前管理员数据范围为本部门，存在其他部门用户与其他部门|查询用户列表与详情；按标识编辑、停用、重置密码、删除其他部门用户；新增用户归属其他部门|其他部门用户在列表与详情中不可见；按标识写操作均被拒绝且目标数据不变；新增用户归属其他部门被拒绝并提示无权限|权限|
|AC-USER-01-19|FR-USER-01-07|全新环境首次初始化完成|查询根部门、内置超级管理员角色与初始超级管理员账号，并再次执行初始化|存在根部门、内置超级管理员角色与初始超级管理员账号，初始账号归属根部门、关联内置超级管理员角色且状态为启用；再次初始化后根部门、内置超级管理员角色与初始超级管理员账号数量不增加|正向|
|AC-USER-01-20|FR-USER-01-01、FR-USER-01-08|存在用户 zhangsan（姓名张三）；存在具备与不具备敏感数据查看权限的管理员|按账号包含 zhang 与姓名包含 张 筛选用户并查看详情；具备敏感数据查看权限的管理员查看完整信息；无该权限的管理员查看完整信息|筛选返回匹配用户且详情默认脱敏显示张*与 z***n；具备权限的管理员查看完整姓名张三与账号 zhangsan 成功且操作审计新增操作类型为查看用户完整信息的记录；无权限的管理员查看完整信息被拒绝并生成结果失败的操作审计记录|正向|
<!-- ctx:end -->
<!-- ctx:TD-RBAC-001 -->
### 4.2 模块（限界上下文）到部署单元映射与数据主权
|模块|部署单元|职责边界|独占数据主权（仅本模块可读写）|
|---|---|---|---|
|MOD-AUTH 认证与会话|riccon-rbac-server|图形验证码、登录认证、频率限制编排、失败锁定、会话有效期、退出、在线会话与强制下线、密码策略校验与凭证散列、修改本人密码、强制改密、安全策略配置、会话校验与认证上下文解析|auth_credential、auth_session、auth_security_policy；Redis 验证码、活跃会话与登录频率键空间|
|MOD-USER 用户管理|riccon-rbac-server|用户查询/新增/编辑/启停/重置密码/删除、部门与角色归属、初始化数据与幂等初始化、脱敏展示与完整信息查看控制|user_account、user_role、user_init_marker|
|MOD-ROLE 角色与授权|riccon-rbac-server|角色维护、权限项分配、数据范围配置、启停与删除、权限集合计算、数据范围计算与判定、服务端权限校验、菜单按钮显示控制、接入规范交付|role_info、role_menu、role_data_scope_dept|
|MOD-DEPT 部门管理|riccon-rbac-server|部门树维护、层级防循环、根部门保护、删除引用校验、同级排序|dept_node|
部署单元为单一后端服务，不按模块拆分为独立服务，因此由 TD-RBAC-001 统一承载服务边界；后续数据库设计 DB 文档与 API 文档均以本方案单一服务为边界。所有数据表按上述模块独占，任何模块不得通过 SQL、Mapper 或实体直接读写其他模块的数据表；跨模块只能调用对方公开应用接口。
<!-- ctx:end -->
<!-- ctx:API-RBAC-002 -->
## 2. 接口详情
### 2.1 统一响应信封
|字段|类型|可空|说明|
|---|---|---|---|
|code|integer|否|业务结果码：0 表示成功，非 0 为六位整数错误码（如 100001）|
|message|string|否|结果说明，成功时为 success；失败时为具体失败原因|
|data|object\|null|是|业务数据载荷，失败或无数据时为 null|
|traceId|string|否|链路追踪标识，与响应头 X-Trace-Id 关联|
#### API-RBAC-002-01 用户列表分页查询
- 接口项：IF-USER-01；方法与路径：GET /v1/users；operationId：listUsers
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|loginAccount|query|string|否|登录账号包含筛选（SQL 不使用索引列模糊匹配，由应用层包含匹配）|
|realName|query|string|否|姓名包含筛选（与 loginAccount 同时传入按 AND 组合）|
|deptId|query|string（十进制数字标识）|否|归属部门筛选（包含所选部门及全部下级部门）|
|enableStatus|query|string（ENABLED/DISABLED）|否|账号状态精确筛选|
|pageNum|query|integer|否|页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001|
|pageSize|query|integer|否|每页条数，默认 20，最大 200|
- 请求体：无
- 响应 data：UserPage（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按当前用户数据范围过滤，按 createTime 降序、userId 降序稳定分页；分页偏移量 (pageNum-1)*pageSize 不超过 10,000，超限返回 HTTP 400 与 100001；返回结果不含密码字段，登录账号与姓名默认脱敏；数据范围外用户不出现在列表。
#### API-RBAC-002-02 用户详情查询
- 接口项：IF-USER-02；方法与路径：GET /v1/users/{userId}；operationId：getUserDetail
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|userId|path|string（十进制数字标识）|是|目标用户标识|
- 请求体：无
- 响应 data：UserItem（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：受当前用户数据范围约束；数据范围外返回 100003 且不返回用户数据；响应默认脱敏展示登录账号与姓名，不返回密码字段。
#### API-RBAC-002-03 新增用户
- 接口项：IF-USER-03；方法与路径：POST /v1/users；operationId：createUser
- 幂等：必须提供 Idempotency-Key；幂等请求指纹白名单取 deptId、roleIds、loginAccount、realName，其中 loginAccount、realName 仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参比较且不保存明文，initialPassword 始终排除；首次响应快照仅保存 userId 与 version；客户端每次用户提交新增必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参（含 loginAccount、realName 不同）返回 409 与 100006；同键重放不代表本次新提交已生效，客户端必须检查 Idempotent-Replay
- 幂等指纹白名单：deptId、roleIds、loginAccount、realName；首次响应快照白名单：userId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，loginAccount、realName 仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参比较、不保存明文；initialPassword 等密码字段与验证码、令牌、密钥始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应；客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回带 Idempotent-Replay: true 的首次响应，客户端必须检查 Idempotent-Replay 且不得将重放视为本次新提交已生效
- 请求参数：无
- 请求体：CreateUserRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：UserIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、110008（400 密码长度不满足要求）、110009（400 密码长度超出上限）、110010（400 密码字符类别数量不足）、120001（409 登录账号已存在）、120006（400 归属部门必填）、120007（400 归属部门不存在）、120008（400 角色已停用）、120009（400 角色不存在）
- 行为说明：校验登录账号唯一、归属部门存在且在当前用户数据范围内、角色存在且启用、初始密码满足当前安全策略；默认启用并置首次登录强制改密；成功审计与业务数据同事务提交；幂等指纹对 loginAccount、realName 以服务端受控密钥的 HMAC-SHA-256 摘要参与异参判定且不落明文，initialPassword 不进入指纹与快照；客户端每次用户提交新增必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回带 Idempotent-Replay: true 的首次响应，客户端必须检查 Idempotent-Replay 且不得将重放视为本次新提交已生效。
#### API-RBAC-002-04 编辑用户
- 接口项：IF-USER-04；方法与路径：PUT /v1/users/{userId}；operationId：updateUser
- 幂等：必须提供 Idempotency-Key；幂等请求指纹白名单取路径 userId 与请求体 deptId、roleIds、enableStatus、version、loginAccount、realName，其中 loginAccount、realName 仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参比较且不保存明文；首次响应快照仅保存 userId 与 version；客户端每次用户提交编辑必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参（含 loginAccount、realName 不同）返回 409 与 100006；同键重放不代表本次新提交已生效，客户端必须检查 Idempotent-Replay
- 幂等指纹白名单：userId(path)、deptId、roleIds、enableStatus、version、loginAccount、realName；首次响应快照白名单：userId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，loginAccount、realName 仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参比较、不保存明文；initialPassword 等密码字段与验证码、令牌、密钥始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应；客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回带 Idempotent-Replay: true 的首次响应，客户端必须检查 Idempotent-Replay 且不得将重放视为本次新提交已生效
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|userId|path|string（十进制数字标识）|是|目标用户标识|
- 请求体：UpdateUserRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：UserIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、120002（400 登录账号不可修改）、120003（409 初始超级管理员账号不可停用）、120006（400 归属部门必填）、120007（400 归属部门不存在）、120008（400 角色已停用）、120009（400 角色不存在）
- 行为说明：修改姓名、归属部门、角色与状态；登录账号不可修改；判定顺序固定：权限校验（enableStatus 与当前状态不同时同时校验 sys:user:update 与 sys:user:status，403/100003）→ 目标用户存在性（404/100004）→ 按 TD §5.2 经 IF-ROLE-11 传入目标归属部门与归属用户判定数据范围（目标归属为空或判定失败一律拒绝，范围外 403/100003）→ 请求 version 与当前 user_account.version 一致性（409/100005）→ 初始超级管理员停用保护（enableStatus 变为 DISABLED 时 409/120003）→ 字段与状态变更及角色/部门校验；停用状态触发全部会话失效；记录变更前后值审计；幂等指纹对 loginAccount、realName 以服务端受控密钥的 HMAC-SHA-256 摘要参与异参判定且不落明文，首次响应快照不保存敏感值；客户端每次用户提交编辑必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回带 Idempotent-Replay: true 的首次响应，客户端必须检查 Idempotent-Replay 且不得将重放视为本次新提交已生效。
#### API-RBAC-002-05 用户启用或停用
- 接口项：IF-USER-05；方法与路径：PUT /v1/users/{userId}/status；operationId：updateUserStatus
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：userId(path)、enableStatus、version；首次响应快照白名单：userId、enableStatus、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|userId|path|string（十进制数字标识）|是|目标用户标识|
- 请求体：UpdateUserStatusRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：UserStatusResult（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、120003（409 初始超级管理员账号不可停用）
- 行为说明：先校验目标用户数据范围/归属：判定顺序固定：权限校验（sys:user:status，403/100003）→ 目标用户存在性（404/100004）→ 按 TD §5.2 经 IF-ROLE-11 传入目标用户归属部门与归属用户判定数据范围（归属为空或判定失败一律拒绝，数据范围外 403/100003，与 002-04 顺序一致）→ 请求 version 与当前 user_account.version 一致性（409/100005）→ 停用初始超级管理员返回 409 与 120003 → 目标状态与当前状态相同返回当前 version 且不写库 → 停用普通用户在同一 MySQL 本地事务立即失效其全部在线会话并使其不可登录（user_account.version 加 1，成功审计同事务；提交后按 ADR-0003 §3 清理 Redis 活跃索引）；启用恢复登录能力并递增 user_account.version；记录状态变更前后值审计。
#### API-RBAC-002-06 管理员重置用户密码
- 接口项：IF-USER-06；方法与路径：POST /v1/users/{userId}/password-reset；operationId：resetUserPassword
- 幂等：必须提供 Idempotency-Key；幂等请求指纹白名单取路径 userId 与请求体 version，newPassword 始终排除且不写入幂等记录与响应快照；首次响应快照仅保存路径 userId 与更新后的 version；客户端每次用户提交重置密码必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键重放不再次重置密码并返回带 Idempotent-Replay: true 的首次响应（含首次 userId 与 version），客户端必须检查 Idempotent-Replay 且不得将重放视为新密码已生效
- 幂等指纹白名单：userId(path)、version；首次响应快照白名单：userId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，newPassword 等密码字段与验证码、令牌、密钥始终排除，同键重放不再次重置密码；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应；客户端每次用户提交重置密码必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|userId|path|string（十进制数字标识）|是|目标用户标识|
- 请求体：ResetUserPasswordRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：UserIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、110008（400 密码长度不满足要求）、110009（400 密码长度超出上限）、110010（400 密码字符类别数量不足）
- 行为说明：判定顺序固定：权限校验（sys:user:reset-password，403/100003）→ 目标用户存在性（404/100004）→ 按 TD §5.2 经 IF-ROLE-11 传入目标归属部门与归属用户判定数据范围（归属为空或判定失败一律拒绝，范围外 403/100003）→ 请求 version 与当前 user_account.version 一致性（409/100005）→ 新密码满足当前安全策略（110008/110009/110010）→ 同一 MySQL 本地事务写入 auth_credential 的 BCrypt 散列与强制改密标记并递增 auth_credential.version、将 user_account.version 加 1、立即失效该用户全部在线会话、写审计（不记录密码值）；成功响应返回 userId 与更新后的 user_account.version；提交后按 ADR-0003 §3 清理 Redis 活跃索引；同键重放不再次重置密码并返回首次响应，客户端不得将重放响应视为新密码已生效。
#### API-RBAC-002-07 删除用户
- 接口项：IF-USER-07；方法与路径：DELETE /v1/users/{userId}；operationId：deleteUser
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：userId(path)、version；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|userId|path|string（十进制数字标识）|是|目标用户标识|
|version|query|integer|是|乐观锁版本号，必须等于当前资源 version|
- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、120004（409 初始超级管理员账号不可删除）、120005（409 不可删除当前登录用户）
- 行为说明：校验数据范围与版本；删除当前登录用户返回 120005，删除初始超级管理员返回 120004；同一 MySQL 本地事务逻辑删除账号并覆盖清空登录账号、姓名、部门与角色关联，调用 IF-AUTH-13 不可逆清除凭证并调用 IF-AUTH-11 数据库部分标记该用户全部 auth_session 失效，写删除前值审计；事务提交后按 ADR-0003 清理 Redis 活跃索引。
#### API-RBAC-002-08 查看用户完整姓名与登录账号
- 接口项：IF-USER-08；方法与路径：POST /v1/users/{userId}/full-info；operationId：getUserFullInfo
- 幂等：豁免幂等键（x-idempotent: false）：每次请求独立记录查看成功或失败审计，且响应含敏感个人信息，不得写入幂等快照
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|userId|path|string（十进制数字标识）|是|目标用户标识|
- 请求体：无
- 响应 data：UserFullInfo（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100008（500 审计记录写入失败，操作未完成）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：具备敏感数据查看权限且目标用户在数据范围内的管理员可获取完整姓名与登录账号；先写审计后返回敏感数据：成功路径以独立 MySQL 事务写入操作审计（操作类型 VIEW_FULL_INFO）成功后才返回 UserFullInfo，审计写入最多重试 3 次，仍失败按失败关闭不返回敏感数据并返回 HTTP 500 与 100008，同时记录 ERROR 日志与 P1 告警；无权限、资源不存在或数据范围外等失败路径同样记录操作审计（失败原因含无权限或资源不存在），失败审计写入重试后仍失败仍返回原 403/404 错误且不返回敏感数据，同时记录 ERROR 日志与 P1 告警；响应不落幂等快照。
#### UserRoleRef
用户关联角色摘要
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|roleId|string|否|是|角色标识|
|roleName|string|否|是|角色名称|
#### UserItem
用户列表与详情项（登录账号与姓名默认脱敏；version 为 user_account.version）
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|userId|string|否|是|用户标识|
|loginAccount|string|否|是|登录账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***）|
|realName|string|否|是|姓名（姓名默认脱敏：保留姓氏（首字符），其余字符替换为 *，如 张*）|
|deptId|string|否|是|归属部门标识|
|deptName|string|否|是|归属部门名称|
|roles|array<UserRoleRef>|否|是|关联角色列表，无角色为空数组|
|enableStatus|string(ENABLED/DISABLED)|否|是|账号状态|
|isInitialAdmin|boolean|否|是|是否初始超级管理员账号|
|version|integer|否|是|user_account.version 乐观锁版本号（用户新增/编辑/启停/删除/重置密码成功时递增）|
|createTime|string|否|是|创建时间|
|updateTime|string|否|是|更新时间|
#### UserPage
用户分页响应
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|total|integer|否|是|匹配用户总数|
|list|array<UserItem>|否|是|当前页用户列表，无数据为空数组|
#### CreateUserRequest
新增用户请求；客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回 Idempotent-Replay: true，客户端必须检查 Idempotent-Replay 且不得将重放视为本次提交已生效
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|loginAccount|string|否|是|登录账号，全局唯一且创建后不可修改|
|realName|string|否|是|姓名|
|deptId|string\|null|是|否|归属部门标识，业务必填；缺省、空串、null 或 0 返回 120006，存在性校验失败返回 120007；须在操作者数据范围内|
|roleIds|array<string>|否|否|关联角色标识列表；角色必须存在且启用，允许重复元素并由业务去重；缺省为空数组；上限 1,000 个（maxItems=1000，含重复元素计数，与角色容量基线一致），超限返回 HTTP 400 与 100001|
|initialPassword|string|否|是|初始密码，按当前安全策略校验复杂度；不写入日志、审计与幂等快照|
#### UpdateUserRequest
编辑用户请求；客户端每次用户提交必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放返回 Idempotent-Replay: true，客户端必须检查 Idempotent-Replay 且不得将重放视为本次提交已生效
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|loginAccount|string|否|否|只读字段：传入值且与当前登录账号不一致时返回 120002；相同值忽略|
|realName|string|否|是|姓名|
|deptId|string\|null|是|否|归属部门标识，业务必填；缺省、空串、null 或 0 返回 120006，存在性校验失败返回 120007；须在操作者数据范围内|
|roleIds|array<string>|否|是|关联角色标识列表（全量替换），角色必须存在且启用，允许重复元素并由业务去重；上限 1,000 个（maxItems=1000，含重复元素计数，与角色容量基线一致），超限返回 HTTP 400 与 100001|
|enableStatus|string(ENABLED/DISABLED)|否|是|账号状态；与当前状态不同时除 sys:user:update 外还须具备 sys:user:status；停用须遵循初始超级管理员保护并触发全部会话失效|
|version|integer|否|是|乐观锁版本号，必须等于当前用户 version|
#### UpdateUserStatusRequest
用户启用/停用请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|enableStatus|string(ENABLED/DISABLED)|否|是|目标账号状态|
|version|integer|否|是|乐观锁版本号，必须等于当前用户 version|
#### ResetUserPasswordRequest
管理员重置用户密码请求；request.version 为 user_account.version 乐观锁；幂等请求指纹排除 newPassword，客户端每次用户提交重置密码必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放不再次重置密码
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|newPassword|string|否|是|新临时密码，按当前安全策略校验复杂度；不写入日志、审计与幂等快照|
|version|integer|否|是|user_account.version 乐观锁版本号（与用户详情/列表返回的 version 一致），必须等于当前 user_account.version；成功后 user_account.version 加 1 并随响应返回新 version|
#### UserIdVersion
用户新增/编辑/重置密码结果（version 为更新后的 user_account.version）
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|userId|string|否|是|用户标识|
|version|integer|否|是|更新后的 user_account.version 乐观锁版本号|
#### UserStatusResult
用户启停结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|userId|string|否|是|用户标识|
|enableStatus|string(ENABLED/DISABLED)|否|是|更新后的账号状态|
|version|integer|否|是|更新后的乐观锁版本号|
#### UserFullInfo
用户完整姓名与登录账号（敏感响应，不进入幂等快照）
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|userId|string|否|是|用户标识|
|loginAccount|string|否|是|完整登录账号（明文，敏感数据查看权限校验通过后返回）|
|realName|string|否|是|完整姓名（明文，敏感数据查看权限校验通过后返回）|
<!-- ctx:end -->
<!-- ctx:DB-RBAC-001 -->
## 2. 表清单
全部 17 张表均为首版新增业务表；每张表仅由所属模块读写，无数据库外键与级联。DDL 中的表/字段注释与 §3、§4 保持一致。数据库 riccon_rbac 另由 Flyway 迁移工具创建 1 张迁移元数据表 flyway_schema_history（非业务表，结构由 Flyway 管理，不纳入本表清单与 17 张业务表 DDL；权限与回滚见 §8、§9）。
|表名|用途|
|---|---|
|auth_credential|MOD-AUTH；用户凭证与登录失败锁定状态（高敏感）|
|auth_session|MOD-AUTH；会话持久事实源，支持失效复核、Redis 活跃索引重建、失效后 7 天保留与待补偿标记（高敏感）|
|user_account|MOD-USER；用户主数据、状态、初始超级管理员标记与归属部门（敏感）|
|user_role|MOD-USER；用户与角色关联关系（敏感）|
|user_init_marker|MOD-USER；系统初始化一次性标记，保障重复初始化不产生重复数据（内部）|
|role_info|MOD-ROLE；角色主数据、内置标记与数据范围类型（内部）|
|role_menu|MOD-ROLE；角色与菜单/按钮权限项关联（内部）|
|role_data_scope_dept|MOD-ROLE；角色自定义数据范围部门集合（内部）|
|dept_node|MOD-DEPT；部门树节点，根部门受保护（内部）|
### auth_credential 表结构
```sql
CREATE TABLE auth_credential (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id',
  password_hash VARCHAR(100) NOT NULL COMMENT '密码 BCrypt 加盐散列，不可逆存储，禁止存明文或可逆加密',
  password_changed_time DATETIME(3) NOT NULL COMMENT '密码最近设置或修改时间（UTC+8）',
  failed_attempt_count SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '连续密码失败次数，仅账号启用且密码不匹配时累计',
  lock_until_time DATETIME(3) NULL DEFAULT NULL COMMENT '锁定截止时间（UTC+8），NULL 表示未锁定',
  is_password_change_required TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否强制改密：0 否，1 是',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_auth_credential_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='用户凭证与登录失败锁定状态（MOD-AUTH，高敏感）';
```
### auth_session 表结构
```sql
CREATE TABLE auth_session (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id',
  token_digest CHAR(64) NOT NULL COMMENT '会话令牌 SHA-256 摘要（64 位十六进制），不保存令牌明文',
  login_time DATETIME(3) NOT NULL COMMENT '登录成功时间（UTC+8）',
  last_active_time DATETIME(3) NOT NULL COMMENT '最后活动时间（UTC+8），按不超过 60 秒节流写回',
  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '登录来源地址，IPv4/IPv6 或可信代理解析后的来源地址',
  absolute_expire_time DATETIME(3) NOT NULL COMMENT '绝对失效时间（UTC+8），登录时间加绝对有效期',
  session_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '会话状态：1 有效 ACTIVE，2 到期失效 EXPIRED，3 主动退出 LOGOUT，4 强制下线 FORCED_OFFLINE，5 其他失效 INVALIDATED',
  invalid_time DATETIME(3) NULL DEFAULT NULL COMMENT '失效时间（UTC+8），有效会话为 NULL',
  is_redis_cleanup_pending TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Redis 活跃索引清理待补偿标志：0 否，1 是',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_auth_session_token_digest (token_digest),
  KEY idx_auth_session_user_id_session_status_invalid_time (user_id, session_status, invalid_time),
  KEY idx_auth_session_session_status_invalid_time (session_status, invalid_time),
  KEY idx_auth_session_session_status_absolute_expire_time (session_status, absolute_expire_time),
  KEY idx_auth_session_session_status_last_active_time (session_status, last_active_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='会话持久事实源（MOD-AUTH，高敏感，失效后保留 7 天）';
```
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
### user_init_marker 表结构
```sql
CREATE TABLE user_init_marker (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  marker_code VARCHAR(64) NOT NULL COMMENT '初始化标记编码，固定唯一标识系统初始化批次',
  initialized_time DATETIME(3) NOT NULL COMMENT '初始化完成时间（UTC+8）',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_init_marker_marker_code (marker_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='系统初始化一次性标记（MOD-USER，内部，单记录长期保留）';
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
<!-- ctx:end -->
<!-- ctx:UIUX-RBAC-001 -->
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
### 4.2 页面 10 状态标注表
|页面|初始加载|加载中|空数据|部分数据|加载失败|无权限|只读|禁用|长文本|超长列表|
|---|---|---|---|---|---|---|---|---|---|---|
|P03 用户管理|元素：内容区启动态（品牌文本 + 加载指示）；操作：无；文案：「正在校验会话并加载权限…」|元素：页头可见，筛选控件禁用，表格 6 行骨架；操作：等待；文案：无障碍文本「正在加载用户列表…」|元素：表格区域空状态卡；无筛选操作「新增用户」；有筛选操作「清除全部筛选」；文案：「暂无用户」或「没有符合筛选条件的用户」+「调整筛选条件，或清除全部筛选后重试。」|元素：页内警告提示条 + 已返回表格数据；部门选项加载失败时部门筛选禁用并显示占位；抽屉内角色选项加载失败显示局部错误与重试，缺少 sys:role:list 显示缺少权限原因且不提供重试；操作：「重试加载」；文案：「部分数据加载失败：归属部门选项暂不可用，已显示用户列表。」；抽屉角色加载失败「角色选项加载失败，请重试。」或缺少权限「缺少角色查询权限，暂不可选择角色」|元素：整页错误状态卡；操作：「重试」「返回上一个可用页面」；文案：「用户列表加载失败。请检查网络连接，或稍后重试。」|元素：403 状态视图；操作：「返回上一个可用页面」「退出登录」；文案：「无权限访问。当前账号缺少用户管理查询权限（sys:user:list），如需访问请联系管理员授权。」|元素：顶部只读提示条 + 表格；筛选、分页与查看完整信息（若有敏感权限）可用，写操作入口隐藏；文案：「只读模式：当前账号仅可查看用户列表，新增、编辑、启停、重置密码与删除入口已隐藏。」|元素：受保护行操作按钮禁用并附原因文本；操作：其余可行操作可用；文案：初始超级管理员行「初始超级管理员不可停用、不可删除」；当前登录用户行「当前登录用户不可删除」。|元素：姓名、部门名、角色名、备注在单元格与抽屉自动换行，操作列不溢出；操作：同默认；文案：完整展示不截断。|元素：分页器显示总数与每页条数（默认 20，可选 10/20/50/100），表格仅渲染当前页；操作：页码、上一页、下一页、每页条数、筛选；文案：「共 {total} 条」；偏移超 10000 时提示「分页偏移量超出上限，请缩小筛选范围或减少每页条数。」|
<!-- ctx:end -->
<!-- SDLC:GENERATED:END -->

## 4. 开发任务清单

1. 核对 frontmatter `covers_ac` 与 task-list.md 映射一致，阅读第 3 节紧凑上下文；按第 2 节引用追读缺失信息，不臆测上游未定义规则。
2. 编码前按 `docs/00-governance/plans/README.md` 创建 `.sdlc/plans/TASK-USER-01-01.json`（task-plan/v1，文件清单、步骤、风险与回滚、验证命令及期望结果；JUnit 证据声明为 `.sdlc/evidence/TASK-USER-01-01-junit.xml`），经人类确认并写入 `.sdlc/active-task.json`；完成后清理。
3. 按 CR-20270102-001 与 TD-RBAC-001 v1.8 在扩展写域内补齐跨模块内部公开应用接口（不新增 DDL、不改变既有 HTTP 接口契约）：MOD-ROLE 交付 `role.api.DataScopeApi`/`EffectiveDataScopeInfo`（IF-ROLE-10 当前用户数据范围并集计算、IF-ROLE-11 按归属部门与归属用户判定，含空范围拒绝、全部放行、管理员停用/不存在默认空范围）与 `role.api.RoleAssignmentApi`/`RoleAssignmentInfo`/`BuiltinRoleInfo`（IF-ROLE-16 按角色标识集合批量查询未删除角色 `roleId/roleName/roleCode/enableStatus/isBuiltin`，调用方对重复角色标识先去重再校验全部角色存在且启用且不返回逻辑删除角色；IF-ROLE-17 幂等确保内置超级管理员角色：以未删除角色中 `is_builtin=1` 识别且至多一条（复用既有 `RoleRepository.findActivePage(null, null, null, 0, 1000)` 扫描，不修改 role/domain/infra 仓储与 Mapper），固定属性为角色名称「超级管理员」、角色编码「SUPER_ADMIN」、启用状态、数据范围全部、`is_builtin=1`、说明为空；不存在时先校验未删除角色未占用该名称/编码后创建，已存在但属性不符、存在多条内置角色或名称/编码被其他未删除角色占用时失败关闭，重复执行不新增或改写，逻辑删除角色不占用名称/编码唯一性）；认证模块 交付 `auth.api.SessionInvalidationApi`/`SessionInvalidationResult`（IF-AUTH-11 在调用方同一 MySQL 事务更新指定用户全部 ACTIVE 会话为 INVALIDATED 并支持排除当前会话，提交后复用会话清理编排执行 Redis 活跃索引重试/P1 告警/待补偿）与 `auth.api.CredentialAdminApi`（IF-AUTH-12 校验密码策略、写入 BCrypt 散列、设置强制改密标记、清零失败计数与锁定并递增 `auth_credential.version`；IF-AUTH-13 不可逆物理清除用户凭证）；MOD-DEPT 扩展 `DeptQueryApi`/`DeptQueryService`（IF-DEPT-05 按部门标识集合批量查询未删除部门名称）；各接口仅访问本模块独占表并经公开 `api` 包暴露；按 Java 后端编码规范 11.2 在 `role/application`、`auth/application`、`dept/application` 测试包分别编写与被测类同包的纯单元测试（Mockito 隔离仓储/网关，不连接数据库/Redis），真实事务/Redis 协作在用户模块集成测试验证。
4. 按 DB-RBAC-001 v1.10 核对 V1 基线中的 `user_account`、`user_role`、`user_init_marker` 表结构（由 TASK-AUTH-01-01 的 V1 基线迁移创建）并实现用户模块分层代码；登录账号未删除唯一、姓名/部门/角色校验、数据范围通过 IF-ROLE-10/IF-ROLE-11 判定、部门存在与子树/名称通过 IF-DEPT-05、角色存在且启用通过 IF-ROLE-16、密码策略与凭证通过 IF-AUTH-10、IF-AUTH-11、IF-AUTH-12、IF-AUTH-13。
5. 实现 API-RBAC-002-01/02/03/04/05：数据范围过滤与按标识判定、部门含下级筛选、默认脱敏返回与不返回密码字段、`version` 乐观锁、`Idempotency-Key` 幂等、成功/失败操作审计（变更前后值与失败原因）。
6. 实现 API-RBAC-002-06/07/08：重置密码同事务递增 `user_account.version` 与 `auth_credential.version` 并失效全部会话；删除当前用户/初始超管保护、会话失效、个人信息清除/覆盖与凭证不可逆清除、角色关联移除、删除前值审计；查看完整信息先以独立事务写审计成功后返回完整姓名与登录账号，审计写入失败重试 3 次仍失败按失败关闭返回 100008。同步实现内部公开应用接口 IF-USER-09 系统初始化（不暴露 HTTP/OpenAPI）：幂等创建根部门（IF-DEPT-06）、内置超级管理员角色（IF-ROLE-17）、初始超级管理员账号与强制改密凭证（IF-AUTH-12）并写 `user_init_marker`，重复初始化不产生重复数据。
7. 实现 P03 用户管理页面：数据范围提示、筛选与分页、新增/编辑抽屉（部门树与启用角色全量加载及缺失依赖降级、密码策略提示、登录账号不可改）、启停/重置密码/删除二次确认与保护禁用原因、脱敏展示与完整信息查看按钮（需 `sys:sensitive-data:view`，失败 100008 提示）、加载/空/失败/无权限/只读状态。
8. 编写内部接口单元测试、用户接口集成测试、初始化幂等测试、脱敏与完整信息查看审计测试、数据库约束测试及前端单测，覆盖 AC-USER-01-01 至 AC-USER-01-20；验证登录账号唯一、初始密码策略、数据范围越权、权限拒绝、凭证会话协作与模块边界 ArchUnit 回归。

## 5. 实现约束

write_scope 声明允许写入的路径 glob，与下表逐项一致；本任务为同一特性/功能的垂直切片，前端视图与接口调用、后端领域与应用服务及自动化测试在同一写域内；不得越界修改其他模块或共享底座文件，不得手改第 3 节生成区、门禁脚本、模板与契约，受保护路径及既有测试由执行期 guard 保护。

用户查询默认脱敏：姓名保留姓氏其余替换为 `*`、登录账号保留首字符与末字符中间 `***`（长度不足 3 显示 `***`）；完整信息仅经 `sys:sensitive-data:view` 校验且先留痕后返回；密码值/散列不得出现在响应、日志、审计与幂等快照。用户删除采用逻辑删除覆盖个人信息 + 不可逆清除凭证（ADR-0007），事务内禁止访问 Redis；跨模块仅调用公开 `api` 接口，不直接读写其他模块表。按 CR-20270102-001，新增跨模块内部公开接口实现仅允许访问各自模块独占表（MOD-ROLE 经 `RoleRepository` 访问 `role_info`，认证模块 经 `CredentialAdminRepository` 访问 `auth_credential` 并复用 `SessionRepository`/`SessionCleanupService`，MOD-DEPT 经 `DeptNodeRepository` 访问本模块部门表），不得修改既有 HTTP 接口行为、不得新增 DDL、不得在数据库事务内访问 Redis；`SessionInvalidationService` 在事务提交后触发 Redis 活跃索引清理（重试/P1 告警/待补偿复用既有 `SessionCleanupService`）。

本任务所需表结构由 TASK-AUTH-01-01 的 V1 基线迁移按 DB-RBAC-001 v1.10 §2 至 §4、§8.1 统一创建并核对，本任务不新增 DDL 迁移，仅交付模块业务逻辑、前端、跨模块公开接口补齐与调用、以及数据库约束/接口自动化测试；前端、后端与测试处于同一写域，不按技术层拆分。

<!-- table:write-scope -->

| 允许写入路径（glob） | 说明 |
| --- | --- |
| backend/src/main/java/com/riccon/rbac/user/** | 用户模块：用户查询/详情/新增/编辑/启停/重置密码/删除、初始化、脱敏与完整信息查看 |
| backend/src/test/java/com/riccon/rbac/user/** | 用户管理、初始化、脱敏与真实 MySQL/Redis 事务/会话协作集成测试（复用 AbstractIntegrationTest/Testcontainers） |
| backend/src/test/java/com/riccon/rbac/contract/Api002UserContractTest.java | API-RBAC-002 文档与 OpenAPI 3.1 契约一致性测试 |
| backend/src/main/java/com/riccon/rbac/role/api/DataScopeApi.java | IF-ROLE-10/11 数据范围计算与判定公开应用接口（CR-20270102-001） |
| backend/src/main/java/com/riccon/rbac/role/api/EffectiveDataScopeInfo.java | 数据范围公开结果值对象（全量/仅本人/部门集合） |
| backend/src/main/java/com/riccon/rbac/role/api/RoleAssignmentApi.java | IF-ROLE-16/17 角色查询校验与内置角色初始化公开应用接口 |
| backend/src/main/java/com/riccon/rbac/role/api/RoleAssignmentInfo.java | 角色名称/状态/内置标记公开结果值对象 |
| backend/src/main/java/com/riccon/rbac/role/api/BuiltinRoleInfo.java | 内置超级管理员角色初始化结果值对象 |
| backend/src/main/java/com/riccon/rbac/role/application/UserDataScopeApiService.java | DataScopeApi 实现（复用角色数据范围合并/判定领域规则与公开查询接口） |
| backend/src/main/java/com/riccon/rbac/role/application/RoleAssignmentApiService.java | RoleAssignmentApi 实现（角色批量查询与内置超管角色幂等确保） |
| backend/src/test/java/com/riccon/rbac/role/application/UserDataScopeApiServiceTest.java | DataScopeApi 实现纯单元测试（Mockito 隔离仓储/公开接口，不连数据库） |
| backend/src/test/java/com/riccon/rbac/role/application/RoleAssignmentApiServiceTest.java | RoleAssignmentApi 实现纯单元测试（角色查询/去重校验/内置角色固定属性、冲突失败关闭与重复幂等） |
| backend/src/main/java/com/riccon/rbac/auth/api/SessionInvalidationApi.java | IF-AUTH-11 用户会话失效公开应用接口 |
| backend/src/main/java/com/riccon/rbac/auth/api/SessionInvalidationResult.java | 会话失效结果值对象 |
| backend/src/main/java/com/riccon/rbac/auth/api/CredentialAdminApi.java | IF-AUTH-12/13 凭证初始化/重置写入与不可逆清除公开应用接口 |
| backend/src/main/java/com/riccon/rbac/auth/application/SessionInvalidationService.java | SessionInvalidationApi 实现（同事务失效会话，提交后清理 Redis） |
| backend/src/main/java/com/riccon/rbac/auth/application/CredentialAdminService.java | CredentialAdminApi 实现（密码策略校验、BCrypt 散列、强制改密与版本递增、清除） |
| backend/src/main/java/com/riccon/rbac/auth/domain/CredentialAdminRepository.java | 凭证管理领域仓储接口 |
| backend/src/main/java/com/riccon/rbac/auth/infra/AuthCredentialAdminMapper.java | auth_credential 凭据写入/重置/清除 Mapper |
| backend/src/main/java/com/riccon/rbac/auth/infra/AuthCredentialAdminRepositoryImpl.java | CredentialAdminRepository 实现 |
| backend/src/test/java/com/riccon/rbac/auth/application/SessionInvalidationServiceTest.java | SessionInvalidationApi 实现纯单元测试（会话状态迁移/排除当前会话/提交后清理注册） |
| backend/src/test/java/com/riccon/rbac/auth/application/CredentialAdminServiceTest.java | CredentialAdminApi 实现纯单元测试（策略校验、BCrypt 散列、强制改密、版本递增与物理清除） |
| backend/src/main/java/com/riccon/rbac/dept/api/DeptQueryApi.java | IF-DEPT-05 扩展批量部门名称查询公开接口 |
| backend/src/main/java/com/riccon/rbac/dept/application/DeptQueryService.java | IF-DEPT-05 批量部门名称查询实现 |
| backend/src/test/java/com/riccon/rbac/dept/application/DeptQueryServiceNameLookupTest.java | DeptQueryService 批量名称查询纯单元测试 |
| frontend/src/views/user/** | P03 用户管理页面（列表、详情、新增/编辑、启停、重置密码、删除、完整信息查看） |
| frontend/src/api/user.ts | 用户管理接口调用 |
| frontend/src/stores/user.ts | 用户管理状态管理 |
| frontend/src/router/modules/user.ts | P03 路由模块 |
| frontend/tests/unit/user/** | 用户页面、脱敏展示与表单校验单测 |

## 6. 自测要求

覆盖分页列表脱敏字段且不含密码、部门含下级筛选与停用状态筛选、新增唯一账号/默认启用/审计、重复账号/弱密码/缺部门/停用或不存在角色拒绝、编辑姓名/部门/角色/状态审计、修改登录账号拒绝、停用即时失效会话与禁止登录、初始超级管理员不可停用、启用恢复登录、重置密码会话失效/旧密码失败/新密码强制改密/审计不含密码、删除当前用户与初始超管拒绝、删除普通用户清除并审计删除前值、无权限与数据范围外读写拒绝、初始化幂等与重复初始化数量不变、脱敏展示与完整信息查看成功/失败审计。

- 后端测试使用 Maven Wrapper 执行 `./backend/mvnw -q test` 与 `./backend/mvnw -q verify`，JUnit XML 输出到 `.sdlc/evidence/TASK-USER-01-01-junit.xml`；前端执行 `pnpm --dir frontend test`、`pnpm --dir frontend build`；模块依赖规则由 ArchUnit 测试校验并在本节记录实际执行命令、退出码与报告路径，未执行不得写通过。
- 按 CR-20270102-001 增补内部公开接口自测（遵循 Java 后端编码规范 11.2/11.8）：`role/application`、`auth/application`、`dept/application` 同包单元测试（Mockito 隔离仓储/网关，不启动容器、不连接数据库/Redis）覆盖 IF-ROLE-10/11 数据范围并集（全部/部门/仅本人/自定义/空范围/内置超管）与按归属判定（空归属默认拒绝、停用用户默认空范围）；IF-ROLE-16 角色摘要批量查询、重复角色标识去重后再校验、停用/不存在拒绝与逻辑删除角色不返回；IF-ROLE-17 内置超级管理员角色固定属性（超级管理员/SUPER_ADMIN/启用/数据范围全部/is_builtin=1/说明为空）、属性不匹配/多条内置角色/名称或编码被其他未删除角色占用失败关闭、重复执行不新增不改写、逻辑删除后可按规范重新创建（基于既有 `RoleRepository.findActivePage` 扫描，不新增仓储/Mapper 方法）；IF-AUTH-11 同事务失效状态与排除当前会话逻辑、afterCommit 清理注册；IF-AUTH-12 密码策略校验、BCrypt 散列、强制改密标记、失败计数/锁定清零与版本递增；IF-AUTH-13 凭证物理清除；IF-DEPT-05 批量未删除部门名称查询（含不存在/已删除过滤）；真实事务回滚与 Redis 清理/回滚不清理由 `backend/src/test/java/com/riccon/rbac/user/**` 基于真实 MySQL/Redis Testcontainers 的集成测试验证（不标称单元测试）；模块边界 ArchUnit 与既有全量测试回归通过。

## 7. 依赖与风险

依赖 TASK-ROLE-01-01 的管理角色数据与角色保护规则（其未交付 IF-ROLE-16/17 公开接口，本任务按 CR-20270102-001 与 TD-RBAC-001 v1.8 §7 在扩展写域补齐）；依赖 TASK-ROLE-02-01 的权限校验 IF-ROLE-12 与数据范围 HTTP 能力（其未交付 IF-ROLE-10/11 公开应用接口，本任务按 CR-20270102-001 复用既有领域规则补齐公开接口）；依赖 TASK-DEPT-01-01 的部门树与 IF-DEPT-05/06（本任务按 CR-20270102-001 与 TD §7 扩展 IF-DEPT-05 批量部门名称查询）；依赖 TASK-AUTH-02-01 的安全策略与 IF-AUTH-10 密码复杂度；依赖 TASK-AUTH-01-02 的会话仓储与认证上下文（其未交付 IF-AUTH-11 公开接口，本任务按 CR-20270102-001 补齐，并复用既有 SessionRepository/SessionCleanupService 与 auth_credential 表实现 IF-AUTH-11/12/13）。密码有效期/强制改密界面闭环由 TASK-AUTH-02-02 依赖本任务数据完成回归。

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| 脱敏或完整信息查看越权/审计缺失 | 中/高 | 列表与详情统一脱敏器，完整信息独立权限与先审计后返回，失败返回 100008 | AC-USER-01-20 与 AC-AUDIT-01-16/17/18 回归 |
| 删除用户未彻底清除个人信息或凭证 | 中/高 | 单事务覆盖/清除账号姓名与关联、调用 IF-AUTH-13 清除凭证、标记会话失效，提交后清理 Redis | 删除用户测试核验最小残留与审计快照保留 |
| 初始化重复执行产生重复数据 | 中/高 | `user_init_marker` 唯一标记与幂等创建校验 | 重复初始化测试断言根部门/内置角色/初始账号数量不增加 |
| 内部公开接口补齐跨越 MOD-ROLE/认证模块/MOD-DEPT 写域或破坏既有模块行为 | 中/高 | 按 CR-20270102-001 仅新增公开 `api` 接口/实现与必要最小查询方法，不修改既有 HTTP 契约/表结构；复用现有仓储与清理编排，不访问其他模块表；新增接口配套单元测试并执行 ArchUnit 与既有全量测试回归 | `./backend/mvnw -q test` 与 `./backend/mvnw -q verify` 全绿；ModuleBoundaryArchTest/RoleModuleBoundaryArchTest 通过 |
| 上下文切片与上游版本不一致 | 中/中 | 编码前核对第 3 节校验值，上游变更后执行 docpack refresh 再实现 | docpack verify 零 error 且校验值与上游一致 |
| 测试未绑定 AC 或仅验证桩行为 | 中/高 | 按第 6 节以真实接口/数据库/Redis 或前端组件断言 AC 可观察结果，保留 JUnit/Vitest/Playwright 证据 | 每条 AC 至少一条自动化用例通过且证据可复核 |
| 生成区超出 64KB 预算 | 低/中 | 按 §2 需读章节子节收窄为 PRD §5、MOD §7、FEAT §4/§6、TD §4.2、API §2、DB §2、UIUX §2.3/4.2，保留全部 AC/FR/规则/8 个接口/必需表/页面/10 状态投影，字段脱敏规则保留在 §5 实现约束中；生成区已控制在 64KB（65536 字节）内并在交付说明记录 contextBytesBySource，不删除 AC/FR/规则/接口/页面/状态覆盖 | docpack build/verify 输出 coverage.complete=true、TASK-CONTEXT-INCOMPLETE 与 TASK-SLICE-SET-MATCH 为零，生成区字节数 ≤65536 |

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
| v1.1 | 2026-12-31 | Agent | 响应第三方 L1 评审 bundle-01：统一 Maven Wrapper 命令路径为 ./backend/mvnw；补齐 MOD-USER §9 与 DB-RBAC-001 §8 引用声明 |
| v1.2 | 2027-01-02 | Agent | 响应 CR-20270102-001：扩展 write_scope 至 MOD-ROLE/认证模块/MOD-DEPT 内部公开应用接口补齐路径及同包模块测试路径，补充任务步骤/自测/风险，同步上游引用为当前活动基线（TD-RBAC-001 v1.8、API-RBAC-002 v1.1、DB-RBAC-001 v1.10），并按必需子节收窄 §2 需读章节以控制生成区预算；AC/FR/TC/blocked_by 与业务口径不变，原 v1.1 原样归档 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| TASK-USER-01-01 | v1.1 | 修改 | TASK-USER-01-01 | CR-20270102-001：扩展 write_scope 至 MOD-ROLE/认证模块/MOD-DEPT 内部公开应用接口补齐路径，补充任务步骤/自测与风险；原 v1.1 原样归档，AC/FR/TC/blocked_by 与业务口径沿用 |
