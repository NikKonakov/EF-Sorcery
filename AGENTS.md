# Epic Fight: Sorcery

An addon for Epic Fight on Minecraft 1.21.1 (NeoForge, Java 21). Mod id `epicfight_sorcery`, package `com.sorcery.epicfightsorcery`. Every version is pinned in `gradle.properties`.

The author is a junior developer who builds this mod with AI agents and is learning to direct them. He decides the design, reviews every pull request, tests it in game and merges it. Your work is finished when he can review and test it, which is later than when it compiles.

**Before you touch a file, read `docs/agent-coordination.md`.** Several agents work on this repo at once. That file says which agent owns which area, on which branch and pull request. Stay out of another agent's area, and update your own row when you hand work over. The same file lists the paths reserved for the presentation side (animations, particles, sounds) and the one exception, an intake pull request.

## One step, one pull request

**Since Dec 20, by the author's decision, a milestone is delivered as one pull request.** Build the steps in order, each as its own commit or commits with its own row in the status table, and open the pull request for the whole milestone. Its description says where each step is and holds one "Test on your PC" list for all of it. The author looks at it before anything is merged. The numbered list below still describes how one step is built.

Work arrives as one step of `docs/roadmap-v0.1.md`, for example "step 1.2". The step's table row is your brief: goal, code and APIs, done when, test on your PC.

1. Read the step's row and the bullets under its table.
2. Branch from the latest `main`, named `<your tool>/step-<number>-<slug>`, for example `claude/step-1-2-player-data`.
3. Build the step and only the step. An idea outside it goes into the pull request under "Not done".
4. Run `./gradlew build` (`gradlew.bat build` on Windows). It compiles the mod and runs the tests. Then run `python3 tools/ci/check_repo.py`, which reads the resource and data files for mistakes the build cannot see.
5. Open a draft pull request against `main`.
6. In the same pull request, add or update your step's row in the status table under its milestone in `docs/roadmap-v0.1.md`: the pull request number and every gap to the step's row. A design choice you made that section 14 does not list becomes a new question there, with what your code does as the default. Then stop. The author merges.

The step is done when every "Done when" item of its row is met or named as unmet in the pull request, and the description has these four parts:

- **What changed:** two sentences the author can repeat in his own words.
- **How it was checked:** the commands you ran and what they printed. If the build did not run in your session, the first words are "Not built".
- **Test on your PC:** the in-game check from the step's row, as numbered steps. You cannot play the game; the author runs this.
- **Not done:** unmet items, open questions, ideas you parked.

Where a pull request template exists, fill it in and keep these four parts inside it.

Cloud sessions cannot reach the NeoForge and Modrinth Maven hosts, so `./gradlew build` only works on the author's PC or in CI. A cloud session type-checks what it can and reports "Not built". The commands of the `static-checks` job need only Python 3.11 or newer, so a cloud session runs them before every push: `python3 tools/ci/check_repo.py`, `python3 tools/clean_animations.py --check src/main/resources/assets/epicfight_sorcery/animmodels`, and, after a change under `tools/ci/`, `python3 tools/ci/test_check_repo.py` and `python3 tools/ci/test_check_server_log.py`. The pull request's own checks (`build`, `static-checks`, `server-start`) are the real build: read them after you push and fix what is red.

## Working with the author

