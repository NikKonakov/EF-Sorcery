# Epic Fight API & addons — guide for Sorcery v0.1

As of Dec 13, 2026

> Exported from the Claude Doc of the same name. The live, editable copy (with its diagrams) is the Claude Doc; this file is a snapshot for the repo.

Every v0.1 feature can be built on Epic Fight 21.17.3 hooks plus one small mixin for bare hands, if CE, tier and Zone state live in Sorcery's own player data. Contents: 1 Start here · 2 Feature map · 3 Registration basics · 4 Divergent Fist · 5 Black Flash · 6 Zone · 7 CE and Focus · 8 Cursed mobs and relics · 9 Animations without Blender · 10 Gaps and traps · 11 Addon lessons · 12 Sources.

## 1. Start here

**Build Sorcery on Epic Fight's public hooks and keep CE, tier and Zone in Sorcery's own NeoForge player attachment, not in Epic Fight's skill data.**

Default picks:

- **Divergent Fist (default):** bare hands, using a weapon preset that inherits from Epic Fight's `FIST`, with one style per tier plus a Zone style. One small mixin gives bare hands this moveset (section 4).
- **Black Flash (default):** a server-side tick window around the strike frame, then a damage multiplier attached in `DELIVER_DAMAGE_PRE`. Do not use `setModifiedDamage`: Epic Fight never reads it back.
- **CE (default):** a NeoForge `AttachmentType` with a codec and `copyOnDeath`, own sync payload, own HUD layer. Epic Fight's `Skill.Resource` is a closed enum.
- **Zone (default):** a skill in a custom slot with a timed duration, modelled on `RevelationSkill`.
- **Cursed mobs (default):** own entity types with a Java patch extending `ZombiePatch` and friends. Datapack tag branches are risky.

Next steps:

- [ ] Register a `SORCERY_TECHNIQUE` skill category and slot (about 15 min).
- [ ] Add the CE attachment, one sync payload and a HUD bar (about 1–2 h).
- [ ] Prototype Black Flash: tick window + multiplier + one custom hit particle (about 2 h).
- [ ] Optional: generate one punch with `synth_anim.py` (section 9) and test it in game (about 30 min).

## 2. Feature map

**Every v0.1 feature has an Epic Fight hook; the missing pieces are hitstop, screen shake, a HUD extension point and an extensible resource type.**

| v0.1 feature | Epic Fight API or pattern to use | Missing, build yourself |
| --- | --- | --- |
| Sorcerer / Human path | Custom `SkillCategory` + `SkillSlot` (extensible enums); path stored in own attachment | Path choice screen and storage |
| Divergent Fist moveset | `ItemPresetRegister.registerWeapon(...).parent(FIST)` + `MovesetRegister` styles | Bare-hand moveset: one mixin plus one listener (section 4) |
| Tiers Spark → Maximum | One style per tier, picked by a custom `ProviderConditional` predicate | Tier storage and unlock rules |
| Black Flash damage | `DELIVER_DAMAGE_PRE` + `attachDamageModifier(ValueModifier.multiplier(x))` | The timing window itself |
| Black Flash look | Custom `HitParticleType`, spawned server side; extensible entity pairing packet type (like `FLASH_WHITE`) | Screen flash layer, hitstop, camera shake |
| Zone | Skill with `DURATION`, `setDurationSynchronize`, listeners in `onInitiate`; `EntityDecorations` for aura | Nothing major |
| CE resource | Own `AttachmentType`; gain via `DELIVER_DAMAGE_POST`, `TAKE_DAMAGE_POST`, `KILL_ENTITY` | Resource type (`Skill.Resource` is closed) |
| Focus key | Own `KeyMapping` or `InputAction` enum entry, then `sendCastRequest` on the custom slot | No built-in key for custom slots |
| Armor penalty above 7 | `player.getArmorValue()` + transient attribute modifier or `ValueModifier` | Threshold logic (Epic Fight only has weight) |
| CE bar | `RegisterGuiLayersEvent` layer copying the stamina bar | No hook into `BattleModeGui` |
| Cursed mobs | `EpicFightEventHooks.Registry.ENTITY_PATCH` + patch extending `ZombiePatch` | Own entity types |
| Cursed Relics | Global loot modifier + entity tag + `killed_by_player` under `data/neoforge/` | Relic item logic |

