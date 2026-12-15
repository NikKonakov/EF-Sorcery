# R3: Epic Fight core: combat, damage, hit effects, entity patches

Source: `epicfight (Epic Fight source checkout)`, branch 1.21.1, commit 48910370, version 21.17.3. All paths below are relative to `src/main/java/yesman/epicfight/`.

## 1. Damage pipeline for a player melee hit (Black Flash hook)

**Flow, server side:**
1. `AttackAnimation.hurtCollidingEntities` (`api/animation/types/AttackAnimation.java:221`) gets the colliders. For each target it builds the source with `getEpicFightDamageSource` (`:240`, `:302-333`). Phase properties are applied there: DAMAGE / ARMOR_NEGATION / IMPACT modifiers, STUN_TYPE, SOURCE_TAG, EXTRA_DAMAGE, and source position.
2. Base source for a player: `PlayerPatch.getDamageSource` (`world/capabilities/entitypatch/player/PlayerPatch.java:394-407`). It sets base armor negation and impact from attributes, plus `chargeWeapon`.
3. `PlayerPatch.attack` (`PlayerPatch.java:368-391`) stores the source in `this.epicFightDamageSource` and calls vanilla `player.attack(target)`. `MixinDamageSources` (`mixin/common/MixinDamageSources.java:29-40`) swaps the vanilla `playerAttack` source for the stored EpicFightDamageSource. Crit and sweep are disabled (`:380`).
4. NeoForge events are bridged in `platform/neoforge/event/NeoForgeEntityEvent.java:57-72`:
   - `LivingIncomingDamageEvent` goes to `VanillaEntityEventHooks.onDamageIncomes` (`api/event/impl/VanillaEntityEventHooks.java:178`). This fires **DELIVER_DAMAGE_INCOME** (cancelable, only when the attacker is a ServerPlayer, `:182-191`). Then `tryHurt` fires **TAKE_DAMAGE_INCOME** (`world/capabilities/entitypatch/LivingEntityPatch.java:396-405`), which can cancel, parry or set the result.
   - Armor: `MixinLivingEntity.getDamageAfterArmorAbsorb` (`mixin/common/MixinLivingEntity.java:102-113`) lets `calculateArmorNegation()%` of the damage bypass armor.
   - `LivingDamageEvent.Pre` goes to `onCalculateDamagePre` (`VanillaEntityEventHooks.java:212-363`). **Final damage is computed here**, in this order:
     1. TAKE_DAMAGE_PRE (`:222`): the victim attaches ValueModifiers.
     2. `getModifiedBaseDamage` → **MODIFY_ATTACK_DAMAGE** (`LivingEntityPatch.java:480-484`).
     3. **DELIVER_DAMAGE_PRE** (`:231-232`).
     4. Execution check (`:237`).
     5. `epicfightDamageSource.calculateDamageAgainst` (`:254`, `world/damagesource/EpicFightDamageSource.java:130-140`) gives modifiers plus `ExtraDamageInstance`s. The result goes into `setNewDamage`.
     6. Stun and knockback (`:263-349`).
   - `LivingDamageEvent.Post` fires **DELIVER_DAMAGE_POST** and **TAKE_DAMAGE_POST** with the final amount (`:372-384`).
5. Back in AttackAnimation, if damage was dealt: hit sound (`:248-252`) and `spawnHitParticle` (`:254`, `:335-339`).

**Where to multiply damage for Black Flash:** subscribe to `EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE` and call `event.getDamageSource().attachDamageModifier(ValueModifier.multiplier(X))`. The built-in skills do exactly this:
- `skill/passive/VengeanceSkill.java:67-81`
- `skill/passive/BonebreakerSkill.java:45-55`

In the same handler you can also call `attachImpactModifier(...)`, `setStunType(StunType.LONG / KNOCKDOWN)` and `addRuntimeTag(EpicFightDamageTypeTags.GUARD_PUNCTURE)`. Stun type and impact are read later, at `VanillaEntityEventHooks.java:267-271`, so those changes take effect.

