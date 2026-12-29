# Camera, test menu and interfaces: all the work

As of: December 29, 2026.

1. [Start here](#1-start-here): what is where, in short
2. [In PR 115](#2-in-pr-115): finished code
3. [The two newest repairs](#3-the-two-newest-repairs): in PR 115, not yet played
4. [Design only](#4-design-only): taken looks, no code
5. [Older drawings](#5-older-drawings): replaced or not taken
6. [How it was made](#6-how-it-was-made): the way of work
7. [Open](#7-open): what waits, and for what
8. [Sources](#8-sources): pages with the details

## 1. Start here

**The shoulder camera, test menu and signs from PR #115 are now in `main` (`cce6eb79`). The "Book-Style Special Seal" for Black Flash (decision [462](../../plan/decisions/401-500.md)) is in the quality round. Next comes the rest of the interface in the look of the book.**

| State | What |
|---|---|
| `main` (with #115) | Shoulder camera, F7 menu, dummies, list of Black Flash moves, skill windows, three frames of the special's slot, kept view and place of the camera |
| Quality round | **Book-Style Special Seal** in place of the list of Black Flash moves, with the price beads at the slot |
| Design only | Interface in the book's look, the price on the bars, combat icons, page slide, stage 5 barrier |

- **Weak:** The author has not played the two newest repairs of the camera, and there is no word from him yet on the other parts
- [ ] Next: the author plays PR 115

## 2. In PR 115

**Everything here is in the shared pull request. The old patches are only a record.**

| Work | What the player or tester gets | Main files in the code |
|---|---|---|
| **Shoulder camera** | F7, tab View: on or off, left or right shoulder, three places, distance. It is Epic Fight's own camera and crosshair | `client/ShoulderCamera`, `client/ShoulderView` |
| **Menu in three views** | Signs with words (first), words, signs. Every button has a sign | `client/ui/ButtonGrid`, `client/testui/MenuSigns`, `EffectSigns` |
| **Menu in seven tabs** | Set, Skills, Fight, Config, View, Effects, More. Long rows wrap, long tabs scroll | `client/testui/TestTools`, `client/ui/ButtonGrid` |
| **Frames with the menu open** | The buttons are measured once for a layout, not in every frame | `client/ui/ButtonGrid` |
| **Settings that stay** | What a tester switched is still so after leaving the world or dying | `dev/testui/KeptSwitches` |
| **Dummies** | One that can be thrown, one that shoots, a word over a stunned one, back at its place after 5 seconds | `dev/dummy/TrainingDummy` |
| **List of Black Flash moves** | Replaced in the quality round by the stamps on the slot | `client/SealStamps` |
| **Skill windows** | A small window for each energy skill that rests | `client/hud/SkillRestsSign` |
| **Three frames of the special's slot** | Ordinary, burning (with Focus), bitten (Zone special, or a full gauge of Black Flash) | `client/SpecialFrame`, `client/SpecialSlotIcon` |
| **Special Seal** (quality round) | Ink in the border for the gauge, stamps for the keys, beads for the price, a glow when a press is a Black Flash | `client/SpecialSeal`, `client/SealStamps` |
| **Switches for testing** | "No cooldowns" also for dash and dodge, "Attack zone now", "Endless Zone" | `dev/testui/TestSwitch`, `dev/testui/RestsOffForTest` |

- Record of the patches: menu and dummies (`ef-sorcery/camera/patches-pr115/`), `ef-sorcery/camera/special-frames/patches/`, `ef-sorcery/camera/menu-signs/patches/`, skill windows (`ef-sorcery/camera/skill-icons/patches/`)

## 3. The two newest repairs

**Two commits of December 28, for the development run only. They are in PR 115 and not yet played.**

| Repair | What it does | Decision row |
|---|---|---|
| **Kept view** | The game starts every session in first person. Now the last view and "Body turns" come back | 429 |
| **Kept place** | A camera nearer than 3 blocks was back at 3 blocks after a restart. Now it stands where it was left | 430 |

The rules have unit tests. Whether it feels right only a restart of the game shows.

## 4. Design only

**No code for any of these. All are drawings over pictures of the game.** Rule for the code: every piece is built from numbers, so a change needs no new drawing.

| Design | State | Where |
|---|---|---|
| **Interface in the book's look:** name plates, list, skill windows, F7 menu in the light look, small windows | Taken, numbers 2 to 10 without 7 | Rules (`ef-sorcery/camera/interfaces/book-style/book-1-style-ru.png`), fight screen (`ef-sorcery/camera/interfaces/book-style/book-2-fight-screen-ru.png`), `ef-sorcery/camera/interfaces/book-style/book-3-parts-ru.png`, test menu (`ef-sorcery/camera/interfaces/book-style/book-4-test-menu-ru.png`), small windows (`ef-sorcery/camera/interfaces/book-style/book-5-small-windows-ru.png`) |
| **Divisions of the Focus:** thin cords, as many as the rule says | Taken, 16A | Sheet 6 (`ef-sorcery/camera/interfaces/book-style/book-6-focus-parts-ru.png`) |
| **Price of a move:** name on a paper tag, beads at the slot, the same price white on the bars | Beads at the slot are built, the tag and the bars are not. Replaces the name plate and the meter of sheet 3 | Sheet 9b (`ef-sorcery/camera/interfaces/book-style/book-9b-price-beads-ru.png`) |
| **One Book-Style Special Seal for Black Flash (decision 462):** removes the multi-line combat text list `FlashMovesSign` and constant corner/side bolts during gauge build; concentrates everything on `SpecialSlotIcon` — crimson-black ink fills the parchment border (`0..100%`), cracks open to count down the `8 s` lock (or `2.5 s` Zone cooldown), puts `2-4` tiny `8x8` directional key stamps (`[Stand]`, `[Side]`, `[Sneak]`, `[Run]`) on the top rim (crossed out after 2 uses in a Zone), and lights the center icon & bottom Focus beads crimson-black when a press now guarantees a free Black Flash | Built, not played | Rows 462 and 466 (`client/SpecialSeal`, `client/SealStamps`, `client/SpecialSlotIcon`, `client/SpecialFrame`) |
| **Combat icon:** talismans, horns, roof with an eye, skulls, each in four stages | Taken, all four to choose from, talismans first | Sheet 10 (`ef-sorcery/camera/interfaces/book-style/book-10-combat-icon-stages-ru.png`) |
| **From the style's page to a step's page**, on the spiral of the book | Taken. The tree and some words are stand-ins | Sheet 11 (`ef-sorcery/camera/interfaces/book-style/book-11-funnel-to-step-page-ru.png`) |
| **Page slide:** a flash and a shift, 0.3 seconds, one for every page | Taken | Film (`ef-sorcery/camera/interfaces/book-style/book-12-page-slide.gif`) |
| **Stage 5:** a barrier that crumbles, the lightning breaks it, a notice on the fight screen | Taken | Sheet 13 (`ef-sorcery/camera/interfaces/book-style/book-13-barrier-and-breakthrough-ru.png`) |
| **One description for every interface piece:** five new words for `UiBuilder` | Taken; the order of work is in the structure plan, step 4b | Findings (`ef-sorcery/findings/camera.md`), section 35 |

## 5. Older drawings

**Kept as a record. Do not build from them.**

| Drawing | Why it is old |
|---|---|
| Interfaces 1 to 5 (`ef-sorcery/camera/interfaces/`) and one style (`ef-sorcery/camera/interfaces/one-style/`) | The book and the first design are the model instead |
| Sheet 7 (`ef-sorcery/camera/interfaces/book-style/book-7-combat-icon-ru.png`) | Replaced by sheet 10 |
| Sheet 8 (`ef-sorcery/camera/interfaces/book-style/book-8-style-to-progression-ru.png`) | It had painted over the spiral. Replaced by sheet 11 |
| Sheet 9 (`ef-sorcery/camera/interfaces/book-style/book-9-what-a-move-takes-ru.png`) | Three looks to choose from. Replaced by sheet 9b |

Other pictures that led to the code in PR 115: camera places (`ef-sorcery/camera/2-blow-ru.png`), menu views (`ef-sorcery/camera/menu-icons/`), menu signs (`ef-sorcery/camera/menu-signs/`), menu split (`ef-sorcery/camera/menu-split/`), skill windows (`ef-sorcery/camera/skill-icons/`), `ef-sorcery/camera/special-frames/`, list of moves (`ef-sorcery/camera/flash-moves/`).

## 6. How it was made

1. Read the code of the mod and of Epic Fight first, and use what is there
2. Draw the look over a picture of the game, weak sides first. The author picks by number
3. Write the code in small commits, each with a unit test where the game is not needed
4. Check with `tools/ci/check_repo.py` and the unit tests against stand-in classes, because the game cannot be built here
5. Push only after the common check, into the one PR

- Later sheets are drawn by scripts from numbers: scripts (`ef-sorcery/camera/interfaces/book-style/source/`)
- The spiral and its stars on sheets 11 to 13 come from the mod's own classes, run outside the game

## 7. Open

| What | Waits for |
|---|---|
| Kept view and kept place | The author, by playing |
| Whether players of the finished mod get the kept view too | The author. It is one condition, `ShoulderCamera.isForThisRun` |
| All of section 4 in code | The branch of the next pull requests, in the order of the structure plan |
| "The fight will soon end" on the combat icon | One number from the server, `CombatTracker.lingerTicksLeft` |
| Real steps and words on sheet 11 | The progression tree |
| All pictures of section 4 in motion | A build. Only the page slide is a film, and it was checked frame by frame |

## 8. Sources

- Findings: camera, menu and interfaces (`ef-sorcery/findings/camera.md`), 43 sections
- Structure plan (`ef-sorcery/reviews/gate/whole-check/structure-plan.md`), steps 4, 4b and 5
- [PR 115](https://github.com/NikKonakov/EF-Sorcery/pull/115)
