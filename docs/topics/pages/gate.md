# Checks, code order and the joined build

As of: December 29, 2026.

1. [Start here](#1-start-here): state and next steps
2. [What was done](#2-what-was-done): checks, repairs, order
3. [How it was checked](#3-how-it-was-checked): the five checks
4. [The eleven newest commits](#4-the-eleven-newest-commits): in PR 115, not yet played
5. [PR 115 has moved](#5-pr-115-has-moved): the nine new commits, checked
6. [Only planned](#6-only-planned): quality and next PR
7. [Where the files are](#7-where-the-files-are): reports, lists, tools
8. [Open](#8-open): what waits

## 1. Start here

**PR 115 was read in full up to 57f99f33 and no fault was found. Eleven small commits came on top of it, each read by itself.**

- [ ] The four checks on GitHub are green with the eleven commits, and the pictures are looked at (default next step)
- [ ] The author plays, and says whether to merge

## 2. What was done

| Work | State | Where |
|---|---|---|
| Every pull request read before the author looks at it (from Dec 24) | #36 and #114 are in `main` | reports, one per PR (`ef-sorcery/reviews/gate/README.md`) |
| Quality round after #36: special moves described once, settings divided by subject | in `main` (#114) | `ef-sorcery/reviews/gate/quality-round.md` |
| All parts of PR 115 joined, each push read and checked | in PR 115 | `ef-sorcery/reviews/gate/play-list.md` |
| Whole check of rules, interface, code and 379 animations | done on ee40dd22, repairs in PR 115 | `ef-sorcery/reviews/gate/whole-check/` |
| One place decides what a press of the special key gives | in PR 115 | `ef-sorcery/reviews/gate/whole-check/order-plan.md` |
| Tests that search for holes: Focus at every moment of every special, long random fights | in PR 115 | `ef-sorcery/reviews/gate/whole-check/verdict-ee40dd22.md` |
| A real game window that plays by itself on GitHub and takes pictures | in PR 115 | `ef-sorcery/reviews/gate/client-check/` |
| Epic Fight's skills against ours | read, repair in PR 115 (row 431) | `ef-sorcery/reviews/gate/whole-check/epic-fight-skills.md` |

## 3. How it was checked

**Five questions for each change: is it green, does it work, does it fit the rest, are there plain bugs, is it built to be used again.**

- GitHub builds the mod, runs the tests in a real server (757 at 57f99f33) and plays in a real window (349 pictures).
- The gate reads the code and the pictures. It has no game of its own.
- Not covered by any of it: sounds, two players, a slow connection, how it feels.

## 4. The eleven newest commits

**Eleven commits on top of 57f99f33, in PR 115 and not yet played.**

| # | Commit | From | Decision row | What changes for a player |
|---|---|---|---|---|
| 1 | The ring closes in time in a leap | films | none | The ring no longer promises energy too late |
| 2 | Nobody breaks free in the middle of a Black Flash | Black Flash | 432 (written by commit 10) | The key costs nothing while the picture stands |
| 3 | The moves of the Zone are called Zone specials | moveset | **428** | Words only |
| 4 | The last view comes back | camera | **429** | Third person stays after a restart (development run) |
| 5 | A near camera stays near | camera | **430** | The place "Close" stays after a restart |
| 6 | Five more of Epic Fight's skills are closed | gate | **431** | Demolition Leap, Phantom Ascent, Revelation, Meteor Slam, Hyper Vitality are gone for a Sorcerer |
| 7 | The map of the code has its own page | gate | none | Nothing |
| 8 | README | plan, gate | 438 (written by commit 11) | Nothing |
| 9 | LICENSE | gate | none | Nothing |
| 10 | The decision row for commit 2 | gate | **432** | Nothing |
| 11 | The plan knows the decisions of December 28 | plan | **433 to 438** | Nothing |

- The map of the code is `docs/agents/code-map.md`, because all pages for agents are in that folder. The check "layout" reads it there, so the README holds only the description of the project

## 5. PR 115 has moved

**A second agent made nine commits after ee40dd22. All were read, and none turns round a decision of the author.**

| Commit | What it is | Read |
|---|---|---|
| 71fdd0f9, d29ade98, 16000ff7 | Documents sorted, server tests in a folder of their own, packages in seven sections | A pure move: 1,154 of 1,159 Java files are the same without comments, imports and paths, the other five differ in paths. All 410 decision rows are there, with the same words |
| 531dd9ef | Four energy skills: Borrowed Time, Cursed Run, Rebound, Ricochet | Right, each with a test. Rebound: an arrow, a trident or thorns no longer mark an enemy for the wall (row 425, an agent's default, open for the author) |
| 8675db32 | The way round an enemy is kept on the player and not in a list by his id | Right, with a test |
| a8a0ef40 | The long random fight fails less by chance | Right. The limit counts from the last blow that met him now, so the test no longer sees a chain of stuns by two enemies: that is row 426, open for the author |
| ab9193bf | Two new checks: no dates in comments, no lists by player | Only comments, and one line in the list of packets moved |
| 113ce73a | Nine numbers of a fight are settings | All keep their value. Fits his wish that numbers can be changed without new code |
| 57f99f33 | The four checks run on every push to this branch | Right; the line goes with the branch |

## 6. Only planned

- Quality PR after the merge, then the next PR in seven packages, the tree first: `ef-sorcery/reviews/gate/whole-check/structure-plan.md`
- Step 3 of the quality PR, "files move", is partly done now by the author's agent. The plan has to be fitted to it.

## 7. Where the files are

- Reports and verdicts: `ef-sorcery/reviews/gate/`
- What the author found while playing, and the repair for each: `ef-sorcery/reviews/gate/whole-check/finds-while-he-plays.md`
- Code review: `ef-sorcery/reviews/gate/whole-check/code-review.md`
- Checks for animation clips: `ef-sorcery/reviews/gate/clips/`
- Older patches `last-quarter.patch` and `repairs-0308.patch` in whole-check were steps on the way; their work went into PR 115 before ee40dd22.

## 8. Open

- For the author, no hurry: row 425 (do the energy skills count for the Rebound, or only fists and weapon?) and row 426 (protection against one stun after another?).
- Nobody has tried: sounds, two players, a slow connection.
