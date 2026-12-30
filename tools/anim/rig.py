#!/usr/bin/env python3
"""Declarative 20-joint Epic Fight biped rig, C1 spline evaluator, and analytical 2-bone limb IK.

Model-space axes match Epic Fight's matrix clip files:
  +X = right of the character
  +Y = forward (direction the character faces)
  +Z = up (z = 0.0 is the floor)

Every bone points along its local +Y axis from its origin to its child joint.
"""
from __future__ import annotations

import copy
import json
import math
import os
import sys
from dataclasses import dataclass, field
from pathlib import Path
from typing import Callable, Dict, List, Optional, Sequence, Tuple

TOOLS_DIR = Path(__file__).resolve().parents[1]
REPO_ROOT = TOOLS_DIR.parent
LIVING_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "epicfight_sorcery" / "animmodels" / "animations" / "biped" / "living"

if str(TOOLS_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLS_DIR))

import clean_animations  # noqa: E402

Vec3 = Tuple[float, float, float]
Quat = Tuple[float, float, float, float]  # (w, x, y, z)
Mat4 = List[List[float]]

# Parent-first canonical joint order matching Epic Fight's biped armature.
JOINTS: Tuple[str, ...] = (
    "Root",
    "Thigh_R", "Leg_R", "Knee_R",
    "Thigh_L", "Leg_L", "Knee_L",
    "Torso", "Chest", "Head",
    "Shoulder_R", "Arm_R", "Hand_R", "Tool_R", "Elbow_R",
    "Shoulder_L", "Arm_L", "Hand_L", "Tool_L", "Elbow_L",
)

PARENT: Dict[str, Optional[str]] = {
    "Root": None,
    "Thigh_R": "Root", "Leg_R": "Thigh_R", "Knee_R": "Thigh_R",
    "Thigh_L": "Root", "Leg_L": "Thigh_L", "Knee_L": "Thigh_L",
    "Torso": "Root", "Chest": "Torso", "Head": "Chest",
    "Shoulder_R": "Chest", "Arm_R": "Shoulder_R", "Hand_R": "Arm_R", "Tool_R": "Hand_R", "Elbow_R": "Arm_R",
    "Shoulder_L": "Chest", "Arm_L": "Shoulder_L", "Hand_L": "Arm_L", "Tool_L": "Hand_L", "Elbow_L": "Arm_L",
}

BONE_OFFSET: Dict[str, Vec3] = {
    "Root": (0.0, 0.0, 0.68),
    "Thigh_R": (0.125, -0.003, 0.0),
    "Leg_R": (0.0, 0.375, 0.0),
    "Knee_R": (0.0, 0.375, 0.0),
    "Thigh_L": (-0.125, -0.003, 0.0),
    "Leg_L": (0.0, 0.375, 0.0),
    "Knee_L": (0.0, 0.375, 0.0),
    "Torso": (0.0, 0.050, 0.0),
    "Chest": (0.0, 0.300, 0.0),
    "Head": (0.0, 0.400, 0.0),
    "Shoulder_R": (0.0, 0.400, 0.0),
    "Arm_R": (0.0, 0.39386, 0.0),
    "Hand_R": (0.0, 0.300, 0.0),
    "Tool_R": (0.0, 0.272858, 0.0),
    "Elbow_R": (0.0, 0.330, 0.0),
    "Shoulder_L": (0.0, 0.400, 0.0),
    "Arm_L": (0.0, 0.39386, 0.0),
    "Hand_L": (0.0, 0.300, 0.0),
    "Tool_L": (0.0, 0.272858, 0.0),
    "Elbow_L": (0.0, 0.330, 0.0),
}

UPPER_LEG = 0.375
LOWER_LEG = 0.375
UPPER_ARM = 0.300
FOREARM_FIST = 0.355  # Distance along Hand local +Y to the center of the closed fist.
HEAD_TOP = 0.48

MAX_KNEE_DEG = 131.0
MIN_KNEE_IK_DEG = 2.0
MAX_ELBOW_DEG = 125.0
MIN_ELBOW_IK_DEG = 2.0

STYLE_IDLE_FILES: Dict[str, str] = {
    "base": "divergent_fist_b_idle.json",
    "divergent_fist": "divergent_fist_b_idle.json",
    "divergent_fist_b": "divergent_fist_b_idle.json",
    "brawler": "compact_b_idle.json",
    "compact": "compact_b_idle.json",
    "compact_b": "compact_b_idle.json",
    "powerhouse": "planted_b_idle.json",
    "planted": "planted_b_idle.json",
    "planted_b": "planted_b_idle.json",
    "trickster": "loose_b_idle.json",
    "loose": "loose_b_idle.json",
    "loose_b": "loose_b_idle.json",
}


# ---------------------------------------------------------------------------
# Vector, Matrix, and Quaternion Math
# ---------------------------------------------------------------------------

def v_add(a: Vec3, b: Vec3) -> Vec3:
    return (a[0] + b[0], a[1] + b[1], a[2] + b[2])


def v_sub(a: Vec3, b: Vec3) -> Vec3:
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def v_scale(a: Vec3, s: float) -> Vec3:
    return (a[0] * s, a[1] * s, a[2] * s)


def v_dot(a: Vec3, b: Vec3) -> float:
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def v_cross(a: Vec3, b: Vec3) -> Vec3:
    return (
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0],
    )


def v_len(a: Vec3) -> float:
    return math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2])


