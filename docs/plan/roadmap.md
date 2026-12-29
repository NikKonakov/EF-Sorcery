# Roadmap

The short plan of v0.1: where the mod stands, what is left, and how a step is built. As of Dec 29, 2026.

- Every step with its brief and its gaps: [steps.md](steps.md)
- Every design decision by its number: [decisions/](decisions/README.md)
- All topics and full specifications: [topics/](../topics/README.md)
- What waits for the author: [open-questions.md](open-questions.md)

## Where it stands

| Milestone | Ships | State | AI skill it trains |
| --- | --- | --- | --- |
| M0 Finish setup | A clean repo, checks before the code, the repo set up for agents | In main | **Set up the workspace:** rules for agents, a build on every pull request |
| M1 Foundation | Player data, sync, commands, config, the first Black Flash effect | In main | **Write a good brief:** goal, limits, done when, test |
| M2 Fight rules and cursed energy | Combat tracker, feats, cursed energy, Focus | In main | **Tests as guardrails:** read the tests before the code |
| M3 Divergent Fist | Bare-hand styles, the second impact, special moves | In main | **Review a diff:** ask about every unclear line |
| M4 Black Flash and Zone | Black Flash, the Zone | In `main` ([#115](https://github.com/NikKonakov/EF-Sorcery/pull/115), `cce6eb79`), except step 4.5 | **Debug with an agent:** reproduce, share logs, one cause at a time |
| M5 World and awakening | Cursed mobs, relics, the awakening | In main | **Run agents in parallel** |
| M6 CE moves and the technique ladder | CE Guard, CE Rush, the ladder | 6.1 in main, 6.2 comes with the next pull request ([question 434](decisions/401-500.md)), 6.3 to 6.5 left for a later release | **Design with AI:** ask for options, pick one, write it down |
| M7 Book and path choice | The Sorcery book | In main | **Iterate with screenshots:** one change at a time |
| M8 Playtest and release | Balance, server checks, v0.1 | Not started | **Automate the boring part:** changelog and release files |

## What is left for v0.1

The order is the author's ([question 433](decisions/401-500.md)). The milestones above are the first plan; what comes after #115 follows this list and not their numbers.

1. ~~**Review and play #115**, then merge it.~~ Merged into `main` (`cce6eb79`); play `main` to note any live fixes.
2. **Step 3.4:** look at each clip of the bare hands in the game.
3. **Step 4.5:** what is still missing of it stands in [steps.md](steps.md#m4-black-flash-and-zone).
4. **The quality round,** a pull request of its own: one place for each special, old rules and unused settings out ([question 435](decisions/401-500.md)), the interface in the look of the book (step 8.4) and the single-hub **Book-Style Special Seal** for Black Flash ([question 462](decisions/401-500.md), [camera-and-interfaces.md](../topics/pages/camera-and-interfaces.md)).
5. **The next pull request ([progression.md](../topics/pages/progression.md)):** begins with the 5-stage Trunk (`Base` split between `Lag` and `Echo`) + 3-branch **Point Well** (`1 -> 3 -> 5 -> 8 -> 10` points) and out-of-combat XP reshuffle ([question 456](decisions/401-500.md)). Then come player settings, cursed-energy skills (`Cursed Mend` 4 forms, `Reflex Circle`, `Cursed Bolt` with `Binding Chains`, variations & 11 new skills, [energy-skills.md](../topics/pages/energy-skills.md), [questions 457 and 458](decisions/401-500.md)), fight rules with the half extender reset ([question 436](decisions/401-500.md)), `CE Rush`, 4-style special reworks ([question 460](decisions/401-500.md)) and 8 Zone variations & exclusives ([question 461](decisions/401-500.md), [moveset.md](../topics/pages/moveset.md)).
6. **World and body:** Cursed mobs, body growth, and the 6 Exploration-Only Ancient Vows ([question 459](decisions/401-500.md)).
7. **The balance** (step 8.1, specified in 5 commits in [balance.md](../topics/pages/balance.md), [questions 452 to 455](decisions/401-500.md)): `2 -> 4 -> 6` Focus magazine, hybrid `CeCost`, stamina & dodge relief, 5-stage punch curve, `BALANCED` and `CANON` (`flasher`) profiles.
8. **The release:** 8.2, then 8.3 with the license made for it. (Style weapons with Brawler's Katana `Execution` and the 7 biomechanics laws wait until after `v0.1`: [weapons.md](../topics/pages/weapons.md), [question 463](decisions/401-500.md).)
9. **Three checks in the game** that have been open since M0: [checks.md](../agents/checks.md), section 6.
10. **One click on GitHub:** the ruleset "Default" is switched off. Switched on, it requires green checks before a merge.

## Who does what

| Who | Does |
| --- | --- |
| **The author** | Decides design and scope, answers the open questions, reviews the pull request, tests in the game, merges, releases |
| **Agents** | Research the Epic Fight API, write code, tests and docs, repair red checks and what the review finds |
| **CI** | Builds the mod, runs the tests and starts a server and a client on every pull request ([ci.md](../agents/ci.md)) |

Agents cannot play Minecraft, so every "Test on your PC" is the author's. Before he merges he can say in two sentences what the pull request changes and why; if he cannot, the agent explains until he can.

| Where an agent runs | Good for | Limit |
| --- | --- | --- |
| A local session in the repo | Code: it can run `./gradlew build` and the GameTests | Needs the author's PC |
| A cloud session | Research, docs, drafts of code | Cannot build the mod; CI does that after the push |

## The step loop

One step is one brief, one session and one finished commit on the branch of the one open pull request. The rules are in `AGENTS.md`.

1. **Brief.** The step's row in [steps.md](steps.md), and what was decided since.
2. **Work.** The agent writes code and tests and commits them.
3. **Checks.** CI runs. A red check goes back to the agent.
4. **Gate.** Another agent checks the branch ([pr-gate.md](../agents/pr-gate.md)).
5. **Review and play.** The author reads the pull request and runs its "Test on your PC" list.
6. **Merge.** The author merges, and notes in [ai-notes.md](../agents/ai-notes.md) what worked with the agents.

A step that does not fit one session is split before the work begins.

## After v0.1

| Idea | Why it waits |
| --- | --- |
| Heavenly Restriction path | Shown but locked in the book of v0.1 |
| Control, Mastery and Maximum of the technique ladder | The fists follow the style ladder now ([question 95](decisions/001-100.md)); the quality round deletes their unused settings |
| Balance between players (PvP) | v0.1 is made for fights against mobs |
| Combat music | Dropped from the first release on Dec 14. The Zone alone has a piece of its own ([440](decisions/401-500.md)) |
| Port to Minecraft 26.x | Decided after v0.1, when Epic Fight for 26.x ships |

## Documents outside the repo

- [Game Design v2](https://claude.ai/artifact/VRq83NAsUnm9zWa2okAyC7): the first idea of the game, out of date. Where it and a row in [decisions/](decisions/README.md) differ, the row holds
- [Epic Fight guide](https://claude.ai/artifact/8UnyJriTbMJt5ZmWwWQDx8)
- [Visual effects guide](https://claude.ai/artifact/HMuhyiM4JQCvWpR7mzDzQG)
