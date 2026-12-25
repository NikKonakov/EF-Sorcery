package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookState;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fist.StyleChoice;
import com.sorcery.epicfightsorcery.fist.StyleChoiceRules.Situation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * What this client knows about your own choice of a style right now, in the form the rules ask for
 * ({@code fist/StyleChoiceRules}). The book only offers with it; the server decides again.
 */
final class ClientStyleChoice {

    static Situation now() {
        LocalPlayer player = Minecraft.getInstance().player;
        BookState book = ClientBookState.get();
        // The config is a server config: a client has it only while it is in a world.
        int price = SorceryConfig.SPEC.isLoaded() ? SorceryConfig.STYLE_CHANGE_RELICS.get() : 1;
        return new Situation(book.isSorcerer(), book.styleStep(), book.style().chosen(), book.fightingStyle(),
                player == null ? 0 : StyleChoice.relics(player), price, player != null && SorceryPlayers.view(player).inCombat());
    }

    private ClientStyleChoice() {
    }
}
