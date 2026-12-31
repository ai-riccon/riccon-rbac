---
code: TASK-CONFIG-01-01
template_version: v4.0
version: v1.0
title: 字典管理实现任务包
所属特性: FEAT-CONFIG-01
所属模块: MOD-CONFIG
write_scope:
  - backend/src/main/java/com/riccon/rbac/config/dict/**
  - backend/src/test/java/com/riccon/rbac/config/dict/**
  - backend/src/test/java/com/riccon/rbac/contract/Api006ConfigContractTest.java
  - frontend/src/views/config/dict/**
  - frontend/src/api/config-dict.ts
  - frontend/src/stores/config-dict.ts
  - frontend/src/router/modules/config-dict.ts
  - frontend/tests/unit/config-dict/**
doc_scope:
  - docs/tasks/rbac/task-list.md
  - docs/tasks/rbac/rbac-task-config-01-01-delivery.md
allowed_commands:
  - ./backend/mvnw -q test
  - ./backend/mvnw -q verify
  - pnpm --dir frontend test
  - pnpm --dir frontend build
denied_actions:
  - production-deploy
  - credential-access
  - force-push
  - protected-path
  - db-destructive
environment: local-dev-container
blocked_by:
  - TASK-AUDIT-01-01
  - TASK-ROLE-02-01
  - TASK-AUTH-01-02
covers_ac:
  - AC-CONFIG-01-01
  - AC-CONFIG-01-02
  - AC-CONFIG-01-03
  - AC-CONFIG-01-04
  - AC-CONFIG-01-05
  - AC-CONFIG-01-06
  - AC-CONFIG-01-07
  - AC-CONFIG-01-08
  - AC-CONFIG-01-09
  - AC-CONFIG-01-10
  - AC-CONFIG-01-11
  - AC-CONFIG-01-12
  - AC-CONFIG-01-13
  - AC-CONFIG-01-14
  - AC-CONFIG-01-15
  - AC-CONFIG-01-16
slice_focus: focused
---

# 字典管理实现任务包

> 本文档由 Agent 生成，依据：PRD-100 第 5、6、8 节（GBR-02）；MOD-CONFIG 第 4、7、11 节；FEAT-CONFIG-01 第 4、6、7 节；TD-RBAC-001 第 4 至 8 节；ADR-0007；API-RBAC-006 v1.1 第 1 至 3 节；DB-RBAC-001 v1.9 第 2 至 4、6 节；UIUX-RBAC-001 v1.4 第 1 至 5 节。本任务按 frontmatter `covers_ac`、`write_scope` 与第 2 节上游引用声明执行，不包含代码实现或测试执行结果。

## 1. 任务说明

交付字典类型与字典项维护及只读获取能力：字典类型按名称/编码/状态分页查询与详情；新增/编辑校验编码全局唯一且不可修改、名称必填、状态取值为启用/停用且新增默认启用；同一类型下字典项值唯一、标签与值必填、显示顺序正整数、新增默认启用、列表按显示顺序升序并支持 itemLabel 包含与 itemValue 精确筛选；按类型编码读取仅返回启用类型下的启用字典项（停用/不存在类型返回空列表，无 `sys:dict:read` 返回 100003）；删除存在字典项的类型返回 160007；全部写操作成功/失败写操作审计。交付 P09 字典管理页面及 API-RBAC-006-01 至 API-RBAC-006-10，覆盖 AC-CONFIG-01-01 至 AC-CONFIG-01-16。

本任务覆盖 FEAT-CONFIG-01 共 16 条验收标准（逐条见 frontmatter `covers_ac`）：接口：API-RBAC-006-01、API-RBAC-006-02、API-RBAC-006-03、API-RBAC-006-04、API-RBAC-006-05、API-RBAC-006-06、API-RBAC-006-07、API-RBAC-006-08、API-RBAC-006-09、API-RBAC-006-10；数据表：config_dict_type、config_dict_item；页面：P09。

## 2. 引用区（上游引用与章节声明）

引用区声明本任务需核对的上游文档、版本与章节；`slice_focus: focused` 时第 3 节由 `docpack build/refresh` 按 `covers_ac` 与任务正文投影生成，提交实现前须确认第 3 节已刷新且校验值一致。

<!-- table:task-refs -->

| 引用的文档 | 来源 | 定位 | 版本 | 需读章节 | 校验值 |
| --- | --- | --- | --- | --- | --- |
| PRD-100 | 需求总纲 | docs/requirements/rbac/prd-100-rbac-framework.md | v1.0 | 5、6、8 | 18b7ac36794c |
| MOD-CONFIG | 模块需求文档 | docs/requirements/rbac/config/config-mod.md | v1.0 | 4、7、9、11 | af4b590f80b4 |
| FEAT-CONFIG-01 | 特性卡 | docs/requirements/rbac/config/config-feat-01-dictionary.md | v1.0 | 4、6、7 | 0a3d975b8b7d |
| TD-RBAC-001 | 技术方案 | docs/design/rbac/rbac-td-001-architecture-revised-v2.md | v1.7 | 4-8 | aea1e8411dfb |
| ADR-0007 | 架构决策 | docs/design/rbac/rbac-adr-0007-deletion-retention.md | v1.3 | 3、5 | bb175629cac2 |
| API-RBAC-006 | 接口文档 | docs/design/rbac/rbac-api-006-config-revised.md | v1.1 | 1-3 | 3f379cc56a8b |
| DB-RBAC-001 | 数据库设计 | docs/design/rbac/rbac-db-001-architecture-revised-v4.md | v1.9 | 2-4、6 | e6acef06ab7d |
| UIUX-RBAC-001 | UI/UX 交互规范 | docs/design/rbac/rbac-uiux-001-admin-console.md | v1.4 | 1-5 | bacaebf038d3 |

## 3. 生成区（工具写入，禁止手改）

生成区由 `docpack build` 写入上游上下文投影与校验值，禁止手工修改；上游变化后执行 `docpack refresh` 重建。

### 机器生成切片快照

<!-- SDLC:GENERATED:BEGIN -->
ctx: §1、§2、§3、§4、§5、§6、§7、§8、§9、§11
> 离线可执行层：已内嵌上游上下文投影。
> 紧凑投影：按任务范围投影（AC/FR/规则/接口/表/页面/约束），去重去噪；完整上游见 §2。
> 受控追读层：仅 frontmatter `allow_upstream_read: true` 时可只读核对 §2 白名单；上游与快照不一致须立即停止并请求刷新，不得按新上游直接编码。
<!-- ctx:manifest
v=1 mode=focused scope=covers_ac complete=true budget=65536 total_bytes=133226
doc=PRD-100 path=docs/requirements/rbac/prd-100-rbac-framework.md v=v1.0 decl=5,6,8 sections=5 omitted=1,2,3,4,6,7,8,9,10,11,变更记录 doc_hash=62b25a8093862be3 slice_hash=0443200253b70b71 bytes=603
doc=MOD-CONFIG path=docs/requirements/rbac/config/config-mod.md v=v1.0 decl=4,7,9,11 sections=7,9,11,12 omitted=1,2,3,4,5,6,8,10,13,14,15,16,17,18,附录：业务侧验收核对要点 doc_hash=ae4c22e365d60329 slice_hash=eae4c51f2499501a bytes=3928
doc=FEAT-CONFIG-01 path=docs/requirements/rbac/config/config-feat-01-dictionary.md v=v1.0 decl=4,6,7 sections=4,5,6 omitted=1,2,3,7,8,变更记录 doc_hash=72c5908c65fea8de slice_hash=9d4fe6b432ad4b24 bytes=6512
doc=TD-RBAC-001 path=docs/design/rbac/rbac-td-001-architecture-revised-v2.md v=v1.7 decl=4,5,6,7,8 sections=4,4.1,4.2,5,5.2,5.3,6,6.1,6.2,8,8.1,8.2 omitted=1,2,3,3.1,3.2,4.3,4.4,4.5,4.6,5.1,7,8.3,9,10,10.1,10.2,11,12,13,14,15,附录：设计核对清单 doc_hash=d0ef9cf1d63565e2 slice_hash=1285ce6ef6a0dd01 bytes=12457
doc=ADR-0007 path=docs/design/rbac/rbac-adr-0007-deletion-retention.md v=v1.3 decl=3,5 sections=3,5 omitted=1,2,4,6,变更记录 doc_hash=1da6f606213cb312 slice_hash=5df126f1609ca111 bytes=6981
doc=API-RBAC-006 path=docs/design/rbac/rbac-api-006-config-revised.md v=v1.1 decl=1,2,3 sections=2,2.1,DictTypeItem,DictTypePage,CreateDictTypeRequest,UpdateDictTypeRequest,DictTypeIdVersion,DictItemItem,DictItemPage,CreateDictItemRequest,UpdateDictItemRequest,DictItemIdVersion,EnabledDictItem,EnabledDictItemPage omitted=1,2.2,ParamItem,ParamPage,CreateParamRequest,UpdateParamRequest,UpdateParamStatusRequest,ParamIdVersion,ParamStatusResult,ParamValueResult,2.3,3,4,变更记录 doc_hash=d9e60493a95c1431 slice_hash=d8638afad92e5c59 bytes=20700
doc=DB-RBAC-001 path=docs/design/rbac/rbac-db-001-architecture-revised-v4.md v=v1.9 decl=2,3,4,6 sections=2,3,3.1,4,4.1,4.2,5,8,8.1,8.2 omitted=1,1.1,1.2,1.3,1.4,3.2,6,6.1,6.2,6.3,6.4,7,7.1,7.2,7.3,7.4,8.3,9,9.1,9.2,9.3,9.4,9.5,10,变更记录 doc_hash=fc4beb8660065471 slice_hash=d13f1f459a919736 bytes=20749
doc=UIUX-RBAC-001 path=docs/design/rbac/rbac-uiux-001-admin-console.md v=v1.4 decl=1,2,3,4,5 sections=1,1.2,2,2.1,2.2,2.3,2.4,3,3.1,3.2,3.3,3.4,3.5,3.6,3.7,4,4.1,4.2,5,5.1,5.2,5.3,5.4,5.5,5.6,6,7,7.1,7.2,7.3,7.4 omitted=1.1,1.3,1.4,1.5,4.3,4.4,4.5,5.7,8,9,9.1,9.2,9.3,9.4,变更记录 doc_hash=819ca9410daf9c8d slice_hash=196239861025fe36 bytes=61296
-->
<!-- ctx:PRD-100 -->
## 5. 全局业务规则
|编号|条件|结果|适用模块|
|---|---|---|---|
|GBR-02|发生登录成功、登录失败、退出登录、强制下线、管理写操作（含失败）、用户修改本人密码（含强制改密）、查看用户完整信息或审计日志导出|生成登录日志或操作审计记录，记录操作人、时间、来源地址、模块、操作类型、操作对象、结果、变更前后值或失败原因；强制下线同时生成一条登录日志与一条操作审计记录；日志保留不少于 180 天且不可通过管理界面修改或删除|全部模块|
<!-- ctx:end -->
<!-- ctx:MOD-CONFIG -->
## 7. 业务规则清单
|编号|条件|结果|公式/精度/时区|
|---|---|---|---|
|BR-CONFIG-01-01|新增或编辑字典类型|字典类型编码全局唯一且创建后不可修改；名称必填；状态取值为启用或停用，新增未指定状态时默认启用；编码重复、名称为空、状态非法或修改编码被拒绝并提示原因|编码与名称按文本精确比较，时区 UTC+8|
|BR-CONFIG-01-02|在同一字典类型下新增或编辑字典项|同一字典类型下字典项值不可重复且字典项值必填；字典项标签必填；显示顺序为正整数；状态取值为启用或停用，新增未指定状态时默认启用；违反时拒绝保存并提示原因|字典项值按文本精确比较，显示顺序按正整数计，时区 UTC+8|
|BR-CONFIG-01-03|按字典类型编码获取字典项|仅返回状态为启用的字典项并按显示顺序升序排列；字典类型停用或不存在时返回空列表；字典项停用后不出现在结果中；管理端可查询全部状态用于维护|显示顺序按正整数升序，时区 UTC+8|
|BR-CONFIG-01-04|删除字典类型或字典项|存在字典项的字典类型不可删除；删除无字典项的类型允许；删除字典项允许并记录审计含删除前值|时间按操作时刻记录，时区 UTC+8|
|BR-CONFIG-01-07|字典类型、字典项或参数发生新增、编辑、删除或状态变更|记录操作审计，包含操作人、时间、来源地址、模块、操作类型、操作对象、结果与变更前后值；失败操作同样记录失败原因|时间按操作时刻记录，时区 UTC+8|
|BR-CONFIG-01-08|业务项目或用户调用按字典类型编码获取字典项，或按参数编码读取参数值|调用方身份来自当前登录用户；获取字典项须具备字典读取权限项，读取参数值须具备参数读取权限项；具备对应权限项时按 BR-CONFIG-01-03 或 BR-CONFIG-01-06 返回结果；未授权调用被拒绝并提示无权限且不返回数据；内置超级管理员角色放行|权限判断默认拒绝，时区 UTC+8|
## 9. 非功能需求（业务口径）
- 安全：字典与参数管理写操作须校验权限并记录审计；字典与参数读取按当前登录用户权限标识校验，未授权调用被拒绝且不返回数据；字典与参数编码全局唯一且不可修改。
- 性能：在 1000 条字典项或参数、50 个并发用户查询列表或按编码读取的场景下，平均响应时间不超过 2 秒，失败率低于 1%（测量条件：压测统计平均耗时与失败比例）。
- 一致性：按编码读取的启用结果与停用状态即时一致，状态变更后下一次读取立即反映最新结果。
## 11. 权限矩阵
|角色|权限项|数据范围|说明|
|---|---|---|---|
|超级管理员|全部系统配置权限项|全部|内置角色拥有全部权限，不可编辑、停用或删除|
|具备字典管理权限的管理员|字典类型与字典项查询、新增、编辑、删除、启停|全部字典|变更记录操作审计|
|具备参数管理权限的管理员|参数查询、新增、编辑、启停、删除|全部参数|变更记录操作审计|
|具备字典读取权限项的用户|按字典类型编码获取启用字典项|按权限项|未授权调用被拒绝且不返回数据|
|具备参数读取权限项的用户|按参数编码读取参数值|按权限项|停用参数返回参数已停用结果且不返回参数值|
|普通用户|无系统配置管理权限项；未授予读取权限项时不可读取|无|业务读取能力需具备字典读取或参数读取权限项|
## 12. 外部交互需求
不涉及外部系统交互；字典与参数读取能力向业务项目接入方开放，调用方身份来自当前登录用户，获取字典项需具备字典读取权限项、读取参数值需具备参数读取权限项，未授权调用被拒绝且不返回数据。
<!-- ctx:end -->
<!-- ctx:FEAT-CONFIG-01 -->
## 4. 功能需求
|编号|功能需求|优先级|
|---|---|---|
|FR-CONFIG-01-01|系统应支持按名称、编码、状态查询字典类型列表与详情，分页返回编码、名称、状态与备注|P0|
|FR-CONFIG-01-02|系统应支持新增与编辑字典类型，校验编码全局唯一且创建后不可修改、名称必填、状态取值为启用或停用，新增未指定状态时默认启用|P0|
|FR-CONFIG-01-03|系统应支持维护字典项，校验同一字典类型下字典项值唯一、标签与值必填、显示顺序为正整数、状态取值为启用或停用且新增默认启用，列表按显示顺序升序返回|P0|
|FR-CONFIG-01-04|系统应按字典类型编码返回启用状态的字典项并按显示顺序升序排列，字典类型停用或不存在时返回空列表，字典项停用后不出现在结果中；调用方须具备字典读取权限项，未授权调用被拒绝且不返回数据|P0|
|FR-CONFIG-01-05|系统应支持删除字典类型，存在字典项的字典类型不可删除|P0|
## 5. 业务规则
本特性执行 MOD-CONFIG 第 7 节 BR-CONFIG-01-01 至 BR-CONFIG-01-04、BR-CONFIG-01-07，不新增其他业务规则。对应关系：FR-CONFIG-01-01 对应 BR-CONFIG-01-01；FR-CONFIG-01-02 对应 BR-CONFIG-01-01、BR-CONFIG-01-07；FR-CONFIG-01-03 对应 BR-CONFIG-01-02、BR-CONFIG-01-04、BR-CONFIG-01-07；FR-CONFIG-01-04 对应 BR-CONFIG-01-03、BR-CONFIG-01-08；FR-CONFIG-01-05 对应 BR-CONFIG-01-04、BR-CONFIG-01-07。规则条件、结果与正反例详见 MOD-CONFIG 第 7 节。
## 6. 验收标准
|编号|对应 FR|前提|操作|预期结果|类型|
|---|---|---|---|---|---|
|AC-CONFIG-01-01|FR-CONFIG-01-01|存在多个字典类型且操作者具备字典管理权限|查询字典类型列表，再按名称与状态筛选|返回分页数据，包含编码、名称、状态与备注；筛选仅返回匹配记录|正向|
|AC-CONFIG-01-02|FR-CONFIG-01-02|操作者具备字典管理权限|新增字典类型，编码 user_status、名称用户状态，未指定状态|创建成功，状态为启用，列表返回该类型，审计记录新增操作|正向|
|AC-CONFIG-01-03|FR-CONFIG-01-02|已存在字典类型编码 user_status|新增字典类型使用编码 user_status；新增字典类型名称为空；新增字典类型状态为非法值；编辑该字典类型时修改编码|重复编码被拒绝并提示字典类型编码已存在；名称为空被拒绝并提示名称必填；状态非法被拒绝并提示状态取值非法；修改编码被拒绝并提示字典类型编码不可修改|异常|
|AC-CONFIG-01-04|FR-CONFIG-01-03|存在字典类型 user_status|在该类型下新增字典项（标签启用、值 1、显示顺序 1）与（标签停用、值 0、显示顺序 2），均未指定状态|两个字典项均创建成功，状态均为启用，字典项列表按显示顺序升序返回，审计记录新增操作|正向|
|AC-CONFIG-01-05|FR-CONFIG-01-03|字典类型 user_status 下已存在值为 1 的字典项|在同一类型下新增值为 1 的字典项；新增值为空的字典项；新增标签为空的字典项；新增显示顺序为 0 的字典项|重复值被拒绝并提示字典项值已存在；值为空被拒绝并提示字典项值必填；标签为空被拒绝并提示标签必填；显示顺序为 0 被拒绝并提示显示顺序必须为正整数|异常|
|AC-CONFIG-01-06|FR-CONFIG-01-03|存在字典项|编辑字典项标签与显示顺序后保存；删除另一字典项|编辑成功，列表返回更新后的值，审计记录变更前后值；删除成功，列表不再返回被删除项，审计记录删除前值|正向|
|AC-CONFIG-01-07|FR-CONFIG-01-04|字典类型 user_status 状态为启用，且包含启用字典项与停用字典项|按字典类型编码 user_status 获取字典项|仅返回状态为启用的字典项并按显示顺序升序排列|正向|
|AC-CONFIG-01-08|FR-CONFIG-01-04|字典类型 user_status 及其字典项可用于启停验证|停用字典类型 user_status 后按该编码获取字典项；重新启用类型并停用值为 0 的字典项后再次获取|类型停用后返回空列表；重新启用后获取结果包含值为 1 的项且不包含已停用的值为 0 的项|边界|
|AC-CONFIG-01-09|FR-CONFIG-01-04|不存在字典类型编码 unknown_type|按字典类型编码 unknown_type 获取字典项|返回空列表|边界|
|AC-CONFIG-01-10|FR-CONFIG-01-05|字典类型 user_status 下存在字典项|删除字典类型 user_status|删除被拒绝并提示存在字典项，类型保留|异常|
|AC-CONFIG-01-11|FR-CONFIG-01-05|存在无字典项的字典类型|删除该字典类型|删除成功，列表不再返回该类型，审计记录删除操作|正向|
|AC-CONFIG-01-12|FR-CONFIG-01-05|当前用户无字典管理权限，存在无字典项的字典类型|当前用户删除该字典类型|删除被拒绝，字典类型保留且字典数据不变|权限|
|AC-CONFIG-01-13|FR-CONFIG-01-02、FR-CONFIG-01-03|当前用户无字典管理权限|当前用户新增字典类型并删除已有字典项|两次操作均被拒绝且字典数据不变|权限|
|AC-CONFIG-01-14|FR-CONFIG-01-01|存在字典类型 user_status 与多个其他字典类型|按编码 user_status 筛选字典类型列表；按不存在编码筛选；查看 user_status 详情|按编码筛选仅返回 user_status；按不存在编码筛选返回空分页结果；详情返回编码、名称、状态与备注|正向|
|AC-CONFIG-01-15|FR-CONFIG-01-02、FR-CONFIG-01-03|管理员具备字典管理权限，存在字典类型 user_status 与字典项值 1|停用字典类型 user_status 成功、停用字典项值 1 成功；新增字典类型使用重复编码 user_status 被拒绝|两次成功写操作分别生成操作审计记录，包含操作人、操作时间、来源地址、模块、操作类型、操作对象、结果成功与变更前后状态；失败写操作生成操作审计记录，包含操作人、操作时间、来源地址、模块、操作类型、操作对象、结果失败与失败原因|正向|
|AC-CONFIG-01-16|FR-CONFIG-01-04|存在启用字典类型 user_status；存在具备字典读取权限项的用户与无字典读取权限项的用户|具备字典读取权限项的用户按 user_status 获取字典项；无字典读取权限项的用户按 user_status 获取字典项|具备权限项的用户获取成功并返回启用字典项；无权限项的用户被拒绝并提示无权限，不返回字典项|权限|
<!-- ctx:end -->
<!-- ctx:TD-RBAC-001 -->
## 4. 模块划分与限界上下文
### 4.1 系统上下文与容器边界
riccon-rbac 为全新绿地系统，无外部系统、短信、邮件或第三方身份服务依赖（PRD-100 第 10 节）。容器与信任边界如下：
- 管理端 Web SPA：运行于管理端用户浏览器，经 HTTPS 调用 riccon-rbac-server；仅在内存持有不透明会话令牌并经 Authorization 请求头传递，不写入浏览器持久存储。
- 底座后端 riccon-rbac-server：单个 Java 21 / Spring Boot 4.2.1 部署单元，包含 7 个业务模块与平台支撑层（统一响应与异常、统一认证过滤与授权拦截、请求追踪、幂等处理、参数校验）。所有受保护操作只能在服务端完成认证与授权，前端隐藏按钮不是安全边界。
- MySQL 8.x：业务主数据、凭证、会话持久记录、安全策略与只追加审计/登录日志的持久事实源；由后端独占访问，业务项目不得直连。
- Redis：存放带 TTL 的活跃会话索引、图形验证码摘要与登录频率限制滑动窗口计数；不存放明文密码，不承载授权结果缓存。
- 业务项目接入方：其它业务项目的后端经企业内部网络以 HTTPS 调用底座会话校验、权限校验、数据范围判定、菜单按钮与系统参数读取接口（IF-AUTH-09、IF-ROLE-09 至 IF-ROLE-13、IF-CONFIG-10、IF-CONFIG-17），不共享数据库、不内嵌底座模块；业务项目后端位于底座信任边界内但属于不同安全域，其用户令牌不可与服务身份（后续版本引入）互换；业务项目前端不在底座信任边界内。
- 运维与部署：Docker Compose 编排后端、管理端、MySQL、Redis；运维人员通过受控环境变量与密钥注入配置，不接触或写入明文凭据到仓库与文档；备份恢复与审计归档由运维手册承载。
### 4.2 模块（限界上下文）到部署单元映射与数据主权
|模块|部署单元|职责边界|独占数据主权（仅本模块可读写）|
|---|---|---|---|
|MOD-CONFIG 系统配置|riccon-rbac-server|字典类型/字典项与参数维护、状态与唯一性规则、按编码读取启用字典项与参数值|config_dict_type、config_dict_item、config_param|
部署单元为单一后端服务，不按模块拆分为独立服务，因此由 TD-RBAC-001 统一承载服务边界；后续数据库设计 DB 文档与 API 文档均以本方案单一服务为边界。所有数据表按上述模块独占，任何模块不得通过 SQL、Mapper 或实体直接读写其他模块的数据表；跨模块只能调用对方公开应用接口。
## 5. 领域模型
### 5.2 聚合、边界与不变量
|聚合根|所属模块|聚合边界与内部实体|核心不变量|跨聚合/多聚合事务取舍|
|---|---|---|---|---|
|DictType|MOD-CONFIG|字典类型及其字典项|字典类型编码唯一且不可改；字典项值同类型下唯一且必填、标签必填、显示顺序正整数；存在字典项的类型不可删除；读取仅返回启用类型下启用项并按显示顺序升序|单聚合修改（类型与项同事务保持一致）；成功审计同事务；读取直接查询数据库不使用缓存|
|SysParam|MOD-CONFIG|参数配置|参数编码唯一且不可改；名称与参数值必填；停用后读取不返回值；删除后读取返回未找到|单聚合修改；成功审计同事务；读取直接查询数据库不使用缓存|
### 5.3 上下文交互
- 模块间交互全部为同进程同步调用，无消息队列；调用均通过 §7 登记的公开接口项（应用服务接口），失败处理遵循所在业务事务边界：校验型查询失败则拒绝当前操作并返回明确失败原因；审计写入失败按 ADR-0006 处理（管理写成功路径随事务回滚，失败路径重试后仍失败则记录 ERROR 日志并告警，不静默丢失；无业务事务的独立留痕重试 3 次仍失败按失败关闭处理，不返回敏感数据、不开始流式输出，并记录 ERROR 日志与 P1 告警；拒绝类请求的失败审计写入失败不改变原 4xx/429 响应；流异常/超时/客户端中断后追加的失败审计写入失败不再改变已开始的流式导出响应，仅记录 ERROR 日志与 P1 告警）；权限/数据范围查询失败时默认拒绝（fail closed）；会话失效类交互的 Redis 侧失败按 ADR-0003 §3 处理（MySQL 状态为准、Redis 删除失败不阻断已提交业务写操作、有限重试与 P1 告警、待补偿标记与 IF-AUTH-09 回源复核）。
- 与业务项目的交互为同步 HTTPS REST 调用：业务项目后端携带用户令牌调用底座，底座认证后返回权限、数据范围或配置结果；首版身份限制、来源地址白名单与审计补偿见 ADR-0008；底座不可用或返回拒绝时业务项目按默认拒绝处理，不缓存授权结果。
## 6. 数据模型
### 6.1 表清单与数据主权
全部 17 张表均为首版新增，无既有表修改；每张表仅由所属模块读写，其他模块经公开接口协作：
|表名|用途|数据主权模块|数据级别|业务唯一键、逻辑删除与保留基线|参照关系基线与备注|
|---|---|---|---|---|---|
|config_dict_type|字典类型|MOD-CONFIG|内部|字典类型编码未删除全局唯一，逻辑删除；主数据长期保留、删除后移除|被 config_dict_item 逻辑引用|
|config_dict_item|字典项|MOD-CONFIG|内部|同一字典类型下字典项值未删除唯一，逻辑删除；主数据长期保留、删除后移除|逻辑关联 config_dict_type|
|config_param|参数配置|MOD-CONFIG|内部|参数编码未删除全局唯一，逻辑删除；主数据长期保留、删除后移除|无跨表引用|
数据分级依据《安全开发规范》3.1：公开、内部、敏感、高敏感四级；敏感与高敏感表在界面与导出按规则脱敏或校验单独权限，密码只存 BCrypt 散列、令牌与验证码只存摘要，高敏感审计日志按只追加与最小权限访问控制；系统不采集证件号、手机号、银行卡号等额外敏感信息，高敏感表存储保护结论为密码仅存不可逆 BCrypt 散列、会话令牌与验证码仅存摘要；数据库设计文档须在数据字典逐表标注并沿用本级别，细化存储保护与访问控制。
### 6.2 容量、保留与分区约束基线
- 规模基线（PRD-100 第 8 节与各 MOD 第 10 节）：单实例用户≤10,000、角色≤1,000、角色权限关联≤20,000、菜单与按钮权限项≤5,000、部门≤2,000、字典类型≤1,000、字典项≤20,000、参数≤2,000、安全策略≤50 项、同时在线会话≤1,000；登录日志与操作审计合计每日新增≤100,000 条、180 天累计≤18,000,000 条（超出 MySQL 规范 11.1 的 500 万行阈值，须在设计阶段确定分区/归档方案）。
- 逻辑删除基线：全部业务主数据与关联表采用 is_deleted（0 未删除、1 已删除）+ delete_token（未删除为 0，删除时写入主键或全局唯一删除令牌），业务唯一索引包含 delete_token；日志与幂等临时表为只追加或短期清理表（platform_idempotency_record 物理删除，不设 is_deleted/delete_token），auth_session 为失效后保留 7 天的会话持久记录，auth_credential 随用户删除不可逆清除，均按 MySQL 规范 5.4 例外与安全要求说明；不建立数据库外键与级联，同一数据库事务内参照完整性由应用层保证，事务内禁止访问 Redis 等缓存。
## 8. 非功能方案
### 8.1 性能与容量
以下指标来自各 MOD 第 9 节与 PRD-100 第 8 节；未被上游单独量化的管理类查询与写操作按默认目标 P95 响应时间≤3 秒、失败率<1%（首版容量基线内、50 并发用户）验证；导出采用流式响应，首个数据块返回时间≤3 秒且不因全量记录一次性加载导致内存溢出。
|场景与规模|指标要求|实现方式|验证方式|
|---|---|---|---|
|字典/参数列表与按编码读取：1,000 条、50 并发|平均响应时间≤2 秒，失败率<1%（MOD-CONFIG 第 9 节）|按编码/类型编码唯一索引查询；列表分页；读取直接查库保证状态变更即时反映；参数与字典状态变更不依赖缓存失效|50 并发压测列表与按编码读取并记录平均耗时与失败率|
|默认管理查询与写操作|P95≤3 秒、失败率<1%（50 并发、首版容量内）|分页、批量查询、唯一索引校验、乐观锁 version 控制并发修改、事务只包含数据库操作|交付前按 TP 性能用例验证并留存记录|
### 8.2 安全方案与威胁建模
保护资产：用户凭证与 BCrypt 散列、不透明会话令牌及摘要、图形验证码、权限标识与角色数据范围配置、个人姓名与登录账号、安全策略配置、审计与登录日志、系统配置与初始超级管理员身份。
信任边界与入口：
- 用户浏览器/业务项目到 riccon-rbac-server 的 HTTPS 入口：登录、验证码、所有管理与查询接口、业务项目接入接口；身份只来自认证上下文，禁止信任请求参数中的用户标识。
- riccon-rbac-server 到 MySQL/Redis 的内网边界：应用账号按最小权限访问数据库；Redis 仅内网可达；数据库/Redis 凭据来自受控环境变量，不写入仓库与文档。
- 部署初始化入口：初始化任务只在部署环境受控执行，不暴露匿名初始化接口；初始超级管理员初始密码由部署密钥注入，满足密码策略、首次登录强制改密且禁止写入日志与文档。
- 运维与备份边界：备份、审计清理使用独立账号与受控流程，日志与备份访问按最小权限管理。
- 业务项目边界：业务项目后端位于底座信任边界内但属于不同安全域，其用户令牌不与服务身份（后续版本）互换；业务项目前端不在底座信任边界内；首版服务身份缺失偏离与补偿见 ADR-0008。
|威胁类别|具体威胁|缓解措施|落点模块|
|---|---|---|---|
|权限提升|普通用户访问管理接口、修改角色权限或查看他人敏感信息；前端隐藏按钮被绕过；初始超级管理员或内置角色被删除/停用/改权|每个受保护操作服务端校验权限标识，默认拒绝；内置超级管理员角色放行全部生效权限项；初始超级管理员与内置角色保护规则（不可停用/删除/编辑/改权）；数据范围过滤用户查询与写操作；完整信息查看与审计导出单独权限；前端按钮隐藏仅作体验控制，服务端始终复核；未授权与失败请求返回无权限且不返回目标数据并记审计|MOD-ROLE、MOD-USER、MOD-MENU、MOD-DEPT、MOD-CONFIG、MOD-AUDIT|
补充安全控制：
- 传输与会话：HTTPS 加密传输；令牌仅存于管理端内存，不写入 localStorage/sessionStorage；会话令牌高熵随机、数据库与 Redis 仅存 SHA-256 摘要；服务端配置安全响应头，前端输出编码防止 XSS，SQL 全部参数化防止注入（由 Java/前端编码规范与测试用例覆盖）。
- 数据保护与合规：仅采集账号、姓名、归属部门、角色、状态等必需信息，不采集手机号、证件号、银行卡号；密码只存 BCrypt 散列，会话令牌与验证码只存摘要；密码与验证码不落日志和导出；审计与登录日志保留不少于 180 天并禁止修改删除；用户删除时立即清除个人信息；个人信息不出境、不向第三方提供（无外部依赖）。
- 依赖与凭据：依赖版本锁定，构建执行依赖漏洞扫描；仅引入 MIT/Apache-2.0/BSD 等宽松许可证依赖；凭据经受控环境变量或密钥管理注入，至少每 180 天轮换，支持新旧凭据并存；流水线与文档凭据扫描禁止明文凭据入库。
- 业务项目接入身份偏离记录（按《接口设计规范》5.1）：首版业务项目后端调用底座仅携带用户令牌，不引入服务身份、接入方登记与接口白名单；详见 ADR-0008；补偿为仅企业内网开放、来源地址白名单、令牌仅经 HTTPS 请求头与前端内存/后端请求上下文持有（不写浏览器持久存储、不入 URL/日志）、接入规范维护接入方清单与可调用范围、来源地址与用户标识写入访问/审计日志、异常调用与越权尝试告警；下一版本评估补齐服务身份与接口白名单。
<!-- ctx:end -->
<!-- ctx:ADR-0007 -->
## 3. 选定方案
选定方案 A：业务表逻辑删除（is_deleted + delete_token）+ 用户个人信息立即清除 + 审计与登录日志 180 天只追加保留；状态：已采纳；决策日期：2026-12-30（Q-TD-08）。
- 逻辑删除基线：user_account、user_role、role_info、role_menu、role_data_scope_dept、menu_node、dept_node、config_dict_type、config_dict_item、config_param 均使用 is_deleted（0 未删除、1 已删除）与 delete_token（未删除恒为 0，删除时写入该行主键 id 或全局唯一删除令牌）；业务唯一键唯一索引包含 delete_token，从而未删除记录保持业务唯一且删除后允许按规则重建；应用查询默认过滤 is_deleted=0，不做物理删除；具体字段类型、索引与清理脚本由数据库设计文档细化。
- 用户删除：IF-USER-07 在单一 MySQL 本地数据库事务内校验操作者数据范围与保护规则（当前登录用户与初始超级管理员不可删除），逻辑删除用户行并覆盖/清除登录账号、姓名、归属部门关联与 user_role 关联等个人信息，使通过用户表无法再检索或识别该自然人，调用 IF-AUTH-13 不可逆清除 auth_credential 凭证数据，并在同一数据库事务内调用 IF-AUTH-11 的数据库部分将该用户全部 auth_session 标记失效，同时记录删除操作与删除前值成功审计；该数据库事务内只包含 MySQL 操作，禁止访问 Redis 或其他缓存（MySQL 数据库设计规范 7.1）。事务提交后按 ADR-0003 §3 清理该用户 Redis 活跃会话索引，若清理失败则进行有限重试、记录 ERROR 日志并触发 P1 告警与待补偿，由运维按用户重试补偿；同时 IF-AUTH-09 每次请求复核 auth_session 状态并经 IF-USER-12 校验用户存在且启用，确保即使会话索引未及时清除，已删除用户后续请求仍默认拒绝。被删除用户不可再登录。审计与登录日志中的历史操作事实（操作人/账号快照、操作对象）按不少于 180 天审计保留要求独立于用户表存续，超期后随归档清理；备份中的历史个人信息按备份周期滚动覆盖并受访问控制。
- 其他业务主数据删除：角色删除仅在无关联用户时允许，同步移除 role_menu 与 role_data_scope_dept 关联；菜单/按钮节点删除需无子节点，并通过 IF-ROLE-15 同步清理 role_menu 授权；部门删除需非根部门、无下级部门、无归属用户且未被角色自定义数据范围引用；字典项删除记录删除前值审计；字典类型存在字典项时不可删除；参数删除后按编码读取返回未找到。所有删除均记录操作审计，失败删除同样记录失败审计。
- 日志只追加与保留：audit_login_log 与 audit_operation_log 不定义修改/删除接口，应用账号仅 INSERT/SELECT 权限；数据库层面通过账号权限限制 UPDATE/DELETE；日志按操作时间月度分区，保留不少于 180 天，产生满 180 天（含）仍在线可查询导出；记录超过 180 天且整月记录均超过 180 天后，由运维使用独立归档账号每月归档至企业内网受控归档存储的加密文件、核对成功后清理对应分区，归档存储位置、归档频率与归档数据查询恢复方式见 ADR-0009，应用与普通管理员不可执行；登录与操作审计的查询、导出、脱敏与完整账号查看规则见 ADR-0006。
- 会话与临时数据：auth_session 失效后保留 7 天再由应用惰性清理或运维清理；platform_idempotency_record 采用物理清理口径（不设 is_deleted/delete_token，按幂等键与接口标识唯一）保留 24 小时后删除，快照仅保存非敏感业务响应字段；Redis 键（验证码、频率限制、活跃会话索引）按各自 TTL 自动过期，不作为长期事实源；auth_credential 随用户删除与个人信息清除流程一并清除或不可恢复地覆盖凭证敏感信息，避免残留可登录凭据。
- 个人信息清除范围：清除范围清单包括 user_account、user_role、auth_credential、auth_session、审计快照、幂等快照、Redis 键与备份，具体清除与保留边界由隐私与运维说明承载（在 TD-RBAC-001 §2 与 §10.2 登记为交付物与依赖）。
- 初始化数据保护：根部门、内置超级管理员角色、初始超级管理员账号通过固定标记保护，不可删除/停用（初始账号不可停用/删除，内置角色不可编辑/停用/删除，根部门不可删除/调整上级），其删除请求被拒绝并记录失败审计。
## 5. 影响与约束
- 数据模型约束：所有业务表必须包含 is_deleted 与 delete_token，唯一索引包含 delete_token；应用层所有查询必须过滤 is_deleted=0，防止已删除数据泄露；已删除用户原登录账号在覆盖清除后不可用于识别个人；审计与登录日志为只追加表，应用账号权限受限。
- 事务边界约束：用户删除的数据库事务只包含 MySQL 操作（用户与关联、IF-AUTH-13 凭证清除、IF-AUTH-11 数据库部分标记 auth_session 失效、成功审计）；涉及 Redis 的活跃会话索引清理在事务提交后按 ADR-0003 §3 执行并具备重试、P1 告警、待补偿与运维补偿，且每次请求经 IF-AUTH-09 命中后复核 auth_session 状态为 ACTIVE 且未过期并经 IF-USER-12 校验用户存在且启用，禁止在数据库事务内访问缓存。
- 隐私与合规：用户删除的数据库事务必须处理用户资料、部门归属、角色关联、凭证（经 IF-AUTH-13 清除）与 auth_session 失效状态（IF-AUTH-11 数据库部分）；Redis 活跃索引清理由 IF-AUTH-11 按 ADR-0003 §3 在事务提交后执行（删除重试、P1 告警与待补偿），请求时由 IF-AUTH-09 复核 auth_session 状态并经 IF-USER-12 复核用户存在与启用；审计保留 180 天的操作事实与删除个人信息义务的边界需在隐私与运维说明中明确（审计日志作为安全审计记录在保留期内保留操作事实，超期清理），清除范围清单见 §3 个人信息清除范围；备份按周期滚动、加密并受访问控制。
- 运维依赖：超过 180 天的审计日志归档、分区清理、会话清理与幂等记录清理需要运维按手册执行，应用不承担定时任务；需监控日志最老记录时间、表容量、分区数量与备份有效性。
- 业务规则约束：逻辑删除后重建同业务键时，需满足需求唯一性口径（如停用节点仍占用权限标识唯一性，但已删除节点释放唯一性）；删除用户后同一登录账号可被重新创建，新建记录需按新用户重新分配角色与初始密码。
- 容量：日志月度分区与归档方案需在数据库设计文档给出，超出 MySQL 规范 11.1 阈值前完成分区与归档验证；用户 PII 清除不物理删除行，不破坏逻辑删除规范。
<!-- ctx:end -->
<!-- ctx:API-RBAC-006 -->
## 2. 接口详情
### 2.1 统一响应信封
|字段|类型|可空|说明|
|---|---|---|---|
|code|integer|否|业务结果码：0 表示成功，非 0 为六位整数错误码（如 100001）|
|message|string|否|结果说明，成功时为 success；失败时为具体失败原因|
|data|object\|null|是|业务数据载荷，失败或无数据时为 null|
|traceId|string|否|链路追踪标识，与响应头 X-Trace-Id 关联|
#### API-RBAC-006-01 字典类型列表分页查询
- 接口项：IF-CONFIG-01；方法与路径：GET /v1/dict-types；operationId：listDictTypes
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictName|query|string|否|字典类型名称精确筛选|
|dictCode|query|string|否|字典类型编码精确筛选|
|enableStatus|query|string（ENABLED/DISABLED）|否|状态精确筛选|
|pageNum|query|integer|否|页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001|
|pageSize|query|integer|否|每页条数，默认 20，最大 200|
- 请求体：无
- 响应 data：DictTypePage（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：按 createTime 降序、dictTypeId 降序稳定分页；返回编码、名称、状态与备注。
#### API-RBAC-006-02 字典类型详情查询
- 接口项：IF-CONFIG-02；方法与路径：GET /v1/dict-types/{dictTypeId}；operationId：getDictTypeDetail
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictTypeId|path|string（十进制数字标识）|是|字典类型标识|
- 请求体：无
- 响应 data：DictTypeItem（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：返回字典类型编码、名称、状态、备注与版本号。
#### API-RBAC-006-03 新增字典类型
- 接口项：IF-CONFIG-03；方法与路径：POST /v1/dict-types；operationId：createDictType
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictCode、dictName、enableStatus、remark；首次响应快照白名单：dictTypeId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：CreateDictTypeRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：DictTypeIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160001（409 字典类型编码已存在）、160008（400 状态取值非法）、160014（400 名称必填）
- 行为说明：校验编码全局唯一且不可修改、名称必填、状态取值合法；未指定状态默认启用；记录新增审计。
#### API-RBAC-006-04 编辑字典类型
- 接口项：IF-CONFIG-04；方法与路径：PUT /v1/dict-types/{dictTypeId}；operationId：updateDictType
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictTypeId(path)、dictCode、dictName、enableStatus、remark、version；首次响应快照白名单：dictTypeId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictTypeId|path|string（十进制数字标识）|是|字典类型标识|
- 请求体：UpdateDictTypeRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：DictTypeIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160002（400 字典类型编码不可修改）、160008（400 状态取值非法）、160014（400 名称必填）
- 行为说明：编码不可修改；更新名称、状态与备注；校验版本与状态取值；记录变更前后值审计。
#### API-RBAC-006-05 删除字典类型
- 接口项：IF-CONFIG-05；方法与路径：DELETE /v1/dict-types/{dictTypeId}；operationId：deleteDictType
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictTypeId(path)、version；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictTypeId|path|string（十进制数字标识）|是|字典类型标识|
|version|query|integer|是|乐观锁版本号，必须等于当前资源 version|
- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160007（409 存在字典项，不可删除）
- 行为说明：存在字典项拒绝删除（160007）；无字典项成功逻辑删除并记录删除操作审计。
#### API-RBAC-006-06 字典项列表查询
- 接口项：IF-CONFIG-06；方法与路径：GET /v1/dict-types/{dictTypeId}/items；operationId：listDictItems
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictTypeId|path|string（十进制数字标识）|是|字典类型标识|
|itemLabel|query|string|否|字典项标签包含筛选（应用层包含匹配）；最大长度 128；未传、空串或纯空白视同未传（不筛选）；超过 128 返回 HTTP 400 与 100001|
|itemValue|query|string|否|字典项值精确筛选；最大长度 100；未传、空串或纯空白视同未传（不筛选）；超过 100 返回 HTTP 400 与 100001|
|pageNum|query|integer|否|页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001|
|pageSize|query|integer|否|每页条数，默认 20，最大 200|
- 请求体：无
- 响应 data：DictItemPage（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：返回指定字典类型下全部状态字典项，按 displayOrder 升序、dictItemId 升序分页。支持 itemLabel（标签包含匹配，最大长度 128）与 itemValue（字典项值精确匹配，最大长度 100）可选筛选，空串或纯空白视同未传，参数同时传入按 AND 组合，均未传时保持全量分页；超过最大长度返回 HTTP 400 与 100001；响应 total 为命中筛选条件的字典项总数（在筛选后、分页前统计）；字典类型不存在返回 404/100004；pageNum/pageSize 默认 1/20、最大 200，偏移量 (pageNum-1)*pageSize 超过 10000 返回 HTTP 400 与 100001。
#### API-RBAC-006-07 新增字典项
- 接口项：IF-CONFIG-07；方法与路径：POST /v1/dict-types/{dictTypeId}/items；operationId：createDictItem
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictTypeId(path)、itemValue、itemLabel、displayOrder、enableStatus；首次响应快照白名单：dictItemId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictTypeId|path|string（十进制数字标识）|是|字典类型标识|
- 请求体：CreateDictItemRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：DictItemIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160003（409 字典项值已存在）、160004（400 字典项值必填）、160005（400 标签必填）、160006（400 显示顺序必须为正整数）、160008（400 状态取值非法）
- 行为说明：同类型下字典项值唯一、值与标签必填、显示顺序正整数、状态合法（缺省启用）；记录新增审计。
#### API-RBAC-006-08 编辑字典项
- 接口项：IF-CONFIG-08；方法与路径：PUT /v1/dict-items/{dictItemId}；operationId：updateDictItem
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictItemId(path)、itemValue、itemLabel、displayOrder、enableStatus、version；首次响应快照白名单：dictItemId、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictItemId|path|string（十进制数字标识）|是|字典项标识|
- 请求体：UpdateDictItemRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：DictItemIdVersion（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、160003（409 字典项值已存在）、160004（400 字典项值必填）、160005（400 标签必填）、160006（400 显示顺序必须为正整数）、160008（400 状态取值非法）
- 行为说明：更新字典项值、标签、显示顺序与状态；校验同类型值唯一、必填与正整数；记录变更前后值审计。
#### API-RBAC-006-09 删除字典项
- 接口项：IF-CONFIG-09；方法与路径：DELETE /v1/dict-items/{dictItemId}；operationId：deleteDictItem
- 幂等：必须提供 Idempotency-Key 与查询参数 version；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：dictItemId(path)、version；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictItemId|path|string（十进制数字标识）|是|字典项标识|
|version|query|integer|是|乐观锁版本号，必须等于当前资源 version|
- 请求体：无
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100004（404 资源不存在）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：逻辑删除字典项并记录删除前值审计。
#### API-RBAC-006-10 按字典类型编码获取启用字典项
- 接口项：IF-CONFIG-10；方法与路径：GET /v1/dictionaries/{dictTypeCode}/items；operationId：getEnabledDictItems
- 幂等：GET 查询接口不要求幂等键
- 请求参数：
|参数|位置|类型|必填|说明|
|---|---|---|---|---|
|dictTypeCode|path|string|是|字典类型编码|
|pageNum|query|integer|否|页码，从 1 开始，默认 1；(pageNum-1)*pageSize 偏移量不得超过 10000，超限返回 HTTP 400 与 100001|
|pageSize|query|integer|否|每页条数，默认 20，最大 200|
- 请求体：无
- 响应 data：EnabledDictItemPage（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：仅返回启用字典类型下的启用字典项，按 displayOrder 升序、dictItemId 升序分页；字典类型停用或不存在时返回 total=0 与空列表；供管理端与业务项目使用。
#### DictTypeItem
字典类型项
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|dictTypeId|string|否|是|字典类型标识|
|dictCode|string|否|是|字典类型编码，全局唯一且创建后不可修改|
|dictName|string|否|是|字典类型名称|
|enableStatus|string(ENABLED/DISABLED)|否|是|状态|
|remark|string|否|是|备注|
|version|integer|否|是|乐观锁版本号|
#### DictTypePage
字典类型分页响应
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|total|integer|否|是|匹配字典类型总数|
|list|array<DictTypeItem>|否|是|当前页字典类型列表，无数据为空数组|
#### CreateDictTypeRequest
新增字典类型请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|dictCode|string|否|是|字典类型编码，全局唯一且创建后不可修改|
|dictName|string|否|是|字典类型名称，必填；空白返回 160014|
|enableStatus|string|否|否|状态：ENABLED 或 DISABLED；缺省为 ENABLED；非法值由业务校验返回 160008|
|remark|string|否|否|备注|
#### UpdateDictTypeRequest
编辑字典类型请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|dictCode|string|否|否|只读字段：传入值且与当前编码不一致时返回 160002；相同值忽略|
|dictName|string|否|是|字典类型名称，必填；空白返回 160014|
|enableStatus|string|否|是|状态：ENABLED 或 DISABLED；非法值由业务校验返回 160008|
|remark|string|否|否|备注|
|version|integer|否|是|乐观锁版本号，必须等于当前字典类型 version|
#### DictTypeIdVersion
字典类型新增/编辑结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|dictTypeId|string|否|是|字典类型标识|
|version|integer|否|是|更新后的乐观锁版本号|
#### DictItemItem
字典项
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|dictItemId|string|否|是|字典项标识|
|dictTypeId|string|否|是|所属字典类型标识|
|itemValue|string|否|是|字典项值|
|itemLabel|string|否|是|字典项标签|
|displayOrder|integer|否|是|显示顺序，正整数|
|enableStatus|string(ENABLED/DISABLED)|否|是|状态|
|version|integer|否|是|乐观锁版本号|
#### DictItemPage
字典项分页响应（含全部状态）
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|total|integer|否|是|命中筛选条件的字典项总数（未传筛选参数时为该字典类型下全部状态字典项总数）|
|list|array<DictItemItem>|否|是|按 displayOrder 升序、dictItemId 升序排列的字典项列表，无数据为空数组|
#### CreateDictItemRequest
新增字典项请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|itemValue|string|否|是|字典项值，同一字典类型下唯一且必填；空白返回 160004|
|itemLabel|string|否|是|字典项标签，必填；空白返回 160005|
|displayOrder|integer|否|是|显示顺序，正整数；0 或负数由业务校验返回 160006|
|enableStatus|string|否|否|状态：ENABLED 或 DISABLED；缺省为 ENABLED；非法值由业务校验返回 160008|
#### UpdateDictItemRequest
编辑字典项请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|itemValue|string|否|是|字典项值，同一字典类型下唯一且必填；空白返回 160004|
|itemLabel|string|否|是|字典项标签，必填；空白返回 160005|
|displayOrder|integer|否|是|显示顺序，正整数；0 或负数由业务校验返回 160006|
|enableStatus|string|否|是|状态：ENABLED 或 DISABLED；非法值由业务校验返回 160008|
|version|integer|否|是|乐观锁版本号，必须等于当前字典项 version|
#### DictItemIdVersion
字典项新增/编辑结果
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|dictItemId|string|否|是|字典项标识|
|version|integer|否|是|更新后的乐观锁版本号|
#### EnabledDictItem
启用字典项
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|itemValue|string|否|是|字典项值|
|itemLabel|string|否|是|字典项标签|
|displayOrder|integer|否|是|显示顺序|
#### EnabledDictItemPage
按字典类型编码读取启用字典项响应
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|total|integer|否|是|启用字典项总数|
|list|array<EnabledDictItem>|否|是|启用字典项列表；类型停用或不存在时为空数组|
<!-- ctx:end -->
<!-- ctx:DB-RBAC-001 -->
## 2. 表清单
全部 17 张表均为首版新增业务表；每张表仅由所属模块读写，无数据库外键与级联。DDL 中的表/字段注释与 §3、§4 保持一致。数据库 riccon_rbac 另由 Flyway 迁移工具创建 1 张迁移元数据表 flyway_schema_history（非业务表，结构由 Flyway 管理，不纳入本表清单与 17 张业务表 DDL；权限与回滚见 §8、§9）。
|表名|用途|
|---|---|
|config_dict_type|MOD-CONFIG；字典类型（内部）|
|config_dict_item|MOD-CONFIG；字典项（内部）|
|config_param|MOD-CONFIG；系统参数配置（内部）|
### config_dict_type 表结构
```sql
CREATE TABLE config_dict_type (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  dict_code VARCHAR(64) NOT NULL COMMENT '字典类型编码，未删除记录全局唯一，创建后不可修改',
  dict_name VARCHAR(128) NOT NULL COMMENT '字典类型名称',
  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用，2 停用',
  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_dict_type_dict_code_delete_token (dict_code, delete_token),
  KEY idx_config_dict_type_create_time_id (create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='字典类型（MOD-CONFIG，内部）';
```
### config_dict_item 表结构
```sql
CREATE TABLE config_dict_item (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  dict_type_id BIGINT UNSIGNED NOT NULL COMMENT '字典类型标识，逻辑关联 config_dict_type.id',
  item_value VARCHAR(100) NOT NULL COMMENT '字典项值，同一字典类型下未删除记录唯一',
  item_label VARCHAR(128) NOT NULL COMMENT '字典项标签',
  display_order INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '显示顺序，正整数',
  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用，2 停用',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_dict_item_dict_type_id_item_value_delete_token (dict_type_id, item_value, delete_token),
  KEY idx_config_dict_item_dict_type_id_display_order_id (dict_type_id, display_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='字典项（MOD-CONFIG，内部）';
```
### config_param 表结构
```sql
CREATE TABLE config_param (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  param_code VARCHAR(100) NOT NULL COMMENT '参数编码，未删除记录全局唯一，创建后不可修改',
  param_name VARCHAR(128) NOT NULL COMMENT '参数名称',
  param_value VARCHAR(2000) NOT NULL COMMENT '参数值，必填，业务按参数编码读取',
  enable_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用，2 停用',
  remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  is_deleted TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0 未删除，1 已删除',
  delete_token BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '删除令牌：未删除为 0，删除时写入本行主键 id',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_param_param_code_delete_token (param_code, delete_token),
  KEY idx_config_param_create_time_id (create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='系统参数配置（MOD-CONFIG，内部）';
```
## 3. 字段定义
### 3.1 全部表字段定义
|表|字段|类型|可空|默认值|说明|
|---|---|---|---|---|---|
|config_dict_type|id|BIGINT UNSIGNED|否|无|主键|
|config_dict_type|dict_code|VARCHAR(64)|否|无|字典类型编码，未删除记录全局唯一，创建后不可修改|
|config_dict_type|dict_name|VARCHAR(128)|否|无|字典类型名称|
|config_dict_type|enable_status|TINYINT UNSIGNED|否|1|状态：1 启用，2 停用|
|config_dict_type|remark|VARCHAR(500)|否|空串|备注|
|config_dict_type|version|INT UNSIGNED|否|0|乐观锁版本号|
|config_dict_type|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|config_dict_type|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|config_dict_type|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|config_dict_type|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|config_dict_item|id|BIGINT UNSIGNED|否|无|主键|
|config_dict_item|dict_type_id|BIGINT UNSIGNED|否|无|字典类型标识，逻辑关联 config_dict_type.id|
|config_dict_item|item_value|VARCHAR(100)|否|无|字典项值，同一字典类型下未删除记录唯一|
|config_dict_item|item_label|VARCHAR(128)|否|无|字典项标签|
|config_dict_item|display_order|INT UNSIGNED|否|1|显示顺序，正整数|
|config_dict_item|enable_status|TINYINT UNSIGNED|否|1|状态：1 启用，2 停用|
|config_dict_item|version|INT UNSIGNED|否|0|乐观锁版本号|
|config_dict_item|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|config_dict_item|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|config_dict_item|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|config_dict_item|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|config_param|id|BIGINT UNSIGNED|否|无|主键|
|config_param|param_code|VARCHAR(100)|否|无|参数编码，未删除记录全局唯一，创建后不可修改|
|config_param|param_name|VARCHAR(128)|否|无|参数名称|
|config_param|param_value|VARCHAR(2000)|否|无|参数值，必填，业务按参数编码读取|
|config_param|enable_status|TINYINT UNSIGNED|否|1|状态：1 启用，2 停用|
|config_param|remark|VARCHAR(500)|否|空串|备注|
|config_param|version|INT UNSIGNED|否|0|乐观锁版本号|
|config_param|is_deleted|TINYINT UNSIGNED|否|0|逻辑删除标志：0 未删除，1 已删除|
|config_param|delete_token|BIGINT UNSIGNED|否|0|删除令牌：未删除为 0，删除时写入本行主键 id|
|config_param|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|config_param|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
## 4. 索引设计
全库索引名遵循 uk_字段名、idx_字段名 命名（含表名与字段顺序），索引名长度均不超过 64 个字符；主键约束统一为 PRIMARY KEY (id)，两张审计日志分区表为 PRIMARY KEY (id, operate_time)。每表二级索引不超过 5 个；唯一索引均基于业务唯一键（逻辑删除表包含 delete_token），无 is_deleted 唯一索引；引用其他表标识的字段均有索引覆盖；未在区分度低的单列上建立索引。所有被索引的字符串列长度均不超过 100 字符（permission_code、item_value、param_code、interface_code、idempotency_key 为 VARCHAR(100)，其余索引字符串列更短），满足《MySQL 数据库设计规范》6.3 对超过 100 字符字段使用前缀索引的前置条件不成立，故使用完整列索引保持唯一性语义。
### 4.1 索引清单
|索引名|表|字段|类型|
|---|---|---|---|
|uk_config_dict_type_dict_code_delete_token|config_dict_type|dict_code, delete_token|唯一索引|
|idx_config_dict_type_create_time_id|config_dict_type|create_time, id|普通索引|
|uk_config_dict_item_dict_type_id_item_value_delete_token|config_dict_item|dict_type_id, item_value, delete_token|唯一索引|
|idx_config_dict_item_dict_type_id_display_order_id|config_dict_item|dict_type_id, display_order, id|普通索引|
|uk_config_param_param_code_delete_token|config_param|param_code, delete_token|唯一索引|
|idx_config_param_create_time_id|config_param|create_time, id|普通索引|
### 4.2 核心查询与索引对应
所有 SQL 均使用参数绑定（? 占位），禁止拼接外部输入、禁止 SELECT *、单条 SQL 关联表不超过 3 张、IN 元素不超过 1,000 个、批量插入/更新单批不超过 500 条；**列表与分页接口**返回多行查询单页不超过 200 条；菜单树/部门树按 §1.2 的 8.5 边界说明全量加载≤5,000/≤2,000 低增长节点在内存构树，不按列表分页。禁止在索引列使用左/全模糊 LIKE 或函数。筛选语义统一：用户列表 login_account/real_name 与字典项列表 item_label 按包含关系筛选，且由应用层执行包含匹配（SQL 不在任何列使用 LIKE/函数，不登记 8.6 偏离）；字典项列表 item_value 按精确等值筛选；数据范围由应用层按 IF-ROLE-10/IF-ROLE-11 合并后转换为可索引条件：全部/部门集合走可选 dept_id IN，仅本人（data_scope_type=4）走主键 id = ?，空范围（无启用角色）不发起查询直接返回空分页与 total=0。无账号/姓名包含筛选时使用数据库侧确定性分页 WHERE is_deleted = 0 [AND enable_status = ?] [AND id = ? 或 dept_id IN ...] ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?（pageSize≤200，total 用同条件 COUNT(*)；部门集合≤1,000 单查询，>1,000 时按每批≤1,000 拆为互斥分支的 UNION ALL 派生表，外层统一 ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ? 并用外层 SELECT COUNT(*)）；有账号/姓名包含筛选时 SQL 仅含 is_deleted = 0、可选 enable_status、仅本人 id = ?、部门≤1,000 时的 dept_id IN（部门>1,000 时不构造超限 IN，部门归属在应用层过滤）及键集条件 (create_time, id) < (?, ?)，按 ORDER BY create_time DESC, id DESC LIMIT 200 全局分批读取，应用层做包含匹配（账号/姓名同时传入时按 AND 组合）、统计 total 并截取请求页；正常规模按 TD §6.2 用户≤10,000（约 50 批×200），**超过 10,000 时继续按每批≤200 键集读取直至候选耗尽并输出 WARN/触发容量告警，禁止静默截断或固定 50 批截断**；每批 SQL 返回≤200 行、不一次性读取全表。角色、菜单、部门、字典类型、参数列表的 name/code/status 等字段按精确等值，字典项列表按 DQ-18（item_value 精确等值、item_label 应用层包含匹配），用户状态等值；审计日志操作人按 operator_account 精确等值（不按 operator_id 筛选），登录日志账号按 login_account 精确等值，来源地址精确等值，模块类型/操作类型/结果状态/事件类型按枚举编码等值，时间范围为 operate_time 区间；审计查询 total 采用 §6.2 封顶计数口径。下表为设计期静态核对结果；峰值数据量的单分区 EXPLAIN 抽样、多分区默认查询、用户列表应用层包含筛选分批路径、封顶 total 与 50 并发压测阶段见 §6.3。
|编号|场景与接口项|过滤条件|排序/分页|预期使用索引|设计核对|
|---|---|---|---|---|---|
|DQ-11|字典类型管理列表与详情|config_dict_type WHERE is_deleted = 0 [AND dict_name = ?] [AND dict_code = ?] [AND enable_status = ?]（名称/编码/状态按精确等值筛选）；详情 WHERE id = ? AND is_deleted = 0|ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?（pageSize≤200，total 用同条件 COUNT(*)）|uk_config_dict_type_dict_code_delete_token、idx_config_dict_type_create_time_id|字典类型 ≤1,000 低增长配置表；明确排序与分页消除顺序不稳定与跨页重复/遗漏|
|DQ-18|字典项管理列表|筛选语义：不传 itemLabel/itemValue 或空串/纯空白时视为未传；itemValue 精确等值；itemLabel 应用层包含匹配（SQL 不在任何列使用 LIKE/函数）；两参数同时传入按 AND 组合；不加 enable_status 过滤，返回全部状态供维护。①无 itemLabel 包含筛选：config_dict_item WHERE is_deleted = 0 AND dict_type_id = ? [AND item_value = ?]，total 用同条件 COUNT(*)；②有 itemLabel 包含筛选：SQL 仅按 is_deleted = 0 AND dict_type_id = ? [AND item_value = ?] 与键集 (display_order, id) > (?, ?) 读取，应用层对 item_label 做包含匹配、统计 total 并截取请求页（同时传入 itemValue 时在 SQL 侧精确过滤，与 itemLabel 按 AND 组合）|无 itemLabel：ORDER BY display_order ASC, id ASC LIMIT ? OFFSET ?（pageSize≤200，offset≤10,000，total 用同条件 COUNT(*)）；有 itemLabel：内部键集 ORDER BY display_order ASC, id ASC LIMIT 200 分批（非外部 API 游标）|无 itemLabel：idx_config_dict_item_dict_type_id_display_order_id（排序分页）、uk_config_dict_item_dict_type_id_item_value_delete_token（item_value 精确等值）；有 itemLabel：idx_config_dict_item_dict_type_id_display_order_id（类型过滤、显示顺序+主键唯一排序与键集）|每批 SQL 返回≤200 行，不一次性读全表；字典项容量上限 20,000（约 100 批×200），超过时继续键集分批至耗尽并 WARN/容量告警，禁止静默截断；与管理端全部状态查询一致；itemValue 长度上限 100、itemLabel 长度上限 128，空串/纯空白视同未传，超长由 API 层 100001 拒绝；G3 验证 20,000 边界与 50 并发执行计划/P95/失败率|
|DQ-19|按字典类型编码读取启用字典项|先查 config_dict_type WHERE dict_code = ? AND is_deleted = 0 AND enable_status = 1，未命中返回空列表；命中后 config_dict_item WHERE is_deleted = 0 AND dict_type_id = ? AND enable_status = 1|ORDER BY display_order ASC, id ASC LIMIT ? OFFSET ?（pageSize≤200）|uk_config_dict_type_dict_code_delete_token、idx_config_dict_item_dict_type_id_display_order_id|仅返回启用类型下启用项；管理列表与业务读取 SQL 分离；索引覆盖排序；停用类型/不存在类型返回空列表|
|DQ-12|参数列表分页|config_param WHERE is_deleted = 0 [AND param_name = ?] [AND param_code = ?] [AND enable_status = ?]（精确等值筛选）|ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?（pageSize≤200，total 用同条件 COUNT(*)）|uk_config_param_param_code_delete_token、idx_config_param_create_time_id|参数 ≤2,000 低增长配置表；补充唯一确定排序与匹配索引满足规范 6.5/6.1|
|DQ-20|参数详情与按编码读取|config_param WHERE id = ? AND is_deleted = 0；按编码 WHERE param_code = ? AND is_deleted = 0（返回停用状态或未找到，不返回值）|单行|主键、uk_config_param_param_code_delete_token|读取不缓存，状态变更即时反映；停用参数不返回值、不存在返回未找到|
上述组合索引均为等值/范围查询路径而非低区分度单列索引，选择性、执行计划与多分区默认查询效果在 G3 以代表性数据与 EXPLAIN 复核，如不满足再按变更流程评估其他组合索引或调整索引清单。
## 5. 参照关系
全库不建立数据库外键与级联；下表参照关系均由应用层在事务或公开接口（TD §7）中校验并维护，禁止跨模块直接表访问（TD §4.2、§4.3）。
|来源表.字段|目标表.字段|关系|删除/变更联动|完整性保障方式|
|---|---|---|---|---|
|config_dict_item.dict_type_id|config_dict_type.id|N 对 1|字典类型存在字典项时拒绝删除；删除字典项为逻辑删除并审计|MOD-CONFIG 独占读写；唯一键 (dict_type_id, item_value, delete_token)|
|config_param.param_code|无跨表引用|独立配置|逻辑删除；按编码读取启用值或返回未找到|MOD-CONFIG 独占读写；唯一键 (param_code, delete_token)|
## 8. 变更与回滚
### 8.1 变更触发条件与执行方式
- 触发条件：首版基线初始化（V1 基线迁移脚本由 Flyway 版本化迁移管理，发布流水线在应用启动前执行）；任何表结构、字段、索引、分区或权限变更；测试/预发环境迁移失败、发布冒烟失败、核心流程异常、数据错误、初始化数据异常或核心接口错误率超过日常水平 2 倍且持续 5 分钟。
- 迁移规范：脚本纳入版本管理并按顺序编号，已执行脚本不得修改，修正以新脚本追加；建库前置由迁移账号在发布流水线执行显式建库语句 CREATE DATABASE IF NOT EXISTS riccon_rbac DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs;（禁止继承服务器默认排序规则）；首版基线迁移按 §6.3 使用 Flyway Java 迁移按部署当月动态生成审计分区（禁止使用静态过期分区基线），发布前在测试环境演练并校验当前月已覆盖（按上界覆盖口径）、单表在线分区总数≤10（两表合计≤20），检查下一月已覆盖与剩余缓冲分区数并将剩余缓冲<2 或下一月未覆盖触发 P1 告警与应急流程；riccon_rbac_migrator 按 §9.1/§9.4 默认锁定、仅发布单窗口临时解锁授权并到期自动 KILL/REVOKE/ACCOUNT LOCK 与留存授权回收记录；Flyway 迁移元数据表 riccon_rbac.flyway_schema_history 由迁移账号在发布流水线创建并维护，属迁移元数据而非业务表，应用账号仅 SELECT 只读用于启动时校验迁移版本、不自动建表/改表；应用账号与迁移账号分离；执行前完成全量备份或确认可恢复备份，评估受影响行数与锁表时间，预计锁表超过 1 秒或数据超过 500 万行时使用在线变更方式；生产变更须独立评审并留存执行、核对记录（《MySQL 数据库设计规范》第 9、10.3 章）。
- 发布顺序：发布前配置快照与 MySQL 全量备份及恢复校验 → 启动 MySQL → 发布流水线执行 Flyway 迁移（创建/更新 flyway_schema_history 并按部署月动态生成审计分区后执行基线迁移）并核对 17 张业务表、1 张迁移元数据表、权限初始化以及按上界覆盖口径当前月已覆盖（未覆盖则阻断）与单表在线分区总数≤10（两表合计≤20）；下一月已覆盖与剩余缓冲分区数≥1 纳入发布前检查与 P1 告警，未覆盖/不足时先按 §6.3 应急流程补齐再发布 → 启动 Redis → 部署后端（启动校验迁移版本与当前月分区自检，执行 IF-USER-09 幂等初始化，校验根部门/内置角色/初始账号及凭证）→ 部署管理端 → 发布后冒烟；失败即停止后续步骤（TD §12）。
### 8.2 回滚步骤与数据恢复
1. 触发回滚后停止发布流水线与流量接入，按发布前配置快照恢复环境变量、密钥版本引用、HTTPS 证书与连接池/线程池配置并逐项核对生效值；本项目无特性开关，不涉及开关恢复。
3. 若为首次发布失败且确认无需保留本次业务数据，可使用与迁移脚本同版本管理的回滚脚本（由迁移账号执行）在维护窗口删除本 DB 的 17 张业务表及 Flyway 迁移元数据表（无外键，按模块分组逆序执行 DROP TABLE IF EXISTS：audit_operation_log、audit_login_log、platform_idempotency_record、role_data_scope_dept、role_menu、role_info、menu_node、dept_node、user_role、user_account、user_init_marker、auth_credential、auth_session、auth_security_policy、config_dict_item、config_dict_type、config_param，最后删除 flyway_schema_history）；执行前必须已完成备份并确认不影响其他库；禁止在生产保留业务数据时直接执行删除。
5. 若存在上一构建版本则重新部署上一版本并重新执行初始化校验与验收冒烟；回滚过程与结果写入发布记录，记录操作者、时间、命令、备份位置、恢复结果与剩余风险。归档清理不可逆，执行前必须完成归档文件校验与备份，归档失败不执行清理。
<!-- ctx:end -->
<!-- ctx:UIUX-RBAC-001 -->
## 1. 信息架构
### 1.2 导航结构与访问控制
- 一级导航共 7 项、最多 2 级：用户管理、角色管理、菜单管理、部门管理、认证与会话（在线会话、安全策略）、系统配置（字典管理、参数管理）、审计日志（页内「操作审计 / 登录日志」双标签）。审计日志两个标签共用页面访问权限 sys:audit:query，因此合并为一个一级导航与一个页面（Q-UIUX-06）。
- 导航树由当前用户可见菜单与按钮树接口（API-RBAC-003-13 menus）生成：只显示生效节点及其生效祖先目录；无可见后代且自身无权限的空目录不显示；菜单与按钮同级按 displayOrder 升序、createTime 升序、menuId 升序。按钮显示由当前用户权限集合（API-RBAC-003-09 permissionCodes）与路由守卫控制，服务端权限校验与数据范围判定始终是最终边界。
- 当前位置同时用侧边栏高亮（左侧 --ric-nav-indicator-width 指示条 + 浅底 + 字重 + aria-current="page"）与顶栏面包屑「Riccon RBAC / 一级项 / 当前页面」标识；点击叶子菜单后焦点移动到页面 H1。
- 权限实时生效：角色停用、权限项取消、菜单停用、用户角色变更后无需重新登录；下一次接口返回 100003 或导航请求返回后，前端重新加载权限集合与可见菜单并更新导航与按钮显示（不缓存授权结果）。
- 顶栏包含当前位置面包屑、用户菜单（修改密码、退出登录）；首版仅亮色主题，不提供主题切换（Q-UIUX-07）。
## 2. 交互稿
### 2.1 全局交互规则
- **页面结构与主操作**：每页有且只有一个 H1 与一个主要操作按钮（位于页头右侧；无权限时主操作隐藏，此时页面无主按钮）；每页顶部先说明页面目的，再展示与当前任务直接相关的信息和操作；危险操作使用危险色且不与主操作相邻；行内操作使用文字按钮并始终可见，不依赖悬停出现。
- **反馈时限**：任何操作触发后 100 毫秒内出现可见状态变化（按下、聚焦、选中、加载指示）；预计超过 1 秒的异步动作显示加载指示并禁用重复触发；预计超过 3 秒的动作（导出 CSV、超大列表加载）显示进度或说明文字；成功结果使用 4 秒自动消失的轻提示（role="status"）并同步界面变化；失败与需要用户处理的信息使用页内或弹窗内的持久提示（role="alert"），说明发生了什么与下一步动作，不自动消失。加载期间禁止重复触发并保留用户输入。
- **表单规则**：标签统一置于字段上方并始终可见，必填字段使用星号标记（aria-hidden="true"）并设置 required / aria-required="true"；失焦执行单字段校验，提交执行全量校验；错误显示在对应字段旁并说明修正方法，同时在错误摘要中汇总；提交失败保留全部输入并将焦点移至错误摘要；离开有未保存修改的抽屉、页面或切换角色抽屉标签前弹出确认框「放弃未保存的修改？」（默认焦点「继续编辑」）；密码字段使用 type="password" 与正确的 autocomplete，允许密码管理器与粘贴，禁止回显到提示、URL、日志或浏览器存储。
- **防重复提交、幂等与并发**：所有写操作提交期间按钮禁用并带加载指示与 aria-busy="true"，提交中不可通过 Esc 或遮罩关闭弹窗；非豁免写接口携带请求头 Idempotency-Key（8 至 64 字符），每次用户新提交生成新键（如随机 UUID 或等长随机串），仅网络失败重试同一请求体时复用原键，成功后清理；前端不得将幂等键展示在界面或写入 URL。若响应头 Idempotent-Replay: true，视为重放响应而非本次新操作生效：普通写操作提示「该请求已处理（重放响应），未重复执行操作。」并刷新数据；修改密码/重置密码/新增用户的重放提示「本次提交此前已处理，未再次执行该操作；密码类操作请以重新登录验证结果为准。」且不得宣称新密码已生效。编辑、状态、分配、数据范围与删除请求携带当前 version；409 且错误码 100005 统一按资源状态冲突处理：带 version 的表单/列表写操作提示「数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。」并提供「刷新数据」按钮（刷新后重新回填最新值）；无编辑输入的确认类操作（删除、停用等）去掉「你的输入已保留」并提示刷新列表确认最新状态；无 version 的写操作（新增表单、强制下线、修改密码等）按各页专用文案处理，其中新增表单提示「请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。」且不显示「刷新数据」按钮；409 且错误码 100006 时提示「请求参数与上次提交不一致，请关闭后重新操作。」；网络异常或超时提示「网络异常，未能完成请求。请检查网络后重试。」并提供重试。
- **分页与筛选**：列表数据量可能超过 20 条时均提供筛选或搜索（P07、P09 字典项因 CR-20261231-003 已支持服务端全量筛选）；筛选区显示已选条件标签（chips）、支持单个移除与「清除全部筛选」，并始终显示当前排序状态；普通列表默认每页 20 条，可选 10/20/50/100（均不超过最大值 200），切换筛选条件自动回到第 1 页；非审计列表偏移量 (pageNum-1)*pageSize 不得超过 10000，若请求页偏移将超过 10000，前端阻止提交并提示「分页偏移量超出上限，请缩小筛选范围或减少每页条数。」（若服务端仍返回 400 且错误码 100001，同样提示并保持当前页）。切换页码或每页条数时保留筛选条件。
- **时间与显示格式**：界面时间统一按 UTC+8 显示为 YYYY-MM-DD HH:mm:ss；提交接口时转换为带 +08:00 偏移的 ISO 8601 字符串；时间范围筛选的开始时间包含、结束时间不包含，界面在筛选区说明「开始时间（含）」「结束时间（不含）」；未指定时间范围时按接口口径查询当前全部在线日志分区，界面提示「未指定时间范围时查询当前全部在线日志分区；结束时间不包含在本查询内。」。
- **数据掩码与敏感信息**：用户姓名、登录账号与审计账号在列表与详情中默认脱敏：登录账号保留首字符与末字符、中间替换为 ***，长度不足 3 时全部显示 ***（如 z***n、ab 显示为 ***）；姓名保留首字符、其余替换为 *（如 张*）；审计操作审计 targetName 对象为用户时按姓名脱敏（如 张*），姓名为空时回退为账号脱敏；变更前后值与扩展信息由服务端脱敏后返回，前端只读展示不还原。完整信息/完整账号仅在用户主动点击具备权限的按钮后经授权接口获取，仅显示在弹窗/抽屉内且关闭即清除，不缓存、不写入本地存储、不进入日志或 Toast；查看动作自带审计提示。密码、验证码、令牌永远不以明文显示、不回显、不写入前端日志或持久存储。
- **确认对话框统一规则（Q-UIUX-08）**：删除用户/角色/菜单节点/部门/字典类型/字典项/参数、停用用户/角色/菜单节点/参数、重置用户密码、强制下线、导出 CSV、退出登录、放弃未保存修改均使用模态确认；标题包含操作对象名称，正文说明后果与是否可恢复；确认按钮使用动词（如「删除用户」「停用角色」「重置密码」「强制下线」「导出 CSV」「退出登录」），危险或不可逆操作使用危险色；取消按钮固定为「取消」（放弃未保存场景为「继续编辑」）；打开时默认焦点在取消/继续编辑按钮，Tab 在弹窗内循环，Esc 仅在非提交中可关闭，关闭后焦点返回触发元素；启用、保存、查询类操作不弹确认框，提交后给出加载与结果反馈。
### 2.2 核心业务流程
```mermaid
flowchart TD
  A["打开登录页 P01"] --> B["请求图形验证码"]
  B -->|失败| B1["页内错误条与重新加载按钮"]
  B --> C["输入登录账号、密码、图形验证码并勾选个人信息处理告知"]
  C --> D{"前端必填与告知勾选校验"}
  D -->|未通过| D1["字段旁错误与错误摘要，保留输入"]
  D -->|通过| E["提交登录，按钮加载并禁用"]
  E -->|110001| E1["提示验证码无效或已过期，清空验证码并刷新"]
  E -->|110002| E2["提示账号或密码错误，清空密码与验证码并刷新"]
  E -->|110003/110004| E3["提示账号已停用/账号已锁定剩余分钟，清空验证码并刷新（captchaId 已消耗）"]
  E -->|110005| E4["提示请求过于频繁，保留账号、密码、验证码输入与当前 captchaId（未消耗）"]
  E -->|成功且 passwordChangeRequired 或 passwordExpired| F["进入修改密码 P02 强制模式"]
  E -->|成功| G["加载当前用户权限集合与可见菜单"]
  G -->|无可见菜单| H["显示无权限页 P12"]
  G -->|有可见菜单| I["进入第一个可见叶子菜单"]
  F --> J["修改密码成功，恢复已授权功能并进入首个可见菜单或原目标页"]
```
```mermaid
flowchart TD
  A["P03 用户管理"] --> B["输入筛选项并查询，显示已选条件与排序说明"]
  A --> C["新增用户抽屉"]
  C --> D["失焦单字段校验与提交全量校验"]
  D -->|失败| D1["字段旁错误与错误摘要，保留输入"]
  D -->|通过| E["提交成功，关闭抽屉，轻提示并刷新列表"]
  A --> G["编辑用户抽屉：登录账号只读，状态只读并提交当前状态"]
  A --> H["停用用户确认框，默认焦点取消"]
  A --> I["重置密码弹窗：新密码与确认密码，成功提示会话失效与首次改密"]
  A --> J["删除用户确认框：说明个人信息清除与会话失效且不可恢复"]
  A --> K["查看完整信息：仅具备敏感数据查看权限时显示，成功显示完整信息与审计提示"]
```
```mermaid
flowchart TD
  A["P04 角色管理"] --> B["新增角色抽屉：基本信息、权限项、数据范围"]
  A --> C["配置已有角色抽屉：基本信息、权限项、数据范围三个标签独立保存"]
  C --> C1["权限项：仅生效菜单与按钮可勾选，目录不参与授权"]
  C --> C2["数据范围：全部、本部门及子部门、本部门、仅本人、自定义部门"]
  C2 --> C21["自定义部门至少选择一个部门，保存后对关联用户后续访问立即生效"]
  A --> D["停用角色确认框：关联用户无需重新登录即时失去该角色效果"]
  A --> E["删除角色：关联用户数大于 0 时禁用并说明；内置角色全部操作禁用"]
```
```mermaid
flowchart TD
  A["P11 审计日志"] --> B{"标签页"}
  B -->|操作审计| C["按时间范围、操作人、模块、操作类型、结果筛选"]
  B -->|登录日志| D["按账号、时间范围、来源地址、结果、事件类型筛选"]
  C --> E["列表倒序分页：浅翻页偏移不超过 10000，封顶或超限时使用 nextCursor 游标继续"]
  D --> E
  E --> F["详情抽屉只读展示；查看完整账号需敏感数据查看权限并留痕"]
  E --> G["导出 CSV 确认框：展示筛选摘要、完整账号与留痕说明"]
  G --> H["流式下载；失败保留筛选并提示失败原因与重试入口"]
```
### 2.3 逐页交互规则
#### P09 字典管理
- 页面结构：页头「字典管理」+ 说明 + 主按钮「新增字典类型」；类型筛选区：字典类型名称（dictName，精确匹配）、字典类型编码（dictCode，精确匹配）、状态（enableStatus）；已选 chips、排序「排序：创建时间降序」。主从结构：左侧字典类型列表（显示 dictName、dictCode 等宽辅助、状态徽标；当前选中项高亮带左侧指示条与 aria-current="true"；分页默认 20 条），右侧字典项面板（选中类型标题、dictCode、状态徽标；操作「编辑类型」「停用/启用类型」「删除类型」，以及次操作「新增字典项」；字典项筛选：标签 itemLabel（包含筛选，最大长度 128）、值 itemValue（精确筛选，最大长度 100），服务端全量筛选（API-RBAC-006 v1.1）；排序「排序：显示顺序升序」；表格列：标签 itemLabel、值 itemValue（等宽）、显示顺序 displayOrder、状态 enableStatus、操作（编辑、停用/启用、删除）；分页默认 20 条）。未选择类型时右侧显示「请从左侧选择字典类型，查看并维护字典项。」。
- 类型与字典项选中联动：点击类型后维护两个查询结果：①无筛选存在性查询，仅传 dictTypeId 与 pageSize=1（不传 itemLabel/itemValue），取返回的未筛选 total 并按类型缓存，用于判定该类型是否存在字典项；②界面字典项列表查询，携带当前标签/值筛选与分页，切换类型时清空字典项筛选并回到第 1 页。仅当无筛选 total=0 时启用「删除类型」；无筛选 total 大于 0 时禁用并说明「存在字典项，不可删除」（即使当前筛选条件无结果显示 total=0 也不得启用删除）；存在性查询未完成或失败时禁用「删除类型」并说明「正在确认字典项或字典项数量加载失败，请重试后再试」。新增或删除字典项成功后重新获取无筛选 total 并刷新当前列表与分页；删除时若因并发新增返回 160007，按服务端拒绝提示并刷新存在性计数。删除类型确认框标题「删除字典类型「{dictName}」？」，正文「删除后该类型将从列表移除，此操作不可撤销；存在字典项时不可删除。」确认「删除字典类型」，调用 API-RBAC-006-05（version 查询参数 + 幂等键）。
- 新增/编辑字典类型：新增抽屉字段：字典类型编码（必填，全局唯一，创建后不可修改）、字典类型名称（必填）、状态（仅新建可设，默认启用）、备注（选填）；提交 API-RBAC-006-03（dictCode、dictName、enableStatus、remark）；该新增操作无 version，100005 按 §5.5 ② 提示并保留输入，不显示「刷新数据」按钮。编辑抽屉：编码只读并提示「字典类型编码创建后不可修改」，名称、备注可编辑，状态只读并提示「状态变更请在列表通过停用或启用操作完成」；提交 API-RBAC-006-04 时携带当前 enableStatus（不变）与 version；编辑与启停类型等带 version 操作的 100005 按 §5.5 ① 处理（编辑保留输入并提供「刷新数据」；启停确认类提示刷新列表确认最新状态）。类型停用通过列表「停用类型」确认框（确认文案说明按编码读取将返回空列表）调用 API-RBAC-006-04 提交 dictCode（可省略）、dictName（当前值）、enableStatus=DISABLED、remark（当前值）、version；类型启用不弹确认框，点击「启用类型」后按钮加载并直接调用 API-RBAC-006-04 提交 enableStatus=ENABLED 与当前字段，成功提示按编码读取恢复。
- 字典项维护：新增字典项抽屉标题「新增字典项」并显示所属类型「所属类型：{dictName}（{dictCode}）」；字段：字典项标签（必填）、字典项值（必填，同类型下唯一）、显示顺序（正整数）、状态（仅新建可设，默认启用）；提交 API-RBAC-006-07（itemValue、itemLabel、displayOrder、enableStatus）；该新增操作无 version，100005 按 §5.5 ② 提示并保留输入，不显示「刷新数据」按钮。编辑抽屉：标签、值、显示顺序可编辑（API 支持更新值），状态只读并提交当前 enableStatus，调用 API-RBAC-006-08（itemValue、itemLabel、displayOrder、enableStatus、version）。字典项停用通过列表「停用」确认框调用 API-RBAC-006-08 提交当前值/标签/顺序与 enableStatus=DISABLED、version；字典项启用不弹确认框，点击「启用」后按钮加载并直接调用 API-RBAC-006-08 提交当前值/标签/顺序与 enableStatus=ENABLED、version，成功后刷新无筛选存在性计数（如涉及）与列表。删除字典项确认框标题「删除字典项「{itemLabel}」？」，正文「删除后按该字典项值读取时将不再返回此项，此操作不可撤销。」确认「删除字典项」，调用 API-RBAC-006-09（version 查询参数 + 幂等键），成功后刷新无筛选存在性计数与当前列表分页。编辑、启停与删除等带 version 操作返回 100005 时按 §5.5 ① 处理（编辑保留输入并提供「刷新数据」；启停/删除确认类提示刷新列表确认最新状态）。
- 错误映射：160001 字典类型编码已存在、160002 字典类型编码不可修改、160003 字典项值已存在、160004 字典项值必填、160005 标签必填、160006 显示顺序必须为正整数、160007 存在字典项不可删除、160008 状态取值非法、160014 名称必填；按对应字段或页内提示展示并保留输入。100005 按操作类型分别适用 §5.5 场景①（编辑、启停、删除）与场景②（新增字典类型/字典项）。
### 2.4 字段与契约映射表
下表列出界面字段与上游 camelCase 契约字段的对应关系；接口来源以 API 编号登记，不列 HTTP 路径或数据库结构。显示时按 §2.1 与 §5.6 的脱敏、时间与枚举规则处理。
|范围|界面字段/位置|契约字段（camelCase）|类型、枚举或格式|接口来源（API 编号）|说明|
|---|---|---|---|---|---|
|公共请求|分页参数|pageNum、pageSize|integer；pageNum 默认 1 从 1 开始；pageSize 默认 20、最大 200|API-RBAC-001-04、002-01、003-01、006-01/06/11、007-01/02|非审计列表偏移量 (pageNum-1)*pageSize 不超过 10000；审计查询另支持 cursor、nextCursor|
|公共请求|令牌与追踪|Authorization: Bearer 请求头、Idempotency-Key 请求头、可选 X-Trace-Id|令牌仅内存持有；Idempotency-Key 8 至 64 字符，非豁免写接口必填|全部接口|不将令牌或幂等键拼入 URL 或请求体；响应 traceId 仅用于排障展示，不展示给用户为主信息|
|公共响应|统一响应信封|code、message、data、traceId|code integer，成功 0，失败为六位错误码；message string；data object 或 null；traceId string|全部接口|失败时 data 为 null；界面按 code 映射文案，message 用于服务端细化原因展示|
|P09 字典类型|列表筛选与项|dictName、dictCode、enableStatus、dictTypeId、dictName、dictCode、remark、version|dictName/dictCode 精确；dictCode 全局唯一不可改；enableStatus 枚举|API-RBAC-006-01、006-02、006-03、006-04、006-05|更新/删除携带 version；删除响应 data 为 null；160007 表示存在字典项|
|P09 字典项|筛选与项字段|itemLabel（≤128 包含）、itemValue（≤100 精确）、dictItemId、dictTypeId、itemValue、itemLabel、displayOrder、enableStatus、version、total|标签包含、值精确；排序 displayOrder 升序、dictItemId 升序；空串视同未传|API-RBAC-006-06 至 006-09|新增请求 itemValue/itemLabel/displayOrder/enableStatus；编辑含 version；删除携带 version 查询参数|
|全局枚举映射|界面状态、类型与范围标签|ENABLED/DISABLED；DIRECTORY/MENU/BUTTON；ALL/DEPT_AND_CHILDREN/DEPT/SELF/CUSTOM；SUCCESS/FAILURE；AUTH/USER/ROLE/MENU/DEPT/CONFIG/AUDIT；CREATE/UPDATE/DELETE/ENABLE/DISABLE/ASSIGN_PERMISSION/UPDATE_DATA_SCOPE/RESET_PASSWORD/UPDATE_SECURITY_POLICY/FORCE_LOGOUT/CHANGE_PASSWORD/VIEW_FULL_INFO/EXPORT；LOGIN_SUCCESS/LOGIN_FAILURE/LOGOUT/FORCE_LOGOUT；OPERATION_LOG/LOGIN_LOG；USER/ROLE/MENU/DEPT/DICT_TYPE/DICT_ITEM/PARAM/SECURITY_POLICY/AUDIT_LOG/SESSION|枚举值为大写字符串编码，界面仅显示中文标签并保留原值用于请求与筛选|各模块 API|具体中文标签见 §5.6；界面不向用户展示枚举英文原值|
## 3. 视觉稿
### 3.1 视觉方向
采用 Data-Dense Dashboard 与 Swiss 克制的管理后台视觉方向：浅灰画布、白色内容表面、深色窄侧栏、清晰的网格与对齐，以字号、字重、边框与留白表达层级；不使用渐变背景、玻璃拟态、装饰性插画、营销式 Hero、超大圆角、重阴影、emoji 图标或无意义动效。首版仅亮色主题，不支持暗色主题与主题切换；无位图、无插画、无海报（Q-UIUX-07）。视觉稿以本规范 §3 的令牌化样式规则、§3.6 低保真结构与 §4 标注/状态表共同交付，不产出 Figma/Sketch 源文件或海报插画；可交互原型参考目录不属于受管交付物。
### 3.2 布局与断点
|断点|宽度范围|布局规则|导航与操作可达性|防溢出策略|
|---|---|---|---|---|
|桌面端|大于等于 --ric-breakpoint-desktop|左侧固定 --ric-layout-sidebar-width 侧栏 + 顶部 --ric-layout-header-height 顶栏；主内容区最大宽 --ric-layout-content-max、左右内边距 --ric-space-24；筛选区多列排布；表格展示完整列；抽屉宽 --ric-layout-drawer-width（角色配置等宽抽屉 --ric-layout-drawer-wide）；模态框宽 --ric-layout-dialog-width 居中|全部操作可见；主操作固定页头右侧；行内操作文字按钮高 --ric-control-height-sm，可点击区不小于 --ric-hit-target-min 见方；危险操作在操作列右侧并用间距隔离|表格内容自动换行，长文本 overflow-wrap 换行不撑破布局；抽屉/弹窗内容区独立滚动，底部按钮固定且保留内边距|
|平板端|--ric-breakpoint-tablet 至 --ric-breakpoint-desktop 以下（不含桌面端下界）|侧栏收为抽屉式（带遮罩），内容区边距 --ric-space-16；筛选字段 2 列网格；表格隐藏次要列并在首列副行或详情抽屉展示；字典主从在小于 --ric-breakpoint-split 时上下堆叠，大于等于 --ric-breakpoint-split 左右排布（左栏 --ric-layout-dict-list-width-compact）；安全策略表单 2 列；抽屉宽不超过视口宽或 --ric-layout-drawer-wide|顶栏显示菜单按钮；主操作保持在页头右侧；操作列按钮可换行；控件高度不小于 --ric-control-height（触控设备不小于 --ric-touch-min）|表头不换行，正文可换行；隐藏列信息可在副行/详情查看；无页面级横向滚动|
|移动端|小于 --ric-breakpoint-tablet|侧栏为 off-canvas 抽屉（宽取 --ric-layout-mobile-nav-width 与 --ric-layout-dict-list-width-compact 的较小值）；内容区边距 --ric-space-12；筛选字段单列全宽；表格转卡片列表（每行一张卡，字段为标签+值）；字典主从上下堆叠；安全策略单列；抽屉/弹窗全屏或近全屏（宽度为视口宽减 --ric-space-24）|主操作在页头保持可见并可换行；行操作在卡片底部换行排列，每按钮高度不小于 --ric-touch-min、间距不小于 --ric-space-8；分页按钮不小于 --ric-touch-min|文本 overflow-wrap 自动换行；卡片模式消除横向滚动；弹窗内容可滚动，底部按钮固定并留滚动内边距|
200% 缩放与重排：在 --ric-breakpoint-desktop 宽桌面窗口缩放至 200% 时，等效 CSS 视口约 --ric-layout-drawer-wide 量级，切换为移动/小平板流式布局（侧栏抽屉、表格卡片化、表单单列、抽屉全屏或近全屏），内容完整可用、无重叠、无固定高度截断；设计最小宽度为 --ric-layout-min-width，更长文本容器高度自适应。
### 3.3 色彩与对比度（亮色主题）
|角色|令牌示例|颜色值|对比度或用途说明|
|---|---|---|---|
|主色|--ric-color-primary-default、--ric-color-primary-hover、--ric-color-primary-active、--ric-color-primary-subtle|#0369A1、#075985、#0C4A6E、#E0F2FE|主按钮白字对 #0369A1 为 5.93:1；悬停 #075985；按下 #0C4A6E；浅底配文字 #075985|
|主色文字与危险实底文字|--ric-color-on-primary、--ric-color-on-danger|#FFFFFF、#FFFFFF|主按钮文字 5.93:1；危险实底按钮 #DC2626 上白字 4.83:1|
|文字|--ric-color-text-primary、--ric-color-text-secondary、--ric-color-text-muted、--ric-color-text-disabled|#0F172A、#475569、#5B6B7F、#7A889B|主文字对白 17.85:1、对画布 16.49:1；次级文字对白 7.58:1、对画布 7.00:1；弱化文字对白 5.45:1、对画布 5.03:1；禁用文字 #7A889B 对禁用底 #EEF2F6 为 3.21:1，仅用于非必要信息且旁附正常文字原因|
|背景与边框|--ric-color-bg-canvas、--ric-color-bg-surface、--ric-color-bg-subtle、--ric-color-bg-sunken、--ric-color-bg-hover、--ric-color-bg-disabled、--ric-color-border-subtle、--ric-color-border-default、--ric-color-border-control|#F4F6F9、#FFFFFF、#F8FAFC、#EEF2F6、#EEF4FA、#EEF2F6；#E2E8F0、#CBD5E1、#7B8A9E|可交互控件边界 #7B8A9E 对白 3.52:1、对画布 3.25:1，满足非文本 3:1；#E2E8F0 与 #CBD5E1 仅用于分隔与非交互容器边框|
|导航|--ric-color-nav-bg、--ric-color-nav-active、--ric-color-nav-text、--ric-color-nav-muted、--ric-color-nav-accent|#0F172A、#1E3A5F、#CBD5E1、#94A3B8、#7DD3FC|侧栏文字 #CBD5E1 对 #0F172A 为 12.02:1；分组弱化文字 #94A3B8 为 6.96:1；当前项白字对 #1E3A5F 为 11.50:1；指示条 #7DD3FC 对侧栏底 10.71:1|
|语义色|--ric-color-success-default/subtle/text、--ric-color-warning-default/subtle/text、--ric-color-danger-default/hover/subtle/text、--ric-color-info-default/subtle/text|成功 #15803D/#ECFDF3/#166534；警告 #B45309/#FFFBEB/#92400E；危险 #DC2626/#B91C1C/#FEF2F2/#991B1B；信息 #0369A1/#E0F2FE/#075985|成功图标对白 5.02:1、成功文字对浅底 6.76:1；警告对白 5.02:1、警告文字对浅底 6.84:1；危险对白 4.83:1、危险文字对浅底 7.60:1；信息文字对浅底 6.59:1；状态均同时使用文字或形状，不以颜色为唯一载体|
|焦点与遮罩|--ric-color-focus-ring、--ric-color-overlay|#0369A1；rgba(15,23,42,.48)|焦点环对画布 5.48:1（不低于 3:1）；遮罩用于模态与抽屉背景隔离|
颜色不单独承载信息：状态徽标使用文字加图形/形状；导航当前项同时使用左侧指示条、加粗文字与背景；错误字段同时使用边框、图标/文本与 aria-invalid；标签页当前项同时使用下划线、字重与 aria-selected。本系统无涨跌数据，涨跌色规则不适用。
### 3.4 字体与排版
|令牌|值|用途|
|---|---|---|
|--ric-font-family-sans|system-ui, -apple-system, "Segoe UI", "PingFang SC", "Microsoft YaHei", "Noto Sans SC", sans-serif|全站界面文本；不打包字体文件，不请求外部字体，依赖系统字体回退栈|
|--ric-font-family-mono|ui-monospace, "Cascadia Code", Consolas, "Courier New", monospace|权限标识、编码、标识符、JSON 快照|
|--ric-font-size-12/14/16/20/24/32|12、14、16、20、24、32px，最小 12px|辅助与表头、正文与控件、分组标题、模态标题、页面 H1、品牌标题；仅此六档|
|--ric-font-letter-spacing-tag|0.02em|小标签字距；不改变字号档位|
|--ric-font-weight-regular/medium/semibold|400、500、600，单页不超过 3 种|正文、标签/表头/强调、标题/按钮|
|--ric-line-height-body/heading/control|1.5、1.25、1.25|正文与表格、标题（1.2 至 1.3 范围内）、单行控件与按钮|
排版规则：正文不设固定高度，长文本自动换行；表格与编码类数字使用等宽并启用等宽数字；不人为增加过宽字距；小标签可使用 --ric-font-letter-spacing-tag 字距但不改变字号档位；页面 H1 使用 --ric-font-size-24 与 --ric-font-weight-semibold，模态标题 --ric-font-size-20 与 --ric-font-weight-semibold，分组标题 --ric-font-size-16 与 --ric-font-weight-semibold，表头 --ric-font-size-12 与 --ric-font-weight-medium，正文 --ric-font-size-14 与 --ric-font-weight-regular，辅助信息 --ric-font-size-12。正文行高 --ric-line-height-body，标题行高 --ric-line-height-heading。
### 3.5 间距、圆角、阴影、布局与动效令牌
|类别|令牌与值|用途|
|---|---|---|
|间距|--ric-space-4/8/12/16/24/32/48/64（4、8、12、16、24、32、48、64px）|全部内外边距与元素间距；不使用梯度外数值|
|圆角|--ric-radius-sm 4px、--ric-radius-md 8px、--ric-radius-pill 999px|控件与标签 4px；卡片、抽屉、模态 8px；状态徽标胶囊形|
|阴影|--ric-shadow-sm 0 1px 2px rgba(15,23,42,.06)、--ric-shadow-md 0 4px 12px rgba(15,23,42,.10)、--ric-shadow-overlay 0 12px 32px rgba(15,23,42,.18)|卡片轻量区分、下拉与轻提示、模态与抽屉；表格不叠阴影|
|边框|--ric-border-width 1px、--ric-focus-width 2px、--ric-focus-offset 2px|控件与容器边框、焦点环宽度与外偏移；焦点环不得移除且对比度不低于 3:1|
|布局|--ric-layout-sidebar-width 240px、--ric-layout-header-height 56px、--ric-layout-content-max 1440px、--ric-layout-drawer-width 480px、--ric-layout-drawer-wide 640px、--ric-layout-dialog-width 480px、--ric-layout-auth-card-width 400px、--ric-layout-result-card-width 560px、--ric-layout-dict-list-width 340px、--ric-layout-dict-list-width-compact 280px、--ric-layout-mobile-nav-width 86vw、--ric-layout-tree-scroll-max 520px、--ric-layout-permission-tree-max 320px、--ric-layout-min-width 360px|外壳、抽屉、模态与卡片宽度、字典主从左栏宽度、移动端抽屉宽度上限、树滚动容器最大高度、最小设计宽度；移动端为视口宽或视口宽减 --ric-space-24|
|断点|--ric-breakpoint-tablet 768px、--ric-breakpoint-split 1024px、--ric-breakpoint-desktop 1280px|以 Sass 常量与构建配置定义用于媒体查询；移动端小于 tablet、平板为 tablet 至 desktop 以下、桌面端大于等于 desktop；字典主从左右分栏在 split 及以上成立|
|导航与标记|--ric-nav-indicator-width 3px、--ric-badge-padding-y 2px|侧栏当前项左侧指示条宽度、状态徽标垂直内边距|
|控件|--ric-control-height 36px、--ric-control-height-sm 32px、--ric-touch-min 44px、--ric-hit-target-min 24px|桌面默认控件高、紧凑控件高、移动端最小触控目标、桌面最小可点击目标|
|图标|--ric-icon-sm 16px、--ric-icon-md 20px、--ric-icon-lg 24px|状态图标、辅助图标与装饰图形的尺寸；首版无独立图标素材，引入 Element Plus 图标组件时须引用对应令牌尺寸，不硬编码|
|动效|--ric-motion-fast 150ms、--ric-motion-base 200ms、--ric-motion-slow 300ms、--ric-motion-ease cubic-bezier(0.2,0,0,1)|悬停/按下/聚焦 150ms；抽屉滑入与模态出现 200ms；Toast 进入 200ms、退出 150ms；不使用超过 500ms 的过渡；配合 prefers-reduced-motion: reduce 将时长降为 0.01ms 并停止骨架闪烁，动效不阻塞操作|
### 3.6 低保真结构示意
```text
桌面端应用外壳（宽度 >= --ric-breakpoint-desktop）
+--------------------------+--------------------------------------------------------+
| RICCON RBAC              | 面包屑：Riccon RBAC / 一级项 / 当前页        用户菜单 |
| 导航（<=7 项）           |--------------------------------------------------------|
|  - 用户管理              | H1 页面标题 + 一句目的说明                    [主操作] |
|  - 角色管理              |--------------------------------------------------------|
|  - 菜单管理              | 筛选区（条件 / 查询 / 清除 / 已选条件 / 排序说明）    |
|  - 部门管理              |--------------------------------------------------------|
|  - 认证与会话            | 数据区（表格卡片：表头浅底 + 行分隔 + 状态徽标 + 操作）|
|     在线会话             |                                                        |
|     安全策略             |                                                        |
|  - 系统配置              |                                           分页条      |
|     字典管理             +--------------------------------------------------------+
|     参数管理             |                                                        |
|  - 审计日志              |                                                        |
+--------------------------+--------------------------------------------------------+

抽屉/弹窗（右侧 --ric-layout-drawer-width 或 --ric-layout-drawer-wide / 居中 --ric-layout-dialog-width）
+--------------------------------------------------+
| 标题（对象明确）                            [关闭] |
| 分组/标签页内容（每组字段 <=8 个，标签置顶）       |
| 错误摘要 / 字段内联错误（持久，不截断）           |
| [取消/次要操作]                       [主操作按钮] |
+--------------------------------------------------+
```
### 3.7 Element Plus 主题映射
项目技术栈固定为 Vue 3 + TypeScript + Element Plus 2.14.10 + Sass 变量覆盖。设计令牌通过 CSS 自定义属性与 Sass 变量落地，并映射到 Element Plus 主题变量：--el-color-primary 对应 --ric-color-primary-default；--el-color-success/warning/danger/info 对应同名语义色；--el-bg-color、--el-bg-color-page、--el-bg-color-overlay 对应 surface、canvas、surface；--el-text-color-primary/regular/secondary 对应 text-primary、text-secondary、text-muted；--el-border-color 对应 --ric-color-border-control（控件），--el-border-color-light/lighter 对应 border-default、border-subtle；--el-font-family 与 --el-font-size-base 对应字体令牌；--el-border-radius-base 对应 --ric-radius-sm；--el-box-shadow-light 与 --el-box-shadow 对应 --ric-shadow-sm 与 --ric-shadow-md；--el-mask-color 对应 --ric-color-overlay。组件仅引用语义令牌，不直接引用色值；不新增字体、图标或主题切换依赖。
## 4. 标注稿
### 4.1 标注规则
所有标注使用令牌名称而非裸数值；复用 Element Plus 组件时标注组件名称，不在既有组件中的业务封装列入 §4.4 新组件清单并说明用途与状态。标注覆盖尺寸、间距、字号、字重、颜色、圆角与阴影；页面/组件状态按 §4.2 的 10 列逐项覆盖，不适用项在单元格写明原因，不删列或改列名。组件级状态按《UI/UX 设计规范》附录 B 在 §4.3 逐项核对。
### 4.2 页面 10 状态标注表
|页面|初始加载|加载中|空数据|部分数据|加载失败|无权限|只读|禁用|长文本|超长列表|
|---|---|---|---|---|---|---|---|---|---|---|
|P09 字典管理|元素：内容区启动态；操作：无；文案：「正在校验会话并加载权限…」|元素：类型筛选禁用，左侧类型列表 5 行骨架，右侧字典项表格 5 行骨架；操作：等待；文案：无障碍文本「正在加载字典类型…」|元素：左侧「暂无字典类型」+「新增字典类型」，右侧「请从左侧选择字典类型查看字典项。」；选中类型无项时右侧「该字典类型下暂无字典项」+「新增字典项」；有筛选无结果时左侧「没有符合筛选条件的字典类型」+「清除全部筛选」|元素：类型列表加载成功但字典项加载失败时右侧显示局部错误 + 重试并保留选中类型；操作：「重试加载字典项」；文案：「字典项加载失败，已显示字典类型列表。」|元素：整页错误状态卡（类型列表失败）；操作：「重试」「返回上一个可用页面」；文案：「字典类型加载失败。请检查网络后重试。」|元素：403 状态视图；操作：「返回上一个可用页面」「退出登录」；文案：「无权限访问。当前账号缺少字典管理查询权限（sys:dict:list）。」|元素：顶部只读提示条 + 主从结构可查看；写操作入口隐藏；操作：选择类型、字典项筛选、分页；文案：「只读模式：仅可查看字典类型与字典项。」|元素：无筛选查询 total 大于 0 的字典类型「删除类型」禁用并说明「存在字典项，不可删除」；当前标签/值筛选无结果但无筛选 total 大于 0 时仍保持禁用；无筛选查询未完成或失败时「删除类型」禁用并说明原因；操作：其余可用；文案：禁用按钮旁附原因文本。|元素：类型名称、编码、字典项标签与值超长换行，左右栏不溢出；操作：同默认；文案：不截断，完整折行。|元素：左侧类型分页与右侧字典项分页独立（默认 20 条）；操作：两处分页、标签/值筛选（服务端全量）、切换类型清空字典项筛选回到第 1 页；文案：各自显示「共 {total} 条」。|
## 5. 界面文案清单
### 5.1 文案原则
文案说明发生了什么以及用户下一步可以做什么；不使用绝对化用语，不暴露堆栈、SQL、内部路径、令牌、密码或验证码；错误提示保留用户输入；术语与需求一致；服务端返回的 message 用于补充具体字段原因时需按本表语义展示，不直接拼接未过滤的 HTML；时间与枚举按 §5.6 转换后展示。
### 5.2 全局、登录、修改密码与 403 文案
|编号|场景|文案|关联需求/错误码|
|---|---|---|---|
|C-G-03|页面内 403 操作拒绝|「无权限执行该操作。」；敏感查看/导出场景用 C-U-14、C-A-08 等专用文案|GBR-01、100003|
|C-G-04|资源状态冲突 100005|带 version 的表单/列表写操作：「数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。」+ 按钮「刷新数据」；无编辑输入的确认类操作（删除、停用等）去掉「你的输入已保留」；无 version 的写操作（新增表单、强制下线、修改密码等）：「请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试。」（新增表单与修改密码保留输入且不显示「刷新数据」按钮；强制下线刷新列表确认）；不宣称「其他管理员修改」|100005|
|C-G-05|幂等键请求冲突 100006|「请求参数与上次提交不一致，请关闭后重新操作。」|100006|
|C-G-06|网络异常或超时|「网络异常，未能完成请求。请检查网络后重试。」+ 按钮「重试」|2.2、6.1|
|C-G-07|系统错误 100500 或系统繁忙 100007|「服务暂时不可用，请稍后重试；若持续出现请联系管理员。」；100007 可用「系统繁忙，请稍后重试。」|100007、100500|
|C-G-08|退出登录菜单与确认框|菜单「修改密码」「退出登录」；确认框标题「退出登录？」、正文「退出后当前会话将立即失效，需要重新登录才能继续使用。」、确认「退出登录」、取消「取消」|BR-AUTH-01-05、6.3|
|C-G-09|离开未保存修改|标题「放弃未保存的修改？」正文「你在此页面有尚未保存的内容，离开后将丢失。」确认「放弃修改」取消「继续编辑」|6.2、6.3|
|C-G-10|复制操作反馈|轻提示「已复制到剪贴板」；失败「复制失败，请手动选择文本复制。」|2.2|
|C-G-11|幂等重放提示|普通写操作「该请求已处理（重放响应），未重复执行操作。」；密码类操作「本次提交此前已处理，未再次执行该操作；密码类操作请以重新登录验证结果为准。」|幂等契约|
|C-G-12|排序状态说明|「排序：创建时间降序」「排序：登录时间倒序，其次用户标识升序」「排序：显示顺序升序」「排序：操作时间降序，最新在前」|4.4|
### 5.3 用户、角色、菜单与部门文案
|编号|场景|文案|关联需求/错误码|
|---|---|---|---|
### 5.4 在线会话、安全策略、字典、参数与审计文案
|编号|场景|文案|关联需求/错误码|
|---|---|---|---|
|C-DICT-01|默认|H1「字典管理」；说明「按类型维护字典项；业务按类型编码读取时仅返回启用类型下的启用项。名称、编码筛选为精确匹配。」；主按钮「新增字典类型」|FR-CONFIG-01-01/02|
|C-DICT-02|标签与空态|筛选「字典类型名称」（占位「精确匹配，如 用户状态」）、「字典类型编码」（占位「精确匹配，如 user_status」）、「状态」；排序「排序：创建时间降序」；空态「暂无字典类型」或「没有符合筛选条件的字典类型」+「清除全部筛选」；未选择右侧提示「请从左侧选择字典类型，查看并维护字典项。」|FR-CONFIG-01-01、BR-CONFIG-01-01|
|C-DICT-03|标签与提示|类型标题与编码、状态徽标；按钮「编辑类型」「停用类型」「启用类型」「删除类型」「新增字典项」；字典项筛选「标签」（占位「按标签包含筛选，最多 128 个字符」）、「值」（占位「按值精确筛选，最多 100 个字符」）；排序「排序：显示顺序升序」；表头「标签」「值」「显示顺序」「状态」「操作」；空态「该字典类型下暂无字典项」+「新增字典项」；筛选空「没有符合筛选条件的字典项」+「清除全部筛选」|FR-CONFIG-01-03/04、API-RBAC-006 v1.1|
|C-DICT-04|字段与按钮|新增「新增字典类型」；编辑「编辑字典类型「{dictName}」」；「字典类型编码 *」占位「例如 user_status，创建后不可修改」，编辑只读提示「字典类型编码创建后不可修改」；「字典类型名称 *」占位「请输入字典类型名称」；「状态」（仅新建可设，默认启用）；「备注」占位「选填」；按钮「创建类型」「保存修改」「取消」|BR-CONFIG-01-01|
|C-DICT-05|字段与按钮|新增「新增字典项」，显示所属类型「所属类型：{dictName}（{dictCode}）」；「字典项标签 *」占位「例如 启用」；「字典项值 *」占位「例如 1」；「显示顺序 *」占位「正整数，例如 1」；「状态」（仅新建可设，默认启用）；编辑提示「状态变更可在列表通过停用或启用操作完成」；按钮「创建字典项」「保存修改」「取消」|FR-CONFIG-01-03、BR-CONFIG-01-02|
|C-DICT-06|错误与原因|「请输入字典类型编码。」「字典类型编码已存在，请更换。」「请输入字典类型名称。」「请输入字典项标签。」「请输入字典项值。」「字典项值已存在，请更换。」「显示顺序必须为正整数。」「状态取值非法，请重新选择。」；删除类型禁用原因「存在字典项，不可删除」（按无筛选字典项总数判定；数量未确认或加载失败显示「正在确认字典项或字典项数量加载失败，请重试后再试」）|160001 至 160008、160014、BR-CONFIG-01-01/02/04|
|C-DICT-07|确认与成功|删除类型标题「删除字典类型「{dictName}」？」正文「删除后该类型将从列表移除，此操作不可撤销；存在字典项时不可删除。」确认「删除字典类型」；删除字典项标题「删除字典项「{itemLabel}」？」正文「删除后按该字典项值读取时将不再返回此项，此操作不可撤销。」确认「删除字典项」；停用类型/字典项标题「停用字典类型「{dictName}」？」或「停用字典项「{itemLabel}」？」正文「停用后按编码读取将不再返回该类型或该项（类型停用时返回空列表）；可稍后重新启用。」确认「停用」；成功提示「已创建」「已保存」「已停用」「已启用」「已删除」加对象名称|FR-CONFIG-01-04/05、6.3|
### 5.5 错误码与界面文案映射
|错误码|上游含义（API 文档登记）|界面提示文案与落点|
|---|---|---|
|0|成功|按接口具体成功反馈处理（轻提示、关闭弹窗或跳转）|
|100001|请求参数不合法|字段级错误按接口 message 展示；无法定位字段时页内提示「请求参数不合法，请检查输入后重试。」；超长筛选参数对应字段提示最大长度；分页偏移超限提示「分页偏移量超出上限，请缩小筛选范围或减少每页条数。」|
|100003|无操作权限（含数据范围外）|页内持久提示「无权限执行该操作。」；敏感查看/导出/完整账号使用对应专用文案并提示「本次尝试将记录失败操作审计」（不宣称必然已记录；失败审计写入失败不改变原拒绝响应）|
|100004|资源不存在|「目标资源不存在或已被删除，请刷新列表后重试。」；在线会话强制下线提示「该用户已不在线，列表已刷新。」并刷新；审计无需重复弹窗时可显示「未找到对应日志，可能已超出在线查询范围。」|
|100005|资源状态冲突（并发修改版本冲突、状态不允许该操作或并发幂等处理冲突）|按场景区分且不宣称「其他管理员修改」：①带 version 的表单/列表写操作：「数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。」+「刷新数据」按钮（无编辑输入的确认类操作如删除、停用去掉「你的输入已保留」，提示刷新列表确认最新状态后重试）；②无 version 的写操作（新增表单、强制下线、修改密码等）：「请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试。」（新增表单与修改密码保留输入且不显示「刷新数据」按钮；强制下线刷新列表确认最新状态）；确认框不显示「刷新数据」按钮|
|100006|幂等键请求参数不一致|「请求参数与上次提交不一致，请关闭后重新操作。」|
|100008|审计记录写入失败，操作未完成|「操作审计记录写入失败，操作未完成，请稍后重试。」；用户完整信息不展示；审计完整账号不展示|
|100500|系统内部错误|「服务暂时不可用，请稍后重试；若持续出现请联系管理员。」|
|110008|密码长度不满足要求|密码字段旁展示服务端具体 message（说明最小长度）并提示修正|
|110009|密码长度超出上限|密码字段旁展示服务端具体 message（说明最大长度）并提示缩短|
|110010|密码字符类别数量不足|密码字段旁展示服务端具体 message（说明类别数要求）并提示补充字符类别|
|160001|字典类型编码已存在|P09 编码字段「字典类型编码已存在，请更换。」|
|160002|字典类型编码不可修改|P09 编码字段「字典类型编码不可修改。」|
|160003|字典项值已存在|P09 字典项值字段「字典项值已存在，请更换。」|
|160004|字典项值必填|P09 字典项值字段「请输入字典项值。」|
|160005|标签必填|P09 标签字段「请输入字典项标签。」|
|160006|显示顺序必须为正整数|P09 显示顺序字段「显示顺序必须为正整数。」|
|160007|存在字典项，不可删除|P09 页内提示「存在字典项，不可删除。」|
|160008|状态取值非法|P09 与 P10 状态字段「状态取值非法，请重新选择。」（新增或启停入参非法时）|
|160013|参数已停用|业务读取接口错误，管理端无独立页面；如页面透传读取结果时显示「参数已停用，不返回参数值。」|
|160014|名称必填|P09 字典类型名称字段「请输入字典类型名称。」|
### 5.6 字段显示与脱敏规则
- **账号脱敏**：登录账号默认脱敏保留首字符与末字符、中间替换为 ***；长度不足 3 时全部显示 ***（例如 zhangsan 显示为 z***n，ab 显示为 ***）；适用于用户列表与详情、登录响应 user、在线会话、操作审计 operatorAccount、登录日志 loginAccount/operatorAccount、审计 targetName 在姓名为空时的回退以及变更快照中的账号字段（服务端已处理）。完整账号仅经授权接口返回，前端不自行拼接或猜测。
- **姓名脱敏**：保留姓氏（首字符），其余字符替换为 *（例如 张三 显示为 张*）；适用于用户列表与详情、登录响应 user、操作审计 targetName（对象为 USER 时；姓名为空回退账号脱敏）；服务端返回的脱敏字符串直接展示。
- **查看完整信息/完整账号**：用户完整信息（姓名与登录账号）与审计完整账号只在用户点击按钮后通过 API-RBAC-002-08 / API-RBAC-007-05 获取并展示，关闭弹窗/抽屉即丢弃；不缓存、不写入本地存储或控制台；成功路径先写审计后返回敏感数据，成功提示已记录操作审计；失败路径提示「本次尝试将记录失败操作审计」，不宣称必然已记录；无权限、审计写入失败（100008）不展示任何完整值。
- **枚举中文标签**：ENABLED→启用、DISABLED→停用；DIRECTORY→目录、MENU→菜单、BUTTON→按钮；ALL→全部、DEPT_AND_CHILDREN→本部门及子部门、DEPT→本部门、SELF→仅本人、CUSTOM→自定义部门；SUCCESS→成功、FAILURE→失败；AUTH→认证与会话、USER→用户管理、ROLE→角色管理、MENU→菜单管理、DEPT→部门管理、CONFIG→系统配置、AUDIT→审计日志；CREATE→新增、UPDATE→修改、DELETE→删除、ENABLE→启用、DISABLE→停用、ASSIGN_PERMISSION→分配权限、UPDATE_DATA_SCOPE→配置数据范围、RESET_PASSWORD→重置密码、UPDATE_SECURITY_POLICY→修改安全策略、FORCE_LOGOUT→强制下线、CHANGE_PASSWORD→修改密码、VIEW_FULL_INFO→查看完整信息、EXPORT→导出；LOGIN_SUCCESS→登录成功、LOGIN_FAILURE→登录失败、LOGOUT→退出登录、FORCE_LOGOUT→强制下线；OPERATION_LOG→操作审计、LOGIN_LOG→登录日志；USER→用户、ROLE→角色、MENU→菜单、DEPT→部门、DICT_TYPE→字典类型、DICT_ITEM→字典项、PARAM→参数、SECURITY_POLICY→安全策略、AUDIT_LOG→审计日志、SESSION→在线会话。
- **时间与排序**：所有界面时间显示 YYYY-MM-DD HH:mm:ss（UTC+8）；请求时间为带 +08:00 偏移的 ISO 8601；列表排序按接口稳定排序并显示说明；无数据的标量字段显示「—」，空数组显示「—」或空状态，不显示 null 字样。
- **颜色与状态映射**：启用/成功使用成功色与文字；停用/中性使用中性色；失败/危险使用危险色与文字；警告使用警告色与文字；所有状态徽标均带文字与图标/形状，不仅依赖颜色。
## 6. 设计令牌变更清单
|令牌名/组|原值|新值/新增|影响范围|是否破坏既有页面|迁移/回退说明|
|---|---|---|---|---|---|
|--ric-color-primary-default/hover/active/subtle、--ric-color-on-primary、--ric-color-on-primary-subtle、--ric-color-on-danger|无|新增：亮色主色 #0369A1、#075985、#0C4A6E、#E0F2FE，配套文字 #FFFFFF、#075985 等|主操作、链接、焦点、选中与信息提示、危险实底文字|否（绿地新增）|映射 Element Plus --el-color-primary*；回退时移除覆盖还原默认|
|--ric-color-secondary-default|无|新增 #334155|次级强调与次级按钮文字|否|回退使用 --ric-color-text-secondary|
|--ric-color-bg-canvas/surface/subtle/sunken/hover/disabled|无|新增亮色背景梯度 #F4F6F9、#FFFFFF、#F8FAFC、#EEF2F6、#EEF4FA、#EEF2F6|画布、卡片、表头、只读区、悬停、禁用底|否|映射 Element Plus 背景与填充变量；回退移除主题覆盖|
|--ric-color-nav-bg/active/text/muted/accent|无|新增侧栏配色 #0F172A、#1E3A5F、#CBD5E1、#94A3B8、#7DD3FC|侧边栏、移动抽屉导航|否|组件仅引用导航令牌；回退使用通用背景与文字令牌|
|--ric-color-text-primary/secondary/muted/link/inverse/disabled|无|新增亮色文本层级 #0F172A、#475569、#5B6B7F、#0369A1、#FFFFFF、#7A889B|全站文字与链接、禁用文字|否|映射 Element Plus 文本变量|
|--ric-color-border-subtle/default/strong/control|无|新增亮色边框 #E2E8F0、#CBD5E1、#94A3B8、#7B8A9E|分隔线、容器边框、控件边界；控件边界满足 3:1|否|可交互控件必须使用 control 边界；回退不得移除控件边界|
|--ric-color-success/warning/danger/info-*|无|新增语义色组（亮色）：成功 #15803D/#ECFDF3/#166534；警告 #B45309/#FFFBEB/#92400E；危险 #DC2626/#B91C1C/#FEF2F2/#991B1B；信息 #0369A1/#E0F2FE/#075985|状态徽标、提示条、错误与确认框|否|映射 Element Plus 语义色变量；颜色始终配合文字/图标|
|--ric-color-focus-ring、--ric-color-overlay|无|新增焦点环 #0369A1 与遮罩 rgba(15,23,42,.48)|全局焦点与模态/抽屉遮罩|否|焦点环对比度不低于 3:1；回退不得移除焦点样式|
|--ric-font-family-sans/mono、--ric-font-size-12/14/16/20/24/32、--ric-font-letter-spacing-tag、--ric-font-weight-regular/medium/semibold、--ric-line-height-body/heading/control|无|新增系统字体回退栈、六档字号（最小 12px）、标签字距 0.02em、三种字重、行高 1.5/1.25/1.25|全站文字与表格、编码等宽展示、小标签|否|不打包字体文件，不引入外部字体；映射 Element Plus 字体变量|
|--ric-space-4/8/12/16/24/32/48/64|无|新增八档间距梯度|全部内外边距与元素间隔|否|禁止使用梯度外间距；回退至更小档位需评审|
|--ric-radius-sm/md/pill、--ric-border-width、--ric-focus-width、--ric-focus-offset|无|新增 4px/8px/999px、1px/2px/2px|控件、卡片、徽标、边框与焦点环|否|映射 Element Plus 圆角变量；焦点宽度与偏移使用令牌|
|--ric-shadow-sm/md/overlay|无|新增三档阴影|卡片、下拉/轻提示、模态/抽屉|否|暗色不适用（首版仅亮色）|
|--ric-layout-sidebar-width/header-height/content-max/drawer-width/drawer-wide/dialog-width/auth-card-width/result-card-width/dict-list-width/dict-list-width-compact/mobile-nav-width/tree-scroll-max/permission-tree-max/min-width、--ric-breakpoint-tablet/split/desktop、--ric-nav-indicator-width、--ric-badge-padding-y、--ric-control-height/control-height-sm/touch-min/hit-target-min、--ric-icon-sm/md/lg|无|新增 240/56/1440/480/640/480/400/560/340/280/86vw/520/320/360px；断点 768/1024/1280px；指示条 3px、徽标内边距 2px；36/32/44/24px；图标 16/20/24px|外壳、内容、卡片、抽屉、模态、移动端抽屉上限、断点媒体查询、侧栏指示条、状态徽标、控件高度与触控目标、图标尺寸|否|组件与媒体查询不硬编码数值，统一引用令牌或对应 Sass 常量；移动端按 §3.2 调整|
|--ric-motion-fast/base/slow、--ric-motion-ease|无|新增 150/200/300ms 与统一缓动|交互过渡、抽屉/模态、轻提示|否|prefers-reduced-motion: reduce 下时长降为 0.01ms|
本次无删除或重命名既有令牌（绿地无既有令牌）；不引入暗色令牌（首版不支持主题切换）；不引入外部字体、图标库或图片素材。
## 7. 可访问性标注
### 7.1 六项标注逐页表
所有页面 lang="zh-CN"；每页有且仅有一个 H1；标题层级不跳级；装饰性图形 aria-hidden="true"，有信息的图形提供可见文字或可访问名称。页面动效遵循 §3.5，动态提示与焦点管理遵循 §2.1、§2.3。
|页面|标题层级|地标区域|阅读顺序与焦点顺序|图标/控件可访问名称|动态提示通知方式|图片替代文本|
|---|---|---|---|---|---|---|
|P09 字典管理|H1「字典管理」；左侧列表 H2「字典类型」；右侧面板 H2 为选中类型名；表格视觉隐藏 caption；抽屉 H2|同 P03；左列表区域带 aria-label="字典类型列表"；右面板 region|H1 → 页头主操作 → 类型筛选 → 左侧类型列表（当前项 aria-current）→ 分页 → 右侧标题与操作 → 字典项筛选 → 字典项表格 → 分页|关闭抽屉；移除筛选 chips；类型列表项可访问名称包含名称与编码|选择类型加载字典项：右面板 aria-busy + 骨架 + 无障碍文本「正在加载字典项」；Toast role="status"；局部失败右侧 role="alert" 带重试|无信息图片|
### 7.2 键盘与焦点
- 全局：页面第一个可聚焦元素为「跳到主要内容」链接（仅聚焦时可见），其后依次为顶栏菜单按钮（小于 --ric-breakpoint-desktop 显示）、面包屑、用户菜单、侧栏导航、主内容（页面 H1、页头主操作、筛选或内容区）；侧栏分组为按钮（aria-expanded），Enter/Space 展开收起，叶子项为链接，Enter 激活后焦点移至页面 H1（tabindex="-1"）并设置 aria-current="page"。
- 筛选区：按视觉顺序 Tab 经过全部条件输入 → 查询 → 清除；输入框内 Enter 提交查询；chips 的移除按钮可聚焦且可访问名称含条件；清除全部后焦点回到筛选区或结果提示。
- 表格行操作：Tab 顺序按列从左到右、行从上到下；不使用正 tabindex；行操作按钮可聚焦；禁用按钮不可聚焦但旁附原因文本并通过 aria-describedby 关联；危险操作与普通操作间距明确。
- 抽屉与模态：打开时记录触发元素；焦点移入（确认框聚焦取消按钮或「继续编辑」；普通表单抽屉聚焦标题或首个字段；详情抽屉聚焦标题）；Tab 与 Shift+Tab 在覆盖层内循环；Esc 仅在非提交中关闭；关闭后焦点返回触发按钮；背景内容 inert 或 aria-hidden；提交中禁止关闭；关闭后滚动位置保持。
- 下拉与用户菜单：触发按钮带 aria-haspopup="menu" 与 aria-expanded；打开后焦点移入首项；上下方向键移动，Esc 关闭并返回触发按钮；点击外部关闭。
- 标签页（审计日志、角色抽屉）：role="tablist"、角色为 tab 与 tabpanel、左右方向键、Home、End 切换；Enter/Space 激活；aria-selected、aria-controls 关联面板。
- 树（菜单/部门/权限树）：展开收起按钮可聚焦并带 aria-expanded；节点主操作按钮可聚焦；层级通过嵌套列表与辅助文字表达；不依赖拖拽；搜索过滤保留祖先路径。
- 动态提示：成功/普通信息 Toast 为 role="status" 与 aria-live="polite" 不抢焦点；错误/需处理信息为 role="alert" 或页内持久提示；提交失败后焦点移至错误摘要（tabindex="-1"）；骨架容器带 aria-busy="true" 与视觉隐藏文本「正在加载…」。
### 7.3 其他可访问性要求
- 焦点样式：全局 :focus-visible 使用 --ric-focus-width 实线 --ric-color-focus-ring 与外偏移 --ric-focus-offset；导航内使用 --ric-color-nav-accent；对比度不低于 3:1；不得出现无替代样式的 outline: none。固定顶栏/侧栏不遮挡焦点，主内容设置 scroll-padding-top 容纳顶栏高度。
- 触控目标与点击区域：移动端按钮、输入、选择、复选框行、分页、标签关闭按钮高度不小于 --ric-touch-min；桌面控件高度为 --ric-control-height-sm 至 --ric-control-height，文字按钮可点击区不小于 --ric-hit-target-min 见方，相邻可点击元素间距不小于 --ric-space-8；仅图标按钮必须提供可访问名称（本设计以文字按钮为主，不依赖纯图标按钮）。
- 200% 缩放与重排：按 §3.2 的 200% 缩放等效视口（约 --ric-layout-drawer-wide 量级）切换流式布局；长文本容器不固定高度，文字放大不被截断；不产生页面级横向滚动（表格或代码块必要时仅内部局部滚动）。
- 动效偏好：prefers-reduced-motion: reduce 下过渡与动画时长降为 0.01ms，骨架停止闪烁改为静态色块与文字，不自动播放装饰动画；所有动效不超过 500ms 且不阻塞操作。
- 对比度：按 §3.3 验证的亮色令牌组合，正文文字不低于 4.5:1，大字号不低于 3:1，控件边界与焦点环不低于 3:1；颜色不是唯一信息载体（状态、选中、错误、当前标签均配文字/形状/字重/下划线等）。
- 表单与错误：所有控件通过 label 的 for 属性或包裹式标签关联；必填标记配合 required 或 aria-required="true"；错误通过 aria-invalid、aria-describedby 与字段旁文本提供，说明原因与修正方法；autocomplete 使用 username、current-password、new-password 等语义；不禁用密码管理器与粘贴。
- 图片与媒体：仅运行时图形验证码为信息性图片，提供 alt 与可刷新名称；无其他图片、图表或音视频；无外部字体/图标请求。
### 7.4 表单与敏感信息安全
- 密码输入均为 type="password"，只显示显示/隐藏文字按钮；不将密码或验证码值输出到 DOM 属性、URL、错误提示、Toast、控制台或浏览器存储；完整信息/完整账号关闭即清除且不缓存；脱敏值直接使用服务端返回值，不在前端反向还原。
- 令牌仅存放在内存，刷新页面或关闭标签页后需重新登录；跨标签页不共享持久令牌；401/100002 立即清理并按 §1.2 跳转；退出登录确认后清理内存令牌。
<!-- ctx:end -->
<!-- SDLC:GENERATED:END -->

## 4. 开发任务清单

1. 核对 frontmatter `covers_ac` 与 task-list.md 映射一致，阅读第 3 节紧凑上下文；按第 2 节引用追读缺失信息，不臆测上游未定义规则。
2. 编码前按 `docs/00-governance/plans/README.md` 创建 `.sdlc/plans/TASK-CONFIG-01-01.json`（task-plan/v1，文件清单、步骤、风险与回滚、验证命令及期望结果；JUnit 证据声明为 `.sdlc/evidence/TASK-CONFIG-01-01-junit.xml`），经人类确认并写入 `.sdlc/active-task.json`；完成后清理。
3. 按 DB-RBAC-001 核对 V1 基线中的 `config_dict_type`、`config_dict_item` 表结构（由 TASK-AUTH-01-01 的 V1 基线迁移创建）并实现字典子域分层代码：类型编码未删除全局唯一且不可改、名称必填、状态枚举；同类型下字典项值唯一、标签/值必填、显示顺序正整数、默认启用、列表按显示顺序升序并按 `(display_order, id)` 键集分批支持 itemLabel 包含与 itemValue 精确筛选且 SQL 不使用 LIKE/函数。
4. 实现 API-RBAC-006-01 至 API-RBAC-006-09：`sys:dict:list`/`create`/`update`/`delete` 权限校验、`Idempotency-Key` 幂等、`version` 乐观锁、成功与失败写操作审计（字段变更前后值/删除前值/失败原因）；删除存在字典项的类型返回 160007。
5. 实现 API-RBAC-006-10：`sys:dict:read` 权限校验，按字典类型编码查询启用类型下启用字典项并按显示顺序升序返回，停用或不存在的类型返回空列表，不缓存结果以即时反映启停状态；默认拒绝返回 100003。
6. 实现 P09 字典管理页面：字典类型列表/筛选/新增编辑删除、字典项抽屉列表与筛选/新增/编辑/删除、显示顺序与状态维护、删除约束与二次确认、加载/空/失败/无权限/只读状态及字段级错误提示。
7. 编写字典接口集成测试、脱敏/审计断言与前端单测，覆盖 AC-CONFIG-01-01 至 AC-CONFIG-01-16，并验证写操作成功与失败均产生操作审计。

## 5. 实现约束

write_scope 声明允许写入的路径 glob，与下表逐项一致；本任务为同一特性/功能的垂直切片，前端视图与接口调用、后端领域与应用服务及自动化测试在同一写域内；不得越界修改其他模块或共享底座文件，不得手改第 3 节生成区、门禁脚本、模板与契约，受保护路径及既有测试由执行期 guard 保护。

字典类型与字典项采用 `is_deleted + delete_token` 逻辑删除与唯一索引（ADR-0007），不建数据库外键；读取直接查询数据库不使用缓存；`itemLabel` 应用层包含筛选按 DB-RBAC-001 §4.2/§6.2 键集分批实现，SQL 不使用 LIKE 或函数导致索引失效。跨模块审计通过 IF-AUDIT-07、权限校验通过平台授权拦截器（IF-ROLE-12）完成，不直接读写审计或权限表。

本任务所需表结构由 TASK-AUTH-01-01 的 V1 基线迁移按 DB-RBAC-001 §2 至 §4、§8.1 统一创建并核对，本任务不新增 DDL 迁移，仅交付模块业务逻辑、前端、跨模块公开接口调用与数据库约束/接口自动化测试；前端、后端与测试处于同一写域，不按技术层拆分。

<!-- table:write-scope -->

| 允许写入路径（glob） | 说明 |
| --- | --- |
| backend/src/main/java/com/riccon/rbac/config/dict/** | 系统配置-字典子域：字典类型与字典项维护、按编码读取启用项 |
| backend/src/test/java/com/riccon/rbac/config/dict/** | 字典接口与约束集成测试 |
| backend/src/test/java/com/riccon/rbac/contract/Api006ConfigContractTest.java | API-RBAC-006 文档与 OpenAPI 3.1 契约一致性测试 |
| frontend/src/views/config/dict/** | P09 字典管理页面 |
| frontend/src/api/config-dict.ts | 字典类型与字典项接口调用 |
| frontend/src/stores/config-dict.ts | 字典管理状态管理 |
| frontend/src/router/modules/config-dict.ts | P09 路由模块 |
| frontend/tests/unit/config-dict/** | 字典管理页面与校验单测 |

## 6. 自测要求

覆盖字典类型分页/筛选/详情、新增默认启用与审计、重复编码/名称为空/非法状态/修改编码拒绝、字典项新增默认启用与排序、重复值/值为空/标签为空/显示顺序 0 拒绝、字典项编辑与删除审计、按编码仅返回启用项、类型停用返回空列表、重新启用后排除停用项、不存在编码返回空列表、删除有字典项类型拒绝、删除空类型成功并审计、无字典管理权限与无字典读取权限拒绝、写操作失败审计包含失败原因。

- 后端测试使用 Maven Wrapper 执行 `./backend/mvnw -q test` 与 `./backend/mvnw -q verify`，JUnit XML 输出到 `.sdlc/evidence/TASK-CONFIG-01-01-junit.xml`；前端执行 `pnpm --dir frontend test`、`pnpm --dir frontend build`；模块依赖规则由 ArchUnit 测试校验并在本节记录实际执行命令、退出码与报告路径，未执行不得写通过。

## 7. 依赖与风险

依赖 TASK-AUDIT-01-01 的操作审计写入与查询能力（IF-AUDIT-07）；依赖 TASK-ROLE-02-01 的权限校验（IF-ROLE-12）；依赖 TASK-AUTH-01-02 会话校验（含其依赖的 TASK-AUTH-01-01 平台与 V1 基线）。API-RBAC-006-10 被业务项目与 ROLE-02 接入规范引用。

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| itemLabel 包含筛选全表扫描或超限分批无告警 | 中/中 | 按 `(display_order, id)` 键集每批 LIMIT 200 分批过滤与统计，超过 10,000 继续分批并记录告警 | DB-RBAC-001 §6.2 查询约束测试与 20,000 条容量路径验证 |
| 停用状态未即时反映到读取结果 | 中/高 | 读取直接查库不使用缓存，按类型与项状态过滤 | AC-CONFIG-01-07/08/09 启停即时生效测试 |
| 上下文切片与上游版本不一致 | 中/中 | 编码前核对第 3 节校验值，上游变更后执行 docpack refresh 再实现 | docpack verify 零 error 且校验值与上游一致 |
| 测试未绑定 AC 或仅验证桩行为 | 中/高 | 按第 6 节以真实接口/数据库/Redis 或前端组件断言 AC 可观察结果，保留 JUnit/Vitest/Playwright 证据 | 每条 AC 至少一条自动化用例通过且证据可复核 |
| 生成区超出 64KB 软预算（docpack 对 UIUX-RBAC-001 全局章节与必需上游上下文的固定投影） | 中/中 | 保留全部必需 UIUX/API/DB/TD 引用与 AC/页面/接口/表覆盖，按垂直切片控制范围并在交付说明记录 contextBytesBySource；不删引用或降覆盖规避告警，待投影优化或上游拆分后收窄至 ≤64KB | docpack build/verify 输出 coverage.complete=true、TASK-CONTEXT-INCOMPLETE 与 TASK-SLICE-SET-MATCH 为零，并记录生成区字节数 |

## 8. 完成判据（只读）

写域内编译与自测通过、全部 AC 有用例映射、`TASK-CONTEXT-INCOMPLETE` 与 `TASK-SLICE-SET-MATCH` 清零、`sdlc-gate lint` 与 `docpack verify` 零 error，并由独立 Critic 判定通过；未实际执行的验证项按未验证标注。

## 9. 开放问题

当前无未闭环开放问题；新增问题须登记影响、期限与状态，并在关闭后方可交付。

<!-- table:open-questions -->

| 序号 | 问题 | 影响 | 期限 | 结论 | 状态 |
| --- | --- | --- | --- | --- | --- |

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-31 | Agent | 初始起草：基于 G1/G2 上游基线拆解本任务包 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
