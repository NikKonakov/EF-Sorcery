# Cartwheel Kick

Brawler. **Hidden since December 26, 2026, and it is to come back.** [All unused moves](README.md)

## What it is

He slips aside, a hand goes to the floor, he wheels over it, and the outer leg comes over the enemy's shoulder and throws him to that side.

| | |
|---|---|
| Key | The special with "left" or "right", standing or after a hit of the series; after a hit also without a key, to the freer side |
| Damage | 4.0 punches |
| Way | 1.8 blocks to the side |
| The enemy | Flies about 3 blocks between ahead and that side. After a hit before the last he only staggers, and the series goes on |
| Block | Stops it; the blocker is shoved aside a little |
| Time | 0.45 s wind-up, 0.08 s attack, free 0.5 s after a hit and 1.05 s after a miss |
| No blow finds him | From 0.03 to 0.24 s, while he slips |
| A miss | The leg pulls him round, he slides on low with a hand on the floor |

## What it was

- Asked for by the author on December 25: he goes to the right or left, slips away and kicks "as if over a wheel". In the build from that day until December 26.
- Last commit with it on the key: `8d9cc44d`. The rule of the freer side (`SpecialPaths.wheelsToTheLeft`) is only there.
- Clips: [compact_b_side_right](../../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill/compact_b_side_right.json), [compact_b_side_left](../../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill/compact_b_side_left.json), each with a `_miss`, and the fall `kicked_over_right`, `kicked_over_left`.
- Code: `SpecialMove.CARTWHEEL_KICK`, `SpecialHit.CARTWHEEL_KICK`, `SpecialPhases.CARTWHEEL_KICK`, `StepInSpecials.cartwheel`. Roadmap questions 197, 209, 210 and 231.

## A newer drawing that was never in the game

On December 26 the author wanted it changed: he goes a little aside, strikes at once in an arc so that the enemy cannot reach him, turns sharply, hits him in the belly and goes on with the series. It was drawn, he took it, and it was coded, but the move was put aside before that was in a build. Its four clips are in [clips/skill](clips/skill): `compact_b_wheel_right`, `compact_b_wheel_left`, each with a `_miss`. A hand goes to the floor, the upper leg swings inward into the enemy, the foot takes him along, a quick turn, and the fist goes into his belly; the fist comes only after a foot that has hit.

## Why it was made

To change the side without giving up the pressure: out of the enemy's line and at him in one movement.

## Why it was put aside

The author, December 26: "The Cartwheel Kick mostly does not suit me. We will use it later." The Liver Blow has its key now.

## How to bring it back

1. Take its line out of `combat/special/PutAside`.
2. Give it a key: `SpecialRules.pick`, or an opening on its card in `combat/special/SpecialCard`; a line in `SpecialCooldown.MOVES` if it goes on with a series, and a name for that setting.
3. For the newer drawing: move its clips into the game's folder and register them in place of the old ones, with the foot from 0.30 s on and the fist after it.

The tests `CartwheelGameTests`, `SpecialRulesTest` and `PutAsideTest` name it and have to follow.
