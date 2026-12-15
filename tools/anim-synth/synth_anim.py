#!/usr/bin/env python3
"""
synth_anim.py - decode / re-encode / synthesize Epic Fight animation JSON (stdlib only).

Conventions (mirroring Epic Fight 21.17.3 JsonAssetLoader + Blender exporter):
  * Everything here is done in *Blender space*, column-vector math, M = T * R * S.
    The loader's BLENDER_TO_MINECRAFT_COORD correction is applied to both the root
    bind matrix and the root keyframes, so it cancels in the per-joint delta.
  * "MATRIX" format (default, no "format" key): each keyframe is the joint's posed
    transform relative to its (deform) parent, as 16 floats, row-major (Blender
    Matrix rows flattened). Delta used at runtime: D = L_bind^-1 * M.
  * "ATTRIBUTES" format ("format": "attributes"): each keyframe is D itself as
    {"loc":[x,y,z], "rot":[w,x,y,z] (Blender quaternion), "sca":[x,y,z]}.
  * Runtime sampling: binary search on "time" (seconds), lerp translation/scale,
    normalized lerp (nlerp with sign flip) for rotation.

Usage:
  python3 -I synth_anim.py roundtrip <armature.json> <anim.json> [...]
  python3 -I synth_anim.py punch <armature.json> <out.json> [--format matrix|attributes]
  python3 -I synth_anim.py info <armature.json>
"""
import json
import math
import sys

COORD_BONE = "Coord"

# ---------------------------------------------------------------- matrices
def ident():
    return [[1.0 if r == c else 0.0 for c in range(4)] for r in range(4)]

def mmul(a, b):
    return [[sum(a[r][k] * b[k][c] for k in range(4)) for c in range(4)] for r in range(4)]

def from_rowmajor(flat):
    return [list(map(float, flat[r * 4:r * 4 + 4])) for r in range(4)]

def to_rowmajor(m):
    return [m[r][c] for r in range(4) for c in range(4)]

def minv(m):
    """General 4x4 inverse (Gauss-Jordan)."""
    a = [row[:] + [1.0 if i == j else 0.0 for j in range(4)] for i, row in enumerate(m)]
    for col in range(4):
        piv = max(range(col, 4), key=lambda r: abs(a[r][col]))
        if abs(a[piv][col]) < 1e-12:
            raise ValueError("singular matrix")
        a[col], a[piv] = a[piv], a[col]
        p = a[col][col]
        a[col] = [v / p for v in a[col]]
        for r in range(4):
            if r != col:
                f = a[r][col]
                a[r] = [vr - f * vc for vr, vc in zip(a[r], a[col])]
    return [row[4:] for row in a]

def apply(m, v):
    return [sum(m[r][c] * (v[c] if c < 3 else 1.0) for c in range(4)) for r in range(3)]

# ---------------------------------------------------------------- quaternions (w, x, y, z), standard / Blender
def qnorm(q):
    n = math.sqrt(sum(c * c for c in q)) or 1.0
    return [c / n for c in q]

def qmul(a, b):
    w1, x1, y1, z1 = a
    w2, x2, y2, z2 = b
    return [w1 * w2 - x1 * x2 - y1 * y2 - z1 * z2,
            w1 * x2 + x1 * w2 + y1 * z2 - z1 * y2,
            w1 * y2 - x1 * z2 + y1 * w2 + z1 * x2,
            w1 * z2 + x1 * y2 - y1 * x2 + z1 * w2]

