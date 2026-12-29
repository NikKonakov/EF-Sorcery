# Cursed mobs

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**Four simple cursed mobs are in `main`. The new look and the new ways to fight are taken as a design, with no code yet.**

- [ ] Next, in the stage for mobs: build one zombie completely and fight it, then the others

## 2. What was done

| Work | What it is | State |
|---|---|---|
| **Zombie, husk, skeleton, spider** | Stronger, with an aura, rare in the world, always drop one relic | `main`, `world/` |
| **The amalgam zombie** | Two looks: while his seals hold, and once they are gone | Design, taken December 25 |
| **A set of ten mobs** | Each with one trait that asks for another answer | Design, taken December 25 |
| **How Epic Fight draws them** | Where a texture, shining eyes and added parts can hang | Read in the code |

## 3. How

- Three rounds: the first was too demonic, the second offered three styles, the third became the amalgam
- The pictures were painted onto the game's own models by a script

## 4. Not in the mod

The whole new look. Rounds 1 and 2 are kept as a record.

## 5. Open

- All of the design in code: after the next PR, with mobs, growth of the body and balance
- A spider needs a drawing class of its own, or its old eyes shine through

## 6. Where the files are

| What | Where |
|---|---|
| Findings | what both renderers allow (`ef-sorcery/findings/cursed-mobs.md`) |
| Design | manifest (`ef-sorcery/cursed-mobs/MANIFEST.md`), all hostile mobs (`ef-sorcery/cursed-mobs/all-hostile-mobs.md`), film of the zombie (`ef-sorcery/cursed-mobs/zombie-amalgam-ru.gif`), first set (`ef-sorcery/cursed-mobs/first-set-ru.png`) |
