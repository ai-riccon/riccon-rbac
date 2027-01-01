---
code: TD-RBAC-001
template_version: v4.0
version: v1.8
title: 企业级 RBAC 权限底座技术方案
对应需求: FEAT-AUTH-01、FEAT-AUTH-02、FEAT-USER-01、FEAT-ROLE-01、FEAT-ROLE-02、FEAT-MENU-01、FEAT-DEPT-01、FEAT-CONFIG-01、FEAT-CONFIG-02、FEAT-AUDIT-01
原文档版本: v1.7
变更来源: CR-20270102-001
替代文档: docs/.archive/20270101/docs/design/rbac/rbac-td-001-architecture-revised-v2.md
---

# 企业级 RBAC 权限底座技术方案

> 本文档由 Agent 生成，依据：PRD-100《企业级 RBAC 权限底座需求总纲》第 2、5、6、7、8、9、10 节，MOD-AUTH、MOD-USER、MOD-ROLE、MOD-MENU、MOD-DEPT、MOD-CONFIG、MOD-AUDIT 第 7、9、10、11、12、14 节，FEAT-AUTH-01、FEAT-AUTH-02、FEAT-USER-01、FEAT-ROLE-01、FEAT-ROLE-02、FEAT-MENU-01、FEAT-DEPT-01、FEAT-CONFIG-01、FEAT-CONFIG-02、FEAT-AUDIT-01 第 4、6、7 节，2026-12-29 需求 grilling 记录、2026-12-30 技术方案 grilling 记录（`.sdlc/grilling/2026-12-30-rbac-tech-design.json`）与 2026-12-31 L2 评审整改 grilling 记录（`.sdlc/grilling/2026-12-31-rbac-tech-design-l2-remediation.json`）；变更申请 CR-20261231-001（原 v1.5 归档 `docs/.archive/20261231/docs/design/rbac/rbac-td-001-architecture.md`）；2026-12-31 API L1 评审整改上游同步（CR-20261231-002）及 grilling 记录（`.sdlc/grilling/2026-12-31-rbac-tech-design-l1-remediation.json`），原 v1.6 归档 `docs/.archive/20261231/docs/design/rbac/rbac-td-001-architecture-revised.md`。原 v1.7 按 CR-20270102-001 修订为 v1.8（原 v1.7 归档 `docs/.archive/20270101/docs/design/rbac/rbac-td-001-architecture-revised-v2.md`），仅细化 §7 IF-ROLE-16/IF-ROLE-17/IF-DEPT-05 内部公开应用接口能力与固定属性语义，不改变 HTTP 接口、OpenAPI、数据库结构或需求口径。本文档范围限定为技术方案与架构决策：接口项在 §7 登记，不展开 OpenAPI 路径与字段明细，不展开建表字段、索引与 DDL，不做任务拆解。

## 1. 背景与目标

riccon-rbac 定位为可供其它项目复用的企业级权限与系统管理底座，由 7 个业务模块（MOD-AUTH、MOD-USER、MOD-ROLE、MOD-MENU、MOD-DEPT、MOD-CONFIG、MOD-AUDIT）构成（PRD-100 第 6 节）。本技术方案覆盖 G1 已定稿的 10 个特性、57 条功能需求与对应业务规则，目标是把需求落为可实现、可验证的架构边界、领域模型、数据表清单基线、接口项清单与非功能方案，使后续 API、数据库、UIUX、测试与任务拆解可在同一基线上工作。

本期技术目标与成功判定依据（PRD-100 第 1、5、8、9 节）：

- 安全闭环：密码不可逆存储、图形验证码始终校验、账号与来源地址双维度登录频率限制、连续失败锁定、会话空闲与绝对有效期、密码有效期与强制改密、默认拒绝的权限校验、数据范围并集与判定、敏感信息不进入日志与导出文件；验收依据为 10 个特性的全部 AC，特别是 AC-AUTH-01-01 至 AC-AUTH-01-20、AC-AUTH-02-01 至 AC-AUTH-02-19、AC-ROLE-02-01 至 AC-ROLE-02-21、AC-AUDIT-01-01 至 AC-AUDIT-01-18。
- 留痕闭环：登录成功、登录失败、退出登录、强制下线、管理写操作成功与失败、用户修改本人密码（含强制改密）、查看用户完整信息与审计导出全部写入登录日志或操作审计，且日志不可修改删除、保留不少于 180 天；验收依据为 GBR-02、GBR-05 与 FEAT-AUDIT-01 的 18 条 AC。
- 复用闭环：底座独立部署，向其它项目交付接入规范与初始化说明，覆盖登录认证、权限校验、菜单与按钮控制、数据范围判定、系统参数读取五类场景；验收依据为 FR-ROLE-02-06 与 AC-ROLE-02-18。
- 范围治理：首版明确不包含多租户、单点登录、第三方登录、自助注册、短信或邮件找回密码、多因素认证（偏离记录见 ADR-0004）、批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度与特性开关（PRD-100 第 2 节、MOD-AUTH 第 4 节）。

## 2. 范围

本期包含：

- 底座后端 `riccon-rbac-server`（模块化单体，承载 7 个业务模块与平台支撑层）与 MySQL 8.x 持久化、Redis 安全状态缓存；部署编排采用 Docker Compose（技术栈与版本见 ADR-0002）。
- 管理端 Web SPA（Vue 3 + TypeScript + Element Plus，按权限标识控制菜单与按钮显示，覆盖登录、强制改密、各模块管理与查询、审计查询导出及加载/空/失败/无权限状态反馈），与后端同版本发布（PRD-100 第 8、10 节）。
- 安全基线：图形验证码、登录频率限制、失败锁定、会话空闲/绝对有效期、密码复杂度与有效期、修改本人密码、强制改密、在线会话查询与按用户强制下线、安全策略配置与默认值、密码 BCrypt 不可逆存储、敏感数据脱敏与完整信息查看审计、日志不可篡改与 180 天保留（PRD-100 第 5、8 节）。
- 权限与数据能力：用户、角色、菜单与按钮权限项、部门树、字典、参数的维护，服务端权限校验、权限集合查询、数据范围计算与判定、菜单按钮显示控制、系统初始化数据（根部门、内置超级管理员角色、初始超级管理员账号）及幂等初始化（GBR-01 至 GBR-06）。
- 架构交付物：TD-RBAC-001 与 ADR-0001 至 ADR-0009；其它项目接入规范与初始化说明、隐私与运维说明（含个人信息清除范围清单：user_account、user_role、auth_credential、auth_session、审计快照、幂等快照、Redis 键、备份）的内容边界在第 4.6 节与 §10.2 定义，由后续任务按该边界交付文档。

本期不包含：

- 多租户与租户隔离、单点登录、第三方账号登录、自助注册、短信或邮件找回密码、多因素认证（首版按偏离记录执行）、用户/部门/字典批量导入导出模板、通知公告、文件管理、定时任务、代码生成、灰度发布与特性开关（PRD-100 第 2 节与各 MOD 第 4 节）。
- OpenAPI YAML 与接口字段/错误码明细、数据库字段定义/索引/DDL、UIUX 页面标注稿、TASK/DELIVERY 任务拆解与测试用例设计；分别由 `sdlc-to-api`、`sdlc-to-database`、`sdlc-to-uiux`、`sdlc-to-tasks`、`sdlc-to-testing` 在 G2/G3 按需产出，本方案只提供 §6 表清单基线、§7 接口项清单与 §8 非功能约束。

边界理由：首版聚焦权限与系统管理底座的完整闭环与安全基线，单人加 Agent 推进且无硬性截止日期（Q-CONSTRAINT-01、Q-TD-09）；不引入微服务、消息队列、外部身份服务与灰度设施，控制交付与运维复杂度。

## 3. 需求追溯

追溯遵循 `TRACE-DIRECTION`：本节仅引用 PRD/MOD/FEAT 上游编号；全部 57 条 FR、全部模块 BR 与 GBR、全部 10 个特性及其 AC 均在下方追踪表与实现归属映射中覆盖。FR 到接口项、数据表与验收标准的逐条映射见 3.1，FEAT 到模块、接口项、数据表与 AC 的追踪表见 3.2。

### 3.1 功能需求实现归属映射

| FR 编号 | 实现归属（模块、接口项、数据表/存储） | 对应验收标准 |
| --- | --- | --- |
| FR-AUTH-01-01 | MOD-AUTH；IF-AUTH-01、IF-AUTH-02；Redis 验证码键空间 | AC-AUTH-01-01、AC-AUTH-01-02、AC-AUTH-01-03、AC-AUTH-01-04 |
| FR-AUTH-01-02 | MOD-AUTH；IF-AUTH-02、IF-USER-12、IF-AUDIT-06；auth_credential、auth_security_policy、auth_session | AC-AUTH-01-05、AC-AUTH-01-06、AC-AUTH-01-07、AC-AUTH-01-08 |
| FR-AUTH-01-03 | MOD-AUTH；IF-AUTH-02；auth_credential、auth_security_policy | AC-AUTH-01-09、AC-AUTH-01-10、AC-AUTH-01-11 |
| FR-AUTH-01-04 | MOD-AUTH；IF-AUTH-02、IF-AUTH-09；auth_session、auth_security_policy | AC-AUTH-01-12、AC-AUTH-01-13、AC-AUTH-01-14 |
| FR-AUTH-01-05 | MOD-AUTH；IF-AUTH-03、IF-AUDIT-06；auth_session | AC-AUTH-01-15 |
| FR-AUTH-01-06 | MOD-AUTH；IF-AUTH-04、IF-AUTH-05、IF-AUDIT-06、IF-AUDIT-07；auth_session | AC-AUTH-01-16、AC-AUTH-01-17、AC-AUTH-01-18 |
| FR-AUTH-01-07 | MOD-AUTH；IF-AUTH-02、IF-AUDIT-06；Redis 登录频率键空间 | AC-AUTH-01-19、AC-AUTH-01-20 |
| FR-AUTH-02-01 | MOD-AUTH；IF-AUTH-06、IF-AUTH-07、IF-AUDIT-07；auth_security_policy | AC-AUTH-02-01、AC-AUTH-02-02、AC-AUTH-02-03、AC-AUTH-02-04、AC-AUTH-02-19 |
| FR-AUTH-02-02 | MOD-AUTH；IF-AUTH-08、IF-AUTH-10；auth_credential、auth_security_policy | AC-AUTH-02-05、AC-AUTH-02-06、AC-AUTH-02-07、AC-AUTH-02-08、AC-AUTH-02-09 |
| FR-AUTH-02-03 | MOD-AUTH；IF-AUTH-02、IF-AUTH-08、IF-AUTH-09；auth_credential、auth_security_policy | AC-AUTH-02-10、AC-AUTH-02-11、AC-AUTH-02-12 |
| FR-AUTH-02-04 | MOD-AUTH；IF-AUTH-08、IF-AUTH-11、IF-AUDIT-07；auth_credential、auth_session | AC-AUTH-02-13、AC-AUTH-02-14 |
| FR-AUTH-02-05 | MOD-AUTH；IF-AUTH-02、IF-AUTH-09、IF-AUTH-12；auth_credential、auth_session | AC-AUTH-02-15、AC-AUTH-02-16、AC-AUTH-02-17、AC-AUTH-02-18 |
| FR-USER-01-01 | MOD-USER；IF-USER-01、IF-USER-02、IF-USER-08、IF-ROLE-10、IF-ROLE-11、IF-DEPT-05；user_account、user_role | AC-USER-01-01、AC-USER-01-02、AC-USER-01-17、AC-USER-01-18、AC-USER-01-20 |
| FR-USER-01-02 | MOD-USER；IF-USER-03、IF-AUTH-10、IF-AUTH-12、IF-ROLE-10、IF-ROLE-11、IF-ROLE-16、IF-DEPT-05、IF-AUDIT-07；user_account、user_role、auth_credential | AC-USER-01-03、AC-USER-01-04、AC-USER-01-05、AC-USER-01-06、AC-USER-01-07、AC-USER-01-17、AC-USER-01-18 |
| FR-USER-01-03 | MOD-USER；IF-USER-04、IF-USER-05、IF-AUTH-10、IF-AUTH-11、IF-ROLE-10、IF-ROLE-11、IF-ROLE-16、IF-DEPT-05、IF-AUDIT-07；user_account、user_role、auth_session | AC-USER-01-07、AC-USER-01-08、AC-USER-01-09、AC-USER-01-18 |
| FR-USER-01-04 | MOD-USER；IF-USER-05、IF-AUTH-11、IF-ROLE-10、IF-ROLE-11、IF-AUDIT-07；user_account、auth_session | AC-USER-01-10、AC-USER-01-11、AC-USER-01-12、AC-USER-01-18 |
| FR-USER-01-05 | MOD-USER；IF-USER-06、IF-AUTH-10、IF-AUTH-11、IF-AUTH-12、IF-ROLE-10、IF-ROLE-11、IF-AUDIT-07；auth_credential、auth_session | AC-USER-01-13、AC-USER-01-14、AC-USER-01-18 |
| FR-USER-01-06 | MOD-USER；IF-USER-07、IF-AUTH-11、IF-AUTH-13、IF-ROLE-10、IF-ROLE-11、IF-AUDIT-07；user_account、user_role、auth_credential、auth_session | AC-USER-01-15、AC-USER-01-16、AC-USER-01-17、AC-USER-01-18 |
| FR-USER-01-07 | MOD-USER；IF-USER-09、IF-DEPT-06、IF-ROLE-17、IF-AUTH-12；user_init_marker、user_account、user_role、dept_node、role_info、auth_credential | AC-USER-01-19 |
| FR-USER-01-08 | MOD-USER；IF-USER-01、IF-USER-02、IF-USER-08、IF-ROLE-10、IF-ROLE-11、IF-AUDIT-07；user_account | AC-USER-01-01、AC-USER-01-20 |
| FR-ROLE-01-01 | MOD-ROLE；IF-ROLE-01、IF-ROLE-02、IF-USER-10；role_info、role_menu、role_data_scope_dept | AC-ROLE-01-01 |
| FR-ROLE-01-02 | MOD-ROLE；IF-ROLE-03、IF-MENU-06、IF-AUDIT-07；role_info、role_menu、role_data_scope_dept | AC-ROLE-01-02、AC-ROLE-01-03、AC-ROLE-01-15、AC-ROLE-01-16 |
| FR-ROLE-01-03 | MOD-ROLE；IF-ROLE-04、IF-AUDIT-07；role_info | AC-ROLE-01-04、AC-ROLE-01-05、AC-ROLE-01-15、AC-ROLE-01-16 |
| FR-ROLE-01-04 | MOD-ROLE；IF-ROLE-05、IF-MENU-06、IF-AUDIT-07；role_menu | AC-ROLE-01-06、AC-ROLE-01-07、AC-ROLE-01-08、AC-ROLE-01-09、AC-ROLE-01-16 |
| FR-ROLE-01-05 | MOD-ROLE；IF-ROLE-06、IF-DEPT-05、IF-AUDIT-07；role_data_scope_dept、role_info | AC-ROLE-01-10、AC-ROLE-01-11 |
| FR-ROLE-01-06 | MOD-ROLE；IF-ROLE-07、IF-ROLE-08、IF-USER-10、IF-AUDIT-07；role_info、role_menu、role_data_scope_dept | AC-ROLE-01-12、AC-ROLE-01-13、AC-ROLE-01-14、AC-ROLE-01-16 |
| FR-ROLE-02-01 | MOD-ROLE；IF-USER-12、IF-MENU-06；role_info、role_menu、user_role、menu_node | AC-ROLE-02-01、AC-ROLE-02-02、AC-ROLE-02-03、AC-ROLE-02-04、AC-ROLE-02-05、AC-ROLE-02-06 |
| FR-ROLE-02-02 | MOD-ROLE；IF-ROLE-09、IF-USER-12、IF-MENU-06；role_info、role_menu、user_role、menu_node | AC-ROLE-02-07、AC-ROLE-02-08 |
| FR-ROLE-02-03 | MOD-ROLE；IF-ROLE-10、IF-USER-12、IF-DEPT-05；role_info、role_data_scope_dept、user_role、dept_node | AC-ROLE-02-09、AC-ROLE-02-10、AC-ROLE-02-11、AC-ROLE-02-12、AC-ROLE-02-20 |
| FR-ROLE-02-04 | MOD-ROLE；IF-ROLE-11、IF-ROLE-10、IF-DEPT-05；role_data_scope_dept、dept_node | AC-ROLE-02-13、AC-ROLE-02-14、AC-ROLE-02-15、AC-ROLE-02-19、AC-ROLE-02-21 |
| FR-ROLE-02-05 | MOD-ROLE；IF-ROLE-13、IF-ROLE-09、IF-MENU-06；menu_node、role_menu | AC-ROLE-02-16、AC-ROLE-02-17、AC-ROLE-02-20 |
| FR-ROLE-02-06 | MOD-ROLE（接入规范与初始化说明）；文档说明的接入能力范围涉及 IF-AUTH-01、IF-AUTH-02、IF-AUTH-03、IF-AUTH-09、IF-ROLE-09、IF-ROLE-10、IF-ROLE-11、IF-ROLE-12、IF-ROLE-13、IF-CONFIG-10、IF-CONFIG-17（文档交付，非业务模块直接调用）；不涉及新增数据表 | AC-ROLE-02-18 |
| FR-MENU-01-01 | MOD-MENU；IF-MENU-01；menu_node | AC-MENU-01-01、AC-MENU-01-02、AC-MENU-01-17 |
| FR-MENU-01-02 | MOD-MENU；IF-MENU-02、IF-AUDIT-07；menu_node | AC-MENU-01-03、AC-MENU-01-04、AC-MENU-01-12、AC-MENU-01-13、AC-MENU-01-16 |
| FR-MENU-01-03 | MOD-MENU；IF-MENU-03、IF-AUDIT-07；menu_node | AC-MENU-01-05、AC-MENU-01-06、AC-MENU-01-14、AC-MENU-01-15、AC-MENU-01-16 |
| FR-MENU-01-04 | MOD-MENU；IF-MENU-04、IF-AUDIT-07；menu_node | AC-MENU-01-07、AC-MENU-01-08、AC-MENU-01-16 |
| FR-MENU-01-05 | MOD-MENU；IF-MENU-05、IF-ROLE-15、IF-AUDIT-07；menu_node、role_menu | AC-MENU-01-09、AC-MENU-01-10、AC-MENU-01-11 |
| FR-DEPT-01-01 | MOD-DEPT；IF-DEPT-01；dept_node | AC-DEPT-01-01、AC-DEPT-01-14 |
| FR-DEPT-01-02 | MOD-DEPT；IF-DEPT-02、IF-AUDIT-07；dept_node | AC-DEPT-01-02、AC-DEPT-01-03、AC-DEPT-01-11 |
| FR-DEPT-01-03 | MOD-DEPT；IF-DEPT-03、IF-AUDIT-07；dept_node | AC-DEPT-01-04、AC-DEPT-01-05、AC-DEPT-01-06、AC-DEPT-01-10、AC-DEPT-01-12、AC-DEPT-01-13 |
| FR-DEPT-01-04 | MOD-DEPT；IF-DEPT-04、IF-USER-11、IF-ROLE-14、IF-AUDIT-07；dept_node、user_account、role_data_scope_dept | AC-DEPT-01-07、AC-DEPT-01-08、AC-DEPT-01-09、AC-DEPT-01-11 |
| FR-CONFIG-01-01 | MOD-CONFIG；IF-CONFIG-01、IF-CONFIG-02；config_dict_type | AC-CONFIG-01-01、AC-CONFIG-01-14 |
| FR-CONFIG-01-02 | MOD-CONFIG；IF-CONFIG-03、IF-CONFIG-04、IF-AUDIT-07；config_dict_type | AC-CONFIG-01-02、AC-CONFIG-01-03、AC-CONFIG-01-13、AC-CONFIG-01-15 |
| FR-CONFIG-01-03 | MOD-CONFIG；IF-CONFIG-06、IF-CONFIG-07、IF-CONFIG-08、IF-CONFIG-09、IF-AUDIT-07；config_dict_item | AC-CONFIG-01-04、AC-CONFIG-01-05、AC-CONFIG-01-06、AC-CONFIG-01-13、AC-CONFIG-01-15 |
| FR-CONFIG-01-04 | MOD-CONFIG；IF-CONFIG-10；config_dict_type、config_dict_item | AC-CONFIG-01-07、AC-CONFIG-01-08、AC-CONFIG-01-09、AC-CONFIG-01-16 |
| FR-CONFIG-01-05 | MOD-CONFIG；IF-CONFIG-05、IF-AUDIT-07；config_dict_type | AC-CONFIG-01-10、AC-CONFIG-01-11、AC-CONFIG-01-12 |
| FR-CONFIG-02-01 | MOD-CONFIG；IF-CONFIG-11、IF-CONFIG-12；config_param | AC-CONFIG-02-01、AC-CONFIG-02-10 |
| FR-CONFIG-02-02 | MOD-CONFIG；IF-CONFIG-13、IF-CONFIG-14、IF-AUDIT-07；config_param | AC-CONFIG-02-02、AC-CONFIG-02-03、AC-CONFIG-02-04、AC-CONFIG-02-11 |
| FR-CONFIG-02-03 | MOD-CONFIG；IF-CONFIG-15、IF-AUDIT-07；config_param | AC-CONFIG-02-05、AC-CONFIG-02-11 |
| FR-CONFIG-02-04 | MOD-CONFIG；IF-CONFIG-17；config_param | AC-CONFIG-02-06、AC-CONFIG-02-07、AC-CONFIG-02-12 |
| FR-CONFIG-02-05 | MOD-CONFIG；IF-CONFIG-16、IF-AUDIT-07；config_param | AC-CONFIG-02-08、AC-CONFIG-02-09 |
| FR-AUDIT-01-01 | MOD-AUDIT；IF-AUDIT-06；audit_login_log | AC-AUDIT-01-01、AC-AUDIT-01-02、AC-AUDIT-01-03、AC-AUDIT-01-15 |
| FR-AUDIT-01-02 | MOD-AUDIT；IF-AUDIT-07；audit_operation_log；各业务模块与认证模块通过该接口提交审计事件 | AC-AUDIT-01-03、AC-AUDIT-01-04、AC-AUDIT-01-05、AC-AUDIT-01-06、AC-AUDIT-01-07、AC-AUDIT-01-08、AC-AUDIT-01-13、AC-AUDIT-01-15、AC-AUDIT-01-16、AC-AUDIT-01-17、AC-AUDIT-01-18 |
| FR-AUDIT-01-03 | MOD-AUDIT；IF-AUDIT-01、IF-AUDIT-02；audit_operation_log、audit_login_log | AC-AUDIT-01-09、AC-AUDIT-01-10、AC-AUDIT-01-11 |
| FR-AUDIT-01-04 | MOD-AUDIT；IF-AUDIT-03、IF-AUDIT-04、IF-AUDIT-07；audit_operation_log、audit_login_log | AC-AUDIT-01-12、AC-AUDIT-01-13 |
| FR-AUDIT-01-05 | MOD-AUDIT；IF-AUDIT-01、IF-AUDIT-02、IF-AUDIT-03、IF-AUDIT-04；audit_operation_log、audit_login_log（只追加、按月分区与 180 天保留） | AC-AUDIT-01-14 |
| FR-AUDIT-01-06 | MOD-AUDIT；IF-AUDIT-01、IF-AUDIT-02、IF-AUDIT-05、IF-AUDIT-07；audit_operation_log、audit_login_log | AC-AUDIT-01-16、AC-AUDIT-01-17、AC-AUDIT-01-18 |

