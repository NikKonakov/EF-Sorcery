package com.sorcery.epicfightsorcery.registry;

import net.minecraft.world.item.CreativeModeTab;

/**
 * A creative tab that is never shown. Epic Fight fills its own tab with a skill book for every skill that names no
 * tab; a skill that comes with the Sorcerer path names this one, so there is no book of a skill nobody can learn.
 * Built on the first question, which comes while the creative tabs are filled.
 */
public final class HiddenCreativeTab {
    private HiddenCreativeTab() {}

    private static final CreativeModeTab INSTANCE = CreativeModeTab.builder().build();

    public static CreativeModeTab get() {
        return INSTANCE;
    }
}
