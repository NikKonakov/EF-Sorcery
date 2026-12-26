# Onto the Head, before the elbow

Todo. **Hidden since December 26, 2026.** The elbow drop itself stays, for a long fall. [All unused moves](README.md)

## What it is

Out of a jump he lands on the enemy's head, sits there as low as he can with the arms up, throws himself high into the air, turns over once and comes down on him with the elbow. The enemy hangs under him, limp, until the elbow lands.

| | |
|---|---|
| Key | The special in the air, after less than 4 blocks of fall, with an enemy near |
| Damage | The feet 1.3 punches, then the elbow 2.0 and more from high up |
| Reach | 3 blocks, up to 60 degrees to each side |
| Whom | Bodies of a human's size and shape that can be stunned; a player only staggers |
| Way | 5.5 blocks up from the head, less under a low ceiling |
| Time | About three seconds from the key to the elbow |
| Nobody near | The elbow drop at once, turned to whoever is there |

## What it was

- In the build from December 25 (`000f71d`) to December 26.
- Clips, all in the game still: `planted_b_air_stomp`, `planted_b_air_stomp_target` (what the enemy plays), and the short and the turned beginning of `planted_b_air_drop`.
- Code, all there still: `special/AirDrop` and `special/AirDropRules`, the blow `SpecialHit.ELBOW_STOMP`. `AirDropGameTests` go on playing it. Roadmap question 198.

## Why it was made

The author, December 25: his special in the air should not hop up. He lands on the enemy, looks at him, and the enemy freezes; then he falls on him from high up. When he had seen it: "Todo's jump, yes, I like it."

## Why it was put aside

The author, December 26, of three drawings for the special out of a jump: "The lariat, I like variant A." It is over in a second, and it takes everybody in front of him where this one is for one enemy alone (roadmap question 278).

## How to bring it back

1. Take its line out of `special/PutAside`.
2. In `SpecialRules.pick` give the Powerhouse `ELBOW_DROP` for `AIR` in place of `AIR_LARIAT`, or a key of its own.
3. Put its height back into the config (`special.elbowRiseBlocks`, now `AirDrop.RISES`).
