# Divergent Fist animations

As of: 2026-12-23 (the hits, stance, walk and run of the four styles added; the rest is of 2026-12-14)

1. [Start here](#1-start-here): what changed, what to test
2. [The clips](#2-the-clips): what each one is, with timings
3. [What was fixed](#3-what-was-fixed): four problems in the old files
4. [How to test in game](#4-how-to-test-in-game): three checks, about 20 minutes
5. [After every Blender export](#5-after-every-blender-export): one command
6. [Ideas for the next animation pass](#6-ideas-for-the-next-animation-pass): optional art changes
7. [Details](#7-details): how the timings were measured, limits, sources

Related: [ROADMAP.md](../ROADMAP.md), the v0.1 roadmap doc (milestone M3, Divergent Fist).

## 1. Start here

**Every fighting style moves and strikes with clips of its own since Dec 23. The clips of April 2025 and other moves that are not in use lie in [unused-moves](unused-moves/README.md), outside the game. Nobody has seen the new clips in game yet.**

Default next step: build, then play each clip with the command in section 4.

- [ ] `./gradlew build` passes
- [ ] Each clip plays with `/epicfight animator play` (section 4, check 1)
- [ ] The four combos work with bare hands (section 4, check 2)
- [ ] Note any clip whose hit lands too early or too late, then adjust its line in `SorceryStyleHits.java`

## 2. The clips

**Stance, walk, run and the ordinary hits of the four fighting styles, all made since Dec 23. Red frames in the previews are the hit window. The old set of April 2025 is in [unused-moves](unused-moves/april-2025-set.md).**

In the previews the right side of the body is red and the left side is blue. The top row is the side view (forward is to the right), the bottom row is the front view. "moved" is how far the body has travelled forward, in blocks.

### Stance, walk and run of the four fighting styles

**Twelve loops, three per style, made by a Claude agent on the author's word of Dec 22 and Dec 23.** The author played the first versions on Dec 24. All of them were changed after that, see below; nobody has seen the changed ones in game yet. All are in `biped/living/`; the file name is the prefix plus `_idle`, `_walk` or `_run`.

| Prefix | Style | Stance | Walk | Run | How it should read |
|---|---|---:|---:|---:|---|
| `divergent_fist_b` | Plain | 5.00 s | 0.60 s | 0.70 s | Guarded and calm: side-on with both fists under the chin. Walking and running, the hands come down between belt and ribs and swing with the step |
| `compact_b` | Step-in | 4.80 s | 1.20 s, four steps | 1.30 s, four steps | Compact and quick, on the balls of the feet. Walking, the fists stay ready at the chest and both elbows drive with every step |
| `planted_b` | Braced | 6.00 s | 0.62 s | 0.75 s | Broad and heavy: the walk puts its weight over every step, chest open, breathes deep |
| `loose_b` | Folding | 5.60 s | 1.20 s, four steps | 0.67 s | Loose: a slouching stroll with late arms, a run with the arms trailing behind, a head that looks aside slowly |

![stances](animations/styles_b_idle.png)

![walks](animations/styles_b_walk.png)

![runs](animations/styles_b_run.png)

- **Speed:** a walk clip fits 4.32 blocks per second, a run clip 5.61, the normal walk and sprint of the game. Epic Fight plays a clip faster or slower with the player, so the planted foot should stay put. Measured on the clip files against a floor that moves at those speeds, it slides by 0.03 to 0.22 blocks per second on average.
- **Other speeds:** slower than normal, Epic Fight slows the clip in the same proportion. Faster than a normal sprint, for example with a speed effect, the clip gets no faster and the feet will slide. Walking backward plays the walk in reverse, walking sideways has no clip of its own.
- **Changed on Dec 24, after the author's first look in game:**
  - **No jerks.** Step-in's stance no longer throws the front shoulder to the right in every loop, and Folding's stance and crouch no longer snap the head to the right.
  - **Slower trunk.** The walks of Step-in and Folding and the run of Step-in are loops of four steps instead of two, so the trunk sways once in four steps. The chest of Step-in's walk turns at most 102 degrees per second, 360 before, that of Plain's walk 89, 127 before. Epic Fight's own walk has 96.
  - **Feet on the floor.** In all four stances the shoes stood on one edge, the other up to 0.30 blocks in the air. Now the soles lie on the floor and press 0.03 blocks into it, as Epic Fight's own clips do; Step-in's rear heel stays up by 0.09, the front foot by 0.07 at most. In the walks the lower foot stays within 0.02 blocks of the ground between two steps, 0.08 before. In the runs of Plain, Step-in and Folding the lower foot rises by at most 0.09 between two steps, up to 0.21 before.
  - **Arms that come from the step.** In the walk and run of Plain and the walk of Step-in the foot turns the hips, the hips the shoulders, and both arms swing from the shoulders, the same half a loop apart. The author picked both walks from sketches on Dec 24, after he rejected a version in which the front hand moved for no reason. Plain's stance holds the fists 0.10 blocks lower, so that they come up from the walk without a jump. No hand is inside chin, chest or trunk any more, in the three runs of Plain, Step-in and Braced too.
  - The crouch, crouched step, jump and landing of all four styles follow their new stances. In the crouch Step-in and Folding hold the back straighter, so that the head no longer hangs in front of the feet.
  - Braced's trunk turns a little less in the run, 180 degrees per second instead of 211. Left as it was: his walk, 224. Folding's hands brush its own thighs in the crouched step and the landing, by 0.08 blocks at most.
- **Standing is work** (the author, Dec 25: "more life in every animation"). Stance, crouch and block of all four styles move two to four times as far as before, slowly and with the feet on the floor. Hips lead, shoulders answer, hands come last, and the eyes stay on the enemy:
  - **Step-in** steps in and out: the front foot goes out, he sinks behind it and slips to both sides, then the rear foot goes back and he rises. The body stays over its place, because Epic Fight throws away where the hips are the moment a blow begins.
  - **Braced** rolls his weight from one leg to the other, the open arms follow. **Plain** shifts its weight and tightens the guard. **Folding** sways, and the head hangs after the shoulders.
  - **The first picture is the one of before,** and every blow, parry and landing begins and ends in it. Keep it, and keep the hips within 0.07 blocks of it, or he jumps when a blow begins.
  - In the block only the trunk and the arms move: the legs come from the stance below it.
  - **Redrawn later on Dec 25** after the author's word that the figures looked like plastic, legs moving under a trunk that did not: in all four stances the hips start, the chest follows, then the shoulders, the head and the hands. Half the size of the first try, which he found too much. **Folding** jerked from right to left: his hips, trunk and head go sideways less than half as far and half as fast, and the right knee no longer snaps out of the straight leg he begins with.
- **The storm of kicks goes straight** (the author, Dec 25: he jerks too much from right to left, "take only the series of kicks in the air"). In `chase_b_storm`, `chase_b_storm_hop` and `chase_b_storm_miss` hips, trunk and head go sideways about half as far, and the player himself, and the camera with him, no longer zigzags: 0.09 blocks sideways instead of 0.63. Every foot meets the enemy where it did, within 0.06 blocks. His other blows keep their sway.
- **Legs and heads** (the author, Dec 25: one leg bends far too much, and the head stands upright on a leaning back like a dummy's). The limits are the furthest bends of Epic Fight's own clips: 100 degrees for the knee of the leg that carries him (`roll_forward`, `blade_rush_execute`), 131 for a free knee, 113 for an elbow, 96 when crouched, 72 in a run. Where the trunk leans by more than 24 degrees the head takes about half of the lean, 0.05 s later. Fists, feet and times of the blows are the same.
  - **Braced,** 27 clips: `planted_b_air`, `planted_b_auto_3_follow`, `planted_b_auto_4`, `planted_b_dash_charge`, `planted_b_dash_charge_miss`, `planted_b_kneel`, `planted_b_landing`, `planted_b_run`, `planted_b_sneak`, `kicked_over_left`, `kicked_over_right`, `planted_b_air_drop`, `planted_b_air_drop_miss`, `planted_b_brace_answer`, `planted_b_brace_answer_miss`, `planted_b_clear_l_miss`, `planted_b_clear_r_miss`, `planted_b_dropkick_chase`, `planted_b_dropkick_drive`, `planted_b_dropkick_drive_miss`, `planted_b_ground_blow`, `planted_b_ground_blow_miss`, `planted_b_guard_hit`, `planted_b_shove`, `planted_b_shove_miss`, `planted_b_sledge`, `planted_b_sledge_miss`.
  - **Step-in,** 25 clips: `compact_b_auto_3`, `compact_b_dash_charge`, `compact_b_fall`, `compact_b_jump`, `compact_b_kneel`, `compact_b_landing`, `compact_b_run`, `compact_b_sneak`, `compact_b_burst`, `compact_b_counter_barrage`, `compact_b_counter_stance_lean`, `compact_b_counter_stance_side`, `compact_b_guard`, `compact_b_rising_uppercut`, `compact_b_rising_uppercut_miss`, `compact_b_side_left`, `compact_b_side_left_miss`, `compact_b_side_right`, `compact_b_side_right_miss`, `compact_b_slide_kick_kip`, `compact_b_slide_rush`, `compact_b_slide_rush_roll`, `compact_b_slip_back`, `compact_b_slip_l`, `compact_b_slip_r`.
  - **Plain,** 7 clips: `divergent_fist_b_dash_charge`, `divergent_fist_b_fall`, `divergent_fist_b_jump`, `divergent_fist_b_kneel`, `divergent_fist_b_landing`, `divergent_fist_b_run`, `divergent_fist_b_sneak`.
  - **Folding,** 34 clips: `chase_b_air`, `chase_b_auto_1`, `chase_b_auto_3`, `chase_b_auto_4`, `chase_b_dash_charge`, `loose_b_jump`, `loose_b_kneel`, `loose_b_landing`, `loose_b_run`, `loose_b_sneak`, `chase_b_forward_far`, `chase_b_forward_far_miss`, `chase_b_headbutt`, `chase_b_headbutt_miss`, `chase_b_off`, `chase_b_off_far`, `chase_b_rush`, `chase_b_rush_miss`, `chase_b_side_kick_left`, `chase_b_side_kick_left_miss`, `chase_b_side_kick_right`, `chase_b_side_kick_right_miss`, `chase_b_spinning_top`, `chase_b_spinning_top_miss`, `chase_b_storm_hop`, `chase_b_storm_miss`, `chase_b_up`, `chase_b_up_miss`, `loose_b_burst`, `loose_b_burst_round`, `loose_b_counter`, `loose_b_slip_back`, `loose_b_slip_l`, `loose_b_slip_r`. Their sway from side to side is the old one.
- **Size:** 20 to 60 keys per second, 53 to 225 KB a clip.
- **Not in these twelve:** crouch, crouched step, jump, fall and landing have clips of their own (further down in this section, since #55); swimming stays Epic Fight's.

### The ordinary hits of the four fighting styles

**24 clips, six per style: four combo hits, the attack out of a sprint, the attack in the air. In the movesets since Dec 23 (`registry/SorceryStyleHits`). Nobody has seen them in game yet.** All are in `biped/combat/`; the file name is the style's prefix plus the ending in the table.

One of them is a second version, `_follow` in the name: hips and chest now go into the enemy with the fist. Braced's third hit he judged in the game and took on Dec 25; its first version is no longer in the repo.

**Folding's six are the set "Chase"**, made new from scratch on the author's word of Dec 23 and picked by him the same day. The six before them, `loose_b_auto_1` to `_4`, `loose_b_dash` and `loose_b_airslash`, are out of the game ([page](unused-moves/mahito-first-set.md)): he keeps them for Mahito's cursed technique. The picture below still shows those. Stance, walk, run, sneak and jump are still the `loose_b` ones.

![the 24 hits at contact](animations/styles_b_hits.png)

| Clip | What it is | Length | Hit window | Next hit from | Pause from | Hits with | Reach |
|---|---|---:|---|---:|---:|---|---:|
| `divergent_fist_b_series_1` | Plain 1: left straight | 0.70 s | 0.170 to 0.260 s | 0.260 | 0.260 | Left fist | 1.9 |
| `divergent_fist_b_series_2` | Plain 2: right straight | 0.73 s | 0.150 to 0.260 s | 0.260 | 0.260 | Right fist | 2.1 |
| `divergent_fist_b_series_3` | Plain 3: a wide swing of the forearm from his left to his right, up to three enemies | 0.72 s | 0.140 to 0.290 s | 0.290 | 0.290 | Left fist and elbow | 1.9 |
| `divergent_fist_b_series_4` | Plain 4: the rear foot steps past the front one, knee to the chest, side kick straight ahead; stands on one leg, the other one level | 0.92 s | 0.235 to 0.345 s | 0.450 | 0.450 | Left foot | 2.9 |
| `divergent_fist_b_dash_charge` | Plain sprint: ducks behind his fists over one long bound, then a low lunge with the lead straight | 1.30 s | 0.590 to 0.710 s | 1.000 | 0.860 | Left fist | 6.1 |
| `divergent_fist_b_air` | Plain air: a straight downward | 0.83 s | 0.275 to 0.370 s | 0.600 | 0.400 | Right fist | 2.2 |
| `compact_b_auto_1` | Step-in 1: lunging straight | 0.60 s | 0.133 to 0.230 s | 0.230 | 0.230 | Left fist | 2.3 |
| `compact_b_auto_2` | Step-in 2: cross | 0.63 s | 0.107 to 0.203 s | 0.203 | 0.203 | Right fist | 2.2 |
| `compact_b_auto_3` | Step-in 3: hook across the ribs | 0.67 s | 0.127 to 0.223 s | 0.223 | 0.223 | Left fist | 1.8 |
| `compact_b_auto_4` | Step-in 4: heavy blow to the body | 0.78 s | 0.158 to 0.272 s | 0.350 | 0.395 | Right fist | 1.8 |
| `compact_b_dash_charge` | Step-in sprint: one long bound, a short springy landing, a second bound with the straight in the air, lands on the front foot | 1.35 s | 0.590 to 0.710 s | 1.020 | 0.860 | Right fist | 6.1 |
| `compact_b_air` | Step-in air: a cross at the ground in front | 0.93 s | 0.275 to 0.370* s | 0.600* | 0.440 | Right fist | 2.0 |
| `planted_b_auto_1` | Braced 1: body hook | 1.03 s | 0.345 to 0.430 s | 0.520 | 0.520 | Left fist | 2.4 |
| `planted_b_auto_2` | Braced 2: wide sweep across the chest | 1.00 s | 0.225 to 0.310 s | 0.410 | 0.410 | Right fist | 2.4 |
| `planted_b_auto_3_follow` | Braced 3: steps in, rising forearm | 0.95 s | 0.235 to 0.330 s | 0.430 | 0.430 | Left fist | 2.6 |
| `planted_b_auto_4` | Braced 4: a hop that falls into the fist | 1.28 s | 0.370 to 0.460 s | 0.750 | 0.750 | Right fist | 2.4 |
| `planted_b_dash_charge` | Braced sprint: one long stride of the run, 2.7 blocks, then the ram with shoulder and elbow | 1.10 s | 0.390 to 0.510 s | 0.740* | 0.640 | Left elbow | 3.5 |
| `planted_b_dash_charge_drag` | The ram with nobody hit so far: he fights for his balance and drags himself on with two heavy steps, the elbow still out. 1.9 blocks further | 1.08 s | 0 to 0.500 s; follows the ram at 0.510 s | 0.730* | 0.630 | Left elbow | 2.6 |
| `planted_b_dash_charge_miss` | Nobody hit at all: a roll over the shoulder and up onto his feet. 3.2 blocks further | 1.65 s | none; follows the drag at 0.500 s or, at a wall or an edge, the ram at 0.510 s, and never stands still | 1.020 | - | - | - |
| `planted_b_air` | Braced air: a hammer with both fists | 0.93 s | 0.360 to 0.450* s | 0.650* | 0.550 | Both fists | 2.1 |
| `chase_b_auto_1` | Folding 1: a long step, left hook | 0.72 s | 0.180 to 0.250 s | 0.250 | 0.250 | Left fist | 2.5 |
| `chase_b_auto_2` | Folding 2: turns on, the straight right leg comes round from the left | 0.88 s | 0.283 to 0.367 s | 0.367 | 0.540 | Right foot | 2.4 |
| `chase_b_auto_3` | Folding 3: the kicking foot stamps down, a fist from above | 0.83 s | 0.180 to 0.260 s | 0.260 | 0.260 | Right fist | 2.2 |
| `chase_b_auto_4` | Folding 4: hands to the floor, both heels come over | 1.02 s | 0.267 to 0.367 s | 0.583 | 0.583 | Both feet | 2.5 |
| `chase_b_dash_charge` | Folding sprint: one long bound, drops low as he lands, leaps, pulls the arms down as the knee comes up | 1.25 s | 0.590 to 0.710 s | 1.060 | 0.860 | Right knee | 5.8 |
| `chase_b_air` | Folding air: tips over, a round kick from the right | 1.05 s | 0.233 to 0.367 s | 0.420 | 0.700 | Right foot | 1.7 |

- **Times** are seconds on the clip's own timeline. They come from whoever drew the clip and were checked against the frame in which the fist or foot arrives. The six with a star had no number; they were read off the path of the arm when the clips went in.
- **Reach** is the farthest distance in blocks, from the player to a zombie standing straight in front, at which the hit still lands. The step in the clip is included. It is calculated from the clip, the box on the limb and the player's size, not measured in game. A hit also lands at every distance closer than that. For comparison, the old hits: 1.4, 1.4 and 1.9, the old dash 5.0.
- **Next hit from** is, for the first three ground hits, the moment the window closes, as in Epic Fight's own fist combo. The arm comes back while the body blends into the next hit (0.08 s). Until Dec 24 the next hit waited until the arm was back in the pose the following clip begins with, 0.05 to 0.15 s later, and then the blend had nothing left to do: the body stood still for a moment after every hit. The poses still fit together: in that blend no part of the body moves faster than in Epic Fight's fists (at most 14 blocks per second against 15).
- **Pause from** is where he stops and stands in the struck pose, on the clip's own timeline. See "The pause after a blow" below the special moves. For hits 1 to 3 it is the moment the window closes, except Braced 3 and Folding 2, where a foot is still in the air then.
- **An early click** is kept until the next hit may start (`fist/KeptClick`, `mixin/client/ControlEngineMixin`). Epic Fight forgets it after 0.4 s, which is less than one hit of Braced. A blow, a dodge or a special that ends the hit drops the click.
- **Walking:** a held movement key waits until the pause is over, then Epic Fight blends from the stretched arm into the walk. Standing still, the arm comes back as drawn.
- **What ends a series:** about 0.8 s without a new hit, counted from the moment the next one could have started, a dodge, a blow taken or stopped with the guard, a special, a sprint or air attack. A hit that meets nobody does not. This is Epic Fight's own rule. The pause ends before that, so while he stands there the series can still go on.
- **Speed:** the ground hits follow attack speed, the air hits by half, the sprint hits not at all. Since Dec 24 the wind-up, the way and the rest of a sprint hit are settings: see [the phases](#the-phases-of-a-special-and-of-the-sprint-hit).
- **Pace:** with each style's own attack speed, one ground hit takes about 0.42 s for Plain (0.39 before its new series), 0.31 for Step-in, 0.74 for Braced (0.70 before Dec 26) and 0.46 for Folding, on average over the four. Before Dec 24 it was 0.49, 0.36, 0.81 and 0.51. The enemy's flinch lasts about 0.34 s, so Plain and Step-in now hold him through hits 1 to 3; the last hit stuns longer. Whether one enemy still gets a turn between two series is question 132's open point.
- **Up and down:** no clip moves the player up. Epic Fight switches that off for ground and sprint hits; for air hits `SorceryStyleHits.air` does.
- **Braced has bigger boxes** since Dec 24 (the author's wish: he is slow, so his hits have to reach). His fist box is 1.2 blocks wide, everybody else's 0.8. Standing in place, a hit reaches about 0.4 blocks further ahead, and an enemy 1.5 blocks away is hit up to about 50 to 60 degrees to the side, before 30 to 40. One swing hurts up to two enemies; the third hit of Plain hurts up to three, and every other bare-hand hit hurts one, Epic Fight's number. Nobody behind him and nobody behind a wall is hit (server test). A swing still sends one second impact, into the first enemy it meets. The sprint ram keeps the small box: the sprint attacks are being redone.
- **Step-in's last hit goes into the body** (the author, Dec 25): the enemy bends over it and keeps his feet (`FightingStyleRules.lastHitBends`, `Stuns.bendOver`), about 0.8 s, also when `finisherStunSeconds` is less. Nothing in the series lifts any more: that is the Rising Uppercut, which takes him from there.
- **Braced's ram has three stages** since Dec 26 (the author: he lunges, then "tries to keep his balance and literally drags himself forward", and a miss ends in a roll). Late is worse for him in every way:

  | Stage | When, after the click | Damage | What a block costs | Whoever is met |
  |---|---|---|---|---|
  | Lunge | 0.39 to 0.51 s | 1.1 punches | as much as 3 punches | stunned on his feet for a second, as by every hit out of a sprint |
  | Drag | 0.51 to 1.01 s | 0.55 | as much as 1.2 | keeps his feet, goes back 1.3 blocks, is stunned until Todo can move again and no longer |
  | Roll | from 1.01 s | none | - | Todo is free 2.0 s after the click, before that 1.4 |

  A wall or an edge within reach of the drag: no drag, he rolls at once. The drag begins and ends in the picture in which the ram's hit window closes, so the roll follows both. Numbers: `style.todo.ram`, `style.todo.ramMissSeconds` (0 = neither drag nor roll), `sprintHitLate` of the profile. Until then blocking a ram was cheaper than blocking a punch: Epic Fight's own number for a hit out of a sprint is about half of a punch's here.
- **Braced's ram begins with one long stride** since Dec 26 (the author, of every run-up: "the steps must not be more, they must be bigger"). Two steps of 1.3 blocks are one of 2.7; his run makes 2.1. With an enemy within 3.1 blocks the clip begins as he pushes off, within 2.45 in the air.
- **Braced's series has an impact** since Dec 26 (the author: "very wide blows, but in the base series no impact is felt"). Three things were wrong: the fist braked in front of the enemy, the next hit cut away what came after the contact, and the enemy stood in Epic Fight's one stiff flinch whatever had met him.
  - **His four clips are new.** The wind-up is slow, the strike quick, and the fist goes on through the enemy for a tenth of a second after the window has closed. Only from there does the next hit begin, in the picture in which this one ends. Windows are as long as before, reach and damage are the same; from the first contact to the fourth the series takes 0.15 s longer.
  - **The enemy goes with the blow:** `whip_left`, `whip_right`, `whip_up`, `whip_down` in `biped/skill/`, one for each hit. The first three move him half a block, the last one puts him onto his knees and the push of the series takes him away. It is only the picture of the same stun (`combat/WhipAnimation`): it plays at its own speed and stays in its last picture until the stun is over, and when the next hit prolongs the stun it goes on instead of beginning anew. Only a human's body has these clips; a spider or a golem keeps Epic Fight's flinch, and so does another player, but for the last hit.
  - **The picture stops twice as long,** `style.todo.seriesHitStop`: 0.13 s for the first three, 0.23 s for the last.
  - Nobody has seen it in the game yet.
- **Braced's last hit splashes** since Dec 24 (the author's wish, "a quite small splash"): when its window closes the floor cracks 1.4 blocks around the place where the fist came down, with the mod's own sound of stone (`floor.crack_small`, since Dec 26), also when it met nobody. Enemies beside the target who were not hit take 0.4 of a punch and flinch; no push, no Focus, no second impact. No floor there, no splash. Size: config `style.todo.splashRadius`; damage: `lastHitSplash` of the profile (`config/DamageKey`); code `fist/HitSplash`, and `combat/FloorWave`, which the slam, the smash and the elbow drop use too.
- **Braced's attack in the air cracks the floor too** since Dec 25 (the author: when the ground shakes, "a small effect of breaking blocks"), as wide as that splash, once, when he is down with his fists: at 0.45 s of the clip, or later when he lands. Only drawn: it hurts nobody and no block changes. No floor under the fists, no cracks. To give it to another blow, wrap that clip in `HitSplash.cracksTheFloor` in `registry/SorceryStyleHits`.
- **Foot:** Epic Fight's leg joint is the knee, so a fist box on it falls 0.3 blocks short of the foot. The two kicks have a box of their own.
- **Plain has a new series** since Dec 25 (the author: "two straights, a wide swing, no sweep, and a kick that finishes", he stands in it like the letter Г). The swing goes through 135 degrees at the height of the chest and hurts up to three. In the kick the body hangs back and to the right, and the leg goes 24 degrees left of the middle: straight ahead, his own back would hide it from the player. Its box is 1.4 blocks wide, so that it still meets an enemy half a block to either side. The kick pushes 2.5 blocks (`style.divergent.finisherKnockbackBlocks`). Damage in plain punches: 0.95, 0.95, 0.8, 1.3, and everything Base does is worth 0.97 (`config/DamageKey`), so that it stays in the middle of the other three. The four hits of before, `divergent_fist_b_auto_1` to `_4_follow`, are out of the game ([page](unused-moves/base-first-series.md)). Nobody has seen it in the game yet.
- **Heads that follow the blow** since Dec 25 (the author: the head must not always look forward). In all six hits of Step-in, in his slide and in the counters of Plain, Step-in and Folding the head now goes with the wind-up, leaves it a moment before the fist, looks along the blow, takes a small shake and settles. Only the joint `Head` was drawn anew: times, reach, boxes and every other joint are the same. In an attack Epic Fight shows the head exactly as drawn, and in the pause after a hit it stays as in the struck picture. Nobody has seen it in the game yet.
- **No shake of the head after a blow in Braced** since Dec 26 (the author: "when he does his area special, his head begins to shake"). The small shake after the hit is gone: the head nods once, behind the chest and the fists, and comes up with the chest; after a miss it turns once, slowly, to look for the enemy. Drawn anew in 13 clips: `planted_b_ground_blow`, `_wave`, `_miss`, `planted_b_air`, `planted_b_auto_3_follow`, `planted_b_counter`, `planted_b_brace_answer`, `_miss`, `planted_b_clear_l`, `planted_b_clear_r`, `planted_b_shove`, `planted_b_sledge`, `_miss`. Only the joint `Head` changed. Nobody has seen it in the game yet.
- **Knees of Braced:** in hits 2, 3 and 4 and after the dropkick the foot now turns with the hips, so the knee points where the toes do (Dec 24). Only legs were redrawn, and in hit 4 the turn of the right upper arm. Times, reach and boxes are the same.
- **Folding's sprint knee** is short, so the player goes closer to the enemy than Epic Fight's own rule would let him. Its reach and the air hit's come mostly from the way he runs or flies, which the server test cannot see.
- **Folding's sprint and air hits** make the enemy stagger longer (Epic Fight's long stun), because the leap that follows takes a moment. See the special moves below.
- **Size:** 60 to 136 KB a clip.

### Block, dash and dodge

**Thirty-seven clips: every fighting style defends itself in its own way. The author played them on Dec 26; the dash of all four, all dodges back and the dodges aside of Step-in and Braced were drawn anew after that, and the arms and heads of Folding's cartwheels. Nobody has seen these fifteen in the game yet.**

Drawn in December 2026; the author picked the four ideas on Dec 24. The numbers are in `registry/SorceryDefense.java`, what the moves do is in `defense/StyleDefense.java`, the settings are `style.<name>.defense`. All under `biped/skill/`, with the style's prefix: `divergent_fist_b_`, `compact_b_`, `planted_b_`, `loose_b_`.

| Clip | What it is | Plain | Step-in | Braced | Folding |
|---|---|---:|---:|---:|---:|
| `guard` | The held block, a loop over the walk; mask in `biped/skill/data/` | loop | loop | loop | loop |
| `guard_hit` | A blow is blocked. Braced shoves at 0.36 s, before the next blow of a crowd can land, Folding skids back | 0.42 s | 0.50 s | 0.81 s | 0.77 s |
| `parry_r`, `parry_l` | A blow is parried, one arm and the other in turn | 0.66 s | 0.66 s | 0.66 s | 0.66 s |
| `counter` | The next punch after a stopped or dodged blow; the fist is there at | 0.54 s, left | 0.50 s, right | 0.575 s, right | 0.56 s, right |
| `burst` | The dash; how far as drawn, and when he is free again | 2.2 blocks, 0.34 s | 4.0, 0.40 s | 2.6, 0.48 s | 2.8, 0.44 s |
| `slip_r`, `slip_l` | The dodge aside | 0.52 s | 0.50 s, 1.2 blocks aside and 0.65 ahead | 0.60 s, 1.2 blocks | 0.88 s, cartwheel |
| `slip_back` | The dodge back, also with no key: one block for everybody | 0.47 s | 0.42 s | 0.60 s | 0.63 s, a hop, he nearly falls |

- **`loose_b_burst_round`** is Folding's dash with an enemy in the way: past him, with the enemy at his left shoulder, and round, so that it ends behind him, face to him. Like the leap round an enemy it turns the body and the picture (`special/TurnRound`, at 0.45 s) and the player's view (`client/RoundCamera`, 0.10 to 0.44 s). The way forward is stretched to where the enemy stands (`defense/DefensePaths`). When the drawing changes, change these numbers.
- **The dash stops in front of whoever is in the way,** except Braced, who goes through. He goes as fast as drawn up to there (`SpecialPaths.stopsInFront`). Before Dec 26 the whole way was slowed down instead, and with somebody 1.5 blocks away he crept.
- **He is under way from the first picture** (the author, Dec 26: "with the dodge forward there is a delay"). A sprinting player makes 0.84 blocks in 0.15 s; the old dashes made 0.12 to 0.26, so out of a run the dash was a brake. Now the clip begins in the push-off: the stance lies 0.06 s before the first picture, in the time in which Epic Fight blends into the clip. In 0.15 s they make 0.81 to 1.77 blocks.
- **The floor cracks under Step-in** where his rear foot pushes him off into the dash (the author, Dec 26): two blocks (`style.itadori.dashCrackBlocks`), without a sound, hurting nobody. Epic Fight's own cracks are never smaller than four or five blocks, which are Braced's sign, so these are drawn one by one (`combat/FloorWave.crackUnderAFoot`, `client/fx/SpecialFxClient`).
- **A dodge back gives no distance,** one block for every style (the author, Dec 26): it slips the blow, that is all. Plain leans back by 3 degrees instead of 20. Folding had a back handspring of 2.8 blocks; his ways out of a crowd are the cartwheels aside and Push Off.
- **Braced holds the arms in,** opens them for balance and lets them hang again, in all his dodges.
- **Folding is late in every joint:** hips first, then chest, shoulders, arms and head, each 0.01 to 0.04 s after the one before. In his dash, his dash round and his dodge back no part changes its speed at once (the author found the first try jerky). In his cartwheels aside the hands now go straight to the floor and come up in one arc; before, the first one swung out and was torn back within three pictures. Legs, hips and way of the cartwheels are the same.
- **He is free again** when the way is done, before the clip is over: the rest of the drawing plays only when the player does nothing.
- **A parry stands** in its struck pose for the pause of half a second, like a punch.
- **Protection** is a number of its own and ends before the clip does.

### The special moves

**The clips on one key, for four styles. Nobody has seen them in the game yet.**

Drawn in December 2026 and picked by the author from drawings. The numbers are in `registry/SorcerySpecials.java`; which move the key gives is in `special/SpecialRules.java`. Attack speed does not change them. The numbers below are seconds on the clip's own timeline; how long wind-up, attack and endlag really last is a setting, see [the phases](#the-phases-of-a-special-and-of-the-sprint-hit). All under `biped/skill/`.

| Clip | What it is | Length | Hits | Next move from |
|---|---|---:|---|---:|
| `divergent_fist_b_push` | Plain, standing: Two-Hand Push. He sinks onto the rear foot, both palms at the ribs, two long steps in, and as the front foot stamps the whole body goes through both palms | 1.47 s | 0.833 to 0.917 s, both palms; steps from 0.34, stamps at 0.80 | 1.350 |
| `divergent_fist_b_push_near` | The same with somebody within 2.6 blocks: one long step in place of two. From the stamp on it is the same drawing | 1.13 s | 0.500 to 0.583 s, both palms; off the floor 0.29 to 0.45 | 1.017 |
| `divergent_fist_b_push_miss` | The two with nobody there: the arms pull him on over the front foot, and one big step catches him | 0.97 s | none; follows at 0.917 s, with one step at 0.583 s, and never stands still | 0.900 |
| `divergent_fist_b_three_blows` | Plain, after a hit of the ground series: Return Blow. Forearms up, then right jab, left jab, a straight right from the hip into the belly | 2.20 s | block 0.15 to 0.50; 0.667 to 0.780, 0.967 to 1.080 and 1.500 to 1.600 s | 1.950 |
| `divergent_fist_b_turn_kick` | Plain, running: Flying Kick. Two long bounds, then he jumps off the right foot, turns to the right with his back up, and the left leg goes straight through the enemy, the body one line with it. He lands on it | 1.80 s | 1.050 to 1.133 s, left foot; off the floor at 0.733 | 1.700 |
| `divergent_fist_b_turn_kick_miss` | The same with nobody there: down on the other foot, off it again, a somersault with a turn, and he kneels, facing ahead. 4.6 blocks further | 1.47 s | none; follows at 1.133 s, and never stands still | 1.350 |
| `divergent_fist_b_axe_kick` | Plain, in the air: Axe Kick. He flings himself open like an X, the right leg straight up beside his head, waits there until the floor is near, and the heel comes down on the enemy and on the floor. He sinks into it and gets up over the front foot | 1.32 s | 0.600 to 0.700 s, right heel; waits at 0.465, the floor at 0.600 | 1.250 |
| `divergent_fist_b_axe_kick_miss` | The same with only the floor there: it jars the leg, he hops on the left foot, holds the knee, and sets the foot down with care. The chin sinks once and comes up last | 0.97 s | none; follows at 0.700 s, and never stands still | 0.900 |
| `divergent_fist_b_back_kick_r`, `divergent_fist_b_back_kick_l` | Plain, after a hit of the ground series, a side key held: Back Kick. A low roll to that side, both hands on the floor with the back up and to the enemy, and hands and the other leg push the heel back and up into the chest, one line with the back. The foot comes down towards the enemy, he turns round over it and stands. 0.76 blocks to the side and back again, 1.7 ahead | 1.30 s | 0.517 to 0.600 s, the foot of that side; no blow finds him from 0.05 to 0.36 | 1.250 |
| `divergent_fist_b_back_kick_r_miss`, `divergent_fist_b_back_kick_l_miss` | The same with nobody there: the leg pulls him off his hands, he falls flat on his belly, looks back over the shoulder once, pushes himself up over straight legs, turns on one foot and steps round into his stance | 1.10 s | none; follows at 0.600 s, and never stands still | 1.050 |
| `divergent_fist_b_guard_ram_charge` | **Put aside, no key gives it.** Plain, running (Guard Crash). One charge: runs, gathers behind shut forearms, pushes off, drives on; the enemy is carried along and thrown | 2.20 s | block 0.40 to 1.85 (to 1.800 when nobody is met); both forearms 1.000 to 1.800 s, and they are drawn going out at 1.000; pushes off from 0.900 | 2.067 |
| `divergent_fist_b_guard_ram_charge_miss` | The same with nobody there: his weight runs on, he tips forward over his feet, catches himself with two steps and rocks back. 2.8 blocks further | 0.93 s | none; follows at 1.800 s, and never stands still | 0.900 |
| `compact_b_final_blow_impact` | Step-in, standing. Hunched, the right fist at the waist and the left hand on it for the whole charge; he looks down, winds up with half a step back, bursts forward, and one straight goes through hips, chest and fist. Then he brakes over the front foot and settles | 3.07 s | 2.050 to 2.120 s, right fist; bursts from 1.860, the front foot stamps at 2.05, he stands at 2.520 | 2.860 |
| `compact_b_slide_rush` | Step-in, running. One stride of 2.8 blocks onto the left foot and one of 3.1 out of which he throws himself onto the hip; slides on it for 0.6 seconds at twice the speed of a sprint, one sole ahead | 1.75 s | touch 0.800 to 1.400 s, whoever is in front of the sole; lets go of the floor at 0.530 | 1.700 |
| `compact_b_slide_rush_roll` | The slide met nobody: the sole digs in, he loses more than half of his speed in 0.15 s, and it throws him over the foot, one roll over the right shoulder, a hand on the floor, a step; 3.7 blocks | 1.30 s | none | 1.150 |
| `compact_b_slide_kick_kip` | Follows the touch at once: back onto the shoulders, then feet first into the chest, and he flies on and lands on his feet | 1.15 s | 0.310 to 0.390 s, both feet; they arrive at 0.330 | 0.900 |
| `compact_b_side_right`, `compact_b_side_left` | Step-in, standing or after a hit, a side key held. Slips the head out of the line, a hand goes down, he wheels over it to that side, and the outer leg comes over the enemy's shoulder; lands low, a hand near the floor. 1.8 blocks to the side. Two drawings, none mirrored | 1.23 s | 0.367 to 0.450 s, one foot; no blow finds him from 0.03 to 0.24 | 0.940 |
| `compact_b_side_right_miss`, `compact_b_side_left_miss` | The same with nobody there: the leg pulls him round, he slides on low with a hand on the floor and gets up | 1.43 s | none; follows at 0.450 s, and never stands still | 1.050 |
| `kicked_over_right`, `kicked_over_left` | Whoever that leg has met, by his own side: folds over it, tips over sideways, lies and gets up | 2.23 s | none; folded until 0.240 s | |
| `compact_b_counter_stance` and `_brim`, `_point`, `_frame`, `_side`, `_lean` | Step-in, after a combo hit with "back" held: Counter Barrage, the stance. He waits for the enemy's blow. The five others are rare and differ in the picture only: a hand at the brim of a cap, side on with the lead arm straight at the enemy, both hands at the head, side on with the chest out, far back over the heels | 1.95 s | none; listens from 0.12 to 1.25 s | 1.700 |
| `compact_b_counter_barrage` | Somebody struck at him there: the head leaves the line of the blow, a left hook, a step in, seventeen punches with both fists in turn, one breath, and the whole body goes through the right fist. The head looks at every hit | 3.03 s | slips until 0.25 s; hook 0.255 s; punches 0.700, 0.800, 0.890, 0.970, then every 0.067 up to 1.839 s; last blow 2.095 s; 0.035 s before and after | 2.250 |
| `compact_b_rising_uppercut` | Step-in, after the last hit of the series: Rising Uppercut. Sinks under the enemy, the legs stretch, the hips turn, and the right fist goes up last, in the plane between the two, 2.2 blocks high; a quarter turn away from the enemy on the way up and back again. He hangs there with the fist up and comes down into a crouch | 1.73 s | 0.275 to 0.325 s, right fist; it is held at the chin at 0.325; in the air from 0.345 to 1.085 | 1.220 |
| `compact_b_rising_uppercut_miss` | The same with nobody there: he comes down deep with a hand near the floor and stands open | 1.68 s | none; follows at 0.325 s | 1.360 |
| `compact_b_airborne_kick` | Step-in, in the air: Air Kick. The right leg swings from far behind to the left, trunk and arms turn against it, he hangs until it is over and lands low | 1.50 s | 0.300 to 0.420 s, right leg; it arrives at 0.335; hangs until 0.50, waits for the floor from 0.66 | 1.300 |
| `compact_b_airborne_kick_miss` | The same with nobody there: the leg takes him round once more, he lands low | 1.20 s | none; follows at 0.433 s | 0.990 |
| `planted_b_ground_blow` | Braced, standing. Both hands joined into one fist, up behind the head and into the floor. From 1.20 s on it is the ending after a hit or a block | 1.70 s | floor at 1.000 s | 1.700 |
| `planted_b_ground_blow_miss` | The same with nobody hit: the weight pulls him down, he gets up slowly | 1.10 s | none; follows at 1.200 s | 0.900 |
| `planted_b_ground_blow_wave` | The same when the blow was charged: he sinks, steps and tears a wave out of the floor | 1.18 s | none; follows at 1.200 s, the wave leaves at 0.375 s | 0.875 |
| `planted_b_dropkick_drive` | Braced, running. Two heavy bounds, looks up as he throws himself off the right foot, and soles, hips, trunk and head go through the enemy in one line; heels down, half a roll over the right shoulder, right knee and fist on the floor | 2.95 s | 1.240 to 1.560 s, both feet; jumps at 0.955 | 2.620, he stands at 2.360 |
| `planted_b_dropkick_drive_miss` | The same with nobody hit: crashes on the hip, is thrown over his heels into half a roll, brakes on a knee and both hands, gets up. 5.4 blocks further | 1.92 s | none; follows at 1.560 s, and never stands still | 1.200, before he is up |
| `planted_b_dropkick_chase` | The dropkick has broken a block: out of the roll, at 2.060 s of it, one long bound and one step after the enemy, and both hands from above into the floor. With the enemy near it begins in that bound, at 0.460 | 1.67 s | 0.950 to 1.030 s, floor; 4.7 blocks | 1.500, he stands at 1.060 |
| `planted_b_sledge` | Braced, after the last combo hit, out of the pose that hit is held in. Both arms go round once at his sides, meet over the enemy and drive him into the floor, with a short heavy leap (both feet off the floor from 0.20 to 0.50 s, the time in which the way is stretched). Its second half is that of the clip above, 0.4 s earlier | 1.27 s | 0.550 to 0.630 s, floor; 0.97 blocks, up to 2.5 more after an enemy | 1.100, he stands at 0.660 |
| `planted_b_sledge_miss` | Either of the two met nobody: the floor throws both fists over his head, and he stumbles a block on | 1.28 s | none; follows at 0.630 s, after the run at 1.030 s | 0.900 |
| `planted_b_air_drop` | Braced, in the air. Hangs, raises the left elbow, dives, and waits at 0.42 s until the floor is two ticks away. From 0.685 s on it is the quick ending after a hit or a block. Begins at 0 after a long fall, at 0.13 out of a hop, at 0.23 out of the somersault (three clips of the same file) | 1.23 s | floor at 0.520 s, left elbow | 1.100 |
| `planted_b_air_drop_miss` | The same with nobody hit: he lies, then gets up slowly | 0.85 s | none; follows at 0.685 s | 0.750 |
| `planted_b_air_stomp` | Braced, in the air with an enemy near, before the drop: lands on his head and goes down with him, the arms last; sits there with the arms up, throws himself up, and turns over once, big and slow: head and arms first, the legs after them | 1.76 s | 0.360 to 0.420 s, both feet; the hit-stop shows 0.420; leaves the head at 0.77, is up at 1.46 | the drop follows at 1.72; without the somersault at 1.10 |
| `planted_b_air_stomp_target` | The enemy under him: pressed to his knees, hangs there limp. Its last picture is held until 2.90 s, longer than any flight | 2.90 s | begins with the hit above | none |
| `planted_b_shove` | Braced, after a combo hit before the last. Sinks and winds up the other way, steps in between the enemy's feet, and the back of the right shoulder goes through him | 1.20 s | 0.355 to 0.460 s, right shoulder; the right foot is in the air from 0.15 to 0.355 | 1.050 |
| `planted_b_shove_miss` | The same with nobody hit: the shoulder pulls him on over the front foot, two heavy steps catch him. 1.5 blocks further | 1.02 s | none; follows at 0.460 s, and never stands still | 0.900 |
| `planted_b_clear_r`, `planted_b_clear_l` | Braced, after a combo hit with "right" or "left" held. Winds up to the other side, steps out, and the whole arm goes round from in front of him to behind him | 1.22 s | 0.420 to 0.580 s, everybody on the way of the right or left arm; the outer foot is in the air from 0.16 to 0.36 | 1.070 |
| `planted_b_clear_r_miss`, `planted_b_clear_l_miss` | The same with nobody hit: the arm drags him once round himself. 1.3 blocks further to that side | 1.05 s | none; follows at 0.580 s, and never stands still | 0.950 |
| `planted_b_brace` | Braced, after a combo hit with "back" held. Sets himself, chest out, and waits; then he lets go | 1.60 s | none; answers a blow from 0.26 to 1.20 s | 1.450 |
| `planted_b_brace_answer` | A blow has met him: half a block back on both feet, a wide wind-up, a step in and the right fist goes through | 1.33 s | 0.690 to 0.740 s, right hand; the front foot is in the air from 0.43 to 0.69 | 1.150 |
| `planted_b_brace_answer_miss` | The same with nobody there any more. 0.94 blocks further | 1.17 s | none; follows at 0.740 s, and never stands still | 1.090 |
| `chase_b_forward_start` | Folding, standing. Forward with a wind-up one can see | 1.52 s | 0.727 to 0.827 s, right foot | 1.010 (next leap 0.900) |
| `chase_b_forward_far` | Folding, running. One long clumsy bound at the speed of the sprint, then the same leap five blocks far | 1.52 s | 0.727 to 0.827 s, right foot; off the floor at 0.480 | 1.043 (next leap 0.900) |
| `chase_b_forward_far_miss` | The same with nobody hit: down on the foot that kicked, over it with loose arms, two steps catch him. 2.75 blocks further | 0.95 s | none; follows at 0.827 s, and never stands still | 0.900 |
| `chase_b_forward` | Folding, after a combo hit. A turn in the air, the straight leg comes round from the left into the chest | 1.15 s | 0.367 to 0.467 s, right foot | 0.650 (next leap 0.550) |
| `chase_b_forward_miss` | Leap Forward and the slow leap with nobody hit: lands on one foot, hops on after his own weight, stamps down deep and looks for the enemy late | 1.00 s | none; follows when the kick is over, and never stands still | 0.880 |
| `chase_b_up` | Folding, after Leap Forward or the leap out of a run has landed. A somersault backwards, tipped to the side, the foot under the chin | 1.18 s | 0.240 to 0.340 s, right foot | 0.700 (next leap 0.600) |
| `chase_b_storm` | Folding, after the air hit, still in the air. He hangs in front of the enemy, seven kicks, right and left in turn, a somersault off him, and the heel comes down with him to the floor | 2.12 s | 0.270, 0.400, 0.520, 0.630, 0.730, 0.820 and 0.955 s, one foot each, 0.03 s before and after; the heel 1.340 to 1.440 s, right foot | 1.750 |
| `chase_b_storm_hop` | The same with his feet on the floor, above all out of the sprint knee: he sinks on the foot he stands on, throws his arms up, jumps, both knees come up, and from the first kick on it is the same drawing 0.15 s later | 2.27 s | 0.420, 0.550, 0.670, 0.780, 0.880, 0.970 and 1.105 s, one foot each, 0.03 s before and after; the heel 1.490 to 1.590 s, right foot; off the floor at 0.175 | 1.900 |
| `chase_b_storm_miss` | The same when the first two kicks met nobody: he runs on in the air, drops on all fours like a cat and looks round for the enemy | 0.92 s | none; follows at 0.450 s, after the hop at 0.600 s, and never stands still | 0.820 |
| `bent_over` | The enemy whom Itadori's fourth hit or the last blow of Return Blow met: folds over the fist, holds his belly, one step back, half up again | 0.80 s | none | |
| `bounced_off_the_floor` | The enemy whom that heel met: onto his back, half a block up again, down and onto his feet | 1.45 s | none | |
| `chase_b_down` | Folding, after Leap Up has landed. Up once more, rolls over forwards, the heel comes over the top | 1.17 s | 0.333 to 0.450 s, right foot | 0.700 (next leap 0.580) |
| `chase_b_side_kick_right`, `chase_b_side_kick_left` | Folding, after a combo hit with "right" or "left" held, also one that a block stopped. A very short step to that side, a long low one round the enemy, stands sideways on that foot, turns away from him, and the outer leg goes round in one big circle into his back; ends turned by 122 degrees | 1.42 s | 0.700 to 0.820 s, right or left foot | 1.370 (next leap 0.920) |
| `chase_b_up_miss` | Leap Up with nobody hit: he runs backwards after his somersault, rowing, and hangs on one leg. Two blocks back | 1.17 s | none; follows at 0.340 s, and never stands still | 0.880 |
| `chase_b_down_miss` | Leap Down with nobody hit: the heel slides away, he sits in the splits and hauls the leg in | 0.93 s | none; follows at 0.450 s, and never stands still | 0.880 |
| `chase_b_side_kick_right_miss`, `chase_b_side_kick_left_miss` | The same with nobody hit: the leg does not stop and pulls him round once more, comes down far outside, and he sits down into it; ends turned by 122 degrees | 1.20 s | none; follows at 0.820 s, and never stands still | 1.130 |
| `chase_b_low_circle_miss` | The sweep with nobody hit: the leg pulls his hands away, he lies flat on his belly and looks round | 1.00 s | none; follows at 0.540 s, and never stands still | 0.980 |
| `chase_b_off` | Folding, after a combo hit with "back" held. Steps on the enemy, crouches on him, both legs push, one backflip four blocks back | 1.18 s | 0.200 to 0.280 s, both feet; first foot down at 0.660 | 0.890 (next leap 0.810) |
| `chase_b_off_far` | The same at Mastery, with energy and two thirds of the Focus: five blocks back | 1.18 s | 0.200 to 0.280 s, both feet; the rush begins with the picture at 0.830 | 0.940 |
| `chase_b_rush` | Folding, out of that flip. Gathers on all fours, the floor breaks, ten blocks forward past the enemy's left side, the right fist goes through him, and he freezes behind him | 1.65 s | 0.600 to 0.760 s, right fist; takes off at 0.420, drawn at the enemy at 0.680; stands from 1.020 | 1.450 |
| `chase_b_rush_miss` | The same with nobody hit: he flies on another eight blocks, two rolls, heels and a hand brake him | 2.18 s | none; follows at 0.760 s | 1.800 |
| `chase_b_low_circle` | **Put aside, no key gives it.** Folding, after a combo hit with "sneak" held. Down on his hands, the straight leg goes once round | 1.08 s | 0.150 to 0.540 s, right leg: in front, right, behind, left | 1.033 (next leap 0.670) |
| `chase_b_headbutt` | Folding, after the last combo hit. Down on his hands, shoots off low with his back bent like a bow, the forehead comes up into the face | 1.33 s | 0.530 to 0.620 s, head; the front foot stamps at 0.455 | 1.030 (next leap 0.950, after a broken block only) |
| `chase_b_headbutt_miss` | The same with nobody hit: his momentum pulls him on, three stumbling steps, one hand on the floor. 2.3 blocks further | 1.20 s | none; follows at 0.620 s, and never stands still | 1.000 |
| `chase_b_air_stomp` | Folding, in the air. A hop up with one tight roll, head first; a frog at the top, knees wide and arms up; then feet and both fists into the floor | 1.30 s | floor at 0.527 s; the picture at 0.423 waits while he falls from high up | 0.946 (next leap 0.866, after a broken block only) |
| `chase_b_ground_stomp_miss` | The same with nobody near: his fist is stuck in the floor, he tugs at it and lands on his seat | 1.40 s | none; follows at 0.783 s | 1.150 |
| `chase_b_spinning_top` | Folding, standing. Winds up to the left, falls over his shoulder onto one hand and goes round upside down like a breakdancer, tips over, and one last turn with a long low leg | 2.90 s | five quick kicks at 0.960, 1.140, 1.280, 1.400 and 1.520 s, 0.05 s each, the last one 1.900 to 1.950 s; hand on the floor from 0.785 | 2.340 (next leap 2.280, after a broken block only) |
| `chase_b_spinning_top_miss` | The same with nobody near: the hand gives way, he slides round on his back, lies there and pushes himself up | 1.70 s | none; follows at 1.950 s | 1.360 |

- **A finished move that nobody shall do any more is put aside, not deleted** (the author, Dec 25): one line in `special/PutAside`. No key gives it then, the book and the slot do not name it, and the config has no number for it. Its key does what the special does without a key. Take the line away and it is back. So far: Mahito's low sweep, Base's Guard Crash, and the numbers of his slow leap from standing. What each of these moves was is in [unused-moves](unused-moves/README.md).
- **What follows an ordinary hit that landed, in every style:** one row per style, hit (inside the series, its last, out of a run, in the air) and held movement key in `special/FollowUps`. Without a row the special key gives what it gives without a hit.
- **The shoulder shove sends its target away on his feet** (`SpecialHit.SHOULDER_SHOVE`): 4.5 blocks and no gliding (`stopsWhereThePushEnds`). When a wall stands across his way within 0.6 s (`special.shoveWallWithinSeconds`), he is stunned there once, for 2 s (`special.shoveWallSeconds`), and the floor cracks at his feet (`special/AgainstTheWall`). The stun counts as part of the attack, so the series can go on; the limit `hold.mostInARowSeconds` still ends it. A slab or a stair is no wall, and neither is one he only flies along. The step goes up to 1 block further than drawn after an enemy whom the hit has pushed away (`special.followUpCatchUpBlocks`), all of it while the foot is in the air.
- **Mahito's kick from behind is his answer to a shield** (`SpecialMove.CHASE_ROUND`; the author, Dec 25 and 26; roadmap question 208). It comes with "left" or "right" held, after a hit of the ground series that landed and also after one a block stopped (`Chasing.afterBlockedHit`); without a side key a blocked hit opens nothing. It goes through a block, and whoever blocked staggers on the spot for 1.3 s (`special.brokenBlockSeconds`); everybody else is pushed two blocks and keeps his feet, and a wall in the way of the push stuns him as with the shoulder shove. In the first step, for a tenth of a second, no blow finds him; after that every hit breaks the move off. The player's view stays as it was until he has whirled, so the kick is seen from the side, and goes round behind him in the quarter of a second about and after it, or the next punch would go away from the enemy (`TurnRound.Turn`, `client/RoundCamera`). With a wall or a hole beside the enemy, or an enemy much wider or smaller than a man, the leap forward comes (`SpecialPaths.mayGoRound`). It took the place of [Round Them](unused-moves/round-them.md).
- **The side sweep hits everybody it passes, however many** (the author, Dec 25: Todo is the one against a crowd). The hit box of the arm is not asked (`SpecialAims.sweepTheSide`): it is the angle that counts, from straight ahead to 130 degrees round the side of the key, up to 2.1 blocks to the edge of a body (`special.sweepReachBlocks`), one after the other as the arm comes by. A wall protects whoever is behind it. Only the first one fills the pool of cursed energy, and only he gets the Focus. The two sides are two drawings. **They all fly to that side** (the author, Dec 26), three blocks and straight across, wherever they stood (`SpecialHit.sweepsAside`): the crowd ends up at one side and the way ahead is free. **The one in front of him stays within reach, and the series goes on** (the author, Dec 26: a special in the middle of a series that ends it was "my miscalculation"): he is shoved less than a block, staggers on his feet until the player can hit again, and the next ordinary hit is the one that would have come without the sweep (`FollowUps.extendsTheSeries`, `SpecialAims.whoStaysInReach`). Nobody has to turn for it: the box on this style's fist is wide enough. One with energy sends him off too. How often is a question of its cooldown (`special.cooldown.sideSweepSeconds`). Whoever has a human's body is turned round by the arm and stumbles off backwards. A wall at that side only stops them; it does not stun them as after the shoulder shove.
- **Braced he takes one blow and answers it** (`special/BraceAnimation`, `SpecialMoves.beginAnswer`). For 0.94 s (`special.braceWaitSeconds`) after the first quarter of a second a blow from the front that a guard could stop costs him its damage, but he does not stagger and is not pushed. It starts the answer: twice the shoulder and a little more, 5 blocks, down, through a block, and it does not grow with the blow he took. The attacker stands stunned until the fist arrives, a player too, as after a parry. A second blow meanwhile meets him as always. So does one from behind, an arrow, and one that breaks a block. When nobody strikes he gets up: no endlag, and the Focus stays as it was.
- **The plain style's Two-Hand Push is for getting room** (the author's pick of Dec 25). Everybody in front of him, up to 1.4 blocks from where he stamps (`special.pushReach`), is pushed four blocks away and keeps his feet; the one behind him is not touched. The damage is small. How many steps he takes is asked at the press: somebody within 2.6 blocks (`SorcerySpecials.PUSH_WITH_ONE_STEP`) gets the clip with one, because two steps for so short a way would shuffle on the spot. Code: `SpecialAims.pushEverybodyAhead`, `SorcerySpecials.push`.
- **The plain style's Flying Kick took the running key from Guard Crash** (the author, Dec 25). It is one curve of speed like the other attacks out of a run, with the way of the dropkick: the nearer the enemy, the fewer steps before the jump. The flight is five blocks. His foot is at the height of a chest, so its box is wider than the drawn shoe: it meets a wolf too (`SorcerySpecials.WIDE_FOOT`). One heavy blow, stopped by a block; the enemy flies about five and a half blocks.
- **The plain style's Axe Kick comes out of a jump or a fall** (the author, Dec 25). Whoever is under the heel gets it in full, and it breaks a block. Every other enemy within 2 blocks (`special.axeKickRadius`) gets 0.4 of it from the floor. **That splash does not count as a hit** (`SpecialHit.countsAsAHit`): with nobody under the heel the kick has missed, with the ending of a miss, and it costs him half a heart, never the last one (`special.axeKickMissHurts`). He falls as fast as the game lets him, and the clip waits with the leg up until the rest of the fall is as long as the rest of the clip (`SpecialPaths.waitsForTheFall`). He goes up to one block further than drawn to get an enemy under the heel. Code: `SpecialAims.axeKick`, `SpecialMoves.hurtsHisFoot`.
- **The plain style's Return Blow follows a hit,** also the last one of the series, and no longer stands on the key by itself (the author, Dec 25). The hit before it has pushed the enemy away, so its first step goes up to 2 blocks further than drawn (`special.returnCatchUpBlocks`), only while that foot is off the floor (`SpecialPaths.catchesUpAndEndsInFront`). The block at its start stands higher since Dec 25: the rear knee folds no more than 80 degrees (the author: no limb may bend unnaturally).
- **The plain style's Back Kick is a dodge and a kick in one** (the author, Dec 25 and 26: a roll, hands on the floor, the back up and not down, "it is a blow and not a dance"). The special key with "left" or "right" held after a hit of the ground series; not after the last one, whose kick has sent the enemy out of reach. Only in the roll no blow finds him (`SpecialAnimation.slipsBlows`). It costs as much stamina as his dodge (`special.backKickStamina`, taken in `SpecialMoves.paysFor`), and with less the key does nothing. The roll goes up to 1.1 blocks further than drawn to an enemy whom the hit before has pushed away. The box at the foot is wide, because the server sees him roll aside a little late. One enemy, thrown about four blocks straight ahead; a block stops the kick. After a miss he lies on his belly for about a second, open.
- **Final Blow comes from neutral only** (the author, Dec 26: begun in the middle of a series it breaks the series). While an ordinary hit before the last one is running, or a cartwheel that has gone on with the series, and until its pause is over, the key never gives it, also when the hit was blocked or met nobody (`SpecialRules.onlyFromNeutral`, `special/Chasing.isInASeries`). The hit, its pose and the next hit stay, and the press is not kept for later (`SpecialMoves.forgetsAPressInTheSeries`). The slot shows its icon gray meanwhile. After the last hit he is in neutral.
- **The special to the side is Itadori's cartwheel** (the author, Dec 25): the special key with "left" or "right" held, standing or walking (`SpecialRules.pick` with the key), and after a hit of the ground series (`special/FollowUps`); never out of a run. He turns to the nearest enemy in front of him at the press and not after that. The kick is for that one enemy, up to 1.5 blocks from where the wheel began to the edge of the body (`special.cartwheelReach`); the leg's hit box is not asked, because the server sees him wheel aside a little late. The enemy flies about three blocks between ahead and that side, 49 degrees, as his fall is drawn (`HeavyImpact.wayOf`). To the player's right is the enemy's own left. **After a hit of the series before the last it does not throw him** (the author, Dec 26): he staggers, the leg takes him along until he stands right in front of the place where the wheel ends, and the next ordinary hit is the one that would have come without the wheel (`FollowUps.extendsTheSeries`). He is held until the player can hit again, and is free by himself if no hit comes. The one after the last hit and the one with energy throw as out of standing. How often: its cooldown, below. **Without a movement key** (the author, Dec 26) the key gives it after such a hit too, to the freer side: away from a wall or a hole, else away from other enemies within a block of the place where the wheel ends, else to the right (`SpecialPaths.wheelsToTheLeft`). A block stops the kick, and whoever blocks is shoved aside a little. From Mastery on it carries energy like every special.
- **The specials that prolong a combo have a cooldown** (the author, Dec 26; `special/SpecialCooldown`, `special/SpecialCooldowns`). Without it one enemy could be kept busy for ever. Six moves, each with a time of its own, 12 s: Return Blow, Cartwheel Kick, Side Sweep, Leap Forward, Kick from Behind and Kick Storm. It starts when the move begins, wherever it is used, also when it meets nobody, is blocked or is broken off. Until it is over the key gives nothing for that move, and no other move in its place; the press is gone at once, or Epic Fight would keep it and forget the click for the next hit. Every other key and every other special stays free. The server decides and tells the player's own client, and `SpecialCooldowns.of(player)` says what waits and how long. A death, another style, the way back to Human and a new world end it. Settings: `special.cooldown`, 0 to 60 s, on F7 too; a change counts at once, also for one that is running. A new move that prolongs a combo needs one line in `SpecialCooldown.MOVES` and a name for its setting.
- **Counter Barrage** (the author, Dec 25: he takes a stance, slips the blow, "a very strong left hook", the enemy staggers and does not fall, then a series of quick blows; `special/Counter`, rules in `CounterRules`). **What sets it off:** a blow of a living enemy that would hit him, from the front half, at most 3 blocks away. It does no damage. One that no guard can stop is slipped too; one that goes over the floor (`SpecialHit.hitsTheFloor`), a blow from behind, a shot, fire, magic and an explosion hit him as always and end the stance. In the first 0.25 s of the answer every other blow from close by goes past him as well; after that a hit of somebody else breaks the answer off, and whoever was under his fists staggers for 0.8 s. **Whom:** all nineteen blows meet the one who struck (`SpecialAims.strikeTheSameAgain`), and he stays in front of him (`SpecialPaths.goesAlongWith`), up to 1.5 blocks further than drawn at the hook. The punches hold no picture (`SpecialHit.holdsNoPicture`): with fifteen in a second it would stand still. Into a raised guard the last blow staggers on the spot and does not throw. **Rare stances:** a new one is a clip with the same times and one line in `SorcerySpecials.COUNTER_STANCES`; `special.rareStanceChance` is shared evenly among them, and the server picks. **Not built yet:** the strengthened counter that answers a shot; its place is marked in `Counter.isStruckAt`.
- **Rising Uppercut** (the author, Dec 25: he "flew up noticeably higher and threw the enemy even higher") comes after the last hit of Itadori's series, unless "left" or "right" is held: that is the cartwheel. He goes up to one block further than drawn to get under the enemy, and rises `special.uppercutHeight` blocks, less under a ceiling; the enemy flies 3.3 blocks (`uppercutFromBelow.liftBlocks`). Both stand still for 0.22 s first, the fist at the chin and the head of the enemy thrown back (the author, Dec 26, question 221), and he takes off when that is over. That fall does not hurt the enemy. An enemy who blocks staggers on the spot and is not thrown.
- **No other blow follows at the top of the uppercut** (the author, Dec 25), neither the kick nor a punch, until he is down; a dodge or a block may. **Not built yet:** a strengthened uppercut that goes on into the Air Kick by itself (the author, Dec 25); strengthened moves come in the next pull request. Until then a strengthened one carries its energy in the fist, like every other special.
- **The Air Kick finds its enemy.** He goes up to 1.2 blocks higher or lower and one block further to the place from which it is drawn. Whoever is in the air already is thrown on, though nobody else is thrown twice (`SpecialHit.throwsOutOfTheAir`). He flies five to six blocks, from the floor and out of the air: there nothing brakes him, so he gets about half of the push (`SpecialMoves.throwAway`; the author, Dec 25: 12 blocks were too far to catch up). During its impact he hangs where he was hit (`HeavyImpact.holdInTheAir`).
- **Folding's chase:** a leap follows a hit that landed (`special/ChaseRules`, `special/ChaseState`). "Next leap" in the table is where one leap may lead into the next, only when it has landed. Leaps up and down are drawn for an enemy who stands right there. They and the one forward travel up to 2.5 blocks further after one who was pushed away (config `special.chase.catchUpBlocks`), and no leap goes over an edge. With the way in the clip they reach about 3.5 blocks forward (4.1 for the slow one), 1.5 up and 1.6 down, calculated like the hits. Every ordinary hit that lands opens one plain leap (since Dec 26; before, one for a whole chase, and two seconds of rest after it); how soon the same leap may come again is the business of its cooldown.
- **The headbutt is the leap after the last hit of the series** (the author, Dec 25). Whoever has no block up flies about 5.5 blocks and no leap follows. A raised guard or shield breaks and goes down, and he falls over where he stands, without a push; the floor cracks over 3 blocks round him instead of 1 under the foot (`special.headbuttBrokenCrackBlocks`, `special.headbuttCrackBlocks`; only drawn), and no leap follows there either. The jump goes up to 2.5 blocks further than drawn, and those blocks belong to the part in which he is off the floor (`SpecialPaths.jumpsAfter`), so his feet do not slide while he gathers. A movement key still gives its own leap. Code: `SpecialHit.fellsWhoeverBlocks`, `SpecialMoves.staysOnTheSpot`.
- **The stomp is the special in the air** (the author, Dec 25: "nobody finds Shift and a long jump key"; before, it began out of the crouch with the jump key held). A hit in the air that has just landed gives the storm of kicks; in every other jump or fall the key gives the stomp. Out of any height, also just before he would have landed, he hops up 1.5 blocks (`special.stompHopBlocks`), less under a ceiling, rolls over once and drops as fast as Todo's elbow. From the press to the blow it takes 0.8 s out of a jump, and the fall from high up comes on top. On the spot he goes 1 block ahead, out of a sprint 2.3, and all of it before he falls (`special/StompPath`). The hop does not hurt him. What he had fallen before it counts as ever, or the stomp would be a way to survive any fall. Whoever stands within 0.9 blocks of the place where he comes down gets the whole blow: thrown about 5.5 blocks, or behind a broken block staggering on the spot for 1.3 s (`special.brokenBlockSeconds`), and then Leap Forward may follow. Every other enemy within 2.5 blocks (`special.stompRadius`) gets the splash: 1.5 punches, pushed 1.2 blocks, half a second of stun. The floor cracks that far (`FloorWave`, only drawn). He follows an enemy up to 1.5 blocks further, so out of a jump on the spot it reaches about 3.7. It counts as a leap of the chase: with energy it takes a third of the Focus, which goes into the enemy under it. Code: `SpecialAims.stomp`.
- **The spinning top is the special out of standing** (the author, Dec 25; it took the place of the slow leap, whose clip `chase_b_forward_start` stays for a later follow-up and has no key now). All six kicks meet everybody within 1.4 blocks of him, counted to the edge of the body (`special.topRadius`); the feet are drawn at 1.0 to 1.2. The hit boxes of the legs are not asked, because a turn is hardly longer than two ticks. The five quick kicks push nobody and carry no energy; a guard stops them like punches. The last one throws the nearest enemy **away from him**, not the way he faces (`SpecialHit.goesRound`, `HeavyImpact`), about 5.5 blocks; behind a broken block the enemy staggers on the spot like under the stomp. The player goes 0.62 blocks forward onto his hand, up to 1.5 more after an enemy, and the hips circle in the pose only, so the camera does not turn. It counts as a leap of the chase. Code: `SpecialAims.kickEverybodyRound`, `SorcerySpecials.top`. When a time of a kick changes in the drawing, change `TOP_KICKS`.
- **In a crowd the stomp and the spinning top are weak** (the author, Dec 25: a crowd is Todo's work, Mahito's are fast and far enemies). The first enemy, the nearest one, gets everything. Every other one gets 0.4 of the damage, of the stagger and of the push, and keeps his feet (`special.crowdShare`, one setting for both moves). Calculated for five enemies, for each second the move takes: Todo's side sweep 7.7 punches, the spinning top 5.8 instead of 11.2. Code: `SpecialHit.weakensInACrowd`, `SpecialMoves.shareOf`.
- **Round an enemy the clip turns the body, not the player.** At 0.70 s `special/TurnRound` turns the body by half a circle and the picture back by as much, so that the next clip begins the right way round; the player's view goes round from 0.45 to 0.75 s (`client/RoundCamera`). The two sides are two drawings: never mirror one in code. The way is fitted so that he ends 1.01 blocks behind the enemy. With no room there, an enemy wider than 1 block or lower than 1.2, the leap forward plays instead (`SpecialPaths.mayGoRound`). When one of these numbers changes in the drawing, change it in `TurnRound`, `SpecialPaths` and the row in `SorcerySpecials`.
- **The storm of kicks makes a series longer** (the author, Dec 25: five to ten quick kicks out of the air, as in a kung fu film, and the enemy driven into the floor as a "combo extender"). It took the place of Leap Down after the air hit, and on the same day that of Leap Up after the sprint knee (roadmap question 186). Those two stay as the second and third leap of a chase. Whether he hops first is asked at the press: is he on the floor (`SpecialCast.hopsUp`)? **The rule of the bounce:** the enemy comes up off the floor, but for Epic Fight he only staggers (`Stuns.bounce`), so every ordinary hit reaches him, and he can do nothing for at least 1.2 s, until the next punch. `ChaseGameTests.theStormOfKicksBouncesHimAndTheNextPunchLands` and `outOfTheKneeTheSameStormFollowsFromTheFloor` watch it. As the last leap of a chase it lays him down like every other.
- **All eight blows of the storm meet the same enemy,** whoever stood first in front of the first kick (`SpecialAims.kickTheSameAgain`); the hit boxes of the feet are not asked. On his way (`SpecialPaths.goesAlongWith`) he finds the height of the drawing up to the first kick, whatever the jump was, and then stays with the enemy, up to a quarter of a block further per tick than drawn. In the hop only the part off the floor is made longer, so that his foot does not slide. When a time of a kick changes in the drawing, change `STORM_KICKS`, `STORM_PLACES` and the rows in `SorcerySpecials`, and draw both clips again: they share these times.
- **The long rush is the second half of Push Off** (the author, Dec 25: with a strong Focus the flip goes five blocks back, and a rush of ten follows; the floor breaks under him; after a hit he freezes for a second behind the enemy, after a miss he rolls on). It has no key and no icon of its own (`SpecialCast.Part.RUSH`). It counts as a leap and costs a leap's share of the Focus, so the push-off and the rush take two thirds together; with less, without the energy key, before Mastery (roadmap question 185), or as the last leap of a chase the short push-off of before plays (`ChaseRules.rushFollows`). Only the way from the take-off to the enemy is made longer or shorter, up to 2.5 blocks longer than drawn. Whom the far flip has met does not glide like after the other leaps, or he would be six blocks away by then (`Stuns.staggerNear`).
- **The rush hits along a line and not with the fist's hit box** (`SpecialAims.strikeInTheRush`): he covers more than a block between two ticks, and with lag the server sees him two or three behind his own screen. So the line begins where the server saw him take off. The enemy flies to Mahito's right and back, out of the way of the pose.
- **Leap Up throws the enemy up** since Dec 25: 1.5 blocks high (`special.chaseUp.liftBlocks`) and about one block back; he is down again after about 0.7 s, when Leap Down can reach him at the earliest.
- **Folding's kicks were drawn again on Dec 24,** the second combo hit, the air hit and the leaps. In the author's first test they could hardly be seen: the leg pointed straight away from the camera behind him, so his own back hid it. Now it stands beside or above the body when it hits. For any new kick: look at it from 4 blocks behind the head before it goes in. The fourth combo hit keeps its drawing, only the hands stand further apart: the right one went into the head.
- **Only the drawings of the dropkick, of the leaps, of the storm of kicks and of the push off the enemy may lift the player.** Their files have a track of their own for the way (`Coord`). All others have `MOVE_VERTICAL` off, except Todo's three in the air, the next line.
- **In a special of several blows only the last one kills** (the author, Dec 26; `special/LastBlowKills`): the blows before it leave half a heart, go on landing, and the last one kills whoever they have spared, through any armor. The list is one method, `SpecialHit.leavesHimAlive`: Counter Barrage, Return Blow, the slide, Mahito's storm of kicks and spinning top, and the feet of Todo's elbow drop. Only the player's own blows are held back: fire, somebody else and the second impact of an earlier punch still kill. If the last blow does not come, because he is hit himself or it misses, the enemy lives.
- **Todo's way in the air is code and not drawing** (`special/AirDrop`, the numbers in `special/AirDropRules`; the author, Dec 25: near an enemy he lands on him in a deep squat, throws himself 5 to 6 blocks up, turns over and comes down on him, and the enemy hangs there limp meanwhile). `SpecialAnimation.movedBy` gives a clip such a way: one step a tick in blocks of the world, no gravity, and the hips stay as high as drawn, which Epic Fight cuts off when a clip may lift the player. The server chooses at the press: 4 blocks or more fallen = the drop; else an enemy with a human's body within 3 blocks and 60 degrees to each side, who can be stunned, with room above = the jump; else the drop at once, turned to whoever is near. It tells his client whom he jumps on (Epic Fight's own variable `TARGET_ENTITY`). He drops 0.55, 1.15 and then 1.7 blocks a tick. The enemy is held as one blow with the elbow (`HoldRules.halfABlow`, 2.81 s at most) and let go 0.3 s after a miss or when something stops Todo (`HoldStun.letGo`); another player only staggers and can walk away. The push up of before and its clips `planted_b_elbow_drop_heavy(_miss)` are in the history at `37c120a`.
- **An enemy in the way shortens the way up to the hit** of Final Blow, Return Blow and the leap forward (`special/SpecialPaths`), so that the limb arrives at him and not behind him. It is measured in every tick from where he is and looks then, so it also holds when he turns in the wind-up. The attacks out of a run have a rule of their own, the next line. Guard Crash's drive is never shortened after the hit: the enemy is carried ahead of him.
- **In a run-up the steps get longer, not more** (the author, Dec 26, first of the slide: "the steps must not be smaller, that is, there must not be more of them"). No step out of a run is shorter than a step of the run before it (1.8 to 2.1 blocks), and he pushes, flies and lands. Redrawn so: the hits out of a sprint of three styles, the flying kick, the dropkick and the run after it, Mahito's leap out of a run. From the take-off or the lunge on they are the clips they were. A later beginning is a picture in which a foot has just landed or he is in the air, never the middle of a stand. Up to an enemy he only gets faster (`RunUp.quickening`; a leap flies on with the speed it took off with). Before drawing a run-up, measure the ground between two standing feet.
- **Nine attacks out of a run are one curve of speed** (`fist/RunUp`, `fist/RunUpRules`; the author, Dec 25: he shuffled his feet and then burst forward): the flying kick, Guard Crash, the slide, the dropkick, Mahito's first leap and the hit out of a sprint of every style. With nobody in the way he goes exactly as drawn. With somebody near at the press the clip begins later, in the picture whose way fits the room, and with a shorter wind-up, and in every tick the speed is worked out anew from the room and the time that are left. The room is the one there will be at the blow: what an enemy who walks towards him covers until then is taken off, or he would brake to nothing and burst forward after all. After a slow run-up he gathers speed on the floor, at most one block a second more in each tick. In the air the speed stays what it was at the take-off, and whoever is kicked takes a quarter of it, of the dropkick's a seventh (`RunUp.keeping`). The slide has one rule more (`RunUp.stayingAtHim`): its sole stays at the shin of the first enemy it comes to, wherever on the slide he stands. An ordinary hit gets it with `SprintHit.goes`; Epic Fight's attack key cannot say that a clip begins later, so the server tells the clients itself (`fist/SprintStartPayload`). **The slide never brakes on the way** (the author, Dec 26: his steps got shorter in front of the enemy, there should be fewer and longer ones): up to somebody he only gets faster, from the run on (`RunUp.quickening`, `RunUpRules.quickens`), as long as there is room for it, about from 3 blocks on. The clip for it has few strides, each longer than a step of the run, 1.8 blocks.
- **Nothing breaks Final Blow off** (the author, Dec 25: hyper armor, as in For Honor). From the press until the blow has landed or gone past, whoever strikes him takes his health and nothing else: no stun, no push, only his chest is knocked back for a third of a second. After the blow he can be stunned like anybody, and that is the punishment. It is a property of a clip, `SpecialAnimation.withHyperArmor`; the kick after the slide has it too, and Todo braced for a blow is asked in the same place (`SpecialMoves.cannotBeBrokenOff`).
- **Final Blow winds up with a step back of 0.4 blocks.** That step is never shortened (`SpecialPaths.stepsBackAndEndsInFront`), so right in front of an enemy there is still a way to burst forward. Neither the step nor the burst goes over an edge deeper than 2.5 blocks. Its two drawings of before, `compact_b_final_blow` and `compact_b_final_blow_long`, are in the repo's history at `e0fd6ec` and earlier.
- **Todo's blow on the ground replaces the grab** (the author, Dec 24: no grabs in this version). The clips of the grab, the lift, the smash and the first elbow drop are no longer in the repo; they are in its history at `85ecb69`.
- **Cracks in the floor** come from Epic Fight (`combat/FloorWave.crack`) and are only drawn. The place is looked for from the player downward: on the server a falling player is still up to a block or more above the floor when his own screen shows him down. Without that the elbow drop often cracked nothing.
- **Whoever the slide touched gets the kick** (the author, Dec 25); only a block stops it. The touch asks along the same line that stops the slide (`SpecialAims.touchWhoeverStopsHim`), so nobody stops him untouched. The two count as one blow: the enemy is held until the kick has landed, also when his turn has come (`HoldRules.halfABlow`), and until then a blow of somebody else hurts Itadori but does not stop him. The kick goes after an enemy who moved, up to 1.5 blocks, and never through one who was not thrown (`SpecialPaths.kicksWhomHeTouched`). Whom the touch alone has killed he leaves behind and slides on.
- **The slide is fast to the end, and the brake belongs to the miss** (the author, Dec 25: first at high speed, then a sharp brake that goes over into the roll). Whoever is touched gets the kick at once, so the slide itself never slows down in front of an enemy. An older, slower drawing (`compact_b_slide_glide`, 1.05 s on the hip for the same way) is in the history at `a738a53`.
- **The dropkick's first two drawings,** `planted_b_dropkick` and `planted_b_dropkick_follow`, are no longer in the repo, and neither are `planted_b_dropkick_long` and `compact_b_slide_long`, which stood nearly still in the wind-up. They are in its history at `d7e8cea`. The slide of before, `compact_b_slide_far` with `compact_b_slide_kick_follow`, is there at `ec54cbf`.
- **A dropkick that breaks a block goes on by itself** (the author, Dec 25: Todo lay on the floor and had nothing to go on with; roadmap question 190). The enemy staggers back 8.5 blocks on his feet for 2 seconds and cannot block; out of his roll Todo runs after him and strikes from above, about 1.8 s after the kick. No key. A block that holds, or none: the enemy is blocked or flies away as before, and Todo ends the roll. He does not run when the enemy will be more than 7 blocks away, behind a wall, or behind an edge deeper than 2 blocks. In the run he turns up to 30 degrees after him; when the enemy dies he stops and is free at once; when he is out of reach as the fists go up, they hit the floor. Settings: `special.dropkickBrokenBlockSeconds`, `dropkickBrokenPushBlocks`, `dropkickChaseBlocks` (0 = never). Mobs never block, so against them it is seen only on the training dummy with a shield. Code: `special/RunsAfter`, `SpecialCast.Part.RUN`, `SpecialPaths.runsUpTo`.
- **The hammer is the special after the last hit of Todo's series** (the author's pick of Dec 25; one row in `special/FollowUps`). That hit throws the enemy three blocks back, the drawing goes one, and the leap makes up for at most 2.5 more (`special.hammerCatchUpBlocks`); both feet are in the air in that time. The enemy is held until it arrives, also with a late press in the pause. It goes through a block. It is the end of the series: whoever it meets lies.
- **Todo's two hands from above** (`SpecialAims.hammer`, one blow for the hammer and for the run after a dropkick): whoever stands where they come down gets the whole blow and lies; every enemy within 2 blocks (`special.hammerRadius`) feels 0.6 of a punch and is pushed one block. The floor cracks that far, only drawn.
- **The dropkick's third drawing,** `planted_b_dropkick_leap` with its `_miss`, is in the history at `d20813e`: the head stood still, and he slid on his hip after the kick.
- **To swap a clip**, replace the file and check the row in `SorcerySpecials` against it.

### The phases of a special and of the sprint hit

**Every special has three phases: wind-up, attack, endlag. The author's rule of Dec 24. Each length is a setting that counts at once, without a new build.** Nobody has seen it in game yet.

| Phase | What the player sees | Setting in `special.phases.<move>` |
|---|---|---|
| Wind-up | He loads. The enemy can see it coming and answer | `windUpSeconds` |
| Attack | The blow travels and can hit | `attackSeconds` |
| Endlag | He can do nothing: no hit, no dodge, no block | `endlagHitSeconds`, `endlagBlockSeconds`, `endlagMissSeconds` |
| Pause | Only after a hit: he still stands in the struck pose, and everything is allowed | `style.hitPauseSeconds` |

The defaults, in seconds. They come from the proposal the author took as a start; he picks the final ones in the game.

| Move | Key | Wind-up | Attack | Hit | Blocked | Missed | A block of it costs | Distance |
|---|---|---:|---:|---:|---:|---:|---|---:|
| Two-Hand Push | `twoHandPush` | 0.83 | 0.10 | 0.30 | 0.50 | 0.95 | 1.5 times | |
| Return Blow | `returnHeavy` | 0.60 | 1.00 | 0.30 | 0.50 | 0.80 | 1.5 times as much (the straight) | |
| Flying Kick | `flyingKick` | 0.75 (0.14 to 0.53 with somebody near) | 0.40 | 0.35, and the impact on top | 0.60 | 1.10 | as a punch | 5 |
| Axe Kick | `axeKick` | 0.55 | 0.12 | 0.40 | 0.60 | 0.95 | goes through, and he staggers on the spot; its splash as a punch | Its wait for the floor comes on top |
| Back Kick | `backKick` | 0.60 | 0.08 | 0.55, and the impact on top | 0.60 | 1.00 | 1.25 times | |
| Guard Crash (put aside, no setting) | | 1.05 (0.70 to 0.75 with somebody near) | 0.80 | 0.30 | 0.60 | 0.90 | 1.5 times, and he is pushed back | 7.2 |
| Final Blow | `finalBlowWeight` | 2.00 | 0.20 | 0.40, and the impact on top | 0.40 | 1.10 | goes through | |
| Slide | `slideStrides` | 0.85 | 0.60 | 0.25 | 0.80 | 1.10 | as a punch; no kick follows | 7.2 |
| Cartwheel to the side | `cartwheelKick` | 0.45 | 0.08 | 0.45, and the impact on top | 0.50 | 1.05 | as a punch, and he is shoved aside | |
| Counter Barrage, the stance | `counterStance` | 0.20 | 1.50, in which it listens | | | 0.45 (`endlagHitSeconds`) | | |
| Counter Barrage, the answer | `counterAnswer` | 0.27 | 1.90 | 0.13, and the impact on top | 0.60 | 0.80 | the hook and the last blow go through; after the last one he staggers on the spot | |
| Rising Uppercut | `uppercutFromBelow` | 0.38 | 0.05 | 0.39, and the impact on top | 0.75 | 1.36 | goes through, and he staggers on the spot | |
| Air Kick | `airKick` | 0.38 | 0.12 | 0.53, and the impact on top | 0.70 | 0.99 | goes through, and he staggers on the spot | |
| Blow on the ground | `groundBlow` | 1.00 | 0.20 | 0.50 | 0.50 | 1.10 | goes through; its splash 2 times | |
| Tearing out the wave (charged) | `groundWave` | 0.375 | 0.10 | 0.40 | | | | |
| Dropkick | `dropkickDrive` | 1.00 (0.14 to 0.57 with somebody near) | 0.62 | 0.80, the roll | 0.80 | 1.20 | goes through; he staggers far back, and the next row follows | 5.8 |
| The run after it and the blow | `dropkickChase` | 0.95 | 0.10 | 0.30 | 0.50 | 0.90 | goes through; its splash 2 times | |
| Hammer after the last hit | `hammer` | 0.53 | 0.10 | 0.30 | 0.50 | 0.90 | goes through; its splash 2 times | |
| Elbow drop | `elbowCrash` | 0.60 | 0.10 | 0.55 | 0.60 | 0.85 | 2 times | Its wait for the floor and the jump onto an enemy come on top; begun later its wind-up is shorter |
| Shoulder shove | `shoulderShove` | 0.40 | 0.12 | 0.35 | 0.55 | 0.95 | 1.5 times | |
| Side sweep | `sideSweep` | 0.45 | 0.18 | 0.35 | 0.60 | 1.00 | as a punch | |
| Answer after the brace | `braceAnswer` | 0.72 | 0.06 | 0.35 | 0.55 | 1.05 | breaks it | the wait before it is `braceWaitSeconds` |
| The chase, first leap out of a run | `chaseRun` | 0.56 (0.20 to 0.31 with somebody near) | 0.43 | 0.30 | 0.60 | 0.90 | as a punch | 5 |
| The chase, leaps forward, up and down | `chaseLeap` | 0.35 | 0.15 | 0.20 | 0.70 | 0.90 | as a punch | |
| The chase, storm of kicks | `chaseStorm` | 0.34 | 1.20 | 0.20 | 0.70 | 0.90 | as a punch, each kick | |
| The same off the floor | `chaseStormHop` | 0.49 | 1.20 | 0.20 | 0.70 | 0.90 | as a punch, each kick | |
| The chase, the kick from behind | `chaseSideKick` | 0.80 | 0.12 | 0.20 | 0.45 | 1.10 | goes through, and he staggers on the spot | |
| The chase, off the enemy | `chaseOff` | 0.30 | 0.08 | 0.46 | 0.60 | 0.70 | as a punch | |
| The chase, the long rush after it | `chaseRush` | 0.60 | 0.16 | 0.76 | 0.90 | 1.80 | 2 times | |
| The chase, headbutt after the last hit | `chaseHeadbutt` | 0.60 | 0.10 | 0.40 | 0.60 | 1.00 | goes through, and he falls on the spot | |
| Mahito's stomp on the floor | `chaseStompHop` | 0.63 | 0.10 | 0.35 | 0.45 | 1.15 | goes through, and he staggers on the spot; its splash 2 times | |
| Mahito's spinning top | `chaseTop` | 0.96 | 0.99 | 0.35, and the impact on top | 0.45 | 1.25 | the quick kicks as a punch each; the last one goes through, and he staggers on the spot | |

- **Five clips have a wind-up of their own**, drawn running, each for the move out of a sprint (`_far`, `_charge`, `_rush`, `_drive`, `_turn_kick`): the flying kick, Guard Crash, the slide, the dropkick and Mahito's first leap. With the settings below they play at the speed they were drawn. In the others each phase plays its part of the clip slower or faster (`fist/PhaseClock`). In a long wind-up only the part with a foot on the floor is slow; the jump or the lunge keeps its speed.
- **A heavy blow has an impact of its own** (`special/HeavyImpact`; today Final Blow, the Rising Uppercut, the Air Kick, the kick of the slide, the cartwheel, the last blow of Counter Barrage and Mahito's headbutt, stomp and spinning top; the author, Dec 25: "no impact is felt"). What the player sees when it hits: the enemy folds over the fist (under the uppercut his chest and head are bent back in code, `HeavyImpact.throwsTheHeadBack`) and shudders, both stand still for 0.32 s, then the attacker brakes over his foot while the enemy flies about 4 blocks and lands on his back; also one whom the blow has killed. Unlike after other hits the clips of both wait as well, or the braking and the flight would run off behind the held picture (`PhaseClock.withImpact`, `HeavyImpact.foldsAndWaits`). A miss and a block know no wait. The floor cracks under the braking foot in every case (`HitSplash.cracksTheFloor`). The kick of the slide, the headbutt and the stomp have three quarters of that wait, and the enemy flies about 5.5 blocks. To give another blow the same, name it in `SpecialHit.impactShare`; its clip needs something drawn between the end of the attack and the struck pose. Length: `hitStop.heavySeconds`.
- **The struck pose lasts half a second at least,** whatever the endlag, after a hit, a block and a miss. Only the ram, the dropkick, the slide and all of Mahito's leaps but Push Off that meet nobody have none: he loses his balance and moves all the time (`Moments.movesOn`). It is the pose of [the pause](#the-pause-after-a-blow), on the same clock.
- **The push off the enemy lasts longer than its setting** when it misses or is blocked: about 1.0 s. He is in the air for 0.44 s after his kick, and then comes the half second in which he is seen standing.
- **Most moves have an ending of their own for a miss** (`SorcerySpecials.missOf`): the cartwheel (he slides on, low), Guard Crash, the slide, the dropkick and Mahito's leap out of a run (he loses his balance, forward; after the slide he rolls), the uppercut (he comes down deep), the kick in the air (it turns him once more), the long rush (he rolls on), the blow after the dropkick's run (the floor throws his fists up), the shoulder, the sweep and the answer (his own weight pulls him on), the blow on the ground and the elbow drop (he gets up slowly), and every leap of Mahito's chase but Push Off, which carries him back all the same. The others stand in the pose of the blow. A clip of its own for a miss would help Final Blow.
- **Mahito comes out of his blows clumsily** (the author, Dec 25): he strikes nimbly, and then his weight is a foot ahead of him. After a hit it is small and shows only when nothing follows; after a miss it is large, and each leap has its own. Clean on purpose: the leaps out of which the next one comes (forward, up, off), the sprint knee and the freeze after the long rush.
- **The head follows the blow** (the author, Dec 25): it moves first, looks along the blow or at the enemy when it lands, shakes with it and comes to rest last. During a blow Epic Fight shows the head as drawn; it doesn't turn it to the player's look.
- **Distance** is `attackBlocks`: from the take-off to the end of the attack, with nobody in the way (the author, Dec 25: at least about five blocks, about six for the dropkick, seven for the slide, all of it with the sole out). The way before it comes on top: in the wind-up he runs on at `special.phases.runUpSpeed`, 5.6 blocks a second, the speed of a sprint, whatever the clip draws. So he covers about 8 to 12 blocks from the press on; Guard Crash, the slide and the dropkick about 12 to 13 when nobody is in the way, and their numbers stretch the drawn way. An edge deeper than 2.5 blocks stops him, in the air too, and so does a wall.
- **Damage:** `profile.<name>.damage.<style>.<blow>`, in plain punches, with the start value in `special/SpecialHit`. One that lands is worth the ordinary hits its style lands in the same time (the pace above), or up to a third more. Change a wind-up or an endlag for good, and the damage has to follow; `SpecialRulesTest` says so.
- **A block:** `special.<blow>.blockDamage` multiplies Epic Fight's "impact", which is the price of a block; it also wears down an enemy's stun shield faster. `special.<blow>.breaksBlock` sends the blow through a raised guard, a parry and a plain shield.
- **Return Blow's last blow folds the enemy over** (`Stuns.bendOver`): he steps back half a block himself and the push adds as much. Until Dec 25 it was a hook that threw to the player's left. The two jabs push nobody, or it would come too short. The enemy is held from one blow to the next.
- **The short block** of Return Blow and Guard Crash is up while the forearms are shut in the clip. Guard Crash shuts them about half a second after the press, while he sinks, and keeps them shut through the attack.
- **Who knows what:** only the server sees whether a blow has hit, was blocked or missed. It tells every client that shows the player (`special/OutcomePayload`), because the endlag depends on it.

**The hit out of a sprint** runs on the same clock. It closes the distance and opens no series at once. Since Dec 25 every style has one drawn as a single charge (the author: he shuffled his feet and then burst forward; for Mahito also too fast, too short and without a beginning).

| Style | Wind-up | Blocks by the end of the blow, and all in all | With somebody near |
|---|---:|---|---|
| Plain, Step-in, Folding | 0.65 s, contact at 0.70 s | 3.8, 4.0 | contact at 0.5 to 0.6 s; he still gathers first |
| Braced | 0.45 s, contact at 0.50 s | 3.0, 3.3 | contact at 0.25 to 0.35 s |

- **Settings:** `style.<name>.sprint.windUpSeconds`, `chargeBlocks` and `sprintStunSeconds`, one set per style; the start values of the first two are what the clip was drawn with. Whom the hit meets is stunned on his feet where he stands for `sprintStunSeconds` (1.0 s; since Dec 26, roadmap question 216: it threw him on his back before, and no ordinary hit lands there); the Trickster's knee staggers him one block back for that long. After the contact it is 0.45 s for all until the next hit, a special or a step (`style.sprint.nextHitSeconds`). Then comes the pause. Only Braced has an ending of its own for a miss: he rolls and can do nothing for 0.9 s (`style.todo.ramMissSeconds`; 0 = no roll). Somebody who dodges the ram counts as met.
- **Folding holds the knee up** in the pause and stands on the other foot. In every other pause a raised foot comes down (`fist/FeetOnTheFloor`), except after Plain's side kick: a leg that is high and stretched stays out, and the body moves a fifth of what it does otherwise (`fist/BodySettles`).
- **Very near** (closer than about 2 blocks, or 3.5 when the enemy walks towards him) there is no room to run: he gathers nearly on the spot and strikes.
- **The three drawings of before,** `divergent_fist_b_dash_follow`, `compact_b_dash` and `chase_b_dash`, are in the repo's history at `b0a8fb0`.

### A charged blow of Todo

**Prepared and not switched on. What charges a special is not decided (roadmap question 148). `/sorcery test charged` (development run) charges Todo's blows for a test, at no price.**

| | Plain | Charged |
|---|---|---|
| Splash | 3 blocks | up to 2 more |
| After the blow on the ground | He gets up | With an enemy in its reach he tears out a wave: up to 7 blocks in 0.4 s |
| After the elbow drop | He gets up | The wave leaves by itself, as late as a second impact |

- **The wave** (`special/GroundWave`) hits each enemy once when its front gets to him, with the damage and the stagger of a second impact, and pushes him 2 blocks away. Whoever stood under the blow gets all of the energy, each other enemy half at most, all others together one whole. It is one kill for the style ladder, however many it kills.
- **Stopped in between** he sends no wave: it leaves at a moment of his clip.
- **The one place** that says whether a special is charged and what it costs is `special/SpecialCharge`. Settings: `special.charged`.
- **What one sees** is a stand-in: Epic Fight's cracks and vanilla's violet sparks.

### The pause after a blow

**After every ordinary hit the fighter stands in the struck pose for half a second. In that time the player decides.** The author's rule of Dec 24, a golden rule of Epic Fight and its modders. All 24 ordinary hits have it, and every special that has hit; the counters of the block get it in their own step. Nobody has seen it in game yet.

| Word | What it is | Who has it |
|---|---|---|
| Pause | A buffer for a decision. He stands, but nothing holds him: go on with the series, end it with a special, dodge, block, jump | Every ordinary hit and every special that hit, 0.5 s |
| Endlag | A price. He can do nothing until it is over | Specials, see [the phases](#the-phases-of-a-special-and-of-the-sprint-hit), and the last hit of a series, 0.4 s |
| Hit-stop | The picture freezes for an instant when a blow has arrived. Only drawn | Every blow, `hitstop/` |

- **The hit-stop holds the picture in which the limb is out,** not the first touch (the author, Dec 26: "the attack is not over yet, and the freeze is already on"). A hit counts from the moment the box at the fist meets a body, up to a tenth of a second earlier; damage, stun and sound stay there. The picture is found in the clip itself: the furthest the limb gets ahead in the hit window, a tenth of a second after its start at most (`fist/StruckPicture`). **A clip drawn anew needs nothing for it**, unless the blow goes down, up or to the enemy behind him, or another picture is the better one: then its row in `SorcerySpecials` says so with `struck(StruckPicture.DOWN, ...)` or `StruckPicture.at(0.350F)`.

- **Two ways out:** the next hit, or a special that ends the series. The special may follow at every step of the ladder. What Rhythm still adds: there a special also breaks into a dodge, into the recoil of a block and into the end of a hit before its pause. With energy, and then with the whole Focus, a special comes at Mastery only (roadmap question 185). The hit out of a sprint is the exception: nothing but Mahito's leap follows it at once.
- **Nothing else is delayed.** Whatever could follow the hit without the pause can follow at the same moment. Some hits stop before that moment (most sprint and air attacks); the rest of the wait passes while he stands.
- **The last hit of a series costs a moment** (the author, Dec 26: "a little endlag after the combo"; `fist/SeriesEnd`). For the first 0.4 s of the pose he can do nothing: no new series, no step, no block, no dodge, whether the hit landed or not. One thing is allowed all the time: the special that follows a last hit that landed. The pose is not longer than before, only its last 0.1 s is a free pause. From the contact he is free after 0.6 s (Plain, Step-in), 0.7 (Folding) and 0.8 (Braced); an enemy who was hit can act after 0.7 (Plain), 0.85 (Step-in), 0.7 (Folding) and 0.9 (Braced), measured by a server test on a husk. A click made in that time begins no new series by itself (`client/EarlyPunch`). Setting: `style.seriesEndlagSeconds`, one for all styles, 0 = none.
- **What ends it:** the next hit, a special, a dodge, a block, a jump, crouching, eating, a stun, and a hard push, because nobody may slide along in a frozen pose. A mob that leans on him does not. Walking does not either: in a fight the forward key is nearly always down.
- **The pose:** the limb out, the body behind it. A foot that is drawn in the air comes down to the floor in 0.15 s (`fist/FeetOnTheFloor`). He can turn.
- **He is no statue in it** (the author, Dec 25: "more life in every animation"). First the weight runs on into the blow and the knees give, then he gathers himself: hips, chest, the free arm and one foot go a part of the way back to his stance, and he breathes. The arm that struck stays out and his eyes stay on the enemy. Each style moves in its own way (`fist/PauseMotion`): Step-in springs, Braced sinks deep and rises slowly, Plain closes the guard at once, Folding swings out loosely. Nothing is drawn for it: `fist/BodySettles` works it out from the struck pose and the first picture of the stance, the same on every computer. Hit, reach, damage and the length of the pause are as before.
- **After it** the arm comes back as drawn, and the clip's own last step is walked. After an attack in the air the clock waits until he has landed.
- **Length:** config `style.hitPauseSeconds`, 0.5; 0 = the arm comes back as soon as the next hit may start. Above about 0.8 the pause outlasts Epic Fight's memory of the series, and a late hit begins it anew.
- **No new drawing.** The clip itself runs a thousand times slower for that long, so any clip can have a pause. The movement in it comes with the pause: a new clip needs no line for it, the beginning of its file name says whose it is (`compact`, `planted`, `chase` or `loose`; every other name is Plain's).

- **After the last hit of a series** the style has a gesture, when the player presses nothing (the author's pick of Dec 25). It begins when the pause and the way back are over, about a second after the contact:

| Clip, in `biped/living/` | Style | Length | What he does |
|---|---|---:|---|
| `compact_b_series_end` | Step-in | 1.37 s | Two light hops, the arms shaken loose, and he is ready |
| `planted_b_series_end` | Braced | 2.32 s | Straightens up, rolls his shoulders, tips his head aside |
| `divergent_fist_b_series_end` | Plain | 1.33 s | Breathes out, sets the rear foot anew and snaps the guard shut |
| `loose_b_series_end` | Folding | 2.36 s | Lets the head roll from one shoulder to the other |

  Any key breaks it off, and so does a blow. It is only drawn (`registry/SorceryGestures`, `client/SeriesGesture`), and `style.seriesGesture` turns it off. Each clip begins and ends in the first picture of the stance (`StanceClipsTest`).

### Standing still: habits and the stance of a player who is away

**Whoever lets his fighter stand sees him do something every 20 seconds or so, and after 30 seconds the fighter puts his guard away and stands in another way until the player comes back** (the author, Dec 25). Nobody has seen it in game yet.

| Clip, in `biped/living/` after the prefix | Plain | Step-in | Braced | Folding |
|---|---|---|---|---|
| `_b_idle_var_1` | rolls his shoulders | hops from side to side | clenches his fists | sways |
| `_b_idle_var_2` | lets the arms rest | shakes out his hands | shakes out his legs | rolls his head |
| `_b_afk_loop` | arms folded, taps his foot | hands behind his head | hands on his belt | squats |
| `_b_afk_1` | stretches his neck | pulls his arms | looks for somebody | draws in the dust |
| `_b_afk_2` | scratches his head | deep side lunges | kicks the ground | nearly falls back |

- **A habit** (`idle_var`) takes the place of the 4th or 5th round of the stance, never the same twice in a row.
- **Away:** `_b_afk_in`, then `_b_afk_loop` round and round; every 3rd or 4th round is `_b_afk_1` or `_b_afk_2`. `_b_afk_out` brings the guard back when he only looks round.
- **It breaks off at once** for a step, a jump, a blow, a dodge, a hit, a block and an item in use, a wound, a swing of the hand, with an enemy within 12 blocks or one who is after somebody within 24, and in a running fight (which only the player's own client knows of).
- **The clips meet:** habits begin and end in the first picture of the stance, everything between `_b_afk_in` and `_b_afk_out` in the first picture of `_b_afk_loop` (`StanceClipsTest`). Whoever draws a new stance keeps its first picture, or draws `_b_idle_var_*`, `_b_afk_in` and `_b_afk_out` anew.
- **Only drawn:** `registry/SorceryIdleScenes` (clips), `stance/IdleClock` (when), `client/IdleScenes` (what this client sees). Settings: `style.idle.*`; `style.idle.scenes` turns it all off. Each scene is a living motion of its own (`registry/SorceryLivingMotions`).

### How to give a move a pause

**To give a special or a counter a pause:** build the clip as always and call `BlowPause.hold(clip, turnsUntil, stands, next, seconds)` after its states and its pose modifier are set. `stands` is the moment to stop at, picked by eye: limb out, both feet down or nearly. `next` is the moment from which something else may follow. If `stands` is earlier than `next`, build the clip's own "next" with `BlowPauseRules.freeAt(stands, next)`. `seconds` is a setting. A clip that has a clock of its own already (`ELAPSED_TIME_MODIFIER`) is refused. A clip with an endlag, or with phases that have a length of their own, implements `fist/PhasedClip` instead.

### Crouch, jump, fall and landing of the four fighting styles

**Twenty clips, five per style, made by a Claude agent on the author's word of Dec 23.** All but three falls were changed on Dec 24 together with the stances; nobody has seen the changed ones in game yet. All are in `biped/living/`; the file name is the style's prefix (`divergent_fist_b`, `compact_b`, `planted_b`, `loose_b`) plus the ending below. They are registered in `registry/SorceryStandardMotions.java`.

| Ending | Motion | Length | What it is |
|---|---|---:|---|
| `_kneel` | Crouching on the spot | 4.80 to 6.00 s loop | The style's stance, lower: same feet, same guard |
| `_sneak` | Crouched step | 0.80 to 1.07 s loop | Made for 1.30 blocks per second, the normal sneaking speed. A play speed modifier keeps the planted foot on its spot at any speed |
| `_jump` | Jump | 0.50 s | Pose only: the game lifts the player. Ends in the stance as the feet come down |
| `_fall` | Falling fast | 1.00 to 1.60 s loop | Starts in a drop of more than a block, never in a plain jump |
| `_landing` | Landing after a fall that hurts | 0.833 s | Exactly as long as Epic Fight's own, because it locks the player. Ends in the stance |

![crouch, jump, fall and landing](animations/styles_b_standard.png)

- **Made for the new stances.** They start and end in `*_b_idle`.
- **What stays Epic Fight's:** swimming, floating, climbing, riding, sitting, flying, sleeping, dying, digging, eating, drinking. Looked at next to the four stances, nothing breaks. A rider hurt by the mount's fall also keeps Epic Fight's reaction (`fist/MountedLanding`).
- **First person:** a long fall shows the plain hand, as standing and walking do. Epic Fight's own fall has an arm pose and a camera shake there; these clips have none.
- **Measured on the files:** no joint leaves human limits, nothing passes through the body or the floor, also in the blends to and from stance, walk and run. The planted foot of the crouched step drifts by 0.05 blocks per second or less.
- **Size:** 31 to 65 keys, 1.6 MB for all twenty.

## 3. What was fixed

**In the clips of April 2025, which are in [unused-moves](unused-moves/april-2025-set.md) now. The poses are yours and were not changed. Four technical problems were fixed.**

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
   /epicfight animator play @s epicfight_sorcery:biped/combat/compact_b_auto_1
   ```
   Replace the last part with any clip id from the table in section 2.
3. Check 2, the combos (about 5 minutes). Become a Sorcerer (`/sorcery path sorcerer`), empty the main hand and switch battle mode on.
   1. `/sorcery style brawler` sets the style (`base` is Plain, `brawler` Step-in, `powerhouse` Braced, `trickster` Folding), `/sorcery dummy` puts a target in front of you.
   2. Left click four times for the combo. Sprint and left click for the sprint hit. Jump and left click for the air hit.
   3. Do the same for each of the four styles.
4. Check 3, what to look at (about 5 minutes).

| Look at | Good | If not |
|---|---|---|
| Does the hit land when the fist or foot is out? | Hit sound and particle at full reach | Change that clip's line in `SorceryStyleHits.java`: opens, closes, next. |
| Stance and run with empty hands | Feet on the ground, body does not sink | The Root fix in `tools/clean_animations.py` needs another look |
| Sprint hit | The feet do not slide, he stops at the enemy (Folding goes past him) | Tell the owner of the clip |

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
| No Black Flash, no second impact, no custom VFX | Later roadmap steps. Nothing in the VFX code was touched |
| Epic Fight source was read at branch 1.21.1 | It may be slightly newer than the released 21.17.3.1 jar |

### Sources

- [Epic Fight source, branch 1.21.1](https://github.com/Epic-Fight/epicfight/tree/1.21.1): `AnimationManager`, `AttackAnimation`, `ComboAttackAnimation`, `Moveset`, `WeaponCapability`, `AnimatorCommand`
- The April 2025 version of this repository (commit `11f7412`): the original clips and registry
