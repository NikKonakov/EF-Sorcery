# R5-A: Ascended Arts + Great Swordsman (EF addons, NeoForge 1.21.1)

Paths: AA = `addons/ArcaneSan_ascended_arts/src/main/java/net/arcane/ascended_arts`, GS = `addons/HaktyGaona_EpicFightModAddon-GreatSwordsman/src/main/java/com/hakty/greatswordsman`, EF = `epicfight (Epic Fight source checkout)/src/main/java/yesman/epicfight`.

## Build targets
- **AA**: NeoForge 21.1.219, MC 1.21.1. `gradle.properties` says `epicfight_version=21.15.6`, but `build.gradle.kts:103-104` uses `libs.epicFight` = **21.17.2-mc1.21.1-neoforge** (`gradle/libs.versions.toml:4`) + Epic Skills (skill tree) **21.3.1-1.21.1** from Modrinth maven. The template `neoforge.mods.toml` (the one the build uses) declares only neoforge and minecraft, with no epicfight or epicskills dependency. Mixin config is empty.
- **GS**: NeoForge 21.1.219, MDG 2.0.140. EF jar `curse.maven:epic-fight-mod-405076:8175609` (`build.gradle:147`). mods.toml requires `epicfight [21.17.1,)`. 3 mixins (`mixins.greatswordsman.json`).

## 1. Entrypoints / wiring
**AA** `Ascended_arts.java:52-86`:
- Uses NeoForge `DeferredRegister`s for items, recipes and skills: `AscendedSkills.REGISTRY` = `DeferredRegister.create(EpicFightRegistries.Keys.SKILL, …)` (`gameasset/AscendedSkills.java:37`).
- Registers animations with `bus.addListener(AscendedAnimations::registerAnimations)` → `AnimationManager.AnimationRegistryEvent.newBuilder(modid, ::build)` (`AscendedAnimations.java:218-219`).
- Registers extensible enums: `WeaponCategory.ENUM_MANAGER.registerEnumCls(MOD_ID, AscendedWeaponCategories.class)`, plus SkillSlot and SkillCategory (`:64-66`).
- Uses EF's own hook bus, not NeoForge events, for builder edits: `EpicFightEventHooks.Registry.MODIFY_SKILL_BUILDER.registerEvent(handler, priority)` for guard, parry, EFN parry, emergency escape, meteor slam and swordmaster (`:72-79`). Also `EpicFightClientEventHooks.Registry.WEAPON_CATEGORY_ICON` (`:80`).
- EF ex_cap registers: `ItemPresetRegister`, `MovesetRegister`, `ProviderConditionalRegister` (`:82-84`).
- Epic Skills compat, client only: `CategorySlotTexture.ENUM_MANAGER.registerEnumCls` (`compat/EpicSkillsCompat.java:10`).

**GS** `GreatSwordsman.java:28-42`: same shape. All DeferredRegisters, including the `SkillDataKey` registry, go in one list (`registry/ModRegistries.java:16-25`). Same MODIFY_SKILL_BUILDER and WEAPON_CATEGORY_ICON hooks.
- **Bug**: `:29` calls `registerEnumCls(MOD_ID, WeaponCategory.class)` with the *interface*, not `MoreWeaponCategories`. EF's `ExtensibleEnumManager.loadEnum` (`api/utils/ExtensibleEnumManager.java:34-54`) sorts mods by modid and wraps the **whole loop** in one try/catch. The resulting `NoSuchMethodException` aborts loading for every modid that sorts after `greatswordsman`. Their categories then get ordinals lazily, in class-init order. **If Sorcery's modid sorts after "g" (e.g. `sorcery`), its WeaponCategory ordinals can become nondeterministic when GS is installed.** Mitigations: pick a modid that sorts before "g", or force your enum's `values()` in your own constructor.

## 2. Skills, categories/slots, data keys, resources, progression
**Custom category and slot (AA)**:
- `AscendedSkillCategories` enum implements `SkillCategory`, with `(shouldSave, shouldSync, learnable, bookIcon)`. The id comes from `SkillCategory.ENUM_MANAGER.assign(this)` (`skill/AscendedSkillCategories.java:7-33`).
- `AscendedSkillSlots` implements `SkillSlot`, 1:1 with categories (`skill/AscendedSkillSlots.java:6-18`).
- Base classes set the category and `Resource.NONE` in a static builder factory: `AscensionSkill.createAscensionBuilder` (`skill/ascension_path/AscensionSkill.java:15-17`) and `MartialSectSkill.createMartialSectBuilder` (`skill/MartialSect/MartialSectSkill.java:15-17`).
- Lang: category names live under `skill.epicfight.category.<enum_name>` (`en_us.json:119-120`). The EF default `getTranslationKey` hardcodes the epicfight namespace (`EF skill/SkillCategory.java`), so enum names must be globally unique.