def v_norm(a: Vec3, fallback: Vec3 = (0.0, 1.0, 0.0)) -> Vec3:
    length = v_len(a)
    if length < 1e-9:
        return fallback
    return (a[0] / length, a[1] / length, a[2] / length)


def v_lerp(a: Vec3, b: Vec3, u: float) -> Vec3:
    return (a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u)


def clamp(value: float, lo: float, hi: float) -> float:
    return lo if value < lo else (hi if value > hi else value)


def mat_identity(pos: Vec3 = (0.0, 0.0, 0.0)) -> Mat4:
    return [
        [1.0, 0.0, 0.0, pos[0]],
        [0.0, 1.0, 0.0, pos[1]],
        [0.0, 0.0, 1.0, pos[2]],
        [0.0, 0.0, 0.0, 1.0],
    ]


def mat_from_flat(flat: Sequence[float]) -> Mat4:
    return [list(flat[0:4]), list(flat[4:8]), list(flat[8:12]), list(flat[12:16])]


def mat_to_flat(m: Mat4) -> List[float]:
    out: List[float] = []
    for r in range(3):
        for c in range(4):
            val = round(m[r][c], 6)
            out.append(0.0 if val == 0.0 else val)
    out.extend([0.0, 0.0, 0.0, 1.0])
    return out


def mat_from_cols(col_x: Vec3, col_y: Vec3, col_z: Vec3, pos: Vec3) -> Mat4:
    return [
        [col_x[0], col_y[0], col_z[0], pos[0]],
        [col_x[1], col_y[1], col_z[1], pos[1]],
        [col_x[2], col_y[2], col_z[2], pos[2]],
        [0.0, 0.0, 0.0, 1.0],
    ]


def mat_col(m: Mat4, c: int) -> Vec3:
    return (m[0][c], m[1][c], m[2][c])


def mat_pos(m: Mat4) -> Vec3:
    return (m[0][3], m[1][3], m[2][3])


def mat_mul(a: Mat4, b: Mat4) -> Mat4:
    return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def mat_inv_rigid(m: Mat4) -> Mat4:
    """Inverse of a rigid (orthonormal rotation + translation) 4x4 matrix."""
    rt = [
        [m[0][0], m[1][0], m[2][0]],
        [m[0][1], m[1][1], m[2][1]],
        [m[0][2], m[1][2], m[2][2]],
    ]
    tx, ty, tz = m[0][3], m[1][3], m[2][3]
    itx = -(rt[0][0] * tx + rt[0][1] * ty + rt[0][2] * tz)
    ity = -(rt[1][0] * tx + rt[1][1] * ty + rt[1][2] * tz)
    itz = -(rt[2][0] * tx + rt[2][1] * ty + rt[2][2] * tz)
    return [
        [rt[0][0], rt[0][1], rt[0][2], itx],
        [rt[1][0], rt[1][1], rt[1][2], ity],
        [rt[2][0], rt[2][1], rt[2][2], itz],
        [0.0, 0.0, 0.0, 1.0],
    ]


def mat_transform_point(m: Mat4, p: Vec3) -> Vec3:
    return (
        m[0][0] * p[0] + m[0][1] * p[1] + m[0][2] * p[2] + m[0][3],
        m[1][0] * p[0] + m[1][1] * p[1] + m[1][2] * p[2] + m[1][3],
        m[2][0] * p[0] + m[2][1] * p[1] + m[2][2] * p[2] + m[2][3],
    )


def mat_transform_dir(m: Mat4, d: Vec3) -> Vec3:
    return (
        m[0][0] * d[0] + m[0][1] * d[1] + m[0][2] * d[2],
        m[1][0] * d[0] + m[1][1] * d[1] + m[1][2] * d[2],
        m[2][0] * d[0] + m[2][1] * d[1] + m[2][2] * d[2],
    )


def mat_to_quat(m: Mat4) -> Quat:
    trace = m[0][0] + m[1][1] + m[2][2]
    if trace > 0.0:
        s = math.sqrt(trace + 1.0) * 2.0
        q = (0.25 * s, (m[2][1] - m[1][2]) / s, (m[0][2] - m[2][0]) / s, (m[1][0] - m[0][1]) / s)
    elif m[0][0] > m[1][1] and m[0][0] > m[2][2]:
        s = math.sqrt(1.0 + m[0][0] - m[1][1] - m[2][2]) * 2.0
        q = ((m[2][1] - m[1][2]) / s, 0.25 * s, (m[0][1] + m[1][0]) / s, (m[0][2] + m[2][0]) / s)
    elif m[1][1] > m[2][2]:
        s = math.sqrt(1.0 + m[1][1] - m[0][0] - m[2][2]) * 2.0
        q = ((m[0][2] - m[2][0]) / s, (m[0][1] + m[1][0]) / s, 0.25 * s, (m[1][2] + m[2][1]) / s)
    else:
        s = math.sqrt(1.0 + m[2][2] - m[0][0] - m[1][1]) * 2.0
        q = ((m[1][0] - m[0][1]) / s, (m[0][2] + m[2][0]) / s, (m[1][2] + m[2][1]) / s, 0.25 * s)
    return quat_norm(q)


def quat_norm(q: Quat) -> Quat:
    n = math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3])
    if n < 1e-12:
        return (1.0, 0.0, 0.0, 0.0)
    return (q[0] / n, q[1] / n, q[2] / n, q[3] / n)


