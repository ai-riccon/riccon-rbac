---
template_version: v4.0
version: v1.1
title: 权限校验与数据范围特性测试用例集
特性: FEAT-ROLE-02
被测版本: v1.0.0
变更来源: CR-20270102-007
---

# 权限校验与数据范围特性测试用例集

> 本文档由 Agent 生成，依据：FEAT-ROLE-02《权限校验与数据范围特性》v1.0 第 4、6 节、API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005、DB-RBAC-001 v1.9 与《测试规范》。用例编号按 `TC-ROLE-02-NNN` 规则编制，本版按 G6 真实执行回填用例结果与证据，自动化测试标识为 JUnit/Playwright 实际测试标识。

## 1. 用例索引

<!-- table:test-cases -->

| 用例编号 | 名称 | 类型 | 优先级 | 关联验收标准 | 结果 | 自动化测试标识 | 证据 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| TC-ROLE-02-001 | 拥有用户查询权限项的用户访问用户查询被允许并返回数据 | 接口-正向 | P0 | AC-ROLE-02-01 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#userWithQueryPermissionCanListUsersAndPassPermissionCheck | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-002 | 未登录访问受保护操作与权限集合被拒绝且不返回数据 | 接口-异常 | P0 | AC-ROLE-02-02 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#unauthenticatedProtectedOperationRejected | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-003 | 已登录但无用户删除权限项的用户删除用户被拒绝且目标不变 | 接口-权限 | P0 | AC-ROLE-02-03 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#deleteUserForbiddenWithoutPermissionTargetUnchanged | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-004 | 内置超级管理员无需单独分配权限项即可删除普通目标用户 | 接口-正向 | P0 | AC-ROLE-02-04 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#builtinAdminCanDeleteNormalUserWithoutExplicitPermission | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-005 | 角色被停用后关联用户无需重登访问用户查询被拒绝 | 接口-正向 | P0 | AC-ROLE-02-05 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#roleDisabledRevokesPermissionWithoutRelogin | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-006 | 角色权限项被取消后关联用户无需重登访问用户查询被拒绝 | 接口-正向 | P0 | AC-ROLE-02-05 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#permissionRevokedFromRoleDeniesAccessWithoutRelogin | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-007 | 菜单节点被停用后关联用户无需重登访问该菜单受保护操作被拒绝 | 接口-正向 | P0 | AC-ROLE-02-06 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#menuDisabledRevokesProtectedOperationWithoutRelogin | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-008 | 多角色权限集合仅返回启用角色下生效节点权限标识并去重 | 接口-正向 | P0 | AC-ROLE-02-07 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#currentPermissionsUnionFiltersDisabledRoleButtonMenuAndDedupes | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-009 | 内置超级管理员权限集合返回全部生效菜单与按钮权限标识 | 接口-正向 | P0 | AC-ROLE-02-08 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#superAdminPermissionsIncludeAllEffectiveNodesOnly | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-010 | 本部门与仅本人两个启用角色合并后数据范围为本部门 | 接口-正向 | P0 | AC-ROLE-02-09 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#deptAndSelfScopesMergeToDeptScope | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-011 | 任一启用角色数据范围为全部时用户数据范围为全部 | 接口-正向 | P0 | AC-ROLE-02-10 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#anyAllScopeRoleYieldsAllScope | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-012 | 自定义部门与本部门及子部门并集合并去重 | 接口-正向 | P0 | AC-ROLE-02-11 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#customAndDeptChildrenScopesUnionDedupes | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-013 | 唯一角色被停用后数据范围为空且判定拒绝 | 接口-边界 | P0 | AC-ROLE-02-12 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#onlyRoleDisabledYieldsEmptyScopeAndDeniedCheck | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-014 | 本部门及子部门数据范围判定下级部门允许无关部门拒绝 | 接口-正向 | P0 | AC-ROLE-02-13 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#deptChildrenScopeAllowsChildDeniesUnrelated | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-015 | 仅本人数据范围判定当前用户允许同部门其他用户拒绝 | 接口-边界 | P0 | AC-ROLE-02-14 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#selfScopeAllowsCurrentUserDeniesSameDeptPeer | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-016 | 全部数据范围判定任意有效部门与用户归属数据均允许 | 接口-正向 | P0 | AC-ROLE-02-15 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#allScopeAllowsAnyValidDepartmentAndUser | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-017 | 管理端导航显示有权限菜单与查询按钮且隐藏新增删除按钮 | 系统-正向 | P0 | AC-ROLE-02-16 | 通过 | menuAndButtonVisibilityMatchesPermissions | .sdlc/evidence/E2E-RBAC-junit.xml、.sdlc/evidence/e2e/e2e-run.log、.sdlc/evidence/e2e/artifacts/rbac-authorization-menuAndButtonVisibilityMatchesPermissions/trace.zip |
| TC-ROLE-02-018 | 无用户管理菜单权限用户导航不显示且直接访问页面被拒绝 | 系统-权限 | P0 | AC-ROLE-02-17 | 通过 | hiddenMenuAndDirectRouteDenied | .sdlc/evidence/E2E-RBAC-junit.xml、.sdlc/evidence/e2e/e2e-run.log、.sdlc/evidence/e2e/artifacts/rbac-authorization-hiddenMenuAndDirectRouteDenied/trace.zip |
| TC-ROLE-02-019 | 其它项目接入规范与初始化说明覆盖五类场景与初始化数据 | 文档核验-正向 | P1 | AC-ROLE-02-18 | 通过 | com.riccon.rbac.docs.IntegrationGuideContractTest#integrationGuideCoversFiveScenarios | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-020 | 自定义部门数据范围仅允许所选部门本身不允许其下级与无关部门 | 接口-边界 | P0 | AC-ROLE-02-19 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#customScopeAllowsOnlySelectedDeptNotChildren | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-021 | 内置超级管理员数据范围为全部且判定有效归属数据允许 | 接口-正向 | P0 | AC-ROLE-02-20 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#superAdminDataScopeIsAllAndCheckAllows | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-022 | 内置超级管理员管理端导航与按钮显示全部生效节点且隐藏停用节点 | 系统-正向 | P0 | AC-ROLE-02-20 | 通过 | superAdminUiShowsAllEffectiveNodesOnly | .sdlc/evidence/E2E-RBAC-junit.xml、.sdlc/evidence/e2e/e2e-run.log、.sdlc/evidence/e2e/artifacts/rbac-authorization-superAdminUiShowsAllEffectiveNodesOnly/trace.zip |
| TC-ROLE-02-023 | 本部门数据范围判定本部门允许下级与其他部门拒绝 | 接口-边界 | P0 | AC-ROLE-02-21 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#deptScopeAllowsOwnDeptOnlyDeniesChildAndOther | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-024 | 用户唯一角色被停用后权限集合为空数组 | 接口-边界 | P1 | AC-ROLE-02-07 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#onlyRoleDisabledYieldsEmptyPermissionSet | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |
| TC-ROLE-02-025 | 权限集合菜单树与权限校验及数据范围判定口径一致 | 集成-正向 | P1 | AC-ROLE-02-07 | 通过 | com.riccon.rbac.role.AuthorizationApiIT#permissionsMenusCheckAndDataScopeConsistent | .sdlc/evidence/TASK-DEPT-01-03-junit.xml |