## 3. Registration basics

**Everything registers through NeoForge `DeferredRegister`s on Epic Fight registries, plus two Epic Fight events; paths below are under `src/main/java/yesman/epicfight/`.**

| What | How | Reference |
| --- | --- | --- |
| Skill | `DeferredRegister.create(EpicFightRegistries.Keys.SKILL, MODID)`; `register("x", key -> builder.build(key))` | `registry/entries/EpicFightSkills.java:38` |
| Skill numbers | `data/<ns>/skill_parameters/<path>.json` (consumption, max\_duration, max\_stacks, attribute\_modifiers); missing file means all 0 | `Skill.java:130-140` |
| Skill category / slot | Enum implementing `SkillCategory` / `SkillSlot`, `ENUM_MANAGER.assign(this)`; in mod constructor `registerEnumCls(MODID, Enum.class)`; add `epicfight.skill_slot.*` lang keys | `main/EpicFightMod.java:207-209` |
| Skill data key | `SkillDataKey.createSkillDataKey(codec, default, syncToTrackers, SkillClass...)` on `EpicFightRegistries.SKILL_DATA_KEY` | `registry/entries/EpicFightSkillDataKeys.java:35` |
| Change an existing skill | `EpicFightEventHooks.Registry.MODIFY_SKILL_BUILDER` | `SkillBuilder.java:54-61` |
| Animations | Mod bus `AnimationRegistryEvent` → `newBuilder(MODID, ...)` → `nextAccessor("biped/combat/x", acc -> new ComboAttackAnimation(...))`; one builder per namespace; accessor fields must not be `final` | docs `Starting.en.md` |
| Weapon presets, movesets | `ItemPresetRegister`, `MovesetRegister`, `ProviderConditionalRegister` | used by Ascended Arts and Great Swordsman |
| Entity patches | `EpicFightEventHooks.Registry.ENTITY_PATCH` (listener added in mod constructor) | `api/event/types/registry/EntityPatchRegistryEvent.java:36-45` |
| Network | Records + `StreamCodec`, `RegisterPayloadHandlersEvent` → own `registrar("1")` | `network/EpicFightNetworkManager.java:33-252` |

Event listeners for skills go in `onInitiate`: `eventListener.registerEvent(HOOK, handler, this)`. They are removed automatically when the skill is unequipped (`Skill.java:253-263`).

Use prefixed enum names such as `SORCERY_TECHNIQUE`. The docs' slot example (`PASSIVE4`, `PASSIVE5`) now crashes, because core added `PASSIVE1`…`PASSIVE16` in 21.17.1.

## 4. Divergent Fist

**Make Divergent Fist a weapon preset that inherits from `FIST`, with one style per tier and one for Zone, and serve it to the Sorcerer's empty main hand through one small mixin. No wraps item is needed.**

- **Vanilla fist:** three combo hits alternating hands, a dash attack and an air attack. The `FIST` preset adds Relentless Combo, an 8-phase fist animation that is a good template for a finisher.
- **Bare hands:** an empty hand has no capability object, so Epic Fight uses a hardcoded fist combo with no moveset and no innate skill. No API changes that; the mixin below does.
- **Combo list order:** the last entry is the air attack, the second-to-last is the dash, the rest is the chain. `COMBO_ATTACK` is a cancellable hook just before the pick.
- **Binding an item:** `data/<itemns>/capabilities/weapons/<item>.json` with `{"type":"<modid>:divergent_fist"}`. To change the existing fist preset without your own item, use `WeaponModifier`.
- **Colliders:** core has `ColliderPreset.FIST` and `FIST_FIXED` (`gameasset/ColliderPreset.java:67,89`), and `registerCollider` is public. A `null` collider in a phase means "held item's collider", which falls back to `FIST`.

**Bare hands as the default**

Epic Fight resolves every hand capability through one method, so one mixin there turns the Sorcerer's empty main hand into Divergent Fist: combos, stance, guard, reach, collider and sounds. This is read from code and not tested in game yet.

