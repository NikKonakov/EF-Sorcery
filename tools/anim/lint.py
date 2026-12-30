#!/usr/bin/env python3
"""Ten-gate physics, collision, anatomy, and camera-silhouette validator for Epic Fight clips.

Samples matrix-format animation clips at 120 Hz using Epic Fight's exact linear-position and
normalized-quaternion interpolation, failing with exit code 1 ('PROBLEM ...') when any gate fails.
"""
from __future__ import annotations

import argparse
import json
import math
import os
import sys
from dataclasses import dataclass, field
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Tuple

TOOLS_DIR = Path(__file__).resolve().parents[1]
if str(TOOLS_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLS_DIR))

import clean_animations  # noqa: E402
from anim.rig import (  # noqa: E402
    FOREARM_FIST,
    JOINTS,
    LOWER_LEG,
    Mat4,
    PARENT,
    Pose,
    Vec3,
    clamp,
    extract_elbow_deg,
    extract_knee_deg,
    load_clip_tracks,
    mat_inv_rigid,
    mat_mul,
    mat_pos,
    mat_to_quat,
    mat_transform_point,
    quat_angle_deg,
    sample_track,
    v_add,
    v_dot,
    v_len,
    v_norm,
    v_scale,
    v_sub,
)

MAX_KEYS_PER_SECOND = 60.5
MAX_CLIP_BYTES = 250 * 1024
WALK_SPEED_BPS = 4.32
RUN_SPEED_BPS = 5.61

# Epic Fight default over-the-shoulder combat camera relative to Root horizontal position.
SHOULDER_CAM_OFFSET: Vec3 = (0.45, -2.40, 1.55)


@dataclass
class ClipMetrics:
    duration: float = 0.0
    max_keys: int = 0
    keys_per_second: float = 0.0
    size_bytes: int = 0
    lowest_foot_z: float = 0.0
    peak_left_fist_reach: float = 0.0
    peak_left_fist_time: float = 0.0
    left_hit_window: Optional[Tuple[float, float]] = None
    peak_right_fist_reach: float = 0.0
    peak_right_fist_time: float = 0.0
    right_hit_window: Optional[Tuple[float, float]] = None
    peak_foot_kick_reach: float = 0.0
    peak_foot_kick_time: float = 0.0
    root_travel: Vec3 = (0.0, 0.0, 0.0)
    footfalls_l: List[float] = field(default_factory=list)
    footfalls_r: List[float] = field(default_factory=list)


@dataclass
class LintResult:
    path: str
    errors: List[str] = field(default_factory=list)
    warnings: List[str] = field(default_factory=list)
    metrics: ClipMetrics = field(default_factory=ClipMetrics)

    @property
    def ok(self) -> bool:
        return len(self.errors) == 0


# ---------------------------------------------------------------------------
# 3D Geometry Helpers (OBB Penetration & Segment-to-Segment Distance)
# ---------------------------------------------------------------------------

def obb_penetration(point_world: Vec3, box_world_mat: Mat4, bounds: Tuple[Tuple[float, float], Tuple[float, float], Tuple[float, float]], sphere_radius: float) -> float:
    """Positive penetration depth when a sphere at point_world penetrates an oriented bounding box."""
    inv = mat_inv_rigid(box_world_mat)
    lx, ly, lz = mat_transform_point(inv, point_world)
    (x0, x1), (y0, y1), (z0, z1) = bounds

    # Signed distance outside each slab; <= 0 inside all three slabs.
    dx = max(x0 - lx, 0.0, lx - x1)
    dy = max(y0 - ly, 0.0, ly - y1)
    dz = max(z0 - lz, 0.0, lz - z1)
    outside_dist = math.sqrt(dx * dx + dy * dy + dz * dz)
    if outside_dist > 0.0:
        return max(0.0, sphere_radius - outside_dist)

    # Point center is strictly inside the box: depth to nearest face + sphere_radius.
    inside_face = min(lx - x0, x1 - lx, ly - y0, y1 - ly, lz - z0, z1 - lz)
    return sphere_radius + inside_face


