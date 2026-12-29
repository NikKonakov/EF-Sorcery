# Progression, one tree: all the work

As of: December 29, 2026. PR 115 read at `113ce73`; the branch was still receiving commits.

1. [Start here](#1-start-here): what is where, in short
2. [What was done](#2-what-was-done): four pieces
3. [The tree as decided](#3-the-tree-as-decided): five stages
4. [Rules round the tree](#4-rules-round-the-tree): switching, stage 5, deeds
5. [What the game has today](#5-what-the-game-has-today): one ladder that opens things
6. [Where PR 115 says something else](#6-where-pr-115-says-something-else): five places
7. [How it was made](#7-how-it-was-made): read, compared, drawn
8. [Open](#8-open): what waits, and for whom
9. [Where the files are](#9-where-the-files-are)

## 1. Start here

**The progression is designed as one tree and the author has taken its trunk. There is no code for it: nothing in `main`, nothing in PR 115, no local change.**

| State | What |
|---|---|
| `main` | Today's style ladder, Lag to Mastery, and the Trials page |
| PR 115 | The fifth step, Black Flash, and energy skills that everybody has from the start |
| Local only | Nothing, so there is no patch folder for this topic |
| Design only | The tree |

- **Weak:** the whole trunk takes about 5 to 8 hours of play (estimate). The author was told and took it
- **Weak:** all times are estimates, nobody has played them
- [ ] Next (default): the tree is the first package of the pull request after the quality round

## 2. What was done

| Piece | What it is | State |
|---|---|---|
| Survey | What opens what in the code today, and where documents and code disagree | Finished, read at `ee40dd2` |
| Table of moves | Every move of the four styles and every energy skill: what opens it today, which stage opens it in the tree | Finished |
| Tree | Five stages, picks, stronger forms, the lines a player reads at each node | Trunk taken, details partly advice |
| Two pictures | The whole tree and the trunk alone, captions in Russian | Redrawn with the decisions of December 28 |

## 3. The tree as decided

**The five stages of cursed energy are today's five steps, with today's goals.**

| Stage | To do | Gives everybody | Pick one of two |
|---|---|---|---|
| 1 Lag | Eat a Cursed Relic, then kill a hostile mob up close at half health or less | Base style, block with energy, 1 strengthened attack per full Focus | Thorns or Breaking free |
| 2 Echo | 10 kills by the second impact | 2 strengthened attacks, cursed jump straight up, cursed dodges | Cursed dash forward or cursed sprint |
| 3 Rhythm | 3 kills with each of Base's five specials | 3 strengthened attacks, choice of style, the jump goes where he looks | Pierce or Outburst; Ricochet or Simple Domain |
| 4 Mastery | Kill a Cursed mob without losing health | 4 strengthened attacks, strengthened specials, timed hit, two small jumps in the air | Rubble or cursed bullet |
| 5 Black Flash | 15 to 20 minutes of fight at stage 4, then it comes by chance | Black Flash, the Zone, the style's Zone special | Borrowed Time or Rebound |

- Stages 2, 3 and 4 also open after 60 minutes of real fight, as today
- The style is chosen at stage 3; a later change costs one Cursed Relic, as today
- Placed by advice, not by the author's own word: the pick of attack at stage 3

## 4. Rules round the tree

| Rule | State |
|---|---|
| No separate line of achievements; the Trials page becomes the tree's page | Decided |
| A pick can be switched outside a fight, for experience | Decided; the number waits for the balance |
| A stronger form under a dropped pick sleeps and is not lost | Advice |
| Stage 5 lies behind a barrier that crumbles while he fights; then a notice, and in the book a lightning breaks through | Decided, picture taken |
| After the barrier the first Black Flash stays chance, certain at try 40 | Decided; the advice "within 10 minutes" was turned down |
| The click in the book that makes a Sorcerer at once stays, as one setting | Decided |
| Events such as a won raid may open additional skills, never the trunk; no trade | Decided |
| The Nether, the End or a found book open only stronger forms, each with a second way | Advice |
| Tracks that lead to a Cursed mob, at stage 3 | Advice |
| The nature of cursed energy | After the release |

## 5. What the game has today

**Only the style ladder opens anything. The energy stages and the Trials page show, but open nothing.**

| Step | What it opens today |
|---|---|
| Rhythm | Choice of style; a special may start out of a dodge or a block; a weapon stays in the hand |
| Mastery | All strengthened specials, the timed hit |
| Black Flash | The gauge, the Black Flash, the Zone |

- Energy skills: no step, no slot. `EnergySkill.has` is the one place that would change
- The save has one counter, for whichever goal is next. A tree with picks needs progress for each node
- Dead today: two of the four values in `CeStep`, six of seven feats, the old ladder in `TechniqueStage`

## 6. Where PR 115 says something else

| # | PR 115 | Newer |
|---|---|---|
| 1 | `docs/plan/decisions/`, row 57: Echo after 5 kills | The code asks for 10 (`steps.echoKills`) |
| 2 | Row 96 names the setting `rhythmSeriesHits` | It no longer exists; the code has `rhythmKillsPerSpecial` |
| 3 | Row 381: what opens the energy skills is made anew later | Designed: the tree above |
| 4 | Row 403: two pushes off the air from the start | They become the two small jumps of stage 4 |
| 5 | Row 95 and `steps.md`, 6.3 to 6.5: the old ladder stays for later | Its settings are deleted in the quality round |

Rows 3 and 4 describe the game of today rightly. They need a new row that names the decision.

## 7. How it was made

- The code was read, not run. Every gate was searched for by the name of its step
- The first draft named its weak sides and nine choices. The author has answered all nine
- The energy skills were placed from the skills' own table, not sorted anew
- The pictures come from one script; a changed text in its list redraws them

## 8. Open

| What | For whom |
|---|---|
| Do the older forms "jump up to 8 blocks" and "third push" still make sense beside a jump that grows by stages? | The author |
| At which stage the jump at an enemy opens: it is in the build, no decision names it | The author |
| Which additional skill an event opens | The author |
| Healing: is entering the Nether its deed? A proposal so far | The author |
| The tree's page in the book, drawn | Interface |
| Numbers: levels for a switch, 15 or 20 minutes, the worth of a punch by stage | Balance |

## 9. Where the files are

Paths in the channel's folder, not in this repository.

| What | Path |
|---|---|
| Design page with the full table | `ef-sorcery/findings/progression.md` |
| Pictures | `ef-sorcery/next-pr/progression/tree-ru.png`, `trunk-ru.png` |
| Script of the pictures | `ef-sorcery/next-pr/progression/source/draw_tree.py` |
| Barrier and breakthrough | `ef-sorcery/camera/interfaces/book-style/book-13-barrier-and-breakthrough-ru.png` |
| Skills, bullet, books | `ef-sorcery/findings/epic-fight-books-and-the-fall.md` |
| Healing and variations | `ef-sorcery/findings/healing-and-variations.md` |
| The plan | `ef-sorcery/plan-corrected-draft.md`, sections 8 and 9 |

In this repository: `combat/fist/StyleLadder`, `core/data/StyleStep`, `core/data/CeStep`, `progress/book/TrialsPage`, `progress/book/EnergyPage`, `energy/skills/EnergySkill`, `core/config/DivergentConfig`.
