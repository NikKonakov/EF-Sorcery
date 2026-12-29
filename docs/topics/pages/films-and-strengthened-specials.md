# Films and strengthened specials: all the work

As of: December 29, 2026.

1. [Start here](#1-start-here): what is where, in short
2. [In PR 115](#2-in-pr-115): finished code
3. [The newest repair](#3-the-newest-repair): in PR 115, not yet played
4. [Design only](#4-design-only): taken or waiting, no code
5. [Films and drawings](#5-films-and-drawings): what exists to look at
6. [How it was made](#6-how-it-was-made): the way of work
7. [Open](#7-open): what waits, and for whom
8. [Sources](#8-sources): pages with the details

## 1. Start here

**All 26 strengthened specials the author took are in PR 115. The follow-up against one enemy is taken, but not in code.**

| State | What |
|---|---|
| `main` | Nothing of this work yet. It comes with PR 115 |
| PR 115 | 26 strengthened specials, the Focus rules, the Moves page with Focus, tiny mobs torn apart, the leap ring |
| Design only | Follow-up against one enemy, partial reset, charged sprint, second Focus in the sprint |

- **Weak:** we have no word yet that the author has played these moves. They passed the automatic checks
- [ ] Next: the author plays PR 115

## 2. In PR 115

**Everything here is in the shared pull request. The old patches are only a record.**

| Work | What the player gets | Main files in the code |
|---|---|---|
| **26 strengthened specials** | Special with Focus = a move that looks different, in all four styles. From Mastery on | `combat/special/BaseForms`, `BrawlerForms`, `PowerhouseForms`, `TricksterForms` |
| **When Focus counts** | Slow special: only at its start. Quick one or in a series: until the blow lands. With a follow-up: before the blow the usual price, after it half a second for the follow-up, dearer | `PressDecision`, `PressFacts`, `StrengthenedRules` |
| **Knee of the Brawler** | With Focus three blows, and the series goes on | `BrawlerForms`, clip `compact_b_knee_blows` |
| **Second hook** | Focus after the first Liver Blow: the second hook can be the Black Flash | `BrawlerForms` |
| **Tiny mobs torn apart** | A slime no longer uses up the Uppercut or Final Blow with Focus | `TornApart` |
| **Trickster repairs** | He lands after leaps, gets up from Ground Stomp in one go, the last kick of the top kills | `TricksterForms` |
| **Moves page in the book** | Hold the Focus key: the page shows the strengthened moves; reddish fire = a move of the Zone | `progress/book/MovesPage` |
| **Tests** | Every form in a real fight, and a table of every press | `StrengthenedGameTests`, `PressTableGameTests`, `PressDecisionTest` |

- Record of the patches: `ef-sorcery/next-pr/strengthened-specials/patches/README.md`

## 3. The newest repair

**One commit of December 28. It is in PR 115 and not yet played. It changes nothing in what a press gives.**

| Repair | What it does |
|---|---|
| **Leap ring** | In a leap that goes on, the ring at the crosshair stayed open two or three ticks too long. Now it closes in time |

## 4. Design only

**No code for any of these.**

| Design | State | Where |
|---|---|---|
| **Follow-up against one enemy:** Focus on a group special, no group there. He stays on his feet, a small blow comes by itself, then hits 3 and 4 | Taken December 28 | Design (`ef-sorcery/findings/strengthened-specials.md`), last section |
| **Slot line** "Alone: one more hit" | Taken December 28 | Sheet (`ef-sorcery/next-pr/strengthened-specials/second-impact-only/slot-line-ru.png`), notes (`ef-sorcery/next-pr/strengthened-specials/second-impact-only/README.md`) |
| **Partial reset:** after an extender hit 3; one number per move, 1 = full, 3 = half | Taken December 28 | Special kinds (`ef-sorcery/findings/special-kinds.md`) (moveset's page) |
| **Flying Kick with Focus always gets the follow-up** | My proposal, no answer in my notes | The same design section |
| **Charged sprint of the Brawler**, two variants | Waits for the author's pick | Picture (`ef-sorcery/next-pr/strengthened-specials/brawler-charged-sprint/sprint-a-b.png`) |
| **Second Focus in the Vanishing Sprint** | Kept as an idea for later | Film (`ef-sorcery/next-pr/strengthened-specials/brawler-sprint-second/sprint-now-second.gif`), future ideas (`ef-sorcery/future-ideas.md`), section 28 |
| **Guard Crash** (Base) and the strengthened **Shoulder Shove** | Drawn, the author did not take them | Maps (`ef-sorcery/next-pr/strengthened-specials/README.md`) |
| **Places without an effect:** made anew from the code, ten looks built | In the mod. What still shows nothing is in section 8 of the page `effects.md` | [Decision 450](../../plan/decisions/401-500.md) |

## 5. Films and drawings

**The films show the plan. Where the code was repaired later, the game differs from the film.**

| What | Where |
|---|---|
| One map per style | Base (`ef-sorcery/next-pr/strengthened-specials/1-base-ru.png`), Brawler (`ef-sorcery/next-pr/strengthened-specials/2-brawler-ru.png`), Powerhouse (`ef-sorcery/next-pr/strengthened-specials/3-powerhouse-ru.png`), Trickster (`ef-sorcery/next-pr/strengthened-specials/4-trickster-ru.png`) |
| A film per move, ordinary beside strengthened | `ef-sorcery/next-pr/strengthened-specials/films/`, a folder per style |
| Knee with three blows | Film (`ef-sorcery/next-pr/strengthened-specials/brawler-knee-three/knee-now-three.gif`) |
| Trickster lands, old and new | Flip (`ef-sorcery/next-pr/strengthened-specials/trickster-flip-lands/flip-lands-old-new.gif`), Kick Storm (`ef-sorcery/next-pr/strengthened-specials/trickster-flip-lands/storm-lands-old-new.gif`), Ground Stomp (`ef-sorcery/next-pr/strengthened-specials/trickster-stomp-end/stomp-gets-up-old-new.gif`) |
| Moves page | Pictures (`ef-sorcery/next-pr/strengthened-specials/moves-page/`) |

Clips that are not in the mod:

| Clip | Why |
|---|---|
| `compact_b_sprint_drive`, `driven_on_his_back` | Belong to the second Focus in the sprint, an idea for later |
| `compact_b_knee_three` | A draft; the mod has `compact_b_knee_blows` |
| `chase_b_spinning_top_far` | A draft; the mod has `chase_b_spinning_top_travels` |

- The clips in `ef-sorcery/next-pr/strengthened-specials/clips/` and the Ground Stomp clip are older than the ones in the mod. **The mod's own files count**

## 6. How it was made

1. A map per style: what the ordinary special does, what Focus changes, the weak sides
2. A film per move, drawn from the mod's own clips; the author picked
3. An independent critic for the films and the code; repairs
4. Code style by style, each with tests in a real fight
5. Every push after the common check, into the one PR

- The scripts of the films lie beside each film, the common ones in `ef-sorcery/next-pr/strengthened-specials/source/`

## 7. Open

| What | Waits for |
|---|---|
| Playing the 26 moves | The author |
| Leap ring | The author, by playing |
| Charged sprint: variant A or B | The author |
| Which "new dash attack" he meant: CE Rush, the longer Lariat or the charged sprint | The author |
| Flying Kick always with the follow-up | The author |
| Follow-up, slot line, partial reset in code | The quality PR brings the number per move, the next PR the rest |
| Damage and Focus prices | The balance stage |
| Final Blow that met nobody, seen twice on a slow computer | Not repaired; the cause is not proven |

## 8. Sources

- Findings: strengthened specials (`ef-sorcery/findings/strengthened-specials.md`)
- Maps and rules (`ef-sorcery/next-pr/strengthened-specials/README.md`)
- Until when Focus counts, move by move (`ef-sorcery/next-pr/strengthened-specials/focus-rule-table.md`)
- What a press gives (`ef-sorcery/next-pr/strengthened-specials/press-decision.md`)
- [PR 115](https://github.com/NikKonakov/EF-Sorcery/pull/115)