**"Qi" is not a resource**:
- `QiBuildingSkill`/`FoundationBuildingSkill` only read `regen_rate` from `data/ascended_arts/skill_parameters/*.json`. On `EpicFightEventHooks.Entity.KILL_ENTITY` they refill a % of missing **stamina** and send `SPEntityPairingPacket` FLASH_WHITE / STAMINA_PILLAGER packets (`QiBuildingSkill.java:24-50`, `FoundationBuildingSkill.java:20-50`). This is a clone of Stamina Pillager.
- Stat bonuses come from `attribute_modifiers` in the same JSON, which the EF core parses (`EF skill/Skill.java:130-137`). Example: qi_building +10% damage, +9 stamina, +4 HP.
- `AscensionSkill.drawOnGui` prints `maxResource - resource`, which is meaningless with `Resource.NONE` (`AscensionSkill.java:23-27`).

**Tiers / progression (AA)**:
- Each tier is a **separate Skill in the same slot** (Qi Building → Foundation Building). Gating is entirely in Epic Skills datagen, `data/AscendedArtsSkillTreeProvider.java:37-73`: `newPage(...).newNode(skill).position().abilityPointsRequirement(n).addParent(prevTier).unlockCondition(EntityPredicate with PlayerPredicate stats)`. Example: kill 20 evokers; mine 2500 cherry leaves. `unlockTipTranslationKey` sets the hint. Registered via `GatherDataEvent` (`data/DataEvents.java:15`).
- Output: `src/generated/resources/data/ascended_arts/epicskills/{tree,entry}/path_to_ascension.json`. Note `"custom_condition": false`, so Epic Skills supports code-defined conditions too.
- This maps directly onto **Spark > Control > Mastery > Maximum**: 4 nodes chained by `addParent`, one slot. Unlock conditions could be vanilla stats, e.g. Black Flash count via a custom stat.

**SkillDataKey + posture state (GS)**:
- `SwordCraftSkillDataKeys.java:15-21` uses `DeferredRegister.create(EpicFightRegistries.SKILL_DATA_KEY, …)` and `SkillDataKey.createSkillDataKey(ByteBufCodecs.BOOL, default, syncTrackingPlayers=false, BastardSwordPostureCharge.class)`.
  - The class varargs bind the key to the skill classes whose containers allocate it (`EF skill/SkillDataKey.java:19-25`).
- `BastardSwordPostureCharge` (WEAPON_PASSIVE, `gameasset/SwordCraftSkills.java:84-88`) listens to `EpicFightEventHooks.Animation.ATTACK_PHASE_END`, server only.
  - It flips the 1H/2H booleans with `container.getDataManager().setDataSync(...)` inside `container.runOnServer` (`skill/weaponpassive/BastardSwordPostureCharge.java:26-61`).
  - It then forces the moveset to re-evaluate with `serverExecutor.updateHeldItem(oldCap, oldCap, stack, stack, hand)` + `modifyLivingMotionByCurrentItem()` (`:64-70`).
- **This is the template for a CE / Zone value**: register `SkillDataKey<Float>` (CE, Buffer) and `<Boolean>` (Zone) bound to your Sorcery skill class. Mutate them server-side with `setDataSync`, which syncs to the owner. Set the third arg true if other players must see it, e.g. for aura VFX.
  - Neither addon adds a real resource. EF `Skill.Resource` is a closed Java enum (`EF skill/Skill.java:559+`), so CE cannot be a `Resource`. Use your own data key and gate in `canExecute`/`executeOnServer`.

**Keybinds (AA)**: `MountainSplitterSkill` implements `ChargeableSkill`. It defines `getKeyMapping()`, hold/charge ticks, `startHolding/onStopHolding`, and client input dampening via `EpicFightClientEventHooks.Control.MAPPED_MOVEMENT_INPUT_UPDATE` (`skill/weaponinnate/MountainSplitterSkill.java:49-133`). It is useful for a held "Buffer" key, but it returns the vanilla `WEAPON_INNATE_SKILL` key. Neither addon registers a new key mapping.