Gotchas:
- `DealDamageEvent.Pre.setModifiedDamage` does nothing. The value is never read back (`VanillaEntityEventHooks.java:231-233`; see the javadoc at `api/event/types/entity/DealDamageEvent.java:27`). Use ValueModifiers instead.
- DELIVER_DAMAGE_PRE and DELIVER_DAMAGE_POST fire only for an `EpicFightDamageSource`, meaning attacks made by Epic Fight animations. They do not fire in vanilla mode.
- `ValueModifier` offers adder, multiplier and setter (`api/utils/math/ValueModifier.java:17-27`).

**Hit-stun and impact:**
- `StunType` values: NONE, SHORT, LONG, HOLD, KNOCKDOWN, NEUTRALIZE, FALL (`world/damagesource/StunType.java`).
- The stun shield absorbs SHORT and LONG when it is greater than impact (`:273-277`).
- SHORT stun time = `(0.25 + impact*0.1) * (1 - stunReduction)`. At 0.83 or more it is promoted to LONG (`:297-304`).
- Knockback is scaled by `40/weight` (`:344`).
- `ON_STUNNED` is cancelable and cancels all stun handling (`:280-286`).
- `APPLY_STUN` (`LivingEntityPatch.java:787-805`) can swap the hit animation. Bug: the `ApplyStunEvent` constructor never stores `stunTime` (`api/event/types/entity/ApplyStunEvent.java:14-19`), so `getStunTime()` starts at 0.

**Hitstop:** there is none in core. The closest tool is `LivingEntityPatch.pauseAnimator(Action.HARD_PAUSE, true/false)` (`LivingEntityPatch.java:725-741`). It pauses the animator and syncs `SPAnimatorControl` to trackers. You could pause attacker and victim for 2–4 ticks and then unpause (needs testing; it does not freeze movement).

## 2. Events for "gain CE on hit / when hit" and "on kill"

All are in `api/event/EpicFightEventHooks.java:31-51`:
- Dealt damage: `DELIVER_DAMAGE_POST` (`DealDamageEvent.Post`). Use `getModifiedDamage()` for the final amount and `getTarget()`.
- Took damage: `TAKE_DAMAGE_POST` (`TakeDamageEvent.Post`). Use `getDamage()` (final). It fires only when `source.getEntity() != null` (`VanillaEntityEventHooks.java:379`).
- Kill: `KILL_ENTITY` (`KillEntityEvent`; `getKilledEntity()`, `getDamageSource()`), posted from `LivingDeathEvent` (`VanillaEntityEventHooks.java:131-133`).
- Also available: `ON_DODGE`, `ATTACK_PHASE_END` (`api/animation/types/AttackAnimation.java:181,216`), `COMBO_ATTACK`, `NBT_SAVE` / `NBT_LOAD`.

All entity hooks are SERVER-sided.

Two ways to subscribe (`api/event/EpicFightEventHooks.java:12-19`):
```java
// A) Global: register once in the mod constructor; filter by patch type
EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(event -> {
    if (event.getEntityPatch() instanceof ServerPlayerPatch sp) { /* +CE by event.getModifiedDamage() */ }
}, "sorcery:ce_gain", 0);   // EventHook.java:261

// B) Per entity, removable (this is how skills do it)
patch.getEventListener().registerEvent(EpicFightEventHooks.Entity.KILL_ENTITY,
    event -> {...}, IdentifierProvider.constant("sorcery:zone"), priority);   // EntityEventListener.java:130-140
patch.getEventListener().removeListenersBelongTo(IdentifierProvider.constant("sorcery:zone"));
```
- `postWithListener` merges the global and per-entity listeners, ordered by priority (`api/event/EventHook.java:221-236`).
- The template to copy is the built-in weapon-charge-on-hit listener in `ServerPlayerPatch` (`world/capabilities/entitypatch/player/ServerPlayerPatch.java:52-72`).
- Skills attach listeners with themselves as the identifier and remove them on unequip (`skill/Skill.java:263`). So "Zone" could be a Skill whose listeners exist only while it is active.
- Plain NeoForge events (`LivingDamageEvent.Post`, `LivingDeathEvent`) also work. However, they don't hand you the `EpicFightDamageSource`, and their order relative to Epic Fight's own subscribers is not controlled.

