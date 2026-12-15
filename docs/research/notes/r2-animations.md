# R2 — Epic Fight core: animations, movesets, weapon capabilities (1.21.1, 21.17.3 @48910370)

Paths are relative to `src/main/java/yesman/epicfight/` unless they start with a repo-root file name.

## 1. Registering animations and building an attack

**Java side (the current API).** Subscribe to `AnimationManager.AnimationRegistryEvent` (a mod-bus event), call `event.newBuilder(MODID, MyAnims::build)`, and inside `build`, create each one with `builder.nextAccessor("biped/combat/df_spark1", acc -> new ComboAttackAnimation(...))`. The event is defined at `api/animation/AnimationManager.java:479-500`. It is posted in common setup, and builders run sorted by namespace (`main/EpicFightMod.java:276-281`). Each namespace can have only one builder (`AnimationManager.java:483-487`). Core's own registration is in `gameasset/Animations.java:449-452`. Store the result as `AnimationAccessor<T>` and do not make the field `final` (`docs/universal_docs/Utilities.en.md:76`). The animation is created lazily through `AnimationAccessorImpl.get()` (`AnimationManager.java:446-452`). The old pattern, assigning `StaticAnimation` fields directly, is gone (`docs/universal_docs/Migration.en.md:22-64`).

**Assets.** A clip lives at `assets/<ns>/animmodels/animations/<id>.json` (`AnimationManager.java:57`, `idToPath` at :250). The clip comes from the Blender exporter plus the Epic Fight rig (`docs/universal_docs/Starting.en.md:104-115`). Two optional sub-files sit next to it: `.../data/<name>.json` holds client properties (layers, multilayer, trails), and `.../pov/<name>.json` holds first-person settings (`api/client/animation/AnimationSubFileReader.java:98,225`, read at `AnimationManager.java:122-133`). A JSON in that folder that has no Java registration is loaded as a datapack/resourcepack animation. It must contain `"constructor": {"invocation_command": ...}` and optional `"properties"`, which only accept the serializable property keys (`AnimationManager.java:180-197, 374-410`).

**The attack model.** `AttackAnimation` is built from `Phase[]` (`api/animation/types/AttackAnimation.java:68-86`). A phase is defined by `start, antic, preDelay, contact, recovery, end` plus a hand and `JointColliderPair...` (`:443-500`). `bindPhaseState` turns those times into entity states (`:118-140`):
- `PHASE_LEVEL` is 1 before `preDelay`, 2 between `preDelay` and `contact`, and 3 after.
- `ATTACKING` is true between `preDelay` and `contact`. That interval is the hit window.
- `MOVEMENT_LOCKED` and `COMBO_ATTACKS_DOABLE=false` hold until `recovery`.
- `INACTION` holds until `end`.

`ComboAttackAnimation` re-binds the states (turning gets locked after contact) and adds cancelable movement (`types/ComboAttackAnimation.java:30-97`). If you leave out `BASIS_ATTACK_SPEED`, it defaults to 1/totalTime (`:99-106`). There is no `BasicAttackAnimation` in this version. Use `ComboAttackAnimation`, `DashAttackAnimation` or `AirSlashAnimation`.

**Colliders.** A `null` collider means "use the held item's collider" (`AttackAnimation.java:536-538`). For bare hands that falls back to `ColliderPreset.FIST` (`world/capabilities/item/CapabilityItem.java:402`). Presets are registered with `ColliderPreset.registerCollider(rl, collider)` (`gameasset/ColliderPreset.java:27`):
- `FIST` = `MultiOBBCollider(3, .4,.4,.4, 0,0,0)` (:67)
- `FIST_FIXED` = an OBB in front of the root (:89)

The joint is chosen per phase, for example `Armatures.BIPED.get().toolL`, `toolR`, `shoulderR`, `legR` or `rootJoint`.

