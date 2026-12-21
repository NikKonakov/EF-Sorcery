package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The mod's part of the HUD: two labelled bars left of the hotbar (design doc section 11,
 * roadmap step 2.5, reworked after the author's review of milestone M2).
 * <p>
 * The upper bar is the cursed energy a Sorcerer holds, "CE 57/100". The lower bar is the Buffer,
 * the part already charged for the next hit, "Buffer 85%". Holding the Charge key moves cursed
 * energy from the upper bar into the lower one, and a hit empties the lower one. A small light
 * mark on the upper bar shows the reserve the pool creeps back to out of combat.
 * <p>
 * Both are drawn with plain rectangles and the game's own font, so the mod ships no texture for
 * them. A Human has neither bar.
 * <p>
 * The client only draws. The two amounts arrive in the player data's packet
 * ({@code SorceryPlayers.view}). The capacity and the reserve are server config values, which
 * NeoForge sends to every client that joins.
 */
public final class CeHud {
    private CeHud() {}

    // Colors are written as 0xAARRGGBB: opacity, red, green, blue. FF is fully opaque.

    /** Tunes the one-pixel frame around each bar. */
    private static final int FRAME_COLOR = 0xFF000000;
    /** Tunes the empty part of a bar. */
    private static final int EMPTY_COLOR = 0xFF1E1E2A;
    /** Tunes the cursed energy bar: violet, so it cannot be mixed up with the Buffer. */
    private static final int CE_COLOR = 0xFF7A4DE0;
    /** Tunes the reserve mark on the cursed energy bar's frame. */
    private static final int RESERVE_MARK_COLOR = 0xFFE0D4FF;
    /** Tunes the Buffer bar while it is charging. */
    private static final int BUFFER_COLOR = 0xFF2F7BEA;
    /** Tunes the Buffer bar when it is completely full, so "ready" stands out. */
    private static final int BUFFER_FULL_COLOR = 0xFF21B6E8;
    /** Tunes the labels: white, drawn with the font's usual dark shadow. */
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    /** Called by Minecraft every frame as one layer of the HUD. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        // hideGui is F1. A spectator has no hotbar to stand next to.
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        SorceryView view = SorceryPlayers.view(player);
        if (!view.isSorcerer()) {
            return;
        }

        // Vanilla draws the offhand slot on the side opposite the main hand, and only while
        // something is in the offhand. It is on the left only for a right-handed player.
        boolean offhandSlotOnLeft = player.getMainArm() == HumanoidArm.RIGHT && !player.getOffhandItem().isEmpty();
        int width = CeHudLayout.width(graphics.guiWidth(), offhandSlotOnLeft);
        if (width <= 0) {
            // A screen too narrow for the bars.
            return;
        }
        // The two bars are one block. It stands left of the hotbar unless the player moved it.
        HudBox box = box(graphics.guiWidth(), graphics.guiHeight(), offhandSlotOnLeft);
        int x = box.x();
        int innerWidth = width - 2;

        // A server config has no values for a moment while a world is joined. Then the cursed
        // energy bar is drawn empty and without a mark; the number is still shown.
        boolean configReady = SorceryConfig.SPEC.isLoaded();
        float capacity = configReady ? SorceryConfig.CE_CAPACITY.get().floatValue() : 0.0F;
        float reserve = configReady ? SorceryConfig.CE_RESERVE.get().floatValue() : 0.0F;

        // ---- The cursed energy bar ----
        int ceY = box.y();
        int ceFilled = CeHudLayout.filledPixels(CeHudLayout.fraction(view.cursedEnergy(), capacity), innerWidth);
        drawBar(graphics, x, ceY, width, ceFilled, CE_COLOR);

        // The reserve mark: one light pixel in the top and one in the bottom of the frame, so
        // neither the fill nor the label hides it.
        int markColumn = CeHudLayout.reserveMarkColumn(reserve, capacity, innerWidth);
        if (markColumn > 0) {
            int markX = x + 1 + markColumn;
            graphics.fill(markX, ceY, markX + 1, ceY + 1, RESERVE_MARK_COLOR);
            graphics.fill(markX, ceY + CeHudLayout.BAR_HEIGHT - 1, markX + 1, ceY + CeHudLayout.BAR_HEIGHT, RESERVE_MARK_COLOR);
        }

        // Translatable, so a language file can rename the labels. The texts are in lang/en_us.json.
        Component ceLabel = Component.translatable("hud.epicfight_sorcery.cursed_energy",
            CeHudLayout.wholeNumber(view.cursedEnergy()), CeHudLayout.wholeNumber(capacity));
        drawLabel(graphics, minecraft.font, ceLabel, x, ceY, width);

        // ---- The Buffer bar ----
        int bufferY = box.y() + CeHudLayout.BAR_HEIGHT;
        int bufferFilled = CeHudLayout.filledPixels(view.buffer(), innerWidth);
        drawBar(graphics, x, bufferY, width, bufferFilled, bufferFilled == innerWidth ? BUFFER_FULL_COLOR : BUFFER_COLOR);

        Component bufferLabel = Component.translatable("hud.epicfight_sorcery.buffer", CeHudLayout.percent(view.buffer()));
        drawLabel(graphics, minecraft.font, bufferLabel, x, bufferY, width);
    }

    /**
     * Where the block of the two bars is and how large, or a box of no width on a screen too
     * narrow for them. Its usual place is left of the hotbar ({@link CeHudLayout}); a place the
     * player chose on the move screen wins ({@link HudPositions}).
     */
    public static HudBox box(int guiWidth, int guiHeight, boolean offhandSlotOnLeft) {
        int width = Math.max(0, CeHudLayout.width(guiWidth, offhandSlotOnLeft));
        int height = 2 * CeHudLayout.BAR_HEIGHT;
        int x = HudPositions.x(HudSpots.BARS, CeHudLayout.x(guiWidth, offhandSlotOnLeft), guiWidth, width);
        int y = HudPositions.y(HudSpots.BARS, CeHudLayout.cursedEnergyY(guiHeight), guiHeight, height);
        return new HudBox(x, y, width, height);
    }

    /** One bar: a black frame, a dark inside, and the fill growing from the left. */
    private static void drawBar(GuiGraphics graphics, int x, int y, int width, int filled, int fillColor) {
        // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
        graphics.fill(x, y, x + width, y + CeHudLayout.BAR_HEIGHT, FRAME_COLOR);
        int innerLeft = x + 1;
        int innerTop = y + 1;
        int innerBottom = y + CeHudLayout.BAR_HEIGHT - 1;
        graphics.fill(innerLeft, innerTop, x + width - 1, innerBottom, EMPTY_COLOR);
        if (filled > 0) {
            graphics.fill(innerLeft, innerTop, innerLeft + filled, innerBottom, fillColor);
        }
    }

    /** A label centered in a bar. On a bar too narrow for it the label is left out. */
    private static void drawLabel(GuiGraphics graphics, Font font, Component label, int x, int y, int width) {
        int textWidth = font.width(label);
        if (CeHudLayout.textFits(textWidth, width)) {
            // The last argument draws the usual dark shadow, which keeps white readable on the fill.
            graphics.drawString(font, label, CeHudLayout.textX(x, width, textWidth), CeHudLayout.textY(y), TEXT_COLOR, true);
        }
    }
}
