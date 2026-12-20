# EF:Sorcery — v0.1 Roadmap

As of Dec 15, 2026 for the plan. Step status and section 14 were updated on Dec 20, 2026, against main at commit `f593d19`.

> Exported from the Claude Doc of the same name. The live, editable copy (with its diagrams) is the Claude Doc; this file is a snapshot for the repo. Since Dec 20 this file is ahead of the Claude Doc: the status tables and the new rows of section 14 exist only here.

v0.1 ships in 9 milestones and about 43 one-session steps (estimate), built on Game Design v2, the two research guides and the work merged into the repo on Dec 14 and 15. Since Dec 15 the plan is worked with AI agents: they write each step as a pull request, and you decide, review, test in game and merge (section 2). Status on Dec 20: steps 0.1 to 0.3, 1.2 to 1.5, 5.1 to 5.6 and 7.1 to 7.4 are in main and pass the CI checks, and almost none of it has been played in game. Sections 4, 5, 9, 10 and 11 each have a status table under their step table.

**Contents**

1. [Start here](#mjms5yqqems.256): the answer and next steps
2. [How we work with AI](#mjms5yqqems.48179): roles, step loop, AI skills
3. [Milestone map](#mjms5yqqems.25320): build order at a glance
4. [M0 Finish setup](#mjms5yqqems.1637): housekeeping and checks
5. [M1 Foundation](#mjms5yqqems.3006): data, config, VFX win
6. [M2 Fight rules and CE](#mjms5yqqems.5392): tracker, feats, Buffer
7. [M3 Divergent Fist](#mjms5yqqems.8489): bare hands, Spark
8. [M4 Black Flash and Zone](#mjms5yqqems.10819): the headline feature
9. [M5 World and awakening](#mjms5yqqems.13944): mobs, relics, awakening
10. [M6 CE moves and ladder](#mjms5yqqems.16660): Guard, Rush, stages
11. [M7 Book and path choice](#mjms5yqqems.18986): book screen, tabs
12. [M8 Playtest and release](#mjms5yqqems.20698): balance, servers, files
13. [Reuse map](#mjms5yqqems.22060): what is already built
14. [Open questions](#mjms5yqqems.23324): 22 open decisions, each with a default
15. [Sources](#mjms5yqqems.24570): docs and files used

Related: [Game Design v2](https://claude.ai/artifact/VRq83NAsUnm9zWa2okAyC7) (source of truth) · [Epic Fight API & addons guide](https://claude.ai/artifact/8UnyJriTbMJt5ZmWwWQDx8) · [VFX guide](https://claude.ai/artifact/HMuhyiM4JQCvWpR7mzDzQG)

## 1. Start here

**Work each step with an AI agent: it writes the pull request, and you review, test in game and merge. Start by building main and playing the Divergent Fist clips, then step 0.3 sets the repo up for agents; the biggest risk, the bare-hand mixin, is tested early in 3.1.**

- **Status on Dec 20:** M0, most of M1 (1.2 to 1.5), M5 and M7 are in main, written by agents and merged by you on Dec 19 and 20. Next in the default order: step 1.1, then M2. Each of those milestones has a status table with what is in main and what each step still lacks.
- **New on Dec 15: the plan is worked with AI agents.** Section 2 says who does what and which AI skill each milestone trains. The game design and the step order did not change.
- **Order (default):** M0 setup → M1 foundation → M2 fight rules and CE → M3 Divergent Fist → M4 Black Flash and Zone → M5 world and awakening → M6 CE moves and ladder → M7 book UI → M8 release.
- **Why the headline comes early:** Black Flash and Zone (M4) come right after Divergent Fist, before relics and mobs. The debug command lets you play as a Sorcerer without the awakening loop, so the riskiest and most fun part is tested first.
- **On GitHub main since Dec 14 and 15 (built by CI since, not played in game):** the 10 Divergent Fist clips, their moveset and the `divergent_fist` preset (PR #1, merge 9d1e941); the item textures; this roadmap as `docs/roadmap-v0.1.md` and the research under `docs/research/`. README.md and ROADMAP.md were rewritten for this plan in PR #3 (merged).
- **Already drafted (unbuilt):** the VFX code with hit-stop, 3 screen-flash variants, Lodestone and own-code adapters and a settings screen, in project files `ef-sorcery/vfx/` and as a reference copy in `docs/research/vfx/`. Step 1.1 moves it into the mod.
- **Step size:** one coding session, about 1–3 hours (estimate). Each step's row is also the agent's brief: goal, code and APIs, done-criteria and a test on your PC.
- **Built and tested by CI, barely played.** Since step 0.3 GitHub Actions builds every pull request and runs the unit tests; since PR #21 it also checks the resource and data files and starts a server. In game you started main once on Dec 19, before PR #18: it launched with Epic Fight and the book opened. The "Test on your PC" checks stay yours; the newest full list is in the description of PR #18, and PR #20 adds the steps for its own changes.

**How to run a step:**

1. Brief a local Claude Code session in the repo: "Do step X.Y from the EF:Sorcery v0.1 roadmap on a new branch and open a pull request", plus that step's row and anything you decided since.
2. Let CI build the pull request (from step 0.3). A red build goes back to the agent.
3. Review it: does it do the step and nothing more? Ask about every line you can't explain.
4. Run `./gradlew runClient`, do the "Test on your PC" check, then merge and tick the step.

**Next steps:**

- [ ] Skim Start here, section 2, steps 0.3, 1.1, 3.1, 3.4 and the open questions in section 14 (10 min)
- [ ] Answer the 3 comments in Game Design v2 (5 min)
- [ ] Play main in game with the checklist in the description of PR #18 (parts A to E)
- [ ] Session 1: commit your local December work and `git pull` (PR #3 is merged; fix README.md and ROADMAP.md by hand if git asks), `./gradlew build`, then step 3.4: play each Divergent Fist clip (1–2 h)
- [x] Session 2: step 0.3, set the repo up for agents. In main; one click in GitHub settings is open, see the status table in section 4
- [x] Session 3: step 0.1. In main through #7 and #18
- [ ] Session 4: step 0.2, pre-coding checks. The answers are in `docs/checks.md` (#8); its three in-game checks (section 6) are open (15 min, estimate)
- [ ] Session 5: step 1.1, VFX quick win: Black Flash on a test command (1–2 h)

## 2. How we work with AI

**Agents do the typing and the reading; you own the decisions, the review and the game. Each milestone trains one skill of working with AI, so the learning comes with the work.**

| Who | Does |
| --- | --- |
| You | Decide design and scope, answer open questions, approve each brief, review each pull request, build and test in game, merge |
| Agents | Research the Epic Fight API; write code, tests and docs on a branch; open a pull request; fix CI failures and review comments; draft assets |
| CI (from step 0.3) | Builds and runs the tests on every pull request, so "unbuilt" stops being true |

**What always stays yours:**

- **Design calls:** an agent proposes options, you pick. The open questions in section 14 are yours.
- **The game:** agents can't play Minecraft, so every "Test on your PC" check is yours.
- **Merging:** nothing reaches `main` without your review. Uploads and releases are yours too.
- **Understanding:** before you merge, you can say in two sentences what the pull request changes and why. If you can't, ask the agent until you can.

**One AI skill per milestone:**

| Milestone | AI skill | What you practice |
| --- | --- | --- |
| M0 | Set up the workspace | `CLAUDE.md`, a CI build on every pull request, a review checklist (step 0.3) |
| M1 | Write a good brief | Goal, limits, done-criteria and test, before the agent starts |
| M2 | Tests as guardrails | The agent writes tests first (2.1, 4.1); you read the tests before the code |
| M3 | Review a diff | Use the checklist; ask about every unclear line |
| M4 | Debug with an agent | Reproduce, share logs, test one cause at a time |
| M5 | Run agents in parallel | Separate branches for mobs, loot and items, then choose the merge order |
| M6 | Design with AI | Ask for 2 or 3 options, pick one, write the decision down |
| M7 | Iterate with screenshots | Show the agent what you see; change one thing at a time |
| M8 | Automate the boring part | Changelog and release files from merged pull requests |

**Where agents run:**

- **Local Claude Code session in the repo:** best for code steps, because it can run `./gradlew build` and the tests. Needs your PC on.
- **Cloud agents in Claude:** research, docs, assets and code drafts. They can't build the mod, so CI from step 0.3 checks their pull requests.
- **One line per step in `docs/ai-notes.md`:** what worked or didn't with the agent. This is your learning log.

## 3. Milestone map

**Nine milestones run in one line, with one side branch: world and awakening (M5) needs only CE and feats, so it can move earlier if you want relics sooner.**

*Diagram: Black Flash comes right after Divergent Fist, before relics (v0.1 milestones · build order and dependencies)*

The main line runs top to bottom; M5 feeds the book (M7) but blocks nothing in M3, M4 or M6, because `/sorcery set path` lets you test as a Sorcerer without awakening.

## 4. M0 Finish setup

**Three sessions close the old M0, set the repo up for agents and answer the design doc's "verify before coding" list, so no later step stalls on a key clash, a crash or an unbuilt pull request. Do 0.3 first after the clip check: every later step then gets a CI build.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 0.1 Repo housekeeping | Finish old M0 steps 0.3 and 0.5 | `neoforge.mods.toml` author and issue URL are already set on main; README.md and ROADMAP.md are rewritten for this plan in PR #3; still to do: move dev-only mods to `runtimeOnly`, rename "mana" to cursed energy in code (the `SORCERY_MANA_INFUSE` slot) and in the mod description | `./gradlew build` is green; no "mana" left in code or the mod description | `runClient` opens a world; Epic Fight mode works; punch a zombie |
| 0.2 Pre-coding checks | Settle the design doc's section 13 list | Pick free default keys for Charge and Book (not N: Drawlade Counter and Epic Skills use it); read whether the Epic Fight menu API allows a button; add Great Swordsman to dev `runtimeOnly` | Answers written in a short `docs/checks.md` | Controls screen shows no conflict for the two keys; `/advancement grant @s only minecraft:nether/obtain_blaze_rod` and `minecraft:end/root` both work; game starts with Great Swordsman installed |
| 0.3 Set the repo up for agents | Agents know the project rules, and every pull request gets built | `CLAUDE.md`: mod id, package, Epic Fight 21.17.3, build and test commands, the known traps (ROADMAP.md and the trap notes in this doc), rules: branch and pull request, never push to `main`, no Epic Fight assets. A GitHub Actions workflow that runs `./gradlew build` and the tests on JDK 21 for every pull request. A pull request template with the review checklist. An empty `docs/ai-notes.md`. In GitHub settings, require the build check before merging (your click) | A test pull request shows a green build check | Ask an agent for a one-line change: the check runs and passes. Break the build on purpose: the check goes red |

**Status on Dec 20: all three steps are in main; one click of yours and three in-game checks are open.** "In main" means merged and green in CI. It does not mean played in game: only the start-up and the book screen were tried in game, once, on Dec 19. The gaps were read in the code of main at commit `f593d19`.

| Step | In main through | Gap to the row above |
| --- | --- | --- |
| 0.1 | #7, #18 | None in code: the dev-only mods are `runtimeOnly`, and no "mana" is left in `src/` or the mod description. `runClient` was not tried by an agent |
| 0.2 | #8 | Great Swordsman is not in `runtimeOnly`: it has no published jar, so that check is done by hand (`docs/checks.md` section 5). The three in-game checks of `docs/checks.md` section 6 are open |
| 0.3 | #4, #5, #6, #21 | The rules file for agents is `AGENTS.md`; `CLAUDE.md` points to it. CI has three checks since #21: `build`, `static-checks`, `server-start` (`docs/ci.md`). Requiring the checks before a merge is your click: the ruleset "Default" is switched off. The "break the build on purpose" test was not run |

- **Mod id is settled:** the repo uses `epicfight_sorcery` (package `com.sorcery.epicfightsorcery`). It sorts before "greatswordsman", so Great Swordsman's enum bug does not hit it; the start-up check in 0.2 confirms it.

## 5. M1 Foundation

**Five sessions build the plumbing every later step stands on: one player data store, its sync, a debug command, the config and the Sorcery skill slot, starting with a visible win.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 1.1 VFX quick win | See the Black Flash effect and its settings in your game | Copy `ef-sorcery/vfx/` (26 Java files) into `src/main/java`; rename package `com.example.efsorcery` to `com.sorcery.epicfightsorcery` and `SorceryVfx.MODID` to `epicfight_sorcery`; move its assets to `assets/epicfight_sorcery/`; call `SorceryVfx.init(modEventBus)`, and `SorceryClientSetup.init(modContainer)` from a client @Mod class; add Lodestone as an optional dependency with the lines in `LODESTONE.md` (pin 1.8.x, fill in the build number); add a test command that calls `SorceryNetwork.sendBlackFlash()` | Build is green with and without Lodestone; the command fires the effect | Run the command near a zombie: bolts, sparks, dark frame, shake, a 3-tick freeze. In Mods > EF: Sorcery > Config switch Effects renderer between Lodestone and own code; try particles 0, shake 0, dark frame off |
| 1.2 Player data | One saved store for all Sorcery state | NeoForge `AttachmentType` with a codec and `copyOnDeath()`. Saved: path, CE reserve, CE track steps, technique stage, feats, combat minutes per stage. Reset on death in `PlayerEvent.Clone`: Buffer, Flow, Spark, Zone | Data survives relog; death keeps progress and clears the four meters | Set values with 1.4's command, relog, die, check again |
| 1.3 Sync payload | Client sees what it must draw | One S2C payload (record + `StreamCodec`, own registrar "1"): path, Buffer, CE, stage, Divergent Fist flag; sent to self and to trackers (the 3.1 mixin runs on clients) | Client copy matches the server after join, change and respawn | Open a LAN world with a second client; both show the same state |
| 1.4 Admin and dev command | Read and set hidden values | `/sorcery inspect <player>` (design section 11) shows every hidden value; dev-only setters: `/sorcery set path`, `set stage`, `set ce`, `feat grant`, op level 2 | Inspect prints all fields | Run inspect and each setter in survival |
| 1.5 Config and skill slot | Every tunable number in one file; a home for Sorcery skills | `ModConfigSpec` with every key from design section 12 (defaults as listed, "Playtest" ones get a first guess); `SORCERY_TECHNIQUE` SkillCategory and SkillSlot enums via `registerEnumCls` plus `epicfight.skill_slot.*` lang keys | Config file appears with all keys; slot registers | Edit one value, reload, see it in inspect; game starts with Great Swordsman installed |

**Status on Dec 20: steps 1.2 to 1.5 are in main through #18; step 1.1 is not started.** "In main" means merged and green in CI. It does not mean played in game: only the start-up and the book screen were tried in game, once, on Dec 19. The gaps were read in the code of main at commit `f593d19`.

| Step | In main through | Gap to the row above |
| --- | --- | --- |
| 1.1 | Not started | The VFX code is still outside the build, in `docs/research/vfx/` |
| 1.2 | #18 | Buffer, Flow, Spark and the Zone timer are saved with the player, so they also survive a relog (question 15). The row's "CE reserve" is the saved `cursed_energy` value; the relic's reserve has no field yet (question 12) |
| 1.3 | #18 | The LAN test with a second client was not run |
| 1.4 | #18 | More subcommands than the row lists: `set buffer`, `set flow`, `set spark`, `set zone`, `feat revoke`, `debug fill`, `reset`, `config` |
| 1.5 | #18 | No `hud.bookIconPosition` key: the icon's corner is a constant in code. "See it in inspect" is `/sorcery config`. No config screen. The slots are `SORCERY_CE_INFUSE` and `SORCERY_TECHNIQUE` |

- **Use prefixed enum names** like `SORCERY_TECHNIQUE`: the docs' slot example (PASSIVE4, PASSIVE5) now crashes.
- **Keep CE out of Epic Fight's skill data:** it is cleared on unequip, never saved, and the server trusts client values.

## 6. M2 Fight rules and Cursed Energy

**Seven sessions give CE its rules: what counts as a real fight, how feats are granted, how CE flows in and how the Buffer charges and spends.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 2.1 CE math with tests | All CE numbers in plain Java, proven by tests | `CeModel` with no Minecraft imports: gain on hit dealt and taken, slow regen out of combat, Buffer charge speed in and out of combat, leak, armor curve (100% at 7 points, straight line to 30% at 20); JUnit tests. Decide the relic's permanent CE reserve here: (a) a one-time grant of N cursed energy, or (b) a floor or capacity that cursed energy returns to (open question 12, review finding X-7) | `./gradlew test` is green; armor tests hit 11 ≈ 78%, 12 ≈ 73%, 15 ≈ 57% | Nothing in game: tests only |
| 2.2 Combat tracker | One answer to "is this a real fight?" | Server class: hostile mob that hit you and is near; players never count; `sorcery:feat_excluded` entity tag; spawner and farm mobs flagged at spawn (`FinalizeSpawnEvent` spawn type into an entity attachment); no creative or peaceful. Counts combat time per stage | Inspect shows "in combat" and the minute counters | Stand AFK near a zombie that never hit you: no time counts. Get hit: it counts. A spawner zombie: never counts |
| 2.3 Feat framework | Feats granted once, from real fights only | Feat registry (ids), grant-once into 1.2 data, toast and sound, list of done and "???" for the book, gates read from config (design section 9) | `/sorcery feat grant` and a real trigger both grant once | Grant a test feat twice: one toast only; inspect lists it |
| 2.4 CE gain live | CE comes from fighting | Global hooks in the mod constructor: `DELIVER_DAMAGE_POST` (gain = min(final damage, target health)), `TAKE_DAMAGE_POST`, `KILL_ENTITY`; regen out of combat per tick; armor multiplier from `player.getArmorValue()`; Sorcerers only | CE rises on hits, less on hits taken | Punch a zombie bare-handed, then in a full diamond set: gain drops to about 30% |
| 2.5 Buffer HUD bar | The one always-visible HUD element | `RegisterGuiLayersEvent`, `registerAbove(VanillaGuiLayers.HOTBAR, …)`, copy the stamina bar look (`BattleModeGui.java:63-93`) | Bar shows for Sorcerers only | Bar sits next to the hotbar; hidden for a Human and with F1 |
| 2.6 Charge key and charged hit | Charge while moving, spend all on one hit | `KeyMapping` (key from 0.2, `KeyConflictContext.IN_GAME`); client sends pressed and released only, the server charges (faster in combat); Buffer leaks slowly; next melee hit spends it all via `attachDamageModifier(ValueModifier.multiplier(x))` in `DELIVER_DAMAGE_PRE` | Charged punch hits harder and empties the Buffer | Hold the key while sprinting: no slowdown. Punch: clearly bigger hit. Wait: the bar leaks |
| 2.7 Weapons and death rules | Fists stay the best CE carrier | Weapon charged hit: higher cost, weaker effect, extra durability loss; extra CE if the item is unbreakable. Confirm the 1.2 death reset | Sword charge costs more and hits less than a fist charge | Compare fist vs sword charged hits; die with a full Buffer and check it is empty on respawn |

- **Trap, verified in code:** `setModifiedDamage` on damage events is never read. Always use `attachDamageModifier`.
- **All Epic Fight entity hooks are server side** and fire only for Epic Fight attacks.

## 7. M3 Divergent Fist base

**Four sessions make a Sorcerer's bare hands into Divergent Fist, add the delayed second impact and the first ladder stage, Spark; the clips and the preset are already on main, so M3 starts with the clip check in 3.4.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 3.1 Bare hands become Divergent Fist | The riskiest step: prove the mixin route | The `epicfight_sorcery:divergent_fist` preset (category FIST, Divergent Fist moveset) is already on main in `SorceryItemPresets`. Still to write: mixin at RETURN of `LivingEntityPatch.getHoldingItemCapability` that returns it for a Sorcerer's empty main hand; `CHANGE_INNATE_SKILL` listener; flag synced by 1.3; refresh with `changeWeaponInnateSkill` and `updateHeldItem`. Sketch in `docs/research/bare-hand-divergent-fist.md` | A Sorcerer's empty main hand uses the Divergent Fist moveset; a Human is unchanged | Sorcerer with an empty hand and with a torch: Divergent Fist. A sword in the offhand still takes over. A second LAN client sees the same stance |
| 3.2 Delayed second impact | The technique itself | When a Divergent Fist hit lands (`DELIVER_DAMAGE_POST`), schedule a server task after `divergent.delaySeconds` (0.3 s = 6 ticks): second CE impact on the same target plus a stun; hit particle and sound | Second impact lands about 0.3 s later and stuns | Use `/sorcery set stage control` to force it on; punch a zombie: two beats, the zombie flinches |
| 3.3 Spark meter and Spark stage | The technique fires by itself, weak | Hidden Spark meter filled by danger (low HP, outnumbered, a stronger enemy); full meter makes the next hit trigger the technique, then it resets. Feat "first full Spark meter" unlocks the Spark stage (2.3) | Spark fills only in danger and fires once per fill | Fight 3 zombies at low HP: inspect shows Spark filling, then one auto Divergent Fist |
| 3.4 Divergent Fist clips in game (do first) | Check the 10 ported clips before building on them | On main since Dec 14 (PR #1, merge 9d1e941): clips in `assets/epicfight_sorcery/animmodels/animations/biped/`, `SorceryAnimations`, `SorceryMovesets`; timings are measured starting values; `tools/test-datapack` binds the preset to a stick | Every clip plays; the stick combo runs; timing fixes noted | `/epicfight animator play @s epicfight_sorcery:biped/combat/divergent_fist_auto_1`, then the rest, with the checklist in `docs/animations.md` section 4 |

- **If 3.1 fails:** cancelling `COMBO_ATTACK` swaps attacks only; stance, guard, reach and the innate skill stay vanilla. Decide with that fallback before building on top.
- **Keep the mixin check cheap:** it runs every tick and every frame.
- **New clips without Blender are optional:** `tools/anim-synth/synth_anim.py punch` writes a pose JSON; the ported clips come first.
- **Animation licence:** never ship Epic Fight's animation files or edits of them; author your own poses.

## 8. M4 Black Flash and Zone

**Six sessions build the headline: the Flow meter, the Black Flash hit with its effect, the Zone and the timing ring that chains more Black Flashes.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 4.1 Flow meter | Reward a clean rhythm of hits | Server meter, maths in plain Java with tests (like 2.1): hit landed fills; hit taken cuts by `flow.lossPerHpFraction` 1.8 (a ⅓ HP hit costs 60%); Epic Fight dodge +5%; 3 s grace, then −5% per second. First full meter = feat that unlocks Black Flash (CE step 4) | Tests green; inspect shows Flow move as designed | Chain clean hits on a zombie: Flow rises. Take a hit: big drop. Stand still 3 s: it starts to drain |
| 4.2 Black Flash hit | Full Flow turns the next fist hit into a Black Flash | `DELIVER_DAMAGE_PRE`: if Flow is full and `getDamageSource().getAnimation()` is a Divergent Fist attack, `attachDamageModifier(ValueModifier.multiplier(x))`, `attachImpactModifier`, `setStunType(StunType.LONG)`. `DELIVER_DAMAGE_POST`: `SorceryNetwork.sendBlackFlash()` from 1.1 plus a `BLACK_FLASH` HitParticleType; reset Flow. The 3 screen-flash variants (attacker, victim, players within 24 blocks) are already in `ScreenFlash` and `BlackFlashFx` | Black Flash fires only from full Flow, deals big damage, plays the 1.1 effect | Fill Flow, punch: black-red flash, shake, big damage; Flow back to 0. A second LAN client sees the victim or nearby variant |
| 4.3 Zone skill | 7.2 s of Zone after a Black Flash | Timed skill in the `SORCERY_TECHNIQUE` slot modelled on `RevelationSkill` (DURATION, `setDurationSynchronize`); `ZoneStatePayload` on and off plus resend in `PlayerEvent.StartTracking`; `ZoneAuraFx`, pulsing vignette; Zone style picked by a custom predicate; ends on time or death | Zone starts on Black Flash and ends after 7.2 s | Land a Black Flash: embers, vignette, ends on time. A second client walking up later still sees the aura |
| 4.4 Zone ring and chains | Timing ring chains more Black Flashes | Client draws a ring closing on the crosshair each beat (100 BPM = 0.6 s); the server judges in ticks: hit within `zone.ringWindowSeconds` 0.15 s (3 ticks) of the mark = chained Black Flash, +2.4 s, up to 4 chains | Chains work and cap at 4 | Hit on the mark 4 times: Zone stretches to 16.8 s. Repeat on a LAN world with a second PC to feel real ping |
| 4.5 Weapon Black Flash and Yuta egg | Weapons work, weaker; rare weapon break | Weapon Black Flash uses a lower multiplier; a chance to break the weapon makes the hit count as a full fist Black Flash (break chance is open question 3) | Weapon Black Flash is weaker; a break gives full power | Black Flash with a wooden sword many times; check the break rate and damage |
| 4.6 Feel pass | The hit feels heavy | Hit-stop is in the VFX code (`HitStop`: Epic Fight `pauseAnimator` HARD\_PAUSE on attacker and target, 3 ticks, called from `sendBlackFlash`), so only its length is tuned here; red Zone trail via `addTrailInfoModifier` (fist trails may need joint `Tool_R`/`Tool_L` on the animation); no combat music in v0.1, `CombatMusic.ENABLED` stays false | Hit-stop length chosen; trail visible on fists | Compare Black Flash at 2, 3 and 4 ticks of hit-stop; check the trail on fists; no music plays |

- **The client only draws.** The server decides every Black Flash and every ring hit, so nobody can fake one.
- **No combat music in the first release** (your call on Dec 14). The music code stays in the VFX files, switched off.

## 9. M5 World and awakening

**Six sessions add the way in: Cursed mobs that always drop one Cursed Relic, and the three-step awakening from Human to Sorcerer.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 5.1 Cursed Relic item | The relic exists and can be eaten | Item `cursed_relic` with `FoodProperties.alwaysEdible()`; its model and the 4 animated talisman stages are already in the repo (`assets/epicfight_sorcery/`, model on stage 2 `cursed_relic_talisman_2_stirring`); Human eats: small permanent CE reserve (one charged hit), once only (the reserve is not built yet and waits for step 2.1: open question 12); Sorcerer can't eat it (open question 2) | Eating works once per player | `/give` two relics as a Human: the first sets "Relic eaten: yes" in inspect (the reserve waits for step 2.1, open question 12), the second does nothing; as a Sorcerer it can't be eaten. The icon animates in the hotbar |
| 5.2 First Cursed mob | One cursed variant that fights in Epic Fight style | `cursed_zombie` extends Zombie; patch extends `ZombiePatch` via `EpicFightEventHooks.Registry.ENTITY_PATCH`; armature and patched renderer; stronger attributes, a buff; visible aura (reuse `EmberParticle` in another colour); spawn egg; entity tag `sorcery:cursed_mobs` | It spawns from an egg and fights with Epic Fight animations | Spawn one: aura visible, hits harder than a zombie, Epic Fight attacks |
| 5.3 Relic drop | Always exactly one relic | Global loot modifier keyed on `sorcery:cursed_mobs` with `killed_by_player`, in `data/neoforge/loot_modifiers/global_loot_modifiers.json` (not `data/forge/`) | Every kill drops exactly 1 | Kill 10 with a Looting III sword: exactly 10 relics |
| 5.4 More Cursed variants | Cover the v0.1 mob list | Repeat the 5.2 pattern; which mobs are in v0.1 is open question 4 | Each listed mob has a variant | Spawn each one and fight it |
| 5.5 Natural spawning | First Cursed mob after about 1–2 h | On a vanilla hostile's spawn, roll `cursedMob.chanceWorld`, or `chanceStructures` when inside a dungeon, mineshaft or ancient city (`structureManager().getStructureWithPieceAt`), then convert to the variant. This approach is a proposal to confirm | Chances come from config | Set a high debug chance and see conversions; then a normal survival run with the real chance |
| 5.6 Awakening | Human to Sorcerer in three steps | After eating a relic, a kill of any hostile mob at ≤ ½ HP with your own melee killing blow sets path Sorcerer and gives Reinforcement (more fist damage via `MODIFY_ATTACK_DAMAGE`); toast, sound, a small flash | The full loop works in survival | New world as Human: kill a Cursed mob, eat the relic, drop to half HP, kill a zombie: you awaken and the Buffer bar appears |

**Status on Dec 20: all six steps are in main through #18; the relic's CE reserve is the one promised part that is not built.** "In main" means merged and green in CI. It does not mean played in game: only the start-up and the book screen were tried in game, once, on Dec 19. The gaps were read in the code of main at commit `f593d19`.

| Step | In main through | Gap to the row above |
| --- | --- | --- |
| 5.1 | #18, #20 | Eating sets only the "Relic eaten" flag. The CE reserve is not built and waits for step 2.1 (question 12). A refused relic stays whole and is blocked for 3 seconds (question 19) |
| 5.2 | #18 | The aura is a vanilla dust particle, not `EmberParticle`. The tag is `epicfight_sorcery:cursed_mobs`, not `sorcery:cursed_mobs`. Strength numbers: question 21. Vanilla despawn, sunlight and baby rules apply (question 16) |
| 5.3 | #18 | None found in code. The Looting test was not run |
| 5.4 | #18 | None: zombie, husk, skeleton and spider, the default of question 4 |
| 5.5 | #18 | "Inside a dungeon" is read as "the mob came from a monster spawner"; mineshaft and ancient city are checked by structure. `chanceWorld` is 0.005 and `chanceStructures` is 0.2 |
| 5.6 | #18 | A title on screen, not a toast. "The Buffer bar appears" waits for step 2.5. A spawner mob counts for the kill (question 17). For Reinforcement, "fists" means "main hand empty" (question 18) |

- **Cursed mobs use own entity types,** not tags on vanilla mobs: the patch is built before saved tags load, so a tag branch may never match.
- **Spawner question:** spawner mobs never count for feats (2.2), but Cursed mobs should be common in dungeons. See open question 5.

## 10. M6 CE moves and the technique ladder

**Five sessions finish both tracks: CE Guard and CE Rush on the CE track, and Control, Mastery and Maximum on the Divergent Fist ladder.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 6.1 CE Guard | Spend the Buffer to cut blocked damage | On an Epic Fight block, spend the Buffer and lower the damage; armor rule applies. Hook: HIGH/LOW priority pair on `LivingIncomingDamageEvent` around Epic Fight's guard (Drawlade Counter pattern). Feat: survive, while blocking, a hit worth more than ½ HP (`guard.feat.hpFraction`) | Blocked hits cost Buffer and hurt less after the feat | Block a Vindicator at low HP with a full Buffer: less damage, Buffer empties; the feat toast fires |
| 6.2 CE Rush | Charged dash attack, no new key | Detect the Divergent Fist dash attack (second-to-last combo entry) in `DELIVER_DAMAGE_PRE`; with a charged Buffer: longer, faster (play speed or root motion, untested), CE damage. Feat: dodge, then land a hit within 1 s while 3+ enemies are near | Shift + attack with a Buffer rushes further and harder | Dash attack with and without a Buffer; trigger the feat in a group of 3 zombies |
| 6.3 Control stage | Fire the technique on purpose | Overcharge: keep holding Charge past a full Buffer to fire Divergent Fist; overcharged second impact pierces block (runtime tag `GUARD_PUNCTURE`). Gate: 5 Spark kills OR 60 combat minutes (open question 1) | Overcharge fires on demand; pierces a block | Overcharge into a blocking Vindicator: the impact goes through |
| 6.4 Mastery stage | Overcharge fits into combos | Shorter, cheaper Overcharge. Feat: one series CE Rush → charged hit → Overcharged Divergent Fist (a short server-side sequence tracker). Gate: "Into Fire" AND any Cursed mob killed, OR 60 min in Control | The combo is detected and unlocks Mastery | Use `/advancement grant` and `/sorcery set stage control`, then do the combo |
| 6.5 Maximum stage | The delayed impact becomes a wave | Second impact hits every mob in a radius around the target. Feat: kill a Cursed mob without taking a hit. Gate: "The End?" OR 120 min in Mastery | Wave hits a group | Punch one zombie in a group of 4: all take the impact |

**Status on Dec 20: step 6.1 is written and waits in a draft pull request; steps 6.2 to 6.5 are not started, because each one needs a step of M2 or M3 that is not in main.** Nothing of M6 has been played in game. Since your decision of Dec 20 the whole milestone is delivered as one pull request: #28 is that pull request, the later steps are added to it, and when all five steps are written and green it is shown to you first and merged on your word.

| Step | State | Gap to the row above, or what the step waits for |
| --- | --- | --- |
| 6.1 | Draft pull request [#28](https://github.com/NikKonakov/EF-Sorcery/pull/28) | Epic Fight's block already stops all of the hit's damage, so there is no blocked damage to cut. CE Guard pays the stamina of the block from the Buffer instead (your decision of Dec 20, settled as 23 in section 14). A Sorcerer can guard with bare hands, a plain item or a tool through a placeholder (`cemoves/BareHandGuard`) that plays Epic Fight's own greatsword guard clips until the two-arm cross guard clip exists (question 24); a Human still needs a weapon Epic Fight can guard with. Daggers, bows, crossbows, tridents and shields are left as Epic Fight has them. While a Sorcerer can guard in battle mode, the right mouse button does not use the held item (`client/GuardUseBlocker`); vanilla mode gives eating and placing back. `/sorcery debug guard` shows in chat whether a block can start and what CE Guard paid. A Sorcerer is given Epic Fight's Guard skill by the mod; a Human has to learn it. The armor rule is not applied yet and waits for the armor curve of step 2.1 (#29). No toast: the feat shows through the "!" icon and the book until step 2.3 builds the feat framework. The feat does not check for spawner mobs or the exclusion tag, which come with step 2.2 (#30) and step 2.3 (question 25). These parts are connected in this pull request once milestone M2 is in main. For testing, `/sorcery cestep unlock ce_guard` opens the step without the feat |
| 6.2 | Not started | Step 2.6: the charged hit decides how a Buffer is spent on a hit, and CE Rush is that hit on the dash attack. Step 3.1: until bare hands use Divergent Fist, the dash attack exists only on the test stick. Its feat needs step 2.2's answer to "which enemies are near" |
| 6.3 | Not started | Step 2.6 (the Charge key that Overcharge extends), step 3.2 (the second impact that Overcharge fires) and step 3.3 (the Spark kills its gate counts) |
| 6.4 | Not started | Steps 6.2 and 6.3: its feat is one series of CE Rush, a charged hit and an Overcharged Divergent Fist |
| 6.5 | Not started | Step 3.2: the wave is the second impact in a radius. Its feat and gate need the combat rules of step 2.2 |

- **Gates live in config** (design section 7), so modpack authors can swap in their own advancements and times.
- **Times count only in real combat** (2.2): AFK earns nothing.

## 11. M7 Book and path choice

**Four sessions build the book: its own screen with four tabs, the path choice cards and the three ways to open it.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 7.1 Book screen shell | An own screen, not tied to Epic Fight updates | `Screen` subclass with tabs Path, CE, Technique, Feats; tab sprites are in the repo at `assets/epicfight_sorcery/textures/gui/sprites/book/` (`blitSprite`); opens on the Book key from 0.2 | The key opens and closes the book | Open it in survival; switch all four tabs; GUI scale 1 to 4 |
| 7.2 Path tab | Choose Sorcerer or Human; Heavenly Restriction locked | Three cards; nothing on first join; Human is the default; picking Sorcerer starts awakened (Reinforcement, no stage); a server packet sets the path, the server checks it | A new player can pick once | New world: open the book, pick Sorcerer: the Buffer bar appears; Heavenly Restriction can't be picked |
| 7.3 CE, Technique and Feats tabs | All progress in one place | CE steps open and locked; Divergent Fist stat circle (Power D, Speed C, Range E, Cost B, Precision D, Mastery A, Potential B, colours from design section 8) and the ladder stage; done feats plus "???" | Tabs match inspect | Compare each tab against `/sorcery inspect` after granting a few feats |
| 7.4 Ways in | Open the book from three places | Inventory tab button; "!" icon (`new_badge.png`) only when something is new, position from `hud.bookIconPosition`; Epic Fight menu button only if 0.2 found it possible | All entry points open the book | Earn a feat: "!" appears, opening the book hides it; inventory button works |

**Status on Dec 20: all four steps are in main through #9, #18 and #20.** "In main" means merged and green in CI. It does not mean played in game: only the start-up and the book screen were tried in game, once, on Dec 19. The gaps were read in the code of main at commit `f593d19`.

| Step | In main through | Gap to the row above |
| --- | --- | --- |
| 7.1 | #9, #18 | None found in code. You opened the screen once in game on Dec 19; GUI scales 1 to 4 were not tried |
| 7.2 | #9, #18 | "The Buffer bar appears" waits for step 2.5. Picking Human uses up the one-time choice (question 13). A Human who never used the cards can pick Sorcerer later, also after a relic (question 14) |
| 7.3 | #9, #18, #20 | The feat list is the stand-in `book/BookFeats` until step 2.3 builds the feat registry (question 20) |
| 7.4 | #9, #18, #20 | The "!" icon shows the book key and cannot be clicked. Its corner is a constant, bottom right. Since #20 it shows from the first login (question 22). No Epic Fight menu button: Epic Fight has no API for one (`docs/checks.md` section 3). The inventory tab exists only in the survival inventory |

- **Sorcery book item:** the eye book texture (9.6 s eye cycle) and a `sorcery_book` model are in the repo, but the design doc names only a screen. Whether a held book item exists too is open question 7.

## 12. M8 Playtest and release

**Three sessions turn the build into v0.1: tune the "Playtest" numbers, check compatibility and servers, and prepare the release files.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 8.1 Balance pass | Fill every "Playtest" value in config | CE gain and regen, Buffer leak and charge speed, weapon efficiency, Cursed mob chances (first one after about 1–2 h). Fixed test fights: 5 zombies, a Vindicator, an Iron Golem, as Sorcerer and as Human | Each value has a number and a one-line reason | Play the three fights on both paths; if Sorcerer clearly wins, note it for the "weaker start" fallback |
| 8.2 Compatibility and servers | Works beside other addons and on a server | `./gradlew runServer`: client-only classes never load on the dedicated server; animation JSON ships in the jar. Test with Great Swordsman and one more Epic Fight addon | No crash; effects show for all players | Dedicated server plus 2 clients: Black Flash, Zone aura and the book work for both |
| 8.3 Release files | v0.1 ready to upload | Version number, changelog, credits file, licence (copying Epic Fight code makes the mod GPL-3.0), screenshots. Remove the lab clips: every file under `animmodels/animations/biped/lab/` and every `LAB_` accessor in `SorceryAnimations` (`docs/codex-intake.md`, section 7) | Release jar builds and holds no `biped/lab` clip; files are ready | Install the jar in a clean modpack, play 15 minutes |

- **Uploading to CurseForge or Modrinth is yours to do:** it is a public post. v0.1 ships without music; if Lodestone support ships, list it as an optional dependency.

## 13. Reuse map

**Much of v0.1 is already drafted: the Divergent Fist clips and textures are on GitHub main and the VFX code waits in project files. What is in main is built by CI; none of it has been played in game beyond one start-up on Dec 19.**

| What exists | Where | Used in | State |
| --- | --- | --- | --- |
| Divergent Fist: 10 clips, `SorceryAnimations`, `SorceryMovesets`, the `divergent_fist` preset, a stick test datapack | Repo main (PR #1, merge 9d1e941, Dec 14) | 3.1, 3.4 | Built by CI as part of main; not played in game |
| VFX code: bolts, embers, shake, 3 screen-flash variants, 3-tick hit-stop, Zone aura, sync payloads, Lodestone and own-code adapters, settings screen, music code (off) | Project files `ef-sorcery/vfx/` (26 Java files); reference copy in repo `docs/research/vfx/`, outside the build | 1.1, 4.2, 4.3, 4.6, 5.2 | Syntax-checked only; expect small fixes on first build |
| Lodestone setup lines | `LODESTONE.md` next to the VFX code | 1.1 | Lodestone build number still to fill in |
| Item textures: eye book (9.6 s eye cycle), talisman in 4 curse stages, models and names | Repo `src/main/resources/assets/epicfight_sorcery/` | 5.1, 7.1 | Approved Dec 13. `cursed_relic` is registered (step 5.1); the book has no item (question 7) |
| Book tab sprites and the "!" badge | Repo `assets/epicfight_sorcery/textures/gui/sprites/book/` | 7.1, 7.4 | Ready |
| Bare-hand mixin sketch | Repo `docs/research/bare-hand-divergent-fist.md` | 3.1 | Read from code, not tested in game |
| Epic Fight API notes with file:line references | Repo `docs/research/notes/` (r1–r8) | All code steps | Read at Epic Fight 21.17.3, commit 48910370 |
| Animation synthesis script and a sample punch | Repo `tools/anim-synth/` | Optional new clips | Round-trip tested on 269 files; not tested in game |
| Texture generator scripts | Repo `tools/textures/` | Texture changes | Run with `--modid epicfight_sorcery` |
| Short plan: roles, step loop, AI skills, traps | Repo `ROADMAP.md` | Every session | Rewritten Dec 15 in PR #3 (merged); step detail stays in this doc (`docs/roadmap-v0.1.md`) |

## 14. Open questions

**Twenty-two questions are open; each has a default, so no step waits on them, and each names the step it changes. Questions 13 to 22 are choices the code in main already made: their default is what main does today, so say only what you want changed. Questions 24 and 25 are choices of step 6.1, whose pull request is not merged yet. What is settled is listed below the table.**

| # | Question | Default until you decide | Step | From |
| --- | --- | --- | --- | --- |
| 1 | Keep the combat-time fallback for ladder stages, or advancements only? | Keep combat time | 6.3–6.5 | Design doc comment |
| 2 | Sorcerer can't eat a relic, so it isn't wasted: keep? | Keep: can't eat | 5.1 | Design doc comment |
| 3 | How often does a weapon break on Black Flash? | About 5%, in config | 4.5 | Design doc comment |
| 4 | Which vanilla mobs get a cursed variant in v0.1? | Zombie, husk, skeleton, spider | 5.4 | Roadmap |
| 5 | Do spawner-spawned Cursed mobs drop relics and count for feats? | Drop relics, don't count for feats | 5.5 | Roadmap |
| 7 | Is the Sorcery book also a held item, or only a screen? | Screen only in v0.1; texture and model kept | 7.1 | Roadmap |
| 8 | At full Flow, is every next fist hit a Black Flash, or is there a chance or timing? | Every next landed Divergent Fist hit | 4.2 | Roadmap |
| 9 | How is "a stronger enemy" measured for the Spark meter? | Max HP above the player's | 3.3 | Roadmap |
| 11 | Do the 4 talisman stages mean anything in game (for example, a stronger mob drops a later stage), or are they looks only? | Looks only; every relic shows stage 2 | 5.1, 5.3 | Texture notes |
| 12 | What is the relic's permanent CE reserve: a one-time grant of cursed energy, or a floor or capacity that cursed energy returns to? And does a Sorcerer who chose the path in the book get it too? | Decide with the CE maths of step 2.1; until then a relic sets only the "eaten" flag and nobody has a reserve | 2.1, 5.1 | Review rounds 1 and 2 (X-7) |
| 13 | Does confirming the Human card use up the one-time path choice? | Yes (`book/SorceryBook.java`) | 7.2 | Code in main; review 9-S5 |
| 14 | May a Human who never used the cards pick Sorcerer in the book at any time, also after eating a relic? That skips the half-health kill | Yes, the book allows it (`book/BookRules.java`) | 5.6, 7.2 | Code in main; review X-12 |
| 15 | Do Buffer, Flow, Spark and the Zone timer survive leaving and joining the world? | Yes: saved with the player, cleared only on death (`data/SorceryData.java`) | 1.2 | Code in main; review 16-D2 |
| 16 | Do Cursed mobs despawn, burn in sunlight and spawn as babies like their vanilla twins? | Yes: the Cursed classes change none of these vanilla rules (`entity/`) | 5.2, 5.4 | Code in main; review 11-4 |
| 17 | Does a mob from a monster spawner count for the awakening kill? | Yes: the kill check does not look at how the mob spawned (`awakening/Awakening.java`) | 5.6, 2.2 | Code in main; review 15-3 |
| 18 | What counts as "fists" for Reinforcement? Row 3.1 counts a torch in hand as fists | Main hand empty; any item in the main hand, a torch too, switches the bonus off (`awakening/Reinforcement.java`) | 5.6, 3.1 | Code in main; review X-13 |
| 19 | How long is a refused relic blocked (for a Sorcerer, or a second relic)? | 3 seconds, and the relic stays whole (`item/CursedRelicItem.java`) | 5.1 | Code in main; review round 2 |
| 20 | Are the feats these seven: `ce_guard`, `ce_rush`, `black_flash`, `spark`, `control`, `mastery`, `maximum`? | Yes, as the book lists them (`book/BookFeats.java`), until step 2.3 builds the feat registry | 2.3, 7.3 | Code in main; review X-5 |
| 21 | How strong is a Cursed mob? | Health x2, damage x1.5, speed x1.1, Resistance I; all are config keys under `cursedMob` | 5.2 | Code in main; declared before only in the closed PR #11 |
| 22 | Does the "!" icon show from a player's first login, before anything is earned? Row 7.2 says "nothing on first join" | Yes since PR #20: a new player sees the "!" with the book key until the book is opened once | 7.2, 7.4 | PR #20; review 20-3 |
| 24 | May a Sorcerer block with bare hands? Epic Fight's guard needs a weapon with a guard clip; fists and the Divergent Fist moveset have none. Guard is also a skill the player learns from a skill book | Yes, and also with a plain item or a tool in the hand, so the block never stops because something is held (your messages of Dec 20). The guard you want is both forearms crossed in an X in front of the body (your message of Dec 20, with Itadori's guard against Choso as the reference); that clip is the presentation side's to make. Until it exists, a placeholder plays Epic Fight's greatsword guard, the closest shipped clip: both forearms up, hands meeting in front of the face. A Human cannot guard bare-handed. A Sorcerer is given Epic Fight's Guard skill when the guard slot is empty, with no command or skill book (your message of Dec 20: without it a Sorcerer could not block at all); a slot that holds another guard skill is left alone, and a Human still learns Guard the Epic Fight way (`cemoves/SorcererGuardSkill.java`) | 6.1, 3.1 | Step 6.1; `cemoves/BareHandGuard.java`; Epic Fight `GuardSkill.isHoldingWeaponAvailable` |
| 25 | Which blocked hit earns the CE Guard feat? Row 6.1's test says "at low HP", which would fit current health | A hit from a hostile mob worth more than `guard.feat.hpFraction` of maximum health, measured before armor, outside creative and peaceful. A mob from a spawner counts until step 2.2 flags such mobs (`cemoves/CeGuard.java`) | 6.1, 2.2 | Step 6.1 |

**Settled:**

- **6 Mod id:** `epicfight_sorcery`, as in the repo. It sorts before "greatswordsman", so the enum bug does not apply.
- **10 Combat music:** none in the first release (your call on Dec 14); the code stays in, switched off.
- **23 What CE Guard does:** the Buffer pays the stamina of every block first, in proportion, and the guard breaks only when Buffer and stamina are both used up (your call on Dec 20). Row 6.1 says a blocked hit hurts less, but in Epic Fight a block already stops all of the hit's damage and costs stamina, so there is no blocked damage to cut. A full Buffer pays for 3 stamina (`guard.staminaPerFullBuffer`, a first guess for the playtest). Not chosen: the Buffer is spent only on a block that would break the guard; the Buffer cuts the damage that gets past a held guard.

**Taken on Dec 19 as the defaults of review round 1.** You were told that day that these apply unless you say otherwise, and you have not changed them. They are in the code of main. One word from you changes any of them.

- **Book key:** B (`client/book/BookKeys.java`). Charge stays planned on Z (`docs/checks.md` section 2).
- **Cursed mobs on cursed ground:** `cursedMob.chanceStructures` is 0.2.
- **The "!" icon:** bottom right, lifted above Epic Fight's skill icon.
- **Skill slot name:** `SORCERY_CE_INFUSE`, renamed from `SORCERY_MANA_INFUSE`.
- **The relic's CE reserve:** decided with the CE maths of step 2.1 and not built until then. It stays open as question 12.

## 15. Sources

**This roadmap is built on three docs and the research files in the ef-sorcery project folder; the design doc wins wherever they differ.**

- [EF:Sorcery — Game Design v2](https://claude.ai/artifact/VRq83NAsUnm9zWa2okAyC7): v0.1 scope, every mechanic, config keys (sections 1–13) and its 3 open comments
- [Epic Fight API & addons guide for Sorcery v0.1](https://claude.ai/artifact/8UnyJriTbMJt5ZmWwWQDx8): hooks, the bare-hand route, Black Flash damage, CE storage, Cursed mobs, gaps and traps
- [VFX guide for EF: Sorcery](https://claude.ai/artifact/HMuhyiM4JQCvWpR7mzDzQG): Black Flash and Zone effects, hit-stop, the 3 flash variants, the Lodestone choice, player settings, music research
- [NikKonakov/EF-Sorcery](https://github.com/NikKonakov/EF-Sorcery): mod id, package and the Divergent Fist work merged in [PR #1](https://github.com/NikKonakov/EF-Sorcery/pull/1); a copy of this roadmap is `docs/roadmap-v0.1.md`
- [PR #3](https://github.com/NikKonakov/EF-Sorcery/pull/3): README.md and ROADMAP.md rewritten for the AI-assisted plan (open, Dec 15)
- Project files: `ef-sorcery/vfx/` (README.md, LODESTONE.md), `ef-sorcery/textures/README.md`, `ef-sorcery/epicfight-research/`
- Old roadmap summary (21 Nov 2026, in the EF:Sorcery project): source of the M0 leftovers in step 0.1
