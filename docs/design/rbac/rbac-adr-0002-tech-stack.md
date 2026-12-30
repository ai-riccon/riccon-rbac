---
code: ADR-0002
template_version: v4.0
version: v1.2
title: 技术栈与依赖基线决策
所属模块: MOD-AUTH
关联技术方案: TD-RBAC-001
状态: 已采纳
决策日期: 2026-12-30
---

# ADR-0002 技术栈与依赖基线决策

> 本文档由 Agent 生成，依据：PRD-100 第 2、8、10 节；MOD-AUTH 第 9、10、12 节；`docs/standards/java-backend-coding-standard.md`、`docs/standards/frontend-coding-standard.md`、`docs/standards/mysql-database-design-standard.md`、`docs/standards/secure-development-standard.md` 5.1；2026-12-30 技术方案 grilling 记录 Q-TD-02 与 Q-TD-03（`.sdlc/grilling/2026-12-30-rbac-tech-design.json`）。

## 1. 背景

项目基线要求 Java 后端、Web 前端管理端与关系型数据库，并沿用《Java 后端编码规范》《前端编码规范》《MySQL 数据库设计规范》（Q-CONSTRAINT-01）。本项目为全新绿地仓库，尚无既有代码与依赖；技术方案设计规范 5.1 要求引入新的技术框架、中间件或外部依赖必须有架构决策记录，安全开发规范 5.1 要求新增依赖经过评审。用户在 Q-TD-02 明确指定了后端、前端、测试与部署的具体技术栈与版本，并在 Q-TD-03 明确安全状态采用 MySQL + Redis。

## 2. 可选方案

### 方案 A：用户指定技术栈基线（选定）

后端：Java 21、Spring Boot 4.2.1、Spring Security 7.2.1 + Authorization Server 7.2.1、MyBatis-Plus 3.5.19、MySQL 8.x、Redis、Flyway（BOM 12.11.0）、springdoc 3.3.1、MapStruct 1.7.0 + Lombok 1.18.48 + Jakarta Validation、Maven Wrapper、JUnit 5 + Testcontainers 2.0.5、Actuator + OpenTelemetry + Prometheus/Grafana。前端：Vue 3、Element Plus 2.14.10、Pinia 4.1.1、vue-router 5.7.7（动态 addRoute）、Vite 8.4.6、Sass 1.109.0（Element Plus 变量覆盖）、Axios 1.23.0、v-permission 指令 + 路由守卫、Vitest 5.1.2 + Playwright、TypeScript 6.0.3（严格模式）、pnpm 12.31.0。部署：Docker Compose。测试域增加 ArchUnit（Apache-2.0）用于模块依赖自动校验。

### 方案 B：最小化 Spring 技术栈

仅使用 Java 21 + Spring Boot + JDBC Template/Spring Data JPA + 手写 HTML/前端最小框架，不引入 Redis、Spring Authorization Server、Flyway、OpenTelemetry 等。

### 方案 C：更换为其它前端框架与数据访问组合

前端使用 React 生态，后端使用 JPA 替代 MyBatis-Plus，并移除 Redis 仅使用 MySQL。

### 方案 D：移除 Spring Authorization Server，改为 JDK SecureRandom 自建令牌生成器

保留其余技术栈，移除 Spring Authorization Server 7.2.1，仅使用 JDK SecureRandom 生成高熵不透明令牌（不引入外部 OAuth2 授权服务器，不定义令牌结构校验）。

### 方案 E：使用 Spring Authorization Server 的 OAuth2 客户端凭证或授权码模式

启用 Spring Authorization Server 默认 OAuth2/OIDC 端点，通过标准客户端凭证或授权码流程向业务项目签发令牌。

## 3. 选定方案

选定方案 A：采用用户指定的完整技术栈与版本基线，并增加测试域 ArchUnit 作为模块依赖自动校验工具；状态：已采纳；决策日期：2026-12-30。

