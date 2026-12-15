# R4 — Epic Fight core (1.21.1, 21.17.3): client side + docs

Paths below are relative to `src/main/java/yesman/epicfight/` unless they start with `docs/`.

## 1. HUD: how Epic Fight draws it, and how an addon adds a bar or icon

**How it's drawn.** `BattleModeGui` (`client/gui/BattleModeGui.java`) holds four render methods. They are registered as plain NeoForge GUI layers in `client/platform/neoforge/event/ClientModBusEvent.java:103-108`, using `RegisterGuiLayersEvent.registerAboveAll` with the ids `epicfight:stamina_bar`, `skills`, `weapon_innate` and `charging_bar`.
- **Stamina bar** (`BattleModeGui.java:63-93`): draws `EntityUI.BATTLE_ICON` (`textures/gui/battle_icons.png`) at `ClientConfig.getStaminaPosition()`. The value is interpolated between `staminaO` and `stamina`, which are set in `tick()` (`:46`). The HUD also slides up or down with battle mode (`slideUp`/`slideDown`, `:213-225`, called from `LocalPlayerPatch:145,162`).
- **Skill icons** (`:125-184`): loops over every `SkillSlot.ENUM_MANAGER.universalValues()` except `WEAPON_INNATE`. A slot gets an icon if `container.getSkill().shouldDraw(container)` returns true. The icons are laid out from the `ClientConfig.passive*` anchor and the drawing is delegated to `Skill.drawOnGui(BattleModeGui, SkillContainer, GuiGraphics, x, y, partialTick)`. The weapon innate slot is drawn separately (`:186-211`).
- **Per-skill hooks** in `skill/Skill.java`, all `@ClientOnly`:
  - `drawOnGui` (`:498`) and `shouldDraw` (`:507`, default `false`)
  - `getSkillTexture()` (`:502`), which resolves to `textures/gui/skills/<category>/<path>.png`
  - `onScreen(LocalPlayerPatch, w, h)` (`:483`). It is called every frame from `RenderEngine.epicfight$renderGuiPre` (`client/events/engine/RenderEngine.java:587-600`) for every equipped skill, but it gets no `GuiGraphics`.
  - Examples: `PassiveSkill.drawOnGui` (`skill/passive/PassiveSkill.java:30-34`) draws a 24px icon plus a cooldown number. `WeaponInnateSkill.drawOnGui` (`skill/weaponinnate/WeaponInnateSkill.java:261+`) draws a 32px icon with a radial cooldown fill.

**Addon options.**
1. **A custom skill slot gets an icon for free.** Register a `SkillSlot` enum (see the docs in §5), give the Divergent Fist skill `shouldDraw() → true`, and override `drawOnGui`. The icon then appears in Epic Fight's own passive and skill row, with sliding and config positioning. `SkillEditScreen` lists custom slots too (`client/gui/screen/SkillEditScreen.java:84-85`), but only when `category().learnable()` is true.
2. **The CE bar should be the addon's own `RegisterGuiLayersEvent` layer** on the client mod bus. Copy the stamina-bar pattern: get the local player patch with `EpicFightCapabilities.getCachedLocalPlayerPatch()`, return early while `HUDLocationsScreen` is open, and lerp the value. There is **no API hook to add an element into `BattleModeGui`** or into its HUD-location config screen, and the class has no extension points. To read the slide offset or sync with battle mode, use `ClientEngine.getInstance().isEpicFightMode()` (`client/ClientEngine.java:90`).
3. **Syncing CE to the client.** The options are `SkillContainer` resource/stack fields, synced by `SPSetSkillContainerValue` (handler at `network/EpicFightClientBoundPayloadHandler.java:279-293`), or a registered `SkillDataKey` (`skill/SkillDataKey.java:14-25`, DeferredRegister on `EpicFightRegistries.SKILL_DATA_KEY`) synced by `SPHandleSkillData`.
4. **World-space UI above entities.** Subclass `EntityUI` (`client/gui/EntityUI.java:19-73`). The constructor auto-adds the instance to `ENTITY_UI_LIST`; implement `shouldDraw` and `draw`.