| Route | Result |
| --- | --- |
| Datapack or provider for `minecraft:air` | Dead end. NeoForge returns null for any empty stack (`capabilities/ItemCapability.java:90-93`, NeoForge 1.21.1), so Epic Fight falls back to `CapabilityItem.EMPTY` (`EpicFightCapabilities.java:38-44`). |
| Reassign `CapabilityItem.EMPTY` | It is public and not final (`CapabilityItem.java:63`), but the change hits every mob and every player, and `isEmpty()` compares by identity, so attribute code skips it. |
| Replace the player patch via `ENTITY_PATCH` | Client setup overwrites the player entry (`CommonEntityPatchProvider.java:167-172`), and it clashes with other addons. |
| Cancel `COMBO_ATTACK` | Swaps attacks only; stance, guard, reach and innate skill stay vanilla. |
| Mixin on `getHoldingItemCapability` (default) | One injection point covers everything except the innate skill, which takes one listener. |

Steps for the mixin route:

1. Register a `divergent_fist` preset with category `FIST`, parent `FIST` (`EpicFightItemCapabilityPresets.java:185-193`). Build it once after resources load and rebuild on `/reload`.
2. Inject at RETURN of `LivingEntityPatch.getHoldingItemCapability` (`:364-366`). It is the only definition, and combos reach it through `getPrimaryItemCapability` (`ComboAttacks.java:61,136`). Replace the result when the hand is the main hand, the result `isEmpty()`, and the player is a Sorcerer with Divergent Fist. `isEmpty()` also covers torches and food, as vanilla fists do.
3. Innate skill: equipment changes read the stack directly (`VanillaEntityEventHooks.java:472-489`), so switching to an empty main hand disables the innate. Listen to `CHANGE_INNATE_SKILL` (server, `ServerPlayerPatch.java:143`) and re-apply Divergent Fist's innate there.
4. Sync the Divergent Fist flag to the player and to trackers with your own payload, because the mixin also runs on clients for stance animations. Keep the check cheap: it runs every tick and every frame.
5. When the flag or tier changes, refresh by hand: `changeWeaponInnateSkill` on the server and `updateHeldItem(main, off)` on the client, because `AbstractClientPlayerPatch.java:216` only refreshes on item change.
6. Keep category `FIST`. Mirror mode treats `FIST` as bare (`LivingEntityPatch.java:962-975`), so a weapon in the offhand still takes over.

```java
@Mixin(value = LivingEntityPatch.class, remap = false)
public abstract class LivingEntityPatchMixin {
    @Inject(method = "getHoldingItemCapability", at = @At("RETURN"), cancellable = true)
    private void sorcery$divergentFist(InteractionHand hand, CallbackInfoReturnable<CapabilityItem> cir) {
        if (hand != InteractionHand.MAIN_HAND || !cir.getReturnValue().isEmpty()) return;
        LivingEntityPatch<?> self = (LivingEntityPatch<?>) (Object) this;
        if (self.getOriginal() instanceof Player player && SorceryFist.isActive(player)) {
            cir.setReturnValue(SorceryFist.capability()); // cached divergent_fist build
        }
    }
}

// Divergent Fist skill, onInitiate, server side
eventListener.registerEvent(EpicFightEventHooks.Player.CHANGE_INNATE_SKILL, event -> {
    ServerPlayerPatch patch = event.getPlayerPatch();
    if (!patch.isMirrorMode() && patch.getHoldingItemCapability(InteractionHand.MAIN_HAND) == SorceryFist.capability()) {
        SorceryFist.capability().changeWeaponInnateSkill(patch, patch.getOriginal().getMainHandItem());
    }
}, this);
```

**Switching moveset by tier or Zone**

| Option | How | Note |
| --- | --- | --- |
| Custom predicate (default) | `createCustom(style, patch -> tier == SPARK)` | Runs on client and server, so tier must be synced |
| Skill data flag | `createSkillDataKey(...)` boolean | Good for Zone on/off |
| Skill condition | `createSkillCondition(...)` | When a specific skill is active |

The first passing condition wins, and custom conditions rank highest. Add the highest-priority conditions first, because sorting is partial. After a state change, call `updateHeldItem` and `modifyLivingMotionByCurrentItem` to force the swap (Great Swordsman, `BastardSwordPostureCharge.java`).

