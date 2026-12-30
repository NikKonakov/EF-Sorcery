#!/usr/bin/env python3
"""Zero-dependency 3-camera PNG contact strip renderer for Epic Fight clips.

Renders an RGB PNG contact sheet using only the Python standard library (zlib + struct):
  Row 1 (SIDE):         Orthographic side view (+Y forward right, +Z up, z = 0 floor line)
  Row 2 (FRONT):        Orthographic front view (character right in red, left in blue, CoM tick)
  Row 3 (SHOULDER POV): Perspective Epic Fight over-the-shoulder combat camera with depth sorting

Hit-window columns are outlined in gold/crimson so multimodal AI critics and humans immediately see
silhouette readability, limb occlusion behind the torso, foot contact, and follow-through.
"""
from __future__ import annotations

import argparse
import math
import os
import struct
import sys
import zlib
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Tuple

TOOLS_DIR = Path(__file__).resolve().parents[1]
if str(TOOLS_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLS_DIR))

from anim.lint import SHOULDER_CAM_OFFSET, lint_clip  # noqa: E402
from anim.rig import (  # noqa: E402
    HEAD_TOP,
    Mat4,
    Pose,
    Vec3,
    clamp,
    load_clip_tracks,
    mat_col,
    mat_pos,
    mat_transform_point,
    v_add,
    v_cross,
    v_dot,
    v_norm,
    v_scale,
    v_sub,
)

Color = Tuple[int, int, int]

BG_DARK: Color = (13, 10, 20)
CELL_BG: Color = (20, 16, 31)
CELL_HIT_BG: Color = (34, 18, 28)
BORDER_NORMAL: Color = (58, 47, 86)
BORDER_HIT: Color = (232, 195, 106)
FLOOR_LINE: Color = (88, 76, 122)
PLANTED_DOT: Color = (72, 232, 138)
COM_TICK: Color = (232, 195, 106)

COL_TRUNK: Color = (239, 225, 188)
COL_HEAD: Color = (248, 238, 212)
COL_NOSE: Color = (255, 198, 76)
COL_RIGHT: Color = (242, 56, 84)   # Right limbs: crimson red
COL_LEFT: Color = (56, 156, 255)  # Left limbs: cobalt blue
COL_HIT_STAR: Color = (255, 236, 130)
COL_TEXT: Color = (218, 210, 236)