## 3. Animations, colliders, categories, movesets, conditionals
- **Animations**: one static `build(AnimationBuilder)` that assigns `AnimationAccessor` fields via `builder.nextAccessor("biped/combat/...", acc -> new ComboAttackAnimation/DashAttackAnimation/AirSlashAnimation/GuardAnimation/...)` (AA `AscendedAnimations.java:222-800`; GS `SwordCraftAnimations.java:100-280`).
  - Multi-phase attacks use `new ComboAttackAnimation.Phase(...)` with `JointColliderPair` for left+right hand hits (AA `:380-385`).
  - Events use `AnimationEvent.InTimeEvent/InPeriodEvent` (AA `:418-440`, `:458`).
- **Hand/fist-like strikes**: AA "pray" and "flute" movesets bind `NOT_WEAPON` items such as Tombstone scrolls (via `data/tombstone/capabilities/weapons/*.json` `"type":"ascended_arts:pray"`) to attacks on `Armatures.BIPED.get().handL` / `legR` with a custom `KICK` MultiOBB collider (`AscendedAnimations.java:770-796`, `AscendedArtsItemCapabilityPreset.java:62-77`). Neither addon touches the true empty-hand moveset.
  - EF core already ships `ColliderPreset.FIST` and `FIST_FIXED` (`EF gameasset/ColliderPreset.java:67,89`).