**Deprecated:** the old ExCap `modules` package, `EX_CAP_*` hooks, and builder methods `styleProvider`, `newStyleCombo`, `innateSkill(style, …)`, `livingMotionModifier`, `passiveSkill`, `comboCancel`. Use `addMoveset`, `addConditionals` and `ItemPresetRegister.registerWeapon`. The newer `CoreWeaponCapabilityProvider` is still marked experimental.

## 5. Black Flash

**Decide the timing on the server in ticks, then multiply the hit in `DELIVER_DAMAGE_PRE` with `attachDamageModifier`; Epic Fight has the hooks but no hitstop or screen shake.**

How a player melee hit is damaged (server side):

1. `AttackAnimation.hurtCollidingEntities` builds an `EpicFightDamageSource` per target with phase properties (damage, armor negation, impact, stun type) (`api/animation/types/AttackAnimation.java:221-333`).
2. `LivingIncomingDamageEvent` fires `DELIVER_DAMAGE_INCOME` (cancellable) and `TAKE_DAMAGE_INCOME`.
3. `LivingDamageEvent.Pre` computes final damage: `TAKE_DAMAGE_PRE` → `MODIFY_ATTACK_DAMAGE` → `DELIVER_DAMAGE_PRE` → `calculateDamageAgainst` applies all modifiers → stun and knockback (`api/event/impl/VanillaEntityEventHooks.java:212-363`).
4. `LivingDamageEvent.Post` fires `DELIVER_DAMAGE_POST` and `TAKE_DAMAGE_POST` with the final amount.
5. Hit sound and hit particle play only on targets that took damage.

Recommended Black Flash flow:

1. **Window:** count server ticks from the player's own attack phase. `ServerPlayerPatch.getEntityState().getLevel()` gives 1 wind-up, 2 attacking, 3 recovery. Epic Fight's parry does the same with `tickCount - LAST_ACTIVE < window` (`skill/guard/ParryingSkill.java:101`, default 8 ticks). Animation `InPeriodEvent` / `InTimeEvent` and the phase's contact time are alternatives.
2. **Input:** what the player times (a second press near contact, or landing the hit inside the window) is a design choice for you. The client may show a hint but must not decide.
3. **Damage:** in `DELIVER_DAMAGE_PRE`, if the flag is set and `getDamageSource().getAnimation()` is a Divergent Fist attack, call `attachDamageModifier(ValueModifier.multiplier(x))`. Same place: `attachImpactModifier`, `setStunType(StunType.LONG)`. Templates: `skill/passive/BonebreakerSkill.java:45-55`, `VengeanceSkill.java:67-81`.
4. **Particle:** register `BLACK_FLASH = new HitParticleType(true, CENTER_OF_TARGET, ATTACKER_XY_ROTATION)`, add a client provider (copy `HitBluntParticle`), and in `DELIVER_DAMAGE_POST` call `spawnParticleWithArgument((ServerLevel) level, target, attacker)` plus a sound.
5. **Flash and hitstop:** send your own payload (or add a value to the extensible entity pairing packet type, like `FLASH_WHITE` in `HyperVitalitySkill`). Draw the flash in your own GUI layer. For hitstop, try `LivingEntityPatch.pauseAnimator(Action.HARD_PAUSE, ...)` for 2–4 ticks on attacker and target (`LivingEntityPatch.java:725-741`); untested, it does not freeze movement. **Since Dec 23 the mod has its own hit-stop and does not use the pause: [hit-stop.md](hit-stop.md) says why.**
6. **Camera shake:** none in core. Use NeoForge `ViewportEvent.ComputeCameraAngles`; for a zoom pulse, `ViewportEvent.ComputeFov`.

**Trap, verified:** `DealDamageEvent.Pre.setModifiedDamage` has no effect. The event is posted at `VanillaEntityEventHooks.java:230-231` and its value is never read back.

Follow-up hits after a Black Flash: Great Swordsman's `ComboSlash` checks for a hit when an animation ends and queues the next or a fail animation (`skill/weaponinnate/ComboSlash.java:45-113`).

## 6. Zone

**Make Zone a timed skill in Sorcery's slot, modelled on `RevelationSkill`, that swaps the Divergent Fist style and adds an aura through `EntityDecorations`.**

