# Base's first series

Base. **Replaced on December 25, 2026.** [All unused moves](README.md)

## What it is

Four punches. Every one ends in a small defence that loads the next one.

| Clip | What he does | Hits after |
|---|---|---:|
| [divergent_fist_b_auto_1](clips/combat/divergent_fist_b_auto_1.json) | Left straight, slips to the right | 0.17 s |
| [divergent_fist_b_auto_2](clips/combat/divergent_fist_b_auto_2.json) | Right straight into the body, rolls under to the left | 0.15 s |
| [divergent_fist_b_auto_3_follow](clips/combat/divergent_fist_b_auto_3_follow.json) | Left hook with a turn of the hips, guard shut | 0.14 s |
| [divergent_fist_b_auto_4_follow](clips/combat/divergent_fist_b_auto_4_follow.json) | A full step out of the guard, right straight | 0.20 s |

One punch each, one enemy each.

## What it was

- In the build from December 23 (`26605fc`) to December 25, last in `e803d36`. The third and fourth got a drawing in which the body follows the blow (`c7c3304`).
- Code: the end of `SorceryStyleHits.build` in `33da0bc`.

## Why it was made

Base was the careful one: Itadori only goes forward, he defends between two blows.

## Why it was put aside

The author, December 25, wanted "two straights, a wide swing, no sweep, and a kick that finishes".

## How to bring it back

[Put the clips back](README.md#rules), then the four into the row `DIVERGENT` of `SorceryStyleHits.build`, and take `SWING_EXTRA_TARGETS` off the third. The damage of the four in `DamageKey.startOf` was made for the new series.