注：认证与权限校验由平台认证过滤器（提供方 MOD-AUTH 的接口项 IF-AUTH-09）与平台授权拦截器（提供方 MOD-ROLE 的接口项 IF-ROLE-12）统一提供，业务模块不直接调用，故不计入业务模块实现接口列；FR-ROLE-02-01/02 等权限校验能力由 MOD-ROLE 提供并供平台组件调用（调用边见 §4.3）。

### 3.2 需求追踪表

<!-- table:trace-map -->

| 需求编号 | 业务规则 | 实现归属 | 关键验收标准 |
| --- | --- | --- | --- |
| PRD-100 | GBR-01、GBR-02、GBR-03、GBR-04、GBR-05、GBR-06 | 全模块与平台支撑层：统一默认拒绝校验、统一审计、数据范围并集、策略即时生效、敏感值不落日志、系统初始化数据 | AC-AUTH-01-01 至 AC-AUDIT-01-18 |
| FEAT-AUTH-01 | BR-AUTH-01-01、BR-AUTH-01-02、BR-AUTH-01-03、BR-AUTH-01-04、BR-AUTH-01-05、BR-AUTH-01-06、BR-AUTH-01-13、GBR-01、GBR-02、GBR-05 | MOD-AUTH；IF-AUTH-01 至 IF-AUTH-05、IF-AUTH-09、IF-AUTH-11、IF-AUDIT-06、IF-AUDIT-07；auth_session、auth_credential、auth_security_policy | AC-AUTH-01-01 至 AC-AUTH-01-20 |
| FEAT-AUTH-02 | BR-AUTH-01-02、BR-AUTH-01-03、BR-AUTH-01-04、BR-AUTH-01-07、BR-AUTH-01-08、BR-AUTH-01-09、BR-AUTH-01-10、BR-AUTH-01-11、BR-AUTH-01-12、GBR-02、GBR-04、GBR-05 | MOD-AUTH；IF-AUTH-02、IF-AUTH-06、IF-AUTH-07、IF-AUTH-08、IF-AUTH-10、IF-AUTH-12、IF-AUDIT-07；auth_credential、auth_security_policy、auth_session | AC-AUTH-02-01 至 AC-AUTH-02-19 |
| FEAT-USER-01 | BR-USER-01-01、BR-USER-01-02、BR-USER-01-03、BR-USER-01-04、BR-USER-01-05、BR-USER-01-06、BR-USER-01-07、BR-USER-01-08、BR-USER-01-09、BR-AUTH-01-07、BR-AUTH-01-10、BR-AUTH-01-11、GBR-01、GBR-02、GBR-04、GBR-05、GBR-06 | MOD-USER；IF-USER-01 至 IF-USER-12、IF-AUTH-10、IF-AUTH-11、IF-AUTH-12、IF-AUTH-13、IF-ROLE-10、IF-ROLE-11、IF-ROLE-16、IF-ROLE-17、IF-DEPT-05、IF-DEPT-06、IF-AUDIT-07；user_account、user_role、user_init_marker、auth_credential、auth_session | AC-USER-01-01 至 AC-USER-01-20 |
| FEAT-ROLE-01 | BR-ROLE-01-01、BR-ROLE-01-02、BR-ROLE-01-03、BR-ROLE-01-04、BR-ROLE-01-05、BR-ROLE-01-06、BR-ROLE-01-07、BR-ROLE-01-12、GBR-01、GBR-02、GBR-06 | MOD-ROLE；IF-ROLE-01 至 IF-ROLE-08、IF-ROLE-16、IF-ROLE-17、IF-MENU-06、IF-DEPT-05、IF-USER-10、IF-AUDIT-07；role_info、role_menu、role_data_scope_dept | AC-ROLE-01-01 至 AC-ROLE-01-16 |
| FEAT-ROLE-02 | BR-ROLE-01-04、BR-ROLE-01-06、BR-ROLE-01-08、BR-ROLE-01-09、BR-ROLE-01-10、BR-ROLE-01-11、GBR-01、GBR-03 | MOD-ROLE；IF-ROLE-09、IF-ROLE-10、IF-ROLE-11、IF-ROLE-13、IF-USER-12、IF-DEPT-05、IF-MENU-06、IF-CONFIG-10、IF-CONFIG-17；role_info、role_menu、role_data_scope_dept、menu_node、dept_node、user_role | AC-ROLE-02-01 至 AC-ROLE-02-21 |
| FEAT-MENU-01 | BR-MENU-01-01、BR-MENU-01-02、BR-MENU-01-03、BR-MENU-01-04、BR-MENU-01-05、BR-MENU-01-06、BR-MENU-01-07、GBR-01、GBR-02 | MOD-MENU；IF-MENU-01 至 IF-MENU-06、IF-ROLE-15、IF-AUDIT-07；menu_node、role_menu | AC-MENU-01-01 至 AC-MENU-01-17 |
| FEAT-DEPT-01 | BR-DEPT-01-01、BR-DEPT-01-02、BR-DEPT-01-03、BR-DEPT-01-04、BR-DEPT-01-05、GBR-02、GBR-03、GBR-06 | MOD-DEPT；IF-DEPT-01 至 IF-DEPT-06、IF-USER-11、IF-ROLE-14、IF-AUDIT-07；dept_node、user_account、role_data_scope_dept | AC-DEPT-01-01 至 AC-DEPT-01-14 |
| FEAT-CONFIG-01 | BR-CONFIG-01-01、BR-CONFIG-01-02、BR-CONFIG-01-03、BR-CONFIG-01-04、BR-CONFIG-01-07、BR-CONFIG-01-08、GBR-02、GBR-05 | MOD-CONFIG；IF-CONFIG-01 至 IF-CONFIG-10、IF-AUDIT-07；config_dict_type、config_dict_item | AC-CONFIG-01-01 至 AC-CONFIG-01-16 |
| FEAT-CONFIG-02 | BR-CONFIG-01-05、BR-CONFIG-01-06、BR-CONFIG-01-07、BR-CONFIG-01-08、GBR-02、GBR-05 | MOD-CONFIG；IF-CONFIG-11 至 IF-CONFIG-17、IF-AUDIT-07；config_param | AC-CONFIG-02-01 至 AC-CONFIG-02-12 |
| FEAT-AUDIT-01 | BR-AUDIT-01-01、BR-AUDIT-01-02、BR-AUDIT-01-03、BR-AUDIT-01-04、BR-AUDIT-01-05、BR-AUDIT-01-06、BR-AUDIT-01-07、GBR-02、GBR-05 | MOD-AUDIT；IF-AUDIT-01 至 IF-AUDIT-07；audit_login_log、audit_operation_log | AC-AUDIT-01-01 至 AC-AUDIT-01-18 |

## 4. 模块划分与限界上下文

### 4.1 系统上下文与容器边界

riccon-rbac 为全新绿地系统，无外部系统、短信、邮件或第三方身份服务依赖（PRD-100 第 10 节）。容器与信任边界如下：

- 管理端 Web SPA：运行于管理端用户浏览器，经 HTTPS 调用 `riccon-rbac-server`；仅在内存持有不透明会话令牌并经 `Authorization` 请求头传递，不写入浏览器持久存储（ADR-0003）。
- 底座后端 `riccon-rbac-server`：单个 Java 21 / Spring Boot 4.2.1 部署单元，包含 7 个业务模块与平台支撑层（统一响应与异常、统一认证过滤与授权拦截、请求追踪、幂等处理、参数校验）。所有受保护操作只能在服务端完成认证与授权，前端隐藏按钮不是安全边界（GBR-01、BR-ROLE-01-11）。
- MySQL 8.x：业务主数据、凭证、会话持久记录、安全策略与只追加审计/登录日志的持久事实源；由后端独占访问，业务项目不得直连。
- Redis：存放带 TTL 的活跃会话索引、图形验证码摘要与登录频率限制滑动窗口计数；不存放明文密码，不承载授权结果缓存（ADR-0003、ADR-0005）。
- 业务项目接入方：其它业务项目的后端经企业内部网络以 HTTPS 调用底座会话校验、权限校验、数据范围判定、菜单按钮与系统参数读取接口（IF-AUTH-09、IF-ROLE-09 至 IF-ROLE-13、IF-CONFIG-10、IF-CONFIG-17），不共享数据库、不内嵌底座模块；业务项目后端位于底座信任边界内但属于不同安全域，其用户令牌不可与服务身份（后续版本引入）互换；业务项目前端不在底座信任边界内。
- 运维与部署：Docker Compose 编排后端、管理端、MySQL、Redis；运维人员通过受控环境变量与密钥注入配置，不接触或写入明文凭据到仓库与文档；备份恢复与审计归档由运维手册承载。

### 4.2 模块（限界上下文）到部署单元映射与数据主权

| 模块 | 部署单元 | 职责边界 | 独占数据主权（仅本模块可读写） |
| --- | --- | --- | --- |
| MOD-AUTH 认证与会话 | `riccon-rbac-server` | 图形验证码、登录认证、频率限制编排、失败锁定、会话有效期、退出、在线会话与强制下线、密码策略校验与凭证散列、修改本人密码、强制改密、安全策略配置、会话校验与认证上下文解析 | auth_credential、auth_session、auth_security_policy；Redis 验证码、活跃会话与登录频率键空间 |
| MOD-USER 用户管理 | `riccon-rbac-server` | 用户查询/新增/编辑/启停/重置密码/删除、部门与角色归属、初始化数据与幂等初始化、脱敏展示与完整信息查看控制 | user_account、user_role、user_init_marker |
| MOD-ROLE 角色与授权 | `riccon-rbac-server` | 角色维护、权限项分配、数据范围配置、启停与删除、权限集合计算、数据范围计算与判定、服务端权限校验、菜单按钮显示控制、接入规范交付 | role_info、role_menu、role_data_scope_dept |
| MOD-MENU 菜单与按钮权限 | `riccon-rbac-server` | 目录/菜单/按钮节点树维护、层级约束、权限标识与同级名称唯一、启停级联生效、删除清理角色授权协作 | menu_node |
| MOD-DEPT 部门管理 | `riccon-rbac-server` | 部门树维护、层级防循环、根部门保护、删除引用校验、同级排序 | dept_node |
| MOD-CONFIG 系统配置 | `riccon-rbac-server` | 字典类型/字典项与参数维护、状态与唯一性规则、按编码读取启用字典项与参数值 | config_dict_type、config_dict_item、config_param |
| MOD-AUDIT 操作审计 | `riccon-rbac-server` | 登录日志与操作审计记录、条件查询、同步流式导出、脱敏与完整账号查看、只追加与保留保护 | audit_login_log、audit_operation_log |
| 平台支撑层（非业务模块） | `riccon-rbac-server` | 统一响应包络与异常转换、认证过滤与权限拦截入口、链路追踪、幂等记录、健康检查与可观测性基础设施 | platform_idempotency_record |

部署单元为单一后端服务，不按模块拆分为独立服务，因此由 TD-RBAC-001 统一承载服务边界；后续数据库设计 DB 文档与 API 文档均以本方案单一服务为边界。所有数据表按上述模块独占，任何模块不得通过 SQL、Mapper 或实体直接读写其他模块的数据表；跨模块只能调用对方公开应用接口（IF 清单见 §7）。

### 4.3 模块依赖规则与自动化校验

- 代码分层按《Java 后端编码规范》2.1 组织为 interfaces、application、domain、infra、shared；每个模块内部独立分层。
- 模块依赖规则：跨模块只允许依赖对方的 `api` 公开应用服务接口；禁止依赖对方 `domain`、`infra`、`interfaces` 包；禁止跨模块 Mapper、实体与表访问；模块内 `infra` 不得反向依赖 `interfaces`；`shared` 与平台基础设施不得反向依赖业务模块。业务模块受保护操作只经平台认证过滤器（调用 MOD-AUTH IF-AUTH-09）与平台授权拦截器（调用 MOD-ROLE IF-ROLE-12）完成身份与权限校验，业务模块不直接调用 IF-AUTH-09/IF-ROLE-12；数据范围判定由业务模块经 MOD-ROLE 的 IF-ROLE-10/IF-ROLE-11 公开接口调用。
- 允许的跨模块公开接口调用边：平台支撑层（认证过滤器）→ MOD-AUTH（IF-AUTH-09）；平台支撑层（授权拦截器）→ MOD-ROLE（IF-ROLE-12）；MOD-AUTH 调用 MOD-USER（IF-USER-12）与 MOD-AUDIT（IF-AUDIT-06、IF-AUDIT-07）；MOD-USER 调用 MOD-AUTH（IF-AUTH-10、IF-AUTH-11、IF-AUTH-12、IF-AUTH-13）、MOD-ROLE（IF-ROLE-10、IF-ROLE-11、IF-ROLE-16、IF-ROLE-17）、MOD-DEPT（IF-DEPT-05、IF-DEPT-06）与 MOD-AUDIT（IF-AUDIT-07）；MOD-ROLE 调用 MOD-MENU（IF-MENU-06）、MOD-DEPT（IF-DEPT-05）、MOD-USER（IF-USER-10、IF-USER-12）与 MOD-AUDIT（IF-AUDIT-07）；MOD-MENU 调用 MOD-ROLE（IF-ROLE-15）与 MOD-AUDIT（IF-AUDIT-07）；MOD-DEPT 调用 MOD-USER（IF-USER-11）、MOD-ROLE（IF-ROLE-14）与 MOD-AUDIT（IF-AUDIT-07）；MOD-CONFIG 调用 MOD-AUDIT（IF-AUDIT-07）；MOD-AUDIT 自身记录日志。调用边允许双向，但只能通过公开 `api` 包，禁止内部实现与表访问；平台支撑层仅依赖各模块 `api` 包，不直接读写业务表。
- 自动化校验：使用 ArchUnit（测试域依赖，Apache-2.0 许可证）编写架构测试，断言上述包依赖（含平台支撑层只依赖模块 `api` 包且业务模块不直接依赖 IF-AUTH-09/IF-ROLE-12 实现）、禁止跨模块 Mapper/实体引用、禁止跨模块表名出现在非本模块 Mapper；架构测试纳入构建流水线，并在任务包 §6 自测要求与交付说明中保留命令与退出码证据（技术方案设计规范 4.5）。

### 4.4 运行与部署约束

