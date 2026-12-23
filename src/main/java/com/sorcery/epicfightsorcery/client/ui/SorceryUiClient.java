package com.sorcery.epicfightsorcery.client.ui;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entry point of the interface: it makes a layer of the HUD for every element that
 * {@link UiBuilder} registered, and opens the arranging screen and the screen that frees the
 * mouse on their keys.
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryUiClient {

    public SorceryUiClient(IEventBus modEventBus) {
        // Mod bus: one-time registration.
        modEventBus.addListener(SorceryUiClient::registerKeys);
        modEventBus.addListener(SorceryUiClient::registerGuiLayers);
        // Game bus: things that happen while playing.
        NeoForge.EVENT_BUS.addListener(SorceryUiClient::onClientTick);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(UiKeys.ARRANGE);
        // A player of the released mod has no window with buttons: no key that does nothing in their list.
        if (!FMLEnvironment.production) {
            event.register(UiKeys.WINDOWS);
        }
    }

    /** NeoForge fires this after the constructors of all the mod's entry points ran, so every element is there. */
    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        for (UiElement element : UiElements.all()) {
            ResourceLocation layer = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, element.id());
            if (element.above() == null) {
                event.registerAboveAll(layer, element::renderLayer);
            } else {
                event.registerAbove(element.above(), layer, element::renderLayer);
            }
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        // consumeClick() is true once for every press since the last tick.
        while (UiKeys.ARRANGE.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null) {
                minecraft.setScreen(new ArrangeScreen());
            }
        }
        // A key that is not registered still counts its presses, so the released mod must not look at it.
        while (!FMLEnvironment.production && UiKeys.WINDOWS.consumeClick()) {
            if (minecraft.screen != null || minecraft.player == null) {
                continue;
            }
            if (WindowsScreen.windows().isEmpty()) {
                // The line above the hotbar: a key that seems to do nothing is worse than none.
                minecraft.player.displayClientMessage(Component.translatable("ui.epicfight_sorcery.windows.none"), true);
            } else {
                minecraft.setScreen(new WindowsScreen());
            }
        }
    }
}
