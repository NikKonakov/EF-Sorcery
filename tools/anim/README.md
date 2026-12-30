# Procedural Animation Compiler and Physics Linter (`tools/anim/`)

This package compiles declarative Python move specifications into clean Epic Fight 20-joint matrix JSON clips, enforces ten biomechanical and collision gates before any file can pass, and renders a 3-camera contact strip (including Epic Fight's over-the-shoulder player view) for visual inspection.

## Why this tool exists

Patching exported `4x4` JSON matrices directly stacks floating-point drift, foot skating, backward knees, and hand-in-head clipping across iterations. Treat `.json` clips under `src/main/resources/assets/epicfight_sorcery/animmodels/` as compiled outputs and declarative files under `tools/anim/specs/` as the editable source of truth.

## Module checklist (handoff state for any agent)

If a session stops part-way through building or extending `tools/anim/`, check which files below exist and pass `python3 tools/anim/test_anim_engine.py`, then continue from the first unfinished item:

1. `tools/anim/rig.py` — Exact 20-joint Epic Fight biped kinematics (`+X` right, `+Y` forward, `+Z` up, floor at `z = 0`), style stance loader (`divergent_fist_b`, `compact_b`, `planted_b`, `loose_b` frame `0`), C1 quintic/Hermite keyframe curves, relative pose layering over reference stances, human joint clamps, skinning helper bones (`Knee_y = 0.375 + 0.125 * tan(knee / 2)`, `Elbow_y = 0.330 + 0.125 * tan(elbow / 2)`), analytical 2-bone leg IK (`FootLock` with `< 0.005` block drift), and clean JSON export through `tools/clean_animations.py`.
2. `tools/anim/lint.py` — 120 Hz quaternion-nlerp + linear-position validator that exits with `1` (`PROBLEM ...`) on:
   - 3D capsule self-collision (`Hand_L/R` or forearm penetrating `Head`, `Chest`, or `Torso` by `> 0.015` blocks);
   - Grounded foot skating (`> 0.035` blocks drift while grounded) or floor penetration (`z < -0.055` blocks);
   - Anatomical hinge violations (backward knee `< -2 deg` or `> 132 deg`, elbow `< -3 deg` or `> 125 deg`, neck twist `> 75 deg`);
   - Single-frame angular snaps (`> 20 deg` per `1/60 s` frame grounded, `> 28 deg` airborne);
   - Start/end boundary mismatch (`> 0.035` blocks per joint vs expected entry/exit stance);
   - Balance plumb-line drift in stance/recovery windows;
   - Strike kinetic-chain check (`Chest` rotation contributes to the blow and the striking limb follows through past peak contact onset);
   - Over-the-shoulder player camera occlusion warning/check (`eye = (+0.45, -2.40, +1.55)` relative to `Root`);
   - `clean_animations.py` cleanliness, `<= 60` keys/s, `<= 250` KB;
   - Automatic Java timing table output (duration, hit window, peak reach, footfalls, Root travel).
3. `tools/anim/render_preview.py` — Zero-dependency pure-Python PNG contact strip renderer (`zlib` + `struct`, no third-party packages required) drawing three synchronized rows:
   - Row 1: Orthographic Side (`+Y` right, `z = 0` floor line, foot contact ticks);
   - Row 2: Orthographic Front (right limbs red, left limbs blue, center-of-mass tick);
   - Row 3: Perspective Epic Fight Over-the-Shoulder Camera view, highlighting hit-window frames in gold/crimson.
4. `tools/anim/build_clip.py`, `tools/anim/specs/demo_compact_jab.py`, and `tools/anim/test_anim_engine.py` — Unified CLI compiler + unit test suite verifying IK foot locks, collision failures, hinge failures, foot-skate failures, boundary checks, PNG output, and existing repository clip measurements.

## Self-execution prompt (for building or resuming `tools/anim/`)

```text
Read AGENTS.md, docs/agents/agent-coordination.md (section 3), tools/clean_animations.py, tools/intake/check_delivery.py, and tools/anim/README.md.

Continue building or verifying `tools/anim/` from the first incomplete item in the Module checklist of `tools/anim/README.md`.
Constraints:
- Pure Python 3.11+ standard library only so every check and PNG render works in local and cloud CI without extra pip packages.
- English only in code, comments, docstrings, and docs; no dates in comments.
- Do not modify existing game clips under `src/main/resources/` or Java files another agent is editing.
- Verify with `python3 tools/anim/test_anim_engine.py` and `python3 tools/ci/check_repo.py`.
```

## Daily prompt for generating or reworking a move with `tools/anim/`

```text
Read AGENTS.md, docs/agents/agent-coordination.md (section 3), docs/content/animations.md, and tools/anim/README.md.

Task: Author or rework `<STYLE_AND_MOVE>` as a declarative spec in `tools/anim/specs/<style>/<clip_name>.py`.
Rules:
1. Never write raw 4x4 JSON matrices by hand and never patch an existing `.json` clip in place. Define the motion declaratively via `tools/anim/rig.py` with `FootLock` IK on grounded feet, kinetic chain (hips -> chest -> shoulder -> strike), and automatic head tracking.
2. Compile, lint, and render via:
   `python3 tools/anim/build_clip.py tools/anim/specs/<style>/<clip_name>.py --out <clip.json> --preview <preview.png> --expect-start <pose> --expect-end <pose> --kind strike`
3. Do not weaken `tools/anim/lint.py`. Fix the spec until `lint.py` reports 0 errors and 0 warnings.
4. Open `<preview.png>` with your image reader and inspect Row 3 (Over-the-Shoulder Camera) for clear silhouette, anticipation coil, follow-through, and balanced recovery; iterate on the spec at least once after viewing the strip.
5. Update Java timings (`SorceryStyleHits` / `SorcerySpecials` / `Footfalls`) and `docs/content/animations.md` in the same commit, then run `python3 tools/ci/check_repo.py` and `python3 tools/clean_animations.py --check src/main/resources/assets/epicfight_sorcery/animmodels`.
```