def quat_mul(a: Quat, b: Quat) -> Quat:
    aw, ax, ay, az = a
    bw, bx, by, bz = b
    return quat_norm((
        aw * bw - ax * bx - ay * by - az * bz,
        aw * bx + ax * bw + ay * bz - az * by,
        aw * by - ax * bz + ay * bw + az * bx,
        aw * bz + ax * by - ay * bx + az * bw,
    ))


def quat_axis_angle(axis: Vec3, deg: float) -> Quat:
    ax = v_norm(axis)
    half = math.radians(deg) * 0.5
    s = math.sin(half)
    return (math.cos(half), ax[0] * s, ax[1] * s, ax[2] * s)


def quat_nlerp(qa: Quat, qb: Quat, u: float) -> Quat:
    """Normalized linear blend matching Epic Fight's keyframe sampler."""
    if qa[0] * qb[0] + qa[1] * qb[1] + qa[2] * qb[2] + qa[3] * qb[3] < 0.0:
        qb = (-qb[0], -qb[1], -qb[2], -qb[3])
    return quat_norm((
        qa[0] + (qb[0] - qa[0]) * u,
        qa[1] + (qb[1] - qa[1]) * u,
        qa[2] + (qb[2] - qa[2]) * u,
        qa[3] + (qb[3] - qa[3]) * u,
    ))


def quat_angle_deg(qa: Quat, qb: Quat) -> float:
    dot = abs(qa[0] * qb[0] + qa[1] * qb[1] + qa[2] * qb[2] + qa[3] * qb[3])
    return math.degrees(2.0 * math.acos(clamp(dot, 0.0, 1.0)))


def quat_to_mat(q: Quat, pos: Vec3 = (0.0, 0.0, 0.0)) -> Mat4:
    w, x, y, z = quat_norm(q)
    return [
        [1.0 - 2.0 * (y * y + z * z), 2.0 * (x * y - z * w), 2.0 * (x * z + y * w), pos[0]],
        [2.0 * (x * y + z * w), 1.0 - 2.0 * (x * x + z * z), 2.0 * (y * z - x * w), pos[1]],
        [2.0 * (x * z - y * w), 2.0 * (y * z + x * w), 1.0 - 2.0 * (x * x + y * y), pos[2]],
        [0.0, 0.0, 0.0, 1.0],
    ]


def blend_mat(ma: Mat4, mb: Mat4, u: float) -> Mat4:
    qa, qb = mat_to_quat(ma), mat_to_quat(mb)
    pos = v_lerp(mat_pos(ma), mat_pos(mb), u)
    return quat_to_mat(quat_nlerp(qa, qb, u), pos)


# ---------------------------------------------------------------------------
# Easing Functions (C1 / C2 Smooth Martial-Arts Timing)
# ---------------------------------------------------------------------------

def ease_quintic(u: float) -> float:
    """Zero velocity and zero acceleration at both ends."""
    u = clamp(u, 0.0, 1.0)
    return u * u * u * (u * (u * 6.0 - 15.0) + 10.0)


def ease_coil_in(u: float) -> float:
    """Slow build-up accelerating sharply into the strike release."""
    u = clamp(u, 0.0, 1.0)
    return u * u * u


def ease_snap_out(u: float) -> float:
    """Explosive initial velocity settling cleanly at the strike apex."""
    u = clamp(u, 0.0, 1.0)
    inv = 1.0 - u
    return 1.0 - inv * inv * inv * inv


def ease_linear(u: float) -> float:
    return clamp(u, 0.0, 1.0)


EASINGS: Dict[str, Callable[[float], float]] = {
    "smooth": ease_quintic,
    "quintic": ease_quintic,
    "coil": ease_coil_in,
    "snap": ease_snap_out,
    "linear": ease_linear,
}


# ---------------------------------------------------------------------------
# Skinning Helper Joint Formulas (Exact Epic Fight Biped Mesh Helpers)
# ---------------------------------------------------------------------------

def make_knee_local(knee_flex_rad: float) -> Mat4:
    clamped = clamp(knee_flex_rad, 0.0, math.radians(MAX_KNEE_DEG))
    y_off = UPPER_LEG + 0.125 * math.tan(clamped * 0.5)
    return [
        [1.0, 0.0, 0.0, 0.0],
        [0.0, 0.0, -1.0, y_off],
        [0.0, 1.0, 0.0, 0.0],
        [0.0, 0.0, 0.0, 1.0],
    ]


def make_elbow_local(elbow_flex_rad: float) -> Mat4:
    clamped = clamp(elbow_flex_rad, 0.0, math.radians(MAX_ELBOW_DEG))
    y_off = 0.330 + 0.125 * math.tan(clamped * 0.5)
    return [
        [-1.0, 0.0, 0.0, 0.0],
        [0.0, 0.0, -1.0, y_off],
        [0.0, -1.0, 0.0, 0.0],
        [0.0, 0.0, 0.0, 1.0],
    ]


def extract_knee_deg(leg_local: Mat4) -> float:
    """Positive degrees = anatomical backward knee bend; negative = hyperextension."""
    return math.degrees(math.atan2(leg_local[1][2], leg_local[1][1]))


def extract_elbow_deg(hand_local: Mat4) -> float:
    """Positive degrees = anatomical forward elbow bend; negative = hyperextension."""
    return math.degrees(math.atan2(-hand_local[1][2], hand_local[1][1]))


