# CI 接入

`validate_features.py` 是仓库级校验，不依赖 Spec Kit CLI，只依赖 Python 3.10+ 与 PyYAML。

## 放置位置

```text
scripts/validate_features.py
docs/features.yml
docs/gaps.yml
```

## GitHub Actions

把 `github-actions-validate.yml` 复制到：

```text
.github/workflows/spec-kit-validate.yml
```

它会在 `docs/features.yml`、`docs/gaps.yml` 或校验脚本变更时运行：

```bash
python scripts/validate_features.py docs/features.yml --gaps docs/gaps.yml --strict
```

## GitLab CI

把 `gitlab-ci-validate.yml` 的 job 合并到根 `.gitlab-ci.yml`。如果项目已有 `stages`，确认 `test` 阶段存在；没有就改成现有阶段名。

## 校验范围

- `features.yml`：必填字段、status 枚举、depends_on 引用、engineering_prerequisite 引用、依赖环、review/done 的 merged_at、ready 的 G2 依赖口径。
- `gaps.yml`：必填字段、severity 枚举、status 枚举、closed 必须有 close_evidence、waived 必须有 waiver 字段、critical 不得 waived。
- `exceptions`：severity 枚举、critical 不得豁免、gap_id 引用；引用缺失在 `--strict` 下失败。

## 本地运行

```bash
python scripts/validate_features.py --self-test
python scripts/validate_features.py docs/features.yml --gaps docs/gaps.yml --strict
```

Windows 控制台已做 UTF-8 输出重配置；如果 CI 镜像使用非 UTF-8 locale，仍建议设置 `PYTHONUTF8=1`。