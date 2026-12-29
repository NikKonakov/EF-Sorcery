# Plan, design and README: all the work

As of: December 29, 2026. PR 115 read at `57f99f3` and the eleven commits after it.

1. [Start here](#1-start-here): what is where, in short
2. [What was done](#2-what-was-done): seven pieces
3. [How it was made](#3-how-it-was-made): the way of work
4. [In PR 115 or not](#4-in-pr-115-or-not): what is in, and through which commit
5. [Where PR 115 says something else](#5-where-pr-115-says-something-else): seven differences and their patch
6. [Open](#6-open): what waits, and for whom
7. [Where the files are](#7-where-the-files-are)

Read these two: [Game Design, version 3](game-design-v3.md) · [the plan after PR 115](plan.md)

## 1. Start here

**The README, the license, the code map and the changes in `docs/plan/` are in PR 115. The design and the plan are in English and come with this folder.**

- **Weak:** nobody has played PR 115 with the last repairs yet
- [ ] Next: the author reads [the plan](plan.md), sections 2, 3 and 15 (about 5 minutes)

## 2. What was done

**First a comparison, then the documents that follow from it.**

| Piece | What it is | State |
| --- | --- | --- |
| Comparison | The first plan (December 13 to 17) against the mod: of 43 steps 18 as planned, 16 built differently, 8 not built, 1 half | Finished, with a picture |
| Design of the game | 26 sections: every move of the four styles, energy, Black Flash, Zone, growth, interface | English version ready |
| The plan | 16 sections: order of work, the decisions of December 28 as plain rules with their weak sides | English version ready |
| README | Only the description of the project; the packages stand in `docs/agents/code-map.md` | In PR 115 |
| Documents in `docs/plan/` | Six new rows of decisions (433 to 438), roadmap, steps, open questions | In PR 115 |
| License | A document of its own, "All Rights Reserved" for now. Written by the gate | In PR 115 |
| Working drafts of design and plan | The longer versions with the source of every decision | Stay outside the repository |

## 3. How it was made

**Read, compared, written down. Nothing was built or played for it.**

- Two agents read all 43 steps and all 410 decisions of the old roadmap against the code at `ee40dd22`
- The gate read the working drafts of README, design and plan against the code; its corrections are in
- The English versions were made from those drafts. The gate has read them too
- The later commits of PR 115 were compared by their messages, new settings and new decision rows, not line by line

## 4. In PR 115 or not

**In, through the last commits after `57f99f3`. The files in `ef-sorcery/all-work/patches/plan/` are earlier forms and must not be applied again.**

| File in `ef-sorcery/all-work/patches/plan/` | What it is | What went in |
| --- | --- | --- |
| `1-README-fitted-to-57f99f3.patch` | The README as the author took it, with a short layout under it | The README without the layout, with the code map beside it |
| `README.md.txt` | The same README as a file. The ending `.txt` keeps the link check quiet | The same, without the layout |
| `2-plan-documents-know-december-28.patch` | The changes in `docs/plan/`, there with the row numbers 428 to 433 | The same with the numbers 433 to 438 |
| `0008-The-license-has-a-document-of-its-own-All-Rights-Res.patch`, `LICENSE` | The license document | The same |

## 5. Where PR 115 says something else

**The documents were sorted well, but without the decisions of December 28. The new README and six rows settle all seven.**

| # | PR 115 at `57f99f3` | What holds | Settled by |
| --- | --- | --- | --- |
| 1 | `README.md` keeps the roadmap, "Planned for v0.1" and a license section | Only the description of the project | New README, row 438 |
| 2 | `docs/plan/roadmap.md`: after PR 115 comes M8, the release | Quality round, then the pull request that begins with the tree, then mobs, body and balance, then the release | Row 433, roadmap |
| 3 | `docs/plan/open-questions.md`: is CE Rush still wanted? | Yes, as the strengthened attack out of a run against one enemy, in the next pull request | Row 434, the question goes |
| 4 | Row 95 and the roadmap: Control, Mastery and Maximum stay in the code for later | Their unused settings and the Spark value are deleted in the quality round | Row 435 |
| 5 | Row 408: after an extender the series begins again with hit 1 | It goes on with hit 3, one number for each extender. Next pull request | Row 436 |
| 6 | Row 403: two pushes off the air in one jump, from the start | Stage 2 only up, stage 3 the angle by look, stage 4 two small jumps. Next pull request | Row 437 |
| 7 | The roadmap names Game Design v2 and M0 to M8 as the plan | Both are history | Row 433, roadmap |

Two questions of `docs/plan/open-questions.md` are answered too, but still stand there, because they are not among the seven: styles with weapons wait until after the release, and the F7 screen is fitted to the look of the book.

## 6. Open

**Four questions wait for the author, and none of them stops PR 115.**

| What | For whom |
| --- | --- |
| How the Focus drains (three shapes, best tried in the game) | The author |
| Where effects are missing (about ten places, with pictures) | The author |
| Rest of the first plan: weapon Black Flash, stat circle, a profile for fights between players, Lodestone, the learning notes | The author |
| Should several strong enemies be able to stun a player again and again? Today they can (row 426, new from the branch) | The author |
| Was code of Epic Fight copied anywhere? Never checked | Gate, before the release |

## 7. Where the files are

**The working drafts stay where they were and are not for the public repository: they quote chat messages and are partly in Russian.**

| What | Path in the project files |
| --- | --- |
| Working draft of the plan | `ef-sorcery/plan-corrected-draft.md` |
| Working draft of the design | `ef-sorcery/docs-drafts/game-design-v3-draft.md` |
| README as taken | `ef-sorcery/docs-drafts/README.md` |
| Comparison and its picture | `ef-sorcery/findings/plan-against-now.md`, `ef-sorcery/findings/plan-against-now-ru.png` |
| The gate's corrections | `ef-sorcery/reviews/gate/whole-check/drafts-read.md` |