## 3. Hit particles, custom particles, visuals

- `HitParticleType extends SimpleParticleType` (`particle/HitParticleType.java`). It carries a `positionProvider` and an `argumentProvider`, with presets CENTER_OF_TARGET, RANDOM_WITHIN_BOUNDING_BOX, MIDDLE_OF_ENTITIES, ATTACKER_XY_ROTATION and others (`:15-59`).
- `spawnParticleWithArgument(ServerLevel, target, attacker)` calls `ServerLevel.sendParticles(..., count 0, args...)`, so it is **server-callable** (`:74-87`).
- Registration: `registry/entries/EpicFightParticles.java:40-43,55`, for example `HIT_BLUNT = new HitParticleType(true, RANDOM_WITHIN_BOUNDING_BOX, ZERO)`.
- Client provider: `RegisterParticleProvidersEvent` in `client/platform/neoforge/event/ClientModBusEvent.java:42-43`. `registerSpriteSet` takes a sprite JSON from `assets/epicfight/particles/hit_blunt.json`; `registerSpecial` is used for mesh particles.
- Implementations: `client/particle/HitParticle.java` (full-bright translucent sprite sheet) and `HitBluntParticle.java:11-27` (spawns 7 `DUST_EXPANSIVE` sub-particles on the client).
- Which particle a hit uses: the phase property `AttackPhaseProperty.PARTICLE`, otherwise the weapon's `CapabilityItem.getHitParticle()` (default HIT_BLUNT, `world/capabilities/item/CapabilityItem.java:405`) (`AttackAnimation.java:335-339`, `api/animation/property/AnimationProperty.java:335`).

**Black Flash particle recipe:**
1. Register `BLACK_FLASH = new HitParticleType(true, CENTER_OF_TARGET, ATTACKER_XY_ROTATION)` in the addon's ParticleType DeferredRegister.
2. Add a client provider (copy `HitBluntParticle` or `EviscerateParticle`, with a black/red sprite set and extra sub-particles).
3. In a `DELIVER_DAMAGE_POST` listener (server side), when the hit was a Black Flash, call `BLACK_FLASH.get().spawnParticleWithArgument((ServerLevel) target.level(), target, attacker)` and `level.playSound(null, ...)`. Alternatively, put it on the animation phase via the `PARTICLE` and `HIT_SOUND` properties.

**Other visual hooks:**
- `EntityDecorations` (`world/capabilities/entitypatch/EntityDecorations.java`) provides `addColorModifier`, `addOverlayCoordModifier`, `addLightModifier`, `addParticleGenerator` (ticked, `:164-169`), `addDecorationOverlay` (texture overlay on the model) and `addTrailInfoModifier`, all keyed by IdentifierProvider. This fits a "Zone" aura or tint.
- Examples are driven by `SPEntityPairingPacket` (`LivingEntityPatch.java:209-264`; ash tint plus particle generator at `:239-264`).
- Weapon trails: `api/client/animation/property/TrailInfo.java` and `ClientAnimationProperties.TRAIL_EFFECT` (`:29`).
- Camera: `api/client/camera/EpicFightCameraAPI.java` is client-only and offers `zoomIn()` / `zoomOut(ticks)` (`:144-156`) and `setCameraRotations`. **There is no screen-shake API in core** (grep for "shake" finds nothing). You would need your own client-side camera event.

## 4. Mobs: patches, AI, custom "cursed" variants

