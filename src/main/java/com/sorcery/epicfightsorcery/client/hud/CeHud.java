package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiElement;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The energy display left of the hotbar: the cursed energy a Sorcerer holds, and the Focus, the
 * part already charged for the next hit (design doc section 11, roadmap step 2.5). Holding the
 * Charge key moves cursed energy into the Focus, and a hit spends it. A Human has no display.
 * <p>
 * It is one element of the interface with several looks, and the player switches them on the F7
 * screen. This class declares them and draws the plain one: two bars, the energy with its number
 * "CE 57/100", made of rectangles and the game's own letters. No look writes the Focus as a number:
 * its fill shows it, and the exact percent is in the test panel on F7. The gates are in {@link GateLooks},
 * the round looks in {@link RoundLooks}.
 * <p>
 * The client only draws. What a look shows comes from {@link EnergyStatus}.
 */
public final class CeHud {
    private CeHud() {}

    // Colors are written as 0xAARRGGBB: opacity, red, green, blue. FF is fully opaque.

    /** Tunes the one-pixel frame around each bar. */
    private static final int FRAME_COLOR = 0xFF000000;
    /** Tunes the empty part of a bar. */
    private static final int EMPTY_COLOR = 0xFF1E1E2A;
    /** Tunes the cursed energy bar: violet, so it cannot be mixed up with the Focus. */
    private static final int CE_COLOR = UiTheme.CURSED_ENERGY;
    /** Tunes the reserve mark on the cursed energy bar's frame. */
    private static final int RESERVE_MARK_COLOR = 0xFFE0D4FF;
    /** Tunes the Focus bar while it is charging. */
    private static final int FOCUS_COLOR = UiTheme.FOCUS;
    /** Tunes the Focus bar when it is completely full, so "ready" stands out. */
    private static final int FOCUS_FULL_COLOR = UiTheme.FOCUS_FULL;
    /** Tunes the marks of the Focus bar where it is empty: the black of the frame cannot be seen there. */
    private static final int EMPTY_MARK_COLOR = 0xFF56516B;
    /** Tunes how long the metal corners of the plain bars are at each step; at the first there are none. */
    private static final int[] CORNER_LENGTH = {0, 3, 5, 7};
    /** Tunes the labels: white, drawn with the font's usual dark shadow. */
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    /** The display itself, once it is declared. */
    private static UiElement display;

    /**
     * Puts the display into the interface. {@link UiBuilder} makes it movable; its usual place is
     * left of the hotbar ({@link CeHudLayout}). "Above the hotbar layer" means: drawn right after
     * the hotbar, so it is part of the same picture and other mods can place theirs around it.
     * <p>
     * The looks stand here in the order the arrows go through them. A new one is one more line;
     * it reads what it shows from {@link EnergyStatus}. Each is wrapped in {@link FocusSignsMark#over},
     * which draws the one sign of the Focus that is the same in every look.
     */
    static void register() {
        display = UiBuilder.element("bars")
            .name("ui.epicfight_sorcery.bars")
            .look("gate_round", "ui.epicfight_sorcery.bars.look.gate_round",
                screen -> GateLooks.sizeFor(room(screen), GateLooks.ROUND_SMALLEST, GateLooks.ROUND_WIDTH, GateLooks.ROUND_HEIGHT),
                FocusSignsMark.over(GateLooks::drawRound))
            .look("eye", "ui.epicfight_sorcery.bars.look.eye",
                screen -> GateLooks.sizeFor(room(screen), EyeLook.WIDTH, EyeLook.WIDTH, EyeLook.HEIGHT), FocusSignsMark.over(EyeLook::draw))
            .look("gate_wide", "ui.epicfight_sorcery.bars.look.gate_wide",
                screen -> GateLooks.sizeFor(room(screen), GateLooks.WIDE_SMALLEST, GateLooks.WIDE_LARGEST, GateLooks.GATE_HEIGHT), FocusSignsMark.over(GateLooks::drawWide))
            .look("gate_low", "ui.epicfight_sorcery.bars.look.gate_low",
                screen -> GateLooks.lowSizeFor(room(screen)), FocusSignsMark.over(GateLooks::drawLow))
            .look("ring_fire", "ui.epicfight_sorcery.bars.look.ring_fire", screen -> RoundLooks.RING, FocusSignsMark.over(RoundLooks::drawFire))
            .look("ring_fire_number", "ui.epicfight_sorcery.bars.look.ring_fire_number",
                screen -> RoundLooks.RING, FocusSignsMark.over(RoundLooks::drawFireWithNumber))
            .look("ring_fist", "ui.epicfight_sorcery.bars.look.ring_fist", screen -> RoundLooks.RING, FocusSignsMark.over(RoundLooks::drawFist))
            // The only one that stands somewhere else: round the crosshair.
            .look("arcs", "ui.epicfight_sorcery.bars.look.arcs", screen -> RoundLooks.ARCS, UiPlace.middle(0.5F), FocusSignsMark.over(RoundLooks::drawArcs))
            .look("plain", "ui.epicfight_sorcery.bars.look.plain", CeHud::plainSize, FocusSignsMark.over(CeHud::drawPlain))
            // Every look keeps its right and bottom edges next to the hotbar, whatever its size.
            .place((screen, element) -> CeHudLayout.place(screen, element, offhandSlotOnLeft()))
            .shownWhen(CeHud::isShown)
            .above(VanillaGuiLayers.HOTBAR)
            .register();
    }