- 首版单实例部署 `riccon-rbac-server`，可用性目标 99.5%（计划维护窗口除外）；MySQL 与 Redis 由 Docker Compose 编排，管理端静态资源与后端同版本发布。
- MySQL 每日全量备份并归档 binlog，RPO≤24 小时、RTO≤4 小时；Redis 启用 RDB + AOF everysec。在线会话以 Redis 活跃会话索引为活跃判定主路径、MySQL auth_session 为持久事实源；Redis 异常时登录验证码、频率限制、会话校验等认证入口失败关闭（不做请求级自动回源放行）并触发 P1 告警；Redis 恢复后：若持久化数据仍在，则按剩余 TTL 保留活跃会话索引并仅补建缺失的有效会话索引，验证码与频率计数按剩余 TTL 生效；若数据丢失，则由受控启动自检任务按 auth_session 中未过期、未失效且 `最后活动时间 + 空闲有效期 - 60 秒节流余量 > 当前时间` 的记录重建活跃会话索引（保守剔除空闲过期记录），验证码需重新获取、频率窗口重新计数（详见 ADR-0003）。
- 所有外部访问经 HTTPS；数据库与 Redis 仅内网可达；配置与凭据通过受控环境变量或密钥注入，禁止写入代码、配置仓库、文档与日志（《安全开发规范》4.1）。
- 来源地址取值规则：默认取 TCP 连接对端地址；仅当请求来自运维配置的可信代理地址列表时，才按可信代理跳数解析 `X-Forwarded-For` 中可信代理之外的第一个地址作为来源地址，其他请求忽略 `X-Forwarded-For`；可信代理地址列表与跳数作为运维配置项，写入运维手册与接入规范。
- 技术选型约束：图形验证码渲染使用 JDK 21 内置 Java 2D（headless 模式，不引入第三方渲染依赖，见 ADR-0002）；Spring Authorization Server 7.2.1 仅用于生成高熵随机不透明令牌（使用其令牌生成器扩展点），全部默认 OAuth2/OIDC 端点关闭且不持久化令牌，令牌存储与校验（令牌摘要、Redis 活跃会话索引、auth_session、有效期）以 ADR-0003 与 IF-AUTH-09 为准（见 ADR-0002、ADR-0003）。
- 统一时区为 UTC+8；接口时间使用带偏移的 ISO 8601 格式（具体字段由 API 文档维护）；数据库字符集 utf8mb4、InnoDB、严格模式与统一时区由数据库设计文档细化。

### 4.5 关键运行链路

- 登录与会话链路：获取图形验证码（IF-AUTH-01，先按来源地址限流默认 30 次/分钟并限制单实例生成并发上限默认 20，Redis 计数不可用时失败关闭；超限拒绝且不生成图片，具体限流错误码由 API 文档按契约登记；服务端每次请求生成新的 captchaId 与一次性验证码加盐摘要写 Redis 并返回图片，不按来源地址去重（同来源并发登录者各自获得独立 captchaId 且互不消费）；同一 captchaId 使用一次即失效（无论成功或失败立即删除），客户端可在有效期内持有同一 captchaId 用于一次登录提交）→ 提交登录（IF-AUTH-02）→ Redis 滑动窗口频率限制（账号 10 次/分钟、来源地址 20 次/分钟，超限拒绝并记登录失败日志，不计入连续失败次数，窗口 1 分钟自动恢复，同一账号或来源地址持续触发限流时记录并触发 P2 告警）→ 图形验证码原子校验并作废 → 经 IF-USER-12 查询账号存在与启用状态 → auth_credential 锁定状态校验（锁定期拒绝且不延长）→ BCrypt 校验密码（不匹配则失败计数累加并在达阈值后锁定）→ 密码有效期与强制改密标记判断 → 由 Spring Authorization Server 令牌生成器生成高熵不透明令牌，写入 Redis 活跃会话索引与 MySQL auth_session 持久记录并写登录成功日志（IF-AUDIT-06）→ 后续请求经 IF-AUTH-09 解析认证上下文：校验令牌摘要、Redis 活跃会话索引与空闲/绝对有效期（Redis 未命中或不可用拒绝），命中后按令牌摘要复核 auth_session 状态为 ACTIVE 且未过期并经 IF-USER-12 校验用户存在且启用，刷新 Redis 最后活动时间与 TTL，并将最后活动时间按不超过 60 秒节流写回 auth_session；若存在强制改密标记或密码已过期，仅放行修改本人密码与退出登录，其余受保护操作拒绝并提示；闲置或绝对到期、退出、强下线、用户停用或删除、重置密码后按 ADR-0003 §3 会话失效协议失效（MySQL 状态提交为准，提交后清理 Redis 活跃索引并重试/告警/补偿）。
- 权限变更即时生效链路：角色新增/编辑/启停/删除、权限项分配/取消、数据范围配置、菜单启停/删除、用户角色变更提交本地事务成功后立即影响后续请求；每次受保护请求经认证上下文取用户身份，平台授权拦截器调用 IF-ROLE-12 实时查询数据库用户启用角色、角色权限项、菜单节点及其全部上级启用状态计算权限集合（内置超级管理员直接放行全部生效节点），不使用授权缓存；权限集合查询 IF-ROLE-09 与管理端菜单按钮显示 IF-ROLE-13 使用同一计算口径，角色停用、权限取消、菜单停用、用户角色变化后无需重新登录即拒绝（ADR-0005）。
- 数据范围链路：IF-ROLE-10 实时合并用户各启用角色数据范围（任一为全部或内置超级管理员则为全部；无启用角色则无范围；本部门及子部门通过 IF-DEPT-05 取部门子树；自定义部门仅含所选部门）；IF-ROLE-11 按归属部门与归属用户返回允许或拒绝；按标识写操作（编辑、启停、重置密码、删除、查看完整信息）统一先调用 IF-ROLE-11 判定目标用户数据范围，判定失败或目标用户归属为空一律拒绝，不依赖前端传入的部门标识；业务项目后端在查询业务数据前调用判定接口自行过滤业务数据，底座不直接访问业务数据表。
- 审计链路：管理写操作成功时业务变更与操作审计在同一 MySQL 本地事务提交；业务失败回滚后由独立事务写失败审计（含失败原因）；用户修改本人密码与强制改密、查看完整信息、审计查询完整账号与导出均按要求写审计且不含密码、密码密文/哈希与验证码值；查看完整信息/完整审计账号成功路径先以独立 MySQL 事务写审计成功后再返回敏感数据，独立审计写入最多重试 3 次仍失败按失败关闭处理（不返回敏感数据，返回独立留痕失败错误码），记录 ERROR 日志与 P1 告警；导出在通过权限预检并开始流式输出前先写一条导出成功审计记录（开始即留痕），该审计写入重试 3 次仍失败不得开始流式输出并记录 ERROR 与 P1 告警，流中断、超时或客户端中断时中止查询、释放数据库连接并追加失败审计（追加失败仅记录 ERROR 与 P1 告警，不再改变已开始的导出流程与响应），无权限等预检拒绝仅写一条失败审计且写入失败不改变原拒绝响应（ADR-0006）；导出单次时间跨度不超过 366 天（startTime 与 endTime 同时提供或同时省略），单用户同一时刻进行中导出最多 1 个、单实例全局最多 10 个，单次导出总时长上限 300 秒；登录失败日志独立事务写入；审计日志只追加，应用账号对审计表仅 INSERT/SELECT 权限，不提供修改删除接口（ADR-0006）。
- 初始化链路：部署启动时执行幂等初始化（IF-USER-09，以 user_init_marker 唯一标记保证仅执行一次）：IF-DEPT-06 确保根部门、IF-ROLE-17 确保内置超级管理员角色、IF-AUTH-12 写入初始超级管理员凭证并标记强制改密；仅在 user_init_marker 不存在时强制校验初始超级管理员初始密码配置，缺失则阻断启动并记录原因；已初始化后再次启动不再要求该密钥，缺失仅记录告警不阻断启动；初始超级管理员凭证由部署受控密钥注入提供，禁止记录到日志与文档；重复执行不产生重复数据（BR-USER-01-07）。
- 用户删除与敏感数据链路：IF-USER-07 在单一 MySQL 本地事务内校验数据范围与保护规则、逻辑删除账号并覆盖/移除登录账号、姓名、归属部门与 user_role 关联等个人信息，调用 IF-AUTH-13 不可逆清除 auth_credential 凭证敏感信息，并在同一事务内调用 IF-AUTH-11 的数据库部分将该用户全部 auth_session 标记失效，同时写成功审计（保留删除前值按审计快照）；该数据库事务只包含 MySQL 操作、禁止访问 Redis；事务提交后按 ADR-0003 §3 清理 Redis 活跃索引（失败进入有限重试、记录 ERROR 并触发 P1 告警与待补偿，由运维按用户重试补偿）；同时 IF-AUTH-09 每次请求复核 auth_session 状态并经 IF-USER-12 校验用户存在且启用，确保即使会话索引未及时清除，已删除或停用用户的后续访问仍默认拒绝。角色/菜单/部门/字典/参数等业务主数据采用逻辑删除与 delete_token 唯一键方案（ADR-0007）。

### 4.6 扩展接入边界

- 接入方式：独立部署 + REST 接口接入（Q-TD-07）。业务项目前端调用底座登录与验证码接口获取会话令牌（仅在内存持有，不写浏览器持久存储），业务项目后端携带用户令牌（Authorization 请求头）调用底座能力接口；底座不共享数据库、不内嵌到业务项目、不交付 SDK 代码。
- 接入身份与首版限制（偏离《接口设计规范》5.1）：首版业务项目后端调用底座能力接口仅携带用户令牌，不引入服务身份、接入方登记与可调用接口白名单；该限制作为对《接口设计规范》5.1“服务之间的调用使用项目约定的服务身份标识”的已知偏离记录于 ADR-0008。补偿控制：底座接入接口仅对企业内网开放并维护业务项目来源地址白名单；接入规范维护接入方清单与可调用接口范围；令牌仅经 HTTPS 请求头传递且仅在业务项目前端内存与后端请求上下文持有（不写浏览器持久存储、不入 URL 与日志）；来源地址与用户标识写入访问/审计日志，异常调用量与越权尝试触发告警；服务身份与接口白名单在下一版本评估补齐。业务项目前端位于底座信任边界外，业务项目后端位于信任边界内但属不同安全域，用户令牌不与服务身份互换。
- 接入能力边界：登录认证（IF-AUTH-01、IF-AUTH-02、IF-AUTH-03、IF-AUTH-09）、权限校验（IF-ROLE-12）、当前用户权限集合（IF-ROLE-09）、数据范围计算与判定（IF-ROLE-10、IF-ROLE-11）、菜单与按钮显示控制（IF-ROLE-13）、系统参数读取（IF-CONFIG-17）与字典读取（IF-CONFIG-10）；调用方身份只来自认证上下文令牌，不得由业务项目传用户标识替代认证。
- 跨域边界：仅允许已登记接入方来源的跨域请求，CORS 来源白名单随接入登记维护并由运维配置，禁止通配来源；业务项目前端内存持有用户令牌，不写入浏览器持久存储。
- 数据访问边界：业务项目提交数据归属部门与归属用户由底座判定，不得读取底座权限表；底座向业务项目返回权限判定与数据范围结果，不返回用户密码、令牌摘要、凭证或内部配置。未授权调用统一按默认拒绝处理且不返回目标数据。
- 交付物边界：FR-ROLE-02-06 要求的其它项目接入规范与初始化说明文档由后续任务交付，内容必须覆盖登录认证、权限校验、菜单与按钮控制、数据范围判定、系统参数读取五类场景的接入步骤与根部门/内置角色/初始账号初始化说明（AC-ROLE-02-18），并登记接入方清单、来源地址白名单、可调用接口范围与 CORS 来源白名单；接口路径、请求响应字段与错误码由 API 文档与 OpenAPI 契约细化，本方案只登记接口项编号与能力边界。

## 5. 领域模型

### 5.1 统一语言表

| 业务术语 | 代码标识 | 含义 |
| --- | --- | --- |
| 用户 | UserAccount | 可登录底座系统的账号主体，具有登录账号、姓名、归属部门、角色与启用状态 |
| 角色 | Role | 权限项与数据范围的集合，可分配给一个或多个用户；内置超级管理员角色受保护 |
| 菜单 | MenuNode | 管理端导航节点，类型为目录、菜单或按钮；菜单与按钮带权限标识 |
| 按钮权限 | MenuNode（type=button） | 菜单节点下的操作级权限项，用于界面按钮显示与受保护操作校验 |
| 权限标识 | PermissionCode | 菜单或按钮权限项的全局唯一标识，格式统一为“模块:资源:操作”，用于服务端权限校验与界面元素控制 |
| 数据范围 | DataScope | 角色或用户可访问业务数据的部门与用户范围，取值为全部、本部门及子部门、本部门、仅本人、自定义部门 |
| 部门 | DeptNode | 组织树节点，用于用户归属与数据范围计算；根部门初始化创建并受保护 |
| 字典 | DictType、DictItem | 按字典类型组织的可选值集合，包含字典类型与字典项 |
| 参数 | SysParam | 按参数编码维护的系统或业务配置项，支持启用与停用 |
| 安全策略 | SecurityPolicy | 密码复杂度、密码有效期、登录有效期、图形验证码有效期、登录失败锁定阈值与时长等可配置规则 |
| 图形验证码 | Captcha | 登录时必须提交的一次性图形校验码，具有有效期与使用次数限制 |
| 登录有效期 | SessionExpiryPolicy | 会话从登录成功起可保持有效的时长，包含空闲有效期与绝对有效期，先到者生效 |
| 密码有效期 | PasswordValidityPolicy | 用户密码自最近一次设置或修改成功起可使用的天数，到期后仅允许修改密码 |
| 登录日志 | LoginLog | 记录登录成功、登录失败、退出登录、强制下线的审计记录 |
| 操作审计 | OperationLog | 记录管理写操作、用户修改本人密码、查看用户完整信息与审计导出的审计记录 |
| 在线会话 | Session | 用户登录成功后产生的有效会话，可被查询与强制下线 |

### 5.2 聚合、边界与不变量

| 聚合根 | 所属模块 | 聚合边界与内部实体 | 核心不变量 | 跨聚合/多聚合事务取舍 |
| --- | --- | --- | --- | --- |
| Credential | MOD-AUTH | 用户凭证信息（关联用户标识）、密码散列、最近修改时间、失败次数、锁定截止时间、强制改密标记 | 密码只存 BCrypt 散列且不可逆；连续密码不匹配达阈值锁定；成功登录或锁定到期清零；重置/首次登录强制改密；初始密码满足当前策略 | 与 UserAccount 分属 MOD-AUTH 与 MOD-USER，通过 IF-AUTH-10/11/12 与 IF-USER-12 协作；新增用户/重置密码采用同库本地事务由应用编排，失败整体回滚；凭证更新（含重置密码、失败计数、锁定状态）递增 auth_credential.version |
| Session | MOD-AUTH | 会话记录（关联用户标识）、令牌摘要、登录时间、最后活动时间、来源地址、绝对失效时间、状态与待补偿标记 | 令牌只存摘要；空闲与绝对有效期先到者失效；退出/强制下线/停用/删除/重置密码后不可再访问；失效后保留 7 天再清理 | 登录成功需同时写 Redis 活跃会话索引与 MySQL auth_session/登录日志，采用顺序补偿；会话失效按 ADR-0003 §3：同一 MySQL 本地事务更新 auth_session 状态与审计，提交后删除 Redis 活跃索引并重试/告警/待补偿，IF-AUTH-09 命中后复核 auth_session 状态；最后活动时间按不超过 60 秒节流写回 auth_session |
| SecurityPolicy | MOD-AUTH | 9 项安全策略参数当前值 | 默认值与合法范围固定；非法值拒绝且保持原值；保存后立即对新登录、新改密与新设置密码生效 | 单聚合修改；审计在同一本地事务写入（成功路径） |
| UserAccount | MOD-USER | 用户资料、归属部门、状态、初始超级管理员标记、用户角色关联 | 登录账号全局唯一且创建后不可改；归属部门必须存在且在操作者数据范围内；按标识操作先经 IF-ROLE-11 判定目标用户数据范围，目标归属为空或判定失败一律拒绝；分配角色必须存在且启用并去重；初始超级管理员不可停用/删除；删除时清除个人信息并保留审计快照；user_account.version 为用户模块对外乐观锁版本（新增初始为 0，编辑、启停、删除、重置密码等成功写操作递增 1） | 用户新增/编辑涉及部门、角色、密码策略与凭证写入，通过公开接口校验，用户主数据与关联关系及成功审计在同一本地事务；失败审计独立事务；重置密码在更新 auth_credential 的同一本地事务内校验并递增 user_account.version，auth_credential.version 同步递增 |
| Role | MOD-ROLE | 角色信息、角色权限项关联、数据范围类型与自定义部门集合 | 名称与编码唯一且编码不可改；内置超级管理员角色不可编辑/停用/删除/改权限项；默认启用且仅本人；仅可分配生效权限项；存在关联用户不可删除 | 删除角色需校验关联用户（IF-USER-10）并清理本聚合权限/数据范围关联；菜单删除清理授权由 MOD-MENU 在同事务调用 IF-ROLE-15 完成；成功审计同事务 |
| MenuNode | MOD-MENU | 菜单树节点（目录/菜单/按钮） | 类型不可改且层级合法；菜单/按钮权限标识全局唯一（停用节点同样占用）；同级名称唯一；按钮无子节点；不可移动到自身或下级；存在子节点不可删除；停用使自身及下级不生效 | 删除节点需清理角色授权并返回受影响角色数，跨模块调用 IF-ROLE-15 与本地删除在同一事务；成功审计同事务 |
| DeptNode | MOD-DEPT | 部门树节点 | 根部门不可删除、不可调整上级；同级名称唯一；显示顺序正整数；移动不成环；删除前校验无下级、无归属用户、未被角色自定义数据范围引用 | 删除校验跨模块调用 IF-USER-11 与 IF-ROLE-14，校验与本地删除在同一事务；成功审计同事务 |
| DictType | MOD-CONFIG | 字典类型及其字典项 | 字典类型编码唯一且不可改；字典项值同类型下唯一且必填、标签必填、显示顺序正整数；存在字典项的类型不可删除；读取仅返回启用类型下启用项并按显示顺序升序 | 单聚合修改（类型与项同事务保持一致）；成功审计同事务；读取直接查询数据库不使用缓存 |
| SysParam | MOD-CONFIG | 参数配置 | 参数编码唯一且不可改；名称与参数值必填；停用后读取不返回值；删除后读取返回未找到 | 单聚合修改；成功审计同事务；读取直接查询数据库不使用缓存 |
| LoginLog | MOD-AUDIT | 登录事件记录（只追加） | 登录成功/失败/退出/强制下线必记；强制下线同时记录被下线账号与操作人；不记录密码与验证码；不可修改删除；保留不少于 180 天 | 只追加；登录失败独立事务写；登录成功与凭证清零等由调用方按 ADR-0006 补偿；清理只允许运维在超过 180 天后执行 |
| OperationLog | MOD-AUDIT | 管理写操作、改密、完整信息查看、导出等审计记录（只追加） | 成功与失败均记，含操作人、时间、来源地址、模块、操作类型、操作对象、结果、变更前后值与失败原因；不记录密码与验证码；不可修改删除；保留不少于 180 天 | 管理写操作成功与业务同本地事务；失败回滚后独立事务写入；审计写入失败时业务失败路径不得吞掉原错误并需告警重试 |

