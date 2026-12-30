#!/usr/bin/env python3
"""Compile a declarative Python ClipSpec, validate all 10 physics gates, and render a 3-camera PNG strip."""
from __future__ import annotations

import argparse
import importlib.util
import os
import sys
from pathlib import Path
from typing import Optional, Sequence

TOOLS_DIR = Path(__file__).resolve().parents[1]
if str(TOOLS_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLS_DIR))

from anim.lint import format_report, lint_clip  # noqa: E402
from anim.render_preview import render_clip_strip  # noqa: E402
from anim.rig import ClipSpec, Pose  # noqa: E402


def load_spec_from_file(spec_path: os.PathLike | str) -> ClipSpec:
    path = Path(spec_path).resolve()
    if not path.is_file():
        raise FileNotFoundError(f"Spec file not found: {path}")
    module_name = f"_anim_spec_{path.stem}"
    spec = importlib.util.spec_from_file_location(module_name, path)
    if spec is None or spec.loader is None:
        raise RuntimeError(f"Unable to load Python spec module from {path}")
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    if hasattr(mod, "build_spec") and callable(mod.build_spec):
        result = mod.build_spec()
    elif hasattr(mod, "SPEC"):
        result = mod.SPEC
    else:
        raise ValueError(f"{path.name} must define build_spec() -> ClipSpec or SPEC: ClipSpec")
    if not isinstance(result, ClipSpec):
        raise TypeError(f"{path.name} did not return a ClipSpec instance")
    return result


def resolve_pose_arg(arg: Optional[str], default_pose: Optional[Pose]) -> Optional[Pose]:
    if not arg:
        return default_pose
    if os.path.isfile(arg):
        return Pose.from_clip(arg, 0.0)
    return Pose.style_stance(arg, 0.0)


def build_and_verify(
    spec_path: os.PathLike | str,
    out_json: os.PathLike | str,
    preview_png: Optional[os.PathLike | str] = None,
    kind: str = "strike",
    expect_start: Optional[str] = None,
    expect_end: Optional[str] = None,
    strict_warnings: bool = False,
) -> int:
    clip_spec = load_spec_from_file(spec_path)
    written_json = clip_spec.write(out_json)

    start_pose = resolve_pose_arg(expect_start, clip_spec.base_pose())
    end_pose = resolve_pose_arg(expect_end, clip_spec._end.copy())

    res = lint_clip(written_json, kind=kind, expect_start=start_pose, expect_end=end_pose)
    print(format_report(res))

    if preview_png:
        png_path = render_clip_strip(written_json, preview_png, cols=8, kind=kind)
        print(f"  preview_strip={png_path}")

    if not res.ok:
        return 1
    if strict_warnings and res.warnings:
        return 1
    return 0


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Compile, lint, and preview a declarative Epic Fight animation spec.")
    parser.add_argument("spec", help="Path to declarative Python spec file (e.g. tools/anim/specs/demo_compact_jab.py)")
    parser.add_argument("--out", required=True, help="Output clip JSON file path.")
    parser.add_argument("--preview", default=None, help="Optional output 3-camera PNG preview strip path.")
    parser.add_argument("--kind", default="strike", choices=("strike", "idle", "walk", "run", "sneak", "skill", "loop"))
    parser.add_argument("--expect-start", default=None, help="Override expected start pose (style name or clip path).")
    parser.add_argument("--expect-end", default=None, help="Override expected end pose (style name or clip path).")
    parser.add_argument("--strict-warnings", action="store_true", help="Fail with exit 1 if any silhouette warning fires.")
    args = parser.parse_args(argv)

    return build_and_verify(
        args.spec,
        args.out,
        preview_png=args.preview,
        kind=args.kind,
        expect_start=args.expect_start,
        expect_end=args.expect_end,
        strict_warnings=args.strict_warnings,
    )


if __name__ == "__main__":
    sys.exit(main())
