---
template_version: v4.0
version: v1.1
title: 参数管理特性测试用例集
特性: FEAT-CONFIG-02
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 参数管理特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-CONFIG-02《参数管理特性》v1.0 第 4、6 节、API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、DB-RBAC-001 v1.9 与《测试规范》。用例编号按 `TC-CONFIG-02-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为 JUnit/Playwright 实际测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-CONFIG-02-001 | 参数列表分页查询与按名称状态筛选返回匹配记录 | 接口-正向 | P1 | AC-CONFIG-02-01 | 通过 | com.riccon.rbac.config.ParamApiIT#listParamsPagedAndFiltersByNameStatus | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-002 | 新增参数未指定状态时默认启用并记录审计 | 接口-正向 | P0 | AC-CONFIG-02-02 | 通过 | com.riccon.rbac.config.ParamApiIT#createParamDefaultsEnabledAndAudits | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-003 | 新增参数使用已存在编码被拒绝 | 接口-异常 | P1 | AC-CONFIG-02-03 | 通过 | com.riccon.rbac.config.ParamApiIT#createParamDuplicateCodeRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-004 | 新增参数值为空被拒绝 | 接口-异常 | P1 | AC-CONFIG-02-03 | 通过 | com.riccon.rbac.config.ParamApiIT#createParamBlankValueRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-005 | 新增参数名称为空被拒绝 | 接口-异常 | P1 | AC-CONFIG-02-03 | 通过 | com.riccon.rbac.config.ParamApiIT#createParamBlankNameRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-006 | 新增参数状态为非法值被拒绝 | 接口-异常 | P1 | AC-CONFIG-02-03 | 通过 | com.riccon.rbac.config.ParamApiIT#createParamInvalidStatusRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-007 | 编辑参数修改编码被拒绝 | 接口-异常 | P1 | AC-CONFIG-02-03 | 通过 | com.riccon.rbac.config.ParamApiIT#updateParamCodeImmutableRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-008 | 编辑参数名称参数值与备注成功并记录变更前后值 | 接口-正向 | P1 | AC-CONFIG-02-04 | 通过 | com.riccon.rbac.config.ParamApiIT#updateParamNameValueRemarkSucceedsWithAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-009 | 停用参数后按编码读取返回已停用且重新启用后返回原值 | 接口-正向 | P0 | AC-CONFIG-02-05 | 通过 | com.riccon.rbac.config.ParamApiIT#disableParamBlocksReadAndEnableRestoresValue | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-010 | 按启用参数编码读取返回参数值 | 接口-正向 | P0 | AC-CONFIG-02-06 | 通过 | com.riccon.rbac.config.ParamApiIT#getEnabledParamByCodeReturnsValue | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-011 | 按不存在参数编码读取返回未找到 | 接口-边界 | P1 | AC-CONFIG-02-07 | 通过 | com.riccon.rbac.config.ParamApiIT#getParamByCodeUnknownReturnsNotFound | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-012 | 删除参数成功并从列表移除且按编码读取返回未找到 | 接口-正向 | P1 | AC-CONFIG-02-08 | 通过 | com.riccon.rbac.config.ParamApiIT#deleteParamSucceedsAndReadReturnsNotFound | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-013 | 无参数管理权限用户新增与删除参数均被拒绝 | 接口-权限 | P0 | AC-CONFIG-02-09 | 通过 | com.riccon.rbac.config.ParamApiIT#paramCreateAndDeleteForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-014 | 参数列表按编码精确筛选与不存在编码返回空分页且详情返回字段 | 接口-正向 | P1 | AC-CONFIG-02-10 | 通过 | com.riccon.rbac.config.ParamApiIT#filterParamByCodeAndDetailReturnsFields | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-015 | 参数停用成功与重复编码失败均写入操作审计 | 接口-正向 | P1 | AC-CONFIG-02-11 | 通过 | com.riccon.rbac.config.ParamApiIT#paramWritesAndFailureWriteAuditRecords | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-016 | 具备与不具备参数读取权限项的用户按编码读取结果不同 | 接口-权限 | P0 | AC-CONFIG-02-12 | 通过 | com.riccon.rbac.config.ParamApiIT#paramReadPermissionControlsByCodeAccess | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-017 | 新增参数同键同参重放返回首次结果且不重复创建参数 | 接口-正向 | P1 | AC-CONFIG-02-02 | 通过 | com.riccon.rbac.config.ParamApiIT#createParamSameKeyReplayReturnsFirstResult | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-018 | 新增参数同键不同参数返回幂等冲突且不创建参数 | 接口-异常 | P1 | AC-CONFIG-02-02 | 通过 | com.riccon.rbac.config.ParamApiIT#createParamSameKeyDifferentPayloadConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-019 | 不同管理员复用同一参数幂等键按冲突拒绝且不重放 | 接口-异常 | P1 | AC-CONFIG-02-02 | 通过 | com.riccon.rbac.config.ParamApiIT#createParamCrossUserSameKeyConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-020 | 编辑启停删除参数携带过期版本均返回乐观锁冲突且参数不变 | 接口-边界 | P0 | AC-CONFIG-02-04 | 通过 | com.riccon.rbac.config.ParamApiIT#paramWriteStaleVersionConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-021 | 新增参数缺失 Idempotency-Key 返回参数校验错误 | 接口-异常 | P1 | AC-CONFIG-02-02 | 通过 | com.riccon.rbac.config.ParamApiIT#createParamMissingIdempotencyKeyRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-02-022 | API-RBAC-006 参数全部非豁免写接口幂等重放与冲突矩阵 | 集成-正向 | P0 | AC-CONFIG-02-02 | 通过 | com.riccon.rbac.config.ParamApiIT#paramWriteEndpointsIdempotencyMatrix | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-CONFIG-02-001 参数列表分页查询与按名称状态筛选返回匹配记录

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-01 |
| 前置条件 | 存在参数 sys.upload.limit（名称上传限制、参数值 10、ENABLED）与 sys.other（名称其他参数、DISABLED）；操作者具备 sys:param:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/params?pageNum=1&pageSize=20；2) 调用 GET /v1/params?paramName=上传限制；3) 调用 GET /v1/params?enableStatus=DISABLED。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.total 等于参数总数、list 每项含 paramId、paramCode、paramName、paramValue、enableStatus、remark、version；2) 按名称筛选仅返回 sys.upload.limit；3) 按状态 DISABLED 筛选仅返回 sys.other。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-01；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-002 新增参数未指定状态时默认启用并记录审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-02-02 |
| 前置条件 | 操作者具备 sys:param:create 与 sys:param:list 权限；编码 sys.upload.limit 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/params，提交 paramCode=sys.upload.limit、paramName=上传限制、paramValue=10、不提交 enableStatus；2) 调用 GET /v1/params/{新建参数标识}；3) 查询操作审计 operationType=CREATE targetType=PARAM。 |
| 预期结果 | 1) 创建返回 HTTP 200、code=0、data.paramId 非空、data.version=0；2) 详情 paramCode=sys.upload.limit、paramName=上传限制、paramValue=10、enableStatus=ENABLED、remark=空字符串；3) 审计新增 1 条 moduleType=CONFIG、operationType=CREATE、targetType=PARAM、resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-003 新增参数使用已存在编码被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-03 |
| 前置条件 | 已存在参数编码 sys.upload.limit；操作者具备 sys:param:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/params，提交 paramCode=sys.upload.limit、paramName=重复编码参数、paramValue=20。 |
| 预期结果 | 1) 返回 HTTP 409、code=160009、message=参数编码已存在、data=null；2) 参数数量不增加。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-004 新增参数值为空被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-03 |
| 前置条件 | 操作者具备 sys:param:create 权限；编码 sys.blank.value 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/params，提交 paramCode=sys.blank.value、paramName=空值参数、paramValue=空字符串。 |
| 预期结果 | 1) 返回 HTTP 400、code=160012、message=参数值必填、data=null；2) 参数未创建。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-005 新增参数名称为空被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-03 |
| 前置条件 | 操作者具备 sys:param:create 权限；编码 sys.blank.name 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/params，提交 paramCode=sys.blank.name、paramName=空字符串、paramValue=10。 |
| 预期结果 | 1) 返回 HTTP 400、code=160011、message=参数名称必填、data=null；2) 参数未创建。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-006 新增参数状态为非法值被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-03 |
| 前置条件 | 操作者具备 sys:param:create 权限；编码 sys.invalid.status 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/params，提交 paramCode=sys.invalid.status、paramName=非法状态参数、paramValue=10、enableStatus=PAUSED。 |
| 预期结果 | 1) 返回 HTTP 400、code=160008、message=状态取值非法、data=null；2) 参数未创建。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-007 编辑参数修改编码被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-03 |
| 前置条件 | 存在参数 P（paramCode=sys.upload.limit、version=v）；操作者具备 sys:param:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/params/{P 标识}，提交 paramCode=sys.upload.limit.new、paramName=上传限制、paramValue=10、remark=原备注、version=v；2) 调用 GET /v1/params/{P 标识}。 |
| 预期结果 | 1) 返回 HTTP 400、code=160010、message=参数编码不可修改、data=null；2) 详情 paramCode 仍为 sys.upload.limit、version=v。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-008 编辑参数名称参数值与备注成功并记录变更前后值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-04 |
| 前置条件 | 存在参数 P（paramCode=sys.upload.limit、paramName=上传限制、paramValue=10、remark=旧备注、version=v）；操作者具备 sys:param:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/params/{P 标识}，提交 paramCode=sys.upload.limit、paramName=上传大小限制、paramValue=20、remark=新备注、version=v；2) 调用 GET /v1/params/{P 标识}；3) 查询操作审计 operationType=UPDATE targetId=P 标识。 |
| 预期结果 | 1) 编辑返回 HTTP 200、code=0、data.paramId=P 标识、data.version=v+1；2) 详情 paramName=上传大小限制、paramValue=20、remark=新备注；3) 审计 resultStatus=SUCCESS、changeBefore 含上传限制、10、旧备注，changeAfter 含上传大小限制、20、新备注。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-04；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-009 停用参数后按编码读取返回已停用且重新启用后返回原值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-02-05 |
| 前置条件 | 存在启用参数 P（paramCode=sys.upload.limit、paramValue=10、version=v）；操作者具备 sys:param:status 与 sys:param:read 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/params/{P 标识}/status，提交 enableStatus=DISABLED、version=v；2) 调用 GET /v1/params/by-code/sys.upload.limit；3) 携带新键调用 PUT /v1/params/{P 标识}/status，提交 enableStatus=ENABLED、version=v+1；4) 调用 GET /v1/params/by-code/sys.upload.limit；5) 查询操作审计 operationType=DISABLE 与 ENABLE（targetId=P 标识）。 |
| 预期结果 | 1) 停用返回 HTTP 200、code=0、data.enableStatus=DISABLED、data.version=v+1；2) 读取返回 HTTP 409、code=160013、message=参数已停用、data=null；3) 启用返回 HTTP 200、code=0、data.enableStatus=ENABLED、data.version=v+2；4) 读取返回 HTTP 200、code=0、data.paramValue=10；5) 审计存在 2 条 resultStatus=SUCCESS 记录，changeBefore/changeAfter 分别记录 ENABLED→DISABLED 与 DISABLED→ENABLED。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-05；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-010 按启用参数编码读取返回参数值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-02-06 |
| 前置条件 | 存在启用参数 sys.upload.limit，paramValue=10；调用方具备 sys:param:read 权限。 |
| 操作步骤 | 1) 调用 GET /v1/params/by-code/sys.upload.limit；2) 核对 data 字段。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.paramCode=sys.upload.limit、data.paramName=上传限制、data.paramValue=10。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-06；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-011 按不存在参数编码读取返回未找到

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-07 |
| 前置条件 | 参数编码 sys.unknown 不存在；调用方具备 sys:param:read 权限。 |
| 操作步骤 | 1) 调用 GET /v1/params/by-code/sys.unknown。 |
| 预期结果 | 1) 返回 HTTP 404、code=100004、message=资源不存在、data=null。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-07；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-012 删除参数成功并从列表移除且按编码读取返回未找到

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-08 |
| 前置条件 | 存在参数 P（paramCode=sys.upload.limit、version=v）；操作者具备 sys:param:delete、sys:param:list、sys:param:read 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/params/{P 标识}；2) 调用 GET /v1/params?pageSize=200；3) 调用 GET /v1/params/by-code/sys.upload.limit；4) 查询操作审计 operationType=DELETE targetId=P 标识。 |
| 预期结果 | 1) 删除返回 HTTP 200、code=0、message=success、data=null；2) 列表不再包含 P；3) 按编码读取返回 HTTP 404、code=100004、message=资源不存在、data=null；4) 审计新增 moduleType=CONFIG、operationType=DELETE、targetType=PARAM、targetId=P 标识、resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-08；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-013 无参数管理权限用户新增与删除参数均被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-02-09 |
| 前置条件 | 普通用户 lisi 不具备 sys:param:create 与 sys:param:delete 权限；存在参数 P（version=v）。 |
| 操作步骤 | 1) lisi 携带新 Idempotency-Key 调用 POST /v1/params 提交合法新增参数请求；2) lisi 携带新键与 version=v 调用 DELETE /v1/params/{P 标识}；3) 查询参数列表。 |
| 预期结果 | 1) 两次请求均返回 HTTP 403、code=100003、message=无操作权限、data=null；2) 参数数量不变，P 字段与 version=v 不变。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-09；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-014 参数列表按编码精确筛选与不存在编码返回空分页且详情返回字段

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-10 |
| 前置条件 | 存在参数 sys.upload.limit 与其他参数；操作者具备 sys:param:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/params?paramCode=sys.upload.limit；2) 调用 GET /v1/params?paramCode=not_exist_param；3) 调用 GET /v1/params/{sys.upload.limit 参数标识}。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.total=1、list[0].paramCode=sys.upload.limit；2) 步骤 2 返回 HTTP 200、code=0、data.total=0、data.list=[]；3) 详情返回 HTTP 200、code=0、data 含 paramCode、paramName、paramValue、enableStatus、remark、version。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-10；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-015 参数停用成功与重复编码失败均写入操作审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-11 |
| 前置条件 | 管理员具备 sys:param:status、sys:param:create、sys:audit:query 权限；存在启用参数 sys.upload.limit（version=v）。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/params/{参数标识}/status，提交 enableStatus=DISABLED、version=v；2) 携带新键调用 POST /v1/params 提交 paramCode=sys.upload.limit、paramName=重复参数、paramValue=10；3) 调用 GET /v1/audit/operation-logs?moduleType=CONFIG&pageSize=200 并筛选 targetType=PARAM。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.enableStatus=DISABLED；步骤 2 返回 HTTP 409、code=160009；2) 审计存在 1 条 resultStatus=SUCCESS、operationType=DISABLE、targetType=PARAM、targetId=参数标识、changeBefore 中 enableStatus=ENABLED、changeAfter 中 enableStatus=DISABLED 的记录；3) 审计存在 1 条 resultStatus=FAILURE、operationType=CREATE、targetType=PARAM、failureReason=参数编码已存在的记录；每条记录含 operatorAccount 脱敏值、operateTime、sourceIp、moduleType=CONFIG。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-11；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-016 具备与不具备参数读取权限项的用户按编码读取结果不同

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-02-12 |
| 前置条件 | 存在启用参数 sys.upload.limit，paramValue=10；用户 reader 具备 sys:param:read，用户 noreader 不具备 sys:param:read；两者均已登录。 |
| 操作步骤 | 1) reader 调用 GET /v1/params/by-code/sys.upload.limit；2) noreader 调用 GET /v1/params/by-code/sys.upload.limit。 |
| 预期结果 | 1) reader 返回 HTTP 200、code=0、data.paramValue=10；2) noreader 返回 HTTP 403、code=100003、message=无操作权限、data=null，不返回参数值。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-12；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-017 新增参数同键同参重放返回首次结果且不重复创建参数

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-02 |
| 前置条件 | 操作者具备 sys:param:create 权限；编码 sys.replay.017 未被占用；已用 Idempotency-Key=IDEM-PARAM-017 创建成功。 |
| 操作步骤 | 1) 使用相同 Idempotency-Key=IDEM-PARAM-017 与相同请求体再次调用 POST /v1/params；2) 查询该编码参数数量与 CREATE 审计数量。 |
| 预期结果 | 1) 返回 HTTP 200、code=0，data.paramId 与 data.version=0 与首次相同，响应头 Idempotent-Replay=true；2) sys.replay.017 仅 1 条，CREATE 审计仅 1 条。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-018 新增参数同键不同参数返回幂等冲突且不创建参数

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-02 |
| 前置条件 | 编码 sys.replay.018 已通过 Idempotency-Key=IDEM-PARAM-018 创建成功。 |
| 操作步骤 | 1) 使用 Idempotency-Key=IDEM-PARAM-018 再次调用 POST /v1/params，保持 paramCode 不变但 paramValue 改为 99；2) 查询参数列表。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，响应头不含 Idempotent-Replay=true；2) sys.replay.018 仅 1 条且参数值保持首次创建值。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-019 不同管理员复用同一参数幂等键按冲突拒绝且不重放

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-02 |
| 前置条件 | 管理员 admin1 与 admin2 均具备 sys:param:create 权限；admin1 已用 Idempotency-Key=IDEM-PARAM-019 创建 sys.replay.019 成功。 |
| 操作步骤 | 1) admin2 使用 Idempotency-Key=IDEM-PARAM-019 调用 POST /v1/params 提交合法新参数 sys.replay.019b；2) 查询参数列表。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，不重放 admin1 的 paramId；2) sys.replay.019b 未创建。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-020 编辑启停删除参数携带过期版本均返回乐观锁冲突且参数不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-02-04 |
| 前置条件 | 存在参数 P（version=3，enableStatus=ENABLED）；管理员具备 sys:param:update、sys:param:status、sys:param:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/params/{P 标识} 提交合法字段与 version=2；2) 携带新键调用 PUT /v1/params/{P 标识}/status 提交 DISABLED、version=2；3) 携带新键与 version=2 调用 DELETE /v1/params/{P 标识}；4) 调用 GET /v1/params/{P 标识}。 |
| 预期结果 | 1) 三次请求均返回 HTTP 409、code=100005、message=资源状态冲突、data=null；2) 参数详情仍为 version=3、ENABLED，字段不变且参数仍存在。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-04；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-021 新增参数缺失 Idempotency-Key 返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-02-02 |
| 前置条件 | 操作者具备 sys:param:create 权限；编码 sys.noheader.021 未被占用。 |
| 操作步骤 | 1) 不携带 Idempotency-Key 调用 POST /v1/params 提交合法新增参数请求；2) 查询该编码是否存在。 |
| 预期结果 | 1) 返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 参数未创建。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

### TC-CONFIG-02-022 API-RBAC-006 参数全部非豁免写接口幂等重放与冲突矩阵

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-02-02 |
| 前置条件 | 管理员与另一不同认证用户均具备参数管理全部权限；存在独立参数测试数据；为 POST /v1/params、PUT /v1/params/{paramId}、PUT /v1/params/{paramId}/status、DELETE /v1/params/{paramId} 分别准备独立幂等键与数据。 |
| 操作步骤 | 1) 对 4 个非豁免写接口分别以同键同参首次调用并记录响应；2) 对每个接口用相同键与相同请求体再次调用；3) 对每个接口使用相同键但改变业务字段（paramName/paramValue/enableStatus/version 等）调用；4) 由另一认证用户复用每个接口的同一键调用；5) 核对参数数据与审计无额外副作用。 |
| 预期结果 | 1) 步骤 2 的 4 个接口均返回与首次相同状态码与响应体且响应头 Idempotent-Replay=true；2) 步骤 3 与步骤 4 的每次调用均返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，且不重放首次响应；3) 每个接口实际参数变更与成功审计仅发生 1 次，无重复创建或重复状态变更。 |
| 依据 | FEAT-CONFIG-02 §6 AC-CONFIG-02-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-11 至 API-RBAC-006-17；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3 |

## 3. 设计方法记录

- 等价类划分：正向类 9 条（TC-CONFIG-02-001、TC-CONFIG-02-002、TC-CONFIG-02-008、TC-CONFIG-02-009、TC-CONFIG-02-010、TC-CONFIG-02-012、TC-CONFIG-02-014、TC-CONFIG-02-015、TC-CONFIG-02-017）；异常类 8 条（TC-CONFIG-02-003、TC-CONFIG-02-004、TC-CONFIG-02-005、TC-CONFIG-02-006、TC-CONFIG-02-007、TC-CONFIG-02-018、TC-CONFIG-02-019、TC-CONFIG-02-021）；权限类 2 条（TC-CONFIG-02-013、TC-CONFIG-02-016）；边界类 2 条（TC-CONFIG-02-011、TC-CONFIG-02-020）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-CONFIG-02-011（按不存在参数编码读取返回未找到）；TC-CONFIG-02-020（编辑启停删除参数携带过期版本均返回乐观锁冲突且参数不变）。
- 状态迁移分析：TC-CONFIG-02-002（新增参数未指定状态时默认启用并记录审计）；TC-CONFIG-02-009（停用参数后按编码读取返回已停用且重新启用后返回原值）；TC-CONFIG-02-010（按启用参数编码读取返回参数值）；TC-CONFIG-02-012（删除参数成功并从列表移除且按编码读取返回未找到）；TC-CONFIG-02-013（无参数管理权限用户新增与删除参数均被拒绝）；TC-CONFIG-02-015（参数停用成功与重复编码失败均写入操作审计）；TC-CONFIG-02-020（编辑启停删除参数携带过期版本均返回乐观锁冲突且参数不变）。
- 条件组合分析：TC-CONFIG-02-001（参数列表分页查询与按名称状态筛选返回匹配记录）；TC-CONFIG-02-014（参数列表按编码精确筛选与不存在编码返回空分页且详情返回字段）；TC-CONFIG-02-017（新增参数同键同参重放返回首次结果且不重复创建参数）。
- 异常注入与失败路径：本特性未设计下游依赖故障注入用例；异常/约束拒绝用例 8 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 22 条用例，分布为接口测试 21 条、集成测试 1 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit/Playwright 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-CONFIG-02 | 12 | 12 | 22 | 7 | 15 | 10 | 2 | 8 | 2 |

覆盖结论：FEAT-CONFIG-02 的 12 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 22 条用例全部通过（22/22，失败 0、阻塞 0、未执行 0），P0 7 条、P1 15 条全部通过。

**执行统计：** 用例总数 22，已执行 22，通过 22，失败 0，阻塞 0，未执行 0，通过率 100%；P0 7 条通过 7，P1 15 条通过 15。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0.md`。

## 5. 未覆盖项

- 本特性 12 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-CONFIG-02 的 12 条 AC 与 22 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：22 条用例结果全部改为「通过」并回填真实 JUnit/E2E/axe 证据路径与执行统计（22/22 通过，失败 0、阻塞 0、未执行 0） |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