def make_leg_hinge_local(knee_deg: float) -> Mat4:
    deg = clamp(knee_deg, 0.0, MAX_KNEE_DEG)
    rad = math.radians(deg)
    c, s = math.cos(rad), math.sin(rad)
    return [
        [1.0, 0.0, 0.0, 0.0],
        [0.0, c, s, UPPER_LEG],
        [0.0, -s, c, 0.0],
        [0.0, 0.0, 0.0, 1.0],
    ]


def make_hand_hinge_local(elbow_deg: float) -> Mat4:
    deg = clamp(elbow_deg, 0.0, MAX_ELBOW_DEG)
    rad = math.radians(deg)
    c, s = math.cos(rad), math.sin(rad)
    return [
        [1.0, 0.0, 0.0, 0.0],
        [0.0, c, -s, UPPER_ARM],
        [0.0, s, c, 0.0],
        [0.0, 0.0, 0.0, 1.0],
    ]


# ---------------------------------------------------------------------------
# Clip Sampling Utility
# ---------------------------------------------------------------------------

def load_clip_tracks(path: os.PathLike | str) -> Dict[str, Tuple[List[float], List[Mat4]]]:
    data = json.loads(Path(path).read_text(encoding="utf-8"))
    tracks: Dict[str, Tuple[List[float], List[Mat4]]] = {}
    for entry in data.get("animation", []):
        name = entry["name"]
        if name in PARENT:
            tracks[name] = (
                [float(t) for t in entry["time"]],
                [mat_from_flat(m) for m in entry["transform"]],
            )
    return tracks


def sample_track(track: Tuple[List[float], List[Mat4]], t: float) -> Mat4:
    times, mats = track
    if t <= times[0]:
        return copy.deepcopy(mats[0])
    if t >= times[-1]:
        return copy.deepcopy(mats[-1])
    hi = 1
    lo_idx = 0
    hi_idx = len(times) - 1
    while lo_idx + 1 < hi_idx:
        mid = (lo_idx + hi_idx) // 2
        if times[mid] <= t:
            lo_idx = mid
        else:
            hi_idx = mid
    hi = hi_idx
    span = times[hi] - times[lo_idx]
    u = (t - times[lo_idx]) / span if span > 1e-9 else 0.0
    return blend_mat(mats[lo_idx], mats[hi], u)


# ---------------------------------------------------------------------------
# Full Biped Pose & Analytical 2-Bone IK
# ---------------------------------------------------------------------------