## 2. 用例详情

本节写清每条用例的独立前置数据、操作步骤与可观察断言；每条用例均由自身夹具准备数据并在结束后按命名空间清理，不依赖其他用例执行结果。用例中引用的密码夹具（PWD_VALID_8、PWD_VALID_10、PWD_TOO_SHORT_6、PWD_LOW_CATEGORY、PWD_TOO_LONG_21、PWD_WRONG_8、PWD_OLD_VALID、PWD_NEW_VALID、PWD_OTHER_VALID、PWD_TEMP_VALID）由测试环境变量注入，不在文档、脚本或报告中保存明文；验证码测试夹具在测试环境按 captchaId 注入一次性验证码值，业务校验规则与生产一致。测试数据不含真实个人敏感信息，全部为构造值。

### TC-ROLE-02-001 拥有用户查询权限项的用户访问用户查询被允许并返回数据

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-01 |
| 前置条件 | 启用用户 zhangsan 关联启用角色 R，R 分配生效用户查询菜单权限项 sys:user:list；zhangsan 已登录持有 token。 |
| 操作步骤 | 1) 使用 token 调用 GET /v1/users；2) 使用 token 调用 GET /v1/authz/permission-check?permissionCode=sys:user:list。 |
| 预期结果 | 1) GET /v1/users 返回 HTTP 200、code=0、data.list 为数组；2) 权限校验返回 HTTP 200、code=0、data.permissionCode=sys:user:list、data.allowed=true。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-01；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-002 未登录访问受保护操作与权限集合被拒绝且不返回数据

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-异常；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-02 |
| 前置条件 | 不存在 Authorization 请求头或令牌无效。 |
| 操作步骤 | 1) 不携带 Authorization 调用 GET /v1/users；2) 不携带 Authorization 调用 GET /v1/authz/permissions；3) 携带 Authorization: Bearer invalid-token 调用 GET /v1/users。 |
| 预期结果 | 1) 三次请求均返回 HTTP 401、code=100002、message=未认证或凭证已过期、data=null；2) 响应不包含任何用户、权限或会话数据。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-02；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-003 已登录但无用户删除权限项的用户删除用户被拒绝且目标不变

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-权限；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-03 |
| 前置条件 | 普通用户 lisi 已登录并仅有 sys:user:list 权限，无 sys:user:delete；存在普通用户 targetuser（version=v）。 |
| 操作步骤 | 1) lisi 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/users/{targetuser 标识}；2) 使用管理员查询 targetuser 详情。 |
| 预期结果 | 1) 返回 HTTP 403、code=100003、message=无操作权限、data=null；2) targetuser 仍存在，字段与 version=v 不变。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-03；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-004 内置超级管理员无需单独分配权限项即可删除普通目标用户

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-04 |
| 前置条件 | 管理员 superadmin 关联内置超级管理员角色且已登录；存在普通目标用户 targetuser（非当前用户、非初始超级管理员、version=v）。 |
| 操作步骤 | 1) superadmin 携带新 Idempotency-Key 与查询参数 version=v 调用 DELETE /v1/users/{targetuser 标识}；2) 调用 GET /v1/users/{targetuser 标识}。 |
| 预期结果 | 1) 删除返回 HTTP 200、code=0、message=success、data=null；2) 查询 targetuser 详情返回 HTTP 404、code=100004、message=资源不存在、data=null。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-04；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-005 角色被停用后关联用户无需重登访问用户查询被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-05 |
| 前置条件 | 用户 zhangsan 通过启用角色 R 获得 sys:user:list 权限并已登录持有 token；角色 R 版本为 v；管理员具备 sys:role:status 权限。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/status，提交 enableStatus=DISABLED、version=v；2) 使用 zhangsan 原 token 调用 GET /v1/users。 |
| 预期结果 | 1) 停用返回 HTTP 200、code=0、data.enableStatus=DISABLED、data.version=v+1；2) zhangsan 原 token 调用 GET /v1/users 返回 HTTP 403、code=100003、message=无操作权限、data=null，不返回用户数据。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-05；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-006 角色权限项被取消后关联用户无需重登访问用户查询被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-05 |
| 前置条件 | 用户 zhangsan 通过启用角色 R 获得 sys:user:list 菜单权限项 M，已登录持有 token；管理员具备 sys:role:assign-permissions 权限；R version=v。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/menus，提交 menuIds=[]、version=v；2) 使用 zhangsan 原 token 调用 GET /v1/users。 |
| 预期结果 | 1) 保存返回 HTTP 200、code=0、data.version=v+1；2) zhangsan 原 token 调用 GET /v1/users 返回 HTTP 403、code=100003、message=无操作权限、data=null。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-05；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-007 菜单节点被停用后关联用户无需重登访问该菜单受保护操作被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-06 |
| 前置条件 | 用户 zhangsan 通过启用角色获得菜单 M（permissionCode=sys:user:list）并已登录持有 token；M 当前 ENABLED、version=v；管理员具备 sys:menu:status 权限；zhangsan 当前可调用 GET /v1/users。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 PUT /v1/menus/{M 标识}/status，提交 enableStatus=DISABLED、version=v；2) 使用 zhangsan 原 token 调用 GET /v1/authz/permission-check?permissionCode=sys:user:list；3) 使用同一 token 调用该菜单对应的受保护操作 GET /v1/users。 |
| 预期结果 | 1) 停用返回 HTTP 200、code=0、data.enableStatus=DISABLED、data.version=v+1；2) 权限校验返回 HTTP 403、code=100003、message=无操作权限、data=null；3) GET /v1/users 返回 HTTP 403、code=100003、message=无操作权限、data=null，不返回用户数据。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-06；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-008 多角色权限集合仅返回启用角色下生效节点权限标识并去重

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-07 |
| 前置条件 | 用户 zhangsan 关联停用角色 C、启用角色 A 与启用角色 B；角色 A 分配用户查询按钮权限 sys:user:list 与“停用菜单下自身启用的按钮” B_DIS；角色 B 分配角色查询按钮权限 sys:role:list 与停用按钮 B_OFF；两启用角色另有重复权限项 sys:menu:list。 |
| 操作步骤 | 1) 使用 zhangsan token 调用 GET /v1/authz/permissions；2) 将 data.permissionCodes 转为集合核对。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.permissionCodes 为去重数组；2) 集合等于 {sys:user:list, sys:role:list, sys:menu:list}；3) 不包含停用角色 C 的权限标识、不包含停用按钮 B_OFF 的权限标识、不包含停用菜单下启用按钮 B_DIS 的权限标识，且每个权限标识仅出现 1 次。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-07；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-009 内置超级管理员权限集合返回全部生效菜单与按钮权限标识

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-08 |
| 前置条件 | 存在内置超级管理员角色且管理员 superadmin 已登录；系统中存在生效菜单与按钮、停用菜单、停用按钮、停用菜单下的启用按钮。 |
| 操作步骤 | 1) 使用 superadmin token 调用 GET /v1/authz/permissions；2) 核对返回集合与测试夹具中生效菜单/按钮权限标识全集。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.permissionCodes 为去重数组；2) 集合包含全部生效菜单与按钮权限标识；3) 集合不包含停用菜单、停用按钮及停用菜单下按钮的权限标识；4) 目录节点 permissionCode=null 不出现在集合中。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-08；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-010 本部门与仅本人两个启用角色合并后数据范围为本部门

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-09 |
| 前置条件 | 用户 zhangsan 归属部门 D1；启用角色 A 数据范围 DEPT，启用角色 B 数据范围 SELF；zhangsan 已登录。 |
| 操作步骤 | 1) 使用 zhangsan token 调用 GET /v1/authz/data-scope；2) 调用 GET /v1/authz/data-scope/check?ownerDeptId=D1&ownerUserId=zhangsan 用户标识；3) 调用 GET /v1/authz/data-scope/check?ownerDeptId=D1&ownerUserId=otherUser 标识。 |
| 预期结果 | 1) 数据范围返回 HTTP 200、code=0、data.all=false、data.includeSelf=false、data.deptIds=[D1]；2) 判定归属 D1 的当前用户数据返回 HTTP 200、data.allowed=true；3) 判定归属 D1 的其他用户数据返回 HTTP 200、data.allowed=true。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-09；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-011 任一启用角色数据范围为全部时用户数据范围为全部

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-10 |
| 前置条件 | 用户 zhangsan 拥有启用角色 A（dataScopeType=ALL）与启用角色 B（dataScopeType=SELF）；已登录。 |
| 操作步骤 | 1) 调用 GET /v1/authz/data-scope；2) 调用 GET /v1/authz/data-scope/check?ownerDeptId=999&ownerUserId=888。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.all=true、data.includeSelf=true、data.deptIds=[]；2) 判定任意有效归属数据返回 HTTP 200、data.allowed=true。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-10；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-012 自定义部门与本部门及子部门并集合并去重

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-11 |
| 前置条件 | 用户 zhangsan 归属部门 D，D 有子部门 D1、D2；启用角色 A 数据范围 CUSTOM 选择部门 A、B、D1；启用角色 B 数据范围 DEPT_AND_CHILDREN；已登录。 |
| 操作步骤 | 1) 调用 GET /v1/authz/data-scope；2) 核对 data.deptIds 集合与长度。 |
| 预期结果 | 1) 返回 HTTP 200、code=0、data.all=false、data.includeSelf=false；2) data.deptIds 集合等于 {A,B,D,D1,D2}，D1 仅出现 1 次，数组长度=5。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-11；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-013 唯一角色被停用后数据范围为空且判定拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-12 |
| 前置条件 | 夹具创建部门 D（部门标识 900101）并将用户 zhangsan（用户标识 900102）归属 D；zhangsan 仅有角色 R（启用，数据范围 DEPT）且已登录；管理员具备 sys:role:status 权限；R version=v。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/status，提交 enableStatus=DISABLED、version=v；2) 使用 zhangsan 原 token 调用 GET /v1/authz/data-scope；3) 调用 GET /v1/authz/data-scope/check?ownerDeptId=900101&ownerUserId=900102。 |
| 预期结果 | 1) 停用返回 HTTP 200、code=0；2) 数据范围返回 HTTP 200、code=0、data.all=false、data.includeSelf=false、data.deptIds=[]；3) 判定返回 HTTP 200、code=0、data.allowed=false。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-12；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-014 本部门及子部门数据范围判定下级部门允许无关部门拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-13 |
| 前置条件 | 用户 zhangsan 归属部门 D，启用角色数据范围 DEPT_AND_CHILDREN；D 下级部门 D1；存在无关部门 X；已登录。 |
| 操作步骤 | 1) 调用 GET /v1/authz/data-scope/check?ownerDeptId=D1&ownerUserId=0；2) 调用 GET /v1/authz/data-scope/check?ownerDeptId=X&ownerUserId=0。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.allowed=true；2) 步骤 2 返回 HTTP 200、code=0、data.allowed=false。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-13；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-015 仅本人数据范围判定当前用户允许同部门其他用户拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-14 |
| 前置条件 | 用户 zhangsan 归属部门 D，启用角色数据范围 SELF；存在同部门用户 lisi；已登录。 |
| 操作步骤 | 1) 调用 GET /v1/authz/data-scope/check?ownerDeptId=0&ownerUserId=zhangsan 用户标识；2) 调用 GET /v1/authz/data-scope/check?ownerDeptId=D&ownerUserId=lisi 标识。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.allowed=true；2) 步骤 2 返回 HTTP 200、code=0、data.allowed=false。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-14；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-016 全部数据范围判定任意有效部门与用户归属数据均允许

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-15 |
| 前置条件 | 用户 zhangsan 拥有启用角色数据范围 ALL 且已登录。 |
| 操作步骤 | 1) 调用 GET /v1/authz/data-scope/check?ownerDeptId=999&ownerUserId=888；2) 调用 GET /v1/authz/data-scope/check?ownerDeptId=D_UNRELATED&ownerUserId=U_OTHER。 |
| 预期结果 | 1) 两次请求均返回 HTTP 200、code=0、data.allowed=true。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-15；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-017 管理端导航显示有权限菜单与查询按钮且隐藏新增删除按钮

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 系统-正向；端到端测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-16 |
| 前置条件 | 用户 zhangsan 关联启用角色，角色分配了用户管理菜单节点与用户查询按钮节点，未分配新增用户按钮节点与删除用户按钮节点；系统存在对应的菜单节点与页面路由。 |
| 操作步骤 | 1) 使用 zhangsan 完成登录并进入管理端首页；2) 读取左侧导航可见菜单文本；3) 进入用户管理页面并读取操作区可见按钮文本。 |
| 预期结果 | 1) 导航包含“用户管理”菜单项；2) 用户管理页面显示“查询”按钮；3) 页面 DOM 中不存在“新增”按钮与“删除”按钮，且网络请求 GET /v1/authz/menus 返回的 menus 树不含新增与删除按钮节点。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-16；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-018 无用户管理菜单权限用户导航不显示且直接访问页面被拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 系统-权限；端到端测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-17 |
| 前置条件 | 用户 lisi 已登录但未被分配用户管理菜单节点及对应页面权限项。 |
| 操作步骤 | 1) lisi 登录管理端首页并读取左侧导航；2) 在地址栏直接访问用户管理页面路由 /users；3) 读取页面结果与页面触发的受保护接口响应。 |
| 预期结果 | 1) 左侧导航不包含“用户管理”菜单项；2) 直接访问 /users 被路由守卫送入 P12（/forbidden）并渲染无权限结果页，页面不渲染用户列表数据；3) 页面触发的受保护接口 GET /v1/users 返回 HTTP 403、code=100003、message=无操作权限；4) 页面不显示新增、编辑、删除按钮。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-17；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-019 其它项目接入规范与初始化说明覆盖五类场景与初始化数据

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 文档核验-正向；静态文档核验 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-02-18 |
| 前置条件 | 首版交付物中已交付其它项目接入规范与初始化说明（交付路径在任务交付说明中登记）。 |
| 操作步骤 | 1) 读取接入规范与初始化说明文档；2) 核对文档章节覆盖登录认证、权限校验、菜单与按钮控制、数据范围判定、系统参数读取五类场景的接入步骤；3) 核对初始化说明列出根部门、内置超级管理员角色、初始超级管理员账号、初始化幂等与初始密码注入要求。 |
| 预期结果 | 1) 文档存在且包含登录认证、权限校验、菜单与按钮控制、数据范围判定、系统参数读取五类场景章节，每类场景均给出调用接口编号、请求顺序与失败处理步骤；2) 初始化说明包含根部门、内置超级管理员角色、初始超级管理员账号的创建与幂等要求；3) 文档不包含明文初始密码或密钥值。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-18；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-020 自定义部门数据范围仅允许所选部门本身不允许其下级与无关部门

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-19 |
| 前置条件 | 用户 zhangsan 启用角色数据范围 CUSTOM 仅选择部门 A；部门 A 有下级部门 A1；存在无关部门 X；已登录。 |
| 操作步骤 | 1) 调用 GET /v1/authz/data-scope/check?ownerDeptId=A&ownerUserId=0；2) 调用 GET /v1/authz/data-scope/check?ownerDeptId=A1&ownerUserId=0；3) 调用 GET /v1/authz/data-scope/check?ownerDeptId=X&ownerUserId=0。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.allowed=true；2) 步骤 2 返回 HTTP 200、code=0、data.allowed=false；3) 步骤 3 返回 HTTP 200、code=0、data.allowed=false。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-19；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-021 内置超级管理员数据范围为全部且判定有效归属数据允许

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-正向；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-20 |
| 前置条件 | 管理员 superadmin 关联内置超级管理员角色并已登录；夹具创建部门 D_UNRELATED=900001 与用户 U_OTHER=900002。 |
| 操作步骤 | 1) 调用 GET /v1/authz/data-scope；2) 调用 GET /v1/authz/data-scope/check?ownerDeptId=900001&ownerUserId=900002。 |
| 预期结果 | 1) 数据范围返回 HTTP 200、code=0、data.all=true、data.includeSelf=true、data.deptIds=[]；2) 判定返回 HTTP 200、code=0、data.allowed=true。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-20；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-022 内置超级管理员管理端导航与按钮显示全部生效节点且隐藏停用节点

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 系统-正向；端到端测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-20 |
| 前置条件 | 管理员 superadmin 关联内置超级管理员角色并已登录；系统存在生效菜单与按钮、停用菜单、停用按钮、停用菜单下状态为启用的按钮。 |
| 操作步骤 | 1) superadmin 登录管理端并读取导航；2) 读取页面按钮与 GET /v1/authz/menus 响应树；3) 核对停用节点与停用菜单下启用按钮的可见性。 |
| 预期结果 | 1) 导航与页面显示全部生效菜单与按钮；2) 停用菜单与停用按钮不出现在导航与页面；3) 停用菜单下状态为启用的按钮不显示且不出现在 GET /v1/authz/menus 的 menus 树中。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-20；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-023 本部门数据范围判定本部门允许下级与其他部门拒绝

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P0 |
| 关联验收标准 | AC-ROLE-02-21 |
| 前置条件 | 用户 zhangsan 归属部门 D，启用角色数据范围 DEPT；D 有下级部门 D1；存在其他部门 X；已登录。 |
| 操作步骤 | 1) 调用 GET /v1/authz/data-scope/check?ownerDeptId=D&ownerUserId=0；2) 调用 GET /v1/authz/data-scope/check?ownerDeptId=D1&ownerUserId=0；3) 调用 GET /v1/authz/data-scope/check?ownerDeptId=X&ownerUserId=0。 |
| 预期结果 | 1) 步骤 1 返回 HTTP 200、code=0、data.allowed=true；2) 步骤 2 返回 HTTP 200、code=0、data.allowed=false；3) 步骤 3 返回 HTTP 200、code=0、data.allowed=false。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-21；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-024 用户唯一角色被停用后权限集合为空数组

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 接口-边界；接口测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-02-07 |
| 前置条件 | 用户 zhangsan 仅有角色 R（启用且分配 sys:user:list 权限项）；已登录持有 token；管理员具备 sys:role:status 权限；R version=v。 |
| 操作步骤 | 1) 管理员携带新 Idempotency-Key 调用 PUT /v1/roles/{R 标识}/status，提交 enableStatus=DISABLED、version=v；2) 使用 zhangsan 原 token 调用 GET /v1/authz/permissions。 |
| 预期结果 | 1) 停用返回 HTTP 200、code=0、data.enableStatus=DISABLED；2) 权限集合返回 HTTP 200、code=0、data.permissionCodes=[]（空数组）。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-07；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