| Part | Use | Reference |
| --- | --- | --- |
| Enter and time | `ActivateType.DURATION`, `setDurationSynchronize` from the server | `skill/identity/RevelationSkill.java:98-199` |
| Buffs while active | Listeners registered in `onInitiate` (`MODIFY_ATTACK_DAMAGE`, `MODIFY_ATTACK_SPEED`); removed on unequip | `Skill.java:240-263` |
| Moveset swap | Zone flag in a skill data key or attachment → style condition → `modifyLivingMotionByCurrentItem` on enter and exit | Wither-May-Craft `TrueBerserkSkill` |
| Aura and tint | `EntityDecorations`: color, light, overlay, particle generator, trail modifier; removed with the skill | `skill/passive/BerserkerSkill.java:36-68` |
| Trail recolour | `addTrailInfoModifier` | `skill/passive/SwordmasterSkill.java:95` |
| Screen tint | Skill `onScreen`, or own GUI layer | Wither-May-Craft `TrueBerserkSkill` |
| Toggle off early | Recast calls `cancelOnServer` | `skill/weaponinnate/LiechtenauerSkill.java:130-154` |

A plain `MobEffect` plus attribute modifiers also works for the stat part. `STUN_IMMUNITY` exists if Zone should resist stuns (`registry/entries/EpicFightMobEffects.java:19`).

Avoid Devil Trigger's approach of forcing armour items into the player's slots; it is fragile. Use a render-only patched layer instead.

## 7. CE and Focus

**Store CE in a NeoForge `AttachmentType` with `.serialize(codec)` and `.copyOnDeath()`, change it only on the server, and sync it with one small payload.**

**Where to store CE**

| Option | Verdict | Why |
| --- | --- | --- |
| Own attachment (default) | Use | Saved, survives death, independent of equipped skills |
| Epic Fight `SkillDataKey` | Avoid for CE | Cleared on unequip, never saved to NBT (`world/capabilities/skill/PlayerSkills.java:163-187`), and the server accepts client values unchecked (`network/EpicFightServerBoundPayloadHandler.java:121-128`) |
| New `Skill.Resource` value | Not possible | Closed Java enum (`Skill.java:559-611`) |
| Own `ExpandedEntityDataAccessor` | Possible, fragile | Has to be registered inside the patch constructor |

**Gain and spend**

- **Gain from hits dealt:** `DELIVER_DAMAGE_POST`, `getModifiedDamage()`. Devil Trigger's rule is a good start: add `min(final damage, target health)`.
- **Gain from hits taken:** `TAKE_DAMAGE_POST`, `getDamage()` (only fires when the source has an entity).
- **Gain on kill:** `KILL_ENTITY`.
- **Template:** weapon-innate charge on hit, `world/capabilities/entitypatch/player/ServerPlayerPatch.java:52-72`.
- **Spend from skills:** `Resource.NONE`, check CE in `canExecute`, subtract in `executeOnServer`. Or listen to `CONSUME_SKILL` like `ForbiddenStrengthSkill.java:22-50`.
- **Global listener shape:** `EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(e -> {...}, "sorcery:ce_gain", 0)` in the mod constructor. All entity hooks are server side and fire only for Epic Fight attacks.

**Focus key**

1. Register a `KeyMapping` (or an `InputAction` enum entry via `InputAction.ENUM_MANAGER.registerEnumCls`) with `KeyConflictContext.IN_GAME`. Do not use N; Drawlade Counter and Epic Skills both default to it.
2. On press, check `ClientEngine.getInstance().isEpicFightMode()`.
3. Call `playerpatch.getSkill(SORCERY_SLOT).sendCastRequest(playerpatch, ControlEngine.getInstance())` (as `RevelationSkill.java:114`). The server then runs `executeOnServer` and checks CE.
4. For a hold-to-charge Focus, implement `ChargeableSkill` (`skill/mover/DemolitionLeapSkill.java`) or `HoldableSkill` with `ActivateType.HELD`.

**HUD bar:** register a layer in `RegisterGuiLayersEvent` with `registerAbove(VanillaGuiLayers.HOTBAR, ...)` and copy the stamina bar look (`client/gui/BattleModeGui.java:63-93`). A skill in a custom slot with `shouldDraw()=true` also appears in Epic Fight's own skill row.