- Patches are keyed by **EntityType** (`world/capabilities/provider/CommonEntityPatchProvider.java:47-94`). Vanilla registrations are at `:49-86`.
- Addons hook in with `EpicFightEventHooks.Registry.ENTITY_PATCH`: `event.registerEntityPatch(MY_TYPE, CursedZombiePatch::new)` (`api/event/types/registry/EntityPatchRegistryEvent.java:36-45`). This is posted at common setup (`main/EpicFightMod.java:289`), so register the listener in the mod constructor.
- Datapack overrides win over Java registrations (`CommonEntityPatchProvider.java:150`).
- Unpatched mobs get `GlobalMobPatch` if the `globalStun` rule is on (`:158`).
- Attributes are auto-added for any patched entity: WEIGHT, IMPACT, ARMOR_NEGATION, MAX_STRIKES, STUN_ARMOR, etc. (`mixin/common/MixinLivingEntity.java:~40-60`).

**AI:**
- `MobPatch.onJoinWorld` → `initAI` removes vanilla `MeleeAttackGoal` and similar goals (`world/capabilities/entitypatch/MobPatch.java:50-74`).
- `HumanoidMobPatch.setAIAsInfantry` adds `AnimatedAttackGoal(CombatBehaviors)` and `TargetChasingGoal` (`world/capabilities/entitypatch/HumanoidMobPatch.java:119-126`).
- Behaviors are chosen per weapon category and style (`:78-117`). An empty hand uses `MobCombatBehaviors.HUMANOID_FIST` (`gameasset/MobCombatBehaviors.java:41`; the builder DSL is weight, cooldown, looping, then `nextBehavior(animation, withinDistance, ...)`).
- Simplest Java route: `class CursedZombiePatch extends ZombiePatch` (`world/capabilities/entitypatch/mob/ZombiePatch.java`). Override `setWeaponMotions` / `getHoldingItemWeaponMotionBuilder` / `initAnimator` and add per-entity event listeners (for example, CE drain on hit).
- For a new EntityType you must also register an armature (`gameasset/Armatures.java:99`, `registerEntityTypeArmature`) and a client renderer (`EpicFightClientEventHooks` → `RegisterPatchedRenderersEvent.AddEntity.addPatchedEntityRenderer`, `api/client/event/types/registry/RegisterPatchedRenderersEvent.java:42`).

**Datapack route:** JSON at `data/<ns>/epicfight_mobpatch/<entity_path>.json`, loaded by `api/data/reloader/MobPatchReloadListener.java:67,84-121`.
- `"preset": "minecraft:zombie"` reuses a Java patch and also registers its armature (`:312-316`).
- Otherwise use `isHumanoid`, `model`, `armature`, `renderer`, `faction`, `attributes{impact, armor_negation, max_strikes, stun_armor, attack_damage, chasing_speed, scale}` (`:318-334`, `:431-437`), `default_livingmotions`, `stun_animations`, `swing_sound`, `hit_sound`, `hit_particle` (`:335-360`), and `combat_behavior` or `humanoid_weapon_motions` (`:366-377`).
- Behavior series JSON keys: `weight`, `cooldown`, `canBeInterrupted`, `looping`, `behaviors[{animation, conditions[{predicate, ...}]}]` (`:480-519`).
- Condition predicates (`registry/entries/EpicFightConditions.java:40-49`): `within_distance`, `within_eye_height`, `within_angle`, `health`, `random_chance`. Addons can register more conditions into that registry.

**Variants of the same EntityType:** use `branch_0..n` with `"condition":{"predicate":"has_tags","tags":[...]}`, which matches entity scoreboard tags (`MobPatchReloadListener.java:135-149,264-299`; `data/conditions/entity/HasCustomTag.java:42`).

**Risk:** the patch is created on `EntityConstructing` (`platform/neoforge/event/NeoForgeEntityEvent.java:19-20`, `world/capabilities/provider/AttachmentEntityPatchProvider.java:24`). That happens before NBT tags load, so a tag branch may never match a summoned or saved mob. This needs testing. A dedicated `sorcery:cursed_zombie` EntityType (extending Zombie) with a preset or a Java patch is the safer path. Drops are vanilla (loot table) or `LivingDropsEvent`.