# Minimal 5x7 bitmap font for timestamps and camera labels.
FONT_5X7: Dict[str, Tuple[str, ...]] = {
    "0": ("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    "1": ("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    "2": ("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
    "3": ("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    "4": ("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    "5": ("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    "6": ("01110", "10000", "11110", "10001", "10001", "10001", "01110"),
    "7": ("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    "8": ("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    "9": ("01110", "10001", "10001", "01111", "00001", "00001", "01110"),
    ".": ("00000", "00000", "00000", "00000", "00000", "01100", "01100"),
    "_": ("00000", "00000", "00000", "00000", "00000", "00000", "11111"),
    "-": ("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
    "A": ("01110", "10001", "10001", "11111", "10001", "10001", "10001"),
    "B": ("11110", "10001", "10001", "11110", "10001", "10001", "11110"),
    "C": ("01111", "10000", "10000", "10000", "10000", "10000", "01111"),
    "D": ("11110", "10001", "10001", "10001", "10001", "10001", "11110"),
    "E": ("11111", "10000", "10000", "11110", "10000", "10000", "11111"),
    "F": ("11111", "10000", "10000", "11110", "10000", "10000", "10000"),
    "G": ("01111", "10000", "10000", "10011", "10001", "10001", "01111"),
    "H": ("10001", "10001", "10001", "11111", "10001", "10001", "10001"),
    "I": ("01110", "00100", "00100", "00100", "00100", "00100", "01110"),
    "J": ("00111", "00010", "00010", "00010", "10010", "10010", "01100"),
    "K": ("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
    "L": ("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
    "M": ("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
    "N": ("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
    "O": ("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
    "P": ("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
    "Q": ("01110", "10001", "10001", "10001", "10101", "10010", "01101"),
    "R": ("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
    "S": ("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
    "T": ("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
    "U": ("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
    "V": ("10001", "10001", "10001", "10001", "10001", "01010", "00100"),
    "W": ("10001", "10001", "10001", "10101", "10101", "11011", "10001"),
    "X": ("10001", "10001", "01010", "00100", "01010", "10001", "10001"),
    "Y": ("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
    "Z": ("11111", "00001", "00010", "00100", "01000", "10000", "11111"),
    "s": ("00000", "00000", "01111", "10000", "01110", "00001", "11110"),
    "*": ("00100", "10101", "01110", "11111", "01110", "10101", "00100"),
    " ": ("00000", "00000", "00000", "00000", "00000", "00000", "00000"),
}


class Canvas:
    """Lightweight pure-Python RGB framebuffer with thick capsule lines and PNG export."""

    def __init__(self, width: int, height: int, bg: Color = BG_DARK):
        self.width = width
        self.height = height
        row_bytes = bytearray(bg) * width
        self.buf = bytearray(row_bytes * height)

    def set_px(self, x: int, y: int, col: Color) -> None:
        if 0 <= x < self.width and 0 <= y < self.height:
            idx = (y * self.width + x) * 3
            self.buf[idx] = col[0]
            self.buf[idx + 1] = col[1]
            self.buf[idx + 2] = col[2]

    def fill_rect(self, x0: int, y0: int, x1: int, y1: int, col: Color) -> None:
        xa = max(0, min(x0, x1))
        xb = min(self.width, max(x0, x1))
        ya = max(0, min(y0, y1))
        yb = min(self.height, max(y0, y1))
        if xa >= xb or ya >= yb:
            return
        span = bytes(col) * (xb - xa)
        span_len = len(span)
        for y in range(ya, yb):
            start = (y * self.width + xa) * 3
            self.buf[start : start + span_len] = span

    def stroke_rect(self, x0: int, y0: int, x1: int, y1: int, col: Color, thickness: int = 1) -> None:
        self.fill_rect(x0, y0, x1, y0 + thickness, col)
        self.fill_rect(x0, y1 - thickness, x1, y1, col)
        self.fill_rect(x0, y0, x0 + thickness, y1, col)
        self.fill_rect(x1 - thickness, y0, x1, y1, col)

    def draw_disc(self, cx: float, cy: float, radius: float, col: Color) -> None:
        r_int = int(math.ceil(radius))
        ix, iy = int(round(cx)), int(round(cy))
        r2 = radius * radius
        for dy in range(-r_int, r_int + 1):
            for dx in range(-r_int, r_int + 1):
                if dx * dx + dy * dy <= r2:
                    self.set_px(ix + dx, iy + dy, col)

    def draw_capsule_2d(self, x0: float, y0: float, x1: float, y1: float, radius: float, col: Color) -> None:
        dist = math.hypot(x1 - x0, y1 - y0)
        steps = max(1, int(math.ceil(dist * 1.6)))
        for s in range(steps + 1):
            u = s / steps
            self.draw_disc(x0 + (x1 - x0) * u, y0 + (y1 - y0) * u, radius, col)

    def draw_text(self, x: int, y: int, text: str, col: Color = COL_TEXT, scale: int = 1) -> None:
        cursor = x
        for ch in text:
            glyph = FONT_5X7.get(ch) or FONT_5X7.get(ch.upper()) or FONT_5X7[" "]
            for gy, row in enumerate(glyph):
                for gx, bit in enumerate(row):
                    if bit == "1":
                        self.fill_rect(
                            cursor + gx * scale,
                            y + gy * scale,
                            cursor + (gx + 1) * scale,
                            y + (gy + 1) * scale,
                            col,
                        )
            cursor += 6 * scale

    def to_png_bytes(self) -> bytes:
        raw_rows = bytearray()
        stride = self.width * 3
        for y in range(self.height):
            raw_rows.append(0)  # Filter type 0 (None)
            start = y * stride
            raw_rows.extend(self.buf[start : start + stride])

        def chunk(tag: bytes, payload: bytes) -> bytes:
            crc = zlib.crc32(tag + payload) & 0xFFFFFFFF
            return struct.pack(">I", len(payload)) + tag + payload + struct.pack(">I", crc)

        ihdr = struct.pack(">IIBBBBB", self.width, self.height, 8, 2, 0, 0, 0)
        idat = zlib.compress(bytes(raw_rows), level=6)
        return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")


def extract_skeleton_segments(pose: Pose, w: Dict[str, Mat4]) -> List[Tuple[Vec3, Vec3, float, Color]]:
    """Returns 3D body segments (p0, p1, thickness_px, color) for rendering."""
    root_p = mat_pos(w["Root"])
    torso_p = mat_pos(w["Torso"])
    chest_p = mat_pos(w["Chest"])
    neck_p = mat_pos(w["Head"])
    head_top_p = mat_transform_point(w["Head"], (0.0, HEAD_TOP * 0.65, 0.0))
    # Head forward nose vector (-Z of Head in Epic Fight's biped rig points forward!).
    head_fwd = v_scale(mat_col(w["Head"], 2), -0.24)
    nose_p = v_add(head_top_p, head_fwd)

    hip_r = mat_pos(w["Thigh_R"])
    knee_r = mat_pos(w["Leg_R"])
    foot_r = pose.foot_world("R", w)

    hip_l = mat_pos(w["Thigh_L"])
    knee_l = mat_pos(w["Leg_L"])
    foot_l = pose.foot_world("L", w)

    sh_r = mat_pos(w["Arm_R"])
    el_r = mat_pos(w["Hand_R"])
    fi_r = pose.fist_world("R", w)

    sh_l = mat_pos(w["Arm_L"])
    el_l = mat_pos(w["Hand_L"])
    fi_l = pose.fist_world("L", w)

    return [
        # Pelvis & Shoulders crossbars
        (hip_l, hip_r, 2.2, COL_TRUNK),
        (sh_l, sh_r, 2.4, COL_TRUNK),
        # Spine & Head
        (root_p, torso_p, 2.8, COL_TRUNK),
        (torso_p, chest_p, 3.2, COL_TRUNK),
        (chest_p, neck_p, 3.2, COL_TRUNK),
        (neck_p, head_top_p, 5.2, COL_HEAD),
        (head_top_p, nose_p, 2.0, COL_NOSE),
        # Left Leg & Left Arm (Blue)
        (hip_l, knee_l, 2.8, COL_LEFT),
        (knee_l, foot_l, 2.6, COL_LEFT),
        (sh_l, el_l, 2.5, COL_LEFT),
        (el_l, fi_l, 2.5, COL_LEFT),
        # Right Leg & Right Arm (Red)
        (hip_r, knee_r, 2.8, COL_RIGHT),
        (knee_r, foot_r, 2.6, COL_RIGHT),
        (sh_r, el_r, 2.5, COL_RIGHT),
        (el_r, fi_r, 2.5, COL_RIGHT),
    ]


def project_shoulder_cam(pt: Vec3, cam_eye: Vec3, cam_right: Vec3, cam_up: Vec3, cam_fwd: Vec3, cx: float, cy: float, focal_px: float) -> Optional[Tuple[float, float, float]]:
    rel = v_sub(pt, cam_eye)
    depth = v_dot(rel, cam_fwd)
    if depth < 0.25:
        return None
    sx = cx + (v_dot(rel, cam_right) / depth) * focal_px
    sy = cy - (v_dot(rel, cam_up) / depth) * focal_px
    return (sx, sy, depth)


def choose_sample_times(duration: float, num_cols: int, hit_window: Optional[Tuple[float, float]], peak_time: Optional[float]) -> List[float]:
    if num_cols <= 2:
        return [0.0, duration]
    times = [duration * i / (num_cols - 1) for i in range(num_cols)]
    if peak_time is not None and 0.02 * duration < peak_time < 0.98 * duration:
        nearest = min(range(1, num_cols - 1), key=lambda i: abs(times[i] - peak_time))
        times[nearest] = peak_time
    return sorted(times)


def render_clip_strip(
    clip_path: os.PathLike | str,
    out_png: os.PathLike | str,
    cols: int = 8,
    kind: str = "strike",
) -> Path:
    """Renders a 3-row (SIDE, FRONT, SHOULDER POV) contact strip PNG for clip_path."""
    lint_res = lint_clip(clip_path, kind=kind)
    m = lint_res.metrics
    tracks = load_clip_tracks(clip_path)
    duration = max(m.duration, 0.001)

    # Identify active hit window and primary peak strike time for gold highlighting.
    hit_win = m.left_hit_window
    peak_t: Optional[float] = m.peak_left_fist_time if m.left_hit_window else None
    strike_side = "L"
    if m.right_hit_window and m.peak_right_fist_reach > m.peak_left_fist_reach:
        hit_win = m.right_hit_window
        peak_t = m.peak_right_fist_time
        strike_side = "R"

    sample_times = choose_sample_times(duration, cols, hit_win, peak_t)

    cell_w = 136
    cell_h = 186
    pad = 8
    header_h = 26
    label_w = 24
    width = label_w + cols * (cell_w + pad) + pad
    height = header_h + 3 * (cell_h + pad) + pad

    canvas = Canvas(width, height, BG_DARK)
    title = f"{Path(clip_path).stem.upper()}  {duration:.2f}S"
    canvas.draw_text(label_w + pad, 8, title, COL_HIT_STAR if lint_res.ok else COL_RIGHT, scale=1)

    row_titles = ("SIDE", "FRONT", "POV")
    for r_idx, r_title in enumerate(row_titles):
        ry = header_h + r_idx * (cell_h + pad) + 18
        for ch_i, ch in enumerate(r_title):
            canvas.draw_text(8, ry + ch_i * 12, ch, COL_TEXT, scale=1)

    fb_pose = Pose.neutral_bind()

    for c_idx, t in enumerate(sample_times):
        pose = Pose.from_tracks(tracks, t, fallback=fb_pose)
        w = pose.world_matrices()
        root_p = mat_pos(w["Root"])
        segs = extract_skeleton_segments(pose, w)

        in_hit = bool(hit_win and (hit_win[0] - 0.012 <= t <= hit_win[1] + 0.012) and kind == "strike")
        cell_bg = CELL_HIT_BG if in_hit else CELL_BG
        border_col = BORDER_HIT if in_hit else BORDER_NORMAL
        border_thick = 2 if in_hit else 1

        x0 = label_w + pad + c_idx * (cell_w + pad)
        x1 = x0 + cell_w

        # ---------------- Row 1: Orthographic SIDE (+Y right, +Z up) ----------------
        y0_side = header_h
        y1_side = y0_side + cell_h
        canvas.fill_rect(x0, y0_side, x1, y1_side, cell_bg)
        canvas.stroke_rect(x0, y0_side, x1, y1_side, border_col, border_thick)
        floor_py_side = y1_side - 26
        canvas.fill_rect(x0 + 4, floor_py_side, x1 - 4, floor_py_side + 1, FLOOR_LINE)

        scale_ortho = 68.0
        origin_x_side = x0 + cell_w * 0.44 - root_p[1] * scale_ortho * 0.35

        # Sort side segments by X (farther left limb drawn before nearer right limb).
        side_sorted = sorted(segs, key=lambda s: (s[0][0] + s[1][0]) * 0.5)
        for p0, p1, thick, col in side_sorted:
            sx0 = origin_x_side + p0[1] * scale_ortho
            sy0 = floor_py_side - p0[2] * scale_ortho
            sx1 = origin_x_side + p1[1] * scale_ortho
            sy1 = floor_py_side - p1[2] * scale_ortho
            canvas.draw_capsule_2d(sx0, sy0, sx1, sy1, thick, col)

        for side_f in ("L", "R"):
            fp = pose.foot_world(side_f, w)
            if fp[2] <= 0.022:
                canvas.draw_disc(origin_x_side + fp[1] * scale_ortho, floor_py_side, 3.0, PLANTED_DOT)

        label_t = f"{t:.2f}s*" if in_hit else f"{t:.2f}s"
        canvas.draw_text(x0 + 6, y0_side + 6, label_t, BORDER_HIT if in_hit else COL_TEXT, scale=1)

        # ---------------- Row 2: Orthographic FRONT (+X viewer-left, +Z up) ----------------
        y0_front = header_h + (cell_h + pad)
        y1_front = y0_front + cell_h
        canvas.fill_rect(x0, y0_front, x1, y1_front, cell_bg)
        canvas.stroke_rect(x0, y0_front, x1, y1_front, border_col, border_thick)
        floor_py_front = y1_front - 26
        canvas.fill_rect(x0 + 4, floor_py_front, x1 - 4, floor_py_front + 1, FLOOR_LINE)
        mid_x_front = x0 + cell_w * 0.5

        # Sort front segments by Y (back to front facing viewer at +Y).
        front_sorted = sorted(segs, key=lambda s: (s[0][1] + s[1][1]) * 0.5)
        for p0, p1, thick, col in front_sorted:
            fx0 = mid_x_front - p0[0] * scale_ortho
            fy0 = floor_py_front - p0[2] * scale_ortho
            fx1 = mid_x_front - p1[0] * scale_ortho
            fy1 = floor_py_front - p1[2] * scale_ortho
            canvas.draw_capsule_2d(fx0, fy0, fx1, fy1, thick, col)

        # Center-of-mass plumb tick on the floor.
        com_px = int(round(mid_x_front - root_p[0] * scale_ortho))
        canvas.fill_rect(com_px - 1, floor_py_front - 4, com_px + 2, floor_py_front + 5, COM_TICK)

        # ---------------- Row 3: Perspective OVER-THE-SHOULDER Combat Camera ----------------
        y0_pov = header_h + 2 * (cell_h + pad)
        y1_pov = y0_pov + cell_h
        canvas.fill_rect(x0, y0_pov, x1, y1_pov, cell_bg)
        canvas.stroke_rect(x0, y0_pov, x1, y1_pov, border_col, border_thick)

        cam_eye = (
            root_p[0] + SHOULDER_CAM_OFFSET[0],
            root_p[1] + SHOULDER_CAM_OFFSET[1],
            SHOULDER_CAM_OFFSET[2],
        )
        cam_target = (root_p[0] * 0.5, root_p[1] + 0.85, 1.02)
        cam_fwd = v_norm(v_sub(cam_target, cam_eye))
        cam_right = v_norm(v_cross(cam_fwd, (0.0, 0.0, 1.0)), (1.0, 0.0, 0.0))
        cam_up = v_norm(v_cross(cam_right, cam_fwd), (0.0, 0.0, 1.0))

        cx_pov = x0 + cell_w * 0.50
        cy_pov = y0_pov + cell_h * 0.52
        focal_px = 132.0

        # Draw perspective ground cross under the character.
        for gx0, gy0, gx1, gy1 in (
            (-0.55, root_p[1], 0.55, root_p[1]),
            (0.0, root_p[1] - 0.35, 0.0, root_p[1] + 1.15),
        ):
            pa = project_shoulder_cam((gx0, gy0, 0.0), cam_eye, cam_right, cam_up, cam_fwd, cx_pov, cy_pov, focal_px)
            pb = project_shoulder_cam((gx1, gy1, 0.0), cam_eye, cam_right, cam_up, cam_fwd, cx_pov, cy_pov, focal_px)
            if pa and pb:
                canvas.draw_capsule_2d(pa[0], pa[1], pb[0], pb[1], 0.8, FLOOR_LINE)

        # Depth-sort segments farthest-first so torso occlusion hides any poorly aimed strike!
        projected_segs: List[Tuple[float, float, float, float, float, float, Color]] = []
        for p0, p1, thick, col in segs:
            pa = project_shoulder_cam(p0, cam_eye, cam_right, cam_up, cam_fwd, cx_pov, cy_pov, focal_px)
            pb = project_shoulder_cam(p1, cam_eye, cam_right, cam_up, cam_fwd, cx_pov, cy_pov, focal_px)
            if pa and pb:
                avg_depth = (pa[2] + pb[2]) * 0.5
                p_thick = clamp(thick * (2.35 / avg_depth), 1.4, 7.5)
                projected_segs.append((avg_depth, pa[0], pa[1], pb[0], pb[1], p_thick, col))

        projected_segs.sort(key=lambda item: item[0], reverse=True)
        for _, sx0, sy0, sx1, sy1, p_thick, col in projected_segs:
            canvas.draw_capsule_2d(sx0, sy0, sx1, sy1, p_thick, col)

        if in_hit:
            fist_hit = pose.fist_world(strike_side, w)
            pf = project_shoulder_cam(fist_hit, cam_eye, cam_right, cam_up, cam_fwd, cx_pov, cy_pov, focal_px)
            if pf:
                canvas.draw_disc(pf[0], pf[1], 4.2, COL_HIT_STAR)

    out_path = Path(out_png)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_bytes(canvas.to_png_bytes())
    return out_path


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Render a 3-camera PNG contact strip for an Epic Fight clip.")
    parser.add_argument("clip", help="Input matrix-format clip JSON file.")
    parser.add_argument("--out", required=True, help="Output PNG path.")
    parser.add_argument("--cols", type=int, default=8, help="Number of sampled frames across the strip.")
    parser.add_argument("--kind", default="strike", choices=("strike", "idle", "walk", "run", "sneak", "skill", "loop"))
    args = parser.parse_args(argv)

    written = render_clip_strip(args.clip, args.out, cols=args.cols, kind=args.kind)
    print(f"Wrote 3-camera preview strip: {written}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