会话失效类交互与按标识数据范围校验的失败处理：①会话失效（IF-AUTH-03 退出、IF-AUTH-05 强制下线、IF-AUTH-11 重置/修改密码后的其他会话、用户停用与删除）按 ADR-0003 §3 处理：MySQL auth_session 状态与审计先提交为准；Redis 活跃索引删除失败不阻断已提交的业务写操作，失败进入 3 次指数退避重试（总窗口不超过 10 秒），仍失败记录 ERROR 日志、触发 P1 告警并在 auth_session 标记待补偿，由运维补偿；IF-AUTH-09 命中 Redis 后按令牌摘要复核 auth_session 状态，失效到生效窗口为 0；补偿完成前对待补偿用户强制按 auth_session 复核；Redis 不可用时认证入口失败关闭；Redis 恢复后：持久化数据仍在时按剩余 TTL 保留活跃索引并仅补建缺失有效会话索引，若数据丢失则由受控启动自检任务按 auth_session 重建满足 `最后活动时间 + 空闲有效期 - 60 秒节流余量 > 当前时间` 的活跃索引。②按标识写操作（编辑、启停、重置密码、删除、查看完整信息）统一先调用 IF-ROLE-11 传入目标用户归属部门与归属用户判定数据范围，目标归属为空或判定失败一律拒绝，不依赖前端传入的部门标识。

### 5.3 上下文交互

- 模块间交互全部为同进程同步调用，无消息队列；调用均通过 §7 登记的公开接口项（应用服务接口），失败处理遵循所在业务事务边界：校验型查询失败则拒绝当前操作并返回明确失败原因；审计写入失败按 ADR-0006 处理（管理写成功路径随事务回滚，失败路径重试后仍失败则记录 ERROR 日志并告警，不静默丢失；无业务事务的独立留痕重试 3 次仍失败按失败关闭处理，不返回敏感数据、不开始流式输出，并记录 ERROR 日志与 P1 告警；拒绝类请求的失败审计写入失败不改变原 4xx/429 响应；流异常/超时/客户端中断后追加的失败审计写入失败不再改变已开始的流式导出响应，仅记录 ERROR 日志与 P1 告警）；权限/数据范围查询失败时默认拒绝（fail closed）；会话失效类交互的 Redis 侧失败按 ADR-0003 §3 处理（MySQL 状态为准、Redis 删除失败不阻断已提交业务写操作、有限重试与 P1 告警、待补偿标记与 IF-AUTH-09 回源复核）。
- 与业务项目的交互为同步 HTTPS REST 调用：业务项目后端携带用户令牌调用底座，底座认证后返回权限、数据范围或配置结果；首版身份限制、来源地址白名单与审计补偿见 ADR-0008；底座不可用或返回拒绝时业务项目按默认拒绝处理，不缓存授权结果。
- 与外部系统交互：不涉及外部系统（PRD-100 第 10 节、MOD-AUTH 第 12 节）；不接入短信、邮件或第三方身份服务。

## 6. 数据模型

本章为表清单与数据架构约束基线（技术方案设计规范 3.3）：只列新增表、用途、数据主权、业务唯一键/逻辑删除与保留/容量/分区约束、参照关系基线；不写字段定义、索引定义与建表 DDL，具体由数据库设计文档引用本章并细化。

### 6.1 表清单与数据主权

全部 17 张表均为首版新增，无既有表修改；每张表仅由所属模块读写，其他模块经公开接口协作：

| 表名 | 用途 | 数据主权模块 | 数据级别 | 业务唯一键、逻辑删除与保留基线 | 参照关系基线与备注 |
| --- | --- | --- | --- | --- | --- |
| auth_credential | 用户凭证与登录失败锁定状态 | MOD-AUTH | 高敏感 | 按用户标识唯一；随用户账号存续，用户删除时经 IF-AUTH-13 同步不可逆清除；密码散列与锁定字段不进入日志 | 逻辑关联 user_account；不建数据库外键 |
| auth_session | 会话持久事实源（失效状态复核、Redis 活跃索引重建、失效后 7 天保留；最后活动时间按不超过 60 秒节流写回） | MOD-AUTH | 高敏感 | 按令牌摘要唯一；状态与待补偿标记落在本表状态字段（不新增表）；失效后保留 7 天再由应用惰性清理或运维清理 | 逻辑关联 user_account；不建数据库外键 |
| auth_security_policy | 安全策略参数当前值（9 项可配置项，未保存时按默认值生效，≤50 项） | MOD-AUTH | 内部 | 按策略项唯一；当前值长期保留 | 无跨表引用 |
| user_account | 用户主数据与状态、初始超级管理员标记 | MOD-USER | 敏感 | 登录账号未删除记录唯一，逻辑删除（is_deleted+delete_token），唯一键含 delete_token；删除时覆盖/清除账号、姓名、部门关联等个人信息 | 逻辑关联 dept_node；删除用户后审计日志保留历史快照 |
| user_role | 用户与角色关联 | MOD-USER | 敏感 | 用户与角色组合未删除唯一，逻辑删除（is_deleted+delete_token）；删除用户时立即移除 | 逻辑关联 user_account、role_info |
| user_init_marker | 系统初始化一次性标记 | MOD-USER | 内部 | 初始化标记唯一，单记录长期保留 | 保障 BR-USER-01-07 重复初始化不产生重复数据 |
| role_info | 角色主数据、内置标记与数据范围类型 | MOD-ROLE | 内部 | 角色名称、角色编码未删除记录唯一（含 delete_token）；逻辑删除；主数据长期保留、删除后移除 | 逻辑关联关联用户经 user_role；不建外键 |
| role_menu | 角色与菜单/按钮权限项关联 | MOD-ROLE | 内部 | 角色与菜单节点组合未删除唯一，逻辑删除；删除角色或菜单时清理 | 逻辑关联 role_info、menu_node |
| role_data_scope_dept | 角色自定义数据范围部门集合 | MOD-ROLE | 内部 | 角色与部门组合未删除唯一，逻辑删除；删除角色时清理 | 逻辑关联 role_info、dept_node |
| menu_node | 菜单、目录与按钮权限项树节点 | MOD-MENU | 内部 | 权限标识未删除记录全局唯一（停用节点同样占用；含 delete_token），同级名称未删除唯一，逻辑删除；主数据长期保留、删除后移除 | 自引用父子树；删除前校验无子节点并清理 role_menu |
| dept_node | 部门树节点 | MOD-DEPT | 内部 | 同级名称未删除唯一，逻辑删除；根部门固定标记保护；主数据长期保留、删除后移除 | 自引用父子树；删除前校验 user_account 与 role_data_scope_dept 引用 |
| config_dict_type | 字典类型 | MOD-CONFIG | 内部 | 字典类型编码未删除全局唯一，逻辑删除；主数据长期保留、删除后移除 | 被 config_dict_item 逻辑引用 |
| config_dict_item | 字典项 | MOD-CONFIG | 内部 | 同一字典类型下字典项值未删除唯一，逻辑删除；主数据长期保留、删除后移除 | 逻辑关联 config_dict_type |
| config_param | 参数配置 | MOD-CONFIG | 内部 | 参数编码未删除全局唯一，逻辑删除；主数据长期保留、删除后移除 | 无跨表引用 |
| audit_operation_log | 操作审计记录（只追加） | MOD-AUDIT | 高敏感 | 无业务唯一键，仅追加；不提供修改删除入口，应用账号仅 INSERT/SELECT；保留不少于 180 天 | 无外键；按操作时间范围查询并按时间倒序 |
| audit_login_log | 登录日志记录（只追加） | MOD-AUDIT | 高敏感 | 无业务唯一键，仅追加；不提供修改删除入口，应用账号仅 INSERT/SELECT；保留不少于 180 天 | 无外键；强制下线记录被下线账号与操作人 |
| platform_idempotency_record | 写接口幂等键与首次响应快照 | 平台支撑层 | 高敏感 | 按幂等键+接口标识唯一（物理清理口径，不设 is_deleted/delete_token），保留 24 小时后物理删除；幂等键空间按接口维度全局共享（同一 interface_code + idempotency_key 至多一条记录，不按用户隔离）；请求指纹以认证用户标识与接口白名单业务字段共同计算 HMAC-SHA-256（认证用户标识仅进入摘要、不单独落列也不保存明文；密码、验证码、令牌、密钥始终排除；loginAccount、realName 等个人敏感业务字段仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参判定而不保存明文；密钥由部署密钥配置注入，不写入数据库、日志、文档或代码仓库；密钥轮换须保证幂等记录 24 小时存续期内的旧记录可校验，采用新旧密钥并存校验窗口或在无存续记录时轮换；request_hash 仍为 CHAR(64) 64 位十六进制摘要，无需新增字段）；同一接口同一幂等键跨用户复用必然指纹不一致，返回冲突（409/100006）且不重放他人响应，同一用户同键同参重放首次响应；首次响应快照仅保存非敏感业务响应字段，不保存姓名、登录账号、密码、令牌、验证码等敏感值 | 无外键；豁免接口（login、logout、captcha）不记录 |

数据分级依据《安全开发规范》3.1：公开、内部、敏感、高敏感四级；敏感与高敏感表在界面与导出按规则脱敏或校验单独权限，密码只存 BCrypt 散列、令牌与验证码只存摘要，高敏感审计日志按只追加与最小权限访问控制；系统不采集证件号、手机号、银行卡号等额外敏感信息，高敏感表存储保护结论为密码仅存不可逆 BCrypt 散列、会话令牌与验证码仅存摘要；数据库设计文档须在数据字典逐表标注并沿用本级别，细化存储保护与访问控制。

### 6.2 容量、保留与分区约束基线

- 规模基线（PRD-100 第 8 节与各 MOD 第 10 节）：单实例用户≤10,000、角色≤1,000、角色权限关联≤20,000、菜单与按钮权限项≤5,000、部门≤2,000、字典类型≤1,000、字典项≤20,000、参数≤2,000、安全策略≤50 项、同时在线会话≤1,000；登录日志与操作审计合计每日新增≤100,000 条、180 天累计≤18,000,000 条（超出 MySQL 规范 11.1 的 500 万行阈值，须在设计阶段确定分区/归档方案）。
- 审计日志分区与归档基线（见 ADR-0009）：audit_login_log 与 audit_operation_log 以操作时间为分区键按自然月做 RANGE 分区，在线保留 6 个完整月加当月并预留最多 3 个月缓冲分区；归档执行日固定为每自然月 1 日，先归档并清理最旧可归档分区，再补充后续缓冲分区，任意时刻在线分区总数不超过 10 个，覆盖产生满 180 天（含）的记录；时间范围筛选为可选条件，未指定时默认限定为当前全部在线分区（不扫描已归档分区），不做 180 天时间过滤，指定时按时间范围裁剪分区；跨月多分区查询由 MySQL 统一完成按操作时间倒序、主键兜底唯一排序与分页及 total 统计，浅翻页（偏移≤10000）保留 pageNum/pageSize；未传 cursor 且偏移将超过 10000 时返回分页参数错误（具体错误码由 API 文档登记）、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用（操作时间+主键）复合游标 cursor/next_cursor；记录产生满 180 天（含）仍在线可查询与导出，仅在记录超过 180 天且所在自然月分区全部记录均超过 180 天后，由运维每月 1 日使用独立归档账号归档至企业内网受控归档存储的加密归档文件，核对成功后清理该月分区；归档数据查询通过运维受理检索归档文件或恢复至临时归档查询环境并保留访问记录，具体介质与恢复步骤由运维手册与隐私运维说明承载；日志主键使用 BIGINT UNSIGNED 并由 MyBatis-Plus 内置分布式 ID 生成器（雪花算法）生成，因分区表主键/唯一键须包含分区列，数据库设计文档采用包含操作时间分区的复合主键/唯一键并保证 id 全局唯一。在线窗口最长约 215 天（6 个完整月加当月），按每日新增 10 万条上限峰值约 2,150 万行；应用不得修改或删除审计日志，仅运维使用独立账号执行归档清理；分区与索引细节由数据库设计文档按 ADR-0009 细化。
- 会话保留：auth_session 活动记录随会话存续；失效（退出、强制下线、停用/删除、重置密码、到期）后保留 7 天再清理；应用在会话写入/查询时惰性清理超过保留期的失效记录，运维可执行批量清理；Redis 活跃会话索引失效即删除，Redis 异常恢复后：持久化数据仍在时按剩余 TTL 保留活跃索引并仅补建缺失有效会话索引；数据丢失时由受控启动自检任务按 auth_session 重建满足 `最后活动时间 + 空闲有效期 - 60 秒节流余量 > 当前时间` 的活跃索引（保守剔除空闲过期记录）。
- 个人信息删除与保留：用户删除时在同一 MySQL 本地数据库事务清除/覆盖 user_account 中登录账号与姓名等个人信息、移除 user_role 与部门归属关联、经 IF-AUTH-13 不可逆清除 auth_credential 凭证数据，并调用 IF-AUTH-11 数据库部分将 user_id 关联的 auth_session 全部标记失效；事务内禁止访问 Redis，事务提交后按 ADR-0003 §3 清理 Redis 活跃索引、进入重试/P1 告警/待补偿；审计日志按 180 天法定审计保留期存放历史操作事实（含操作人/账号快照），超过保留期后随归档清理；个人信息清除范围清单（user_account、user_role、auth_credential、auth_session、审计快照、幂等快照、Redis 键、备份）与边界由隐私与运维说明承载；备份中个人信息的访问受运维权限控制并按备份周期滚动覆盖。
- 临时状态：Redis 图形验证码 TTL 1 至 10 分钟（默认 5 分钟，使用一次即删除，生成按来源地址限流默认 30 次/分钟与单实例并发上限 20）；登录频率限制窗口 60 秒；活跃会话索引 TTL 取空闲剩余与绝对剩余较小值；最后活动时间在 Redis 实时更新并按不超过 60 秒节流写回 auth_session；platform_idempotency_record 采用物理清理口径，保留 24 小时后删除。
- 逻辑删除基线：全部业务主数据与关联表采用 is_deleted（0 未删除、1 已删除）+ delete_token（未删除为 0，删除时写入主键或全局唯一删除令牌），业务唯一索引包含 delete_token；日志与幂等临时表为只追加或短期清理表（platform_idempotency_record 物理删除，不设 is_deleted/delete_token），auth_session 为失效后保留 7 天的会话持久记录，auth_credential 随用户删除不可逆清除，均按 MySQL 规范 5.4 例外与安全要求说明；不建立数据库外键与级联，同一数据库事务内参照完整性由应用层保证，事务内禁止访问 Redis 等缓存。

## 7. 接口清单

本章登记全部接口项，供后续 API 文档与 OpenAPI 契约引用；不写路径、方法、字段、错误码明细与契约文件名（由 API 设计文档维护）。接口项逐项属性：全部为新增接口项（无修改项），首版为全新系统，不涉及已发布接口兼容性变化；写操作接口按接口设计规范携带 `Idempotency-Key` 并支持同参重放，`login`、`logout`、`captcha` 路径按契约豁免并要求在 API 文档写明理由；幂等键空间按接口维度全局共享（interface_code + idempotency_key，不按用户隔离），同一接口同一幂等键至多一条幂等记录；幂等请求指纹以认证用户标识与接口白名单业务字段共同计算服务端受控密钥 HMAC-SHA-256（认证用户标识仅进入摘要、不单独落列也不保存明文；密码、验证码、令牌、密钥等敏感字段始终排除；loginAccount、realName 等个人敏感业务字段仅以服务端受控密钥的 HMAC-SHA-256 摘要参与异参判定而不保存明文，密钥配置与轮换约束见 §6.1）；同一接口同一幂等键跨用户复用必异指纹，返回冲突（409/100006）且不重放他人响应；同一用户同键同参重放首次响应；敏感值不写入幂等记录；含密码字段的写接口由客户端在每次用户提交时生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放不再次执行敏感写操作；首次响应快照按 §6.1 仅保存非敏感业务响应字段。无消息队列与消息契约（MSG 不涉及）。

<!-- table:if-registry -->

