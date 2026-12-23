# Divergent Fist animations

As of: 2026-12-23 (stance, walk and run of the four styles added; the rest is of 2026-12-14)

1. [Start here](#1-start-here): what changed, what to test
2. [The clips](#2-the-clips): what each one is, with timings
3. [What was fixed](#3-what-was-fixed): four problems in the old files
4. [How to test in game](#4-how-to-test-in-game): three checks, about 20 minutes
5. [After every Blender export](#5-after-every-blender-export): one command
6. [Ideas for the next animation pass](#6-ideas-for-the-next-animation-pass): optional art changes
7. [Details](#7-details): how the timings were measured, limits, sources

Related: [ROADMAP.md](../ROADMAP.md), the v0.1 roadmap doc (milestone M3, Divergent Fist).

## 1. Start here

**The 10 Divergent Fist clips from the April 2025 version are back, cleaned, and registered through the Epic Fight 21.17 API. Nothing here has been compiled with Gradle or run in game yet.**

Default next step: build, then play each clip with the command in section 4.

- [ ] `./gradlew build` passes
- [ ] Each clip plays with `/epicfight animator play` (section 4, check 1)
- [ ] The combo works with the test datapack (section 4, check 2)
- [ ] Note any clip whose hit lands too early or too late, then adjust its numbers in `SorceryAnimations.java`

## 2. The clips

**Seven attacks, two old stance clips, one early sketch, and since Dec 23 stance, walk and run of the four fighting styles. Red frames in the previews are the hit window.**

In the previews the right side of the body is red and the left side is blue. The top row is the side view (forward is to the right), the bottom row is the front view. "moved" is how far the body has travelled forward, in blocks.

| Clip | What it is | Length | Hit window | Hits with | Used by |
|---|---|---|---|---|---|
| `biped/combat/divergent_fist_auto_1` | Left jab | 0.42 s | 0.03 to 0.13 s | Left hand | Combo, hit 1 |
| `biped/combat/divergent_fist_auto_2` | Right straight | 0.33 s | 0.08 to 0.20 s | Right hand | Combo, hit 2 |
| `biped/combat/divergent_fist_auto_3` | Left finisher with a wind-up | 0.33 s | 0.17 to 0.28 s | Left hand | Combo, hit 3 |
| `biped/combat/divergent_fist_dash` | Dash punch, travels about 6 blocks | 0.42 s | 0.17 to 0.34 s | Right hand, large box | Dash attack (CE Rush) |
| `biped/combat/divergent_fist_strong_strike` | Crouched right punch | 0.33 s | 0.09 to 0.20 s | Right hand | Not used yet |
| `biped/skill/divergent_fist_heavy_punch_skill` | Step in, pull back, right haymaker | 1.45 s | 1.08 to 1.30 s | Right hand | Not used yet |
| `biped/skill/divergent_fist_triple_kick_skill` | Jumping triple kick | 4.0 s | 0.73 to 0.85, 0.93 to 1.05, 1.23 to 1.38 s | Left leg | Not used yet |
| `biped/combat/divergent_fist_triple_kick` | Early sketch of the kick | 0.75 s | 0.55 to 0.70 s | Left leg | Not used, kept to compare |
| `biped/living/divergent_fist_idle` | Old fighting stance | 0.67 s loop | none | none | Nothing since Dec 23; still plays by command |
| `biped/living/divergent_fist_run` | Old run | 0.67 s loop | none | none | Nothing since Dec 23; still plays by command |

### Stance, walk and run of the four fighting styles

**Twelve loops, three per style, made by a Claude agent on the author's word of Dec 22 and Dec 23. Nobody has seen them in game yet.** All are in `biped/living/`; the file name is the prefix plus `_idle`, `_walk` or `_run`.

| Prefix | Style | Stance | Walk | Run | How it should read |
|---|---|---:|---:|---:|---|
| `divergent_fist_b` | Plain | 2.50 s | 0.55 s | 0.70 s | Guarded: side-on, the front arm stays up as a shield |
| `compact_b` | Step-in | 2.40 s | 0.50 s | 0.65 s | Compact and quick, on the balls of the feet |
| `planted_b` | Braced | 3.00 s | 0.62 s | 0.75 s | Broad and heavy: the walk puts its weight over every step, chest open, breathes deep |
| `loose_b` | Folding | 2.80 s | 0.60 s | 0.67 s | Loose: a slouching stroll with late arms, a run with the arms trailing behind, a head that flicks aside |

![stances](animations/styles_b_idle.png)

![walks](animations/styles_b_walk.png)

![runs](animations/styles_b_run.png)

- **Speed:** a walk clip fits 4.32 blocks per second, a run clip 5.61, the normal walk and sprint of the game. Epic Fight plays a clip faster or slower with the player, so the planted foot should stay put. Measured on the clip files against a floor that moves at those speeds, it slides by 0.03 to 0.22 blocks per second on average.
- **Other speeds:** slower than normal, Epic Fight slows the clip in the same proportion. Faster than a normal sprint, for example with a speed effect, the clip gets no faster and the feet will slide. Walking backward plays the walk in reverse, walking sideways has no clip of its own.
- **Size:** 20 to 60 keys per second, 53 to 143 KB a clip.
- **Not in the clips:** sneaking, jumping, falling and swimming stay Epic Fight's.

The air attack uses Epic Fight's own fist air attack, because there is no Divergent Fist air clip yet.

### Previews

Combo hit 1, `divergent_fist_auto_1`

![auto 1](animations/divergent_fist_auto_1.png)

Combo hit 2, `divergent_fist_auto_2`

![auto 2](animations/divergent_fist_auto_2.png)

Combo hit 3, `divergent_fist_auto_3`

![auto 3](animations/divergent_fist_auto_3.png)

Dash punch, `divergent_fist_dash`

![dash](animations/divergent_fist_dash.png)

Strong strike, `divergent_fist_strong_strike`

![strong strike](animations/divergent_fist_strong_strike.png)

Heavy punch, `divergent_fist_heavy_punch_skill`

![heavy punch](animations/divergent_fist_heavy_punch_skill.png)

Triple kick, `divergent_fist_triple_kick_skill` (first 1.9 s of 4.0 s)

![triple kick](animations/divergent_fist_triple_kick_skill.png)

Kick sketch, `divergent_fist_triple_kick`

![kick sketch](animations/divergent_fist_triple_kick.png)

Idle, `divergent_fist_idle`

![idle](animations/divergent_fist_idle.png)

Run, `divergent_fist_run`

![run](animations/divergent_fist_run.png)

### Crouch, jump, fall and landing of the four fighting styles

**Twenty clips, five per style, made by a Claude agent on the author's word of Dec 23. Nobody has seen them in game yet.** All are in `biped/living/`; the file name is the style's prefix (`divergent_fist_b`, `compact_b`, `planted_b`, `loose_b`) plus the ending below. They are registered in `registry/SorceryStandardMotions.java`.

| Ending | Motion | Length | What it is |
|---|---|---:|---|
| `_kneel` | Crouching on the spot | 2.40 to 3.00 s loop | The style's stance, lower: same feet, same guard |
| `_sneak` | Crouched step | 0.80 to 1.07 s loop | Made for 1.30 blocks per second, the normal sneaking speed. A play speed modifier keeps the planted foot on its spot at any speed |
| `_jump` | Jump | 0.50 s | Pose only: the game lifts the player. Ends in the stance as the feet come down |
| `_fall` | Falling fast | 1.00 to 1.60 s loop | Starts in a drop of more than a block, never in a plain jump |
| `_landing` | Landing after a fall that hurts | 0.833 s | Exactly as long as Epic Fight's own, because it locks the player. Ends in the stance |

![crouch, jump, fall and landing](animations/styles_b_standard.png)

- **Made for the new stances.** They start and end in `*_b_idle`. Next to the old stance `divergent_fist_idle` they would jump.
- **What stays Epic Fight's:** swimming, floating, climbing, riding, sitting, flying, sleeping, dying, digging, eating, drinking. Looked at next to the four stances, nothing breaks. A rider hurt by the mount's fall also keeps Epic Fight's reaction (`fist/MountedLanding`).
- **First person:** a long fall shows the plain hand, as standing and walking do. Epic Fight's own fall has an arm pose and a camera shake there; these clips have none.
- **Measured on the files:** no joint leaves human limits, nothing passes through the body or the floor, also in the blends to and from stance, walk and run. The planted foot of the crouched step drifts by 0.05 blocks per second or less.
- **Size:** 31 to 65 keys, 1.6 MB for all twenty.

## 3. What was fixed

**The poses are yours and were not changed. Four technical problems were fixed.**

| Problem | Where | Effect in game | Fix |
|---|---|---|---|
| Keyframes not in time order | 6 clips: auto 1, auto 2, strong strike, kick sketch, heavy punch, triple kick | Epic Fight looks keys up by time and assumes they are sorted, so keys added later in Blender were skipped or played at the wrong moment | Keys sorted by time |
| Blender helper bones in the file | 6 clips had 3 IK tracks each | Dead weight; Epic Fight skips them | Tracks removed |
| A whole mesh and armature inside a clip | Kick sketch | Dead weight, and Epic Fight's model must not be shipped in this mod | Blocks removed |
| Root on the ground, hips lifted through the thighs and torso | Idle and run | When Epic Fight layers an attack over the stance, it takes Root from one clip and Torso from another, and the body would sink or stretch | Root moved up to the hips; every other joint stays exactly where it was |

Two more changes:

| Change | Why |
|---|---|
| Heavy punch holds its last pose 0.2 s longer (1.25 s became 1.45 s) | The punch landed on the very last frame, so the hit had no time to register and no recovery |
| Clips registered in code with measured timings | The 2025 registry used phase times longer than the clips, and two entries pointed at the wrong files |

One file was not restored: `living/test.json`, an unused copy of the idle with a slightly deeper squat.

## 4. How to test in game

**Three checks, about 20 minutes in total. Check 1 needs nothing but the build.**

1. Build and start the client (about 5 minutes).
   ```
   ./gradlew build
   ./gradlew runClient
   ```
2. Check 1, single clips (about 5 minutes). In a world with cheats on, stand near a mob and run the command once per clip. The attack clips deal real hits.
   ```
   /epicfight animator play @s epicfight_sorcery:biped/combat/divergent_fist_auto_1
   ```
   Replace the last part with any clip id from the table in section 2.
3. Check 2, the combo (about 5 minutes). Bare hands cannot use the moveset yet, so a test datapack gives it to a stick.
   1. Copy the folder `tools/test-datapack/divergent_fist_stick` into `run/saves/<your world>/datapacks/`.
   2. In game run `/reload`.
   3. Hold a stick in Epic Fight battle mode. Left click three times for the combo. Sprint and left click for the dash.
4. Check 3, what to look at (about 5 minutes).

| Look at | Good | If not |
|---|---|---|
| Does the hit land when the fist or foot is out? | Hit sound and particle at full reach | Change that clip's numbers in `SorceryAnimations.java`; the order is antic, preDelay, contact, recovery |
| Idle and run while holding the stick | Feet on the ground, body does not sink | The Root fix in `tools/clean_animations.py` needs another look |
| Dash distance | About 6 blocks in the open | Shorten the root travel in Blender |
| Triple kick | Three hits, you can move again about 1.8 s in | Move the third phase's recovery time |

## 5. After every Blender export

**Run the cleaning script once. It is safe to run it again and again.**

```
python3 tools/clean_animations.py src/main/resources/assets/epicfight_sorcery/animmodels/animations
```

| Command | What it does |
|---|---|
| `python3 tools/clean_animations.py --check PATH` | Reports problems, changes nothing |
| `python3 tools/clean_animations.py PATH` | Fixes files in place |
| `python3 tools/clean_animations.py --hold-tail 0.2 one_clip.json` | Also repeats the last pose 0.2 s later |

The script needs Python 3 and nothing else. `--hold-tail` adds time on every run, so use it once per clip.

## 6. Ideas for the next animation pass

**Optional art changes for Blender. None of them is needed to test this branch.**

| Idea | Clip | Why |
|---|---|---|
| Add a small forward step on Root | Auto 1, 2, 3 | The three hits have no body travel, so the combo does not close distance on its own |
| Add a short return pose after the hit | Auto 3, strong strike | Both end frozen at full reach |
| Trim the stand-up | Triple kick | The clip runs to 4.0 s, but the action is over by about 1.8 s |
| Draw an air attack | New clip | The moveset borrows Epic Fight's fist air attack |

## 7. Details

### How the timings were measured

The hand and foot positions were computed for every clip at 120 samples per second from the keyframes and the Epic Fight biped bind pose. A hit window opens just before the fist or foot reaches full speed and closes when it reaches full reach. These are starting values; the in-game feel decides.

### Values carried over from the 2025 version

| Value | Now | Note |
|---|---|---|
| Combo impact | x2.7 | Balance pass in M3 |
| Combo stun | Hold | Balance pass in M3 |
| Hit particle | Epic Fight `air_burst` | Placeholder until the VFX adapter exists |
| Dash collider | Box with half-size 1 block, offset (0, -1, -0.1) from the right hand | Check the reach in game |

### Limits of this branch

| Limit | Meaning |
|---|---|
| Not built with Gradle | The build needs downloads that the cloud workspace cannot reach. The Java was type-checked against hand-written copies of the Epic Fight signatures only |
| Not run in game | Every timing is measured, none is felt |
| Bare hands do not use the moveset | That needs the bare-hand hook from the v0.1 roadmap. The `epicfight_sorcery:divergent_fist` preset is ready for it |
| No Black Flash, no second impact, no custom VFX | Later roadmap steps. Nothing in the VFX code was touched |
| Epic Fight source was read at branch 1.21.1 | It may be slightly newer than the released 21.17.3.1 jar |

### Sources

- [Epic Fight source, branch 1.21.1](https://github.com/Epic-Fight/epicfight/tree/1.21.1): `AnimationManager`, `AttackAnimation`, `ComboAttackAnimation`, `Moveset`, `WeaponCapability`, `AnimatorCommand`
- The April 2025 version of this repository (commit `11f7412`): the original clips and registry
