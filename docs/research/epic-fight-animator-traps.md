# Epic Fight animator: fixes made and traps to avoid

As of Dec 20, 2026. Epic Fight 21.17.3 (source commit `48910370`).

1. [Start here](#1-start-here): the short version
2. [Fixes made on Dec 20](#2-fixes-made-on-dec-20): symptom, cause, fix
3. [Traps](#3-traps): how the animator behaves, and how to avoid each problem
4. [What a replacement guard clip must match](#4-what-a-replacement-guard-clip-must-match): checklist for the animation owner
5. [Not verified](#5-not-verified): what nobody has seen in game yet
6. [Sources](#6-sources): files read

Related: `docs/research/epic-fight-guide.md` (the API), `docs/content/animations.md` (the Divergent Fist clips), `docs/agents/codex-intake.md` (bringing clips in), `docs/agents/agent-coordination.md` (where things are).

## 1. Start here

**Most of the guard problems of Dec 20 had one root: a pose is only one layer on top of whatever Epic Fight is already playing, and what is underneath is not a neutral standing figure.**

- [ ] Before making a pose that covers part of the body, check what the clip underneath does with the joints you do not cover (trap 3.3).
- [ ] Before registering a clip for a motion as a default, remember that the default reaches every player and every weapon (trap 3.6).
- [ ] After any change to a pose, ask the author for an in-game look. CI builds the mod and starts a server; it never draws a player (section 5).

The author asked for this file on Dec 20, after the guard work in pull request #28. It holds only what was seen in his tests or read in Epic Fight's code; where something was only read, the row says so.

## 2. Fixes made on Dec 20

**Eight problems came up while the author tested the bare-hand guard; all eight are answered in the branch of #28, and three of the answers are visible in his screenshots.**

| # | What the author saw | Cause | Fix | Where |
|---|---|---|---|---|
| 1 | A Sorcerer cannot block with empty hands | Epic Fight lets a weapon guard only if its moveset has a guard clip, or its weapon category is in the guard skill's list. An empty hand is category "fist", which is in no list | The fist category is added to every guard skill while Epic Fight builds its skills, with a clip function that answers "no clip" for a Human | `combat/guard/BareHandGuard` |
| 2 | The block stops working when something is in the hand | An item Epic Fight has no weapon data for also counts as a fist; tools have their own categories, also in no list | Fist, not-a-weapon, pickaxe, shovel and hoe get the same fallback | `combat/guard/BareHandGuard` |
| 3 | No way to see whether the block or the skill ran | Epic Fight shows nothing when a guard cannot start | `/sorcery test guard` prints a checklist and a chat line per block | `combat/guard/GuardDebug` |
| 4 | Food shakes in the hand while blocking | Guard and "use item" are both on the right mouse button. Epic Fight's client setting `ingame.key_conflict_resolve_scope` defaults to a value that lets the item be used next to the guard | The item use is cancelled on the client while a Sorcerer can guard | `client/GuardUseBlocker` |
| 5 | Even a Sorcerer cannot block until a skill command is typed | Guard is a learned skill. With an empty guard slot there is nothing to cast | The mod keeps its own CE Guard in the guard slot of every Sorcerer | `combat/guard/SorcererSkills` |
| 6 | The guard pose is not a cross: one arm, then arms apart, then hands only meeting | No guard clip Epic Fight ships has crossed forearms. All seven were measured from their clip files | A temporary cross computed from numbers; since Dec 25 every fighting style has a block of its own | `registry/SorceryDefense` |
| 7 | While guarding, the character looks to the right | The first cross moved the torso, head and arms but not the hips. Epic Fight's idle turns the hips 31 degrees to the right and turns the head back (trap 3.3) | The pose uses the mask `root_upper_joints`, as Epic Fight's own guards do, and its hips face straight ahead | `biped/skill/data/<style>_b_guard.json` |
| 8 | Wanted: a fighting stance while battle mode is being activated | The Divergent Fist moveset, with its stance, is not on a Sorcerer's hands until roadmap step 3.1; the wind-up of the stance runs on the server only | The existing stance clip is played while the wind-up lasts; the server tells the clients who is in it. Since Dec 23 only with a weapon in the main hand: bare hands show the stance and walk of their own fighting style | `client/SorcererStance`, `core/data/SorceryView` |
| 9 | Dec 22: after a long block the character cannot get out of it | Not a fault in the mod's guard code: Epic Fight with a sword does the same. Each blocked hit plays a recoil that locks walking and turning; the temporary recoil was registered without a lock time, so it locked for its whole 0.5 s, and a mob in touch lands a blocked hit every 0.5 s (trap 3.13). CE Guard lets a block last longer than stamina alone would, so the chain is met more often | The recoil lets go after 0.2 s, as Epic Fight's parry clips do. Proven from code; what the author felt in game is partly a guess (pull request #45) | `registry/SorceryDefense`, `combat/guard/DashRules` |
| 10 | Dec 22: wanted, a dash for a Sorcerer, also as the way out of a block | Dodge is a learned skill, like Guard. With no movement key held Epic Fight's dodge goes forward, which out of a block is into the mob (trap 3.14) | Epic Fight's Step was put into a Sorcerer's empty dodge slot; since Dec 25 the slot holds the dash and dodges of the fighting style, and with no key held they go back | `combat/guard/SorcererSlots`, `client/DashOutOfGuard`, `combat/guard/DashRules` |
| 11 | Dec 26: with many enemies round him he cannot get out of the block and strike back | Epic Fight's `ControlEngine` has one field for "this key is held" and "this key came too early". A click in the recoil is refused, written into that field, and in the same tick the field is cleared: the click is gone, and so is the note that the block key is held, so nobody sees it being let go and the guard stays up. A click the server refuses does the same. And what is pressed in one tick is sent in no order | The guard keeps its key, an early key is kept beside it, letting go comes first in the tick, packets go out in order. A punch may begin in the recoil at once, not only after its lock of a quarter of a second. Proven from code, not seen in game | `client/HeldGuard`, `mixin/client/ControlEngineMixin`, `registry/SorceryDefense` |
| 12 | Dec 26: wanted, a blow that leaves the guard up | `ActionAnimation.begin`, and so every attack clip, calls `cancelItemUse`, which lets go of a held skill; on the player's own client it also forgets all held keys. `MainFrameAnimation`, and so `GuardAnimation`, does neither | The blow is a `GuardAnimation` that strikes by itself at one moment, with `patch.getDamageSource` and `FloorWave.hit`. What asks for `AttackAnimation` does not see it: hit-stop, the length of its stun and its damage number are told about it by name | `combat/defense/GuardPunish` |

The author's screenshot of the cross shows rows 1, 5 and 6 at work: a Sorcerer holding the crossed guard with empty hands, with no skill command. Rows 2, 3, 4, 7 and 8 wait for his word. Rows 9 and 10 are of Dec 22 and wait for his test of pull request #45.

## 3. Traps

**Each trap says what Epic Fight does, where that was read or seen, and how to stay out of it.**

### 3.1 A clip's layer and joint mask live in a second file

- **What happens:** a clip `biped/skill/x.json` plays on the base layer and moves the whole body unless a file `biped/skill/data/x.json` says otherwise. That file sets the layer (`COMPOSITE_LAYER`), the priority (`HIGH`, `MIDDLE`, ...) and the mask: which joints the clip moves. Only a game client reads it.
- **Read in:** `AnimationSubFileReader`; Epic Fight's `biped/skill/data/guard_greatsword.json`.
- **Avoid:** every pose that should leave the legs alone needs its data file. A clip without one replaces the whole body.

### 3.2 A wrong mask name fails silently

- **What happens:** a mask name without a colon is looked up in Epic Fight's own namespace. A name that does not exist gives the mask "none", which means all joints: the clip then moves the whole body and nothing is logged.
- **Read in:** `JointMaskReloadListener.getJointMaskEntry`.
- **Avoid:** use only these names, the files under Epic Fight's `animmodels/joint_mask/biped/`: `arms`, `left_arms`, `right_arms`, `left_arms_body`, `right_arms_body`, `upper_joints`, `root_upper_joints`, `none`.

### 3.3 The clip underneath is not facing forward

- **What happens:** Epic Fight's idle turns the hips (joint `Root`) to the character's right and turns the head back, so the body stands side-on and the face looks ahead. A pose on top that does not include `Root` inherits the turn: torso and head both end up looking to the right. This was fix 7.
- **Measured from the clip files:**

| Clip | Hips turned right | Hip height |
|---|---|---|
| Epic Fight idle | 31.3 degrees | 0.756 |
| Epic Fight walk | 0 | 0.777 |
| Epic Fight run | 0 | 0.553 |
| Epic Fight greatsword guard | 19.3 | 0.725 |
| Epic Fight sword guard | 22.7 | 0.716 |
| Divergent Fist idle (old, by command only since Dec 23) | 0 (the torso is turned 44 degrees left instead) | 0.571 |
| `divergent_fist_b_idle`, Base's stance | 33 | 0.702 |
| `compact_b_idle`, Brawler | 24 | 0.630 |
| `planted_b_idle`, Powerhouse | 32 | 0.640 |
| `loose_b_idle`, Trickster | 30 | 0.735 |
| Divergent Fist run | 0 | 0.764 |
| Standing at rest (no clip) | 0 | 0.764 |

- **Avoid:** an upper-body pose uses the mask `root_upper_joints`, never `upper_joints` or `arms`, unless it is meant to follow the body underneath. With `root_upper_joints` the pose decides where the hips point. Epic Fight keeps the hip height and the legs from the clip underneath (the mask's rule `keep_child_locrot`, read in `JointMask.KEEP_CHILD_LOCROT`), so the pose does not have to match the height of every idle.
- **Also:** a pose that turns the hips, as Epic Fight's own guards do, has to turn the head back by the same angle, or the face looks sideways.

### 3.4 A whole-body clip brings its own legs

- **What happens:** the recoil of a blocked hit is a `GuardAnimation`. It plays on the base layer and moves every joint for its whole length (0.5 s in Epic Fight's clips). A clip whose legs are simply straight makes the character stand up for that half second, out of whatever stance it was in.
- **Read in:** `GuardAnimation` extends `MainFrameAnimation`. Seen as a number: the temporary recoil has hip height 0.764 against 0.571 of the Divergent Fist idle.
- **Avoid:** a recoil clip needs legs that fit the stance it interrupts. A pose computed from numbers, as the first cross was, does not have that.

### 3.5 A joint the clip leaves out goes to its rest pose

- **What happens:** for a joint with no track in the clip, Epic Fight uses "no change from rest". Inside the mask that means the joint snaps to the rest pose; outside the mask the joint is ignored anyway.
- **Read in:** `Pose.orElseEmpty`.
- **Avoid:** key every joint the mask covers, also those that should not move.

### 3.6 A default clip reaches everyone

- **What happens:** the clip a player shows for a motion ("idle", "walk", "block", ...) comes from the held weapon's moveset, and from the animator's defaults when the weapon has none. Defaults are whatever is registered when the animator is set up (`INIT_ANIMATOR`); they are per entity type, not per path. The temporary cross is the default "block" pose, so a Human whose weapon can guard but has no pose of its own shows the cross too.
- **Read in:** `ClientAnimator.postInit`, `setCurrentMotionsAsDefault`.
- **Avoid:** decide "who" somewhere else than in the default. Two ways are in use: the guard's clip function answers "no clip" for a Human (`BareHandGuard`), and the stance changes the motion per player instead of the clip (trap 3.8).

### 3.7 Clips added after set-up are lost on the next item switch

- **What happens:** when the held item changes, the server sends the weapon's clips for each motion; the client first resets to its defaults, then applies them. Anything added to a player's animator later than set-up, and not as a default, is gone after that. There is no call that removes or keeps a single entry.
- **Read in:** `ServerPlayerPatch.modifyLivingMotionByCurrentItem`, `ClientAnimator.resetLivingAnimations`.
- **Avoid:** register in `INIT_ANIMATOR` and nowhere else.

### 3.8 Changing which motion plays, per player

- **What happens:** a client decides every tick what each player is doing, then posts two events that may change the answer: one for the whole-body motion, one for the upper-body layer. A motion with no registered clip falls back to the idle clip.
- **Read in:** `AbstractClientPlayerPatch.updateMotion`, `EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_BASE` and `..._COMPOSITE`, `ClientAnimator.getLivingMotion`.
- **Used for:** the stance. Its clip is registered for the motion "confront", which Epic Fight defines and uses for no player (no use found in its source), and "idle", "walk" and "run" are changed to "confront" while the player winds the battle-mode stance up. Since Dec 23 not for a player whose idle clip is already the stance of a fighting style: the clip registered for "idle" tells every client that, with no message of our own.
- **Avoid:** do not add a motion of our own for this. Motions are an extensible list shared by all mods; an existing unused one costs nothing.
- **Detail:** "idle" and "in an action" count as the same motion for Epic Fight, so the idle clip is not restarted after an attack. Any other motion, "confront" included, is started again when the attack ends.

### 3.9 Do not wrap Epic Fight's own clips in a selecting clip

- **What happens:** `SelectiveAnimation` picks one of several clips per entity. It does that by adding an event to each of the clips it wraps. Wrapping Epic Fight's idle would put our event on the idle of every mob and player.
- **Read in:** `SelectiveAnimation` constructor.
- **Avoid:** use trap 3.8's event instead.

### 3.10 One registration place for all clips

- **What happens:** Epic Fight allows one animation builder per mod id. A second class cannot register clips of its own.
- **Read in:** `AnimationRegistryEvent.newBuilder`.
- **Avoid:** every clip is registered in `registry/SorceryAnimations.build`, new ones at the end. The one exception is `gametest/StudyClips`, for drawings the built jar must not hold: it adds a second builder to the list `getBuilders()` returns, at the last priority, so no other clip gets another number. What moves with a clip is in `docs/agents/agent-coordination.md`, section 3.

### 3.11 The guard has rules of its own

- A block cancels all of the hit's damage, also when the guard breaks. What a block costs is stamina. Read in `GuardSkill`.
- "No clip" from the guard's clip function means "may not guard". That is how a Human is kept out of the bare-hand guard.
- The client never starts the guard while a shield is held in either hand. A dagger has no guard. Bows, crossbows and tridents use the right mouse button themselves.
- The guard exists only in battle mode.

### 3.12 Coordinates of a clip file

- A clip is a list of joints; each key is a 4x4 matrix, row by row, relative to the parent joint and including the joint's rest position.
- Seen from the character: x is to its right, y is forward, z is up, in blocks. Bones run along their own y axis. Upper arm and forearm are 0.3 long each; the shoulders sit at x = 0.375 either side.
- `Elbow` and `Knee` are helper joints that slide as the limb bends.
- **Avoid:** computing a pose by hand without drawing it.

### 3.13 A guard recoil can freeze the player in place

- `new GuardAnimation(transitionTime, accessor, armature)` locks for the whole clip: no walking, no turning, no attack, no living-motion update. `new GuardAnimation(transitionTime, lockTime, accessor, armature)` locks until `lockTime`. Epic Fight's own parry clips use 0.2 s; its plain guard hits use the short form, so a sword guard freezes the same way.
- A blocked hit calls `GuardSkill.dealEvent`, which through `LivingEntityPatch.countHurtTime` sets `invulnerableTime` to 20. Epic Fight (`VanillaEntityEventHooks`) and vanilla both drop a hit that is not stronger while it is above 10. So a mob that keeps touching the player lands one blocked hit every 10 ticks, which is the length of a 0.5 s recoil: each recoil ends as the next begins.
- A block pushes the blocking player away from the attacker by a tenth of the knockback above normal, which is zero without a knockback enchantment. The mob stays in touch.
- While the guard is held, stamina does not come back, each blocked hit costs more than the last (the penalty resets 2 s after the key is let go), and walking is at half speed.
- Only hits from the front half are blocked. A hit from behind is a real hit: hit stun, in which no skill can start.
- Releasing the guard key always ends the guard (`ControlEngine.handleEpicFightKeyMappings`), in any state. What stays is the recoil clip's lock.
- The short blend into the recoil counts as clip time 0, so a lock time of 0.2 s holds the player for about 0.25 s.
- **Avoid:** a recoil clip without a lock time. The lock of the styles' recoils is `DashRules.GUARD_RECOIL_LOCK_SECONDS`; a GameTest fails when a registered clip still locks after it.

### 3.14 A dodge out of a block with no key held goes into the mob

- A dodge is allowed while a recoil plays: the clip keeps `SKILL_EXECUTABLE` true. Casting it ends the held guard (`Skill.executeOnServer`). It is refused during hit stun and during a guard break; the key press is then kept for 8 ticks and fires when the state allows.
- The dodge takes its direction from the movement keys, also while walking is locked: `ControlEngine` empties the input state then, but `DodgeSkill.gatherArguments` reads the keys again (`InputUtils.sneakingTick`) before it works out the direction. With no key held the dodge goes forward.
- The cast's arguments can be rewritten on the client: `EpicFightEventHooks.Player.CAST_SKILL` fires before the packet is built from `event.getArguments()`. `client/DashOutOfGuard` sets `direction` (0 forward clip, 1 backward clip) to 1 there for a Sorcerer who is guarding and holds no movement key. It reads the keys through `InputManager.getInputState`, which also answers for a controller.
- **Avoid:** reading `Options.keyUp` and the like for this: it ignores controllers, and Epic Fight has the answer already. A first version of the mod's listener did so on the wrong belief that the dodge had lost its keys; a critic found it before the pull request was ready.
- Since Dec 25 a Sorcerer has a dodge skill of the mod's own after all (`combat/defense/StyleDodgeSkill`), because each fighting style has a clip for each way. The way still comes from Epic Fight's arguments; the client only adds how far it is from where the player looks.

## 4. What a replacement guard clip must match

**Every fighting style has its three clips since Dec 25 (`registry/SorceryDefense`, `<style>_b_guard`, `_guard_hit`, `_parry_r` and `_parry_l`); a new version of one has to fit how the guard is played.**

| Clip | Type | Must have |
|---|---|---|
| Held pose, `<style>_b_guard` | Looping `StaticAnimation` | A data file with `COMPOSITE_LAYER`, priority `HIGH`, mask `root_upper_joints`. Hips facing straight ahead, or turned with the head turned back by the same angle: the author wants the character to look straight (fix 7). Every upper-body joint keyed. Both forearms shut in front of the chest: from ahead no opening |
| Recoil, `<style>_b_guard_hit` | `GuardAnimation`, about 0.5 s, registered with the lock time `DashRules.GUARD_RECOIL_LOCK_SECONDS` (trap 3.13) | Whole body. Legs that fit the stance it interrupts (trap 3.4). Starts and ends in the held pose |
| Guard break, optional, suggested id `biped/skill/divergent_fist_guard_break` | `LongHitAnimation` | Whole body. Epic Fight's common stagger stays if none is made |

- [ ] Original work: no file of Epic Fight's and no edit of one.
- [ ] Run `tools/clean_animations.py` on the files.
- [ ] Register in `registry/SorceryDefense`.
- [ ] Ask the author for an in-game look, also while walking and with an item in the hand.

## 5. Not verified

**Nothing in this file about how a pose looks was seen by an agent: a cloud session cannot run the game.**

- CI compiles the mod, runs the unit tests and starts a dedicated server. Client-only classes (`client/GuardUseBlocker`, `client/SorcererStance`) are compiled and never run there.
- The stick figures drawn from the clip files show joint positions. They do not show the player model, the held item or blending between clips.
- Not seen by anyone yet: the stance next to the guard, the stance on other players in multiplayer, the recoil clip out of the stance.
- Rows 9 and 10 of section 2 are read from Epic Fight's code and covered by unit tests and two GameTests. Nobody has seen in game yet that the shorter lock ends the freeze the author met, nor the dash out of a block: `client/DashOutOfGuard` is client-only and never runs in CI. Walking is at half speed while the guard is held, so whether the free quarter second is enough to step away from a slime is open; the dash is the sure way out.

## 6. Sources

Epic Fight 21.17.3 source, read on Dec 20, 2026:

- `yesman/epicfight/api/client/animation/ClientAnimator.java`
- `yesman/epicfight/api/client/animation/AnimationSubFileReader.java`
- `yesman/epicfight/api/client/animation/property/JointMask.java`, `JointMaskEntry.java`, `JointMaskReloadListener.java`
- `yesman/epicfight/api/animation/Pose.java`, `LivingMotion.java`, `LivingMotions.java`
- `yesman/epicfight/api/animation/types/GuardAnimation.java`, `SelectiveAnimation.java`
- `yesman/epicfight/client/world/capabilites/entitypatch/player/AbstractClientPlayerPatch.java`
- `yesman/epicfight/world/capabilities/entitypatch/player/ServerPlayerPatch.java`
- `yesman/epicfight/skill/guard/GuardSkill.java`
- `yesman/epicfight/config/ClientConfig.java`
- Clip files under `assets/epicfight/animmodels/animations/biped/living/` and `biped/skill/`, and the masks under `animmodels/joint_mask/biped/`

The author's reports and screenshots of Dec 20 are in the conversation of pull request [#28](https://github.com/NikKonakov/EF-Sorcery/pull/28).
