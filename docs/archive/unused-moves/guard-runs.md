# Runs with the hands ready

Everybody. **Taken out on December 26, 2026.** [All unused moves](README.md)

## What it is

Four runs for the battle mode in which he stays ready to fight while he runs. Low on bent legs, the eyes on the enemy.

| Style | Clip | How he runs |
|---|---|---|
| Base | `divergent_fist_b_run_guard` | Even, the left forearm ahead like a shield, the right hand at the ribs |
| Brawler | `compact_b_run_guard` | The lowest, both fists at the face, short hard pushes |
| Powerhouse | `planted_b_run_guard` | The left shoulder first, the cocked right fist behind, a long, heavy step |
| Trickster | `loose_b_run_guard` | Skims over the floor, the arms trail behind, the trunk sways |

## What it was

- Asked for by the author on December 26: the runs were too high for people in a fight. In the build for a few hours of that day, under the names of the clips without `_guard`.
- Commit `df1a31a6` brought them, `1d016185` is the last one with them.
- After playing the author wanted it the other way round: the run is a serious, fast movement, and whoever wants to come closer with care walks. Since then the walk alone has the hands ready.

## How it comes back

1. Move the clips from [clips/living](clips/living) to `biped/living/` over the present runs, without the `_guard` in the name.
2. Take the footfalls of the four runs in `combat/stance/Footfalls` from `1d016185`; `FootfallsTest` says whether they fit.
3. The hits and specials out of a run begin with the arms of the present sprint. For these runs their first 0.2 seconds need the arms of the guard; for Brawler `df1a31a6` has them.

## Why they are worth knowing

They could become a slow, guarded run of their own, for example while the block key is held.
