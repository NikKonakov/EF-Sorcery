# R8: Epic Fight animation format, and how to make animations without Blender

Sources: Epic Fight core `epicfight (Epic Fight source checkout)` (1.21.1, 48910370, v21.17.3) and the Blender addon `addons/blender-json-addon` (b9c6844). Java paths below are relative to `src/main/java/yesman/epicfight/`, and assets are under `src/main/resources/assets/epicfight/animmodels/`. **C** means I saw it in the code or data. **I** means I inferred it.

**Short answer:** the format is simple, and it can be generated reliably. Each joint has its own track: a list of times in seconds, plus a transform per time, given relative to the joint's parent. My script reads EF files, re-encodes them, and writes new ones, and the round trip matches to about 1e-6. Nothing was tested in-game.

---

## 1. File format

### Animation JSON (`animmodels/animations/<path>.json`)
```
{ "format": "attributes",              // optional; missing = MATRIX
  "animation": [ { "name": "Root", "time": [0.0, 0.05, ...], "transform": [ ... ] }, ... ],
  "fps": 24.0,                          // written by exporter, ignored by loader
  "camera"/"visibilities"/"root"/"limited_view_degrees"   // only in pov/ sub-files
  "constructor"/"properties"            // only for datapack (unregistered) animations }
```
- **Only `animation` is required. `format` is optional.** **C**: `JsonAssetLoader.java:558-559` and `:674-676` (defaults to MATRIX). In the corpus, every per-joint entry has exactly the keys `name`, `time` and `transform` (7548 entries). The top-level keys are `animation` (350 files), plus `format` (22) or camera keys. **C** (my tally script)
- **`time`** is in seconds and must be ascending. `time` and `transform` must be the same length, or loading throws an error (`:713-718`). Negative timestamps are skipped (`:726`). The clip length is the largest time of any track (`:615-619`). **C**
- **MATRIX keyframe:** 16 floats in row-major order (Blender `Matrix` rows flattened). The loader reads them into an LWJGL-style column-major `OpenMatrix4f` and then calls `transpose()`, which brings back the Blender matrix (`:738-747`; `OpenMatrix4f.java:146`). The value is the joint's **posed transform relative to its parent, bind pose included**. Example: Chest at rest = translation (0, 0.3, 0). **C**
- **ATTRIBUTES keyframe:** `{"loc":[x,y,z], "rot":[w,x,y,z], "sca":[x,y,z]}`. This is the **delta from bind** (the same idea as Blender's `matrix_basis`), not the full local transform. The loader uses `fromPrimitives(loc, -x, -y, -z, w, sca)` (`:759-777`), so it conjugates the Blender quaternion. That is correct because EF's quaternion↔matrix code is transposed: `fromQuaternion` writes m01 = 2(xy−zw) (`OpenMatrix4f.java:799`) and `toQuaternion` mirrors it (`:726`). The net effect is that EF quaternion = conj(Blender quaternion), and the matrices agree. **C**
- **Units and axes:** distances are in blocks (biped hip height about 0.76). Data is stored in Blender axes (Z up). `BLENDER_TO_MINECRAFT_COORD = rotate(-90°, X)` maps (x, y, z)_blender to (x, z, −y)_MC (`JsonAssetLoader.java:55`). In MATRIX format it is applied only to the **first track that matches a joint** (`rootCorrection`, `:609, :621, :749-751`) and to the armature root (`:506, :531`), so it cancels out in the delta. **C** In EF model space the biped's front is **−Z**, its right is +X and up is +Y. **I**: I worked this out from bind positions and from the hands and Root of `fist_auto2` and `fist_dash` moving toward −Z, not from renderer code.
- **Track order:** `Root` must come first in MATRIX files, because of the "first track gets root correction" rule. **C**
- **`Coord` track (optional):** if a track named `Coord` is not in the armature, it is loaded with an identity bind and root correction. For `ActionAnimation`s it becomes `ActionAnimationProperty.COORD`, which is explicit root motion (`:593-602`). **C** It appears in `tachi_auto2`, `tachi_auto3` and `dagger_dual_dash`.
- **Sub-files** (`AnimationManager.java:122-133, :239-247`, client only):
  - `<dir>/data/<name>.json` holds client properties: `trail_effects` (start_time, end_time, joint, item_skin_hand), `multilayer`, `layer`, `priority` and joint `masks` (`AnimationSubFileReader.java:98-215`).
  - `<dir>/pov/<name>.json` holds first-person settings (`camera`, `visibilities`, `root`, `limited_view_degrees`, `sync_frame`). It can carry its own `animation` (`:225-302`). **C**

### Armature JSON (`animmodels/entity/biped.json`)
- `armature.joints` is the list of names, and its order sets the joint ids (`Coord` is skipped). `armature.hierarchy[0]` is a tree of `{name, transform, children}`. `transform` is the bind matrix relative to the parent: row-major MATRIX by default, or loc/rot/sca when `armature_format: "attributes"`. The loader auto-detects which one is present (`JsonAssetLoader.java:436-547`). **C**
- Biped tree (20 joints, MATRIX format). **C**:
```
Root
  Thigh_R → Leg_R, Knee_R          Thigh_L → Leg_L, Knee_L
  Torso → Chest → Head
                  Shoulder_R → Arm_R → Hand_R → Tool_R ; Arm_R → Elbow_R
                  Shoulder_L → Arm_L → Hand_L → Tool_L ; Arm_L → Elbow_L
```
- Bind pose in MC model space, in blocks: Root (0, 0.764, 0); Chest y=1.114; Head and Shoulder y=1.514; Arm_R (0.375, 1.394); Hand_R (wrist) y=1.094; Tool_R (0.375, 0.822, 0.029). The bind pose is **arms hanging down**, not a T-pose. **C** (computed with `synth_anim.py info`)

## 2. Loader path
1. `StaticAnimation.loadAnimation()` (`StaticAnimation.java:126-142`) calls `AnimationManager.loadAnimationClip(...)` (`AnimationManager.java:108-120`). That reads the JSON through `JsonAssetLoader`, using the ResourceManager first and falling back to the mod jar on a server (`JsonAssetLoader.java:68-112`). It then calls `loadClipForAnimation` (`:549-625`), or `loadAllJointsClipForAnimation` when an IK definition exists. **C**
2. Joints are matched **by exact name** with `armature.searchJointByName`. A name that is not in the armature is skipped with a debug log, except `Coord` (`:591-606`). **C** Joints the file leaves out get no sheet, so `Pose.orElseEmpty` returns an identity delta and the joint stays at bind pose, or lower layers fill it (`Pose.java:61`). **I** for the render path.
3. Per keyframe, MATRIX: `D = L_bind⁻¹ · (B2M if root) · M`, then `JointTransform.fromMatrix`, then the quaternion is normalized. ATTRIBUTES: `D = T·R·S` directly (`:709-786`). **C**
4. Final joint matrix = `parent · L_bind · D` (`AnimationTransformEntry.java:11` binding order; `JointTransform.java:129` `toMatrix` = T·R·S). **C**
5. **Interpolation:** binary search for the surrounding keys (`TransformSheet.java:284-314`). Translation and scale are lerped. Rotation uses **nlerp**: sign flip when dot < 0, linear blend, normalize (`MathUtils.java:417-452`). It is not slerp, and there are no curves or tangents, so you need dense keys to get easing. **C**
6. **Dedicated server:** for `AttackAnimation`, it loads only the joints on the path to each collider joint, e.g. Root→Torso→Chest→Shoulder_R→Arm_R→Hand_R→Tool_R (`:567-589`; `Armature.java:166`). Plain `MainFrameAnimation`s keep their timing. Non-action animations keep no transform data (`:562, :611`). So the server **does** need the JSON (in the mod jar) for collider positions. **C**
7. **Root motion:** for action and attack animations, the horizontal Root translation is removed from the rendered pose and turns into entity movement (`ActionAnimation.java:201-214`, plus `MoveCoordFunctions`). **C**

## 3. What the Blender exporter does (`compat.py`)
- **Armature** (`export_armature`, `:227`): skips bones that don't deform and promotes their children. `transform = deform_parent.matrix_local⁻¹ @ bone.matrix_local`. Writes a flattened row-major matrix (`wrap_matrix`, `:88`, round 6) or a decomposition (`:100`). **C**
- **Animation** (`export_animation`, `:310`): collects the integer frames that have fcurve keys for each bone, or every frame with "bake". For each frame it calls `scene.frame_set(t)` (`:371`) and takes `pose_bone.matrix` in armature space (`:385`).
  - MAT: writes `parent_pose⁻¹ @ pose`.
  - ATTR: writes `bone_local_rel⁻¹ @ parent_pose⁻¹ @ pose`, decomposed into loc, rot (wxyz) and sca.
  - Every bone always gets a key at frame 0 and at the last frame. **C**
- **Time:** `round(frame / scene.fps, 4)` (`:433`). Matrix and TRS values are rounded to 6 decimals. Optional "optimize" removes the middle keys of runs of identical transforms (`:170`). **C**
- **Output:** `armature`/`armature_format` if enabled, `format: "attributes"` for ATTR, `animation`, and `fps` (`:686-706`). The default animation format is **ATTR** (`:534`). **C** EF's own shipped files are mostly MATRIX (246 of the 269 biped files I tested).

## 4. Registering and playing a custom animation (addon)
```java
@EventBusSubscriber(modid = MODID)   // AnimationRegistryEvent is an IModBusEvent
public class SorceryAnimations {
  public static AnimationManager.AnimationAccessor<ComboAttackAnimation> DIVERGENT_JAB;
  @SubscribeEvent public static void register(AnimationManager.AnimationRegistryEvent e) {
    e.newBuilder(MODID, SorceryAnimations::build); }
  static void build(AnimationManager.AnimationBuilder b) {
    DIVERGENT_JAB = b.nextAccessor("biped/combat/divergent_jab", acc ->
      new ComboAttackAnimation(0.08F, 0.05F, 0.15F, 0.25F, null,
          Armatures.BIPED.get().toolR, acc, Armatures.BIPED)); } }
```
- The file then lives at `assets/<modid>/animmodels/animations/biped/combat/divergent_jab.json`. The path is built in `StaticAnimation.java:97-104`. **C** The pattern is copied from `Animations.java:449-452, 845-848` and `epicskins/animation/EpicSkinsAnimations.java`. The event is posted during common setup (`EpicFightMod.java:276-281`). **C**
- Optional `.../combat/data/divergent_jab.json` for trails, and `.../pov/` for first person. **C**
- To play it, call `LivingEntityPatch.playAnimationSynchronized(accessor, transitionModifier)` on the server. It plays the animation and sends `SPAnimatorControl` (`LivingEntityPatch.java:665-671`). Other options are `playAnimation`, `playAnimationInClientSide` (`:676`) and `reserveAnimation`. You can also put it in a weapon moveset's combo list (`EpicFightMovesets.java:214`). **C**
- Unregistered JSONs under `animmodels/animations` can also become animations (datapack style), but only if they contain `"constructor": {"invocation_command": ...}` plus optional `"properties"` (`AnimationManager.java:374-412`). For an addon, Java registration is the cleaner route. **C**

## 5. Synthesis: `tools/anim-synth/synth_anim.py` (stdlib only)
The script and its sample left the repository on Dec 22, 2026; their last copy is in commit `acbe713`.

The script works in Blender space with column vectors.
- **decode:** MATRIX gives `D = L⁻¹·M`, ATTR gives `D = T·R·S`.
- **encode:** MATRIX writes `L·D` (row-major, round 6), ATTR writes decompose(D) as loc, rot (wxyz), sca.
- **sample:** a copy of EF's binary search plus lerp/nlerp.
- **fk:** `parent·L·D`, then B2M for MC coordinates.
- **synthesize:** builds keys from a high-level description. Rotations are Euler XYZ in degrees, in `local` bone axes or in `model` axes (MC: +Y up, front −Z), converted as `D = B⁻¹·R·B` using the bind orientation. Root `loc` is in model space. Every joint gets a key at every listed time.

Commands:
```
python3 -I synth_anim.py info <biped.json>
python3 -I synth_anim.py roundtrip <biped.json> <anim.json>...
python3 -I synth_anim.py punch <biped.json> <out.json> [--format matrix|attributes]
```

**Round-trip results** (all against `entity/biped.json`). **C**:

| file | fmt | keys | same-format JSON max diff | cross-format delta max diff | world-pos diff (blocks) |
|---|---|---|---|---|---|
| fist_auto1 | matrix | 77 | **0.0** | 1.7e-6 | 2.5e-6 |
| fist_auto2 | matrix | 81 | **0.0** | 1.9e-6 | 1.6e-6 |
| fist_dash | matrix | 94 | **0.0** | 1.6e-6 | 1.4e-6 |
| emote/salute | attributes | 80 | 1.0e-6 | 5.8e-7 | 8.8e-7 |
| tachi_auto3 (+Coord) | matrix | 153 | **0.0** | 2.1e-6 | 1.8e-6 |

Batch run over **all 269 biped animation files** (246 matrix, 23 attributes; `data/` excluded): there were 0 parse failures. Worst same-format difference was 2e-6, which is the 6-decimal rounding. Worst cross-format delta difference was 9.7e-5. **C**

**Sample:** `tools/anim-synth/sample_punch.json` is a right straight punch in ATTRIBUTES format: guard, then wind-up at 0.08 s, contact at 0.16 s (chest twists +30°, right arm forward +95°, small −0.15 forward step), hold at 0.24 s, recover at 0.45 s.
- **Verified:** it parses with the same schema the loader expects. Decoding it again matches within 1.4e-6. The matrix-format version gives the same world pose (diff 1e-6). Forward kinematics puts Tool_R at about (−0.08, 1.21, −0.93), in front of the chest at contact, and the guard fist near chin height.
- **Not verified:** how it looks in game, whether the Euler signs and angles read as a good punch, collider timing, and blending with EF's link animations. The poses were written from scratch, so treat it as a first draft for a Blender-free pipeline, not a finished move.

**Recommended pipeline:**
1. Describe poses as data (joint → model-space Euler plus a time).
2. Add easing by sampling extra keys yourself, because the runtime only does nlerp.
3. Write ATTRIBUTES.
4. Register with `ComboAttackAnimation` timings (antic, contact, recovery) that line up with your contact key. That gives a clean hook for the Black Flash timing window, since contact = the phase time.

## 6. Risks and limits
- **Names and armature:** tracks must use the biped's exact joint names. A typo is skipped silently (debug log only). MATRIX files bake in the bind pose of the armature they were made for, so if EF changes `biped.json`, MATRIX animations drift while ATTRIBUTES deltas don't. **C/I**
- **Root rules:** in MATRIX files `Root` must be the first track. Horizontal Root translation becomes entity movement in attack and action animations. **C**
- **Server:** attack animations need every joint on the collider path, and the JSON must ship inside the mod jar (it loads on a dedicated server). **C**
- **Math quirks:** EF's `toQuaternion` normalizes rows rather than columns (`OpenMatrix4f.java:726+`), so a non-uniform scale (e.g. Hand_L 1.02 in fist_auto1) gives a slightly different rotation than Blender's. Keep scale at 1. **C/I**
- **Interpolation:** nlerp is not constant-speed for big rotations. Keep the gap between keys under about 90°. **C/I**
- **"model" space:** it is relative to the bind orientation, not the current parent pose. That is exact for Root and approximate further down the chain. **I**
- **Licence:**
  - EF code is GPL-3.0 (`LICENSE`). EF assets are "All rights reserved… may not be copied, modified, distributed, or used… without prior written permission" (`LICENSE-ASSETS`). **C**
  - **Do not ship EF's animation JSONs, or edits of them, in Epic Fight: Sorcery.**
  - Use ATTRIBUTES for anything you distribute: those files hold only your own deltas, with no copied bind matrices. MATRIX files embed numbers taken from `biped.json`.
  - Reading `biped.json` locally while authoring is a grey area. A safe way to keep using it: describe your poses yourself, and don't base new animations on decoded EF animations. I am not a lawyer, so check with the Epic Fight team if it matters.
- **Untrusted data:** I treated the repos as data only. I ran no code from them, and nothing in them tried to give instructions.
