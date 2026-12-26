# Moves that are not in use

As of: December 26, 2026.

**Seventeen moves and sets were drawn, or even played, and are not in the game now. Nothing is lost: each one has a page that says what it was, why it went and how it comes back.** The author asked for this folder on December 25: "Put all the moves we do not use into a folder of their own with documentation. Say what it is, what it was, and what its point was."

1. [Hidden in the build](#hidden-in-the-build): one line brings them back
2. [Taken out of the game](#taken-out-of-the-game): the clip is here, in `clips/`
3. [Only in the history](#only-in-the-history): out of the repo, the commit has them
4. [Never in the repo](#never-in-the-repo): drawn, or only an idea
5. [Rules](#rules): how a move gets in here
6. Related: [animations](../animations.md), [roadmap](../roadmap-v0.1.md)

## Hidden in the build

| Move | Whose | Why it went |
|---|---|---|
| [Low Sweep](low-sweep.md) | Mahito | Too many specials; the Spinning Top goes round already |
| [Slow Leap from standing](slow-leap.md) | Mahito | The Spinning Top took its key. Out of a run it stays |
| [Guard Crash](guard-crash.md) | Base | The author's flying kick took its key |
| [Cartwheel Kick](itadori-cartwheel.md) | Itadori | The author did not like it as it was. The Liver Blow took its key |
| [Onto the Head](todo-stomp.md), before the elbow drop | Todo | The author's lariat took the key out of a jump. The elbow stays for a long fall |

## Taken out of the game

**31 clips, in [clips](clips) under the folders they had in the game;** the four `compact_b_wheel` ones beside them are a newer drawing of the [Cartwheel Kick](itadori-cartwheel.md) and never were in it. Commit `33da0bc` is the last one with them and their code in the mod; for Round Them it is `3c5b2b3`, for the runs with the hands ready `1d016185`.

| Move | Whose | Why it went |
|---|---|---|
| [First set, the touches](mahito-first-set.md) | Mahito | He only touches, he does not attack. Kept for his cursed technique |
| [Round Them](round-them.md) | Mahito | It looked strange, and a shield stopped it. The Kick from Behind took its key |
| [First series](base-first-series.md) | Base | The author wanted another one: two straights, a swing, a kick |
| [Moves of April 2025](april-2025-set.md) | everybody | Every style got hits of its own |
| [Runs with the hands ready](guard-runs.md) | everybody | The run is a plain sprint now; only the walk is for the fight |
| [Three study clips](study-clips.md) | Itadori, Todo, Mahito | They stood in until the real hits came |

## Only in the history

| Move | Whose | Why it went |
|---|---|---|
| [Grab, Lift and Slam](todo-grab.md), with the suplex before it | Todo | It did not take hold of the enemy; no grabs in this version |
| [Earlier drawings](earlier-drawings.md) of moves that are still there | everybody | A better drawing took their place |

## Never in the repo

| Move | Whose | Why it went |
|---|---|---|
| [Three Kicks](itadori-three-kicks.md) | Itadori | He hung in the air for a second. The slide took its place |
| [Flying Knee](itadori-flying-knee.md) | Itadori | The Air Kick took its place; rather the beginning of a series |
| [Ground Launch](base-ground-launch.md) | Base | He glided instead of leaping. Guard Crash took its place, and the flying kick after that |
| [Over the Head](over-the-head.md) | Mahito | Did the same as Round Them. Kept for his cursed technique |

## Rules

- **Not in here:** moves that only wait for their turn. The strengthened specials and Todo's wave out of the floor come with the next pull request.
- **To put a move aside:** one line in `special/PutAside` and a page here.
- **To bring one back:** the last part of its page.
- **Why the clips lie here:** Epic Fight reads every file under `animmodels/animations/` and writes an error for each clip that no code registers (`AnimationManager.readResourcepackAnimation`). In this folder they are not in the built mod.
- **To put a clip back,** or only to watch it:
  1. Move the file from `clips/` to `src/main/resources/assets/epicfight_sorcery/animmodels/animations/biped/`, into the folder of the same name.
  2. Take its line of code from `33da0bc`; the page says which class. A line at the end of the class moves no other id.
  3. Watch it with `/epicfight animator play @s epicfight_sorcery:biped/<folder>/<name>`.
  4. An attack also needs a damage number, or the test `everyAttackClipHasADamageNumber` fails.
