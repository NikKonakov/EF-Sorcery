package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.book.SorceryBookScreen;
import com.sorcery.epicfightsorcery.item.SorceryBookItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/**
 * Tells the Sorcery Book item how to open the book screen.
 * <p>
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client, so it may name
 * the screen, which the item itself must not do.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryBookItemClient {

    public SorceryBookItemClient() {
        SorceryBookItem.setScreenOpener(SorceryBookScreen::open);
    }
}
