---
template_version: v4.0
version: v1.1
title: 部门管理特性测试用例集
特性: FEAT-DEPT-01
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 部门管理特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-DEPT-01《部门管理特性》v1.0 第 4、6 节、API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3、DB-RBAC-001 v1.9 与《测试规范》。用例编号按 `TC-DEPT-01-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为 JUnit/Playwright 实际测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-DEPT-01-001 | 部门树查询返回层级节点与同级排序字段 | 接口-正向 | P1 | AC-DEPT-01-01 | 通过 | com.riccon.rbac.dept.DeptApiIT#deptTreeReturnsHierarchyAndSortOrder | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-002 | 在根部门下新增部门 A 并在部门 A 下新增部门 B 成功 | 接口-正向 | P0 | AC-DEPT-01-02 | 通过 | com.riccon.rbac.dept.DeptApiIT#createDepartmentHierarchySucceedsAndAudits | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-003 | 同一上级下新增同名部门被拒绝 | 接口-异常 | P1 | AC-DEPT-01-03 | 通过 | com.riccon.rbac.dept.DeptApiIT#createSiblingDeptDuplicateNameRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-004 | 新增部门选择不存在的上级部门被拒绝 | 接口-异常 | P1 | AC-DEPT-01-03 | 通过 | com.riccon.rbac.dept.DeptApiIT#createDeptWithMissingParentRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-005 | 新增部门显示顺序为 0 被拒绝 | 接口-异常 | P1 | AC-DEPT-01-03 | 通过 | com.riccon.rbac.dept.DeptApiIT#createDeptZeroDisplayOrderRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-006 | 编辑部门名称显示顺序与备注成功并记录变更前后值 | 接口-正向 | P1 | AC-DEPT-01-04 | 通过 | com.riccon.rbac.dept.DeptApiIT#updateDeptNameOrderRemarkSucceedsWithAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-007 | 将部门 A 的上级设置为其下级部门 B 被拒绝 | 接口-异常 | P1 | AC-DEPT-01-05 | 通过 | com.riccon.rbac.dept.DeptApiIT#moveDeptUnderItsChildRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-008 | 编辑部门名称改为同级已有名称被拒绝 | 接口-异常 | P1 | AC-DEPT-01-06 | 通过 | com.riccon.rbac.dept.DeptApiIT#updateDeptSiblingDuplicateNameRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-009 | 删除存在下级部门的部门被拒绝 | 接口-异常 | P1 | AC-DEPT-01-07 | 通过 | com.riccon.rbac.dept.DeptApiIT#deleteDeptWithChildrenRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-010 | 删除存在归属用户的部门被拒绝 | 接口-异常 | P1 | AC-DEPT-01-07 | 通过 | com.riccon.rbac.dept.DeptApiIT#deleteDeptWithUsersRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-011 | 删除被角色自定义数据范围引用的部门被拒绝 | 接口-异常 | P1 | AC-DEPT-01-07 | 通过 | com.riccon.rbac.dept.DeptApiIT#deleteDeptUsedByDataScopeRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-012 | 删除无下级无用户且未被引用的普通部门成功并写审计 | 接口-正向 | P1 | AC-DEPT-01-08 | 通过 | com.riccon.rbac.dept.DeptApiIT#deleteUnusedDeptSucceedsAndAudits | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-013 | 删除根部门被拒绝 | 接口-异常 | P0 | AC-DEPT-01-09 | 通过 | com.riccon.rbac.dept.DeptApiIT#deleteRootDeptRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-014 | 调整根部门上级部门被拒绝且根部门仍无上级 | 接口-异常 | P0 | AC-DEPT-01-10 | 通过 | com.riccon.rbac.dept.DeptApiIT#moveRootDeptRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-015 | 无部门管理权限用户新增与删除部门均被拒绝 | 接口-权限 | P0 | AC-DEPT-01-11 | 通过 | com.riccon.rbac.dept.DeptApiIT#deptCreateAndDeleteForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-016 | 将部门 A 的上级从根部门调整为部门 C 成功并审计变更 | 接口-正向 | P1 | AC-DEPT-01-12 | 通过 | com.riccon.rbac.dept.DeptApiIT#moveDeptToAnotherParentSucceedsAndAudits | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-017 | 编辑部门将上级改为不存在部门被拒绝且原层级保持 | 接口-异常 | P1 | AC-DEPT-01-13 | 通过 | com.riccon.rbac.dept.DeptApiIT#updateDeptWithMissingParentRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-018 | 同级显示顺序相同的部门按创建时间升序排列 | 接口-边界 | P1 | AC-DEPT-01-14 | 通过 | com.riccon.rbac.dept.DeptApiIT#sameDisplayOrderDeptsOrderedByCreateTime | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-019 | 编辑根部门名称显示顺序与备注成功且根部门仍无上级 | 接口-正向 | P1 | AC-DEPT-01-04 | 通过 | com.riccon.rbac.dept.DeptApiIT#updateRootDeptNameSucceedsAndKeepsNoParent | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-020 | API-RBAC-005 文档与 OpenAPI 3.1 契约一致 | 契约-正向 | P0 | AC-DEPT-01-01 | 通过 | com.riccon.rbac.contract.Api005DeptContractTest#openapiMatchesApiDoc | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-021 | 新增部门同键同参重放返回首次结果且不重复创建部门 | 接口-正向 | P1 | AC-DEPT-01-02 | 通过 | com.riccon.rbac.dept.DeptApiIT#createDeptSameKeyReplayReturnsFirstResult | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-022 | 新增部门同键不同参数返回幂等冲突且不创建部门 | 接口-异常 | P1 | AC-DEPT-01-02 | 通过 | com.riccon.rbac.dept.DeptApiIT#createDeptSameKeyDifferentPayloadConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-023 | 不同管理员复用同一新增部门幂等键按冲突拒绝且不重放 | 接口-异常 | P1 | AC-DEPT-01-02 | 通过 | com.riccon.rbac.dept.DeptApiIT#createDeptCrossUserSameKeyConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-024 | 编辑删除部门携带过期版本均返回乐观锁冲突且部门不变 | 接口-边界 | P0 | AC-DEPT-01-04 | 通过 | com.riccon.rbac.dept.DeptApiIT#deptWriteStaleVersionConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-025 | 新增部门缺失 Idempotency-Key 返回参数校验错误 | 接口-异常 | P1 | AC-DEPT-01-02 | 通过 | com.riccon.rbac.dept.DeptApiIT#createDeptMissingIdempotencyKeyRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-DEPT-01-026 | API-RBAC-005 全部非豁免写接口幂等重放与冲突矩阵 | 集成-正向 | P0 | AC-DEPT-01-02 | 通过 | com.riccon.rbac.dept.DeptApiIT#deptWriteEndpointsIdempotencyMatrix | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-DEPT-01-001 部门树查询返回层级节点与同级排序字段

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-01 |
| 前置条件 | 存在根部门 R、R 下部门 A（displayOrder=1、remark=备注A）与部门 B（displayOrder=2）、A 下部门 A1；操作者具备 sys:dept:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/depts；2) 核对节点字段、children 层级与同级顺序。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.depts 为数组；2) 每个节点含 deptId、parentId、deptName、displayOrder、remark、isRoot、version、createTime、children；3) R 的 children 顺序为 A 后 B，A 的 children 包含 A1；4) R.isRoot=true、R.parentId=0。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-01；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-002 在根部门下新增部门 A 并在部门 A 下新增部门 B 成功

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-DEPT-01-02 |
| 前置条件 | 操作者具备 sys:dept:create 与 sys:dept:list 权限；根部门 R 存在且 version=rV。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/depts，提交 parentId=R 标识、deptName=部门A、displayOrder=1、remark=备注A；2) 携带新键提交 parentId=新建部门A 标识、deptName=部门B、displayOrder=1、remark=备注B；3) 调用 GET /v1/depts；4) 查询操作审计 moduleType=DEPT&operationType=CREATE。 |
| 预期结果 | 1) 两次创建均返回 HTTP 200、code=0，data.deptId 非空、data.version=0；2) 部门树中部门 A 位于 R 下、部门 B 位于部门 A 下，节点字段与提交值一致；3) 操作审计新增 2 条 resultStatus=SUCCESS、targetType=DEPT 的 CREATE 记录。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-02；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-003 同一上级下新增同名部门被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-03 |
| 前置条件 | 根部门 R 下已存在部门 A；操作者具备 sys:dept:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/depts，提交 parentId=R 标识、deptName=部门A、displayOrder=2。 |
| 预期结果 | 1) 返回 HTTP 409、code=150001、message=同级部门名称已存在、data=null；2) 根部门下部门 A 记录数仍为 1。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-03；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-004 新增部门选择不存在的上级部门被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-03 |
| 前置条件 | 部门标识 999999 不存在；操作者具备 sys:dept:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/depts，提交 parentId=999999、deptName=部门X、displayOrder=1；2) 另取新键提交 parentId=0、deptName=第二个根部门、displayOrder=1；3) 查询部门树。 |
| 预期结果 | 1) 两次请求均返回 HTTP 400、code=150002、message=上级部门不存在、data=null；2) 未创建新部门，根部门数量仍为 1。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-03；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-005 新增部门显示顺序为 0 被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-03 |
| 前置条件 | 根部门 R 存在；操作者具备 sys:dept:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/depts，提交 parentId=R 标识、deptName=零顺序部门、displayOrder=0。 |
| 预期结果 | 1) 返回 HTTP 400、code=150003、message=显示顺序必须为正整数、data=null；2) 部门未创建。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-03；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-006 编辑部门名称显示顺序与备注成功并记录变更前后值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-04 |
| 前置条件 | 存在部门 A（上层为根部门 R、deptName=部门A、displayOrder=1、remark=旧备注、version=v）；操作者具备 sys:dept:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/depts/{A 标识}，提交 parentId=R 标识、deptName=研发部、displayOrder=3、remark=新备注、version=v；2) 调用 GET /v1/depts；3) 查询操作审计 operationType=UPDATE targetId=A 标识。 |
| 预期结果 | 1) 编辑返回 HTTP 200、code=0、data.deptId=A 标识、data.version=v+1；2) 部门树中 A 的名称=研发部、displayOrder=3、remark=新备注；3) 审计 changeBefore 含部门A与旧备注、changeAfter 含研发部与新备注，resultStatus=SUCCESS。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-04；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-007 将部门 A 的上级设置为其下级部门 B 被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-05 |
| 前置条件 | 存在部门 A 与其下级部门 B（parentId=A 标识）；A version=v；操作者具备 sys:dept:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/depts/{A 标识}，提交 parentId=B 标识、其余字段为 A 当前值、version=v；2) 调用 GET /v1/depts。 |
| 预期结果 | 1) 返回 HTTP 400、code=150009、message=不可移动到自身或下级部门、data=null；2) A 的 parentId 保持原上级，层级不变。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-05；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-008 编辑部门名称改为同级已有名称被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-06 |
| 前置条件 | 同一上级下存在部门 A（version=v）与部门 C，名称为部门C；操作者具备 sys:dept:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/depts/{A 标识}，提交 deptName=部门C、其余字段保持 A 当前值、version=v；2) 调用 GET /v1/depts。 |
| 预期结果 | 1) 返回 HTTP 409、code=150001、message=同级部门名称已存在、data=null；2) A 的 deptName 保持部门A，version=v。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-06；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-009 删除存在下级部门的部门被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-07 |
| 前置条件 | 存在部门 A（有下级部门 B）且 A version=v；操作者具备 sys:dept:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/depts/{A 标识}；2) 调用 GET /v1/depts。 |
| 预期结果 | 1) 返回 HTTP 409、code=150006、message=存在下级部门，不可删除、data=null；2) 部门 A 与 B 仍在部门树中。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-07；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-010 删除存在归属用户的部门被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-07 |
| 前置条件 | 存在部门 D 且至少 1 个用户归属 D，D version=v；操作者具备 sys:dept:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/depts/{D 标识}；2) 调用 GET /v1/depts。 |
| 预期结果 | 1) 返回 HTTP 409、code=150007、message=存在关联用户，不可删除、data=null；2) 部门 D 仍在部门树中。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-07；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-011 删除被角色自定义数据范围引用的部门被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-07 |
| 前置条件 | 存在部门 E 被某个启用角色的 CUSTOM 数据范围引用，E version=v；操作者具备 sys:dept:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/depts/{E 标识}；2) 调用 GET /v1/depts。 |
| 预期结果 | 1) 返回 HTTP 409、code=150008、message=被角色数据范围引用，不可删除、data=null；2) 部门 E 仍在部门树中。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-07；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-012 删除无下级无用户且未被引用的普通部门成功并写审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-08 |
| 前置条件 | 存在普通部门 A，无下级部门、无归属用户、未被角色自定义数据范围引用，version=v；操作者具备 sys:dept:delete 与 sys:dept:list 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/depts/{A 标识}；2) 调用 GET /v1/depts；3) 查询操作审计 operationType=DELETE targetId=A 标识。 |
| 预期结果 | 1) 删除返回 HTTP 200、code=0、message=success、data=null；2) 部门树不再包含 A；3) 审计新增 moduleType=DEPT、operationType=DELETE、targetType=DEPT、targetId=A 标识、resultStatus=SUCCESS 的记录。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-08；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-013 删除根部门被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-DEPT-01-09 |
| 前置条件 | 存在根部门 R（isRoot=true、version=rV）；操作者具备 sys:dept:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=rV 调用 DELETE /v1/depts/{R 标识}；2) 调用 GET /v1/depts。 |
| 预期结果 | 1) 返回 HTTP 409、code=150004、message=根部门不可删除、data=null；2) 根部门 R 仍在部门树中。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-09；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-014 调整根部门上级部门被拒绝且根部门仍无上级

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-DEPT-01-10 |
| 前置条件 | 存在根部门 R（parentId=0、version=rV）与普通部门 A；操作者具备 sys:dept:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/depts/{R 标识}，提交 parentId=A 标识、deptName=根部门、displayOrder=原值、remark=原值、version=rV；2) 调用 GET /v1/depts。 |
| 预期结果 | 1) 返回 HTTP 409、code=150005、message=根部门不可调整上级、data=null；2) 根部门 R 的 parentId 仍为 0、isRoot=true、version=rV。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-10；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-015 无部门管理权限用户新增与删除部门均被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-DEPT-01-11 |
| 前置条件 | 普通用户 lisi 已登录但不具备 sys:dept:create 与 sys:dept:delete；存在普通部门 A（version=v）。 |
| 操作步骤 | 1) lisi 携带新 Idempotency-Key 调用 POST /v1/depts 提交合法新增部门请求；2) lisi 携带新键与 version=v 调用 DELETE /v1/depts/{A 标识}；3) 调用 GET /v1/depts。 |
| 预期结果 | 1) 两次请求均返回 HTTP 403、code=100003、message=无操作权限、data=null；2) 部门数量不变，部门 A 字段与 version=v 不变。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-11；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-016 将部门 A 的上级从根部门调整为部门 C 成功并审计变更

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-12 |
| 前置条件 | 存在根部门 R、R 下部门 A（version=v）与 R 下部门 C；操作者具备 sys:dept:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/depts/{A 标识}，提交 parentId=C 标识、其余 A 当前字段、version=v；2) 调用 GET /v1/depts；3) 查询操作审计 operationType=UPDATE targetId=A 标识。 |
| 预期结果 | 1) 保存返回 HTTP 200、code=0、data.deptId=A 标识、data.version=v+1；2) 部门树中 A 位于 C 的 children 下，不再位于 R 的 children 下；3) 审计 changeBefore 含 parentId=R、changeAfter 含 parentId=C。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-12；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-017 编辑部门将上级改为不存在部门被拒绝且原层级保持

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-13 |
| 前置条件 | 存在部门 A（parentId=根部门 R、version=v）；部门 999999 不存在；操作者具备 sys:dept:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/depts/{A 标识}，提交 parentId=999999、其余 A 当前字段、version=v；2) 调用 GET /v1/depts。 |
| 预期结果 | 1) 返回 HTTP 400、code=150002、message=上级部门不存在、data=null；2) 部门 A 的 parentId 仍为 R 标识，version=v。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-13；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-018 同级显示顺序相同的部门按创建时间升序排列

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-14 |
| 前置条件 | 同一上级 R 下存在部门 D_old（displayOrder=5，创建时间 2026-12-01T09:00:00+08:00）与 D_new（displayOrder=5，创建时间 2026-12-01T10:00:00+08:00）；操作者具备 sys:dept:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/depts；2) 读取 R.children 中两个部门的顺序。 |
| 预期结果 | 1) 返回 HTTP 200、code=0；2) R.children 中 D_old 位于 D_new 之前，二者 displayOrder 均为 5。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-14；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-019 编辑根部门名称显示顺序与备注成功且根部门仍无上级

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-04 |
| 前置条件 | 存在根部门 R（parentId=0、deptName=根部门、displayOrder=1、remark=根备注、version=rV）；操作者具备 sys:dept:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/depts/{R 标识}，提交 parentId=0、deptName=集团总部、displayOrder=1、remark=根节点备注、version=rV；2) 调用 GET /v1/depts；3) 查询操作审计 operationType=UPDATE targetId=R 标识。 |
| 预期结果 | 1) 保存返回 HTTP 200、code=0、data.deptId=R 标识、data.version=rV+1；2) 部门树根节点 deptName=集团总部、isRoot=true、parentId=0；3) 审计新增 resultStatus=SUCCESS、changeBefore 含根部门、changeAfter 含集团总部的记录。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-04；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-020 API-RBAC-005 文档与 OpenAPI 3.1 契约一致

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 契约-正向；契约测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-DEPT-01-01 |
| 前置条件 | API-RBAC-005 v1.0 文档与 rbac-api-005-dept.openapi.yaml 位于同一设计目录且可解析。 |
| 操作步骤 | 1) 读取 API-RBAC-005 §1 总览、权限/错误码表、§2.2/2.3；2) 解析 OpenAPI 3.1 文件；3) 比对 4 个 HTTP 接口 path/method/operationId、请求体/响应 schema、parentId 允许哨兵 0 与业务错误 150002 约定、幂等与权限要求、错误码枚举 150001 至 150009；4) 按 OpenAPI required/type/enum/长度约束对每个接口的参数规则生成负向用例并调用运行服务；5) 对每个受保护接口分别以无 token 与无权限 token 调用。 |
| 预期结果 | 1) OpenAPI 解析通过且 openapi=3.1.0；2) 4 个公开接口 path+method+operationId 与文档一致，内部接口 IF-DEPT-05/06 不出现在 paths；3) CreateDeptRequest/UpdateDeptRequest/DeptTreeNode/DeptIdVersion 字段与文档一致；4) 非豁免写接口要求 Idempotency-Key；编辑、删除接口按文档及 OpenAPI 要求 version（POST /v1/depts 新建请求体无 version 字段，成功响应对应 version=0），错误码枚举与文档 §1 一致；5) 每条参数约束违反用例返回 HTTP 400 与 code=100001（业务枚举/范围错误按文档登记业务码），无 token 返回 401/100002，无权限 token 返回 403/100003 且 data=null。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-01；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-021 新增部门同键同参重放返回首次结果且不重复创建部门

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-02 |
| 前置条件 | 根部门 R 存在；操作者具备 sys:dept:create 权限；已用 Idempotency-Key=IDEM-DEPT-021 在 R 下创建部门 部门021 成功。 |
| 操作步骤 | 1) 使用相同 Idempotency-Key=IDEM-DEPT-021 与相同请求体再次调用 POST /v1/depts；2) 查询 R 下名称部门021 的数量与 CREATE 审计数量。 |
| 预期结果 | 1) 返回 HTTP 200、code=0，data.deptId 与 data.version=0 与首次相同，响应头 Idempotent-Replay=true；2) 部门021 仅 1 条，CREATE 审计仅 1 条。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-02；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-022 新增部门同键不同参数返回幂等冲突且不创建部门

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-02 |
| 前置条件 | 根部门 R 下已用 Idempotency-Key=IDEM-DEPT-022 创建部门 部门022A 成功。 |
| 操作步骤 | 1) 使用 Idempotency-Key=IDEM-DEPT-022 再次调用 POST /v1/depts，parentId 保持 R 但 deptName 改为 部门022B；2) 查询根部门下部门名称。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，响应头不含 Idempotent-Replay=true；2) 仅存在部门022A，部门022B 未创建。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-02；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-023 不同管理员复用同一新增部门幂等键按冲突拒绝且不重放

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-02 |
| 前置条件 | 管理员 admin1 与 admin2 均具备 sys:dept:create 权限；admin1 已用 Idempotency-Key=IDEM-DEPT-023 创建部门023 成功。 |
| 操作步骤 | 1) admin2 使用 Idempotency-Key=IDEM-DEPT-023 调用 POST /v1/depts 提交合法新部门 部门023B；2) 查询根部门下部门名称。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，不重放 admin1 的 deptId；2) 部门023B 未创建。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-02；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-024 编辑删除部门携带过期版本均返回乐观锁冲突且部门不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-DEPT-01-04 |
| 前置条件 | 存在普通部门 A（version=3，无下级无用户无数据范围引用）；管理员具备 sys:dept:update、sys:dept:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/depts/{A 标识} 提交合法字段与 version=2；2) 携带新键与 version=2 调用 DELETE /v1/depts/{A 标识}；3) 调用 GET /v1/depts。 |
| 预期结果 | 1) 两次请求均返回 HTTP 409、code=100005、message=资源状态冲突、data=null；2) 部门 A 仍存在且 version=3，字段不变。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-04；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-025 新增部门缺失 Idempotency-Key 返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-DEPT-01-02 |
| 前置条件 | 根部门 R 存在；操作者具备 sys:dept:create 权限；部门名称 部门025 未被占用。 |
| 操作步骤 | 1) 不携带 Idempotency-Key 调用 POST /v1/depts 提交合法新增部门请求；2) 查询部门 部门025 是否存在。 |
| 预期结果 | 1) 返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 部门未创建。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-02；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

### TC-DEPT-01-026 API-RBAC-005 全部非豁免写接口幂等重放与冲突矩阵

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-DEPT-01-02 |
| 前置条件 | 管理员与另一不同认证用户均具备部门管理全部权限；存在根部门 R 与独立普通部门数据；为 POST /v1/depts、PUT /v1/depts/{deptId}、DELETE /v1/depts/{deptId} 分别准备独立幂等键与数据。 |
| 操作步骤 | 1) 对 3 个非豁免写接口分别以同键同参首次调用并记录响应；2) 对每个接口用相同键与相同请求体再次调用；3) 对每个接口使用相同键但改变业务字段（deptName/displayOrder/parentId/version 等）调用；4) 由另一认证用户复用每个接口的同一键调用；5) 核对部门树与审计无额外副作用。 |
| 预期结果 | 1) 步骤 2 的 3 个接口均返回与首次相同状态码与响应体且响应头 Idempotent-Replay=true；2) 步骤 3 与步骤 4 的每次调用均返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，且不重放首次响应；3) 每个接口实际部门变更与成功审计仅发生 1 次，无重复部门或重复删除。 |
| 依据 | FEAT-DEPT-01 §6 AC-DEPT-01-02；API-RBAC-005 v1.0 §2.3 API-RBAC-005-01 至 API-RBAC-005-04；TD-RBAC-001 v1.7 §4.5；DB-RBAC-001 v1.9 §3 |

## 3. 设计方法记录

- 等价类划分：正向类 7 条（TC-DEPT-01-001、TC-DEPT-01-002、TC-DEPT-01-006、TC-DEPT-01-012、TC-DEPT-01-016、TC-DEPT-01-019、TC-DEPT-01-021）；异常类 14 条（TC-DEPT-01-003、TC-DEPT-01-004、TC-DEPT-01-005、TC-DEPT-01-007、TC-DEPT-01-008、TC-DEPT-01-009、TC-DEPT-01-010、TC-DEPT-01-011、TC-DEPT-01-013、TC-DEPT-01-014、TC-DEPT-01-017、TC-DEPT-01-022、TC-DEPT-01-023、TC-DEPT-01-025）；权限类 1 条（TC-DEPT-01-015）；边界类 2 条（TC-DEPT-01-018、TC-DEPT-01-024）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-DEPT-01-018（同级显示顺序相同的部门按创建时间升序排列）；TC-DEPT-01-024（编辑删除部门携带过期版本均返回乐观锁冲突且部门不变）。
- 状态迁移分析：TC-DEPT-01-009（删除存在下级部门的部门被拒绝）；TC-DEPT-01-010（删除存在归属用户的部门被拒绝）；TC-DEPT-01-011（删除被角色自定义数据范围引用的部门被拒绝）；TC-DEPT-01-012（删除无下级无用户且未被引用的普通部门成功并写审计）；TC-DEPT-01-013（删除根部门被拒绝）；TC-DEPT-01-015（无部门管理权限用户新增与删除部门均被拒绝）；TC-DEPT-01-024（编辑删除部门携带过期版本均返回乐观锁冲突且部门不变）。
- 条件组合分析：TC-DEPT-01-003（同一上级下新增同名部门被拒绝）；TC-DEPT-01-021（新增部门同键同参重放返回首次结果且不重复创建部门）。
- 异常注入与失败路径：本特性未设计下游依赖故障注入用例；异常/约束拒绝用例 14 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 26 条用例，分布为接口测试 24 条、契约测试 1 条、集成测试 1 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit/Playwright 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-DEPT-01 | 14 | 14 | 26 | 7 | 19 | 9 | 2 | 14 | 1 |

覆盖结论：FEAT-DEPT-01 的 14 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 26 条用例全部通过（26/26，失败 0、阻塞 0、未执行 0），P0 7 条、P1 19 条全部通过。

**执行统计：** 用例总数 26，已执行 26，通过 26，失败 0，阻塞 0，未执行 0，通过率 100%；P0 7 条通过 7，P1 19 条通过 19。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0.md`。

## 5. 未覆盖项

- 本特性 14 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-DEPT-01 的 14 条 AC 与 26 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：26 条用例结果全部改为「通过」并回填真实 JUnit/E2E/axe 证据路径与执行统计（26/26 通过，失败 0、阻塞 0、未执行 0） |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