class Pose:
    """Complete 20-joint local pose with world kinematics and analytical limb IK."""

    def __init__(self, local_mats: Dict[str, Mat4]):
        self.local: Dict[str, Mat4] = {j: copy.deepcopy(local_mats[j]) for j in JOINTS}

    def copy(self) -> "Pose":
        return Pose(self.local)

    @classmethod
    def neutral_bind(cls) -> "Pose":
        mats: Dict[str, Mat4] = {}
        # Root local +Y points up (+Z in world), local -Z points forward (+Y in world), local +X points right (+X in world).
        mats["Root"] = mat_from_cols((1.0, 0.0, 0.0), (0.0, 0.0, 1.0), (0.0, -1.0, 0.0), (0.0, 0.0, 0.72))
        for j in JOINTS:
            if j != "Root":
                mats[j] = mat_identity(BONE_OFFSET[j])
        # Default thighs point downward in world (-Z), which in Root space is local -Y.
        mats["Thigh_R"] = mat_from_cols((1.0, 0.0, 0.0), (0.0, -1.0, 0.0), (0.0, 0.0, -1.0), BONE_OFFSET["Thigh_R"])
        mats["Thigh_L"] = mat_from_cols((1.0, 0.0, 0.0), (0.0, -1.0, 0.0), (0.0, 0.0, -1.0), BONE_OFFSET["Thigh_L"])
        mats["Shoulder_R"] = mat_from_cols((0.0, 0.0, 1.0), (1.0, 0.0, 0.0), (0.0, 1.0, 0.0), BONE_OFFSET["Shoulder_R"])
        mats["Shoulder_L"] = mat_from_cols((0.0, 0.0, -1.0), (-1.0, 0.0, 0.0), (0.0, 1.0, 0.0), BONE_OFFSET["Shoulder_L"])
        mats["Arm_R"] = mat_from_cols((0.0, 1.0, 0.0), (-1.0, 0.0, 0.0), (0.0, 0.0, 1.0), BONE_OFFSET["Arm_R"])
        mats["Arm_L"] = mat_from_cols((0.0, -1.0, 0.0), (1.0, 0.0, 0.0), (0.0, 0.0, 1.0), BONE_OFFSET["Arm_L"])
        mats["Leg_R"] = make_leg_hinge_local(8.0)
        mats["Leg_L"] = make_leg_hinge_local(8.0)
        mats["Hand_R"] = make_hand_hinge_local(25.0)
        mats["Hand_L"] = make_hand_hinge_local(25.0)
        mats["Tool_R"] = mat_from_cols((1.0, 0.0, 0.0), (0.0, -1.0, 0.0), (0.0, 0.0, -1.0), BONE_OFFSET["Tool_R"])
        mats["Tool_L"] = mat_from_cols((1.0, 0.0, 0.0), (0.0, -1.0, 0.0), (0.0, 0.0, -1.0), BONE_OFFSET["Tool_L"])
        pose = cls(mats)
        pose.sync_skin_helpers()
        return pose

    @classmethod
    def from_tracks(
        cls,
        tracks: Dict[str, Tuple[List[float], List[Mat4]]],
        t: float = 0.0,
        fallback: Optional["Pose"] = None,
    ) -> "Pose":
        fb = fallback if fallback is not None else cls.neutral_bind()
        mats: Dict[str, Mat4] = {}
        for j in JOINTS:
            mats[j] = sample_track(tracks[j], t) if j in tracks else fb.local[j]
        return cls(mats)

    @classmethod
    def from_clip(cls, path: os.PathLike | str, t: float = 0.0) -> "Pose":
        tracks = load_clip_tracks(path)
        return cls.from_tracks(tracks, t=t)

    @classmethod
    def style_stance(cls, style: str, t: float = 0.0) -> "Pose":
        key = style.strip().lower()
        filename = STYLE_IDLE_FILES.get(key)
        if filename is None:
            raise ValueError(f"Unknown style '{style}'. Expected one of: {sorted(STYLE_IDLE_FILES)}")
        clip_path = LIVING_DIR / filename
        if not clip_path.is_file():
            return cls.neutral_bind()
        return cls.from_clip(clip_path, t=t)

    def sync_skin_helpers(self) -> "Pose":
        """Recomputes Knee_R/L and Elbow_R/L from current knee and elbow hinge angles."""
        for side in ("R", "L"):
            knee_rad = math.radians(clamp(extract_knee_deg(self.local[f"Leg_{side}"]), 0.0, MAX_KNEE_DEG))
            self.local[f"Knee_{side}"] = make_knee_local(knee_rad)
            elbow_rad = math.radians(clamp(extract_elbow_deg(self.local[f"Hand_{side}"]), 0.0, MAX_ELBOW_DEG))
            self.local[f"Elbow_{side}"] = make_elbow_local(elbow_rad)
        return self

    def world_matrices(self) -> Dict[str, Mat4]:
        world: Dict[str, Mat4] = {}
        for j in JOINTS:
            parent = PARENT[j]
            world[j] = self.local[j] if parent is None else mat_mul(world[parent], self.local[j])
        return world

    def foot_world(self, side: str, world: Optional[Dict[str, Mat4]] = None) -> Vec3:
        w = world or self.world_matrices()
        return mat_transform_point(w[f"Leg_{side}"], (0.0, LOWER_LEG, 0.0))

    def knee_world(self, side: str, world: Optional[Dict[str, Mat4]] = None) -> Vec3:
        w = world or self.world_matrices()
        return mat_pos(w[f"Leg_{side}"])

    def knee_pole_world(self, side: str, world: Optional[Dict[str, Mat4]] = None) -> Vec3:
        """Outward kneecap direction (+Z axis of Thigh in world space)."""
        w = world or self.world_matrices()
        return mat_col(w[f"Thigh_{side}"], 2)

    def fist_world(self, side: str, world: Optional[Dict[str, Mat4]] = None) -> Vec3:
        w = world or self.world_matrices()
        return mat_transform_point(w[f"Hand_{side}"], (0.0, FOREARM_FIST, 0.0))

    def elbow_pole_world(self, side: str, world: Optional[Dict[str, Mat4]] = None) -> Vec3:
        """Outward elbow-tip direction (-Z axis of Arm in world space)."""
        w = world or self.world_matrices()
        return v_scale(mat_col(w[f"Arm_{side}"], 2), -1.0)

    # ------------------------------------------------------------------
    # Intuitive Anatomical Pose Controls (World & Local Deltas)
    # ------------------------------------------------------------------

    def move_root(self, dx: float = 0.0, dy: float = 0.0, dz: float = 0.0) -> "Pose":
        """Translates Root in model space (+X right, +Y forward, +Z up)."""
        self.local["Root"][0][3] += dx
        self.local["Root"][1][3] += dy
        self.local["Root"][2][3] += dz
        return self

    def rotate_joint_world(self, joint: str, axis_world: Vec3, deg: float) -> "Pose":
        """Rotates a joint around a model-space axis while keeping its local origin fixed."""
        if abs(deg) < 1e-9:
            return self
        w = self.world_matrices()
        parent = PARENT[joint]
        w_joint = w[joint]
        pos_w = mat_pos(w_joint)
        q_rot = quat_axis_angle(axis_world, deg)
        q_new_w = quat_mul(q_rot, mat_to_quat(w_joint))
        w_new = quat_to_mat(q_new_w, pos_w)
        if parent is None:
            self.local[joint] = w_new
        else:
            local_pos = mat_pos(self.local[joint])
            m_rel = mat_mul(mat_inv_rigid(w[parent]), w_new)
            m_rel[0][3], m_rel[1][3], m_rel[2][3] = local_pos
            self.local[joint] = m_rel
        return self

    def rotate_joint_local(self, joint: str, axis_local: Vec3, deg: float) -> "Pose":
        """Rotates a joint in its own local frame."""
        if abs(deg) < 1e-9:
            return self
        cur = self.local[joint]
        pos = mat_pos(cur)
        q_new = quat_mul(mat_to_quat(cur), quat_axis_angle(axis_local, deg))
        self.local[joint] = quat_to_mat(q_new, pos)
        return self

    def turn_pelvis(self, yaw_deg: float = 0.0, lean_forward_deg: float = 0.0, tilt_right_deg: float = 0.0) -> "Pose":
        """Rotates Root in world axes: yaw (+left/-right around +Z; positive turns chest left -> right shoulder forward)."""
        self.rotate_joint_world("Root", (0.0, 0.0, 1.0), yaw_deg)
        self.rotate_joint_world("Root", (-1.0, 0.0, 0.0), lean_forward_deg)
        self.rotate_joint_world("Root", (0.0, 1.0, 0.0), tilt_right_deg)
        return self

    def turn_spine(
        self,
        yaw_deg: float = 0.0,
        lean_forward_deg: float = 0.0,
        tilt_right_deg: float = 0.0,
        torso_share: float = 0.4,
    ) -> "Pose":
        """Splits spine twist, forward lean, and side roll smoothly across Torso and Chest."""
        c_share = 1.0 - torso_share
        for joint, share in (("Torso", torso_share), ("Chest", c_share)):
            self.rotate_joint_world(joint, (0.0, 0.0, 1.0), yaw_deg * share)
            self.rotate_joint_world(joint, (-1.0, 0.0, 0.0), lean_forward_deg * share)
            self.rotate_joint_world(joint, (0.0, 1.0, 0.0), tilt_right_deg * share)
        return self

    def turn_head(self, yaw_deg: float = 0.0, pitch_up_deg: float = 0.0, tilt_right_deg: float = 0.0) -> "Pose":
        self.rotate_joint_world("Head", (0.0, 0.0, 1.0), clamp(yaw_deg, -72.0, 72.0))
        self.rotate_joint_world("Head", (1.0, 0.0, 0.0), clamp(pitch_up_deg, -55.0, 55.0))
        self.rotate_joint_world("Head", (0.0, 1.0, 0.0), clamp(tilt_right_deg, -40.0, 40.0))
        return self

    def set_knee_deg(self, side: str, knee_deg: float) -> "Pose":
        side = side.upper()
        self.local[f"Leg_{side}"] = make_leg_hinge_local(clamp(knee_deg, 0.0, MAX_KNEE_DEG))
        self.sync_skin_helpers()
        return self

    def set_elbow_deg(self, side: str, elbow_deg: float) -> "Pose":
        side = side.upper()
        self.local[f"Hand_{side}"] = make_hand_hinge_local(clamp(elbow_deg, 0.0, MAX_ELBOW_DEG))
        self.sync_skin_helpers()
        return self

    # ------------------------------------------------------------------
    # Closed-Form Analytical 2-Bone Leg & Arm IK
    # ------------------------------------------------------------------

    def solve_leg_ik(
        self,
        side: str,
        target_foot_world: Vec3,
        pole_dir_world: Optional[Vec3] = None,
    ) -> "Pose":
        """Analytically solves Thigh and Leg so Foot lands at target_foot_world with zero backward knee bend."""
        side = side.upper()
        w = self.world_matrices()
        w_root = w["Root"]
        hip_offset = BONE_OFFSET[f"Thigh_{side}"]
        hip_w = mat_transform_point(w_root, hip_offset)

        pole = pole_dir_world if pole_dir_world is not None else self.knee_pole_world(side, w)
        diff = v_sub(target_foot_world, hip_w)
        raw_dist = v_len(diff)

        max_reach = math.sqrt(
            UPPER_LEG * UPPER_LEG
            + LOWER_LEG * LOWER_LEG
            + 2.0 * UPPER_LEG * LOWER_LEG * math.cos(math.radians(MIN_KNEE_IK_DEG))
        )
        min_reach = math.sqrt(
            UPPER_LEG * UPPER_LEG
            + LOWER_LEG * LOWER_LEG
            + 2.0 * UPPER_LEG * LOWER_LEG * math.cos(math.radians(MAX_KNEE_DEG))
        )
        d = clamp(raw_dist, min_reach, max_reach)
        u_dir = v_norm(diff, (0.0, 0.0, -1.0))

        cos_theta = clamp(
            (d * d - UPPER_LEG * UPPER_LEG - LOWER_LEG * LOWER_LEG) / (2.0 * UPPER_LEG * LOWER_LEG),
            math.cos(math.radians(MAX_KNEE_DEG)),
            math.cos(math.radians(MIN_KNEE_IK_DEG)),
        )
        theta = math.acos(cos_theta)

        a = (UPPER_LEG * UPPER_LEG - LOWER_LEG * LOWER_LEG + d * d) / (2.0 * d)
        h = math.sqrt(max(0.0, UPPER_LEG * UPPER_LEG - a * a))

        pole_perp = v_sub(pole, v_scale(u_dir, v_dot(pole, u_dir)))
        if v_len(pole_perp) < 1e-6:
            pole_perp = v_sub((0.0, 1.0, 0.0), v_scale(u_dir, u_dir[1]))
        perp = v_norm(pole_perp, (0.0, 1.0, 0.0))

        knee_w = v_add(hip_w, v_add(v_scale(u_dir, a), v_scale(perp, h)))
        eff_foot_w = v_add(hip_w, v_scale(u_dir, d))

        y1 = v_norm(v_sub(knee_w, hip_w), (0.0, 0.0, -1.0))
        y2 = v_norm(v_sub(eff_foot_w, knee_w), (0.0, 0.0, -1.0))
        sin_t = max(1e-6, math.sin(theta))
        # W_Thigh * (0, cos theta, -sin theta)^T = y2  =>  Z_thigh = (cos(theta)*y1 - y2) / sin(theta)
        z_thigh = v_norm(v_scale(v_sub(v_scale(y1, math.cos(theta)), y2), 1.0 / sin_t), (0.0, -1.0, 0.0))
        x_thigh = v_norm(v_cross(y1, z_thigh), (1.0, 0.0, 0.0))
        z_thigh = v_norm(v_cross(x_thigh, y1))

        w_thigh = mat_from_cols(x_thigh, y1, z_thigh, hip_w)
        local_thigh = mat_mul(mat_inv_rigid(w_root), w_thigh)
        local_thigh[0][3], local_thigh[1][3], local_thigh[2][3] = hip_offset

        self.local[f"Thigh_{side}"] = local_thigh
        self.local[f"Leg_{side}"] = make_leg_hinge_local(math.degrees(theta))
        self.sync_skin_helpers()
        return self

    def solve_arm_ik(
        self,
        side: str,
        target_fist_world: Vec3,
        elbow_pole_world: Optional[Vec3] = None,
    ) -> "Pose":
        """Analytically solves Arm and Hand so the closed fist reaches target_fist_world with valid elbow bend."""
        side = side.upper()
        w = self.world_matrices()
        w_shoulder = w[f"Shoulder_{side}"]
        arm_offset = BONE_OFFSET[f"Arm_{side}"]
        shoulder_joint_w = mat_transform_point(w_shoulder, arm_offset)

        default_pole = (0.45 if side == "R" else -0.45, -0.45, -0.35)
        pole = elbow_pole_world if elbow_pole_world is not None else self.elbow_pole_world(side, w)
        if v_len(pole) < 1e-6:
            pole = default_pole

        diff = v_sub(target_fist_world, shoulder_joint_w)
        raw_dist = v_len(diff)

        max_reach = math.sqrt(
            UPPER_ARM * UPPER_ARM
            + FOREARM_FIST * FOREARM_FIST
            + 2.0 * UPPER_ARM * FOREARM_FIST * math.cos(math.radians(MIN_ELBOW_IK_DEG))
        )
        min_reach = math.sqrt(
            UPPER_ARM * UPPER_ARM
            + FOREARM_FIST * FOREARM_FIST
            + 2.0 * UPPER_ARM * FOREARM_FIST * math.cos(math.radians(MAX_ELBOW_DEG))
        )
        d = clamp(raw_dist, min_reach, max_reach)
        u_dir = v_norm(diff, (0.0, 1.0, 0.0))

        cos_phi = clamp(
            (d * d - UPPER_ARM * UPPER_ARM - FOREARM_FIST * FOREARM_FIST) / (2.0 * UPPER_ARM * FOREARM_FIST),
            math.cos(math.radians(MAX_ELBOW_DEG)),
            math.cos(math.radians(MIN_ELBOW_IK_DEG)),
        )
        phi = math.acos(cos_phi)

        a = (UPPER_ARM * UPPER_ARM - FOREARM_FIST * FOREARM_FIST + d * d) / (2.0 * d)
        h = math.sqrt(max(0.0, UPPER_ARM * UPPER_ARM - a * a))

        pole_perp = v_sub(pole, v_scale(u_dir, v_dot(pole, u_dir)))
        if v_len(pole_perp) < 1e-6:
            pole_perp = v_sub(default_pole, v_scale(u_dir, v_dot(default_pole, u_dir)))
        perp = v_norm(pole_perp, (1.0 if side == "R" else -1.0, 0.0, -1.0))

        elbow_w = v_add(shoulder_joint_w, v_add(v_scale(u_dir, a), v_scale(perp, h)))
        eff_fist_w = v_add(shoulder_joint_w, v_scale(u_dir, d))

        y1 = v_norm(v_sub(elbow_w, shoulder_joint_w), (0.0, 0.0, -1.0))
        y2 = v_norm(v_sub(eff_fist_w, elbow_w), (0.0, 1.0, 0.0))
        sin_p = max(1e-6, math.sin(phi))
        # Hand hinge has Y_hand_in_arm = (0, cos phi, +sin phi)^T => W_Arm * Y_hand = cos(phi)*y1 + sin(phi)*Z_arm = y2
        # Wait: make_hand_hinge_local has row 1 = (0, c, -s) and row 2 = (0, +s, c), so column 1 = (0, c, +s)!
        # And outward elbow direction (-Z_hand at phi=0) is -Z_arm, while forearm bends toward +Z_arm!
        z_arm = v_norm(v_scale(v_sub(y2, v_scale(y1, math.cos(phi))), 1.0 / sin_p), (0.0, 1.0, 0.0))
        x_arm = v_norm(v_cross(y1, z_arm), (1.0, 0.0, 0.0))
        z_arm = v_norm(v_cross(x_arm, y1))

        w_arm = mat_from_cols(x_arm, y1, z_arm, shoulder_joint_w)
        local_arm = mat_mul(mat_inv_rigid(w_shoulder), w_arm)
        local_arm[0][3], local_arm[1][3], local_arm[2][3] = arm_offset

        self.local[f"Arm_{side}"] = local_arm
        self.local[f"Hand_{side}"] = make_hand_hinge_local(math.degrees(phi))
        self.sync_skin_helpers()
        return self


