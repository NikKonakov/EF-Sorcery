package com.sorcery.epicfightsorcery.world.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The Sorcery Book as an item: a right click opens the same book screen as the book key.
 * <p>
 * The item holds nothing. Everything the book shows is in the player's own data, so two players
 * who open the same book each see their own progress, and a lost book loses nothing. The key and
 * the inventory tab keep working without it.
 * <p>
 * It opens only outside Epic Fight's battle mode, where the right mouse button is the guard: a
 * guard must not put a screen in front of a fight. {@code client/GuardUseBlocker} already stops
 * every item use of a Sorcerer who can guard; the check here covers everybody else, for example a
 * Human who guards with a sword and holds the book in the other hand.
 */
public class SorceryBookItem extends Item {

    /**
     * What opens the screen. A screen is client-only code and this class also runs on a dedicated
     * server, so it must not name the screen. The game client puts the real action here when it
     * starts ({@code client/SorceryBookItemClient}); on a server it stays "do nothing".
     */
    private static Runnable screenOpener = () -> { };

    public SorceryBookItem(Properties properties) {
        super(properties);
    }

    /** Called once, by the game client, while the mod is being set up. */
    public static void setScreenOpener(Runnable opener) {
        screenOpener = opener;
    }

    /**
     * Minecraft calls this on the client of the player who clicked, and then on the server. Only
     * the client opens the screen. The server learns that the book was opened from the packet the
     * screen itself sends, the same one as for the key.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack book = player.getItemInHand(hand);
        if (isInBattleMode(player)) {
            // "pass" = this item did nothing with the click.
            return InteractionResultHolder.pass(book);
        }
        if (level.isClientSide()) {
            screenOpener.run();
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(book, level.isClientSide());
    }

    /** True while the player is in Epic Fight's battle mode. Both sides know it: Epic Fight syncs the mode. */
    public static boolean isInBattleMode(Player player) {
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        return patch != null && patch.isEpicFightMode();
    }

    /** The grey line under the item's name. {@code keybind} shows the key the player has set, not a fixed letter. */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents,
            TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("item.epicfight_sorcery.sorcery_book.tooltip",
                Component.keybind("key.epicfight_sorcery.open_book")).withStyle(ChatFormatting.GRAY));
    }
}
