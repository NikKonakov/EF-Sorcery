package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import yesman.epicfight.registry.deferred.ItemPresetRegister;
import yesman.epicfight.registry.deferred.holders.DeferredWeapon;
import yesman.epicfight.registry.entries.EpicFightProviderConditionals;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

/**
 * Weapon presets: named capability builders that items are bound to.
 */
public final class SorceryItemPresets {
    private SorceryItemPresets() {}

    public static final ItemPresetRegister REGISTRY = ItemPresetRegister.create(EpicFightSorcery.MOD_ID);

    /**
     * {@code epicfight_sorcery:divergent_fist}. Built like Epic Fight's own "fist" preset, with the
     * Divergent Fist moveset.
     * <p>
     * Nothing uses it yet: bare hands have no item capability until the bare-hand hook from the
     * v0.1 roadmap exists. Until then a datapack can bind it to any item for testing, see docs/content/animations.md.
     */
    public static final DeferredWeapon DIVERGENT_FIST = REGISTRY.registerWeapon("divergent_fist",
        () -> WeaponCapability.builder()
            .category(CapabilityItem.WeaponCategories.FIST)
            .setTierValues(0, 0.0D, 0.0D, 0.0D)
            .addMoveset(CapabilityItem.Styles.COMMON, SorceryMovesets.DIVERGENT_FIST)
            .addConditionals(EpicFightProviderConditionals.DEFAULT_1H_WIELD_STYLE)
    );
}