- 安全相关使用约定：Spring Security 7.2.1 负责认证与授权过滤链、BCrypt 密码编码与安全响应头；Spring Authorization Server 7.2.1 仅用于底座不透明会话令牌的生成（高熵随机串，使用其令牌生成器扩展点），关闭全部默认 OAuth2/OIDC 端点（授权、令牌、JWKS、发现文档、用户信息、自省等），只保留底座自建登录入口；令牌存储以 ADR-0003 的 Redis 活跃会话索引与 MySQL auth_session 为准，Spring Authorization Server 不持久化令牌；令牌校验由 IF-AUTH-09 按 ADR-0003 执行令牌摘要、活跃索引、有效期、auth_session 状态复核，不调用其 introspection 端点，不启用第三方登录、单点登录或对外 OIDC 授权（配合 ADR-0003、ADR-0004）。Redis 仅用于带 TTL 的安全状态（活跃会话索引、验证码摘要、登录频率限制），不缓存授权结果（ADR-0005）。
- 验证码渲染依赖：图形验证码使用 Java 21 JDK 内置 Java 2D（BufferedImage/Graphics2D，headless 模式）渲染，不引入第三方验证码渲染库；用途为生成一次性图形验证码图片，随 JDK 许可证使用，无额外依赖包体积，漏洞面随 JDK 安全更新维护（按《安全开发规范》5.1 评估：用途必要、无更小额外依赖、许可证合规、维护状态随 JDK、无已知新增漏洞）。容器镜像需具备可用的开源字体或 JDK 逻辑字体配置，具体在部署配置核对；若未来引入第三方验证码库须按安全开发规范 5.1、5.2 重新评审并记录。
- 数据访问与迁移：MyBatis-Plus 3.5.19 负责持久层、分页/乐观锁与内置分布式 ID 生成器能力；Flyway（BOM 12.11.0）管理版本化数据库迁移，由发布流水线在应用启动前统一执行，应用启动仅校验迁移版本不自动迁移；MapStruct 1.7.0 与 Lombok 1.18.48 仅用于 DTO/实体映射与样板代码，不改变领域层边界；Jakarta Validation 做入参校验；springdoc 3.3.1 生成接口文档与 OpenAPI 契约（契约细节由 API 设计维护）。
- 前端约定：Vue 3 + TypeScript 6.0.3 严格模式 + Vite 8.4.6 + pnpm 12.31.0；Element Plus 2.14.10 + Sass 1.109.0 变量覆盖；Pinia 4.1.1 状态管理；vue-router 5.7.7 动态 addRoute 与路由守卫；v-permission 指令控制界面元素显示，服务端权限校验仍是安全边界；Axios 1.23.0 按接口契约原样直通 camelCase，不写浏览器本地存储保存令牌（ADR-0003）；Vitest 5.1.2 做单元测试、Playwright 做端到端测试。
- 可观测性与测试：Actuator 提供健康检查与指标端点，OpenTelemetry 负责链路追踪，Prometheus/Grafana 采集与展示；JUnit 5 + Testcontainers 2.0.5 用于集成测试（MySQL/Redis 真实容器）；Maven Wrapper 与 pnpm 锁文件固定构建版本。
- 依赖治理：所有依赖锁定版本并提交锁文件；仅允许 MIT/Apache-2.0/BSD 等宽松许可证；构建流水线执行依赖漏洞扫描，严重漏洞 24 小时内处理、高危 7 天内处理；新增或升级依赖重新评审并按需更新本 ADR 或新 ADR。

## 4. 被否决方案的原因

- 方案 B（最小化 Spring 技术栈）：无法直接满足用户指定的 Spring Authorization Server 令牌能力、MyBatis-Plus 持久层、Flyway 迁移、OpenTelemetry 可观测性与 Vue 管理端要求；Redis 安全状态与失败关闭策略也无法落地，会造成后续返工与重复选型。
- 方案 C（更换前端与数据访问组合）：与用户 Q-TD-02 明确选择冲突；React/JPA 组合既未在项目中形成既有约定，也会使团队按仓库前端规范实现的组件、路由权限与类型生成方案需要重做。
- 方案 A 中不引入 ArchUnit 的变体：技术方案设计规范 4.5 要求模块依赖规则必须有自动化校验，不能仅靠文档检查清单；ArchUnit 为测试域依赖且许可证宽松、用途明确，成本低，故保留。
- 方案 D（移除 Spring Authorization Server）：用户 Q-TD-02 已明确指定 Authorization Server 7.2.1 作为技术栈基线；自行维护令牌生成存在演变为自研认证协议的风险，且放弃受维护框架的令牌生成工具。通过关闭全部默认 OAuth2/OIDC 端点并把职责限定为令牌生成，可保留用户选型并将额外攻击面收敛为零暴露端点，故不采用移除方案。
- 方案 E（启用 OAuth2 客户端凭证或授权码模式）：与 PRD-100 第 2 节不包含单点登录、第三方登录与非首版跨系统授权的要求冲突；启用默认端点会增加对外 OAuth2/OIDC 攻击面、客户端管理与审计口径复杂度，首版业务项目接入边界不需要标准 OAuth2 流程，直接否决。

