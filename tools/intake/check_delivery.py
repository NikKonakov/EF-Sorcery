#!/usr/bin/env python3
"""Checks for a delivery of files made outside the repository (docs/agents/codex-intake.md, section 5).

A delivery is an archive or a folder with animation clips, sounds or particles
that an agent without GitHub access made. This script answers three questions
before any of its files is copied into the repository. It only reads: it never
unpacks an archive, never copies a file and never runs anything from a delivery.

  python3 -I tools/intake/check_delivery.py list ARCHIVE.zip
      What is inside the archive? Prints every entry and fails on a path that
      could leave the folder it is unpacked into ("..", an absolute path, a
      link) or on a file type a delivery has no reason to carry.

  python3 -I tools/intake/check_delivery.py paths DELIVERY_FOLDER
      Where would the files go? Checks every file under DELIVERY_FOLDER/assets
      against the allowed paths, and marks it NEW or REPLACES by looking at
      src/main/resources/assets in this repository. Also checks MANIFEST.md
      and SHA256SUMS.txt.

  python3 -I tools/intake/check_delivery.py measure CLIP.json [CLIP.json ...]
      What does a clip do? Prints length, key density, the lowest point of the
      feet, how far each fist reaches in front of the hips and when, and how
      far Root travels. These are the numbers the intake log records and the
      first guess for a hit window comes from.

Run it with "python3 -I" so Python does not load code from the current folder.
Exit code 0 means no problem was found, 1 means at least one line starts with
"PROBLEM".

Only the matrix clip format is measured (16 numbers per key, the format of
every clip in this repository). A matrix clip holds each joint's full pose
relative to its parent, so the skeleton file of Epic Fight is not needed.
"""
import argparse
import hashlib
import json
import math
import os
import re
import stat
import sys
import zipfile

MOD_ID = "epicfight_sorcery"
REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
REPO_ASSETS = os.path.join(REPO_ROOT, "src", "main", "resources", "assets")

# File types a delivery may carry. Game files, text, previews and source that is kept for reference.
ALLOWED_EXTENSIONS = {
    ".json", ".ogg", ".png", ".mcmeta",      # files the game loads
    ".md", ".txt",                           # manifest, hashes, notes
    ".mp4", ".gif",                          # previews for the author
    ".py", ".java", ".cpp",                  # source, read and never run
}
MAX_FILE_BYTES = 5 * 1024 * 1024
MAX_KEYS_PER_SECOND = 60
MAX_CLIP_BYTES = 250 * 1024

# Paths below assets/epicfight_sorcery/ that a delivery may add (docs/agents/codex-intake.md, section 3).
NAME = r"[a-z0-9_]+"
ALLOWED_ASSET_PATHS = [
    (r"animmodels/animations/biped/(lab|combat|skill|living)/%s\.json" % NAME, "animation clip"),
    (r"animmodels/animations/biped/(lab|combat|skill|living)/(data|pov)/%s\.json" % NAME, "side file of a clip"),
    (r"sounds/%s/%s\.ogg" % (NAME, NAME), "sound file"),
    (r"sounds\.json", "sound list"),
    (r"particles/%s\.json" % NAME, "particle definition"),
    (r"textures/particle/%s\.png(\.mcmeta)?" % NAME, "particle texture"),
]

# The biped skeleton: each joint and its parent. Root comes first, as in every clip.
PARENT = {
    "Root": None,
    "Thigh_R": "Root", "Leg_R": "Thigh_R", "Knee_R": "Thigh_R",
    "Thigh_L": "Root", "Leg_L": "Thigh_L", "Knee_L": "Thigh_L",
    "Torso": "Root", "Chest": "Torso", "Head": "Chest",
    "Shoulder_R": "Chest", "Arm_R": "Shoulder_R", "Hand_R": "Arm_R", "Tool_R": "Hand_R", "Elbow_R": "Arm_R",
    "Shoulder_L": "Chest", "Arm_L": "Shoulder_L", "Hand_L": "Arm_L", "Tool_L": "Hand_L", "Elbow_L": "Arm_L",
}
# Length of the lower leg in blocks. The Leg joint sits at the knee; the foot is this far along the bone.
LOWER_LEG = 0.375


