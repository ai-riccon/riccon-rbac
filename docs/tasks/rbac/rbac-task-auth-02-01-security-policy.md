---
code: TASK-AUTH-02-01
template_version: v4.0
version: v1.1
title: 安全策略配置与密码复杂度规则实现任务包
所属特性: FEAT-AUTH-02
所属模块: MOD-AUTH
write_scope:
  - backend/src/main/java/com/riccon/rbac/auth/**
  - backend/src/test/java/com/riccon/rbac/auth/**
  - frontend/src/views/security-policy/**
  - frontend/src/api/security-policy.ts
  - frontend/src/stores/security-policy.ts
  - frontend/src/router/modules/security-policy.ts
  - frontend/tests/unit/security-policy/**
doc_scope:
  - docs/tasks/rbac/task-list.md
  - docs/tasks/rbac/rbac-task-auth-02-01-delivery.md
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
  - TASK-AUTH-01-02
covers_ac:
  - AC-AUTH-02-01
  - AC-AUTH-02-02
  - AC-AUTH-02-03
  - AC-AUTH-02-04
  - AC-AUTH-02-19
slice_focus: focused
---

# 安全策略配置与密码复杂度规则实现任务包

> 本文档由 Agent 生成，依据：PRD-100 第 5、6、8 节（GBR-04）；MOD-AUTH 第 4、7、11 节；FEAT-AUTH-02 第 4、6、7 节；TD-RBAC-001 第 4 至 8 节；ADR-0004；API-RBAC-001 v1.1 第 1 至 3 节；DB-RBAC-001 v1.9 第 2 至 4、6 节；UIUX-RBAC-001 v1.4 第 1 至 5 节。本任务按 frontmatter `covers_ac`、`write_scope` 与第 2 节上游引用声明执行，不包含代码实现或测试执行结果。

## 1. 任务说明

交付 9 项安全策略参数的查询、修改与默认值生效机制：未保存时返回默认值，保存时校验长度/类别/有效期/阈值/锁定时长取值范围与最小长度不大于最大长度，拒绝非法参数并保持原值，保存成功后立即对新登录、新改密与新设置密码生效并记录变更前后值审计；同时提供密码复杂度校验能力（IF-AUTH-10）供用户新增、重置密码与修改本人密码复用，并交付 P08 安全策略页面及 API-RBAC-001-06、API-RBAC-001-07，验证策略变更影响登录失败阈值与空闲有效期（AC-AUTH-02-19，联动 API-RBAC-001-02、API-RBAC-001-09）。

本任务覆盖 FEAT-AUTH-02 共 5 条验收标准（逐条见 frontmatter `covers_ac`）：接口：API-RBAC-001-06、API-RBAC-001-07、API-RBAC-001-02、API-RBAC-001-09；数据表：auth_security_policy、auth_credential、auth_session；页面：P08。

## 2. 引用区（上游引用与章节声明）

引用区声明本任务需核对的上游文档、版本与章节；`slice_focus: focused` 时第 3 节由 `docpack build/refresh` 按 `covers_ac` 与任务正文投影生成，提交实现前须确认第 3 节已刷新且校验值一致。

<!-- table:task-refs -->

| 引用的文档 | 来源 | 定位 | 版本 | 需读章节 | 校验值 |
| --- | --- | --- | --- | --- | --- |
| PRD-100 | 需求总纲 | docs/requirements/rbac/prd-100-rbac-framework.md | v1.0 | 5、6、8 | e8017040482f |
| MOD-AUTH | 模块需求文档 | docs/requirements/rbac/auth/auth-mod.md | v1.0 | 4、7、9、11 | 73ae025e213a |
| FEAT-AUTH-02 | 特性卡 | docs/requirements/rbac/auth/auth-feat-02-password-policy.md | v1.0 | 4、6、7 | 3ea7b7f19ece |
| TD-RBAC-001 | 技术方案 | docs/design/rbac/rbac-td-001-architecture-revised-v2.md | v1.7 | 4-8 | 4596f2849dcd |
| ADR-0004 | 架构决策 | docs/design/rbac/rbac-adr-0004-password-hashing-mfa.md | v1.0 | 3、5 | 3a3751399c38 |
| ADR-0006 | 架构决策 | docs/design/rbac/rbac-adr-0006-audit-consistency-revised-v2.md | v1.4 | 3、5 | 3c157428a934 |
| API-RBAC-001 | 接口文档 | docs/design/rbac/rbac-api-001-auth-revised.md | v1.1 | 1-3 | c83a3346d761 |
| DB-RBAC-001 | 数据库设计 | docs/design/rbac/rbac-db-001-architecture-revised-v4.md | v1.9 | 2-4、6 | 1026145d792f |
| UIUX-RBAC-001 | UI/UX 交互规范 | docs/design/rbac/rbac-uiux-001-admin-console.md | v1.4 | 1-5 | 9a7ca1cd4561 |

## 3. 生成区（工具写入，禁止手改）

生成区由 `docpack build` 写入上游上下文投影与校验值，禁止手工修改；上游变化后执行 `docpack refresh` 重建。

### 机器生成切片快照

<!-- SDLC:GENERATED:BEGIN -->
ctx: §1、§2、§3、§4、§5、§6、§7、§8、§9、§11
> 离线可执行层：已内嵌上游上下文投影。
> 紧凑投影：按任务范围投影（AC/FR/规则/接口/表/页面/约束），去重去噪；完整上游见 §2。
> 受控追读层：仅 frontmatter `allow_upstream_read: true` 时可只读核对 §2 白名单；上游与快照不一致须立即停止并请求刷新，不得按新上游直接编码。
<!-- ctx:manifest
v=1 mode=focused scope=covers_ac complete=true budget=65536 total_bytes=133149
doc=PRD-100 path=docs/requirements/rbac/prd-100-rbac-framework.md v=v1.0 decl=5,6,8 sections=5 omitted=1,2,3,4,6,7,8,9,10,11,变更记录 doc_hash=62b25a8093862be3 slice_hash=d453a9e58960a9b5 bytes=269
doc=MOD-AUTH path=docs/requirements/rbac/auth/auth-mod.md v=v1.0 decl=4,7,9,11 sections=7,9,11,12 omitted=1,2,3,4,5,6,8,10,13,14,15,16,17,18,附录：业务侧验收核对要点 doc_hash=4c14db25fa70bb55 slice_hash=05ff3783dcd69c78 bytes=5629
doc=FEAT-AUTH-02 path=docs/requirements/rbac/auth/auth-feat-02-password-policy.md v=v1.0 decl=4,6,7 sections=4,5,6 omitted=1,2,3,7,8,变更记录 doc_hash=d28ef76ebc411aa2 slice_hash=927666b198d12576 bytes=2375
doc=TD-RBAC-001 path=docs/design/rbac/rbac-td-001-architecture-revised-v2.md v=v1.7 decl=4,5,6,7,8 sections=4,4.1,4.2,5,5.2,5.3,6,6.1,6.2,8,8.1,8.2 omitted=1,2,3,3.1,3.2,4.3,4.4,4.5,4.6,5.1,7,8.3,9,10,10.1,10.2,11,12,13,14,15,附录：设计核对清单 doc_hash=d0ef9cf1d63565e2 slice_hash=42c804ff667f01e3 bytes=22171
doc=ADR-0004 path=docs/design/rbac/rbac-adr-0004-password-hashing-mfa.md v=v1.0 decl=3,5 sections=3,5 omitted=1,2,4,6,变更记录 doc_hash=47067b6f00936d4b slice_hash=cbc64d53e1d60e9e bytes=5542
doc=ADR-0006 path=docs/design/rbac/rbac-adr-0006-audit-consistency-revised-v2.md v=v1.4 decl=3,5 sections=3,5 omitted=1,2,4,6,变更记录 doc_hash=24d463f85fedae2e slice_hash=a374af2f9657c3c1 bytes=8772
doc=API-RBAC-001 path=docs/design/rbac/rbac-api-001-auth-revised.md v=v1.1 decl=1,2,3 sections=2,2.1,LoginRequest,LoginUser,LoginResponse,SecurityPolicy,UpdateSecurityPolicyRequest,ChangePasswordRequest,SessionContext omitted=1,2.2,CaptchaResponse,OnlineSessionItem,OnlineSessionPage,ForceLogoutRequest,ForceLogoutResult,2.3,3,4,变更记录 doc_hash=2f1e3d8ce213e371 slice_hash=02587337be07fe30 bytes=12844
doc=DB-RBAC-001 path=docs/design/rbac/rbac-db-001-architecture-revised-v4.md v=v1.9 decl=2,3,4,6 sections=2,3,3.1,3.2,4,4.1,4.2,5,8,8.1,8.2 omitted=1,1.1,1.2,1.3,1.4,6,6.1,6.2,6.3,6.4,7,7.1,7.2,7.3,7.4,8.3,9,9.1,9.2,9.3,9.4,9.5,10,变更记录 doc_hash=fc4beb8660065471 slice_hash=270aa9f2ebb4d34f bytes=23756
doc=UIUX-RBAC-001 path=docs/design/rbac/rbac-uiux-001-admin-console.md v=v1.4 decl=1,2,3,4,5 sections=1,1.2,2,2.1,2.2,2.3,2.4,3,3.1,3.2,3.3,3.4,3.5,3.6,3.7,4,4.1,4.2,5,5.1,5.2,5.3,5.4,5.5,5.6,6,7,7.1,7.2,7.3,7.4 omitted=1.1,1.3,1.4,1.5,4.3,4.4,4.5,5.7,8,9,9.1,9.2,9.3,9.4,变更记录 doc_hash=819ca9410daf9c8d slice_hash=cd17f972a50fda82 bytes=51791
-->
<!-- ctx:PRD-100 -->
## 5. 全局业务规则
|编号|条件|结果|适用模块|
|---|---|---|---|
|GBR-04|管理员修改安全策略参数并保存|新策略立即对新登录、新改密与新设置密码生效并记录审计；未配置时使用系统默认策略|MOD-AUTH、MOD-USER|
<!-- ctx:end -->
<!-- ctx:MOD-AUTH -->
## 7. 业务规则清单
|编号|条件|结果|公式/精度/时区|
|---|---|---|---|
|BR-AUTH-01-02|用户请求生成或提交图形验证码|图形验证码自生成起 5 分钟内有效且仅可使用一次，提交登录后无论成功或失败立即失效；过期、不匹配、缺失或重复使用均拒绝登录；管理员可将有效期配置为 1 至 10 分钟，默认 5 分钟|有效期按分钟计，时区 UTC+8|
|BR-AUTH-01-03|同一账号连续登录失败达到锁定阈值；失败仅统计账号存在且启用但密码不匹配的尝试，验证码无效、过期或缺失，账号不存在、账号停用、频率限制拒绝与锁定期内尝试均不计入失败次数|默认连续失败 5 次锁定 15 分钟，阈值可配置为 3 至 10 次，锁定时长可配置为 1 至 60 分钟；锁定期内即使密码与验证码匹配也拒绝登录且不延长锁定；登录成功或锁定到期后失败计数清零|次数按整数计，时长按分钟计，时区 UTC+8|
|BR-AUTH-01-04|用户登录成功后会话保持有效|会话在连续空闲达到空闲有效期或自登录成功起达到绝对有效期时失效，先到者生效；默认空闲 30 分钟、绝对 8 小时；管理员可配置空闲 5 至 120 分钟、绝对 1 至 24 小时；失效后访问受保护操作被拒绝并要求重新登录|时长按分钟或小时计，时区 UTC+8|
|BR-AUTH-01-07|设置或修改密码（新增用户初始密码、管理员重置密码、用户修改本人密码）|密码长度为 8 至 20 个字符且至少包含大写字母、小写字母、数字、特殊字符四类中的三类；特殊字符为除字母、数字、空白字符以外的可见字符；不满足时拒绝并提示不满足的规则；管理员可配置最小长度 6 至 20、最大长度 8 至 32、必需类别数 2 至 4，且最小长度不大于最大长度|长度按字符数计，时区 UTC+8|
|BR-AUTH-01-08|用户密码自最近一次设置或修改成功起满密码有效期|默认有效期 90 天，可配置为 1 至 365 天；到期后用户仍可登录，但仅允许修改本人密码与退出登录，访问其他受保护操作被拒绝并提示密码已过期；修改密码成功后有效期从修改成功时刻重新计算|有效期按天计，时区 UTC+8|
|BR-AUTH-01-09|已登录用户修改本人密码|原密码匹配、两次新密码一致且新密码满足 BR-AUTH-01-07 时修改成功；修改成功后当前会话保持有效、该用户其他在线会话立即失效；记录操作审计且不记录密码值；任一条件不满足时拒绝并提示对应原因|时间按操作时刻记录，时区 UTC+8|
|BR-AUTH-01-10|管理员重置指定用户密码成功|新临时密码必须满足 BR-AUTH-01-07；重置成功后该用户全部在线会话立即失效，下次登录执行 BR-AUTH-01-11 强制改密；记录操作审计且不记录密码值|时间按操作时刻记录，时区 UTC+8|
|BR-AUTH-01-11|初始超级管理员或新建用户首次登录成功，或管理员重置密码后用户首次登录成功|仅允许修改本人密码与退出登录，访问其他受保护操作被拒绝并提示须先修改密码；修改密码成功后恢复该用户已授权功能|时间按操作时刻记录，时区 UTC+8|
|BR-AUTH-01-12|管理员查询或修改安全策略参数|可配置项及默认值：密码最小长度 8（6 至 20）、最大长度 20（8 至 32）、必需字符类别数 3（2 至 4）、密码有效期 90 天（1 至 365）、登录空闲有效期 30 分钟（5 至 120）、登录绝对有效期 8 小时（1 至 24）、图形验证码有效期 5 分钟（1 至 10）、登录失败阈值 5 次（3 至 10）、登录锁定时长 15 分钟（1 至 60）；非整数、超出范围或最小长度大于最大长度时拒绝保存并提示具体非法参数；保存成功后立即生效并记录审计含变更前后值|数值按整数计，时长按分钟、小时或天计，时区 UTC+8|
## 9. 非功能需求（业务口径）
- 安全：密码采用不可逆存储（验证方式：安全测试与设计评审确认不存在明文或可逆存储）；登录频率限制（账号与来源地址双维度）、图形验证码始终校验、登录失败锁定、会话有效期与密码有效期按特性验收标准逐项验证；审计日志保留不少于 180 天。
- 性能：在 50 个并发用户持续 1 分钟执行登录校验的场景下，登录请求平均响应时间不超过 3 秒，失败率低于 1%（测量条件：压测统计登录请求平均耗时与失败比例）。
- 可用性：登录失败、验证码失效、账号锁定、密码过期等异常分支须给出明确结果与原因，且不得泄露密码或验证码内容。
## 11. 权限矩阵
|角色|权限项|数据范围|说明|
|---|---|---|---|
|超级管理员|全部认证与会话权限项、安全策略配置、在线会话查询与强制下线|全部|内置角色拥有全部权限，不可编辑、停用或删除|
|具备安全策略配置权限的管理员|查询与修改安全策略参数|全部|修改策略须校验参数并记录审计|
|具备在线会话管理权限的管理员|查询在线会话、强制下线|全部|强制下线记录操作审计|
|普通用户|登录、退出登录、修改本人密码|本人账户|不能查看他人会话或修改安全策略|
## 12. 外部交互需求
不涉及外部系统交互；图形验证码由底座内部生成与校验；不依赖短信、邮件或第三方身份认证服务。登录认证结果向 MOD-ROLE 提供当前登录用户身份，用于后续权限校验与数据范围判定。
<!-- ctx:end -->
<!-- ctx:FEAT-AUTH-02 -->
## 4. 功能需求
|编号|功能需求|优先级|
|---|---|---|
|FR-AUTH-02-01|系统应支持具备权限的管理员查询与修改密码复杂度、密码有效期、登录有效期、图形验证码有效期、登录失败阈值与锁定时长，校验参数合法性并记录审计|P0|
## 5. 业务规则
本特性执行 MOD-AUTH 第 7 节 BR-AUTH-01-02、BR-AUTH-01-03、BR-AUTH-01-04、BR-AUTH-01-07 至 BR-AUTH-01-12，不新增其他业务规则。对应关系：FR-AUTH-02-01 对应 BR-AUTH-01-12，FR-AUTH-02-02 对应 BR-AUTH-01-07，FR-AUTH-02-03 对应 BR-AUTH-01-08，FR-AUTH-02-04 对应 BR-AUTH-01-09，FR-AUTH-02-05 对应 BR-AUTH-01-10、BR-AUTH-01-11。规则条件、结果、默认值与正反例详见 MOD-AUTH 第 7 节。
## 6. 验收标准
|编号|对应 FR|前提|操作|预期结果|类型|
|---|---|---|---|---|---|
|AC-AUTH-02-01|FR-AUTH-02-01|管理员具备安全策略配置权限，安全策略为默认值|修改密码最小长度 10、最大长度 24、必需字符类别数 3、密码有效期 60 天、空闲有效期 20 分钟、绝对有效期 4 小时、验证码有效期 3 分钟、失败阈值 4 次、锁定时长 10 分钟后保存|保存成功，查询策略返回修改后的值，审计日志记录策略变更前后值|正向|
|AC-AUTH-02-02|FR-AUTH-02-01|系统已初始化且未修改过安全策略|查询安全策略|返回默认值：密码长度 8 至 20、必需 3 类、密码有效期 90 天、空闲 30 分钟、绝对 8 小时、验证码 5 分钟、失败阈值 5 次、锁定时长 15 分钟|边界|
|AC-AUTH-02-03|FR-AUTH-02-01|管理员具备安全策略配置权限|保存密码最小长度 21 且最大长度 20，或保存密码有效期 0 天|保存被拒绝并提示对应非法参数，策略值保持原值|异常|
|AC-AUTH-02-04|FR-AUTH-02-01|当前用户无安全策略配置权限|修改安全策略并保存|修改被拒绝，策略值保持原值|权限|
|AC-AUTH-02-19|FR-AUTH-02-01|管理员具备安全策略配置权限并已将登录失败阈值改为 4 次、空闲有效期改为 20 分钟且保存成功|另一启用用户连续 4 次登录失败后第 5 次提交匹配密码与有效验证码；另一用户登录成功后连续空闲 21 分钟再访问受保护操作|第 5 次登录被拒绝并提示账号已锁定；空闲 21 分钟后的访问被拒绝并要求重新登录|正向|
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
|MOD-AUTH 认证与会话|riccon-rbac-server|图形验证码、登录认证、频率限制编排、失败锁定、会话有效期、退出、在线会话与强制下线、密码策略校验与凭证散列、修改本人密码、强制改密、安全策略配置、会话校验与认证上下文解析|auth_credential、auth_session、auth_security_policy；Redis 验证码、活跃会话与登录频率键空间|
部署单元为单一后端服务，不按模块拆分为独立服务，因此由 TD-RBAC-001 统一承载服务边界；后续数据库设计 DB 文档与 API 文档均以本方案单一服务为边界。所有数据表按上述模块独占，任何模块不得通过 SQL、Mapper 或实体直接读写其他模块的数据表；跨模块只能调用对方公开应用接口。
## 5. 领域模型
### 5.2 聚合、边界与不变量
|聚合根|所属模块|聚合边界与内部实体|核心不变量|跨聚合/多聚合事务取舍|
|---|---|---|---|---|
|Credential|MOD-AUTH|用户凭证信息（关联用户标识）、密码散列、最近修改时间、失败次数、锁定截止时间、强制改密标记|密码只存 BCrypt 散列且不可逆；连续密码不匹配达阈值锁定；成功登录或锁定到期清零；重置/首次登录强制改密；初始密码满足当前策略|与 UserAccount 分属 MOD-AUTH 与 MOD-USER，通过 IF-AUTH-10/11/12 与 IF-USER-12 协作；新增用户/重置密码采用同库本地事务由应用编排，失败整体回滚；凭证更新（含重置密码、失败计数、锁定状态）递增 auth_credential.version|
|Session|MOD-AUTH|会话记录（关联用户标识）、令牌摘要、登录时间、最后活动时间、来源地址、绝对失效时间、状态与待补偿标记|令牌只存摘要；空闲与绝对有效期先到者失效；退出/强制下线/停用/删除/重置密码后不可再访问；失效后保留 7 天再清理|登录成功需同时写 Redis 活跃会话索引与 MySQL auth_session/登录日志，采用顺序补偿；会话失效按 ADR-0003 §3：同一 MySQL 本地事务更新 auth_session 状态与审计，提交后删除 Redis 活跃索引并重试/告警/待补偿，IF-AUTH-09 命中后复核 auth_session 状态；最后活动时间按不超过 60 秒节流写回 auth_session|
|SecurityPolicy|MOD-AUTH|9 项安全策略参数当前值|默认值与合法范围固定；非法值拒绝且保持原值；保存后立即对新登录、新改密与新设置密码生效|单聚合修改；审计在同一本地事务写入（成功路径）|
|UserAccount|MOD-USER|用户资料、归属部门、状态、初始超级管理员标记、用户角色关联|登录账号全局唯一且创建后不可改；归属部门必须存在且在操作者数据范围内；按标识操作先经 IF-ROLE-11 判定目标用户数据范围，目标归属为空或判定失败一律拒绝；分配角色必须存在且启用并去重；初始超级管理员不可停用/删除；删除时清除个人信息并保留审计快照；user_account.version 为用户模块对外乐观锁版本（新增初始为 0，编辑、启停、删除、重置密码等成功写操作递增 1）|用户新增/编辑涉及部门、角色、密码策略与凭证写入，通过公开接口校验，用户主数据与关联关系及成功审计在同一本地事务；失败审计独立事务；重置密码在更新 auth_credential 的同一本地事务内校验并递增 user_account.version，auth_credential.version 同步递增|
会话失效类交互与按标识数据范围校验的失败处理：①会话失效（IF-AUTH-03 退出、IF-AUTH-05 强制下线、IF-AUTH-11 重置/修改密码后的其他会话、用户停用与删除）按 ADR-0003 §3 处理：MySQL auth_session 状态与审计先提交为准；Redis 活跃索引删除失败不阻断已提交的业务写操作，失败进入 3 次指数退避重试（总窗口不超过 10 秒），仍失败记录 ERROR 日志、触发 P1 告警并在 auth_session 标记待补偿，由运维补偿；IF-AUTH-09 命中 Redis 后按令牌摘要复核 auth_session 状态，失效到生效窗口为 0；补偿完成前对待补偿用户强制按 auth_session 复核；Redis 不可用时认证入口失败关闭；Redis 恢复后：持久化数据仍在时按剩余 TTL 保留活跃索引并仅补建缺失有效会话索引，若数据丢失则由受控启动自检任务按 auth_session 重建满足 最后活动时间 + 空闲有效期 - 60 秒节流余量 > 当前时间 的活跃索引。②按标识写操作（编辑、启停、重置密码、删除、查看完整信息）统一先调用 IF-ROLE-11 传入目标用户归属部门与归属用户判定数据范围，目标归属为空或判定失败一律拒绝，不依赖前端传入的部门标识。
### 5.3 上下文交互
- 模块间交互全部为同进程同步调用，无消息队列；调用均通过 §7 登记的公开接口项（应用服务接口），失败处理遵循所在业务事务边界：校验型查询失败则拒绝当前操作并返回明确失败原因；审计写入失败按 ADR-0006 处理（管理写成功路径随事务回滚，失败路径重试后仍失败则记录 ERROR 日志并告警，不静默丢失；无业务事务的独立留痕重试 3 次仍失败按失败关闭处理，不返回敏感数据、不开始流式输出，并记录 ERROR 日志与 P1 告警；拒绝类请求的失败审计写入失败不改变原 4xx/429 响应；流异常/超时/客户端中断后追加的失败审计写入失败不再改变已开始的流式导出响应，仅记录 ERROR 日志与 P1 告警）；权限/数据范围查询失败时默认拒绝（fail closed）；会话失效类交互的 Redis 侧失败按 ADR-0003 §3 处理（MySQL 状态为准、Redis 删除失败不阻断已提交业务写操作、有限重试与 P1 告警、待补偿标记与 IF-AUTH-09 回源复核）。
- 与业务项目的交互为同步 HTTPS REST 调用：业务项目后端携带用户令牌调用底座，底座认证后返回权限、数据范围或配置结果；首版身份限制、来源地址白名单与审计补偿见 ADR-0008；底座不可用或返回拒绝时业务项目按默认拒绝处理，不缓存授权结果。
- 与外部系统交互：不涉及外部系统（PRD-100 第 10 节、MOD-AUTH 第 12 节）；不接入短信、邮件或第三方身份服务。
## 6. 数据模型
### 6.1 表清单与数据主权
全部 17 张表均为首版新增，无既有表修改；每张表仅由所属模块读写，其他模块经公开接口协作：
|表名|用途|数据主权模块|数据级别|业务唯一键、逻辑删除与保留基线|参照关系基线与备注|
|---|---|---|---|---|---|
|auth_credential|用户凭证与登录失败锁定状态|MOD-AUTH|高敏感|按用户标识唯一；随用户账号存续，用户删除时经 IF-AUTH-13 同步不可逆清除；密码散列与锁定字段不进入日志|逻辑关联 user_account；不建数据库外键|
|auth_session|会话持久事实源（失效状态复核、Redis 活跃索引重建、失效后 7 天保留；最后活动时间按不超过 60 秒节流写回）|MOD-AUTH|高敏感|按令牌摘要唯一；状态与待补偿标记落在本表状态字段（不新增表）；失效后保留 7 天再由应用惰性清理或运维清理|逻辑关联 user_account；不建数据库外键|
|auth_security_policy|安全策略参数当前值（9 项可配置项，未保存时按默认值生效，≤50 项）|MOD-AUTH|内部|按策略项唯一；当前值长期保留|无跨表引用|
数据分级依据《安全开发规范》3.1：公开、内部、敏感、高敏感四级；敏感与高敏感表在界面与导出按规则脱敏或校验单独权限，密码只存 BCrypt 散列、令牌与验证码只存摘要，高敏感审计日志按只追加与最小权限访问控制；系统不采集证件号、手机号、银行卡号等额外敏感信息，高敏感表存储保护结论为密码仅存不可逆 BCrypt 散列、会话令牌与验证码仅存摘要；数据库设计文档须在数据字典逐表标注并沿用本级别，细化存储保护与访问控制。
### 6.2 容量、保留与分区约束基线
- 规模基线（PRD-100 第 8 节与各 MOD 第 10 节）：单实例用户≤10,000、角色≤1,000、角色权限关联≤20,000、菜单与按钮权限项≤5,000、部门≤2,000、字典类型≤1,000、字典项≤20,000、参数≤2,000、安全策略≤50 项、同时在线会话≤1,000；登录日志与操作审计合计每日新增≤100,000 条、180 天累计≤18,000,000 条（超出 MySQL 规范 11.1 的 500 万行阈值，须在设计阶段确定分区/归档方案）。
- 会话保留：auth_session 活动记录随会话存续；失效（退出、强制下线、停用/删除、重置密码、到期）后保留 7 天再清理；应用在会话写入/查询时惰性清理超过保留期的失效记录，运维可执行批量清理；Redis 活跃会话索引失效即删除，Redis 异常恢复后：持久化数据仍在时按剩余 TTL 保留活跃索引并仅补建缺失有效会话索引；数据丢失时由受控启动自检任务按 auth_session 重建满足 最后活动时间 + 空闲有效期 - 60 秒节流余量 > 当前时间 的活跃索引（保守剔除空闲过期记录）。
- 个人信息删除与保留：用户删除时在同一 MySQL 本地数据库事务清除/覆盖 user_account 中登录账号与姓名等个人信息、移除 user_role 与部门归属关联、经 IF-AUTH-13 不可逆清除 auth_credential 凭证数据，并调用 IF-AUTH-11 数据库部分将 user_id 关联的 auth_session 全部标记失效；事务内禁止访问 Redis，事务提交后按 ADR-0003 §3 清理 Redis 活跃索引、进入重试/P1 告警/待补偿；审计日志按 180 天法定审计保留期存放历史操作事实（含操作人/账号快照），超过保留期后随归档清理；个人信息清除范围清单（user_account、user_role、auth_credential、auth_session、审计快照、幂等快照、Redis 键、备份）与边界由隐私与运维说明承载；备份中个人信息的访问受运维权限控制并按备份周期滚动覆盖。
- 临时状态：Redis 图形验证码 TTL 1 至 10 分钟（默认 5 分钟，使用一次即删除，生成按来源地址限流默认 30 次/分钟与单实例并发上限 20）；登录频率限制窗口 60 秒；活跃会话索引 TTL 取空闲剩余与绝对剩余较小值；最后活动时间在 Redis 实时更新并按不超过 60 秒节流写回 auth_session；platform_idempotency_record 采用物理清理口径，保留 24 小时后删除。
- 逻辑删除基线：全部业务主数据与关联表采用 is_deleted（0 未删除、1 已删除）+ delete_token（未删除为 0，删除时写入主键或全局唯一删除令牌），业务唯一索引包含 delete_token；日志与幂等临时表为只追加或短期清理表（platform_idempotency_record 物理删除，不设 is_deleted/delete_token），auth_session 为失效后保留 7 天的会话持久记录，auth_credential 随用户删除不可逆清除，均按 MySQL 规范 5.4 例外与安全要求说明；不建立数据库外键与级联，同一数据库事务内参照完整性由应用层保证，事务内禁止访问 Redis 等缓存。
## 8. 非功能方案
### 8.1 性能与容量
以下指标来自各 MOD 第 9 节与 PRD-100 第 8 节；未被上游单独量化的管理类查询与写操作按默认目标 P95 响应时间≤3 秒、失败率<1%（首版容量基线内、50 并发用户）验证；导出采用流式响应，首个数据块返回时间≤3 秒且不因全量记录一次性加载导致内存溢出。
|场景与规模|指标要求|实现方式|验证方式|
|---|---|---|---|
|登录校验：50 并发持续 1 分钟|平均响应时间≤3 秒，失败率<1%（MOD-AUTH 第 9 节）|Redis 滑动窗口与验证码原子操作；BCrypt 成本参数在可接受范围；MySQL 索引查询用户状态与凭证；登录日志事务短小；连接池与线程池按 50 并发配置|按 TP 性能用例在 50 并发下压测登录接口并记录平均耗时与失败率|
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
|身份伪造|撞库、暴力破解、会话令牌窃取或伪造、固定会话、越权冒用他人标识|BCrypt 不可逆存储；图形验证码始终校验且一次性；账号与来源地址双维度 1 分钟频率限制；连续密码失败 5 次锁定 15 分钟且锁定期不延长；高熵随机不透明令牌仅存摘要、HTTPS 传输、仅 Authorization 请求头；会话空闲与绝对有效期、退出/强制下线/停用/删除/重置密码即时失效；身份仅取自认证上下文；账号不存在与密码错误统一提示账号或密码错误且不区分两者，账号已停用提示账号已停用，锁定期内提示账号已锁定并给出剩余分钟数；停用与锁定提示泄露账号存在性为上游既定口径的残余风险，按上游口径接受，补偿为不返回其他账户信息、锁定期不延长、失败计数与锁定均写登录日志|MOD-AUTH、平台认证过滤器|
|数据篡改|修改角色权限、数据范围、菜单状态后权限未及时失效；篡改审计日志；越权修改他人数据；并发修改覆盖|每请求实时查询数据库当前授权状态，禁止授权缓存；所有按标识操作校验数据归属与数据范围；写接口幂等键与乐观锁 version 防重复/并发覆盖；业务写操作成功与审计同事务提交；审计表仅 INSERT/SELECT、应用账号无 UPDATE/DELETE 权限且不提供修改删除接口；审计失败路径重试与告警|MOD-ROLE、MOD-AUTH、各业务模块、MOD-AUDIT、平台支撑层|
|信息泄露|密码或验证码进入日志/响应/审计/导出；姓名与账号明文展示；敏感错误信息泄露内部细节；跨模块越权读表|密码仅 BCrypt 散列且不返回任何密码字段；日志与审计仅记录操作事实、结果与失败原因，不记录密码明文/密文/哈希与验证码；界面默认按规则脱敏，完整信息查看需单独权限并审计，审计查询默认脱敏，导出保留完整账号但需导出权限并审计；错误响应不含 SQL/堆栈/内部路径；跨模块禁止直接表访问并由 ArchUnit 校验；日志使用 trace_id 关联但输出过滤敏感字段|MOD-AUTH、MOD-USER、MOD-AUDIT、平台支撑层|
|拒绝服务|登录接口被高频请求压垮；验证码生成接口被刷；大导出拖垮内存；慢查询或连接耗尽；Redis 故障导致登录不可用|账号/IP 双维度登录频率限制拒绝超限请求并记日志；验证码生成按来源地址限流（默认 30 次/分钟）并限制单实例生成并发上限（默认 20），超限不生成图片；列表分页最大 pageSize 限制；导出流式输出并复用索引，导出前校验 366 天跨度与单用户 1 个/单实例 10 个并发上限，设置 300 秒总超时并在超时或客户端中断时中止查询、关闭游标并释放数据库连接、追加失败审计；数据库连接池与查询超时、慢查询监控；Redis 故障时登录/验证码链路失败关闭并告警，不降级绕过校验；来源地址按 §4.4 可信代理规则取值；单实例与数据库容量基线经压测验证；输入长度与必填校验|MOD-AUTH、MOD-AUDIT、平台支撑层|
补充安全控制：
- 管理后台边界：管理后台使用独立部署入口并仅允许企业内网访问，全部写操作记录操作审计；管理端与业务项目共用底座 UserAccount/auth_credential 账号体系，通过角色、权限标识与数据范围隔离管理操作与业务访问。该共用账号体系对《安全开发规范》2.4“独立账号体系”条款的偏离，以及多因素认证缺失偏离，均按规范要求在 ADR-0004 记录原因、影响、补偿控制与复审条件。
- 传输与会话：HTTPS 加密传输；令牌仅存于管理端内存，不写入 localStorage/sessionStorage；会话令牌高熵随机、数据库与 Redis 仅存 SHA-256 摘要；服务端配置安全响应头，前端输出编码防止 XSS，SQL 全部参数化防止注入（由 Java/前端编码规范与测试用例覆盖）。
- 数据保护与合规：仅采集账号、姓名、归属部门、角色、状态等必需信息，不采集手机号、证件号、银行卡号；密码只存 BCrypt 散列，会话令牌与验证码只存摘要；密码与验证码不落日志和导出；审计与登录日志保留不少于 180 天并禁止修改删除；用户删除时立即清除个人信息；个人信息不出境、不向第三方提供（无外部依赖）。
- 依赖与凭据：依赖版本锁定，构建执行依赖漏洞扫描；仅引入 MIT/Apache-2.0/BSD 等宽松许可证依赖；凭据经受控环境变量或密钥管理注入，至少每 180 天轮换，支持新旧凭据并存；流水线与文档凭据扫描禁止明文凭据入库。
- 管理后台安全偏离记录：首版同时记录两项偏离于 ADR-0004：其一为不启用多因素认证，其二为管理端与业务项目共用同一 UserAccount/auth_credential 账号体系而非独立账号体系。原因包括需求采用单一用户与角色权限模型且业务项目复用底座登录；影响为管理权限依赖 RBAC 权限项、最小角色授权与内网部署隔离；补偿控制包括管理写操作默认拒绝与权限校验、初始管理员与内置角色保护、图形验证码始终校验、账号/IP 频率限制、登录失败锁定、密码复杂度与有效期、会话空闲/绝对有效期、强制下线、HTTPS 与内网部署、180 天审计留痕及敏感信息脱敏。两项偏离及补偿控制在安全测试用例与验收中逐项验证，并在对外网暴露管理后台或下一版本复审。
- 业务项目接入身份偏离记录（按《接口设计规范》5.1）：首版业务项目后端调用底座仅携带用户令牌，不引入服务身份、接入方登记与接口白名单；详见 ADR-0008；补偿为仅企业内网开放、来源地址白名单、令牌仅经 HTTPS 请求头与前端内存/后端请求上下文持有（不写浏览器持久存储、不入 URL/日志）、接入规范维护接入方清单与可调用范围、来源地址与用户标识写入访问/审计日志、异常调用与越权尝试告警；下一版本评估补齐服务身份与接口白名单。
<!-- ctx:end -->
<!-- ctx:ADR-0004 -->
## 3. 选定方案
选定方案 A：Spring Security BCrypt（cost≥10）+ 首版不启用多因素认证并记录多因素认证与共用账号体系两项安全偏离，状态：已采纳；决策日期：2026-12-30。
- 密码存储：仅保存 Spring Security BCrypt 自适应加盐散列值（成本因子不低于 10，实际参数在性能目标内由实现验证，可通过配置调高但不降低）；不保存明文或可逆密文；密码值不得出现在日志、审计、导出文件、错误响应与接口返回中；密码校验使用恒定时间语义的匹配方法，不在业务层比较散列字符串；首次登录、重置密码与初始管理员强制改密通过 auth_credential 的强制改密标记实现。
- 密码策略执行：密码复杂度校验（长度与字符类别）由 IF-AUTH-10 统一提供，新增用户、管理员重置密码与用户修改本人密码均调用同一规则读取当前安全策略。仅初始超级管理员的初始凭证由部署受控密钥注入提供；管理员重置用户密码由管理员在管理端经 IF-USER-06 提交满足当前策略的新密码，经 IF-AUTH-10 校验与 IF-AUTH-12 写入，用户首次登录后强制改密；用户修改本人密码经 IF-AUTH-08 与 IF-AUTH-10 校验后写入；所有路径审计均只记录操作事实与结果，不记录密码值。
- 管理后台安全偏离（对照《安全开发规范》2.4 管理后台条款）：
  - 偏离一（多因素认证）：
    - 原因：用户 Q-REQ-02 明确首版不启用多因素认证并记录规范偏离；首版范围不含短信/邮件/第三方认证，且单人与 Agent 交付周期内聚焦核心权限闭环与安全基线（PRD-100 第 2 节）。
    - 影响：管理员账号仅依赖单因素口令，若口令泄露或遭遇钓鱼/撞库，攻击者可获得管理员权限；因此必须限制部署在内网、强化补偿控制并对残余风险进行复审。
    - 补偿控制：图形验证码始终校验（一次有效、默认 5 分钟）；同一账号每分钟 10 次与来源地址每分钟 20 次频率限制；连续密码失败 5 次锁定 15 分钟且锁定期不延长；密码复杂度不少于三类且默认 90 天有效期；会话空闲 30 分钟/绝对 8 小时先到失效；退出、强制下线、停用/删除/重置密码即时失效会话；连续失败与策略变更审计；管理后台全部写操作审计且日志保留不少于 180 天；HTTPS 与内网访问；敏感信息脱敏与完整信息查看审计；初始管理员首次登录强制改密；BCrypt 不可逆存储；依赖漏洞扫描。
    - 复审条件：在对外网暴露管理后台、引入新管理员角色体系或下一版本规划时，必须重新评估并补齐多因素认证；补齐前不得扩大管理后台网络暴露面；本轮偏离须经独立 Critic 与 G2 门禁确认并记录在 TD-RBAC-001 §8.2。
  - 偏离二（独立账号体系）：
    - 原因：需求定义单一 UserAccount 与角色权限模型同时承载管理端与业务项目用户，业务项目按 Q-TD-07 复用底座登录接口与会话能力，未设计独立管理账号表或独立认证链；若另建独立体系将形成账号双轨并与需求账号模型冲突。
    - 影响：管理端与业务项目共享同一账号凭证池，若普通用户凭据泄露且被授予管理权限项，则可能触达管理功能；因此管理权限必须严格按角色、权限标识与数据范围最小授权，管理端入口仅限企业内网。
    - 补偿控制：管理操作默认拒绝并逐请求校验权限标识与数据范围；内置超级管理员角色与初始管理员账号保护；管理端独立部署入口且仅企业内网访问；管理权限项与业务权限项统一纳入角色授权与审计；全部管理写操作审计、查看完整信息与审计导出单独权限并审计；初始管理员强制改密、会话有效期与强制下线、登录频率限制与失败锁定、HTTPS 传输；敏感信息默认脱敏。
    - 复审条件：在对外网暴露管理后台、引入独立运维管理域或下一版本规划时，重新评估独立管理账号体系/单点登录方案，必要时走变更流程补齐并更新 ADR。
## 5. 影响与约束
- 性能：BCrypt 校验为 CPU 密集操作，成本因子需在登录 50 并发平均响应≤3 秒目标内验证；如成本调整导致超限，优先优化查询与资源而不是降低安全强度。
- 兼容性：密码散列算法固定为 BCrypt；未来切换算法需新 ADR 并支持渐进式重散列，不得直接改写既有散列导致无法验证。
- 安全控制依赖：首版无多因素认证，管理后台仅允许内网部署（PRD-100 第 10 节）；若网络边界变化必须先复审本偏离；补偿控制任一失效须视为安全事件处理。
- 审计与隐私：初始超级管理员初始凭证由部署受控密钥注入；管理员重置密码由管理端经 IF-USER-06 受控输入并经 IF-AUTH-10/IF-AUTH-12 校验写入；用户修改密码经 HTTPS 提交；密码值不落日志、审计、文档与导出；审计仅记录操作类型、对象与结果；用户删除后个人信息清除但审计事实按 180 天保留。
- 条款偏离记录：本 ADR 明确引用《安全开发规范》2.4 并登记两项偏离（多因素认证、管理端与业务项目共用账号体系）的原因、影响、补偿与复审条件；其余安全强制条款（2.1、2.5、3.2、7.4）均按 compliant 执行，不偏离。
<!-- ctx:end -->
<!-- ctx:ADR-0006 -->
## 3. 选定方案
选定方案 A：成功同本地事务、失败独立事务 + 同步流式 CSV；状态：已采纳；决策日期：2026-12-30（Q-TD-05）。
- 管理写操作：在业务应用服务编排中，成功路径将业务数据变更与操作审计记录写入同一本地事务提交，保证不存在“业务成功但审计缺失”的结果；事务回滚时业务数据不生效；失败路径在捕获校验失败或业务异常后，使用独立新事务写入失败审计（含操作人、时间、来源地址、模块、操作类型、操作对象、结果失败与失败原因），不受业务事务回滚影响；失败审计写入失败时按有限次数重试，仍失败记录 ERROR 日志并触发告警，不静默丢失且不覆盖原业务错误。
- 无业务事务的独立留痕：查看用户完整信息、查看完整审计账号等敏感数据读取，以及审计导出开始即留痕的独立事务写入，采用“先留痕成功再返回敏感数据/开始流式输出”的顺序；独立 MySQL 事务写入失败时最多重试 3 次，仍失败按失败关闭处理：敏感数据读取不返回完整姓名、完整登录账号或完整操作人账号（由 API 文档登记独立留痕失败错误码并返回 HTTP 500），审计导出不开始流式输出（返回导出失败错误语义），同时记录 ERROR 日志并触发 P1 告警。无权限、参数非法、资源不存在、并发超限等拒绝类请求的失败审计写入失败不改变原拒绝响应且不返回任何敏感数据，仍记录 ERROR 日志并触发 P1 告警。审计日志只追加，不提供补记或更新既有记录。
- 认证与登录日志：登录成功时执行 MySQL 事务提交登录成功日志并清零凭证失败计数，同时按 ADR-0003 写入 Redis 会话；Redis 写入失败不返回成功，MySQL 提交失败删除 Redis 会话并返回失败；登录失败、验证码失败、频率限制拒绝、锁定拒绝等在独立事务写登录失败日志（含失败原因，不记录密码与验证码）；退出登录与强制下线在更新会话状态同时记录登录日志；强制下线同时写一条操作审计，且更新 auth_session 状态、写登录日志与写操作审计必须在同一 MySQL 本地事务提交，任一写入失败整体回滚并返回失败（强制下线不生效，不产生单边日志或单方补偿需求）。
- 日志内容与脱敏：日志仅记录操作事实与结果、变更前后值与失败原因；禁止写入密码明文/密文/哈希、图形验证码、令牌与凭据；审计查询界面账号与操作人默认脱敏，具备敏感数据查看权限的管理员查看完整账号需单独权限并记录操作审计（成功与失败均记）；登录日志与操作审计导出文件保留完整账号/操作人账号以满足追溯要求，导出必须是受导出权限约束的独立操作并记录导出审计（含导出条件与结果）。
- 导出实现：IF-AUDIT-03 与 IF-AUDIT-04 采用同步流式 CSV 下载（非 JSON 包络，符合接口设计规范 3.1 文件下载例外），按查询条件边查询边写出，避免将大量记录一次性载入内存；单次响应的 JSON 1 MB 限制不适用于该文件下载响应；导出前校验导出权限与查询条件，拒绝时不下发文件并在独立事务记录一条结果失败且失败原因为无权限的操作审计（兼容 AC-AUDIT-01-13）；单次导出时间范围跨度不超过 366 天，导出筛选的 startTime 与 endTime 须同时提供或同时省略（仅提供其一时预检拒绝）；单用户同一时刻进行中的导出最多 1 个（操作审计导出与登录日志导出合并计数），单实例全局同时进行中的导出最多 10 个；单次导出总时长上限 300 秒，超时或客户端中断时中止查询、关闭游标与数据库连接并立即归还连接池；通过预检后在开始流式输出前，先在独立 MySQL 事务写入一条操作类型为导出、包含导出条件与结果成功的审计记录，作为“开始即留痕”，该审计写入最多重试 3 次，仍失败不得开始流式输出、返回导出失败错误语义并记录 ERROR 日志与 P1 告警：正常完成时该记录即为本次导出唯一审计记录（兼容 AC-AUDIT-01-12“各新增一条”）；流式过程中若捕获异常、超时或客户端中断，则中止查询并释放连接后追加一条结果失败、记录失败原因的导出审计记录（追加写入失败仍记录 ERROR 日志与 P1 告警），形成“开始即留痕 + 中断追加失败”口径（正常成功仍仅一条，异常场景允许两条）；进程崩溃或强杀时开始记录已落库可追溯，不更新既有审计记录（保持只追加）；导出条件与账号脱敏规则同查询接口。
- 日志不可篡改与保留：不提供任何修改或删除登录日志/操作审计的接口或管理端功能（包括超级管理员）；数据库应用账号对 audit_login_log 与 audit_operation_log 仅授予 INSERT 与 SELECT 权限，不授予 UPDATE/DELETE；日志按自然月分区并保留不少于 180 天，产生满 180 天（含）的记录仍可查询与导出；分区的分片要素、预留分区、归档频率（每月一次）、受控归档存储位置与归档查询方式见 ADR-0009，超过 180 天由运维使用独立归档账号按规范归档后清理分区，应用账号不执行清理。登录日志与操作审计的查询按操作时间倒序，排序唯一确定（时间相同时按主键兜底），浅翻页（偏移≤10000）使用 pageNum/pageSize；未传 cursor 且偏移将超过 10000 时返回分页参数错误、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用基于操作时间与主键的 cursor/next_cursor 游标分页（具体错误码由 API 文档登记），满足 AC-AUDIT-01-11 无重复无遗漏与《接口设计规范》2.5。
- 审计范围：操作审计覆盖全部管理写操作（用户、角色、菜单、部门、字典、参数、安全策略的新增/修改/删除/启停/授权/数据范围/重置密码/强制下线）以及用户修改本人密码（含强制改密）、查看用户完整信息、审计导出（成功与失败）；登录日志覆盖登录成功、登录失败、退出登录、强制下线；通过统一审计接口集中落库，禁止各模块直接写审计表或绕过审计直写业务表。
## 5. 影响与约束
- 性能：成功路径增加一次审计插入，事务时长需控制在 1 秒内并避免远程调用；失败路径独立事务增加连接占用，需控制重试次数并告警；审计查询依赖时间分区裁剪与匹配索引，在在线窗口峰值约 2,150 万条（6 个完整月加当月最长约 215 天；1,800 万条/180 天作为常规基线）、50 并发按时间范围查询并覆盖跨月分区裁剪与深翻页（游标分页）场景下平均响应≤3 秒、失败率<1%，10 万条规模作为回归基线；导出受 366 天跨度、单用户 1 个/单实例 10 个并发上限与 300 秒总时长约束，超时或客户端中断时立即释放数据库连接，防止连接池与数据库资源耗尽。
- 一致性：管理写成功与审计原子提交；失败审计独立事务不保证与业务“同一瞬间”，但必须完整记录失败结果与原因；强制下线的 auth_session 状态、登录日志与操作审计在同一 MySQL 本地事务原子提交，任一写入失败整体回滚并返回失败，不再采用分别落库与单方失败补偿（Redis 活跃索引清理失败仍按 ADR-0003 §3 有限重试、P1 告警与待补偿）；无业务事务的独立审计留痕重试 3 次仍失败时按失败关闭处理，不返回敏感数据、不开始流式输出并记录 ERROR 日志与 P1 告警。
- 容量与运维：登录日志与操作审计 180 天约 1,800 万条、在线窗口峰值约 2,150 万条（6 个完整月加当月最长约 215 天，按每日 10 万条上限），必须采用月度分区、索引设计、运维归档清理与容量监控；应用账号无修改删除权限，运维归档账号独立并受最小权限控制；日志保留与清理不得删除满 180 天的记录。
- 安全与隐私：日志中不记录密码、验证码、令牌与凭据；查询默认脱敏、完整账号查看与导出均需单独权限并留痕；导出文件含完整账号需按敏感数据管理与访问控制，不在浏览器持久缓存。
- 前端与接口：导出使用文件下载而非 JSON 包络，API 文档需明确该例外与响应头、权限、筛选条件与错误语义；前端不得将导出文件长期存储，需提示导出行为被审计。
<!-- ctx:end -->
<!-- ctx:API-RBAC-001 -->
## 2. 接口详情
### 2.1 统一响应信封
|字段|类型|可空|说明|
|---|---|---|---|
|code|integer|否|业务结果码：0 表示成功，非 0 为六位整数错误码（如 100001）|
|message|string|否|结果说明，成功时为 success；失败时为具体失败原因|
|data|object\|null|是|业务数据载荷，失败或无数据时为 null|
|traceId|string|否|链路追踪标识，与响应头 X-Trace-Id 关联|
#### API-RBAC-001-02 登录认证
- 接口项：IF-AUTH-02；方法与路径：POST /v1/auth/login；operationId：login
- 幂等：豁免幂等键（路径包含契约豁免关键字 login；登录为一次性认证动作，不重放首次响应）
- 请求参数：无
- 请求体：LoginRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：LoginResponse（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110001（400 验证码无效或已过期）、110002（401 账号或密码错误）、110003（401 账号已停用）、110004（401 账号已锁定，剩余 {remainingMinutes} 分钟）、110005（429 请求过于频繁，请稍后重试）
- 行为说明：依次执行频率限制、验证码校验、账号存在且启用、锁定状态与密码匹配校验；密码到期或需强制改密时仍登录成功并在响应 flags 中返回 passwordExpired 或 passwordChangeRequired；失败响应不返回令牌与用户数据。
#### API-RBAC-001-06 查询安全策略
- 接口项：IF-AUTH-06；方法与路径：GET /v1/auth/security-policy；operationId：getSecurityPolicy
- 幂等：GET 查询接口不要求幂等键
- 请求参数：无
- 请求体：无
- 响应 data：SecurityPolicy（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）
- 行为说明：返回 9 项安全策略当前值；未保存的策略项按系统默认值返回，version 为策略集合乐观锁版本（未保存过为 0）。
#### API-RBAC-001-07 修改安全策略
- 接口项：IF-AUTH-07；方法与路径：PUT /v1/auth/security-policy；operationId：updateSecurityPolicy
- 幂等：必须提供 Idempotency-Key；同键同参重放首次响应并返回 Idempotent-Replay: true，同键异参 100006
- 幂等指纹白名单：passwordMinLength、passwordMaxLength、passwordRequiredCategories、passwordExpireDays、sessionIdleMinutes、sessionAbsoluteHours、captchaExpireMinutes、loginFailThreshold、loginLockMinutes、version；首次响应快照白名单：passwordMinLength、passwordMaxLength、passwordRequiredCategories、passwordExpireDays、sessionIdleMinutes、sessionAbsoluteHours、captchaExpireMinutes、loginFailThreshold、loginLockMinutes、version；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，个人敏感字段（如 loginAccount、realName）与密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应
- 请求参数：无
- 请求体：UpdateSecurityPolicyRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：SecurityPolicy（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100003（403 无操作权限）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110006（403 密码已过期，请先修改密码）、110007（403 须先修改密码）、110013（400 安全策略参数不合法）
- 行为说明：全量保存 9 项策略并按 version 乐观锁校验；非法参数返回 110013 且保持原值；保存成功后立即对新登录、新改密与新设置密码生效并记录变更前后值审计。
#### API-RBAC-001-08 修改本人密码
- 接口项：IF-AUTH-08；方法与路径：POST /v1/auth/password/change；operationId：changeOwnPassword
- 幂等：必须提供 Idempotency-Key；幂等请求指纹白名单为空（oldPassword、newPassword、confirmPassword 全部排除，密码值不写入幂等记录与响应快照）；客户端每次用户提交改密必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键重放不再次修改密码并返回带 Idempotent-Replay: true 的首次响应（data 为 null）
- 幂等指纹白名单：无（密码字段全部排除，同键不同密码按同参重放首次响应）；首次响应快照白名单：无（响应 data 为 null）；请求指纹同时纳入认证用户标识摘要（不单独落列/不保存明文）；未列入白名单的字段不参与同键异参判定，oldPassword、newPassword、confirmPassword 等密码字段始终排除；同一接口同一幂等键跨用户复用必异指纹，返回 409 与 100006 且不重放他人响应；客户端每次用户提交改密必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键；同键重放不再次改密并返回带 Idempotent-Replay: true 的首次响应，客户端不得将重放视为新密码已生效
- 请求参数：无
- 请求体：ChangePasswordRequest（字段见 2.2；Content-Type: application/json）
- 响应 data：null（无业务数据）；成功返回 HTTP 200、code=0、message=success
- 错误码：100001（400 请求参数不合法）、100002（401 未认证或凭证已过期）、100005（409 资源状态冲突）、100006（409 幂等键对应的请求参数不一致）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）、110008（400 密码长度不满足要求）、110009（400 密码长度超出上限）、110010（400 密码字符类别数量不足）、110011（400 原密码不正确）、110012（400 两次输入的新密码不一致）
- 行为说明：校验原密码、两次新密码一致性与密码复杂度后保存新密码；保持当前会话有效并失效该用户其他在线会话；记录操作审计且不记录任何密码值；强制改密与密码过期状态下允许调用；同键重放不再次改密，客户端不得将重放视为新密码已生效。
#### API-RBAC-001-09 会话校验与认证上下文解析
- 接口项：IF-AUTH-09；方法与路径：GET /v1/auth/session；operationId：getSessionContext
- 幂等：GET 查询接口不要求幂等键；按令牌摘要校验并刷新最后活动时间 TTL（节流写回 auth_session）
- 请求参数：无
- 请求体：无
- 响应 data：SessionContext（字段见 2.2）；成功返回 HTTP 200、code=0、message=success
- 错误码：100002（401 未认证或凭证已过期）、100007（500 系统繁忙，请稍后重试）、100500（500 系统内部错误）
- 行为说明：校验 Authorization 中的不透明令牌摘要、Redis 活跃会话索引与空闲/绝对有效期，并复核 auth_session 为 ACTIVE 且未过期、用户存在且启用；返回当前用户身份与强制改密/密码过期标记；未登录、过期、失效或 Redis 不可用拒绝。密码过期或强制改密状态下仍允许调用本接口获取标记，便于跳转改密页面；业务受保护操作仍按 110006/110007 拒绝。本接口按令牌摘要刷新最后活动时间 TTL 并按不超过 60 秒节流写回 auth_session，属于《接口设计规范》2.2“GET 不得产生副作用”的已知例外，不修改业务数据。
#### LoginRequest
登录请求
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|loginAccount|string|否|是|登录账号|
|password|string|否|是|登录密码（仅当次校验使用，不写入日志、审计与幂等快照）|
|captchaId|string|否|否|IF-AUTH-01 返回的图形验证码标识；未提交、为空或不匹配时由业务校验返回 110001|
|captchaCode|string|否|否|用户输入的图形验证码文本；未提交、为空、不匹配或重复使用时由业务校验返回 110001|
#### LoginUser
当前登录用户摘要
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|userId|string|否|是|用户标识|
|loginAccount|string|否|是|登录账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***）|
|realName|string|否|是|姓名（姓名默认脱敏：保留姓氏（首字符），其余字符替换为 *，如 张*）|
|deptId|string|否|是|归属部门标识|
#### LoginResponse
登录成功响应；token 不进入日志和幂等快照
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|token|string|否|是|高熵随机不透明会话令牌；仅本次响应返回，客户端仅存内存并放入 Authorization 请求头，不写入 URL、日志或浏览器持久存储|
|expiresAt|string|否|是|会话绝对失效时间（ISO 8601 带 +08:00 偏移）|
|passwordChangeRequired|boolean|否|是|是否须先修改密码（首次登录或管理员重置密码后为 true）|
|passwordExpired|boolean|否|是|密码是否已过期|
|user|LoginUser|否|是||
#### SecurityPolicy
安全策略参数与集合版本
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|passwordMinLength|integer|否|是|密码最小长度|
|passwordMaxLength|integer|否|是|密码最大长度（须不小于 passwordMinLength）|
|passwordRequiredCategories|integer|否|是|必需字符类别数（大写字母、小写字母、数字、特殊字符）|
|passwordExpireDays|integer|否|是|密码有效期（天）|
|sessionIdleMinutes|integer|否|是|会话空闲有效期（分钟）|
|sessionAbsoluteHours|integer|否|是|会话绝对有效期（小时）|
|captchaExpireMinutes|integer|否|是|图形验证码有效期（分钟）|
|loginFailThreshold|integer|否|是|连续登录失败锁定阈值（次）|
|loginLockMinutes|integer|否|是|登录锁定时长（分钟）|
|version|integer|否|是|安全策略集合乐观锁版本号（与 9 项策略行 version 一致）；未保存过为 0，每次保存成功后加 1|
#### UpdateSecurityPolicyRequest
安全策略保存请求（全量 9 项参数加版本号；范围与交叉校验由业务执行并返回 110013）
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|passwordMinLength|integer|否|是|密码最小长度，合法范围 6 至 20 字符；越界或最小长度大于最大长度返回 110013|
|passwordMaxLength|integer|否|是|密码最大长度，合法范围 8 至 32 字符且不小于 passwordMinLength；越界返回 110013|
|passwordRequiredCategories|integer|否|是|必需字符类别数，合法范围 2 至 4；越界返回 110013|
|passwordExpireDays|integer|否|是|密码有效期（天），合法范围 1 至 365；越界返回 110013|
|sessionIdleMinutes|integer|否|是|会话空闲有效期（分钟），合法范围 5 至 120；越界返回 110013|
|sessionAbsoluteHours|integer|否|是|会话绝对有效期（小时），合法范围 1 至 24；越界返回 110013|
|captchaExpireMinutes|integer|否|是|图形验证码有效期（分钟），合法范围 1 至 10；越界返回 110013|
|loginFailThreshold|integer|否|是|连续登录失败锁定阈值（次），合法范围 3 至 10；越界返回 110013|
|loginLockMinutes|integer|否|是|登录锁定时长（分钟），合法范围 1 至 60；越界返回 110013|
|version|integer|否|是|安全策略集合乐观锁版本号|
#### ChangePasswordRequest
修改本人密码请求；幂等请求指纹排除三个密码字段
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|oldPassword|string|否|是|原密码|
|newPassword|string|否|是|新密码（按当前安全策略校验长度与字符类别）|
|confirmPassword|string|否|是|确认新密码（必须与 newPassword 相同）|
#### SessionContext
当前会话认证上下文
|属性|类型|可空|必填|说明|
|---|---|---|---|---|
|userId|string|否|是|当前用户标识|
|loginAccount|string|否|是|当前登录账号（登录账号默认脱敏：保留首末字符，中间为 ***；长度不足 3 全部为 ***，如 z***n、ab 显示为 ***）|
|realName|string|否|是|当前用户姓名（姓名默认脱敏：保留姓氏（首字符），其余字符替换为 *，如 张*）|
|deptId|string|否|是|当前用户归属部门标识|
|passwordChangeRequired|boolean|否|是|是否须先修改密码|
|passwordExpired|boolean|否|是|密码是否已过期|
<!-- ctx:end -->
<!-- ctx:DB-RBAC-001 -->
## 2. 表清单
全部 17 张表均为首版新增业务表；每张表仅由所属模块读写，无数据库外键与级联。DDL 中的表/字段注释与 §3、§4 保持一致。数据库 riccon_rbac 另由 Flyway 迁移工具创建 1 张迁移元数据表 flyway_schema_history（非业务表，结构由 Flyway 管理，不纳入本表清单与 17 张业务表 DDL；权限与回滚见 §8、§9）。
|表名|用途|
|---|---|
|auth_credential|MOD-AUTH；用户凭证与登录失败锁定状态（高敏感）|
|auth_session|MOD-AUTH；会话持久事实源，支持失效复核、Redis 活跃索引重建、失效后 7 天保留与待补偿标记（高敏感）|
|auth_security_policy|MOD-AUTH；安全策略 9 项可配置参数当前值，未保存时按应用默认值生效，当前值长期保留（内部）|
### auth_credential 表结构
```sql
CREATE TABLE auth_credential (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id',
  password_hash VARCHAR(100) NOT NULL COMMENT '密码 BCrypt 加盐散列，不可逆存储，禁止存明文或可逆加密',
  password_changed_time DATETIME(3) NOT NULL COMMENT '密码最近设置或修改时间（UTC+8）',
  failed_attempt_count SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '连续密码失败次数，仅账号启用且密码不匹配时累计',
  lock_until_time DATETIME(3) NULL DEFAULT NULL COMMENT '锁定截止时间（UTC+8），NULL 表示未锁定',
  is_password_change_required TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否强制改密：0 否，1 是',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_auth_credential_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='用户凭证与登录失败锁定状态（MOD-AUTH，高敏感）';
```
### auth_session 表结构
```sql
CREATE TABLE auth_session (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户标识，逻辑关联 user_account.id',
  token_digest CHAR(64) NOT NULL COMMENT '会话令牌 SHA-256 摘要（64 位十六进制），不保存令牌明文',
  login_time DATETIME(3) NOT NULL COMMENT '登录成功时间（UTC+8）',
  last_active_time DATETIME(3) NOT NULL COMMENT '最后活动时间（UTC+8），按不超过 60 秒节流写回',
  source_ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT '登录来源地址，IPv4/IPv6 或可信代理解析后的来源地址',
  absolute_expire_time DATETIME(3) NOT NULL COMMENT '绝对失效时间（UTC+8），登录时间加绝对有效期',
  session_status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '会话状态：1 有效 ACTIVE，2 到期失效 EXPIRED，3 主动退出 LOGOUT，4 强制下线 FORCED_OFFLINE，5 其他失效 INVALIDATED',
  invalid_time DATETIME(3) NULL DEFAULT NULL COMMENT '失效时间（UTC+8），有效会话为 NULL',
  is_redis_cleanup_pending TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Redis 活跃索引清理待补偿标志：0 否，1 是',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_auth_session_token_digest (token_digest),
  KEY idx_auth_session_user_id_session_status_invalid_time (user_id, session_status, invalid_time),
  KEY idx_auth_session_session_status_invalid_time (session_status, invalid_time),
  KEY idx_auth_session_session_status_absolute_expire_time (session_status, absolute_expire_time),
  KEY idx_auth_session_session_status_last_active_time (session_status, last_active_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='会话持久事实源（MOD-AUTH，高敏感，失效后保留 7 天）';
```
### auth_security_policy 表结构
```sql
CREATE TABLE auth_security_policy (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  policy_key VARCHAR(64) NOT NULL COMMENT '策略项编码，9 项：password_min_length、password_max_length、password_required_categories、password_expire_days、session_idle_minutes、session_absolute_hours、captcha_expire_minutes、login_fail_threshold、login_lock_minutes',
  policy_value INT UNSIGNED NOT NULL COMMENT '策略当前值，整数，单位与合法范围由应用按 BR-AUTH-01-12 校验，默认值见 §3.2',
  version INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间（UTC+8）',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间（UTC+8）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_auth_security_policy_policy_key (policy_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_cs COMMENT='安全策略参数当前值（MOD-AUTH，内部，当前值长期保留）';
```
## 3. 字段定义
本节逐表列出全部字段的名称、类型、可空性、默认值与含义，字段定义与 §2 DDL 完全一致；所有表与字段均有注释，状态/类型/标志字段注释列全取值；可空字段仅 auth_credential.lock_until_time（未锁定）、auth_session.invalid_time（会话仍有效）、menu_node.permission_code（目录无权限标识，MySQL 唯一索引允许多个 NULL 但相同非 NULL 权限标识仅允许一条未删除记录）。密码、验证码、令牌明文不落库；审计表不存储密码、验证码、令牌等敏感值；审计快照记录真实非凭据业务值，姓名/登录账号在查询、详情展示层按 §7.3 脱敏；布尔含义字段统一 is_ 前缀。
### 3.1 全部表字段定义
|表|字段|类型|可空|默认值|说明|
|---|---|---|---|---|---|
|auth_credential|id|BIGINT UNSIGNED|否|无|主键|
|auth_credential|user_id|BIGINT UNSIGNED|否|无|用户标识，逻辑关联 user_account.id|
|auth_credential|password_hash|VARCHAR(100)|否|无|密码 BCrypt 加盐散列，不可逆存储，禁止存明文或可逆加密|
|auth_credential|password_changed_time|DATETIME(3)|否|无|密码最近设置或修改时间（UTC+8）|
|auth_credential|failed_attempt_count|SMALLINT UNSIGNED|否|0|连续密码失败次数，仅账号启用且密码不匹配时累计|
|auth_credential|lock_until_time|DATETIME(3)|是|NULL|锁定截止时间（UTC+8），NULL 表示未锁定|
|auth_credential|is_password_change_required|TINYINT UNSIGNED|否|0|是否强制改密：0 否，1 是|
|auth_credential|version|INT UNSIGNED|否|0|乐观锁版本号|
|auth_credential|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|auth_credential|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|auth_session|id|BIGINT UNSIGNED|否|无|主键|
|auth_session|user_id|BIGINT UNSIGNED|否|无|用户标识，逻辑关联 user_account.id|
|auth_session|token_digest|CHAR(64)|否|无|会话令牌 SHA-256 摘要（64 位十六进制），不保存令牌明文|
|auth_session|login_time|DATETIME(3)|否|无|登录成功时间（UTC+8）|
|auth_session|last_active_time|DATETIME(3)|否|无|最后活动时间（UTC+8），按不超过 60 秒节流写回|
|auth_session|source_ip|VARCHAR(64)|否|空串|登录来源地址，IPv4/IPv6 或可信代理解析后的来源地址|
|auth_session|absolute_expire_time|DATETIME(3)|否|无|绝对失效时间（UTC+8），登录时间加绝对有效期|
|auth_session|session_status|TINYINT UNSIGNED|否|1|会话状态：1 有效 ACTIVE，2 到期失效 EXPIRED，3 主动退出 LOGOUT，4 强制下线 FORCED_OFFLINE，5 其他失效 INVALIDATED|
|auth_session|invalid_time|DATETIME(3)|是|NULL|失效时间（UTC+8），有效会话为 NULL|
|auth_session|is_redis_cleanup_pending|TINYINT UNSIGNED|否|0|Redis 活跃索引清理待补偿标志：0 否，1 是|
|auth_session|version|INT UNSIGNED|否|0|乐观锁版本号|
|auth_session|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|auth_session|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
|auth_security_policy|id|BIGINT UNSIGNED|否|无|主键|
|auth_security_policy|policy_key|VARCHAR(64)|否|无|策略项编码，9 项：password_min_length、password_max_length、password_required_categories、password_expire_days、session_idle_minutes、session_absolute_hours、captcha_expire_minutes、login_fail_threshold、login_lock_minutes|
|auth_security_policy|policy_value|INT UNSIGNED|否|无|策略当前值，整数，单位与合法范围由应用按 BR-AUTH-01-12 校验，默认值见 §3.2|
|auth_security_policy|version|INT UNSIGNED|否|0|乐观锁版本号|
|auth_security_policy|create_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|创建时间（UTC+8）|
|auth_security_policy|update_time|DATETIME(3)|否|CURRENT_TIMESTAMP(3)|更新时间（UTC+8）|
### 3.2 安全策略项取值基线
auth_security_policy 按策略项编码存储当前值；未保存的策略项在表中无行，由应用按下列默认值生效。保存时按 policy_key 更新或插入，使用 version 乐观锁，非法值拒绝且保持原值。
|策略项编码（policy_key）|含义|默认值|合法范围|单位|
|---|---|---|---|---|
|password_min_length|密码最小长度|8|6 至 20|字符|
|password_max_length|密码最大长度|20|8 至 32|字符|
|password_required_categories|必需字符类别数|3|2 至 4|类|
|password_expire_days|密码有效期|90|1 至 365|天|
|session_idle_minutes|登录空闲有效期|30|5 至 120|分钟|
|session_absolute_hours|登录绝对有效期|8|1 至 24|小时|
|captcha_expire_minutes|图形验证码有效期|5|1 至 10|分钟|
|login_fail_threshold|连续登录失败锁定阈值|5|3 至 10|次|
|login_lock_minutes|登录锁定时长|15|1 至 60|分钟|
## 4. 索引设计
全库索引名遵循 uk_字段名、idx_字段名 命名（含表名与字段顺序），索引名长度均不超过 64 个字符；主键约束统一为 PRIMARY KEY (id)，两张审计日志分区表为 PRIMARY KEY (id, operate_time)。每表二级索引不超过 5 个；唯一索引均基于业务唯一键（逻辑删除表包含 delete_token），无 is_deleted 唯一索引；引用其他表标识的字段均有索引覆盖；未在区分度低的单列上建立索引。所有被索引的字符串列长度均不超过 100 字符（permission_code、item_value、param_code、interface_code、idempotency_key 为 VARCHAR(100)，其余索引字符串列更短），满足《MySQL 数据库设计规范》6.3 对超过 100 字符字段使用前缀索引的前置条件不成立，故使用完整列索引保持唯一性语义。
### 4.1 索引清单
|索引名|表|字段|类型|
|---|---|---|---|
|uk_auth_credential_user_id|auth_credential|user_id|唯一索引|
|uk_auth_session_token_digest|auth_session|token_digest|唯一索引|
|idx_auth_session_user_id_session_status_invalid_time|auth_session|user_id, session_status, invalid_time|普通索引|
|idx_auth_session_session_status_invalid_time|auth_session|session_status, invalid_time|普通索引|
|idx_auth_session_session_status_absolute_expire_time|auth_session|session_status, absolute_expire_time|普通索引|
|idx_auth_session_session_status_last_active_time|auth_session|session_status, last_active_time|普通索引|
|uk_auth_security_policy_policy_key|auth_security_policy|policy_key|唯一索引|
### 4.2 核心查询与索引对应
所有 SQL 均使用参数绑定（? 占位），禁止拼接外部输入、禁止 SELECT *、单条 SQL 关联表不超过 3 张、IN 元素不超过 1,000 个、批量插入/更新单批不超过 500 条；**列表与分页接口**返回多行查询单页不超过 200 条；菜单树/部门树按 §1.2 的 8.5 边界说明全量加载≤5,000/≤2,000 低增长节点在内存构树，不按列表分页。禁止在索引列使用左/全模糊 LIKE 或函数。筛选语义统一：用户列表 login_account/real_name 与字典项列表 item_label 按包含关系筛选，且由应用层执行包含匹配（SQL 不在任何列使用 LIKE/函数，不登记 8.6 偏离）；字典项列表 item_value 按精确等值筛选；数据范围由应用层按 IF-ROLE-10/IF-ROLE-11 合并后转换为可索引条件：全部/部门集合走可选 dept_id IN，仅本人（data_scope_type=4）走主键 id = ?，空范围（无启用角色）不发起查询直接返回空分页与 total=0。无账号/姓名包含筛选时使用数据库侧确定性分页 WHERE is_deleted = 0 [AND enable_status = ?] [AND id = ? 或 dept_id IN ...] ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ?（pageSize≤200，total 用同条件 COUNT(*)；部门集合≤1,000 单查询，>1,000 时按每批≤1,000 拆为互斥分支的 UNION ALL 派生表，外层统一 ORDER BY create_time DESC, id DESC LIMIT ? OFFSET ? 并用外层 SELECT COUNT(*)）；有账号/姓名包含筛选时 SQL 仅含 is_deleted = 0、可选 enable_status、仅本人 id = ?、部门≤1,000 时的 dept_id IN（部门>1,000 时不构造超限 IN，部门归属在应用层过滤）及键集条件 (create_time, id) < (?, ?)，按 ORDER BY create_time DESC, id DESC LIMIT 200 全局分批读取，应用层做包含匹配（账号/姓名同时传入时按 AND 组合）、统计 total 并截取请求页；正常规模按 TD §6.2 用户≤10,000（约 50 批×200），**超过 10,000 时继续按每批≤200 键集读取直至候选耗尽并输出 WARN/触发容量告警，禁止静默截断或固定 50 批截断**；每批 SQL 返回≤200 行、不一次性读取全表。角色、菜单、部门、字典类型、参数列表的 name/code/status 等字段按精确等值，字典项列表按 DQ-18（item_value 精确等值、item_label 应用层包含匹配），用户状态等值；审计日志操作人按 operator_account 精确等值（不按 operator_id 筛选），登录日志账号按 login_account 精确等值，来源地址精确等值，模块类型/操作类型/结果状态/事件类型按枚举编码等值，时间范围为 operate_time 区间；审计查询 total 采用 §6.2 封顶计数口径。下表为设计期静态核对结果；峰值数据量的单分区 EXPLAIN 抽样、多分区默认查询、用户列表应用层包含筛选分批路径、封顶 total 与 50 并发压测阶段见 §6.3。
|编号|场景与接口项|过滤条件|排序/分页|预期使用索引|设计核对|
|---|---|---|---|---|---|
|DQ-02|凭证读取、失败计数、锁定更新与重置密码|auth_credential WHERE user_id = ?；凭证更新 WHERE id = ? AND version = ?；重置密码在同一本地事务按 user_account WHERE id = ? AND version = ? 校验并更新 user_account.version = version + 1，同时更新 auth_credential 并 auth_credential.version = version + 1|单行|uk_auth_credential_user_id；主键|失败计数与状态按主键加 version 乐观锁更新；重置密码以 user_account.version 作为对外乐观锁版本并返回更新后的 version，auth_credential.version 同步递增|
|DQ-03|会话校验、活动刷新与失效复核|auth_session WHERE token_digest = ?；按令牌摘要唯一命中|单行|uk_auth_session_token_digest|每次请求复核 session_status = 1 AND absolute_expire_time > ?；最后活动时间按 60 秒节流更新|
|DQ-04|按用户失效会话与在线会话关联|WHERE user_id = ? AND session_status = 1|批处理|idx_auth_session_user_id_session_status_invalid_time|用户停用/删除/重置或修改密码/强制下线时在调用方事务内批量置失效并写 invalid_time；随后按 7 天规则由 DQ-17 清理|
|DQ-16|安全策略查询与保存|auth_security_policy WHERE policy_key = ?；保存按 policy_key 更新或插入|单行/9 项小结果集|uk_auth_security_policy_policy_key|表 ≤50 行，缺行返回应用默认值；更新带 version 乐观锁，非法值拒绝且保持原值|
|DQ-17|会话到期标记与 7 天清理（应用惰性清理/运维脚本；不新增定时任务表）|绝对到期 WHERE session_status = 1 AND absolute_expire_time < ? ORDER BY absolute_expire_time, id LIMIT 500；空闲到期 WHERE session_status = 1 AND last_active_time < ? ORDER BY last_active_time, id LIMIT 500（空闲 cutoff 为当前时间减当前 session_idle_minutes）；失效清理 DELETE WHERE session_status IN (2,3,4,5) AND invalid_time < ? ORDER BY invalid_time, id LIMIT 500|批处理，单批≤500 条，按时间+主键确定推进|idx_auth_session_session_status_absolute_expire_time、idx_auth_session_session_status_last_active_time、idx_auth_session_session_status_invalid_time|等值列 session_status 在前、范围列 absolute_expire_time/last_active_time/invalid_time 在后，符合《MySQL 数据库设计规范》6.2；覆盖从未再访问但已到期（绝对或空闲）的 session_status=1 记录：先批量更新为 session_status=2、invalid_time=?、version=version+1，保留 7 天后再物理删除；清理不在 Redis 访问，仅更新 MySQL 状态，不推翻 §6.1 会话行数估算|
低区分度组合索引说明（响应评审 S3）：auth_session 的 session_status 为等值/IN 条件、时间字段为范围列，按《MySQL 数据库设计规范》6.2 等值列必须在前；session_status=1 仅对应活动会话（≤1,000，相对失效保留集合为高选择性小集合），session_status IN (2,3,4,5) 配合 invalid_time < ? 按时间范围分批推进。上述组合索引均为等值/范围查询路径而非低区分度单列索引，选择性、执行计划与多分区默认查询效果在 G3 以代表性数据与 EXPLAIN 复核，如不满足再按变更流程评估其他组合索引或调整索引清单。
## 5. 参照关系
全库不建立数据库外键与级联；下表参照关系均由应用层在事务或公开接口（TD §7）中校验并维护，禁止跨模块直接表访问（TD §4.2、§4.3）。
|来源表.字段|目标表.字段|关系|删除/变更联动|完整性保障方式|
|---|---|---|---|---|
|auth_credential.user_id|user_account.id|1 对 1（随用户存续）|删除用户时同一本地事务经 IF-AUTH-13 物理删除凭证行；新增/改密经 IF-AUTH-10、IF-AUTH-12 更新凭证；重置密码由 IF-USER-06 在同一事务校验并递增 user_account.version，同时经 IF-AUTH-12 更新凭证并递增 auth_credential.version|MOD-AUTH 独占读写；凭证唯一键 user_id；应用校验用户存在|
|auth_session.user_id|user_account.id|1 对 N|停用/删除/重置密码经 IF-AUTH-11 同一事务标记会话失效；删除用户后 7 天内由会话清理物理删除|MOD-AUTH 独占读写；session_status 与 invalid_time 复核；应用校验用户状态|
|auth_security_policy.policy_key|无跨表引用|独立配置|当前值长期保留，按 key 幂等更新；非法值拒绝保存|MOD-AUTH 独占读写；唯一键 policy_key|
## 8. 变更与回滚
### 8.1 变更触发条件与执行方式
- 触发条件：首版基线初始化（V1 基线迁移脚本由 Flyway 版本化迁移管理，发布流水线在应用启动前执行）；任何表结构、字段、索引、分区或权限变更；测试/预发环境迁移失败、发布冒烟失败、核心流程异常、数据错误、初始化数据异常或核心接口错误率超过日常水平 2 倍且持续 5 分钟。
- 迁移规范：脚本纳入版本管理并按顺序编号，已执行脚本不得修改，修正以新脚本追加；建库前置由迁移账号在发布流水线执行显式建库语句 CREATE DATABASE IF NOT EXISTS riccon_rbac DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs;（禁止继承服务器默认排序规则）；首版基线迁移按 §6.3 使用 Flyway Java 迁移按部署当月动态生成审计分区（禁止使用静态过期分区基线），发布前在测试环境演练并校验当前月已覆盖（按上界覆盖口径）、单表在线分区总数≤10（两表合计≤20），检查下一月已覆盖与剩余缓冲分区数并将剩余缓冲<2 或下一月未覆盖触发 P1 告警与应急流程；riccon_rbac_migrator 按 §9.1/§9.4 默认锁定、仅发布单窗口临时解锁授权并到期自动 KILL/REVOKE/ACCOUNT LOCK 与留存授权回收记录；Flyway 迁移元数据表 riccon_rbac.flyway_schema_history 由迁移账号在发布流水线创建并维护，属迁移元数据而非业务表，应用账号仅 SELECT 只读用于启动时校验迁移版本、不自动建表/改表；应用账号与迁移账号分离；执行前完成全量备份或确认可恢复备份，评估受影响行数与锁表时间，预计锁表超过 1 秒或数据超过 500 万行时使用在线变更方式；生产变更须独立评审并留存执行、核对记录（《MySQL 数据库设计规范》第 9、10.3 章）。
- 发布顺序：发布前配置快照与 MySQL 全量备份及恢复校验 → 启动 MySQL → 发布流水线执行 Flyway 迁移（创建/更新 flyway_schema_history 并按部署月动态生成审计分区后执行基线迁移）并核对 17 张业务表、1 张迁移元数据表、权限初始化以及按上界覆盖口径当前月已覆盖（未覆盖则阻断）与单表在线分区总数≤10（两表合计≤20）；下一月已覆盖与剩余缓冲分区数≥1 纳入发布前检查与 P1 告警，未覆盖/不足时先按 §6.3 应急流程补齐再发布 → 启动 Redis → 部署后端（启动校验迁移版本与当前月分区自检，执行 IF-USER-09 幂等初始化，校验根部门/内置角色/初始账号及凭证）→ 部署管理端 → 发布后冒烟；失败即停止后续步骤（TD §12）。
### 8.2 回滚步骤与数据恢复
1. 触发回滚后停止发布流水线与流量接入，按发布前配置快照恢复环境变量、密钥版本引用、HTTPS 证书与连接池/线程池配置并逐项核对生效值；本项目无特性开关，不涉及开关恢复。
3. 若为首次发布失败且确认无需保留本次业务数据，可使用与迁移脚本同版本管理的回滚脚本（由迁移账号执行）在维护窗口删除本 DB 的 17 张业务表及 Flyway 迁移元数据表（无外键，按模块分组逆序执行 DROP TABLE IF EXISTS：audit_operation_log、audit_login_log、platform_idempotency_record、role_data_scope_dept、role_menu、role_info、menu_node、dept_node、user_role、user_account、user_init_marker、auth_credential、auth_session、auth_security_policy、config_dict_item、config_dict_type、config_param，最后删除 flyway_schema_history）；执行前必须已完成备份并确认不影响其他库；禁止在生产保留业务数据时直接执行删除。
4. Redis 与会话状态：按 ADR-0003 恢复策略处理（持久化数据仍在时按剩余 TTL 保留活跃索引并仅补建缺失有效会话索引；数据丢失时由受控启动自检任务按 auth_session 重建活跃会话索引，保守剔除空闲过期记录）；回滚涉及数据库恢复后须清理或重建 Redis 活跃索引并验证会话失效状态。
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
#### P08 安全策略
- 页面结构：页头「安全策略」+ 说明「配置密码复杂度、密码有效期、登录会话、验证码与登录保护参数；保存后立即对新登录、新改密与新设置密码生效并记录审计。」+ 主按钮「保存策略」；显示「策略版本 v{version}」与未保存修改提示「有未保存的修改」；信息条「修改保存后立即生效，并记录变更前后值审计。」；3 张分组表单卡片（单组字段不超过 8 个）：① 密码策略：密码最小长度（passwordMinLength，个字符，范围 6 至 20，默认 8）、密码最大长度（passwordMaxLength，个字符，范围 8 至 32，默认 20，且不小于最小长度）、必需字符类别数（passwordRequiredCategories，类，范围 2 至 4，默认 3）、密码有效期（passwordExpireDays，天，范围 1 至 365，默认 90）；② 会话与验证码：会话空闲有效期（sessionIdleMinutes，分钟，范围 5 至 120，默认 30）、会话绝对有效期（sessionAbsoluteHours，小时，范围 1 至 24，默认 8）、图形验证码有效期（captchaExpireMinutes，分钟，范围 1 至 10，默认 5）；③ 登录保护：连续登录失败阈值（loginFailThreshold，次，范围 3 至 10，默认 5）、登录锁定时长（loginLockMinutes，分钟，范围 1 至 60，默认 15）。
- 读取与编辑：读取接口 API-RBAC-001-06 返回 9 项参数与 version；未保存过的策略按默认值返回。输入仅接受整数并做范围校验、最小长度不大于最大长度校验；失焦单字段校验，提交全量校验，失败聚焦错误摘要并保留输入。无 sys:security-policy:update 权限时为只读模式（字段只读可复制、隐藏保存按钮、顶部说明只读原因）。不提供「恢复默认」按钮（接口未定义重置动作；默认值与范围在字段旁展示，可按需手动输入）。
- 保存：调用 API-RBAC-001-07 全量提交 9 项字段与 version + 幂等键；成功返回新 SecurityPolicy，更新表单基线与版本号、清除未保存标记，轻提示「安全策略已保存，新策略已立即生效，变更已记录审计。」；110013 显示服务端具体非法参数说明并落到对应字段；100005 按 §5.5 资源状态冲突提示并保留输入（显示「数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。」+「刷新数据」）；未保存离开页面时确认放弃。
### 2.4 字段与契约映射表
下表列出界面字段与上游 camelCase 契约字段的对应关系；接口来源以 API 编号登记，不列 HTTP 路径或数据库结构。显示时按 §2.1 与 §5.6 的脱敏、时间与枚举规则处理。
|范围|界面字段/位置|契约字段（camelCase）|类型、枚举或格式|接口来源（API 编号）|说明|
|---|---|---|---|---|---|
|公共请求|分页参数|pageNum、pageSize|integer；pageNum 默认 1 从 1 开始；pageSize 默认 20、最大 200|API-RBAC-001-04、002-01、003-01、006-01/06/11、007-01/02|非审计列表偏移量 (pageNum-1)*pageSize 不超过 10000；审计查询另支持 cursor、nextCursor|
|公共请求|令牌与追踪|Authorization: Bearer 请求头、Idempotency-Key 请求头、可选 X-Trace-Id|令牌仅内存持有；Idempotency-Key 8 至 64 字符，非豁免写接口必填|全部接口|不将令牌或幂等键拼入 URL 或请求体；响应 traceId 仅用于排障展示，不展示给用户为主信息|
|公共响应|统一响应信封|code、message、data、traceId|code integer，成功 0，失败为六位错误码；message string；data object 或 null；traceId string|全部接口|失败时 data 为 null；界面按 code 映射文案，message 用于服务端细化原因展示|
|P08 安全策略|9 项参数与版本|passwordMinLength、passwordMaxLength、passwordRequiredCategories、passwordExpireDays、sessionIdleMinutes、sessionAbsoluteHours、captchaExpireMinutes、loginFailThreshold、loginLockMinutes、version|全部 integer；范围与默认值见 §2.3 P08|API-RBAC-001-06、001-07|保存全量 9 项 + version，返回新 SecurityPolicy|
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
|P08 安全策略|元素：内容区启动态；操作：无；文案：「正在校验会话并加载权限…」|元素：3 张分组卡片骨架（标签条与输入条）；操作：等待；文案：无障碍文本「正在加载安全策略…」|不适用：策略未配置时服务端按默认值返回 9 项参数，页面始终有值。|不适用：单次请求返回全部 9 项参数，无独立局部异步数据块；失败按加载失败处理。|元素：整页错误状态卡；操作：「重试」「返回上一个可用页面」；文案：「安全策略加载失败。请稍后重试，或联系管理员检查服务状态。」|元素：403 状态视图；操作：「返回上一个可用页面」「退出登录」；文案：「无权限访问。当前账号缺少安全策略查看权限（sys:security-policy:view）。」|元素：顶部只读提示条 + 9 项只读参数（可复制、非禁用灰）；「保存策略」隐藏；文案：「只读模式：当前账号仅有查看权限（sys:security-policy:view），修改入口已隐藏，表单字段为只读。」|不适用：页面无整页业务禁用态；输入禁用与按钮禁用出现在加载中、只读与保存中状态。|元素：范围说明、错误摘要、服务端错误自动换行；操作：同默认；文案：长错误完整换行并指出具体字段。|不适用：安全策略固定 9 项参数，无列表。|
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
|110013|安全策略参数不合法|P08 字段级或摘要展示服务端具体非法参数说明并保留输入|
|160013|参数已停用|业务读取接口错误，管理端无独立页面；如页面透传读取结果时显示「参数已停用，不返回参数值。」|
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
|P08 安全策略|H1「安全策略」；三组 H2「密码策略」「会话与验证码」「登录保护」；错误摘要 H2|同 P03；form 包裹全部字段|跳到主要内容 → 顶栏菜单按钮（小于 --ric-breakpoint-desktop 可见）→ 面包屑 → 用户菜单 → 侧栏导航 → H1 → 页头「保存策略」主按钮（DOM 位于页头说明之后、表单之前，与视觉顺序一致）→ 信息条 → 分组一 4 字段 → 分组二 3 字段 → 分组三 2 字段|字段标签通过 label 与 for 属性或包裹关联；无纯图标操作；顶部「打开导航菜单」「用户菜单」带可访问名称|字段失焦错误内联 role="alert" 或 aria-live="assertive"；提交错误摘要聚焦；成功 role="status"；离开确认 dialog|无信息图片|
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
2. 编码前按 `docs/00-governance/plans/README.md` 创建 `.sdlc/plans/TASK-AUTH-02-01.json`（task-plan/v1，文件清单、步骤、风险与回滚、验证命令及期望结果；JUnit 证据声明为 `.sdlc/evidence/TASK-AUTH-02-01-junit.xml`），经人类确认并写入 `.sdlc/active-task.json`；完成后清理。
3. 实现 `auth_security_policy` 读写与默认值回退（密码最小/最大长度、必需字符类别数、密码有效期、登录空闲/绝对有效期、验证码有效期、登录失败阈值、锁定时长），保存采用全量参数与 `version` 乐观锁：参数非法返回 110013 并保持原值，并发修改版本冲突返回 100005。
4. 实现安全策略查询/修改接口（API-RBAC-001-06/API-RBAC-001-07）及 `sys:security-policy:view`/`sys:security-policy:update` 权限校验：查询接口仅做权限校验与失败审计，不写操作审计；修改操作成功与失败均按 ADR-0006 写操作审计，成功记录变更前后值，失败记录失败原因且不记录变更前后值；无权限返回 403/100003。
5. 提供 IF-AUTH-10 当前策略驱动的密码复杂度校验与 BCrypt 散列/匹配能力，并确保登录失败阈值、锁定时长与空闲有效期实时读取当前策略值（用于 AC-AUTH-02-19）。
6. 实现 P08 安全策略页面：9 项参数表单、范围与最小/最大长度联动校验、保存按钮加载与成功/失败反馈（启用、保存、查询类操作不弹确认框）、只读/无权限/失败状态与字段级错误提示。
7. 编写策略接口集成测试与前端单测，覆盖 AC-AUTH-02-01 至 AC-AUTH-02-04、AC-AUTH-02-19，并验证策略变更后登录锁定阈值与空闲有效期按新值生效。

## 5. 实现约束

write_scope 声明允许写入的路径 glob，与下表逐项一致；本任务为同一特性/功能的垂直切片，前端视图与接口调用、后端领域与应用服务及自动化测试在同一写域内；不得越界修改其他模块或共享底座文件，不得手改第 3 节生成区、门禁脚本、模板与契约，受保护路径及既有测试由执行期 guard 保护。

安全策略参数取值范围与默认值严格按 BR-AUTH-01-12 与 DB-RBAC-001 §3.2，不新增未定义配置项；策略保存后立即对后续登录、密码校验与修改生效，不使用授权/策略缓存。AC-AUTH-02-05 至 AC-AUTH-02-18 涉及的用户创建/重置/改密端到端验证由 TASK-AUTH-02-02 在 USER 任务交付后完成，本任务只交付被复用的策略与密码复杂度能力。

本任务所需表结构由 TASK-AUTH-01-01 的 V1 基线迁移按 DB-RBAC-001 §2 至 §4、§8.1 统一创建并核对，本任务不新增 DDL 迁移，仅交付模块业务逻辑、前端、跨模块公开接口调用与数据库约束/接口自动化测试；前端、后端与测试处于同一写域，不按技术层拆分。

<!-- table:write-scope -->

| 允许写入路径（glob） | 说明 |
| --- | --- |
| backend/src/main/java/com/riccon/rbac/auth/** | 认证模块：安全策略查询/修改、参数校验、密码复杂度校验与默认值 |
| backend/src/test/java/com/riccon/rbac/auth/** | 安全策略与密码复杂度测试 |
| frontend/src/views/security-policy/** | P08 安全策略页面 |
| frontend/src/api/security-policy.ts | 安全策略查询与保存接口调用 |
| frontend/src/stores/security-policy.ts | 安全策略表单状态管理 |
| frontend/src/router/modules/security-policy.ts | P08 路由模块 |
| frontend/tests/unit/security-policy/** | 安全策略表单校验与状态单测 |

## 6. 自测要求

覆盖默认策略返回 9 项默认值、合法修改保存并审计变更前后值、最小长度大于最大长度/有效期 0 等非法参数被拒且原值不变、无权限修改被拒、策略阈值改为 4 次后第 5 次登录锁定、空闲改为 20 分钟后空闲 21 分钟访问被拒；前端覆盖字段级校验与保存失败回显。

- 后端测试使用 Maven Wrapper 执行 `./backend/mvnw -q test` 与 `./backend/mvnw -q verify`，JUnit XML 输出到 `.sdlc/evidence/TASK-AUTH-02-01-junit.xml`；前端执行 `pnpm --dir frontend test`、`pnpm --dir frontend build`；模块依赖规则由 ArchUnit 测试校验并在本节记录实际执行命令、退出码与报告路径，未执行不得写通过。

## 7. 依赖与风险

依赖 TASK-AUTH-01-02 的会话上下文/受保护操作校验与认证过滤（其依赖的 TASK-AUTH-01-01 提供 V1 基线 `auth_security_policy` 表与平台能力）。TASK-AUTH-02-02、TASK-USER-01-01 依赖本任务的策略读取与 IF-AUTH-10 密码复杂度能力。

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| 策略修改未即时生效或缓存了旧策略 | 中/高 | 策略读取直接查询数据库，登录/改密/密码校验每次读取当前策略 | AC-AUTH-02-19 与修改后登录用例验证新阈值即时生效 |
| 非法策略写入破坏约束 | 中/高 | 服务端 Jakarta Validation + 领域规则双重校验并启用版本乐观锁 | 边界值/非法值测试断言 110013 且原值不变 |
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
| v1.1 | 2026-12-31 | Agent | 响应 Critic 首轮阻断整改：按 UIUX-RBAC-001 移除保存二次确认要求、区分 110013 非法参数与 100005 版本冲突、明确查询不写审计及失败审计字段边界 |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
