# Slow Leap from standing

Trickster. **Without a key since December 25, 2026.** [All unused moves](README.md)

## What it is

A wind-up the enemy can see, then a long leap with one turn and a kick in the chest. It opened a chase with no hit before it.

| | |
|---|---|
| Key | The special, standing |
| Damage | 3.0 punches |
| Reach | About 4 blocks |
| The enemy | Staggers and is pushed 2 blocks; Leap Up could follow |
| Block | Stopped, as a punch |
| Time | 0.8 s wind-up, 0.2 s flight, free 0.3 s after a hit and 0.9 s after a miss |

## What it was

- In the build since December 23 (`1b9f94d`), last in `ecb49b5`.
- Clip: [chase_b_forward_start](../../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill/chase_b_forward_start.json).
- **The same leap out of a run is still in the game**, with a clip of its own (`chase_b_forward_far`). So `SpecialMove.CHASE_START` and its damage stay.
- Code: `SorcerySpecials.CHASE_START`, `SpecialPhases.CHASE_START`. Roadmap question 196.

## Why it was made

Standing still he needed a way to an enemy who is not close, and his other leaps come only after a hit.

## Why it was put aside

The author picked the Spinning Top for the same key. **What was lost with it:** from standing nothing of his reaches a far enemy any more.

## How to bring it back

In `SpecialRules.pick`, Folding, standing: `CHASE_START` in place of `CHASE_TOP`, or as a second choice, for example when nobody is within 3 blocks. Take the line of its phases out of `combat/special/PutAside`.