class Report:
    """Collects the lines to print and remembers whether any of them is a problem."""

    def __init__(self):
        self.problems = 0

    def ok(self, text):
        print("  " + text)

    def problem(self, text):
        self.problems += 1
        print("PROBLEM  " + text)


# ---------------------------------------------------------------- list

def cmd_list(args, report):
    with zipfile.ZipFile(args.archive) as archive:
        entries = archive.infolist()
        total = 0
        for entry in entries:
            name = entry.filename
            total += entry.file_size
            mode = entry.external_attr >> 16
            if name.startswith(("/", "\\")) or re.match(r"^[A-Za-z]:", name):
                report.problem("%s: an absolute path" % name)
            elif ".." in re.split(r"[\\/]", name):
                report.problem('%s: the path contains ".."' % name)
            elif mode and stat.S_ISLNK(mode):
                report.problem("%s: a link, not a file" % name)
            elif name.endswith("/"):
                continue
            elif os.path.splitext(name)[1].lower() not in ALLOWED_EXTENSIONS:
                report.problem("%s: file type not allowed in a delivery" % name)
            elif entry.file_size > MAX_FILE_BYTES:
                report.problem("%s: %.1f MB, over the 5 MB limit" % (name, entry.file_size / 1048576))
            else:
                report.ok("%9d  %s" % (entry.file_size, name))
        print("%d entries, %.1f MB unpacked" % (len(entries), total / 1048576))
    if not report.problems:
        print("Safe to unpack into a new, empty folder outside the repository.")


# ---------------------------------------------------------------- paths

def sha256_of(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def cmd_paths(args, report):
    delivery = os.path.abspath(args.delivery)
    if not os.path.isfile(os.path.join(delivery, "MANIFEST.md")):
        report.problem("MANIFEST.md is missing")

    sums = os.path.join(delivery, "SHA256SUMS.txt")
    if not os.path.isfile(sums):
        report.problem("SHA256SUMS.txt is missing")
    else:
        for line in open(sums, encoding="utf-8"):
            parts = line.split(None, 1)
            if len(parts) != 2:
                continue
            listed = os.path.normpath(os.path.join(delivery, parts[1].strip().lstrip("*")))
            if not listed.startswith(delivery + os.sep) or not os.path.isfile(listed):
                report.problem("SHA256SUMS.txt names %s, which is not in the delivery" % parts[1].strip())
            elif sha256_of(listed) != parts[0].lower():
                report.problem("%s does not match its hash in SHA256SUMS.txt" % parts[1].strip())

    assets = os.path.join(delivery, "assets")
    new_files, replacing = 0, 0
    for folder, _, files in sorted(os.walk(assets)):
        for name in sorted(files):
            full = os.path.join(folder, name)
            below = os.path.relpath(full, assets).replace(os.sep, "/")
            if os.path.islink(full):
                report.problem("assets/%s: a link, not a file" % below)
                continue
            namespace, _, rest = below.partition("/")
            if namespace != MOD_ID:
                report.problem("assets/%s: outside the %s namespace; it would override another mod's file" % (below, MOD_ID))
                continue
            kind = next((what for pattern, what in ALLOWED_ASSET_PATHS if re.fullmatch(pattern, rest)), None)
            if kind is None:
                report.problem("assets/%s: not a path a delivery may add (docs/agents/codex-intake.md, section 3)" % below)
                continue
            if os.path.getsize(full) > MAX_FILE_BYTES:
                report.problem("assets/%s: over the 5 MB limit" % below)
                continue
            if os.path.exists(os.path.join(REPO_ASSETS, below)):
                replacing += 1
                print("REPLACES %s  (%s; needs its own pull request, see section 5)" % (below, kind))
            else:
                new_files += 1
                print("NEW      %s  (%s)" % (below, kind))
    if not os.path.isdir(assets):
        print("No assets/ folder: nothing here is copied into the repository.")
    print("%d new, %d replacing a file that is already in the repository" % (new_files, replacing))


# ---------------------------------------------------------------- measure

def mat_mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def mat_to_quat(m):
    """Rotation part of a 4x4 matrix as a quaternion (w, x, y, z)."""
    trace = m[0][0] + m[1][1] + m[2][2]
    if trace > 0:
        s = math.sqrt(trace + 1.0) * 2
        return (s / 4, (m[2][1] - m[1][2]) / s, (m[0][2] - m[2][0]) / s, (m[1][0] - m[0][1]) / s)
    if m[0][0] > m[1][1] and m[0][0] > m[2][2]:
        s = math.sqrt(1.0 + m[0][0] - m[1][1] - m[2][2]) * 2
        return ((m[2][1] - m[1][2]) / s, s / 4, (m[0][1] + m[1][0]) / s, (m[0][2] + m[2][0]) / s)
    if m[1][1] > m[2][2]:
        s = math.sqrt(1.0 + m[1][1] - m[0][0] - m[2][2]) * 2
        return ((m[0][2] - m[2][0]) / s, (m[0][1] + m[1][0]) / s, s / 4, (m[1][2] + m[2][1]) / s)
    s = math.sqrt(1.0 + m[2][2] - m[0][0] - m[1][1]) * 2
    return ((m[1][0] - m[0][1]) / s, (m[0][2] + m[2][0]) / s, (m[1][2] + m[2][1]) / s, s / 4)


def quat_to_mat(q, translation):
    w, x, y, z = q
    return [
        [1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w), translation[0]],
        [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w), translation[1]],
        [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y), translation[2]],
        [0.0, 0.0, 0.0, 1.0],
    ]


