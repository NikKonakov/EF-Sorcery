package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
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
import net.minecraft.world.InteractionResult;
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
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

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
     * The mod's tab holds every item of the mod, and each of them is in a vanilla tab too.
     * <p>
     * The items come from the game's own item list, not from {@link SorceryItems}, from which the
     * tab is filled: an item registered anywhere else is missing from the tab and fails here.
     * <p>
     * A tab is empty until somebody opens the creative inventory, so the test fills each one the
     * way the game does. "The vanilla tabs still hold them" is what keeps an item where a player
     * who knows Minecraft looks first.
     */
    @GameTest(template = "empty")
    public static void theModsTabHoldsEveryItem(GameTestHelper helper) {
        CreativeModeTab modTab = filled(helper, SorceryCreativeTabs.ITEMS.getKey());
        List<CreativeModeTab> vanillaTabs = List.of(filled(helper, CreativeModeTabs.TOOLS_AND_UTILITIES),
            filled(helper, CreativeModeTabs.INGREDIENTS), filled(helper, CreativeModeTabs.SPAWN_EGGS));
        int items = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals(EpicFightSorcery.MOD_ID)) {
                continue;
            }
            items++;
            helper.assertTrue(holds(modTab, item), id + " is not in the mod's creative tab");
            helper.assertTrue(vanillaTabs.stream().anyMatch(tab -> holds(tab, item)),
                id + " is not in the vanilla tools, ingredients or spawn egg tab");
        }
        helper.assertTrue(items > 0, "the game lists no item of this mod");
        helper.assertTrue(modTab.getIconItem().is(SorceryItems.SORCERY_BOOK.get()), "the tab's icon is not the Sorcery Book");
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

    /**
     * The server's own right-click code accepts the book outside battle mode and keeps it, and the
     * book does nothing in battle mode, where the same button guards.
     * <p>
     * {@code gameMode.useItem} is what the server runs when a client says "I right-clicked".
     */
    @GameTest(template = "empty")
    public static void theBookIsUsedOnlyOutsideBattleMode(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-book-item-test");
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        helper.assertTrue(patch != null, "Epic Fight has no data for the stand-in player");
        player.setItemInHand(InteractionHand.MAIN_HAND, SorceryItems.SORCERY_BOOK.toStack());

        patch.toVanillaMode(false);
        InteractionResult outside = rightClick(helper, player);
        helper.assertTrue(outside.consumesAction(), "outside battle mode the right click did nothing: " + outside);
        helper.assertTrue(player.getMainHandItem().is(SorceryItems.SORCERY_BOOK.get()), "the book left the hand");

        patch.toEpicFightMode(false);
        InteractionResult inside = rightClick(helper, player);
        helper.assertTrue(inside == InteractionResult.PASS, "in battle mode the book was used: " + inside);

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.succeed();
    }

    private static InteractionResult rightClick(GameTestHelper helper, ServerPlayer player) {
        return player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    /** A stand-in player with fresh Sorcery data, as in {@link FightRulesGameTests}. */
    private static ServerPlayer testPlayer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        return player;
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
