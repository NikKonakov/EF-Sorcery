package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

/**
 * The combat indicator: the {@link CombatIcon} above the crosshair, shown while the server says the
 * player is in a real fight (added after the author's review of milestone M2). One sign is enough
 * (his request of 2026-12-26), so the thin red frame around the whole screen is off until a player
 * switches it on with F7.
 * <p>
 * It answers a question the two bars cannot: why did cursed energy stop coming back? In a real
 * fight nothing regenerates. Out of combat it is gone, so the screen stays clean.
 * <p>
 * The client only draws. Whether the player is in a fight is decided by
 * {@link CombatTracker} on the server and arrives with the synced state.
 * <p>
 * The icon and the frame are two elements of the interface ({@link UiBuilder}): the icon can be
 * moved, sized and hidden, the frame only shown and hidden, because it has no place to move.
 */
public final class CombatIndicator {
    private CombatIndicator() {}

    /** Tunes the thickness of the frame around the screen, in GUI pixels. */
    private static final int FRAME_THICKNESS = 2;
    /** Tunes the frame around the screen: bright red, a little see-through. Written 0xAARRGGBB, opacity first. */
    private static final int FRAME_COLOR = 0xB0FF3030;

    static void register() {
        CombatIcon.register();
        UiBuilder.element("combat_frame")
            .name("ui.epicfight_sorcery.combat_frame")
            .wholeScreen(HudSpots.COMBAT_ICON)
            .hiddenAtFirst()
            .shownWhen(CombatIndicator::isFighting)
            .stepsAsideForF3()
            .draw(CombatIndicator::drawFrame)
            .register();
    }

    /** Like the bars, icon and frame are part of a Sorcerer's HUD. */
    static boolean isFighting() {
        LocalPlayer player = Minecraft.getInstance().player;
        SorceryView view = SorceryPlayers.view(player);
        return view.isSorcerer() && view.inCombat();
    }

    /**
     * Four thin bars along the edges of the screen. They are seen from the corner of the eye,
     * wherever the player is looking.
     */
    private static void drawFrame(GuiGraphics graphics, UiSize screen) {
        int width = screen.width();
        int height = screen.height();
        // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
        graphics.fill(0, 0, width, FRAME_THICKNESS, FRAME_COLOR);
        graphics.fill(0, height - FRAME_THICKNESS, width, height, FRAME_COLOR);
        graphics.fill(0, FRAME_THICKNESS, FRAME_THICKNESS, height - FRAME_THICKNESS, FRAME_COLOR);
        graphics.fill(width - FRAME_THICKNESS, FRAME_THICKNESS, width, height - FRAME_THICKNESS, FRAME_COLOR);
    }
}