def sample(track, t):
    """The joint's pose at time t. Between two keys Epic Fight blends the position in a straight line
    and the rotation as a normalized blend of quaternions; this does the same."""
    times, poses = track
    if t <= times[0]:
        return poses[0]
    if t >= times[-1]:
        return poses[-1]
    hi = next(i for i, key_time in enumerate(times) if key_time > t)
    lo = hi - 1
    part = (t - times[lo]) / (times[hi] - times[lo])
    a, b = poses[lo], poses[hi]
    qa, qb = mat_to_quat(a), mat_to_quat(b)
    if sum(x * y for x, y in zip(qa, qb)) < 0:
        qb = tuple(-x for x in qb)
    q = [x + (y - x) * part for x, y in zip(qa, qb)]
    length = math.sqrt(sum(x * x for x in q)) or 1.0
    translation = [a[i][3] + (b[i][3] - a[i][3]) * part for i in range(3)]
    return quat_to_mat([x / length for x in q], translation)


def world_pose(tracks, t):
    """Every joint's pose in model space at time t. Axes as in the clip files: X right, Y forward, Z up."""
    world = {}
    for joint, parent in PARENT.items():       # parents come before their children in PARENT
        if joint not in tracks:
            continue
        local = sample(tracks[joint], t)
        world[joint] = mat_mul(world[parent], local) if parent in world else local
    return world


