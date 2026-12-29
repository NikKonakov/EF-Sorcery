# Icons, slots and the sign for Focus

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**The slot of the special shows the move a press would give, each with its own icon. Icons, windows and slots are in `main`; the sign at the crosshair is in PR 115.**

- [ ] Next: in PR 115, look whether the icon can be read at a glance in a fight

## 2. What was done

| Work | What the player sees | State |
|---|---|---|
| **Icons of the specials** | 33 pictures; one color and sign for each style | `main` |
| **Windows for the icons** | Wood and metal; blue fire when Focus goes in | `main` |
| **Icons with Focus** | Five pictures of their own | PR 115 |
| **Rest of a special** | The slot shows that it rests | `main` |
| **Sign of the attack zone** | Four icons while the block can be let go | `main` |
| **Closed slots** | Chains, padlock and fire in Epic Fight's skill screen | `main`, `client/book/ClosedArt` |
| **Empty slot beside the hotbar** | Battle mode takes it by itself; key 0 or the wheel | `main`, `client/hud/EmptySlotCell`, `combat/hotbar/` |
| **Ring at the crosshair** | Shows when Focus still goes into the running special | PR 115, `energy/focus/FocusCue`, `client/hud/FocusCueRing` |

## 3. How

- Icons are drawn as pixels by a script from a list of shapes; three versions, the author picked C for all
- The slot asks the same rule as the key, so both say the same
- The empty slot keeps a real slot selected and lets the game believe the hand is empty

## 4. Not in the mod

| What | Why |
|---|---|
| Icon sets A and B | C was picked |
| Two other places for the ring | "At the crosshair" was picked |

## 5. Open

- Should the empty slot switch battle mode on? Today it does not (question 189)
- Without the shoulder camera the ring lies on the back of his head in third person

## 6. Where the files are

| What | Where |
|---|---|
| Findings | `ef-sorcery/findings/special-icons.md`, closed slots (`ef-sorcery/findings/closed-slots.md`), empty slot (`ef-sorcery/findings/empty-slot.md`), Focus sign (`ef-sorcery/findings/focus-cue.md`) |
| Pictures and scripts | `ef-sorcery/icons-specials/`, closed slots (`ef-sorcery/closed-slots/`), empty slot (`ef-sorcery/empty-slot/`), Focus sign (`ef-sorcery/focus-cue/`) |