| 接口项编号 | 用途 | 提供方 | 调用方 |
| --- | --- | --- | --- |
| IF-AUTH-01 | 生成一次性图形验证码（默认 5 分钟有效、可配置 1 至 10 分钟；按来源地址限流默认 30 次/分钟并限制单实例生成并发上限默认 20，Redis 计数不可用时失败关闭；超限拒绝且不生成图片，具体限流错误码由 API 文档按契约登记；服务端每次请求生成新的 captchaId，不按来源地址去重，同来源并发登录者各自获得独立 captchaId 互不消费；同一 captchaId 仅可提交一次登录，无论成功或失败立即失效并删除；客户端可在有效期内持有同一 captchaId 用于一次登录提交） | MOD-AUTH | 管理端 Web、业务项目登录页面 |
| IF-AUTH-02 | 登录认证（频率限制、验证码校验、账号状态与锁定校验、密码校验、密码有效期与强制改密判断；由 Spring Authorization Server 令牌生成器生成高熵随机不透明令牌而不签发 JWT、默认 OAuth2/OIDC 端点关闭；写登录日志） | MOD-AUTH | 管理端 Web、业务项目登录页面 |
| IF-AUTH-03 | 退出登录（在单一 MySQL 本地事务更新当前会话失效状态并记录退出登录日志，提交后按 ADR-0003 §3 清理 Redis 活跃索引、有限重试、P1 告警与待补偿） | MOD-AUTH | 管理端 Web、业务项目调用方 |
| IF-AUTH-04 | 在线会话列表查询（以 Redis 活跃会话索引返回在线用户账号、登录时间、最后活动时间、来源地址，按权限与脱敏规则展示；Redis 不可用时认证入口整体失败关闭） | MOD-AUTH | 管理端 Web |
| IF-AUTH-05 | 按用户强制下线（使目标用户全部在线会话立即失效：同一 MySQL 本地事务更新 auth_session 状态并写登录日志与操作审计，任一写入失败整体回滚并返回失败，不产生单边日志且无需单方失败补偿；事务提交后按 ADR-0003 §3 清理 Redis 活跃索引并重试、P1 告警与待补偿） | MOD-AUTH | 管理端 Web |
| IF-AUTH-06 | 安全策略查询（返回 9 项策略当前值，未配置返回默认值） | MOD-AUTH | 管理端 Web |
| IF-AUTH-07 | 安全策略修改（参数合法性与范围校验、保存后立即对新登录/新改密/新设置密码生效、记录变更前后值审计） | MOD-AUTH | 管理端 Web |
| IF-AUTH-08 | 修改本人密码（原密码与确认校验、密码复杂度、保持当前会话、失效该用户其他会话、记录审计且不含密码值；支持强制改密场景；幂等参数指纹排除密码字段，密码值不写入幂等记录；客户端每次用户提交改密必须生成新的 Idempotency-Key，仅网络失败重试同一请求体时复用原键，同键重放不再次改密并返回首次响应，客户端不得将重放视为新密码已生效） | MOD-AUTH | 管理端 Web、普通用户 |
| IF-AUTH-09 | 会话校验与认证上下文解析（令牌摘要校验、Redis 活跃会话索引与空闲/绝对有效期校验；命中后复核 auth_session 状态为 ACTIVE 且未过期，失效操作后未补偿完成时强制回源复核；刷新 Redis 活动时间/ TTL 并节流写回 auth_session；返回当前用户身份与强制改密/密码过期标记；未登录、过期、失效或 Redis 不可用拒绝；不调用 Spring Authorization Server introspection） | MOD-AUTH | 平台认证过滤器、业务项目后端 |
| IF-AUTH-10 | 密码复杂度校验与密码散列生成/校验（内部能力，按当前安全策略校验并执行 BCrypt 散列/匹配，不返回密码值） | MOD-AUTH | MOD-USER、MOD-AUTH |
| IF-AUTH-11 | 使用户会话失效（内部能力：默认失效指定用户全部在线会话，支持排除当前会话参数用于修改密码时保留当前会话、仅失效其他会话；其数据库部分在调用方同一 MySQL 本地事务更新 auth_session 失效状态并写审计，事务提交后按 ADR-0003 §3 清理 Redis 活跃索引、重试、P1 告警与待补偿；用于停用、删除、重置密码与修改密码场景） | MOD-AUTH | MOD-USER、MOD-AUTH |
| IF-AUTH-12 | 用户凭证初始化/重置写入（内部能力，校验密码策略、写入 BCrypt 散列、设置强制改密标记、清零失败计数与锁定，并将 auth_credential.version 加 1；重置密码与 user_account.version 递增在同一本地事务内由 IF-USER-06 编排） | MOD-AUTH | MOD-USER |
| IF-AUTH-13 | 清除用户凭证（内部能力：用户删除时不可逆清除凭证散列、失败计数、锁定状态与强制改密标记等凭证数据，保留审计快照） | MOD-AUTH | MOD-USER |
| IF-USER-01 | 用户列表分页查询（按账号、姓名、部门含下级、状态筛选；受数据范围过滤；默认脱敏展示；不返回密码字段） | MOD-USER | 管理端 Web |
| IF-USER-02 | 用户详情查询（受数据范围约束、默认脱敏展示、不返回密码字段） | MOD-USER | 管理端 Web |
| IF-USER-03 | 新增用户（登录账号唯一、归属部门存在且在数据范围内、角色存在且启用、初始密码满足策略、默认启用、记审计） | MOD-USER | 管理端 Web |
| IF-USER-04 | 编辑用户（修改姓名、归属部门、角色与状态；登录账号不可改；受数据范围约束；校验角色启用与部门存在；状态变更复用 IF-USER-05 的初始超级管理员不可停用保护与停用失效全部在线会话规则；记变更前后值审计） | MOD-USER | 管理端 Web |
| IF-USER-05 | 用户启用/停用（先按 IF-ROLE-11 判定目标用户数据范围，归属为空或判定失败一律拒绝；初始超级管理员不可停用；停用即时失效全部在线会话；启用恢复登录；user_account.version 递增并返回；记审计） | MOD-USER | 管理端 Web |
| IF-USER-06 | 管理员重置用户密码（数据范围校验；请求 version 为 user_account.version 乐观锁，必须等于当前值；新密码满足策略后同一 MySQL 本地事务写入 auth_credential 的 BCrypt 散列与强制改密标记并递增 auth_credential.version、递增 user_account.version，失效全部会话；响应返回 userId 与更新后的 user_account.version；审计不记录密码值） | MOD-USER | 管理端 Web |
| IF-USER-07 | 删除用户（当前登录用户与初始超级管理员不可删除；失效会话；清除/覆盖个人信息与部门角色关联；审计记录删除前值） | MOD-USER | 管理端 Web |
| IF-USER-08 | 查看用户完整姓名与登录账号（敏感数据查看权限校验；成功与失败均记录操作审计；成功路径先以独立 MySQL 事务写入审计成功后再返回完整姓名与登录账号，独立审计写入最多重试 3 次仍失败按失败关闭处理，不返回敏感数据并返回独立留痕失败错误码） | MOD-USER | 管理端 Web |
| IF-USER-09 | 系统初始化（幂等创建根部门、内置超级管理员角色与初始超级管理员账号及凭证，重复执行不产生重复数据） | MOD-USER | 部署初始化任务（受控执行，非公开接口） |
| IF-USER-10 | 角色关联用户统计与校验（内部能力：按角色返回关联用户数或是否存在关联用户） | MOD-USER | MOD-ROLE |
| IF-USER-11 | 部门归属用户校验（内部能力：判断部门下是否存在归属用户） | MOD-USER | MOD-DEPT |
| IF-USER-12 | 用户身份、状态与角色集合查询（内部能力：供认证与权限、数据范围实时计算读取用户启用状态与分配角色） | MOD-USER | MOD-AUTH、MOD-ROLE |
| IF-ROLE-01 | 角色列表分页查询（按名称、编码、状态筛选；返回名称、编码、状态、数据范围、关联用户数与说明） | MOD-ROLE | 管理端 Web |
| IF-ROLE-02 | 角色详情查询（返回角色字段、已分配权限项与数据范围配置） | MOD-ROLE | 管理端 Web |
| IF-ROLE-03 | 新增角色（名称与编码必填且唯一、默认启用且仅本人、校验并分配生效权限项、记审计） | MOD-ROLE | 管理端 Web |
| IF-ROLE-04 | 编辑角色（修改名称与说明；角色编码不可改；内置超级管理员不可编辑；记变更前后值审计） | MOD-ROLE | 管理端 Web |
| IF-ROLE-05 | 角色权限项分配/取消（仅允许生效菜单与按钮权限项；内置角色不可修改；保存后对后续请求即时生效；记审计） | MOD-ROLE | 管理端 Web |
| IF-ROLE-06 | 角色数据范围配置（全部、本部门及子部门、本部门、仅本人、自定义部门；自定义至少选择一个且部门必须存在；记审计） | MOD-ROLE | 管理端 Web |
| IF-ROLE-07 | 角色启用/停用（内置角色不可停用；停用即时失去权限与数据范围效果；启用恢复；记审计） | MOD-ROLE | 管理端 Web |
| IF-ROLE-08 | 删除角色（存在关联用户不可删除；内置角色不可删除；删除同步移除权限项与数据范围配置；记审计） | MOD-ROLE | 管理端 Web |
| IF-ROLE-09 | 当前用户权限标识集合查询（启用角色权限项并集、仅生效节点、内置超级管理员返回全部生效权限标识；供管理端与业务项目使用） | MOD-ROLE | 管理端 Web、业务项目后端 |
| IF-ROLE-10 | 当前用户数据范围计算（启用角色数据范围并集；任一全部或内置超级管理员为全部；无启用角色为空范围；合并去重；供 MOD-USER 列表查询按数据范围过滤与业务项目使用） | MOD-ROLE | MOD-USER、业务项目后端 |
| IF-ROLE-11 | 数据范围判定（输入数据归属部门与归属用户，按当前用户数据范围返回允许或拒绝；用于按标识写操作（编辑、启停、重置密码、删除、查看完整信息）前置校验，目标用户归属用户为空或判定失败一律拒绝） | MOD-ROLE | MOD-USER、业务项目后端 |
| IF-ROLE-12 | 服务端权限校验（按权限标识默认拒绝；未登录要求登录；无权限拒绝且不返回数据；内置超级管理员放行全部生效权限项；由平台授权拦截器统一调用校验各业务模块受保护操作） | MOD-ROLE | 平台授权拦截器、业务项目后端 |
| IF-ROLE-13 | 当前用户可见菜单与按钮树查询（按权限标识集合过滤生效菜单与按钮，用于管理端导航与按钮显示控制；业务项目后端调用后返回给业务项目前端渲染） | MOD-ROLE | 管理端 Web、业务项目后端 |
| IF-ROLE-14 | 部门被角色自定义数据范围引用校验（内部能力：判断部门是否被任何角色自定义数据范围引用或返回引用角色数） | MOD-ROLE | MOD-DEPT |
| IF-ROLE-15 | 菜单节点删除时清理角色权限分配（内部能力：移除全部角色对该菜单/按钮节点的授权，返回受影响角色数，并在同一事务内将受影响角色（去重）的 role_info.version 加 1） | MOD-ROLE | MOD-MENU |
| IF-ROLE-16 | 角色存在性、启用状态校验与角色摘要批量查询（内部能力：按角色标识集合批量查询未删除角色的角色标识、角色名称、角色编码、启用状态与内置标记；用户分配角色前对重复角色标识去重后校验全部角色存在且启用；不返回已逻辑删除角色） | MOD-ROLE | MOD-USER |
| IF-ROLE-17 | 内置超级管理员角色初始化确保（内部能力：以未删除角色中 `is_builtin=1` 识别内置角色且至多一条；固定属性为角色名称「超级管理员」、角色编码「SUPER_ADMIN」、启用状态、数据范围全部、内置标记 `is_builtin=1`、说明为空；不存在时校验未删除角色未占用该名称/编码后创建，已存在但属性不符、存在多条内置角色或名称/编码被其他未删除角色占用时失败关闭；重复执行不新增或改写；逻辑删除角色不占用名称/编码唯一性） | MOD-ROLE | MOD-USER |
| IF-MENU-01 | 菜单树查询（返回目录、菜单、按钮层级节点；同级按显示顺序升序、相同按创建时间升序；空树返回空结构） | MOD-MENU | 管理端 Web |
| IF-MENU-02 | 新增菜单节点（类型与上级层级校验、按钮不可含子节点、权限标识唯一且菜单/按钮必填、同级名称唯一、显示顺序正整数、记审计） | MOD-MENU | 管理端 Web |
| IF-MENU-03 | 编辑菜单节点（名称、上级、权限标识、显示顺序、状态；类型不可改；不可移动到自身或下级；同级名称唯一；记审计） | MOD-MENU | 管理端 Web |
| IF-MENU-04 | 启用/停用菜单节点（停用使自身及全部下级不生效；重新启用后启用状态下级恢复生效；记审计） | MOD-MENU | 管理端 Web |
| IF-MENU-05 | 删除菜单节点（存在子节点不可删除；同步清理角色授权，受影响角色（去重）的 role_info.version 在同事务各加 1，并记录受影响角色数审计） | MOD-MENU | 管理端 Web |
| IF-MENU-06 | 生效菜单与按钮权限项查询/校验（内部能力：判定节点自身及全部上级启用状态，返回可分配/生效权限项集合） | MOD-MENU | MOD-ROLE |
| IF-DEPT-01 | 部门树查询（层级组织；同级显示顺序升序、相同按创建时间升序；包含名称、上级、显示顺序与备注） | MOD-DEPT | 管理端 Web |
| IF-DEPT-02 | 新增部门（上级存在、同级名称唯一、显示顺序正整数、记审计） | MOD-DEPT | 管理端 Web |
| IF-DEPT-03 | 编辑部门（名称、上级、显示顺序、备注；根部门不可调整上级；同级名称唯一；不可移动到自身或下级；记审计） | MOD-DEPT | 管理端 Web |
| IF-DEPT-04 | 删除部门（根部门、存在下级、存在归属用户、被角色自定义数据范围引用均不可删除；记审计） | MOD-DEPT | 管理端 Web |
| IF-DEPT-05 | 部门存在性、父子层级、子树与名称批量查询（内部能力：供用户/角色校验归属与自定义部门、按部门标识批量查询未删除部门名称，以及本部门及子部门数据范围展开） | MOD-DEPT | MOD-USER、MOD-ROLE |
| IF-DEPT-06 | 根部门初始化确保（内部能力：幂等创建或校验根部门） | MOD-DEPT | MOD-USER |
| IF-CONFIG-01 | 字典类型列表分页查询（按名称、编码、状态筛选；返回编码、名称、状态、备注） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-02 | 字典类型详情查询（返回编码、名称、状态、备注） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-03 | 新增字典类型（编码全局唯一且不可改、名称必填、状态默认启用、记审计） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-04 | 编辑字典类型（编码不可改、名称/状态更新、记变更前后值审计） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-05 | 删除字典类型（存在字典项拒绝、无字典项删除成功并记审计） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-06 | 字典项列表查询（按字典类型查询全部状态字典项并按显示顺序升序） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-07 | 新增字典项（同类型值唯一、标签/值必填、显示顺序正整数、状态默认启用、记审计） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-08 | 编辑字典项（标签、显示顺序、状态等更新；唯一性与正整数校验；记变更前后值审计） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-09 | 删除字典项（记录删除前值审计） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-10 | 按字典类型编码获取启用字典项（权限校验；仅返回启用类型下启用项并按显示顺序升序；停用或不存在类型返回空列表） | MOD-CONFIG | 管理端 Web、业务项目后端 |
| IF-CONFIG-11 | 参数列表分页查询（按名称、编码、状态筛选；返回编码、名称、参数值、状态、备注） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-12 | 参数详情查询（返回编码、名称、参数值、状态、备注） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-13 | 新增参数（编码全局唯一且不可改、名称与参数值必填、状态默认启用、记审计） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-14 | 编辑参数（编码不可改、名称/参数值/备注更新、记变更前后值审计） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-15 | 参数启用/停用（记录前后状态审计；停用后读取不返回值） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-16 | 删除参数（记录删除前值审计；删除后读取返回未找到） | MOD-CONFIG | 管理端 Web |
| IF-CONFIG-17 | 按参数编码读取参数值（权限校验；启用返回参数值，停用返回参数已停用且不返回值，不存在返回未找到） | MOD-CONFIG | 管理端 Web、业务项目后端 |
| IF-AUDIT-01 | 操作审计查询（按时间范围、操作人、模块、操作类型、结果筛选；浅翻页使用 pageNum/pageSize 且偏移量不超过 10000；未传 cursor 且偏移将超过 10000 时返回分页参数错误、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用基于操作时间与主键的 cursor/next_cursor 游标分页；按操作时间倒序；默认脱敏账号；权限校验） | MOD-AUDIT | 管理端 Web |
| IF-AUDIT-02 | 登录日志查询（按账号、操作时间范围、来源地址、结果、事件类型筛选；浅翻页使用 pageNum/pageSize 且偏移量不超过 10000；未传 cursor 且偏移将超过 10000 时返回分页参数错误、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用基于操作时间与主键的 cursor/next_cursor 游标分页；按操作时间倒序；默认脱敏账号；权限校验） | MOD-AUDIT | 管理端 Web |
| IF-AUDIT-03 | 操作审计导出（具备导出权限；筛选时间范围跨度不超过 366 天且 startTime 与 endTime 须同时提供或同时省略；单用户同一时刻进行中的导出最多 1 个、单实例全局同时进行中的导出最多 10 个；单次导出总时长上限 300 秒；通过权限与查询预检后开始流式输出前先在独立 MySQL 事务写入一条导出成功审计记录（开始即留痕），该审计写入最多重试 3 次仍失败不得开始流式输出；按查询条件同步流式导出 CSV，流异常、超时或客户端中断时中止查询、释放数据库连接并追加失败审计（追加失败仅记录 ERROR 日志与 P1 告警，不改变已开始的导出响应）；无权限等预检拒绝仅写一条失败审计且该失败审计写入失败不改变原拒绝响应；文件保留完整操作人账号并包含导出条件） | MOD-AUDIT | 管理端 Web |
| IF-AUDIT-04 | 登录日志导出（具备导出权限；筛选时间范围跨度不超过 366 天且 startTime 与 endTime 须同时提供或同时省略；单用户同一时刻进行中的导出最多 1 个、单实例全局同时进行中的导出最多 10 个；单次导出总时长上限 300 秒；通过权限与查询预检后开始流式输出前先在独立 MySQL 事务写入一条导出成功审计记录（开始即留痕），该审计写入最多重试 3 次仍失败不得开始流式输出；按查询条件同步流式导出 CSV，流异常、超时或客户端中断时中止查询、释放数据库连接并追加失败审计（追加失败仅记录 ERROR 日志与 P1 告警，不改变已开始的导出响应）；无权限等预检拒绝仅写一条失败审计且该失败审计写入失败不改变原拒绝响应；文件保留完整账号并包含导出条件） | MOD-AUDIT | 管理端 Web |
| IF-AUDIT-05 | 查看完整操作人/登录账号（敏感数据查看权限校验；成功与失败均记录操作审计；成功路径先以独立 MySQL 事务写入审计成功后再返回完整操作人/登录账号，独立审计写入最多重试 3 次仍失败按失败关闭处理，不返回敏感数据并返回独立留痕失败错误码） | MOD-AUDIT | 管理端 Web |
| IF-AUDIT-06 | 记录登录日志（内部能力：登录成功、登录失败、退出登录、强制下线；包含账号、事件类型、操作时间、来源地址、结果、失败原因与强制下线操作人） | MOD-AUDIT | MOD-AUTH |
| IF-AUDIT-07 | 记录操作审计（内部能力：管理写操作成功与失败、修改本人密码含强制改密、查看用户完整信息与完整审计账号成功和失败、审计导出成功与失败；①管理写成功随业务本地事务提交，业务失败回滚后由独立事务写入失败审计并最多重试 3 次，仍失败记录 ERROR 日志并触发 P1 告警；②敏感读取成功审计（查看完整信息/完整账号）与导出开始即留痕在独立 MySQL 事务写入并最多重试 3 次，仍失败按失败关闭处理：不返回敏感数据、不开始流式输出并返回对应独立留痕失败/导出失败错误语义（具体 HTTP 状态与错误码由 API 文档登记），记录 ERROR 日志并触发 P1 告警；③拒绝类请求的失败审计写入失败不改变原 4xx/429 响应且不返回敏感数据、流异常/超时/客户端中断后追加的导出失败审计写入失败不再改变已开始的流式导出响应，两类失败均仅记录 ERROR 日志与 P1 告警；不记录密码、密码散列、验证码、令牌等敏感值） | MOD-AUDIT | MOD-AUTH、MOD-USER、MOD-ROLE、MOD-MENU、MOD-DEPT、MOD-CONFIG、MOD-AUDIT |

## 8. 非功能方案

### 8.1 性能与容量

以下指标来自各 MOD 第 9 节与 PRD-100 第 8 节；未被上游单独量化的管理类查询与写操作按默认目标 P95 响应时间≤3 秒、失败率<1%（首版容量基线内、50 并发用户）验证；导出采用流式响应，首个数据块返回时间≤3 秒且不因全量记录一次性加载导致内存溢出。