### TC-ROLE-02-025 权限集合菜单树与权限校验及数据范围判定口径一致

| 项目 | 内容 |
| --- | --- |
| 类型与层级 | 集成-正向；集成测试 |
| 优先级 | P1 |
| 关联验收标准 | AC-ROLE-02-07 |
| 前置条件 | 夹具创建部门 D（标识 900201）、D 的下级部门 D1（标识 900202）与无关部门 X（标识 900203）；用户 zhangsan（用户标识 900204）归属部门 D 并关联启用角色，角色分配多个生效菜单与按钮权限项、数据范围为 DEPT_AND_CHILDREN；用户已登录持有 token。 |
| 操作步骤 | 1) 调用 GET /v1/authz/permissions 获取 permissionCodes；2) 对 permissionCodes 中每个权限标识调用 GET /v1/authz/permission-check?permissionCode=该标识；3) 调用 GET /v1/authz/menus；4) 调用 GET /v1/authz/data-scope，并分别对 ownerDeptId=900201 (D)、ownerDeptId=900202 (D1) 调用数据范围判定；5) 对 ownerDeptId=900203 (X) 调用数据范围判定。 |
| 预期结果 | 1) 第 1 步返回 HTTP 200、code=0、permissionCodes 非空且去重；2) 第 2 步对每个权限标识均返回 HTTP 200、code=0、data.allowed=true；3) 第 3 步返回 HTTP 200、code=0 且 menus 为非空数组，节点均为生效节点并保留祖先层级（目录 permissionCode=null）；4) 第 4 步对 D（900201）与 D1（900202）判定返回 data.allowed=true；5) 第 5 步对 X（900203）判定返回 data.allowed=false。 |
| 依据 | FEAT-ROLE-02 §6 AC-ROLE-02-07；API-RBAC-003 v1.0 §2.2、§2.3 API-RBAC-003-09 至 API-RBAC-003-13；API-RBAC-002 §2.3 API-RBAC-002-01、API-RBAC-002-07；TD-RBAC-001 v1.7 §4.5、§5.2；ADR-0005 |

