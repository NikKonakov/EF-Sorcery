# The Sorcery book and the choice of a style

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**The book with its pages, the guide to the moves and the choice of a fighting style are in `main`. PR 115 adds the page of the energy skills and the moves with Focus.**

- **Weak:** the page for the skill tree is design only
- [ ] Next: open every page once in PR 115 at the smallest interface size

## 2. What was done

| Work | What the player gets | State |
|---|---|---|
| **Book and window** | Gate frame with an eye, living edges, one color for each page | `main`, `client/book/` |
| **Path choice** | Human, Sorcerer, two paths still closed | `main` |
| **Style page** | Steps Lag, Echo, Rhythm, Mastery | `main` |
| **Moves page** | Every move with key and moment; can be sorted three ways | `main`, `progress/book/MovesPage` |
| **Styles side by side** | Triangle of damage, reach and enemies | `main`, `client/book/StylesView`, `progress/book/StyleStrengths` |
| **Style choice at Rhythm** | Free the first time, one Cursed Relic for each change | `main`, `combat/fist/StyleChoice` |
| **Trials page** | A tree of goals that grows | `main`, `client/book/GoalTreeView` |
| **Skill tree** | In place of the Trials page for a Sorcerer: three branches, five tiers, a draft with Confirm and Undo | #117, `client/book/TreeView` |
| **Hints of the future** | Lightning from "???" that cracks the frame for a moment | `main`, `client/book/window/BlackCrack` |
| **Fewer words** | Hints lost two thirds of their text, lines of numbers over the hotbar are gone | `main` |

## 3. How

- Every look was drawn first in two to four versions, then picked
- The pages were drawn outside the game with the mod's own classes, so a picture shows the real layout
- Words were counted with the same tool: 2,721 words of hints before

## 4. Not in the mod

| What | Why |
|---|---|
| Window looks not picked, sorting as cards, second layout of the styles page | Prototypes for one choice, never meant for the mod |
| Two small text patches for the moves guide | The page was written again with fewer words |
| Red seals for the step | The author found they clutter the screen |

## 5. Open

- The next look of pages and signs, in the book's style: [camera and interfaces](camera-and-interfaces.md)
- The tree of the next PR: [progression](progression.md)
- Only English texts so far

## 6. Where the files are

| What | Where |
|---|---|
| Findings | style choice (`ef-sorcery/findings/style-choice.md`), moves guide (`ef-sorcery/findings/moves-guide.md`), `ef-sorcery/findings/trials-page.md`, `ef-sorcery/findings/future-hints.md`, fewer words (`ef-sorcery/findings/less-info.md`) |
| Pictures and films | `ef-sorcery/book/`, `ef-sorcery/book-window/`, trials (`ef-sorcery/book-goals/`), style choice (`ef-sorcery/style-choice/`), styles page (`ef-sorcery/style-plate/`), `ef-sorcery/moves-guide/`, before and after (`ef-sorcery/less-info/`), `ef-sorcery/hints/` |