| 场景与规模 | 指标要求 | 实现方式 | 验证方式 |
| --- | --- | --- | --- |
| 登录校验：50 并发持续 1 分钟 | 平均响应时间≤3 秒，失败率<1%（MOD-AUTH 第 9 节） | Redis 滑动窗口与验证码原子操作；BCrypt 成本参数在可接受范围；MySQL 索引查询用户状态与凭证；登录日志事务短小；连接池与线程池按 50 并发配置 | 按 TP 性能用例在 50 并发下压测登录接口并记录平均耗时与失败率 |
| 用户列表：1,000 条用户、50 并发、每页 20 条 | 95% 请求≤3 秒，失败率<1%（MOD-USER 第 9 节） | 数据库设计为账号/姓名/部门/状态筛选与分页排序建立匹配索引；数据范围过滤以集合条件查询；分页参数 pageNum/pageSize；避免 N+1 查询 | 50 并发压测分页查询并采集 P95 与失败率；检查执行计划 |
| 权限集合与数据范围：1,000 权限项、50 并发 | 平均响应时间≤2 秒，失败率<1%（MOD-ROLE 第 9 节） | 每请求实时查询数据库并按角色/菜单/部门批量加载与内存合并；角色权限项与菜单生效状态查询走索引；禁止逐节点循环查询 | 50 并发压测权限集合查询与数据范围计算；校验结果可重复一致 |
| 菜单树查询：1,000 节点、50 并发 | 平均响应时间≤2 秒，失败率<1%（MOD-MENU 第 9 节） | 一次加载符合条件节点后内存构树并按显示顺序、创建时间排序；避免递归逐层查询 | 50 并发压测菜单树接口并记录平均耗时与失败率 |
| 部门树查询：1,000 节点、50 并发 | 平均响应时间≤2 秒，失败率<1%（MOD-DEPT 第 9 节） | 部门节点批量加载与内存构树排序；子树展开使用预计算或批量查询避免逐层递归 | 50 并发压测部门树接口并记录平均耗时与失败率 |
| 字典/参数列表与按编码读取：1,000 条、50 并发 | 平均响应时间≤2 秒，失败率<1%（MOD-CONFIG 第 9 节） | 按编码/类型编码唯一索引查询；列表分页；读取直接查库保证状态变更即时反映；参数与字典状态变更不依赖缓存失效 | 50 并发压测列表与按编码读取并记录平均耗时与失败率 |
| 审计查询：在线窗口峰值约 2,150 万条日志（6 个完整月加当月最长约 215 天，按每日 10 万条上限；1,800 万条/180 天为常规基线）、50 并发按时间范围查询 | 平均响应时间≤3 秒，失败率<1%（MOD-AUDIT 第 9 节）；10 万条规模作为回归基线 | 审计表按操作时间月度分区，查询带时间范围裁剪分区（未指定时间范围默认全部在线分区）；按操作人/模块/操作类型/结果/事件类型筛选建立匹配索引；按操作时间倒序、主键兜底唯一排序；浅翻页 pageNum/pageSize 且偏移量≤10000；偏移将超过 10000 时拒绝并返回分页参数错误、服务端不自动切换游标，深翻页须从浅页响应读取 nextCursor 作为 cursor 配合 pageSize 使用操作时间+主键复合游标；覆盖索引按数据库设计细化（见 ADR-0009） | 50 并发压测在线窗口峰值约 2,150 万条容量下时间范围与条件组合查询、跨月分区裁剪与深翻页（nextCursor 游标分页）并记录平均耗时与失败率；验证未传 cursor 且偏移 >10000 被拒绝且不自动切换；检查执行计划与分区裁剪；1,800 万条/180 天与 10 万条作为回归基线 |
| 审计导出与容量 | 每日新增日志≤10 万条、180 天≤1,800 万条、在线窗口峰值约 2,150 万条；导出首块≤3 秒；单次导出时间跨度≤366 天；单用户同一时刻进行中的导出≤1 个、单实例全局≤10 个；单次导出总时长≤300 秒 | 同步流式 CSV 边查边写响应，不将全量记录载入内存；月度分区 + 超过 180 天运维每月 1 日归档清理；导出查询复用查询索引；导出前校验时间跨度≤366 天且 startTime/endTime 同时提供或同时省略（越界或仅单边提供拒绝），校验用户/实例并发上限（超限拒绝），设置 300 秒总超时并在超时或客户端中断时中止查询、关闭游标与连接、立即归还连接池并追加失败审计 | 以在线窗口峰值约 2,150 万条数据抽样执行导出验证首块时间与内存占用；验证 366 天跨度/单边时间参数拒绝、并发上限拒绝、300 秒超时与客户端中断时连接归还及追加失败审计；监控分区与数据量 |
| 默认管理查询与写操作 | P95≤3 秒、失败率<1%（50 并发、首版容量内） | 分页、批量查询、唯一索引校验、乐观锁 version 控制并发修改、事务只包含数据库操作 | 交付前按 TP 性能用例验证并留存记录 |

### 8.2 安全方案与威胁建模

保护资产：用户凭证与 BCrypt 散列、不透明会话令牌及摘要、图形验证码、权限标识与角色数据范围配置、个人姓名与登录账号、安全策略配置、审计与登录日志、系统配置与初始超级管理员身份。

信任边界与入口：
- 用户浏览器/业务项目到 `riccon-rbac-server` 的 HTTPS 入口：登录、验证码、所有管理与查询接口、业务项目接入接口；身份只来自认证上下文，禁止信任请求参数中的用户标识（《安全开发规范》2.2、2.3）。
- `riccon-rbac-server` 到 MySQL/Redis 的内网边界：应用账号按最小权限访问数据库；Redis 仅内网可达；数据库/Redis 凭据来自受控环境变量，不写入仓库与文档（《安全开发规范》4.1、4.3）。
- 部署初始化入口：初始化任务只在部署环境受控执行，不暴露匿名初始化接口；初始超级管理员初始密码由部署密钥注入，满足密码策略、首次登录强制改密且禁止写入日志与文档。
- 运维与备份边界：备份、审计清理使用独立账号与受控流程，日志与备份访问按最小权限管理。
- 业务项目边界：业务项目后端位于底座信任边界内但属于不同安全域，其用户令牌不与服务身份（后续版本）互换；业务项目前端不在底座信任边界内；首版服务身份缺失偏离与补偿见 ADR-0008。

| 威胁类别 | 具体威胁 | 缓解措施 | 落点模块 |
| --- | --- | --- | --- |
| 身份伪造 | 撞库、暴力破解、会话令牌窃取或伪造、固定会话、越权冒用他人标识 | BCrypt 不可逆存储；图形验证码始终校验且一次性；账号与来源地址双维度 1 分钟频率限制；连续密码失败 5 次锁定 15 分钟且锁定期不延长；高熵随机不透明令牌仅存摘要、HTTPS 传输、仅 Authorization 请求头；会话空闲与绝对有效期、退出/强制下线/停用/删除/重置密码即时失效；身份仅取自认证上下文；账号不存在与密码错误统一提示账号或密码错误且不区分两者，账号已停用提示账号已停用，锁定期内提示账号已锁定并给出剩余分钟数（BR-AUTH-01-01、AC-AUTH-01-07、AC-AUTH-01-09、AC-AUTH-01-10）；停用与锁定提示泄露账号存在性为上游既定口径的残余风险，按上游口径接受，补偿为不返回其他账户信息、锁定期不延长、失败计数与锁定均写登录日志 | MOD-AUTH、平台认证过滤器 |
| 数据篡改 | 修改角色权限、数据范围、菜单状态后权限未及时失效；篡改审计日志；越权修改他人数据；并发修改覆盖 | 每请求实时查询数据库当前授权状态，禁止授权缓存；所有按标识操作校验数据归属与数据范围；写接口幂等键与乐观锁 version 防重复/并发覆盖；业务写操作成功与审计同事务提交；审计表仅 INSERT/SELECT、应用账号无 UPDATE/DELETE 权限且不提供修改删除接口；审计失败路径重试与告警 | MOD-ROLE、MOD-AUTH、各业务模块、MOD-AUDIT、平台支撑层 |
| 信息泄露 | 密码或验证码进入日志/响应/审计/导出；姓名与账号明文展示；敏感错误信息泄露内部细节；跨模块越权读表 | 密码仅 BCrypt 散列且不返回任何密码字段；日志与审计仅记录操作事实、结果与失败原因，不记录密码明文/密文/哈希与验证码；界面默认按规则脱敏，完整信息查看需单独权限并审计，审计查询默认脱敏，导出保留完整账号但需导出权限并审计；错误响应不含 SQL/堆栈/内部路径；跨模块禁止直接表访问并由 ArchUnit 校验；日志使用 trace_id 关联但输出过滤敏感字段 | MOD-AUTH、MOD-USER、MOD-AUDIT、平台支撑层 |
| 拒绝服务 | 登录接口被高频请求压垮；验证码生成接口被刷；大导出拖垮内存；慢查询或连接耗尽；Redis 故障导致登录不可用 | 账号/IP 双维度登录频率限制拒绝超限请求并记日志；验证码生成按来源地址限流（默认 30 次/分钟）并限制单实例生成并发上限（默认 20），超限不生成图片；列表分页最大 pageSize 限制；导出流式输出并复用索引，导出前校验 366 天跨度与单用户 1 个/单实例 10 个并发上限，设置 300 秒总超时并在超时或客户端中断时中止查询、关闭游标并释放数据库连接、追加失败审计；数据库连接池与查询超时、慢查询监控；Redis 故障时登录/验证码链路失败关闭并告警，不降级绕过校验；来源地址按 §4.4 可信代理规则取值；单实例与数据库容量基线经压测验证；输入长度与必填校验 | MOD-AUTH、MOD-AUDIT、平台支撑层 |
| 权限提升 | 普通用户访问管理接口、修改角色权限或查看他人敏感信息；前端隐藏按钮被绕过；初始超级管理员或内置角色被删除/停用/改权 | 每个受保护操作服务端校验权限标识，默认拒绝；内置超级管理员角色放行全部生效权限项；初始超级管理员与内置角色保护规则（不可停用/删除/编辑/改权）；数据范围过滤用户查询与写操作；完整信息查看与审计导出单独权限；前端按钮隐藏仅作体验控制，服务端始终复核；未授权与失败请求返回无权限且不返回目标数据并记审计 | MOD-ROLE、MOD-USER、MOD-MENU、MOD-DEPT、MOD-CONFIG、MOD-AUDIT |

补充安全控制：
- 管理后台边界：管理后台使用独立部署入口并仅允许企业内网访问，全部写操作记录操作审计（内容见 ADR-0006）；管理端与业务项目共用底座 UserAccount/auth_credential 账号体系，通过角色、权限标识与数据范围隔离管理操作与业务访问。该共用账号体系对《安全开发规范》2.4“独立账号体系”条款的偏离，以及多因素认证缺失偏离，均按规范要求在 ADR-0004 记录原因、影响、补偿控制与复审条件。
- 传输与会话：HTTPS 加密传输；令牌仅存于管理端内存，不写入 localStorage/sessionStorage；会话令牌高熵随机、数据库与 Redis 仅存 SHA-256 摘要；服务端配置安全响应头，前端输出编码防止 XSS，SQL 全部参数化防止注入（由 Java/前端编码规范与测试用例覆盖）。
- 数据保护与合规：仅采集账号、姓名、归属部门、角色、状态等必需信息，不采集手机号、证件号、银行卡号；密码只存 BCrypt 散列，会话令牌与验证码只存摘要；密码与验证码不落日志和导出；审计与登录日志保留不少于 180 天并禁止修改删除；用户删除时立即清除个人信息；个人信息不出境、不向第三方提供（无外部依赖）。
- 依赖与凭据：依赖版本锁定，构建执行依赖漏洞扫描；仅引入 MIT/Apache-2.0/BSD 等宽松许可证依赖；凭据经受控环境变量或密钥管理注入，至少每 180 天轮换，支持新旧凭据并存；流水线与文档凭据扫描禁止明文凭据入库。
- 管理后台安全偏离记录（按《安全开发规范》2.4 与 Q-REQ-02）：首版同时记录两项偏离于 ADR-0004：其一为不启用多因素认证，其二为管理端与业务项目共用同一 UserAccount/auth_credential 账号体系而非独立账号体系。原因包括需求采用单一用户与角色权限模型且业务项目复用底座登录；影响为管理权限依赖 RBAC 权限项、最小角色授权与内网部署隔离；补偿控制包括管理写操作默认拒绝与权限校验、初始管理员与内置角色保护、图形验证码始终校验、账号/IP 频率限制、登录失败锁定、密码复杂度与有效期、会话空闲/绝对有效期、强制下线、HTTPS 与内网部署、180 天审计留痕及敏感信息脱敏。两项偏离及补偿控制在安全测试用例与验收中逐项验证，并在对外网暴露管理后台或下一版本复审。
- 业务项目接入身份偏离记录（按《接口设计规范》5.1）：首版业务项目后端调用底座仅携带用户令牌，不引入服务身份、接入方登记与接口白名单；详见 ADR-0008；补偿为仅企业内网开放、来源地址白名单、令牌仅经 HTTPS 请求头与前端内存/后端请求上下文持有（不写浏览器持久存储、不入 URL/日志）、接入规范维护接入方清单与可调用范围、来源地址与用户标识写入访问/审计日志、异常调用与越权尝试告警；下一版本评估补齐服务身份与接口白名单。

### 8.3 可用性、可靠性与可观测性

- 可用性：首版单实例部署，可用性目标 99.5%（计划维护窗口除外），RPO≤24 小时、RTO≤4 小时；MySQL 每日全量备份 + binlog 归档，发布前执行备份并验证恢复步骤；Redis 故障时认证相关链路失败关闭并告警（不做请求级自动回源放行），Redis 恢复后：若持久化数据仍在，则按剩余 TTL 保留活跃会话索引并仅补建缺失的有效会话索引，验证码与频率计数按剩余 TTL 生效；若数据丢失，则由受控启动自检任务按 auth_session 重建活跃会话索引，仅重建未过期、未失效且最后活动时间 + 空闲有效期 - 60 秒节流余量 > 当前时间的记录（保守剔除空闲过期记录），验证码需重新获取、频率窗口重新计数；应用无状态化以便后续多实例扩展（需新 ADR）。
- 一致性：业务写操作使用本地事务；管理写成功与审计同事务；失败审计独立事务并重试告警；会话失效以 MySQL auth_session 提交为准并在提交后清理 Redis 活跃索引，失败重试/告警/待补偿，IF-AUTH-09 命中后复核 auth_session 状态；权限与数据范围实时求值保证强一致读取；写接口幂等键按接口维度全局共享（interface_code + idempotency_key），请求指纹以认证用户标识与业务字段白名单共同计算服务端受控密钥 HMAC-SHA-256（认证用户标识仅进入摘要、不单独落列/不保存明文；密码、验证码、令牌、密钥始终排除，loginAccount、realName 仅以摘要参与异参判定，密钥配置与轮换约束见 §6.1），同一接口同键跨用户复用必异指纹并按 409/100006 冲突拒绝且不重放他人响应，同一用户同键同参重放首次响应，同键异参返回冲突，并发冲突返回冲突；user_account.version 为用户模块对外乐观锁版本（编辑/启停/删除/重置密码等成功写操作递增 1），重置密码同一事务递增 user_account.version 与 auth_credential.version 并返回新 user_account.version；菜单删除清理角色授权同事务递增受影响角色 role_info.version；可变主数据使用乐观锁 version 防并发覆盖；所有时间 UTC+8 并带时区偏移。
- 可观测性（《运维与可观测性规范》第 1 至 5 章）：
  - 日志：统一日志组件与统一格式，包含时间、级别、服务名、实例标识、trace_id、脱敏用户标识；首版为单租户，不设租户标识字段（固定单租户，若后续支持多租户按新 ADR 补齐）；链路追踪标识在日志中命名为 trace_id，与 API 响应包络 traceId 及请求/响应头 X-Trace-Id 指向同一标识；生产默认 INFO；记录请求进入/结束与耗时结果、业务状态变更、异常；禁止打印密码、令牌、验证码、未脱敏敏感信息与超 4KB 报文；应用日志在线保留不少于 30 天、归档不少于 180 天，访问最小权限可审计。
  - 指标：Actuator 暴露健康检查与指标；Prometheus 采集请求量、错误率、P50/P95/P99 耗时、JVM/CPU/内存、连接池、慢查询数、Redis 命中与错误率等；指标命名按服务名_指标名_单位，标签仅使用有限维度；核心业务指标包括登录成功/失败次数、锁定次数、强制下线次数、权限拒绝次数、审计写入失败次数。
  - 链路追踪：OpenTelemetry 生成与传播 trace_id，入口生成并贯穿日志、错误响应与下游调用；错误与超阈值请求全量保留；日志使用 trace_id，响应包络使用 traceId 字段并与响应头 X-Trace-Id 关联同一标识。
  - 健康检查与告警：Actuator 健康检查覆盖应用、MySQL、Redis；告警分 P1 至 P4 并写明阈值依据与值班手册链接，核心告警包括服务不可用、核心接口错误率超过日常水平 2 倍持续 5 分钟、登录失败率异常升高、审计写入失败、MySQL/Redis 连接异常、磁盘与分区容量接近阈值；告警内容包含级别、影响范围、触发时间与当前值、值班手册链接；连续 7 天无人处理需调整，月度评审。
- 交付前验证：安全测试覆盖未登录、无权限、使用他人标识三类越权、注入类、敏感信息不出现在响应/日志/错误信息中、并发与幂等；性能按 8.1 压测；故障演练覆盖 Redis 不可用失败关闭、MySQL 备份恢复流程、独立审计留痕写入重试 3 次仍失败时失败关闭（不返回敏感数据/不开始流式导出并记录 ERROR 与 P1）、导出 366 天/单边时间参数与并发上限拒绝、300 秒超时及客户端中断时游标/连接归还与追加失败审计；未执行项须在交付说明标注为未验证。

## 9. 对既有功能的影响

本项目为全新绿地系统（Q-SCOPE-01、PRD-100 第 10 节），无既有系统、账号、权限、组织数据或已发布版本需要兼容：

- 既有功能：无既有业务功能受影响；所有 7 个模块与平台支撑层均为新增。
- 既有数据：无存量数据迁移或兼容；仅初始化根部门、内置超级管理员角色与初始超级管理员账号；审计日志等新增数据从首版启用。
- 已发布接口：无已发布接口，不存在破坏性变更；首版接口统一以新增接口发布，后续新增版本按接口兼容性规则处理。
- 配置：无既有配置依赖；新增部署配置（数据库/Redis 连接、TLS、初始管理员受控密钥、时区、日志级别；安全策略未配置时由 MOD-AUTH 按默认值生效，首次保存后写入 auth_security_policy）；凭据通过受控环境变量注入。
- 下游调用方：无既有下游调用方；交付其它项目接入规范与初始化说明（FR-ROLE-02-06），接入方按接口契约与认证方式新接入，不要求改造既有系统数据。

## 10. 风险与依赖

### 10.1 风险登记

