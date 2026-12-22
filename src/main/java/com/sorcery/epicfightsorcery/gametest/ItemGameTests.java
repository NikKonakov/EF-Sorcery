package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.registry.SorceryCreativeTabs;
import com.sorcery.epicfightsorcery.registry.SorceryItems;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * GameTests of the mod's items: the creative tab, the Sorcery Book's recipe and its right click.
 * They run inside the real dedicated server of the "server-start" check, like the ones in
 * {@link SorceryGameTests}, which explains how such a test works.
 * <p>
 * They do not prove that a right click shows the book: a server has no screen. That is the
 * author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "itemgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class ItemGameTests {

    private ItemGameTests() {
    }

    /**
     * The mod's tab holds every item the mod registers, and the vanilla tabs still hold them too.
     * <p>
     * A tab is empty until somebody opens the creative inventory, so the test fills each one the
     * way the game does. "The vanilla tabs still hold them" is what keeps an item where a player
     * who knows Minecraft looks first.
     */
    @GameTest(template = "empty")
    public static void theModsTabHoldsEveryItem(GameTestHelper helper) {
        CreativeModeTab modTab = filled(helper, SorceryCreativeTabs.ITEMS.getKey());
        for (DeferredHolder<Item, ? extends Item> item : SorceryItems.REGISTRY.getEntries()) {
            helper.assertTrue(holds(modTab, item.get()), item.getId() + " is not in the mod's creative tab");
        }
        helper.assertTrue(modTab.getIconItem().is(SorceryItems.SORCERY_BOOK.get()), "the tab's icon is not the Sorcery Book");

        helper.assertTrue(holds(filled(helper, CreativeModeTabs.TOOLS_AND_UTILITIES), SorceryItems.SORCERY_BOOK),
            "the Sorcery Book is not in the vanilla tools tab");
        helper.assertTrue(holds(filled(helper, CreativeModeTabs.INGREDIENTS), SorceryItems.CURSED_RELIC),
            "the Cursed Relic is not in the vanilla ingredients tab");
        CreativeModeTab spawnEggs = filled(helper, CreativeModeTabs.SPAWN_EGGS);
        for (ItemLike egg : List.of(SorceryItems.CURSED_ZOMBIE_SPAWN_EGG, SorceryItems.CURSED_HUSK_SPAWN_EGG,
                SorceryItems.CURSED_SKELETON_SPAWN_EGG, SorceryItems.CURSED_SPIDER_SPAWN_EGG)) {
            helper.assertTrue(holds(spawnEggs, egg), egg.asItem() + " is not in the vanilla spawn egg tab");
        }
        helper.succeed();
    }

    /**
     * A book and a spider eye, anywhere in the grid, make one Sorcery Book, and the game knows
     * the advancement that shows the recipe in the recipe book.
     * <p>
     * Both are data files. The game skips a file it cannot read and only logs a line, so without
     * this test a typo would mean that nobody can make the book in survival.
     */
    @GameTest(template = "empty")
    public static void aBookAndASpiderEyeMakeTheSorceryBook(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CraftingInput grid = CraftingInput.of(2, 1, List.of(new ItemStack(Items.SPIDER_EYE), new ItemStack(Items.BOOK)));
        Optional<RecipeHolder<CraftingRecipe>> recipe =
            level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
        helper.assertTrue(recipe.isPresent(), "a book and a spider eye craft nothing");
        ItemStack result = recipe.get().value().assemble(grid, level.registryAccess());
        helper.assertTrue(result.is(SorceryItems.SORCERY_BOOK.get()) && result.getCount() == 1,
            "a book and a spider eye make " + result + " instead of one Sorcery Book");

        ResourceLocation unlock = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "recipes/misc/sorcery_book");
        helper.assertTrue(level.getServer().getAdvancements().get(unlock) != null,
            "the advancement " + unlock + " did not load, so the recipe book never shows the recipe");
        helper.succeed();
    }

    /** On a server a right click with the book counts as used, keeps the book and touches no screen. */
    @GameTest(template = "empty")
    public static void usingTheBookOnAServerKeepsIt(GameTestHelper helper) {
        String name = "sorcery-book-item-test";
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        player.setItemInHand(InteractionHand.MAIN_HAND, SorceryItems.SORCERY_BOOK.toStack());

        InteractionResultHolder<ItemStack> result =
            player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(result.getResult().consumesAction(), "the right click did nothing: " + result.getResult());
        helper.assertTrue(player.getMainHandItem().is(SorceryItems.SORCERY_BOOK.get()), "the book left the hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.succeed();
    }

    /** The tab with this key, filled as for a player without operator rights. */
    private static CreativeModeTab filled(GameTestHelper helper, ResourceKey<CreativeModeTab> key) {
        ServerLevel level = helper.getLevel();
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(key);
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false, level.registryAccess()));
        return tab;
    }

    private static boolean holds(CreativeModeTab tab, ItemLike item) {
        return tab.getDisplayItems().stream().anyMatch(stack -> stack.is(item.asItem()));
    }
}
