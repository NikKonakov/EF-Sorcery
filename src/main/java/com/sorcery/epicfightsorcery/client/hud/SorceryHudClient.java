package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Client-only entry point for the mod's HUD. {@code dist = Dist.CLIENT} makes NeoForge load this
 * class only on a game client, so a dedicated server never sees the drawing code.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryHudClient {

    public SorceryHudClient(IEventBus modEventBus) {
        modEventBus.addListener(SorceryHudClient::registerGuiLayers);
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        // The HUD is a stack of layers. "Above the hotbar layer" means: drawn right after the
        // hotbar, so the bars are part of the same picture and other mods can place theirs around them.
        event.registerAbove(
            VanillaGuiLayers.HOTBAR,
            ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "ce_hud"),
            CeHud::render);
        // The combat indicator is in a corner of its own, so it is simply drawn on top of everything.
        event.registerAboveAll(
            ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "combat_indicator"),
            CombatIndicator::render);
    }
}
