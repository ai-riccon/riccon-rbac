---
code: CR-20270102-008
template_version: v4.0
version: v1.2
title: G5/G6 遗留 minor 缺陷与测试证据补齐变更申请
目标文档: TASK-AUDIT-01-01、TASK-AUDIT-01-02、TASK-CONFIG-01-01、TASK-CONFIG-02-01
目标章节: TASK-AUDIT-01-01 §4/§6、TASK-AUDIT-01-02 §4/§6、TASK-CONFIG-01-01 §4/§6、TASK-CONFIG-02-01 §4/§6
提出时间: 2027-01-02
优先级: P2
---

# G5/G6 遗留 minor 缺陷与测试证据补齐变更申请

> 本文档由 Agent 生成，依据：`docs/tasks/rbac/rbac-task-audit-01-01-delivery.md`、`rbac-task-audit-01-02-delivery.md`、`rbac-task-config-01-01-delivery.md`、`rbac-task-config-02-01-delivery.md` 的 §4 遗留清单及对应独立 Critic 记录 `.sdlc/reviews/71f22b92168e1651.json`、`861a50052eb53b8e.json`、`80bba3d6e19862be.json`、`300503ecee0f338b.json`；前端编码规范、测试规范、《文档与知识管理规范》4.3 与「已定稿基线不原地改写」要求；本 CR 无 PRD/MOD/FEAT/TD/API/DB/UIUX/ADR 规格变化。

## 1. 问题