**Per-phase properties** (`AttackPhaseProperty`, `api/animation/property/AnimationProperty.java:318-338`):
- `DAMAGE_MODIFIER`, `ARMOR_NEGATION_MODIFIER`, `IMPACT_MODIFIER`, `MAX_STRIKES_MODIFIER` take a `ValueModifier` (`api/utils/math/ValueModifier.java:17-25`, which has `adder`, `multiplier` and `setter`).
- `EXTRA_DAMAGE`, `STUN_TYPE` (`NONE, SHORT, LONG, HOLD, KNOCKDOWN, NEUTRALIZE, FALL`, defined at `world/damagesource/StunType.java:3-10`), `SWING_SOUND` and `HIT_SOUND` (a `SoundEvent`), `PARTICLE` (a `DeferredHolder<ParticleType<?>,HitParticleType>`), `HIT_PRIORITY`, `SOURCE_TAG` and `SOURCE_LOCATION_PROVIDER`.

They are applied onto the `EpicFightDamageSource` in `getEpicFightDamageSource` (`AttackAnimation.java:302-332`). Sound and particle fall back to the weapon's values (`:290-296, 335-339`).

**Pitfall:** `animation.addProperty(AttackPhaseProperty, v)` writes to **phase 0 only** (`:354-361`). For a multi-phase move, use `addProperty(prop, v, index)` or `new Phase(...).addProperty(...)`.

Animation-level keys (`AttackAnimationProperty`, `:283-315`) are `BASIS_ATTACK_SPEED`, `ATTACK_SPEED_FACTOR`, `EXTRA_COLLIDERS`, `REACH` and `FIXED_MOVE_DISTANCE`.

## 2. The vanilla fist moveset, and how to replace or extend it

- **Animations** (`gameasset/Animations.java`):
  - `FIST_AUTO1/2/3` are `ComboAttackAnimation`. They alternate between the `toolL`/OFF_HAND and `toolR` joints, use `HIT_BLUNT` particles, and have `BASIS_ATTACK_SPEED` 3.2 (:845-856).
  - `FIST_DASH` is a `DashAttackAnimation` on `shoulderR` (:857-860).
  - `FIST_AIR_SLASH` is an `AirSlashAnimation` (:1072).
  - The innate skill animation `RELENTLESS_COMBO` is one `AttackAnimation` with 8 `Phase`s on `rootJoint`, using `FIST_FIXED` and alternating hands (:2088-2098). It is a good template for a multi-hit Divergent Fist finisher.
- **Two "fist" paths:**
  1. **Truly bare hands.** `getItemStackCapability` returns `CapabilityItem.EMPTY` (`world/capabilities/EpicFightCapabilities.java:38`). Its combos come from the static `commonAutoAttackMotion` list (`CapabilityItem.java:64-77, 282`), and `getInnateSkill` returns `null` (:305). So bare hands have **no innate skill and no moveset object**.
  2. **The `FIST` weapon preset.** `WeaponCapability.builder().category(FIST).offHandAlone(true).addMoveset(COMMON, EpicFightMovesets.GLOVE)` (`registry/entries/EpicFightItemCapabilityPresets.java:185-192`). The `GLOVE` moveset is the fist combo plus innate `RELENTLESS_COMBO` (`registry/entries/EpicFightMovesets.java:209-217`).
- **How a combo is picked** (`skill/common/ComboAttacks.java:117-170`). The list's last entry is the air attack, the second-to-last is the dash, and the rest are the auto-combo chain. The counter wraps modulo `size-2`. The `COMBO_ATTACK` hook is cancelable and fires before the choice (:123-128). `MODIFY_COMBO_COUNTER` lets you rewrite the counter (:66-70).
- **Divergent Fist, recommended route (registry-driven ExCap):**
  1. Optionally declare a custom `Style` enum, for example `DF_SPARK`, `DF_CONTROL`, `DF_MASTERY`, `DF_MAXIMUM` and `DF_ZONE`, and/or a `WeaponCategory` enum. Both are `ExtensibleEnum`s with an `ENUM_MANAGER` (`world/capabilities/item/Style.java`, `WeaponCategory.java`; `api/utils/ExtensibleEnumManager.java:24` `registerEnumCls(modid, cls)`).
  2. Register movesets with `MovesetRegister.create(MODID).registerMoveset(...)` (`registry/deferred/MovesetRegister.java:23`). `Moveset.Builder` gives you `addComboAttacks`, `replaceComboAttacks`, `addInnateSkill((stack, patch) -> skill)`, `addLivingMotionModifier`, `addLivingMotionsRecursive`, `setPassiveSkill`, `parent(DeferredMoveset)` and `setCustomData` (`api/ex_cap/data/Moveset.java:273-419`).
  3. Register the weapon with `ItemPresetRegister.create(MODID).registerWeapon("divergent_fist", () -> WeaponCapability.builder().parent(EpicFightItemCapabilityPresets.FIST)...addMoveset(style, moveset).addConditionals(...))` (`registry/deferred/ItemPresetRegister.java:26`, `CapabilityItem.java:647-655`). It is exported as a weapon type under its id (`api/ex_cap/managers/ItemPresetManager.java:60-62`). Bind an item to it with the datapack file `data/<itemns>/capabilities/weapons/<item>.json` `{"type":"<modid>:divergent_fist"}` (`api/data/reloader/ItemCapabilityReloadListener.java:73-99, 146`).
  4. To change the **existing** fist preset without your own item, use `ModifierRegister` + `WeaponModifier.builder().target(FIST).addMovesetModifier(style, ...).addConditionalModifier(...)` (`api/ex_cap/data/modifier/WeaponModifier.java:75-133`, sample in `MIGRATION_OLD_EXCAP.md`).