## 5. Stamina storage and sync (model for CE) and the weight/armor penalty

**Storage and sync:**
- Stamina is an `ExpandedEntityDataAccessor<Float>` registered in `registry/entries/EpicFightExpandedEntityDataAccessors.java:33-35` (persistent codec plus FLOAT stream codec). It is added in `PlayerPatch.registerExpandedEntityDataAccessors` (`PlayerPatch.java:114-117`).
- Get and set: `PlayerPatch.java:420-438`. `set` clamps to the `MAX_STAMINA` attribute.
- `ExpandedSyncedData.set` marks the value dirty on the server (`world/entity/data/ExpandedSyncedData.java:88-98`). `MixinServerEntity.sendDirtyEntityData` sends dirty data to trackers every tick (`mixin/common/MixinServerEntity.java:23-33`). The client applies it via `network/EpicFightClientBoundPayloadHandler.java:238`.
- Regen: `PlayerPatch.java:206-225`. `staminaRegenAwaitTicks` is reset to 30 by `resetActionTick` on every START_ACTION (`:93-99`, `:516-519`). The rate comes from the `STAMINA_REGEN` attribute.
- Consumption is skill-driven: `consumeForSkill` → `SkillConsumeEvent` (CONSUME_SKILL, which can change the amount or resource type) → `Skill.Resource.STAMINA.consumer` (`PlayerPatch.java:484-513`, `skill/Skill.java:559-600`). `Skill.Resource` is an enum, so a "CE" resource can't be added to it without a mixin.
- Persistence: ExpandedSyncedData save/load is only wired for respawn copy (`PlayerPatch.java:151-163`). For disk persistence use the `NBT_SAVE` / `NBT_LOAD` hooks (`world/capabilities/entitypatch/EntityPatch.java:64-70`).

**CE options:**
- (a) Register your own `ExpandedEntityDataAccessor` in the `EpicFightRegistries.Keys.EXPANDED_ENTITY_DATA_ACCESSOR` DeferredRegister. Key registration on a patch is `protected registerExpandedEntityDataAccessors` called in the constructor (`LivingEntityPatch.java:108-133`). `ExpandedSyncedData.register` is public, but calling it from outside, after construction, is fragile.
- (b) **Recommended:** a NeoForge data attachment on Player, plus your own S2C payload for HUD sync, plus Epic Fight event listeners for gain and decay.

**Weight and armor:**
- Armor adds the `WEIGHT` attribute per piece via `ArmorCapability.getAttributeModifiersForArmor` (`world/capabilities/item/ArmorCapability.java:80-88`; applied in `LivingEntityPatch.updateArmor`, `:813-823`).
- Base weight = bounding box × 37.037 (`LivingEntityPatch.java:149-154`).
- Penalties, scaled by gamerule `weightPenalty` 0–100 (`world/gamerule/EpicFightGameRules.java:86-91`):
  - Stamina cost × `((weight/40 − 1) * attenuation + 1)` (`PlayerPatch.java:424-429`).
  - Attack speed is reduced when weight > 40 (`LivingEntityPatch.java:503-515`).
- There is no armor-points threshold logic. For "armor > 7", read `player.getArmorValue()` and either apply a transient AttributeModifier (for example on `STAMINA_REGEN`, attack speed, or your CE gain) or add a ValueModifier in DELIVER_DAMAGE_PRE / MODIFY_ATTACK_DAMAGE.

**Effects:** `world/effect/VisibleMobEffect.java` is a MobEffect with a custom icon. The registry holds `STUN_IMMUNITY` and `INSTABILITY` (`registry/entries/EpicFightMobEffects.java:19,30`). `STUN_IMMUNITY` blocks SHORT, LONG and KNOCKDOWN stuns (`VanillaEntityEventHooks.java:296,311,320`). A "Zone" buff can be an ordinary MobEffect plus attribute modifiers.