1. **AUDIT 导出交互遗留**：`AuditExportDialog.vue` 进度态标题沿用确认标题「导出操作审计记录？」/「导出登录日志？」，不符合 UIUX-RBAC-001 §5.4 C-A-11「正在导出 CSV」；`AuditLogPage.vue` 导出成功轻提示仅清理本地定时器、未清理全局 store 的 `exportNotice` 且 watch 非 immediate，4 秒内离开并重入 `/audit` 时提示不自动消失。
2. **AUDIT 详情与状态遗留**：`OperationAuditDetailDrawer.vue`、`LoginAuditDetailDrawer.vue` 复制失败提示与成功提示共用 4000ms 自动关闭，不符合 UIUX-RBAC-001 §2.1/§4.3 与《UI/UX 设计规范》6.5「需要用户处理的信息使用持久 alert」；`useAuditOverlayFocus.ts` 的嵌套覆盖层 Esc 仅关最上层与滚动恢复分支无 Vitest 断言；100002 跳转登录后未重置 audit Pinia store，重新登录返回 `/audit` 时列表因 `ready=true` 不重新加载且残留完整账号/导出错误弹窗。
3. **AUDIT 导出超时测试缺口**：300 秒 deadline、空批次、短末批、`QueryTimeoutException` 与失败集成测试仅直接覆盖操作审计导出，登录日志导出仅直接覆盖 Writer IOException 路径。
4. **CONFIG 字典遗留**：字典项编辑 100005「刷新数据」路径（`findLatestItem`/`itemDrawerKey`）及记录不在当前筛选/分页场景无 Vitest 覆盖；`findLatestItem` 最多扫描 50 页×200 条（10,000 条）即返回 null，未覆盖 DB 容量规划 20,000 条且未找到时静默保留旧 version；P09 右面板 section 未设 `aria-busy`，除新增字典类型/字典项外的编辑/启停/删除类型与行内写按钮无可见加载指示且无提交中态断言。
5. **CONFIG 参数遗留**：`ParamFormDrawer.vue` 状态只读提示为「状态变更请在列表通过停用或启用操作完成」，与 UIUX-RBAC-001 §5.4 C-PARAM-02 固定文案「状态变更可在列表通过停用或启用操作完成」不一致（UIUX §2.3 的重复表述不修改上游，按固定文案清单 C-PARAM-02 对齐并在交付说明登记差异）；服务端 `fieldErrors`/`submitError` 变化后聚焦错误摘要的 watch 缺少 Vitest 断言。
6. **合规与基线保护**：上述均属无规格/接口/表结构变化的实现与测试遗留，按《测试规范》8.4/第 10 章与《文档与知识管理规范》4.3 处理：登记 BUG-RBAC-004 至 011（新增 2027-01-02 周期缺陷文件 `docs/testing/rbac/rbac-20270102-bugs.md`，既有已审查 `docs/testing/rbac/rbac-bugs.md` v1.3 保持不动）、新增 3 个 remediation TASK 承接 TDD 修复与测试补齐；不原地改写既有 TASK/DELIVERY/计划/历史 JUnit/审查记录基线；已审查的 `docs/testing/rbac/rbac-tr-v1.0.0.md` 按替代版本 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md`（v1.3，新文件名 + 原文件原样归档 `docs/.archive/20270101/docs/testing/rbac/rbac-tr-v1.0.0.md`，沿用既有归档批次偏差）更新并重新独立 Critic 审查。已核对 `MenuEffectiveQueryMapper` 无任何引用，但本轮按用户确认不纳入，避免扩大模块改动范围。

## 2. 影响

已执行 `node docs/00-governance/scripts/sdlc-gate.cjs change impact --file docs/00-governance/changes/cr-20270102-008-g5-g6-minor-remediation.md --json` 自动计算受影响文档与关联文档；`CR-IMPACT-SYNC` 按 Git 基线实际 diff 校验。本 CR 新增 3 个 TASK 与对应 DELIVERY；BUG 登记新增 2027-01-02 周期文件 `docs/testing/rbac/rbac-20270102-bugs.md`（旧 `docs/testing/rbac/rbac-bugs.md` 保持不动）、TR 以替代版本 `docs/testing/rbac/rbac-tr-v1.0.0-revised.md` 更新并归档原 TR v1.2；task-list 活文档更新；旧 TASK/DELIVERY/TC 设计与历史证据不修改。

<!-- table:change-impact -->

| 受影响文档 | 关系 | 处置 | 依据与验证证据 |
| --- | --- | --- | --- |
| TASK-AUDIT-01-01 | 本CR修订 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-audit-01-01-audit-query-revised.md`（v1.2）：`frontend/src/views/audit/**`、`frontend/tests/unit/audit/**` 已在写域；不原地改写 TASK 基线，audit 遗留修复由新增 `TASK-AUDIT-01-04` 承接，BUG-RBAC-006/007/011 见 2027-01-02 周期缺陷登记 `docs/testing/rbac/rbac-20270102-bugs.md` |
| TASK-AUDIT-01-02 | 本CR修订 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-audit-01-02-export-retention.md`（v1.0）：`frontend/src/views/audit/**`、`frontend/tests/unit/audit-export/**`、`backend/src/test/java/com/riccon/rbac/audit/**` 已在写域；不原地改写 TASK 基线，导出遗留由 `TASK-AUDIT-01-04` 承接，BUG-RBAC-004/005/011 见 2027-01-02 周期缺陷登记 `docs/testing/rbac/rbac-20270102-bugs.md` |
| TASK-CONFIG-01-01 | 本CR修订 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-config-01-01-dictionary-revised.md`（v1.1）：`frontend/src/views/config/dict/**`、`frontend/tests/unit/config-dict/**` 已在写域；不原地改写 TASK 基线，字典遗留由新增 `TASK-CONFIG-01-02` 承接，BUG-RBAC-008/009/011 见 2027-01-02 周期缺陷登记 `docs/testing/rbac/rbac-20270102-bugs.md` |
| TASK-CONFIG-02-01 | 本CR修订 | 核对无需修改 | 核对 `docs/tasks/rbac/rbac-task-config-02-01-parameter-revised.md`（v1.1）：`frontend/src/views/config/param/**`、`frontend/tests/unit/config-param/**` 已在写域；不原地改写 TASK 基线，参数遗留由新增 `TASK-CONFIG-02-02` 承接，BUG-RBAC-010/011 见 2027-01-02 周期缺陷登记 `docs/testing/rbac/rbac-20270102-bugs.md` |
| docs/tasks/rbac/rbac-task-audit-01-04-minor-remediation.md | 新增 | 新增 | 新增 AUDIT 遗留修复任务包（当前 v1.1，初始 v1.0，frontmatter 变更来源 CR-20270102-008），covers_ac AC-AUDIT-01-01/02/12，窄写域覆盖审计导出/详情/焦点/100002 与后端登录导出测试；docpack build/verify 与 G3/G4 以实际门禁输出为准（G4 --task 实测 exit 0） |
| docs/tasks/rbac/rbac-task-config-01-02-dict-minor-remediation.md | 新增 | 新增 | 新增 P09 字典遗留修复任务包（当前 v1.2，初始 v1.0），covers_ac AC-CONFIG-01-01/06，窄写域覆盖 `useDictWriteActions.ts`、P09 三组件（实际修复 4 个生产源文件）与新增 Vitest；docpack build/verify 与 G3/G4 以实际门禁输出为准（G4 --task 实测 exit 0） |
| docs/tasks/rbac/rbac-task-config-02-02-param-minor-remediation.md | 新增 | 新增 | 新增 P10 参数遗留修复任务包（当前 v1.1，初始 v1.0），covers_ac AC-CONFIG-02-02/03/04，窄写域覆盖 `ParamFormDrawer.vue` 与 `ParamOverlays.spec.ts`；docpack build/verify 与 G3/G4 以实际门禁输出为准（G4 --task 实测 exit 0） |
| docs/testing/rbac/rbac-20270102-bugs.md | 新增 | 新增 | 新增 2027-01-02 周期缺陷登记（当前 v1.1，初始 v1.0，变更来源 CR-20270102-008），登记 BUG-RBAC-004 至 011 及复现/根因/修复回归；既有已审查 `docs/testing/rbac/rbac-bugs.md`（BUG-RBAC-001 至 003 基线）保持不动，独立 Critic pass 记录 `.sdlc/reviews/4249ca6312ef7f85.json`，`stage-check --phase G6` 实测 exit 0 |
| docs/testing/rbac/rbac-tr-v1.0.0-revised.md | 下游 | 已同步 | 替代已审查基线 `docs/testing/rbac/rbac-tr-v1.0.0.md`（v1.2 原样归档 `docs/.archive/20270101/docs/testing/rbac/rbac-tr-v1.0.0.md`），新文件 v1.3 标注原文档版本/变更来源/替代文档，并在本轮 3 个 TASK 真实执行完成后按全量测试结果刷新 §3/§4/§5/§7/§8 统计、BUG-RBAC-004 至 011 关闭状态与证据说明；TR v1.3 经独立 Critic 复检 pass（记录 `.sdlc/reviews/cf991d8a032cf409.json`，0 findings），`stage-check --phase G6` 实测 exit 0 |
| docs/tasks/rbac/task-list.md | 下游 | 活文档更新 | 活文档登记执行顺序 15/16/17 串行、新 TASK 清单/索引/受影响 AC 开发任务与证据、进度与缺陷/G6 结论、版本与变更记录（当前 v3.17）；TASKLIST-CONSISTENCY 与 `trace --repo-root . --junit .sdlc/evidence` 实测 exit 0；三任务 G4 --task 与全局 G5 实测 exit 0（三任务/三份 DELIVERY/TR/BUG 独立 Critic pass 记录见 `.sdlc/reviews/`；共享工作区下 G5 --task 单任务 scope 机器校验收同分支跨任务改动影响，已在 task-list §6 登记且与既有 TASK-DEPT-01-03/TASK-AUDIT-01-03 偏差一致） |
| TP-RBAC-001 | 同级 | 核对无需修改 | 测试计划范围、阈值与用例映射不变，不修改 TP 基线；10 份 TC 用例集（auth/config/dept/menu/role/user/audit-feat-*-test-cases.md）设计与 291 条执行结果不变，本轮仅新增回归测试映射 AC，不修改 TC 基线 |
| PRD-100 | 同级 | 核对无需修改 | 业务规则总纲无变化，不修改 PRD-100 基线 |
| MOD-AUDIT | 同级 | 核对无需修改 | 审计模块业务规则/需求无变化，不修改 MOD-AUDIT 基线 |
| MOD-CONFIG | 同级 | 核对无需修改 | 配置模块业务规则/需求无变化，不修改 MOD-CONFIG 基线 |
| FEAT-AUDIT-01 | 同级 | 核对无需修改 | AC-AUDIT-01-01/02/12 业务口径无变化，仅修复实现与补充回归测试，不修改特性卡基线 |
| FEAT-CONFIG-01 | 同级 | 核对无需修改 | AC-CONFIG-01-01/06 业务口径无变化，不修改特性卡基线 |
| FEAT-CONFIG-02 | 同级 | 核对无需修改 | AC-CONFIG-02-02/03/04 业务口径无变化，不修改特性卡基线 |
| TD-RBAC-001 | 同级 | 核对无需修改 | 架构/模块边界/技术约束无变化，不修改技术方案基线 |
| ADR-0006 | 同级 | 核对无需修改 | 审计一致性与导出留痕约束无变化，不修改 ADR-0006 基线 |
| ADR-0007 | 同级 | 核对无需修改 | 逻辑删除/保留策略无变化，不修改 ADR-0007 基线 |
| ADR-0009 | 同级 | 核对无需修改 | 审计分区归档约束无变化，不修改 ADR-0009 基线 |
| API-RBAC-006 | 同级 | 核对无需修改 | 字典/参数 HTTP 契约、权限、错误码无变化，不修改 API-RBAC-006 基线 |
| API-RBAC-007 | 同级 | 核对无需修改 | 审计查询/导出 HTTP 契约无变化，不修改 API-RBAC-007 基线 |
| DB-RBAC-001 | 同级 | 核对无需修改 | 表结构/索引/容量规划无变化，不修改数据库设计基线 |
| UIUX-RBAC-001 | 同级 | 核对无需修改 | 页面结构/C-A-11/C-PARAM-02 固定文案/C-PARAM-02 文案清单无变化；UIUX §2.3 重复表述差异不修改上游，按 C-PARAM-02 固定文案清单对齐并在 DELIVERY 记录 |

## 3. 建议

- **方案 A（采用，用户已确认）**：新增本 CR、BUG-RBAC-004 至 011（新增 2027-01-02 周期缺陷文件 `docs/testing/rbac/rbac-20270102-bugs.md`，旧 `docs/testing/rbac/rbac-bugs.md` 保持不动）、3 个 remediation TASK（TASK-AUDIT-01-04、TASK-CONFIG-01-02、TASK-CONFIG-02-02，执行顺序 15/16/17 串行），各自走独立计划、TDD 红→绿（纯覆盖缺口如实现已合规则如实记录直接绿并保留实跑日志，不伪造红灯）、真实 JUnit/日志、独立 Critic 与 G5；TR 走替代版本并重新独立 Critic 审查；task-list/追溯矩阵按活文档更新；旧 TASK/DELIVERY/TC 设计与历史证据保持不动，旧 TASK G5 证据由新审查记录按门禁跨任务继承规则覆盖变化文件。
- **不采用方案 B（原地修改旧 TASK/DELIVERY/旧 JUnit 或已审查 BUG/TR）**：违反已定稿基线保护与 `BASELINE-IMMUTABLE`，且会使既有 G5/G6 审查记录失效。
- **不采用方案 C（仅登记 BUG 不修复）**：遗留项中的行为与可访问性/状态缺陷可直接在写域内修复并补齐测试，不满足「缺陷修复回归」与用户确认的 remediation 目标。
- **计划模式说明**：TASK-AUDIT-01-04 与 TASK-CONFIG-02-02 需修正既有测试中的过期断言（100002 重置后 store 状态、参数状态提示固定文案），按 `docs/00-governance/plans/README.md` 经用户确认采用 `feature` 计划；TASK-CONFIG-01-02 采用 `bugfix` 计划并启用 `new_test_files`（既有测试文件不改、新增 `DictRemediation.spec.ts`），实际修复 4 个 P09 字典生产源文件（`useDictWriteActions.ts`、`DictItemPanel.vue`、`DictItemTable.vue`、`DictTypePanel.vue`）的刷新定位与提交中态缺陷。
- 不选入 `MenuEffectiveQueryMapper` 删除：已核对无引用但无行为缺陷与失败复现测试，本轮按用户确认不纳入，避免新增 MOD-MENU 任务与范围扩大。

## 4. 处置

处置结论：已创建本 CR（CR-20270102-008）并授权新增 TASK-AUDIT-01-04、TASK-CONFIG-01-02、TASK-CONFIG-02-02、BUG-RBAC-004 至 011 及对应计划/实现/测试/证据/交付与活文档同步；BUG 新增 2027-01-02 周期登记、TR 替代版本及真实测试退出码、独立 Critic 记录与 G0–G6 门禁结果以新 TASK DELIVERY、`docs/testing/rbac/rbac-20270102-bugs.md`、`docs/testing/rbac/rbac-tr-v1.0.0-revised.md`、`.sdlc/reviews/` 与实际门禁输出为准，不预填通过结论；当轮实测：三任务 G4 --task exit 0、G5 全局 exit 0、G6 exit 0。遗留项：既有 TR 已登记的性能压测/EXPLAIN/独立渗透/人工读屏/跨浏览器/真实后端 E2E 未执行项不在本 CR 范围，仍按 TR §6 保留。

## 变更记录

| 版本 | 日期 | 修改人 | 变更说明 |
| --- | --- | --- | --- |
| v1.0 | 2027-01-02 | Agent（用户确认） | 初始起草：记录 G5/G6 遗留 minor 行为/测试项，授权新增 3 个 remediation TASK、BUG-RBAC-004 至 011 与活文档同步，BUG/TR 替代版本保留原基线归档，既有 TASK/DELIVERY/TC 基线与历史证据不变 |
| v1.1 | 2027-01-02 | Agent（用户确认） | 响应基线独立 Critic：统一 BUG 基线处置为新增 `rbac-20270102-bugs.md` 周期文件且旧 `rbac-bugs.md` 保持不动、仅 TR 走替代版本归档；修正 §2 缺陷编号归属（TASK-AUDIT-01-01=006/007/011、TASK-AUDIT-01-02=004/005/011）；3 个新 TASK doc_scope 纳入 TR 替代版本以承接 G6 回填 |
| v1.2 | 2027-01-02 | Agent（用户确认） | 响应独立 Critic 复检：统一 CR 全文 BUG 新增周期文件/TR 替代版本口径；更新新 TASK/BUG 当前版本（AUDIT v1.1、CONFIG-01 v1.2、CONFIG-02 v1.1、BUG v1.1）与 TASK-CONFIG-01-02 计划模式/生产修复事实；回填 TR/BUG/TASK/DELIVERY 独立 Critic pass 记录与 G4/G5/G6 门禁实测结果 |
