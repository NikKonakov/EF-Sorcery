# Guard Crash

Base. **Hidden since December 25, 2026.** [All unused moves](README.md)

## What it is

One charge out of the run behind crossed forearms: he pushes off, carries the enemy along and throws him.

| | |
|---|---|
| Key | The special, running |
| Damage | 4.8 punches |
| Way | 7.2 blocks after the push-off |
| The enemy | Goes along on the forearms, then flies 3.5 blocks |
| Block | Costs the blocker 1.5 times a punch, and he is pushed back |
| Its own block | The forearms stop blows from the front from 0.40 s on |
| Time | 1.05 s wind-up, 0.8 s attack, free 0.3 s after a hit and 0.9 s after a miss |
| A miss | He stumbles on over his feet and catches himself with two steps |

## What it was

- Asked for by the author on December 23, in the build since then. Drawn anew as one charge on December 25 (`e0fd6ec`).
- Last commit with it on the key: `9df59a2`.
- Clips: [divergent_fist_b_guard_ram_charge](../../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill/divergent_fist_b_guard_ram_charge.json), [divergent_fist_b_guard_ram_charge_miss](../../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/skill/divergent_fist_b_guard_ram_charge_miss.json).
- Code: `SpecialMove.GUARD_CRASH`, `SpecialHit.CRASH_RAM`, `SpecialPhases.GUARD_CRASH`, `combat/special/Ramming`. Roadmap questions 120 and 205.

## Why it was made

The plain style was to be the defensive one: a way through a crowd that also stops blows from the front.

## Why it was put aside

The author described a flying kick for the same key and took its drawing on December 25.

## How to bring it back

Take its line out of `combat/special/PutAside` and give it a key: `SpecialRules.pick`, or an opening on its card in `combat/special/SpecialCard`. The next pull request may do that. The tests `SpecialRulesTest` and `PutAsideTest` name it and have to follow.
