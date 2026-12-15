# R7-C: Wither-May-Craft (Devil Trigger) and Epic-Hamon — meter/empowered-state patterns for Sorcery

Paths below are relative to `addons/KadoMUI_Wither-May-Craft/src/main/java/com/voidjam/wmc/port/` (WMC) and `addons/MakutaZeml_Epic-Hamon/src/main/java/com/zeml/epic_hamon/` (Hamon). EF 1.21.1 refs are under `epicfight (Epic Fight source checkout)/src/main/java/yesman/epicfight/`.

**Versions, corrected:** WMC is Forge **1.20.1** (`build.gradle:6,20,49`, forge 47.4.4) on a recent EF 20.x build. It already uses `AnimationAccessor`, `SkillDataKey` DeferredRegister and `SkillBuildEvent.createRegistryWorker`. **Epic-Hamon is not 1.20.1. It targets Forge 1.16.5** (`build.gradle:39,140`, mods.toml `[1.16.5,1.17)`) with EF 1.16.5 (`curse.maven:epic-fight-mod-405076:4867904`) and depends on Ripples of the Past (`jojo`). Read it for ideas only. None of its code ports as it is.

---

## 1. Resource meter design

### WMC Devil Trigger (DT)
- **Pure logic class**, with no Minecraft dependency: `deviltrigger/DevilTriggerMeter.java:4-56`. It holds `charge` (double), `active`, `elapsed` (0..19 tick sub-counter) and `capacity`.
  - Constants (`:5-10`): CAPACITY 100, MINIMUM_ACTIVATION 30, drain 0.25/tick (5/s), +50% damage, +25% speed, heal 2 HP/s.
  - The constructor sanitises its inputs (`:19-24`): it clamps the charge and NaN becomes 0. The client reuses it to validate packets (`client/DevilTriggerClient.java:36`).
- **Storage:** there is no capability. The state goes in `player.getPersistentData()` under `"occ.devil_trigger"` (`deviltrigger/DevilTrigger.java:16,20-38`). Each event rebuilds a `DevilTriggerMeter` from NBT, mutates it and calls `save()`.
  - The capacity is world-wide `SavedData` (`deviltrigger/DevilTriggerSettings.java:8-28`) plus per-player orb upgrades (`orb/OrbProgress.java:29`, purple orbs then `refreshCapacity` at `:65`).
  - The `/wmc deviltrigger capacity <n>` op command lives in `deviltrigger/DevilTriggerCommands.java:10-30`.
- **Fill rules:**
  - Damage dealt: Forge `LivingDamageEvent` at LOWEST priority (`DevilTrigger.java:86-95`). It gains `min(finalDamage, target.getHealth())`, which is post-armor damage capped to overkill (`:93`). It fills only while **inactive** (`DevilTriggerMeter.java:31-33`). It ignores self-damage and spectators.
  - **No fill on damage taken or on kill.**
  - Flat grants: `grantCharge` (`DevilTrigger.java:39-44`, `DevilTriggerMeter.java:35-37`) works even while active. White orb = +50 per orb (`orb/OrbProgress.java:58`). A gold-orb revive refills the meter (`:89`).
- **Decay:** none while idle. While active it drains 0.25/tick (`DevilTriggerMeter.java:46-53`) and auto-stops at 0.
  - Death zeroes the charge (`die()`, `:55`; `DevilTrigger.java:115-117`).
  - Login and logout force inactive but keep the charge (`:118-123`).
  - Clone keeps the charge unless death (`:124-132`).
- **Sync:** its own `SimpleChannel` "wmc:devil_trigger", v2 (`deviltrigger/DevilTriggerNetwork.java:21-22`). The S2C `State(uuid, charge, active, capacity)` is at `:37-50`.
  - `syncOwner` (owner only) runs on every charge gain and every 4 ticks while active (`DevilTrigger.java:94,108`).
  - `syncTracking` (TRACKING_ENTITY_AND_SELF) runs on toggle, stop, respawn and dimension change (`:52,84,134,137`).
  - `StartTracking` pushes the state to new observers (`:139-142`).
  - The client caches state in `Map<UUID,State>` (`client/DevilTriggerClient.java:26,35-42`) and clears it on logout (`:98`).