## 3. 设计方法记录

- 等价类划分：正向类 16 条（TC-ROLE-02-001、TC-ROLE-02-004、TC-ROLE-02-005、TC-ROLE-02-006、TC-ROLE-02-007、TC-ROLE-02-008、TC-ROLE-02-009、TC-ROLE-02-010、TC-ROLE-02-011、TC-ROLE-02-012、TC-ROLE-02-014、TC-ROLE-02-016、TC-ROLE-02-017、TC-ROLE-02-019、TC-ROLE-02-021、TC-ROLE-02-022）；异常类 1 条（TC-ROLE-02-002）；权限类 2 条（TC-ROLE-02-003、TC-ROLE-02-018）；边界类 5 条（TC-ROLE-02-013、TC-ROLE-02-015、TC-ROLE-02-020、TC-ROLE-02-023、TC-ROLE-02-024）。全部候选用例名称与预期断言见 §1、§2。
- 边界值分析：TC-ROLE-02-013（唯一角色被停用后数据范围为空且判定拒绝）；TC-ROLE-02-015（仅本人数据范围判定当前用户允许同部门其他用户拒绝）；TC-ROLE-02-020（自定义部门数据范围仅允许所选部门本身不允许其下级与无关部门）；TC-ROLE-02-023（本部门数据范围判定本部门允许下级与其他部门拒绝）；TC-ROLE-02-024（用户唯一角色被停用后权限集合为空数组）。
- 状态迁移分析：TC-ROLE-02-003（已登录但无用户删除权限项的用户删除用户被拒绝且目标不变）；TC-ROLE-02-004（内置超级管理员无需单独分配权限项即可删除普通目标用户）；TC-ROLE-02-005（角色被停用后关联用户无需重登访问用户查询被拒绝）；TC-ROLE-02-006（角色权限项被取消后关联用户无需重登访问用户查询被拒绝）；TC-ROLE-02-007（菜单节点被停用后关联用户无需重登访问该菜单受保护操作被拒绝）；TC-ROLE-02-008（多角色权限集合仅返回启用角色下生效节点权限标识并去重）；TC-ROLE-02-010（本部门与仅本人两个启用角色合并后数据范围为本部门）；TC-ROLE-02-011（任一启用角色数据范围为全部时用户数据范围为全部）；TC-ROLE-02-013（唯一角色被停用后数据范围为空且判定拒绝）；TC-ROLE-02-017（管理端导航显示有权限菜单与查询按钮且隐藏新增删除按钮）；TC-ROLE-02-022（内置超级管理员管理端导航与按钮显示全部生效节点且隐藏停用节点）；TC-ROLE-02-024（用户唯一角色被停用后权限集合为空数组）。
- 条件组合分析：TC-ROLE-02-012（自定义部门与本部门及子部门并集合并去重）；TC-ROLE-02-014（本部门及子部门数据范围判定下级部门允许无关部门拒绝）；TC-ROLE-02-015（仅本人数据范围判定当前用户允许同部门其他用户拒绝）；TC-ROLE-02-016（全部数据范围判定任意有效部门与用户归属数据均允许）；TC-ROLE-02-020（自定义部门数据范围仅允许所选部门本身不允许其下级与无关部门）；TC-ROLE-02-021（内置超级管理员数据范围为全部且判定有效归属数据允许）；TC-ROLE-02-023（本部门数据范围判定本部门允许下级与其他部门拒绝）；TC-ROLE-02-025（权限集合菜单树与权限校验及数据范围判定口径一致）。
- 异常注入与失败路径：本特性未设计下游依赖故障注入用例；异常/约束拒绝用例 1 条见等价类清单，覆盖本特性非法输入、约束拒绝与越权请求。
- 测试层级与目的：本文件共 25 条用例，分布为接口测试 20 条、集成测试 1 条、端到端测试 3 条、静态文档核验 1 条；每条用例只验证一个明确目的，步骤数不超过 15 步，G6 已按真实 JUnit/Playwright 执行回填结果与证据。