| 风险描述 | 概率/影响 | 缓解措施 | 验证方式 |
| --- | --- | --- | --- |
| 单实例部署无高可用，实例故障导致底座不可用 | 中/高 | 明确 99.5% 可用性目标与维护窗口；发布前备份、故障后按 RTO≤4 小时恢复；会话状态可从 MySQL auth_session 重建；后续多实例扩展按新 ADR 评估 | 发布前备份恢复演练记录；故障切换/重启后会话与登录验证 |
| Redis 不可用导致登录、验证码、频率限制失败关闭 | 中/高 | 失败关闭不降级放行（不做请求级自动回源放行）；Redis 健康检查与 P1 告警；Redis 恢复后：持久化数据仍在时按剩余 TTL 保留活跃索引并仅补建缺失有效会话索引，验证码与频率计数按剩余 TTL 生效；数据丢失时由受控启动自检任务按 auth_session 重建活跃会话索引（仅重建未过期、未失效且最后活动时间 + 空闲有效期 - 60 秒节流余量 > 当前时间的记录，保守剔除空闲过期记录），验证码与频率计数重新计数；运维手册定义恢复步骤 | 注入 Redis 不可用场景验证认证入口被拒绝与告警触发；注入重启/数据丢失验证按 auth_session 重建、-60 秒余量判定与空闲过期不重建 |
| 会话失效后 Redis 删除失败导致旧会话索引残留 | 低/高 | 按 ADR-0003 §3：MySQL auth_session 状态与审计先提交为准；提交后删除 Redis 活跃索引，失败进入 3 次指数退避重试（窗口≤10 秒），仍失败记录 ERROR 并触发 P1 告警及待补偿标记由运维补偿；IF-AUTH-09 命中后复核 auth_session 状态使失效生效窗口为 0；Redis 不可用失败关闭 | 注入 Redis 删除失败验证原令牌被拒绝、产生 1 条 ERROR 与 1 条 P1 告警；AC-AUTH-01-15、AC-AUTH-01-17 回归 |
| 审计与登录日志在线窗口峰值约 2,150 万行（180 天约 1,800 万行）导致查询慢或存储膨胀 | 中/高 | 按 ADR-0009 月度范围分区（在线 6 个完整月+当月+最多 3 个月缓冲分区，在线分区总数≤10，每月 1 日先归档清理再补充缓冲分区）+ 时间范围查询裁剪（未指定时间范围默认全部在线分区）；索引按查询条件由数据库设计细化；满 180 天在线保留、超 180 天且整月超期后由运维每月 1 日归档清理分区；审计查询支持 cursor/next_cursor 游标深翻页；按在线窗口峰值约 2,150 万条、50 并发与跨月分区/深翻页压测，1,800 万条/180 天与 10 万条作为回归基线 | 容量估算与 ADR-0009 分区方案评审；执行计划与分区裁剪检查；50 并发 2,150 万条压测与游标分页验证 |
| 权限实时查库在并发下超过 2 秒目标 | 中/中 | 批量查询与索引优化；禁止逐节点循环查询；缓存仅用于会话/验证码/频率限制，不缓存授权结果；性能压测调优 | 1,000 权限项 50 并发压测平均≤2 秒且失败率<1%；AC-ROLE-02-05、AC-ROLE-02-06、AC-MENU-01-07、AC-MENU-01-08 回归 |
| 首版不启用多因素认证导致管理员账号风险 | 中/高 | 按 ADR-0004 记录偏离；图形验证码、频率限制、失败锁定、密码复杂度与有效期、会话有效期、强制下线、审计与内网部署补偿；复审条件为对外暴露或下一版本 | 安全测试覆盖密码策略、频率限制、锁定、会话失效与敏感信息保护；偏离经独立 Critic 评审 |
| 技术栈版本组合（Spring Boot 4.2.1、Spring Security 7.2.1、MyBatis-Plus 3.5.19、Testcontainers 2.0.5 等）兼容性风险 | 中/中 | 锁定版本与 BOM；首个集成任务验证编译、启动、Flyway、Redis、MySQL、Security 过滤器与 springdoc 可用性；验证 Spring Authorization Server 默认 OAuth2/OIDC 端点全部关闭；依赖漏洞扫描；不兼容时按依赖评审与 ADR 记录替换 | 构建与集成测试通过；依赖扫描无严重/高危未处理项；启动冒烟与端点关闭安全测试记录 |
| 审计写入失败导致失败操作留痕缺失 | 低/高 | 失败审计独立事务写入并重试，重试仍失败记录 ERROR 与 P1 告警；成功路径审计失败随业务回滚；无业务事务的独立留痕重试 3 次仍失败按失败关闭处理（不返回敏感数据、不开始流式导出）并记录 ERROR 与 P1 告警；应用账号无审计修改删除权限 | 故障注入测试审计写入失败时业务回滚或独立留痕失败关闭/告警产生；AC-AUDIT-01-04 至 AC-AUDIT-01-08 回归 |
| 业务项目接入缺少服务身份与接口白名单（偏离《接口设计规范》5.1） | 中/高 | 按 ADR-0008 记录偏离与补偿：接入接口仅企业内网开放并维护来源地址白名单；用户令牌仅 HTTPS 请求头与前端内存/后端请求上下文持有，不写浏览器持久存储、不入 URL 与日志；接入规范维护接入方清单与可调用接口范围；来源地址与用户标识写入访问/审计日志，异常调用与越权尝试告警；下一版本补齐服务身份与接口白名单 | 接入规范评审；内网未登记来源、无效令牌、越权与异常调用告警测试 |
| 业务项目接入时令牌泄露或绕过底座校验 | 中/高 | 令牌仅通过 Authorization 请求头与 HTTPS 传输，不放入 URL 与浏览器持久存储；业务项目后端必须调用底座校验接口，禁止信任前端传入的用户标识；来源地址白名单与接入规范明确安全边界；首版无服务身份按 ADR-0008 登记 | 接入规范评审；越权与伪造用户标识测试用例 |
| 验证码生成接口被高频刷取导致资源耗尽或 Redis 压力 | 中/中 | 按来源地址限流（默认 30 次/分钟）并限制单实例生成并发上限（默认 20）；超限拒绝且不生成图片；Redis 计数不可用时失败关闭；监控调用量与资源使用并告警 | 压测验证限流与并发上限拒绝结果；CPU/内存/Redis 监控核对 |
| 账号维度 10 次/分钟限流被用于针对已知账号的拒绝服务 | 中/中 | 限流仅拒绝不延长锁定；窗口 1 分钟自动恢复；限流拒绝不增加连续登录失败计数；按来源地址与同一账号持续限流触发 P2 告警并保留登录失败日志供运维处置 | 限流与告警演练；日志核对 AC-AUTH-01-19、AC-AUTH-01-20 |
| 审计清理或个人信息删除依赖运维执行不到位 | 中/中 | 运维手册与隐私运维说明定义按 ADR-0009 归档清理步骤、归档存储位置与查询恢复流程及审计保留核对；应用惰性清理会话；用户删除由业务事务强制清除 PII 与凭证；监控表容量、分区数量与最老日志时间 | 运维演练记录；删除用户验证个人信息不可查且审计保留；月分区容量告警 |

### 10.2 依赖声明

| 依赖对象 | 提供方 | 约定时间 | 不满足时的处理方案 |
| --- | --- | --- | --- |
| MySQL 8.x 实例与账号 | 部署环境/运维 | G3 前提供开发测试实例；发布前提供生产实例与备份策略 | 未提供则阻塞数据库设计与实现验证；数据库不可用时服务启动健康检查失败并拒绝接流 |
| Redis 实例与账号 | 部署环境/运维 | G3 前提供开发测试实例；发布前提供生产实例与持久化配置（RDB + AOF everysec） | 未提供则阻塞登录/会话实现验证；运行期 Redis 不可用时认证相关入口失败关闭并告警；恢复后：持久化数据仍在时按剩余 TTL 保留活跃索引并仅补建缺失有效会话索引，数据丢失时由启动自检任务按 auth_session 重建满足 `最后活动时间 + 空闲有效期 - 60 秒节流余量 > 当前时间` 的活跃索引 |
| HTTPS 证书与内网域名 | 部署环境/运维 | G7 发布前 | 未就绪则不得对外发布；以本地测试证书完成开发验证并标注未验证项 |
| 初始超级管理员初始密码等部署密钥 | 项目负责人/运维通过受控密钥注入 | 发布前初始化阶段 | 仅在 user_init_marker 不存在时强制校验并阻断启动：未配置时初始化失败并阻断启动，不生成默认弱口令、不打印明文；已初始化后再次启动缺失该密钥仅记录告警、不阻断启动 |
| 技术栈依赖包与 Maven/pnpm 仓库访问 | 开发环境/CI | G3 前可用 | 不可用时阻塞构建；已锁定版本文件提交仓库，必要时使用内部制品库镜像 |
| 其它项目接入规范与初始化说明 | 本项目后续文档任务交付 | G3 前完成文档交付 | 未完成时 FR-ROLE-02-06 与 AC-ROLE-02-18 不通过，不得发布；文档需含接入方清单、来源地址白名单、可调用接口范围与 CORS 来源白名单 |
| 隐私与运维说明（个人信息清除范围清单、审计归档与恢复、Redis 恢复与会话清理步骤） | 本项目后续文档/运维任务交付 | G3 前完成文档，发布前完成演练 | 未完成时隐私/运维验收阻塞，不得发布 |
| API/数据库/UIUX 设计文档、测试用例文档与发布演练 | 本项目后续技能/测试/运维任务 | 按 G2/G3/G7 阶段完成 | 未完成时对应阶段门禁不放行；本 TD §13 工作量估算不含这些产出 |
| 第三方身份服务、短信、邮件 | 无（不依赖） | 不适用 | 不适用：首版明确不接入（PRD-100 第 10 节） |

## 11. 架构决策记录

以下决策均已通过独立 ADR 记录，状态均为已采纳（决策日期 2026-12-30）：

- ADR-0001 模块化单体与部署边界决策：单后端部署单元承载 7 个业务模块与平台支撑层，MySQL + Redis，单实例首版与数据主权边界；详见 `docs/design/rbac/rbac-adr-0001-modular-monolith.md`。
- ADR-0002 技术栈与依赖基线决策：记录用户确认的 Java 21、Spring Boot 4.2.1、Spring Security 7.2.1 + Authorization Server 7.2.1（仅用于令牌生成并关闭默认端点）、MyBatis-Plus、Flyway、Redis、JDK 内置验证码渲染、Vue 3 + Element Plus 等技术栈与版本基线；详见 `docs/design/rbac/rbac-adr-0002-tech-stack.md`。
- ADR-0003 会话令牌与安全状态存储决策：不透明令牌摘要、Redis 活跃会话索引/验证码/频率限制与 MySQL 持久凭证锁定/会话记录的组合、会话失效协议、失败关闭与受控重建状态机、最后活动时间节流写回与验证码生成限流；详见 `docs/design/rbac/rbac-adr-0003-session-state-store.md`。
- ADR-0004 密码散列与管理后台安全偏离决策：BCrypt 自适应加盐散列，以及首版不启用多因素认证、管理端与业务项目共用账号体系两项《安全开发规范》2.4 偏离的原因、影响、补偿控制与复审条件；详见 `docs/design/rbac/rbac-adr-0004-password-hashing-mfa.md`。
- ADR-0005 权限与数据范围实时求值决策：每请求实时查询数据库计算授权与数据范围，不缓存授权结果，保障变更即时生效；详见 `docs/design/rbac/rbac-adr-0005-permission-live-evaluation.md`。
- ADR-0006 审计一致性与日志导出决策：成功同事务、失败独立事务、同步流式 CSV 导出（开始即留痕、中断追加失败审计）、日志只追加与不可修改删除、浅翻页≤10000 且深翻页须从浅页 nextCursor 读取 cursor（未传 cursor 且偏移>10000 返回分页参数错误、不自动切换）与压测口径；详见 `docs/design/rbac/rbac-adr-0006-audit-consistency-revised-v2.md`（ADR-0006 v1.4）。
- ADR-0007 数据删除与保留策略决策：业务主数据逻辑删除与 delete_token，用户删除立即清除个人信息与凭证，审计日志保留不少于 180 天与归档；详见 `docs/design/rbac/rbac-adr-0007-deletion-retention.md`。
- ADR-0008 业务项目接入身份与授权边界决策：首版仅使用用户令牌接入、不引入服务身份与接口白名单，按《接口设计规范》5.1 记录偏离、补偿控制、跨域白名单与后续补齐条件；详见 `docs/design/rbac/rbac-adr-0008-integration-identity.md`。
- ADR-0009 审计日志分区与归档方案决策：按操作时间月度范围分区、分片四要素、在线分区数量与预留、归档频率/存储地点/查询恢复方式、雪花主键与游标深翻页（浅翻页≤10000；未传 cursor 且偏移>10000 返回分页参数错误、不自动切换）；详见 `docs/design/rbac/rbac-adr-0009-audit-partition-archive-revised.md`（ADR-0009 v1.4）。

## 12. 发布方案

- 发布顺序：发布前完成配置快照备份与 MySQL 全量备份及恢复校验 → 启动 MySQL → 发布流水线在应用启动前执行 Flyway 版本化迁移并核对 17 张表清单、分区与权限初始化（应用启动只校验迁移版本、不自动迁移）→ 启动 Redis → 部署 `riccon-rbac-server`（启动执行 IF-USER-09 幂等初始化，校验根部门、内置超级管理员角色、初始超级管理员账号与凭证；安全策略未配置时按默认值生效）→ 部署管理端 Web SPA（与后端同版本）→ 执行发布后冒烟检查（初始化数据校验、验证码与登录、强制改密、角色与权限校验、审计写入、关键查询）。部署失败即中止后续步骤。
- 灰度与特性开关：首版为全新系统，无存量用户与流量，按 PRD-100 第 2、9 节不实施灰度与特性开关；采用维护窗口一次性全量发布，发布前备份并在发布后执行冒烟验证。
- 配置变更：部署前准备并核对受控环境变量/密钥（MySQL 与 Redis 连接、HTTPS 证书路径、初始超级管理员登录名与初始密码的受控注入、时区 UTC+8、日志级别 INFO、服务端口与线程池/连接池参数、可信代理地址列表与跳数），并对发布前配置、环境变量、密钥版本与证书做受控快照以便回滚恢复；初始管理员初始密码不得写入仓库、文档与日志；安全策略未配置时由 MOD-AUTH 按默认值生效，首次经管理端 IF-AUTH-07 修改时写入 auth_security_policy 并审计。
- 数据库变更执行：使用 Flyway 版本化迁移脚本，由发布流水线在应用启动前统一执行，发布前在测试环境演练；应用启动只校验迁移版本不自动迁移；首版为全新基线，迁移失败即停止发布；迁移完成后核对 17 张表清单、分区与权限初始化（应用账号对审计表仅 INSERT/SELECT，运维归档账号独立）；发布前执行全量备份与 binlog 归档，保留恢复步骤。
- 回滚方案与触发条件：首版无上一稳定版本；发布失败时停止发布与流量接入，按发布前配置快照恢复环境变量、密钥版本（含初始管理员密钥与数据库/Redis 凭据引用）、HTTPS 证书与线程池/连接池配置并逐项核对生效值，按发布前备份恢复数据库并清理已初始化数据，若存在上一构建版本则重新部署上一构建版本，随后重新执行初始化校验与验收冒烟；本项目无特性开关，回滚不涉及开关恢复。触发条件至少包括：核心接口错误率超过日常水平 2 倍且持续 5 分钟；登录/权限校验/审计等核心流程无法完成；出现数据错误或初始化数据异常；满足任一条件即由发布决策人确认回滚并在 30 分钟内完成，回滚记录写入发布记录并验证服务恢复与配置一致；因首版无旧版本，回滚到备份即视为恢复至发布前状态，恢复后需重新评审再发布。

## 13. 工作量估算

本节为工作量估算（非任务拆解，不含 TASK 编号与执行顺序）；估算依据为 10 个特性、57 条 FR、78 个接口项与 17 张表范围，单人加 Agent 推进、无硬性截止日期（Q-CONSTRAINT-01），估算结果为未验证估算值，实施后按实际交付校正。本估算不含 §2 明确由其它技能产出的数据库/API/UIUX 设计文档、测试用例文档，以及隐私与运维说明、运维手册与发布演练；这些产出按 §10.2 依赖另行估算（约 6 至 10 人日，实际以对应阶段估算为准）：

| 工作范围 | 估算（人日） | 依据 |
| --- | --- | --- |
| 平台支撑层与后端工程基座（分层结构、统一响应/异常/认证过滤/幂等、Flyway、可观测性、架构测试） | 4 至 5 | 技术栈与架构约束、平台横切能力 |
| MOD-AUTH 认证与会话（含安全策略、密码管理、会话与验证码、频率限制） | 7 至 9 | 2 个特性、12 条 FR、13 个接口项、会话/验证码/锁定链路 |
| MOD-USER 用户管理（含脱敏、完整信息查看、初始化） | 4 至 5 | 1 个特性、8 条 FR、12 个接口项 |
| MOD-ROLE 角色与授权（权限校验、数据范围实时求值、菜单按钮显示控制、接入规范文档） | 6 至 8 | 2 个特性、12 条 FR、17 个接口项、复杂并集计算 |
| MOD-MENU、MOD-DEPT、MOD-CONFIG 基础数据维护 | 6 至 8 | 4 个特性、19 条 FR、29 个接口项、树结构与校验规则 |
| MOD-AUDIT 审计与登录日志（查询、流式导出、脱敏、分区与保留） | 4 至 5 | 1 个特性、6 条 FR、7 个接口项、大容量查询导出 |
| 管理端 Web SPA（登录/改密、各模块页面、权限菜单按钮控制、状态反馈） | 8 至 10 | 7 个模块页面与交互、Element Plus/路由守卫/v-permission |
| 接入规范与初始化说明、集成/安全/性能测试支持 | 3 至 4 | AC-ROLE-02-18、越权/敏感信息/并发/性能压测验证 |
| 合计 | 42 至 54 | 上述范围合计，供发布与迭代规划参考（未验证估算） |

## 14. 开放问题

截至 2026-12-30，技术方案 grilling 第一轮关闭全部阻塞问题，无未闭环开放问题；技术决策与用户答复记录见 `.sdlc/grilling/2026-12-30-rbac-tech-design.json`；2026-12-31 API L1 评审整改新增 Q-TD-10 经 `.sdlc/grilling/2026-12-31-rbac-tech-design-l1-remediation.json` 确认并关闭，已关闭事项如下，后续新增待决策事项须登记问题、影响、期限、状态并在关闭后方可交付。

<!-- table:open-questions -->

