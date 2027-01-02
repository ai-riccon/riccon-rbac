---
template_version: v4.0
version: v1.1
title: 用户管理特性测试用例集
特性: FEAT-USER-01
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 用户管理特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-USER-01《用户管理特性》v1.0 第 4、6 节、API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3、DB-RBAC-001 v1.10 与《测试规范》。用例编号按 `TC-USER-01-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为实际 JUnit 测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-USER-01-001 | 具备用户管理权限且数据范围为全部的管理员查询用户列表返回脱敏分页数据 | 接口-正向 | P0 | AC-USER-01-01 | 通过 | com.riccon.rbac.user.UserApiIT#listUsersReturnsMaskedPagedUsersWithoutPassword | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-002 | 按根部门筛选返回根部门及全部下级用户且停用状态筛选仅返回停用用户 | 接口-正向 | P0 | AC-USER-01-02 | 通过 | com.riccon.rbac.user.UserApiIT#deptFilterIncludesDescendantsAndStatusFilterIsExact | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-003 | 新增用户成功默认启用并记录脱敏审计 | 接口-正向 | P0 | AC-USER-01-03 | 通过 | com.riccon.rbac.user.UserApiIT#createUserSucceedsEnabledAndAuditsWithoutPassword | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-004 | 新增用户使用已存在登录账号被拒绝 | 接口-异常 | P1 | AC-USER-01-04 | 通过 | com.riccon.rbac.user.UserApiIT#createUserDuplicateLoginAccountRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-005 | 新增用户初始密码不满足安全策略被拒绝 | 接口-异常 | P1 | AC-USER-01-05 | 通过 | com.riccon.rbac.user.UserApiIT#createUserWeakInitialPasswordRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-006 | 新增用户未选择归属部门被拒绝 | 接口-异常 | P0 | AC-USER-01-06 | 通过 | com.riccon.rbac.user.UserApiIT#createUserWithoutDepartmentRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-007 | 新增用户分配停用角色被拒绝 | 接口-异常 | P1 | AC-USER-01-07 | 通过 | com.riccon.rbac.user.UserApiIT#createUserWithDisabledRoleRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-008 | 编辑用户分配不存在角色被拒绝 | 接口-异常 | P1 | AC-USER-01-07 | 通过 | com.riccon.rbac.user.UserApiIT#updateUserWithMissingRoleRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-009 | 编辑用户姓名部门角色状态成功并记录变更前后值 | 接口-正向 | P0 | AC-USER-01-08 | 通过 | com.riccon.rbac.user.UserApiIT#updateUserSucceedsAndAuditsBeforeAfter | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-010 | 编辑用户修改登录账号被拒绝 | 接口-异常 | P1 | AC-USER-01-09 | 通过 | com.riccon.rbac.user.UserApiIT#updateUserLoginAccountImmutableRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-011 | 停用启用用户后其全部在线会话立即失效且后续登录被拒绝 | 接口-正向 | P0 | AC-USER-01-10 | 通过 | com.riccon.rbac.user.UserApiIT#disableUserInvalidatesSessionsAndBlocksLogin | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-012 | 停用初始超级管理员账号被拒绝 | 接口-异常 | P0 | AC-USER-01-11 | 通过 | com.riccon.rbac.user.UserApiIT#disableInitialAdminRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-013 | 启用停用用户后其使用匹配密码与有效验证码登录成功 | 接口-正向 | P1 | AC-USER-01-12 | 通过 | com.riccon.rbac.user.UserApiIT#enableDisabledUserAllowsLogin | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-014 | 管理员重置用户密码成功后旧密码失效临时密码登录须改密 | 接口-正向 | P0 | AC-USER-01-13 | 通过 | com.riccon.rbac.user.UserApiIT#resetUserPasswordInvalidatesSessionsAndForcesChange | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-015 | 管理员重置用户密码为不合规临时密码被拒绝且原密码仍可用 | 接口-异常 | P1 | AC-USER-01-14 | 通过 | com.riccon.rbac.user.UserApiIT#resetUserPasswordWeakValueRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-016 | 删除普通用户成功使其会话失效并从列表移除且审计记录删除前值 | 接口-正向 | P0 | AC-USER-01-15 | 通过 | com.riccon.rbac.user.UserApiIT#deleteUserInvalidatesSessionAndAuditsBeforeValue | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-017 | 管理员删除当前登录用户被拒绝 | 接口-异常 | P1 | AC-USER-01-16 | 通过 | com.riccon.rbac.user.UserApiIT#deleteCurrentLoginUserRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-018 | 管理员删除初始超级管理员账号被拒绝 | 接口-异常 | P1 | AC-USER-01-16 | 通过 | com.riccon.rbac.user.UserApiIT#deleteInitialAdminRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-019 | 无用户管理权限用户执行查询新增删除均被拒绝且数据不变 | 接口-权限 | P0 | AC-USER-01-17 | 通过 | com.riccon.rbac.user.UserApiIT#userOperationsForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-020 | 数据范围为本部门的管理员查询不到其他部门用户且查看其详情被拒绝 | 接口-权限 | P0 | AC-USER-01-18 | 通过 | com.riccon.rbac.user.UserApiIT#deptScopedAdminCannotListOrViewOtherDeptUser | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-021 | 数据范围为本部门的管理员按标识编辑停用重置密码删除其他部门用户均被拒绝 | 接口-权限 | P0 | AC-USER-01-18 | 通过 | com.riccon.rbac.user.UserApiIT#deptScopedAdminWriteOperationsOnOtherDeptUserForbidden | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-022 | 数据范围为本部门的管理员新增其他部门归属用户被拒绝 | 接口-权限 | P1 | AC-USER-01-18 | 通过 | com.riccon.rbac.user.UserApiIT#deptScopedAdminCannotCreateUserInOtherDept | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-023 | 全新环境初始化生成唯一根部门内置角色与初始管理员且重复执行不增量 | 接口-正向 | P0 | AC-USER-01-19 | 通过 | com.riccon.rbac.user.UserApiIT#initializationCreatesSingletonsAndIsIdempotent | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-024 | 按账号与姓名包含筛选命中用户且列表详情默认脱敏展示 | 接口-正向 | P0 | AC-USER-01-20 | 通过 | com.riccon.rbac.user.UserApiIT#filterByAccountAndNameReturnsMaskedUserDetail | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-025 | 具备敏感数据查看权限的管理员查看用户完整信息成功并记录操作审计 | 接口-权限 | P0 | AC-USER-01-20 | 通过 | com.riccon.rbac.user.UserApiIT#sensitiveDataAdminViewsFullInfoAndAuditSuccess | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-026 | 无敏感数据查看权限的管理员查看用户完整信息被拒绝并记录失败审计 | 接口-权限 | P0 | AC-USER-01-20 | 通过 | com.riccon.rbac.user.UserApiIT#adminWithoutSensitivePermissionFullInfoForbiddenAndAuditFailure | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-027 | API-RBAC-002 文档与 OpenAPI 3.1 契约一致 | 契约-正向 | P0 | AC-USER-01-03 | 通过 | com.riccon.rbac.contract.Api002UserContractTest#openapiMatchesApiDoc | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-028 | 新增用户同键同参重放返回首次结果且不重复创建用户与审计 | 接口-正向 | P0 | AC-USER-01-03 | 通过 | com.riccon.rbac.user.UserApiIT#createUserSameKeyReplayReturnsFirstResult | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-029 | 新增用户同键不同姓名返回幂等冲突且不创建第二个用户 | 接口-异常 | P1 | AC-USER-01-03 | 通过 | com.riccon.rbac.user.UserApiIT#createUserSameKeyDifferentPayloadConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-030 | 不同管理员复用同一新增用户幂等键按冲突拒绝且不重放 | 接口-异常 | P1 | AC-USER-01-03 | 通过 | com.riccon.rbac.user.UserApiIT#createUserCrossUserSameKeyConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-031 | 新增用户缺失 Idempotency-Key 返回参数校验错误 | 接口-异常 | P1 | AC-USER-01-03 | 通过 | com.riccon.rbac.user.UserApiIT#createUserMissingIdempotencyKeyRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-032 | 编辑停用删除用户携带过期版本均返回乐观锁冲突且数据不变 | 接口-边界 | P0 | AC-USER-01-08 | 通过 | com.riccon.rbac.user.UserApiIT#userWriteStaleVersionConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-033 | 新增用户角色标识超过 1000 个返回参数校验错误 | 接口-边界 | P1 | AC-USER-01-03 | 通过 | com.riccon.rbac.user.UserApiIT#createUserRoleIdsOverLimitRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-034 | 查看用户完整信息时审计写入失败按失败关闭且不返回敏感数据 | 集成-异常 | P0 | AC-USER-01-20 | 通过 | com.riccon.rbac.user.UserApiIT#fullInfoAuditWriteFailureReturns100008WithoutData | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-035 | 删除用户事务失败时用户凭证角色会话整体回滚 | 集成-异常 | P0 | AC-USER-01-15 | 通过 | com.riccon.rbac.user.UserApiIT#deleteUserTransactionRollbackOnCredentialPurgeFailure | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-036 | Flyway 在全新库执行迁移生成 17 张业务表且重复迁移无待执行脚本 | 集成-正向 | P0 | AC-USER-01-19 | 通过 | com.riccon.rbac.user.UserApiIT#flywayMigrateFreshDatabaseCreatesAllBusinessTablesIdempotently | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-037 | 用户创建与删除通过内部接口完成凭证写入清除及会话失效协作 | 集成-正向 | P1 | AC-USER-01-15 | 通过 | com.riccon.rbac.user.UserApiIT#userCredentialCollaborationWithAuthAndAuditInternalApis | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-USER-01-038 | API-RBAC-002 全部非豁免写接口幂等重放与冲突矩阵 | 集成-正向 | P0 | AC-USER-01-03 | 通过 | com.riccon.rbac.user.UserApiIT#userWriteEndpointsIdempotencyMatrix | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-USER-01-001 具备用户管理权限且数据范围为全部的管理员查询用户列表返回脱敏分页数据

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-01 |
| 前置条件 | 存在多个用户，其中用户 zhangsan 姓名张三；管理员 admin 具备 sys:user:list 权限且数据范围为 ALL。 |
| 操作步骤 | 1) admin 调用 GET /v1/users?pageNum=1&pageSize=20；2) 核对 data.total、data.list 项字段与顺序。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.total 等于启用与停用用户总数、data.list 为数组；2) 每项包含 userId、loginAccount、realName、deptId、deptName、roles、enableStatus、isInitialAdmin、version、createTime、updateTime；3) zhangsan 项 loginAccount=z***n、realName=张*；4) 响应对象与列表项均不含 password、passwordHash、salt 字段。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-01；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-002 按根部门筛选返回根部门及全部下级用户且停用状态筛选仅返回停用用户

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-02 |
| 前置条件 | 根部门 R 下有子部门 C1、C2；用户 U1 归属 R 且启用、U2 归属 C1 且启用、U3 归属 C2 且停用；操作者数据范围为 ALL 且具备 sys:user:list。 |
| 操作步骤 | 1) 调用 GET /v1/users?deptId=R&pageSize=200；2) 调用 GET /v1/users?enableStatus=DISABLED&pageSize=200；3) 分别核对返回项的 userId 集合及 loginAccount、realName 脱敏值。 |
| 预期结果 | 1) 按 deptId=R 查询返回 HTTP 200、code=0，data.list 同时包含 U1、U2、U3 的脱敏项，不包含其他部门用户；2) 按 enableStatus=DISABLED 查询返回 HTTP 200、code=0，data.list 仅包含 U3（enableStatus=DISABLED），不包含 U1 与 U2；3) 返回项不含 password 字段，账号与姓名均为脱敏值。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-02；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-003 新增用户成功默认启用并记录脱敏审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-03 |
| 前置条件 | 管理员具备 sys:user:create 与 sys:user:list 权限且数据范围为 ALL；存在根部门 R 与启用角色 R1；PWD_VALID_8 已注入；登录账号 test_user_003 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，提交 loginAccount=test_user_003、realName=测试用户甲、deptId=R、roleIds=[R1]、initialPassword=PWD_VALID_8；2) 调用 GET /v1/users?loginAccount=test_user_003；3) 查询操作审计 moduleType=USER&operationType=CREATE。 |
| 预期结果 | 1) 创建返回 HTTP 200、code=0、data.userId 非空、data.version=0；2) 列表返回该用户 loginAccount=t***3、realName=测****、deptId=R、roles 包含 R1、enableStatus=ENABLED；3) 审计新增 1 条 operationType=CREATE、targetType=USER、targetId 为该用户标识、resultStatus=SUCCESS、changeAfter 含姓名、部门、角色且不含密码字段的记录。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-03；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-004 新增用户使用已存在登录账号被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-04 |
| 前置条件 | 已存在未删除用户 zhangsan；管理员具备 sys:user:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，提交 loginAccount=zhangsan、姓名、根部门、启用角色与 initialPassword=PWD_VALID_8；2) 查询用户总数与 zhangsan 记录数。 |
| 预期结果 | 1) 返回 HTTP 409、code=120001、message=登录账号已存在、data=null；2) 用户总数不增加，zhangsan 记录仅 1 条且原字段不变。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-04；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-005 新增用户初始密码不满足安全策略被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-05 |
| 前置条件 | 管理员具备 sys:user:create 权限；安全策略为默认值；PWD_LOW_CATEGORY 为仅含小写字母的 8 位夹具。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，提交合法账号、姓名、根部门、启用角色与 initialPassword=PWD_LOW_CATEGORY；2) 按该账号查询用户列表。 |
| 预期结果 | 1) 返回 HTTP 400、code=110010、message=密码字符类别数量不足、data=null；2) 该登录账号不存在，user_account 与 auth_credential 均无新增行。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-05；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-006 新增用户未选择归属部门被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-06 |
| 前置条件 | 管理员具备 sys:user:create 权限；账号 test_user_006 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，不提交 deptId（字段省略）；2) 携带新键再次提交 deptId=null；3) 查询该账号。 |
| 预期结果 | 1) 两次请求均返回 HTTP 400、code=120006、message=归属部门必填、data=null；2) 用户未创建，user_account 无 test_user_006 记录。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-06；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-007 新增用户分配停用角色被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-07 |
| 前置条件 | 存在状态为 DISABLED 的角色 R_DISABLED；管理员具备 sys:user:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，提交合法账号 test_user_007、姓名、根部门、roleIds=[R_DISABLED]、initialPassword=PWD_VALID_8；2) 查询该账号。 |
| 预期结果 | 1) 返回 HTTP 400、code=120008、message=角色已停用、data=null；2) 用户 test_user_007 未创建。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-07；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-008 编辑用户分配不存在角色被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-07 |
| 前置条件 | 存在普通用户 targetuser，当前角色为 R1、version=v；操作者具备 sys:user:update 权限且数据范围为全部。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/users/{targetuser 标识}，提交 roleIds=[不存在的角色标识 999999]、realName 不变、deptId 不变、enableStatus=ENABLED、version=v；2) 调用 GET /v1/users/{targetuser 标识}。 |
| 预期结果 | 1) 返回 HTTP 400、code=120009、message=角色不存在、data=null；2) 用户详情仍返回 roles=[R1]、version=v，角色关联未变化。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-07；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-009 编辑用户姓名部门角色状态成功并记录变更前后值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-08 |
| 前置条件 | 存在普通用户 targetuser（姓名张三、归属部门 D1、角色 R1、状态 ENABLED、version=1）；操作者数据范围 ALL 且具备 sys:user:update、sys:user:status 权限；存在部门 D2 与启用角色 R2。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/users/{targetuser 标识}，提交 realName=李四、deptId=D2、roleIds=[R2]、enableStatus=ENABLED、version=1；2) 调用 GET /v1/users/{targetuser 标识}；3) 查询操作审计 operationType=UPDATE targetId 为目标用户。 |
| 预期结果 | 1) 编辑返回 HTTP 200、code=0、data.userId 等于目标标识、data.version=2；2) 用户详情返回 realName=李*、deptId=D2、roles=[R2]、enableStatus=ENABLED、version=2；3) 操作审计新增 1 条 resultStatus=SUCCESS、changeBefore 含张*与 D1/R1、changeAfter 含李*与 D2/R2 的记录，快照账号按脱敏规则展示。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-010 编辑用户修改登录账号被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-09 |
| 前置条件 | 存在普通用户 targetuser，登录账号 zhangsan，version=v；操作者具备 sys:user:update 权限且数据范围为全部。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/users/{targetuser 标识}，提交 loginAccount=zhangsan_new 与其余合法字段、version=v；2) 调用 GET /v1/users/{targetuser 标识}。 |
| 预期结果 | 1) 返回 HTTP 400、code=120002、message=登录账号不可修改、data=null；2) 用户详情 loginAccount 仍为 z***n，version 保持 v。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-09；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-011 停用启用用户后其全部在线会话立即失效且后续登录被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-10 |
| 前置条件 | 存在启用普通用户 targetuser 且已有两个在线会话 token1、token2；操作者具备 sys:user:status 权限且数据范围为 ALL；targetuser version=v。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/users/{targetuser 标识}/status，提交 enableStatus=DISABLED、version=v；2) 使用 token1 与 token2 调用 GET /v1/auth/session；3) 使用 targetuser 与匹配密码及有效验证码调用 POST /v1/auth/login；4) 查询用户详情。 |
| 预期结果 | 1) 停用返回 HTTP 200、code=0、data.userId 等于目标标识、data.enableStatus=DISABLED、data.version=v+1；2) token1 与 token2 调用 GET /v1/auth/session 均返回 HTTP 401、code=100002；3) 登录返回 HTTP 401、code=110003、message=账号已停用、data=null；4) 用户详情 enableStatus=DISABLED，version=v+1。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-10；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-012 停用初始超级管理员账号被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-11 |
| 前置条件 | 存在初始超级管理员账号 admin（isInitialAdmin=true，enableStatus=ENABLED，version=v）；当前操作者具备 sys:user:status 权限且数据范围为 ALL。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/users/{admin 标识}/status，提交 enableStatus=DISABLED、version=v；2) 调用 GET /v1/users/{admin 标识}。 |
| 预期结果 | 1) 返回 HTTP 409、code=120003、message=初始超级管理员账号不可停用、data=null；2) 用户详情 enableStatus 仍为 ENABLED、version 保持 v。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-11；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-013 启用停用用户后其使用匹配密码与有效验证码登录成功

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-12 |
| 前置条件 | 存在停用用户 targetuser，enableStatus=DISABLED、version=v，密码夹具 PWD_VALID_8 匹配；操作者具备 sys:user:status 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/users/{targetuser 标识}/status，提交 enableStatus=ENABLED、version=v；2) 使用 targetuser、PWD_VALID_8 与有效验证码调用 POST /v1/auth/login。 |
| 预期结果 | 1) 启用返回 HTTP 200、code=0、data.enableStatus=ENABLED、data.version=v+1；2) 登录返回 HTTP 200、code=0、data.token 非空、data.user.loginAccount=t***r。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-12；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-014 管理员重置用户密码成功后旧密码失效临时密码登录须改密

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-13 |
| 前置条件 | 存在启用用户 targetuser，持有在线会话 token；操作者具备 sys:user:reset-password 权限；targetuser version=v；PWD_NEW_VALID 已注入。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users/{targetuser 标识}/password-reset，提交 newPassword=PWD_NEW_VALID、version=v；2) 使用原 token 调用 GET /v1/auth/session；3) 使用旧密码与有效验证码调用 POST /v1/auth/login；4) 使用 PWD_NEW_VALID 与有效验证码登录；5) 使用新 token 调用 GET /v1/users；6) 查询操作审计。 |
| 预期结果 | 1) 重置返回 HTTP 200、code=0、data.userId 等于目标标识、data.version=v+1；2) 原 token 调用 GET /v1/auth/session 返回 HTTP 401、code=100002；3) 旧密码登录返回 HTTP 401、code=110002；4) 新密码登录返回 HTTP 200、code=0、data.passwordChangeRequired=true；5) 新 token 调用 GET /v1/users 返回 HTTP 403、code=110007；6) 操作审计新增 operationType=RESET_PASSWORD、resultStatus=SUCCESS 记录，且不包含旧密码、新密码或散列值。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-13；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-015 管理员重置用户密码为不合规临时密码被拒绝且原密码仍可用

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-14 |
| 前置条件 | 存在启用用户 targetuser，version=v，原密码 PWD_OLD_VALID 有效；操作者具备 sys:user:reset-password 权限；PWD_LOW_CATEGORY 不合规。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users/{targetuser 标识}/password-reset，提交 newPassword=PWD_LOW_CATEGORY、version=v；2) 使用 targetuser、原密码 PWD_OLD_VALID 与有效验证码登录。 |
| 预期结果 | 1) 重置返回 HTTP 400、code=110010、message=密码字符类别数量不足、data=null；2) 用户 version 仍为 v；3) 使用原密码登录返回 HTTP 200、code=0、data.token 非空。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-14；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-016 删除普通用户成功使其会话失效并从列表移除且审计记录删除前值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-15 |
| 前置条件 | 存在无特殊保护的普通用户 targetuser（version=v）且持有在线会话 token；操作者具备 sys:user:delete 权限且数据范围为 ALL。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/users/{targetuser 标识}；2) 使用原 token 调用 GET /v1/users；3) 调用 GET /v1/users?pageSize=200；4) 查询操作审计 operationType=DELETE targetId 为目标用户。 |
| 预期结果 | 1) 删除返回 HTTP 200、code=0、message=success、data=null；2) 原 token 调用 GET /v1/users 返回 HTTP 401、code=100002；3) 用户列表不再包含 targetuser 的 userId，user_role 关联被逻辑删除，auth_credential 对应行被物理删除；4) 操作审计新增 1 条 operationType=DELETE、targetType=USER、resultStatus=SUCCESS、changeBefore 含删除前脱敏账号姓名与部门角色快照的记录，快照不含密码字段。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-15；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-017 管理员删除当前登录用户被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-16 |
| 前置条件 | 当前登录用户为普通管理员 manager01，具备 sys:user:delete 权限，version=v。 |
| 操作步骤 | 1) manager01 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/users/{manager01 自身标识}；2) 调用 GET /v1/auth/session。 |
| 预期结果 | 1) 返回 HTTP 409、code=120005、message=不可删除当前登录用户、data=null；2) manager01 账号保留，GET /v1/auth/session 返回 HTTP 200、code=0。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-16；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-018 管理员删除初始超级管理员账号被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-16 |
| 前置条件 | 存在初始超级管理员账号 admin，version=v；当前管理员 manager01 具备 sys:user:delete 权限且数据范围为 ALL。 |
| 操作步骤 | 1) manager01 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/users/{admin 标识}；2) 查询 admin 是否存在。 |
| 预期结果 | 1) 返回 HTTP 409、code=120004、message=初始超级管理员账号不可删除、data=null；2) admin 账号保留且 enableStatus=ENABLED、version 保持 v。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-16；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-019 无用户管理权限用户执行查询新增删除均被拒绝且数据不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-17 |
| 前置条件 | 普通用户 lisi 已登录但不具备 sys:user:list、sys:user:create、sys:user:delete 权限；存在用户 targetuser（version=v）。 |
| 操作步骤 | 1) lisi 调用 GET /v1/users；2) lisi 调用 GET /v1/users/{targetuser 标识}；3) lisi 携带新 Idempotency-Key 调用 POST /v1/users 提交合法新增请求；4) lisi 携带新 Idempotency-Key 与 version=v 调用 DELETE /v1/users/{targetuser 标识}；5) 查询用户总数与 targetuser 记录。 |
| 预期结果 | 1) 步骤 1 至 4 均返回 HTTP 403、code=100003、message=无操作权限、data=null，不返回任何用户数据；2) 用户总数不变，targetuser 仍存在且字段与 version=v 不变；3) 对应失败操作写入 resultStatus=FAILURE 的操作审计。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-17；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-020 数据范围为本部门的管理员查询不到其他部门用户且查看其详情被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-18 |
| 前置条件 | 管理员 deptadmin 数据范围为本部门 D1，具备 sys:user:list 权限；存在本部门用户 U_D1 与其他部门用户 U_D2。 |
| 操作步骤 | 1) deptadmin 调用 GET /v1/users?pageSize=200；2) deptadmin 调用 GET /v1/users/{U_D2 标识}；3) 核对响应中是否出现 U_D2。 |
| 预期结果 | 1) 列表返回 HTTP 200、code=0，data.list 包含 U_D1 且不包含 U_D2；2) GET /v1/users/{U_D2 标识} 返回 HTTP 403、code=100003、message=无操作权限、data=null；3) 响应不返回 U_D2 的姓名、账号、部门与角色数据。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-18；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-021 数据范围为本部门的管理员按标识编辑停用重置密码删除其他部门用户均被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-18 |
| 前置条件 | 管理员 deptadmin 数据范围为 DEPT（部门 D1），具备用户管理全部权限项；存在其他部门 D2 用户 U_D2（version=v，持有在线会话 tokenD2）。 |
| 操作步骤 | 1) deptadmin 携带新 Idempotency-Key 调用 PUT /v1/users/{U_D2 标识} 提交合法字段与 version=v；2) 携带新键调用 PUT /v1/users/{U_D2 标识}/status 提交 DISABLED、version=v；3) 携带新键调用 POST /v1/users/{U_D2 标识}/password-reset 提交 PWD_NEW_VALID、version=v；4) 携带新键与 version=v 调用 DELETE /v1/users/{U_D2 标识}；5) 使用 tokenD2 调用 GET /v1/auth/session 并查看 U_D2 详情；6) 使用 U_D2 原密码 PWD_VALID_8 与有效验证码调用 POST /v1/auth/login。 |
| 预期结果 | 1) 步骤 1 至 4 均返回 HTTP 403、code=100003、message=无操作权限、data=null；2) U_D2 的姓名、部门、角色、enableStatus=ENABLED、version=v 保持原值；3) tokenD2 调用 GET /v1/auth/session 返回 HTTP 200、code=0，会话未失效；4) 步骤 6 登录返回 HTTP 200、code=0、data.token 非空。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-18；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-022 数据范围为本部门的管理员新增其他部门归属用户被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-18 |
| 前置条件 | 管理员 deptadmin 数据范围为 DEPT（部门 D1），具备 sys:user:create 权限；存在其他部门 D2；账号 test_user_022 未占用。 |
| 操作步骤 | 1) deptadmin 携带新 Idempotency-Key 调用 POST /v1/users，提交 deptId=D2 与合法账号、姓名、角色、initialPassword=PWD_VALID_8；2) 按账号 test_user_022 查询用户。 |
| 预期结果 | 1) 返回 HTTP 403、code=100003、message=无操作权限、data=null；2) 用户 test_user_022 未创建。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-18；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-023 全新环境初始化生成唯一根部门内置角色与初始管理员且重复执行不增量

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-19 |
| 前置条件 | 全新环境已完成首次部署初始化，数据库无其他业务数据；测试夹具可读取初始化计数并触发受控初始化任务一次。 |
| 操作步骤 | 1) 查询 dept_node WHERE is_root=1 的记录数与字段；2) 查询 role_info WHERE is_builtin=1 的记录数与字段；3) 查询 user_account WHERE is_initial_admin=1 的记录数、dept_id、角色关联与 enable_status；4) 再次执行受控初始化任务（IF-USER-09 幂等入口）；5) 重新统计根部门、内置角色、初始管理员与 user_init_marker 行数。 |
| 预期结果 | 1) 首次初始化后根部门数量=1、内置角色数量=1、初始管理员数量=1；2) 初始管理员 dept_id 等于根部门 id、关联内置超级管理员角色、enable_status=1（ENABLED）；3) 再次初始化后根部门数量仍=1、内置角色数量仍=1、初始管理员数量仍=1，user_init_marker 行数=1。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-19；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-024 按账号与姓名包含筛选命中用户且列表详情默认脱敏展示

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-20 |
| 前置条件 | 存在用户 zhangsan（姓名张三）；管理员 admin 具备 sys:user:list 权限且数据范围为 ALL。 |
| 操作步骤 | 1) 调用 GET /v1/users?loginAccount=zhang&pageSize=20；2) 调用 GET /v1/users?realName=张&pageSize=20；3) 调用 GET /v1/users/{zhangsan 标识}。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0，data.list 包含 zhangsan 项且 loginAccount=z***n、realName=张*；2) 步骤 2 返回 HTTP 200、code=0，包含同一用户且账号姓名脱敏展示；3) 详情返回 loginAccount=z***n、realName=张*，不返回明文张三或 zhangsan。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-20；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-025 具备敏感数据查看权限的管理员查看用户完整信息成功并记录操作审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-20 |
| 前置条件 | 存在用户 zhangsan（姓名张三）；管理员 secadmin 具备 sys:sensitive-data:view 权限且数据范围为 ALL。 |
| 操作步骤 | 1) secadmin 调用 POST /v1/users/{zhangsan 标识}/full-info（不要求 Idempotency-Key）；2) 查询操作审计 moduleType=USER&operationType=VIEW_FULL_INFO&resultStatus=SUCCESS。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.userId 等于 zhangsan 标识、data.loginAccount=zhangsan、data.realName=张三；2) 操作审计新增 1 条 moduleType=USER、operationType=VIEW_FULL_INFO、targetType=USER、targetId 等于 zhangsan 标识、resultStatus=SUCCESS、操作人、操作时间、来源地址非空的记录。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-20；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-026 无敏感数据查看权限的管理员查看用户完整信息被拒绝并记录失败审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-20 |
| 前置条件 | 存在用户 zhangsan（姓名张三）；管理员 normaladmin 不具备 sys:sensitive-data:view 权限。 |
| 操作步骤 | 1) normaladmin 调用 POST /v1/users/{zhangsan 标识}/full-info；2) 查询操作审计 operationType=VIEW_FULL_INFO&resultStatus=FAILURE。 |
| 预期结果 | 1) 返回 HTTP 403、code=100003、message=无操作权限、data=null，不返回完整姓名或账号；2) 操作审计新增 1 条 moduleType=USER、operationType=VIEW_FULL_INFO、targetType=USER、resultStatus=FAILURE、failureReason 含无权限的记录。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-20；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-027 API-RBAC-002 文档与 OpenAPI 3.1 契约一致

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 契约-正向；契约测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-03 |
| 前置条件 | API-RBAC-002 v1.1 文档与 rbac-api-002-user-revised.openapi.yaml 位于同一设计目录且可解析。 |
| 操作步骤 | 1) 读取 API-RBAC-002 §1 接口总览表、§1 权限标识与错误码表、§2.2/2.3 数据结构和接口明细；2) 解析 OpenAPI 3.1 文件；3) 比对 8 个 HTTP 接口与内部接口登记表边界、必填字段、响应信封、幂等与版本参数、权限标识及错误码枚举；4) 按 OpenAPI required/type/enum/长度约束对每个接口的参数规则生成负向用例并调用运行服务；5) 对每个受保护接口分别以无 token 与无权限 token 调用。 |
| 预期结果 | 1) OpenAPI 解析通过且 openapi=3.1.0；2) 8 个公开 HTTP 接口 path+method+operationId 与文档一致，内部接口 IF-USER-09 至 IF-USER-12 不出现在 OpenAPI paths；3) 响应 schema 引用统一信封，CreateUserRequest/UpdateUserRequest/ResetUserPasswordRequest 的必填与只读字段、version 与 Idempotency-Key 要求、错误码枚举与文档一致；4) 写接口均要求 Idempotency-Key，full-info 标记 x-idempotent=false；5) 每条参数约束违反用例返回 HTTP 400 与 code=100001（业务枚举/范围错误按文档登记业务码），无 token 返回 401/100002，无权限 token 返回 403/100003 且 data=null。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-03；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-028 新增用户同键同参重放返回首次结果且不重复创建用户与审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-03 |
| 前置条件 | 管理员具备 sys:user:create 权限；PWD_VALID_8 已注入；账号 test_user_028 未被占用；管理员生成 Idempotency-Key=IDEM-USER-028。 |
| 操作步骤 | 1) 首次携带 Idempotency-Key=IDEM-USER-028 调用 POST /v1/users 创建 test_user_028；2) 使用相同键与相同请求体再次调用；3) 查询用户列表 test_user_028 条数与操作审计 CREATE 记录数。 |
| 预期结果 | 1) 两次均返回 HTTP 200、code=0，data.userId 与 data.version=0 完全相同；2) 第二次响应头 Idempotent-Replay=true；3) user_account 中 test_user_028 仅 1 条，操作审计 CREATE 仅 1 条。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-03；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-029 新增用户同键不同姓名返回幂等冲突且不创建第二个用户

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-03 |
| 前置条件 | 管理员具备 sys:user:create 权限；已用 Idempotency-Key=IDEM-USER-029 创建用户 test_user_029（realName=测试甲）成功。 |
| 操作步骤 | 1) 使用 Idempotency-Key=IDEM-USER-029 再次调用 POST /v1/users，loginAccount 与其余字段相同但 realName 改为测试乙；2) 查询 test_user_029 用户数与姓名脱敏值。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，响应头不含 Idempotent-Replay=true；2) 用户仍仅 1 条，realName 脱敏值为测**（原测试甲），未按测试乙修改或新增。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-03；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-030 不同管理员复用同一新增用户幂等键按冲突拒绝且不重放

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-03 |
| 前置条件 | 管理员 admin1 与 admin2 均具备 sys:user:create 权限；admin1 已用 Idempotency-Key=IDEM-USER-030 创建用户 test_user_030 成功；admin2 生成同名键。 |
| 操作步骤 | 1) admin2 携带 Idempotency-Key=IDEM-USER-030 调用 POST /v1/users 提交合法新用户请求 test_user_030b；2) 检查响应与用户列表。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，不重放 admin1 的 userId；2) test_user_030b 未创建。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-03；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-031 新增用户缺失 Idempotency-Key 返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-03 |
| 前置条件 | 管理员具备 sys:user:create 权限；账号 test_user_031 未被占用。 |
| 操作步骤 | 1) 不携带 Idempotency-Key 调用 POST /v1/users 提交合法新增用户请求；2) 查询 test_user_031 是否存在。 |
| 预期结果 | 1) 返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) test_user_031 未创建。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-03；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-032 编辑停用删除用户携带过期版本均返回乐观锁冲突且数据不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-08 |
| 前置条件 | 存在普通用户 targetuser（version=5，enableStatus=ENABLED）；管理员具备 sys:user:update、sys:user:status、sys:user:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/users/{targetuser 标识} 提交合法字段与 version=4；2) 携带新键调用 PUT /v1/users/{targetuser 标识}/status 提交 DISABLED、version=4；3) 携带新键与查询参数 version=4 调用 DELETE /v1/users/{targetuser 标识}；4) 调用 GET /v1/users/{targetuser 标识}。 |
| 预期结果 | 1) 三次请求均返回 HTTP 409、code=100005、message=资源状态冲突、data=null；2) 用户详情仍返回 version=5、enableStatus=ENABLED，字段未变化且用户仍存在。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-033 新增用户角色标识超过 1000 个返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-03 |
| 前置条件 | 管理员具备 sys:user:create 权限；测试夹具生成 1001 个十进制字符串角色标识（如 1 至 1001，含重复元素计数）。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，提交合法账号、姓名、根部门、initialPassword=PWD_VALID_8 与含 1001 个元素的 roleIds；2) 查询该账号是否创建。 |
| 预期结果 | 1) 返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 用户未创建。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-03；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-034 查看用户完整信息时审计写入失败按失败关闭且不返回敏感数据

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-异常；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-20 |
| 前置条件 | 管理员 secadmin 具备 sys:sensitive-data:view 权限；存在用户 zhangsan（姓名张三）；测试夹具配置为操作审计独立写入在首次尝试及全部重试期间持续抛出数据库异常（至少连续 4 次失败）。 |
| 操作步骤 | 1) secadmin 调用 POST /v1/users/{zhangsan 标识}/full-info；2) 检查响应体与操作审计写入尝试次数；3) 检查应用 ERROR 日志与 P1 告警计数。 |
| 预期结果 | 1) 返回 HTTP 500、code=100008、message=审计记录写入失败，操作未完成、data=null；2) 响应体不包含 zhangsan、张三、loginAccount 或 realName 字段；3) 审计写入尝试次数不超过 4 次（首次尝试 1 次加最多 3 次重试）且最终失败关闭，应用 ERROR 日志与 P1 告警计数各增加 1。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-20；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-035 删除用户事务失败时用户凭证角色会话整体回滚

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-异常；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-15 |
| 前置条件 | 存在普通用户 targetuser（version=5，enableStatus=ENABLED，持有在线会话 token）；测试夹具在删除事务调用 IF-AUTH-13 清除凭证时注入数据库异常。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 与 version=5 调用 DELETE /v1/users/{targetuser 标识}；2) 查询 user_account、user_role、auth_credential 与 auth_session 记录；3) 使用 token 调用 GET /v1/auth/session。 |
| 预期结果 | 1) 删除返回 HTTP 500、code=100500、message=系统内部错误、data=null；2) user_account 仍未逻辑删除（is_deleted=0），user_role、auth_credential 均保留，auth_session 仍为 session_status=1；3) token 调用 GET /v1/auth/session 返回 HTTP 200、code=0，未产生 DELETE 成功审计。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-15；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-036 Flyway 在全新库执行迁移生成 17 张业务表且重复迁移无待执行脚本

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-19 |
| 前置条件 | Testcontainers 启动空 MySQL 8.x 数据库；Flyway 迁移脚本与当前版本 v1.0.0 匹配。 |
| 操作步骤 | 1) 对空库执行 Flyway migrate；2) 查询 information_schema 业务表数量与 flyway_schema_history 记录；3) 再次执行 Flyway migrate 与 validate；4) 核对初始管理员与根部门初始化标记未被迁移重复写入。 |
| 预期结果 | 1) 首次 migrate 退出码 0，flyway_schema_history 全部 success=true；2) 库内存在 17 张业务表（含 user_account、auth_credential、auth_session、role_info、menu_node、dept_node、config_dict_type、config_param、audit_operation_log、audit_login_log、platform_idempotency_record 等）；3) 再次 migrate 退出码 0 且新增迁移记录数=0，validate 退出码 0；4) 迁移不插入 user_init_marker、根部门、内置角色或初始管理员业务数据。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-19；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-037 用户创建与删除通过内部接口完成凭证写入清除及会话失效协作

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-USER-01-15 |
| 前置条件 | 管理员具备 sys:user:create、sys:user:reset-password、sys:user:delete 权限；PWD_VALID_8 已注入；存在根部门与启用角色；测试夹具可查询 MySQL 行与 BCrypt 前缀。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 POST /v1/users 创建用户 test_user_037（initialPassword=PWD_VALID_8）；2) 查询 auth_credential 对应行，确认 password_hash 以 $2a$ 或 $2b$ 开头、is_password_change_required=1 且无明文密码；3) 使 test_user_037 登录获得 token 后，管理员携带新 Idempotency-Key 与当前 version 调用 DELETE /v1/users/{test_user_037 标识}；4) 查询 auth_credential 对应行、auth_session 状态与操作审计。 |
| 预期结果 | 1) 创建返回 HTTP 200、code=0，auth_credential 新增 1 行且 password_hash 为 BCrypt 散列、无明文；2) 删除返回 HTTP 200、code=0、data=null；3) auth_credential 对应行被物理删除（行数=0），auth_session 全部标记失效，原 token 调用 GET /v1/auth/session 返回 HTTP 401、code=100002；4) 操作审计包含 CREATE 与 DELETE 成功记录，均不含密码值。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-15；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

### TC-USER-01-038 API-RBAC-002 全部非豁免写接口幂等重放与冲突矩阵

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-USER-01-03 |
| 前置条件 | 管理员与另一不同认证用户均具备用户管理全部权限；存在普通用户 targetuser（初始 version=1）与可重复创建的测试数据；为 POST /v1/users、PUT /v1/users/{userId}、PUT /v1/users/{userId}/status、POST /v1/users/{userId}/password-reset、DELETE /v1/users/{userId} 分别准备独立幂等键与独立数据对象。 |
| 操作步骤 | 1) 对 5 个非豁免写接口分别以同键同参首次调用并记录响应；2) 对每个接口用相同键与相同请求体再次调用；3) 对每个接口使用相同键但改变至少一个进入幂等指纹白名单的业务字段（如 realName、deptId、roleIds、enableStatus、version）调用；4) 由另一认证用户复用每个接口的同一键调用；5) 核对用户与审计记录数量无额外副作用。 |
| 预期结果 | 1) 步骤 2 的 5 个接口均返回与首次相同状态码与响应体且响应头 Idempotent-Replay=true；2) 步骤 3 与步骤 4 的每次调用均返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，且不重放首次响应；3) 每个接口实际业务变更与成功审计仅发生 1 次，无第二个用户或二次密码重置等副作用。 |
| 依据 | FEAT-USER-01 §6 AC-USER-01-03；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01 至 API-RBAC-002-08；TD-RBAC-001 v1.8 §4.5、§5.2；DB-RBAC-001 v1.10 §3 |

## 3. 设计方法记录

- 等价类划分：正向类 11 条（TC-USER-01-001、TC-USER-01-002、TC-USER-01-003、TC-USER-01-009、TC-USER-01-011、TC-USER-01-013、TC-USER-01-014、TC-USER-01-016、TC-USER-01-023、TC-USER-01-024、TC-USER-01-028）；异常类 15 条（TC-USER-01-004、TC-USER-01-005、TC-USER-01-006、TC-USER-01-007、TC-USER-01-008、TC-USER-01-010、TC-USER-01-012、TC-USER-01-015、TC-USER-01-017、TC-USER-01-018、TC-USER-01-029、TC-USER-01-030、TC-USER-01-031、TC-USER-01-034、TC-USER-01-035）；权限类 6 条（TC-USER-01-019、TC-USER-01-020、TC-USER-01-021、TC-USER-01-022、TC-USER-01-025、TC-USER-01-026）；边界类 2 条（TC-USER-01-032、TC-USER-01-033）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-USER-01-032（编辑停用删除用户携带过期版本均返回乐观锁冲突且数据不变）；TC-USER-01-033（新增用户角色标识超过 1000 个返回参数校验错误）。
- 状态迁移分析：TC-USER-01-002（按根部门筛选返回根部门及全部下级用户且停用状态筛选仅返回停用用户）；TC-USER-01-003（新增用户成功默认启用并记录脱敏审计）；TC-USER-01-007（新增用户分配停用角色被拒绝）；TC-USER-01-011（停用启用用户后其全部在线会话立即失效且后续登录被拒绝）；TC-USER-01-012（停用初始超级管理员账号被拒绝）；TC-USER-01-013（启用停用用户后其使用匹配密码与有效验证码登录成功）；TC-USER-01-014（管理员重置用户密码成功后旧密码失效临时密码登录须改密）；TC-USER-01-015（管理员重置用户密码为不合规临时密码被拒绝且原密码仍可用）；TC-USER-01-016（删除普通用户成功使其会话失效并从列表移除且审计记录删除前值）；TC-USER-01-017（管理员删除当前登录用户被拒绝）；TC-USER-01-018（管理员删除初始超级管理员账号被拒绝）；TC-USER-01-019（无用户管理权限用户执行查询新增删除均被拒绝且数据不变）；TC-USER-01-021（数据范围为本部门的管理员按标识编辑停用重置密码删除其他部门用户均被拒绝）；TC-USER-01-032（编辑停用删除用户携带过期版本均返回乐观锁冲突且数据不变）；TC-USER-01-035（删除用户事务失败时用户凭证角色会话整体回滚）；TC-USER-01-037（用户创建与删除通过内部接口完成凭证写入清除及会话失效协作）。
- 条件组合分析：TC-USER-01-001（具备用户管理权限且数据范围为全部的管理员查询用户列表返回脱敏分页数据）；TC-USER-01-020（数据范围为本部门的管理员查询不到其他部门用户且查看其详情被拒绝）；TC-USER-01-022（数据范围为本部门的管理员新增其他部门归属用户被拒绝）；TC-USER-01-023（全新环境初始化生成唯一根部门内置角色与初始管理员且重复执行不增量）；TC-USER-01-024（按账号与姓名包含筛选命中用户且列表详情默认脱敏展示）；TC-USER-01-028（新增用户同键同参重放返回首次结果且不重复创建用户与审计）；TC-USER-01-036（Flyway 在全新库执行迁移生成 17 张业务表且重复迁移无待执行脚本）。
- 异常注入与失败路径：TC-USER-01-034（查看用户完整信息时审计写入失败按失败关闭且不返回敏感数据）；TC-USER-01-035（删除用户事务失败时用户凭证角色会话整体回滚）；异常/约束拒绝用例 15 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 38 条用例，分布为接口测试 32 条、契约测试 1 条、集成测试 5 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit/Playwright 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-USER-01 | 20 | 20 | 38 | 23 | 15 | 15 | 2 | 15 | 6 |

覆盖结论：FEAT-USER-01 的 20 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 38 条用例全部通过（38/38，失败 0、阻塞 0、未执行 0），P0 23 条、P1 15 条全部通过。

**执行统计：** 用例总数 38，已执行 38，通过 38，失败 0，阻塞 0，未执行 0，通过率 100%；P0 23 条通过 23，P1 15 条通过 15。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0-revised.md`。

## 5. 未覆盖项

- 本特性 20 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`（BUG-RBAC-001 至 003）与 `docs/testing/rbac/rbac-20270102-bugs.md`（BUG-RBAC-004 至 011）；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-USER-01 的 20 条 AC 与 38 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：38 条用例结果全部改为「通过」并回填真实 JUnit 证据路径与执行统计（38/38 通过，失败 0、阻塞 0、未执行 0）；同步活动基线引用（活动 TR 替代版、API/TD/DB 活动版本与 OpenAPI 文件名、周期缺陷登记），测试设计/结果不变 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
