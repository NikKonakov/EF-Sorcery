package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * Client-only entry point for the mod's HUD: it puts the bars and the combat indicator into the
 * interface ({@code client/ui/UiBuilder}). {@code dist = Dist.CLIENT} makes NeoForge load this
 * class only on a game client, so a dedicated server never sees the drawing code.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryHudClient {

    public SorceryHudClient(IEventBus modEventBus) {
        CeHud.register();
        CombatIndicator.register();
        FlashMovesSign.register();
        SkillRestsSign.register();
        // No parts of the interface that can be moved: they belong to the crosshair.
        modEventBus.addListener(ZoneArrows::registerLayer);
        modEventBus.addListener(FocusCueSign::registerLayer);
        modEventBus.addListener(JumpChargeSign::registerLayer);
    }
}
