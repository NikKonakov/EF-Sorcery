package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own tab in the creative inventory, with every item of the mod.
 * <p>
 * The items also stay in the vanilla tabs where a player would look for them
 * ({@link SorceryItems#addToCreativeTabs}).
 */
public final class SorceryCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> REGISTRY =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EpicFightSorcery.MOD_ID);

    /**
     * The tab reads the list of registered items, in the order {@link SorceryItems} declares them.
     * A new item therefore shows up here by itself. With no place asked for, NeoForge puts a mod's
     * tab after the vanilla ones.
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ITEMS = REGISTRY.register("items",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creative_tab.epicfight_sorcery.items"))
                    .icon(() -> SorceryItems.SORCERY_BOOK.toStack())
                    .displayItems((parameters, output) ->
                            SorceryItems.REGISTRY.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    private SorceryCreativeTabs() {
    }
}