- **Design is his.** The game design doc lives outside the repo; the roadmap carries what a step needs from it. When a step leaves a design choice open, take the default from section 14 of `docs/roadmap-v0.1.md`. With no default there, stop and offer two or three options with your pick.
- **He must be able to explain every line.** Give each new class a short Javadoc that says why it exists. Put a comment where an Epic Fight or NeoForge call behaves in a way its name does not suggest. In the pull request, explain any API the repo uses for the first time.
- **Small beats complete.** If the step does not fit one session or one readable diff, propose the split before you write code.
- **One milestone, one pull request (the author's decision, 2026-12-20).** He cannot check a half-finished feature by hand, so work is delivered by whole milestones. The steps of a milestone are commits on one branch with one draft pull request. When the whole milestone is written and its checks are green, the agent reports it as ready; he looks at it and tests it in game once, and it is merged on his word, never by an agent on its own and not step by step. This replaces "one step, one pull request" above for how work is delivered; a step is still the unit of a brief, of a commit and of a row in the roadmap's status table. Work that belongs to another milestone stays in that milestone's pull request: connect it in yours once it is in `main`, and until then name each missing part and what it waits for under "Not done".
- **Ready for review means: not a draft, and the author is the reviewer (the author's rule, 2026-12-21).** When a pull request is ready for him to look at (the whole milestone is written and its checks are green), the agent moves it from draft to "Ready for review" and requests `NikKonakov` as reviewer. GitHub refuses a review request to a pull request's own author, and a pull request opened from a cloud session is opened in his name (seen on #36: "Review cannot be requested from pull request author"); then the agent says so in its report and he is told through the chat. A pull request whose feature lacks parts stays a draft. Merging is still only on his word.
- **Language.** Everything committed is English: code, comments, commits, pull requests, docs.

## Code rules

- **The server decides, the client draws.** Game state changes on the server. Client code sits in a `client` package behind a client-only entry point, so a dedicated server never loads it. One exception: a method that Epic Fight makes a common class override with client types in its signature, such as `Skill.drawOnGui`. Its body only calls a helper in `client/`, and the file with the classes it names goes into `ALLOWED_CLIENT_USES` in `tools/ci/check_repo.py` in the same pull request, for the author to review.
- **Sorcery state lives in the mod's own player data** (a NeoForge data attachment, from step 1.2) and reaches clients through the mod's own payload. Read and change it through `data/SorceryPlayers`: `get(serverPlayer)` is the server's `SorceryData`, `view(player)` is the read-only copy that also works on clients. A setter marks the data changed and the player tick sends it, so features send no packets for it. A new saved field goes into `SorceryData.CODEC` and `debugFill()`; `SorceryDataTest` fails if either is missed. One codec group holds at most 16 fields and all 16 are used (the two keys of Focus, `focus` and the old `buffer`, are one entry, the map codec `FOCUS_FIELDS`); the next saved field needs related fields joined the same way first.
- **Every tunable gameplay number is a config value** in `config/SorceryConfig` (from step 1.5), a server config and the mod's only config file. Add the key to `SorceryConfigTest` too. Call `get()` on a value only while a world is running. A display-only setting of one player is not a config value: where a HUD part sits is kept by `client/hud/HudPositions` in a small file of its own on that player's computer.
- **Every cursed energy number is worked out in `ce/CeModel`** (from step 2.1): plain Java with no Minecraft import, proven by `CeModelTest`. Game code reads the player's values, calls `CeModel` with `SorceryConfig.ceTuning()` and stores the result; it does no CE arithmetic of its own. A new CE rule starts as a test in `CeModelTest`.
- **Every value a feature tracks shows on the test panel.** The panel is the author's window into the mod while testing: debug mode (`/sorcery debug on|off`, on from the start in a development run and off in a built jar) shows the tracked values of the player on screen. A feature that adds a tracked value registers a group for it in the same pull request, with one call: `TestPanelSources.register((player, panel) -> panel.section("My feature").row("Name the author would use", value))`, from its own setup code. The panel only reads. That one registration is the only call a feature makes into `testui/`: no rule of the mod asks `testui/` or `client/testui/` for anything or depends on debug mode, so that removing the test UI changes nothing a player can do. `cemoves/GuardDebug` shows the pattern. The few rows a tester needs in the middle of a fight are added with `fightRow` in place of `row`: the panel's short view shows only those, so keep them to a handful. A HUD part that should be movable asks `HudPositions` for its place, its size and whether it is hidden, and is added to `HudMoveScreen`. What is arranged there counts only in debug mode; with debug mode off every part is at its usual place and size.
- **What a fight did goes to the fight log, never to the chat.** A line for a tester about damage, an attack, a stun, a block or a technique is added with `FightLog.add(player, shortLine, details)` (package `fightlog/`): the short line shows on the HUD, the details go to the log's file, and both only for a player with debug mode on. The short lines are in `fightlog/FightLogText` with unit tests; keep one under about 60 letters and name the attack in words (`FightLogText.moveName`), the clip's id belongs to the details. A line that would come with nearly every hit goes to the file only, with `FightLog.note`. The log only reads: a feature calls it after its own rule is done, and no rule asks it anything. The chat is for answers to commands and for what a player without debug mode must read.
- **One `/sorcery` command, few words.** `command/SorceryCommand` is the only class that registers `/sorcery` on the server. The author set its words on Dec 22 (`stage`, `melee`, `energy`, `feats`, `stats`, `path`, `config`) because the first scheme had too many: a new feature gets a value under one of them, not a new word, unless the author asks for one. Every word carries the operator check. `debug` is registered only in the development run, so nothing in a built jar can depend on it. `/sorcery config` alone is a client command (`client/SorceryConfigClient`) that opens NeoForge's settings screen; a new config section or value needs its name in `en_us.json` as `epicfight_sorcery.configuration.<last word of the key>`, which `SorceryConfigTest` checks.
- **Registries** go in `registry/`, one `Sorcery<Thing>` class each, like `SorceryItems`.
- **Names registered with Epic Fight's enums** carry the `SORCERY_` prefix, like `SORCERY_TECHNIQUE`.
- **A step is not a stage, and Divergent Fist is not a technique.** A *step* is one of Lag, Echo, Rhythm and Mastery on the style ladder of the bare hands (`data/StyleStep`, rules in `fist/StyleLadderRules`, the game side in `fist/StyleLadder`). A *stage* is one of the old technique ladder (`data/TechniqueStage`), which stays in the code for a later release and is read by nothing in v0.1. Texts for the player and the tester say "Divergent Fist", "second impact" and "step". The numbers of the next goal reach the book through `SorceryView.Style`, filled in `data/SorceryPlayers.viewOf`: a new page that shows them reads that record and asks for nothing else.
- **The resource is cursed energy, "CE".** Older code calls it mana; new code and text say cursed energy.
- **Ids use the `epicfight_sorcery` namespace.** The reference code under `docs/research/vfx/` uses the placeholders `efsorcery` and `com.example.efsorcery`; rename them when code moves into `src/`.
- **A new dependency is the author's call.** Propose it in the pull request; its version goes in `gradle.properties`.
- **Generated resources** in `src/generated/resources/` come from `./gradlew runData`. Change the generator and run it again.
- **Ship only original assets.** Epic Fight's animation and model files, edits of them, and Jujutsu Kaisen art or audio stay out of the repo.

## Epic Fight API

Epic Fight's published docs lag behind its code. Trust, in this order:

1. The source at the pinned version: <https://github.com/Epic-Fight/epicfight/tree/1.21.1>.
2. `docs/research/epic-fight-guide.md`, read from that source at 21.17.3, with file and line references in `docs/research/notes/`.

Everything under `docs/research/` is notes: unbuilt and untested in game. Check a call against the source before you build on it, and name the source file in the pull request.

## Known traps

This is the working list. When a new trap costs a session, add one line here in the same pull request.

From Epic Fight 21.17.3:

- Change damage with `attachDamageModifier(...)`. `setModifiedDamage` on damage events is never read back.
- `EpicFightEventHooks.Entity` hooks run on the server and fire only for Epic Fight attacks.
- Keep CE and all progress in the mod's player data. Epic Fight's skill data is cleared on unequip and never saved.
- Animation accessor fields stay non-final, and the mod registers one animation builder for its namespace.
- Each `ENUM_MANAGER` keeps one enum class per mod id: a second `registerEnumCls` with the same mod id replaces the first. New skill slots go into `SorcerySkillSlots`, new categories into `SorcerySkillCategories`.
- An Epic Fight block stops all of the hit's damage, also when the guard breaks (`GuardSkill.dealEvent` cancels the hit). What a block costs is stamina, taken through `CONSUME_SKILL`. A feature that "cuts blocked damage" has no damage to cut.
- Bare fists cannot hold Epic Fight's guard by themselves: a weapon needs a guard clip in its moveset or a weapon category the guard skill lists, and fists have neither. `cemoves/BareHandGuard` adds the fist and tool categories for Sorcerers as a placeholder. Its pose is the temporary cross guard (`biped/skill/cross_guard_temp` and `_hit`, written by `tools/cross-guard/make_cross_guard.py`; the author asked for it on Dec 20, and the animation owner's clips replace it); an item Epic Fight has no weapon data for counts as a fist. `/sorcery debug guard` tells in game why a block does not start. Guard and "use item" share the right mouse button: `client/GuardUseBlocker` cancels the item use for a Sorcerer who can guard, so a new right-click feature for Sorcerers has to be tried in battle mode too. Guard is also a learned skill, not a starting one; `cemoves/SorcererGuardSkill` gives it to every Sorcerer whose guard slot is empty. A pose that covers only part of the body sits on top of a clip that is not facing forward (Epic Fight's idle turns the hips 31 degrees): read `docs/research/epic-fight-animator-traps.md` before making one. `client/SorcererStance` shows the Divergent Fist stance while the battle-mode stance of M2 winds up (`stance/StanceSync` tells the clients who is in it); it is a stand-in that step 3.1 looks at again.
- A guard recoil clip registered with the short `GuardAnimation` constructor locks walking, turning and attacks for the whole clip (0.5 s). A blocked hit starts vanilla's invulnerable time, so a mob that stays in touch lands the next blocked hit 10 ticks later, exactly when the clip ends: the recoils chain and the player stands frozen for as long as the mob keeps hitting. A block also pushes nobody apart unless the attacker's weapon has a knockback enchantment, and stamina does not come back while the guard is held. Register a recoil with a lock time, as Epic Fight's parry clips do: `DashRules.GUARD_RECOIL_LOCK_SECONDS` (0.2 s) for the temporary cross, and the same for the clips that replace it.
- A dodge may start during a guard recoil (the clip leaves skills usable) and ends the guard by itself. It may not start during hit stun or a guard break. Its direction comes from the movement keys also while walking is locked (`DodgeSkill.gatherArguments` reads the keys again itself, so do not write a second reading of them), and with no key held it goes forward, into the mob. `client/DashOutOfGuard` changes that one case for a Sorcerer who is guarding: backward (`DashRules.goesBackwardWithNoKey`). A Sorcerer gets Epic Fight's Step into an empty dodge slot from `cemoves/SorcererDodgeSkill`, also again after the slot was emptied by a command; a dodge the player chose is never replaced.
- Global loot modifiers go in `data/neoforge/loot_modifiers/`.
- A new entity type that extends a vanilla mob is not in that mob's vanilla entity type tags. Since Minecraft 1.20.5 "undead" and "arthropod" come from tags, not from the Java class: add the type to `data/minecraft/tags/entity_type/` (`zombies`, `skeletons`, `arthropod`), or it drowns, ignores Smite and is healed by healing potions.
- Epic Fight runs the attacker's base-damage hook (`MODIFY_ATTACK_DAMAGE`) for every damage a patched entity causes, not only for attacks (`VanillaEntityEventHooks.onCalculateDamagePre`). Damage the mod deals in a player's name with `target.hurt(...)` passes through `Reinforcement` and Epic Fight's passive skills unless the listener is told to skip it, as `DivergentFist.isStriking()` does.
- A mob flinches for about a third of a second from an Epic Fight combo punch itself (stun type HOLD, `VanillaEntityEventHooks`), and the next punch lands as fast. An effect meant to be seen as "after the hit" needs a delay well above that: Divergent Fist's second impact at 0.3 seconds read as part of the punch in the author's play-test.
- Epic Fight's `applyStun` stops the target where it stands and cancels vanilla knockback on it for the rest of the tick. To give a hit a stun and a push of your own: in `DELIVER_DAMAGE_PRE` set the damage's stun type to `StunType.NONE`, in `DELIVER_DAMAGE_POST` call `combat/Stuns.apply` and then the patch's `knockBackEntity`, in that order (`fist/FightingStyleEffects.finish`). Epic Fight has no push distance, only a strength; `FightingStyleRules.pushStrength` converts blocks to it.
- `MODIFY_ATTACK_DAMAGE` does not say which damage it is asked about, so a bonus put there also reaches thorns and a thrown trident. A bonus for punches goes on the damage itself in `DELIVER_DAMAGE_PRE`, after checking the damage type `player_attack` and that the player is the direct entity (`FightingStyleEffects.beforeHitDealt`).
- Every clip in the ground combo of a fighting style follows attack speed: registered with `BASIS_ATTACK_SPEED` and without a `PLAY_SPEED_MODIFIER`. A GameTest fails by name for a clip that does not (`FightingStyleRules.followsAttackSpeed`); the three study clips under `biped/lab` are its only known exceptions and go away with the new clips.
- To test a move on a target that stands still, use `/sorcery debug dummy`. Do not give a test target knockback resistance: Epic Fight shortens a hit's stun by that attribute.
- Damage the mod deals in a player's name needs its own damage type. With vanilla's `player_attack` type the mod's melee listeners (`FocusCharge`, `CursedEnergy`) take it for another punch.
- A second hit within half a second of the first is swallowed by vanilla's invulnerable time unless it is stronger. Clear `invulnerableTime` around the follow-up `hurt` and put it back, as Epic Fight's `AttackAnimation` does (`DivergentFist.strike`).
- An empty hand has no item, so Epic Fight gives it its one shared "nothing" capability (`CapabilityItem.EMPTY`) with fist moves fixed in code; so does any item it has no weapon data for, such as a torch. The mod's one mixin class, `mixin/LivingEntityPatchMixin`, swaps that answer for a Sorcerer's main hand (`fist/SorcererFist`). Its second half lets the second impact of Divergent Fist, and nothing else, deal damage to a target that lies knocked down; before you stun a target, ask `combat/Stuns.isKnockedDown`, because a stun gets a knocked-down target up early. Ask `LivingEntityPatch.getHoldingItemCapability`, never `EpicFightCapabilities.getItemStackCapability(stack)`, when the fists' moveset matters; ask the stack when only "fist or weapon" matters, as `FocusCharge.carrierOf` does.
- A weapon capability can be built from a preset only after a world's data is loaded: before that `ItemPresetManager.get` answers null. The standing and running clips of a player are sent by the server only when the held item changes; after changing what an empty hand is, call `ServerPlayerPatch.modifyLivingMotionByCurrentItem(false)` (`SorcererFist.onPlayerTick`).
- The full table of gaps is section 10 of `docs/research/epic-fight-guide.md`. Read it before a step that uses an Epic Fight API new to this repo.

From the first version of this mod (2025), as checks for any player-data code:

- Save and load each value under the same key. CE once reset to 0 on reload because the two keys differed.
- Copy every saved field on respawn. A Sorcerer once stopped being one after death.
- Put per-player timers in the player tick. The level tick runs once per loaded dimension, which tripled regeneration.
- Do not key a map by the player object when its entry must not outlive a death. Minecraft gives a respawned player the id of the dead one, and two entities with the same id are equal, so the new player is handed the dead one's entry. Keep such a value in an unsaved attachment, as `SorceryAttachments.LAST_HIT` does. The maps that already exist (`HitReport.PENDING`, the three in `technique/DivergentFist`, `FocusCharge.HOLDS`) hold what is used up within a tick or reset by death; the one whose entry would do harm after a death, the second impacts on their way in `DivergentFist`, is emptied at the respawn by `DivergentFist.forgetAfterDeath`, called with the dead player (`PlayerEvent.Clone.getOriginal()`), because the new player may not carry the old id yet when that event fires.

## Where things are

| Read | Before |
|---|---|
| `docs/roadmap-v0.1.md` | Any step: its row is the brief, section 14 holds open design questions and their defaults |
| `ROADMAP.md` | Questions about who does what in the step loop |
| `docs/research/epic-fight-guide.md` | Using an Epic Fight API: skills, movesets, damage hooks, entity patches |
| `docs/checks.md` | Registering a key, adding anything to an Epic Fight menu, testing beside Great Swordsman |
| `docs/ci.md` | A check on your pull request is red, or you add a GameTest or change the workflow |
| `docs/ai-notes.md` | Any step: the author's notes on what worked with agents. Read only |
| `docs/research/bare-hand-divergent-fist.md` | Changing the bare-hand mixin of step 3.1: why there is no API route, and what was built |
| `docs/research/epic-fight-animator-traps.md` | Making or registering a pose or a clip, or changing what a player shows while standing, guarding or being hit: the fixes of Dec 20 and how Epic Fight's animator layers clips |
| `docs/research/vfx-guide.md` and `docs/research/vfx/` | Effects work: Black Flash, Zone aura, hit-stop, Lodestone |
| `docs/codex-intake.md` | Bringing in files made by the presentation agent (Codex), or touching anything under `animmodels/`. Since 2026-12-22 Codex makes the animations (and sound) only; particles and textures are a Claude agent's work (`docs/agent-coordination.md`, "Who does what") |
| `docs/animations.md` | Touching a clip under `animmodels/` (a reserved path: read the register first); after a Blender export, run `tools/clean_animations.py` as section 5 says |
| `testui/TestPanelSources.java` and `testui/CoreTestPanelRows.java` | Adding a tracked value: how a feature puts its values on the test panel |
| `README.md` | Development run commands and the project layout |