- **Conditional moveset switching.** Yes, tier or Zone can swap the moveset. `WeaponCapability.getCurrentSet` → `getStyle` → `CoreWeaponCapabilityProvider.getStyle` (`world/capabilities/item/WeaponCapability.java:109-133, 241-249`; `api/ex_cap/provider/CoreWeaponCapabilityProvider.java:57-68`). The provider returns the style of the first `ProviderConditional` that passes, ordered by priority: `CUSTOM 7 > COMPOSITE 6 > DATA_KEY 5 > SKILL_ACTIVATION 4 > SKILL_EXISTENCE 3 > SPECIFIC_WEAPON 2 > WEAPON_CATEGORY 1 > DEFAULT 0` (`api/ex_cap/provider/ProviderConditionalType.java`). The factories are at `api/ex_cap/provider/ProviderConditional.java:39-131`:
  - `createCustom(style, patch -> tier/zone check, offhandVisible)` works for Zone or tier.
  - `createSkillDataKey(style, skill, slot, Boolean SkillDataKey, …)` works for a Zone flag kept in skill data.
  - `createSkillCondition(style, skill, slot, activation=true, …)` works if Zone is an activated skill.
  - Reusable conditionals go through `ProviderConditionalRegister` (`registry/deferred/ProviderConditionalRegister.java:27`).

  **Caveats:**
  - `sortByPriority` is a single bubble pass per call (`CoreWeaponCapabilityProvider.java:36-48`), so add the highest-priority conditionals first.
  - The style is evaluated on both sides. Living-motion modifiers are client-side and combos are chosen server-side, so tier and Zone data must be synced (for example `setDataSync`).
  - This only works when a `WeaponCapability` is held. For truly bare hands, cancel `COMBO_ATTACK` and play your own accessor with `executor.getAnimator().playAnimation(...)` + `SPAnimatorControl`, mirroring `ComboAttacks.java:171-185`.

## 3. Hooks for a Black Flash timing window

- **Time-stamped animation events.** Use `addEvents(InTimeEvent.create(t, event, Side))` or `InPeriodEvent.create(start, end, …)` with optional `.params(...)` (`api/animation/property/AnimationEvent.java:51-105`). These are stored in `TICK_EVENTS` and fired every tick with prev/elapsed time (`types/StaticAnimation.java:307-323, 485-495`). `ON_BEGIN_EVENTS` and `ON_END_EVENTS` (`:283-301`, `addEvents(key, …)` at :470) receive `isEnd`. Example: `Animations.java:630`.
- **Exact strike frame.** On the first tick a phase enters `ATTACKING` (preDelay), `attackTick` calls `entitypatch.onStrike(anim, hand)`, which delegates to the item capability's `onStrike`, plays the swing sound, and clears the hit list (`AttackAnimation.java:193-218`; `world/capabilities/entitypatch/LivingEntityPatch.java:833-835`). Each target that actually takes damage gets its hit sound and particle at `:241-252`.
- **Server events** (`api/event/EpicFightEventHooks.java:21-48`):
  - `Animation.BEGIN` and `END`.
  - `Animation.ATTACK_PHASE_END`, which gives the phase and phase order and is posted at phase end or on interrupt (`AttackAnimation.java:168-183, 214-216`).
  - `Entity.DELIVER_DAMAGE_PRE`, whose `getDamageSource().getAnimation()` is available (`world/damagesource/EpicFightDamageSource.java:126`). You can `attachDamageModifier(ValueModifier.multiplier(x))` or `setModifiedDamage`. A pattern is in `skill/passive/BonebreakerSkill.java:44-56`.
  - `Player.COMBO_ATTACK`.

  Register per player from a skill's `onInitiate` via `eventListener.registerEvent(hook, ev -> ..., this)` (`api/event/EntityEventListener.java:43`), or globally with `EventHook.registerEvent` (`api/event/EventHook.java:70`).
