---
template_version: v4.0
version: v1.1
title: 安全策略配置与密码管理特性测试用例集
特性: FEAT-AUTH-02
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 安全策略配置与密码管理特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-AUTH-02《安全策略配置与密码管理特性》v1.0 第 4、6 节、API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004、DB-RBAC-001 v1.10 与《测试规范》。用例编号按 `TC-AUTH-02-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为实际 JUnit 测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-AUTH-02-001 | 管理员保存全部安全策略项成功并记录变更前后值 | 接口-正向 | P0 | AC-AUTH-02-01 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#updateSecurityPolicyPersistsAllNineValuesAndAudits | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-002 | 未保存过安全策略时查询返回系统默认值 | 接口-边界 | P0 | AC-AUTH-02-02 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#defaultSecurityPolicyReturnedBeforeFirstSave | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-003 | 安全策略最小长度大于最大长度或密码有效期为零时保存被拒绝 | 接口-异常 | P1 | AC-AUTH-02-03 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#invalidSecurityPolicyRejectedKeepingPreviousValues | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-004 | 无安全策略配置权限修改策略被拒绝且原值不变 | 接口-权限 | P0 | AC-AUTH-02-04 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#updateSecurityPolicyForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-005 | 新增用户设置符合默认策略的 8 位密码创建成功 | 接口-正向 | P1 | AC-AUTH-02-05 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#createUserWithValidEightCharPasswordSucceeds | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-006 | 新增用户设置 6 位密码因长度不足被拒绝 | 接口-边界 | P1 | AC-AUTH-02-06 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#createUserWithSixCharPasswordRejectedTooShort | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-007 | 新增用户设置仅含小写字母的 8 位密码因字符类别不足被拒绝 | 接口-边界 | P1 | AC-AUTH-02-07 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#createUserWithLowercaseOnlyPasswordRejectedCategories | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-008 | 新增用户设置 21 位密码因超过默认上限被拒绝 | 接口-边界 | P1 | AC-AUTH-02-08 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#createUserWithTwentyOneCharPasswordRejectedTooLong | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-009 | 密码最小长度改为 10 后 8 位密码被拒而 10 位密码被接受 | 接口-正向 | P0 | AC-AUTH-02-09 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#policyMinLengthTenEnforcedForNewUsers | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-010 | 密码设置满 90 天后登录成功但访问用户管理被拒绝 | 接口-边界 | P0 | AC-AUTH-02-10 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#expiredPasswordAtNinetyDaysAllowsLoginButBlocksProtectedOperation | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-011 | 密码过期用户修改本人密码成功后恢复用户管理访问并重算 90 天 | 接口-正向 | P0 | AC-AUTH-02-11 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#expiredUserChangesPasswordRestoresAccessAndResetsExpiry | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-012 | 密码最近修改距当前 89 天时访问用户管理成功 | 接口-边界 | P1 | AC-AUTH-02-12 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#passwordAtEightyNineDaysStillAllowsAccess | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-013 | 修改本人密码成功后当前会话保持其他会话失效且审计不含密码值 | 接口-正向 | P0 | AC-AUTH-02-13 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#changeOwnPasswordKeepsCurrentInvalidatesOthersAndAuditsSafely | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-014 | 原密码不匹配、确认密码不一致或不满足策略时改密被拒绝且原密码保持不变 | 接口-异常 | P0 | AC-AUTH-02-14 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#changePasswordRejectedForWrongOldMismatchOrWeakNew | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-015 | 初始超级管理员首次登录仅可改密与退出且改密后恢复全部权限 | 接口-正向 | P0 | AC-AUTH-02-15 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#initialAdminFirstLoginMustChangePasswordThenGainsAccess | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-016 | 新建用户首次登录仅可改密与退出且改密后恢复用户管理权限 | 接口-正向 | P0 | AC-AUTH-02-16 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#newUserFirstLoginMustChangePasswordThenCanManageUsers | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-017 | 管理员重置密码后用户首次登录仅可改密与退出且改密后恢复权限 | 接口-正向 | P0 | AC-AUTH-02-17 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#resetUserFirstLoginMustChangePasswordThenRecoversAccess | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-018 | 首次登录未修改密码直接访问用户管理被拒绝 | 接口-异常 | P1 | AC-AUTH-02-18 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#forcedChangeUserCannotAccessUserManagementBeforeChange | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-019 | 登录失败阈值改为 4 次后第 5 次匹配密码登录被锁定 | 接口-正向 | P0 | AC-AUTH-02-19 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#savedThresholdFourLocksFifthLogin | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-020 | 登录空闲有效期改为 20 分钟后空闲 21 分钟访问被拒绝 | 接口-正向 | P0 | AC-AUTH-02-19 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#savedIdleTwentyMinutesRejectsAccessAfterTwentyOneMinutes | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-021 | 修改本人密码同键同参重放不重复改密且返回幂等重放头 | 接口-正向 | P1 | AC-AUTH-02-13 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#changePasswordSameKeyReplayDoesNotChangeAgain | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-022 | 不同用户复用同一密码修改幂等键按冲突拒绝且不重放 | 接口-异常 | P1 | AC-AUTH-02-13 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#changePasswordCrossUserSameKeyConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-023 | 安全策略保存携带过期版本返回乐观锁冲突且原值不变 | 接口-边界 | P0 | AC-AUTH-02-01 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#securityPolicyStaleVersionConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-024 | 安全策略保存缺失 Idempotency-Key 返回参数校验错误 | 接口-异常 | P1 | AC-AUTH-02-01 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#securityPolicyMissingIdempotencyKeyRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-025 | 安全策略保存缺少必填字段或字段类型错误返回参数校验错误 | 接口-异常 | P1 | AC-AUTH-02-01 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#securityPolicyMissingFieldOrWrongTypeRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-02-026 | 安全策略保存同键同参重放与同键异参跨用户冲突幂等矩阵 | 集成-正向 | P0 | AC-AUTH-02-01 | 通过 | com.riccon.rbac.auth.AuthPolicyApiIT#securityPolicyIdempotencyMatrix | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-AUTH-02-001 管理员保存全部安全策略项成功并记录变更前后值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-01 |
| 前置条件 | 管理员 admin 具备 sys:security-policy:update 与 sys:security-policy:view 权限；安全策略为默认值且 version=0。 |
| 操作步骤 | 1) admin 携带新 Idempotency-Key 调用 PUT /v1/auth/security-policy，提交 passwordMinLength=10、passwordMaxLength=24、passwordRequiredCategories=3、passwordExpireDays=60、sessionIdleMinutes=20、sessionAbsoluteHours=4、captchaExpireMinutes=3、loginFailThreshold=4、loginLockMinutes=10、version=0；2) 调用 GET /v1/auth/security-policy；3) 以 sys:audit:query 查询操作审计 moduleType=AUTH&operationType=UPDATE_SECURITY_POLICY。 |
| 预期结果 | 1) 保存返回 HTTP 200、code=0、data 的 9 项策略值等于提交值且 data.version=1；2) 查询返回 HTTP 200、code=0、data 的 9 项策略值等于新值且 version=1；3) 操作审计新增 1 条 moduleType=AUTH、operationType=UPDATE_SECURITY_POLICY、targetType=SECURITY_POLICY、resultStatus=SUCCESS、changeBefore 含默认值、changeAfter 含新值的记录。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-01；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-002 未保存过安全策略时查询返回系统默认值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-02 |
| 前置条件 | 系统已完成初始化且安全策略从未保存，auth_security_policy 无版本记录；管理员具备 sys:security-policy:view 权限。 |
| 操作步骤 | 1) 调用 GET /v1/auth/security-policy；2) 核对 data 字段与 version。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.passwordMinLength=8、data.passwordMaxLength=20、data.passwordRequiredCategories=3、data.passwordExpireDays=90、data.sessionIdleMinutes=30、data.sessionAbsoluteHours=8、data.captchaExpireMinutes=5、data.loginFailThreshold=5、data.loginLockMinutes=15；2) data.version=0。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-02；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-003 安全策略最小长度大于最大长度或密码有效期为零时保存被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-03 |
| 前置条件 | 管理员具备 sys:security-policy:update 权限；当前策略为默认值 version=0。 |
| 操作步骤 | 1) 调用 PUT /v1/auth/security-policy 提交 passwordMinLength=21、passwordMaxLength=20 其余默认、version=0，携带新 Idempotency-Key；2) 另取新 Idempotency-Key 提交 passwordExpireDays=0 其余默认、version=0；3) 调用 GET /v1/auth/security-policy。 |
| 预期结果 | 1) 第一次保存返回 HTTP 400、code=110013、message=安全策略参数不合法且包含 passwordMinLength 或 passwordMaxLength，data=null；2) 第二次保存返回 HTTP 400、code=110013、message=安全策略参数不合法且包含 passwordExpireDays，data=null；3) GET 返回 9 项策略仍为默认值且 version=0；4) 不新增 UPDATE_SECURITY_POLICY 成功审计记录。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-03；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-004 无安全策略配置权限修改策略被拒绝且原值不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-04 |
| 前置条件 | 普通用户 lisi 已登录但不具备 sys:security-policy:update 权限；当前策略为默认值。 |
| 操作步骤 | 1) lisi 携带新 Idempotency-Key 调用 PUT /v1/auth/security-policy 提交合法的新策略值；2) admin 调用 GET /v1/auth/security-policy。 |
| 预期结果 | 1) lisi 的请求返回 HTTP 403、code=100003、message=无操作权限、data=null；2) 策略 9 项值保持默认且 version=0；3) 操作审计记录 lisi 的失败请求（moduleType=AUTH、operationType=UPDATE_SECURITY_POLICY、resultStatus=FAILURE、failureReason=无操作权限）。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-04；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-005 新增用户设置符合默认策略的 8 位密码创建成功

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-05 |
| 前置条件 | 管理员具备 sys:user:create 权限；安全策略为默认值；存在根部门与启用角色；PWD_VALID_8 经环境变量注入且满足 8 位三大类字符。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，提交唯一登录账号 test_auth02005、姓名、根部门标识、启用角色标识、initialPassword=PWD_VALID_8；2) 调用 GET /v1/users 查询该用户；3) 查询操作审计。 |
| 预期结果 | 1) 创建返回 HTTP 200、code=0、data.userId 非空、data.version=0；2) 用户列表返回该用户，enableStatus=ENABLED，姓名与账号为脱敏值；3) 操作审计新增 moduleType=USER、operationType=CREATE、targetType=USER、resultStatus=SUCCESS、changeAfter 不含密码字段的记录。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-05；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-006 新增用户设置 6 位密码因长度不足被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-06 |
| 前置条件 | 管理员具备 sys:user:create 权限；默认密码最小长度 8；PWD_TOO_SHORT_6 经环境变量注入。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，提交 initialPassword=PWD_TOO_SHORT_6 与其余合法字段；2) 查询该登录账号是否存在。 |
| 预期结果 | 1) 返回 HTTP 400、code=110008、message=密码长度不满足要求、data=null；2) 用户未创建，对应 user_account 与 auth_credential 无新增行。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-06；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-007 新增用户设置仅含小写字母的 8 位密码因字符类别不足被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-07 |
| 前置条件 | 管理员具备 sys:user:create 权限；默认必需字符类别数 3；PWD_LOW_CATEGORY 为 8 位仅小写字母夹具。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，提交 initialPassword=PWD_LOW_CATEGORY 与其余合法字段；2) 查询用户是否创建。 |
| 预期结果 | 1) 返回 HTTP 400、code=110010、message=密码字符类别数量不足、data=null；2) 用户未创建，user_account 与 auth_credential 无新增行。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-07；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-008 新增用户设置 21 位密码因超过默认上限被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-08 |
| 前置条件 | 管理员具备 sys:user:create 权限；默认密码最大长度 20；PWD_TOO_LONG_21 为 21 位满足三类字符的夹具。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/users，提交 initialPassword=PWD_TOO_LONG_21 与其余合法字段；2) 查询用户是否创建。 |
| 预期结果 | 1) 返回 HTTP 400、code=110009、message=密码长度超出上限、data=null；2) 用户未创建，user_account 与 auth_credential 无新增行。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-08；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-009 密码最小长度改为 10 后 8 位密码被拒而 10 位密码被接受

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-09 |
| 前置条件 | 管理员具备 sys:security-policy:update 与 sys:user:create 权限；PWD_VALID_8 为 8 位三类密码、PWD_VALID_10 为 10 位三类密码；策略默认 version=0。 |
| 操作步骤 | 1) 保存策略 passwordMinLength=10、其余默认合法值、version=0；2) 携带新 Idempotency-Key 创建用户 test_auth02009a，initialPassword=PWD_VALID_8；3) 另取新 Idempotency-Key 创建用户 test_auth02009b，initialPassword=PWD_VALID_10；4) 查询两账号。 |
| 预期结果 | 1) 策略保存返回 HTTP 200、code=0、data.passwordMinLength=10、data.version=1；2) 8 位密码创建返回 HTTP 400、code=110008、message=密码长度不满足要求，用户未创建；3) 10 位密码创建返回 HTTP 200、code=0、data.userId 非空，用户 test_auth02009b 存在。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-09；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-010 密码设置满 90 天后登录成功但访问用户管理被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-10 |
| 前置条件 | 启用用户 zhangsan 已分配包含 sys:user:list 的启用角色；其 auth_credential.password_changed_time 设置为距当前 91 天；默认密码有效期 90 天。 |
| 操作步骤 | 1) 提交 zhangsan 匹配密码与有效验证码登录；2) 使用返回 token 调用 GET /v1/users；3) 使用同一 token 调用 GET /v1/auth/session；4) 使用同一 token 调用 POST /v1/auth/logout。 |
| 预期结果 | 1) 登录返回 HTTP 200、code=0、data.token 非空、data.passwordExpired=true、data.passwordChangeRequired=false；2) GET /v1/users 返回 HTTP 403、code=110006、message=密码已过期，请先修改密码、data=null；3) GET /v1/auth/session 返回 HTTP 200、code=0 且 data.passwordExpired=true；4) POST /v1/auth/logout 返回 HTTP 200、code=0、data=null。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-10；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-011 密码过期用户修改本人密码成功后恢复用户管理访问并重算 90 天

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-11 |
| 前置条件 | 启用用户 zhangsan 拥有 sys:user:list 权限，密码已于 90 天前设置；已使用过期密码登录并持有 token；PWD_VALID_8 为新密码夹具。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/auth/password/change，提交匹配原密码、newPassword=PWD_VALID_8、confirmPassword=PWD_VALID_8；2) 使用同一 token 调用 GET /v1/users；3) 查询 auth_credential.password_changed_time；4) 通过时间夹具仅把 auth_credential.password_changed_time 回填为当前时间减 89 天并调用 GET /v1/users；5) 再把该字段回填为当前时间减 90 天并调用 GET /v1/users。 |
| 预期结果 | 1) 改密返回 HTTP 200、code=0、message=success、data=null；2) 步 2 GET /v1/users 返回 HTTP 200、code=0、data.list 为数组；3) auth_credential.password_changed_time 等于改密成功时间；4) 步骤 4 的 GET /v1/users 返回 HTTP 200、code=0；5) 步骤 5 的 GET /v1/users 返回 HTTP 403、code=110006、message=密码已过期，请先修改密码、data=null，且同一 token 的会话仍有效（GET /v1/auth/session 返回 200）。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-11；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-012 密码最近修改距当前 89 天时访问用户管理成功

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-12 |
| 前置条件 | 启用用户 zhangsan 拥有 sys:user:list 权限，auth_credential 最近修改时间设置为 89 天前；已登录持有 token。 |
| 操作步骤 | 1) 使用 token 调用 GET /v1/users；2) 调用 GET /v1/auth/session。 |
| 预期结果 | 1) GET /v1/users 返回 HTTP 200、code=0、data.list 为数组；2) GET /v1/auth/session 返回 HTTP 200、code=0、data.passwordExpired=false。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-12；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-013 修改本人密码成功后当前会话保持其他会话失效且审计不含密码值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-13 |
| 前置条件 | 用户 zhangsan 在两个客户端登录，持有 currentToken 与 otherToken；PWD_OLD_VALID 与 PWD_NEW_VALID 经环境变量注入且新密码满足默认策略。 |
| 操作步骤 | 1) 使用 currentToken 携带新 Idempotency-Key 调用 POST /v1/auth/password/change，提交匹配原密码、newPassword=PWD_NEW_VALID、confirmPassword=PWD_NEW_VALID；2) 使用 currentToken 调用 GET /v1/auth/session；3) 使用 otherToken 调用 GET /v1/auth/session；4) 以 sys:audit:query 查询操作审计 operationType=CHANGE_PASSWORD。 |
| 预期结果 | 1) 改密返回 HTTP 200、code=0、data=null；2) currentToken 调用 GET /v1/auth/session 返回 HTTP 200、code=0；3) otherToken 调用 GET /v1/auth/session 返回 HTTP 401、code=100002；4) 操作审计新增 1 条 operationType=CHANGE_PASSWORD、resultStatus=SUCCESS 的记录，记录文本不包含旧密码、新密码明文、散列值或密码字段。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-13；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-014 原密码不匹配、确认密码不一致或不满足策略时改密被拒绝且原密码保持不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-14 |
| 前置条件 | 用户 zhangsan 已登录；默认密码策略；PWD_OLD_VALID 为当前密码，PWD_NEW_VALID 为合规新密码，PWD_LOW_CATEGORY 为不合规新密码，均经环境变量注入。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 提交 oldPassword=PWD_WRONG_8、newPassword=PWD_NEW_VALID、confirmPassword=PWD_NEW_VALID；2) 另取新键提交原密码匹配、newPassword=PWD_NEW_VALID、confirmPassword=PWD_OTHER_VALID；3) 另取新键提交原密码匹配、newPassword=PWD_LOW_CATEGORY、confirmPassword=PWD_LOW_CATEGORY；4) 使用原密码登录 zhangsan。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 400、code=110011、message=原密码不正确、data=null；2) 步骤 2 返回 HTTP 400、code=110012、message=两次输入的新密码不一致、data=null；3) 步骤 3 返回 HTTP 400、code=110010、message=密码字符类别数量不足、data=null；4) 使用原密码登录返回 HTTP 200、code=0、data.token 非空。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-14；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-015 初始超级管理员首次登录仅可改密与退出且改密后恢复全部权限

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-15 |
| 前置条件 | 系统初始化后初始超级管理员账号存在，初始密码经环境变量注入且满足策略；使用初始密码首次登录。 |
| 操作步骤 | 1) 使用初始超级管理员账号与初始密码、有效验证码登录；2) 使用 token 调用 GET /v1/users；3) 携带新 Idempotency-Key 调用 POST /v1/auth/password/change，提交 oldPassword=初始密码、newPassword=PWD_NEW_VALID、confirmPassword=PWD_NEW_VALID；4) 使用同一 token 再次调用 GET /v1/users。 |
| 预期结果 | 1) 登录返回 HTTP 200、code=0、data.passwordChangeRequired=true、data.token 非空；2) 改密前 GET /v1/users 返回 HTTP 403、code=110007、message=须先修改密码、data=null；3) 改密返回 HTTP 200、code=0、data=null；4) 改密后 GET /v1/users 返回 HTTP 200、code=0、data.list 为数组。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-15；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-016 新建用户首次登录仅可改密与退出且改密后恢复用户管理权限

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-16 |
| 前置条件 | 管理员已创建用户 newuser（归属根部门、关联含 sys:user:list 的启用角色、初始密码 PWD_VALID_8 经环境变量注入）。 |
| 操作步骤 | 1) 使用 newuser 与 PWD_VALID_8、有效验证码登录；2) 调用 GET /v1/users；3) 携带新 Idempotency-Key 调用 POST /v1/auth/password/change，提交 oldPassword=PWD_VALID_8、newPassword=PWD_NEW_VALID、confirmPassword=PWD_NEW_VALID；4) 使用同一 token 再次调用 GET /v1/users。 |
| 预期结果 | 1) 登录返回 HTTP 200、code=0、data.passwordChangeRequired=true；2) 改密前 GET /v1/users 返回 HTTP 403、code=110007、message=须先修改密码；3) 改密返回 HTTP 200、code=0、data=null；4) 改密后 GET /v1/users 返回 HTTP 200、code=0、data.list 为数组。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-16；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-017 管理员重置密码后用户首次登录仅可改密与退出且改密后恢复权限

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-17 |
| 前置条件 | 启用用户 targetuser 具备 sys:user:list 权限；管理员已通过 POST /v1/users/{userId}/password-reset 将其密码重置为临时密码 PWD_TEMP_VALID（环境变量注入）。 |
| 操作步骤 | 1) 使用 targetuser 与 PWD_TEMP_VALID、有效验证码登录；2) 调用 GET /v1/users；3) 携带新 Idempotency-Key 调用 POST /v1/auth/password/change，提交 oldPassword=PWD_TEMP_VALID、newPassword=PWD_NEW_VALID、confirmPassword=PWD_NEW_VALID；4) 使用同一 token 再次调用 GET /v1/users。 |
| 预期结果 | 1) 登录返回 HTTP 200、code=0、data.passwordChangeRequired=true；2) 改密前 GET /v1/users 返回 HTTP 403、code=110007、message=须先修改密码；3) 改密返回 HTTP 200、code=0、data=null；4) 改密后 GET /v1/users 返回 HTTP 200、code=0、data.list 为数组。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-17；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-018 首次登录未修改密码直接访问用户管理被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-18 |
| 前置条件 | 新建用户 newuser 已使用初始密码首次登录成功且未修改密码，持有 passwordChangeRequired=true 的 token。 |
| 操作步骤 | 1) 使用该 token 调用 GET /v1/users?pageNum=1&pageSize=20；2) 使用该 token 调用 GET /v1/auth/session 检查标记。 |
| 预期结果 | 1) GET /v1/users 返回 HTTP 403、code=110007、message=须先修改密码、data=null；2) GET /v1/auth/session 返回 HTTP 200、code=0、data.passwordChangeRequired=true。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-18；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-019 登录失败阈值改为 4 次后第 5 次匹配密码登录被锁定

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-19 |
| 前置条件 | 管理员具备 sys:security-policy:update 权限；启用用户 userA 存在；默认策略 version=0。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 PUT /v1/auth/security-policy，提交 loginFailThreshold=4 其余默认合法值、version=0；2) userA 每次使用独立的新 captchaId 与匹配验证码，连续 4 次提交错误密码 PWD_WRONG_8；3) 第 5 次使用新 captchaId 与匹配验证码提交匹配密码 PWD_VALID_8；4) 查询 auth_credential.failed_attempt_count 与 lock_until_time。 |
| 预期结果 | 1) 策略保存返回 HTTP 200、code=0、data.loginFailThreshold=4、data.version=1；2) userA 前 4 次登录均返回 HTTP 401、code=110002，auth_credential.failed_attempt_count 依次为 1、2、3、4；3) 第 5 次登录返回 HTTP 401、code=110004、message 含账号已锁定且剩余分钟数大于 0，data=null，不生成会话；4) auth_credential.lock_until_time 非空，锁定截止时间为第 4 次失败时间加 15 分钟。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-19；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-020 登录空闲有效期改为 20 分钟后空闲 21 分钟访问被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-19 |
| 前置条件 | 管理员具备 sys:security-policy:update 权限；启用用户 userB 具备 sys:user:list 权限；默认策略 version=0。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 PUT /v1/auth/security-policy，提交 sessionIdleMinutes=20 其余默认合法值、version=0；2) userB 使用匹配密码与有效验证码登录成功；3) 测试时钟推进 21 分钟且不发起请求；4) 使用 userB 原 token 调用 GET /v1/users。 |
| 预期结果 | 1) 策略保存返回 HTTP 200、code=0、data.sessionIdleMinutes=20、data.version=1；2) 登录返回 HTTP 200、code=0、data.token 非空；3) 空闲 21 分钟后 GET /v1/users 返回 HTTP 401、code=100002、message=未认证或凭证已过期、data=null；4) auth_session.session_status=2（EXPIRED）。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-19；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-021 修改本人密码同键同参重放不重复改密且返回幂等重放头

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-13 |
| 前置条件 | 用户 zhangsan 已登录持有 token；PWD_OLD_VALID 为当前密码、PWD_NEW_VALID 为新密码；已用 Idempotency-Key=IDEM-PWD-021 调用 POST /v1/auth/password/change 成功。 |
| 操作步骤 | 1) 使用相同 Idempotency-Key=IDEM-PWD-021 与相同请求体（oldPassword=PWD_OLD_VALID、newPassword=PWD_NEW_VALID、confirmPassword=PWD_NEW_VALID）再次调用 POST /v1/auth/password/change；2) 查询操作审计 CHANGE_PASSWORD 记录数；3) 使用 PWD_NEW_VALID 登录并调用 GET /v1/auth/session。 |
| 预期结果 | 1) 重放返回 HTTP 200、code=0、data=null，响应头 Idempotent-Replay=true；2) 操作审计仅存在 1 条 CHANGE_PASSWORD 成功记录，不因重放新增记录；3) 使用 PWD_NEW_VALID 登录返回 HTTP 200、code=0。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-13；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-022 不同用户复用同一密码修改幂等键按冲突拒绝且不重放

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-13 |
| 前置条件 | 用户 zhangsan 与 lisi 均已登录且各自持有 token；zhangsan 已用 Idempotency-Key=IDEM-PWD-022 成功修改密码；lisi 提交合法改密请求时复用同一 Idempotency-Key=IDEM-PWD-022。 |
| 操作步骤 | 1) lisi 携带 Idempotency-Key=IDEM-PWD-022 调用 POST /v1/auth/password/change，提交 oldPassword=lisi 当前密码、newPassword=PWD_NEW_VALID、confirmPassword=PWD_NEW_VALID；2) 检查响应头与 lisi 原密码登录。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，响应头不含 Idempotent-Replay=true；2) lisi 原密码未被修改，使用 lisi 原密码登录返回 HTTP 200、code=0。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-13；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-023 安全策略保存携带过期版本返回乐观锁冲突且原值不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-01 |
| 前置条件 | 安全策略当前 version=1；管理员具备 sys:security-policy:update 权限；另一管理员已先保存使版本从 1 增至 2。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/auth/security-policy，提交合法全量 9 项策略、version=1；2) 调用 GET /v1/auth/security-policy。 |
| 预期结果 | 1) 返回 HTTP 409、code=100005、message=资源状态冲突、data=null；2) GET 返回的策略值与 version=2 均保持另一管理员保存后的值。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-01；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-024 安全策略保存缺失 Idempotency-Key 返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-01 |
| 前置条件 | 管理员具备 sys:security-policy:update 权限；当前策略 version=0。 |
| 操作步骤 | 1) 调用 PUT /v1/auth/security-policy，不携带 Idempotency-Key，提交合法全量 9 项策略与 version=0；2) 调用 GET /v1/auth/security-policy。 |
| 预期结果 | 1) 返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 策略保持默认值且 version=0。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-01；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-025 安全策略保存缺少必填字段或字段类型错误返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-02-01 |
| 前置条件 | 管理员具备 sys:security-policy:update 权限；当前策略 version=0。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/auth/security-policy，省略 passwordMinLength 字段，其余合法且 version=0；2) 另取新键将 passwordMaxLength 传为字符串 twenty，其余合法且 version=0；3) 调用 GET /v1/auth/security-policy。 |
| 预期结果 | 1) 两次请求均返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 策略保持默认值且 version=0。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-01；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

### TC-AUTH-02-026 安全策略保存同键同参重放与同键异参跨用户冲突幂等矩阵

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-02-01 |
| 前置条件 | 管理员 admin1 与 admin2 具备 sys:security-policy:update 权限；当前策略默认值 version=0；admin1 已用 Idempotency-Key=IDEM-POL-026 保存 passwordMinLength=9、version=0 成功使 version=1。 |
| 操作步骤 | 1) admin1 使用相同 Idempotency-Key=IDEM-POL-026 与相同完整策略请求体（version=0）再次调用 PUT /v1/auth/security-policy；2) admin1 使用 Idempotency-Key=IDEM-POL-026 但把 passwordRequiredCategories 改为 4 再次调用；3) admin2 使用 Idempotency-Key=IDEM-POL-026 提交合法策略保存请求；4) 查询 GET /v1/auth/security-policy 与 UPDATE_SECURITY_POLICY 成功审计数量。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.version=1 与首次相同且响应头 Idempotent-Replay=true；2) 步骤 2 与步骤 3 均返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，响应头不含 Idempotent-Replay=true；3) 最终策略 passwordMinLength=9、passwordRequiredCategories=3、version=1；4) UPDATE_SECURITY_POLICY 成功审计仅 1 条。 |
| 依据 | FEAT-AUTH-02 §6 AC-AUTH-02-01；API-RBAC-001 v1.2 §2.3 API-RBAC-001-02、API-RBAC-001-06 至 API-RBAC-001-08；API-RBAC-002 v1.1 §2.3 API-RBAC-002-01、API-RBAC-002-03、API-RBAC-002-04、API-RBAC-002-06；TD-RBAC-001 v1.8 §4.5；ADR-0004 |

## 3. 设计方法记录

- 等价类划分：正向类 11 条（TC-AUTH-02-001、TC-AUTH-02-005、TC-AUTH-02-009、TC-AUTH-02-011、TC-AUTH-02-013、TC-AUTH-02-015、TC-AUTH-02-016、TC-AUTH-02-017、TC-AUTH-02-019、TC-AUTH-02-020、TC-AUTH-02-021）；异常类 6 条（TC-AUTH-02-003、TC-AUTH-02-014、TC-AUTH-02-018、TC-AUTH-02-022、TC-AUTH-02-024、TC-AUTH-02-025）；权限类 1 条（TC-AUTH-02-004）；边界类 7 条（TC-AUTH-02-002、TC-AUTH-02-006、TC-AUTH-02-007、TC-AUTH-02-008、TC-AUTH-02-010、TC-AUTH-02-012、TC-AUTH-02-023）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-AUTH-02-002（未保存过安全策略时查询返回系统默认值）；TC-AUTH-02-006（新增用户设置 6 位密码因长度不足被拒绝）；TC-AUTH-02-007（新增用户设置仅含小写字母的 8 位密码因字符类别不足被拒绝）；TC-AUTH-02-008（新增用户设置 21 位密码因超过默认上限被拒绝）；TC-AUTH-02-010（密码设置满 90 天后登录成功但访问用户管理被拒绝）；TC-AUTH-02-012（密码最近修改距当前 89 天时访问用户管理成功）；TC-AUTH-02-023（安全策略保存携带过期版本返回乐观锁冲突且原值不变）。
- 状态迁移分析：TC-AUTH-02-011（密码过期用户修改本人密码成功后恢复用户管理访问并重算 90 天）；TC-AUTH-02-014（原密码不匹配、确认密码不一致或不满足策略时改密被拒绝且原密码保持不变）；TC-AUTH-02-015（初始超级管理员首次登录仅可改密与退出且改密后恢复全部权限）；TC-AUTH-02-016（新建用户首次登录仅可改密与退出且改密后恢复用户管理权限）；TC-AUTH-02-017（管理员重置密码后用户首次登录仅可改密与退出且改密后恢复权限）；TC-AUTH-02-018（首次登录未修改密码直接访问用户管理被拒绝）；TC-AUTH-02-019（登录失败阈值改为 4 次后第 5 次匹配密码登录被锁定）；TC-AUTH-02-021（修改本人密码同键同参重放不重复改密且返回幂等重放头）；TC-AUTH-02-023（安全策略保存携带过期版本返回乐观锁冲突且原值不变）。
- 条件组合分析：本特性无独立多条件组合场景，相关条件由筛选、排序、唯一性与层级校验用例覆盖。
- 异常注入与失败路径：本特性未设计下游依赖故障注入用例；异常/约束拒绝用例 6 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 26 条用例，分布为接口测试 25 条、集成测试 1 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-AUTH-02 | 19 | 19 | 26 | 15 | 11 | 12 | 7 | 6 | 1 |

覆盖结论：FEAT-AUTH-02 的 19 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 26 条用例全部通过（26/26，失败 0、阻塞 0、未执行 0），P0 15 条、P1 11 条全部通过。

**执行统计：** 用例总数 26，已执行 26，通过 26，失败 0，阻塞 0，未执行 0，通过率 100%；P0 15 条通过 15，P1 11 条通过 11。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0-revised.md`。

## 5. 未覆盖项

- 本特性 19 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`（BUG-RBAC-001 至 003）与 `docs/testing/rbac/rbac-20270102-bugs.md`（BUG-RBAC-004 至 011）；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-AUTH-02 的 19 条 AC 与 26 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：26 条用例结果全部改为「通过」并回填真实 JUnit 证据路径与执行统计（26/26 通过，失败 0、阻塞 0、未执行 0）；同步活动基线引用（活动 TR 替代版、API-RBAC-001 v1.2、API-RBAC-002 v1.1、TD-RBAC-001 v1.8、DB-RBAC-001 v1.10、周期缺陷登记），测试设计/结果不变 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
