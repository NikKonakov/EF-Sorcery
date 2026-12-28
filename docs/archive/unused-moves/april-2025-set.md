# The moves of April 2025

Everybody. **Out of the fight since December 23, 2026.** [All unused moves](README.md)

## What it is

The author's own first drawings, from before the mod began anew.

| Clip | What he does | Was |
|---|---|---|
| [divergent_fist_auto_1](clips/combat/divergent_fist_auto_1.json), [picture](../../content/animations/divergent_fist_auto_1.png) | Left jab | Hit 1 |
| [divergent_fist_auto_2](clips/combat/divergent_fist_auto_2.json), [picture](../../content/animations/divergent_fist_auto_2.png) | Right straight | Hit 2 |
| [divergent_fist_auto_3](clips/combat/divergent_fist_auto_3.json), [picture](../../content/animations/divergent_fist_auto_3.png) | Left finisher | Hit 3 |
| [divergent_fist_dash](clips/combat/divergent_fist_dash.json), [picture](../../content/animations/divergent_fist_dash.png) | Punch out of a sprint, about 6 blocks | Sprint hit |
| [divergent_fist_strong_strike](clips/combat/divergent_fist_strong_strike.json), [picture](../../content/animations/divergent_fist_strong_strike.png) | Crouched right punch | Never used here |
| [divergent_fist_heavy_punch_skill](clips/skill/divergent_fist_heavy_punch_skill.json), [picture](../../content/animations/divergent_fist_heavy_punch_skill.png) | Step in, pull back, right haymaker | Never used here |
| [divergent_fist_triple_kick_skill](clips/skill/divergent_fist_triple_kick_skill.json), [picture](../../content/animations/divergent_fist_triple_kick_skill.png) | Leap with three kicks | Never used here |
| [divergent_fist_triple_kick](clips/combat/divergent_fist_triple_kick.json), [picture](../../content/animations/divergent_fist_triple_kick.png) | First sketch of that kick | Never used here |
| [divergent_fist_idle](clips/living/divergent_fist_idle.json), [picture](../../content/animations/divergent_fist_idle.png) | Stance | Stance |
| [divergent_fist_run](clips/living/divergent_fist_run.json), [picture](../../content/animations/divergent_fist_run.png) | Run | Run |

## What it was

- Drawn for the first version of the mod (`a62d8f1`), cleaned and brought in again on December 14, 2026 (`2533acb`).
- Until December 23 all four styles fought with them, last in `1831e2c`.
- They could be watched by command until December 25. The run has a second file, [its layers](clips/living/data/divergent_fist_run.json).
- Code: `registry/SorceryAnimations` in `33da0bc`, the first ten.

## Why it was made

Divergent Fist needed a moveset before anything else could be tried.

## Why it was put aside

The author, December 21: the run "looks as unnatural and odd as it can", and in the hits "the character does not hit". Every style got drawings of its own.

**What lived on:** the arm far behind the body and the crouched landing went into Brawler's first moves of December 23.

## What was fixed in the files

The poses are the author's and were not changed. Four technical problems were fixed when the clips came back in December 2026.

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

## Ideas for redrawing them

Written down when the clips were still in use; none was done.

| Idea | Clip | Why |
|---|---|---|
| Add a small forward step on Root | Auto 1, 2, 3 | The three hits have no body travel, so the combo does not close distance on its own |
| Add a short return pose after the hit | Auto 3, strong strike | Both end frozen at full reach |
| Trim the stand-up | Triple kick | The clip runs to 4.0 s, but the action is over by about 1.8 s |

## How to bring it back

As they are they fit nowhere: the stance is another one, and the long clips stand still at their end. Use them as sketches. [How a clip goes back](README.md#rules).
