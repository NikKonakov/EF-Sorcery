"""Reference declarative strike spec: Brawler stepping right cross with rear-foot IK lock and clean camera line.

Demonstrates the canonical martial-arts kinetic chain for AI animators:
  1. Anticipation coil (0.09s): weight sinks slightly, hips and chest coil right, rear hand cocks safely outside cheek.
  2. Explosive drive (0.21s): hips and chest whip left, right fist snaps forward-left on an open camera line.
  3. Follow-through hold (0.29s): fist drives 0.07 blocks further through the target while head tracks the blow.
  4. Balanced recovery (0.58s): returns cleanly to Brawler idle[0] while grounded feet stay pinned via analytic IK.
"""
from __future__ import annotations

from anim.rig import ClipSpec, Pose


def build_spec() -> ClipSpec:
    spec = ClipSpec(style="brawler", duration=0.58, fps=30)
    base = spec.base_pose()

    # Reference guard positions in Brawler idle[0]: Fist_L ~ (-0.19, 0.44, 1.02), Fist_R ~ (+0.23, 0.25, 1.03)
    # Keep the non-striking guard hand smoothly below/outside the 0.50-block Minecraft head cube (chin is at z ~ 1.08).

    # 1. Anticipation coil (t = 0.11s)
    coil = (
        base.copy()
        .move_root(dx=0.01, dy=-0.03, dz=-0.025)
        .turn_pelvis(yaw_deg=-9.0, lean_forward_deg=4.0)
        .turn_spine(yaw_deg=-14.0, lean_forward_deg=5.0)
        .turn_head(yaw_deg=10.0, pitch_up_deg=-2.0)
    )
    coil.solve_arm_ik("R", (0.28, 0.20, 1.04))
    coil.solve_arm_ik("L", (-0.22, 0.48, 1.02))

    # 2. Strike contact apex (t = 0.23s) — angled right-to-center so Shoulder POV sees the entire arm!
    strike = (
        base.copy()
        .move_root(dx=-0.02, dy=0.12, dz=-0.04)
        .turn_pelvis(yaw_deg=14.0, lean_forward_deg=8.0)
        .turn_spine(yaw_deg=22.0, lean_forward_deg=11.0)
        .turn_head(yaw_deg=-12.0, pitch_up_deg=-3.0)
    )
    strike.solve_arm_ik("R", (0.12, 0.92, 1.14), elbow_pole_world=(0.50, -0.15, -0.28))
    strike.solve_arm_ik("L", (-0.32, 0.36, 0.99))

    # 3. Follow-through past the target (t = 0.31s) — drives 0.06+ blocks deeper instead of braking dead!
    follow = (
        base.copy()
        .move_root(dx=-0.03, dy=0.15, dz=-0.045)
        .turn_pelvis(yaw_deg=18.0, lean_forward_deg=10.0)
        .turn_spine(yaw_deg=26.0, lean_forward_deg=13.0)
        .turn_head(yaw_deg=-15.0, pitch_up_deg=-4.0)
    )
    follow.solve_arm_ik("R", (0.08, 0.99, 1.13), elbow_pole_world=(0.48, -0.10, -0.25))
    follow.solve_arm_ik("L", (-0.34, 0.32, 0.98))

    # 4. Mid-recovery catch (t = 0.45s)
    recover = (
        base.copy()
        .move_root(dx=-0.01, dy=0.05, dz=-0.015)
        .turn_pelvis(yaw_deg=6.0, lean_forward_deg=3.0)
        .turn_spine(yaw_deg=8.0, lean_forward_deg=4.0)
        .turn_head(yaw_deg=-5.0, pitch_up_deg=-2.0)
    )
    recover.solve_arm_ik("R", (0.24, 0.46, 1.05))
    recover.solve_arm_ik("L", (-0.24, 0.42, 1.01))

    spec.add_keyframe(0.11, coil, ease="smooth")
    spec.add_keyframe(0.23, strike, ease="snap")
    spec.add_keyframe(0.31, follow, ease="smooth")
    spec.add_keyframe(0.45, recover, ease="smooth")

    # Lock both grounded feet via analytic 2-bone IK so zero foot skating occurs as hips shift and coil!
    spec.lock_foot("L", 0.0, 0.58, blend_out=0.0)
    spec.lock_foot("R", 0.0, 0.58, blend_out=0.0)
    return spec
