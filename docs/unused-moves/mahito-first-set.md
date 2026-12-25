# Mahito's first set, the touches

Mahito. **Set aside on December 23, 2026, for his cursed technique.** [All unused moves](README.md)

## What it is

He bends round the enemy, touches him once with a long open hand and is gone. Six ordinary hits are here; three more moves were drawn and never came into the repo.

| Clip | What he does | Hits after |
|---|---|---:|
| [loose_b_auto_1](../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/combat/loose_b_auto_1.json) | Left hand | 0.23 s |
| [loose_b_auto_2](../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/combat/loose_b_auto_2.json) | Right hand | 0.30 s |
| [loose_b_auto_3](../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/combat/loose_b_auto_3.json) | Right foot | 0.13 s |
| [loose_b_auto_4](../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/combat/loose_b_auto_4.json) | Right hand, the last one | 0.39 s |
| [loose_b_dash](../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/combat/loose_b_dash.json) | Out of a sprint: leans to one side, slips past on the other | 0.23 s |
| [loose_b_airslash](../../src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/combat/loose_b_airslash.json) | In the air: goes limp, and the heel comes over the top | 0.25 s |

[Picture](../animations/styles_b_hits.png). His stance and his walk of today are still from this set.

**Never in the repo**, clips in the project's files, `animations-claude-mahito/`:

- **Fake-out:** begins like the first hit, the hand drops, and the other one comes up under the chin.
- **Bait and Rush, standing:** hops back, hangs his arms, then shoots through low, about 6 blocks.
- **Rush, running:** the same without the hop.

## What it was

- His ordinary hits in the build of December 23 (`26605fc`), until the chase took their place the same day (`1b9f94d`).
- Code: the last lines of `SorceryStyleHits.build`. To watch one: `/epicfight animator play @s epicfight_sorcery:biped/combat/loose_b_auto_1`.

## Why it was made

He was meant to keep his distance, strike from below and never stand where the enemy looks.

## Why it was put aside

The author, December 23: "He does not attack. He is just like a spider: he only takes and touches." And: it fits his technique, "because he does not have to attack".

## How to bring it back

For the cursed technique, where a touch is enough. As ordinary hits: put the six into the row `FOLDING` of `SorceryStyleHits.build`. Five of them have a second drawing in the project's files in which the body follows the blow.
