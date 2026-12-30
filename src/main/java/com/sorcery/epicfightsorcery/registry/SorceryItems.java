package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.world.item.CursedRelicItem;
import com.sorcery.epicfightsorcery.world.item.SorceryBookItem;
import com.sorcery.epicfightsorcery.world.item.VowScrollItem;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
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
     * Opens the book screen on a right click. It does not stack: a second one is
     * of no use. Crafted from a book and a spider eye: data/epicfight_sorcery/recipe/sorcery_book.json.
     */
    public static final DeferredItem<SorceryBookItem> SORCERY_BOOK = REGISTRY.register("sorcery_book",
            () -> new SorceryBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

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

    /** One scroll for each Ancient Vow, {@code scroll_of_<id>}: a vow without one could not be found. */
    public static final Map<AncientVow, DeferredItem<VowScrollItem>> VOW_SCROLLS = scrolls();

    private static Map<AncientVow, DeferredItem<VowScrollItem>> scrolls() {
        Map<AncientVow, DeferredItem<VowScrollItem>> scrolls = new EnumMap<>(AncientVow.class);
        for (AncientVow vow : AncientVow.values()) {
            scrolls.put(vow, REGISTRY.register(VowScrollItem.idOf(vow), () -> new VowScrollItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), vow)));
        }
        return Collections.unmodifiableMap(scrolls);
    }

    /**
     * White, which changes nothing. The game multiplies a spawn egg's picture by its two colours, meant
     * for vanilla's gray egg. Ours have pictures of their own: textures/item/cursed_*_spawn_egg.png.
     */
    private static final int EGG_NOT_TINTED = 0xFFFFFF;

    /**
     * NeoForge's spawn egg class takes the entity type as a supplier, because
     * items are registered before entity types exist.
     */
    public static final DeferredItem<DeferredSpawnEggItem> CURSED_ZOMBIE_SPAWN_EGG = REGISTRY.register(
            "cursed_zombie_spawn_egg",
            () -> new DeferredSpawnEggItem(SorceryEntities.CURSED_ZOMBIE,
                    EGG_NOT_TINTED, EGG_NOT_TINTED, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> CURSED_HUSK_SPAWN_EGG = REGISTRY.register(
            "cursed_husk_spawn_egg",
            () -> new DeferredSpawnEggItem(SorceryEntities.CURSED_HUSK,
                    EGG_NOT_TINTED, EGG_NOT_TINTED, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> CURSED_SKELETON_SPAWN_EGG = REGISTRY.register(
            "cursed_skeleton_spawn_egg",
            () -> new DeferredSpawnEggItem(SorceryEntities.CURSED_SKELETON,
                    EGG_NOT_TINTED, EGG_NOT_TINTED, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> CURSED_SPIDER_SPAWN_EGG = REGISTRY.register(
            "cursed_spider_spawn_egg",
            () -> new DeferredSpawnEggItem(SorceryEntities.CURSED_SPIDER,
                    EGG_NOT_TINTED, EGG_NOT_TINTED, new Item.Properties()));

    private SorceryItems() {
    }

    /** Puts the mod's items into the vanilla creative tabs as well; all of them are in {@link SorceryCreativeTabs}. */
    public static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SORCERY_BOOK);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(CURSED_RELIC);
            VOW_SCROLLS.values().forEach(event::accept);
        }
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(CURSED_ZOMBIE_SPAWN_EGG);
            event.accept(CURSED_HUSK_SPAWN_EGG);
            event.accept(CURSED_SKELETON_SPAWN_EGG);
            event.accept(CURSED_SPIDER_SPAWN_EGG);
        }
    }
}
