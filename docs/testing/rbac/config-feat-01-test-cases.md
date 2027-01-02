---
template_version: v4.0
version: v1.1
title: 字典管理特性测试用例集
特性: FEAT-CONFIG-01
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 字典管理特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-CONFIG-01《字典管理特性》v1.0 第 4、6 节、API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2、DB-RBAC-001 v1.9 与《测试规范》。用例编号按 `TC-CONFIG-01-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为 JUnit/Playwright 实际测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-CONFIG-01-001 | 字典类型列表分页查询与按名称状态筛选返回匹配记录 | 接口-正向 | P1 | AC-CONFIG-01-01 | 通过 | com.riccon.rbac.config.DictApiIT#listDictTypesPagedAndFiltersByNameStatus | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-002 | 新增字典类型未指定状态时默认启用并记录审计 | 接口-正向 | P0 | AC-CONFIG-01-02 | 通过 | com.riccon.rbac.config.DictApiIT#createDictTypeDefaultsEnabledAndAudits | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-003 | 新增字典类型使用已存在编码被拒绝 | 接口-异常 | P1 | AC-CONFIG-01-03 | 通过 | com.riccon.rbac.config.DictApiIT#createDictTypeDuplicateCodeRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-004 | 新增字典类型名称为空被拒绝 | 接口-异常 | P1 | AC-CONFIG-01-03 | 通过 | com.riccon.rbac.config.DictApiIT#createDictTypeBlankNameRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-005 | 新增字典类型状态为非法值被拒绝 | 接口-异常 | P1 | AC-CONFIG-01-03 | 通过 | com.riccon.rbac.config.DictApiIT#createDictTypeInvalidStatusRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-006 | 编辑字典类型修改编码被拒绝 | 接口-异常 | P1 | AC-CONFIG-01-03 | 通过 | com.riccon.rbac.config.DictApiIT#updateDictTypeCodeImmutableRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-007 | 新增两个字典项未指定状态时默认启用且列表按显示顺序升序返回 | 接口-正向 | P0 | AC-CONFIG-01-04 | 通过 | com.riccon.rbac.config.DictApiIT#createDictItemsDefaultEnabledAndSorted | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-008 | 同一字典类型下新增重复字典项值被拒绝 | 接口-异常 | P1 | AC-CONFIG-01-05 | 通过 | com.riccon.rbac.config.DictApiIT#createDictItemDuplicateValueRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-009 | 新增字典项值为空被拒绝 | 接口-异常 | P1 | AC-CONFIG-01-05 | 通过 | com.riccon.rbac.config.DictApiIT#createDictItemBlankValueRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-010 | 新增字典项标签为空被拒绝 | 接口-异常 | P1 | AC-CONFIG-01-05 | 通过 | com.riccon.rbac.config.DictApiIT#createDictItemBlankLabelRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-011 | 新增字典项显示顺序为 0 被拒绝 | 接口-异常 | P1 | AC-CONFIG-01-05 | 通过 | com.riccon.rbac.config.DictApiIT#createDictItemZeroDisplayOrderRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-012 | 编辑字典项标签与显示顺序成功并记录变更前后值 | 接口-正向 | P1 | AC-CONFIG-01-06 | 通过 | com.riccon.rbac.config.DictApiIT#updateDictItemLabelOrderSucceedsWithAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-013 | 删除字典项成功并从列表移除且审计记录删除前值 | 接口-正向 | P1 | AC-CONFIG-01-06 | 通过 | com.riccon.rbac.config.DictApiIT#deleteDictItemSucceedsAndAuditsBeforeValue | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-014 | 按字典类型编码获取启用字典项仅返回启用项并按显示顺序升序排列 | 接口-正向 | P0 | AC-CONFIG-01-07 | 通过 | com.riccon.rbac.config.DictApiIT#getEnabledDictItemsReturnsEnabledSortedOnly | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-015 | 停用字典类型返回空列表且重新启用后停用字典项被过滤 | 接口-边界 | P0 | AC-CONFIG-01-08 | 通过 | com.riccon.rbac.config.DictApiIT#disabledDictTypeReturnsEmptyThenReenableFiltersDisabledItem | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-016 | 按不存在的字典类型编码获取字典项返回空列表 | 接口-边界 | P1 | AC-CONFIG-01-09 | 通过 | com.riccon.rbac.config.DictApiIT#getEnabledDictItemsUnknownCodeReturnsEmpty | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-017 | 删除存在字典项的字典类型被拒绝 | 接口-异常 | P1 | AC-CONFIG-01-10 | 通过 | com.riccon.rbac.config.DictApiIT#deleteDictTypeWithItemsRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-018 | 删除无字典项的字典类型成功并从列表移除 | 接口-正向 | P1 | AC-CONFIG-01-11 | 通过 | com.riccon.rbac.config.DictApiIT#deleteEmptyDictTypeSucceedsAndAudits | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-019 | 无字典管理权限用户删除字典类型被拒绝 | 接口-权限 | P1 | AC-CONFIG-01-12 | 通过 | com.riccon.rbac.config.DictApiIT#deleteDictTypeForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-020 | 无字典管理权限用户新增字典类型与删除字典项均被拒绝 | 接口-权限 | P0 | AC-CONFIG-01-13 | 通过 | com.riccon.rbac.config.DictApiIT#dictTypeCreateAndDictItemDeleteForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-021 | 字典类型列表按编码精确筛选与不存在编码返回空分页且详情返回字段 | 接口-正向 | P1 | AC-CONFIG-01-14 | 通过 | com.riccon.rbac.config.DictApiIT#filterDictTypeByCodeAndDetailReturnsFields | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-022 | 字典类型与字典项停用成功及重复编码失败写入操作审计 | 接口-正向 | P1 | AC-CONFIG-01-15 | 通过 | com.riccon.rbac.config.DictApiIT#dictWritesAndFailureWriteAuditRecords | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-023 | 具备与不具备字典读取权限项的用户按编码获取字典项结果不同 | 接口-权限 | P0 | AC-CONFIG-01-16 | 通过 | com.riccon.rbac.config.DictApiIT#dictReadPermissionControlsEnabledItemsAccess | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-024 | API-RBAC-006 文档与 OpenAPI 3.1 契约一致 | 契约-正向 | P0 | AC-CONFIG-01-01 | 通过 | com.riccon.rbac.contract.Api006ConfigContractTest#openapiMatchesApiDoc | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-025 | 新增字典类型同键同参重放返回首次结果且不重复创建类型 | 接口-正向 | P1 | AC-CONFIG-01-02 | 通过 | com.riccon.rbac.config.DictApiIT#createDictTypeSameKeyReplayReturnsFirstResult | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-026 | 新增字典类型同键不同参数返回幂等冲突且不创建类型 | 接口-异常 | P1 | AC-CONFIG-01-02 | 通过 | com.riccon.rbac.config.DictApiIT#createDictTypeSameKeyDifferentPayloadConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-027 | 不同管理员复用同一字典类型幂等键按冲突拒绝且不重放 | 接口-异常 | P1 | AC-CONFIG-01-02 | 通过 | com.riccon.rbac.config.DictApiIT#createDictTypeCrossUserSameKeyConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-028 | 编辑删除字典类型携带过期版本均返回乐观锁冲突且类型不变 | 接口-边界 | P0 | AC-CONFIG-01-03 | 通过 | com.riccon.rbac.config.DictApiIT#dictTypeWriteStaleVersionConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-029 | 新增字典类型缺失 Idempotency-Key 返回参数校验错误 | 接口-异常 | P1 | AC-CONFIG-01-02 | 通过 | com.riccon.rbac.config.DictApiIT#createDictTypeMissingIdempotencyKeyRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-030 | 字典项筛选参数 itemLabel 或 itemValue 超过长度上限返回参数校验错误 | 接口-边界 | P1 | AC-CONFIG-01-07 | 通过 | com.riccon.rbac.config.DictApiIT#dictItemFilterParamOverLengthRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-CONFIG-01-031 | API-RBAC-006 全部非豁免写接口幂等重放与冲突矩阵 | 集成-正向 | P0 | AC-CONFIG-01-02 | 通过 | com.riccon.rbac.config.DictApiIT#dictWriteEndpointsIdempotencyMatrix | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-CONFIG-01-001 字典类型列表分页查询与按名称状态筛选返回匹配记录

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-01 |
| 前置条件 | 存在字典类型 user_status（名称用户状态、ENABLED）、dict_gender（名称性别、DISABLED）；操作者具备 sys:dict:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/dict-types?pageNum=1&pageSize=20；2) 调用 GET /v1/dict-types?dictName=用户状态；3) 调用 GET /v1/dict-types?enableStatus=DISABLED。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.total 等于字典类型总数、list 每项含 dictTypeId、dictCode、dictName、enableStatus、remark、version；2) 按 dictName 筛选仅返回 user_status；3) 按 enableStatus=DISABLED 筛选仅返回 dict_gender。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-01；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-002 新增字典类型未指定状态时默认启用并记录审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-01-02 |
| 前置条件 | 操作者具备 sys:dict:create 与 sys:dict:list 权限；编码 user_status 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/dict-types，提交 dictCode=user_status、dictName=用户状态、不提交 enableStatus；2) 调用 GET /v1/dict-types/{新建类型标识}；3) 查询操作审计 moduleType=CONFIG&operationType=CREATE&targetType=DICT_TYPE。 |
| 预期结果 | 1) 创建返回 HTTP 200、code=0、data.dictTypeId 非空、data.version=0；2) 详情 dictCode=user_status、dictName=用户状态、enableStatus=ENABLED、remark=空字符串；3) 审计新增 1 条 resultStatus=SUCCESS、targetId 为新建类型标识的记录。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-003 新增字典类型使用已存在编码被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-03 |
| 前置条件 | 已存在字典类型编码 user_status；操作者具备 sys:dict:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/dict-types，提交 dictCode=user_status、dictName=重复编码类型。 |
| 预期结果 | 1) 返回 HTTP 409、code=160001、message=字典类型编码已存在、data=null；2) 字典类型数量不增加。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-004 新增字典类型名称为空被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-03 |
| 前置条件 | 操作者具备 sys:dict:create 权限；编码 blank_name_type 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/dict-types，提交 dictCode=blank_name_type、dictName=空字符串、enableStatus=ENABLED。 |
| 预期结果 | 1) 返回 HTTP 400、code=160014、message=名称必填、data=null；2) 字典类型未创建。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-005 新增字典类型状态为非法值被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-03 |
| 前置条件 | 操作者具备 sys:dict:create 权限；编码 invalid_status_type 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/dict-types，提交 dictCode=invalid_status_type、dictName=非法状态类型、enableStatus=PAUSED。 |
| 预期结果 | 1) 返回 HTTP 400、code=160008、message=状态取值非法、data=null；2) 字典类型未创建。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-006 编辑字典类型修改编码被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-03 |
| 前置条件 | 存在字典类型 T（dictCode=user_status、version=v）；操作者具备 sys:dict:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/dict-types/{T 标识}，提交 dictCode=user_status_new、dictName=用户状态、enableStatus=ENABLED、remark=原备注、version=v；2) 调用 GET /v1/dict-types/{T 标识}。 |
| 预期结果 | 1) 返回 HTTP 400、code=160002、message=字典类型编码不可修改、data=null；2) 详情 dictCode 仍为 user_status、version=v。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-007 新增两个字典项未指定状态时默认启用且列表按显示顺序升序返回

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-01-04 |
| 前置条件 | 存在字典类型 user_status；操作者具备 sys:dict:create 与 sys:dict:list 权限；该类型下无字典项。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/dict-types/{user_status 标识}/items，提交 itemLabel=启用、itemValue=1、displayOrder=1、不提交 enableStatus；2) 携带新键提交 itemLabel=停用、itemValue=0、displayOrder=2、不提交 enableStatus；3) 调用 GET /v1/dict-types/{user_status 标识}/items；4) 查询操作审计 targetType=DICT_ITEM&operationType=CREATE。 |
| 预期结果 | 1) 两次创建均返回 HTTP 200、code=0、data.dictItemId 非空、data.version=0；2) 列表 data.total=2、data.list[0].itemValue=1、data.list[1].itemValue=0，两项 enableStatus 均为 ENABLED，按 displayOrder 升序；3) 审计新增 2 条 resultStatus=SUCCESS 的 DICT_ITEM CREATE 记录。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-04；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-008 同一字典类型下新增重复字典项值被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-05 |
| 前置条件 | 字典类型 user_status 下已存在 itemValue=1 的字典项；操作者具备 sys:dict:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/dict-types/{user_status 标识}/items，提交 itemLabel=重复启用、itemValue=1、displayOrder=3。 |
| 预期结果 | 1) 返回 HTTP 409、code=160003、message=字典项值已存在、data=null；2) 该类型下 itemValue=1 的记录数仍为 1。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-05；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-009 新增字典项值为空被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-05 |
| 前置条件 | 字典类型 user_status 存在；操作者具备 sys:dict:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/dict-types/{user_status 标识}/items，提交 itemLabel=空值项、itemValue=空字符串、displayOrder=3。 |
| 预期结果 | 1) 返回 HTTP 400、code=160004、message=字典项值必填、data=null；2) 字典项未创建。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-05；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-010 新增字典项标签为空被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-05 |
| 前置条件 | 字典类型 user_status 存在；操作者具备 sys:dict:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/dict-types/{user_status 标识}/items，提交 itemLabel=空字符串、itemValue=9、displayOrder=3。 |
| 预期结果 | 1) 返回 HTTP 400、code=160005、message=标签必填、data=null；2) 字典项未创建。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-05；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-011 新增字典项显示顺序为 0 被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-05 |
| 前置条件 | 字典类型 user_status 存在；操作者具备 sys:dict:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/dict-types/{user_status 标识}/items，提交 itemLabel=零顺序项、itemValue=8、displayOrder=0。 |
| 预期结果 | 1) 返回 HTTP 400、code=160006、message=显示顺序必须为正整数、data=null；2) 字典项未创建。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-05；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-012 编辑字典项标签与显示顺序成功并记录变更前后值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-06 |
| 前置条件 | 存在字典项 I（itemValue=1、itemLabel=启用、displayOrder=1、enableStatus=ENABLED、version=v）；操作者具备 sys:dict:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/dict-items/{I 标识}，提交 itemValue=1、itemLabel=已启用、displayOrder=5、enableStatus=ENABLED、version=v；2) 调用 GET /v1/dict-types/{所属类型标识}/items；3) 查询操作审计 operationType=UPDATE targetId=I 标识。 |
| 预期结果 | 1) 编辑返回 HTTP 200、code=0、data.dictItemId=I 标识、data.version=v+1；2) 列表项 itemLabel=已启用、displayOrder=5；3) 审计 resultStatus=SUCCESS、changeBefore 含启用与 1、changeAfter 含已启用与 5。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-06；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-013 删除字典项成功并从列表移除且审计记录删除前值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-06 |
| 前置条件 | 存在字典项 I（所属类型 user_status、itemValue=0、itemLabel=停用、version=v）；操作者具备 sys:dict:delete 与 sys:dict:list 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/dict-items/{I 标识}；2) 调用 GET /v1/dict-types/{user_status 标识}/items；3) 查询操作审计 operationType=DELETE targetId=I 标识。 |
| 预期结果 | 1) 删除返回 HTTP 200、code=0、message=success、data=null；2) 列表不再包含 I；3) 审计新增 moduleType=CONFIG、operationType=DELETE、targetType=DICT_ITEM、targetId=I 标识、resultStatus=SUCCESS、changeBefore 含 itemValue=0 与 itemLabel=停用的记录。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-06；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-014 按字典类型编码获取启用字典项仅返回启用项并按显示顺序升序排列

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-01-07 |
| 前置条件 | 字典类型 user_status 状态为 ENABLED；其下字典项 E1（itemValue=1、itemLabel=启用、displayOrder=1、ENABLED）、E2（itemValue=2、itemLabel=草稿、displayOrder=2、ENABLED）、D1（itemValue=0、itemLabel=停用、displayOrder=3、DISABLED）；调用方具备 sys:dict:read 权限。 |
| 操作步骤 | 1) 调用 GET /v1/dictionaries/user_status/items?pageNum=1&pageSize=20；2) 核对 data.total、data.list 与字段。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.total=2、data.list 长度=2；2) data.list[0].itemValue=1、data.list[1].itemValue=2，均含 itemLabel 与 displayOrder；3) 不包含 itemValue=0 的停用字典项。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-07；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-015 停用字典类型返回空列表且重新启用后停用字典项被过滤

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-01-08 |
| 前置条件 | 字典类型 user_status（version=v）含启用字典项 itemValue=1 与 itemValue=0；操作者具备 sys:dict:update 与 sys:dict:read 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/dict-types/{user_status 标识}，提交 enableStatus=DISABLED、其余字段不变、version=v；2) 调用 GET /v1/dictionaries/user_status/items；3) 另取新键提交 enableStatus=ENABLED、version=v+1；4) 携带新键调用 PUT /v1/dict-items/{itemValue=0 字典项标识} 提交 enableStatus=DISABLED、version=该项当前版本；5) 调用 GET /v1/dictionaries/user_status/items。 |
| 预期结果 | 1) 步骤 2 返回 HTTP 200、code=0、data.total=0、data.list=[]；2) 步骤 3 返回 HTTP 200、code=0、data.enableStatus=ENABLED、data.version=v+2；3) 步骤 5 返回 HTTP 200、code=0、data.total=1，data.list 包含 itemValue=1 且不包含 itemValue=0。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-08；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-016 按不存在的字典类型编码获取字典项返回空列表

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-09 |
| 前置条件 | 字典类型编码 unknown_type 不存在；调用方具备 sys:dict:read 权限。 |
| 操作步骤 | 1) 调用 GET /v1/dictionaries/unknown_type/items。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.total=0、data.list=[]，不返回 404。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-09；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-017 删除存在字典项的字典类型被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-10 |
| 前置条件 | 字典类型 user_status 下存在字典项，version=v；操作者具备 sys:dict:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/dict-types/{user_status 标识}；2) 调用 GET /v1/dict-types/{user_status 标识}。 |
| 预期结果 | 1) 返回 HTTP 409、code=160007、message=存在字典项，不可删除、data=null；2) 字典类型 user_status 仍存在且 version=v。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-10；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-018 删除无字典项的字典类型成功并从列表移除

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-11 |
| 前置条件 | 存在无字典项的字典类型 T（version=v）；操作者具备 sys:dict:delete 与 sys:dict:list 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/dict-types/{T 标识}；2) 调用 GET /v1/dict-types?pageSize=200；3) 查询操作审计 operationType=DELETE targetId=T 标识。 |
| 预期结果 | 1) 删除返回 HTTP 200、code=0、message=success、data=null；2) 列表不再包含 T；3) 审计新增 moduleType=CONFIG、operationType=DELETE、targetType=DICT_TYPE、targetId=T 标识、resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-11；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-019 无字典管理权限用户删除字典类型被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-12 |
| 前置条件 | 存在无字典项的字典类型 T（version=v）；普通用户 lisi 不具备 sys:dict:delete 权限。 |
| 操作步骤 | 1) lisi 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/dict-types/{T 标识}；2) 查询字典类型 T。 |
| 预期结果 | 1) 返回 HTTP 403、code=100003、message=无操作权限、data=null；2) T 仍存在，version=v，数据不变。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-12；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-020 无字典管理权限用户新增字典类型与删除字典项均被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-01-13 |
| 前置条件 | 普通用户 lisi 不具备 sys:dict:create 与 sys:dict:delete 权限；字典类型 user_status 下存在字典项 I（version=v）。 |
| 操作步骤 | 1) lisi 携带新 Idempotency-Key 调用 POST /v1/dict-types 提交合法新增字典类型请求；2) lisi 携带新键与 version=v 调用 DELETE /v1/dict-items/{I 标识}；3) 查询字典类型总数与该字典项。 |
| 预期结果 | 1) 两次请求均返回 HTTP 403、code=100003、message=无操作权限、data=null；2) 字典类型数量不变，字典项 I 仍存在且 version=v。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-13；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-021 字典类型列表按编码精确筛选与不存在编码返回空分页且详情返回字段

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-14 |
| 前置条件 | 存在字典类型 user_status 与多个其他字典类型；操作者具备 sys:dict:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/dict-types?dictCode=user_status；2) 调用 GET /v1/dict-types?dictCode=not_exist_code；3) 调用 GET /v1/dict-types/{user_status 标识}。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.total=1、list[0].dictCode=user_status；2) 步骤 2 返回 HTTP 200、code=0、data.total=0、data.list=[]；3) 详情返回 HTTP 200、code=0、data 含 dictCode、dictName、enableStatus、remark、version。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-14；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-022 字典类型与字典项停用成功及重复编码失败写入操作审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-15 |
| 前置条件 | 管理员具备 sys:dict:update、sys:dict:create、sys:audit:query 权限；存在字典类型 user_status（version=tV）与字典项值 1（version=iV）；user_status 状态 ENABLED，值 1 字典项状态 ENABLED。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/dict-types/{user_status 标识}，提交 enableStatus=DISABLED、其余字段不变、version=tV；2) 携带新键调用 PUT /v1/dict-items/{值 1 字典项标识}，提交 enableStatus=DISABLED、其余字段不变、version=iV；3) 携带新键调用 POST /v1/dict-types 提交 dictCode=user_status、dictName=重复编码；4) 调用 GET /v1/audit/operation-logs?moduleType=CONFIG&pageSize=200。 |
| 预期结果 | 1) 步骤 1 与步骤 2 返回 HTTP 200、code=0；步骤 3 返回 HTTP 409、code=160001；2) 审计存在两条 resultStatus=SUCCESS 记录：targetType=DICT_TYPE、targetId=user_status 标识、targetType=DICT_ITEM、targetId=值 1 项标识，changeBefore 中 enableStatus=ENABLED、changeAfter 中 enableStatus=DISABLED；3) 审计存在 1 条 resultStatus=FAILURE、operationType=CREATE、targetType=DICT_TYPE、failureReason=字典类型编码已存在的记录；4) 每条记录均含 operatorAccount 脱敏值、operateTime、sourceIp、moduleType=CONFIG。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-15；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-023 具备与不具备字典读取权限项的用户按编码获取字典项结果不同

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-01-16 |
| 前置条件 | 存在启用字典类型 user_status 与启用字典项；用户 reader 具备 sys:dict:read 权限，用户 noreader 不具备 sys:dict:read 权限；两者均已登录。 |
| 操作步骤 | 1) reader 调用 GET /v1/dictionaries/user_status/items；2) noreader 调用 GET /v1/dictionaries/user_status/items。 |
| 预期结果 | 1) reader 返回 HTTP 200、code=0、data.total 大于等于 1、data.list 为启用字典项数组；2) noreader 返回 HTTP 403、code=100003、message=无操作权限、data=null，不返回字典项。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-16；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-024 API-RBAC-006 文档与 OpenAPI 3.1 契约一致

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 契约-正向；契约测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-01-01 |
| 前置条件 | API-RBAC-006 v1.1 文档与 rbac-api-006-config-revised.openapi.yaml 位于同一设计目录且可解析。 |
| 操作步骤 | 1) 读取 API-RBAC-006 §1 总览、权限/错误码表、§2.2/2.3（含 itemLabel/itemValue 筛选参数）；2) 解析 OpenAPI 3.1 文件；3) 比对 17 个 HTTP 接口 path/method/operationId、参数长度上限 128/100、请求体/响应 schema、幂等/版本与权限标识、错误码枚举 160001 至 160014；4) 按 OpenAPI required/type/enum/长度约束对每个接口的参数规则生成负向用例并调用运行服务；5) 对每个受保护接口分别以无 token 与无权限 token 调用。 |
| 预期结果 | 1) OpenAPI 解析通过且 openapi=3.1.0、info.version=1.1.0；2) 17 个公开接口 path+method+operationId 与文档一致；3) DictTypeItem/DictItemItem/ParamItem/ParamValueResult 字段、listDictItems 的 itemLabel/itemValue 参数与最大长度、幂等/版本要求与文档一致；4) 错误码枚举与文档 §1 一致；5) 每条参数约束违反用例返回 HTTP 400 与 code=100001（业务枚举/范围错误按文档登记业务码），无 token 返回 401/100002，无权限 token 返回 403/100003 且 data=null。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-01；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-025 新增字典类型同键同参重放返回首次结果且不重复创建类型

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-02 |
| 前置条件 | 操作者具备 sys:dict:create 权限；编码 replay_dict_025 未被占用；已用 Idempotency-Key=IDEM-DICT-025 创建成功。 |
| 操作步骤 | 1) 使用相同 Idempotency-Key=IDEM-DICT-025 与相同请求体再次调用 POST /v1/dict-types；2) 查询该编码类型数量与 CREATE 审计数量。 |
| 预期结果 | 1) 返回 HTTP 200、code=0，data.dictTypeId 与 data.version=0 与首次相同，响应头 Idempotent-Replay=true；2) replay_dict_025 仅 1 条，CREATE 审计仅 1 条。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-026 新增字典类型同键不同参数返回幂等冲突且不创建类型

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-02 |
| 前置条件 | 编码 replay_dict_026 已通过 Idempotency-Key=IDEM-DICT-026 创建成功。 |
| 操作步骤 | 1) 使用 Idempotency-Key=IDEM-DICT-026 再次调用 POST /v1/dict-types，保持 dictCode 不变但 dictName 改为另一名称；2) 查询字典类型列表。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，响应头不含 Idempotent-Replay=true；2) replay_dict_026 仅 1 条且名称保持首次创建值。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-027 不同管理员复用同一字典类型幂等键按冲突拒绝且不重放

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-02 |
| 前置条件 | 管理员 admin1 与 admin2 均具备 sys:dict:create 权限；admin1 已用 Idempotency-Key=IDEM-DICT-027 创建 replay_dict_027 成功。 |
| 操作步骤 | 1) admin2 使用 Idempotency-Key=IDEM-DICT-027 调用 POST /v1/dict-types 提交合法新类型 replay_dict_027b；2) 查询字典类型列表。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，不重放 admin1 的 dictTypeId；2) replay_dict_027b 未创建。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-028 编辑删除字典类型携带过期版本均返回乐观锁冲突且类型不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-01-03 |
| 前置条件 | 存在无字典项字典类型 T（version=3）；管理员具备 sys:dict:update、sys:dict:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/dict-types/{T 标识} 提交合法名称与 enableStatus=ENABLED、version=2；2) 携带新键与 version=2 调用 DELETE /v1/dict-types/{T 标识}；3) 调用 GET /v1/dict-types/{T 标识}。 |
| 预期结果 | 1) 两次请求均返回 HTTP 409、code=100005、message=资源状态冲突、data=null；2) 类型详情仍为 version=3，名称与状态不变。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-03；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-029 新增字典类型缺失 Idempotency-Key 返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-02 |
| 前置条件 | 操作者具备 sys:dict:create 权限；编码 noheader_dict_029 未被占用。 |
| 操作步骤 | 1) 不携带 Idempotency-Key 调用 POST /v1/dict-types 提交合法新增请求；2) 查询该编码是否存在。 |
| 预期结果 | 1) 返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 字典类型未创建。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-030 字典项筛选参数 itemLabel 或 itemValue 超过长度上限返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-CONFIG-01-07 |
| 前置条件 | 存在字典类型 user_status；操作者具备 sys:dict:list 权限；测试夹具生成 129 个字符的 itemLabel 与 101 个字符的 itemValue。 |
| 操作步骤 | 1) 调用 GET /v1/dict-types/{user_status 标识}/items?itemLabel=129 个字符值；2) 调用 GET /v1/dict-types/{user_status 标识}/items?itemValue=101 个字符值。 |
| 预期结果 | 1) 两次请求均返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 不返回字典项数据。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-07；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

### TC-CONFIG-01-031 API-RBAC-006 全部非豁免写接口幂等重放与冲突矩阵

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-CONFIG-01-02 |
| 前置条件 | 管理员与另一不同认证用户均具备字典管理全部权限；存在字典类型与字典项测试数据；为 POST /v1/dict-types、PUT /v1/dict-types/{dictTypeId}、DELETE /v1/dict-types/{dictTypeId}、POST /v1/dict-types/{dictTypeId}/items、PUT /v1/dict-items/{dictItemId}、DELETE /v1/dict-items/{dictItemId} 分别准备独立幂等键与数据。 |
| 操作步骤 | 1) 对 6 个非豁免写接口分别以同键同参首次调用并记录响应；2) 对每个接口用相同键与相同请求体再次调用；3) 对每个接口使用相同键但改变业务字段（dictName/itemLabel/enableStatus/version 等）调用；4) 由另一认证用户复用每个接口的同一键调用；5) 核对字典数据与审计无额外副作用。 |
| 预期结果 | 1) 步骤 2 的 6 个接口均返回与首次相同状态码与响应体且响应头 Idempotent-Replay=true；2) 步骤 3 与步骤 4 的每次调用均返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，且不重放首次响应；3) 每个接口实际字典变更与成功审计仅发生 1 次，无重复类型或重复字典项。 |
| 依据 | FEAT-CONFIG-01 §6 AC-CONFIG-01-02；API-RBAC-006 v1.1 §2.3 API-RBAC-006-01 至 API-RBAC-006-10；TD-RBAC-001 v1.7 §4.6；DB-RBAC-001 v1.9 §3、§4.2 |

## 3. 设计方法记录

- 等价类划分：正向类 10 条（TC-CONFIG-01-001、TC-CONFIG-01-002、TC-CONFIG-01-007、TC-CONFIG-01-012、TC-CONFIG-01-013、TC-CONFIG-01-014、TC-CONFIG-01-018、TC-CONFIG-01-021、TC-CONFIG-01-022、TC-CONFIG-01-025）；异常类 12 条（TC-CONFIG-01-003、TC-CONFIG-01-004、TC-CONFIG-01-005、TC-CONFIG-01-006、TC-CONFIG-01-008、TC-CONFIG-01-009、TC-CONFIG-01-010、TC-CONFIG-01-011、TC-CONFIG-01-017、TC-CONFIG-01-026、TC-CONFIG-01-027、TC-CONFIG-01-029）；权限类 3 条（TC-CONFIG-01-019、TC-CONFIG-01-020、TC-CONFIG-01-023）；边界类 4 条（TC-CONFIG-01-015、TC-CONFIG-01-016、TC-CONFIG-01-028、TC-CONFIG-01-030）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-CONFIG-01-015（停用字典类型返回空列表且重新启用后停用字典项被过滤）；TC-CONFIG-01-016（按不存在的字典类型编码获取字典项返回空列表）；TC-CONFIG-01-028（编辑删除字典类型携带过期版本均返回乐观锁冲突且类型不变）；TC-CONFIG-01-030（字典项筛选参数 itemLabel 或 itemValue 超过长度上限返回参数校验错误）。
- 状态迁移分析：TC-CONFIG-01-002（新增字典类型未指定状态时默认启用并记录审计）；TC-CONFIG-01-007（新增两个字典项未指定状态时默认启用且列表按显示顺序升序返回）；TC-CONFIG-01-013（删除字典项成功并从列表移除且审计记录删除前值）；TC-CONFIG-01-014（按字典类型编码获取启用字典项仅返回启用项并按显示顺序升序排列）；TC-CONFIG-01-015（停用字典类型返回空列表且重新启用后停用字典项被过滤）；TC-CONFIG-01-017（删除存在字典项的字典类型被拒绝）；TC-CONFIG-01-018（删除无字典项的字典类型成功并从列表移除）；TC-CONFIG-01-019（无字典管理权限用户删除字典类型被拒绝）；TC-CONFIG-01-020（无字典管理权限用户新增字典类型与删除字典项均被拒绝）；TC-CONFIG-01-022（字典类型与字典项停用成功及重复编码失败写入操作审计）；TC-CONFIG-01-028（编辑删除字典类型携带过期版本均返回乐观锁冲突且类型不变）。
- 条件组合分析：TC-CONFIG-01-001（字典类型列表分页查询与按名称状态筛选返回匹配记录）；TC-CONFIG-01-008（同一字典类型下新增重复字典项值被拒绝）；TC-CONFIG-01-009（新增字典项值为空被拒绝）；TC-CONFIG-01-010（新增字典项标签为空被拒绝）；TC-CONFIG-01-011（新增字典项显示顺序为 0 被拒绝）；TC-CONFIG-01-012（编辑字典项标签与显示顺序成功并记录变更前后值）；TC-CONFIG-01-016（按不存在的字典类型编码获取字典项返回空列表）；TC-CONFIG-01-021（字典类型列表按编码精确筛选与不存在编码返回空分页且详情返回字段）；TC-CONFIG-01-023（具备与不具备字典读取权限项的用户按编码获取字典项结果不同）；TC-CONFIG-01-025（新增字典类型同键同参重放返回首次结果且不重复创建类型）；TC-CONFIG-01-030（字典项筛选参数 itemLabel 或 itemValue 超过长度上限返回参数校验错误）。
- 异常注入与失败路径：本特性未设计下游依赖故障注入用例；异常/约束拒绝用例 12 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 31 条用例，分布为接口测试 29 条、契约测试 1 条、集成测试 1 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit/Playwright 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-CONFIG-01 | 16 | 16 | 31 | 9 | 22 | 12 | 4 | 12 | 3 |

覆盖结论：FEAT-CONFIG-01 的 16 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 31 条用例全部通过（31/31，失败 0、阻塞 0、未执行 0），P0 9 条、P1 22 条全部通过。

**执行统计：** 用例总数 31，已执行 31，通过 31，失败 0，阻塞 0，未执行 0，通过率 100%；P0 9 条通过 9，P1 22 条通过 22。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0.md`。

## 5. 未覆盖项

- 本特性 16 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-CONFIG-01 的 16 条 AC 与 31 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：31 条用例结果全部改为「通过」并回填真实 JUnit/E2E/axe 证据路径与执行统计（31/31 通过，失败 0、阻塞 0、未执行 0） |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