**Armor penalty above 7:** read `player.getArmorValue()` each tick or on armor change and apply a transient attribute modifier (with a `ResourceLocation` id) or scale CE gain. Epic Fight only has a weight penalty: armor adds `WEIGHT`, which raises stamina cost and lowers attack speed above 40 (`PlayerPatch.java:424-429`, `LivingEntityPatch.java:503-515`).

## 8. Cursed mobs and Cursed Relics

**Give each cursed variant its own entity type with a Java patch, and drop relics through a global loot modifier keyed on an entity tag.**

| Route | How | Verdict |
| --- | --- | --- |
| Own entity type + Java patch (default) | `sorcery:cursed_zombie` extends `Zombie`; `event.registerEntityPatch(TYPE, CursedZombiePatch::new)` where the patch extends `ZombiePatch`; register an armature (`gameasset/Armatures.java:99`) and a patched renderer (`RegisterPatchedRenderersEvent.AddEntity`) | Safest |
| Own entity type + datapack | `data/<ns>/epicfight_mobpatch/<entity>.json` with `"preset": "minecraft:zombie"`, attributes, `combat_behavior` | Fine, less code |
| Same vanilla type + tag branch | `branch_n` with `has_tags` condition | Risky: the patch is built on `EntityConstructing`, before saved tags load, so the branch may never match |

- **AI:** `MobPatch.initAI` removes vanilla melee goals; humanoids get `AnimatedAttackGoal` with `CombatBehaviors` picked per weapon category, empty hand = `MobCombatBehaviors.HUMANOID_FIST` (`world/capabilities/entitypatch/HumanoidMobPatch.java:78-126`).
- **Datapack behaviour keys:** `weight`, `cooldown`, `canBeInterrupted`, `looping`, `behaviors[{animation, conditions}]`; conditions `within_distance`, `within_eye_height`, `within_angle`, `health`, `random_chance`, and addons can register more (`registry/entries/EpicFightConditions.java:40-49`).
- **Per-mob hooks:** add listeners on the patch's event listener, e.g. drain CE on hit.

**Cursed Relics:** copy Epic Skills' ability stone. A global loot modifier adds the relic when `THIS_ENTITY` is in tag `sorcery:cursed_mobs`, with `killed_by_player` and a chance condition. Put the modifier list in `data/neoforge/loot_modifiers/global_loot_modifiers.json`; Epic Skills puts it under `data/forge/`, so its drop likely never loads. The relic's `use()` should change state only on the server, then sync.

## 9. Animations without Blender

**The format is simple keyframe JSON, and a stdlib Python script now reads and writes it exactly; generate poses in the attributes format and test them in game.**

C = confirmed in code or data. I = inferred. Paths: `api/asset/JsonAssetLoader.java` and assets under `assets/epicfight/animmodels/`.

**File format**

| Item | Spec | Status |
| --- | --- | --- |
| Top level | `animation` (required): list of tracks `{"name", "time", "transform"}`; `format: "attributes"` optional, default matrix; `fps` written by exporter, ignored by loader | C (`:558`, `:674`) |
| Track | `time` = seconds, same length as `transform`; joint matched by exact name, unknown names skipped with only a debug log | C (`:713`) |
| Matrix format | 16 floats, row-major; joint pose relative to parent, bind included; first track must be `Root` (only it gets the axis fix) | C (`:738-751`) |
| Attributes format | `{"loc":[x,y,z], "rot":[w,x,y,z], "sca":[x,y,z]}` = delta from bind pose; loader flips quaternion x, y, z signs to match its own math | C (`:759-777`) |
| Axes and units | Blender axes (Z up), loader turns −90° about X; units are blocks | C (`:55`) |
| Facing | In model space the biped faces −Z, right is +X, up is +Y | I (from data) |
| Blending | Position and scale lerp, rotation normalized lerp, no curves | C (`MathUtils.java:417`, `TransformSheet.java:284`) |
| Root motion | `Root` horizontal movement moves the entity in action and attack animations; a `Coord` track is explicit root motion | C (`ActionAnimation.java:201-214`) |
| Sub-files | `data/<name>.json` (trails, layers, masks) and `pov/<name>.json` (first-person camera), client only | C (`AnimationManager.java:122-133`) |