- **HUD:** a vanilla overlay, `RegisterGuiOverlaysEvent.registerAboveAll("devil_trigger")` (`client/DevilTriggerClient.java:53-67`).
  - It draws a 92×7 bar above the hotbar (`y = height-65`).
  - Colour encodes state: active red `0xFFDA264D`, ready (≥ min) purple, otherwise dim.
  - A translatable label shows charge/capacity.

### Epic-Hamon
- **The energy itself is not stored by the addon.** It is RotP's `INonStandPower` (`getEnergy/getMaxEnergy/consumeEnergy`, used at `mixin/MixinAttackAnimation.java:60,66,85-87`). RotP owns regen, sync and its HUD.
- The addon only stores **which Hamon "action" is armed**: a `String action` in a Forge 1.16 capability attached to every `LivingEntity`.
  - The capability: `capability/LivingData.java:14-41`, `LivingDataProvider.java:14-37`, `CapabilityHandler.java:24-48`.
  - It is NBT-serialised (`LivingData.java:52-62`).
- **Selection:** the client polls RotP's action wheel each tick (`util/GameplayHandler.java:21-45`) and sends `ActionOnPacket(actionId)` C2S on every tick (`network/packets/client/ActionOnPacket.java:28-36`). That is wasteful.
  - The server echoes `HamonActionOnPacket(entityId, action)` back to the owner only (`capability/LivingData.java:20-24`, `network/packets/server/HamonActionOnPacket.java`).
  - `syncWithAnyPlayer` is a stub (`LivingData.java:40-42`), so other clients never learn the action.

---

## 2. Empowered-state activation

### Devil Trigger: keybind → packet → state
1. `KeyMapping key.wmc.devil_trigger` defaults to V (`client/DevilTriggerClient.java:27-28`, registered `:44`).
2. `ClientTickEvent` END runs `consumeClick` and sends an empty `Toggle` C2S (`:78-85`). It is guarded by screen, focus and spectator checks.
3. The server handler rate-limits to one toggle per 4 ticks per player with a `WeakHashMap` (`DevilTriggerNetwork.java:20,26-35`). It then calls `DevilTrigger.toggle` (`DevilTrigger.java:45-54`). `toggle()` turns it off if active. Otherwise it requires `charge >= 30` (`DevilTriggerMeter.java:38-44`).
4. Effects:
   - **Stats:** transient `AttributeModifier`s with fixed UUIDs. ATTACK_DAMAGE gets ×(1+0.5) MULTIPLY_TOTAL and MOVEMENT_SPEED gets ×(1+0.25) (`DevilTrigger.java:55-77`). They are re-asserted every tick (`:100,104`).
   - "Sin DT" adds +50% damage, +10% speed and a 10% higher jump apex when the Devil Sword is anywhere in the inventory (`SinDevilTriggerRules.java:4-32`; jump at `DevilTrigger.java:110-114` and client side `DevilTriggerClient.java:71-77`).
   - **Healing:** 2 HP per second (`DevilTrigger.java:106`).
   - **Equipment swap:** real armour items with Curse of Binding and Unbreakable replace the player's armour, and the originals are backed up to persistent NBT (`deviltrigger/DevilTriggerEquipment.java:46-71`). Pieces removed externally are re-forced (`:62-69`). Restore and return happen on end (`:73-91`). Dropped DT armour is cancelled (`:113-117`). The armour emits dust particles (`DevilTriggerArmorItem.java:57-62`).
   - **Visuals in EF mode:** `PatchedRenderersEvent.Modify` adds a `PatchedLayer` that draws the DT armour textures on EF's posed `HumanoidMesh` armour models. It also suppresses the normal armour layer while active (`epicfight/client/DevilTriggerEpicFightClient.java:27-87`). The vanilla fallback layer and first-person arm are at `client/DevilTriggerArmorLayer.java:27-44` and `client/DevilTriggerClient.java:86-97`.
   - **Moveset:** DT does **not** change movesets or animations. It is a stat, armour and visual buff only.