def measure_clip(path, report):
    name = os.path.basename(path)
    clip = json.load(open(path, encoding="utf-8"))
    if str(clip.get("format", "matrix")).lower() != "matrix":
        report.problem("%s: not in the matrix format; this script and tools/clean_animations.py cannot read it" % name)
        return
    tracks = {}
    for track in clip.get("animation", []):
        joint = track.get("name")
        if joint not in PARENT:
            if joint != "Coord":
                report.problem('%s: the track "%s" is not a biped joint; Epic Fight would skip it' % (name, joint))
            continue
        poses = [[key[0:4], key[4:8], key[8:12], key[12:16]] for key in track["transform"]]
        tracks[joint] = (track["time"], poses)
    missing = [joint for joint in PARENT if joint not in tracks]
    if "Root" in missing:
        report.problem("%s: no Root track" % name)
        return

    length = max(times[-1] for times, _ in tracks.values())
    most_keys = max(len(times) for times, _ in tracks.values())
    density = (most_keys - 1) / length if length > 0 else 0.0
    size = os.path.getsize(path)
    print("%s" % name)
    print("  length %.3f s, %d joint tracks, up to %d keys per track (%.0f per second), %.0f KB"
          % (length, len(tracks), most_keys, density, size / 1024))
    if missing:
        print("  joints without a track (they stay in the rest pose): %s" % ", ".join(missing))
    if density > MAX_KEYS_PER_SECOND + 0.5:
        report.problem("%s: %.0f keys per second, the limit is %d" % (name, density, MAX_KEYS_PER_SECOND))
    if size > MAX_CLIP_BYTES:
        report.problem("%s: %.0f KB, the limit for one clip is %d KB" % (name, size / 1024, MAX_CLIP_BYTES // 1024))

    steps = max(1, int(round(length * 120)))
    lowest_foot, rows = None, []
    for i in range(steps + 1):
        t = length * i / steps
        world = world_pose(tracks, t)
        root = world["Root"]
        row = {"t": t, "root": (root[0][3], root[1][3], root[2][3])}
        for side in ("L", "R"):
            leg = world.get("Leg_" + side)
            if leg:
                foot_height = leg[2][3] + LOWER_LEG * leg[2][1]
                lowest_foot = foot_height if lowest_foot is None else min(lowest_foot, foot_height)
            tool = world.get("Tool_" + side)
            if tool:
                row[side] = (tool[0][3] - root[0][3], tool[1][3] - root[1][3], tool[2][3])
        rows.append(row)

    if lowest_foot is not None:
        print("  lowest point of the feet: %+.3f blocks (0 is the ground)" % lowest_foot)
    for side, hand in (("L", "left"), ("R", "right")):
        reach = [(row[side][1], row["t"]) for row in rows if side in row]
        if not reach:
            continue
        best, best_time = max(reach)
        near = [t for value, t in reach if value >= 0.85 * best] if best > 0 else []
        window = "within 15%% of that from %.2f to %.2f s" % (near[0], near[-1]) if near else "never in front of the hips"
        print("  %s fist: reaches %.2f blocks in front of the hips at %.2f s; %s" % (hand, best, best_time, window))
    start, end = rows[0]["root"], rows[-1]["root"]
    forward = end[1] - start[1]
    sideways = end[0] - start[0]
    drift = max(math.hypot(row["root"][0] - start[0], row["root"][1] - start[1]) for row in rows)
    print("  Root: ends %.2f blocks forward and %.2f to the right of its start; furthest from the start %.2f"
          % (forward, sideways, drift))
    print("  (Epic Fight moves the player by Root's horizontal travel in attack clips, so sway of Root shows as a slide.)")


def cmd_measure(args, report):
    for path in args.clips:
        measure_clip(path, report)


def main():
    parser = argparse.ArgumentParser(description="Read-only checks for a delivery made outside the repository.")
    commands = parser.add_subparsers(dest="command", required=True)
    one = commands.add_parser("list", help="list an archive without unpacking it")
    one.add_argument("archive")
    two = commands.add_parser("paths", help="check where an unpacked delivery's files would go")
    two.add_argument("delivery")
    three = commands.add_parser("measure", help="measure matrix-format clips")
    three.add_argument("clips", nargs="+")
    args = parser.parse_args()
    report = Report()
    {"list": cmd_list, "paths": cmd_paths, "measure": cmd_measure}[args.command](args, report)
    if report.problems:
        print("%d problem(s)" % report.problems)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
