# Energy, Focus and stamina on the screen

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**Energy, Focus and damage stand at the left, stamina and dodges at the right. The display has several looks to switch between, all in `main`.**

- [ ] Next: in the game, say which looks can go. Keeping all of them costs work with every change

## 2. What was done

| Work | What the player sees | State |
|---|---|---|
| **Gate with an eye** | The default; the eye opens when the Focus is ready | `main`, `client/hud/CeHud` |
| **Other looks** | Other gates, rings, arcs, plain bars; arrows on F7 change them | `main`, `client/hud/RoundLooks` |
| **States** | Cost of the next blow, energy that burns while it is spent, a cracked guard | `main`, `client/hud/GuardCracks` |
| **Right side** | Stamina with strokes for the dodges left | `main`, `client/hud/StaminaView`, `DodgeMarks` |
| **Growth** | The frame grows with the player's step | `main` |
| **Combat icon** | A skull with marks; its eyes flare, ash at the end of the fight | `main`, `client/hud/CombatIcon` |

## 3. How

- Looks were compared as pictures by day and night, at three sizes
- Critics who had not seen them before said what they read from them
- The older looks were drawn again with the mod's own classes after black fields bothered the author

## 4. Not in the mod

| What | Why |
|---|---|
| Look A, clean | Not picked |
| A flame of its own for the strength of the blow | It left a black field; now the energy itself burns |
| Red seals for the step | Too much on the screen |

Four drawing prototypes lie only as patches beside their pictures. Their result went in as other commits.

## 5. Open

- The new look in the style of the book, and the price of a move on the bars: [camera and interfaces](camera-and-interfaces.md)
- Grey cracked bars for a struck player: [Black Flash](black-flash.md)
- Are the marks on the combat icon the right ones? (question 103)

## 6. Where the files are

| What | Where |
|---|---|
| Findings | `ef-sorcery/findings/bars-gate.md`, ring (`ef-sorcery/findings/bars-round.md`), older looks (`ef-sorcery/findings/looks-redrawn.md`), combat icon (`ef-sorcery/findings/combat-icon.md`) |
| Pictures | `ef-sorcery/bars/`, ring (`ef-sorcery/bars-round/`), combat icon (`ef-sorcery/combat-icon/`) |
