package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.client.Minecraft;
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
 * <p>
 * The label and the frame are two elements of the interface ({@link UiBuilder}): the label can be
 * moved, sized and hidden, the frame only hidden, because it has no place to move.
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

    static void register() {
        UiBuilder.element("combat")
            .name("ui.epicfight_sorcery.combat")
            .about("ui.epicfight_sorcery.combat.about")
            .size(CombatIndicator::labelSize)
            .place(UiPlace.topLeft(FRAME_THICKNESS + MARGIN, FRAME_THICKNESS + MARGIN))
            .shownWhen(CombatIndicator::isShown)
            // The F3 screen writes over the top left corner.
            .stepsAsideForF3()
            .draw(CombatIndicator::drawLabel)
            .register();
        UiBuilder.element("combat_frame")
            .name("ui.epicfight_sorcery.combat_frame")
            .about("ui.epicfight_sorcery.combat_frame.about")
            .wholeScreen()
            .shownWhen(CombatIndicator::isShown)
            .stepsAsideForF3()
            .draw(CombatIndicator::drawFrame)
            .register();
    }

    private static boolean isShown() {
        LocalPlayer player = Minecraft.getInstance().player;
        // Like the bars, both are part of a Sorcerer's HUD.
        return SorceryPlayers.view(player).isSorcerer() && CombatTracker.shownInCombat(player);
    }

    /**
     * Four thin bars along the edges of the screen. They are seen from the corner of the eye,
     * where a label in a corner is not.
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

    /** The label at its designed size, twice as large as normal text. */
    private static UiSize labelSize(UiSize screen) {
        return new UiSize(Math.round(textWidth() * LABEL_SCALE), Math.round((TEXT_HEIGHT + 2 * PADDING) * LABEL_SCALE));
    }

    private static int textWidth() {
        return Minecraft.getInstance().font.width(Component.translatable("hud.epicfight_sorcery.in_combat")) + 2 * PADDING;
    }

    private static void drawLabel(GuiGraphics graphics, UiSize size) {
        int width = textWidth();
        int height = TEXT_HEIGHT + 2 * PADDING;
        graphics.pose().pushPose();
        // The numbers below are in the label's own small units.
        graphics.pose().scale(LABEL_SCALE, LABEL_SCALE, 1.0F);
        graphics.fill(0, 0, width, height, BACKGROUND_COLOR);
        graphics.fill(0, height - 1, width, height, ACCENT_COLOR);
        graphics.drawString(Minecraft.getInstance().font, Component.translatable("hud.epicfight_sorcery.in_combat"),
            PADDING, PADDING, TEXT_COLOR, true);
        graphics.pose().popPose();
    }
}
