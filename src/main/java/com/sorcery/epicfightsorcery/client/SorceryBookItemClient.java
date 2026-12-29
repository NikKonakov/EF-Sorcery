package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.book.SorceryBookScreen;
import com.sorcery.epicfightsorcery.world.item.SorceryBookItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The client side of the Sorcery Book item: it tells the item how to open the book screen, and
 * tells the player why the book stays shut in battle mode.
 * <p>
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client, so it may name
 * the screen, which the item itself must not do.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryBookItemClient {

    public SorceryBookItemClient() {
        SorceryBookItem.setScreenOpener(SorceryBookScreen::open);
        // HIGHEST = before GuardUseBlocker, which cancels this event for a Sorcerer who can guard;
        // a cancelled event does not reach later listeners.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SorceryBookItemClient::onInteractionKey);
    }

    /**
     * Epic Fight starts a new player in battle mode, so the first right click with a new book
     * would do nothing visible. This line above the hotbar says which key to press. It only shows
     * text: the click goes on to the guard as before. A book in the other hand says nothing,
     * because that player is fighting with what is in the main hand.
     */
    private static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND || player == null) {
            return;
        }
        if (player.getMainHandItem().getItem() instanceof SorceryBookItem && SorceryBookItem.isInBattleMode(player)) {
            player.displayClientMessage(Component.translatable("message.epicfight_sorcery.book_needs_vanilla_mode",
                    Component.keybind("key.epicfight.switch_mode"), Component.keybind("key.epicfight_sorcery.open_book")), true);
        }
    }
}
