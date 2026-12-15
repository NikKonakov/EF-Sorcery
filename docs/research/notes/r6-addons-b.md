# R6 — Addons B: Drawlade Counter (parry timing) + Epic Fight: Skill Tree

Paths below are relative to:
- A = `addons/iceberries_EpicFightDrawladeCounter-1.21.1/src/main/java/com/ice_berry/drawlade_counter/`
- B = `addons/Antikythera-Studios_epicskills/src/main/java/com/yesman/epicskills/`
- EF = `epicfight (Epic Fight source checkout)/src/main/java/yesman/epicfight/`

## 0. Versions
- **A**: MC 1.21.1, NeoForge `21.1.220`, Epic Fight `21.12.5` (Modrinth maven), ModDevGradle 2.0.140; also pulls Cloth Config 15.0.140 + Architectury 13.0.8 as `implementation` (unused by the code I read). EF is declared **optional** in `neoforge.mods.toml:92-96`, which is why every EF call goes through reflection.
- **B**: MC 1.21.1, NeoForge `21.1.219`, compiles against EF `21.15.6-mc1.21.1-neoforge`, runtime range `[21.12.1,)`, required. Mod version 21.3.3, GPL. Controlify is compileOnly.
- Both bind a default key to **N** (A `NEXT_WEAPON`; B `OPEN_SKILL_TREE`, `client/input/EpicSkillsKeyMappings.java:15`), so they clash out of the box. Pick a different default for Buffer.

## 1. (A) Perfect-guard timing window, and how it maps to Black Flash

**Detection is client-side and measured in wall-clock time, not ticks.**
- `client/input/WeaponSwitchHandler.java:134-214` (ClientTickEvent.Post): it reads the EF lock-on target (`EFSkillIntegration.getLockOnTarget`, reflection to `PlayerPatch.getTarget()`, `until/epicfight/EFSkillIntegration.java:295`). If `EntityState.getLevel() > 0` (EF `PHASE_LEVEL`: 0 idle, 1 anticipation, 2 attacking, 3 recovery; `EFSkillIntegration.java:335-363`, EF `api/animation/types/EntityState.java:44,128`), it reads `AttackAnimation.phases[0].preDelay` through reflection on `Animator.baseLayer.animationPlayer` (`EFSkillIntegration.java:419-493`; it skips `Animator.findFor` because, per a comment, that method is bugged, `:412-414`).
- Window = `[now + preDelay*ratio, now + preDelay]` in ms using `System.currentTimeMillis()` (`WeaponSwitchHandler.java:189-192`). `ratio` comes from config `perfectGuardWindow` (default 0.8, `config/Config.java:39-42`), so the window is the last 20% of the wind-up. A 1-second debounce stops the same swing from re-arming (`:184`).
- When the weapon-cycle key is pressed inside the window (`:90-104`), the client sends an empty `PerfectGuardTriggerPacket`. The red crosshair reads the same static fields (`client/gui/PerfectGuardCrosshairOverlay.java:52`).

**Server side trusts the client's timing.** `PerfectGuardTriggerPacket.handle` (`network/packets/PerfectGuardTriggerPacket.java:41-55`) leads to `EFEventsHandler.handlePerfectGuardTrigger` (`until/epicfight/EFEventsHandler.java:123-158`). The server only checks that the server-side lock target is in any attack phase (level > 0). It then writes a "pending parry" (tick + target id) into `player.getPersistentData()` with a 100-tick timeout (`:59-98`). If the player is already guarding, it counters `lastHurtByMob` straight away (`:147-154`).

**The counter fires through LivingIncomingDamageEvent at two priorities** (`EFDCMod.java:95-96`):
- HIGH (`:167-187`): if the attacker is the pending target, it force-activates EF's Guard skill by reflection, calling `SkillContainer.requestHold` (`EFSkillIntegration.java:558-592`), so EF's own guard (stamina, animation, sound) handles the hit.
- LOW (`:197-225`): if the event was cancelled (the guard worked), it calls `cancelGuard` and `ParryCounterHandler.triggerPerfectGuard`. If not, it cancels the damage itself and counters anyway, which makes the hit a guaranteed negate.