def segment_segment_distance(p1: Vec3, q1: Vec3, p2: Vec3, q2: Vec3) -> float:
    """Shortest 3D distance between line segments [p1, q1] and [p2, q2]."""
    d1 = v_sub(q1, p1)
    d2 = v_sub(q2, p2)
    r = v_sub(p1, p2)
    a = v_dot(d1, d1)
    e = v_dot(d2, d2)
    f = v_dot(d2, r)

    if a <= 1e-10 and e <= 1e-10:
        return v_len(r)
    if a <= 1e-10:
        s = 0.0
        t = clamp(f / e, 0.0, 1.0)
    else:
        c = v_dot(d1, r)
        if e <= 1e-10:
            t = 0.0
            s = clamp(-c / a, 0.0, 1.0)
        else:
            b = v_dot(d1, d2)
            denom = a * e - b * b
            s = clamp((b * f - c * e) / denom, 0.0, 1.0) if abs(denom) > 1e-10 else 0.0
            t = (b * s + f) / e
            if t < 0.0:
                t = 0.0
                s = clamp(-c / a, 0.0, 1.0)
            elif t > 1.0:
                t = 1.0
                s = clamp((b - c) / a, 0.0, 1.0)

    c1 = v_add(p1, v_scale(d1, s))
    c2 = v_add(p2, v_scale(d2, t))
    return v_len(v_sub(c1, c2))


def ray_box_hit(ray_origin: Vec3, ray_target: Vec3, box_world_mat: Mat4, bounds: Tuple[Tuple[float, float], Tuple[float, float], Tuple[float, float]]) -> bool:
    """True when the segment [ray_origin, ray_target] passes through the oriented box before reaching ray_target."""
    inv = mat_inv_rigid(box_world_mat)
    o = mat_transform_point(inv, ray_origin)
    tgt = mat_transform_point(inv, ray_target)
    d = v_sub(tgt, o)
    t_min, t_max = 0.0, 0.96  # Stop slightly before the target point itself.
    for axis in range(3):
        lo, hi = bounds[axis]
        if abs(d[axis]) < 1e-9:
            if o[axis] < lo or o[axis] > hi:
                return False
        else:
            inv_d = 1.0 / d[axis]
            t1 = (lo - o[axis]) * inv_d
            t2 = (hi - o[axis]) * inv_d
            if t1 > t2:
                t1, t2 = t2, t1
            t_min = max(t_min, t1)
            t_max = min(t_max, t2)
            if t_min > t_max:
                return False
    return True


# Core OBBs slightly inset from BodyShape.java outer visual bounds so natural boxing guard touch is allowed
# while real penetration inside the skull or ribcage (> 0.02 blocks) is deterministically caught.
HEAD_CORE_BOUNDS = ((-0.21, 0.21), (0.04, 0.45), (-0.21, 0.21))
CHEST_CORE_BOUNDS = ((-0.21, 0.21), (0.03, 0.36), (-0.11, 0.11))
TORSO_CORE_BOUNDS = ((-0.20, 0.20), (-0.02, 0.16), (-0.11, 0.11))


# ---------------------------------------------------------------------------
# Boundary Comparison Helper
# ---------------------------------------------------------------------------

def max_pose_boundary_mismatch(pose_a: Pose, pose_b: Pose, check_horizontal_root: bool) -> Tuple[float, str]:
    """Compares two poses across Root height/rotation and all child joints in local space."""
    worst_err = 0.0
    worst_joint = "Root"

    # Root height (Z) and Root orientation always have to line up; horizontal XY only in loops.
    pa_root = mat_pos(pose_a.local["Root"])
    pb_root = mat_pos(pose_b.local["Root"])
    dz = abs(pa_root[2] - pb_root[2])
    if check_horizontal_root:
        d_root = v_len(v_sub(pa_root, pb_root))
    else:
        d_root = dz
    rot_root_blocks = math.radians(quat_angle_deg(mat_to_quat(pose_a.local["Root"]), mat_to_quat(pose_b.local["Root"]))) * 0.45
    root_err = max(d_root, rot_root_blocks)
    if root_err > worst_err:
        worst_err = root_err
        worst_joint = "Root"

    # Compare world positions of every limb joint when Root horizontal XY is aligned at (0, 0, z).
    aligned_a = pose_a.copy()
    aligned_b = pose_b.copy()
    if not check_horizontal_root:
        aligned_a.local["Root"][0][3] = 0.0
        aligned_a.local["Root"][1][3] = 0.0
        aligned_b.local["Root"][0][3] = 0.0
        aligned_b.local["Root"][1][3] = 0.0

    wa = aligned_a.world_matrices()
    wb = aligned_b.world_matrices()
    for j in JOINTS:
        if j in ("Root", "Knee_R", "Knee_L", "Elbow_R", "Elbow_L"):
            continue
        dist = v_len(v_sub(mat_pos(wa[j]), mat_pos(wb[j])))
        if dist > worst_err:
            worst_err = dist
            worst_joint = j
    for side in ("L", "R"):
        f_dist = v_len(v_sub(aligned_a.foot_world(side, wa), aligned_b.foot_world(side, wb)))
        if f_dist > worst_err:
            worst_err = f_dist
            worst_joint = f"Foot_{side}"
        h_dist = v_len(v_sub(aligned_a.fist_world(side, wa), aligned_b.fist_world(side, wb)))
        if h_dist > worst_err:
            worst_err = h_dist
            worst_joint = f"Fist_{side}"
    return worst_err, worst_joint


