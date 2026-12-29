# Moves that are not in use

As of: December 29, 2026.

**Eighteen moves and sets were drawn, or even played, and are not in the game now. Nothing is lost: each one has a page that says what it was, why it went and how it comes back.** The author asked for this folder on December 25: "Put all the moves we do not use into a folder of their own with documentation. Say what it is, what it was, and what its point was."

1. [Hidden in the build](#hidden-in-the-build): one line brings them back
2. [Taken out of the game](#taken-out-of-the-game): the clip is here, in `clips/`
3. [Only in the history](#only-in-the-history): out of the repo, the commit has them
4. [Never in the repo](#never-in-the-repo): drawn, or only an idea
5. [Rules](#rules): how a move gets in here
6. Related: [animations](../../content/animations.md), [steps](../../plan/steps.md)

## Hidden in the build

| Move | Whose | Why it went |
|---|---|---|
| [Low Sweep](low-sweep.md) | Trickster | Too many specials; the Spinning Top goes round already |
| [Slow Leap from standing](slow-leap.md) | Trickster | The Spinning Top took its key. Out of a run it stays |
| [Guard Crash](guard-crash.md) | Base | The author's flying kick took its key |
| [Cartwheel Kick](brawler-cartwheel.md) | Brawler | The author did not like it as it was. The Liver Blow took its key |
| [Redirect](redirect.md), a skill of cursed energy | everybody | Very like Pierce, and hard to do in a fight. The author keeps it as an idea |

## Taken out of the game

**42 clips, in [clips](clips) under the folders they had in the game;** the four `compact_b_wheel` ones beside them are a newer drawing of the [Cartwheel Kick](brawler-cartwheel.md) and never were in it. Commit `33da0bc` is the last one with them and their code in the mod; for Round Them it is `3c5b2b3`, for the runs with the hands ready `1d016185`, for the endings of the runs `4c82a1d8`.

| Move | Whose | Why it went |
|---|---|---|
| [First set, the touches](trickster-first-set.md) | Trickster | He only touches, he does not attack. Kept for his cursed technique |
| [Round Them](round-them.md) | Trickster | It looked strange, and a shield stopped it. The Kick from Behind took its key |
| [First series](base-first-series.md) | Base | The author wanted another one: two straights, a swing, a kick |
| [Moves of April 2025](april-2025-set.md) | everybody | Every style got hits of its own |
| [Runs with the hands ready](guard-runs.md) | everybody | The run is a plain sprint now; only the walk is for the fight |
| [Endings of the runs](run-endings-before.md), and the Brawler's dodge aside | everybody | He seemed to hop; the dodge went forward too. The newer drawings stay |
| [Three study clips](study-clips.md) | Brawler, Powerhouse, Trickster | They stood in until the real hits came |

## Only in the history

| Move | Whose | Why it went |
|---|---|---|
| [Grab, Lift and Slam](powerhouse-grab.md), with the suplex before it | Powerhouse | It did not take hold of the enemy; no grabs in this version |
| [Earlier drawings](earlier-drawings.md) of moves that are still there | everybody | A better drawing took their place |

## Never in the repo

| Move | Whose | Why it went |
|---|---|---|
| [Three Kicks](brawler-three-kicks.md) | Brawler | He hung in the air for a second. The slide took its place |
| [Flying Knee](brawler-flying-knee.md) | Brawler | The Air Kick took its place; rather the beginning of a series |
| [Ground Launch](base-ground-launch.md) | Base | He glided instead of leaping. Guard Crash took its place, and the flying kick after that |
| [Over the Head](over-the-head.md) | Trickster | Did the same as Round Them. Kept for his cursed technique |

## Rules

- **Not in here:** moves that only wait for their turn. What is being built stands in [steps.md](../../plan/steps.md).
- **To put a move aside:** one line in `combat/special/PutAside` and a page here.
- **To bring one back:** the last part of its page.
- **Why the clips lie here:** Epic Fight reads every file under `animmodels/animations/` and writes an error for each clip that no code registers (`AnimationManager.readResourcepackAnimation`). In this folder they are not in the built mod.
- **To put a clip back,** or only to watch it:
  1. Move the file from `clips/` to `src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/`, into the folder of the same name.
  2. Take its line of code from `33da0bc`; the page says which class. A line at the end of the class moves no other id.
  3. Watch it with `/epicfight animator play @s epicfight_sorcery:biped/<folder>/<name>`.
  4. An attack also needs a damage number, or the test `everyAttackClipHasADamageNumber` fails.