## 2. Keybinds in battle mode → skill or packet

**The input API** (`api/client/input/`, all `@ApiStatus.Experimental`):
- `InputManager.triggerOnPress(InputAction, DiscreteActionHandler | Runnable)` (`InputManager.java:129-137`) is for one-shot presses. It drains `KeyMapping.consumeClick()` and also handles a controller (`client/input/DiscreteInputActionTrigger.java:46-78`).
- `InputManager.isActionActive(action)` (`:82`) is for held keys.
- `InputManager.isBoundToSamePhysicalInput(a, b)` (`:147`) checks whether two actions share a key.
- `getInputState` / `setInputState` (`:176-202`) are the movement state API.

**Custom actions.** `InputAction` is an `ExtensibleEnum` (`api/client/input/action/InputAction.java:26-27`). An addon can declare `enum SorceryInputAction implements InputAction { BUFFER, ... }` whose `keyMapping()` returns its own `KeyMapping`. It then registers it with `InputAction.ENUM_MANAGER.registerEnumCls(MODID, ...)`, as Epic Fight does at `main/EpicFightMod.java:216-217`, and loads it with `InputAction.ENUM_MANAGER::loadEnum` in setup (`:274`). `controllerBinding()` may only be called when a controller mod is present (`EpicFightInputAction.java:72-77`).

**Battle-mode gating.**
- `CombatKeyMapping` (`client/input/CombatKeyMapping.java:36-49`) is a `KeyMapping` with `KeyConflictContext.IN_GAME` whose `isActiveAndMatches` is false outside Epic Fight mode. You can use it for the Buffer key.
- Its own javadoc says other mods should not rely on that gating, and should check `ClientEngine.getInstance().isEpicFightMode()` themselves.
- Register the mapping with NeoForge `RegisterKeyMappingsEvent`. Epic Fight does the same through its own registrar (`client/input/EpicFightKeyMappings.java:149-160`).

**How the built-in slots are dispatched.**
- `ControlEngine.handleEpicFightKeyMappings()` (`client/events/engine/ControlEngine.java:148-260`) runs at the head of `Minecraft.handleKeybinds` (`mixin/client/MixinMinecraft.java:49-52`).
- Each built-in action is hard-wired to a slot there: ATTACK→`COMBO_ATTACKS`, DODGE→`DODGE`, GUARD→`GUARD`, WEAPON_INNATE_SKILL→`WEAPON_INNATE`, MOBILITY→`MOVER`. **There is no generic "custom slot ↔ key" table.**
- So an addon writes its own client tick handler (NeoForge `ClientTickEvent` or `InputEvent`) and calls:
  ```java
  InputManager.triggerOnPress(SorceryInputAction.BUFFER, () -> {
      LocalPlayerPatch pp = EpicFightCapabilities.getCachedLocalPlayerPatch();
      if (pp != null && pp.isEpicFightMode())
          pp.getSkill(SorcerySlots.BUFFER).sendCastRequest(pp, ControlEngine.getInstance());
  });
  ```

**What `sendCastRequest` does** (`skill/SkillContainer.java:239-282`):
1. Calls `Skill.gatherArguments`, then `canUse`. If that fails, it calls `validationFeedback`.
2. Builds `Skill.getExecutionPacket()`, which defaults to `CPSkillRequest(slot, CAST, args)` (`Skill.java:173-176`).
3. Queues the packet in `ControlEngine.addPacketToSend` (`:612`). The queue is flushed on `ClientTickEvent.Post` (`:987-993`).
4. The server runs `executeOnServer`, then sends `SPSkillFeedback`. The client gets `executeOnClient(container, args)` (`EpicFightClientBoundPayloadHandler.java:296-302`).

`HELD` skills implement `HoldableSkill` and must return their `KeyMapping` from `getKeyMapping()` (`skill/modules/HoldableSkill.java:53`).