# ---------------------------------------------------------------------------
# Main 10-Gate Validator
# ---------------------------------------------------------------------------

def lint_clip(
    clip_path: os.PathLike | str,
    kind: str = "strike",
    expect_start: Optional[Pose] = None,
    expect_end: Optional[Pose] = None,
    max_foot_slip: float = 0.038,
) -> LintResult:
    """Runs all ten physics, anatomy, format, and silhouette checks on one clip file."""
    p = Path(clip_path)
    res = LintResult(path=str(p))
    if not p.is_file():
        res.errors.append(f"{p.name}: file does not exist")
        return res

    raw_text = p.read_text(encoding="utf-8")
    res.metrics.size_bytes = p.stat().st_size
    if res.metrics.size_bytes > MAX_CLIP_BYTES:
        res.errors.append(
            f"{p.name}: {res.metrics.size_bytes / 1024:.1f} KB exceeds the {MAX_CLIP_BYTES // 1024} KB clip limit"
        )

    try:
        raw_json = json.loads(raw_text)
    except json.JSONDecodeError as exc:
        res.errors.append(f"{p.name}: invalid JSON ({exc})")
        return res

    if str(raw_json.get("format", "matrix")).lower() != "matrix":
        res.errors.append(f"{p.name}: unsupported clip format '{raw_json.get('format')}' (must be matrix)")
        return res

    # Gate 1: clean_animations format cleanliness & track structure.
    working_copy = json.loads(raw_text)
    try:
        clean_notes = clean_animations.clean(working_copy)
    except ValueError as exc:
        res.errors.append(f"{p.name}: clean_animations structural error ({exc})")
        return res
    cleaned_text = clean_animations.dump(working_copy)
    if clean_notes or cleaned_text != raw_text:
        res.errors.append(
            f"{p.name}: clip is not clean ({'; '.join(clean_notes) or 'formatting differs from clean_animations.py'})"
        )

    tracks = load_clip_tracks(p)
    missing = [j for j in JOINTS if j not in tracks]
    if "Root" in missing:
        res.errors.append(f"{p.name}: missing Root track")
        return res
    if missing:
        res.warnings.append(f"{p.name}: missing tracks default to rest pose: {', '.join(missing)}")

    duration = max(times[-1] for times, _ in tracks.values())
    max_keys = max(len(times) for times, _ in tracks.values())
    density = (max_keys - 1) / duration if duration > 0 else 0.0
    res.metrics.duration = duration
    res.metrics.max_keys = max_keys
    res.metrics.keys_per_second = density

    if density > MAX_KEYS_PER_SECOND:
        res.errors.append(f"{p.name}: {density:.1f} keys/s exceeds 60 keys/s limit")

    # Sample clip at 120 Hz.
    hz = 120
    steps = max(2, int(round(duration * hz)))
    dt = duration / steps

    poses: List[Pose] = []
    worlds: List[Dict[str, Mat4]] = []
    times: List[float] = []
    fallback_pose = Pose.neutral_bind()
    for i in range(steps + 1):
        t = duration * i / steps
        times.append(t)
        pose = Pose.from_tracks(tracks, t, fallback=fallback_pose)
        poses.append(pose)
        worlds.append(pose.world_matrices())

    # Gate 2: Start and End Boundary Pose Continuity.
    is_loop = kind in ("idle", "walk", "run", "sneak", "loop")
    if expect_start is not None:
        err0, j0 = max_pose_boundary_mismatch(poses[0], expect_start, check_horizontal_root=is_loop)
        if err0 > 0.035:
            res.errors.append(f"{p.name}: start pose at t=0.000s diverges from expected stance by {err0:.3f} blocks at {j0}")
    if expect_end is not None:
        err1, j1 = max_pose_boundary_mismatch(poses[-1], expect_end, check_horizontal_root=is_loop)
        if err1 > 0.035:
            res.errors.append(f"{p.name}: end pose at t={duration:.3f}s diverges from expected stance by {err1:.3f} blocks at {j1}")
    if is_loop and expect_start is None and expect_end is None:
        err_loop, j_loop = max_pose_boundary_mismatch(poses[0], poses[-1], check_horizontal_root=True)
        if err_loop > 0.035:
            res.errors.append(f"{p.name}: loop start and end diverge by {err_loop:.3f} blocks at {j_loop}")

    # Track worst violations across the whole timeline so error output stays concise and exact.
    worst_collision: Optional[Tuple[float, str]] = None
    worst_collision_depth = 0.0

    worst_knee_violation: Optional[str] = None
    worst_elbow_violation: Optional[str] = None
    worst_snap_violation: Optional[str] = None
    worst_floor_violation: Optional[str] = None

    lowest_foot_z = float("inf")
    reach_l: List[Tuple[float, float]] = []
    reach_r: List[Tuple[float, float]] = []
    reach_kick: List[Tuple[float, float, str]] = []

    foot_ground_pos: Dict[str, List[Vec3]] = {"L": [], "R": []}
    floor_speed = WALK_SPEED_BPS if kind == "walk" else (RUN_SPEED_BPS if kind == "run" else 0.0)

    chest_yaws: List[float] = []

    for idx, (t, pose, w) in enumerate(zip(times, poses, worlds)):
        root_p = mat_pos(w["Root"])
        chest_fwd = (w["Chest"][0][2], w["Chest"][1][2])
        chest_yaws.append(math.degrees(math.atan2(-chest_fwd[0], -chest_fwd[1])))

        # Gate 3: Self-collision (Fists & Forearms vs Head / Chest / Torso OBBs, plus Forearm-vs-Forearm).
        forearm_segs: Dict[str, Tuple[Vec3, Vec3]] = {}
        for side in ("L", "R"):
            elbow_p = mat_pos(w[f"Hand_{side}"])
            fist_p = pose.fist_world(side, w)
            mid_forearm = mat_transform_point(w[f"Hand_{side}"], (0.0, 0.20, 0.0))
            forearm_segs[side] = (elbow_p, fist_p)

            for label, pt, rad in ((f"Fist_{side}", fist_p, 0.038), (f"Forearm_{side}", mid_forearm, 0.030)):
                for box_name, bounds in (("Head", HEAD_CORE_BOUNDS), ("Chest", CHEST_CORE_BOUNDS), ("Torso", TORSO_CORE_BOUNDS)):
                    depth = obb_penetration(pt, w[box_name], bounds, rad)
                    if depth > 0.018 and depth > worst_collision_depth:
                        worst_collision_depth = depth
                        worst_collision = (t, f"{label} penetrates {box_name} by {depth:.3f} blocks at t={t:.3f}s")

        arm_dist = segment_segment_distance(
            forearm_segs["L"][0], forearm_segs["L"][1],
            forearm_segs["R"][0], forearm_segs["R"][1],
        )
        if arm_dist < 0.070 and (0.070 - arm_dist) > worst_collision_depth:
            worst_collision_depth = 0.070 - arm_dist
            worst_collision = (t, f"Left and right forearms intersect (center distance {arm_dist:.3f} blocks) at t={t:.3f}s")

        # Gate 4: Anatomical Hinge Limits (no backward knees or elbows).
        for side in ("L", "R"):
            k_deg = extract_knee_deg(pose.local[f"Leg_{side}"])
            if (k_deg < -2.5 or k_deg > 132.5) and worst_knee_violation is None:
                worst_knee_violation = f"Leg_{side} knee angle {k_deg:.1f} deg outside [-2.5, 132.5] deg at t={t:.3f}s"
            e_deg = extract_elbow_deg(pose.local[f"Hand_{side}"])
            if (e_deg < -3.5 or e_deg > 126.5) and worst_elbow_violation is None:
                worst_elbow_violation = f"Hand_{side} elbow angle {e_deg:.1f} deg outside [-3.5, 126.5] deg at t={t:.3f}s"

        # Gate 5: Floor penetration & Reach collection.
        for side in ("L", "R"):
            f_pos = pose.foot_world(side, w)
            lowest_foot_z = min(lowest_foot_z, f_pos[2])
            foot_ground_pos[side].append((f_pos[0], f_pos[1] - floor_speed * t, f_pos[2]))
            if f_pos[2] < -0.060 and worst_floor_violation is None:
                worst_floor_violation = f"Foot_{side} sinks below floor (z={f_pos[2]:+.3f} blocks) at t={t:.3f}s"
            if f_pos[2] > 0.35:
                reach_kick.append((f_pos[1] - root_p[1], t, side))

            fist_p = pose.fist_world(side, w)
            if fist_p[2] < -0.035 and worst_floor_violation is None:
                worst_floor_violation = f"Fist_{side} sinks into floor (z={fist_p[2]:+.3f} blocks) at t={t:.3f}s"
            if side == "L":
                reach_l.append((fist_p[1] - root_p[1], t))
            else:
                reach_r.append((fist_p[1] - root_p[1], t))

        # Gate 6: Single-frame angular snap check (scaled to 1/60s equivalent, stratified by limb inertia).
        if idx > 0 and worst_snap_violation is None:
            prev_pose = poses[idx - 1]
            airborne = foot_ground_pos["L"][-1][2] > 0.08 and foot_ground_pos["R"][-1][2] > 0.08
            joint_limits = (
                ("Root", 18.0),
                ("Torso", 18.0),
                ("Chest", 20.0),
                ("Head", 24.0),
                ("Thigh_L", 32.0 if airborne else 23.0),
                ("Thigh_R", 32.0 if airborne else 23.0),
                ("Leg_L", 40.0 if airborne else 32.0),
                ("Leg_R", 40.0 if airborne else 32.0),
                ("Arm_L", 46.0),
                ("Arm_R", 46.0),
                ("Hand_L", 48.0),
                ("Hand_R", 48.0),
            )
            for j, limit_deg_per_60hz in joint_limits:
                ang = quat_angle_deg(mat_to_quat(prev_pose.local[j]), mat_to_quat(pose.local[j]))
                per_60 = ang * ((1.0 / 60.0) / dt)
                if per_60 > limit_deg_per_60hz:
                    worst_snap_violation = (
                        f"{j} snaps {per_60:.1f} deg per 60Hz frame (limit {limit_deg_per_60hz:.0f} deg) at t={t:.3f}s"
                    )
                    break

    if worst_collision is not None:
        res.errors.append(f"{p.name}: {worst_collision[1]}")
    if worst_knee_violation is not None:
        res.errors.append(f"{p.name}: {worst_knee_violation}")
    if worst_elbow_violation is not None:
        res.errors.append(f"{p.name}: {worst_elbow_violation}")
    if worst_floor_violation is not None:
        res.errors.append(f"{p.name}: {worst_floor_violation}")
    if worst_snap_violation is not None:
        res.errors.append(f"{p.name}: {worst_snap_violation}")

    res.metrics.lowest_foot_z = 0.0 if lowest_foot_z == float("inf") else lowest_foot_z

    # Gate 7: Planted Foot Skating & Footfall Detection.
    min_plant_samples = max(4, int(round(0.075 * hz)))
    for side in ("L", "R"):
        pts = foot_ground_pos[side]
        i = 0
        footfalls: List[float] = []
        while i < len(pts):
            if pts[i][2] <= 0.018:
                j = i
                while j + 1 < len(pts) and pts[j + 1][2] <= 0.022:
                    j += 1
                if i == 0 or pts[i - 1][2] > 0.018:
                    footfalls.append(round(times[i], 3))
                if j - i >= min_plant_samples:
                    anchor_x, anchor_y, _ = pts[i]
                    slip = max(math.hypot(pt[0] - anchor_x, pt[1] - anchor_y) for pt in pts[i : j + 1])
                    if slip > max_foot_slip:
                        res.errors.append(
                            f"{p.name}: Foot_{side} skates {slip:.3f} blocks while planted on floor "
                            f"({times[i]:.3f}s..{times[j]:.3f}s, limit {max_foot_slip:.3f})"
                        )
                i = j + 1
            else:
                i += 1
        if side == "L":
            res.metrics.footfalls_l = footfalls
        else:
            res.metrics.footfalls_r = footfalls

    # Gate 8: Balance Plumb-Line in Idle / Recovery Frame.
    for check_label, frame_idx in (("start", 0), ("end", len(poses) - 1)):
        fl = foot_ground_pos["L"][frame_idx]
        fr = foot_ground_pos["R"][frame_idx]
        if fl[2] <= 0.05 and fr[2] <= 0.05:
            root_xy = mat_pos(worlds[frame_idx]["Root"])
            min_x, max_x = min(fl[0], fr[0]) - 0.16, max(fl[0], fr[0]) + 0.16
            if root_xy[0] < min_x or root_xy[0] > max_x:
                res.warnings.append(
                    f"{p.name}: hips at {check_label} (x={root_xy[0]:+.2f}) lean sideways outside foot support "
                    f"[{fl[0]:+.2f}, {fr[0]:+.2f}]"
                )

    # Compute strike reach & hit windows.
    if reach_l:
        best_l, time_l = max(reach_l, key=lambda x: x[0])
        res.metrics.peak_left_fist_reach = best_l
        res.metrics.peak_left_fist_time = time_l
        near_l = [t for val, t in reach_l if val >= 0.88 * best_l] if best_l > 0.25 else []
        if near_l:
            res.metrics.left_hit_window = (near_l[0], near_l[-1])

    if reach_r:
        best_r, time_r = max(reach_r, key=lambda x: x[0])
        res.metrics.peak_right_fist_reach = best_r
        res.metrics.peak_right_fist_time = time_r
        near_r = [t for val, t in reach_r if val >= 0.88 * best_r] if best_r > 0.25 else []
        if near_r:
            res.metrics.right_hit_window = (near_r[0], near_r[-1])

    if reach_kick:
        best_k, time_k, _ = max(reach_kick, key=lambda x: x[0])
        res.metrics.peak_foot_kick_reach = best_k
        res.metrics.peak_foot_kick_time = time_k

    r0 = mat_pos(worlds[0]["Root"])
    r1 = mat_pos(worlds[-1]["Root"])
    res.metrics.root_travel = v_sub(r1, r0)

    # Gate 9 & 10: Strike Kinetic Chain + Over-the-Shoulder Camera Silhouette Occlusion.
    if kind == "strike":
        # Unwrap chest yaw range to ensure trunk participates in the blow instead of staying frozen.
        unwrapped = [chest_yaws[0]]
        for y in chest_yaws[1:]:
            diff = (y - unwrapped[-1] + 180.0) % 360.0 - 180.0
            unwrapped.append(unwrapped[-1] + diff)
        yaw_span = max(unwrapped) - min(unwrapped)
        chest_lean_span = max(w["Chest"][2][1] for w in worlds) - min(w["Chest"][2][1] for w in worlds)
        if yaw_span < 5.0 and chest_lean_span < 0.06:
            res.errors.append(
                f"{p.name}: frozen trunk in strike clip (chest yaw span {yaw_span:.1f} deg); "
                f"hips and chest must drive the blow"
            )

        # Determine primary striking effector (left fist, right fist, or airborne kick foot).
        best_strike_val = res.metrics.peak_left_fist_reach
        best_strike_t = res.metrics.peak_left_fist_time
        strike_getter = lambda idx_s: poses[idx_s].fist_world("L", worlds[idx_s])
        strike_name = "Fist_L"

        if res.metrics.peak_right_fist_reach > best_strike_val:
            best_strike_val = res.metrics.peak_right_fist_reach
            best_strike_t = res.metrics.peak_right_fist_time
            strike_getter = lambda idx_s: poses[idx_s].fist_world("R", worlds[idx_s])
            strike_name = "Fist_R"

        if res.metrics.peak_foot_kick_reach > best_strike_val:
            best_strike_val = res.metrics.peak_foot_kick_reach
            best_strike_t = res.metrics.peak_foot_kick_time
            kick_side = max(reach_kick, key=lambda x: x[0])[2]
            strike_getter = lambda idx_s, ks=kick_side: poses[idx_s].foot_world(ks, worlds[idx_s])
            strike_name = f"Foot_{kick_side}"

        peak_idx = min(range(len(times)), key=lambda i: abs(times[i] - best_strike_t))
        w_peak = worlds[peak_idx]
        root_peak = mat_pos(w_peak["Root"])
        cam_eye = (
            root_peak[0] + SHOULDER_CAM_OFFSET[0],
            root_peak[1] + SHOULDER_CAM_OFFSET[1],
            SHOULDER_CAM_OFFSET[2],
        )
        effector_pt = strike_getter(peak_idx)
        occluded = ray_box_hit(cam_eye, effector_pt, w_peak["Chest"], CHEST_CORE_BOUNDS) or ray_box_hit(
            cam_eye, effector_pt, w_peak["Head"], HEAD_CORE_BOUNDS
        )
        if occluded:
            res.warnings.append(
                f"{p.name}: {strike_name} at peak extension (t={best_strike_t:.3f}s) is occluded behind Chest/Head "
                f"from Epic Fight's over-the-shoulder camera; angle the strike line 15-25 deg open"
            )

    return res


