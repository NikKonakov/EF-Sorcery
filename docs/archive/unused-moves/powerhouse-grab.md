# Powerhouse's Grab, Lift and Slam

Powerhouse. **Taken out on December 24, 2026.** [All unused moves](README.md)

## What it is

He takes the enemy, lifts him over his head and slams him into the floor in front of him. The floor sends out a shock wave.

| | |
|---|---|
| Key | The special, standing |
| Damage | 3.0 punches, everybody within 3 blocks 1.0 |
| Reach | 1.9 blocks, in front of him |
| Whom | Grown mobs of a human's size and shape: zombies, skeletons, illagers, witches. Never a player |
| Anybody else, or nobody | **Smash:** both fists on the floor, 2.5 punches |
| Time | The hands close after 0.28 s, the enemy hits the floor 0.66 s later |

**The suplex before it** threw the enemy backwards over Powerhouse's own body. It was never in the repo; the clips are in the project's files, `animations-claude/first-version-todo-specials-2026-12-23/`.

## What it was

- In the build from December 23 (`5af5869`) to December 24, last in `85ecb69`.
- Clips there: `planted_b_grab`, `planted_b_lift_slam`, `planted_b_lift_slam_target` (what the enemy plays), `planted_b_smash`, all in `biped/skill/`.
- Code there: `special/Lifting.java` and the tag `liftable`. Roadmap questions 121 and 148.

## Why it was made

- Powerhouse had to feel like the strongest man in the room.
- Of the suplex the eye kept mostly that he lay on his back for two seconds, and the others went on hitting him. The slam leaves him standing and pushes the others off.

## Why it was put aside

The author, December 24: in the game it did not take hold of the enemy, and "let us not have grabs in this iteration". Ground Blow took its place; its joined fists come from the smash.

## How to bring it back

First find out why the enemy was not taken. Then take the four clips and `Lifting.java` out of `85ecb69`. A lot has changed since: the enemy is held by `combat/rules/HoldStun` now, and Powerhouse's jump in the air (`combat/special/AirDrop`) shows how a clip for the enemy is played and ended.
