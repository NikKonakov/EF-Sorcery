# Moves that are not in use

As of: December 25, 2026.

**Twelve moves and sets were drawn, or even played, and are not in the game now. Nothing is lost: each one has a page that says what it was, why it went and how it comes back.** The author asked for this folder on December 25: "Put all the moves we do not use into a folder of their own with documentation. Say what it is, what it was, and what its point was."

1. [Hidden in the build](#hidden-in-the-build): one line brings them back
2. [Kept, by command only](#kept-by-command-only): the clip is here, no key gives it
3. [Only in the history](#only-in-the-history): out of the repo, the commit has them
4. [Never in the repo](#never-in-the-repo): drawn, or only an idea
5. [Rules](#rules): how a move gets in here
6. Related: [animations](../animations.md), [roadmap](../roadmap-v0.1.md)

## Hidden in the build

| Move | Whose | Why it went |
|---|---|---|
| [Low Sweep](low-sweep.md) | Mahito | Too many specials; the Spinning Top goes round already |
| [Slow Leap from standing](slow-leap.md) | Mahito | The Spinning Top took its key. Out of a run it stays |

## Kept, by command only

| Move | Whose | Why it went |
|---|---|---|
| [First set, the touches](mahito-first-set.md) | Mahito | He only touches, he does not attack. Kept for his cursed technique |
| [First series](base-first-series.md) | Base | The author wanted another one: two straights, a swing, a kick |
| [Moves of April 2025](april-2025-set.md) | everybody | Every style got hits of its own |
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
| [Ground Launch](base-ground-launch.md) | Base | He glided instead of leaping. Guard Crash took its place |
| [Over the Head](over-the-head.md) | Mahito | Does the same as Round Them. Kept for his cursed technique |

## Rules

- **Not in here:** moves that only wait for their turn. The strengthened specials and Todo's wave out of the floor come with the next pull request.
- **To put a move aside:** one line in `special/PutAside` and a page here.
- **To bring one back:** the last part of its page.
- **A clip that no code registers must not lie under `animmodels/animations/`.** Epic Fight reads every file there and writes an error for each one it does not know (`AnimationManager.readResourcepackAnimation`).