def format_report(res: LintResult) -> str:
    m = res.metrics
    lines = [
        f"{Path(res.path).name}: {'PASS' if res.ok else 'FAIL'} "
        f"(duration={m.duration:.3f}s, keys={m.max_keys} [{m.keys_per_second:.0f}/s], size={m.size_bytes / 1024:.1f}KB)",
        f"  lowest_foot_z={m.lowest_foot_z:+.3f}  root_travel=({m.root_travel[0]:+.2f}, {m.root_travel[1]:+.2f}, {m.root_travel[2]:+.2f})",
    ]
    if m.left_hit_window:
        lines.append(
            f"  Fist_L peak={m.peak_left_fist_reach:.2f} blocks @ {m.peak_left_fist_time:.3f}s "
            f"(hit_window={m.left_hit_window[0]:.3f}..{m.left_hit_window[1]:.3f}s)"
        )
    if m.right_hit_window:
        lines.append(
            f"  Fist_R peak={m.peak_right_fist_reach:.2f} blocks @ {m.peak_right_fist_time:.3f}s "
            f"(hit_window={m.right_hit_window[0]:.3f}..{m.right_hit_window[1]:.3f}s)"
        )
    if m.peak_foot_kick_reach > 0.35:
        lines.append(f"  Kick peak={m.peak_foot_kick_reach:.2f} blocks @ {m.peak_foot_kick_time:.3f}s")
    if m.footfalls_l or m.footfalls_r:
        lines.append(f"  footfalls L={m.footfalls_l} R={m.footfalls_r}")
    for w in res.warnings:
        lines.append(f"WARNING  {w}")
    for e in res.errors:
        lines.append(f"PROBLEM  {e}")
    return "\n".join(lines)


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Ten-gate physics and anatomy validator for Epic Fight clips.")
    parser.add_argument("clips", nargs="+", help="One or more matrix-format clip JSON files.")
    parser.add_argument("--kind", default="strike", choices=("strike", "idle", "walk", "run", "sneak", "skill", "loop"))
    parser.add_argument("--expect-start", default=None, help="Style name (e.g. brawler) or clip path for t=0 pose.")
    parser.add_argument("--expect-end", default=None, help="Style name (e.g. brawler) or clip path for t=end pose.")
    parser.add_argument("--max-foot-slip", type=float, default=0.038, help="Maximum grounded foot slip in blocks.")
    args = parser.parse_args(argv)

    def resolve_pose(spec: Optional[str]) -> Optional[Pose]:
        if not spec:
            return None
        if os.path.isfile(spec):
            return Pose.from_clip(spec, 0.0)
        return Pose.style_stance(spec, 0.0)

    start_pose = resolve_pose(args.expect_start)
    end_pose = resolve_pose(args.expect_end)

    failed = 0
    for clip in args.clips:
        result = lint_clip(
            clip,
            kind=args.kind,
            expect_start=start_pose,
            expect_end=end_pose,
            max_foot_slip=args.max_foot_slip,
        )
        print(format_report(result))
        if not result.ok:
            failed += 1
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
