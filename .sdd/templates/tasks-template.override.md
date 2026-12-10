# tasks 模板扩展片段

> 对应 Spec Kit 1.4.8 的 `tasks-template.md`。升级 CLI 后必须重新复制官方模板并比对，不能直接沿用旧副本。

本文件不是一份新的任务清单模板，而是对 Spec Kit 官方 `.specify/templates/tasks-template.md` 的增补。目标只有一句话：让 `implement` 在执行每条任务时，手上有验收口径、来源、契约、参考实现和验证命令。

## 一、使用方式

两种方式任选一种，不要同时用：

1. **项目级 override（推荐）**：把官方 `.specify/templates/tasks-template.md` 全文复制到 `.specify/templates/overrides/tasks-template.md`，再按本文件标注的位置插入片段。override 是**整文件替换**，不是合并；只放片段会丢掉官方的阶段结构、路径约定和依赖说明。
2. **Preset 组合**：把修改后的模板打成 preset，`specify init --preset` 时应用，适合多仓库统一。preset 支持 append/prepend/wrap 组合策略，但配置成本高于 override。

禁止做法：

- 直接修改 `.specify/templates/tasks-template.md`。它属于共享基础设施清单，`specify init --here --force` 会恢复托管内容，改动会丢。
- 在 `docs/` 下另建一份 `tasks-template.md` 让开发手抄。
- 在 `/speckit-tasks` 生成后手工重写整份 `tasks.md`。
- 修改任务 ID、复选框、阶段标题的写法。

原因：`implement` 依赖 `- [ ] T001` 这种行定位任务并回写 `[X]`，`converge` 依赖在文件末尾追加 `## Phase N: Convergence`。骨架一动，工具就找不到任务。

## 二、必须保留的骨架

- 任务行格式：`- [ ] T001 [P] [US1] 描述 + 文件路径`
- 阶段标题：`## Phase 1: Setup`、`## Phase 2: Foundational`、`## Phase 3: User Story 1 ...`、`## Phase N: Polish`
- 并行标记 `[P]` 与故事标记 `[US1]`
- 文件级路径写在任务描述里
- 文末不写"文档结束"之类的哨兵内容

## 三、片段 A：Context Pack（放在 `## Path Conventions` 之后、`## Phase 1` 之前）

```markdown
## Context Pack

**必读（按顺序，读完再动手）**

1. `spec.md` 的 Functional Requirements、Success Criteria 与 Acceptance Scenarios（本批涉及的条目）
2. `plan.md` 第 3 节技术上下文、第 4 节设计决策
3. `contracts/<domain>.yaml` 的 `<Operation>` 定义；受约束字段见 `data-model.md`
4. `docs/adr/ADR-000x.md`（本特性相关决策）
5. `src/<module>/<ExistingService>.<ext>`（参考实现，照此分层与错误处理）

**本特性不涉及**

- 不改 `src/<shared>/` 下的公共组件；确需改动，先提设计变更。
- 不新增数据库表；实体变更以 `domain-model.md` 为准。

**验证入口**

- 单测：`<test command>`
- 静态检查：`<lint command>`
- 冒烟：`<smoke command>`
```

写作要求：

- 必读清单最多 5 项，多了等于没读。
- 每项写到文件级，不写"相关文档"。
- 参考实现必须是一个真实存在的文件，不是"类似模块"。
- 验证命令必须能在本地直接跑通，不能写"按需执行"。

## 四、片段 B：任务条目五字段

在官方任务行下面加子行。子行不参与复选框解析，但 agent 读全文时可见。

```markdown
- [ ] T012 [US1] 在 `src/auth/AuthService.ts` 实现登录校验
  - 来源：F-003 / FR-004 / SC-002；验收：错误密码返回 401，且不暴露账号是否存在
  - 契约：`contracts/auth.yaml` `POST /login`，入参 LoginRequest，出参 TokenPair；`data-model.md#LoginRequest.password` 长度 8–64，必填
  - 参考：`src/user/UserService.ts` 的校验与错误映射写法
  - 验证：`pnpm test auth`，覆盖密码错误与账号锁定两个分支
  - 不做：不发 token 刷新逻辑，不做记住我
```

字段规则：

| 字段 | 必填 | 写法要求 | 缺失后果 |
|---|---|---|---|
| 来源 | 是 | F 编号 + FR/SC 编号 + 一行可判定的验收口径 | 只有编号没有口径，implement 读不到验收标准 |
| 契约 | 涉及接口或实体字段时必填 | 契约文件 + 操作名 + 入参出参；实体字段写 `data-model.md#Entity.field` 与约束 | 字段名与错误码靠猜；analyze 按 HIGH 报字段引用缺失 |
| 参考 | 是 | 一个真实文件路径 | 分层与命名风格漂移 |
| 验证 | 是 | 可执行命令 + 覆盖点 | "完成"无法判定，勾选失真 |
| 不做 | 否 | 一句边界 | 范围蔓延，PR 变大 |