**Damage boost** (`combat/ParryCounterHandler.java`):
- `PerfectGuardEvent.fire` is a cancellable custom event (`:62`).
- The counter is an immediate AoE: a 180° cone in range (`findCounterTargets :209`). It deals `(attackStrengthScale + ATTACK_DAMAGE) * multiplier` via `target.hurt(playerAttack)` (`:154-160`), then knockback, `invulnerableTime = 0` (`:166`), and data-driven mob effects and sound.
- `grantEnhancedAttack` (`:79`) also sets a "next attack is buffed" flag. But `consumeEnhancedAttack` (`:114`) is only exposed through `api/IWeaponFlowAPI.java:98` and **nothing in the mod consumes it**, so the "enhanced next hit" is dead code. The flag also lives in two places: persistent NBT, plus a capability countdown (`capability/WeaponFlowCapability.java:178-183`) that expires without clearing the NBT.

**What carries over to Black Flash**
- Reuse the *phase idea*, not the implementation. For Black Flash the window belongs to the **player's own** swing, so read it on the **server** from `ServerPlayerPatch.getEntityState().getLevel()` (plain API, no reflection), and count **ticks** from the 1→2 transition in a PlayerTickEvent. That is how EF's own parry does it: `skill/guard/ParryingSkill.java:101` (`tickCount - LAST_ACTIVE < parryWindow`, default 8 ticks, `:53-56`).
- Apply the crit in EF's `EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE` with `DealDamageEvent.Pre#setModifiedDamage` (`EF api/event/EpicFightEventHooks.java:33`, `api/event/types/entity/DealDamageEvent.java:50,59`). Avoid a separate `target.hurt` the way A does it; that path skips EF's damage pipeline (stun, impact, armor negation).
- The client gets only a cosmetic hint, like A's crosshair. It never gets authority.
- "Zone" fits a server-ticked state with a remaining-ticks counter synced to the client, which is A's `perfectGuardRemainingTicks` idea done properly in one place.

## 2. (A) Capability storage/sync, HUD, keybinds, packets

**Storage has bugs; do not copy it.**
- `capability/WeaponFlowProvider.java` registers an `EntityCapability.createVoid` (`:24-28`, `EFDCMod.java:124-130`). The backing objects sit in a **static `ConcurrentHashMap<UUID,…>`** (`:31-44`), saved to `getPersistentData()` only on logout (`:49-56`, `EFDCMod.java:148-151`).
- In singleplayer the client and the integrated server share that map, so `tick()` runs twice per tick: server `EFDCMod.java:254-264`, client `client/EFDCClient.java:81-91`.
- A crash loses data, and nothing syncs on login.

On NeoForge 1.21.1 the right tool is **`AttachmentType` with `.serialize(codec)` plus `.copyOnDeath()`** (B also skips this; see §3).

**Packets**: `network/NetworkHandler.java:22-53` uses the standard `RegisterPayloadHandlersEvent` → `registrar("1").playToServer/playToClient` with record payloads and `StreamCodec` (e.g. `PerfectGuardStatePacket` byte+varint), sent with `PacketDistributor.sendToPlayer/sendToServer`. The handlers use `context.enqueueWork`. This is clean and copyable for `SyncCEPayload(int ce, int max, int bufferTicks)` (S2C) and `BufferKeyPayload(boolean pressed)` (C2S).