**Recommendation.** Make Buffer a `Skill` in its own `SkillSlot` and trigger it as above. That gives the server-authoritative cast/feedback flow and client hooks for free. A raw custom packet is only needed for things that are not skill casts.

## 3. Camera, flash, trail and screen effects

- **Camera shake: none built in.** A grep for "shake" finds nothing. Camera hooks are on `EpicFightClientEventHooks.Camera` (`api/client/event/EpicFightClientEventHooks.java:30-41`):
  - `BUILD_TRANSFORM_PRE` (cancelable; can take over the camera with `setVanillaCameraSetupCanceled`)
  - `BUILD_TRANSFORM_POST`, documented as the replacement for `ViewportEvent.ComputeCameraAngles` (`api/client/event/types/camera/BuildCameraTransform.java:47-53`)
  - `LOCK_ON_START/TICK/RELEASED` and `ACTIVATE_TPS_CAMERA`

  **Caveat:** in the plain vanilla path, `MixinCamera` fires POST at the **head** of `Camera.setup`, before vanilla positions the camera (`mixin/client/MixinCamera.java:27-45`). POST edits only stick in Epic Fight TPS or lock-on mode. For a Black Flash shake in all camera modes, use NeoForge `ViewportEvent.ComputeCameraAngles` (add pitch/yaw/roll noise). Epic Fight uses that same event itself (`RenderEngine.java:531`).
- **Zoom.** `EpicFightCameraAPI.getInstance().zoomIn()` / `zoomOut(ticks)` (`api/client/camera/EpicFightCameraAPI.java:144-156`). It has an effect only in TPS mode (`setupCamera`, `:842-847`, max 8 ticks), and `postClientTick` resets it every tick unless the held item's `ZoomInType` is `CUSTOM` (`:575-603`). That makes it a poor fit for a hit-zoom. A FOV pulse via NeoForge `ViewportEvent.ComputeFov` is simpler.
- **Animation camera.** Animation `pov` sub-files can carry a `camera` transform sheet, view limits and visibility (`api/client/animation/AnimationSubFileReader.java:206-300`). These are applied in first person in `RenderEngine.java:556-582`. A Black Flash punch animation could ship a scripted camera kick this way.
- **Screen flash.** `RenderEngine.getInstance().getOverlayManager()` (`client/gui/screen/overlay/OverlayManager.java`) offers:
  - `blendingTexture(id, texture)`: a full-screen textured quad that stays until removed (`BlendingTextureOverlay.java:28-44`)
  - `flickering(id, deltaTime, strength)`: a gamma dip; ForceFieldEnd uses `0.05F, 1.2F` (`client/particle/ForceFieldEndParticle.java:47`)
  - `remove(id)`

  The overlay map is private, so you cannot add custom `Overlay` subclasses. For a timed white or black flash, draw your own GUI layer.
- **Trails.**
  - `TrailInfo` is a builder with color, texture, joint, time window and lifetime (`api/client/animation/property/TrailInfo.java:24-420`).
  - It is attached through the animation JSON `trail_effects` (`AnimationSubFileReader.java:197-200`) or the `ClientAnimationProperties.TRAIL_EFFECT` property (`property/ClientAnimationProperties.java:29`).
  - At runtime, `getEntityDecorations().addTrailInfoModifier(this, ...)` recolors trails while a skill is active (`skill/passive/SwordmasterSkill.java:95`). This fits a Zone/Black Flash red-black trail.
- **Entity visuals for "Zone".** `EntityDecorations` (`world/capabilities/entitypatch/EntityDecorations.java:20-205`) offers:
  - `addColorModifier`, `addLightModifier`, `addOverlayCoordModifier`
  - `addDecorationOverlay` (a tinted overlay model pass, with a `RenderType` you can override)
  - `addParticleGenerator`, `addSwingSoundModifier`, `addHurtSoundModifier`

  All are keyed by an `IdentifierProvider` (the skill itself) and removed automatically in `onRemoved` / `onRemoveClient` (`Skill.java:259-288`). The model is `BerserkerSkill.onInitiateClient` (`skill/passive/BerserkerSkill.java:36-68`): a red overlay alpha plus particles.
