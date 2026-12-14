#!/usr/bin/env python3
"""Clean Epic Fight animation clips exported from Blender.

Epic Fight 21.17 reads keyframes in file order and then binary-searches them by
time, so a track whose "time" array is not ascending plays wrong: keys that were
added later in Blender are skipped. This script fixes that and a few other
export leftovers. It only reorders and removes data; poses are never changed,
except for the two opt-in/explained cases below.

What it does to every *.json clip it is given (files or folders):
  1. sorts the keys of every track by time (transforms move with their times);
  2. drops tracks that are not biped joints (IK helper bones such as "IK-Thigh_R");
  3. drops top-level "vertices" and "armature" blocks (a mesh + armature export
     does not belong in a clip, and Epic Fight's own model must not be shipped);
  4. re-anchors Root when a clip keeps Root on the ground and lifts the hips
     through Thigh_R/Thigh_L/Torso instead (every joint keeps its world pose;
     Root just moves up to the hips, like in every Epic Fight clip, so layered
     animations that take Root and Torso from different clips still line up);
  5. with --hold-tail SECONDS, repeats the last pose once more, SECONDS later.

Usage:
  python3 tools/clean_animations.py --check PATH...   # report only, exit 1 if dirty
  python3 tools/clean_animations.py PATH...           # fix files in place
  python3 tools/clean_animations.py --hold-tail 0.2 one_clip.json

Files under a "data" or "pov" folder are animation side files, not clips, and
are skipped. Only the default (matrix) clip format is supported.
"""
import argparse
import json
import os
import sys

BIPED_JOINTS = [
    "Root", "Thigh_R", "Leg_R", "Knee_R", "Thigh_L", "Leg_L", "Knee_L", "Torso", "Chest", "Head",
    "Shoulder_R", "Arm_R", "Hand_R", "Tool_R", "Elbow_R", "Shoulder_L", "Arm_L", "Hand_L", "Tool_L", "Elbow_L",
]
KEEP_TRACKS = set(BIPED_JOINTS) | {"Coord"}
ROOT_CHILDREN = ("Torso", "Thigh_R", "Thigh_L")
# Translation of the hip midpoint relative to Root in the biped bind pose (Root-local axes).
BIND_HIP_OFFSET = (0.0, -0.003, 0.0)
REANCHOR_DISTANCE = 0.3
EPS = 1e-6


def find_clips(paths):
    for path in paths:
        if os.path.isdir(path):
            for folder, _, names in sorted(os.walk(path)):
                if os.path.basename(folder) in ("data", "pov"):
                    continue
                for name in sorted(names):
                    if name.endswith(".json"):
                        yield os.path.join(folder, name)
        else:
            yield path


def translation(m):
    return (m[3], m[7], m[11])


def rotate(m, v):
    """Apply the 3x3 part of a row-major 4x4 matrix to a vector."""
    return tuple(m[r * 4] * v[0] + m[r * 4 + 1] * v[1] + m[r * 4 + 2] * v[2] for r in range(3))


def shifted(m, delta):
    out = list(m)
    out[3] += delta[0]
    out[7] += delta[1]
    out[11] += delta[2]
    return out


def reanchor_root(tracks, notes):
    root = tracks.get("Root")
    thighs = [tracks.get("Thigh_R"), tracks.get("Thigh_L")]
    if root is None or None in thighs:
        return
    first = root["transform"][0]
    if any(max(abs(a - b) for a, b in zip(key, first)) > EPS for key in root["transform"]):
        return  # Root is animated: it already carries the body
    a, b = (translation(t["transform"][0]) for t in thighs)
    hips = tuple((a[i] + b[i]) / 2.0 for i in range(3))
    delta = tuple(hips[i] - BIND_HIP_OFFSET[i] for i in range(3))
    if sum(d * d for d in delta) ** 0.5 < REANCHOR_DISTANCE:
        return
    # Root' = Root * T(delta); child' = T(-delta) * child  =>  Root' * child' == Root * child
    root["transform"] = [shifted(key, rotate(key, delta)) for key in root["transform"]]
    for name in ROOT_CHILDREN:
        if name in tracks:
            tracks[name]["transform"] = [shifted(key, tuple(-d for d in delta)) for key in tracks[name]["transform"]]
    notes.append("Root moved from the ground to the hips (%.3f up along Root)" % delta[1])


def clean(clip, hold_tail=0.0):
    notes = []
    if clip.get("format", "matrix") != "matrix":
        raise ValueError("only the matrix clip format is supported")
    for key in ("vertices", "armature"):
        if key in clip:
            del clip[key]
            notes.append('removed top-level "%s"' % key)

    kept = []
    for track in clip["animation"]:
        if track["name"] not in KEEP_TRACKS:
            notes.append('removed helper track "%s"' % track["name"])
            continue
        times = track["time"]
        if len(times) != len(track["transform"]):
            raise ValueError('track "%s": %d times but %d transforms' % (track["name"], len(times), len(track["transform"])))
        order = sorted(range(len(times)), key=lambda i: times[i])
        if order != list(range(len(times))):
            track["time"] = [times[i] for i in order]
            track["transform"] = [track["transform"][i] for i in order]
            notes.append('sorted keys of "%s"' % track["name"])
        if len(set(track["time"])) != len(track["time"]):
            raise ValueError('track "%s" has two keys at the same time' % track["name"])
        kept.append(track)
    clip["animation"] = kept

    reanchor_root({t["name"]: t for t in kept}, notes)

    if hold_tail > 0.0:
        end = max(t["time"][-1] for t in kept) + hold_tail
        for track in kept:
            track["time"].append(round(end, 6))
            track["transform"].append(list(track["transform"][-1]))
        notes.append("last pose held until %.3f s" % end)
    return notes


def dump(clip):
    """One track per line: stable and small diffs."""
    head = {k: v for k, v in clip.items() if k != "animation"}
    lines = ["{"]
    for key, value in head.items():
        lines.append("  %s: %s," % (json.dumps(key), json.dumps(value)))
    lines.append('  "animation": [')
    tracks = clip["animation"]
    for i, track in enumerate(tracks):
        lines.append("    " + json.dumps(track, separators=(",", ":")) + ("," if i + 1 < len(tracks) else ""))
    lines.append("  ]")
    lines.append("}")
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("paths", nargs="+", help="clip files or folders")
    parser.add_argument("--check", action="store_true", help="report problems, change nothing")
    parser.add_argument("--hold-tail", type=float, default=0.0, metavar="SECONDS", help="repeat the last pose SECONDS after the end")
    args = parser.parse_args()

    dirty = 0
    for path in find_clips(args.paths):
        with open(path) as f:
            text = f.read()
        clip = json.loads(text)
        if "animation" not in clip:
            continue
        notes = clean(clip, 0.0 if args.check else args.hold_tail)
        new_text = dump(clip)
        length = max(t["time"][-1] for t in clip["animation"])
        if notes or new_text != text:
            dirty += 1
            if not args.check:
                with open(path, "w") as f:
                    f.write(new_text)
        summary = []
        for kind in ("sorted keys", "removed helper track"):
            count = sum(1 for n in notes if n.startswith(kind))
            if count:
                summary.append("%s x%d" % (kind, count))
        summary += [n for n in notes if not n.startswith(("sorted keys", "removed helper track"))]
        print("%-70s %.3f s  %s" % (path, length, "; ".join(summary) or ("reformatted" if new_text != text else "clean")))
    if args.check and dirty:
        print("%d clip(s) need cleaning" % dirty)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