    private static boolean isShown() {
        LocalPlayer player = Minecraft.getInstance().player;
        // A spectator has no hotbar to stand next to.
        return !player.isSpectator() && SorceryPlayers.view(player).isSorcerer();
    }

    /**
     * How wide a look can be on this screen: up to the hotbar or the offhand slot, or the whole
     * screen once the player has moved the display away from there.
     */
    private static int room(UiSize screen) {
        return display.isMoved() ? screen.width() : CeHudLayout.room(screen.width(), offhandSlotOnLeft());
    }

    /** The width is 0, which means "not drawn", on a screen too narrow for the bars. */
    private static UiSize plainSize(UiSize screen) {
        int width = display.isMoved() ? CeHudLayout.MAX_WIDTH : CeHudLayout.width(screen.width(), offhandSlotOnLeft());
        return new UiSize(width, 2 * CeHudLayout.BAR_HEIGHT);
    }

    /**
     * Vanilla draws the offhand slot on the side opposite the main hand, and only while
     * something is in the offhand. It is on the left only for a right-handed player.
     */
    private static boolean offhandSlotOnLeft() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getMainArm() == HumanoidArm.RIGHT && !player.getOffhandItem().isEmpty();
    }

    /** Draws the two plain bars from their own top left corner. */
    private static void drawPlain(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        Font font = Minecraft.getInstance().font;
        int width = size.width();
        int x = 0;
        int innerWidth = width - 2;

        // ---- The cursed energy bar ----
        int ceY = 0;
        int ceFilled = Math.round(status.flow().level() * innerWidth);
        drawBar(graphics, x, ceY, width, ceFilled, CE_COLOR);
        graphics.drawManaged(() -> {
            int inner = CeHudLayout.BAR_HEIGHT - 2;
            graphics.fill(x + 1, ceY + 1, x + 1 + ceFilled, ceY + 1 + inner, EnergyFire.veil(status.flow(), status.calm()));
            EnergyFire.bar(graphics::fill, x + 1, ceY + 1, innerWidth, inner, row -> CE_COLOR, EMPTY_COLOR, status.flow(), status.calm());
            EnergyFire.halo(graphics::fill, x + 1, ceY + 1, innerWidth, inner, status.flow(), status.calm());
        });

        // The reserve mark: one light pixel in the top and one in the bottom of the frame, so
        // neither the fill nor the label hides it.
        int reserveColumn = CeHudLayout.reserveMarkColumn(status.reserve(), status.capacity(), innerWidth);
        if (reserveColumn > 0) {
            int markX = x + 1 + reserveColumn;
            graphics.fill(markX, ceY, markX + 1, ceY + 1, RESERVE_MARK_COLOR);
            graphics.fill(markX, ceY + CeHudLayout.BAR_HEIGHT - 1, markX + 1, ceY + CeHudLayout.BAR_HEIGHT, RESERVE_MARK_COLOR);
        }

        // Translatable, so a language file can rename the labels. The texts are in lang/en_us.json.
        Component ceLabel = Component.translatable("hud.epicfight_sorcery.cursed_energy",
            CeHudLayout.wholeNumber(status.energy()), CeHudLayout.wholeNumber(status.capacity()));
        drawLabel(graphics, font, ceLabel, x, ceY, width);

        // ---- The Focus bar ----
        int focusY = ceY + CeHudLayout.BAR_HEIGHT;
        int focusFilled = CeHudLayout.filledPixels(status.focus(), innerWidth);
        drawBar(graphics, x, focusY, width, focusFilled, focusFilled == innerWidth ? FOCUS_FULL_COLOR : FOCUS_COLOR);
        // One part for each second impact a full Focus holds at the player's step of the style
        // ladder: the marks show how much one punch takes. A weapon takes everything, so there are
        // none with one in hand. Drawn over the fill.
        for (int markColumn : CeHudLayout.focusPartMarks(status.blows().parts(), innerWidth)) {
            int markX = x + 1 + markColumn;
            graphics.fill(markX, focusY + 1, markX + 1, focusY + CeHudLayout.BAR_HEIGHT - 1,
                markColumn < focusFilled ? FRAME_COLOR : EMPTY_MARK_COLOR);
        }
        FocusBlows.Share missing = status.missing();
        if (missing != null) {
            int from = x + 1 + focusFilled;
            int to = x + 1 + Math.round(missing.to() * innerWidth);
            graphics.fill(from, focusY + 1, to, focusY + CeHudLayout.BAR_HEIGHT - 1, GateArt.PAPER);
            graphics.fill(from, focusY + 2, to, focusY + CeHudLayout.BAR_HEIGHT - 2, GateArt.GREY);
        }
        if (status.isArmed()) {
            graphics.drawManaged(() -> armedEdge(graphics::fill, x, focusY, width, CeHudLayout.BAR_HEIGHT));
        }

        // ---- The steps: metal corners, above for the cursed energy and below for the style ----
        graphics.drawManaged(() -> {
            corners(graphics::fill, width, -1, 1, status.growth().energy(), status.calm());
            corners(graphics::fill, width, size.height(), -1, status.growth().style(), status.calm());
        });
    }

    /**
     * A metal corner at each end of one long edge of the bars, just outside their frame.
     *
     * @param row     the row outside that edge
     * @param inwards 1 when the bars are below that row, -1 when they are above it
     */
    static void corners(Canvas canvas, int width, int row, int inwards, Growth.Rung rung, boolean calm) {
        int step = rung.shown(calm);
        int length = CORNER_LENGTH[step];
        if (length == 0) {
            return;
        }
        int light = GateBars.mix(GateFrame.METAL[step][0], GateArt.WHITE, rung.light(calm));
        int middle = GateBars.mix(GateFrame.METAL[step][1], GateArt.WHITE, rung.light(calm));
        for (int along = -1; along < length; along++) {
            int color = along < length / 2 ? light : middle;
            canvas.fill(along, row, along + 1, row + 1, color);
            canvas.fill(width - 1 - along, row, width - along, row + 1, color);
            if (along >= 0) {
                int down = row + inwards * (along + 1);
                canvas.fill(-1, down, 0, down + 1, color);
                canvas.fill(width, down, width + 1, down + 1, color);
            }
        }
    }

    /** The Focus bar of an activated Focus: a bright frame, and an arrow head at each end that shows into the bar. */
    static void armedEdge(Canvas canvas, int x, int y, int width, int height) {
        canvas.fill(x, y, x + width, y + 1, GateArt.ICE);
        canvas.fill(x, y + height - 1, x + width, y + height, GateArt.ICE);
        for (int row = 0; row < height; row++) {
            int length = 1 + Math.min(row, height - 1 - row);
            canvas.fill(x, y + row, x + length, y + row + 1, GateArt.ICE);
            canvas.fill(x + width - length, y + row, x + width, y + row + 1, GateArt.ICE);
        }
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