## 4. 覆盖统计

| 特性 | AC 总数 | 已覆盖 AC 数 | 用例总数 | P0 | P1 | 正向 | 边界 | 异常 | 权限 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| FEAT-ROLE-02 | 21 | 21 | 25 | 22 | 3 | 17 | 5 | 1 | 2 |

覆盖结论：FEAT-ROLE-02 的 21 条 AC 均至少在“关联验收标准”列被一条用例引用；G6 实际执行 25 条用例全部通过（25/25，失败 0、阻塞 0、未执行 0），P0 22 条、P1 3 条全部通过。

**执行统计：** 用例总数 25，已执行 25，通过 25，失败 0，阻塞 0，未执行 0，通过率 100%；P0 22 条通过 22，P1 3 条通过 3。后端/契约/集成用例证据 `.sdlc/evidence/TASK-DEPT-01-03-junit.xml`（109 suites、676 testcases，0 failure/error/skipped）。 3 条端到端用例（TC-ROLE-02-017/018/022）证据 `.sdlc/evidence/E2E-RBAC-junit.xml`（Playwright 5/5 通过，含 3 条授权端到端用例）与 `.sdlc/evidence/e2e/e2e-run.log`/trace。 完整测试报告：`docs/testing/rbac/rbac-tr-v1.0.0.md`。