def q_to_m3(q):
    w, x, y, z = q
    return [[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
            [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
            [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]]

def m3_to_q(r):
    tr = r[0][0] + r[1][1] + r[2][2]
    if tr > 0:
        s = math.sqrt(tr + 1.0) * 2
        q = [0.25 * s, (r[2][1] - r[1][2]) / s, (r[0][2] - r[2][0]) / s, (r[1][0] - r[0][1]) / s]
    elif r[0][0] > r[1][1] and r[0][0] > r[2][2]:
        s = math.sqrt(1.0 + r[0][0] - r[1][1] - r[2][2]) * 2
        q = [(r[2][1] - r[1][2]) / s, 0.25 * s, (r[0][1] + r[1][0]) / s, (r[0][2] + r[2][0]) / s]
    elif r[1][1] > r[2][2]:
        s = math.sqrt(1.0 + r[1][1] - r[0][0] - r[2][2]) * 2
        q = [(r[0][2] - r[2][0]) / s, (r[0][1] + r[1][0]) / s, 0.25 * s, (r[1][2] + r[2][1]) / s]
    else:
        s = math.sqrt(1.0 + r[2][2] - r[0][0] - r[1][1]) * 2
        q = [(r[1][0] - r[0][1]) / s, (r[0][2] + r[2][0]) / s, (r[1][2] + r[2][1]) / s, 0.25 * s]
    q = qnorm(q)
    return q if q[0] >= 0 else [-c for c in q]   # Blender's decompose() also yields w >= 0 in practice

def q_axis_angle(axis, deg):
    n = math.sqrt(sum(a * a for a in axis))
    ax = [a / n for a in axis]
    h = math.radians(deg) / 2
    return [math.cos(h)] + [a * math.sin(h) for a in ax]

def q_from_euler_xyz(deg3):
    """Blender 'XYZ' Euler: R = Rz * Ry * Rx (X applied first)."""
    qx = q_axis_angle([1, 0, 0], deg3[0])
    qy = q_axis_angle([0, 1, 0], deg3[1])
    qz = q_axis_angle([0, 0, 1], deg3[2])
    return qmul(qz, qmul(qy, qx))

def nlerp(a, b, t):
    """Exactly MathUtils.lerpQuaternion: sign flip on negative dot, linear blend, normalize."""
    dot = sum(x * y for x, y in zip(a, b))
    if dot < 0:
        b = [-c for c in b]
    return qnorm([(1 - t) * x + t * y for x, y in zip(a, b)])

# ---------------------------------------------------------------- TRS
def compose(loc, q, sca):
    r = q_to_m3(q)
    m = ident()
    for i in range(3):
        for j in range(3):
            m[i][j] = r[i][j] * sca[j]
        m[i][3] = loc[i]
    return m

def decompose(m):
    """Like Blender Matrix.decompose(): scale = column lengths, rotation = normalized columns."""
    loc = [m[0][3], m[1][3], m[2][3]]
    sca = [math.sqrt(sum(m[r][c] ** 2 for r in range(3))) for c in range(3)]
    det = (m[0][0] * (m[1][1] * m[2][2] - m[1][2] * m[2][1])
           - m[0][1] * (m[1][0] * m[2][2] - m[1][2] * m[2][0])
           + m[0][2] * (m[1][0] * m[2][1] - m[1][1] * m[2][0]))
    if det < 0:
        sca[0] = -sca[0]
    r3 = [[m[r][c] / (sca[c] or 1.0) for c in range(3)] for r in range(3)]
    return loc, m3_to_q(r3), sca

# Epic Fight's BLENDER_TO_MINECRAFT_COORD = createRotatorDeg(-90, X): (x, y, z)_blender -> (x, z, -y)_mc
B2M = [[1, 0, 0, 0], [0, 0, 1, 0], [0, -1, 0, 0], [0, 0, 0, 1]]

# ---------------------------------------------------------------- armature
class Armature:
    def __init__(self, path):
        d = json.load(open(path))
        arm = d["armature"]
        self.fmt = (arm.get("armature_format") or d.get("armature_format") or "matrix").lower()
        self.order = [n for n in arm["joints"] if n != COORD_BONE]
        self.local = {}
        self.parent = {}
        self.children = {}

        def walk(node, parent):
            name = node["name"]
            if name == COORD_BONE:
                for ch in node.get("children", []):
                    walk(ch, parent)
                return
            t = node["transform"]
            if isinstance(t, list):
                self.local[name] = from_rowmajor(t)
            else:
                self.local[name] = compose(t["loc"], t["rot"], t["sca"])
            self.parent[name] = parent
            self.children.setdefault(name, [])
            if parent:
                self.children[parent].append(name)
            for ch in node.get("children", []):
                walk(ch, name)

        walk(arm["hierarchy"][0], None)
        self.root = self.order[0]
        self.bind_world = self.fk({})

    def fk(self, deltas):
        """deltas: name -> 4x4 delta D. Returns name -> model-space matrix (Blender space)."""
        out = {}
        for name in self.order:
            p = self.parent[name]
            pm = out[p] if p else ident()
            out[name] = mmul(mmul(pm, self.local[name]), deltas.get(name, ident()))
        return out

    def tree_lines(self, name=None, depth=0):
        name = name or self.root
        lines = ["  " * depth + name]
        for ch in self.children[name]:
            lines += self.tree_lines(ch, depth + 1)
        return lines

# ---------------------------------------------------------------- animation decode / encode
def anim_format(d):
    f = d.get("format")
    return "attributes" if (f and f.lower() == "attributes") else "matrix"

def decode(anim_json, arm):
    """Returns (fmt, tracks) with tracks = [(name, [(time, D 4x4), ...]), ...] in file order.
    Coord tracks and joints unknown to the armature are kept with L = identity (like the loader
    does for Coord)."""
    fmt = anim_format(anim_json)
    tracks = []
    for entry in anim_json["animation"]:
        name = entry["name"]
        times, transforms = entry["time"], entry["transform"]
        if len(times) != len(transforms):
            raise ValueError("time/transform size mismatch in " + name)
        L = arm.local.get(name, ident())
        Linv = minv(L)
        keys = []
        for t, tr in zip(times, transforms):
            if isinstance(tr, list):            # matrix keyframe (the loader also auto-detects per key)
                D = mmul(Linv, from_rowmajor(tr))
            else:
                D = compose(tr["loc"], tr["rot"], tr["sca"])
            keys.append((float(t), D))
        tracks.append((name, keys))
    return fmt, tracks

def r6(v):
    v = round(v, 6)
    return 0.0 if v == 0 else v

def encode(tracks, arm, fmt, extra=None):
    out = {}
    if fmt == "attributes":
        out["format"] = "attributes"
    anim = []
    for name, keys in tracks:
        L = arm.local.get(name, ident())
        tr_list = []
        for _, D in keys:
            if fmt == "attributes":
                loc, q, s = decompose(D)
                tr_list.append({"loc": [r6(v) for v in loc], "rot": [r6(v) for v in q], "sca": [r6(v) for v in s]})
            else:
                tr_list.append([r6(v) for v in to_rowmajor(mmul(L, D))])
        anim.append({"name": name, "time": [round(t, 4) for t, _ in keys], "transform": tr_list})
    out["animation"] = anim
    if extra:
        out.update(extra)
    return out

# ---------------------------------------------------------------- runtime-equivalent sampling
def sample(keys, t):
    """TransformSheet.getInterpolationInfo + JointTransform.interpolate (lerp/nlerp/lerp)."""
    if not keys:
        return ident()
    if t < 0:
        t = keys[-1][0] + t
    b, e = 0, len(keys) - 1
    while e - b > 1:
        i = b + (e - b) // 2
        if keys[i][0] <= t < keys[i + 1][0]:
            b, e = i, i + 1
            break
        if keys[i][0] > t:
            e = i
        elif keys[i + 1][0] <= t:
            b = i
    span = keys[e][0] - keys[b][0]
    p = 1.0 if span == 0 else min(max((t - keys[b][0]) / span, 0.0), 1.0)
    l0, q0, s0 = decompose(keys[b][1])
    l1, q1, s1 = decompose(keys[e][1])
    lerp = lambda a, c: [x + (y - x) * p for x, y in zip(a, c)]
    return compose(lerp(l0, l1), nlerp(q0, q1, p), lerp(s0, s1))

def pose_at(tracks, arm, t):
    deltas = {name: sample(keys, t) for name, keys in tracks if name in arm.local}
    return arm.fk(deltas)

# ---------------------------------------------------------------- comparison helpers
def max_json_diff(a, b):
    """Max absolute numeric difference between two decoded animation JSONs (same structure)."""
    worst = 0.0
    for ea, eb in zip(a["animation"], b["animation"]):
        assert ea["name"] == eb["name"]
        worst = max([worst] + [abs(x - y) for x, y in zip(ea["time"], eb["time"])])
        for ta, tb in zip(ea["transform"], eb["transform"]):
            if isinstance(ta, list):
                worst = max([worst] + [abs(x - y) for x, y in zip(ta, tb)])
            else:
                for k in ("loc", "sca"):
                    worst = max([worst] + [abs(x - y) for x, y in zip(ta[k], tb[k])])
                # q and -q are the same rotation
                d1 = max(abs(x - y) for x, y in zip(ta["rot"], tb["rot"]))
                d2 = max(abs(x + y) for x, y in zip(ta["rot"], tb["rot"]))
                worst = max(worst, min(d1, d2))
    return worst

def max_delta_diff(t1, t2):
    worst = 0.0
    for (n1, k1), (n2, k2) in zip(t1, t2):
        assert n1 == n2 and len(k1) == len(k2)
        for (_, A), (_, B) in zip(k1, k2):
            worst = max([worst] + [abs(A[r][c] - B[r][c]) for r in range(4) for c in range(4)])
    return worst

def max_world_pos_diff(tr1, tr2, arm, times):
    worst = 0.0
    for t in times:
        p1, p2 = pose_at(tr1, arm, t), pose_at(tr2, arm, t)
        for n in arm.order:
            worst = max([worst] + [abs(p1[n][r][3] - p2[n][r][3]) for r in range(3)])
    return worst

def roundtrip(arm, path):
    orig = json.load(open(path))
    fmt, tracks = decode(orig, arm)
    same = encode(tracks, arm, fmt)
    other_fmt = "attributes" if fmt == "matrix" else "matrix"
    other = encode(tracks, arm, other_fmt)
    _, tracks_other = decode(json.loads(json.dumps(other)), arm)
    _, tracks_same = decode(json.loads(json.dumps(same)), arm)
    end = max(k[-1][0] for _, k in tracks)
    times = [end * i / 20 for i in range(21)]
    nkeys = sum(len(k) for _, k in tracks)
    return {
        "file": path, "format": fmt, "tracks": len(tracks), "keys": nkeys, "length_s": end,
        "same_format_json_maxdiff": max_json_diff(orig, same),
        "same_format_delta_maxdiff": max_delta_diff(tracks, tracks_same),
        "cross_format(%s)_delta_maxdiff" % other_fmt: max_delta_diff(tracks, tracks_other),
        "cross_format_world_pos_maxdiff_blocks": max_world_pos_diff(tracks, tracks_other, arm, times),
    }

# ---------------------------------------------------------------- synthesis
def rot_delta(arm, joint, euler_deg, space):
    """Delta rotation for `joint`.
    space='local': Euler XYZ in the bone's own axes (what Blender pose mode keys).
    space='model': Euler XYZ about the *Minecraft model-space* axes (x, y=up, z), measured in the
                   bind pose, converted into the bone's local frame: D = B^-1 * R * B."""
    q = q_from_euler_xyz(euler_deg)
    if space == "local":
        return q
    # model axes (MC) -> Blender axes: R_blender = M2B * R_mc * B2M
    bw = arm.bind_world[joint]
    b_rot = [[bw[r][c] for c in range(3)] for r in range(3)]
    bq = m3_to_q([[v / math.sqrt(sum(bw[k][c] ** 2 for k in range(3))) for c, v in enumerate(row)] for row in b_rot])
    m2b_q = q_axis_angle([1, 0, 0], 90.0)            # inverse of B2M (-90 deg about X)
    q_blender = qmul(m2b_q, qmul(q, [m2b_q[0], -m2b_q[1], -m2b_q[2], -m2b_q[3]]))
    bq_inv = [bq[0], -bq[1], -bq[2], -bq[3]]
    return qnorm(qmul(bq_inv, qmul(q_blender, bq)))

def loc_delta(arm, joint, loc_mc):
    """Translation given in Minecraft model space (blocks) -> the joint's local frame, using the
    bind-pose orientation of the joint (exact for Root, which has no parent)."""
    bw = arm.bind_world[joint]
    v = [loc_mc[0], -loc_mc[2], loc_mc[1]]            # MC -> Blender: inverse of (x,y,z)->(x,z,-y)
    r = [[bw[i][j] for j in range(3)] for i in range(3)]
    # r is orthogonal up to scale: local = r^T v / |col|^2
    out = []
    for j in range(3):
        n2 = sum(r[i][j] ** 2 for i in range(3)) or 1.0
        out.append(sum(r[i][j] * v[i] for i in range(3)) / n2)
    return out

def synthesize(arm, desc):
    """desc = {"keys": [{"time": t, "joints": {name: {"rot": [x,y,z] deg, "space": "model"|"local",
                       "loc": [x,y,z] blocks, "loc_space": "model"|"local"}}}, ...]}
    Every armature joint gets a key at every listed time (unspecified joints = bind pose)."""
    tracks = []
    for name in arm.order:
        keys = []
        for k in desc["keys"]:
            spec = k["joints"].get(name, {})
            q = rot_delta(arm, name, spec.get("rot", [0, 0, 0]), spec.get("space", "model"))
            loc = spec.get("loc", [0, 0, 0])
            if spec.get("loc_space", "model") == "model":
                loc = loc_delta(arm, name, loc)
            keys.append((float(k["time"]), compose(loc, q, [1, 1, 1])))
        tracks.append((name, keys))
    return tracks

# A right straight punch, poses written from scratch (not copied from Epic Fight assets).
# Model space = Minecraft model axes as Epic Fight renders the biped: +Y up, character's front = -Z,
# character's right = +X (derived from the bind pose and from where EF's own fist animations put the hands).
# With that frame: +X rotation swings a hanging limb forward, +Y rotation turns the right side forward,
# -X rotation on Torso leans forward. Root "loc" is in model space; horizontal Root motion becomes entity
# movement for ActionAnimation/AttackAnimation (ActionAnimation.correctRootJoint), vertical stays in the pose.
GUARD = {
    "Root": {"loc": [0.0, -0.05, 0.0]},
    "Torso": {"rot": [-5, 0, 0]},
    "Chest": {"rot": [0, -20, 0]},
    "Head": {"rot": [5, 20, 0]},
    "Arm_R": {"rot": [60, 0, -15]},
    "Hand_R": {"rot": [85, 0, 0]},
    "Arm_L": {"rot": [65, 0, 15]},
    "Hand_L": {"rot": [90, 0, 0]},
    "Thigh_R": {"rot": [-15, 0, 5]}, "Leg_R": {"rot": [-20, 0, 0]},
    "Thigh_L": {"rot": [20, 0, -5]}, "Leg_L": {"rot": [-25, 0, 0]},
}

def _pose(base, **over):
    p = {k: dict(v) for k, v in base.items()}
    for k, v in over.items():
        p[k] = v
    return p

PUNCH_R = {
    "keys": [
        {"time": 0.0, "joints": GUARD},
        {"time": 0.08, "joints": _pose(GUARD,               # wind-up: chest turns away, fist chambers
            Chest={"rot": [0, -35, 0]}, Head={"rot": [5, 35, 0]},
            Arm_R={"rot": [50, 0, -10]}, Hand_R={"rot": [100, 0, 0]})},
        {"time": 0.16, "joints": _pose(GUARD,               # contact: twist through, right arm straight forward
            Root={"loc": [0.0, -0.08, -0.15]},
            Torso={"rot": [-10, 0, 0]},
            Chest={"rot": [0, 30, 0]}, Head={"rot": [10, -30, 0]},
            Shoulder_R={"rot": [0, 10, 0]},
            Arm_R={"rot": [95, 0, -5]}, Hand_R={"rot": [0, 0, 0]},
            Arm_L={"rot": [55, 0, 20]}, Hand_L={"rot": [100, 0, 0]},
            Thigh_R={"rot": [-20, 0, 5]}, Leg_R={"rot": [-10, 0, 0]},
            Thigh_L={"rot": [30, 0, -5]}, Leg_L={"rot": [-35, 0, 0]})},
        {"time": 0.24, "joints": _pose(GUARD,               # brief hold at full extension
            Root={"loc": [0.0, -0.08, -0.15]},
            Torso={"rot": [-10, 0, 0]},
            Chest={"rot": [0, 28, 0]}, Head={"rot": [10, -28, 0]},
            Shoulder_R={"rot": [0, 10, 0]},
            Arm_R={"rot": [92, 0, -5]}, Hand_R={"rot": [5, 0, 0]},
            Arm_L={"rot": [55, 0, 20]}, Hand_L={"rot": [100, 0, 0]},
            Thigh_R={"rot": [-20, 0, 5]}, Leg_R={"rot": [-10, 0, 0]},
            Thigh_L={"rot": [30, 0, -5]}, Leg_L={"rot": [-35, 0, 0]})},
        {"time": 0.45, "joints": _pose(GUARD, Root={"loc": [0.0, -0.05, -0.15]})},  # recover, keep the step
    ]
}

def mc(p):
    """Blender-space point -> Minecraft model space (B2M)."""
    return apply(B2M, p)

def info(arm):
    print("armature format:", arm.fmt)
    print("\n".join(arm.tree_lines()))
    print("\nbind-pose joint positions, Minecraft model space (blocks):")
    for n in arm.order:
        w = arm.bind_world[n]
        print("  %-11s %s" % (n, [round(v, 3) for v in mc([w[0][3], w[1][3], w[2][3]])]))

def main(argv):
    if len(argv) < 3:
        print(__doc__)
        return 1
    cmd, arm = argv[1], Armature(argv[2])
    if cmd == "info":
        info(arm)
    elif cmd == "roundtrip":
        for p in argv[3:]:
            res = roundtrip(arm, p)
            print(json.dumps(res, indent=1))
    elif cmd == "punch":
        out = argv[3]
        fmt = "matrix"
        if "--format" in argv:
            fmt = argv[argv.index("--format") + 1]
        tracks = synthesize(arm, PUNCH_R)
        js = encode(tracks, arm, fmt)
        with open(out, "w") as f:
            json.dump(js, f, indent=1)
        # self-checks: decode what we wrote and compare; report hand trajectory in MC space
        _, back = decode(json.load(open(out)), arm)
        print("written", out, "format", fmt, "tracks", len(back))
        print("re-decode delta max diff:", max_delta_diff(tracks, back))
        for t in [k["time"] for k in PUNCH_R["keys"]]:
            pose = pose_at(back, arm, t)
            g = lambda n: [round(v, 3) for v in mc([pose[n][0][3], pose[n][1][3], pose[n][2][3]])]
            print("  t=%.2f  Root=%s Hand_R(wrist)=%s Tool_R=%s Tool_L=%s Arm_R(shoulder)=%s" % (
                t, g("Root"), g("Hand_R"), g("Tool_R"), g("Tool_L"), g("Arm_R")))
    else:
        print(__doc__)
        return 1
    return 0

if __name__ == "__main__":
    sys.exit(main(sys.argv))
