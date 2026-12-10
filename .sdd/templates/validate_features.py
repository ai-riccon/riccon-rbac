#!/usr/bin/env python3
"""校验 features.yml 与 gaps.yml；可用于本地或 CI。

用法：
  python validate_features.py
  python validate_features.py docs/features.yml --gaps docs/gaps.yml
  python validate_features.py --self-test

默认路径是 docs/features.yml，gaps 默认取同目录的 gaps.yml。
依赖：PyYAML（`python -m pip install pyyaml`）。
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path


def configure_utf8_stdio() -> None:
    """避免 Windows 控制台默认 GBK 导致中文输出乱码或 UnicodeEncodeError。"""
    for stream in (sys.stdout, sys.stderr):
        if stream is None:
            continue
        reconfigure = getattr(stream, "reconfigure", None)
        if reconfigure is None:
            continue
        try:
            reconfigure(encoding="utf-8", errors="replace")
        except (AttributeError, ValueError, OSError):
            pass


configure_utf8_stdio()

try:
    import yaml
except ImportError:
    print("缺少 PyYAML，请先执行：python -m pip install pyyaml", file=sys.stderr)
    raise SystemExit(2)

ALLOWED_STATUS = {
    "not_started",
    "ready",
    "in_progress",
    "review",
    "done",
    "blocked",
    "dropped",
}
FEATURE_REQUIRED = {
    "id",
    "name",
    "priority",
    "depends_on",
    "spec_dir",
    "owner",
    "status",
    "merged_at",
    "iteration",
    "engineering_prerequisite",
    "entities",
    "contracts",
    "exceptions",
}
GAP_SEVERITIES = {"critical", "high", "medium", "low"}
GAP_STATUSES = {"open", "closed", "waived"}
GAP_REQUIRED = {
    "id",
    "feature",
    "source",
    "severity",
    "description",
    "owner",
    "due",
    "status",
    "waiver",
    "close_evidence",
}


def g2_ready(dep: dict, prerequisite_status: str) -> bool:
    """G2 依赖判定：done，或 review + merged_at 非空；工程前提必须 done。"""
    if prerequisite_status != "done":
        return False
    if dep.get("status") == "done":
        return True
    return dep.get("status") == "review" and bool(dep.get("merged_at"))


def find_cycles(features: list[dict]) -> list[list[str]]:
    """返回 depends_on + engineering_prerequisite 构成的依赖环。"""
    by_id = {
        f.get("id"): f
        for f in features
        if isinstance(f, dict) and isinstance(f.get("id"), str)
    }
    graph: dict[str, list[str]] = {}
    for fid, feature in by_id.items():
        edges: list[str] = []
        for dep in feature.get("depends_on") or []:
            if dep in by_id and dep not in edges:
                edges.append(dep)
        prereq = feature.get("engineering_prerequisite")
        if prereq in by_id and prereq not in edges:
            edges.append(prereq)
        graph[fid] = edges

    state: dict[str, int] = {}
    stack: list[str] = []
    cycles: list[list[str]] = []

    def visit(node: str) -> None:
        state[node] = 1
        stack.append(node)
        for nxt in graph.get(node, []):
            status = state.get(nxt, 0)
            if status == 0:
                visit(nxt)
            elif status == 1:
                start = stack.index(nxt)
                cycle = stack[start:] + [nxt]
                if cycle not in cycles:
                    cycles.append(cycle)
        stack.pop()
        state[node] = 2

    for node in graph:
        if state.get(node, 0) == 0:
            visit(node)
    return cycles


def load_yaml(path: Path, label: str, errors: list[str]):
    if not path.exists():
        errors.append(f"{label} 不存在：{path}")
        return None
    try:
        return yaml.safe_load(path.read_text(encoding="utf-8-sig"))
    except Exception as exc:
        errors.append(f"{label} 解析失败：{exc}")
        return None


def validate_features_data(
    data,
    errors: list[str],
    warnings: list[str],
) -> list[dict]:
    features = data.get("features") if isinstance(data, dict) else None
    if not isinstance(features, list) or not features:
        errors.append("features 必须是非空列表")
        return []

    by_id: dict[str, dict] = {}
    for feature in features:
        if not isinstance(feature, dict):
            errors.append(f"特性条目不是对象：{feature!r}")
            continue
        fid = feature.get("id", "<missing-id>")
        if fid in by_id:
            errors.append(f"{fid}: id 重复")
            continue
        by_id[fid] = feature

        missing = FEATURE_REQUIRED - set(feature)
        if missing:
            errors.append(f"{fid}: 缺字段 {sorted(missing)}")

        status = feature.get("status")
        if status not in ALLOWED_STATUS:
            errors.append(f"{fid}: 非法 status={status!r}")

        if status in {"review", "done"} and not feature.get("merged_at"):
            errors.append(f"{fid}: status={status} 但 merged_at 为空")

        depends_on = feature.get("depends_on")
        if not isinstance(depends_on, list):
            errors.append(f"{fid}: depends_on 必须是列表")
        else:
            for dep_id in depends_on:
                if dep_id not in by_id and not any(
                    x.get("id") == dep_id for x in features if isinstance(x, dict)
                ):
                    errors.append(f"{fid}: depends_on 指向不存在的 {dep_id}")

        prereq = feature.get("engineering_prerequisite")
        if prereq is not None and prereq not in by_id and not any(
            x.get("id") == prereq for x in features if isinstance(x, dict)
        ):
            errors.append(f"{fid}: engineering_prerequisite 指向不存在的 {prereq}")

    for feature in features:
        if not isinstance(feature, dict):
            continue
        fid = feature.get("id", "<missing-id>")
        prereq = feature.get("engineering_prerequisite")
        prereq_status = (
            "done"
            if prereq is None
            else by_id.get(prereq, {}).get("status", "<missing>")
        )
        for dep_id in feature.get("depends_on") or []:
            dep = by_id.get(dep_id)
            if dep is None:
                continue
            ready = g2_ready(dep, prereq_status)
            print(f"{fid} <- {dep_id}: g2_ready={ready}")
            if feature.get("status") == "ready" and not ready:
                errors.append(f"{fid}: 已 ready，但依赖 {dep_id} 不满足 G2 口径")

    for cycle in find_cycles(features):
        errors.append("依赖环：" + " -> ".join(cycle))

    return features


def validate_exceptions(
    features: list[dict],
    gap_ids: set[str],
    errors: list[str],
    warnings: list[str],
) -> None:
    for feature in features:
        fid = feature.get("id", "<missing-id>")
        exceptions = feature.get("exceptions")
        if exceptions is None:
            continue
        if not isinstance(exceptions, list):
            errors.append(f"{fid}: exceptions 必须是列表")
            continue
        for exception in exceptions:
            if not isinstance(exception, dict):
                errors.append(f"{fid}: exception 条目不是对象")
                continue
            gap_id = exception.get("gap_id")
            severity = exception.get("severity")
            if severity not in GAP_SEVERITIES:
                errors.append(f"{fid}: exception {gap_id or '<no-gap>'} 非法 severity={severity!r}")
            if severity == "critical":
                errors.append(f"{fid}: exception {gap_id or '<no-gap>'} 为 critical，不允许豁免")
            if gap_id and gap_id not in gap_ids:
                warnings.append(f"{fid}: exception {gap_id} 在 gaps.yml 中不存在")


def validate_gaps_data(
    data,
    feature_ids: set[str],
    errors: list[str],
    warnings: list[str],
) -> set[str]:
    gaps = data.get("gaps") if isinstance(data, dict) else None
    if not isinstance(gaps, list) or not gaps:
        errors.append("gaps 必须是非空列表")
        return set()

    gap_ids: set[str] = set()
    for gap in gaps:
        if not isinstance(gap, dict):
            errors.append(f"GAP 条目不是对象：{gap!r}")
            continue
        gid = gap.get("id", "<missing-id>")
        if gid in gap_ids:
            errors.append(f"{gid}: id 重复")
            continue
        gap_ids.add(gid)

        missing = GAP_REQUIRED - set(gap)
        if missing:
            errors.append(f"{gid}: 缺字段 {sorted(missing)}")

        severity = gap.get("severity")
        if severity not in GAP_SEVERITIES:
            errors.append(f"{gid}: 非法 severity={severity!r}")

        status = gap.get("status")
        if status not in GAP_STATUSES:
            errors.append(f"{gid}: 非法 status={status!r}")

        feature = gap.get("feature")
        if feature not in feature_ids and feature != "F-00x":
            warnings.append(f"{gid}: feature={feature!r} 不在 features.yml 中")

        if status == "closed" and not gap.get("close_evidence"):
            errors.append(f"{gid}: status=closed 但 close_evidence 为空")

        if status == "waived":
            if severity == "critical":
                errors.append(f"{gid}: critical 不允许豁免")
            waiver = gap.get("waiver")
            if not isinstance(waiver, dict):
                errors.append(f"{gid}: status=waived 但 waiver 不是对象")
            else:
                missing_waiver = {
                    "approved_by",
                    "approved_at",
                    "expires",
                    "rationale",
                } - set(waiver)
                if missing_waiver:
                    errors.append(f"{gid}: waiver 缺字段 {sorted(missing_waiver)}")

    return gap_ids


def self_test() -> int:
    """验证 G2 真值表与依赖环检测，不依赖任何项目文件。"""
    failed = 0

    cases = [
        ("done", {"status": "done", "merged_at": "2026-12-06"}, True),
        ("review+merged", {"status": "review", "merged_at": "2026-12-06"}, True),
        ("review-no-merge", {"status": "review", "merged_at": None}, False),
        ("ready", {"status": "ready", "merged_at": None}, False),
    ]
    for name, dep, expected in cases:
        actual = g2_ready(dep, "done")
        print(f"{name}: g2_ready={actual} expected={expected}")
        if actual != expected:
            failed += 1

    cycle_cases = [
        (
            "no-cycle",
            [
                {"id": "F-001", "depends_on": []},
                {"id": "F-002", "depends_on": ["F-001"]},
            ],
            0,
        ),
        (
            "two-node-cycle",
            [
                {"id": "F-001", "depends_on": ["F-002"]},
                {"id": "F-002", "depends_on": ["F-001"]},
            ],
            1,
        ),
        (
            "self-cycle",
            [{"id": "F-001", "depends_on": ["F-001"]}],
            1,
        ),
    ]
    for name, features, expected in cycle_cases:
        actual = len(find_cycles(features))
        print(f"{name}: cycles={actual} expected={expected}")
        if actual != expected:
            failed += 1

    def gap(**overrides):
        base = {
            "id": "GAP-T",
            "feature": "F-002",
            "source": "test",
            "severity": "high",
            "description": "test",
            "owner": "test",
            "due": "2026-12-31",
            "status": "open",
            "waiver": {
                "approved_by": "test",
                "approved_at": "2026-12-01",
                "expires": "2026-12-31",
                "rationale": "test",
            },
            "close_evidence": "test",
        }
        base.update(overrides)
        return base

    gap_cases = [
        ("gap-valid", gap(), 0),
        ("gap-bad-severity", gap(severity="fatal"), 1),
        ("gap-critical-waived", gap(severity="critical", status="waived"), 1),
        ("gap-closed-no-evidence", gap(status="closed", close_evidence=""), 1),
    ]
    for name, item, expected in gap_cases:
        gap_errors: list[str] = []
        gap_warnings: list[str] = []
        validate_gaps_data({"gaps": [item]}, {"F-002"}, gap_errors, gap_warnings)
        actual = len(gap_errors)
        print(f"{name}: errors={actual} expected={expected}")
        if actual != expected:
            failed += 1

    total = len(cases) + len(cycle_cases) + len(gap_cases)
    print(f"self-test: {total - failed}/{total} passed")
    return 0 if failed == 0 else 1


def validate(features_path: Path, gaps_path: Path, strict: bool) -> int:
    errors: list[str] = []
    warnings: list[str] = []

    data = load_yaml(features_path, "features.yml", errors)
    if data is None:
        print("\n校验失败：", file=sys.stderr)
        for err in errors:
            print(f"- {err}", file=sys.stderr)
        return 2

    features = validate_features_data(data, errors, warnings)
    feature_ids = {
        f.get("id")
        for f in features
        if isinstance(f, dict) and isinstance(f.get("id"), str)
    }

    gaps_data = load_yaml(gaps_path, "gaps.yml", errors)
    gap_ids: set[str] = set()
    if gaps_data is not None:
        gap_ids = validate_gaps_data(gaps_data, feature_ids, errors, warnings)

    validate_exceptions(features, gap_ids, errors, warnings)

    for warning in warnings:
        print(f"警告：{warning}", file=sys.stderr)

    if errors:
        print("\n校验失败：", file=sys.stderr)
        for err in errors:
            print(f"- {err}", file=sys.stderr)
        return 1
    if strict and warnings:
        print("\n严格模式：引用告警视为失败", file=sys.stderr)
        return 1

    print(f"\n校验通过：{len(features)} 个特性，{len(gap_ids)} 个 GAP")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="校验 features.yml 与 gaps.yml")
    parser.add_argument("path", nargs="?", help="features.yml 路径，默认 docs/features.yml")
    parser.add_argument("--gaps", type=Path, help="gaps.yml 路径，默认与 features 同目录")
    parser.add_argument("--strict", action="store_true", help="把引用告警视为失败")
    parser.add_argument("--self-test", action="store_true", help="只跑内置真值表与环检测")
    args = parser.parse_args()

    if args.self_test:
        return self_test()

    features_path = Path(args.path) if args.path else Path("docs/features.yml")
    gaps_path = args.gaps or features_path.with_name("gaps.yml")
    return validate(features_path, gaps_path, args.strict)


if __name__ == "__main__":
    raise SystemExit(main())