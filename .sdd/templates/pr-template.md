## 关联

- 特性编号：F-00x
- 需求：`docs/requirements.md#F-00x`
- 规格目录：`specs/F-00x-<name>/`
- 设计文档：`docs/ui-spec/F-00x.md`、`docs/test-plan/F-00x.md`

## 变更内容

- <一句话说明这个 PR 交付了什么>
- <列出主要改动模块>

## 产物清单

- [ ] `spec.md`
- [ ] `plan.md`
- [ ] `research.md`（如产生）
- [ ] `data-model.md`（如产生）
- [ ] `contracts/`（如产生）
- [ ] `quickstart.md`
- [ ] `tasks.md`（全部 `[X]`）
- [ ] `checklists/`（如产生）

## 门禁自检

- [ ] G2：开工前已通过；`depends_on` 满足 G2 口径，G4 时依赖均已 `done`
- [ ] `/speckit-analyze` 无 CRITICAL
- [ ] `/speckit-converge` 报 Converged
- [ ] `test-plan` 用例全部执行，AC→TC 覆盖率 100%
- [ ] `docs/gaps.yml` 无未关闭的 critical/high
- [ ] 如有 checklist 未勾项，已登记例外（仅 medium/low，项目经理 + 测试签字），并在本 PR 列出
- [ ] 涉及界面时已完成 UI 验收
- [ ] 无任务外改动

## 契约与数据变更

- [ ] 无契约变更
- [ ] 有契约变更，已单独 PR 并通知消费方：<列出消费方>
- [ ] 无实体变更
- [ ] 有实体变更，已更新 `domain-model.md` 与 `traceability.md`

## 验证证据

```text
# 构建
<命令与结果>

# 单元测试
<命令与结果>

# 集成或端到端
<命令与结果>
```

截图或录屏（涉及界面时）：

## 风险与回滚

- 风险：<可能影响>
- 回滚方式：<开关、迁移回退、版本回退>
- 需要人工介入的步骤：<无则写无>

## 评审关注点

- <希望评审者重点看的地方>
- <已知取舍与原因>

## 检查项

- [ ] 没有提交密钥、令牌、真实用户数据
- [ ] 没有修改 `.specify/` 共享层（如有，附基建 PR 链接）
- [ ] 提交信息符合规范
- [ ] 文档与代码一致