#!/usr/bin/env python3
"""Unit tests for the procedural animation compiler, analytical IK, 10-gate linter, and 3-camera renderer."""
from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

TOOLS_DIR = Path(__file__).resolve().parents[1]
REPO_ROOT = TOOLS_DIR.parent
if str(TOOLS_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLS_DIR))

from anim.build_clip import build_and_verify  # noqa: E402
from anim.lint import lint_clip  # noqa: E402
from anim.render_preview import render_clip_strip  # noqa: E402
from anim.rig import ClipSpec, Pose, make_leg_hinge_local, v_len, v_sub  # noqa: E402

ANIM_ROOT = REPO_ROOT / "src" / "main" / "resources" / "assets" / "epicfight_sorcery" / "animmodels" / "animations" / "biped"


class AnimEngineTests(unittest.TestCase):

    def test_analytic_leg_and_arm_ik_precision(self) -> None:
        pose = Pose.style_stance("brawler")
        foot_r = pose.foot_world("R")
        pole_r = pose.knee_pole_world("R")
        shifted = pose.copy().move_root(dx=0.04, dy=0.09, dz=-0.03).solve_leg_ik("R", foot_r, pole_r)
        self.assertLess(v_len(v_sub(shifted.foot_world("R"), foot_r)), 1e-5)

        fist_l = pose.fist_world("L")
        epole_l = pose.elbow_pole_world("L")
        target = (fist_l[0] + 0.03, fist_l[1] + 0.09, fist_l[2] + 0.02)
        aimed = pose.copy().solve_arm_ik("L", target, epole_l)
        self.assertLess(v_len(v_sub(aimed.fist_world("L"), target)), 1e-5)

    def test_shipped_reference_clips_pass_linter(self) -> None:
        idle = ANIM_ROOT / "living" / "compact_b_idle.json"
        jab = ANIM_ROOT / "combat" / "compact_b_auto_1.json"
        if idle.is_file():
            res_idle = lint_clip(idle, kind="idle")
            self.assertTrue(res_idle.ok, f"Expected compact_b_idle to pass: {res_idle.errors}")
        if jab.is_file():
            brawler = Pose.style_stance("brawler")
            res_jab = lint_clip(jab, kind="strike", expect_start=brawler, expect_end=brawler)
            self.assertTrue(res_jab.ok, f"Expected compact_b_auto_1 to pass: {res_jab.errors}")

    def test_linter_catches_fist_inside_head_collision(self) -> None:
        spec = ClipSpec(style="brawler", duration=0.40, fps=30)
        bad = spec.base_pose().turn_spine(yaw_deg=15.0)
        head_w = bad.world_matrices()["Head"]
        # Aim fist straight inside the center of the skull!
        skull_center = (head_w[0][3], head_w[1][3], head_w[2][3] + 0.22)
        bad.solve_arm_ik("L", skull_center)
        spec.add_keyframe(0.20, bad)

        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "bad_head_clip.json"
            spec.write(out)
            res = lint_clip(out, kind="strike")
            self.assertFalse(res.ok)
            self.assertTrue(any("penetrates Head" in e for e in res.errors), f"Got errors: {res.errors}")

    def test_linter_catches_hyperextended_backward_knee(self) -> None:
        spec = ClipSpec(style="brawler", duration=0.40, fps=30)
        bad = spec.base_pose().turn_spine(yaw_deg=14.0)
        # Write a raw -22 deg hyperextended knee bypassing set_knee_deg's clamp to verify linter catches raw bad JSONs!
        import math
        rad = math.radians(-22.0)
        c, s = math.cos(rad), math.sin(rad)
        bad.local["Leg_R"] = [[1.0, 0.0, 0.0, 0.0], [0.0, c, s, 0.375], [0.0, -s, c, 0.0], [0.0, 0.0, 0.0, 1.0]]
        spec.add_keyframe(0.20, bad)

        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "bad_knee.json"
            spec.write(out)
            res = lint_clip(out, kind="skill")
            self.assertFalse(res.ok)
            self.assertTrue(any("knee angle" in e for e in res.errors), f"Got errors: {res.errors}")

    def test_linter_catches_planted_foot_skating(self) -> None:
        # Slide Root 0.22 blocks sideways while feet stay on the floor WITHOUT FootLock IK!
        spec = ClipSpec(style="brawler", duration=0.50, fps=30)
        skating = spec.base_pose().move_root(dx=0.22, dy=0.0, dz=0.0).turn_spine(yaw_deg=12.0)
        spec.add_keyframe(0.25, skating)

        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "bad_skate.json"
            spec.write(out)
            res = lint_clip(out, kind="skill")
            self.assertFalse(res.ok)
            self.assertTrue(any("skates" in e for e in res.errors), f"Got errors: {res.errors}")

    def test_linter_catches_frozen_torso_strike(self) -> None:
        # Move only the arm while keeping hips and chest 100% frozen ("plastic arm punch").
        spec = ClipSpec(style="brawler", duration=0.45, fps=30)
        arm_only = spec.base_pose()
        arm_only.solve_arm_ik("R", (0.18, 0.85, 1.24), elbow_pole_world=(0.50, -0.20, -0.25))
        spec.add_keyframe(0.22, arm_only)
        spec.lock_foot("L", 0.0, 0.45, blend_out=0.0)
        spec.lock_foot("R", 0.0, 0.45, blend_out=0.0)

        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "plastic_punch.json"
            spec.write(out)
            res = lint_clip(out, kind="strike")
            self.assertFalse(res.ok)
            self.assertTrue(any("frozen trunk" in e for e in res.errors), f"Got errors: {res.errors}")

    def test_linter_catches_boundary_pose_mismatch(self) -> None:
        spec = ClipSpec(
            style="brawler",
            duration=0.45,
            fps=30,
            end_pose=Pose.style_stance("powerhouse"),  # Wrong ending style stance!
        )
        mid = spec.base_pose().turn_spine(yaw_deg=18.0)
        spec.add_keyframe(0.22, mid)

        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "bad_boundary.json"
            spec.write(out)
            res = lint_clip(out, kind="strike", expect_start=Pose.style_stance("brawler"), expect_end=Pose.style_stance("brawler"))
            self.assertFalse(res.ok)
            self.assertTrue(any("end pose" in e for e in res.errors), f"Got errors: {res.errors}")

    def test_demo_spec_builds_passes_strict_and_renders_3cam_png(self) -> None:
        demo_spec = TOOLS_DIR / "anim" / "specs" / "demo_compact_jab.py"
        with tempfile.TemporaryDirectory() as tmp:
            out_json = Path(tmp) / "demo_compact_jab.json"
            out_png = Path(tmp) / "demo_compact_jab_3cam.png"
            code = build_and_verify(
                demo_spec,
                out_json,
                preview_png=out_png,
                kind="strike",
                expect_start="brawler",
                expect_end="brawler",
                strict_warnings=True,
            )
            self.assertEqual(code, 0, "Expected demo_compact_jab.py to pass all 10 gates with 0 warnings")
            self.assertTrue(out_json.is_file())
            self.assertTrue(out_png.is_file())
            png_bytes = out_png.read_bytes()
            self.assertTrue(png_bytes.startswith(b"\x89PNG\r\n\x1a\n"))
            self.assertGreater(len(png_bytes), 4000)


if __name__ == "__main__":
    unittest.main(verbosity=2)
