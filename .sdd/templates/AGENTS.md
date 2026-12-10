# AGENTS.md

本文件是编码代理在本仓库工作的行为约定。人也要读，因为代理出错时，第一件事是回来改这里，而不是在对话里反复强调。

## 1. 必读顺序

每次开始任务前，按顺序读，不要跳：

1. `.specify/memory/constitution.md`：MUST 约束，违反即中止。
2. `docs/architecture.md`：分层、模块边界、技术栈。
3. `docs/domain-model.md`：实体、字段语义、不变量。
4. 根 `contracts/`：跨特性接口基线。
5. 当前特性 `specs/F-00x-*/spec.md`、`plan.md`、`tasks.md` 的 Context Pack。
6. `docs/gaps.yml`：本特性未关闭的 GAP 与例外；有 critical/high 时停止。

Context Pack 缺失，或必读文件不存在，停止并报告，不要用推测补齐。

`/speckit-implement` 不自动读 `spec.md`，所以 Context Pack 第一条必须是 `spec.md` 中本批涉及的 FR/SC 与验收场景；任务行"来源"必须带一行验收口径。两者都没有，停止。

## 2. 可改与禁改

**只能改**：

- 当前特性 `specs/F-00x-*/` 下的产物。
- 与当前任务直接相关的 `src/`、`tests/`、迁移文件。

**未经书面批准不得改**：

- `.specify/` 下的核心模板、脚本、`extensions.yml`、`presets`；`.specify/templates/overrides/` 可以改，但走基建 PR。
- 根 `contracts/` 与 `docs/domain-model.md`。
- `docs/requirements.md`、`docs/architecture.md`、`docs/features.yml`。
- 其他特性的 `specs/` 目录。

需要改上述文件时，停止，输出"变更提案"，等架构师或产品批准。

## 3. 命令

- 安装：`<install command>`
- 构建：`<build command>`
- 单测：`<test command>`
- 静态检查：`<lint command>`
- 迁移：`<migrate command>`

提交前必须全部通过。不得跳过、不得只跑子集、不得伪造输出。

## 4. 门禁禁令

- G2 未通过，不写实现代码。
- G2 依赖口径：`depends_on` 为 `done`，或 `review` 且 `merged_at` 非空、G3 已签字；G4 时依赖必须全部 `done`。
- `checklists/` 存在未勾选项时，默认回答 no，不得直接继续。
- 只有未勾项全部为 medium/low、已在 `docs/gaps.yml` 登记、且有项目经理 + 测试签字的 checklist 例外，才可回答 yes；critical/high 一律 no。回答 yes 时必须在 PR 列出未勾项、理由与到期日。
- `tasks.md` 未全部 `[X]`，不提 PR。
- `/speckit-analyze` 有 CRITICAL，不合并。
- `test-plan` 的 AC→TC 覆盖率必须 100%，未覆盖项必须有产品书面豁免。
- 不实现任务之外的"顺手优化"。

## 5. 停止条件

遇到以下情况立即停止，说明卡点，不要自行决定：

- 任务描述与契约、领域模型冲突。
- 需要新增依赖、修改共享层、改其他特性。
- 需要生产数据、密钥或外部系统凭据。
- 验收标准无法判定，或缺少可执行验证命令。

## 6. 交付格式

每次完成，输出四件事：

1. 变更文件清单：新增、修改、删除。
2. 验证命令与真实输出摘要。
3. 未完成项与原因。
4. 风险与需要人确认的点。

不写"已完成"而没有证据。不把"应该可以"写成"已验证"。

## 7. 提交规范

- 一个任务或一组紧密相关任务一个提交。
- 提交信息格式：`<F-00x> <type>: <summary>`，type 取 `feat|fix|test|docs|chore`。
- 不提交密钥、令牌、客户数据、生成缓存。
- PR 按 `.github/pull_request_template.md` 填写，附门禁勾选与验证证据。

## 8. 维护

本文件由架构师维护，变更走基建 PR。代理反复违反某条约定时，优先把约定写进这里或宪法，而不是重复口头提醒。

## 9. 代理规则文件适配

不同代理读取的规则文件名不同，必须确认本文件真的被加载：

- Claude Code：读根 `CLAUDE.md`。用 `@AGENTS.md` 一行引入，不要复制内容，避免两份漂移。
- Codex：直接读根 `AGENTS.md`。
- Copilot：读 `.github/copilot-instructions.md`，在其中引用 `AGENTS.md`。

未确认加载的，视为没有约定。