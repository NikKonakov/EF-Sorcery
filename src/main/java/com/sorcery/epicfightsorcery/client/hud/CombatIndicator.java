package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * The combat indicator: a red label "In combat" in the top left corner of the screen, shown
 * while the server says the player is in a real fight (added after the author's review of
 * milestone M2).
 * <p>
 * It answers a question the two bars cannot: why did cursed energy stop coming back? In a real
 * fight nothing regenerates. Out of combat the label is gone, so the screen stays clean.
 * <p>
 * It is in the top left corner because the top middle belongs to boss bars and the top right
 * to potion effects and toasts.
 * <p>
 * The client only draws. Whether the player is in a fight is decided by
 * {@link CombatTracker} on the server and arrives in its own small packet.
 */
public final class CombatIndicator {
    private CombatIndicator() {}

    /** Tunes how far the label stands from the left and the top edge of the screen. */
    private static final int MARGIN = 4;
    /** Tunes the free space between the text and the edge of its background. */
    private static final int PADDING = 3;
    /** Minecraft's letters are 8 high. */
    private static final int TEXT_HEIGHT = 8;

    // Colors are written as 0xAARRGGBB: opacity, red, green, blue. C0 is three quarters opaque.

    /** Tunes the background: dark red, a little see-through. */
    private static final int BACKGROUND_COLOR = 0xC07A1414;
    /** Tunes the one-pixel line under the label. */
    private static final int ACCENT_COLOR = 0xFFFF5A5A;
    /** Tunes the text. */
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    /** Called by Minecraft every frame as one layer of the HUD. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        // hideGui is F1. The F3 screen writes over this corner, so the label steps aside for it.
        if (player == null || minecraft.options.hideGui || minecraft.gui.getDebugOverlay().showDebugScreen()) {
            return;
        }
        // Like the bars, the label is part of a Sorcerer's HUD; a Human sees nothing of the mod.
        if (!SorceryPlayers.view(player).isSorcerer() || !CombatTracker.shownInCombat(player)) {
            return;
        }

        Component label = Component.translatable("hud.epicfight_sorcery.in_combat");
        int width = minecraft.font.width(label) + 2 * PADDING;
        int height = TEXT_HEIGHT + 2 * PADDING;
        // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
        graphics.fill(MARGIN, MARGIN, MARGIN + width, MARGIN + height, BACKGROUND_COLOR);
        graphics.fill(MARGIN, MARGIN + height - 1, MARGIN + width, MARGIN + height, ACCENT_COLOR);
        graphics.drawString(minecraft.font, label, MARGIN + PADDING, MARGIN + PADDING, TEXT_COLOR, true);
    }
}
