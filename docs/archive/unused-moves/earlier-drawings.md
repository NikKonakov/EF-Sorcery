# Earlier drawings of moves that are still there

Everybody. **Each was replaced by a better one.** [All unused moves](README.md)

## What it is

No moves of their own, only older pictures of moves the game still has. The clips are in the repo's history, under `biped/skill/` where the table says nothing else.

| Move | Clip | Last in | Why another one |
|---|---|---|---|
| Brawler, Final Blow | `compact_b_final_blow` | `397f0cb` | The author wanted the energy to gather in the right fist first |
| | `compact_b_final_blow_long` | `734f2e8` | "Plastic and lifeless" |
| Brawler, slide | `compact_b_slide` | `1c1815f` | No wind-up |
| | `compact_b_slide_long` | `1b1ba31` | Too short |
| | `compact_b_slide_far`, `compact_b_slide_kick_follow` | `ebb878f` | Strange start, too short, no weight in the kick |
| | `compact_b_slide_glide`, `compact_b_slide_glide_roll` | `a738a53` | Slid too long and too slowly |
| Base, Guard Crash | `divergent_fist_b_guard_crash`, `divergent_fist_b_guard_crash_miss` | `4678149` | A ram and a punch; it should be one collision |
| | `divergent_fist_b_guard_ram` | `1c1815f` | No wind-up |
| | `divergent_fist_b_guard_ram_long` | `629b5ff` | He stood in the wind-up |
| | `divergent_fist_b_guard_ram_far`, `divergent_fist_b_guard_ram_miss` | `b001055` | Shuffled his feet, then burst forward |
| Base, Return Blow | `divergent_fist_b_return_blow` | `96fb71e` | Block and one straight; the author wanted three blows |
| Powerhouse, dropkick | `planted_b_dropkick`, `planted_b_dropkick_follow`, `planted_b_dropkick_long` | `1b1ba31` | The body did not follow, then too short |
| | `planted_b_dropkick_far` | `bf648c0` | Shuffled his feet |
| | `planted_b_dropkick_leap`, `planted_b_dropkick_leap_miss` | `f16eefc` | His head stood still |
| Powerhouse, elbow drop | `planted_b_elbow_drop` | `85ecb69` | Drawn again, heavier |
| | `planted_b_elbow_drop_heavy`, `planted_b_elbow_drop_heavy_miss` | `1eb2b92` | A small hop up; now he jumps on the enemy |
| Hit out of a sprint | `combat/divergent_fist_b_dash`, Base | `2e9e50f` | The body did not follow |
| | `combat/divergent_fist_b_dash_follow`, `combat/compact_b_dash`, `combat/chase_b_dash` | `b9f5524` | Too fast, too short, no wind-up |
| | `combat/planted_b_dash`, Powerhouse | `bf648c0` | Too short |
| Powerhouse, his ram | `combat/planted_b_dash_charge`, `combat/planted_b_dash_charge_miss` | `36fe27e` | Two small steps before the blow; half a roll |
| Powerhouse, his series | `combat/planted_b_auto_1`, `_2`, `_3_follow`, `_4` | `36fe27e` | The fist braked in front of the enemy: no impact |
| Base, hits 3 and 4 | `combat/divergent_fist_b_auto_3`, `combat/divergent_fist_b_auto_4` | `2e9e50f` | The body did not follow; see [the first series](base-first-series.md) |
| Powerhouse, hit 3 | `combat/planted_b_auto_3` | `1b1ba31` | The body did not follow |
| Trickster, stomp | `chase_b_ground_stomp` | `6f46f53` | Began on the floor, out of the crouch with the jump key held for a second; nobody finds that. Three blocks up. Now it begins in the air |
| Block | `cross_guard_temp`, `cross_guard_temp_hit` | `3d0c348` | A stand-in until every style had a guard of its own |

Clips that kept their name when they were drawn again are not listed. The history of the file has them.

## Why they are worth knowing

Most went for one of four reasons, and a new drawing can be checked against them:

- The body does not follow the blow.
- He shuffles his feet and then bursts forward.
- He covers too little ground.
- The head stands still.

## How to bring one back

`git show <commit>:src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/<clip>.json`. The times in `SorcerySpecials` and `SorceryStyleHits` belong to the drawing, so take them from the same commit.