- **Colliders**: both copy EF's private BiMap pattern into their own class (AA `gameasset/AscendedColliderPreset.java:13-23`, GS `gameasset/WeaponColliderPreset.java:12-20`). EF's `ColliderPreset.registerCollider` is public (`:27`), so registering there makes colliders referable by id from datapack JSON.
- **Weapon categories**: enum implements `WeaponCategory` with `ENUM_MANAGER.assign(this)` (AA `world/capabilities/item/AscendedWeaponCategories.java:12-41`).
  - GS declares a parent hierarchy, but `getParents()` returns `WeaponCategory.super.getParents()` (always empty), so the `parents` field is dead (`MoreWeaponCategories.java:39-42`).
  - Both have a reflective `WeaponCategoryMapper` (AA used through `Function<Item,Builder>`; GS's is unused).
- **Presets** (`ItemPresetRegister.registerWeapon(id, () -> WeaponCapability.builder().category().collider().addMoveset(style, moveset).addConditionals(...))`): AA `AscendedArtsItemCapabilityPreset.java:16-77`, GS `WeaponCategoryPresets.java:16-32`. Items bind through `data/<ns>/capabilities/weapons/<item>.json` `"type": "<modid>:<preset>"`.
- **Movesets** (`MovesetRegister` + `Moveset.builder()`): `addComboAttacks`, `addLivingMotionsRecursive`, `addLivingMotionModifier`, `addGuardAnimations(BlockType, ...)`, `addInnateSkill((stack,patch)->skill)`, `.parent(other)` for inheritance (AA `AscendedArtsMovesets.java:120`), `setPassiveSkill` (GS `WeaponMovesets.java:21,38`).
- **Conditionals** (`EF api/ex_cap/provider/ProviderConditional.java:39-127`, test at `:190-250`) come in types DEFAULT, WEAPON_CATEGORY (dual-wield, AA `AscendedArtsProviderConditionals.java:15-22`), SPECIFIC_WEAPON, SKILL_EXISTENCE / SKILL_ACTIVATION, **DATA_KEY** and **CUSTOM(Predicate<LivingEntityPatch>)**.
  - DATA_KEY reads a **Boolean** data key from the skill in a slot (`:217-221`), and GS uses it (`WeaponProviderConditionals.java:15-23`).
  - **Sorcery use**: a DATA_KEY or CUSTOM conditional (Zone active, technique tier ≥ Control) swaps the Divergent Fist combo moveset live. Refresh it like GS does.
- **Innate skill chains** (hit-confirm), relevant to Black Flash follow-ups:
  - GS `ComboSlash`: on `Animation.END`, check `getCurrentlyActuallyHitEntities()`. Then `reserveAnimation(next)` or `reserveAnimation(fail)` and `getServerAnimator().getPlayerFor(null).reset()` (`skill/weaponinnate/ComboSlash.java:45-113`). Phase properties attach via `registerPropertiesToAnimation()` (`:133-140`).
  - AA `CelestialPunishmentSkill.java:54-72` does the same, and refunds consumption via `setConsumptionSynchronize`.

## 4. Mixins (gaps EF has no API for)
GS only; AA's mixin list is empty.
1. **`DodgeAnimationMixin`** (`api/mixin/DodgeAnimationMixin.java:21-71`):
   - Injects into `DodgeAnimation.<clinit>` TAIL and uses `sun.misc.Unsafe` to overwrite the `static final DODGEABLE_SOURCE_VALIDATOR` (`EF api/animation/types/DodgeAnimation.java:23-33`).
   - Net effect: drops the `MAGIC` and `BYPASSES_ARMOR` exclusions, so **magic/armor-bypassing damage becomes dodgeable for every dodge in the game**. It also `println`s on every validated hit.
   - Gap: no hook to customize per-dodge attack-result validation. **Sorcery risk**: if cursed-technique damage uses MAGIC or bypasses-armor types to be undodgeable, GS breaks that. Use `EpicFightDamageTypeTags.BYPASS_DODGE` explicitly.
2. **`LivingEntityPatchMixin`** (`:87-105`):
   - `@Inject RETURN` on `getParentJointOfHand` returns `Tool_L` for the main hand while a `MirroredAttackAnimation` plays (`api/MirroredAttackAnimation.java`, which also mirrors the joint mask).
   - Probably avoidable: EF has `setParentJointOfHand` (`EF LivingEntityPatch.java:1070`), used by `Animations.ReusableSources` SET_TOOLS_BACK/REVERT_TO_HANDS (`EF gameasset/Animations.java:2382-2389`). On-begin/on-end events would do it.
3. **`ParryingSkillMixin`** (`:128-195`):
   - `@ModifyConstant(2→1)` and an `@Redirect` on `Integer.intValue` inside compiler-generated lambdas `lambda$onInitiate$4` / `lambda$startHolding$5`. These names are brittle: with `defaultRequire=1`, an EF update crashes at load.
   - Redirects the `setData(LAST_ACTIVE, 0)` "continuous parry fix" in `guard` to `setDataSync(PENALTY, 0.1F)`.
   - Injects after `setParried(true)` to `applyStun(StunType.LONG, 40)` on the attacker.
   - Combined with its datapack override `data/epicfight/skill_parameters/parrying.json` (parry_window 8→20), plus roll 4→1 and step 3→0.5 stamina, this is a **global rebalance of vanilla EF skills**.
   - Gap: no parry-window or on-parry-success hook beyond what `TakeDamageEvent` gives.

## 5. Copy vs avoid for Sorcery
**Copy**:
- Custom `SkillCategory` + `SkillSlot` enums for a "Cursed Technique"/"Path" slot (AA). Sorcerer vs Human path = category/slot. `learnable` controls skill-book/command editing.
- One base class with a static builder factory setting category and resource.
- `skill_parameters/*.json` + `loadDatapackParameters` + `attribute_modifiers` for tunable numbers. Use `getTooltipArgsOfScreen` for tooltips.
- Epic Skills `SkillTreeProvider` with parents and unlock conditions for Spark→Maximum (an optional dependency; guard with `ModList.isLoaded`).
- `SkillDataKey` registry + `setDataSync` from the server for CE/Buffer/Zone, and `ProviderConditional` DATA_KEY/CUSTOM for state-driven movesets, plus GS's forced cap refresh.
- EF hook bus (`EpicFightEventHooks.*` via `eventListener.registerEvent(..., this)` in `onInitiate`) so listeners auto-unbind with the skill.
- `MODIFY_SKILL_BUILDER` to add your categories to vanilla skills (emergency escape, guard motions) instead of mixins.
- `ChargeableSkill` for hold-to-charge; the hit-confirm `reserveAnimation` chain for Black Flash follow-ups.

**Avoid**:
- Registering the interface with `registerEnumCls` (GS:29).
- `getParents()` that ignores parents.
- Reflection mappers.
- Private collider maps; use `ColliderPreset.registerCollider`.
- Client-only `addEffect` (AA `PlumBlossomSect.java:64-113` applies slow-fall only when `isClientSide`, which desyncs).
- `ScheduledExecutorService` particles off the main thread (AA `AscendedAnimations.java:46-47,916-923`).
- `Minecraft.getInstance()` in common classes.
- Unchecked cast in the EFN parry hook (`AscendedCompatSkills.java:76`).
- `System.out` logging (both).
- Duplicate enums (`AscendedSlotTextures` is unused and duplicates `AscendedArtsCategorySlotTextures`).
- Unsafe/static-final patching and lambda-name mixins.
- Overriding `data/epicfight/skill_parameters` in a content addon.
- Mismatched EF versions across build files.
- Missing the `epicfight` dependency in the mods.toml template.
- Note GS's json typo `"impart"` (`data/greatswordsman/capabilities/weapons/bastardsword.json`), which is silently ignored.

**Compat notes for Sorcery testing with GS installed**:
- Dodgeable magic.
- 20-tick parries that stun attackers for 40 ticks.
- Cheap rolls.
- Possible enum-ordinal issue if your modid sorts after "greatswordsman".