def blend_poses(pa: Pose, pb: Pose, u: float) -> Pose:
    mats: Dict[str, Mat4] = {}
    for j in JOINTS:
        mats[j] = blend_mat(pa.local[j], pb.local[j], u)
    pose = Pose(mats)
    pose.sync_skin_helpers()
    return pose


# ---------------------------------------------------------------------------
# Declarative Clip Specification & Compiler
# ---------------------------------------------------------------------------

@dataclass
class Keyframe:
    time: float
    pose: Pose
    ease: str = "smooth"


@dataclass
class FootLock:
    side: str
    t_start: float
    t_end: float
    world_pos: Optional[Vec3] = None
    blend_out: float = 0.06


@dataclass
class ClipSpec:
    """Declarative source of truth for one Epic Fight animation clip."""

    style: str
    duration: float
    fps: int = 30
    start_pose: Optional[Pose] = None
    end_pose: Optional[Pose] = None
    keyframes: List[Keyframe] = field(default_factory=list)
    foot_locks: List[FootLock] = field(default_factory=list)
    metadata: Dict[str, object] = field(default_factory=dict)

    def __post_init__(self) -> None:
        if self.duration <= 0.0:
            raise ValueError("duration must be positive")
        if self.fps < 10 or self.fps > 60:
            raise ValueError("fps must be between 10 and 60 (Epic Fight cap is 60 keys/s)")
        base = self.start_pose.copy() if self.start_pose else Pose.style_stance(self.style, 0.0)
        finish = self.end_pose.copy() if self.end_pose else base.copy()
        self._start = base
        self._end = finish

    def base_pose(self) -> Pose:
        return self._start.copy()

    def add_keyframe(self, time: float, pose: Pose, ease: str = "smooth") -> "ClipSpec":
        if time <= 0.0 or time >= self.duration:
            raise ValueError(f"Interior keyframe time {time} must satisfy 0 < time < duration ({self.duration})")
        if ease not in EASINGS:
            raise ValueError(f"Unknown ease '{ease}'. Valid: {sorted(EASINGS)}")
        self.keyframes.append(Keyframe(time=float(time), pose=pose.copy(), ease=ease))
        self.keyframes.sort(key=lambda k: k.time)
        return self

    def lock_foot(
        self,
        side: str,
        t_start: float = 0.0,
        t_end: Optional[float] = None,
        world_pos: Optional[Vec3] = None,
        blend_out: float = 0.06,
    ) -> "ClipSpec":
        """Pins a grounded foot to a constant model-space point over [t_start, t_end]."""
        side_u = side.upper()
        if side_u not in ("L", "R"):
            raise ValueError("side must be 'L' or 'R'")
        end_val = self.duration if t_end is None else float(t_end)
        self.foot_locks.append(
            FootLock(side=side_u, t_start=float(t_start), t_end=end_val, world_pos=world_pos, blend_out=blend_out)
        )
        return self

    def _raw_pose_at(self, t: float) -> Pose:
        if t <= 1e-9:
            return self._start.copy()
        if t >= self.duration - 1e-9:
            return self._end.copy()

        all_keys = [Keyframe(0.0, self._start, "smooth")] + self.keyframes + [Keyframe(self.duration, self._end, "smooth")]
        for idx in range(len(all_keys) - 1):
            ka, kb = all_keys[idx], all_keys[idx + 1]
            if ka.time <= t <= kb.time:
                span = kb.time - ka.time
                raw_u = (t - ka.time) / span if span > 1e-9 else 0.0
                eased_u = EASINGS[kb.ease](raw_u)
                return blend_poses(ka.pose, kb.pose, eased_u)
        return self._end.copy()

    def compile_dict(self) -> Dict[str, object]:
        num_steps = max(2, int(round(self.duration * self.fps)))
        times = [round(self.duration * i / num_steps, 6) for i in range(num_steps + 1)]
        times[0] = 0.0
        times[-1] = round(self.duration, 6)

        raw_poses = [self._raw_pose_at(t) for t in times]

        # Resolve anchored foot positions from the frame where each FootLock begins.
        resolved_locks: List[Tuple[FootLock, Vec3, Vec3]] = []
        for lock in self.foot_locks:
            ref_pose = self._raw_pose_at(lock.t_start)
            ref_world = ref_pose.world_matrices()
            anchor = lock.world_pos if lock.world_pos is not None else ref_pose.foot_world(lock.side, ref_world)
            pole = ref_pose.knee_pole_world(lock.side, ref_world)
            resolved_locks.append((lock, anchor, pole))

        final_poses: List[Pose] = []
        for idx, (t, pose) in enumerate(zip(times, raw_poses)):
            # Preserve exact boundary poses at t = 0 and t = duration.
            if idx == 0:
                final_poses.append(self._start.copy())
                continue
            if idx == len(times) - 1:
                final_poses.append(self._end.copy())
                continue

            p = pose.copy()
            for lock, anchor, pole in resolved_locks:
                if lock.t_start - 1e-9 <= t <= lock.t_end + 1e-9:
                    solved = p.copy().solve_leg_ik(lock.side, anchor, pole)
                    p = solved
                elif lock.blend_out > 1e-6 and lock.t_end < t < lock.t_end + lock.blend_out:
                    w_out = ease_quintic((t - lock.t_end) / lock.blend_out)
                    solved = p.copy().solve_leg_ik(lock.side, anchor, pole)
                    p = blend_poses(solved, p, w_out)
            p.sync_skin_helpers()
            final_poses.append(p)

        animation = []
        for j in JOINTS:
            animation.append({
                "name": j,
                "time": list(times),
                "transform": [mat_to_flat(p.local[j]) for p in final_poses],
            })
        clip = {"animation": animation}
        clean_animations.clean(clip)
        return clip

    def compile_json(self) -> str:
        return clean_animations.dump(self.compile_dict())

    def write(self, out_path: os.PathLike | str) -> Path:
        target = Path(out_path)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(self.compile_json(), encoding="utf-8")
        return target