## 5. 未覆盖项

- 本特性 21 条 AC 全部有用例覆盖，无未覆盖 AC。
- 不覆盖 PRD-100 第 2 节本期范围之外的能力（多因素认证、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多租户隔离、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关）；这些能力不参与本特性验收。
- 本文件已在 G6 按 TP-RBAC-001 执行并回填结果与证据；测试报告见 `docs/testing/rbac/rbac-tr-v1.0.0.md`，缺陷登记见 `docs/testing/rbac/rbac-bugs.md`；性能压测/EXPLAIN/渗透测试/人工读屏等未执行专项在 TR §6 如实披露。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：覆盖 FEAT-ROLE-02 的 21 条 AC 与 25 条用例 |
| v1.1 | 2027-01-02 | Agent（G6 测试执行） | G6 真实执行回填：25 条用例结果全部改为「通过」并回填真实 JUnit/E2E/axe 证据路径与执行统计（25/25 通过，失败 0、阻塞 0、未执行 0）；TC-ROLE-02-017/018/022 自动化标识规范化为真实 Playwright 单 token 测试名（仅证据绑定规范化，用例步骤/预期/关联 AC 等测试设计不变；依据《文档与知识管理规范》4.3 G6 可原地回填 TC 结果/证据与执行统计条款） |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
