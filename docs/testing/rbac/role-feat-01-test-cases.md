---
template_version: v4.0
version: v1.1
title: 角色管理与权限分配特性测试用例集
特性: FEAT-ROLE-01
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 角色管理与权限分配特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-ROLE-01《角色管理与权限分配特性》v1.0 第 4、6 节、API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3、DB-RBAC-001 v1.9 与《测试规范》。用例编号按 `TC-ROLE-01-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为 JUnit/Playwright 实际测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-ROLE-01-001 | 角色列表分页查询按名称编码状态筛选并返回完整摘要字段 | 接口-正向 | P1 | AC-ROLE-01-01 | 通过 | com.riccon.rbac.role.RoleApiIT#listAndFilterRolesReturnSummaryFieldsAndDetail | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-002 | 新增角色成功默认启用且数据范围为仅本人并分配生效权限项 | 接口-正向 | P0 | AC-ROLE-01-02 | 通过 | com.riccon.rbac.role.RoleApiIT#createRoleDefaultsEnabledSelfScopeAndAssignsMenus | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-003 | 新增角色使用已存在编码被拒绝 | 接口-异常 | P1 | AC-ROLE-01-03 | 通过 | com.riccon.rbac.role.RoleApiIT#createRoleDuplicateCodeRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-004 | 新增角色名称为空或编码为空被拒绝 | 接口-异常 | P1 | AC-ROLE-01-03 | 通过 | com.riccon.rbac.role.RoleApiIT#createRoleBlankNameOrCodeRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-005 | 编辑普通角色名称与说明成功并记录变更前后值 | 接口-正向 | P1 | AC-ROLE-01-04 | 通过 | com.riccon.rbac.role.RoleApiIT#updateRoleNameAndRemarkSucceedsWithAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-006 | 编辑普通角色修改角色编码被拒绝 | 接口-异常 | P1 | AC-ROLE-01-05 | 通过 | com.riccon.rbac.role.RoleApiIT#updateRoleCodeImmutableRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-007 | 编辑内置超级管理员角色被拒绝 | 接口-异常 | P0 | AC-ROLE-01-05 | 通过 | com.riccon.rbac.role.RoleApiIT#updateBuiltinRoleRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-008 | 为角色分配用户管理菜单与新增用户按钮后关联用户无需重登即可访问 | 接口-正向 | P0 | AC-ROLE-01-06 | 通过 | com.riccon.rbac.role.RoleApiIT#assignMenuAndButtonGrantsAccessWithoutRelogin | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-009 | 取消角色新增用户按钮权限后关联用户无需重登访问被拒绝 | 接口-正向 | P0 | AC-ROLE-01-07 | 通过 | com.riccon.rbac.role.RoleApiIT#revokeButtonPermissionDeniesAccessWithoutRelogin | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-010 | 为角色分配停用菜单或停用菜单下的启用按钮被拒绝且原权限不变 | 接口-异常 | P1 | AC-ROLE-01-08 | 通过 | com.riccon.rbac.role.RoleApiIT#assignDisabledMenuOrButtonUnderDisabledMenuRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-011 | 修改内置超级管理员角色权限项被拒绝 | 接口-异常 | P0 | AC-ROLE-01-09 | 通过 | com.riccon.rbac.role.RoleApiIT#modifyBuiltinRoleMenusRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-012 | 角色数据范围设置为自定义部门并选择多部门保存成功 | 接口-正向 | P1 | AC-ROLE-01-10 | 通过 | com.riccon.rbac.role.RoleApiIT#setCustomDataScopeWithTwoDeptsSucceeds | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-013 | 自定义数据范围未选择部门被拒绝 | 接口-异常 | P1 | AC-ROLE-01-11 | 通过 | com.riccon.rbac.role.RoleApiIT#customDataScopeWithoutDeptRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-014 | 自定义数据范围选择不存在部门被拒绝 | 接口-异常 | P1 | AC-ROLE-01-11 | 通过 | com.riccon.rbac.role.RoleApiIT#customDataScopeWithMissingDeptRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-015 | 停用角色后关联用户访问被拒绝且重新启用后恢复 | 接口-正向 | P0 | AC-ROLE-01-12 | 通过 | com.riccon.rbac.role.RoleApiIT#disableRoleRevokesAccessAndEnableRestores | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-016 | 删除存在关联用户的普通角色被拒绝 | 接口-异常 | P1 | AC-ROLE-01-13 | 通过 | com.riccon.rbac.role.RoleApiIT#deleteRoleWithUsersRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-017 | 停用或删除内置超级管理员角色均被拒绝 | 接口-异常 | P0 | AC-ROLE-01-13 | 通过 | com.riccon.rbac.role.RoleApiIT#disableOrDeleteBuiltinRoleRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-018 | 删除无关联用户的普通角色成功并从列表移除 | 接口-正向 | P1 | AC-ROLE-01-14 | 通过 | com.riccon.rbac.role.RoleApiIT#deleteRoleWithoutUsersSucceedsAndAudits | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-019 | 新增或编辑角色使用已存在名称被拒绝 | 接口-异常 | P1 | AC-ROLE-01-15 | 通过 | com.riccon.rbac.role.RoleApiIT#duplicateRoleNameOnCreateOrUpdateRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-020 | 无角色管理权限用户新增分配权限删除角色均被拒绝 | 接口-权限 | P0 | AC-ROLE-01-16 | 通过 | com.riccon.rbac.role.RoleApiIT#roleManagementOperationsForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-021 | API-RBAC-003 文档与 OpenAPI 3.1 契约一致 | 契约-正向 | P0 | AC-ROLE-01-01 | 通过 | com.riccon.rbac.contract.Api003RoleContractTest#openapiMatchesApiDoc | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-022 | 角色数据范围类型非法值被拒绝 | 接口-异常 | P1 | AC-ROLE-01-10 | 通过 | com.riccon.rbac.role.RoleApiIT#updateRoleDataScopeInvalidTypeRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-023 | 非自定义数据范围忽略传入的自定义部门并返回空数组 | 接口-正向 | P1 | AC-ROLE-01-10 | 通过 | com.riccon.rbac.role.RoleApiIT#nonCustomDataScopeIgnoresCustomDeptIds | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-024 | 新增角色同键同参重放返回首次结果且不重复创建角色 | 接口-正向 | P1 | AC-ROLE-01-02 | 通过 | com.riccon.rbac.role.RoleApiIT#createRoleSameKeyReplayReturnsFirstResult | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-025 | 新增角色同键不同参数返回幂等冲突且不创建角色 | 接口-异常 | P1 | AC-ROLE-01-02 | 通过 | com.riccon.rbac.role.RoleApiIT#createRoleSameKeyDifferentPayloadConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-026 | 不同管理员复用同一新增角色幂等键按冲突拒绝且不重放 | 接口-异常 | P1 | AC-ROLE-01-02 | 通过 | com.riccon.rbac.role.RoleApiIT#createRoleCrossUserSameKeyConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-027 | 编辑停用删除角色携带过期版本均返回乐观锁冲突且数据不变 | 接口-边界 | P0 | AC-ROLE-01-04 | 通过 | com.riccon.rbac.role.RoleApiIT#roleWriteStaleVersionConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-028 | 新增角色缺失 Idempotency-Key 返回参数校验错误 | 接口-异常 | P1 | AC-ROLE-01-02 | 通过 | com.riccon.rbac.role.RoleApiIT#createRoleMissingIdempotencyKeyRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-029 | 角色关联用户计数与删除保护经内部接口保持一致 | 集成-正向 | P1 | AC-ROLE-01-13 | 通过 | com.riccon.rbac.role.RoleApiIT#roleUserCountAndDeleteGuardViaInternalUserApi | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-01-030 | API-RBAC-003 全部非豁免写接口幂等重放与冲突矩阵 | 集成-正向 | P0 | AC-ROLE-01-02 | 通过 | com.riccon.rbac.role.RoleApiIT#roleWriteEndpointsIdempotencyMatrix | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-ROLE-01-001 角色列表分页查询按名称编码状态筛选并返回完整摘要字段

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-01 |
| 前置条件 | 存在多个角色：角色“审计管理员”编码 AUDITOR、角色“运营”编码 OPERATOR；操作者具备 sys:role:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/roles?pageNum=1&pageSize=20；2) 调用 GET /v1/roles?roleName=审计管理员；3) 调用 GET /v1/roles?roleCode=AUDITOR；4) 调用 GET /v1/roles?enableStatus=ENABLED；5) 调用 GET /v1/roles/{审计管理员角色标识}。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.total 等于未删除角色总数、data.list 每项含 roleName、roleCode、enableStatus、dataScopeType、customDeptIds、remark、isBuiltin、userCount、version；2) 按 roleName=审计管理员筛选仅返回该角色记录；3) 按 roleCode=AUDITOR 筛选仅返回 AUDITOR；4) 按 enableStatus=ENABLED 筛选仅返回启用角色；5) 详情返回相同字段及 permissionItems 数组。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-01；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-002 新增角色成功默认启用且数据范围为仅本人并分配生效权限项

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-02 |
| 前置条件 | 管理员具备 sys:role:create 与 sys:role:list 权限；存在生效菜单 M1 与生效按钮 B1；角色名称“测试角色”与编码 TEST_ROLE_002 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/roles，提交 roleName=测试角色、roleCode=TEST_ROLE_002、menuIds=[M1,B1]；2) 调用 GET /v1/roles/{新建角色标识}；3) 查询操作审计 operationType=CREATE targetId 为新建角色标识。 |
| 预期结果 | 1) 创建返回 HTTP 200、code=0、data.roleId 非空、data.version=0；2) 详情 enableStatus=ENABLED、dataScopeType=SELF、customDeptIds=[]、permissionItems 包含 M1 与 B1、userCount=0；3) 审计新增 1 条 moduleType=ROLE、operationType=CREATE、targetType=ROLE、resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-02；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-003 新增角色使用已存在编码被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-03 |
| 前置条件 | 已存在角色编码 AUDITOR；管理员具备 sys:role:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/roles，提交 roleName=新角色、roleCode=AUDITOR；2) 查询角色列表确认数量。 |
| 预期结果 | 1) 返回 HTTP 409、code=130002、message=角色编码已存在、data=null；2) 角色总数不增加，AUDITOR 原记录不变。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-03；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-004 新增角色名称为空或编码为空被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-03 |
| 前置条件 | 管理员具备 sys:role:create 权限；roleName 为空白的角色名与空编码角色均不存在。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/roles，提交 roleName 为空字符串、roleCode=BLANK_NAME；2) 另取新键调用 POST /v1/roles，提交 roleName=空白编码角色、roleCode 为空字符串；3) 查询角色列表。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 400、code=130013、message=角色名称必填、data=null；2) 步骤 2 返回 HTTP 400、code=130014、message=角色编码必填、data=null；3) 两个角色均未创建。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-03；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-005 编辑普通角色名称与说明成功并记录变更前后值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-04 |
| 前置条件 | 存在普通角色 R（名称运营、说明旧说明、version=v）；操作者具备 sys:role:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}，提交 roleName=运营管理员、remark=新说明、roleCode=原编码、version=v；2) 调用 GET /v1/roles/{R 标识}；3) 查询操作审计 operationType=UPDATE targetId=R 标识。 |
| 预期结果 | 1) 编辑返回 HTTP 200、code=0、data.roleId=R 标识、data.version=v+1；2) 详情 roleName=运营管理员、remark=新说明、roleCode 不变；3) 操作审计新增 resultStatus=SUCCESS、changeBefore 含运营与旧说明、changeAfter 含运营管理员与新说明的记录。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-04；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-006 编辑普通角色修改角色编码被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-05 |
| 前置条件 | 存在普通角色 R（roleCode=OPERATOR、version=v）；操作者具备 sys:role:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}，提交 roleName=运营、roleCode=OPERATOR_NEW、remark=原说明、version=v；2) 调用 GET /v1/roles/{R 标识}。 |
| 预期结果 | 1) 返回 HTTP 400、code=130003、message=角色编码不可修改、data=null；2) 详情 roleCode 仍为 OPERATOR，version 保持 v。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-05；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-007 编辑内置超级管理员角色被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-05 |
| 前置条件 | 存在内置超级管理员角色 B（isBuiltin=true、version=v）；操作者具备 sys:role:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{B 标识}，提交 roleName=已修改内置角色、roleCode=原编码、remark=尝试编辑、version=v；2) 调用 GET /v1/roles/{B 标识}。 |
| 预期结果 | 1) 返回 HTTP 409、code=130004、message=内置角色不可修改、data=null；2) 内置角色名称、编码、说明与 version=v 均保持不变。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-05；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-008 为角色分配用户管理菜单与新增用户按钮后关联用户无需重登即可访问

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-06 |
| 前置条件 | 存在普通角色 R 与关联用户 zhangsan；zhangsan 已登录持有 token 且当前无新增用户权限；存在生效用户管理菜单 M 与新增用户按钮 B；操作者具备 sys:role:assign-permissions 权限；R version=v。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/menus，提交 menuIds=[M,B]、version=v；2) 使用 zhangsan 原 token 携带新 Idempotency-Key 调用 POST /v1/users 提交合法新增用户请求；3) 查询操作审计 operationType=ASSIGN_PERMISSION targetId=R 标识。 |
| 预期结果 | 1) 分配返回 HTTP 200、code=0、data.roleId=R 标识、data.version=v+1；2) zhangsan 原 token 调用 POST /v1/users 返回 HTTP 200、code=0，用户创建成功；3) 审计新增 moduleType=ROLE、operationType=ASSIGN_PERMISSION、resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-06；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-009 取消角色新增用户按钮权限后关联用户无需重登访问被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-07 |
| 前置条件 | 存在普通角色 R，已分配新增用户按钮 B 且有关联用户 zhangsan；zhangsan 已登录持有 token 且当前可访问 POST /v1/users；R version=v。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/menus，提交 menuIds=[保留的其他必需权限不含 B]、version=v；2) 使用 zhangsan 原 token 携带新 Idempotency-Key 调用 POST /v1/users 提交合法新增用户请求；3) 查询用户是否创建。 |
| 预期结果 | 1) 取消返回 HTTP 200、code=0、data.version=v+1；2) zhangsan 原 token 调用 POST /v1/users 返回 HTTP 403、code=100003、message=无操作权限、data=null；3) 目标用户未创建。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-07；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-010 为角色分配停用菜单或停用菜单下的启用按钮被拒绝且原权限不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-08 |
| 前置条件 | 存在普通角色 R 当前已分配菜单 M0（version=v）；存在停用菜单 M_DIS；存在停用菜单 M_DIS 下级且自身状态启用的按钮 B_EN；操作者具备 sys:role:assign-permissions 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/menus，提交 menuIds=[M0,M_DIS]、version=v；2) 另取新键提交 menuIds=[M0,B_EN]、version=v；3) 调用 GET /v1/roles/{R 标识}。 |
| 预期结果 | 1) 两次请求均返回 HTTP 400、code=130009、message=仅可分配生效状态的权限项、data=null；2) 角色详情 permissionItems 仍仅包含 M0，version 保持 v。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-08；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-011 修改内置超级管理员角色权限项被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-09 |
| 前置条件 | 存在内置超级管理员角色 B（version=v），存在生效菜单 M；操作者具备 sys:role:assign-permissions 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{B 标识}/menus，提交 menuIds=[M]、version=v；2) 另取新键提交 menuIds=[]、version=v；3) 查询 B 权限项数量。 |
| 预期结果 | 1) 两次请求均返回 HTTP 409、code=130007、message=内置角色不可修改其权限项、data=null；2) B 的权限项与 version 保持原值。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-09；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-012 角色数据范围设置为自定义部门并选择多部门保存成功

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-10 |
| 前置条件 | 存在普通角色 R（version=v）与部门 A、部门 B；操作者具备 sys:role:data-scope 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/data-scope，提交 dataScopeType=CUSTOM、customDeptIds=[A,B]、version=v；2) 调用 GET /v1/roles/{R 标识}。 |
| 预期结果 | 1) 保存返回 HTTP 200、code=0、data.dataScopeType=CUSTOM、data.customDeptIds=[A,B]、data.version=v+1；2) 详情 dataScopeType=CUSTOM、customDeptIds 包含 A 与 B 且无重复，version=v+1。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-10；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-013 自定义数据范围未选择部门被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-11 |
| 前置条件 | 存在普通角色 R（version=v）；操作者具备 sys:role:data-scope 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/data-scope，提交 dataScopeType=CUSTOM、customDeptIds=[]、version=v；2) 调用 GET /v1/roles/{R 标识}。 |
| 预期结果 | 1) 返回 HTTP 400、code=130010、message=自定义数据范围至少选择一个部门、data=null；2) 详情 dataScopeType 与 customDeptIds 保持原值，version 保持 v。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-11；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-014 自定义数据范围选择不存在部门被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-11 |
| 前置条件 | 存在普通角色 R（version=v）；部门 999999 不存在；操作者具备 sys:role:data-scope 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/data-scope，提交 dataScopeType=CUSTOM、customDeptIds=[999999]、version=v；2) 调用 GET /v1/roles/{R 标识}。 |
| 预期结果 | 1) 返回 HTTP 400、code=130011、message=自定义数据范围部门不存在、data=null；2) 详情数据范围保持原值，version 保持 v。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-11；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-015 停用角色后关联用户访问被拒绝且重新启用后恢复

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-12 |
| 前置条件 | 存在启用角色 R（version=v）并授予关联用户 zhangsan 菜单权限 M 与按钮权限 B；zhangsan 已登录持有 token 且可访问受保护操作 POST /v1/users；操作者具备 sys:role:status 权限；M、B 为生效权限项。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/status，提交 enableStatus=DISABLED、version=v；2) 使用 zhangsan 原 token 调用 POST /v1/users（使用合法数据与新 Idempotency-Key）；3) 另取新键调用 PUT /v1/roles/{R 标识}/status，提交 enableStatus=ENABLED、version=v+1；4) 使用 zhangsan 原 token 再次调用 POST /v1/users；5) 核对步骤 2 未创建用户、步骤 4 创建成功。 |
| 预期结果 | 1) 停用返回 HTTP 200、code=0、data.enableStatus=DISABLED、data.version=v+1；2) 停用后 zhangsan 原 token 调用 POST /v1/users 返回 HTTP 403、code=100003、message=无操作权限，用户未创建；3) 重新启用返回 HTTP 200、code=0、data.enableStatus=ENABLED、data.version=v+2；4) zhangsan 原 token 再次调用 POST /v1/users 返回 HTTP 200、code=0，用户创建成功。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-12；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-016 删除存在关联用户的普通角色被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-13 |
| 前置条件 | 存在关联至少 1 个用户的普通角色 R（version=v）；操作者具备 sys:role:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/roles/{R 标识}；2) 调用 GET /v1/roles/{R 标识}。 |
| 预期结果 | 1) 返回 HTTP 409、code=130008、message=角色存在关联用户，不可删除、data=null；2) 角色详情仍返回 R，userCount 大于等于 1。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-13；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-017 停用或删除内置超级管理员角色均被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-13 |
| 前置条件 | 存在内置超级管理员角色 B（enableStatus=ENABLED、version=v）；操作者具备 sys:role:status 与 sys:role:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{B 标识}/status，提交 enableStatus=DISABLED、version=v；2) 另取新键与 version=v 调用 DELETE /v1/roles/{B 标识}；3) 调用 GET /v1/roles/{B 标识}。 |
| 预期结果 | 1) 停用返回 HTTP 409、code=130005、message=内置角色不可停用、data=null；2) 删除返回 HTTP 409、code=130006、message=内置角色不可删除、data=null；3) B 仍存在且 enableStatus=ENABLED、version=v。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-13；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-018 删除无关联用户的普通角色成功并从列表移除

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-14 |
| 前置条件 | 存在无关联用户的普通角色 R（version=v）；操作者具备 sys:role:delete 与 sys:role:list 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/roles/{R 标识}；2) 调用 GET /v1/roles?pageSize=200；3) 查询操作审计 operationType=DELETE targetId=R 标识。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、message=success、data=null；2) 列表不再包含 R；3) 审计新增 moduleType=ROLE、operationType=DELETE、targetType=ROLE、targetId=R 标识、resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-14；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-019 新增或编辑角色使用已存在名称被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-15 |
| 前置条件 | 已存在角色“审计管理员”与普通角色 R（当前名称运营、version=v）；操作者具备 sys:role:create 与 sys:role:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/roles，提交 roleName=审计管理员、roleCode=NEW_AUDITOR；2) 另取新键调用 PUT /v1/roles/{R 标识}，提交 roleName=审计管理员、roleCode=原编码、remark=原说明、version=v；3) 查询角色列表。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 409、code=130001、message=角色名称已存在、data=null，新角色未创建；2) 步骤 2 返回 HTTP 409、code=130001、message=角色名称已存在、data=null；3) R 的 roleName 仍为运营，version 保持 v。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-15；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-020 无角色管理权限用户新增分配权限删除角色均被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-16 |
| 前置条件 | 普通用户 lisi 已登录但不具备 sys:role:create、sys:role:assign-permissions、sys:role:delete 权限；存在普通角色 R（version=v）与生效菜单 M。 |
| 操作步骤 | 1) lisi 携带新 Idempotency-Key 调用 POST /v1/roles 提交合法角色创建请求；2) 携带新键调用 PUT /v1/roles/{R 标识}/menus 提交 menuIds=[M]、version=v；3) 携带新键与 version=v 调用 DELETE /v1/roles/{R 标识}；4) 查询角色总数与 R 详情。 |
| 预期结果 | 1) 步骤 1 至 3 均返回 HTTP 403、code=100003、message=无操作权限、data=null；2) 角色总数不变，R 的名称、权限项与 version=v 均不变。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-16；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-021 API-RBAC-003 文档与 OpenAPI 3.1 契约一致

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 契约-正向；契约测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-01 |
| 前置条件 | API-RBAC-003 v1.0 文档与 rbac-api-003-role.openapi.yaml 位于同一设计目录且可解析。 |
| 操作步骤 | 1) 读取 API-RBAC-003 §1 接口总览、权限表、内部接口表、§2.2/2.3 定义；2) 解析 OpenAPI 3.1 文件；3) 比对 13 个 HTTP 接口 path/method/operationId、数据范围算法字段、请求体/响应 schema、错误码枚举与安全要求；4) 按 OpenAPI required/type/enum/长度约束对每个接口的参数规则生成负向用例并调用运行服务；5) 对每个受保护接口分别以无 token 与无权限 token 调用。 |
| 预期结果 | 1) OpenAPI 解析通过且 openapi=3.1.0；2) 13 个公开 HTTP 接口 path+method+operationId 与文档一致，内部接口 IF-ROLE-14 至 IF-ROLE-17 不出现在 paths；3) RoleDetail/CurrentPermissions/CurrentDataScope/DataScopeCheckResult/CurrentMenus 字段、枚举与错误码枚举 130001 至 130014 与文档一致；4) 非豁免写接口要求 Idempotency-Key；编辑、权限分配、数据范围、启停、删除接口按文档及 OpenAPI 要求 version（POST /v1/roles 新建请求体无 version 字段，成功响应对应 version=0），当前用户权限/数据范围/菜单接口仅要求 bearerAuth；5) 每条参数约束违反用例返回 HTTP 400 与 code=100001（业务枚举/范围错误按文档登记业务码），无 token 返回 401/100002，无权限 token 返回 403/100003 且 data=null。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-01；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-022 角色数据范围类型非法值被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-10 |
| 前置条件 | 存在普通角色 R（version=v）；操作者具备 sys:role:data-scope 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/data-scope，提交 dataScopeType=GLOBAL、customDeptIds=[]、version=v；2) 调用 GET /v1/roles/{R 标识}。 |
| 预期结果 | 1) 返回 HTTP 400、code=130012、message=数据范围类型不合法、data=null；2) 角色数据范围与 version=v 保持原值。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-10；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-023 非自定义数据范围忽略传入的自定义部门并返回空数组

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-10 |
| 前置条件 | 存在普通角色 R（version=v）与部门 A；操作者具备 sys:role:data-scope 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/data-scope，提交 dataScopeType=DEPT、customDeptIds=[A]、version=v；2) 调用 GET /v1/roles/{R 标识}；3) 查询 role_data_scope_dept 中 R 的记录数。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.dataScopeType=DEPT、data.customDeptIds=[]、data.version=v+1；2) 角色详情 dataScopeType=DEPT、customDeptIds=[]；3) role_data_scope_dept 中 R 的记录数=0。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-10；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-024 新增角色同键同参重放返回首次结果且不重复创建角色

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-02 |
| 前置条件 | 管理员具备 sys:role:create 权限；角色名称测试角色024 与编码 TEST_ROLE_024 未被占用；已用 Idempotency-Key=IDEM-ROLE-024 创建成功。 |
| 操作步骤 | 1) 使用相同 Idempotency-Key=IDEM-ROLE-024 与相同请求体再次调用 POST /v1/roles；2) 查询角色列表中 TEST_ROLE_024 数量与 CREATE 审计数量。 |
| 预期结果 | 1) 返回 HTTP 200、code=0，data.roleId 与 data.version=0 与首次相同，响应头 Idempotent-Replay=true；2) 角色 TEST_ROLE_024 仅 1 条，CREATE 审计仅 1 条。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-02；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-025 新增角色同键不同参数返回幂等冲突且不创建角色

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-02 |
| 前置条件 | 角色编码 TEST_ROLE_025 已通过 Idempotency-Key=IDEM-ROLE-025 创建成功；管理员具备 sys:role:create 权限。 |
| 操作步骤 | 1) 使用 Idempotency-Key=IDEM-ROLE-025 再次调用 POST /v1/roles，roleCode 保持 TEST_ROLE_025 但 roleName 改为另一名称；2) 查询角色列表。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，响应头不含 Idempotent-Replay=true；2) TEST_ROLE_025 仅 1 条且名称保持首次创建值。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-02；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-026 不同管理员复用同一新增角色幂等键按冲突拒绝且不重放

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-02 |
| 前置条件 | 管理员 admin1 与 admin2 均具备 sys:role:create 权限；admin1 已用 Idempotency-Key=IDEM-ROLE-026 创建 TEST_ROLE_026 成功。 |
| 操作步骤 | 1) admin2 使用 Idempotency-Key=IDEM-ROLE-026 调用 POST /v1/roles 提交合法新角色 TEST_ROLE_026B；2) 查询角色列表。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，不重放 admin1 的 roleId；2) TEST_ROLE_026B 未创建。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-02；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-027 编辑停用删除角色携带过期版本均返回乐观锁冲突且数据不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-04 |
| 前置条件 | 存在无关联用户的普通角色 R（version=3，enableStatus=ENABLED）；管理员具备 sys:role:update、sys:role:status、sys:role:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识} 提交合法名称与 version=2；2) 携带新键调用 PUT /v1/roles/{R 标识}/status 提交 DISABLED、version=2；3) 携带新键与 version=2 调用 DELETE /v1/roles/{R 标识}；4) 调用 GET /v1/roles/{R 标识}。 |
| 预期结果 | 1) 三次请求均返回 HTTP 409、code=100005、message=资源状态冲突、data=null；2) 角色详情仍为 version=3、ENABLED，名称与存在状态不变。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-04；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-028 新增角色缺失 Idempotency-Key 返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-02 |
| 前置条件 | 管理员具备 sys:role:create 权限；角色编码 TEST_ROLE_028 未被占用。 |
| 操作步骤 | 1) 不携带 Idempotency-Key 调用 POST /v1/roles 提交合法新增角色请求；2) 查询该角色是否存在。 |
| 预期结果 | 1) 返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 角色未创建。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-02；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-029 角色关联用户计数与删除保护经内部接口保持一致

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-01-13 |
| 前置条件 | 存在普通角色 R 与关联用户 U；管理员具备 sys:role:list、sys:role:delete 权限；测试夹具记录 user_role 关联关系。 |
| 操作步骤 | 1) 调用 GET /v1/roles/{R 标识} 读取 userCount；2) 携带新 Idempotency-Key 与 R 当前 version 调用 DELETE /v1/roles/{R 标识}；3) 调用 GET /v1/roles/{R 标识}。 |
| 预期结果 | 1) 详情返回 HTTP 200、code=0、data.userCount=1；2) 删除返回 HTTP 409、code=130008、message=角色存在关联用户，不可删除、data=null；3) 角色仍存在且 userCount=1。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-13；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

### TC-ROLE-01-030 API-RBAC-003 全部非豁免写接口幂等重放与冲突矩阵

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-01-02 |
| 前置条件 | 管理员与另一不同认证用户均具备角色管理全部权限；为 POST /v1/roles、PUT /v1/roles/{roleId}、PUT /v1/roles/{roleId}/menus、PUT /v1/roles/{roleId}/data-scope、PUT /v1/roles/{roleId}/status、DELETE /v1/roles/{roleId} 分别准备独立幂等键与独立角色数据。 |
| 操作步骤 | 1) 对 6 个非豁免写接口分别以同键同参首次调用并记录响应；2) 对每个接口用相同键与相同请求体再次调用；3) 对每个接口使用相同键但改变业务字段（roleName/menuIds/dataScopeType/enableStatus/version 等）调用；4) 由另一认证用户复用每个接口的同一键调用；5) 核对角色、权限项、数据范围与审计无额外副作用。 |
| 预期结果 | 1) 步骤 2 的 6 个接口均返回与首次相同状态码与响应体且响应头 Idempotent-Replay=true；2) 步骤 3 与步骤 4 的每次调用均返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，且不重放首次响应；3) 每个接口实际角色变更与成功审计仅发生 1 次，无重复角色或重复授权。 |
| 依据 | FEAT-ROLE-01 §6 AC-ROLE-01-02；API-RBAC-003 v1.0 §2.3 API-RBAC-003-01 至 API-RBAC-003-08；TD-RBAC-001 v1.7 §4.5、§5.2；DB-RBAC-001 v1.9 §3 |

## 3. 设计方法记录

- 等价类划分：正向类 10 条（TC-ROLE-01-001、TC-ROLE-01-002、TC-ROLE-01-005、TC-ROLE-01-008、TC-ROLE-01-009、TC-ROLE-01-012、TC-ROLE-01-015、TC-ROLE-01-018、TC-ROLE-01-023、TC-ROLE-01-024）；异常类 15 条（TC-ROLE-01-003、TC-ROLE-01-004、TC-ROLE-01-006、TC-ROLE-01-007、TC-ROLE-01-010、TC-ROLE-01-011、TC-ROLE-01-013、TC-ROLE-01-014、TC-ROLE-01-016、TC-ROLE-01-017、TC-ROLE-01-019、TC-ROLE-01-022、TC-ROLE-01-025、TC-ROLE-01-026、TC-ROLE-01-028）；权限类 1 条（TC-ROLE-01-020）；边界类 1 条（TC-ROLE-01-027）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-ROLE-01-027（编辑停用删除角色携带过期版本均返回乐观锁冲突且数据不变）。
- 状态迁移分析：TC-ROLE-01-002（新增角色成功默认启用且数据范围为仅本人并分配生效权限项）；TC-ROLE-01-009（取消角色新增用户按钮权限后关联用户无需重登访问被拒绝）；TC-ROLE-01-010（为角色分配停用菜单或停用菜单下的启用按钮被拒绝且原权限不变）；TC-ROLE-01-015（停用角色后关联用户访问被拒绝且重新启用后恢复）；TC-ROLE-01-016（删除存在关联用户的普通角色被拒绝）；TC-ROLE-01-017（停用或删除内置超级管理员角色均被拒绝）；TC-ROLE-01-018（删除无关联用户的普通角色成功并从列表移除）；TC-ROLE-01-020（无角色管理权限用户新增分配权限删除角色均被拒绝）；TC-ROLE-01-027（编辑停用删除角色携带过期版本均返回乐观锁冲突且数据不变）；TC-ROLE-01-029（角色关联用户计数与删除保护经内部接口保持一致）。
- 条件组合分析：TC-ROLE-01-001（角色列表分页查询按名称编码状态筛选并返回完整摘要字段）；TC-ROLE-01-012（角色数据范围设置为自定义部门并选择多部门保存成功）；TC-ROLE-01-013（自定义数据范围未选择部门被拒绝）；TC-ROLE-01-014（自定义数据范围选择不存在部门被拒绝）；TC-ROLE-01-022（角色数据范围类型非法值被拒绝）；TC-ROLE-01-023（非自定义数据范围忽略传入的自定义部门并返回空数组）；TC-ROLE-01-024（新增角色同键同参重放返回首次结果且不重复创建角色）。
- 异常注入与失败路径：本特性未设计下游依赖故障注入用例；异常/约束拒绝用例 15 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 30 条用例，分布为接口测试 27 条、契约测试 1 条、集成测试 2 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit/Playwright 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-ROLE-01 | 16 | 16 | 30 | 11 | 19 | 13 | 1 | 15 | 1 |

覆盖结论：FEAT-ROLE-01 的 16 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 30 条用例全部通过（30/30，失败 0、阻塞 0、未执行 0），P0 11 条、P1 19 条全部通过。

**执行统计：** 用例总数 30，已执行 30，通过 30，失败 0，阻塞 0，未执行 0，通过率 100%；P0 11 条通过 11，P1 19 条通过 19。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0.md`。

## 5. 未覆盖项

- 本特性 16 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-ROLE-01 的 16 条 AC 与 30 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：30 条用例结果全部改为「通过」并回填真实 JUnit/E2E/axe 证据路径与执行统计（30/30 通过，失败 0、阻塞 0、未执行 0） |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