## 5. 影响与约束

- 版本兼容性风险：Spring Boot 4.2.1、Spring Security 7.2.1、MyBatis-Plus 3.5.19、Flyway 12.11.0、Testcontainers 2.0.5 等组合需在首个集成任务通过编译、启动、迁移、Redis、安全过滤链与文档生成冒烟验证；发现不兼容须记录问题并按依赖评审流程调整版本，不得静默降级关键安全组件。
- 安全边界：Spring Authorization Server 仅用于不透明令牌生成，所有默认 OAuth2/OIDC 端点必须关闭并在启动配置与安全测试中验证不存在暴露端点；令牌存储与校验以 ADR-0003 的 Redis 索引、auth_session 与 IF-AUTH-09 为准，不调用 introspection；验证码渲染不新增第三方依赖，headless 配置与图片生成纳入冒烟测试；前端隐藏按钮不作为安全边界；Redis 不缓存权限结果；所有依赖包需通过漏洞扫描。
- 构建与运行环境：Java 21、Maven Wrapper、pnpm 12.31.0、Docker Compose 为交付与验证前提；本地与 CI 使用锁文件构建，生产构建禁用快照版本与动态版本。
- 交付范围：ArchUnit 仅测试域使用；OpenTelemetry/Prometheus/Grafana 指标与追踪在首版具备接入能力，具体仪表盘与告警规则按运维任务落地；不因技术栈引入第三方短信/邮件/身份服务。
- 条款偏离：不涉及对安全开发规范或编码规范强制条款的偏离；若后续需使用 GPL/AGPL 等受限许可证依赖，须按安全开发规范 5.2 另立风险评估与独立评审记录。

## 6. 后续动作

- 在实现工程初始化任务中建立 Maven Wrapper、pnpm 锁文件、Spring Boot 多模块/分层骨架、Flyway 迁移目录、Testcontainers 测试基座与 ArchUnit 架构测试。
- 执行版本组合兼容性冒烟并留存命令、退出码与日志证据；对发现的兼容问题提交依赖调整评审记录。
- 在 CI 中加入依赖漏洞扫描、许可证检查、构建与测试、架构测试；按季度评估依赖升级并将结果记录。
- 在安全测试中验证 Spring Authorization Server 默认 OAuth2/OIDC 端点全部关闭、不可访问，以及验证码 headless 渲染依赖 JDK 内置能力可用。
- API、数据库与前端实现分别按后续技能文档与编码规范落地，不将本 ADR 作为跳过接口/数据库设计评审的依据。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2026-12-30 | Agent（用户确认） | 初始起草（G2 技术栈决策，基于 Q-TD-02 用户指定版本与 Q-TD-03 Redis） |
| v1.1 | 2026-12-30 | Agent（用户确认） | 明确 Spring Authorization Server 仅作令牌生成与格式校验并关闭全部默认端点（评审 M8），登记 JDK 内置验证码渲染依赖（评审 M6），同步 Flyway 流水线执行口径 |
| v1.2 | 2026-12-30 | Agent（用户确认） | 删除“令牌格式校验工具”表述，令牌校验仅由 IF-AUTH-09 按摘要/索引/有效期/auth_session 执行（评审 minor R2） |

<!-- table:change-map -->

| 编号/对象 | 原归属版本 | 变更类型 | 原编号/对象 | 说明 |
| --- | --- | --- | --- | --- |
