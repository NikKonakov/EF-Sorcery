package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * The combat indicator: a red label "IN COMBAT" in the top left corner of the screen and a thin
 * red frame around the whole screen, shown while the server says the player is in a real fight
 * (added after the author's review of milestone M2).
 * <p>
 * It answers a question the two bars cannot: why did cursed energy stop coming back? In a real
 * fight nothing regenerates. Out of combat both are gone, so the screen stays clean.
 * <p>
 * The label is in the top left corner because the top middle belongs to boss bars and the top
 * right to potion effects and toasts. It is drawn at twice the normal size and the frame was
 * added because the first version, a small label, went unnoticed in play. Both are plain on
 * purpose: this is a prototype, and the look is for a later stage.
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
    /** Tunes the size of the label: 2 draws it twice as wide and twice as high as normal text. */
    private static final float LABEL_SCALE = 2.0F;
    /** The label's height at its designed size, in GUI pixels. */
    private static final int DESIGNED_HEIGHT = Math.round((TEXT_HEIGHT + 2 * PADDING) * LABEL_SCALE);
    /** Tunes the thickness of the frame around the screen, in GUI pixels. */
    private static final int FRAME_THICKNESS = 2;

    // Colors are written as 0xAARRGGBB: opacity, red, green, blue. C0 is three quarters opaque.

    /** Tunes the background: dark red, a little see-through. */
    private static final int BACKGROUND_COLOR = 0xC07A1414;
    /** Tunes the one-pixel line under the label. */
    private static final int ACCENT_COLOR = 0xFFFF5A5A;
    /** Tunes the text. */
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    /** Tunes the frame around the screen: bright red, a little see-through. */
    private static final int FRAME_COLOR = 0xB0FF3030;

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

        // The frame: four thin bars along the edges of the screen. It is seen from the corner
        // of the eye, where a label in a corner is not.
        // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        graphics.fill(0, 0, screenWidth, FRAME_THICKNESS, FRAME_COLOR);
        graphics.fill(0, screenHeight - FRAME_THICKNESS, screenWidth, screenHeight, FRAME_COLOR);
        graphics.fill(0, FRAME_THICKNESS, FRAME_THICKNESS, screenHeight - FRAME_THICKNESS, FRAME_COLOR);
        graphics.fill(screenWidth - FRAME_THICKNESS, FRAME_THICKNESS, screenWidth, screenHeight - FRAME_THICKNESS, FRAME_COLOR);

        // A tester can hide the label on the move screen; the frame stays, it has no place to move.
        if (HudPositions.isHidden(HudSpots.COMBAT)) {
            return;
        }
        // The label, drawn larger: everything between pushPose and popPose is moved to the
        // corner and scaled, so the numbers below are in the label's own small units.
        Component label = Component.translatable("hud.epicfight_sorcery.in_combat");
        int width = minecraft.font.width(label) + 2 * PADDING;
        int height = TEXT_HEIGHT + 2 * PADDING;
        // The label is in the top left corner unless the player moved it.
        HudBox box = box(minecraft.font, screenWidth, screenHeight);
        graphics.pose().pushPose();
        graphics.pose().translate((float) box.x(), (float) box.y(), 0.0F);
        float scale = LABEL_SCALE * size(minecraft.font, screenWidth, screenHeight);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.fill(0, 0, width, height, BACKGROUND_COLOR);
        graphics.fill(0, height - 1, width, height, ACCENT_COLOR);
        graphics.drawString(minecraft.font, label, PADDING, PADDING, TEXT_COLOR, true);
        graphics.pose().popPose();
    }

    /**
     * Where the label is and how large, in GUI pixels, whether or not it is shown right now.
     * Its usual place is the top left corner; a place the player chose on the move screen wins
     * ({@link HudPositions}). The frame around the screen does not move.
     */
    public static HudBox box(Font font, int guiWidth, int guiHeight) {
        float size = size(font, guiWidth, guiHeight);
        int width = HudSpots.scaled(designedWidth(font), size);
        int height = HudSpots.scaled(DESIGNED_HEIGHT, size);
        int x = HudPositions.x(HudSpots.COMBAT, FRAME_THICKNESS + MARGIN, guiWidth, width);
        int y = HudPositions.y(HudSpots.COMBAT, FRAME_THICKNESS + MARGIN, guiHeight, height);
        return new HudBox(x, y, width, height);
    }

    /**
     * The size the label is drawn at, 1 = as designed: the size the player gave it on the move
     * screen, lowered only when the label would not fit on the screen.
     */
    public static float size(Font font, int guiWidth, int guiHeight) {
        return HudSpots.fitSize(HudPositions.sizeOr(HudSpots.COMBAT, 1.0F), designedWidth(font), DESIGNED_HEIGHT, guiWidth, guiHeight);
    }

    /** The label's width at its designed size, in GUI pixels. */
    private static int designedWidth(Font font) {
        return Math.round((font.width(Component.translatable("hud.epicfight_sorcery.in_combat")) + 2 * PADDING) * LABEL_SCALE);
    }
}
