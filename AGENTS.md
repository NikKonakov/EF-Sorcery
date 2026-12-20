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
- **Language.** Everything committed is English: code, comments, commits, pull requests, docs.

## Code rules

- **The server decides, the client draws.** Game state changes on the server. Client code sits in a `client` package behind a client-only entry point, so a dedicated server never loads it. One exception: a method that Epic Fight makes a common class override with client types in its signature, such as `Skill.drawOnGui`. Its body only calls a helper in `client/`, and the file with the classes it names goes into `ALLOWED_CLIENT_USES` in `tools/ci/check_repo.py` in the same pull request, for the author to review.
- **Sorcery state lives in the mod's own player data** (a NeoForge data attachment, from step 1.2) and reaches clients through the mod's own payload. Read and change it through `data/SorceryPlayers`: `get(serverPlayer)` is the server's `SorceryData`, `view(player)` is the read-only copy that also works on clients. The player tick compares what clients are shown with what it sent last and sends the difference, so a feature sends no packet for it and keeps no "did I send this" memory. A new saved field goes into `SorceryData.CODEC` and `debugFill()`; `SorceryDataTest` fails if either is missed. One codec group holds at most 16 fields and 14 are used; put related fields into a nested record before the limit.
- **A client is told a value in one of three parts, by who may know it.** `SorceryView.Shown` goes to everyone who sees the player and holds only what their clients draw (path, technique stage, the two pose flags). `SorceryView.Own` (the HUD numbers and "in combat") and `SorceryView.Progress` (the book's lists) go to the player's own client only, so another player's client never learns them. A new value goes into one of the three records, into the two codec methods of `network/SorceryStatePayload` and into the method of `SorceryData` or `SorceryPlayers` that builds the record; nothing else is needed, and a value that is worked out and not stored, such as "in a stance", travels the same way. Unsaved per-player state on the server is a field of `data/SorceryTransient`, never a new attachment or a static map keyed by player. Every packet is registered in `network/SorceryPayloads` under its one `PROTOCOL_VERSION`; raise it when any payload's layout changes.
- **"Is this the player's own punch or swing?" is asked in `combat/MeleeHits`.** Cursed energy, the charged hit, Reinforcement and the awakening all count melee hits only, and each asks there. A new rule about hits does too; it does not test the damage source itself.
- **Every tunable gameplay number is a config value** in `config/SorceryConfig` (from step 1.5), a server config and the mod's only config file. Add the key to `SorceryConfigTest` too. Call `get()` on a value only while a world is running. A display-only setting of one player, such as a HUD position, belongs in a client config, which the mod does not have yet.
- **Every cursed energy number is worked out in `ce/CeModel`** (from step 2.1): plain Java with no Minecraft import, proven by `CeModelTest`. Game code reads the player's values, calls `CeModel` with `SorceryConfig.ceTuning()` and stores the result; it does no CE arithmetic of its own. A new CE rule starts as a test in `CeModelTest`.
- **One `/sorcery` command.** `command/SorceryCommand` is the only class that registers `/sorcery`. A new subcommand goes there and carries the operator check, like the others.
- **Registries** go in `registry/`, one `Sorcery<Thing>` class each, like `SorceryItems`.
- **Names registered with Epic Fight's enums** carry the `SORCERY_` prefix, like `SORCERY_TECHNIQUE`.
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
- `EpicFightEventHooks.Entity` hooks run on the server, and not only for attacks made in battle mode. The "deliver damage" hooks fire for every damage Epic Fight wraps in its own class, which includes a player's arrows and thrown tridents (`MixinDamageSources`). The base-damage hook `MODIFY_ATTACK_DAMAGE` fires for every damage a patched entity causes, thorns included (`VanillaEntityEventHooks.onCalculateDamagePre`). An arrow once gave cursed energy and thorns once got the fist bonus because of this; ask `combat/MeleeHits`.
- A plain punch or swing made outside battle mode reaches none of the "deliver damage" hooks. A rule about melee hits listens on both roads: Epic Fight's hook, and NeoForge's `LivingDamageEvent` with `MeleeHits.vanillaAttacker`.
- Keep CE and all progress in the mod's player data. Epic Fight's skill data is cleared on unequip and never saved.
- Animation accessor fields stay non-final, and the mod registers one animation builder for its namespace.
- Each `ENUM_MANAGER` keeps one enum class per mod id: a second `registerEnumCls` with the same mod id replaces the first. New skill slots go into `SorcerySkillSlots`, new categories into `SorcerySkillCategories`.
- An Epic Fight block stops all of the hit's damage, also when the guard breaks (`GuardSkill.dealEvent` cancels the hit). What a block costs is stamina, taken through `CONSUME_SKILL`. A feature that "cuts blocked damage" has no damage to cut.
- Bare fists cannot hold Epic Fight's guard by themselves: a weapon needs a guard clip in its moveset or a weapon category the guard skill lists, and fists have neither. `cemoves/BareHandGuard` adds the fist and tool categories for Sorcerers as a placeholder. Its pose is the temporary cross guard (`biped/skill/cross_guard_temp` and `_hit`, written by `tools/cross-guard/make_cross_guard.py`; the author asked for it on Dec 20, and the animation owner's clips replace it); an item Epic Fight has no weapon data for counts as a fist. `/sorcery debug guard` tells in game why a block does not start. Guard and "use item" share the right mouse button: `client/GuardUseBlocker` cancels the item use for a Sorcerer who can guard, so a new right-click feature for Sorcerers has to be tried in battle mode too. Guard is also a learned skill, not a starting one; `cemoves/SorcererGuardSkill` gives it to every Sorcerer whose guard slot is empty. A pose that covers only part of the body sits on top of a clip that is not facing forward (Epic Fight's idle turns the hips 31 degrees): read `docs/research/epic-fight-animator-traps.md` before making one. `client/SorcererStance` shows the Divergent Fist stance while the battle-mode stance of M2 winds up (`stance/StanceSync` tells the clients who is in it); it is a stand-in that step 3.1 looks at again.
- Global loot modifiers go in `data/neoforge/loot_modifiers/`.
- A new entity type that extends a vanilla mob is not in that mob's vanilla entity type tags. Since Minecraft 1.20.5 "undead" and "arthropod" come from tags, not from the Java class: add the type to `data/minecraft/tags/entity_type/` (`zombies`, `skeletons`, `arthropod`), or it drowns, ignores Smite and is healed by healing potions.
- The full table of gaps is section 10 of `docs/research/epic-fight-guide.md`. Read it before a step that uses an Epic Fight API new to this repo.

From the first version of this mod (2025), as checks for any player-data code:

- A test that calls a rule method proves the rule, not that the game ever calls it. NeoForge's fake player is never ticked, cannot be hurt and never joins a level, so no real event reaches it. A test of a listener, a packet or a command uses a real player from `gametest/TestPlayers`, as `gametest/RealEventGameTests` does. Such a player cannot be hurt for the first 3 seconds (vanilla spawn protection).
- Save and load each value under the same key. CE once reset to 0 on reload because the two keys differed.
- Copy every saved field on respawn. A Sorcerer once stopped being one after death.
- Put per-player timers in the player tick. The level tick runs once per loaded dimension, which tripled regeneration.

## Where things are

| Read | Before |
|---|---|
| `docs/roadmap-v0.1.md` | Any step: its row is the brief, section 14 holds open design questions and their defaults |
| `ROADMAP.md` | Questions about who does what in the step loop |
| `docs/research/epic-fight-guide.md` | Using an Epic Fight API: skills, movesets, damage hooks, entity patches |
| `docs/checks.md` | Registering a key, adding anything to an Epic Fight menu, testing beside Great Swordsman |
| `docs/ci.md` | A check on your pull request is red, or you add a GameTest or change the workflow |
| `docs/ai-notes.md` | Any step: the author's notes on what worked with agents. Read only |
| `docs/research/bare-hand-divergent-fist.md` | Step 3.1, the bare-hand mixin |
| `docs/research/epic-fight-animator-traps.md` | Making or registering a pose or a clip, or changing what a player shows while standing, guarding or being hit: the fixes of Dec 20 and how Epic Fight's animator layers clips |
| `docs/research/vfx-guide.md` and `docs/research/vfx/` | Effects work: Black Flash, Zone aura, hit-stop, Lodestone |
| `docs/codex-intake.md` | Bringing in files made by the presentation agent (Codex), or touching anything under `animmodels/` |
| `docs/animations.md` | Touching a clip under `animmodels/` (a reserved path: read the register first); after a Blender export, run `tools/clean_animations.py` as section 5 says |
| `README.md` | Development run commands and the project layout |
