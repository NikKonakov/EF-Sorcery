# Black Flash, the Zone and the effects that follow the move

As of: December 29, 2026.

1. [Start here](#1-start-here): where it all stands
2. [In PR 115](#2-in-pr-115): written and pushed
3. [The newest repair and one parked tool](#3-the-newest-repair-and-one-parked-tool): what each does
4. [Only designed](#4-only-designed): taken by the author, no code
5. [How it was made](#5-how-it-was-made): rules, tests, limits
6. [Where the files are](#6-where-the-files-are): pages and films
7. [Open](#7-open): answers and steps still missing

## 1. Start here

**Black Flash and the Zone are now in `main` (`cce6eb79` via #115), including the ordinary Black Flash look and impact frames; the consolidated "Book-Style Special Seal" (decision [462](../../plan/decisions/401-500.md)) is in the quality round. Next come the finishing Black Flash and eight new Zone variations & Zone-only exclusives (decision [461](../../plan/decisions/401-500.md)).**

- [ ] The author plays `main` after #115
- [x] The Special Seal is written in the quality round ([466](../../plan/decisions/401-500.md)), not played yet
- [ ] The new Zone moves begin with stage C2

## 2. In PR 115

**The whole rule is there, from the gauge to the end of the Zone.**

| Part | What the player gets |
|---|---|
| **Gauge** | Good fighting fills it. Full = a delivering move with Focus is a Black Flash |
| **First one** | It comes by chance and opens the closed step after Mastery |
| **The blow** | Picture stands 1.4 s. Starter, extender and ender each do something else with the enemy |
| **End of a series** | A timed last hit is a Black Flash too |
| **Zone** | 7, 10 or 14 s by the move, up to three Black Flashes (six in the profile Canon), music of its own, which a resource pack can replace |
| **On the screen** | The seal on the special's slot: ink for the gauge, stamps for the keys, beads for the price. The edge of the picture flashes only as the gauge gets full, and frames the Zone |
| **F7** | Full gauge, Zone without end, length of freeze and Zone, switches |
| **Order in the code** | Five faults of the review repaired, three rules brought to one place each |

- **Drawn by other agents:** the pictures, sounds and wings of the Zone. This page covers the rule and the moments they start at
- **Played by the author on Dec 27:** early builds. His remarks are built in. The work of Dec 28 has no word from him yet

## 3. The newest repair and one parked tool

**One repair is in PR 115 and not yet played. One tool for testing is parked outside the repository.**

| What | What it does | State |
|---|---|---|
| **No breaking free in the picture** | "Breaking free" works only when the picture moves again. A press before that costs nothing | In PR 115, row 432, not yet played |
| **Two numbers for the Focus in F7** | Sets how many hits fill the Focus and how many parts it has | Parked, made on `ee40dd22`. The skill tree may replace it |

## 4. Only designed

**All of this is for the next PR. There is no code for it, except where a row says so.**

| Design | The author's word | Page |
|---|---|---|
| **The throw follows the setting.** The trail behind every thrown enemy is built (row 446) | Taken Dec 28 | Sections 2 to 5 (`ef-sorcery/findings/effects-follow-the-move.md`) |
| **The look:** lightning through the enemy and partly back, then the throw with rings. Built (row 446) | Taken, with the films | Section 4 (`ef-sorcery/findings/effects-follow-the-move.md`) |
| **Impact frames** for one strong blow in each style. Built (row 447) | Taken | Section 6 (`ef-sorcery/findings/effects-follow-the-move.md`) |
| **Finishing Black Flash:** grows, breaks through, throws 20 blocks | Look taken | Section 7 (`ef-sorcery/findings/effects-follow-the-move.md`) |
| **A struck player** has no energy skills and no Focus for 5 s. Each further one starts the 5 s anew | Taken | Section 8 (`ef-sorcery/findings/effects-follow-the-move.md`) |
| **Each move twice in a Zone,** then crossed out. Each further one adds three quarters of its Zone | Taken | Section 9 (`ef-sorcery/findings/effects-follow-the-move.md`) |
| **Eight Zone variations & exclusives (decision 461):** close-range run variations (*Zone Dempsey*, *Zone Mirror Ambush*, *Zone Thunderclap*, *Zone Counter-Step*) + Zone-only moves (*Black Comet* air meteor, *Flash Pursuit* mid-flight overtake, *Zone Instinct* `0.35 s` slip counter, and *Zone Finale: Total Collapse* burning remaining Zone seconds & back-spikes into one 20-block finishing Black Flash) | Taken Dec 29 | [moveset.md](moveset.md), row 461 |
| **One Book-Style Special Seal HUD (decision 462):** removes combat `FlashMovesSign` text list and gauge-build corner strobes; moves gauge fill, `8 s` / `2.5 s` timer, `8x8` directional key stamps and Focus beads onto `SpecialSlotIcon` | Built, not played | [camera-and-interfaces.md](camera-and-interfaces.md), rows 462 and 466 |
| **Stamina & CE in Black Flash (decisions 454, 455):** Black Flash refills `100%` stamina + `+25%` (`+50%` `CANON`) `CE` on Zone entry, and halves all stamina costs (`0.5x`) while in the Zone | Taken Dec 28 | [balance.md](balance.md) |
| **How the Focus runs down:** still, then slowly, then faster | Not asked yet | `ef-sorcery/next-pr/focus-dials/focus-decay.md` |

## 5. How it was made

**First a page with the weak sides, then the author's word, then one commit for each rule.**

- **The rule is plain Java** (`combat/flash/`). So it has plain tests that run without the game: 155
- **The mod asks that rule** on the server and in the player's own game, so slot, list and blow say the same
- **Numbers are settings.** Most can be changed in F7
- **Limit:** the game cannot be built in the agents' workspace. Builds and server tests ran on GitHub

## 6. Where the files are

**The design is in two pages.**

| What | Where |
|---|---|
| Findings, tries and repairs | `ef-sorcery/findings/black-flash-design.md`. Its first sections are older than the later ones |
| Design for the next PR | `ef-sorcery/findings/effects-follow-the-move.md` |
| First design and scheme | `ef-sorcery/next-pr/black-flash/README.md`, scheme in Russian (`ef-sorcery/next-pr/black-flash/scheme-ru.png`) |
| Moments for effects and sound | `ef-sorcery/next-pr/black-flash/moments.md` |
| Films he took on Dec 28 | `ef-sorcery/vfx/effects/black-flash-finisher/ordinary-flash-2-through-and-back-ru.gif`, `ef-sorcery/vfx/effects/black-flash-finisher/finishing-flash-3-through-and-back-ru.gif` (drawn by the effects agent) |
| Look of the Zone | `ef-sorcery/vfx/effects/draft-2/22-zone.gif`. The clock at the top in it was not taken |
| Order in the code, table | `ef-sorcery/reviews/gate/whole-check/order-question-5.md` |
| Patches already in PR 115 | `next-pr/black-flash/`: `review-repairs`, `order-question-5`, `endless-zone` |

The pages name files by their old packages, from before 16000ff.

## 7. Open

**One picture and one question are still to be shown to the author. The rest waits for the play and the branch.**

- [ ] Grey, cracked bars for a player without energy: picture first
- [ ] How the Focus runs down: his choice
- [ ] First fight of two players: a Black Flash has never hit another player, and he could be without energy for about half a minute
- [ ] Balance of all numbers: the stage after