| 序号 | 问题 | 影响 | 期限 | 结论 | 状态 |
| --- | --- | --- | --- | --- | --- |
| 1 | Q-TD-01 部署形态与模块边界 | 部署单元、模块映射与数据主权 | 2026-12-30 | 采用模块化单体，单后端部署单元承载 7 个模块与平台支撑层，MySQL+Redis（Redis 按 Q-TD-02/Q-TD-03 纳入），不拆微服务、不引入消息队列；见 ADR-0001 | 已关闭 |
| 2 | Q-TD-02 具体技术栈选型 | 后端/前端框架、版本与依赖边界 | 2026-12-30 | 采用用户指定基线：Java 21、Spring Boot 4.2.1、Spring Security 7.2.1 + Authorization Server 7.2.1、MyBatis-Plus 3.5.19、MySQL 8.x、Redis、Flyway 12.11.0、springdoc 3.3.1、MapStruct 1.7.0 + Lombok 1.18.48 + Jakarta Validation、Maven Wrapper、JUnit 5 + Testcontainers 2.0.5、Actuator + OpenTelemetry + Prometheus/Grafana；Vue 3、Element Plus 2.14.10、Pinia 4.1.1、vue-router 5.7.7、Vite 8.4.6、Sass 1.109.0、Axios 1.23.0、Vitest 5.1.2 + Playwright、TypeScript 6.0.3 严格模式、pnpm 12.31.0、Docker Compose；见 ADR-0002 | 已关闭 |
| 3 | Q-TD-03 安全状态存储位置 | 会话、验证码、锁定与频率限制的存储与故障行为 | 2026-12-30 | 采用 MySQL + Redis：Redis 承载 TTL 活跃会话索引、验证码摘要、1 分钟滑动窗口频率限制；MySQL 持久化凭证锁定与会话记录；Redis 不可用时登录链路失败关闭并告警；见 ADR-0003 | 已关闭 |
| 4 | Q-TD-04 权限与数据范围生效策略 | 授权一致性、即时生效与性能 | 2026-12-30 | 每请求实时查库计算权限集合与数据范围，不缓存授权结果，确保角色停用/权限取消/菜单停用/用户角色变更后续请求立即生效；见 ADR-0005 | 已关闭 |
| 5 | Q-TD-05 审计一致性策略与导出方式 | 成功/失败留痕完整性、导出实现与性能 | 2026-12-30 | 管理写操作成功与审计同本地事务；失败回滚后独立事务写失败审计；登录日志按 ADR-0006 补偿；导出采用同步流式 CSV 并写导出审计；见 ADR-0006 | 已关闭 |
| 6 | Q-TD-06 密码散列、令牌与前端保存 | 认证安全与令牌泄露风险 | 2026-12-30 | BCrypt 自适应加盐不可逆存储；高熵随机不透明令牌仅存摘要；令牌仅 Authorization 请求头传递，管理端仅内存持有、不写浏览器存储；见 ADR-0003、ADR-0004 | 已关闭 |
| 7 | Q-TD-07 跨项目接入方式 | 复用边界、数据主权与接口范围 | 2026-12-30 | 底座独立部署，业务项目通过 REST 接口接入并携带用户令牌调用会话/权限/数据范围/菜单按钮/系统参数接口；不共享数据库、不内嵌、不交付 SDK；见 §4.6 | 已关闭 |
| 8 | Q-TD-08 数据删除与日志保留 | 逻辑删除、个人信息清除与日志合规 | 2026-12-30 | 业务主数据逻辑删除（is_deleted+delete_token）；删除用户立即清除个人信息并失效会话；审计与登录日志只追加、保留不少于 180 天，超期由运维归档清理；会话失效后保留 7 天；见 ADR-0007 | 已关闭 |
| 9 | Q-TD-09 可用性与备份恢复目标 | 部署实例数、可用性与备份恢复方案 | 2026-12-30 | 首版单实例部署，可用性目标 99.5%（计划维护窗口除外），MySQL 每日全量备份 + binlog 归档，RPO≤24 小时、RTO≤4 小时；Docker Compose 编排；见 ADR-0001 | 已关闭 |
| 10 | Q-TD-10 API L1 评审上游口径同步 | 幂等键跨用户复用、重置密码版本与响应、审计深翻页口径、菜单删除角色版本递增、用户启停数据范围 | 2026-12-31 | 按 CR-20261231-002 与 grilling 记录修订 TD v1.7/DB v1.8：幂等键按接口全局共享且认证用户标识纳入指纹摘要、跨用户同键按 409/100006 冲突拒绝不重放；重置密码以 user_account.version 为对外乐观锁版本、成功同事务递增 user_account.version 与 auth_credential.version 并返回新版本；审计偏移 >10000 返回分页参数错误、不自动切换游标，须从浅页 nextCursor 继续；菜单删除清理角色授权同事务递增受影响角色 role_info.version；用户启停先经 IF-ROLE-11 数据范围校验 | 已关闭 |

## 15. 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草（G2 技术方案基线）：覆盖 10 个特性、57 条 FR、78 个接口项、17 张表架构与数据分级基线，登记 ADR-0001 至 ADR-0007 与 9 项 grilling 已关闭结论 |
| v1.1 | 2026-12-30 | Agent（用户确认） | 修正 §13 工作量估算 MOD-AUTH 接口项计数为 13，与全文 78 个接口项（AUTH 13）口径一致 |
| v1.2 | 2026-12-30 | Agent（用户确认） | 响应第三方评审报告与清单 M1–M8、m1–m12：补充会话失效协议/Redis 失败关闭与受控重建（ADR-0003）、补全内部数据范围接口映射与按标识判定、修正登录失败提示口径、登记业务项目接入服务身份偏离（ADR-0008）与验证码生成限流/渲染依赖、补充审计深翻页与 1,800 万条压测口径（ADR-0009）、明确 Spring Authorization Server 令牌生成职责、导出开始即留痕、隐私运维说明依赖、初始化密钥缺失处理、Flyway 流水线执行、幂等记录物理清理与敏感字段排除、来源地址规则、账号限流 DoS 风险、CORS 白名单、归档频率/存储/查询与工作量估算范围 |
| v1.3 | 2026-12-30 | Agent（用户确认） | 复检修订：统一审计查询时间范围可选与默认在线保留期（兼容 AC-AUDIT-01-10/11）、跨分区统一排序分页与 total、归档边界与满 180 天含保留；统一用户删除在单一 MySQL 事务标记 auth_session 失效并在提交后清理 Redis；修正 IF-ROLE-13 调用方；统一 Redis 恢复“持久化数据仍在/数据丢失”两分支表述；补齐 FEAT-USER-01 的 auth_session 归属 |
| v1.4 | 2026-12-30 | Agent（用户确认） | 修复评审批次 minor：从 §3.1/§3.2 业务模块实现接口列移除平台组件 IF-AUTH-09/IF-ROLE-12 并加表注；删除 SAS 令牌格式校验工具表述；审计在线窗口默认查询改为当前全部在线分区、压测规模对齐峰值约 2,150 万条、归档日固定每月 1 日并约束在线分区≤10 |
| v1.5 | 2026-12-30 | Agent（用户确认） | 清理复检 minor：§11 ADR-0002 摘要删除格式校验表述；§3.1 表注明确平台组件与接口提供方关系，FR-ROLE-02-06 将涉及接口标注为接入规范文档范围而非业务模块直接调用 |
| v1.6 | 2026-12-31 | Agent（用户确认） | CR-20261231-001（L2 评审整改上游同步）：明确图形验证码生成/复用主体（IF-AUTH-01）、强制下线同一 MySQL 事务原子提交（IF-AUTH-05）、改密客户端幂等键约束（IF-AUTH-08）、完整信息/完整账号先留痕后返回与独立留痕失败关闭（IF-USER-08、IF-AUDIT-05）、导出 366 天/并发/300 秒超时与中止释放连接（IF-AUDIT-03/04）、IF-AUDIT-07 三类审计失败语义（不含具体错误码/HTTP 状态，由 API 文档登记）；§4.5/§5.3 审计失败处理、§6.1/§7/§8 幂等指纹 HMAC-SHA-256 摘要与密钥配置/轮换口径、§8.1/§8.2/§8.3 导出约束实现与验证方式；原 v1.5 归档 docs/.archive/20261231/ |
| v1.7 | 2026-12-31 | Agent（用户确认） | CR-20261231-002（API L1 评审上游同步）：§5.2 明确 user_account.version 为对外乐观锁版本及重置密码双版本递增；§6.1/§7/§8 幂等键按接口全局共享、认证用户标识纳入指纹摘要、跨用户同键按 409/100006 冲突拒绝；§6.2/§7 IF-AUDIT-01/02/§8.1 审计偏移 >10000 返回分页参数错误且不自动切换游标（覆盖 Q-API-06 原表述）；IF-AUTH-12/IF-USER-05/IF-USER-06/IF-MENU-05/IF-ROLE-15 同步版本与数据范围；§14 新增并关闭 Q-TD-10；原 v1.6 归档 docs/.archive/20261231/；§11 引用同步为 ADR-0006 v1.4/ADR-0009 v1.4（审计分页口径修订） |
| v1.8 | 2027-01-02 | Agent（CR-20270102-001 用户授权） | §7 细化 IF-ROLE-16 角色摘要批量查询与去重校验、IF-ROLE-17 内置超级管理员角色固定属性（超级管理员/SUPER_ADMIN、启用、数据范围全部、is_builtin=1、说明为空）及幂等识别/冲突失败关闭语义、IF-DEPT-05 未删除部门名称批量查询；不改变 HTTP 接口、OpenAPI、DDL 与需求口径；原 v1.7 归档 docs/.archive/20270101/docs/design/rbac/rbac-td-001-architecture-revised-v2.md |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
| IF-AUTH-01 | v1.7 | 沿用 | IF-AUTH-01 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-02 | v1.7 | 沿用 | IF-AUTH-02 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-03 | v1.7 | 沿用 | IF-AUTH-03 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-04 | v1.7 | 沿用 | IF-AUTH-04 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-05 | v1.7 | 沿用 | IF-AUTH-05 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-06 | v1.7 | 沿用 | IF-AUTH-06 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-07 | v1.7 | 沿用 | IF-AUTH-07 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-08 | v1.7 | 沿用 | IF-AUTH-08 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-09 | v1.7 | 沿用 | IF-AUTH-09 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-10 | v1.7 | 沿用 | IF-AUTH-10 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-11 | v1.7 | 沿用 | IF-AUTH-11 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-12 | v1.7 | 沿用 | IF-AUTH-12 | 接口项定义沿用 v1.7，未变更 |
| IF-AUTH-13 | v1.7 | 沿用 | IF-AUTH-13 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-01 | v1.7 | 沿用 | IF-USER-01 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-02 | v1.7 | 沿用 | IF-USER-02 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-03 | v1.7 | 沿用 | IF-USER-03 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-04 | v1.7 | 沿用 | IF-USER-04 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-05 | v1.7 | 沿用 | IF-USER-05 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-06 | v1.7 | 沿用 | IF-USER-06 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-07 | v1.7 | 沿用 | IF-USER-07 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-08 | v1.7 | 沿用 | IF-USER-08 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-09 | v1.7 | 沿用 | IF-USER-09 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-10 | v1.7 | 沿用 | IF-USER-10 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-11 | v1.7 | 沿用 | IF-USER-11 | 接口项定义沿用 v1.7，未变更 |
| IF-USER-12 | v1.7 | 沿用 | IF-USER-12 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-01 | v1.7 | 沿用 | IF-ROLE-01 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-02 | v1.7 | 沿用 | IF-ROLE-02 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-03 | v1.7 | 沿用 | IF-ROLE-03 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-04 | v1.7 | 沿用 | IF-ROLE-04 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-05 | v1.7 | 沿用 | IF-ROLE-05 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-06 | v1.7 | 沿用 | IF-ROLE-06 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-07 | v1.7 | 沿用 | IF-ROLE-07 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-08 | v1.7 | 沿用 | IF-ROLE-08 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-09 | v1.7 | 沿用 | IF-ROLE-09 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-10 | v1.7 | 沿用 | IF-ROLE-10 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-11 | v1.7 | 沿用 | IF-ROLE-11 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-12 | v1.7 | 沿用 | IF-ROLE-12 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-13 | v1.7 | 沿用 | IF-ROLE-13 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-14 | v1.7 | 沿用 | IF-ROLE-14 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-15 | v1.7 | 沿用 | IF-ROLE-15 | 接口项定义沿用 v1.7，未变更 |
| IF-ROLE-16 | v1.7 | 修改 | IF-ROLE-16 | 扩充为角色存在性、启用状态校验与角色摘要批量查询（roleId/roleName/roleCode/enableStatus/isBuiltin），明确用户分配前对重复角色标识去重并校验全部存在且启用 |
| IF-ROLE-17 | v1.7 | 修改 | IF-ROLE-17 | 明确内置超级管理员角色固定属性（角色名称 超级管理员、角色编码 SUPER_ADMIN、启用、数据范围全部、is_builtin=1、说明为空）、唯一识别（未删除角色 is_builtin=1 且至多一条）、属性不符/多条/名称或编码被其他未删除角色占用失败关闭、重复执行不新增不改写、逻辑删除不占用名称/编码 |
| IF-MENU-01 | v1.7 | 沿用 | IF-MENU-01 | 接口项定义沿用 v1.7，未变更 |
| IF-MENU-02 | v1.7 | 沿用 | IF-MENU-02 | 接口项定义沿用 v1.7，未变更 |
| IF-MENU-03 | v1.7 | 沿用 | IF-MENU-03 | 接口项定义沿用 v1.7，未变更 |
| IF-MENU-04 | v1.7 | 沿用 | IF-MENU-04 | 接口项定义沿用 v1.7，未变更 |
| IF-MENU-05 | v1.7 | 沿用 | IF-MENU-05 | 接口项定义沿用 v1.7，未变更 |
| IF-MENU-06 | v1.7 | 沿用 | IF-MENU-06 | 接口项定义沿用 v1.7，未变更 |
| IF-DEPT-01 | v1.7 | 沿用 | IF-DEPT-01 | 接口项定义沿用 v1.7，未变更 |
| IF-DEPT-02 | v1.7 | 沿用 | IF-DEPT-02 | 接口项定义沿用 v1.7，未变更 |
| IF-DEPT-03 | v1.7 | 沿用 | IF-DEPT-03 | 接口项定义沿用 v1.7，未变更 |
| IF-DEPT-04 | v1.7 | 沿用 | IF-DEPT-04 | 接口项定义沿用 v1.7，未变更 |
| IF-DEPT-05 | v1.7 | 修改 | IF-DEPT-05 | 扩充批量查询未删除部门名称能力（按部门标识集合返回部门名称），供用户列表/详情展示 deptName 调用 |
| IF-DEPT-06 | v1.7 | 沿用 | IF-DEPT-06 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-01 | v1.7 | 沿用 | IF-CONFIG-01 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-02 | v1.7 | 沿用 | IF-CONFIG-02 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-03 | v1.7 | 沿用 | IF-CONFIG-03 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-04 | v1.7 | 沿用 | IF-CONFIG-04 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-05 | v1.7 | 沿用 | IF-CONFIG-05 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-06 | v1.7 | 沿用 | IF-CONFIG-06 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-07 | v1.7 | 沿用 | IF-CONFIG-07 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-08 | v1.7 | 沿用 | IF-CONFIG-08 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-09 | v1.7 | 沿用 | IF-CONFIG-09 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-10 | v1.7 | 沿用 | IF-CONFIG-10 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-11 | v1.7 | 沿用 | IF-CONFIG-11 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-12 | v1.7 | 沿用 | IF-CONFIG-12 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-13 | v1.7 | 沿用 | IF-CONFIG-13 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-14 | v1.7 | 沿用 | IF-CONFIG-14 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-15 | v1.7 | 沿用 | IF-CONFIG-15 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-16 | v1.7 | 沿用 | IF-CONFIG-16 | 接口项定义沿用 v1.7，未变更 |
| IF-CONFIG-17 | v1.7 | 沿用 | IF-CONFIG-17 | 接口项定义沿用 v1.7，未变更 |
| IF-AUDIT-01 | v1.7 | 沿用 | IF-AUDIT-01 | 接口项定义沿用 v1.7，未变更 |
| IF-AUDIT-02 | v1.7 | 沿用 | IF-AUDIT-02 | 接口项定义沿用 v1.7，未变更 |
| IF-AUDIT-03 | v1.7 | 沿用 | IF-AUDIT-03 | 接口项定义沿用 v1.7，未变更 |
| IF-AUDIT-04 | v1.7 | 沿用 | IF-AUDIT-04 | 接口项定义沿用 v1.7，未变更 |
| IF-AUDIT-05 | v1.7 | 沿用 | IF-AUDIT-05 | 接口项定义沿用 v1.7，未变更 |
| IF-AUDIT-06 | v1.7 | 沿用 | IF-AUDIT-06 | 接口项定义沿用 v1.7，未变更 |
| IF-AUDIT-07 | v1.7 | 沿用 | IF-AUDIT-07 | 接口项定义沿用 v1.7，未变更 |

## 附录：设计核对清单

| 核对项 | 对应章节 | 核对证据 |
| --- | --- | --- |
| 10 个 FEAT、57 条 FR 与全部 BR/GBR 均有实现归属与验收标准映射 | §3.1、§3.2 | 3.1 表 57 行覆盖全部 FR；3.2 表 11 行覆盖 PRD-100 与 10 个 FEAT；所有 AC 编号按 FEAT 第 6 节“对应 FR”列填写，FR 与 AC 为多对多关系（同一 FR 可对应多条 AC，同一 AC 可覆盖多条 FR） |
| 全部接口项均在 §7 登记且后续 API 文档可按 IF 编号追溯 | §7 | if-registry 表登记 78 个接口项，覆盖 AUTH 13、USER 12、ROLE 17、MENU 6、DEPT 6、CONFIG 17、AUDIT 7，未提前填写 API 编号、契约文件名与字段/错误码明细 |
| 数据表清单、数据主权、数据级别、业务唯一键、逻辑删除与容量/保留/分区基线清晰且未写字段/索引/DDL | §6 | 6.1 列 17 张新增表、所属模块独占数据主权、公开/内部/敏感/高敏感四级标注、业务唯一键/逻辑删除/保留说明与参照关系；6.2 给出容量基线、审计月度分区与 180 天保留、会话 7 天保留、临时状态 TTL；未展开字段定义、索引定义与建表语句 |
| 服务边界、部署单元、模块依赖自动化校验、关键运行链路与扩展接入边界齐全 | §4 | 4.1 容器与信任边界；4.2 模块到 `riccon-rbac-server` 映射与数据主权；4.3 跨模块调用边与 ArchUnit 校验要求；4.4 单实例与 RPO/RTO；4.5 登录/权限/数据范围/审计/初始化/删除链路；4.6 独立部署 REST 接入边界与文档交付边界 |
| 每项非功能要求均有实现方式与验证方式，安全威胁建模覆盖五类威胁 | §8 | 8.1 逐项列出上游性能容量指标、实现与压测验证（含在线窗口峰值约 2,150 万条审计查询与游标深翻页）；8.2 列资产、信任边界与入口，覆盖身份伪造/数据篡改/信息泄露/拒绝服务/权限提升及缓解与落点模块；8.3 可用性、一致性、日志/指标/链路/告警与交付前验证；MFA 与共用账号体系偏离见 ADR-0004，业务项目接入身份偏离见 ADR-0008，分区归档见 ADR-0009 |
| 对既有功能、既有数据、已发布接口、配置与下游调用方影响已评估 | §9 | 绿地项目无既有系统与数据；五类影响逐项说明为无兼容负担或明确新增配置与接入文档边界 |
| 风险与依赖逐项登记且开放问题全部关闭 | §10、§14 | 10.1 十三项风险含概率/影响、缓解与验证；10.2 九项依赖含提供方、时间与不满足处理；§14 表 9 行全部状态为已关闭并有 grilling 记录与 ADR 指向 |
| 架构决策均有独立 ADR 且状态可核对 | §11 | ADR-0001 至 ADR-0009 共 9 份，状态均为已采纳、决策日期 2026-12-30，与 TD 章节引用一致 |
