---
template_version: v4.0
version: v1.1
title: 操作审计与登录日志特性测试用例集
特性: FEAT-AUDIT-01
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 操作审计与登录日志特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-AUDIT-01《操作审计与登录日志特性》v1.0 第 4、6 节、API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009、DB-RBAC-001 v1.10 与《测试规范》。用例编号按 `TC-AUDIT-01-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为实际 JUnit 测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-AUDIT-01-001 | 用户登录成功后新增登录成功日志且字段完整 | 接口-正向 | P1 | AC-AUDIT-01-01 | 通过 | com.riccon.rbac.audit.AuditApiIT#loginSuccessWritesCompleteLoginLog | .sdlc/evidence/TASK-DEPT-01-03-junit.xml、.sdlc/evidence/TASK-AUDIT-01-03-junit.xml、.sdlc/evidence/e2e/a11y/a11y-report.json |
| TC-AUDIT-01-002 | 密码不匹配登录失败后新增登录失败日志且失败原因为密码错误 | 接口-异常 | P1 | AC-AUDIT-01-02 | 通过 | com.riccon.rbac.audit.AuditApiIT#loginFailureWritesPasswordErrorReason | .sdlc/evidence/TASK-DEPT-01-03-junit.xml、.sdlc/evidence/TASK-AUDIT-01-03-junit.xml、.sdlc/evidence/e2e/a11y/a11y-report.json |
| TC-AUDIT-01-003 | 用户退出登录后新增退出登录日志 | 接口-正向 | P1 | AC-AUDIT-01-03 | 通过 | com.riccon.rbac.audit.AuditApiIT#logoutWritesLogoutLoginLog | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-004 | 管理员强制下线后新增强制下线登录日志与操作审计 | 接口-正向 | P0 | AC-AUDIT-01-03 | 通过 | com.riccon.rbac.audit.AuditApiIT#forceOfflineWritesLoginLogAndOperationAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-005 | 管理员新增用户成功后生成包含变更后值的操作审计 | 接口-正向 | P0 | AC-AUDIT-01-04 | 通过 | com.riccon.rbac.audit.AuditApiIT#createUserWritesOperationAuditWithAfterValue | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-006 | 管理员修改角色权限后操作审计记录变更前后值差异 | 接口-正向 | P1 | AC-AUDIT-01-05 | 通过 | com.riccon.rbac.audit.AuditApiIT#assignRoleMenusAuditRecordsBeforeAfterDiff | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-007 | 管理员删除字典项成功后操作审计记录删除前值 | 接口-正向 | P1 | AC-AUDIT-01-05 | 通过 | com.riccon.rbac.audit.AuditApiIT#deleteDictItemAuditRecordsBeforeValue | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-008 | 重置密码策略变更普通改密与强制改密均写入操作审计且不含密码值 | 接口-正向 | P0 | AC-AUDIT-01-06 | 通过 | com.riccon.rbac.audit.AuditApiIT#passwordResetPolicyChangeAndBothChangePasswordAuditedWithoutSecrets | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-009 | 删除根部门失败后生成失败操作审计且记录根部门不可删除原因 | 接口-异常 | P1 | AC-AUDIT-01-07 | 通过 | com.riccon.rbac.audit.AuditApiIT#failedDeleteRootDeptWritesFailureAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-010 | 用户停用参数停用角色数据范围修改分别生成变更前后值审计 | 接口-正向 | P1 | AC-AUDIT-01-08 | 通过 | com.riccon.rbac.audit.AuditApiIT#disableUserDisableParamUpdateRoleScopeAuditBeforeAfter | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-011 | 操作审计按时间范围操作人模块操作类型结果组合筛选并倒序返回 | 接口-正向 | P0 | AC-AUDIT-01-09 | 通过 | com.riccon.rbac.audit.AuditApiIT#operationLogsCombinedFiltersAndDescendingOrder | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-012 | 登录日志按账号结果事件类型筛选仅返回匹配失败登录记录 | 接口-权限 | P1 | AC-AUDIT-01-10 | 通过 | com.riccon.rbac.audit.AuditApiIT#loginLogsFilterByAccountFailureAndEventType | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-013 | 登录日志按账号与退出事件类型筛选仅返回退出登录记录 | 接口-正向 | P1 | AC-AUDIT-01-10 | 通过 | com.riccon.rbac.audit.AuditApiIT#loginLogsFilterByAccountAndEventLogout | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-014 | 登录日志按操作时间范围筛选返回范围内两条记录 | 接口-正向 | P1 | AC-AUDIT-01-10 | 通过 | com.riccon.rbac.audit.AuditApiIT#loginLogsFilterByOperateTimeRange | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-015 | 登录日志按来源地址筛选返回两条匹配记录 | 接口-正向 | P1 | AC-AUDIT-01-10 | 通过 | com.riccon.rbac.audit.AuditApiIT#loginLogsFilterBySourceIpReturnsTwo | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-016 | 无审计日志查询权限用户访问操作审计与登录日志均被拒绝 | 接口-权限 | P0 | AC-AUDIT-01-10 | 通过 | com.riccon.rbac.audit.AuditApiIT#auditQueryForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-017 | 操作审计与登录日志各 25 条时按每页 10 条分三页返回且跨页无重复遗漏 | 接口-边界 | P0 | AC-AUDIT-01-11 | 通过 | com.riccon.rbac.audit.AuditApiIT#auditPagination25RowsReturns10And5AcrossThreePages | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-018 | 具备导出权限管理员按条件导出操作审计成功且 CSV 保留完整操作人账号并写导出审计 | 接口-正向 | P0 | AC-AUDIT-01-12 | 通过 | com.riccon.rbac.audit.AuditApiIT#exportOperationLogsCsvRetainsFullOperatorAndWritesAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-019 | 具备导出权限管理员按条件导出登录日志成功且 CSV 保留完整账号并写导出审计 | 接口-正向 | P0 | AC-AUDIT-01-12 | 通过 | com.riccon.rbac.audit.AuditApiIT#exportLoginLogsCsvRetainsFullAccountAndWritesAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-020 | 无导出权限用户导出操作审计与登录日志均被拒绝且各记录失败审计 | 接口-权限 | P0 | AC-AUDIT-01-13 | 通过 | com.riccon.rbac.audit.AuditApiIT#exportForbiddenWithoutPermissionWritesFailureAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-021 | 产生满 180 天的操作审计与登录日志仍可查询并导出 | 接口-边界 | P0 | AC-AUDIT-01-14 | 通过 | com.riccon.rbac.audit.AuditApiIT#logsAtExact180DaysStillQueryableAndExportable | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-022 | 审计日志修改删除接口不存在且应用账号更新删除被拒绝日志保持不变 | 集成-异常 | P0 | AC-AUDIT-01-14 | 通过 | com.riccon.rbac.audit.AuditApiIT#auditLogsHaveNoMutationEndpointsAndDbRejectsUpdateDelete | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-023 | 登录成功失败与验证码生成校验后日志中不出现密码散列与验证码值 | 接口-正向 | P0 | AC-AUDIT-01-15 | 通过 | com.riccon.rbac.audit.AuditApiIT#logsContainNoPasswordHashOrCaptchaValues | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-024 | 管理员查看用户完整姓名与账号后生成查看用户完整信息操作审计 | 接口-正向 | P1 | AC-AUDIT-01-16 | 通过 | com.riccon.rbac.audit.AuditApiIT#viewUserFullInfoWritesViewAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-025 | 无敏感数据查看权限管理员查询审计日志列表时账号按规则脱敏展示 | 接口-权限 | P0 | AC-AUDIT-01-17 | 通过 | com.riccon.rbac.audit.AuditApiIT#auditListsMaskAccountsForAdminWithoutSensitivePermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-026 | 具备敏感数据查看权限管理员查看完整审计账号成功并记录操作审计 | 接口-权限 | P0 | AC-AUDIT-01-17 | 通过 | com.riccon.rbac.audit.AuditApiIT#sensitiveAdminViewsFullAuditAccountAndAuditsSuccess | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-027 | 无敏感数据查看权限管理员查看完整审计账号被拒绝并记录失败审计 | 接口-权限 | P1 | AC-AUDIT-01-17 | 通过 | com.riccon.rbac.audit.AuditApiIT#adminWithoutSensitivePermissionViewFullAuditAccountForbiddenAndAudited | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-028 | 无敏感数据查看权限管理员查看用户完整信息被拒绝并记录失败审计 | 接口-异常 | P1 | AC-AUDIT-01-18 | 通过 | com.riccon.rbac.audit.AuditApiIT#adminWithoutSensitivePermissionViewUserFullInfoForbiddenAndAudited | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-029 | 审计查询时间范围非法返回时间范围错误 | 接口-异常 | P1 | AC-AUDIT-01-09 | 通过 | com.riccon.rbac.audit.AuditApiIT#auditQueryInvalidTimeRangeReturns170001 | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-030 | 审计导出时间条件缺失或跨度超限返回时间范围错误 | 接口-异常 | P1 | AC-AUDIT-01-12 | 通过 | com.riccon.rbac.audit.AuditApiIT#auditExportInvalidTimeConditionsReturn170001 | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-031 | 审计深翻页偏移超过 10000、游标与页码同传或游标非法返回分页错误 | 接口-边界 | P0 | AC-AUDIT-01-11 | 通过 | com.riccon.rbac.audit.AuditApiIT#auditDeepPaginationAndCursorErrorsReturn170002 | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-032 | 审计导出达到单用户或全局并发上限返回导出并发超限 | 接口-异常 | P0 | AC-AUDIT-01-12 | 通过 | com.riccon.rbac.audit.AuditApiIT#auditExportConcurrencyLimitReturns170004 | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-033 | 导出开始前审计留痕写入失败返回导出失败且不输出文件 | 集成-异常 | P0 | AC-AUDIT-01-12 | 通过 | com.riccon.rbac.audit.AuditApiIT#exportAuditWriteFailureReturns170003NoStream | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-034 | 查看完整审计账号时审计留痕写入失败返回内部错误且不返回账号 | 集成-异常 | P0 | AC-AUDIT-01-17 | 通过 | com.riccon.rbac.audit.AuditApiIT#fullAuditAccountAuditWriteFailureReturns100008NoData | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-035 | 审计导出流超时或客户端中断后释放连接并追加失败导出审计 | 集成-异常 | P1 | AC-AUDIT-01-12 | 通过 | com.riccon.rbac.audit.AuditApiIT#exportStreamAbortReleasesConnectionAndAppendsFailureAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-036 | 审计导出缺失请求体返回参数校验错误且不输出文件 | 接口-异常 | P1 | AC-AUDIT-01-12 | 通过 | com.riccon.rbac.audit.AuditApiIT#auditExportMissingBodyRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-AUDIT-01-037 | API-RBAC-007 文档与 OpenAPI 3.1 契约一致 | 契约-正向 | P0 | AC-AUDIT-01-01 | 通过 | com.riccon.rbac.contract.Api007AuditContractTest#openapiMatchesApiDoc | .sdlc/evidence/TASK-DEPT-01-03-junit.xml、.sdlc/evidence/TASK-AUDIT-01-03-junit.xml、.sdlc/evidence/e2e/a11y/a11y-report.json |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-AUDIT-01-001 用户登录成功后新增登录成功日志且字段完整

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-01 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_VALID_8 已注入；已获取有效验证码；来源地址为 10.0.0.1；查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 使用 zhangsan、PWD_VALID_8、有效 captchaId 与 captchaCode 调用 POST /v1/auth/login；2) 调用 GET /v1/audit/login-logs?loginAccount=zhangsan&eventType=LOGIN_SUCCESS&pageSize=20。 |
| 预期结果 | 1) 登录返回 HTTP 200、code=0、data.token 非空；2) 登录日志查询返回 HTTP 200、code=0，新增记录 loginAccount=z***n、eventType=LOGIN_SUCCESS、resultStatus=SUCCESS、operateTime 非空且带 +08:00 偏移、sourceIp=10.0.0.1、failureReason=空字符串、operatorId=0、operatorAccount=空字符串。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-01；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-002 密码不匹配登录失败后新增登录失败日志且失败原因为密码错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-02 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_WRONG_8 已注入；已获取有效验证码；来源地址为 10.0.0.1。 |
| 操作步骤 | 1) 使用 zhangsan、PWD_WRONG_8、有效 captchaId 与 captchaCode 调用 POST /v1/auth/login；2) 调用 GET /v1/audit/login-logs?loginAccount=zhangsan&resultStatus=FAILURE&eventType=LOGIN_FAILURE&pageSize=20。 |
| 预期结果 | 1) 登录返回 HTTP 401、code=110002；2) 登录日志返回 HTTP 200、code=0，新增记录 eventType=LOGIN_FAILURE、resultStatus=FAILURE、failureReason=密码错误、loginAccount=z***n、sourceIp=10.0.0.1，且记录文本不含 PWD_WRONG_8 明文。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-02；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-003 用户退出登录后新增退出登录日志

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-03 |
| 前置条件 | 启用用户 zhangsan 存在，PWD_VALID_8 已注入；查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 使用 zhangsan、PWD_VALID_8 与有效验证码调用 POST /v1/auth/login 获取 token；2) 携带该 token 调用 POST /v1/auth/logout；3) 调用 GET /v1/audit/login-logs?loginAccount=zhangsan&eventType=LOGOUT&pageSize=20。 |
| 预期结果 | 1) 步骤 1 登录返回 HTTP 200、code=0、data.token 非空；2) 步骤 2 退出返回 HTTP 200、code=0、data=null；3) 登录日志新增记录 eventType=LOGOUT、resultStatus=SUCCESS、loginAccount=z***n、sourceIp 非空、operateTime 非空。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-03；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-004 管理员强制下线后新增强制下线登录日志与操作审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-03 |
| 前置条件 | 目标用户 zhangsan 存在在线会话；管理员 admin 具备 sys:session:force-logout、sys:audit:query 权限；admin 来源地址为 10.0.0.3。 |
| 操作步骤 | 1) admin 携带新 Idempotency-Key 调用 POST /v1/auth/force-offline，请求体 userId=zhangsan 用户标识；2) 调用 GET /v1/audit/login-logs?loginAccount=zhangsan&eventType=FORCE_LOGOUT&pageSize=20；3) 调用 GET /v1/audit/operation-logs?moduleType=AUTH&operationType=FORCE_LOGOUT&pageSize=20。 |
| 预期结果 | 1) 强制下线返回 HTTP 200、code=0；2) 登录日志新增 1 条 eventType=FORCE_LOGOUT、resultStatus=SUCCESS、loginAccount=z***n、operatorId=admin 用户标识、operatorAccount=a***n、operateTime 与 sourceIp=10.0.0.3 的记录；3) 操作审计新增 1 条 moduleType=AUTH、operationType=FORCE_LOGOUT、targetType=USER、targetId=zhangsan 用户标识、resultStatus=SUCCESS、operatorAccount=a***n、sourceIp=10.0.0.3 的记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-03；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-005 管理员新增用户成功后生成包含变更后值的操作审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-04 |
| 前置条件 | 管理员 admin 具备 sys:user:create 与 sys:audit:query 权限；来源地址 10.0.0.4；根部门与启用角色存在；PWD_VALID_8 已注入。 |
| 操作步骤 | 1) admin 携带新 Idempotency-Key 调用 POST /v1/users 创建用户 test_audit_005；2) 调用 GET /v1/audit/operation-logs?moduleType=USER&operationType=CREATE&pageSize=20。 |
| 预期结果 | 1) 创建返回 HTTP 200、code=0；2) 操作审计新增 1 条 moduleType=USER、operationType=CREATE、targetType=USER、targetId=新建用户标识、resultStatus=SUCCESS、operatorAccount=a***n、operateTime 非空、sourceIp=10.0.0.4、changeAfter 含账号/姓名/部门/角色变更后快照且不含密码字段的记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-04；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-006 管理员修改角色权限后操作审计记录变更前后值差异

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-05 |
| 前置条件 | 存在普通角色 R（version=v，原权限项为 M0）；存在生效菜单 M1；管理员 admin 具备 sys:role:assign-permissions 与 sys:audit:query 权限。 |
| 操作步骤 | 1) admin 携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/menus，提交 menuIds=[M0,M1]、version=v；2) 调用 GET /v1/audit/operation-logs?moduleType=ROLE&operationType=ASSIGN_PERMISSION&pageSize=20。 |
| 预期结果 | 1) 保存返回 HTTP 200、code=0；2) 操作审计新增 1 条 moduleType=ROLE、operationType=ASSIGN_PERMISSION、targetType=ROLE、targetId=R 标识、resultStatus=SUCCESS 的记录；3) changeBefore 含 M0 且不含 M1，changeAfter 含 M0 与 M1。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-05；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-007 管理员删除字典项成功后操作审计记录删除前值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-05 |
| 前置条件 | 存在字典项 I（itemValue=0、itemLabel=停用、version=v）；管理员 admin 具备 sys:dict:delete 与 sys:audit:query 权限。 |
| 操作步骤 | 1) admin 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/dict-items/{I 标识}；2) 调用 GET /v1/audit/operation-logs?moduleType=CONFIG&operationType=DELETE&pageSize=20。 |
| 预期结果 | 1) 删除返回 HTTP 200、code=0、data=null；2) 操作审计新增 1 条 moduleType=CONFIG、operationType=DELETE、targetType=DICT_ITEM、targetId=I 标识、resultStatus=SUCCESS、changeBefore 含 itemValue=0 与 itemLabel=停用的记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-05；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-008 重置密码策略变更普通改密与强制改密均写入操作审计且不含密码值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-06 |
| 前置条件 | 管理员具备用户管理、安全策略配置与审计查询权限；普通用户 normaluser 已登录；强制改密用户 forceuser 已首次登录或处于重置后强制改密状态；来源地址 10.0.0.5。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 POST /v1/users/{目标用户标识}/password-reset，提交 newPassword=PWD_TEMP_VALID、version=目标用户当前 version；2) 管理员携带新 Idempotency-Key 调用 PUT /v1/auth/security-policy，提交 passwordMinLength=9 与其余当前策略值、version=当前策略 version；3) normaluser 携带新 Idempotency-Key 调用 POST /v1/auth/password/change，提交 oldPassword=当前密码、newPassword=PWD_NEW_VALID、confirmPassword=PWD_NEW_VALID；4) forceuser 携带新 Idempotency-Key 调用 POST /v1/auth/password/change，提交 oldPassword=临时密码、newPassword=PWD_NEW_VALID、confirmPassword=PWD_NEW_VALID；5) 查询 GET /v1/audit/operation-logs?pageSize=200，筛选上述操作。 |
| 预期结果 | 1) 步骤 1 至 4 均返回 HTTP 200、code=0；2) 审计存在 RESET_PASSWORD 记录 1 条、UPDATE_SECURITY_POLICY 记录 1 条（changeBefore/changeAfter 含策略前后值）、CHANGE_PASSWORD 记录 2 条；3) 所有记录不含旧密码、新密码明文、密码散列值或 password 字段，operatorAccount 为脱敏值。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-06；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-009 删除根部门失败后生成失败操作审计且记录根部门不可删除原因

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-07 |
| 前置条件 | 存在根部门 R（version=v）；管理员 admin 具备 sys:dept:delete 与 sys:audit:query 权限；来源地址 10.0.0.6。 |
| 操作步骤 | 1) admin 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/depts/{R 标识}；2) 调用 GET /v1/audit/operation-logs?moduleType=DEPT&operationType=DELETE&resultStatus=FAILURE&pageSize=20。 |
| 预期结果 | 1) 删除返回 HTTP 409、code=150004、message=根部门不可删除；2) 操作审计新增 1 条 moduleType=DEPT、operationType=DELETE、targetType=DEPT、targetId=R 标识、resultStatus=FAILURE、failureReason=根部门不可删除、operatorAccount=a***n、operateTime 非空、sourceIp=10.0.0.6 的记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-07；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-010 用户停用参数停用角色数据范围修改分别生成变更前后值审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-08 |
| 前置条件 | 管理员 admin 具备用户管理、参数管理、角色数据范围配置与审计查询权限；存在启用用户 targetuser（version=uv）、启用参数 sys.upload.limit（version=pv）、普通角色 R（version=rv）；来源地址 10.0.0.7。 |
| 操作步骤 | 1) admin 携带新 Idempotency-Key 调用 PUT /v1/users/{targetuser 标识}/status，提交 DISABLED、version=uv；2) 携带新键调用 PUT /v1/params/{参数标识}/status，提交 DISABLED、version=pv；3) 携带新键调用 PUT /v1/roles/{R 标识}/data-scope，提交 dataScopeType=DEPT_AND_CHILDREN、version=rv；4) 查询 GET /v1/audit/operation-logs?pageSize=200 并筛选上述三条操作对象。 |
| 预期结果 | 1) 步骤 1 至 3 均返回 HTTP 200、code=0；2) 审计新增 3 条 resultStatus=SUCCESS 记录，分别对应 moduleType=USER/operationType=DISABLE/targetType=USER、moduleType=CONFIG/operationType=DISABLE/targetType=PARAM、moduleType=ROLE/operationType=UPDATE_DATA_SCOPE/targetType=ROLE；3) 每条记录含 operatorAccount=a***n、operateTime、sourceIp=10.0.0.7、changeBefore 与 changeAfter，且状态或数据范围差异与请求一致。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-08；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-011 操作审计按时间范围操作人模块操作类型结果组合筛选并倒序返回

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-09 |
| 前置条件 | 测试夹具预置多条操作审计记录：A（admin、USER、CREATE、SUCCESS、2026-12-02T08:00:00+08:00）、B（admin、ROLE、UPDATE、SUCCESS、2026-12-02T10:00:00+08:00）、C（operator9、USER、CREATE、FAILURE、2026-12-02T09:00:00+08:00）、D（admin、AUTH、UPDATE、SUCCESS、2026-12-02T11:00:00+08:00、logId=2000000000000000200）与 E（admin、AUTH、UPDATE、SUCCESS、2026-12-02T11:00:00+08:00、logId=2000000000000000100）；查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 调用 GET /v1/audit/operation-logs?startTime=2026-12-02T00:00:00%2B08:00&endTime=2026-12-03T00:00:00%2B08:00&operatorAccount=admin&moduleType=USER&operationType=CREATE&resultStatus=SUCCESS&pageNum=1&pageSize=20；2) 核对 data.total 与 data.list 的 logId；3) 再按 startTime=2026-12-02T00:00:00%2B08:00、endTime=2026-12-03T00:00:00%2B08:00、operatorAccount=admin、moduleType=ROLE&pageSize=20 查询；4) 调用无筛选 GET /v1/audit/operation-logs?pageSize=20 并核对 operateTime 与 logId 排序。 |
| 预期结果 | 1) 步骤 1 查询返回 HTTP 200、code=0、data.total=1，data.list 仅含记录 A 的 logId；2) 步骤 3 查询返回 HTTP 200、code=0、data.total=1 且仅含记录 B 的 logId；3) 步骤 4 无筛选查询返回 HTTP 200、code=0、data.total=5，list 按 operateTime 降序排列且同时间的 D 在 E 之前（logId 2000000000000000200 大于 2000000000000000100）；4) 返回项字段含 logId、operateTime、operatorId、operatorAccount、sourceIp、moduleType、operationType、targetType、targetId、targetName、resultStatus、changeBefore、changeAfter、extraInfo、failureReason，账号脱敏。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-09；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-012 登录日志按账号结果事件类型筛选仅返回匹配失败登录记录

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-10 |
| 前置条件 | 登录日志夹具含 AC-AUDIT-01-10 定义的 5 条记录：zhangsan 登录失败（FAILURE、10.0.0.1、2026-12-01T10:00+08:00）、zhangsan 登录成功（SUCCESS、10.0.0.1、2026-12-01T11:00+08:00）、lisi 退出登录（SUCCESS、10.0.0.2、2026-12-02T09:00+08:00）、admin 对 zhangsan 强制下线（SUCCESS、10.0.0.3、2026-12-02T12:00+08:00）、lisi 登录成功（SUCCESS、10.0.0.2、2026-12-03T08:00+08:00）；查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 调用 GET /v1/audit/login-logs?loginAccount=zhangsan&resultStatus=FAILURE&eventType=LOGIN_FAILURE&pageSize=20；2) 核对返回记录数与事件字段。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.total=1、data.list 长度=1；2) 唯一记录 eventType=LOGIN_FAILURE、resultStatus=FAILURE、loginAccount=z***n、sourceIp=10.0.0.1、operateTime=2026-12-01T10:00:00+08:00。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-10；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-013 登录日志按账号与退出事件类型筛选仅返回退出登录记录

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-10 |
| 前置条件 | 登录日志夹具同 TC-AUDIT-01-012；查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 调用 GET /v1/audit/login-logs?loginAccount=lisi&eventType=LOGOUT&pageSize=20。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.total=1、data.list 长度=1；2) 唯一记录 loginAccount=l***i、eventType=LOGOUT、resultStatus=SUCCESS、sourceIp=10.0.0.2、operateTime=2026-12-02T09:00:00+08:00。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-10；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-014 登录日志按操作时间范围筛选返回范围内两条记录

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-10 |
| 前置条件 | 登录日志夹具同 TC-AUDIT-01-012；查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 调用 GET /v1/audit/login-logs?startTime=2026-12-02T00:00:00%2B08:00&endTime=2026-12-02T23:59:59%2B08:00&pageSize=20；2) 核对返回记录与顺序。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.total=2、data.list 长度=2；2) 记录依次为 admin 对 zhangsan 强制下线（operateTime=2026-12-02T12:00:00+08:00）、lisi 退出登录（operateTime=2026-12-02T09:00:00+08:00），按 operateTime 降序排列。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-10；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-015 登录日志按来源地址筛选返回两条匹配记录

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-10 |
| 前置条件 | 登录日志夹具同 TC-AUDIT-01-012；查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 调用 GET /v1/audit/login-logs?sourceIp=10.0.0.2&pageSize=20；2) 核对返回记录与顺序。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.total=2、data.list 长度=2；2) 记录为 lisi 登录成功（2026-12-03T08:00:00+08:00）与 lisi 退出登录（2026-12-02T09:00:00+08:00），按 operateTime 降序。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-10；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-016 无审计日志查询权限用户访问操作审计与登录日志均被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-10 |
| 前置条件 | 普通用户 lisi 已登录但不具备 sys:audit:query；系统中存在操作审计与登录日志记录。 |
| 操作步骤 | 1) lisi 调用 GET /v1/audit/operation-logs；2) lisi 调用 GET /v1/audit/login-logs。 |
| 预期结果 | 1) 两次请求均返回 HTTP 403、code=100003、message=无操作权限、data=null；2) 不返回任何日志记录字段。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-10；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-017 操作审计与登录日志各 25 条时按每页 10 条分三页返回且跨页无重复遗漏

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-11 |
| 前置条件 | 测试夹具预置 25 条操作审计记录与 25 条登录日志记录，操作时间各不相同；查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 对 GET /v1/audit/operation-logs?pageNum=1&pageSize=10、pageNum=2&pageSize=10、pageNum=3&pageSize=10 依次请求并汇总 logId；2) 对 GET /v1/audit/login-logs?pageNum=1&pageSize=10、pageNum=2&pageSize=10、pageNum=3&pageSize=10 依次请求并汇总 logId；3) 核对每页条数、total 与跨页集合。 |
| 预期结果 | 1) 操作审计三页返回 list 长度依次为 10、10、5，每页 data.total=25；2) 登录日志三页返回 list 长度依次为 10、10、5，每页 data.total=25；3) 两类日志跨页 logId 集合长度均为 25 且无重复；4) 三页合并后 operateTime 与 logId 按降序排列。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-11；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-018 具备导出权限管理员按条件导出操作审计成功且 CSV 保留完整操作人账号并写导出审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-12 |
| 前置条件 | 管理员 admin 具备 sys:audit:export 与 sys:audit:query 权限；存在匹配 moduleType=USER、resultStatus=SUCCESS 的操作审计记录，操作人账号为 admin；mapper 其他条件不匹配记录存在。 |
| 操作步骤 | 1) admin 调用 POST /v1/audit/operation-logs/export，请求体 {"moduleType":"USER","resultStatus":"SUCCESS"}；2) 解析响应头与 CSV 内容；3) 调用 GET /v1/audit/operation-logs?operationType=EXPORT&pageSize=20。 |
| 预期结果 | 1) 导出返回 HTTP 200，Content-Type=text/csv; charset=UTF-8，Content-Disposition=attachment; filename="operation-logs.csv"；2) CSV 首行为表头，数据行仅包含匹配筛选条件的记录，操作人账号列为完整 admin（非 a***n），不包含密码或验证码字段；3) 操作审计新增 1 条 operationType=EXPORT、resultStatus=SUCCESS、targetType=AUDIT_LOG、extraInfo 含导出条件 moduleType=USER 与 resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-12；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-019 具备导出权限管理员按条件导出登录日志成功且 CSV 保留完整账号并写导出审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-12 |
| 前置条件 | 管理员 admin 具备 sys:audit:export 与 sys:audit:query 权限；存在匹配 loginAccount=zhangsan、eventType=LOGIN_SUCCESS 的登录日志记录。 |
| 操作步骤 | 1) admin 调用 POST /v1/audit/login-logs/export，请求体 {"loginAccount":"zhangsan","eventType":"LOGIN_SUCCESS"}；2) 解析响应头与 CSV 内容；3) 调用 GET /v1/audit/operation-logs?operationType=EXPORT&pageSize=20。 |
| 预期结果 | 1) 导出返回 HTTP 200，Content-Type=text/csv; charset=UTF-8，Content-Disposition=attachment; filename="login-logs.csv"；2) CSV 首行为表头，数据行仅包含匹配筛选条件的记录，loginAccount 列为完整 zhangsan（非 z***n）；3) 操作审计新增 1 条 operationType=EXPORT、resultStatus=SUCCESS、targetType=AUDIT_LOG、extraInfo 含导出条件 loginAccount=zhangsan 与 eventType=LOGIN_SUCCESS 的记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-12；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-020 无导出权限用户导出操作审计与登录日志均被拒绝且各记录失败审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-13 |
| 前置条件 | 普通用户 lisi 已登录但不具备 sys:audit:export；管理员具备 sys:audit:query 权限。 |
| 操作步骤 | 1) lisi 调用 POST /v1/audit/operation-logs/export，请求体 {}；2) lisi 调用 POST /v1/audit/login-logs/export，请求体 {}；3) 查询 GET /v1/audit/operation-logs?operationType=EXPORT&resultStatus=FAILURE&pageSize=20。 |
| 预期结果 | 1) 两次导出均返回 HTTP 403、code=100003、message=无操作权限、data=null，不返回 CSV 文件（无 Content-Disposition 附件）；2) 操作审计新增 2 条 operationType=EXPORT、resultStatus=FAILURE、failureReason 含无权限、operatorAccount=l***i 的记录，分别对应操作审计导出与登录日志导出。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-13；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-021 产生满 180 天的操作审计与登录日志仍可查询并导出

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-14 |
| 前置条件 | 测试夹具预置产生时间距当前恰好 180 天的操作审计记录与登录日志记录各 1 条；管理员具备 sys:audit:query 与 sys:audit:export 权限。 |
| 操作步骤 | 1) 分别调用 GET /v1/audit/operation-logs 与 GET /v1/audit/login-logs（按该 180 天时间范围/记录标识定位）；2) 分别调用 POST /v1/audit/operation-logs/export 与 POST /v1/audit/login-logs/export，请求体带对应时间范围；3) 检查查询与导出结果包含该记录。 |
| 预期结果 | 1) 两类查询均返回 HTTP 200、code=0，data.list 包含满 180 天的对应 logId；2) 两次导出均返回 HTTP 200、text/csv，CSV 数据行包含对应记录标识/账号内容；3) 导出后记录仍可再次查询到。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-14；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-022 审计日志修改删除接口不存在且应用账号更新删除被拒绝日志保持不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-异常；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-14 |
| 前置条件 | 存在操作审计记录 OP（API 响应 logId 非空，对应 audit_operation_log.id）与登录日志记录 LG（API 响应 logId 非空，对应 audit_login_log.id）；超级管理员 superadmin 已登录并具备 sys:audit:query 权限；测试可读取 API-RBAC-007 v1.1 §1/§4 与 rbac-api-007-audit-revised.openapi.yaml，并可使用应用运行账号 riccon_rbac_app 连接 MySQL 执行验证 SQL。 |
| 操作步骤 | 1) 读取 API-RBAC-007 §1 接口总览、§2.3 接口明细与 rbac-api-007-audit-revised.openapi.yaml paths，核对 `GET /v1/audit/operation-logs`、`GET /v1/audit/login-logs` 为查询接口，`POST /v1/audit/operation-logs/export`、`POST /v1/audit/login-logs/export`、`POST /v1/audit/full-accounts` 为只读或导出用途接口，全部接口中不存在对审计日志的 PUT/PATCH/DELETE 操作；2) 使用应用账号 riccon_rbac_app 执行 `UPDATE audit_operation_log SET result_status=2 WHERE id=OP 的数据库标识`；3) 使用同账号执行 `DELETE FROM audit_operation_log WHERE id=OP 的数据库标识`；4) 使用同账号执行 `UPDATE audit_login_log SET result_status=2 WHERE id=LG 的数据库标识`；5) 使用同账号执行 `DELETE FROM audit_login_log WHERE id=LG 的数据库标识`；6) superadmin 调用 GET /v1/audit/operation-logs?pageSize=200 与 GET /v1/audit/login-logs?pageSize=200 重新查询 OP 与 LG。 |
| 预期结果 | 1) 步骤 1 契约核对通过：OpenAPI paths 中审计日志查询路径仅存在 GET、导出与完整账号路径仅存在 POST，不存在任何审计日志 PUT/PATCH/DELETE 操作；API-RBAC-007 §1 无修改或删除审计日志的 HTTP 接口；2) 步骤 2 至 5 的 UPDATE/DELETE 均被 MySQL 拒绝，返回错误码 1142（UPDATE/DELETE command denied to user 'riccon_rbac_app'），受影响行数=0；3) OP 与 LG 所在行内容与执行前完全一致，audit_operation_log 与 audit_login_log 总行数不变；4) 步骤 6 两次查询均返回 HTTP 200、code=0，data.list 仍包含 OP 与 LG 且各字段值不变；5) 全过程不存在修改或删除成功的 HTTP 响应或审计记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-14；API-RBAC-007 v1.1 §1、§2.3、§4；rbac-api-007-audit-revised.openapi.yaml；DB-RBAC-001 v1.10 §9.1、§9.2；TD-RBAC-001 v1.8 §4.5、§6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-023 登录成功失败与验证码生成校验后日志中不出现密码散列与验证码值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-15 |
| 前置条件 | 启用用户 zhangsan 存在，密码夹具 PWD_VALID_8 与 PWD_WRONG_8 已注入；验证码夹具可读取 captchaCode；管理员具备 sys:audit:query 权限。 |
| 操作步骤 | 1) POST /v1/auth/captcha 获取 captchaId 与 captchaCode，记录该验证码字符串；2) 使用 zhangsan、PWD_WRONG_8、该 captchaId 与 captchaCode 登录一次；3) 另取 captchaId 与 captchaCode，使用 zhangsan、PWD_VALID_8 登录成功；4) 查询登录日志与操作审计全量 JSON/CSV 文本；5) 检索 PWD_VALID_8、PWD_WRONG_8、bcrypt 散列前缀及两次 captchaCode 明文。 |
| 预期结果 | 1) 步骤 2 返回 HTTP 401、code=110002，步骤 3 返回 HTTP 200、code=0；2) 两类日志响应与导出/序列化文本中均不包含 PWD_VALID_8、PWD_WRONG_8、密码散列值（以 $2a$ 或 $2b$ 开头的 BCrypt 字符串）与任何 captchaCode 明文；3) 仅记录登录事件事实、结果与失败原因。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-15；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-024 管理员查看用户完整姓名与账号后生成查看用户完整信息操作审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-16 |
| 前置条件 | 管理员 secadmin 具备 sys:sensitive-data:view 与 sys:audit:query 权限；存在用户 zhangsan（姓名张三）。 |
| 操作步骤 | 1) secadmin 调用 POST /v1/users/{zhangsan 标识}/full-info；2) 调用 GET /v1/audit/operation-logs?moduleType=USER&operationType=VIEW_FULL_INFO&resultStatus=SUCCESS&pageSize=20。 |
| 预期结果 | 1) 查看返回 HTTP 200、code=0、data.realName=张三、data.loginAccount=zhangsan；2) 操作审计新增 1 条 moduleType=USER、operationType=VIEW_FULL_INFO、targetType=USER、targetId=zhangsan 标识、resultStatus=SUCCESS、operatorAccount=s***n、operateTime 与 sourceIp 非空的记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-16；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-025 无敏感数据查看权限管理员查询审计日志列表时账号按规则脱敏展示

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-17 |
| 前置条件 | 存在操作审计与登录日志记录，包含账号 admin、zhangsan 与长度不足 3 的账号 ab；管理员 normaladmin 具备 sys:audit:query 但不具备 sys:sensitive-data:view。 |
| 操作步骤 | 1) normaladmin 调用 GET /v1/audit/operation-logs?pageSize=200；2) normaladmin 调用 GET /v1/audit/login-logs?pageSize=200；3) 核对返回项中的 operatorAccount、loginAccount、targetName 与快照字段。 |
| 预期结果 | 1) 两次查询均返回 HTTP 200、code=0；2) 操作审计与登录日志中 admin 展示为 a***n、zhangsan 展示为 z***n、ab 展示为 ***；3) changeBefore/changeAfter/extraInfo 内 loginAccount、operatorAccount 按同样规则脱敏，不出现完整账号明文。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-17；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-026 具备敏感数据查看权限管理员查看完整审计账号成功并记录操作审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-17 |
| 前置条件 | 存在一条操作审计记录（操作人账号 admin）与一条登录日志记录（登录账号 zhangsan）；管理员 secadmin 具备 sys:sensitive-data:view 与 sys:audit:query 权限。 |
| 操作步骤 | 1) secadmin 调用 POST /v1/audit/full-accounts，请求体 logType=OPERATION_LOG、logId=操作审计记录标识、operateTime=其操作时间；2) 另调用 POST /v1/audit/full-accounts，请求体 logType=LOGIN_LOG、logId=登录日志记录标识、operateTime=其操作时间；3) 查询操作审计 moduleType=AUDIT&operationType=VIEW_FULL_INFO&resultStatus=SUCCESS。 |
| 预期结果 | 1) 两次查看均返回 HTTP 200、code=0：操作审计记录返回 data.logType=OPERATION_LOG、data.operatorAccount=admin、data.loginAccount=null；登录日志记录返回 data.logType=LOGIN_LOG、data.loginAccount=zhangsan；2) 操作审计新增 2 条 operationType=VIEW_FULL_INFO、targetType=AUDIT_LOG、resultStatus=SUCCESS 的记录，每条含 operatorAccount=s***n、operateTime、sourceIp 与 targetId=对应 logId。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-17；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-027 无敏感数据查看权限管理员查看完整审计账号被拒绝并记录失败审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-17 |
| 前置条件 | 存在操作审计记录 OP 与登录日志记录 LG；管理员 normaladmin 具备 sys:audit:query 但不具备 sys:sensitive-data:view。 |
| 操作步骤 | 1) normaladmin 调用 POST /v1/audit/full-accounts，请求体 logType=OPERATION_LOG、logId=OP 标识、operateTime=OP 操作时间；2) 查询操作审计 operationType=VIEW_FULL_INFO&resultStatus=FAILURE。 |
| 预期结果 | 1) 返回 HTTP 403、code=100003、message=无操作权限、data=null，不返回完整账号；2) 操作审计新增 1 条 moduleType=AUDIT、operationType=VIEW_FULL_INFO、targetType=AUDIT_LOG、resultStatus=FAILURE、failureReason 含无权限的记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-17；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-028 无敏感数据查看权限管理员查看用户完整信息被拒绝并记录失败审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-18 |
| 前置条件 | 存在用户 zhangsan（姓名张三）；管理员 normaladmin 不具备 sys:sensitive-data:view 权限；管理员具备 sys:audit:query 权限。 |
| 操作步骤 | 1) normaladmin 调用 POST /v1/users/{zhangsan 标识}/full-info；2) 查询操作审计 moduleType=USER&operationType=VIEW_FULL_INFO&resultStatus=FAILURE。 |
| 预期结果 | 1) 返回 HTTP 403、code=100003、message=无操作权限、data=null，不返回张三或 zhangsan 明文；2) 操作审计新增 1 条 moduleType=USER、operationType=VIEW_FULL_INFO、targetType=USER、targetId=zhangsan 标识、resultStatus=FAILURE、failureReason 含无权限、operatorAccount=n***n 的记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-18；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-029 审计查询时间范围非法返回时间范围错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-09 |
| 前置条件 | 查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 调用 GET /v1/audit/operation-logs?startTime=2026-12-02T10:00:00%2B08:00&endTime=2026-12-02T10:00:00%2B08:00；2) 调用 GET /v1/audit/login-logs?startTime=2026-12-03T00:00:00%2B08:00&endTime=2026-12-02T00:00:00%2B08:00。 |
| 预期结果 | 1) 两次查询均返回 HTTP 400、code=170001、message=时间范围不合法、data=null。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-09；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-030 审计导出时间条件缺失或跨度超限返回时间范围错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-12 |
| 前置条件 | 管理员具备 sys:audit:export 权限。 |
| 操作步骤 | 1) 调用 POST /v1/audit/operation-logs/export，请求体仅提供 startTime=2026-12-02T00:00:00%2B08:00；2) 调用 POST /v1/audit/operation-logs/export，请求体提供 startTime=2025-01-01T00:00:00%2B08:00、endTime=2026-12-31T23:59:59%2B08:00；3) 调用 POST /v1/audit/login-logs/export，请求体仅提供 endTime=2026-12-02T00:00:00%2B08:00。 |
| 预期结果 | 1) 三次请求均返回 HTTP 400、code=170001、message=时间范围不合法、data=null；2) 均不返回 CSV 文件或 Content-Disposition 附件头。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-12；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-031 审计深翻页偏移超过 10000、游标与页码同传或游标非法返回分页错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-11 |
| 前置条件 | 存在超过 10000 条操作审计记录或测试夹具模拟；查询账号具备 sys:audit:query 权限。 |
| 操作步骤 | 1) 调用 GET /v1/audit/operation-logs?pageNum=52&pageSize=200（无 cursor）；2) 调用 GET /v1/audit/operation-logs?cursor=invalid-cursor&pageSize=20；3) 从浅页响应读取 nextCursor 记为 CURSOR1 后调用 GET /v1/audit/operation-logs?cursor=CURSOR1&pageNum=2&pageSize=20；4) 调用 GET /v1/audit/operation-logs?pageNum=1&pageSize=10 并读取 nextCursor 后调用下一页 cursor 查询。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 400、code=170002、message=分页参数不合法、data=null；2) 步骤 2 返回 HTTP 400、code=170002；3) 步骤 3 返回 HTTP 400、code=170002；4) 步骤 4 第一页返回 HTTP 200、code=0、data.nextCursor 非空字符串、data.totalCapped 为布尔值、data.list 长度=10；使用该 nextCursor 配合 pageSize=10 的下一页返回 HTTP 200、code=0 且 list 与第一页无重复。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-11；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-032 审计导出达到单用户或全局并发上限返回导出并发超限

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-12 |
| 前置条件 | 管理员账号具备 sys:audit:export 权限；测试环境使用慢速流式夹具使第一个导出保持进行中；准备 10 个不同用户的导出会话。 |
| 操作步骤 | 1) 同一用户发起一次操作审计导出并保持连接打开（严重慢速消费夹具）；2) 同一用户再次发起登录日志导出；3) 使其结束后，同时由 10 个不同用户各发起 1 个审计导出请求并保持打开；4) 第 11 个用户发起导出请求。 |
| 预期结果 | 1) 步骤 2 返回 HTTP 429、code=170004、message=导出并发超限，请稍后重试、data=null，不开始 CSV 流；2) 步骤 4 返回 HTTP 429、code=170004、message=导出并发超限，请稍后重试、data=null，不返回文件；3) 进行中的 10 个导出保持 HTTP 200 text/csv 流式响应。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-12；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-033 导出开始前审计留痕写入失败返回导出失败且不输出文件

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-异常；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-12 |
| 前置条件 | 管理员具备 sys:audit:export 权限；测试夹具配置为导出开始前独立审计写入在首次尝试及全部重试期间持续失败（至少连续 4 次失败）；存在待导出记录。 |
| 操作步骤 | 1) 调用 POST /v1/audit/operation-logs/export，请求体 {}；2) 检查响应头、响应体与审计写入尝试次数；3) 检查应用 ERROR 日志与 P1 告警。 |
| 预期结果 | 1) 返回 HTTP 500、code=170003、message=导出失败、data=null；2) 响应不含 text/csv 或 Content-Disposition 附件头，不输出任何 CSV 行；3) 审计写入尝试次数不超过 4 次（首次尝试 1 次加最多 3 次重试）且最终失败关闭，ERROR 日志与 P1 告警各新增记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-12；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-034 查看完整审计账号时审计留痕写入失败返回内部错误且不返回账号

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-异常；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-17 |
| 前置条件 | 管理员 secadmin 具备 sys:sensitive-data:view 权限；存在登录日志 LG；测试夹具配置为查看完整账号的独立审计写入在首次尝试及全部重试期间持续失败（至少连续 4 次失败）。 |
| 操作步骤 | 1) secadmin 调用 POST /v1/audit/full-accounts，请求体 logType=LOGIN_LOG、logId=LG 标识、operateTime=LG 操作时间；2) 检查响应体、审计写入尝试次数与 ERROR 日志/P1 告警。 |
| 预期结果 | 1) 返回 HTTP 500、code=100008、message=审计记录写入失败，操作未完成、data=null；2) 响应不包含任何完整 loginAccount 或 operatorAccount 值；3) 审计写入尝试次数不超过 4 次（首次尝试 1 次加最多 3 次重试）且最终失败关闭，ERROR 日志与 P1 告警各新增记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-17；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-035 审计导出流超时或客户端中断后释放连接并追加失败导出审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-异常；集成测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-12 |
| 前置条件 | 管理员具备 sys:audit:export 权限；测试夹具通过慢速流使导出超过 300 秒上限或由客户端主动断开；可查询 HikariCP 活跃连接数。 |
| 操作步骤 | 1) 发起 POST /v1/audit/operation-logs/export 流式导出；2) 在流开始后触发客户端中断或等待测试夹具模拟 300 秒超时；3) 查询数据库活跃连接数、导出查询游标状态、操作审计中 EXPORT FAILURE 记录以及追加审计写失败相关的 ERROR 日志与 P1 告警计数。 |
| 预期结果 | 1) 导出流被中止，服务端关闭查询游标并归还数据库连接，活跃连接数回到导出前基线；2) 操作审计新增 1 条 operationType=EXPORT、resultStatus=FAILURE、failureReason 记录中断或超时的记录；3) 该追加失败审计写入在不超过 4 次尝试内成功，不新增追加审计写入失败的 ERROR 日志或 P1 告警。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-12；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-036 审计导出缺失请求体返回参数校验错误且不输出文件

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-AUDIT-01-12 |
| 前置条件 | 管理员具备 sys:audit:export 权限。 |
| 操作步骤 | 1) 调用 POST /v1/audit/operation-logs/export 不提交请求体；2) 调用 POST /v1/audit/login-logs/export 不提交请求体。 |
| 预期结果 | 1) 两次请求均返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 不返回 CSV 文件，不新增导出成功审计记录。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-12；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

### TC-AUDIT-01-037 API-RBAC-007 文档与 OpenAPI 3.1 契约一致

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 契约-正向；契约测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-AUDIT-01-01 |
| 前置条件 | API-RBAC-007 v1.1 文档与 rbac-api-007-audit-revised.openapi.yaml 位于同一设计目录且可解析。 |
| 操作步骤 | 1) 读取 API-RBAC-007 §1 总览、权限/错误码表、§2.2/2.3；2) 解析 OpenAPI 3.1 文件；3) 比对 5 个 HTTP 接口 path/method/operationId、OperationLogPage/LoginLogPage/ExportRequest/FullAccountRequest schema、导出 text/csv 响应、幂等豁免标记、权限标识与错误码枚举 170001 至 170004；4) 按 OpenAPI required/type/enum/长度约束对每个接口的参数规则生成负向用例并调用运行服务；5) 对每个受保护接口分别以无 token 与无权限 token 调用。 |
| 预期结果 | 1) OpenAPI 解析通过且 openapi=3.1.0；2) 5 个公开接口 path+method+operationId 与文档一致，内部接口 IF-AUDIT-06/07 不出现在 paths；3) 导出接口声明 x-idempotent=false 且响应内容类型包含 text/csv；4) 分页/游标字段、完整账号请求字段与错误码枚举与文档 §1/§2 一致；5) 每条参数约束违反用例返回 HTTP 400 与 code=100001（业务枚举/范围错误按文档登记业务码），无 token 返回 401/100002，无权限 token 返回 403/100003 且 data=null。 |
| 依据 | FEAT-AUDIT-01 §6 AC-AUDIT-01-01；API-RBAC-007 v1.1 §2.3 API-RBAC-007-01 至 API-RBAC-007-05；TD-RBAC-001 v1.8 §4.5、§6.2；DB-RBAC-001 v1.10 §6.2；ADR-0006、ADR-0009 |

## 3. 设计方法记录

- 等价类划分：正向类 16 条（TC-AUDIT-01-001、TC-AUDIT-01-003、TC-AUDIT-01-004、TC-AUDIT-01-005、TC-AUDIT-01-006、TC-AUDIT-01-007、TC-AUDIT-01-008、TC-AUDIT-01-010、TC-AUDIT-01-011、TC-AUDIT-01-013、TC-AUDIT-01-014、TC-AUDIT-01-015、TC-AUDIT-01-018、TC-AUDIT-01-019、TC-AUDIT-01-023、TC-AUDIT-01-024）；异常类 11 条（TC-AUDIT-01-002、TC-AUDIT-01-009、TC-AUDIT-01-022、TC-AUDIT-01-028、TC-AUDIT-01-029、TC-AUDIT-01-030、TC-AUDIT-01-032、TC-AUDIT-01-033、TC-AUDIT-01-034、TC-AUDIT-01-035、TC-AUDIT-01-036）；权限类 6 条（TC-AUDIT-01-012、TC-AUDIT-01-016、TC-AUDIT-01-020、TC-AUDIT-01-025、TC-AUDIT-01-026、TC-AUDIT-01-027）；边界类 3 条（TC-AUDIT-01-017、TC-AUDIT-01-021、TC-AUDIT-01-031）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-AUDIT-01-017（操作审计与登录日志各 25 条时按每页 10 条分三页返回且跨页无重复遗漏）；TC-AUDIT-01-021（产生满 180 天的操作审计与登录日志仍可查询并导出）；TC-AUDIT-01-031（审计深翻页偏移超过 10000、游标与页码同传或游标非法返回分页错误）。
- 状态迁移分析：TC-AUDIT-01-003（用户退出登录后新增退出登录日志）；TC-AUDIT-01-004（管理员强制下线后新增强制下线登录日志与操作审计）；TC-AUDIT-01-007（管理员删除字典项成功后操作审计记录删除前值）；TC-AUDIT-01-008（重置密码策略变更普通改密与强制改密均写入操作审计且不含密码值）；TC-AUDIT-01-009（删除根部门失败后生成失败操作审计且记录根部门不可删除原因）；TC-AUDIT-01-010（用户停用参数停用角色数据范围修改分别生成变更前后值审计）；TC-AUDIT-01-013（登录日志按账号与退出事件类型筛选仅返回退出登录记录）。
- 条件组合分析：TC-AUDIT-01-011（操作审计按时间范围操作人模块操作类型结果组合筛选并倒序返回）；TC-AUDIT-01-012（登录日志按账号结果事件类型筛选仅返回匹配失败登录记录）；TC-AUDIT-01-014（登录日志按操作时间范围筛选返回范围内两条记录）；TC-AUDIT-01-015（登录日志按来源地址筛选返回两条匹配记录）；TC-AUDIT-01-017（操作审计与登录日志各 25 条时按每页 10 条分三页返回且跨页无重复遗漏）；TC-AUDIT-01-031（审计深翻页偏移超过 10000、游标与页码同传或游标非法返回分页错误）。
- 异常注入与失败路径：TC-AUDIT-01-022（审计日志修改删除接口不存在且应用账号更新删除被拒绝日志保持不变）；TC-AUDIT-01-033（导出开始前审计留痕写入失败返回导出失败且不输出文件）；TC-AUDIT-01-034（查看完整审计账号时审计留痕写入失败返回内部错误且不返回账号）；TC-AUDIT-01-035（审计导出流超时或客户端中断后释放连接并追加失败导出审计）；异常/约束拒绝用例 11 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 37 条用例，分布为接口测试 32 条、契约测试 1 条、集成测试 4 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit/Playwright 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-AUDIT-01 | 18 | 18 | 37 | 19 | 18 | 17 | 3 | 11 | 6 |

覆盖结论：FEAT-AUDIT-01 的 18 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 37 条用例全部通过（37/37，失败 0、阻塞 0、未执行 0），P0 19 条、P1 18 条全部通过。

**执行统计：** 用例总数 37，已执行 37，通过 37，失败 0，阻塞 0，未执行 0，通过率 100%；P0 19 条通过 19，P1 18 条通过 18。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 AC-AUDIT-01-01/02 的 P11 可访问性修复回归证据 `.sdlc/evidence/TASK-AUDIT-01-03-junit.xml`（4 个新增用例 + 全量 513 用例）与 `.sdlc/evidence/e2e/a11y/a11y-report.json`（30 次 axe 扫描 0 违规、14 项键盘/焦点检查通过）。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0-revised.md`。

## 5. 未覆盖项

- 本特性 18 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`（BUG-RBAC-001 至 003）与 `docs/testing/rbac/rbac-20270102-bugs.md`（BUG-RBAC-004 至 011）；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-AUDIT-01 的 18 条 AC 与 37 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：37 条用例结果全部改为「通过」并回填真实 JUnit/axe 证据路径与执行统计（37/37 通过，失败 0、阻塞 0、未执行 0）；同步活动基线引用（活动 TR 替代版、API/TD/DB 活动版本与 OpenAPI 文件名、周期缺陷登记），测试设计/结果不变 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
