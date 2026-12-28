# Bare hands as Divergent Fist — findings (2026-12-13)

Epic Fight 21.17.3 (commit 48910370), NeoForge 1.21.1 branch. Not tested in game.

## Why there is no API route
- NeoForge `ItemCapability.getCapability` returns null for any empty stack (capabilities/ItemCapability.java:90-93), even though Epic Fight registers its provider for every item incl. air (EpicFightMod.java:346-350).
- So `EpicFightCapabilities.getItemStackCapability(empty)` = `CapabilityItem.EMPTY` (EpicFightCapabilities.java:38-44); EMPTY uses hardcoded FIST_AUTO1-3/DASH/AIR_SLASH (CapabilityItem.java:63-71).
- `CapabilityItem.EMPTY` is public static, not final, but reassigning it is global (all mobs/players, non-weapon items) and `isEmpty()` is an identity check (CapabilityItem.java:472-473).
- Replacing player patches via ENTITY_PATCH: client overwrites EntityType.PLAYER in registerClientPlayerPatches (CommonEntityPatchProvider.java:167-172).
- COMBO_ATTACK cancel only changes attacks.

## Single choke point
- `LivingEntityPatch.getHoldingItemCapability(hand)` (LivingEntityPatch.java:364-366) is the only definition; nothing overrides it. Only other direct hand lookup: CapabilityItem.java:492 (offhand check).
- Combos use getPrimaryItemCapability -> getHoldingItemCapability (ComboAttacks.java:61,136; LivingEntityPatch.java:1014-1016).
- Client stance: AbstractClientPlayerPatch.java:216 calls updateHeldItem(getHoldingItemCapability(MAIN), ...(OFF)) only when hand items change.
- Exception: equipment change reads stacks directly (VanillaEntityEventHooks.java:472-489) -> ServerPlayerPatch.updateHeldItem gets toCap=EMPTY for main hand -> innate skill disabled. CHANGE_INNATE_SKILL (server) fires right after (ServerPlayerPatch.java:143).
- Mirror mode treats category FIST as bare (LivingEntityPatch.java:962-975, 1039-1050): keep category FIST.

## Sketch
```java
@Mixin(value = LivingEntityPatch.class, remap = false)
public abstract class LivingEntityPatchMixin {
    @Inject(method = "getHoldingItemCapability", at = @At("RETURN"), cancellable = true)
    private void sorcery$divergentFist(InteractionHand hand, CallbackInfoReturnable<CapabilityItem> cir) {
        if (hand != InteractionHand.MAIN_HAND || !cir.getReturnValue().isEmpty()) return;
        LivingEntityPatch<?> self = (LivingEntityPatch<?>) (Object) this;
        if (self.getOriginal() instanceof Player player && SorceryFist.isActive(player)) {
            cir.setReturnValue(SorceryFist.capability()); // cached build of the divergent_fist preset
        }
    }
}

// In the Divergent Fist skill's onInitiate (server):
eventListener.registerEvent(EpicFightEventHooks.Player.CHANGE_INNATE_SKILL, event -> {
    ServerPlayerPatch patch = event.getPlayerPatch();
    if (!patch.isMirrorMode() && patch.getHoldingItemCapability(InteractionHand.MAIN_HAND) == SorceryFist.capability()) {
        SorceryFist.capability().changeWeaponInnateSkill(patch, patch.getOriginal().getMainHandItem());
    }
}, this);
```
Steps: preset with category FIST (parent FIST, EpicFightItemCapabilityPresets.java:185-193); cache build, rebuild on /reload; sync flag to self+trackers; on flag/tier change refresh server innate + client updateHeldItem; isActive must be cheap (called every tick and frame).

## What was built (2026-12-20, pull request #36)

Built as sketched, with these differences. Proven in a running dedicated server by `gametest/BareHandGameTests`; not played in game.

- The mixin is `mixin/LivingEntityPatchMixin`, listed in `epicfight_sorcery.mixins.json`, which `neoforge.mods.toml` names. It compiles and applies without a refmap: the target is an Epic Fight class and NeoForge 1.21.1 runs on Mojang's names.
- The helper is `combat/fist/SorcererFist`, not `SorceryFist`. It builds one capability per fighting style with `WeaponCapabilityPresets.registerPreset(preset, Items.AIR).build()`, the call Epic Fight makes when a datapack binds a preset to an item, and keeps it until the game's data is loaded again (`TagsUpdatedEvent`). The registry hooks `EX_CAP_*` were not used for that: they are deprecated for removal.
- No `CHANGE_INNATE_SKILL` listener. The moveset has no innate skill yet; when it gets one, the listener of the sketch is needed, because the equipment-change code reads the stack and sees an empty hand.
- No own sync flag. The client decides from the path and the fighting style in the mod's state packet. The server sends the standing and running clips with `ServerPlayerPatch.modifyLivingMotionByCurrentItem(false)` from the player tick, when the path or the style changes with nothing in the hand.
- A torch, bread or a block in the main hand counts as empty for Epic Fight (`BlockItem`s and unknown items get no capability), so the swap covers them too.
