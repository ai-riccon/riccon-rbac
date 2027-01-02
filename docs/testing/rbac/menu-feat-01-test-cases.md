---
template_version: v4.0
version: v1.1
title: 菜单与按钮权限管理特性测试用例集
特性: FEAT-MENU-01
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 菜单与按钮权限管理特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-MENU-01《菜单与按钮权限管理特性》v1.0 第 4、6 节、API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005、DB-RBAC-001 v1.9 与《测试规范》。用例编号按 `TC-MENU-01-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为 JUnit/Playwright 实际测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-MENU-01-001 | 菜单树查询返回层级节点与同类排序字段 | 接口-正向 | P1 | AC-MENU-01-01 | 通过 | com.riccon.rbac.menu.MenuApiIT#menuTreeReturnsHierarchyAndSortOrder | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-002 | 无任何菜单节点时菜单树查询返回空数组 | 接口-边界 | P1 | AC-MENU-01-02 | 通过 | com.riccon.rbac.menu.MenuApiIT#emptyMenuTreeReturnsEmptyArray | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-003 | 按目录菜单按钮层级依次新增节点成功 | 接口-正向 | P0 | AC-MENU-01-03 | 通过 | com.riccon.rbac.menu.MenuApiIT#createDirectoryMenuButtonHierarchySucceeds | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-004 | 新增菜单使用已存在权限标识被拒绝 | 接口-异常 | P1 | AC-MENU-01-04 | 通过 | com.riccon.rbac.menu.MenuApiIT#createMenuDuplicatePermissionCodeRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-005 | 新增菜单未填写权限标识被拒绝 | 接口-异常 | P1 | AC-MENU-01-04 | 通过 | com.riccon.rbac.menu.MenuApiIT#createMenuMissingPermissionCodeRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-006 | 新增按钮选择目录作为上级被拒绝 | 接口-异常 | P1 | AC-MENU-01-04 | 通过 | com.riccon.rbac.menu.MenuApiIT#createButtonUnderDirectoryRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-007 | 同一上级下新增同名菜单被拒绝 | 接口-异常 | P1 | AC-MENU-01-04 | 通过 | com.riccon.rbac.menu.MenuApiIT#createSiblingMenuDuplicateNameRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-008 | 新增菜单显示顺序为 0 被拒绝 | 接口-异常 | P1 | AC-MENU-01-04 | 通过 | com.riccon.rbac.menu.MenuApiIT#createMenuZeroDisplayOrderRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-009 | 编辑菜单名称显示顺序与权限标识成功并记录变更前后值 | 接口-正向 | P1 | AC-MENU-01-05 | 通过 | com.riccon.rbac.menu.MenuApiIT#updateMenuNameOrderCodeSucceedsWithAudit | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-010 | 将目录移动到其下级节点下被拒绝 | 接口-异常 | P1 | AC-MENU-01-06 | 通过 | com.riccon.rbac.menu.MenuApiIT#moveDirectoryUnderItsChildRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-011 | 编辑菜单尝试修改节点类型被拒绝 | 接口-异常 | P1 | AC-MENU-01-06 | 通过 | com.riccon.rbac.menu.MenuApiIT#updateMenuTypeImmutableRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-012 | 停用菜单后关联用户无需重登访问被拒绝且导航与权限集合不含该菜单及下级按钮 | 接口-正向 | P0 | AC-MENU-01-07 | 通过 | com.riccon.rbac.menu.MenuApiIT#disableMenuRevokesOperationPermissionsAndNav | .sdlc/evidence/TASK-DEPT-01-03-junit.xml、.sdlc/evidence/E2E-RBAC-junit.xml、.sdlc/evidence/e2e/e2e-run.log、.sdlc/evidence/e2e/artifacts/menu-menu-status-nav-disab-72f5b-dRevokesProtectedOperations/trace.zip |
| TC-MENU-01-013 | 重新启用菜单后启用下级按钮恢复生效而停用下级仍然不生效 | 接口-正向 | P0 | AC-MENU-01-08 | 通过 | com.riccon.rbac.menu.MenuApiIT#reenableMenuRestoresEnabledChildButNotDisabledChild | .sdlc/evidence/TASK-DEPT-01-03-junit.xml、.sdlc/evidence/E2E-RBAC-junit.xml、.sdlc/evidence/e2e/e2e-run.log、.sdlc/evidence/e2e/artifacts/menu-menu-status-nav-reena-77e7c-ledChildButNotDisabledChild/trace.zip |
| TC-MENU-01-014 | 删除含子节点的目录或菜单被拒绝 | 接口-异常 | P1 | AC-MENU-01-09 | 通过 | com.riccon.rbac.menu.MenuApiIT#deleteMenuWithChildrenRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-015 | 删除被两个角色分配的按钮节点成功同步清理角色授权并审计受影响角色数 | 接口-正向 | P0 | AC-MENU-01-10 | 通过 | com.riccon.rbac.menu.MenuApiIT#deleteButtonRemovesRoleAssignmentsAndAuditsAffectedTwo | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-016 | 无菜单管理权限用户新增与删除菜单均被拒绝 | 接口-权限 | P0 | AC-MENU-01-11 | 通过 | com.riccon.rbac.menu.MenuApiIT#menuCreateAndDeleteForbiddenWithoutPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-017 | 在按钮节点下新增子节点被拒绝 | 接口-异常 | P1 | AC-MENU-01-12 | 通过 | com.riccon.rbac.menu.MenuApiIT#createChildUnderButtonRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-018 | 停用菜单节点仍占用权限标识唯一性 | 接口-异常 | P1 | AC-MENU-01-13 | 通过 | com.riccon.rbac.menu.MenuApiIT#disabledMenuPermissionCodeStillUnique | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-019 | 编辑菜单名称修改为同级已有名称被拒绝 | 接口-异常 | P1 | AC-MENU-01-14 | 通过 | com.riccon.rbac.menu.MenuApiIT#updateMenuSiblingDuplicateNameRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-020 | 调整菜单上级从目录 A 移动到目录 B 成功并审计变更 | 接口-正向 | P1 | AC-MENU-01-15 | 通过 | com.riccon.rbac.menu.MenuApiIT#moveMenuToAnotherDirectorySucceedsAndAudits | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-021 | 菜单新增停用启用成功与重复权限标识失败均写入操作审计 | 接口-正向 | P0 | AC-MENU-01-16 | 通过 | com.riccon.rbac.menu.MenuApiIT#menuWritesAndFailureWriteCompleteAuditRecords | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-022 | 同级显示顺序相同的菜单按创建时间升序排列 | 接口-边界 | P1 | AC-MENU-01-17 | 通过 | com.riccon.rbac.menu.MenuApiIT#sameDisplayOrderMenusOrderedByCreateTime | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-023 | API-RBAC-004 文档与 OpenAPI 3.1 契约一致 | 契约-正向 | P0 | AC-MENU-01-01 | 通过 | com.riccon.rbac.contract.Api004MenuContractTest#openapiMatchesApiDoc | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-024 | 新增菜单节点同键同参重放返回首次结果且不重复创建节点 | 接口-正向 | P1 | AC-MENU-01-03 | 通过 | com.riccon.rbac.menu.MenuApiIT#createMenuSameKeyReplayReturnsFirstResult | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-025 | 新增菜单节点同键不同参数返回幂等冲突且不创建节点 | 接口-异常 | P1 | AC-MENU-01-03 | 通过 | com.riccon.rbac.menu.MenuApiIT#createMenuSameKeyDifferentPayloadConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-026 | 不同管理员复用同一菜单幂等键按冲突拒绝且不重放 | 接口-异常 | P1 | AC-MENU-01-03 | 通过 | com.riccon.rbac.menu.MenuApiIT#createMenuCrossUserSameKeyConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-027 | 编辑停用删除菜单节点携带过期版本均返回乐观锁冲突且节点不变 | 接口-边界 | P0 | AC-MENU-01-05 | 通过 | com.riccon.rbac.menu.MenuApiIT#menuWriteStaleVersionConflict | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-028 | 新增菜单节点缺失 Idempotency-Key 返回参数校验错误 | 接口-异常 | P1 | AC-MENU-01-03 | 通过 | com.riccon.rbac.menu.MenuApiIT#createMenuMissingIdempotencyKeyRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-MENU-01-029 | API-RBAC-004 全部非豁免写接口幂等重放与冲突矩阵 | 集成-正向 | P0 | AC-MENU-01-03 | 通过 | com.riccon.rbac.menu.MenuApiIT#menuWriteEndpointsIdempotencyMatrix | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-MENU-01-001 菜单树查询返回层级节点与同类排序字段

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-01 |
| 前置条件 | 存在目录 D（displayOrder=1）、D 下菜单 M1（displayOrder=1，先创建）、M2（displayOrder=1，后创建）、M2 下按钮 B；操作者具备 sys:menu:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/menus；2) 核对 nodes 字段、children 层级与同级顺序。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.menus 为数组；2) D 的 children 顺序为 M1 后 M2（创建时间升序）、M2 的 children 包含 B；3) 每个节点含 menuId、parentId、menuName、menuType、permissionCode、displayOrder、enableStatus、version、createTime、children；目录 permissionCode=null。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-01；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-002 无任何菜单节点时菜单树查询返回空数组

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-02 |
| 前置条件 | 测试命名空间内不存在任何未删除菜单节点；操作者具备 sys:menu:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/menus；2) 检查响应信封与 data。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、message=success、data.menus=[]；2) 不返回 404 或错误码。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-02；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-003 按目录菜单按钮层级依次新增节点成功

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-MENU-01-03 |
| 前置条件 | 操作者具备 sys:menu:create 与 sys:menu:list 权限；根级无同名目录，权限标识 sys:menu 与 sys:button 未占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/menus，提交 parentId=0、menuName=系统管理、menuType=DIRECTORY、permissionCode=null、displayOrder=1；2) 携带新键在目录下创建菜单 menuName=菜单管理、menuType=MENU、permissionCode=sys:menu、displayOrder=1；3) 携带新键在菜单下创建按钮 menuName=新增菜单、menuType=BUTTON、permissionCode=sys:button、displayOrder=1；4) 调用 GET /v1/menus。 |
| 预期结果 | 1) 三次创建均返回 HTTP 200、code=0、data.menuId 非空、data.version=0；2) 菜单树为目录 > 菜单 > 按钮三层结构，三个节点 parentId 分别等于 0、目录 menuId、菜单 menuId；3) 按钮 permissionCode=sys:button，目录 permissionCode=null。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-03；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-004 新增菜单使用已存在权限标识被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-04 |
| 前置条件 | 已存在权限标识 sys:menu 的菜单节点；操作者具备 sys:menu:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/menus，提交合法父菜单、menuName=重复权限菜单、menuType=MENU、permissionCode=sys:menu、displayOrder=2；2) 查询菜单数量。 |
| 预期结果 | 1) 返回 HTTP 409、code=140002、message=权限标识已存在、data=null；2) 菜单节点数量不增加。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-04；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-005 新增菜单未填写权限标识被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-04 |
| 前置条件 | 操作者具备 sys:menu:create 权限；存在合法父目录。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/menus，提交 parentId=父目录标识、menuName=缺权限标识菜单、menuType=MENU、permissionCode=null、displayOrder=1。 |
| 预期结果 | 1) 返回 HTTP 400、code=140001、message=权限标识必填、data=null；2) 菜单节点未创建。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-04；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-006 新增按钮选择目录作为上级被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-04 |
| 前置条件 | 存在目录节点 D；操作者具备 sys:menu:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/menus，提交 parentId=D 标识、menuName=目录下按钮、menuType=BUTTON、permissionCode=sys:btn_under_dir、displayOrder=1。 |
| 预期结果 | 1) 返回 HTTP 400、code=140006、message=按钮上级必须为菜单、data=null；2) 按钮节点未创建。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-04；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-007 同一上级下新增同名菜单被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-04 |
| 前置条件 | 同一父目录 D 下已存在菜单名称为“用户管理”的节点；操作者具备 sys:menu:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/menus，提交 parentId=D 标识、menuName=用户管理、menuType=MENU、permissionCode=sys:user:menu2、displayOrder=2。 |
| 预期结果 | 1) 返回 HTTP 409、code=140003、message=同级名称已存在、data=null；2) 节点未创建，原节点不变。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-04；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-008 新增菜单显示顺序为 0 被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-04 |
| 前置条件 | 存在合法父目录 D；操作者具备 sys:menu:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/menus，提交 parentId=D 标识、menuName=零顺序菜单、menuType=MENU、permissionCode=sys:zero_order、displayOrder=0。 |
| 预期结果 | 1) 返回 HTTP 400、code=140004、message=显示顺序必须为正整数、data=null；2) 节点未创建。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-04；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-009 编辑菜单名称显示顺序与权限标识成功并记录变更前后值

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-05 |
| 前置条件 | 存在菜单节点 M（menuName=用户管理、permissionCode=sys:user:menu、displayOrder=1、version=v）；操作者具备 sys:menu:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/menus/{M 标识}，提交 parentId 原上级、menuName=账号管理、menuType=MENU、permissionCode=sys:account:menu、displayOrder=2、enableStatus 当前状态、version=v；2) 调用 GET /v1/menus；3) 查询操作审计 operationType=UPDATE targetId=M 标识。 |
| 预期结果 | 1) 编辑返回 HTTP 200、code=0、data.menuId=M 标识、data.version=v+1；2) 菜单树中 M 的名称=账号管理、permissionCode=sys:account:menu、displayOrder=2；3) 操作审计新增 resultStatus=SUCCESS、changeBefore 含旧名称与旧权限标识、changeAfter 含新名称与新权限标识的记录。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-05；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-010 将目录移动到其下级节点下被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-06 |
| 前置条件 | 存在目录 A 与 A 的下级目录 B；操作者具备 sys:menu:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/menus/{A 标识}，提交 parentId=B 标识、其余字段为 A 当前值、version=当前值。 |
| 预期结果 | 1) 返回 HTTP 400、code=140009、message=不可移动到自身或下级节点、data=null；2) A 的 parentId 保持 0，层级不变。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-06；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-011 编辑菜单尝试修改节点类型被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-06 |
| 前置条件 | 存在菜单节点 M（menuType=MENU、version=v）；操作者具备 sys:menu:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/menus/{M 标识}，提交 menuType=BUTTON、其余字段为 M 当前值、version=v。 |
| 预期结果 | 1) 返回 HTTP 400、code=140008、message=节点类型不可修改、data=null；2) M 的 menuType 仍为 MENU，version 保持 v。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-06；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-012 停用菜单后关联用户无需重登访问被拒绝且导航与权限集合不含该菜单及下级按钮

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-MENU-01-07 |
| 前置条件 | 存在启用菜单 M（MENU 类型，permissionCode 为夹具唯一值 fixture:menu:page）及下级启用按钮 B（permissionCode=sys:user:list）；用户 zhangsan 通过启用角色获得 M 与 B 权限，持有生效 token；管理员具备 sys:menu:status 权限；M version=v。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 PUT /v1/menus/{M 标识}/status，提交 enableStatus=DISABLED、version=v；2) 使用 zhangsan 原 token 调用 GET /v1/users（由 B 的权限标识 sys:user:list 校验）；3) 使用 zhangsan 原 token 调用 GET /v1/authz/permissions；4) 使用 zhangsan 原 token 调用 GET /v1/authz/menus。 |
| 预期结果 | 1) 停用返回 HTTP 200、code=0、data.enableStatus=DISABLED、data.version=v+1；2) GET /v1/users 返回 HTTP 403、code=100003、message=无操作权限；3) GET /v1/authz/permissions 的 permissionCodes 不包含 fixture:menu:page 与 sys:user:list；4) GET /v1/authz/menus 的 menus 树不包含 M 与 B。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-07；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-013 重新启用菜单后启用下级按钮恢复生效而停用下级仍然不生效

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-MENU-01-08 |
| 前置条件 | 菜单 M 已停用；下级按钮 B1（permissionCode=sys:user:list，enableStatus=ENABLED）与 B2（permissionCode=sys:user:delete，enableStatus=DISABLED）；用户 zhangsan 已通过角色获得 M、B1、B2 授权且持有 token；M version=v；管理员具备 sys:menu:status 权限。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 PUT /v1/menus/{M 标识}/status，提交 enableStatus=ENABLED、version=v；2) 使用 zhangsan 原 token 调用 GET /v1/users；3) 使用 zhangsan 原 token 携带新 Idempotency-Key 调用 DELETE /v1/users/{普通目标用户标识}?version=目标版本；4) 调用 GET /v1/authz/menus。 |
| 预期结果 | 1) 启用返回 HTTP 200、code=0、data.enableStatus=ENABLED、data.version=v+1；2) GET /v1/users 返回 HTTP 200、code=0；3) DELETE /v1/users 返回 HTTP 403、code=100003；4) GET /v1/authz/menus 的 menus 树包含 M 与 B1，不包含 B2。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-08；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-014 删除含子节点的目录或菜单被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-09 |
| 前置条件 | 存在含子节点的目录 D（version=v）；操作者具备 sys:menu:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/menus/{D 标识}；2) 调用 GET /v1/menus。 |
| 预期结果 | 1) 返回 HTTP 409、code=140010、message=存在子节点，不可删除、data=null；2) 目录 D 及其子节点仍出现在菜单树中。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-09；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-015 删除被两个角色分配的按钮节点成功同步清理角色授权并审计受影响角色数

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-MENU-01-10 |
| 前置条件 | 存在按钮节点 B（version=v）且已被角色 R1、R2 分配权限项，关联用户 zhangsan 原可通过 B 权限访问对应受保护操作（如 sys:user:list 对应 GET /v1/users）；操作者具备 sys:menu:delete 与 sys:role:list 权限；R1、R2 当前版本为 r1v、r2v。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/menus/{B 标识}；2) 调用 GET /v1/roles/{R1 标识} 与 GET /v1/roles/{R2 标识}；3) 使用 zhangsan 原 token 调用 GET /v1/users；4) 查询操作审计 operationType=DELETE targetId=B 标识。 |
| 预期结果 | 1) 删除返回 HTTP 200、code=0、data.affectedRoleCount=2；2) R1 与 R2 详情 permissionItems 均不再包含 B，版本分别递增为 r1v+1 与 r2v+1；3) zhangsan 调用 GET /v1/users 返回 HTTP 403、code=100003；4) 审计新增 moduleType=MENU、operationType=DELETE、targetType=MENU、targetId=B 标识、resultStatus=SUCCESS 且变更/扩展信息含受影响角色数 2 的记录。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-10；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-016 无菜单管理权限用户新增与删除菜单均被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-MENU-01-11 |
| 前置条件 | 普通用户 lisi 已登录但不具备 sys:menu:create 与 sys:menu:delete；存在按钮节点 B（version=v）。 |
| 操作步骤 | 1) lisi 携带新 Idempotency-Key 调用 POST /v1/menus 提交合法新增按钮请求；2) lisi 携带新键与 version=v 调用 DELETE /v1/menus/{B 标识}；3) 查询菜单树。 |
| 预期结果 | 1) 两次请求均返回 HTTP 403、code=100003、message=无操作权限、data=null；2) 菜单节点数量不变，B 仍存在且字段与 version=v 不变。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-11；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-017 在按钮节点下新增子节点被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-12 |
| 前置条件 | 存在按钮节点 B；操作者具备 sys:menu:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/menus，提交 parentId=B 标识、menuName=按钮子节点、menuType=BUTTON、permissionCode=sys:child_btn、displayOrder=1。 |
| 预期结果 | 1) 返回 HTTP 400、code=140011、message=按钮不可包含子节点、data=null；2) 子节点未创建。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-12；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-018 停用菜单节点仍占用权限标识唯一性

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-13 |
| 前置条件 | 存在权限标识 sys:disabled 的停用菜单节点；操作者具备 sys:menu:create 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/menus，提交合法父目录、menuName=重复停用标识、menuType=MENU、permissionCode=sys:disabled、displayOrder=2。 |
| 预期结果 | 1) 返回 HTTP 409、code=140002、message=权限标识已存在、data=null；2) 新节点未创建。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-13；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-019 编辑菜单名称修改为同级已有名称被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-14 |
| 前置条件 | 同一上级下存在菜单 A（名称用户管理）与菜单 B（名称角色管理，version=v）；操作者具备 sys:menu:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/menus/{B 标识}，提交 menuName=用户管理、其余 B 当前值、version=v；2) 调用 GET /v1/menus。 |
| 预期结果 | 1) 返回 HTTP 409、code=140003、message=同级名称已存在、data=null；2) B 的 menuName 仍为角色管理，version 保持 v。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-14；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-020 调整菜单上级从目录 A 移动到目录 B 成功并审计变更

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-15 |
| 前置条件 | 存在目录 A、目录 B 与菜单 M（当前 parentId=A 标识、version=v）；操作者具备 sys:menu:update 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/menus/{M 标识}，提交 parentId=B 标识、其余 M 当前字段、version=v；2) 调用 GET /v1/menus；3) 查询操作审计 operationType=UPDATE targetId=M 标识。 |
| 预期结果 | 1) 保存返回 HTTP 200、code=0、data.menuId=M 标识、data.version=v+1；2) 菜单树中 M 位于 B 的 children 下且不在 A 的 children 下；3) 审计 changeBefore 含 parentId=A、changeAfter 含 parentId=B。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-15；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-021 菜单新增停用启用成功与重复权限标识失败均写入操作审计

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-MENU-01-16 |
| 前置条件 | 管理员 admin 具备 sys:menu:create、sys:menu:list、sys:menu:status、sys:audit:query 权限；存在合法父目录 D；权限标识 sys:menu 与 sys:audit:menu 中 sys:audit:menu 未被占用。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 POST /v1/menus 创建菜单 M（permissionCode=sys:audit:menu）；2) 携带新键调用 PUT /v1/menus/{M 标识}/status 停用；3) 携带新键调用 PUT /v1/menus/{M 标识}/status 启用；4) 携带新键调用 POST /v1/menus 使用重复权限标识 sys:audit:menu；5) 调用 GET /v1/audit/operation-logs?moduleType=MENU&pageSize=200。 |
| 预期结果 | 1) 步骤 1 至 3 均返回 HTTP 200、code=0，步骤 4 返回 HTTP 409、code=140002；2) 审计返回 4 条相关记录：3 条 resultStatus=SUCCESS 分别含 operationType=CREATE、DISABLE、ENABLE，1 条 resultStatus=FAILURE、operationType=CREATE、failureReason=权限标识已存在；3) 每条记录均含 operatorAccount 脱敏值、operateTime、sourceIp、moduleType=MENU、targetType=MENU、targetId，且 changeBefore/changeAfter 为 JSON 文本字符串；失败记录不含密码或令牌。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-16；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-022 同级显示顺序相同的菜单按创建时间升序排列

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-17 |
| 前置条件 | 同一父目录下存在菜单 M_old（displayOrder=5，创建时间 2026-12-01T10:00:00+08:00）与菜单 M_new（displayOrder=5，创建时间 2026-12-01T11:00:00+08:00）；操作者具备 sys:menu:list 权限。 |
| 操作步骤 | 1) 调用 GET /v1/menus；2) 读取该父目录 children 中两菜单的顺序。 |
| 预期结果 | 1) 返回 HTTP 200、code=0；2) children 中 M_old 位于 M_new 之前，且二者 displayOrder 均为 5。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-17；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-023 API-RBAC-004 文档与 OpenAPI 3.1 契约一致

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 契约-正向；契约测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-MENU-01-01 |
| 前置条件 | API-RBAC-004 v1.0 文档与 rbac-api-004-menu.openapi.yaml 位于同一设计目录且可解析。 |
| 操作步骤 | 1) 读取 API-RBAC-004 §1 总览、权限/错误码表、§2.2/2.3；2) 解析 OpenAPI 3.1 文件；3) 比对 5 个 HTTP 接口 path/method/operationId、请求体/响应 schema、幂等与权限要求、错误码枚举 140001 至 140012；4) 按 OpenAPI required/type/enum/长度约束对每个接口的参数规则生成负向用例并调用运行服务；5) 对每个受保护接口分别以无 token 与无权限 token 调用。 |
| 预期结果 | 1) OpenAPI 解析通过且 openapi=3.1.0；2) 5 个公开接口 path+method+operationId 与文档一致，内部接口 IF-MENU-06 不出现在 paths；3) MenuTreeNode/MenuTreeResult/MenuIdVersion/MenuStatusResult/DeleteMenuResult 字段与文档一致；4) 非豁免写接口要求 Idempotency-Key；编辑、启停、删除接口按文档及 OpenAPI 要求 version（POST /v1/menus 新建请求体无 version 字段，成功响应对应 version=0），错误码枚举与文档 §1 一致；5) 每条参数约束违反用例返回 HTTP 400 与 code=100001（业务枚举/范围错误按文档登记业务码），无 token 返回 401/100002，无权限 token 返回 403/100003 且 data=null。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-01；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-024 新增菜单节点同键同参重放返回首次结果且不重复创建节点

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-03 |
| 前置条件 | 操作者具备 sys:menu:create 权限；父目录 D 存在；权限标识 sys:menu:replay024 未被占用；已用 Idempotency-Key=IDEM-MENU-024 创建菜单成功。 |
| 操作步骤 | 1) 使用相同 Idempotency-Key=IDEM-MENU-024 与相同请求体再次调用 POST /v1/menus；2) 查询菜单树该权限标识节点数量与 CREATE 审计数量。 |
| 预期结果 | 1) 返回 HTTP 200、code=0，data.menuId 与 data.version=0 与首次相同，响应头 Idempotent-Replay=true；2) 菜单树中该权限标识节点仅 1 个，CREATE 审计仅 1 条。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-03；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-025 新增菜单节点同键不同参数返回幂等冲突且不创建节点

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-03 |
| 前置条件 | 父目录 D 存在；权限标识 sys:menu:replay025 已通过 Idempotency-Key=IDEM-MENU-025 创建成功。 |
| 操作步骤 | 1) 使用 Idempotency-Key=IDEM-MENU-025 再次调用 POST /v1/menus，保持父节点与权限标识不变但 menuName 改为另一名称；2) 查询菜单树。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，响应头不含 Idempotent-Replay=true；2) 该节点仅 1 个且名称保持首次创建值。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-03；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-026 不同管理员复用同一菜单幂等键按冲突拒绝且不重放

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-03 |
| 前置条件 | 管理员 admin1 与 admin2 均具备 sys:menu:create 权限；admin1 已用 Idempotency-Key=IDEM-MENU-026 创建权限标识 sys:menu:replay026 的菜单成功。 |
| 操作步骤 | 1) admin2 使用 Idempotency-Key=IDEM-MENU-026 调用 POST /v1/menus 提交合法新菜单节点权限标识 sys:menu:replay026b；2) 查询菜单树。 |
| 预期结果 | 1) 返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，不重放 admin1 的 menuId；2) sys:menu:replay026b 节点未创建。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-03；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-027 编辑停用删除菜单节点携带过期版本均返回乐观锁冲突且节点不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-MENU-01-05 |
| 前置条件 | 存在无子节点的菜单节点 M（version=4，enableStatus=ENABLED）；管理员具备 sys:menu:update、sys:menu:status、sys:menu:delete 权限。 |
| 操作步骤 | 1) 携带新 Idempotency-Key 调用 PUT /v1/menus/{M 标识} 提交合法字段与 version=3；2) 携带新键调用 PUT /v1/menus/{M 标识}/status 提交 DISABLED、version=3；3) 携带新键与 version=3 调用 DELETE /v1/menus/{M 标识}；4) 调用 GET /v1/menus。 |
| 预期结果 | 1) 三次请求均返回 HTTP 409、code=100005、message=资源状态冲突、data=null；2) 菜单树中 M 仍存在、enableStatus=ENABLED、version=4，字段不变。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-05；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-028 新增菜单节点缺失 Idempotency-Key 返回参数校验错误

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-MENU-01-03 |
| 前置条件 | 操作者具备 sys:menu:create 权限；父目录 D 存在；权限标识 sys:menu:noheader028 未被占用。 |
| 操作步骤 | 1) 不携带 Idempotency-Key 调用 POST /v1/menus 提交合法新增菜单请求；2) 查询权限标识 sys:menu:noheader028 是否存在。 |
| 预期结果 | 1) 返回 HTTP 400、code=100001、message=请求参数不合法、data=null；2) 菜单节点未创建。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-03；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

### TC-MENU-01-029 API-RBAC-004 全部非豁免写接口幂等重放与冲突矩阵

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-MENU-01-03 |
| 前置条件 | 管理员与另一不同认证用户均具备菜单管理全部权限；存在父目录 D 与独立菜单节点数据；为 POST /v1/menus、PUT /v1/menus/{menuId}、PUT /v1/menus/{menuId}/status、DELETE /v1/menus/{menuId} 分别准备独立幂等键与数据。 |
| 操作步骤 | 1) 对 4 个非豁免写接口分别以同键同参首次调用并记录响应；2) 对每个接口用相同键与相同请求体再次调用；3) 对每个接口使用相同键但改变业务字段（menuName/permissionCode/enableStatus/version 等）调用；4) 由另一认证用户复用每个接口的同一键调用；5) 核对菜单树与审计无额外副作用。 |
| 预期结果 | 1) 步骤 2 的 4 个接口均返回与首次相同状态码与响应体且响应头 Idempotent-Replay=true；2) 步骤 3 与步骤 4 的每次调用均返回 HTTP 409、code=100006、message=幂等键对应的请求参数不一致、data=null，且不重放首次响应；3) 每个接口实际菜单变更与成功审计仅发生 1 次，无重复节点或重复删除效果。 |
| 依据 | FEAT-MENU-01 §6 AC-MENU-01-03；API-RBAC-004 v1.0 §2.3 API-RBAC-004-01 至 API-RBAC-004-05；API-RBAC-003 §2.3 API-RBAC-003-09、API-RBAC-003-13；TD-RBAC-001 v1.7 §4.5；ADR-0005 |

## 3. 设计方法记录

- 等价类划分：正向类 9 条（TC-MENU-01-001、TC-MENU-01-003、TC-MENU-01-009、TC-MENU-01-012、TC-MENU-01-013、TC-MENU-01-015、TC-MENU-01-020、TC-MENU-01-021、TC-MENU-01-024）；异常类 14 条（TC-MENU-01-004、TC-MENU-01-005、TC-MENU-01-006、TC-MENU-01-007、TC-MENU-01-008、TC-MENU-01-010、TC-MENU-01-011、TC-MENU-01-014、TC-MENU-01-017、TC-MENU-01-018、TC-MENU-01-019、TC-MENU-01-025、TC-MENU-01-026、TC-MENU-01-028）；权限类 1 条（TC-MENU-01-016）；边界类 3 条（TC-MENU-01-002、TC-MENU-01-022、TC-MENU-01-027）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-MENU-01-002（无任何菜单节点时菜单树查询返回空数组）；TC-MENU-01-022（同级显示顺序相同的菜单按创建时间升序排列）；TC-MENU-01-027（编辑停用删除菜单节点携带过期版本均返回乐观锁冲突且节点不变）。
- 状态迁移分析：TC-MENU-01-012（停用菜单后关联用户无需重登访问被拒绝且导航与权限集合不含该菜单及下级按钮）；TC-MENU-01-013（重新启用菜单后启用下级按钮恢复生效而停用下级仍然不生效）；TC-MENU-01-014（删除含子节点的目录或菜单被拒绝）；TC-MENU-01-015（删除被两个角色分配的按钮节点成功同步清理角色授权并审计受影响角色数）；TC-MENU-01-016（无菜单管理权限用户新增与删除菜单均被拒绝）；TC-MENU-01-018（停用菜单节点仍占用权限标识唯一性）；TC-MENU-01-021（菜单新增停用启用成功与重复权限标识失败均写入操作审计）；TC-MENU-01-027（编辑停用删除菜单节点携带过期版本均返回乐观锁冲突且节点不变）。
- 条件组合分析：TC-MENU-01-007（同一上级下新增同名菜单被拒绝）；TC-MENU-01-024（新增菜单节点同键同参重放返回首次结果且不重复创建节点）。
- 异常注入与失败路径：本特性未设计下游依赖故障注入用例；异常/约束拒绝用例 14 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 29 条用例，分布为接口测试 27 条、契约测试 1 条、集成测试 1 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit/Playwright 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-MENU-01 | 17 | 17 | 29 | 9 | 20 | 11 | 3 | 14 | 1 |

覆盖结论：FEAT-MENU-01 的 17 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 29 条用例全部通过（29/29，失败 0、阻塞 0、未执行 0），P0 9 条、P1 20 条全部通过。

**执行统计：** 用例总数 29，已执行 29，通过 29，失败 0，阻塞 0，未执行 0，通过率 100%；P0 9 条通过 9，P1 20 条通过 20。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 TC-MENU-01-012/013 另有 E2E 补充证据 `.sdlc/evidence/E2E-RBAC-junit.xml`（menu-status-nav 2/2 通过）与 `.sdlc/evidence/e2e/artifacts/` trace。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0.md`。

## 5. 未覆盖项

- 本特性 17 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-MENU-01 的 17 条 AC 与 29 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：29 条用例结果全部改为「通过」并回填真实 JUnit/E2E/axe 证据路径与执行统计（29/29 通过，失败 0、阻塞 0、未执行 0） |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