- **Particles.** Particles registered in `ClientModBusEvent.java:40-67` include `HIT_BLUNT`, `AIR_BURST`, `WHITE_AFTERIMAGE`, `ADRENALINE_PLAYER_BEATING` (afterimage), `NEUTRALIZE`, `LASER`, `GROUND_SLAM` and `SWING_TRAIL`. `EntityAfterimageParticle` and `AIR_BURST` are good Black Flash impact candidates.
- **Render types.** `EpicFightRenderTypes` has `overlayModel`, `entityAfterimage*`, `coloredGlintWorldRendertype(owner, r, g, b)` and others (`client/renderer/EpicFightRenderTypes.java:558-646`). Patched renderers accept extra layers through `LayerRenderer.addCustomLayer` / `addPatchedLayer` (`client/renderer/LayerRenderer.java:10-12`). Get the renderer from `RegisterPatchedRenderersEvent.ModifyEntity.get(type)`, fired on `EpicFightClientEventHooks.Registry.MODIFY_PATCHED_ENTITY` (`RenderEngine.java:204`).
- **Sound.** `SPPlayUISound(Holder<SoundEvent>, pitch, volume)` (`network/server/SPPlayUISound.java:10`) is a public, already-registered payload. A server can call `EpicFightNetworkManager.sendToPlayer(new SPPlayUISound(sound), player)` for a non-positional "ding". The client plays it through `ClientEngine.playUISound` (`client/ClientEngine.java:82-88`).

## 4. Network pattern (1.21.1 payloads)

- **Payloads are records** implementing `ManagedCustomPacketPayload` (`network/ManagedCustomPacketPayload.java:16-80`), each with a `StreamCodec` built by `StreamCodec.composite(...)` (example: `SPPlayUISound.java:11-20`).
- **Types** are created with `registerPayloadType(Class, modid, id)` (`:65-70`). They go into a static map that `type()` reads back by class.
- **Registration** happens in `@EventBusSubscriber` `EpicFightNetworkManager.register(RegisterPayloadHandlersEvent)` (`network/EpicFightNetworkManager.java:33-252`):
  - `event.registrar("1")`
  - `.playToClient(TYPE, CODEC, ClientHandler::fn)` and `.playToServer(...)`
  - `.playBidirectional(TYPE, CODEC, new DirectionalPayloadHandler<>(clientFn, serverFn))`
- **Handlers** are static `(payload, IPayloadContext)` methods in `EpicFightClientBoundPayloadHandler` / `EpicFightServerBoundPayloadHandler`. They resolve the player with `context.player()` and `EpicFightCapabilities.getUnparameterizedEntityPatch(...)`.
- **Send helpers** (`:259-285`) are thin wrappers over `PacketDistributor`: `sendToServer`, `sendToPlayer`, `sendToAllPlayerTrackingThisEntity(WithSelf)`, `sendToAllPlayerTrackingThisChunkWithSelf`, `sendToAll`. `PayloadBundleBuilder` (`:287-311`) handles batching.
- **To copy:** the same structure, but with your own registrar, `CustomPacketPayload.Type` and `type()` override. Do not put addon classes into Epic Fight's static map. Name packets `SP*` (to client) and `CP*` (to server).

## 5. Docs folder summary (`docs/universal_docs/`)

