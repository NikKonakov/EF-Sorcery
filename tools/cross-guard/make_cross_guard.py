#!/usr/bin/env python3
"""Writes the two TEMPORARY clips of the cross guard: both forearms crossed in an X.

The author asked for a temporary cross on Dec 20, until the animation owner delivers the
real guard clips. This script is where the pose is described and how the two clip files are
made again after a change. Standard library only.

  python3 -I tools/cross-guard/make_cross_guard.py <biped.json> [--check]

<biped.json> is Epic Fight's biped model, assets/epicfight/animmodels/entity/biped.json,
from the Epic Fight jar or its source. It is read for the skeleton (which joint hangs on
which, and where each sits at rest) and is NOT copied anywhere: the clips hold only poses
computed here. --check writes nothing and fails if the files in the repo differ from what
this script would write.

How the pose is described: for each arm, three things in MODEL SPACE. Model space is the
standing character seen from above its own feet: x to the character's RIGHT, y FORWARD,
z UP, in blocks, feet at z = 0. The shoulders sit at x = +-0.375, z = 1.39.

  shoulder_forward  degrees the shoulder swings forward (it brings the arm in front of the chest)
  elbow             where the elbow should be
  wrist             where the wrist should be

The upper arm and the forearm are 0.3 blocks long each, so a point that is out of reach is
approached as closely as the arm allows. The script prints where elbows and wrists end up.

Files written (paths from the repo root):
  src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill/cross_guard_temp.json
  src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill/cross_guard_temp_hit.json
"""
import json
import math
import os
import sys

# --------------------------------------------------------------------------- the pose
# The right forearm is the front one. The left is kept closer to the chest so the two
# forearms (each 0.25 thick) cross with as little overlap as the arm length allows.
CROSS = {
    "R": {"shoulder_forward": 30.0, "elbow": (0.12, 0.39, 1.27), "wrist": (-0.07, 0.46, 1.51)},
    "L": {"shoulder_forward": 20.0, "elbow": (-0.12, 0.25, 1.27), "wrist": (0.07, 0.29, 1.51)},
}
# The recoil of a blocked hit: the chest leans back and the cross is pushed toward the body.
RECOIL_CHEST_LEAN_BACK = 7.0     # degrees
RECOIL_PUSH_BACK = 0.07          # blocks, elbows and wrists toward the chest
# Times of the hit clip in seconds: the hit, the deepest point, back in the cross, end.
HIT_TIMES = (0.0, 0.08, 0.35, 0.5)
# The held pose only needs a start and an end; the game loops it.
POSE_TIMES = (0.0, 1.0)

UPPER_ARM = 0.3
OUT_DIR = "src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill"
JOINT_ORDER = [
    "Root", "Thigh_R", "Leg_R", "Knee_R", "Thigh_L", "Leg_L", "Knee_L", "Torso", "Chest", "Head",
    "Shoulder_R", "Arm_R", "Hand_R", "Tool_R", "Elbow_R", "Shoulder_L", "Arm_L", "Hand_L", "Tool_L", "Elbow_L",
]


# --------------------------------------------------------------------------- small maths
def mat_mul(a, b):
    return [[sum(a[r][k] * b[k][c] for k in range(4)) for c in range(4)] for r in range(4)]


def from_flat(flat):
    return [[float(flat[r * 4 + c]) for c in range(4)] for r in range(4)]


def rigid_inverse(m):
    """Inverse of a rotation plus translation (no scale), which is all a joint has here."""
    rot_t = [[m[c][r] for c in range(3)] for r in range(3)]
    t = [m[r][3] for r in range(3)]
    inv = [[rot_t[r][c] for c in range(3)] + [-sum(rot_t[r][k] * t[k] for k in range(3))] for r in range(3)]
    return inv + [[0.0, 0.0, 0.0, 1.0]]


