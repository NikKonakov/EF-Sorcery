package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entry point for the book.
 * <p>
 * {@code dist = Dist.CLIENT} tells NeoForge to build this class only on a
 * game client, after the main {@link EpicFightSorcery} class. A dedicated
 * server never loads it, so everything it names may use client-only classes
 * such as screens and key mappings.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryBookClient {

    public SorceryBookClient(IEventBus modEventBus) {
        // Mod bus: one-time registration.
        modEventBus.addListener(SorceryBookClient::registerKeys);
        modEventBus.addListener(SorceryBookClient::registerGuiLayers);

        // Game bus: things that happen while playing.
        NeoForge.EVENT_BUS.addListener(SorceryBookClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(SorceryBookClient::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(InventoryBookButton::onScreenInit);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(BookKeys.OPEN_BOOK);
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        // "Above all" draws the icon over the rest of the HUD.
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "book_new_icon"),
                BookHudIcon::render);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        // consumeClick() is true once for every press since the last tick.
        while (BookKeys.OPEN_BOOK.consumeClick()) {
            if (minecraft.screen == null) {
                SorceryBookScreen.open();
            }
        }
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        // Forget the last world's book, so the next world never shows it.
        ClientBookState.reset();
    }
}
