# Item textures

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**The book, the relic in its stages and four spawn eggs have their own animated pictures. The newest version is in `main`.**

- [ ] Next: look at them in the hotbar, in the hand and on the floor

## 2. What was done

| Work | What the player sees | State |
|---|---|---|
| **Book with an eye** | It blinks and looks about, 96 pictures | `main` |
| **Cursed Relic** | A talisman: sealed, stirring, corrupted, consumed | `main`; the game uses "stirring" |
| **Four spawn eggs** | Rope and an eye in the mob's color | `main` |
| **One style** | Rope, wine-red wood, eye with a light slit, like the book's window | `main` (`108314e9`) |

## 3. How

- First prototypes on December 13; the author picked the eye book and the talisman
- On December 25 all were drawn again to fit the book's window; "A, paper" was picked
- Everything is drawn by scripts from a text file, nothing is copied

## 4. Not in the mod

Other books (chained, crimson, gold and more), the bone and the shard as relics: not picked.

## 5. Open

- Stages 1, 3 and 4 of the relic have pictures, but the game does not use them yet

## 6. Where the files are

| What | Where |
|---|---|
| Findings | item textures (`ef-sorcery/findings/item-textures.md`) |
| Pictures and scripts | `ef-sorcery/textures/`, newest in `ef-sorcery/textures/items-2/` |
