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
| Setup and CI (roadmap M0): `.github/workflows/build.yml`, the dependency block of `build.gradle.kts`, `gradle.properties`, `docs/checks.md`, `docs/ai-notes.md`, this file, and the status tables and section 14 of `docs/roadmap-v0.1.md` as a whole (each agent keeps its own step's row there) | Claude | In main through [#6](https://github.com/NikKonakov/EF-Sorcery/pull/6), [#7](https://github.com/NikKonakov/EF-Sorcery/pull/7), [#8](https://github.com/NikKonakov/EF-Sorcery/pull/8), [#17](https://github.com/NikKonakov/EF-Sorcery/pull/17), [#19](https://github.com/NikKonakov/EF-Sorcery/pull/19) | Avoid duplicate edits. The in-game checks of `docs/checks.md` section 6 are still open. |
| Player data, sync, commands, config (roadmap steps 1.2 to 1.5): packages `data/`, `network/`, `config/`, `command/`; `SorceryPlayerDataSetup.java`, `SorcerySkillSlots.java`, `SorcerySkillCategories.java`, `registry/SorceryAttachments.java`, `client/SorceryViewClient.java`; tests in `src/test/java` | Claude | In main through [#18](https://github.com/NikKonakov/EF-Sorcery/pull/18) and [#20](https://github.com/NikKonakov/EF-Sorcery/pull/20) ([#16](https://github.com/NikKonakov/EF-Sorcery/pull/16) was closed without a merge) | Record the shared state contract before integrating combat. Not evidence of in-game validation. |
| Relic, mobs, loot, spawns and awakening (roadmap steps 5.1 to 5.6): packages `item/`, `entity/`, `world/`, `awakening/`; `registry/SorceryEntities.java`, `registry/SorceryItems.java`, `registry/SorceryTags.java`, `client/CursedMobsClient.java`; `data/epicfight_sorcery/` loot tables, loot modifiers and tags; `data/neoforge/loot_modifiers/`; `data/minecraft/tags/entity_type/` | Claude | In main through [#18](https://github.com/NikKonakov/EF-Sorcery/pull/18) and [#20](https://github.com/NikKonakov/EF-Sorcery/pull/20) ([#10](https://github.com/NikKonakov/EF-Sorcery/pull/10) to [#15](https://github.com/NikKonakov/EF-Sorcery/pull/15) were closed without a merge) | Not evidence of in-game validation. |
| Book and path choice (roadmap M7): packages `book/` and `client/book/` | Claude | In main through [#9](https://github.com/NikKonakov/EF-Sorcery/pull/9), [#18](https://github.com/NikKonakov/EF-Sorcery/pull/18) and [#20](https://github.com/NikKonakov/EF-Sorcery/pull/20) | The screen opened once in the author's game on 2026-12-19; the rest is not evidence of in-game validation. |
| Separate GPT chat, if any | Unconfirmed | No identified branch or PR | Confirm its task and branch before assigning or overlapping work. |
| Automatic checks in CI: the three jobs of `.github/workflows/build.yml` (shared with the Setup and CI row above), `tools/ci/`, package `gametest/`, the `gameTestServer` run in `build.gradle.kts`, `docs/ci.md` | Claude | In main through [#21](https://github.com/NikKonakov/EF-Sorcery/pull/21) and [#23](https://github.com/NikKonakov/EF-Sorcery/pull/23) | Any agent may add a GameTest for its own area to `gametest/SorceryGameTests.java`; a new rule for `tools/ci/check_repo.py` comes with its test in `tools/ci/test_check_repo.py`. The checks read animation, particle and sound files but never change them. |
| Intake of work made outside the repo: `docs/codex-intake.md`; the three lab clips `folding_reach.json`, `braced_sweep.json` and `step_in_cross.json` under `assets/epicfight_sorcery/animmodels/animations/biped/lab/` and their three entries at the end of `registry/SorceryAnimations.java` | Claude brought the files in; the clips are Codex's work | In main through [#22](https://github.com/NikKonakov/EF-Sorcery/pull/22) | Not evidence of in-game validation: the clips play only by command and were not watched in game; their hit windows are a first guess. The intake rules are a proposal until Codex follows them. |

Verified remote main: `f593d19888bcfe8e62234ffd3526710af23ce8d3`, checked on 2026-12-20 at 00:27 UTC together with the Claude rows and the two lists below. The three checks on that commit (`build`, `static-checks`, `server-start`) are green. The rows above say where work lives, which stays true. They do not say what is open right now: for that, read the open pull requests on GitHub. The Codex rows were written against `1f964b4`, before any of this was merged, so a Codex branch should start from the current main. `EpicFightSorcery.java` and `lang/en_us.json` are the two files most work touches; expect merge conflicts there. Claude draft PRs identify published work, not which chats are actively running. No Codex project changes have been published by this effort. Keep the screen insert postponed and combat music out of v0.1.

## Open pull requests

**No draft from the earlier list is open any more: #19 to #23 are merged. One other pull request was open on 2026-12-20 at 00:27 UTC, besides the one that carried this update. This list is a snapshot and is out of date after the next merge: the live list is [the open pull requests on GitHub](https://github.com/NikKonakov/EF-Sorcery/pulls). Whoever next edits this file deletes the rows of merged and closed pull requests and adds the open ones.**

| Area and paths | Agent | Branch and pull request | Based on |
| --- | --- | --- | --- |
| A correction to `docs/ci.md` | Claude | [#24](https://github.com/NikKonakov/EF-Sorcery/pull/24) `claude/ci-docs-ai-review-fix`, draft | `f593d19` |
| Roadmap status and this register: `docs/roadmap-v0.1.md`, `ROADMAP.md`, this file, one step in `AGENTS.md`, one line of `.github/pull_request_template.md` | Claude | The pull request that carries this update, `claude/roadmap-status-dec-19`, draft | `f593d19` |

## Paths reserved for the presentation side

**Claude agents do not edit the paths below. They belong to the presentation side (Codex). This list was proposed by review round 2 on 2026-12-20 and is not yet confirmed by Nikita or Codex.**

- `src/main/resources/assets/epicfight_sorcery/animmodels/`
- `registry/SorceryAnimations.java`, `registry/SorceryMovesets.java`, `registry/SorceryItemPresets.java`
- `docs/animations.md`, `docs/research/`, `tools/anim-synth/`, `tools/clean_animations.py`
- any particle type, sound event or `sounds.json`, and the rules of Black Flash, Flow, Zone and hit contact

The one exception is an intake pull request that brings a Codex delivery into the repo unchanged, as #22 did. `docs/codex-intake.md` says how a delivery is packed and checked.

The `registry/` folder is shared. Claude owns `SorceryAttachments`, `SorceryEntities`, `SorceryItems` and `SorceryTags`; a new Claude registry class goes there under its own name.