5. It ends when the charge reaches 0, the key is toggled again, the player dies, or the player logs in or out (`DevilTrigger.java:78-85,101,115-123`).

### Moveset-changing "modes" elsewhere in WMC: the real Zone analogues
- **`epicfight/swords/TrueBerserkSkill.java`** is a `WeaponInnateSkill` with `ActivateType.DURATION_INFINITE` (`:62-64`), costed by `Resource.WEAPON_CHARGE` (`swords/SwordSkills.java:20-21`).
  - State lives in `SkillDataKey`s ACTIVE and TIMER, registered via `DeferredRegister` on `epicfight:skill_data_keys` (`:56-59`) and synced with `setDataSync`.
  - Activation (`:89-118`) plays the transform animation, then `executer.modifyLivingMotionByCurrentItem()` (`:108`). The weapon preset's `styleProvider` picks the ONE_HAND style while `getRemainDuration() > 0`, which swaps both the combo list and the idle/walk/run living motions (`epicfight/LegacyWeaponPresets.java:46`, SPARDA).
  - `updateContainer` (`:169-202`) ticks the duration, gives `STUN_IMMUNITY`, drains 4% max HP per cycle once duration is gone, and ends when HP is low.
  - `onScreen` draws a full-screen overlay texture (`:150-167`). Cancel goes through `modifyLivingMotionByCurrentItem` again (`:120-127`).
- **`epicfight/rebellion/SoulSnatchSkill.java`** keeps a `BUFFED` SkillDataKey that the REBELLION preset's `styleProvider` reads to switch the TWO_HAND moveset to OCHS (`LegacyWeaponPresets.java:34`). It registers PlayerEventListener hooks for TAKE_DAMAGE_EVENT_HURT, DEAL_DAMAGE_EVENT_DAMAGE, ATTACK_ANIMATION_END_EVENT and ACTION_EVENT_SERVER (`SoulSnatchSkill.java:62-140`) and removes them in `onRemoved` (`:154-158`). Together these are a "fill a stack from hits, then go buffed" loop.
- **`vergil/DsdDemonMode.java`** shows another way to override a moveset. Its own C2S Input channel (`:22-34`) drives a server-side state machine that calls `patch.playAnimationSynchronized` directly (`:66-69`), with a per-player `DEAL_DAMAGE_EVENT_HURT` listener (`:49-54`). The client blocks EF's normal attack input via a mixin (see §3).

---

## 3. Epic Fight APIs used, and mixins

**WMC (EF 20.x):**
- Registration events:
  - `WeaponCapabilityPresetRegistryEvent` (`LegacyWeaponPresets.java:65-73`)
  - `AnimationManager.AnimationRegistryEvent` → `event.newBuilder("wmc", b -> b.nextAccessor(path, factory))` (`LegacyLivingAnimations.java:27-38`)
  - `SkillBuildEvent.createRegistryWorker("wmc").build(...)` (`swords/SwordSkills.java:13-28`)
  - `PatchedRenderersEvent.Modify` (`client/DevilTriggerEpicFightClient.java:27`)
  - all are wired in `WMCContentPort.java:190-211`, only if `ModList.isLoaded("epicfight")`
- Colliders: `OBBCollider`/`MultiOBBCollider` constants (`epicfight/LegacyColliders.java:10-25`). The `PUNCH` collider is a fist-style box.
- Extra damage: custom `ExtraDamageInstance.ExtraDamage` (`epicfight/LegacyExtraDamage.java:9-25`).
- Damage sources: `EpicFightDamageSource(...).setAnimation().setStunType().addRuntimeTag()` (`TrueBerserkSkill.java:69-74`).
- PlayerPatch API: `getSkill(SkillSlots.X)`, `getDataManager()`, `playAnimationSynchronized`, `setStamina`, `getEventListener().addEventListener/removeListener(EventType, UUID, fn)`, `getAnimator().getPlayerFor(..)`, `getEntityState().canBasicAttack()`.
- Mixins (`wmc.mixins.json`):
  - `DsdDemonDamageMixin` scales `PlayerPatch.getModifiedBaseDamage` RETURN by mode factors (`mixin/DsdDemonDamageMixin.java:11-16`).
  - `RebellionAttackInputMixin` cancels `LocalPlayerPatch.canPlayAttackAnimation` when a custom input mode owns LMB (`:11-17`).
  - `RedQueenDodgeControlMixin` redirects `ControlEngine`'s `getSkill(SkillSlot)` so DODGE resolves to a weapon-passive skill (`:12-21`).
  - `ChaosFireballReflectionMixin` injects at `AttackAnimation.Phase.getCollidingEntities` RETURN to touch non-living hits (`:15-24`).
  - Two compat fixes target other addons (WOM, Nightfall).
  - **None of the mixins is needed by DT itself.**