- **Starting.en.md**
  - Gradle setup via Modrinth maven: `implementation "maven.modrinth:epic-fight:${epicfight_version}"`.
  - Animation registration with `AnimationRegistryEvent` + `event.newBuilder(modid, builder)` and `builder.nextAccessor(path, accessor -> new StaticAnimation(...))`.
  - Playing an animation with `entityPatch.playAnimationInstantly(...)`.
  - Patching custom entities: entity patch, armature via `Armatures.registerEntityTypeArmature` in `FMLCommonSetupEvent`, patched renderer.
  - **Custom skill slots**: an enum implementing `SkillSlot` that calls `SkillSlot.ENUM_MANAGER.assign(this)`, registered in the mod constructor with `SkillSlot.ENUM_MANAGER.registerEnumCls(MODID, ...)`. It needs lang keys `epicfight.skill_slot.<name>`, and slot names must be globally unique.
  - **Outdated against this commit:**
    - It points to `api/neoevent`, which does not exist.
    - `EntityPatchRegistryEvent` is now an Epic Fight event (`api/event/types/registry/EntityPatchRegistryEvent.java:13`) fired on `EpicFightEventHooks.Registry.ENTITY_PATCH`.
    - Patched renderers go through `EpicFightClientEventHooks.Registry.ADD_PATCHED_ENTITY` (`RegisterPatchedRenderersEvent.AddEntity`), not a NeoForge `PatchedRenderersEvent.Add`.
    - `AnimationRegistryEvent` is still a NeoForge mod-bus event (`api/animation/AnimationManager.java:479`).
- **Input.en.md**
  - The experimental input abstraction: use `EpicFightInputAction` instead of raw `EpicFightKeyMappings`, `InputManager.triggerOnPress` for discrete actions, `isActionActive` for continuous ones, the immutable `PlayerInputState` with `MovementDirection.fromInputState`, and `isBoundToSamePhysicalInput`.
  - Controller integration goes through `IEpicFightControllerMod` and `EpicFightControllerModProvider.set`.
  - Says `ControlEngine` is internal.
  - **Doc bug:** it shows `triggerOnPress(action, true, ctx -> ...)`, but the real API has no boolean overload (`InputManager.java:129-137`).
- **Utilities.en.md**
  - Asset accessors (`MeshAccessor`, `ArmatureAccessor`, `AnimationAccessor`) with `get`, `isPresent`, `ifPresent`, `orElse` and so on. Animation accessors cannot be `final`. Dynamic accessors use `Meshes.getOrCreate`, `Armatures.getOrCreate` and `AnimationManager.byKey`.
  - Extensible enums (`LivingMotion`, `SkillCategory`, `SkillSlot`, `Style`, `WeaponCategory`, `Faction`, pairing packet types): `ENUM_MANAGER.assign` in the constructor and `registerEnumCls` at mod construction. To make your own, add an `ExtensibleEnumManager` and call `loadEnum` with `enqueueWork`.
- **Migration.en.md**: only relevant to code written for 20.9.7. Animations and armatures moved from direct construction to accessor-based deferred registration.
- **Porting-from-1.20.1-to-1.21.1.en.md**
  - Skills use a NeoForge `DeferredRegister<Skill>` on `EpicFightRegistries.Keys.SKILL`, built with `...Builder(...).build(key)`. `SkillBuildEvent` was removed.
  - Skill listeners: override `onInitiate(container, EntityEventListener)` and call `eventListener.registerEvent(EpicFightEventHooks.X.Y, handler, this[, priority])`. They are removed automatically on unequip; no UUIDs.
  - A loader-independent event system: `EventHook.registerEvent(handler, name, priority)`, `CancelableEventHook` with `cancel()`, `registerContextAwareEvent` (still runs when cancelled, and can check `isCanceledBy(name)`). Custom hooks come from `EventHook.createEventHook()` / `createSidedEventHook(side)` and are posted with `post()` / `postWithListener(event, patch.getEventListener())`.
  - Multi-loader is a prototype only. No migration is needed on 1.21.1, but the doc advises decoupling NeoForge-specific code.
- **Entity-model.en.md**: a work-in-progress stub with only a skinning reference.

**Key takeaways for Sorcery v0.1:**
- Divergent Fist and Buffer: custom `SkillSlot` + `Skill` with `drawOnGui`/`shouldDraw`.
- Buffer key: your own `InputAction` + `KeyMapping` + `sendCastRequest`.
- CE bar: your own GUI layer.
- Black Flash: a server-driven `SPSkillFeedback` → `executeOnClient` (or your own S2C payload), then a custom GUI-layer flash, a `ComputeCameraAngles` shake, `SPPlayUISound` and particles.
- Zone: `EntityDecorations` overlay/color plus a trail modifier.
