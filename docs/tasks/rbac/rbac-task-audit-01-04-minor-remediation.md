---
code: TASK-AUDIT-01-04
template_version: v4.0
version: v1.1
title: 审计日志遗留 minor 缺陷修复与测试证据补齐任务包
所属特性: FEAT-AUDIT-01
所属模块: MOD-AUDIT
变更来源: CR-20270102-008
write_scope:
  - frontend/src/views/audit/AuditExportDialog.vue
  - frontend/src/views/audit/AuditLogPage.vue
  - frontend/src/views/audit/OperationAuditDetailDrawer.vue
  - frontend/src/views/audit/LoginAuditDetailDrawer.vue
  - frontend/src/stores/audit.ts
  - frontend/tests/unit/audit/**
  - frontend/tests/unit/audit-export/**
  - backend/src/test/java/com/riccon/rbac/audit/application/export/**
  - backend/src/test/java/com/riccon/rbac/audit/AuditExportLoginFailureIT.java
doc_scope:
  - docs/tasks/rbac/task-list.md
  - docs/tasks/rbac/rbac-task-audit-01-04-delivery.md
  - docs/testing/rbac/rbac-20270102-bugs.md
  - docs/testing/rbac/rbac-tr-v1.0.0-revised.md
allowed_commands:
  - ./backend/mvnw -q test
  - ./backend/mvnw -q verify
  - pnpm --dir frontend test
  - pnpm --dir frontend build
  - pnpm --dir frontend test -- tests/unit/audit
  - pnpm --dir frontend test -- tests/unit/audit-export
  - ./backend/mvnw -q -Dtest=AuditExportStreamerTest,AuditExportStreamerLoginTest,AuditApiIT,AuditExportLoginFailureIT test
environment: local-dev-container
blocked_by:
  - TASK-AUDIT-01-01
  - TASK-AUDIT-01-02
covers_ac:
  - AC-AUDIT-01-01
  - AC-AUDIT-01-02
  - AC-AUDIT-01-12
slice_focus: focused
---

# 审计日志遗留 minor 缺陷修复与测试证据补齐任务包

## 1. 任务说明

修复 `TASK-AUDIT-01-01`、`TASK-AUDIT-01-02` 交付遗留清单与独立 Critic minor findings 中可操作的审计遗留项（BUG-RBAC-004 至 007、011）：① P11 导出进度态标题按 UIUX-RBAC-001 §5.4 C-A-11 显示「正在导出 CSV」；② 导出成功轻提示在页面卸载时清理 store 并支持重入重新计时；③ 操作/登录详情抽屉复制失败提示改为持久 `role="alert"`（不自动关闭），成功提示保持 4 秒自动关闭；④ `useAuditOverlayFocus` 嵌套覆盖层 Esc 仅关最上层与滚动位置恢复分支补齐 Vitest 断言；⑤ 100002 跳转登录/退出时重置 audit Pinia store，重新登录返回 `/audit` 自动重新加载且无残留弹窗/错误；⑥ 登录日志导出补齐 300 秒 deadline/查询超时/空批次/短末批/`QueryTimeoutException` 单元测试与失败集成测试。本任务不改变 HTTP/OpenAPI、DDL、权限、脱敏、审计规则或 AC/FR。

本任务覆盖 FEAT-AUDIT-01 的 AC-AUDIT-01-01、AC-AUDIT-01-02、AC-AUDIT-01-12，修复 P11A/P11B 详情与查询状态体验及两类导出一致性，并保持既有审计查询/导出业务口径不变。

## 2. 引用区（上游引用与章节声明）

引用区声明本任务需核对的上游文档、版本与章节；`slice_focus: focused` 时第 3 节由 docpack 按任务范围（frontmatter `covers_ac` 与任务正文）投影生成，提交实现前须确认第 3 节已刷新且校验值一致。

<!-- table:task-refs -->

| 引用的文档 | 来源 | 定位 | 版本 | 需读章节 | 校验值 |
| --- | --- | --- | --- | --- | --- |
| PRD-100 | 需求总纲 | docs/requirements/rbac/prd-100-rbac-framework.md | v1.0 | 5、6、8 | 7141a636aaaf |
| MOD-AUDIT | 模块需求文档 | docs/requirements/rbac/audit/audit-mod.md | v1.0 | 4、7、9、11 | 3700312b1263 |
| FEAT-AUDIT-01 | 特性卡 | docs/requirements/rbac/audit/audit-feat-01-audit-log.md | v1.0 | 4、6、7 | ac5e1bce48aa |
| TD-RBAC-001 | 技术方案 | docs/design/rbac/rbac-td-001-architecture-revised-v3.md | v1.8 | 4.1、4.2、6.1、8.2 | eb5372f9555f |
| ADR-0006 | 架构决策 | docs/design/rbac/rbac-adr-0006-audit-consistency-revised-v2.md | v1.4 | 5 | 503edcf05ede |
| ADR-0009 | 架构决策 | docs/design/rbac/rbac-adr-0009-audit-partition-archive-revised.md | v1.4 | 5 | e2fa2050a09c |
| API-RBAC-007 | 接口文档 | docs/design/rbac/rbac-api-007-audit-revised.md | v1.1 | 1-3 | b9c303f381f2 |
| DB-RBAC-001 | 数据库设计 | docs/design/rbac/rbac-db-001-architecture-revised-v5.md | v1.10 | 2、4.1 | 6d86d22b4986 |
| UIUX-RBAC-001 | UI/UX 交互规范 | docs/design/rbac/rbac-uiux-001-admin-console.md | v1.4 | 2.1、4.2、4.3、5.4、7.2、7.3 | 006e406cb843 |

## 3. 生成区（工具写入，禁止手改）

生成区由 `docpack build` 写入上游上下文投影与校验值，禁止手工修改；上游变化后执行 `docpack refresh` 重建。

### 机器生成切片快照

<!-- SDLC:GENERATED:BEGIN -->
ctx: §1、§2、§2.1、§3、§4、§4.1、§4.2、§4.3、§5、§5.4、§6、§6.1、§7、§7.2、§7.3、§8、§8.2、§9、§11
> 离线可执行层：已内嵌上游上下文投影。
> 紧凑投影：按任务范围投影（AC/FR/规则/接口/表/页面/约束），去重去噪；完整上游见 §2。
> 受控追读层：仅 frontmatter `allow_upstream_read: true` 时可只读核对 §2 白名单；上游与快照不一致须立即停止并请求刷新，不得按新上游直接编码。
<!-- ctx:manifest
v=1 mode=focused scope=covers_ac complete=true budget=65536 total_bytes=61662
doc=PRD-100 path=docs/requirements/rbac/prd-100-rbac-framework.md v=v1.0 decl=5,6,8 sections=5 omitted=1,2,3,4,6,7,8,9,10,11,变更记录 doc_hash=62b25a8093862be3 slice_hash=bc9f257225bc841d bytes=1810
doc=MOD-AUDIT path=docs/requirements/rbac/audit/audit-mod.md v=v1.0 decl=4,7,9,11 sections=7,9,11 omitted=1,2,3,4,5,6,8,10,12,13,14,15,16,17,18,附录：业务侧验收核对要点 doc_hash=1b726f26609be276 slice_hash=08c17cea49a5f511 bytes=4851
doc=FEAT-AUDIT-01 path=docs/requirements/rbac/audit/audit-feat-01-audit-log.md v=v1.0 decl=4,6,7 sections=4,6 omitted=1,2,3,5,7,8,变更记录 doc_hash=23c95224feb15f13 slice_hash=b7bd10996ae26de5 bytes=1777
doc=TD-RBAC-001 path=docs/design/rbac/rbac-td-001-architecture-revised-v3.md v=v1.8 decl=4.1,4.2,6.1,8.2 sections=4.1,4.2,6.1,8.2 omitted=1,2,3,3.1,3.2,4,4.3,4.4,4.5,4.6,5,5.1,5.2,5.3,6,6.2,7,8,8.1,8.3,9,10,10.1,10.2,11,12,13,14,15,附录：设计核对清单 doc_hash=6e11a10d4fee0d5d slice_hash=05430cc74a975ad9 bytes=10090
doc=ADR-0006 path=docs/design/rbac/rbac-adr-0006-audit-consistency-revised-v2.md v=v1.4 decl=5 sections=5 omitted=1,2,3,4,6,变更记录 doc_hash=24d463f85fedae2e slice_hash=8474d2db10abd3c5 bytes=2267
doc=ADR-0009 path=docs/design/rbac/rbac-adr-0009-audit-partition-archive-revised.md v=v1.4 decl=5 sections=5 omitted=1,2,3,4,6,变更记录 doc_hash=108b919caee24d90 slice_hash=d3e42db0390dd93d bytes=1791
doc=API-RBAC-007 path=docs/design/rbac/rbac-api-007-audit-revised.md v=v1.1 decl=1,2,3 sections=2,2.1,OperationLogExportRequest,LoginLogExportRequest omitted=1,2.2,OperationLogItem,OperationLogPage,LoginLogItem,LoginLogPage,FullAccountRequest,FullAccountResult,2.3,3,4,变更记录 doc_hash=75aa139e344301ac slice_hash=63c113815c9c5e06 bytes=8485
doc=DB-RBAC-001 path=docs/design/rbac/rbac-db-001-architecture-revised-v5.md v=v1.10 decl=2,4.1 sections=2,4.1 omitted=1,1.1,1.2,1.3,1.4,3,3.1,3.2,4,4.2,5,6,6.1,6.2,6.3,6.4,7,7.1,7.2,7.3,7.4,8,8.1,8.2,8.3,9,9.1,9.2,9.3,9.4,9.5,10,变更记录 doc_hash=b2f62b881ec0d8f3 slice_hash=ac831277f2294a0c bytes=8244
doc=UIUX-RBAC-001 path=docs/design/rbac/rbac-uiux-001-admin-console.md v=v1.4 decl=2.1,4.2,4.3,5.4,7.2,7.3 sections=2.1,4.2,5.4,7.2,7.3 omitted=1,1.1,1.2,1.3,1.4,1.5,2,2.2,2.3,2.4,3,3.1,3.2,3.3,3.4,3.5,3.6,3.7,4,4.1,4.3,4.4,4.5,5,5.1,5.2,5.3,5.5,5.6,5.7,6,7,7.1,7.4,8,9,9.1,9.2,9.3,9.4,变更记录 doc_hash=819ca9410daf9c8d slice_hash=4b6915df74c8f3d7 bytes=22347
-->
<!-- ctx:PRD-100 -->
## 5. 全局业务规则
|编号|条件|结果|适用模块|
|---|---|---|---|
|GBR-01|已登录用户访问受保护操作，且当前用户未被授予对应权限标识，也不具有内置超级管理员角色|拒绝该操作并提示无权限，不返回目标数据|全部模块|
|GBR-02|发生登录成功、登录失败、退出登录、强制下线、管理写操作（含失败）、用户修改本人密码（含强制改密）、查看用户完整信息或审计日志导出|生成登录日志或操作审计记录，记录操作人、时间、来源地址、模块、操作类型、操作对象、结果、变更前后值或失败原因；强制下线同时生成一条登录日志与一条操作审计记录；日志保留不少于 180 天且不可通过管理界面修改或删除|全部模块|
|GBR-03|用户拥有一个或多个启用角色|用户数据范围为各启用角色数据范围的并集；任一启用角色数据范围为全部时用户数据范围为全部；无启用角色时数据范围为无|MOD-ROLE、MOD-DEPT|
|GBR-04|管理员修改安全策略参数并保存|新策略立即对新登录、新改密与新设置密码生效并记录审计；未配置时使用系统默认策略|MOD-AUTH、MOD-USER|
|GBR-05|发生密码设置、修改、重置或图形验证码生成与校验等敏感操作|登录日志与操作审计仅记录操作事实与结果，不记录密码明文、密文或哈希、图形验证码等敏感值|全部模块|
|GBR-06|系统完成初始化|存在根部门、内置超级管理员角色与初始超级管理员账号；内置超级管理员角色拥有全部权限且不可编辑、停用、删除；初始超级管理员账号归属根部门、关联内置超级管理员角色且不可删除、停用|MOD-AUTH、MOD-USER、MOD-ROLE、MOD-DEPT|
<!-- ctx:end -->
<!-- ctx:MOD-AUDIT -->
## 7. 业务规则清单
|编号|条件|结果|公式/精度/时区|
|---|---|---|---|
|BR-AUDIT-01-01|发生登录成功、登录失败、退出登录或强制下线|生成登录日志，记录账号、事件类型（登录成功、登录失败、退出登录、强制下线）、操作时间、来源地址、结果与失败原因（如有）；强制下线同时记录操作人|时间按操作时刻记录，时区 UTC+8|
|BR-AUDIT-01-02|发生管理写操作（新增、修改、删除、启停、授权变更、数据范围变更、密码重置、安全策略变更、强制下线）、用户修改本人密码（含首次登录或重置后强制改密）、查看用户完整信息或审计日志导出，无论成功或失败|生成操作审计记录，包含操作人、操作时间、来源地址、模块、操作类型、操作对象、结果、变更前后值与失败原因（如有）；变更前后值记录发生变化的字段值，失败操作记录失败原因|时间按操作时刻记录，时区 UTC+8|
|BR-AUDIT-01-03|记录密码设置、修改、重置或图形验证码生成与校验等敏感操作|登录日志与操作审计仅记录操作事实与结果，不记录密码明文、密文或哈希、图形验证码等敏感值|时间按操作时刻记录，时区 UTC+8|
|BR-AUDIT-01-04|任何用户尝试修改或删除审计日志或登录日志|审计日志与登录日志仅支持查询与导出，不提供修改与删除功能；尝试修改或删除被拒绝且日志内容保持不变，任何用户包括超级管理员均受此限制|时间按操作时刻记录，时区 UTC+8|
|BR-AUDIT-01-05|审计日志与登录日志产生后进入保留期|保留期限不少于 180 天；产生满 180 天（含）的日志仍可查询与导出，不得被删除或修改；超过 180 天后由运维按规范归档或清理|保留期按天计，时区 UTC+8|
|BR-AUDIT-01-06|查询或导出审计日志与登录日志|操作审计查询支持按时间范围、操作人、模块、操作类型、结果筛选；登录日志查询支持按账号、操作时间范围、来源地址、结果与事件类型（登录成功、登录失败、退出登录、强制下线）筛选；结果分页（页码从 1 开始）并按操作时间倒序排列；导出需具备导出权限，导出操作审计或登录日志的导出文件包含查询条件命中的记录，操作审计导出文件保留完整操作人账号，登录日志导出文件保留完整账号；导出操作本身生成一条操作类型为导出的审计记录并记录导出条件；无查询或导出权限时拒绝且不返回或生成数据，导出被拒绝时生成结果失败的操作审计|分页页码从 1 开始，时间按操作时刻记录，时区 UTC+8|
|BR-AUDIT-01-07|管理员查询审计日志界面，或查看完整操作人/登录账号|查询界面中登录账号与操作人账号默认按 PRD-100 第 8 节脱敏规则展示（首字符与末字符保留、中间替换为 ***，长度不足 3 时全部替换为 ***）；具备敏感数据查看权限的管理员可查看完整账号，查看行为记录操作审计（操作人、操作时间、来源地址、模块、操作类型查看用户完整信息、操作对象、结果）；审计日志导出文件中操作审计保留完整操作人账号、登录日志保留完整账号|脱敏按字符替换，时间按操作时刻记录，时区 UTC+8|
## 9. 非功能需求（业务口径）
- 安全：日志不可修改与删除；日志不包含密码、图形验证码等敏感值；查询与导出均校验权限；查询界面默认脱敏账号，查看完整账号须具备单独权限并留痕，导出文件保留完整操作人账号并记录导出审计。
- 性能：在 10 万条审计日志、50 个并发用户按时间范围查询的场景下，平均响应时间不超过 3 秒，失败率低于 1%（测量条件：压测统计平均耗时与失败比例）。
- 完整性：管理写操作、用户修改本人密码与查看用户完整信息成功与失败均产生审计记录；审计写入不因业务操作失败而遗漏失败记录。
## 11. 权限矩阵
|角色|权限项|数据范围|说明|
|---|---|---|---|
|超级管理员|全部审计权限项|全部日志|内置角色拥有全部权限，不可编辑、停用或删除|
|具备审计日志查询权限的管理员|登录日志与操作审计查询|全部日志|只读，不可修改或删除日志；查询界面默认脱敏账号|
|具备敏感数据查看权限的管理员|查看完整操作人与登录账号|全部日志|查看行为记录操作审计|
|具备审计日志导出权限的管理员|操作审计与登录日志导出|全部日志|导出文件保留完整操作人账号，导出操作本身记录审计|
|普通用户|无审计日志权限项|无|不可访问审计日志|
<!-- ctx:end -->
<!-- ctx:FEAT-AUDIT-01 -->
## 4. 功能需求
|编号|功能需求|优先级|
|---|---|---|
|FR-AUDIT-01-01|系统应记录登录成功、登录失败、退出登录与强制下线的登录日志，包含账号、事件类型（登录成功、登录失败、退出登录、强制下线）、操作时间、来源地址、结果与失败原因，强制下线同时记录操作人|P0|
|FR-AUDIT-01-04|系统应支持具备导出权限的管理员导出符合查询条件的操作审计或登录日志，导出文件包含查询条件命中的记录，操作审计导出文件保留完整操作人账号，登录日志导出文件保留完整账号；导出操作本身生成一条操作类型为导出的审计记录并包含导出条件，导出被拒绝时生成结果失败的操作审计|P0|
## 6. 验收标准
|编号|对应 FR|前提|操作|预期结果|类型|
|---|---|---|---|---|---|
|AC-AUDIT-01-01|FR-AUDIT-01-01|存在状态为启用的用户|用户登录成功后查询登录日志|新增一条登录日志，包含账号、事件类型登录成功、操作时间、来源地址与结果成功|正向|
|AC-AUDIT-01-02|FR-AUDIT-01-01|存在状态为启用的用户|用户提交不匹配密码导致登录失败后查询登录日志|新增一条登录日志，事件类型登录失败、结果失败且失败原因为密码错误|异常|
|AC-AUDIT-01-12|FR-AUDIT-01-04|管理员具备审计日志导出权限且存在匹配查询条件的操作审计与登录日志记录|管理员按查询条件分别导出操作审计与登录日志|两次导出均成功，导出文件包含查询条件命中的记录，操作审计导出文件保留完整操作人账号，登录日志导出文件保留完整账号；操作审计各新增一条操作类型为导出的记录并包含导出条件|正向|
<!-- ctx:end -->
<!-- ctx:TD-RBAC-001 -->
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
|MOD-AUDIT 操作审计|riccon-rbac-server|登录日志与操作审计记录、条件查询、同步流式导出、脱敏与完整账号查看、只追加与保留保护|audit_login_log、audit_operation_log|
部署单元为单一后端服务，不按模块拆分为独立服务，因此由 TD-RBAC-001 统一承载服务边界；后续数据库设计 DB 文档与 API 文档均以本方案单一服务为边界。所有数据表按上述模块独占，任何模块不得通过 SQL、Mapper 或实体直接读写其他模块的数据表；跨模块只能调用对方公开应用接口。
### 6.1 表清单与数据主权
全部 17 张表均为首版新增，无既有表修改；每张表仅由所属模块读写，其他模块经公开接口协作：
|表名|用途|数据主权模块|数据级别|业务唯一键、逻辑删除与保留基线|参照关系基线与备注|
|---|---|---|---|---|---|
|audit_operation_log|操作审计记录（只追加）|MOD-AUDIT|高敏感|无业务唯一键，仅追加；不提供修改删除入口，应用账号仅 INSERT/SELECT；保留不少于 180 天|无外键；按操作时间范围查询并按时间倒序|
|audit_login_log|登录日志记录（只追加）|MOD-AUDIT|高敏感|无业务唯一键，仅追加；不提供修改删除入口，应用账号仅 INSERT/SELECT；保留不少于 180 天|无外键；强制下线记录被下线账号与操作人|
数据分级依据《安全开发规范》3.1：公开、内部、敏感、高敏感四级；敏感与高敏感表在界面与导出按规则脱敏或校验单独权限，密码只存 BCrypt 散列、令牌与验证码只存摘要，高敏感审计日志按只追加与最小权限访问控制；系统不采集证件号、手机号、银行卡号等额外敏感信息，高敏感表存储保护结论为密码仅存不可逆 BCrypt 散列、会话令牌与验证码仅存摘要；数据库设计文档须在数据字典逐表标注并沿用本级别，细化存储保护与访问控制。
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
|数据篡改|修改角色权限、数据范围、菜单状态后权限未及时失效；篡改审计日志；越权修改他人数据；并发修改覆盖|每请求实时查询数据库当前授权状态，禁止授权缓存；所有按标识操作校验数据归属与数据范围；写接口幂等键与乐观锁 version 防重复/并发覆盖；业务写操作成功与审计同事务提交；审计表仅 INSERT/SELECT、应用账号无 UPDATE/DELETE 权限且不提供修改删除接口；审计失败路径重试与告警|MOD-ROLE、MOD-AUTH、各业务模块、MOD-AUDIT、平台支撑层|
|信息泄露|密码或验证码进入日志/响应/审计/导出；姓名与账号明文展示；敏感错误信息泄露内部细节；跨模块越权读表|密码仅 BCrypt 散列且不返回任何密码字段；日志与审计仅记录操作事实、结果与失败原因，不记录密码明文/密文/哈希与验证码；界面默认按规则脱敏，完整信息查看需单独权限并审计，审计查询默认脱敏，导出保留完整账号但需导出权限并审计；错误响应不含 SQL/堆栈/内部路径；跨模块禁止直接表访问并由 ArchUnit 校验；日志使用 trace_id 关联但输出过滤敏感字段|MOD-AUTH、MOD-USER、MOD-AUDIT、平台支撑层|
|拒绝服务|登录接口被高频请求压垮；验证码生成接口被刷；大导出拖垮内存；慢查询或连接耗尽；Redis 故障导致登录不可用|账号/IP 双维度登录频率限制拒绝超限请求并记日志；验证码生成按来源地址限流（默认 30 次/分钟）并限制单实例生成并发上限（默认 20），超限不生成图片；列表分页最大 pageSize 限制；导出流式输出并复用索引，导出前校验 366 天跨度与单用户 1 个/单实例 10 个并发上限，设置 300 秒总超时并在超时或客户端中断时中止查询、关闭游标并释放数据库连接、追加失败审计；数据库连接池与查询超时、慢查询监控；Redis 故障时登录/验证码链路失败关闭并告警，不降级绕过校验；来源地址按 §4.4 可信代理规则取值；单实例与数据库容量基线经压测验证；输入长度与必填校验|MOD-AUTH、MOD-AUDIT、平台支撑层|
|权限提升|普通用户访问管理接口、修改角色权限或查看他人敏感信息；前端隐藏按钮被绕过；初始超级管理员或内置角色被删除/停用/改权|每个受保护操作服务端校验权限标识，默认拒绝；内置超级管理员角色放行全部生效权限项；初始超级管理员与内置角色保护规则（不可停用/删除/编辑/改权）；数据范围过滤用户查询与写操作；完整信息查看与审计导出单独权限；前端按钮隐藏仅作体验控制，服务端始终复核；未授权与失败请求返回无权限且不返回目标数据并记审计|MOD-ROLE、MOD-USER、MOD-MENU、MOD-DEPT、MOD-CONFIG、MOD-AUDIT|
补充安全控制：
- 传输与会话：HTTPS 加密传输；令牌仅存于管理端内存，不写入 localStorage/sessionStorage；会话令牌高熵随机、数据库与 Redis 仅存 SHA-256 摘要；服务端配置安全响应头，前端输出编码防止 XSS，SQL 全部参数化防止注入（由 Java/前端编码规范与测试用例覆盖）。
- 数据保护与合规：仅采集账号、姓名、归属部门、角色、状态等必需信息，不采集手机号、证件号、银行卡号；密码只存 BCrypt 散列，会话令牌与验证码只存摘要；密码与验证码不落日志和导出；审计与登录日志保留不少于 180 天并禁止修改删除；用户删除时立即清除个人信息；个人信息不出境、不向第三方提供（无外部依赖）。
- 依赖与凭据：依赖版本锁定，构建执行依赖漏洞扫描；仅引入 MIT/Apache-2.0/BSD 等宽松许可证依赖；凭据经受控环境变量或密钥管理注入，至少每 180 天轮换，支持新旧凭据并存；流水线与文档凭据扫描禁止明文凭据入库。
- 业务项目接入身份偏离记录（按《接口设计规范》5.1）：首版业务项目后端调用底座仅携带用户令牌，不引入服务身份、接入方登记与接口白名单；详见 ADR-0008；补偿为仅企业内网开放、来源地址白名单、令牌仅经 HTTPS 请求头与前端内存/后端请求上下文持有（不写浏览器持久存储、不入 URL/日志）、接入规范维护接入方清单与可调用范围、来源地址与用户标识写入访问/审计日志、异常调用与越权尝试告警；下一版本评估补齐服务身份与接口白名单。
<!-- ctx:end -->
<!-- ctx:ADR-0006 -->
## 5. 影响与约束
- 性能：成功路径增加一次审计插入，事务时长需控制在 1 秒内并避免远程调用；失败路径独立事务增加连接占用，需控制重试次数并告警；审计查询依赖时间分区裁剪与匹配索引，在在线窗口峰值约 2,150 万条（6 个完整月加当月最长约 215 天；1,800 万条/180 天作为常规基线）、50 并发按时间范围查询并覆盖跨月分区裁剪与深翻页（游标分页）场景下平均响应≤3 秒、失败率<1%，10 万条规模作为回归基线；导出受 366 天跨度、单用户 1 个/单实例 10 个并发上限与 300 秒总时长约束，超时或客户端中断时立即释放数据库连接，防止连接池与数据库资源耗尽。
- 一致性：管理写成功与审计原子提交；失败审计独立事务不保证与业务“同一瞬间”，但必须完整记录失败结果与原因；强制下线的 auth_session 状态、登录日志与操作审计在同一 MySQL 本地事务原子提交，任一写入失败整体回滚并返回失败，不再采用分别落库与单方失败补偿（Redis 活跃索引清理失败仍按 ADR-0003 §3 有限重试、P1 告警与待补偿）；无业务事务的独立审计留痕重试 3 次仍失败时按失败关闭处理，不返回敏感数据、不开始流式输出并记录 ERROR 日志与 P1 告警。
- 容量与运维：登录日志与操作审计 180 天约 1,800 万条、在线窗口峰值约 2,150 万条（6 个完整月加当月最长约 215 天，按每日 10 万条上限），必须采用月度分区、索引设计、运维归档清理与容量监控；应用账号无修改删除权限，运维归档账号独立并受最小权限控制；日志保留与清理不得删除满 180 天的记录。
- 安全与隐私：日志中不记录密码、验证码、令牌与凭据；查询默认脱敏、完整账号查看与导出均需单独权限并留痕；导出文件含完整账号需按敏感数据管理与访问控制，不在浏览器持久缓存。
- 前端与接口：导出使用文件下载而非 JSON 包络，API 文档需明确该例外与响应头、权限、筛选条件与错误语义；前端不得将导出文件长期存储，需提示导出行为被审计。
<!-- ctx:end -->
<!-- ctx:ADR-0009 -->
## 5. 影响与约束
- 数据库设计约束：数据库设计文档必须细化两张日志表的分区定义、分区维护脚本、复合索引（至少覆盖操作时间与查询过滤字段、操作时间 + 主键排序/游标）、BIGINT UNSIGNED 雪花 ID 主键与包含分区列的复合主键/唯一键；带时间范围查询与默认全部在线分区查询需通过执行计划验证分区裁剪与排序索引。
- 接口与前端约束：IF-AUDIT-01 与 IF-AUDIT-02 需同时支持浅翻页 pageNum/pageSize（偏移≤10000）与深翻页 cursor/next_cursor，响应包含 total 与下一页游标；API 文档定义 cursor 与 next_cursor 字段及深度超限/参数错误语义（未传 cursor 且偏移 >10000 返回分页参数错误、不自动切换游标）；前端列表须在接近偏移量 10000 上限前改用浅页响应 nextCursor 游标翻页并提示缩小时间范围。
- 运维约束：每月提前创建后续月份分区、按月归档超 180 天分区并核对归档完整性后清理；归档文件加密与访问审批、归档查询恢复流程写入运维手册与隐私运维说明；分区数量、最老日志时间与磁盘容量需监控告警。
- 性能约束：按在线窗口峰值约 2,150 万行（6 个完整月加当月最长约 215 天，按每日 10 万条上限；1,800 万行/180 天作为常规基线）与 50 并发时间范围查询压测，平均响应≤3 秒、失败率<1%，覆盖跨月分区裁剪与深翻页；10 万条作为回归基线；未达目标时按数据库设计优化索引或调整分区，不改变已定分片键。
- 不可回滚性：分区键在评审后不得随意变更；归档清理不可逆，必须先完成归档校验与备份，清理操作记录在运维手册与发布/巡检记录中。
<!-- ctx:end -->
<!-- ctx:API-RBAC-007 -->
## 2. 接口详情
### 2.1 统一响应信封
|字段|类型|可空|说明|
|---|---|---|---|
|code|integer|否|业务结果码：0 表示成功，非 0 为六位整数错误码（如 100001）|
|message|string|否|结果说明，成功时为 success；失败时为具体失败原因|
|data|object\|null|是|业务数据载荷，失败或无数据时为 null|
|traceId|string|否|链路追踪标识，与响应头 X-Trace-Id 关联|
#### API-RBAC-007-03 操作审计导出（同步流式 CSV）
- 接口项：IF-AUDIT-03；方法与路径：POST /v1/audit/operation-logs/export；operationId：exportOperationLogs
- 幂等：豁免幂等键（x-idempotent: false）：同步流式 CSV 文件下载不可重放，且导出前必须先写一条导出成功审计记录作为开始即留痕
- 请求参数：无
- 请求体：OperationLogExportRequest（字段见 2.2；Content-Type: application/json）
- 响应：响应 HTTP 200，Content-Type 为 text/csv; charset=UTF-8，Content-Disposition 为 attachment; filename="operation-logs.csv"；非统一 JSON 信封（接口设计规范 3.1 文件下载例外）。CSV 首行为表头，操作人账号保留完整值。权限与查询预检通过后、开始流式输出前，先以独立 MySQL 事务写入一条 operationType=EXPORT、resultStatus=SUCCESS、extraInfo 含导出条件的审计记录（最多重试 3 次）；该审计写入仍失败时不得开始流式输出，返回 HTTP 500 JSON 信封与 170003，并记录 ERROR 日志与 P1 告警；无权限、参数非法或并发超限等预检拒绝返回对应 4xx/429 JSON 信封并尝试写一条 FAILURE 导出审计（写入失败不改变原拒绝响应，记录 ERROR 日志与 P1 告警）；流异常、超时或客户端中断追加一条 FAILURE 导出审计（追加失败记录 ERROR 日志与 P1 告警）。
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、170001（400 时间范围不合法）、170003（500 导出失败）、170004（429 导出并发超限，请稍后重试）
- 行为说明：同步流式导出符合筛选条件的操作审计记录；边查询边写出，不将全量记录一次性载入内存。导出约束：startTime 与 endTime 须同时提供或同时省略（仅提供其一、startTime 不早于 endTime 或跨度超过 366 天返回 HTTP 400 与 170001），两者均省略表示当前全部在线分区；单用户同一时刻进行中的导出最多 1 个（操作审计导出与登录日志导出合并计数），单实例全局同时进行中的导出最多 10 个，超限返回 HTTP 429 与 170004 且不开始导出；单次导出总时长上限 300 秒，超时或客户端中断时中止查询、关闭游标并立即归还数据库连接，随后追加 FAILURE 导出审计。操作审计导出文件保留完整操作人账号，导出条件写入 extraInfo。请求体对象必填，无筛选条件（全部字段省略）时须传空对象 {}（不得省略请求体）。
#### API-RBAC-007-04 登录日志导出（同步流式 CSV）
- 接口项：IF-AUDIT-04；方法与路径：POST /v1/audit/login-logs/export；operationId：exportLoginLogs
- 幂等：豁免幂等键（x-idempotent: false）：同步流式 CSV 文件下载不可重放，且导出前必须先写一条导出成功审计记录作为开始即留痕
- 请求参数：无
- 请求体：LoginLogExportRequest（字段见 2.2；Content-Type: application/json）
- 响应：响应 HTTP 200，Content-Type 为 text/csv; charset=UTF-8，Content-Disposition 为 attachment; filename="login-logs.csv"；非统一 JSON 信封（接口设计规范 3.1 文件下载例外）。CSV 首行为表头，登录账号保留完整值。权限与查询预检通过后、开始流式输出前，先以独立 MySQL 事务写入一条 operationType=EXPORT、resultStatus=SUCCESS、extraInfo 含导出条件的审计记录（最多重试 3 次）；该审计写入仍失败时不得开始流式输出，返回 HTTP 500 JSON 信封与 170003，并记录 ERROR 日志与 P1 告警；无权限、参数非法或并发超限等预检拒绝返回对应 4xx/429 JSON 信封并尝试写一条 FAILURE 导出审计（写入失败不改变原拒绝响应，记录 ERROR 日志与 P1 告警）；流异常、超时或客户端中断追加一条 FAILURE 导出审计（追加失败记录 ERROR 日志与 P1 告警）。
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、170001（400 时间范围不合法）、170003（500 导出失败）、170004（429 导出并发超限，请稍后重试）
- 行为说明：同步流式导出符合筛选条件的登录日志记录；边查询边写出，不将全量记录一次性载入内存。导出约束：startTime 与 endTime 须同时提供或同时省略（仅提供其一、startTime 不早于 endTime 或跨度超过 366 天返回 HTTP 400 与 170001），两者均省略表示当前全部在线分区；单用户同一时刻进行中的导出最多 1 个（操作审计导出与登录日志导出合并计数），单实例全局同时进行中的导出最多 10 个，超限返回 HTTP 429 与 170004 且不开始导出；单次导出总时长上限 300 秒，超时或客户端中断时中止查询、关闭游标并立即归还数据库连接，随后追加 FAILURE 导出审计。导出文件保留完整登录账号与强制下线操作人账号，导出条件写入 extraInfo。请求体对象必填，无筛选条件（全部字段省略）时须传空对象 {}（不得省略请求体）。
#### OperationLogExportRequest
操作审计导出筛选条件；请求体对象必填，全部字段可选，无筛选条件时须传空对象 {}（省略请求体按请求体缺失返回 400 与 100001）；省略 startTime 与 endTime 表示当前全部在线分区；startTime 与 endTime 须同时提供或同时省略，同时提供时 startTime 早于 endTime 且跨度不超过 366 天，否则返回 HTTP 400 与 170001
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|startTime|string|否|否|起始操作时间（含，ISO 8601 带 +08:00 偏移）；须与 endTime 同时提供或同时省略，仅提供其一时返回 HTTP 400 与 170001|
|endTime|string|否|否|结束操作时间（不含，ISO 8601 带 +08:00 偏移）；须与 startTime 同时提供或同时省略，同时提供时 startTime 必须早于 endTime 且时间跨度不超过 366 天，否则返回 HTTP 400 与 170001|
|operatorAccount|string|否|否|操作人账号精确筛选|
|moduleType|string(AUTH/USER/ROLE/MENU/DEPT/CONFIG/AUDIT)|否|否|模块类型筛选|
|operationType|string(CREATE/UPDATE/DELETE/ENABLE/DISABLE/ASSIGN_PERMISSION/UPDATE_DATA_SCOPE/RESET_PASSWORD/UPDATE_SECURITY_POLICY/FORCE_LOGOUT/CHANGE_PASSWORD/VIEW_FULL_INFO/EXPORT)|否|否|操作类型筛选|
|resultStatus|string(SUCCESS/FAILURE)|否|否|结果筛选|
#### LoginLogExportRequest
登录日志导出筛选条件；请求体对象必填，全部字段可选，无筛选条件时须传空对象 {}（省略请求体按请求体缺失返回 400 与 100001）；省略 startTime 与 endTime 表示当前全部在线分区；startTime 与 endTime 须同时提供或同时省略，同时提供时 startTime 早于 endTime 且跨度不超过 366 天，否则返回 HTTP 400 与 170001
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|startTime|string|否|否|起始操作时间（含，ISO 8601 带 +08:00 偏移）；须与 endTime 同时提供或同时省略，仅提供其一时返回 HTTP 400 与 170001|
|endTime|string|否|否|结束操作时间（不含，ISO 8601 带 +08:00 偏移）；须与 startTime 同时提供或同时省略，同时提供时 startTime 必须早于 endTime 且时间跨度不超过 366 天，否则返回 HTTP 400 与 170001|
|loginAccount|string|否|否|登录账号精确筛选|
|sourceIp|string|否|否|来源地址精确筛选|
|resultStatus|string(SUCCESS/FAILURE)|否|否|结果筛选|
|eventType|string(LOGIN_SUCCESS/LOGIN_FAILURE/LOGOUT/FORCE_LOGOUT)|否|否|事件类型筛选|
<!-- ctx:end -->
<!-- ctx:DB-RBAC-001 -->
## 2. 表清单
全部 17 张表均为首版新增业务表；每张表仅由所属模块读写，无数据库外键与级联。DDL 中的表/字段注释与 §3、§4 保持一致。数据库 riccon_rbac 另由 Flyway 迁移工具创建 1 张迁移元数据表 flyway_schema_history（非业务表，结构由 Flyway 管理，不纳入本表清单与 17 张业务表 DDL；权限与回滚见 §8、§9）。
|表名|用途|
|---|---|
|audit_operation_log|MOD-AUDIT；操作审计记录，只追加，按操作时间月度分区（高敏感）|
|audit_login_log|MOD-AUDIT；登录日志记录，只追加，按操作时间月度分区（高敏感）|
### audit_operation_log 表结构
```sql
CREATE TABLE audit_operation_log (
  id BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花算法生成，跨分区全局唯一',
  operate_time DATETIME(3) NOT NULL COMMENT '操作时间（UTC+8），分区键',
  operator_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '操作人用户标识，系统或未登录场景为 0',
  operator_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '操作人账号快照，导出保留完整账号，查询界面默认脱敏',
  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '来源地址',
  module_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '模块类型：1 认证与会话 auth，2 用户管理 user，3 角色与授权 role，4 菜单与权限项 menu，5 部门管理 dept，6 系统配置 config，7 操作审计 audit（应用必须显式写入，默认值仅兜底）',
  operation_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '操作类型：1 新增，2 修改，3 删除，4 启用，5 停用，6 授权变更，7 数据范围变更，8 重置密码，9 安全策略变更，10 强制下线，11 修改本人密码，12 查看用户完整信息，13 审计导出（应用必须显式写入，默认值仅兜底）',
  target_type TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '操作对象类型：1 用户 user，2 角色 role，3 菜单或按钮权限项 menu，4 部门 dept，5 字典类型 dict_type，6 字典项 dict_item，7 参数 param，8 安全策略 security_policy，9 审计日志 audit_log，10 会话 session（应用必须显式写入，默认值仅兜底）',
  target_id VARCHAR(64) NOT NULL DEFAULT '' COMMENT '操作对象标识',
  target_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '操作对象名称快照；对象为 user 时记录真实姓名/登录账号（展示层脱敏），禁写密码、验证码、令牌等凭据',
  result_status TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '结果：1 成功，2 失败（应用必须显式写入，默认值 2 仅防误记成功）',
  change_before VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '变更前值快照，紧凑 JSON 文本，仅记录发生变化字段的真实业务值，超长按字段级摘要加截断标记，禁写密码、密码散列、验证码、令牌等凭据',
  change_after VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '变更后值快照，口径同 change_before（记录真实非凭据值，展示层脱敏）',
  extra_info VARCHAR(4000) NOT NULL DEFAULT '' COMMENT '扩展信息快照，如导出查询条件 JSON 文本（记录真实条件，展示层脱敏），禁写密码、验证码、令牌等凭据',
  failure_reason VARCHAR(500) NOT NULL DEFAULT '' COMMENT '失败原因，仅失败记录填写',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8），仅插入时写入',
  PRIMARY KEY (id, operate_time),
  KEY idx_audit_operation_log_operate_time_id (operate_time, id),
  KEY idx_audit_operation_log_operator_account_operate_time_id (operator_account, operate_time, id),
  KEY idx_audit_operation_log_operation_type_operate_time_id (operation_type, operate_time, id),
  KEY idx_audit_operation_log_module_type_operate_time_id (module_type, operate_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='操作审计记录（MOD-AUDIT，高敏感，只追加，按操作时间月度分区）'
PARTITION BY RANGE COLUMNS(operate_time) (
  PARTITION p202606 VALUES LESS THAN ('2026-07-01 00:00:00.000'),
  PARTITION p202607 VALUES LESS THAN ('2026-08-01 00:00:00.000'),
  PARTITION p202608 VALUES LESS THAN ('2026-09-01 00:00:00.000'),
  PARTITION p202609 VALUES LESS THAN ('2026-10-01 00:00:00.000'),
  PARTITION p202610 VALUES LESS THAN ('2026-11-01 00:00:00.000'),
  PARTITION p202611 VALUES LESS THAN ('2026-12-01 00:00:00.000'),
  PARTITION p202612 VALUES LESS THAN ('2027-01-01 00:00:00.000'),
  PARTITION p202701 VALUES LESS THAN ('2027-02-01 00:00:00.000'),
  PARTITION p202702 VALUES LESS THAN ('2027-03-01 00:00:00.000'),
  PARTITION p202703 VALUES LESS THAN ('2027-04-01 00:00:00.000')
);
```
### audit_login_log 表结构
```sql
CREATE TABLE audit_login_log (
  id BIGINT UNSIGNED NOT NULL COMMENT '主键，雪花算法生成，跨分区全局唯一',
  operate_time DATETIME(3) NOT NULL COMMENT '操作时间（UTC+8），分区键',
  login_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '登录账号快照，含被强制下线账号，查询界面默认脱敏，导出保留完整账号',
  event_type TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '事件类型：1 登录成功，2 登录失败，3 退出登录，4 强制下线（应用必须显式写入，默认值 2 仅防误记成功）',
  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '来源地址',
  result_status TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '结果：1 成功，2 失败（应用必须显式写入，默认值 2 仅防误记成功）',
  failure_reason VARCHAR(500) NOT NULL DEFAULT '' COMMENT '失败原因，仅失败记录填写',
  operator_id BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '强制下线操作人用户标识，其他事件为 0',
  operator_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '强制下线操作人账号快照，其他事件为空串',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8），仅插入时写入',
  PRIMARY KEY (id, operate_time),
  KEY idx_audit_login_log_operate_time_id (operate_time, id),
  KEY idx_audit_login_log_login_account_event_type_operate_time_id (login_account, event_type, operate_time, id),
  KEY idx_audit_login_log_source_ip_operate_time_id (source_ip, operate_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='登录日志记录（MOD-AUDIT，高敏感，只追加，按操作时间月度分区）'
PARTITION BY RANGE COLUMNS(operate_time) (
  PARTITION p202606 VALUES LESS THAN ('2026-07-01 00:00:00.000'),
  PARTITION p202607 VALUES LESS THAN ('2026-08-01 00:00:00.000'),
  PARTITION p202608 VALUES LESS THAN ('2026-09-01 00:00:00.000'),
  PARTITION p202609 VALUES LESS THAN ('2026-10-01 00:00:00.000'),
  PARTITION p202610 VALUES LESS THAN ('2026-11-01 00:00:00.000'),
  PARTITION p202611 VALUES LESS THAN ('2026-12-01 00:00:00.000'),
  PARTITION p202612 VALUES LESS THAN ('2027-01-01 00:00:00.000'),
  PARTITION p202701 VALUES LESS THAN ('2027-02-01 00:00:00.000'),
  PARTITION p202702 VALUES LESS THAN ('2027-03-01 00:00:00.000'),
  PARTITION p202703 VALUES LESS THAN ('2027-04-01 00:00:00.000')
);
```
### 4.1 索引清单
|索引名|表|字段|类型|
|---|---|---|---|
|idx_audit_operation_log_operate_time_id|audit_operation_log|operate_time, id|普通索引|
|idx_audit_operation_log_operator_account_operate_time_id|audit_operation_log|operator_account, operate_time, id|普通索引|
|idx_audit_operation_log_operation_type_operate_time_id|audit_operation_log|operation_type, operate_time, id|普通索引|
|idx_audit_operation_log_module_type_operate_time_id|audit_operation_log|module_type, operate_time, id|普通索引|
|idx_audit_login_log_operate_time_id|audit_login_log|operate_time, id|普通索引|
|idx_audit_login_log_login_account_event_type_operate_time_id|audit_login_log|login_account, event_type, operate_time, id|普通索引|
|idx_audit_login_log_source_ip_operate_time_id|audit_login_log|source_ip, operate_time, id|普通索引|
<!-- ctx:end -->
<!-- ctx:UIUX-RBAC-001 -->
### 2.1 全局交互规则
- **页面结构与主操作**：每页有且只有一个 H1 与一个主要操作按钮（位于页头右侧；无权限时主操作隐藏，此时页面无主按钮）；每页顶部先说明页面目的，再展示与当前任务直接相关的信息和操作；危险操作使用危险色且不与主操作相邻；行内操作使用文字按钮并始终可见，不依赖悬停出现。
- **反馈时限**：任何操作触发后 100 毫秒内出现可见状态变化（按下、聚焦、选中、加载指示）；预计超过 1 秒的异步动作显示加载指示并禁用重复触发；预计超过 3 秒的动作（导出 CSV、超大列表加载）显示进度或说明文字；成功结果使用 4 秒自动消失的轻提示（role="status"）并同步界面变化；失败与需要用户处理的信息使用页内或弹窗内的持久提示（role="alert"），说明发生了什么与下一步动作，不自动消失。加载期间禁止重复触发并保留用户输入。
- **表单规则**：标签统一置于字段上方并始终可见，必填字段使用星号标记（aria-hidden="true"）并设置 required / aria-required="true"；失焦执行单字段校验，提交执行全量校验；错误显示在对应字段旁并说明修正方法，同时在错误摘要中汇总；提交失败保留全部输入并将焦点移至错误摘要；离开有未保存修改的抽屉、页面或切换角色抽屉标签前弹出确认框「放弃未保存的修改？」（默认焦点「继续编辑」）；密码字段使用 type="password" 与正确的 autocomplete，允许密码管理器与粘贴，禁止回显到提示、URL、日志或浏览器存储。
- **防重复提交、幂等与并发**：所有写操作提交期间按钮禁用并带加载指示与 aria-busy="true"，提交中不可通过 Esc 或遮罩关闭弹窗；非豁免写接口携带请求头 Idempotency-Key（8 至 64 字符），每次用户新提交生成新键（如随机 UUID 或等长随机串），仅网络失败重试同一请求体时复用原键，成功后清理；前端不得将幂等键展示在界面或写入 URL。若响应头 Idempotent-Replay: true，视为重放响应而非本次新操作生效：普通写操作提示「该请求已处理（重放响应），未重复执行操作。」并刷新数据；修改密码/重置密码/新增用户的重放提示「本次提交此前已处理，未再次执行该操作；密码类操作请以重新登录验证结果为准。」且不得宣称新密码已生效。编辑、状态、分配、数据范围与删除请求携带当前 version；409 且错误码 100005 统一按资源状态冲突处理：带 version 的表单/列表写操作提示「数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。」并提供「刷新数据」按钮（刷新后重新回填最新值）；无编辑输入的确认类操作（删除、停用等）去掉「你的输入已保留」并提示刷新列表确认最新状态；无 version 的写操作（新增表单、强制下线、修改密码等）按各页专用文案处理，其中新增表单提示「请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。」且不显示「刷新数据」按钮；409 且错误码 100006 时提示「请求参数与上次提交不一致，请关闭后重新操作。」；网络异常或超时提示「网络异常，未能完成请求。请检查网络后重试。」并提供重试。
- **审计日志分页规则（P11）**：浅翻页使用 pageNum 与 pageSize，仅当目标页偏移量 (pageNum-1)*pageSize 不超过 10000 时提供页码；响应 total 不超过 10000 返回精确值，totalCapped=true（total=10001）时显示「共 10,000+ 条（封顶）」。当 totalCapped=true 或下一页偏移将超过 10000 时，显示「下一页（游标）」按钮：点击后仅传 cursor=nextCursor 与 pageSize（不同时传 pageNum 大于 1）进入游标模式；游标模式显示提示「结果超过 10,000 条，已使用游标分页继续查看。」，提供「下一页（游标）」「上一页（游标）」（基于当前页面会话内保存的游标历史）与「回到第 1 页」（恢复浅翻页 pageNum=1）；nextCursor 为 null 时「下一页（游标）」禁用并提示「已到末页」。若接口返回 400 且错误码 170002，提示「分页参数不合法或游标已失效，请回到第 1 页重新查询。」并提供「回到第 1 页」；若返回 400 且错误码 170001，按时间范围错误提示。
- **时间与显示格式**：界面时间统一按 UTC+8 显示为 YYYY-MM-DD HH:mm:ss；提交接口时转换为带 +08:00 偏移的 ISO 8601 字符串；时间范围筛选的开始时间包含、结束时间不包含，界面在筛选区说明「开始时间（含）」「结束时间（不含）」；未指定时间范围时按接口口径查询当前全部在线日志分区，界面提示「未指定时间范围时查询当前全部在线日志分区；结束时间不包含在本查询内。」。
- **数据掩码与敏感信息**：用户姓名、登录账号与审计账号在列表与详情中默认脱敏：登录账号保留首字符与末字符、中间替换为 ***，长度不足 3 时全部显示 ***（如 z***n、ab 显示为 ***）；姓名保留首字符、其余替换为 *（如 张*）；审计操作审计 targetName 对象为用户时按姓名脱敏（如 张*），姓名为空时回退为账号脱敏；变更前后值与扩展信息由服务端脱敏后返回，前端只读展示不还原。完整信息/完整账号仅在用户主动点击具备权限的按钮后经授权接口获取，仅显示在弹窗/抽屉内且关闭即清除，不缓存、不写入本地存储、不进入日志或 Toast；查看动作自带审计提示。密码、验证码、令牌永远不以明文显示、不回显、不写入前端日志或持久存储。
- **确认对话框统一规则（Q-UIUX-08）**：删除用户/角色/菜单节点/部门/字典类型/字典项/参数、停用用户/角色/菜单节点/参数、重置用户密码、强制下线、导出 CSV、退出登录、放弃未保存修改均使用模态确认；标题包含操作对象名称，正文说明后果与是否可恢复；确认按钮使用动词（如「删除用户」「停用角色」「重置密码」「强制下线」「导出 CSV」「退出登录」），危险或不可逆操作使用危险色；取消按钮固定为「取消」（放弃未保存场景为「继续编辑」）；打开时默认焦点在取消/继续编辑按钮，Tab 在弹窗内循环，Esc 仅在非提交中可关闭，关闭后焦点返回触发元素；启用、保存、查询类操作不弹确认框，提交后给出加载与结果反馈。
### 4.2 页面 10 状态标注表
|页面|初始加载|加载中|空数据|部分数据|加载失败|无权限|只读|禁用|长文本|超长列表|
|---|---|---|---|---|---|---|---|---|---|---|
|P11A 操作审计|元素：内容区启动态；操作：无；文案：「正在校验会话并加载权限…」|元素：页头、标签页与只读提示可见，筛选禁用，表格 6 行骨架；操作：等待；文案：无障碍文本「正在加载操作审计记录…」|元素：表格空状态卡；无筛选「暂无操作审计记录」+「管理写操作、改密、查看完整信息与导出等事件会记录在这里。」；有筛选「没有符合条件的操作审计记录」+「调整或清除筛选条件后重试。」+「清除全部筛选」|不适用：单次分页或游标查询整体返回，无独立局部数据块；失败按加载失败处理。|元素：整页错误状态卡；操作：「重试」「返回上一个可用页面」；文案：「操作审计加载失败。请稍后重试；若持续失败请联系管理员。」|元素：403 状态视图；操作：「返回上一个可用页面」「退出登录」；文案：「无权限访问。当前账号缺少审计日志查询权限（sys:audit:query）。」|元素：日志本为只读，顶部只读提示条，无编辑删除按钮；导出按钮按 sys:audit:export 显示或隐藏；详情抽屉只读；操作：筛选、查看详情、导出（有权限时）；文案：「审计日志仅支持查询与导出，不提供修改或删除。」|不适用：日志只读不可改删，导出与完整账号查看仅受权限控制（无权限隐藏），无其他禁用场景。|元素：超长操作对象名、失败原因、JSON 快照在表格与详情抽屉内换行完整显示；操作：复制 JSON（仅复制当前脱敏文本）；文案：不截断，空快照显示「无快照数据」。|元素：totalCapped=true 时显示「共 10,000+ 条（封顶）」；超限后提供「下一页（游标）」「回到第 1 页」；表格仅当前页；操作：浅翻页、游标翻页、每页条数、筛选；文案：「结果超过 10,000 条，已使用游标分页继续查看。」；nextCursor=null 时下一页禁用并提示「已到末页」。|
|P11B 登录日志|元素：内容区启动态；操作：无；文案：「正在校验会话并加载权限…」|元素：页头、标签页与只读提示可见，筛选禁用，表格 6 行骨架；操作：等待；文案：无障碍文本「正在加载登录日志…」|元素：表格空状态卡；无筛选「暂无登录日志」+「用户登录、退出或被强制下线后会记录在此。」；有筛选「没有符合条件的登录日志」+「调整或清除筛选条件后重试。」+「清除全部筛选」|不适用：单次分页或游标查询整体返回，无独立局部数据块；失败按加载失败处理。|元素：整页错误状态卡；操作：「重试」「返回上一个可用页面」；文案：「登录日志加载失败。请稍后重试；若持续失败请联系管理员。」|元素：403 状态视图；操作：「返回上一个可用页面」「退出登录」；文案：「无权限访问。当前账号缺少审计日志查询权限（sys:audit:query）。」|元素：只读提示条，无编辑删除按钮；导出按钮按权限显示或隐藏；详情抽屉只读；操作：筛选、查看详情、导出（有权限时）；文案：「登录日志仅支持查询与导出，不提供修改或删除。」|不适用：登录日志只读不可改删，导出与完整账号查看仅受权限控制（无权限隐藏）。|元素：超长账号、来源地址、失败原因在表格与抽屉内完整换行；操作：复制详情文本；文案：不截断。|元素：totalCapped=true 时「共 10,000+ 条（封顶）」，提供「下一页（游标）」「回到第 1 页」；操作：浅翻页、游标翻页、每页条数、筛选；文案：「结果超过 10,000 条，已使用游标分页继续查看。」；nextCursor=null 时下一页禁用。|
### 5.4 在线会话、安全策略、字典、参数与审计文案
|编号|场景|文案|关联需求/错误码|
|---|---|---|---|
|C-A-01|默认|H1「审计日志」；说明「查询操作审计与登录日志；日志仅支持查询与导出，不提供修改或删除。」；主按钮「导出 CSV」；只读提示「审计日志仅支持查询与导出，不提供修改或删除（含超级管理员）；保留期限不少于 180 天；查询结果中的账号默认脱敏。」；标签「操作审计」「登录日志」|FR-AUDIT-01-05/06、BR-AUDIT-01-04/07|
|C-A-02|标签与提示|「开始时间（含）」「结束时间（不含）」「操作人账号」（占位「精确匹配」）、「模块」（全部/认证与会话/用户管理/角色管理/菜单管理/部门管理/系统配置/审计日志）、「操作类型」（全部/新增/修改/删除/启用/停用/分配权限/配置数据范围/重置密码/修改安全策略/强制下线/修改密码/查看完整信息/导出）、「结果」（全部/成功/失败）；按钮「查询」「清除全部筛选」；时间提示「未指定时间范围时查询当前全部在线日志分区；结束时间不包含在本查询内。」；排序「排序：操作时间降序，最新在前」|FR-AUDIT-01-03、BR-AUDIT-01-06、API-RBAC-007-01|
|C-A-03|标签与提示|「登录账号」（占位「精确匹配」）、「开始时间（含）」「结束时间（不含）」、「来源地址」（占位「精确匹配」）、「事件类型」（全部/登录成功/登录失败/退出登录/强制下线）、「结果」（全部/成功/失败）；按钮与时间提示同 C-A-02|FR-AUDIT-01-03、API-RBAC-007-02|
|C-A-04|表头与空态|表头「操作时间」「操作人」「模块」「操作类型」「操作对象」「结果」「操作」；结果徽标「成功」「失败」；按钮「详情」；空库「暂无操作审计记录」+「管理写操作、改密、查看完整信息与导出等事件会记录在这里。」；筛选空「没有符合条件的操作审计记录」+「调整或清除筛选条件后重试。」+「清除全部筛选」|FR-AUDIT-01-02/03、6.4|
|C-A-05|表头与空态|表头「操作时间」「登录账号」「事件类型」「来源地址」「结果」「失败原因」「操作人」「操作」；事件徽标「登录成功」「登录失败」「退出登录」「强制下线」；操作人为空显示「—」；空库「暂无登录日志」+「用户登录、退出或被强制下线后会记录在此。」；筛选空「没有符合条件的登录日志」+「调整或清除筛选条件后重试。」+「清除全部筛选」|FR-AUDIT-01-01/03、6.4|
|C-A-06|分页文案|「共 {total} 条」；封顶「共 10,000+ 条（封顶）」；游标提示「结果超过 10,000 条，已使用游标分页继续查看。」；按钮「上一页」「下一页」「下一页（游标）」「上一页（游标）」「回到第 1 页」；无下一页禁用并说明「已到末页」；每页条数标签「每页条数」；分页错误「分页参数不合法或游标已失效，请回到第 1 页重新查询。」|FR-AUDIT-01-03、170002、API-RBAC-007|
|C-A-07|标题与字段|操作审计标题「操作审计详情」；登录日志标题「登录日志详情」；只读提示「只读详情：日志不可修改或删除。」；操作审计字段「日志标识」「操作时间」「操作人」「来源地址」「模块」「操作类型」「操作对象」「操作对象类型」「操作对象标识」「结果」「失败原因」「变更前值」「变更后值」「扩展信息」；登录日志字段「日志标识」「操作时间」「登录账号」「事件类型」「来源地址」「结果」「失败原因」「操作人（强制下线）」「操作人账号」；无快照「无快照数据」；按钮「查看完整操作人账号」「查看完整账号」；关闭按钮可访问名称「关闭详情抽屉」|FR-AUDIT-01-01/02/06、9.1|
|C-A-08|加载、成功、失败|加载「正在获取完整账号…」；成功「完整账号已显示；本次查看已记录操作审计（操作类型：查看完整信息）。」；无权限「无权限查看完整账号，本次尝试将记录失败操作审计。」；资源不存在「未找到对应日志，可能已超出在线查询范围。」；审计写入失败「操作审计记录写入失败，未返回完整账号，请稍后重试。」|FR-AUDIT-01-06、BR-AUDIT-01-07、100003/100004/100008|
|C-A-09|确认框|标题「导出操作审计记录？」；正文「将按当前筛选条件导出匹配的记录（CSV）：{筛选摘要或「未设置筛选条件：导出当前全部在线保留期内的记录」}。导出文件保留完整操作人账号；开始导出即尝试写入导出成功审计，写入失败时不开始导出；若导出中断会尝试追加失败审计，且追加失败时会记录错误日志与告警。」；确认「导出 CSV」；取消「取消」|FR-AUDIT-01-04、BR-AUDIT-01-06/07、API-RBAC-007-03|
|C-A-10|确认框|标题「导出登录日志？」；正文「将按当前筛选条件导出匹配的记录（CSV）：{筛选摘要或「未设置筛选条件：导出当前全部在线保留期内的记录」}。导出文件保留完整登录账号与强制下线操作人账号；开始导出即尝试写入导出成功审计，写入失败时不开始导出；若导出中断会尝试追加失败审计，且追加失败时会记录错误日志与告警。」；确认「导出 CSV」；取消「取消」|FR-AUDIT-01-04、API-RBAC-007-04|
|C-A-11|进度与反馈|进度标题「正在导出 CSV」；进度说明「正在按筛选条件查询并流式生成文件，耗时取决于记录数量，请勿关闭页面。」；成功轻提示「导出已开始，文件将自动下载；已记录导出审计。」；失败「导出失败，未生成文件。请稍后重试；如持续失败请联系管理员。」+ 按钮「重试」「关闭」；并发超限「导出并发超限，请稍后重试。」；流中断「导出中断，文件可能不完整；系统将尝试追加失败审计，请重新导出。」|2.2、FR-AUDIT-01-04、170003、170004|
|C-A-12|查询与导出校验|查询筛选（P11A/P11B）：「时间范围不合法：结束时间必须晚于开始时间。」（仅同时提供起止时间且结束不晚于开始时；单边允许、不限制 366 天）；导出弹窗（P11）：单边「开始时间与结束时间必须同时提供或同时省略。」，同时提供时非法或跨度超过 366 天「时间范围不合法：结束时间必须晚于开始时间且跨度不超过 366 天。」|170001|
|C-A-13|说明文字|「界面默认脱敏展示账号与姓名；查看完整账号、导出等敏感操作均记录操作审计，不记录密码、验证码等敏感值。」|PRD-100 第 8 节、BR-AUDIT-01-03|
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
<!-- ctx:end -->
<!-- SDLC:GENERATED:END -->

## 4. 开发任务清单

1. 核对 frontmatter `covers_ac`、`write_scope`、`blocked_by` 与 `docs/testing/rbac/rbac-20270102-bugs.md` 的 BUG-RBAC-004 至 007、011，确认不改变 HTTP/OpenAPI/DDL/AC/FR；编码前创建 `.sdlc/plans/TASK-AUDIT-01-04.json`（task-plan/v1，mode=feature，含文件、步骤、风险与验证证据声明），经用户确认并写 `.sdlc/active-task.json`。
2. 红阶段：先补/改失败测试并实跑目标测试保留真实失败日志（`.sdlc/evidence/g6/TASK-AUDIT-01-04-red-target.log`，退出码 1）：`AuditExportDialog.spec.ts` 断言进度态标题为「正在导出 CSV」；`AuditPanels.spec.ts`/新增测试断言复制失败 4 秒后仍显示持久 `role="alert"`；`AuditLogPageExport.spec.ts`/`AuditLogPage.spec.ts` 断言卸载清理 `exportNotice`、重入重新计时、100002 后 audit store 重置并重新登录返回 `/audit` 重新加载无残留弹窗/错误；`useAuditOverlayFocus` 嵌套覆盖层首次 Esc 仅关闭最上层且焦点返回、关闭后 `window.scrollTo` 恢复滚动位置属既有已实现分支的纯覆盖补齐，预期直接通过并如实记录直接绿结果，不伪造红灯（若实际失败则按真实缺陷定位并保留红绿证据）。
3. 绿阶段：最小修改 `AuditExportDialog.vue`（loading 标题「正在导出 CSV」）、`AuditLogPage.vue`（notice watch immediate、卸载清理定时器与 `store.clearExportNotice()`、`redirectToLogin`/退出重置 audit store）、`OperationAuditDetailDrawer.vue` 与 `LoginAuditDetailDrawer.vue`（失败持久 alert、成功 4 秒关闭、手动关闭/卸载清理定时器）；不改 API、脱敏、导出请求与权限逻辑。
4. 测试证据补齐：新增 `backend/src/test/java/com/riccon/rbac/audit/application/export/AuditExportStreamerLoginTest.java` 覆盖登录日志导出的 200 条复合游标分批与 300 秒查询超时传参、查询后 deadline 超时、空批次跨过 deadline、短末批跨过 deadline、`QueryTimeoutException` 映射导出超时；新增 `backend/src/test/java/com/riccon/rbac/audit/AuditExportLoginFailureIT.java` 通过真实 Testcontainers MySQL 与 `AuditLoginLogRepositoryImpl` spy 验证登录导出超时传参 300 秒、活跃连接回到基线、追加 FAILURE 导出审计且无 P1-ALERT。实现已具备对称逻辑，测试直接实跑并以真实结果为准（纯覆盖缺口直接绿，不伪造红灯）；若失败指向测试夹具/断言问题仅在测试代码内修正，若指向后端生产实现缺陷则停止并按 CR 扩展 write_scope 或新建修复任务，不越界修改后端生产代码。
5. 回归与证据：实跑目标测试、`pnpm --dir frontend test -- --reporter=default --reporter=junit --outputFile=../.sdlc/evidence/TASK-AUDIT-01-04-frontend-junit.xml`、`pnpm --dir frontend build`、`./backend/mvnw -q test`/`./backend/mvnw -q verify`；基于真实 `backend/target/surefire-reports/TEST-*.xml` 聚合 `.sdlc/evidence/TASK-AUDIT-01-04-junit.xml`（不得覆盖历史 `TASK-AUTH-01-01-junit.xml` 基线，如被构建插件改写须 `git restore` 恢复）；保留红绿/全量日志于 `.sdlc/evidence/g6/`。
6. 交付与门禁：编写 `docs/tasks/rbac/rbac-task-audit-01-04-delivery.md`，更新 task-list 与 BUG 回归/关闭记录，运行 lint/trace/docpack verify/stage-check G4/G5/G6 与独立 Critic；完成后清理 `.sdlc/active-task.json` 与临时文件，不推送。

## 5. 实现约束

write_scope 声明允许写入的路径 glob，与下表逐项一致；本任务为无规格变化的缺陷与测试补齐切片，仅改动审计前端导出/详情/页面状态与测试、后端新增导出测试，不越界修改 API/OpenAPI、后端生产实现、其他模块、共享底座、构建配置、模板、契约或门禁脚本；受保护路径及 `.sdlc/evidence`、`.sdlc/reviews` 由执行期 guard 保护，不得绕过；历史 TASK/DELIVERY/计划/JUnit/审查记录不修改。

<!-- table:write-scope -->

| 允许写入路径（glob） | 说明 |
| --- | --- |
| frontend/src/views/audit/AuditExportDialog.vue | 导出进度态标题修复 |
| frontend/src/views/audit/AuditLogPage.vue | 导出成功提示生命周期与 100002 audit store 清理修复 |
| frontend/src/views/audit/OperationAuditDetailDrawer.vue | 操作审计详情复制失败持久提示 |
| frontend/src/views/audit/LoginAuditDetailDrawer.vue | 登录日志详情复制失败持久提示 |
| frontend/src/stores/audit.ts | audit store 状态清理支撑（仅必要改动） |
| frontend/tests/unit/audit/** | P11 查询、详情、焦点、100002 回归与补充测试 |
| frontend/tests/unit/audit-export/** | P11 导出标题/提示生命周期/导出回归补充测试 |
| backend/src/test/java/com/riccon/rbac/audit/application/export/** | 登录日志导出超时/空批次/短末批/查询超时单元测试（新增测试文件） |
| backend/src/test/java/com/riccon/rbac/audit/AuditExportLoginFailureIT.java | 登录日志导出失败/超时集成回归测试（新增） |

## 6. 自测要求

- 缺陷项先写失败断言实跑确认红阶段退出码 1 并记录日志，修复后同测试通过退出码 0；嵌套覆盖层 Esc 与滚动恢复、登录日志导出超时/失败测试为既有已实现分支的纯覆盖补齐，预期直接绿并保留直接执行日志，不伪造红灯；测试断言具体标题文本、`role="alert"`/`role="status"`、4 秒后 DOM 状态、`document.activeElement`、`window.scrollTo` 调用参数、store 状态与重新加载请求，不使用模糊断言。
- 登录日志导出测试断言复合游标分批次数、查询超时参数 300 秒、`AuditExportAbortedException` 消息含「导出超时」、CSV 表头与内容、连接数恢复与失败审计字段（operationType=EXPORT、targetType=AUDIT_LOG、resultStatus=FAILURE、failureReason 含超时）。
- 前端全量 Vitest、`pnpm --dir frontend build` 与后端 `./backend/mvnw -q test`/`verify` 实跑并记录真实退出码；不得把未执行写成通过；JUnit 仅来自真实 Vitest/Surefire 输出且归档到本任务独立文件。

## 7. 依赖与风险

依赖 `TASK-AUDIT-01-01`/`TASK-AUDIT-01-02` 已交付的审计页面、导出接口与测试夹具；本任务由 CR-20270102-008 授权，修改旧 TASK 交付文件后原 TASK G5 证据由本任务新审查记录按门禁跨任务继承规则覆盖，不修改旧 TASK/DELIVERY/计划/JUnit/审查记录基线。风险：重置 audit store 可能影响 100002 既有即时跳转测试断言，须同步更新该测试期望并验证重新登录返回重载；复制失败改持久提示后需确认不残留定时器；登录导出测试不修改生产代码，若断言失败须按真实缺陷定位而不是调整期望。回滚：恢复 4 个审计组件与 store 原逻辑并删除新增测试（不推荐，会重现 BUG-RBAC-004 至 007/011）。

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| 100002 重置 store 影响既有测试与跳转 | 中/中 | 仅在 100002 跳转/退出时重置；补充重登返回 `/audit` 自动加载与无残留弹窗测试 | 目标/全量 Vitest、`pnpm --dir frontend build` |
| 复制失败持久提示与成功 4 秒提示定时器互串 | 中/低 | 成功分支启动定时器、失败分支清理且不启动；手动关闭/卸载清理 | fake timers 用例断言 4 秒前后与手动关闭 |
| 登录导出超时集成测试受 Docker/Testcontainers 稳定性影响 | 中/中 | 复用既有审计集成夹具与真实时钟推进，独立测试类不修改既有测试链 | `./backend/mvnw -q test`、`verify` 与 Surefire 聚合 |
| 修改旧 TASK 文件使旧 G5 证据判定变化 | 中/低 | 新任务独立审查记录包含新 `code_files` 快照，旧 JUnit/计划不改 | 复跑 G5 全局与受影响旧 TASK 门禁 |

## 8. 完成判据（只读）

写域内编译与自测通过、全部 AC 有用例映射、`TASK-CONTEXT-INCOMPLETE` 清零、sdlc-gate 门禁零 error，由正确性门禁与独立 Critic 判定是否达标（本节不手写通过结论）。

## 9. 开放问题

当前无未闭环开放问题；新增问题须登记影响、期限与状态。

<!-- table:open-questions -->

| 序号 | 问题 | 影响 | 期限 | 结论 | 状态 |
| --- | --- | --- | --- | --- | --- |

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：CR-20270102-008 授权新增 TASK-AUDIT-01-04，修复审计导出/详情/100002 遗留并补齐登录导出超时与焦点测试 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应基线独立 Critic：区分缺陷红灯用例与既有已实现分支（嵌套 Esc/滚动恢复、登录导出超时/失败）纯覆盖直接绿口径；明确后端测试失败时测试夹具/断言与生产缺陷处理边界（不越界改生产代码，需扩展写域走 CR）；doc_scope 纳入 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md` 承接 G6 回填 |
