# Commands, F7 and test tools

As of: December 29, 2026. PR 115 read at `57f99f33`.

1. [Start here](#1-start-here): the answer
2. [What was done](#2-what-was-done): and its state
3. [How](#3-how): the way of work
4. [Not in the mod](#4-not-in-the-mod): left out or replaced
5. [Open](#5-open): what waits
6. [Where the files are](#6-where-the-files-are): notes and pictures

## 1. Start here

**One command, `/sorcery`, and one key, F7, for moving the interface and for testing. Both are in `main`; the tabs, switches and dummies of today are in PR 115.**

- [ ] Next: use the list "Test on your PC" of PR 115; it names keys and tabs

## 2. What was done

| Work | What the tester gets | State |
|---|---|---|
| **UiBuilder** | Every sign over the game is one declaration and can be moved | `main`, `client/ui/UiBuilder` |
| **F7** | Move, hide and reset each part; panels as windows | `main`, `client/ui/ArrangeScreen` |
| **Test menu** | Full bars, no rests, endless food, effects on and off | `main`, more in PR 115 |
| **Tab Specials** | One row for each special, one button for each form: take it away and try the rest. Typed: `/sorcery test form <special> ordinary`, `focus`, `zone` or `flash` | Quality round, `combat/special/SpecialForms` |
| **Fewer commands** | Short names; an old name answers with the new one | `main`, `core/command/` |
| **Test mode counts** | Progress also in creative and against a mob that never attacked | `main`, `combat/rules/CombatTracker` |
| **Digging in battle mode** | A switch for developers | `main`, `client/dig/BattleDig` |

## 3. How

- 23 typed forms were listed first; what a button can do left the command
- A panel cannot be clicked while playing, so one screen that does not pause the game holds all buttons
- A new test switch is one line in a list

## 4. Not in the mod

F8 as a second screen: the author wanted one key, so it became part of F7.

## 5. Open

- The menu's next look, in the style of the book: [camera and interfaces](camera-and-interfaces.md)
- The fifteen switches between old and new fight rules go away in the quality PR

## 6. Where the files are

| What | Where |
|---|---|
| Findings | `ef-sorcery/findings/commands.md`, `ef-sorcery/findings/test-panels.md`, progress in test mode (`ef-sorcery/findings/debug-progress.md`), digging (`ef-sorcery/findings/mining-in-battle.md`) |
| Pictures | commands and F7 (`ef-sorcery/commands/`), `ef-sorcery/test-windows/`, UiBuilder (`ef-sorcery/ui-builder/`) |