def rotation_x(degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return [[1.0, 0.0, 0.0, 0.0], [0.0, c, -s, 0.0], [0.0, s, c, 0.0], [0.0, 0.0, 0.0, 1.0]]


def rotation_z(degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return [[c, -s, 0.0, 0.0], [s, c, 0.0, 0.0], [0.0, 0.0, 1.0, 0.0], [0.0, 0.0, 0.0, 1.0]]


def sub(a, b):
    return [a[i] - b[i] for i in range(3)]


def add(a, b):
    return [a[i] + b[i] for i in range(3)]


def scale(a, k):
    return [a[i] * k for i in range(3)]


def dot(a, b):
    return sum(a[i] * b[i] for i in range(3))


def cross(a, b):
    return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]


def unit(a):
    length = math.sqrt(dot(a, a))
    if length < 1e-9:
        raise ValueError("two points of the pose are on top of each other")
    return scale(a, 1.0 / length)


def origin(m):
    return [m[0][3], m[1][3], m[2][3]]


# --------------------------------------------------------------------------- the skeleton
def read_skeleton(path):
    """Returns ({joint: parent or None}, {joint: rest matrix relative to its parent})."""
    with open(path, encoding="utf-8") as f:
        armature = json.load(f)["armature"]
    parents, rest = {}, {}

    def walk(node, parent):
        parents[node["name"]] = parent
        rest[node["name"]] = from_flat(node["transform"])
        for child in node.get("children", []):
            walk(child, node["name"])

    for root in armature["hierarchy"]:
        walk(root, None)
    missing = [j for j in JOINT_ORDER if j not in rest]
    if missing:
        raise SystemExit("%s is not Epic Fight's biped model: no joint %s" % (path, ", ".join(missing)))
    return parents, rest


def world_of(joint, local, parents):
    m = local[joint]
    parent = parents[joint]
    while parent is not None:
        m = mat_mul(local[parent], m)
        parent = parents[parent]
    return m


# --------------------------------------------------------------------------- one pose
def elbow_joint(rest_elbow, bend_degrees):
    """The Elbow joint only carries the elbow's corner. In Epic Fight's clips it keeps its
    rest rotation and slides outward along the arm as the elbow bends, from 0.3 to about
    0.4; this follows the same rule."""
    bend_from_rest = max(0.0, min(90.0, bend_degrees + 6.3))
    m = [row[:] for row in rest_elbow]
    m[1][3] = 0.3 + 0.105 * math.sin(math.radians(bend_from_rest))
    return m


def pose(parents, rest, arms, chest_lean_back=0.0):
    """Every joint's matrix relative to its parent for one pose. Joints the pose does not
    mention keep their rest matrix. Returns (matrices, where elbows and wrists ended up)."""
    local = {j: [row[:] for row in rest[j]] for j in rest}
    if chest_lean_back:
        local["Chest"] = mat_mul(rest["Chest"], rotation_x(chest_lean_back))
    reached = {}
    for side, arm in arms.items():
        shoulder, upper, fore, elbow = "Shoulder_" + side, "Arm_" + side, "Hand_" + side, "Elbow_" + side

        # 1. Swing the shoulder forward, around the vertical line through the neck.
        turn = arm["shoulder_forward"] if side == "R" else -arm["shoulder_forward"]
        rest_world = world_of(shoulder, local, parents)
        pivot = origin(rest_world)
        turned = mat_mul(rotation_z(turn), [row[:3] + [0.0] for row in rest_world[:3]] + [[0.0, 0.0, 0.0, 1.0]])
        for r in range(3):
            turned[r][3] = pivot[r]
        parent_world = world_of(parents[shoulder], local, parents)
        local[shoulder] = mat_mul(rigid_inverse(parent_world), turned)

        # 2. Point the upper arm at the elbow and bend the forearm toward the wrist.
        #    In this skeleton a bone runs along its own y axis, and the forearm bends
        #    around the upper arm's x axis.
        shoulder_world = world_of(shoulder, local, parents)
        start = origin(mat_mul(shoulder_world, rest[upper]))
        along = unit(sub(arm["elbow"], start))
        elbow_at = add(start, scale(along, UPPER_ARM))
        to_wrist = unit(sub(arm["wrist"], elbow_at))
        sideways = sub(to_wrist, scale(along, dot(to_wrist, along)))
        bend_axis_z = unit(sideways)
        bend = math.degrees(math.atan2(dot(to_wrist, bend_axis_z), dot(to_wrist, along)))
        axis_x = cross(along, bend_axis_z)
        upper_world = [[axis_x[r], along[r], bend_axis_z[r], start[r]] for r in range(3)] + [[0.0, 0.0, 0.0, 1.0]]
        local[upper] = mat_mul(rigid_inverse(shoulder_world), upper_world)
        # The upper arm keeps its rest distance from the shoulder exactly.
        for r in range(3):
            local[upper][r][3] = rest[upper][r][3]

        bent = rotation_x(bend)
        for r in range(3):
            bent[r][3] = rest[fore][r][3]
        local[fore] = bent
        local[elbow] = elbow_joint(rest[elbow], bend)

        fore_world = world_of(fore, local, parents)
        wrist_at = [sum(fore_world[r][c] * v for c, v in enumerate((0.0, 0.3, 0.0, 1.0))) for r in range(3)]
        reached[side] = {"elbow": origin(fore_world), "wrist": wrist_at, "bend": bend}
    return local, reached


def pushed_back(arms, distance):
    moved = {}
    for side, arm in arms.items():
        moved[side] = dict(arm)
        moved[side]["elbow"] = (arm["elbow"][0], arm["elbow"][1] - distance, arm["elbow"][2])
        moved[side]["wrist"] = (arm["wrist"][0], arm["wrist"][1] - distance, arm["wrist"][2])
    return moved


# --------------------------------------------------------------------------- the files
def clip(times, poses):
    """One track per joint, in Epic Fight's joint order: the times, and for each time the
    joint's matrix as 16 numbers, row after row."""
    tracks = []
    for joint in JOINT_ORDER:
        transforms = [[round(v, 6) + 0.0 for row in p[joint] for v in row] for p in poses]
        tracks.append({"name": joint, "time": list(times), "transform": transforms})
    return {"animation": tracks}


def as_text(data):
    """The same layout tools/clean_animations.py writes: one joint track per line."""
    tracks = data["animation"]
    lines = ["{", '  "animation": [']
    for i, track in enumerate(tracks):
        lines.append("    " + json.dumps(track, separators=(",", ":")) + ("," if i + 1 < len(tracks) else ""))
    lines += ["  ]", "}"]
    return "\n".join(lines) + "\n"


def main(argv):
    args = [a for a in argv[1:] if not a.startswith("--")]
    check = "--check" in argv
    if len(args) != 1:
        raise SystemExit(__doc__)
    parents, rest = read_skeleton(args[0])

    held, reached = pose(parents, rest, CROSS)
    recoil, _ = pose(parents, rest, pushed_back(CROSS, RECOIL_PUSH_BACK), RECOIL_CHEST_LEAN_BACK)
    files = {
        "cross_guard_temp.json": clip(POSE_TIMES, [held, held]),
        "cross_guard_temp_hit.json": clip(HIT_TIMES, [held, recoil, held, held]),
    }

    for side in ("R", "L"):
        r = reached[side]
        print("%s arm: elbow at (%.2f, %.2f, %.2f), wrist at (%.2f, %.2f, %.2f), elbow bent %.0f degrees"
              % ((side,) + tuple(r["elbow"]) + tuple(r["wrist"]) + (r["bend"],)))
    right, left = reached["R"], reached["L"]
    crossed = right["wrist"][0] < 0.0 < left["wrist"][0] and right["elbow"][0] > 0.0 > left["elbow"][0]
    print("forearms cross in front of the body: %s" % ("yes" if crossed else "NO"))
    if not crossed:
        raise SystemExit("the pose is not a cross any more; nothing written")

    repo = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    dirty = False
    for name, data in files.items():
        path = os.path.join(repo, OUT_DIR, name)
        text = as_text(data)
        if check:
            current = open(path, encoding="utf-8").read() if os.path.exists(path) else None
            if current != text:
                print("differs from this script: %s" % path)
                dirty = True
        else:
            with open(path, "w", encoding="utf-8") as f:
                f.write(text)
            print("wrote %s" % path)
    if dirty:
        raise SystemExit(1)


if __name__ == "__main__":
    main(sys.argv)
