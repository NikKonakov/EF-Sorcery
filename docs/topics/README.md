# All the work, by topic

As of: December 29, 2026. PR #115 is merged into `main` (`cce6eb79`).

1. [Start here](#1-start-here): where everything is
2. [Topics](#2-topics): one page each
3. [What is not in the mod](#3-what-is-not-in-the-mod): parked and later work
4. [What could not be confirmed](#4-what-could-not-be-confirmed): read this before you rely on a page
5. [Where the originals are](#5-where-the-originals-are): notes, films, tools

## 1. Start here

**All finished code through [#115](https://github.com/NikKonakov/EF-Sorcery/pull/115) is now in `main` (`cce6eb79`). The next stages exist as full designs.**

| Where | What is there |
|---|---|
| `main` (including [#115](https://github.com/NikKonakov/EF-Sorcery/pull/115)) | Four fighting styles, specials, Focus-strengthened specials, Black Flash and Zone, eleven energy skills, block and dodge, second impact, energy, book, awakening, simple cursed mobs, effects, sounds, shoulder camera |
| Designed (`decisions/401-500.md`, rows 452 to 463) | Point Well skill tree & XP reshuffle, 6 Ancient Exploration Vows, Cursed Mend (4 forms), Reflex Circle, Cursed Bolt with Binding Chains, skill variations & 11 new CE skills, special & Zone exclusives, single-hub Special Seal UI, Balance Overhaul (`2 -> 4 -> 6` Focus, hybrid CE, stamina), Style Weapons (`Execution` Katana & 7 biomechanics laws) |

- [ ] First: open one page in the table below, the topic you want to know about
- [ ] Then: play `main` after [#115](https://github.com/NikKonakov/EF-Sorcery/pull/115) before opening the Quality PR branch

## 2. Topics

**Each page says what was done, how, in which state it is, and what is open.**

| Topic | What was done | State |
|---|---|---|
| **Fight** | | |
| [Animations of the styles](pages/style-animations.md) | Hits, specials, recoveries of four styles | `main` and PR 115 |
| [Walk and run](pages/walk-and-run.md) | Stance, walk, run, jump, standing still | `main`; newest in PR 115 |
| [Hits and specials as code](pages/hits-and-specials-code.md) | Timing, stun, hit-stop, follow-ups | `main` |
| [Block, parry, dodge](pages/defense.md) | Own defense for each style | `main` and PR 115 |
| [Moveset](pages/moveset.md) | Styles against their descriptions, Zone specials, new rules | PR 115; rules designed |
| [Specials with Focus](pages/films-and-strengthened-specials.md) | 26 moves and their films | PR 115 |
| [Timed hit](pages/timed-hit.md) | Tap as the fist lands | PR 115 |
| [Black Flash and Zone](pages/black-flash.md) | Gauge, blow, Zone, music | PR 115; next version designed |
| [Weapons](pages/weapons.md) | Series for weapons | On hold until after the release |
| **Energy and growth** | | |
| [Energy skills](pages/energy-skills.md) | Eleven skills on one key | PR 115; next ones designed |
| [Progression](pages/progression.md) | One skill tree, what unlocks what | Designed |
| [Cursed mobs](pages/cursed-mobs.md) | Four simple ones; new look and traits | `main`; new look designed |
| **Screen and sound** | | |
| [Energy display](pages/energy-display.md) | Energy, Focus, stamina, combat icon | `main` |
| [Icons and slots](pages/icons-and-slots.md) | Icons of the specials, empty slot, Focus sign | `main` and PR 115 |
| [Book and style choice](pages/book-and-style-choice.md) | Pages, moves guide, trials | `main` |
| [Camera and interfaces](pages/camera-and-interfaces.md) | Shoulder camera, F7 menu, look in the book's style | PR 115; new look designed |
| [Effects](pages/effects.md) | Particles, light, cracks, trails | PR 115; next ones designed |
| [Sounds](pages/sounds.md) | Own sounds for blows, energy, Zone | `main` and PR 115, the second set too |
| [Item textures](pages/item-textures.md) | Book, relic, spawn eggs | `main` |
| **Around the game** | | |
| [Damage settings](pages/damage-settings.md) | Every damage number in one place | `main` |
| [Balance overhaul](pages/balance.md) | Focus magazine `2 -> 4 -> 6`, hybrid CE, stamina, `BALANCED` / `CANON` profiles | Designed (rows 452 to 455) |
| [Commands and test tools](pages/commands-and-test-tools.md) | `/sorcery`, F7, dummies | `main` and PR 115 |
| [Integrations](pages/integrations.md) | Other mods, Configured | Studied and designed |
| [Checks and code order](pages/gate.md) | The gate, quality rounds, structure | `main` and PR 115 |
| [Foundation](pages/foundation.md) | Data, checks on GitHub, research, reviews | `main` |
| **Plan** | | |
| [Plan, design and README](pages/plan-and-design.md) | How these documents came about | See the page |
| [The plan](pages/plan.md) | Order of work and decisions | Holds since December 28 |
| [The design of the game](pages/game-design-v3.md) | Every system in one document | Built, next and later are marked |

## 3. What is not in the mod

**Parked and later work. It is in no pull request; the files are in the project's working folder.**

| What | State |
|---|---|
| Two numbers for the Focus in F7 | Parked; the skill tree may replace it. [Black Flash](pages/black-flash.md) |
| A server test of the second impact, two clips of a longer dash | No decision. [Moveset](pages/moveset.md) |
| One dagger for the Brawler, a wound that bleeds | After the release. [Weapons](pages/weapons.md) |
| Four drawings and moves of December 25 and 26 | Not taken. [Animations](pages/style-animations.md) |

## 4. What could not be confirmed

- **By script:** about 480 saved patches were compared with the history of the repository, by title and content. Those with no match are older versions, prototypes, or stand in section 3. For older versions the match rests on the notes, not on a line-by-line check
- **Not played:** no agent can play the game. "Works" means checks on GitHub, tests and pictures
- **Pages of finished topics** were written from the notes of agents who are done. Their classes and files were checked in PR 115, not every sentence
- **PR 115 moved** while the pages were written. Most pages name the commit they were read at

## 5. Where the originals are

**Paths that begin with `ef-sorcery/` are in the project's working folder, not in this repository.** Films, pictures, scripts and the notes of each topic stay there because of their size.

- Every design decision by its number: [plan/decisions](../plan/decisions/README.md)
- Moves that were taken out: [archive/unused-moves](../archive/unused-moves/README.md)
