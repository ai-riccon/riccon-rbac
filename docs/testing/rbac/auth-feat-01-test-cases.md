---
template_version: v4.0
version: v1.1
title: 登录认证与会话管理特性测试用例集
特性: FEAT-AUTH-01
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 登录认证与会话管理特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-AUTH-01《登录认证与会话管理特性》v1.0 第 4、6 节、API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003、DB-RBAC-001 v1.10 与《测试规范》。用例编号按 `TC-AUTH-01-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为实际 JUnit 测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-AUTH-01-001 | 验证码在有效期内首次登录成功且同一验证码复用被拒绝 | 接口-正向 | P0 | AC-AUTH-01-01 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#captchaWithinTtlLoginSucceedsAndReuseDenied | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-002 | 验证码生成 6 分钟后提交被拒绝且不生成会话 | 接口-边界 | P0 | AC-AUTH-01-02 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#captchaExpiredAfterSixMinutesRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-003 | 已使用过一次的验证码再次提交被拒绝 | 接口-异常 | P1 | AC-AUTH-01-03 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#usedCaptchaReuseRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-004 | 不匹配验证码与缺失验证码均被拒绝且不计入连续失败次数 | 接口-异常 | P0 | AC-AUTH-01-04 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#mismatchedOrMissingCaptchaRejectedWithoutFailCount | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-005 | 有效凭证登录成功并写入完整登录成功日志 | 接口-正向 | P0 | AC-AUTH-01-05 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#validCredentialsLoginSuccessWritesLoginLog | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-006 | 密码不匹配登录失败并累计一次连续失败 | 接口-异常 | P0 | AC-AUTH-01-06 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#wrongPasswordLoginFailsIncrementsFailCount | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-007 | 停用用户提交匹配密码与验证码被拒绝 | 接口-异常 | P1 | AC-AUTH-01-07 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#disabledUserLoginRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-008 | 不存在账号登录返回统一账号或密码错误且不生成会话 | 接口-异常 | P1 | AC-AUTH-01-08 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#missingAccountLoginRejectedWithGenericCredentialError | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-009 | 连续 5 次密码不匹配失败后第 6 次匹配密码仍被锁定拒绝 | 接口-异常 | P0 | AC-AUTH-01-09 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#lockedAfterFiveFailuresRejectsSixthCorrectPassword | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-010 | 锁定期内重试不延长锁定且满 15 分钟后登录成功并清零计数 | 接口-边界 | P0 | AC-AUTH-01-10 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#lockedRetryDoesNotExtendThenUnlocksAfterFifteenMinutes | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-011 | 连续 4 次失败后第 5 次匹配密码成功并清零计数 | 接口-边界 | P0 | AC-AUTH-01-11 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#fourFailuresThenCorrectLoginSucceedsAndResetsCount | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-012 | 连续空闲满 30 分钟后受保护操作被拒绝且原会话失效 | 接口-边界 | P0 | AC-AUTH-01-12 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#idleThirtyMinutesInvalidatesSession | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-013 | 每 10 分钟活动一次但自登录满 8 小时后访问被拒绝 | 接口-边界 | P0 | AC-AUTH-01-13 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#absoluteEightHoursInvalidatesEvenWithActivity | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-014 | 登录后 10 分钟内访问已授权受保护操作成功 | 接口-正向 | P1 | AC-AUTH-01-14 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#withinTenMinutesAuthorizedRequestSucceeds | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-015 | 退出登录后原会话访问被拒绝并新增退出登录日志 | 接口-正向 | P0 | AC-AUTH-01-15 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#logoutInvalidatesSessionAndWritesLogoutLog | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-016 | 具备权限管理员查询在线会话列表返回字段与分页顺序 | 接口-正向 | P1 | AC-AUTH-01-16 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#onlineSessionsListReturnsFieldsAndOrder | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-017 | 管理员按用户强制下线使目标全部会话失效并写双日志 | 接口-正向 | P0 | AC-AUTH-01-17 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#forceOfflineInvalidatesAllTargetSessionsAndWritesLogs | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-018 | 无在线会话管理权限查看与强制下线均被拒绝且目标会话保持在线 | 接口-权限 | P0 | AC-AUTH-01-18 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#onlineSessionListAndForceOfflineForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-019 | 同一账号 1 分钟内第 11 次登录被限流且窗口结束后恢复 | 接口-异常 | P0 | AC-AUTH-01-19 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#accountRateLimitEleventhRejectedAndWindowRecovers | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-020 | 同一来源地址 1 分钟内使用不同账号第 21 次登录被限流 | 接口-异常 | P0 | AC-AUTH-01-20 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#sourceIpRateLimitTwentyFirstRejectedAcrossAccounts | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-021 | API-RBAC-001 文档与 OpenAPI 3.1 契约一致 | 契约-正向 | P0 | AC-AUTH-01-05 | 通过 | com.riccon.rbac.contract.Api001AuthContractTest#openapiMatchesApiDoc | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-022 | 强制下线缺失或非法 Idempotency-Key 返回参数校验错误 | 接口-异常 | P1 | AC-AUTH-01-17 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#forceOfflineMissingOrInvalidIdempotencyKeyRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-023 | 强制下线同键同参重放返回首次响应并标记幂等重放 | 接口-正向 | P0 | AC-AUTH-01-17 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#forceOfflineSameKeyReplayReturnsFirstResponseWithReplayHeader | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-024 | 强制下线同键异参返回幂等冲突且不重放响应 | 接口-异常 | P0 | AC-AUTH-01-17 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#forceOfflineSameKeyDifferentBodyConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-025 | 不同认证用户复用同一幂等键强制下线按冲突拒绝且不重放 | 接口-异常 | P0 | AC-AUTH-01-17 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#forceOfflineCrossUserSameKeyConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-026 | Redis 不可用时认证入口失败关闭返回系统繁忙错误码 | 集成-异常 | P0 | AC-AUTH-01-05 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#redisUnavailableFailsClosedWith100007 | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUTH-01-027 | 强制下线事务中审计或登录日志写入失败整体回滚并返回内部错误 | 集成-异常 | P0 | AC-AUTH-01-17 | 通过 | com.riccon.rbac.auth.AuthSessionApiIT#forceOfflineTransactionRollbackOnLogWriteFailure | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-AUTH-01-001 验证码在有效期内首次登录成功且同一验证码复用被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-01 |
| 前置条件 | 启用用户 zhangsan 存在，密码夹具 PWD_VALID_8 经环境变量注入；安全策略为默认值；测试时钟位于登录请求可控范围。 |
| 操作步骤 | 1) POST /v1/auth/captcha 获取 captchaId 与 imageBase64，测试夹具记录 captchaId 对应验证码值；2) 测试时钟推进 4 分钟后 POST /v1/auth/login，提交 zhangsan、PWD_VALID_8、该 captchaId 与匹配验证码；3) 使用同一 captchaId 与同一验证码再次 POST /v1/auth/login；4) 以 sys:audit:query 权限查询 GET /v1/audit/login-logs?loginAccount=zhangsan&eventType=LOGIN_SUCCESS。 |
| 预期结果 | 1) captcha 接口返回 HTTP 200、code=0、data.captchaId 非空、data.imageBase64 非空、data.expireSeconds=300；2) 登录返回 HTTP 200、code=0、data.token 非空、data.expiresAt 等于登录时刻加 8 小时且带 +08:00 偏移、data.passwordChangeRequired=false、data.passwordExpired=false、data.user.loginAccount 为 z***n；3) 再次登录返回 HTTP 400、code=110001、message=验证码无效或已过期、data=null；4) 登录日志存在 eventType=LOGIN_SUCCESS、resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-01；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-002 验证码生成 6 分钟后提交被拒绝且不生成会话

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-02 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_VALID_8 已注入；默认验证码有效期 5 分钟。 |
| 操作步骤 | 1) POST /v1/auth/captcha；2) 测试时钟推进 6 分钟；3) POST /v1/auth/login 提交 zhangsan、PWD_VALID_8 与该 captchaId 对应的匹配验证码；4) 检查 auth_session 行数与响应。 |
| 预期结果 | 1) captcha 返回 HTTP 200、code=0；2) 登录返回 HTTP 400、code=110001、message=验证码无效或已过期、data=null；3) 该请求未新增 auth_session 行，未返回 token；4) 登录日志新增 eventType=LOGIN_FAILURE、resultStatus=FAILURE 的记录。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-02；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-003 已使用过一次的验证码再次提交被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-01-03 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_VALID_8 已注入；已获取一个有效 captchaId。 |
| 操作步骤 | 1) 使用该 captchaId、匹配验证码、zhangsan 与 PWD_VALID_8 调用 POST /v1/auth/login；2) 在 1 分钟内再次使用同一 captchaId 与同一验证码提交 POST /v1/auth/login；3) 查询登录日志。 |
| 预期结果 | 1) 首次登录返回 HTTP 200、code=0、data.token 非空，auth_session 新增 1 条 ACTIVE 记录；2) 第二次提交返回 HTTP 400、code=110001、message=验证码无效或已过期、data=null，未生成新会话；3) 第二次请求新增 eventType=LOGIN_FAILURE、resultStatus=FAILURE 的登录日志。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-03；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-004 不匹配验证码与缺失验证码均被拒绝且不计入连续失败次数

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-04 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_VALID_8 已注入；分别获取两个有效 captchaId；当前 auth_credential 连续失败计数为 0。 |
| 操作步骤 | 1) POST /v1/auth/login 提交 zhangsan、PWD_VALID_8、有效 captchaId 与不匹配的 captchaCode；2) 另取一个有效 captchaId，POST /v1/auth/login 提交 zhangsan、PWD_VALID_8，但不提交 captchaId 与 captchaCode；3) 查询 auth_credential 连续失败计数与登录日志。 |
| 预期结果 | 1) 两次请求均返回 HTTP 400、code=110001、message=验证码无效或已过期、data=null，均不返回 token；2) 未新增 auth_session 且未新增 eventType=LOGIN_SUCCESS 的登录日志；3) 两次请求各新增一条 eventType=LOGIN_FAILURE、resultStatus=FAILURE 的登录日志；4) 连续登录失败计数保持 0。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-04；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-005 有效凭证登录成功并写入完整登录成功日志

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-05 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_VALID_8 已注入；已获取有效验证码；登录来源地址为 10.0.0.1。 |
| 操作步骤 | 1) POST /v1/auth/login 提交 zhangsan、PWD_VALID_8、匹配 captchaId 与 captchaCode；2) 以具备 sys:audit:query 的管理员调用 GET /v1/audit/login-logs?loginAccount=zhangsan&eventType=LOGIN_SUCCESS。 |
| 预期结果 | 1) 登录返回 HTTP 200、code=0、data.token 非空，auth_session 新增 1 条状态为 ACTIVE 的记录；2) 登录日志新增 1 条记录，字段 loginAccount=z***n、eventType=LOGIN_SUCCESS、resultStatus=SUCCESS、operateTime 非空、sourceIp=10.0.0.1、failureReason 为空字符串。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-05；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-006 密码不匹配登录失败并累计一次连续失败

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-06 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_VALID_8 已注入；已获取有效验证码；当前连续失败计数为 0。 |
| 操作步骤 | 1) POST /v1/auth/login 提交 zhangsan、PWD_WRONG_8、匹配 captchaId 与 captchaCode；2) 查询登录日志与 auth_credential 连续失败计数。 |
| 预期结果 | 1) 返回 HTTP 401、code=110002、message=账号或密码错误、data=null，不返回 token，auth_session 不新增；2) 登录日志新增 eventType=LOGIN_FAILURE、resultStatus=FAILURE、failureReason=密码错误；3) 连续失败计数变为 1。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-06；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-007 停用用户提交匹配密码与验证码被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-01-07 |
| 前置条件 | 用户 lisi 状态为 DISABLED，密码夹具 PWD_VALID_8 匹配其凭证；已获取有效验证码。 |
| 操作步骤 | 1) POST /v1/auth/login 提交 lisi、PWD_VALID_8、匹配 captchaId 与 captchaCode；2) 查询 auth_session 与登录日志。 |
| 预期结果 | 1) 返回 HTTP 401、code=110003、message=账号已停用、data=null；2) 不生成 token 与 auth_session；3) 登录日志新增 eventType=LOGIN_FAILURE、resultStatus=FAILURE、failureReason=账号已停用。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-07；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-008 不存在账号登录返回统一账号或密码错误且不生成会话

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-01-08 |
| 前置条件 | 系统中不存在登录账号 test_missing；已获取有效验证码。 |
| 操作步骤 | 1) POST /v1/auth/login 提交 test_missing、任意构造密码、匹配 captchaId 与 captchaCode；2) 查询登录日志。 |
| 预期结果 | 1) 返回 HTTP 401、code=110002、message=账号或密码错误、data=null；2) 不生成会话；3) 登录日志新增 eventType=LOGIN_FAILURE、resultStatus=FAILURE、failureReason 非空的记录；4) 响应与日志均不暴露 test_missing 账号不存在。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-08；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-009 连续 5 次密码不匹配失败后第 6 次匹配密码仍被锁定拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-09 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_VALID_8 与 PWD_WRONG_8 已注入；默认失败阈值 5 次、锁定时长 15 分钟；每次失败请求使用独立有效验证码。 |
| 操作步骤 | 1) 连续 5 次 POST /v1/auth/login 提交错误密码 PWD_WRONG_8；2) 第 6 次使用新验证码提交 zhangsan、PWD_VALID_8；3) 查询 auth_credential.lock_until_time 与登录日志。 |
| 预期结果 | 1) 前 5 次均返回 HTTP 401、code=110002，auth_credential.failed_attempt_count 从 1 递增至 5 并在第 5 次后锁定；2) 第 6 次返回 HTTP 401、code=110004、message 为账号已锁定，剩余 15 分钟、data=null，不生成会话；3) auth_credential.lock_until_time 等于第 5 次失败时间加 15 分钟；登录日志新增结果失败且失败原因为账号已锁定。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-09；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-010 锁定期内重试不延长锁定且满 15 分钟后登录成功并清零计数

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-10 |
| 前置条件 | 启用用户 zhangsan 已因连续 5 次密码错误处于锁定状态，锁定截止时间为 T0+15 分钟；PWD_VALID_8 已注入。 |
| 操作步骤 | 1) 在 T0+5 分钟使用新有效验证码提交 zhangsan、PWD_VALID_8；2) 记录本次响应的剩余分钟数与 auth_credential.lock_until_time；3) 测试时钟推进至 T0+15 分钟后使用新验证码再次提交 zhangsan、PWD_VALID_8；4) 查询 auth_credential.failed_attempt_count。 |
| 预期结果 | 1) T0+5 分钟请求返回 HTTP 401、code=110004、message 含剩余 10 分钟、data=null；2) auth_credential.lock_until_time 仍为 T0+15 分钟，不后延；3) T0+15 分钟请求返回 HTTP 200、code=0、data.token 非空；4) auth_credential.failed_attempt_count=0。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-10；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-011 连续 4 次失败后第 5 次匹配密码成功并清零计数

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-11 |
| 前置条件 | 启用用户 zhangsan 存在，默认失败阈值 5 次；PWD_VALID_8 与 PWD_WRONG_8 已注入。 |
| 操作步骤 | 1) 连续 4 次提交错误密码 PWD_WRONG_8（每次新验证码）并断言 auth_credential.failed_attempt_count 依次为 1、2、3、4；2) 第 5 次提交 PWD_VALID_8 与有效验证码；3) 再次提交 PWD_WRONG_8 与有效验证码；4) 查询 auth_credential.failed_attempt_count。 |
| 预期结果 | 1) 第 5 次登录返回 HTTP 200、code=0、data.token 非空；2) 登录成功后 auth_credential.failed_attempt_count=0；3) 随后一次密码错误登录返回 HTTP 401、code=110002；4) auth_credential.failed_attempt_count 重置为 1，账号未锁定。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-11；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-012 连续空闲满 30 分钟后受保护操作被拒绝且原会话失效

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-12 |
| 前置条件 | 用户 zhangsan 已登录且持有有效 token；默认空闲有效期 30 分钟；用户具有 sys:user:list 权限。 |
| 操作步骤 | 1) 登录成功后不再发起任何请求，测试时钟推进 30 分钟；2) 使用原 token 请求 GET /v1/users；3) 调用 GET /v1/auth/session 复核原 token。 |
| 预期结果 | 1) GET /v1/users 返回 HTTP 401、code=100002、message=未认证或凭证已过期、data=null；2) GET /v1/auth/session 返回 HTTP 401、code=100002；3) auth_session.session_status=2（EXPIRED）且 invalid_time 非空，Redis 活跃索引无该 token 对应会话。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-12；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-013 每 10 分钟活动一次但自登录满 8 小时后访问被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-13 |
| 前置条件 | 用户 zhangsan 登录成功，token 有效；默认绝对有效期 8 小时。 |
| 操作步骤 | 1) 在登录后第 10、20、30、40、50、60、70 分钟以及之后每 10 分钟调用 GET /v1/auth/session 保持活动，直到第 470 分钟；2) 在登录后恰好第 480 分钟使用同一 token 调用 GET /v1/users（具备 sys:user:list）。 |
| 预期结果 | 1) 第 10 至第 470 分钟调用 GET /v1/auth/session 均返回 HTTP 200、code=0；2) 第 480 分钟调用 GET /v1/users 返回 HTTP 401、code=100002、message=未认证或凭证已过期、data=null；3) 原 token 不可继续使用。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-13；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-014 登录后 10 分钟内访问已授权受保护操作成功

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-01-14 |
| 前置条件 | 用户 zhangsan 具有 sys:user:list 权限且已登录成功。 |
| 操作步骤 | 1) 登录成功后测试时钟推进 10 分钟；2) 使用 token 调用 GET /v1/users；3) 检查响应 data 与 auth_session 最后活动时间。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.total 为非负整数、data.list 为数组；2) 响应不包含 password 字段；3) auth_session 最后活动时间刷新为本次请求时间（按不超过 60 秒节流写回）。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-14；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-015 退出登录后原会话访问被拒绝并新增退出登录日志

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-15 |
| 前置条件 | 用户 zhangsan 已登录成功并持有有效 token。 |
| 操作步骤 | 1) POST /v1/auth/logout，携带该 token；2) 使用原 token 调用 GET /v1/users；3) 查询登录日志 eventType=LOGOUT。 |
| 预期结果 | 1) 退出接口返回 HTTP 200、code=0、message=success、data=null；2) 原 token 调用 GET /v1/users 返回 HTTP 401、code=100002、message=未认证或凭证已过期；3) 登录日志新增 1 条 eventType=LOGOUT、resultStatus=SUCCESS、loginAccount=z***n 的记录。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-15；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-016 具备权限管理员查询在线会话列表返回字段与分页顺序

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-01-16 |
| 前置条件 | 存在多个在线会话：用户 zhangsan 与 lisi 已登录，登录时间不同；管理员 admin 具有 sys:session:list 权限。 |
| 操作步骤 | 1) 使用 admin token 调用 GET /v1/auth/online-sessions?pageNum=1&pageSize=20；2) 解析 data.list 字段与顺序。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.total 大于等于 2、data.list 为数组；2) 每项包含 userId、loginAccount（脱敏为 z***n 或 l***i）、loginTime、lastActiveTime、sourceIp；3) 按 loginTime 降序、userId 升序排列；4) 响应不包含 token 明文。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-16；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-017 管理员按用户强制下线使目标全部会话失效并写双日志

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-17 |
| 前置条件 | 用户 zhangsan 在两个不同客户端登录并持有 token1 与 token2；管理员 admin 具有 sys:session:force-logout 权限；auth_session 中 zhangsan 在线会话数为 2。 |
| 操作步骤 | 1) admin 携带新 Idempotency-Key 调用 POST /v1/auth/force-offline，请求体 userId=zhangsan 的用户标识；2) 使用 token1 与 token2 分别调用 GET /v1/users；3) 查询登录日志 FORCE_LOGOUT 与操作审计 FORCE_LOGOUT。 |
| 预期结果 | 1) 强制下线返回 HTTP 200、code=0、data.userId 等于目标用户标识、data.invalidatedSessionCount=2；2) token1 与 token2 调用 GET /v1/users 均返回 HTTP 401、code=100002；3) 登录日志新增 1 条 eventType=FORCE_LOGOUT、resultStatus=SUCCESS、loginAccount=z***n、operatorId 为 admin 用户标识、operatorAccount=a***n、operateTime 与 sourceIp 非空；4) 操作审计新增 1 条 moduleType=AUTH、operationType=FORCE_LOGOUT、targetType=USER、targetId 为目标用户标识、resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-17；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-018 无在线会话管理权限查看与强制下线均被拒绝且目标会话保持在线

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-18 |
| 前置条件 | 普通用户 lisi 已登录但不具备 sys:session:list 与 sys:session:force-logout 权限；目标用户 zhangsan 存在在线会话。 |
| 操作步骤 | 1) lisi 调用 GET /v1/auth/online-sessions；2) lisi 携带新 Idempotency-Key 调用 POST /v1/auth/force-offline，请求体 userId 为 zhangsan 用户标识；3) 使用 zhangsan 原 token 调用 GET /v1/auth/session。 |
| 预期结果 | 1) 在线会话列表返回 HTTP 403、code=100003、message=无操作权限、data=null；2) 强制下线返回 HTTP 403、code=100003、message=无操作权限、data=null；3) zhangsan 原 token 调用 GET /v1/auth/session 返回 HTTP 200、code=0，会话保持 ACTIVE。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-18；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-019 同一账号 1 分钟内第 11 次登录被限流且窗口结束后恢复

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-19 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_VALID_8 已注入；默认账号频率阈值 10 次/分钟。 |
| 操作步骤 | 1) 在 1 分钟窗口内对 zhangsan 连续发送 10 次 POST /v1/auth/login（每次使用不同有效 captchaId 与不匹配 captchaCode，确保不生成会话）；2) 第 11 次使用匹配密码 PWD_VALID_8 与新有效验证码提交；3) 查询登录日志；4) 测试时钟推进超过 1 分钟窗口后再次提交匹配密码与有效验证码；5) 验证第 11 次未生成会话。 |
| 预期结果 | 1) 第 11 次返回 HTTP 429、code=110005、message=请求过于频繁，请稍后重试、data=null；2) 第 11 次不校验密码、不生成会话，登录日志新增 eventType=LOGIN_FAILURE、resultStatus=FAILURE、failureReason=请求过于频繁的记录；3) 第 11 次不计入连续失败次数；4) 窗口结束后登录返回 HTTP 200、code=0、data.token 非空。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-19；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-020 同一来源地址 1 分钟内使用不同账号第 21 次登录被限流

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-20 |
| 前置条件 | 存在 20 个启用测试用户并已获取有效验证码；请求来源地址固定为 10.0.0.9；来源地址频率阈值 20 次/分钟。 |
| 操作步骤 | 1) 在同一来源地址、1 分钟窗口内使用 20 个不同账号依次发送 POST /v1/auth/login；2) 第 21 次使用第 21 个启用账号与有效验证码提交登录；3) 检查第 21 次响应与 auth_session。 |
| 预期结果 | 1) 第 21 次返回 HTTP 429、code=110005、message=请求过于频繁，请稍后重试、data=null；2) 第 21 次未生成 token 与 auth_session；3) 登录日志新增对应 eventType=LOGIN_FAILURE、resultStatus=FAILURE、failureReason=请求过于频繁的记录。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-20；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-021 API-RBAC-001 文档与 OpenAPI 3.1 契约一致

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 契约-正向；契约测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-05 |
| 前置条件 | API-RBAC-001 v1.2 文档与 rbac-api-001-auth-revised-v2.openapi.yaml 位于同一设计目录且可解析。 |
| 操作步骤 | 1) 测试读取 API-RBAC-001 §1 接口总览、§2.2/§2.3 及 `rbac-api-001-auth-revised-v2.openapi.yaml`；2) 解析 OpenAPI 3.1 文件，校验 openapi=3.1.0、info.version=1.2.0、x-api-doc 指向活动文档、统一信封四字段与禁止别名；3) 校验 `/v1/auth/captcha`（createCaptcha）与 `/v1/auth/login`（login）路径/方法/operationId、x-idempotent=false、security=[]、错误码枚举与文档关键字段声明；4) 校验 CaptchaResponse、LoginRequest、LoginResponse、LoginUser 的必填字段与属性；5) 其余认证接口（退出登录、在线会话、强制下线、密码修改等）的契约路径、权限与运行时边界由既有接口/安全测试用例覆盖，本契约测试不重复执行。 |
| 预期结果 | 1) OpenAPI 解析通过且 openapi=3.1.0、info.version=1.2.0、x-api-doc 指向活动文档，统一信封四字段为 code/message/data/traceId 且禁止别名含 trace_id/requestId/x-request-id；2) captcha/login 路径、方法、operationId 为 POST /v1/auth/captcha createCaptcha 与 POST /v1/auth/login login，均 x-idempotent=false 且 security=[]，文档包含 API-RBAC-001-01/02 与错误码 100001/100007/100500/110001 至 110005；3) captcha 错误码集合为 100007/100500/110005，login 错误码集合为 100001/100007/100500/110001 至 110005 且响应键含 200/400/401/429/500，CaptchaResponse/LoginRequest/LoginResponse/LoginUser 字段声明与契约一致；4) 本契约测试不执行运行时负向/权限调用，对应参数限制与权限边界由接口测试用例覆盖，不将未执行步骤记为通过。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-05；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-022 强制下线缺失或非法 Idempotency-Key 返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUTH-01-17 |
| 前置条件 | 管理员 admin 具备 sys:session:force-logout 权限；目标用户 zhangsan 存在；请求体 userId 合法。 |
| 操作步骤 | 1) admin 调用 POST /v1/auth/force-offline，不携带 Idempotency-Key 请求头；2) admin 携带长度 7 的 Idempotency-Key（如 key007x）再次调用；3) admin 携带长度 65 的 Idempotency-Key 再次调用；4) 使用 zhangsan 原 token 调用 GET /v1/auth/session。 |
| 预期结果 | 1) 三次请求均返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 不新增强制下线日志或审计记录；3) zhangsan 原 token 调用 GET /v1/auth/session 返回 HTTP 200、code=0，会话保持在线。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-17；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-023 强制下线同键同参重放返回首次响应并标记幂等重放

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-17 |
| 前置条件 | 管理员 admin 具备 sys:session:force-logout 与 sys:audit:query 权限；用户 zhangsan 存在 2 个在线会话；admin 生成 Idempotency-Key=IDEM-FO-023。 |
| 操作步骤 | 1) admin 首次调用 POST /v1/auth/force-offline，请求体 userId=zhangsan 标识，携带 Idempotency-Key=IDEM-FO-023；2) admin 使用相同键与相同请求体再次调用；3) 查询登录日志 FORCE_LOGOUT 数量与操作审计 FORCE_LOGOUT 数量。 |
| 预期结果 | 1) 首次与第二次均返回 HTTP 200、code=0，data 均为同一 userId 与 invalidatedSessionCount=2；2) 第二次响应头 Idempotent-Replay=true，首次响应无该头或该头为 false；3) 登录日志新增 1 条 FORCE_LOGOUT、操作审计新增 1 条 FORCE_LOGOUT，未因重放增加第二条记录。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-17；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-024 强制下线同键异参返回幂等冲突且不重放响应

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-17 |
| 前置条件 | 管理员 admin 具备 sys:session:force-logout 权限；存在用户 zhangsan 与 lisi；已完成一次 Idempotency-Key=IDEM-FO-024、请求体 userId=zhangsan 标识的强制下线。 |
| 操作步骤 | 1) admin 使用 Idempotency-Key=IDEM-FO-024 再次调用 POST /v1/auth/force-offline，请求体改为 userId=lisi 标识；2) 查询 lisi 在线会话状态。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，响应头不含 Idempotent-Replay=true；2) lisi 的在线会话未被强制下线，仍可调用 GET /v1/auth/session 返回 HTTP 200。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-17；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-025 不同认证用户复用同一幂等键强制下线按冲突拒绝且不重放

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-17 |
| 前置条件 | 管理员 admin1 与 admin2 均具备 sys:session:force-logout 权限；admin1 已用 Idempotency-Key=IDEM-FO-025 对 zhangsan 执行强制下线得到 HTTP 200；admin2 生成同名键 IDEM-FO-025。 |
| 操作步骤 | 1) admin2 使用 Idempotency-Key=IDEM-FO-025 调用 POST /v1/auth/force-offline，请求体 userId=zhangsan 标识；2) 检查响应头与响应体。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null；2) 响应头不含 Idempotent-Replay=true，不重放 admin1 的首次响应 data.userId 与 invalidatedSessionCount。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-17；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-026 Redis 不可用时认证入口失败关闭返回系统繁忙错误码

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-异常；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-05 |
| 前置条件 | 集成环境使用 Testcontainers 启动真实 MySQL 与 Redis；启用用户 zhangsan 与有效验证码夹具就绪；测试夹具可在用例执行中停止 Redis 容器并在结束后恢复。 |
| 操作步骤 | 1) 调用 POST /v1/auth/captcha 确认 200；2) 使用 zhangsan、PWD_VALID_8 与该 captchaId 匹配验证码调用 POST /v1/auth/login 并保存返回的有效 token；3) 停止 Redis 容器并确认端口不可用；4) 调用 POST /v1/auth/captcha、POST /v1/auth/login（有效账号与匹配密码）与携带步骤 2 token 的 GET /v1/auth/session；5) 恢复 Redis 容器。 |
| 预期结果 | 1) 步骤 1 captcha 与步骤 2 登录均返回 HTTP 200、code=0，步骤 2 返回非空 token 且 auth_session 新增 1 条 ACTIVE 记录；2) 停止 Redis 后步骤 4 的三次请求均返回 HTTP 500、code=100007、message=系统繁忙，请稍后重试、data=null；3) 步骤 4 登录请求不生成 token 与 auth_session 记录，会话校验拒绝放行；4) 恢复 Redis 后再次调用 captcha 返回 HTTP 200、code=0。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-05；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

### TC-AUTH-01-027 强制下线事务中审计或登录日志写入失败整体回滚并返回内部错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-异常；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUTH-01-17 |
| 前置条件 | 管理员 admin 具备 sys:session:force-logout 权限；用户 zhangsan 存在在线会话 1 个、原 token 有效；测试夹具通过故障钩子在强制下线事务写登录日志时抛出数据库异常一次。 |
| 操作步骤 | 1) admin 携带新 Idempotency-Key 调用 POST /v1/auth/force-offline，请求体 userId=zhangsan 标识；2) 查询 auth_session 状态与登录日志、操作审计新增数量；3) 使用 zhangsan 原 token 调用 GET /v1/auth/session。 |
| 预期结果 | 1) 强制下线返回 HTTP 500、code=100500、message=系统内部错误、data=null；2) auth_session 仍为 session_status=1（ACTIVE），未标记 FORCED_OFFLINE 或 INVALIDATED，登录日志与操作审计均未新增 FORCE_LOGOUT 记录；3) zhangsan 原 token 调用 GET /v1/auth/session 返回 HTTP 200、code=0，强制下线不生效。 |
| 依据 | FEAT-AUTH-01 §6 AC-AUTH-01-17；API-RBAC-001 v1.2 §2.3 API-RBAC-001-01 至 API-RBAC-001-09；TD-RBAC-001 v1.8 §4.5；ADR-0003 |

## 3. 设计方法记录

- 等价类划分：正向类 7 条（TC-AUTH-01-001、TC-AUTH-01-005、TC-AUTH-01-014、TC-AUTH-01-015、TC-AUTH-01-016、TC-AUTH-01-017、TC-AUTH-01-023）；异常类 13 条（TC-AUTH-01-003、TC-AUTH-01-004、TC-AUTH-01-006、TC-AUTH-01-007、TC-AUTH-01-008、TC-AUTH-01-009、TC-AUTH-01-019、TC-AUTH-01-020、TC-AUTH-01-022、TC-AUTH-01-024、TC-AUTH-01-025、TC-AUTH-01-026、TC-AUTH-01-027）；权限类 1 条（TC-AUTH-01-018）；边界类 5 条（TC-AUTH-01-002、TC-AUTH-01-010、TC-AUTH-01-011、TC-AUTH-01-012、TC-AUTH-01-013）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-AUTH-01-002（验证码生成 6 分钟后提交被拒绝且不生成会话）；TC-AUTH-01-010（锁定期内重试不延长锁定且满 15 分钟后登录成功并清零计数）；TC-AUTH-01-011（连续 4 次失败后第 5 次匹配密码成功并清零计数）；TC-AUTH-01-012（连续空闲满 30 分钟后受保护操作被拒绝且原会话失效）；TC-AUTH-01-013（每 10 分钟活动一次但自登录满 8 小时后访问被拒绝）。
- 状态迁移分析：TC-AUTH-01-007（停用用户提交匹配密码与验证码被拒绝）；TC-AUTH-01-009（连续 5 次密码不匹配失败后第 6 次匹配密码仍被锁定拒绝）；TC-AUTH-01-010（锁定期内重试不延长锁定且满 15 分钟后登录成功并清零计数）；TC-AUTH-01-015（退出登录后原会话访问被拒绝并新增退出登录日志）；TC-AUTH-01-017（管理员按用户强制下线使目标全部会话失效并写双日志）；TC-AUTH-01-018（无在线会话管理权限查看与强制下线均被拒绝且目标会话保持在线）；TC-AUTH-01-019（同一账号 1 分钟内第 11 次登录被限流且窗口结束后恢复）；TC-AUTH-01-022（强制下线缺失或非法 Idempotency-Key 返回参数校验错误）；TC-AUTH-01-023（强制下线同键同参重放返回首次响应并标记幂等重放）；TC-AUTH-01-024（强制下线同键异参返回幂等冲突且不重放响应）；TC-AUTH-01-025（不同认证用户复用同一幂等键强制下线按冲突拒绝且不重放）；TC-AUTH-01-027（强制下线事务中审计或登录日志写入失败整体回滚并返回内部错误）。
- 条件组合分析：TC-AUTH-01-016（具备权限管理员查询在线会话列表返回字段与分页顺序）。
- 异常注入与失败路径：TC-AUTH-01-026（Redis 不可用时认证入口失败关闭返回系统繁忙错误码）；TC-AUTH-01-027（强制下线事务中审计或登录日志写入失败整体回滚并返回内部错误）；异常/约束拒绝用例 13 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 27 条用例，分布为接口测试 24 条、契约测试 1 条、集成测试 2 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit/Playwright 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-AUTH-01 | 20 | 20 | 27 | 21 | 6 | 8 | 5 | 13 | 1 |

覆盖结论：FEAT-AUTH-01 的 20 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 27 条用例全部通过（27/27，失败 0、阻塞 0、未执行 0），P0 21 条、P1 6 条全部通过。

**执行统计：** 用例总数 27，已执行 27，通过 27，失败 0，阻塞 0，未执行 0，通过率 100%；P0 21 条通过 21，P1 6 条通过 6。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0-revised.md`。

## 5. 未覆盖项

- 本特性 20 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`（BUG-RBAC-001 至 003）与 `docs/testing/rbac/rbac-20270102-bugs.md`（BUG-RBAC-004 至 011）；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-AUTH-01 的 20 条 AC 与 27 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：27 条用例结果全部改为「通过」并回填真实 JUnit 证据路径与执行统计（27/27 通过，失败 0、阻塞 0、未执行 0）；同步活动基线引用（活动 TR 替代版、API-RBAC-001 v1.2/TD v1.8/DB v1.10 与 OpenAPI revised-v2 文件名、周期缺陷登记）；TC-AUTH-01-021 步骤/预期按实际 Api001AuthContractTest 断言范围校正，不将未执行运行时/其余 7 接口检查记为通过，测试结果/证据不变 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