**Epic-Hamon (EF 1.16.5):**
- `MixinAttackAnimation` injects at `AttackAnimation.getDamageTo` RETURN (`mixin/MixinAttackAnimation.java:55-115`).
- For every target hit, it reads the armed action. If the hands are empty or hold RotP gloves, it deals a **separate** Hamon damage instance via `DamageUtil.dealHamonDamage`, scaled by `HamonData.getActionEfficiency(cost)`, and calls `power.consumeEnergy(cost)`:
  - Overdrive 600
  - Barrage 70 per hit
  - Sunlight Yellow and Scarlet consume **all** energy at ×10 damage (`:82-97`)
  - Silver variants never consume energy, which is a bug (`:98-107`)
- A second injection at `getPlaySpeed` RETURN slows big overdrives ×0.5 and speeds barrage ×100 (`:123-143`).
- It does not modify EF's own damage, register skills or register animations. It piggybacks on whatever fist attack is playing.
- `MixinPlayerPatch` is entirely commented out (`:16-80`), and `AttackAnimationAccessor` is empty.
- Render mixins add `PatchedLayer`s on the constructors of `PatchedLivingEntityRenderer`, `PPlayerRenderer` and `FirstPersonRenderer` (`mixin/MixinPatchedLivingEntityRenderer.java`, `MixinPPlayerRenderer.java`, `MixinFirstPersonRenderer.java`). They draw RotP status overlays (for example Hamon burn by effect amplifier) on EF meshes (`client/render/HamonBurnEpicFightLayer.java`).

---

## 4. Mapping to Sorcery (CE, Buffer, Zone) and porting to NeoForge 1.21.1 / EF 1.21.1

**Take from DT for CE:**
- A pure `CursedEnergyMeter` class (charge, capacity, min-activation, drain) that is unit-testable and reused to sanitise packets (`DevilTriggerMeter.java`).
- Fill from **post-mitigation damage, capped to target HP** (`DevilTrigger.java:93`). Add a "taken" and "kill" contribution if wanted: WMC has none.
- Throttled sync: the owner gets every change, trackers get only state flips (`DevilTrigger.java:94,107-108`).
- HUD colours by state (`DevilTriggerClient.java:62-64`).
- **Buffer** maps to DT's toggle flow (key → empty C2S → server validates threshold → rate-limit), with Sorcery's own semantics.

**Take from TrueBerserk/SoulSnatch for Zone:** make Zone an EF **skill** (DURATION or DURATION_INFINITE) with `SkillDataKey` state.
- A `styleProvider` on the "Divergent Fist" weapon preset reads that key to switch to a Zone combo list and living motions.
- Call `modifyLivingMotionByCurrentItem` on enter and exit.
- `onScreen` can draw the Zone vignette.
- This beats DT's armour swap, which is risky: it mutates inventory, needs backup NBT, and has edge cases on clone and drop.
- For a Zone look, use a `PatchedLayer` render-only overlay, as `DevilTriggerEpicFightClient.DTLayer` does.

**Black Flash:**
- Hamon shows a per-hit hook keyed on the playing attack plus a resource check.
- On EF 1.21.1 there is **no `getDamageTo`**. Use the global hook `EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE/POST` (`api/event/EpicFightEventHooks.java:32-34`, `DealDamageEvent.Pre` is Modifiable). Read `getDamageSource().getAnimation()` and the attack phase timing there instead of a mixin.