**Biped armature** (`entity/biped.json`, 20 joints, arms hanging in bind pose): Root → Thigh\_R / Thigh\_L → Leg → Knee; Root → Torso → Chest → Head, and Chest → Shoulder\_R / Shoulder\_L → Arm → Hand → Tool, Arm → Elbow.

**Loader and exporter:** `StaticAnimation.loadAnimation` → `AnimationManager.loadAnimationClip` → `JsonAssetLoader.loadClipForAnimation` (`:549-625`). A dedicated server loads only the joints on the collider path, so the JSON must ship in the mod jar. The Blender exporter (`compat.py`) writes each bone relative to its parent (matrix) or to bind (attributes), keys every bone at first and last frame, uses `round(frame/fps, 4)` for time and 6-decimal values; its default is attributes.

**Register and play:** register with `nextAccessor("biped/combat/x", acc -> new ComboAttackAnimation(..., Armatures.BIPED.get().toolR, acc, Armatures.BIPED))`, put the file at `assets/<modid>/animmodels/animations/biped/combat/x.json`, and play from the server with `LivingEntityPatch.playAnimationSynchronized(accessor, transition)` (`:665`). Line the contact key up with the phase's contact time to anchor the Black Flash window.

**Synthesis script** (project files, `ef-sorcery/epicfight-research/anim-synth/`; also in the git history, commit `acbe713`, `tools/anim-synth/`):

```
python3 synth_anim.py roundtrip <biped.json> <anim.json> [...]
python3 synth_anim.py punch <biped.json> <out.json> [--format matrix|attributes]
python3 synth_anim.py info <biped.json>
```

| Test | Result |
| --- | --- |
| Round trip, 5 named files (fist\_auto1, fist\_auto2, fist\_dash, salute, tachi\_auto3 with `Coord`) | Same format: exact for matrix, 1e-6 for attributes; matrix ↔ attributes: max 2.1e-6 |
| Round trip, all 269 biped animation files | 0 parse failures; worst same-format 2e-6, worst cross-format 9.7e-5 |
| `sample_punch.json`, right straight punch, 0.45 s, contact at 0.16 s | Decodes back within 1.4e-6; fist at about (−0.08, 1.21, −0.93) at contact |
| In game | Not tested: look, timing, transitions |

Poses are written as Euler angles per joint at given times, then converted to deltas. Keep scale at 1 and each rotation step under about 90° between keys, because rotation blending is not constant-speed.

**Licence:** Epic Fight code is GPL-3.0, its assets are "All Rights Reserved". Do not ship Epic Fight's animation files or edits of them; author your own poses in attributes format. This is not legal advice.

## 10. Gaps and traps

**Ten things in Epic Fight 21.17.3 and its addons will surprise Sorcery; plan around them before writing code.**

| Gap or trap | Effect | Workaround |
| --- | --- | --- |
| `setModifiedDamage` on damage events is never read | Black Flash multiplier silently does nothing | `attachDamageModifier(ValueModifier.multiplier(x))` |
| `Skill.Resource` is a closed enum | No CE resource type | `Resource.NONE` + own checks, or `CONSUME_SKILL` listener |
| Skill data keys are not saved and are cleared on unequip | CE or tier stored there resets on relog | Own attachment |
| No hitstop, no screen shake, no HUD extension hook | Black Flash feel needs own code | `pauseAnimator`, `ViewportEvent`, own GUI layer |
| Bare hands have no capability | No API can swap the empty-hand moveset | Mixin on `getHoldingItemCapability` (section 4) |
| `ApplyStunEvent` never stores `stunTime` | `getStunTime()` starts at 0 | Do not rely on it |
| Mob patch built before NBT loads | Tag-based datapack variants may not apply | Own entity types |
| Custom skill slots have no key | Focus key not automatic | Own key + `sendCastRequest` |
| Docs out of date | Slot example names crash; `api/neoevent` gone; `triggerOnPress` overload missing | Follow the code, not the docs |
| Great Swordsman enum bug | Its bad `registerEnumCls` aborts enum loading for mod ids sorting after "greatswordsman", which includes `sorcery` | Test with Great Swordsman installed; consider a mod id sorting before "g" |

Compatibility note: Great Swordsman also overrides Epic Fight's parry window (8 → 20 ticks) and roll costs globally, and makes all damage dodgeable. Use Epic Fight's `BYPASS_DODGE` tag explicitly if a Sorcery attack must not be dodged.

