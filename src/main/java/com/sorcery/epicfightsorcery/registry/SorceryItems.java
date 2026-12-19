package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.item.CursedRelicItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's items. Their models, textures and names already live under
 * {@code assets/epicfight_sorcery/}.
 */
public final class SorceryItems {

    public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(EpicFightSorcery.MOD_ID);

    /**
     * The relic gives no hunger and no saturation. It is a food only so that
     * the player eats it with the normal eating animation, and
     * {@code alwaysEdible} lets a player with a full hunger bar eat it too.
     */
    private static final FoodProperties RELIC_FOOD = new FoodProperties.Builder()
            .nutrition(0)
            .saturationModifier(0.0F)
            .alwaysEdible()
            .build();

    public static final DeferredItem<CursedRelicItem> CURSED_RELIC = REGISTRY.register("cursed_relic",
            () -> new CursedRelicItem(new Item.Properties().food(RELIC_FOOD).rarity(Rarity.UNCOMMON)));

    private SorceryItems() {
    }

    /** Puts the mod's items into the vanilla creative tabs. */
    public static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(CURSED_RELIC);
        }
    }
}