- **Reading the timing.** Use `entitypatch.getAnimator().getPlayerFor(accessor).getElapsedTime()` against `phase.preDelay/contact` (`AttackAnimation.java:374-401` `getPhaseByTime/getPhaseOrderByTime`). Store per-animation state with `AnimationVariables.unsynchShared/unsyncIndependent` keys (`api/animation/AnimationVariables.java:250-255`, used at `AttackAnimation.java:53-56`).
- **A suggested Black Flash design:**
  - Open a small `InPeriodEvent` window around `contact`, or let the server compare input time to `contact`.
  - On success, mark an animation variable or skill data. Then, in `DELIVER_DAMAGE_PRE`, multiply damage and use `SOURCE_TAG` or a custom stun, and fire the CLIENT flash through an `InTimeEvent` or a packet.
  - `PLAY_SPEED_MODIFIER` and `ELAPSED_TIME_MODIFIER` (`AnimationProperty.java:119-124`) can produce a hit-stop freeze.
  - Static per-phase multipliers alone (`DAMAGE_MODIFIER`) cannot express "only on perfect timing".

## 4. Weapon-less fist item or bare-hand capability

- **Item route (simplest).** Make a "wraps" or "gauntlet" item and bind it to a preset based on `parent(FIST)`. `offHandAlone(true)` and `GloveCapability.checkOffhandValid` already handle dual fists (`world/capabilities/item/GloveCapability.java`). Java binding is also possible with `EpicFightCapabilities.ITEM_CAPABILITY_PROVIDER.put(item, cap)` (`world/capabilities/provider/CommonItemCapabilityProvider.java:50`), but datapack reload re-applies entries.
- **Bare-hand route.** `ItemStack.EMPTY` has no capability, so `EMPTY` cannot hold a moveset. Use skill-level hooks instead:
  - `COMBO_ATTACK` (cancel it and play your own accessor).
  - Your own `WeaponInnateSkill`-like skill in the `WEAPON_INNATE` slot (equipped manually, because `getInnateSkill` returns null for `EMPTY`).
  - `Animation.START_ACTION` and `MODIFY_COMBO_COUNTER`.

## Deprecated, and what replaces it

- `api/ex_cap/modules/**` (`ExCapData`, `MoveSet`, `BuilderEntry`, and the `ExCap*Event`s), plus the `EpicFightEventHooks.Registry.EX_CAP_*` hooks, are `@Deprecated(forRemoval=true)`. Use `WeaponModifier` and the `*Register` DeferredRegisters instead (`MIGRATION_OLD_EXCAP.md`).
- On `WeaponCapability.Builder`, these are deprecated: `styleProvider`, `newStyleCombo`, `innateSkill(style, …)`, `livingMotionModifier`, `passiveSkill`, `weaponCombinationPredicator`, `comboCancel`, and `hitSound/swingSound/hitParticle(raw)` (`WeaponCapability.java:585-801`). Use `addMoveset`, `addConditionals` and the `Holder` overloads (`:626, 710, 724`).
- `Function<Item,Builder>` `WeaponCapabilityPresets` together with `WeaponCapabilityPresetRegistryEvent` is the legacy path. The replacement is `ItemPresetRegister.registerWeapon` (`MIGRATION_WEAPON_CAPABILITY_PRESETS.md`).
- `getMountAttackMotion()` and `getPassiveSkill()` with no arguments are deprecated. Use the `(PlayerPatch)` overloads.
- `CoreWeaponCapabilityProvider` is `@ApiStatus.Experimental`.