## 11. Addon lessons

**Copy the 1.21.1 plumbing from Drawlade Counter and Epic Skills, the meter design from Devil Trigger, and the skill wiring from Ascended Arts; do not copy their storage.**

| Addon | Copy | Avoid |
| --- | --- | --- |
| Ascended Arts (1.21.1) | Custom category + slot enums; tiers as separate skills gated by Epic Skills nodes; Chargeable skill with own key (`MountainSplitterSkill`) | Client-only effects; particles from a background thread |
| Great Swordsman (1.21.1) | Skill data key → conditional moveset swap; hit-confirm combo chains | Its 3 mixins (lambda-name targets, `Unsafe` overwrite), global rebalance, enum bug |
| Drawlade Counter (1.21.1) | Payload records + `StreamCodec`; `@Mod(dist=CLIENT)` entry; GUI layer via `registerAbove`; HIGH/LOW priority pair around guard | Client-decided timing in milliseconds; static UUID map storage; reflection; raw `target.hurt` counters; dead "next hit buffed" flag |
| Epic Skills (1.21.1, by the Epic Fight team) | Datapack registry with codecs; fluent datagen provider; dirty-flag sync; loot modifier + tag; test commands | Hard dependency for v0.1; attachments with no serializer; `data/forge` loot path |
| Wither-May-Craft, Devil Trigger (Forge 1.20.1) | Pure meter class (cap 100, min 30, drain per tick); fill = dealt damage capped at target health; throttled sync; key → empty packet → server check | Forcing armour items into slots; `SimpleChannel` and NBT storage (port to payloads and attachments) |
| Epic Hamon (Forge 1.16.5) | Idea only: energy spent per attack hit | Sending input every tick; string action ids; state never synced to others |

On Epic Skills: tiers as tree nodes only work if each tier is a separate equippable skill. For one technique that levels up, keep `tier` as an int in your attachment and gate tier-ups with relics and CE. An optional compat datapack can come later without a Java dependency.

## 12. Sources

**Eight repositories were read at the commits below; Epic Fight core is the primary source, the addons are examples.**

| Repository | Version / target | Commit |
| --- | --- | --- |
| [Epic Fight (Yesssssman/epicfightmod)](https://github.com/Yesssssman/epicfightmod/tree/1.21.1), branch 1.21.1 | 21.17.3, NeoForge 1.21.1 | 48910370 (2026-11-20) |
| [Epic Fight: Skill Tree (Antikythera-Studios/epicskills)](https://github.com/Antikythera-Studios/epicskills) | NeoForge 1.21.1, EF 21.15.6 | 49b6bd1 |
| [Ascended Arts (ArcaneSan/ascended\_arts)](https://github.com/ArcaneSan/ascended_arts) | NeoForge 1.21.1, EF 21.17.2 | 515503e |
| [Great Swordsman (HaktyGaona/EpicFightModAddon-GreatSwordsman)](https://github.com/HaktyGaona/EpicFightModAddon-GreatSwordsman) | NeoForge 1.21.1, EF 21.17.1+ | 54675dd |
| [Drawlade Counter (iceberries/EpicFightDrawladeCounter-1.21.1)](https://github.com/iceberries/EpicFightDrawladeCounter-1.21.1) | NeoForge 1.21.1, EF 21.12.5 | c8b59fd |
| [Wither-May-Craft (KadoMUI/Wither-May-Craft)](https://github.com/KadoMUI/Wither-May-Craft) | Forge 1.20.1 | 5595ae8 |
| [Epic Hamon (MakutaZeml/Epic-Hamon)](https://github.com/MakutaZeml/Epic-Hamon) | Forge 1.16.5 | 7a40226 |
| [Blender JSON exporter (Antikythera-Studios/blender-json-addon)](https://github.com/Antikythera-Studios/blender-json-addon) | Blender add-on | b9c6844 |

Method: eight reader subagents ran in parallel, one per subsystem or repo pair; Haiku was not offered in this session, so readers ran on Opus, and Opus planned and wrote this guide. Readers only read code; nothing was built or run in game. Reader notes with full path:line references, `synth_anim.py` and `sample_punch.json` are in project files under `ef-sorcery/epicfight-research/`.