补充规则：
- `implement` 不自动读 `spec.md`。任务里只有 `FR-004` 这种编号，agent 不知道它要求什么，所以"来源"必须带一行验收口径，Context Pack 必须把 `spec.md` 的相关条目列进必读。
- `tasks` 命令（1.4.8）会检查 `data-model.md` 中每个受约束字段是否至少被一条实现任务显式引用；漏引会在 `/speckit-analyze` 里变成 HIGH。
- 纯文档、纯配置任务没有接口与实体，契约行写 `N/A`，不能省略整行。
- 凡是改 `architecture.md` §6.1 共享能力清单中的文件（共享组件、公共契约、路由注册、全局错误处理、迁移基线），必须单列一条任务，写清文件、变更点、影响面与验证命令；不能作为其他任务的"顺手改动"藏在实现步骤里。

## 五、片段 C：阶段收尾

每个 Phase 末尾加一行，不允许留空：

```markdown
**Phase Gate**: 本阶段结束前执行 `<verify command>`，输出贴进 PR；失败不得进入下一阶段。
```

作用：`implement` 分批执行时，每批有明确的停止条件，不用等全部跑完才发现偏了。

## 六、片段 D：converge 兼容

- 不要在模板中固定 Phase 总数，`converge` 会追加 `## Phase N: Convergence`。
- 不要在文末加目录、附录或签名区，追加内容会落在它们后面，结构变乱。
- 模板中不写"任务清单到此为止"这类句子。

## 七、完整示例（单个用户故事阶段）

```markdown
## Phase 3: User Story 1 - 账号密码登录 (Priority: P1)

**Goal**: 已注册用户可用账号密码登录并拿到访问令牌。
**Independent Test**: 调用 `POST /login`，正确凭据返回 200 与 TokenPair，错误凭据返回 401 与统一错误码。

### Tests for User Story 1

- [ ] T010 [P] [US1] 在 `tests/auth/login.spec.ts` 写失败用例：正确凭据、错误密码、账号锁定
  - 来源：F-003 / FR-004 / SC-002；验收：正确凭据 200，错误密码 401，锁定账号 423
  - 契约：`contracts/auth.yaml` `POST /login`
  - 参考：`tests/user/find.spec.ts` 的用例组织方式
  - 验证：`pnpm test auth`，三个用例均应失败

### Implementation for User Story 1

- [ ] T011 [US1] 在 `src/auth/AuthService.ts` 实现凭据校验与令牌签发
  - 来源：F-003 / FR-004 / SC-002；验收：错误密码返回统一错误码，不区分账号不存在与密码错误
  - 契约：`contracts/auth.yaml` `POST /login`，错误码 `AUTH_INVALID_CREDENTIALS`、`AUTH_ACCOUNT_LOCKED`；`data-model.md#LoginRequest.password` 必填、8–64 位
  - 参考：`src/user/UserService.ts`
  - 验证：`pnpm test auth`
  - 不做：不做刷新令牌，不做第三方登录

- [ ] T012 [US1] 在 `src/auth/routes.ts` 挂载路由并接入统一错误处理
  - 来源：F-003 / FR-005；验收：错误响应包络与 `contracts/common.yaml` 一致
  - 契约：`contracts/common.yaml` 的错误包络；`data-model.md` 无新增受约束字段
  - 参考：`src/user/routes.ts`
  - 验证：`pnpm test auth` 与 `pnpm lint`

**Phase Gate**: `pnpm test auth` 全绿后进入下一阶段，输出贴进 PR。
```

## 八、模板维护检查清单

模板改动提交前逐条确认：

- [ ] 任务行仍是 `- [ ] Txxx` 开头，复选框与 ID 未被改动。
- [ ] 阶段标题仍以 `## Phase` 开头，未固定总阶段数。
- [ ] Context Pack 的必读项不超过 5 条，且全部是文件级路径；第一条是 `spec.md` 的相关条目。
- [ ] 五字段中"来源、参考、验证"必填；"契约"在涉及接口或实体字段时必填，否则写 `N/A`。
- [ ] 每条实现任务的"来源"带一行可判定的验收口径，不只是编号。
- [ ] `data-model.md` 的每个受约束字段至少被一条实现任务以 `data-model.md#Entity.field` 引用。
- [ ] 每个 Phase 有 Phase Gate，命令可执行。
- [ ] 每个 Phase Gate 的验证命令所需端点、文件、迁移在本批内已存在或同批创建，不存在"测试早于实现"的跨批依赖。
- [ ] 若本特性改动 `architecture.md` §6.1 共享能力清单中的文件，`tasks.md` 中存在独立任务，写明文件、变更点、影响面与验证命令；没有把共享改动藏在业务任务里。
- [ ] 文末无哨兵内容，`converge` 可追加。
- [ ] 模板头记录了对应的 Spec Kit 版本（当前 1.4.8），升级后已重新同步官方模板。
- [ ] 模板中的示例数据明确标注为示例，不与真实特性混淆。

## 九、常见错误

| 错误 | 后果 | 纠正 |
|---|---|---|
| 把 Context Pack 写成一段说明文字 | agent 不会当成必读清单 | 改成编号列表，文件级路径 |
| 任务只写"实现登录" | 上下文全靠猜 | 补文件路径、契约、参考、验证 |
| 五字段写成一句话 | 信息密度低，仍要推断 | 一行一个字段，固定顺序 |
| 模板里加了"总阶段数：4" | converge 追加后编号冲突 | 删掉总数，用 `Phase N` |
| 手工在 tasks.md 补字段 | 重新生成即丢失 | 改模板或 preset，不改产物 |