**Port checklist (Forge 1.20.1 / 1.16.5 → NeoForge 1.21.1):**
- **Persistent data / capabilities → Data Attachments.** Use `AttachmentType.builder(...).serialize(codec).copyOnDeath()`. This replaces `getPersistentData()` NBT (DT) and `ICapabilitySerializable` (Hamon). The clone handling (`DevilTrigger.java:124-132`) collapses into `copyOnDeath` or a custom copy handler.
- **SimpleChannel → payloads.** Use `CustomPacketPayload` records + `StreamCodec` registered in `RegisterPayloadHandlersEvent`. Send with `PacketDistributor.sendToPlayer` / `sendToPlayersTrackingEntityAndSelf`, and handle via `IPayloadContext.enqueueWork`. This replaces `DevilTriggerNetwork.java:21-67`. The DT `Toggle` becomes a zero-field payload.
- **Events:**
  - `TickEvent.PlayerTickEvent` → `PlayerTickEvent.Post`
  - `LivingDamageEvent` → `LivingDamageEvent.Post` (`getNewDamage()`)
  - `RegisterGuiOverlaysEvent` → `RegisterGuiLayersEvent`
  - `KeyConflictContext` and `RegisterKeyMappingsEvent` are mostly unchanged
  - `DistExecutor` is gone: use `@EventBusSubscriber(value = Dist.CLIENT)`
- **AttributeModifier:** UUID → `ResourceLocation` id. `MULTIPLY_TOTAL` → `ADD_MULTIPLIED_TOTAL`.
- **EF renames (1.21.1 tree):**
  - SkillDataKeys: `DeferredRegister.create(EpicFightRegistries.SKILL_DATA_KEY, modid)` with `SkillDataKey.createSkillDataKey(ByteBufCodecs.X, default, bool, Skill.class...)` (`registry/entries/EpicFightSkillDataKeys.java:35-39`). `PacketBufferCodec` is gone.
  - Skills: `DeferredRegister<Skill>` on `EpicFightRegistries.Keys.SKILL` with `Builder.build(key)` (`registry/entries/EpicFightSkills.java:38-46`). This replaces `SkillBuildEvent.createRegistryWorker`.
  - `executeOnServer/cancelOnServer` take a `CompoundTag`, not `FriendlyByteBuf` (`skill/Skill.java:182,203`). `onInitiate(container, EntityEventListener)` (`:240`).
  - The per-entity listener `PlayerEventListener.EventType.X + UUID` becomes `eventListener.registerEvent(EpicFightEventHooks.X.Y, fn, this)` (`skill/passive/AdrenalineFiendSkill.java:16-41`). Global hooks use `EventHook.registerEvent(...)` (`api/event/EventHook.java:70-87`). `KILL_ENTITY` exists for a CE-on-kill rule.
  - **`DsdDemonDamageMixin` is unnecessary.** `getModifiedBaseDamage` now posts `MODIFY_ATTACK_DAMAGE` (`world/capabilities/entitypatch/LivingEntityPatch.java:480-484`). Attack speed is likewise covered by `MODIFY_ATTACK_SPEED` (`:505`), which replaces Hamon's `getPlaySpeed` mixin.
  - `WeaponCapabilityPresetRegistryEvent` is now an `EventHook` (`EpicFightEventHooks.Registry.WEAPON_CAPABILITY_PRESET`, `:72`).
  - `PatchedRenderersEvent.Modify` → `EpicFightClientEventHooks.Registry.MODIFY_PATCHED_ENTITY` (`RegisterPatchedRenderersEvent.ModifyEntity`). `addPatchedLayerAlways` still exists (`compat/curiosapi/CuriosCompat.java:37`).
  - `AnimationRegistryEvent` still exists (`api/animation/AnimationManager.java:479`).
  - `LocalPlayerPatch.canPlayAttackAnimation` (`:436`) and `AttackAnimation.Phase.getCollidingEntities` (`:530`) still exist if an input-intercept mixin is ever needed.

**Avoid:**
- Per-tick C2S spam (Hamon `GameplayHandler`).
- String-switch action IDs.
- Unsynced observer state (Hamon `syncWithAnyPlayer` stub).
- Forcing real armour items into slots (DT equipment).