**HUD**: a `@Mod(dist=CLIENT)` second entry class (`client/EFDCClient.java:26-39`) → `RegisterGuiLayersEvent`, then `event.registerAbove(VanillaGuiLayers.HOTBAR, id, layer)` (`client/gui/WeaponFlowHud.java:34-36`). The layer implements `LayeredDraw.Layer.render(GuiGraphics, DeltaTracker)` and draws with `graphics.fill` / item renders (`:39-75`). The crosshair registers above `VanillaGuiLayers.CROSSHAIR` (`PerfectGuardCrosshairOverlay.java:42-44`). Note its `RED_COLOR = 0xFF0000FF` (`:35`) is ARGB, so it actually draws **blue**. This is directly reusable for a CE bar (fill rect scaled by `ce/max`, sitting above HOTBAR or next to EF's stamina bar).

**Keybinds**: static `KeyMapping`s (`client/input/EFDCKeyBindings.java:18-31`, KEYSYM V/N), registered in `RegisterKeyMappingsEvent` (`EFDCClient.java:44-47`) and polled with `consumeClick()` inside `InputEvent.Key` (`WeaponSwitchHandler.java:76-84`). For a hold-style **Buffer** key, poll `isDown()` in ClientTickEvent and send a packet only when the state changes. B adds a `KeyConflictContext.IN_GAME` to its mapping, which is worth copying.

**Verdict:** the HUD layer, payload registration and KeyMapping patterns are reusable. Replace the capability storage and the reflection.

## 3. (B) Skill trees, ability points, loot

**Data format.** There are two datapack registries, registered with a network codec so they auto-sync to clients (`EpicSkills.java:78-81`):
- `data/<ns>/epicskills/tree/<id>.json`: the `SkillTree` record (`skilltree/SkillTree.java:23-44`), with `menu_color`, `conditions` (a vanilla `EntityPredicate`), `unlock_tip`, `locked`, `hidden`, `disabled`, `priority`.
- `data/<ns>/epicskills/entry/<same id>.json`: the `SkillTreeEntry` (`skilltree/SkillTreeEntry.java:27-55`), a list of `Node{skill (EF Skill registry id), parents[{skill, control_points}], conditions, custom_condition, unlock_tip, ability_points, position_in_screen [x,y], hidden, import}`. An entry is matched to a tree by **same id** (`neoforge/attachment/SkillTreeProgression.java:102-110`), and entries are sorted by `priority`. Example: `src/generated/resources/data/epicskills/epicskills/entry/battleborn.json` (meteor_slam is gated by a `killed ender_dragon` stat predicate).

**Datagen.** `common/data/SkillTreeProvider.java` is an abstract `DataProvider` that writes both files (`:33-55`). Its fluent builder: `newPage(modid,name)` (`:64`), `menuBarColor` (`:164`), `setLocked(EntityPredicate)` (`:172`), `newNode(Holder<Skill>)` (`:205`), `.addParent(skill, Vec2i…)` (`:293`), `.abilityPointsRequirement` (`:269`), `.unlockCondition` (`:237`), `.hasCustomUnlockCondition` (`:245`), `.done()`. Wired in `data/DataEvents.java:16-19`. A dependent mod can subclass it.

**Node unlocking.**
- On the server, `ServerBoundUnlockSkillRequest` → `network/EpicSkillsServerBoundPayloadHandler.java:34-67` → `canUnlockNode(..., consume=true)` checks that the tree is UNLOCKED, the node is UNLOCKABLE, and there are enough AP, then deducts (`SkillTreeProgression.java:303-329`) → `unlockNode` (`:338-346`) → auto-equips into the first empty EF `SkillContainer` of the skill's category (`:45-58`).
- Node states are LOCKED / UNLOCKABLE / UNLOCKED, propagated parent→child (`:518-624`). A predicate-gated node waits in `unlockAwaitingNodes` and is re-checked every `updateInterval` ticks (`tick() :212-245`, called from `event/GameEvents.java:71-77`).
- `custom_condition: true` nodes never auto-unlock. Your code must call `SkillTreeProgression.unlockNode(treeId, skill)` (public API; see `registry/entry/EpicSkillsSkillTrees.java` javadoc).
- **Constraint**: nodes must be EF `Skill`s whose category is `learnable()`, otherwise they are skipped with a warning (`SkillTreeProgression.java:121-124`).

**Ability points storage.**
- `registry/entry/EpicSkillsAttachmentTypes.java:17-31`: `AttachmentType.builder(AbilityPoints::new).build()`, with **no serializer and no copyOnDeath**.
- Persistence piggybacks on EF's `EpicFightEventHooks.Entity.NBT_LOAD/NBT_SAVE` (`EpicSkills.java:94-119`). The attachments are created eagerly in `EntityConstructing` (`GameEvents.java:33-40`), copied manually on Clone (`:80-103`), and synced through EF's `EpicFightNetworkManager` with a dirty flag (`AbilityPoints.java:105-122`).
- AP come from XP conversion (`AbilityPoints.java:57-78`) or from using an ability stone (`world/item/AbilityStoneItem.java:90-104`). That `use` runs on both sides and never `markDirty()`s, so the client value relies on the next sync.

**Loot.**
- (a) Mob drops: a GLM `AbilityStoneLootModifier` (`data/loot/AbilityStoneLootModifier.java:23-51`, codec registered at `registry/entry/EpicSkillsGlobalLootModifer.java:67-69`). It adds a stone when `THIS_ENTITY` is in the entity-type tag `epicskills:ability_stone_dropper`, with conditions in JSON: `random_chance 0.015` + `killed_by_player` (`src/main/resources/data/epicskills/loot_modifiers/abiliity_stone_loot_modifier.json`).
- **Bug**: the GLM list sits at `data/forge/loot_modifiers/global_loot_modifiers.json`. NeoForge 1.21.1 reads `data/neoforge/loot_modifiers/…`, which is where EF core puts its own (`epicfight (Epic Fight source checkout)/src/main/resources/data/neoforge/loot_modifiers/global_loot_modifiers.json`). So the mob drop very likely never loads.
- (b) Chest loot is injected in code via `LootTableLoadEvent` (`GameEvents.java:105-172`).

**Fit for Sorcery**
- *Tiers as a tree*: only if each tier (Divergent Fist Spark / Control / Mastery / Maximum) is a separate EF `Skill` in a learnable category, so that unlocking it equips it into a slot. Divergent Fist is one technique that levels up, so a linear chain of 4 nodes would equip 4 separate skills, or fight over the same slot. Simpler: keep `tier` as an int in your own attachment, and gate tier-ups with relic cost + CE/Black-Flash stats.
- *Cursed Relics like ability stones*: yes, copy the pattern: an item whose `use()` grants a resource, plus a GLM conditioned on an entity tag (`sorcery:cursed_mobs`) + `killed_by_player`. Put the JSON under `data/neoforge/…`, and do the work on the server only (`if (!level.isClientSide)`), then sync.
- **Dependency**: do **not** hard-depend for v0.1. It adds a required mod and ties you to EF ≥21.12.1 and its NBT hooks, while the tree only manages EF-equippable skills. Copy the patterns: a datapack registry with a Codec, a dirty-flag sync, GLM+tag. Later you could ship an *optional* compat datapack (a Sorcery tree under `data/sorcery/epicskills/tree|entry/`) loaded only when `epicskills` is present. That needs no Java dependency, as long as your tier skills are real EF skills.

## 4. Copy vs avoid

**Copy**
- Payload registration with records + `StreamCodec`, and `enqueueWork` (A `NetworkHandler.java:22-53`).
- GUI layer via `registerAbove(VanillaGuiLayers.X)` (A `WeaponFlowHud.java:34`).
- A client-only `@Mod(dist=CLIENT)` entry class (A `EFDCClient.java:26`).
- The phase-level read (`EntityState.getLevel()`) to detect wind-up and attack, through the direct API.
- The HIGH/LOW priority pair on `LivingIncomingDamageEvent` to run before and after EF's guard (`EFDCMod.java:95-96`).
- Cancellable custom events (`PerfectGuardEvent`) as an extension API.
- Data-driven per-weapon tuning via a reload listener (A `config/DataDrivenLoader.java`, `data/.../efdc/support_attacks/*.json`).
- Codec records + datapack registries with network sync (B `EpicSkills.java:78-81`).
- A fluent datagen provider (B `SkillTreeProvider`).
- A dirty-flag resource sync on PlayerTick at `updateInterval` (B `GameEvents.java:71-77`, `AbilityPoints.java:105-122`).
- GLM + entity tag + JSON conditions (B loot).
- Admin commands for points and trees, useful for testing (B `server/commands/*`).

**Avoid**
- A's blanket reflection with silent `catch (Exception) → false` (`EFSkillIntegration.java` throughout). Depend on EF at compile time (you already require it) and call the API directly.
- Client-authoritative timing with `System.currentTimeMillis()` (`WeaponSwitchHandler.java:62,191`). Use server ticks.
- A static UUID cache as the capability store, and persisting only on logout (`WeaponFlowProvider.java:31,49`).
- Keeping state twice (persistent NBT + capability) (`ParryCounterHandler.java:79-91`).
- A raw `target.hurt` + `invulnerableTime = 0` for counters (`:160-166`). Modify EF damage events instead.
- A's leftover MDK example block, item and config entries (`EFDCMod.java:59-71`, `Config.java:20-32`).
- B's attachments without a serializer, which depend on EF's NBT hooks. Use `.serialize(Codec)` + `.copyOnDeath()` instead.
- B's `System.out.println` in the propagation loop (`SkillTreeProgression.java:598`).
- B's wrong `data/forge` GLM path.
- B's server payload handler, which lacks `enqueueWork` (`EpicSkillsServerBoundPayloadHandler.java:34`). That is fine only if handlers default to the main thread.
- Default keybind N, which collides between the two addons.
