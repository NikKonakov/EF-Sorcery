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

**Status on Dec 20: all seven steps, 2.1 to 2.7, are written and wait in one pull request, [#35](https://github.com/NikKonakov/EF-Sorcery/pull/35).** The author decided on Dec 20 to take a milestone as one pull request, so the six pull requests the steps were first opened as (#29 to #34) are closed unmerged; their descriptions still explain each step. Nothing of M2 has been played in game. The in-game test for the whole milestone is one list, in the description of #35.

| Step | State | Gap to the row above |
| --- | --- | --- |
| 2.1 | In #35. Step notes: closed [#29](https://github.com/NikKonakov/EF-Sorcery/pull/29) | None to the row: `ce/CeModel.java` with `CeModelTest` (44 tests, written before the code). The tests ran in the cloud session and run in the `build` check; `./gradlew test` on a PC was not run. The relic's reserve is decided as a level the pool returns to (question 12). The design doc leaves three numbers open that the maths needs, so they are new config keys with first guesses: a capacity, the price of a charge and the charge speed out of combat (questions 26 to 28). The strength of a charged hit is not in `CeModel` yet: step 2.6 adds it with its test |
| 2.2 | In #35. Step notes: closed [#30](https://github.com/NikKonakov/EF-Sorcery/pull/30) | The row's entity attachment is not needed: NeoForge already saves how a mob was spawned (`Mob.getSpawnType()`), and the tracker reads that. "Farm mobs" are only the mobs of a monster spawner or a trial spawner; a farm built on natural spawns cannot be told apart (question 30). A blocked or dodged attack starts a fight too, and any mob that attacks counts, not only the always-hostile ones (question 29). The tag is `epicfight_sorcery:feat_excluded` and ships empty. Combat time is counted for Sorcerers only. The awakening kill still accepts a spawner mob (question 17, unchanged). Since the author's review of Dec 20 the player's own client is told when a fight starts and ends (packet `epicfight_sorcery:combat_state`), and a Sorcerer sees the label "In combat" in the top left corner while it lasts (question 39) |
| 2.3 | In #35. Step notes: closed [#31](https://github.com/NikKonakov/EF-Sorcery/pull/31) | "A real trigger" does not exist yet: no feat of v0.1 has its trigger in main, so only `/sorcery feat grant` grants. The way in for a trigger is `FeatGrants.earn`; step 6.1 (#28) uses it for the CE Guard feat. A granted feat now also opens its CE step or technique stage (question 31). The framework reads no config key of its own: the numbers a feat checks (`guard.feat.*`, `rush.feat.*`, `ladder.*`) are read by the step that builds its trigger. The toast's sound is a vanilla stand-in. The book's list comes from the registry `feat/Feats.java`; the stand-in `book/BookFeats` is gone, which closes the gap in the row of step 7.3 |
| 2.4 | In #35. Step notes: closed [#32](https://github.com/NikKonakov/EF-Sorcery/pull/32) | `KILL_ENTITY` is not hooked: no CE rule uses a kill, because a killing blow already counts for the health it took. Only a hit on a mob that counts gives CE: a hostile kind of mob, or any mob you are fighting; never a cow, a player or a spawner mob (question 32). Since the author's review of Dec 20 a vanilla punch or swing outside battle mode gives CE by the same rules, through NeoForge's `LivingDamageEvent`. CE is gained in creative mode too, so the step can be tested there. Regeneration runs once a second, out of combat only, at two speeds: fast below the reserve and much slower from there to the capacity (question 38, the author's decision). The relic's reserve is live: eating a relic or becoming a Sorcerer fills the pool to it, which closes the gap in the row of step 5.1. Nothing on screen shows CE until step 2.5; read it with `/sorcery inspect` |
| 2.5 | In #35. Step notes: closed [#33](https://github.com/NikKonakov/EF-Sorcery/pull/33) | Reworked after the author's review of Dec 20, who found the first bar (a 5 by 20 upright strip showing only the Buffer) too small and unclear. Now two flat bars left of the hotbar, each up to 72 by 11 pixels with its own label: the cursed energy pool on top ("CE 57/100", violet, with the reserve marked on its frame) and the Buffer below ("Buffer 85%", blue) (questions 33 and 37). They are drawn with plain rectangles and the game's font, with no texture. Always on the left, also for a left-handed player, because Epic Fight's stamina bar and skill icons fill the right side. Their place is a constant in code: the mod has no client config yet. On a screen narrower than about 240 GUI pixels they shrink, lose their labels and at last are not drawn. With these bars, "the Buffer bar appears" in the rows of steps 5.6 and 7.2 becomes true |
| 2.6 | In #35. Step notes: closed [#34](https://github.com/NikKonakov/EF-Sorcery/pull/34) | The row says the hit is multiplied. It is added instead, after the author's review of Dec 20: a bare fist deals only a few points of damage, so doubling it did not show, and the same multiplier gave a sword far more than a fist. A full Buffer adds `buffer.chargedHitDamage`, 6, to a fist hit (question 34; it was 8 until the plain fist was made stronger, question 41), with `ValueModifier.adder` through `attachDamageModifier`. The key is mouse button 4, a side button, since the author found Z awkward in a fight (question 40); it works in and out of battle mode. When a charged hit lands, the player reads one line above the hotbar with the damage and what the Buffer added, as a stand-in for effects; `/sorcery debug hits` prints a chat line for every melee hit (`ce/HitReport.java`). A vanilla punch outside battle mode spends the Buffer too, through NeoForge's `LivingDamageEvent.Pre`, because Epic Fight's hook does not fire for it. A swing that hits several mobs gives the charge to the first one only. The leak runs once a second and only while the key is not held. Nothing tells the player the hit was charged except the damage and the emptied bar: the flash, sound and particles are the presentation side's. |
| 2.7 | In [#35](https://github.com/NikKonakov/EF-Sorcery/pull/35) | "Higher cost" is taken at the hit, not while charging: a weapon hit takes extra cursed energy from the pool, and if the pool cannot pay, the hit is weaker by the unpaid part (question 36). That needs two config keys the design doc does not have, `weapon.extraCeCost` and `weapon.unbreakableExtraCeCost`. A fist is whatever Epic Fight swings with fist moves: an empty hand, an item with no moveset such as a stick, and gloves (question 35). The extra wear goes through vanilla's own call, so Unbreaking lowers it and a sword at its last durability breaks. The death reset of step 1.2 is confirmed by reading the code and by a GameTest; the Charge key and the fight are forgotten on death too, the cursed energy pool is kept. Black Flash with a weapon and the weapon-breaking easter egg are step 4.5 |

- **Trap, verified in code:** `setModifiedDamage` on damage events is never read. Always use `attachDamageModifier`.
- **All Epic Fight entity hooks are server side** and fire only for Epic Fight attacks.

## 7. M3 Divergent Fist base

**Four sessions make a Sorcerer's bare hands into Divergent Fist, add the delayed second impact and the first ladder stage, Spark; the clips and the preset are already on main, so M3 starts with the clip check in 3.4.**

| Step | Goal | Code and APIs | Done when | Test on your PC |
| --- | --- | --- | --- | --- |
| 3.1 Bare hands become Divergent Fist | The riskiest step: prove the mixin route | Look at the stand-in `client/SorcererStance` in this step (question 48): the moveset brings the same stance as its idle, so the wind-up pose needs a clip of its own or goes. The `epicfight_sorcery:divergent_fist` preset (category FIST, Divergent Fist moveset) is already on main in `SorceryItemPresets`. Still to write: mixin at RETURN of `LivingEntityPatch.getHoldingItemCapability` that returns it for a Sorcerer's empty main hand; `CHANGE_INNATE_SKILL` listener; flag synced by 1.3; refresh with `changeWeaponInnateSkill` and `updateHeldItem`. Sketch in `docs/research/bare-hand-divergent-fist.md` | A Sorcerer's empty main hand uses the Divergent Fist moveset; a Human is unchanged | Sorcerer with an empty hand and with a torch: Divergent Fist. A sword in the offhand still takes over. A second LAN client sees the same stance |
| 3.2 Delayed second impact | The technique itself | When a Divergent Fist hit lands (`DELIVER_DAMAGE_POST`), schedule a server task after `divergent.delaySeconds` (0.3 s = 6 ticks): second CE impact on the same target plus a stun; hit particle and sound | Second impact lands about 0.3 s later and stuns | Use `/sorcery set stage control` to force it on; punch a zombie: two beats, the zombie flinches |
| 3.3 Spark meter and Spark stage | The technique fires by itself, weak | Hidden Spark meter filled by danger (low HP, outnumbered, a stronger enemy); full meter makes the next hit trigger the technique, then it resets. Feat "first full Spark meter" unlocks the Spark stage (2.3) | Spark fills only in danger and fires once per fill | Fight 3 zombies at low HP: inspect shows Spark filling, then one auto Divergent Fist |
| 3.4 Divergent Fist clips in game (do first) | Check the 10 ported clips before building on them | On main since Dec 14 (PR #1, merge 9d1e941): clips in `assets/epicfight_sorcery/animmodels/animations/biped/`, `SorceryAnimations`, `SorceryMovesets`; timings are measured starting values; `tools/test-datapack` binds the preset to a stick | Every clip plays; the stick combo runs; timing fixes noted | `/epicfight animator play @s epicfight_sorcery:biped/combat/divergent_fist_auto_1`, then the rest, with the checklist in `docs/animations.md` section 4 |

- **If 3.1 fails:** cancelling `COMBO_ATTACK` swaps attacks only; stance, guard, reach and the innate skill stay vanilla. Decide with that fallback before building on top.
- **Keep the mixin check cheap:** it runs every tick and every frame.
- **New clips without Blender are optional:** `tools/anim-synth/synth_anim.py punch` writes a pose JSON; the ported clips come first.
- **Animation licence:** never ship Epic Fight's animation files or edits of them; author your own poses.

**Status on Dec 20: steps 3.2 and 3.3 are written and wait in a draft pull request, [#36](https://github.com/NikKonakov/EF-Sorcery/pull/36), together with the Control stage of step 6.3; steps 3.1 and 3.4 are open.** The author reworded the first two ladder stages on Dec 20, after playing milestone M2 (question 51), so rows 3.2, 3.3 and 6.3 above no longer say what the code does where the table below says otherwise. Milestone M2 and step 6.1 went into main with [#28](https://github.com/NikKonakov/EF-Sorcery/pull/28) on Dec 20; #36 holds that main and shows only its own changes. Nothing of it has been played in game.

| Step | State | Gap to the row above |
| --- | --- | --- |
| 3.1 | Not started | The technique does not wait for it: steps 3.2 and 3.3 fire on a "fist" as milestone M2 defines it (question 35), an empty hand or an item Epic Fight swings with its fist moves. A Sorcerer's empty hand still uses Epic Fight's own fist moves, not the Divergent Fist moveset |
| 3.2 | In [#36](https://github.com/NikKonakov/EF-Sorcery/pull/36) | The second impact is scheduled in the player tick, not as a server task, and is delivered by `technique/DivergentFist.strike`: 4 damage of the mod's own damage type `epicfight_sorcery:divergent_fist`, then a short Epic Fight stun of 0.6 seconds (question 55). It also follows a vanilla punch outside battle mode. "Hit particle and sound" are vanilla's critical-hit sparks and sound, marked as stand-ins: the real ones are the presentation side's (question 60). The row's test command `/sorcery set stage control` works; so does `/sorcery set stage spark` |
| 3.3 | In [#36](https://github.com/NikKonakov/EF-Sorcery/pull/36), reworded by the author | There is no Spark meter. At Spark the technique fires when a fist hit puts a full Buffer into the blow (90% or more), and the hit spends all of it (questions 51 and 52). The feat is "the first such hit on a mob that is fighting you", and the technique fires on that very hit (question 56). The hidden Spark meter of the design doc, its three danger sources and question 9 are not built; the saved Spark value is unused (question 59) |
| 3.4 | Open: yours | The in-game clip check of `docs/animations.md` section 4. Nothing in #36 plays a Divergent Fist clip |
| 6.3 (Control stage only) | In [#36](https://github.com/NikKonakov/EF-Sorcery/pull/36), reworded by the author | Built here and not in milestone M6, because the author asked for the two stages together. At Control the technique fires the same way as at Spark and takes only a fifth of the Buffer, `divergent.controlBufferCost` (questions 51 and 54). Overcharge (charging past a full Buffer) and the block-piercing second impact of row 6.3 are not built. The gate is the row's: 5 kills by the second impact at Spark, or 60 minutes of real combat at Spark (question 57) |

- **Reinforcement and the second impact:** Epic Fight asks for an attacker's base damage for every damage a player causes, also for the second impact. `Reinforcement` skips it, so the impact is exactly `divergent.impactDamage` before the target's armor.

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
| 5.1 | #18, #20 | In main, eating sets only the "Relic eaten" flag. The CE reserve comes with step 2.4 (question 12). A refused relic stays whole and is blocked for 3 seconds (question 19) |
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

**Status on Dec 20: step 6.1 is in main. Pull request #28 was merged on your word of Dec 20, after you played its branch; it brought the branch of milestone M2 (#35) into main with it. Steps 6.2 to 6.5 are not started, because each one needs a step of M3; they come in a later pull request.** You played the branch of #28 on Dec 20 and reported on the guard, the cross and the stance; the last fixes (the guard facing straight ahead, the stance pose during the wind-up) were merged without a word from you on how they look.

| Step | State | Gap to the row above, or what the step waits for |
| --- | --- | --- |
| 6.1 | In main: pull request [#28](https://github.com/NikKonakov/EF-Sorcery/pull/28), merged on your word of Dec 20 | Epic Fight's block already stops all of the hit's damage, so there is no blocked damage to cut. CE Guard pays the stamina of the block from the Buffer instead (your decision of Dec 20, settled as 23 in section 14). A Sorcerer can guard with bare hands, a plain item or a tool through a placeholder (`cemoves/BareHandGuard`) that plays a temporary cross guard, a static pose computed by `tools/cross-guard/make_cross_guard.py`, until the animation owner's cross guard clips exist (question 24); a Human still needs a weapon Epic Fight can guard with. Daggers, bows, crossbows, tridents and shields are left as Epic Fight has them. While a Sorcerer can guard in battle mode, the right mouse button does not use the held item (`client/GuardUseBlocker`); vanilla mode gives eating and placing back. `/sorcery debug guard` shows in chat whether a block can start and what CE Guard paid. A Sorcerer is given Epic Fight's Guard skill by the mod; a Human has to learn it. Since Dec 20 the branch of #28 holds the branch of milestone M2 (#35) merged in, at your request, so the guard can be played together with the cursed energy bars; #28 was merged with that branch in it, which put milestone M2 into main at the same time. With M2 present the three missing parts are connected: the armor rule (the armor curve of step 2.1 scales what the Buffer pays), the feat framework of step 2.3 (the feat is granted through `FeatGrants.earn`, with the toast), and the opponent rules of step 2.2 (a mob from a spawner or on the exclusion tag does not earn the feat; question 25). For testing, `/sorcery cestep unlock ce_guard` opens the step without the feat |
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
| 7.3 | #9, #18, #20 | The feat list was the stand-in `book/BookFeats`; step 2.3 replaces it with the feat registry `feat/Feats.java` (question 20) |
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
| 12 | What is the relic's permanent CE reserve: a one-time grant of cursed energy, or a floor or capacity that cursed energy returns to? And does a Sorcerer who chose the path in the book get it too? | A level the pool comes back to fast, since step 2.1: out of combat, cursed energy below `ce.reserve` (30, one and a half full charges) regenerates back to it quickly, and above it only slowly (question 38). Eating a relic or becoming a Sorcerer fills the pool to it once. Every Sorcerer has it, also one who chose the path in the book. A Human who ate a relic holds it and cannot spend it. A one-time grant would be gone for ever after one charged hit. The rule is in `ce/CeModel.java`; it reaches the game with step 2.4 | 2.1, 2.4, 5.1 | Review rounds 1 and 2 (X-7); step 2.1 |
| 13 | Does confirming the Human card use up the one-time path choice? | Yes (`book/SorceryBook.java`) | 7.2 | Code in main; review 9-S5 |
| 14 | May a Human who never used the cards pick Sorcerer in the book at any time, also after eating a relic? That skips the half-health kill | Yes, the book allows it (`book/BookRules.java`) | 5.6, 7.2 | Code in main; review X-12 |
| 15 | Do Buffer, Flow, Spark and the Zone timer survive leaving and joining the world? | Yes: saved with the player, cleared only on death (`data/SorceryData.java`) | 1.2 | Code in main; review 16-D2 |
| 16 | Do Cursed mobs despawn, burn in sunlight and spawn as babies like their vanilla twins? | Yes: the Cursed classes change none of these vanilla rules (`entity/`) | 5.2, 5.4 | Code in main; review 11-4 |
| 17 | Does a mob from a monster spawner count for the awakening kill? | Yes: the kill check does not look at how the mob spawned (`awakening/Awakening.java`) | 5.6, 2.2 | Code in main; review 15-3 |
| 18 | What counts as "fists" for Reinforcement? Row 3.1 counts a torch in hand as fists | Main hand empty; any item in the main hand, a torch too, switches the bonus off (`awakening/Reinforcement.java`) | 5.6, 3.1 | Code in main; review X-13 |
| 19 | How long is a refused relic blocked (for a Sorcerer, or a second relic)? | 3 seconds, and the relic stays whole (`item/CursedRelicItem.java`) | 5.1 | Code in main; review round 2 |
| 20 | Are the feats these seven: `ce_guard`, `ce_rush`, `black_flash`, `spark`, `control`, `mastery`, `maximum`? | Yes. Since step 2.3 they are the feat registry (`feat/Feats.java`), and the book lists what the registry holds | 2.3, 7.3 | Code in main; review X-5 |
| 21 | How strong is a Cursed mob? | Health x2, damage x1.5, speed x1.1, Resistance I; all are config keys under `cursedMob` | 5.2 | Code in main; declared before only in the closed PR #11 |
| 22 | Does the "!" icon show from a player's first login, before anything is earned? Row 7.2 says "nothing on first join" | Yes since PR #20: a new player sees the "!" with the book key until the book is opened once | 7.2, 7.4 | PR #20; review 20-3 |
| 24 | May a Sorcerer block with bare hands? Epic Fight's guard needs a weapon with a guard clip; fists and the Divergent Fist moveset have none. Guard is also a skill the player learns from a skill book | Yes, and also with a plain item or a tool in the hand, so the block never stops because something is held (your messages of Dec 20). The guard you want is both forearms crossed in an X in front of the body (your message of Dec 20, with Itadori's guard against Choso as the reference); that clip is the presentation side's to make. Until it exists, a temporary cross is played (your message of Dec 20, "make a temporary cross", after Epic Fight's greatsword guard was tried and its hands only met): a static pose with both forearms crossed and a short recoil, computed from a pose table by `tools/cross-guard/make_cross_guard.py`. It is deleted when the real clips are in. A Human cannot guard bare-handed. A Sorcerer is given Epic Fight's Guard skill when the guard slot is empty, with no command or skill book (your message of Dec 20: without it a Sorcerer could not block at all); a slot that holds another guard skill is left alone, and a Human still learns Guard the Epic Fight way (`cemoves/SorcererGuardSkill.java`) | 6.1, 3.1 | Step 6.1; `cemoves/BareHandGuard.java`; Epic Fight `GuardSkill.isHoldingWeaponAvailable` |
| 25 | Which blocked hit earns the CE Guard feat? Row 6.1's test says "at low HP", which would fit current health | A hit from a mob that can be an opponent by the rules of step 2.2 (a mob, not a player, not on the exclusion tag, not from a spawner), worth more than `guard.feat.hpFraction` of maximum health, measured before armor, outside creative and peaceful. The first blocked hit of a fight counts too (`cemoves/CeGuard.java`) | 6.1, 2.2 | Step 6.1 |

**Settled:**

- **6 Mod id:** `epicfight_sorcery`, as in the repo. It sorts before "greatswordsman", so the enum bug does not apply.
- **10 Combat music:** none in the first release (your call on Dec 14); the code stays in, switched off.
- **23 What CE Guard does:** the Buffer pays the stamina of every block first, in proportion, and the guard breaks only when Buffer and stamina are both used up (your call on Dec 20). Row 6.1 says a blocked hit hurts less, but in Epic Fight a block already stops all of the hit's damage and costs stamina, so there is no blocked damage to cut. A full Buffer pays for 3 stamina (`guard.staminaPerFullBuffer`, a first guess for the playtest). Not chosen: the Buffer is spent only on a block that would break the guard; the Buffer cuts the damage that gets past a held guard.

**Taken on Dec 19 as the defaults of review round 1.** You were told that day that these apply unless you say otherwise, and you have not changed them. They are in the code of main. One word from you changes any of them.

- **Book key:** H (`client/book/BookKeys.java`); it was B until the author changed it on Dec 20 (question 47). Charge is on mouse button 4 since the author's review of #35 (`docs/checks.md` section 2).
- **Cursed mobs on cursed ground:** `cursedMob.chanceStructures` is 0.2.
- **The "!" icon:** bottom right, lifted above Epic Fight's skill icon.
- **Skill slot name:** `SORCERY_CE_INFUSE`, renamed from `SORCERY_MANA_INFUSE`.
- **The relic's CE reserve:** decided with the CE maths of step 2.1 and not built until then. It stays open as question 12.

**Questions from milestone M2 (steps 2.1 to 2.7).** They continue the numbering of the table above and are not counted in the number at the top of this section. Each is a choice the design doc leaves open and an M2 pull request made; the default is what that pull request does.

| # | Question | Default until you decide | Step | From |
| --- | --- | --- | --- | --- |
| 26 | Is there a limit to the cursed energy a Sorcerer can hold? The design doc names none | Yes: `ce.capacity`, 100, which is five full charges. Without a limit a Sorcerer could bank cursed energy on weak mobs for hours and bring it to a boss | 2.1 | Step 2.1 |
| 27 | Does charging the Buffer use up cursed energy, and how much? The design doc says a charged hit costs CE but gives no number | Yes: a full Buffer costs `buffer.ceCostFull`, 20 cursed energy, and a part of the Buffer costs that part. Charging stops when the pool is empty. With `ce.gainOnHitDealt` at 1 per point of damage, killing one zombie by hand pays for one full charge | 2.1, 2.6 | Step 2.1 |
| 28 | How fast does the Buffer charge out of combat? The design doc only says "faster in combat" | `buffer.chargeSpeedOutOfCombat`, half of what it is in combat. First 0.25 of the Buffer per second, 4 seconds for a full charge against 2 in combat; since the author's play-test 0.5, 2 seconds against 1 (question 42) | 2.1, 2.6 | Step 2.1 |
| 29 | When does a real fight start and end? The design doc says "a hostile mob that hit you is near" | It starts when a mob's attack reaches you, also when you block or dodge it, and also for a mob that is not always hostile, such as an iron golem you provoked. Hitting a mob that never attacked starts nothing. It ends when the mob dies, is more than `combat.nearRadius` (16 blocks) away, or `combat.memorySeconds` (10) pass without a blow in either direction | 2.2 | Step 2.2 |
| 30 | Which mobs are "spawner and farm mobs" that never count? | Mobs from a monster spawner and from a trial spawner, the Cursed mobs among them (question 5). Mobs from a farm built on natural spawns look like any other mob and count | 2.2 | Step 2.2 |
| 31 | Does a feat open its step or stage by itself, or is the feat only a record and something else opens the step? And can a Human earn feats? | The feat opens it: each of the seven feats is named after the one CE step or technique stage it opens, and granting it, also by command, opens that. A ladder feat never lowers the stage. Only a Sorcerer earns feats, and never in creative, spectator or peaceful; the command skips those rules | 2.3 | Step 2.3 |
| 32 | Which hits give cursed energy? The design doc says "dealing a hit gives the most" | A Sorcerer's melee hit, in Epic Fight's battle mode or outside it, on a mob that counts: a hostile kind of mob such as a zombie, or any mob the Sorcerer is in a fight with. A cow, a player, a spawner mob and a mob on the exclusion tag give nothing. A hit taken gives CE only from a mob the Sorcerer is fighting. An arrow or another projectile gives nothing | 2.4 | Step 2.4 |
| 33 | Where does the Buffer bar sit, and what does it look like? The design doc says "next to the hotbar" | A flat bar left of the hotbar, up to 72 by 11 pixels, the lower of two bars that together are as tall as the hotbar. It fills from the left in blue, turns a lighter blue when completely full, and carries the label "Buffer 85%". An empty bar still shows its frame. It moves outside the offhand slot when that is shown on the left. The first version, a 5 by 20 upright strip, was too small for the author | 2.5 | Step 2.5; the author's review of #35 |
| 34 | How much stronger is a charged hit, and when does the Charge key work? The design doc says the hit is "clearly bigger" and gives no number | A hit that spends a full Buffer adds 6 damage on a fist: `buffer.chargedHitDamage`. Half a Buffer adds 3. A Sorcerer's plain punch deals 3.75 (question 41), so a full charge makes a punch hit like a diamond sword, 9.75. The first number was 8, on a plain punch of 1.25. Armor weakens the added part by the armor rule of step 2.1. The key charges in and out of battle mode, with no slowdown and no animation, and the hit spends the whole Buffer in either mode, however little is in it. The first version multiplied the hit by up to 2, which did not show on a fist | 2.6 | Step 2.6; the author's review of #35 |
| 35 | What counts as a fist for cursed energy, and what as a weapon? | A fist is an empty hand and every item Epic Fight swings with its fist moves: an item with no moveset of its own, such as a stick, a torch or food, and gloves. Everything with another Epic Fight weapon category is a weapon: sword, axe, spear, pickaxe, hoe, shovel, trident, mace. A weapon vanilla says cannot be damaged (the Unbreakable tag, or a modded weapon with no durability) is the unbreakable kind | 2.7 | Step 2.7 |
| 36 | How does a weapon charge "cost more"? The design doc gives the direction and no numbers | The Buffer is charged at the same price in any hand. At the hit a weapon takes extra cursed energy from the pool: `weapon.extraCeCost`, 0.5 of what the spent Buffer cost, so a full weapon charge costs 30 against 20 for a fist. An unbreakable weapon pays `weapon.unbreakableExtraCeCost`, another 0.5, in place of the extra wear: 40. If the pool cannot pay, the added damage shrinks by the unpaid part of the whole price. With `weapon.efficiency` 0.6 a full weapon charge adds 3.6 damage against 6 for a fist | 2.7 | Step 2.7 |
| 37 | How is the total cursed energy shown? The design doc keeps the HUD to the Buffer bar; the author asked on Dec 20 for the total to be visible, because without it nothing explains why charging stops | A second flat bar of the same size, violet, right above the Buffer bar, with the label "CE 57/100": the whole cursed energy, rounded down, against `ce.capacity`. Two light pixels on its frame mark `ce.reserve`. A Human sees neither bar | 2.5 | The author's review of #35 |
| 38 | How does the cursed energy pool refill? The first version was too tight for the author: 20 to start, and back to 20 at 0.05 a second, almost 7 minutes | **Decided by the author on Dec 20:** out of combat the pool comes back fast up to 30 and much slower from 30 to 100, so that running from a fight to refill is not rewarded; while the player is actively fighting nothing regenerates. The numbers are first guesses: `ce.reserve` 30, `ce.regenToReserve` 1.5 a second (20 seconds from empty to 30), `ce.regenOutOfCombat` 0.1 a second (almost 12 minutes from 30 to 100). "Actively fighting" is the real fight of step 2.2: it ends 10 seconds after the last blow or 16 blocks away from the mob (question 29) | 2.1, 2.4 | The author's review of #35 |
| 39 | Does the player see whether they are in a real fight? The design doc shows nothing; the author decided on Dec 20 that an indicator is needed | Yes: a red label "IN COMBAT" in the top left corner of the screen and a thin red frame around the whole screen while the fight lasts, and nothing out of combat. The first version was a small label only, and the author did not notice it in play, so the label is drawn at twice the size and the frame was added. Top left, because the top middle belongs to boss bars and the top right to potion effects and toasts. Only a Sorcerer sees it, like the two bars; F1 and the F3 screen hide it. The fight is the one of step 2.2 (question 29), so the label stays for up to 10 seconds after the last blow | 2.2, 2.5 | The author's review of #35 |
| 40 | Which key charges the Buffer? | **Decided by the author on Dec 20, after playing:** a side mouse button, so that charging is possible while moving and attacking. The default is mouse button 4, the one browsers use for "back"; it stays rebindable. Z was the first default | 2.6 | The author's review of #35 |
| 41 | How hard does a Sorcerer's plain punch hit, with no charge? Reinforcement was a multiplier of 1.25 on a fist of 1, which did not show in a fight. The author asked on Dec 20 to raise a Sorcerer's default fist damage and to lower the charge a little in proportion, and gave no numbers | Reinforcement now adds `reinforcement.fistDamageBonus`, 2, to a bare-fist hit before its multiplier of 1.25: (1 + 2) x 1.25 = 3.75 against 1 for a Human. It needs no charge and costs no cursed energy. `buffer.chargedHitDamage` went from 8 to 6, so a fully charged punch stays where it was: 9.75 against 9.25. A weapon's charge follows it: 3.6 against 4.8. Reinforcement reads "fist" as an empty main hand (question 18), which is narrower than the fist of a charge (question 35) | 2.6, 5.6 | The author's review of #35 |
| 42 | How long does a full charge take? The first numbers were 2 seconds in combat and 4 out of combat; the author found about 3 seconds slow in play and gave no number | 1 second in combat and 2 seconds out of combat: `buffer.chargeSpeedInCombat` 1.0 and `buffer.chargeSpeedOutOfCombat` 0.5. The price of a charge is unchanged | 2.6 | The author's review of #35 |
| 43 | What shows that a Sorcerer is charging? The design doc and this roadmap had no charging aura; the author asked for one on Dec 20 and chose a temporary one made now over waiting for the presentation side | A temporary aura of vanilla particles, sent by the server so that the player and everybody nearby see it (`ce/ChargeEffects.java`): purple particles around the body and pulled to the fists while the Buffer grows, a burst of sparks when it becomes full, small blue flames while a full Buffer is held, and a burst on the target of a charged hit. The aura follows what happens, not the key: with an empty pool nothing charges and nothing shows. The presentation side replaces all of it | 2.6 | The author's review of #35 |
| 44 | What happens when a Sorcerer enters Epic Fight's battle mode? The author asked on Dec 20 for a stance with charged fists: "the look and a little charge", then "I first stand still for some time to activate it fully", "I can keep leaving and entering the stance to refill the Buffer", and that the player is slowed for some time on activating it | Entering battle mode starts a stance, if the Buffer holds less than `buffer.battleModeCharge`, a quarter. For `buffer.battleModeWindupSeconds`, 1.5, the game slows the Sorcerer by `buffer.battleModeSlow`, 0.8, which leaves a fifth of the speed, and shows the charging aura; then the Buffer is raised to a quarter. It takes no cursed energy: the slow-down is the price. Losing health cancels it with no charge, and so does leaving battle mode; the slow-down ends in every case. The stance can be taken again as often as the player likes. The rules are `ce/StanceWindup.java`; the slow-down is a movement speed modifier like a Slowness potion. The pose is not part of M2: whoever draws it reads `BufferCharge.isInStanceWindup` and `BufferCharge.stanceProgress` on the server | 2.6 | The author's review of #35 |
| 45 | When does combat end? Step 2.2 ended a fight the moment its mob died, so killing one mob of a group dropped the player out of combat. The author asked on Dec 20 to keep combat while mobs that are after the player are within about 15 blocks, or at least for 10 seconds after a kill | Both. After a mob the player was fighting dies, combat lasts `combat.lingerAfterKillSeconds`, 10, longer. After the last fight is over, combat also lasts for as long as a mob that has the player as its target is within `combat.threatRadius`, 15 blocks; it is looked for twice a second. Neither starts combat: that still takes an attack that reaches the player (question 29). A fight with one mob still ends 10 seconds after the last blow or 16 blocks away. Regeneration, the charge speed and the combat label follow this wider "in combat", so the pool starts to refill 10 seconds after the last kill at the earliest. Combat time for the technique ladder counts open fights only (`CombatTracker.isInOpenFight`), so waiting next to a trapped mob that is after the player collects nothing | 2.2, 2.4 | The author's review of #35 |
| 46 | How is a player told that they gained a new step or stage? Step 2.3 showed a toast at the top right; the author asked on Dec 20 for a clear notification that he got a new mastery | On top of the toast: a title in the middle of the screen with the name in large gold letters and "New technique stage" or "New cursed energy step" under it, for about five seconds, and one gold line in the chat. Both are vanilla text sent by the server (`feat/ProgressNotice.java`); the look is for a later stage | 2.3 | The author's review of #35 |
| 47 | Ctrl+B switches Minecraft's narrator on, and with sprint on Left Ctrl that happened whenever the book, then on B, was opened while sprinting. The author asked on Dec 20 to remove it | **Decided by the author on Dec 20:** the default Book key is H. The narrator hotkey is Minecraft's own and is handled before a mod sees the key, so the mod neither swallows it nor flips the player's accessibility option. A game that already ran keeps B in its options file until Reset is pressed in Controls (`docs/checks.md` section 2) | M7 | The author's review of #35 |
| 48 | What does a Sorcerer look like while the battle-mode stance is taken (question 44)? The author asked on Dec 20 for the Divergent Fist stance, as Itadori stands in season 1, with the fists charging | While the stance winds up, the player shows the stance clip the mod already has, `biped/living/divergent_fist_idle`, and goes back to the usual idle when the wind-up ends or is cancelled. The server tells the clients that see the player when a wind-up starts and ends (`stance/StanceSync`), and the client swaps the pose (`client/SorcererStance`). It is a stand-in: no new clip was made, and after the wind-up the standing pose, the walk and the punches are Epic Fight's own until step 3.1 puts the whole Divergent Fist moveset on the hand. Step 3.1 then decides whether the wind-up keeps a pose of its own. If the stance should look different, that is a new clip from the animation owner | 3.1, 6.1 | `client/SorcererStance.java`; `stance/StanceSync.java`; `docs/research/epic-fight-animator-traps.md` |

**Questions from the first two stages of Divergent Fist (steps 3.2, 3.3 and the Control stage of 6.3, pull request #36).** They start at 51, so that the two threads still at work on milestones M2 and M6 can go on numbering from 42. They are not counted in the number at the top of this section. Question 51 is the author's own wording; the rest are choices that wording leaves open, and the default is what #36 does.

| # | Question | Default until you decide | Step | From |
| --- | --- | --- | --- | --- |
| 51 | What do the first two ladder stages do? | **The author's wording of Dec 20, after playing:** first Spark, where the whole force of the hit goes in; then a stage that works the same but spends only a share of the bar, for example 20%; nothing further is planned for now. Read as: at Spark a fist hit that spends a full Buffer fires Divergent Fist; at the second stage it fires for a fifth of the Buffer. This replaces the design doc's Spark (the technique fires by itself when a hidden danger meter is full) and its Control (Overcharge: keep charging past a full Buffer). Say so if the reading is wrong | 3.3, 6.3 | The author, Dec 20 |
| 52 | At Spark, how full is "the whole force"? | 90% or more, `divergent.sparkMinBuffer`, and the hit then spends everything that is in the Buffer. The Buffer leaks 2% a second once the key is released, so "exactly 100%" would fail a moment after charging. Below 90% the hit is the plain charged hit of M2: all of the Buffer for damage, no second impact | 3.3 | #36 |
| 53 | What is the second stage called? | Control, the name of the ladder's second stage in the design doc, the code and the book. Only its meaning changed. Mastery and Maximum are not built; set by command, they work like Control | 6.3 | #36 |
| 54 | At Control, what does the fist hit itself get from the Buffer? | The charge of the share that was spent: a fifth of the Buffer adds a fifth of `buffer.chargedHitDamage`. So a Control Sorcerer's fist can no longer put the whole Buffer into one blow; up to five small charged hits with five second impacts take its place (in play usually four from one full Buffer, because the Buffer leaks 2% a second while Charge is not held). A weapon still spends the whole Buffer. With less than a fifth in the Buffer the hit is a plain charged hit and spends what is there. Other ways: (a) a held key decides between "all in" and "a fifth"; (b) the fist keeps the full charge and only the technique costs a fifth. Since M2 made charging faster (a full Buffer in 1 second in combat), a fifth of the Buffer is back after 0.2 seconds of holding Charge, and the battle-mode stance gives 25% for free: at Control nearly every punch can carry the technique while the cursed energy lasts, 4 per technique. Whether that is too strong is a playtest question. Pick: as built, the simplest to play and to explain | 6.3, 2.6 | #36 |
| 55 | How strong is the second impact? The design doc gives the delay (0.3 s) and says it stuns | 4 damage, `divergent.impactDamage`, the same at both stages: a higher stage makes the technique cheaper, not stronger. It is the mod's own damage type, so the target's armor counts, and the Sorcerer's own armor weakens it by the armor rule. Then an Epic Fight short stun of 0.6 seconds, `divergent.stunSeconds`; a mob Epic Fight does not animate, or one it has made immune to stuns, is not stunned. It gives no cursed energy. Both numbers are first guesses | 3.2 | #36 |
| 56 | How is Spark reached, now that there is no Spark meter? | By doing it once: the first fist hit with a full Buffer on a mob the Sorcerer is in a real fight with grants the Spark feat, and the technique fires on that hit. Like every feat it cannot be earned in creative mode. The other way would be to give Spark to every Sorcerer at awakening | 3.3 | #36 |
| 57 | How is Control reached? | By the gate of row 6.3, unchanged: 5 kills by the second impact while at Spark (`ladder.control.sparkKills`), or 60 minutes of real combat at Spark (`ladder.control.combatMinutes`, question 1). It is checked each time the technique fires. The kills are a new saved value and show in `/sorcery inspect` | 6.3 | Row 6.3; #36 |
| 58 | On what does the technique fire? | On a fist hit, never a weapon hit (design doc section 4), on any living target except another player, in battle mode and outside it. One swing fires it once: the first mob hit gets it, and at Control the other mobs of that swing take nothing from the Buffer | 3.2 | #36 |
| 59 | What happens to the hidden Spark meter? | Nothing uses it. The saved value, `/sorcery set spark` and the "Spark" entry of `/sorcery inspect` stay until you say the meter is gone for good; removing them touches the player data of step 1.2 | 3.3, 1.2 | #36 |
| 60 | What does the player see and hear when the technique fires, and when a stage is gained? | Gaining Spark or Control goes through the feat grant of milestone M2, so it shows that milestone's notice with nothing added here: the stage's name as a gold title in the middle of the screen with "New technique stage" under it, a gold chat line, and the toast. A stage set by `/sorcery set stage` shows none; `/sorcery feat grant` does. When the technique fires: a line above the hotbar when the second impact lands, with the stage, the damage and the share of the Buffer that was spent, and vanilla's critical-hit sparks and sound on the target as stand-ins. `/sorcery debug hits` adds chat lines that say why the technique did or did not fire. The real particles, sound and animation are the presentation side's; the two events they would attach to are proposed in `docs/agent-coordination.md` and send no packet yet | 3.2 | #36 |

## 15. Sources

**This roadmap is built on three docs and the research files in the ef-sorcery project folder; the design doc wins wherever they differ.**

- [EF:Sorcery — Game Design v2](https://claude.ai/artifact/VRq83NAsUnm9zWa2okAyC7): v0.1 scope, every mechanic, config keys (sections 1–13) and its 3 open comments
- [Epic Fight API & addons guide for Sorcery v0.1](https://claude.ai/artifact/8UnyJriTbMJt5ZmWwWQDx8): hooks, the bare-hand route, Black Flash damage, CE storage, Cursed mobs, gaps and traps
- [VFX guide for EF: Sorcery](https://claude.ai/artifact/HMuhyiM4JQCvWpR7mzDzQG): Black Flash and Zone effects, hit-stop, the 3 flash variants, the Lodestone choice, player settings, music research
- [NikKonakov/EF-Sorcery](https://github.com/NikKonakov/EF-Sorcery): mod id, package and the Divergent Fist work merged in [PR #1](https://github.com/NikKonakov/EF-Sorcery/pull/1); a copy of this roadmap is `docs/roadmap-v0.1.md`
- [PR #3](https://github.com/NikKonakov/EF-Sorcery/pull/3): README.md and ROADMAP.md rewritten for the AI-assisted plan (open, Dec 15)
- Project files: `ef-sorcery/vfx/` (README.md, LODESTONE.md), `ef-sorcery/textures/README.md`, `ef-sorcery/epicfight-research/`
- Old roadmap summary (21 Nov 2026, in the EF:Sorcery project): source of the M0 leftovers in step 0.1
