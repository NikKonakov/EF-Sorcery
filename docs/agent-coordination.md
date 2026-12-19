# EF-Sorcery agent coordination

Snapshot: 2026-12-19 UTC. This register records ownership and handoffs; it does not change the v0.1 roadmap or authorize merges.

## Before touching a file

1. Fetch current GitHub refs, read this file from the shared branch, and check open PRs. Work that is only local is not visible until reported.
2. Claim one work area. Record the agent, exact paths or interfaces, branch, PR (or "not pushed"), base commit, state, and next handoff. Do not claim someone else's area. If paths overlap, keep working in an isolated lab or stop the overlapping edits and flag the dependency.
3. Work on separate branches. An agent may push its branch and open a draft PR without asking each time (decided by Nikita on 2026-12-19). Update your row at handoff with a commit, verification performed, and any remaining gameplay checks. Never merge into main on an agent's behalf: a merge happens only on Nikita's word.
4. At the combat boundary, the gameplay side owns server verdicts, timings and synchronization; the presentation side consumes confirmed events and owns animation, VFX and SFX assets. Agree on the event and asset IDs before either side changes their shared contract.

## Current ownership and evidence

| Area | Owner / evidence | Branch or PR | State and handoff |
| --- | --- | --- | --- |
| Mahito, Todo, Yuji animation prototypes | Codex | Not pushed | Three signature probes exist. Next: 4-hit chains, heavy fourth strike, sprint and aerial. Work in the isolated motion lab; no gameplay registration. |
| Existing Divergent Fist animation rework | Codex prototype; original clips already in main | Not pushed | Ten reworked clips and seven additional studies. Runtime collisions and transitions pending. |
| Black Flash, Flow, Zone, and client hit-stop | Codex offline prototypes | Not pushed | Do not start production integration until responsibility and event contracts are agreed. |
| Contact VFX, particles, and Black Flash SFX | Codex offline prototypes | Not pushed | Runtime validation pending; final Black Flash sound is not approved. |
| Setup and CI (roadmap M0): `.github/workflows/build.yml`, the dependency block of `build.gradle.kts`, `gradle.properties`, `docs/checks.md`, `docs/ai-notes.md`, this file | Claude, verified on GitHub | Merged into main on 2026-12-19: [#6](https://github.com/NikKonakov/EF-Sorcery/pull/6), [#7](https://github.com/NikKonakov/EF-Sorcery/pull/7), [#8](https://github.com/NikKonakov/EF-Sorcery/pull/8), [#17](https://github.com/NikKonakov/EF-Sorcery/pull/17) | In main. Avoid duplicate edits. The Build check on main is green; the in-game checks of `docs/checks.md` section 6 are still open. |
| Player data, sync, commands, config (roadmap steps 1.2 to 1.5): packages `data/`, `network/`, `config/`, `command/`; `SorcerySkillSlots.java`, `SorcerySkillCategories.java`; tests in `src/test/java` | Claude, verified on GitHub | Merged into main on 2026-12-19 through the combined [#18](https://github.com/NikKonakov/EF-Sorcery/pull/18). [#16](https://github.com/NikKonakov/EF-Sorcery/pull/16) was closed without a merge | In main. Record the shared state contract before integrating combat. Not evidence of in-game validation. |
| Relic, mobs, loot, spawns and awakening (roadmap steps 5.1 to 5.6): packages `item/`, `entity/`, `world/`, `awakening/`; `data/epicfight_sorcery/` loot tables, loot modifiers and tags; `data/neoforge/loot_modifiers/` | Claude, verified on GitHub | Merged into main on 2026-12-19 through the combined [#18](https://github.com/NikKonakov/EF-Sorcery/pull/18). [#10](https://github.com/NikKonakov/EF-Sorcery/pull/10) to [#15](https://github.com/NikKonakov/EF-Sorcery/pull/15) were closed without a merge | In main. Not evidence of in-game validation. |
| Book and path choice (roadmap M7): packages `book/` and `client/book/` | Claude, verified on GitHub | Merged into main on 2026-12-19: [#9](https://github.com/NikKonakov/EF-Sorcery/pull/9), then changed again by the combined [#18](https://github.com/NikKonakov/EF-Sorcery/pull/18) | In main. Not evidence of in-game validation. |
| Separate GPT chat, if any | Unconfirmed | No identified branch or PR | Confirm its task and branch before assigning or overlapping work. |

Verified remote main: `3406410fc0db8e41d8d147b025079f86e9ad3283`, checked on 2026-12-19 at 23:50 UTC together with the Claude rows. At that check #6 to #18 were all merged or closed, and the Build check on that commit is green. The Codex rows were written against `1f964b4`, before any of this was merged, so a Codex branch should start from the current main. `EpicFightSorcery.java` and `lang/en_us.json` are the two files most work touches; expect merge conflicts there. Claude draft PRs identify published work, not which chats are actively running. No Codex project changes have been published by this effort. Keep the screen insert postponed and combat music out of v0.1.
