# EF-Sorcery agent coordination

This register records ownership and handoffs; it does not change the v0.1 roadmap or authorize merges.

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
| CE moves and the technique ladder (roadmap M6, steps 6.1 to 6.5): package `cemoves/`; tests in `src/test/java/.../cemoves/` | Claude | One pull request for the whole milestone: branch `claude/step-6-1-ce-guard`, draft [#28](https://github.com/NikKonakov/EF-Sorcery/pull/28). Step 6.1 CE Guard is written; steps 6.2 to 6.5 are not started | Not evidence of in-game validation. Steps 6.2 to 6.5 wait for M2 and M3 (roadmap section 10, status table). The Divergent Fist moveset has no guard clip, so CE Guard needs a weapon in hand until the presentation side adds one (roadmap question 24). |
| Separate GPT chat, if any | Unconfirmed | No identified branch or PR | Confirm its task and branch before assigning or overlapping work. |
| Automatic checks in CI: the three jobs of `.github/workflows/build.yml` (shared with the Setup and CI row above), `tools/ci/`, package `gametest/`, the `gameTestServer` run in `build.gradle.kts`, `docs/ci.md` | Claude | In main through [#21](https://github.com/NikKonakov/EF-Sorcery/pull/21) and [#23](https://github.com/NikKonakov/EF-Sorcery/pull/23) | Any agent may add a GameTest for its own area to `gametest/SorceryGameTests.java`; a new rule for `tools/ci/check_repo.py` comes with its test in `tools/ci/test_check_repo.py`. The checks read animation, particle and sound files but never change them. |
| Intake of work made outside the repo: `docs/codex-intake.md`; the three lab clips `folding_reach.json`, `braced_sweep.json` and `step_in_cross.json` under `assets/epicfight_sorcery/animmodels/animations/biped/lab/` and their three entries at the end of `registry/SorceryAnimations.java` | Claude brought the files in; the clips are Codex's work | In main through [#22](https://github.com/NikKonakov/EF-Sorcery/pull/22) | Not evidence of in-game validation: the clips play only by command and were not watched in game; their hit windows are a first guess. `docs/codex-intake.md` holds the intake rules and the intake log; Codex and the agent that brings a delivery in both follow it, and either proposes changes to it by pull request. The rules are a proposal until Codex follows them. |

The Claude rows and the list below were last checked against main on 2026-12-20, at commit `f593d19`; `git log` shows what came after. The rows above say where work lives, which stays true. They do not say what is open right now: for that, read [the open pull requests on GitHub](https://github.com/NikKonakov/EF-Sorcery/pulls). This file does not list them, because a merge does not edit it. The Codex rows were written against `1f964b4`, before any of this was merged, so a Codex branch should start from the current main. `EpicFightSorcery.java` and `lang/en_us.json` are the two files most work touches; expect merge conflicts there. Claude pull requests identify published work, not which chats are actively running. The four Codex rows at the top are as Codex wrote them on 2026-12-19 and describe its own work outside the repo: Codex itself has pushed nothing. Since #22, three Codex motion studies are in main as lab clips (the intake row above, `docs/codex-intake.md` section 6); they are registered so that they play by command and were not seen in game. Keep the screen insert postponed and combat music out of v0.1.

## Paths reserved for the presentation side

**Claude agents do not edit the paths below. They belong to the presentation side (Codex). Nikita decided the split on 2026-12-20: Claude is the main agent and writes the game, Codex makes the media (animations, particles, effects, sound). The exact list of paths was proposed by review round 2 and is not yet confirmed by Codex.**

- `src/main/resources/assets/epicfight_sorcery/animmodels/`
- `registry/SorceryAnimations.java`, `registry/SorceryMovesets.java`, `registry/SorceryItemPresets.java`
- `docs/animations.md`, `docs/research/vfx/`, `docs/research/vfx-guide.md`, `tools/anim-synth/`, `tools/clean_animations.py`. The rest of `docs/research/` is open to both sides: it holds the Epic Fight API notes that gameplay agents work from
- any particle type, sound event or `sounds.json`
- the animation, particles, visual effects and sound of Black Flash, Flow, Zone and hit contact

**The gameplay rules of Black Flash, Flow, Zone and hit contact belong to the gameplay side, the Claude agents (decided by Nikita on 2026-12-20).** That covers when a hit counts, damage, meters, timers and synchronization: the server verdicts, timings and sync of rule 4, which are roadmap milestones M3 and M4. Event ids and asset ids are agreed between the two sides before either writes code that depends on them. Codex has not yet confirmed its side of this split.

**Exception: an intake pull request made under `docs/codex-intake.md`, as #22 was.** The agent that brings a delivery in may do three things in the reserved paths:

- add the delivered files; clips go to `animmodels/animations/biped/lab/` until they are reviewed
- run `tools/clean_animations.py` on them, which changes the text layout and no number
- add their registration lines at the end of `registry/SorceryAnimations.java`

It does not change existing clips or existing registrations. The hit windows in the new lines come from the delivery's manifest (`docs/codex-intake.md` section 3, timing row), or are measured by the intake agent and marked as a first guess when the manifest has none. A later change to them is made only after the author's in-game check (`docs/codex-intake.md` section 6) and is named in its pull request, so that Codex learns of it.

The `registry/` folder is shared. Claude owns `SorceryAttachments`, `SorceryEntities`, `SorceryItems` and `SorceryTags`; a new Claude registry class goes there under its own name.
