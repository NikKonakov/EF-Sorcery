# Endings of the runs, and the Brawler's dodge aside, as they were

Four styles. **The author chose the newer drawing; these are the ones before it.** [All unused moves](README.md)

## What it is

Eleven clips, all in [clips/skill](clips/skill). Nine are the endings of the four specials out of a run, which the author called strange: "as if the character hops". Two are the Brawler's dodge aside, which went a little forward too.

| Clip | What is in it | Length |
|---|---|---|
| `divergent_fist_b_turn_kick_before` | Base, the kick; at its end the right arm stays stiff at his side | 2.28 s |
| `divergent_fist_b_turn_kick_miss_before` | Base, a miss: a high somersault with a turn, and he kneels. 4.6 blocks further | 1.55 s |
| `compact_b_slide_kick_kip_before` | Brawler, the slide; after the kick he hangs flat in the air for 0.2 s | 1.30 s |
| `compact_b_slide_rush_roll_before` | Brawler, a miss: a roll over the shoulder and a hop upright. 3.7 blocks | 1.53 s |
| `planted_b_dropkick_drive_before` | Powerhouse, the dropkick; from his back he springs up and dives over the shoulder | 3.02 s |
| `planted_b_dropkick_drive_miss_before` | Powerhouse, a miss: thrown over his heels into the same dive. 5.9 blocks further | 2.05 s |
| `planted_b_dropkick_chase_before` | Powerhouse, the follow-up; its first 0.26 s go on from that dive | 1.67 s |
| `chase_b_forward_far_before` | Trickster, the leap; the arm stays stiff and he springs up | 1.70 s |
| `chase_b_forward_far_miss_before` | Trickster, a miss: one step, upright after 0.6 s. 2.4 blocks further | 0.95 s |
| `compact_b_slip_l_ahead`, `compact_b_slip_r_ahead` | Brawler, dodge aside: 1.6 blocks to the side and 0.65 forward | 0.35 s |

## Why it went

- **Endings:** he looked as if he hopped, and a miss cost nothing. Now he catches himself low, stands up once, and a miss leaves him open half a second longer (question 401).
- **Dodge aside:** the author wants a dash to the side "and not always a little forward" (question 376).
- They stayed for a while behind the switches "Run endings" and "Side dodges" on F7. All switches between an old and a new rule are gone (question 465). Of these drawings the author said: "let us make your version, and leave mine too and archive it for the future".

## How to bring one back

The [rules](README.md#rules) say how a clip gets back into the game. The code with both drawings beside each other is in commit `4c82a1d8`: `combat/special/RunEndings`, `registry/SpecialClips.asBefore`, `registry/SorceryDefense.asideAndAhead`.
