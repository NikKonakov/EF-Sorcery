package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The energy display as a dark gate, in three shapes the player can choose from: with a round
 * window, wide, and low (the author's pick of Dec 23 from drawings).
 * <p>
 * How to read all three: the purple bar is cursed energy, with a paper charm at the reserve.
 * The blue bar or ring is the Focus. Hatched is not enough for a blow yet, blue is enough, and
 * the ice-colored piece is what the next blow takes. The golden line marks what the strongest
 * blow takes, and the number beside the spark is its damage. The eye is closed on an empty
 * Focus and wide open when a blow is ready. The red seals on the left post are the step ({@link StepSign}).
 * <p>
 * Where the screen has too little room for a shape, the low gate stands in for it, and where even
 * that is too wide, a narrow form of it with the two numbers ({@link #sizeFor}).
 */
final class GateLooks {
    private GateLooks() {}

    /** The frames' horns stick out this far to the left and right, and the roofs this far above the beam. */
    private static final int SIDE = 2;
    private static final int ROOF = 9;
    /** The top of the seals on the left post. On the two high gates they cover the knotted cord of the picture. */
    private static final int SEALS_TOP = ROOF + 6;
    private static final int LOW_SEALS_TOP = ROOF + 9;
    /** The posts of the high gates have room for wider seals. */
    private static final int WIDE_SEAL = 4;

    /** The wide gate, horns included. Its bars get longer up to the second number. */
    static final int WIDE_SMALLEST = 118;
    static final int WIDE_LARGEST = 124;
    static final int ROUND_WIDTH = 106;
    static final int GATE_HEIGHT = 43;
    /** The low gate, horns included. Narrower than the second number it has only the two numbers. */
    static final int LOW_LARGEST = 98;
    static final int LOW_SMALLEST = 62;
    static final int LOW_HEIGHT = 39;

    /** The least free space between two numbers in the low gate's line. */
    private static final int NUMBER_GAP = 2;

    /** The width of the plate under the wide gate's arch, for the damage. */
    private static final int PLATE = 23;

    /** The left edge of the piece of the wide gate that is repeated to make its bars longer. */
    private static final int WIDE_SEAM = 20;

    /**
     * The size of a gate on a screen with this much room beside the hotbar.
     *
     * @param smallest the narrowest the shape can be
     * @param largest  the widest it gets
     */
    static UiSize sizeFor(int room, int smallest, int largest) {
        if (room >= smallest) {
            return new UiSize(Math.min(largest, room), GATE_HEIGHT);
        }
        return lowSizeFor(room);
    }

    /** The size of the low gate; its width is 0, "draw nothing", where not even the two numbers fit. */
    static UiSize lowSizeFor(int room) {
        return new UiSize(room < CeHudLayout.MIN_WIDTH + 2 * SIDE ? 0 : Math.min(LOW_LARGEST, room), LOW_HEIGHT);
    }

    // =====================================================================
    // The gate with the round window: energy is a bar, the Focus a ring round the eye
    // =====================================================================

    static void drawRound(GuiGraphics graphics, UiSize size) {
        if (size.height() == LOW_HEIGHT) {
            drawLow(graphics, size);
            return;
        }
        EnergyStatus status = EnergyStatus.now();
        GateArt.ROUND.draw(graphics, 0, 0);
        graphics.drawManaged(() -> seals(graphics::fill, size, status));
        int left = SIDE + 6;
        int width = 56;
        int right = left + width;
        energyBar(graphics, left, ROOF + 5, width, 7, status);
        flames(graphics, left, width, status);
        charm(graphics, left, ROOF + 5, width, status);

        Font font = Minecraft.getInstance().font;
        energyNumber(graphics, font, right, ROOF + 14, status);
        focusNumber(graphics, font, right, ROOF + 23, status);
        blow(graphics, font, left - 1, ROOF + 22, status);

        int windowLeft = size.width() - SIDE - FocusRing.SIZE;
        int windowTop = ROOF - 4;
        if (status.isFull()) {
            GateArt.ROUND_WINDOW_LIT.draw(graphics, windowLeft - 2, 0);
        }
        graphics.drawManaged(() -> FocusRing.draw(graphics::fill, windowLeft, windowTop, status));
        eye(graphics, windowLeft + 10, windowTop + 15, status);
    }

    // =====================================================================
    // The wide gate: two bars and the numbers beside them, the eye in an arch
    // =====================================================================

    static void drawWide(GuiGraphics graphics, UiSize size) {
        if (size.height() == LOW_HEIGHT) {
            drawLow(graphics, size);
            return;
        }
        EnergyStatus status = EnergyStatus.now();
        int longer = size.width() - WIDE_SMALLEST;
        GateArt art = GateArt.WIDE;
        art.piece(graphics, 0, 0, 0, 0, WIDE_SEAM, art.height());
        for (int column = 0; column < longer; column++) {
            art.piece(graphics, WIDE_SEAM + column, 0, WIDE_SEAM, 0, 1, art.height());
        }
        art.piece(graphics, WIDE_SEAM + longer, 0, WIDE_SEAM, 0, art.width() - WIDE_SEAM, art.height());
        int archLeft = size.width() - SIDE - 27;
        if (status.isFull()) {
            GateArt.WIDE_ARCH_LIT.draw(graphics, archLeft - 2, 0);
        }
        graphics.drawManaged(() -> seals(graphics::fill, size, status));
        int left = SIDE + 6;
        int width = 42 + longer;
        int numbersRight = archLeft - 2;
        energyBar(graphics, left, ROOF + 5, width, 9, status);
        focusBar(graphics, GateArt.FOCUS_HIGH, left, ROOF + 17, width, status);
        flames(graphics, left, width, status);
        charm(graphics, left, ROOF + 5, width, status);

        Font font = Minecraft.getInstance().font;
        energyNumber(graphics, font, numbersRight, ROOF + 6, status);
        focusNumber(graphics, font, numbersRight, ROOF + 19, status);
        eye(graphics, archLeft + 5, ROOF + 8, status);
        // In the middle of the plate under the arch. The spark's picture has a dark edge one pixel wide on its left.
        blow(graphics, font, archLeft + 1 + (PLATE - blowWidth(font, status) + 1) / 2, ROOF + 21, status);
    }

    // =====================================================================
    // The low gate: the numbers in one line over two long bars, a small eye in the keystone
    // =====================================================================

    static void drawLow(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        int inside = size.width() - 2 * GateArt.LOW_LEFT.width();
        GateArt middle = GateArt.LOW_MIDDLE;
        for (int done = 0; done < inside; done += middle.width()) {
            middle.piece(graphics, GateArt.LOW_LEFT.width() + done, ROOF - 3, 0, 0,
                Math.min(middle.width(), inside - done), middle.height());
        }
        GateArt.LOW_LEFT.draw(graphics, 0, ROOF - 3);
        GateArt.LOW_RIGHT.draw(graphics, size.width() - GateArt.LOW_RIGHT.width(), ROOF - 3);

        graphics.drawManaged(() -> seals(graphics::fill, size, status));

        int left = SIDE + 4;
        int width = size.width() - 2 * SIDE - 9;
        Font font = Minecraft.getInstance().font;
        if (size.width() < LOW_SMALLEST) {
            twoNumbers(graphics, font, left, width, status);
        } else {
            energyBar(graphics, left, ROOF + 14, width, 5, status);
            focusBar(graphics, GateArt.FOCUS_LOW, left, ROOF + 20, width, status);
            int reserve = CeHudLayout.reserveMarkColumn(status.reserve(), status.capacity(), width);
            if (reserve > 0) {
                GateArt.CHARM_SMALL.draw(graphics, left + reserve - 3, ROOF + 11);
            }
            lowNumbers(graphics, font, left, width, status);
        }
        int keystone = status.motion().flash() && !status.calm() ? GateArt.KEYSTONE_FLASH
            : status.isFull() ? GateArt.KEYSTONE_FULL
            : status.isReady() ? GateArt.KEYSTONE_OPEN
            : status.focus() > 0.0F ? 1 : 0;
        GateArt.KEYSTONE.draw(graphics, keystone, size.width() / 2 - 13, 0);
    }

    /**
     * The numbers over the low gate's bars. Where not all of them fit, the spark beside the damage
     * goes first and the size of the pool next. That is decided by the largest numbers there can
     * be, so nothing comes and goes while the numbers change.
     */
    private static void lowNumbers(GuiGraphics graphics, Font font, int left, int width, EnergyStatus status) {
        int right = left + width;
        String capacity = Integer.toString(CeHudLayout.wholeNumber(status.capacity()));
        int smallWidth = (capacity.length() + 1) * GateArt.DIGIT_STEP + 1;
        int damageWidth = Math.max(width(font, "4.5"), width(font, status.blows().damageText()));
        int free = width - width(font, capacity) - width(font, "100%") - damageWidth;
        boolean both = free - smallWidth >= 2 * NUMBER_GAP;
        boolean showDamage = both || free >= 2 * NUMBER_GAP;
        boolean showPool = both || !showDamage && free + damageWidth - smallWidth >= NUMBER_GAP;
        boolean showSpark = both && free - smallWidth - GateArt.SPARK.width() - 1 >= 2 * NUMBER_GAP;

        int energyEnd = left + width(font, energyText(status));
        if (showPool) {
            energyEnd += smallWidth;
            energyNumber(graphics, font, energyEnd, ROOF + 4, status);
        } else {
            text(graphics, font, energyText(status), left, ROOF + 4, GateArt.WHITE);
        }
        focusNumber(graphics, font, right, ROOF + 4, status);
        int middle = (energyEnd + right - width(font, focusText(status))) / 2;
        if (showSpark) {
            blow(graphics, font, middle - blowWidth(font, status) / 2, ROOF + 3, status);
        } else if (showDamage) {
            String damage = status.blows().damageText();
            text(graphics, font, damage, middle - width(font, damage) / 2, ROOF + 4, damageColor(status));
        }
    }

    /** The narrowest form: each number over a thin line. */
    private static void twoNumbers(GuiGraphics graphics, Font font, int left, int width, EnergyStatus status) {
        int filledEnergy = CeHudLayout.filledPixels(status.energyShare(), width);
        int filledFocus = CeHudLayout.filledPixels(status.focus(), width);
        graphics.drawManaged(() -> {
            graphics.fill(left, ROOF + 4, left + width + 1, ROOF + 28, GateArt.DARK);
            graphics.fill(left, ROOF + 13, left + width, ROOF + 15, GateArt.TRACK);
            graphics.fill(left, ROOF + 13, left + filledEnergy, ROOF + 15, GateArt.ENERGY_BASE);
            graphics.fill(left, ROOF + 25, left + width, ROOF + 27, GateArt.TRACK);
            graphics.fill(left, ROOF + 25, left + filledFocus, ROOF + 27, status.isReady() ? GateArt.ICE : GateArt.FOCUS_BLUE);
            for (int mark : GateBars.markColumns(status.blows(), width)) {
                graphics.fill(left + mark, ROOF + 25, left + mark + 1, ROOF + 27, GateArt.DARK);
            }
        });
        String energy = energyText(status);
        String focus = width(font, focusText(status)) <= width ? focusText(status) : Integer.toString(CeHudLayout.percent(status.focus()));
        text(graphics, font, energy, left + (width - width(font, energy)) / 2, ROOF + 5, GateArt.WHITE);
        text(graphics, font, focus, left + (width - width(font, focus)) / 2, ROOF + 17, focusTextColor(status));
    }

    // =====================================================================
    // The parts the gates share
    // =====================================================================

    /** The seals of the step on the left post of a gate of this size. */
    static void seals(Canvas canvas, UiSize size, EnergyStatus status) {
        if (size.height() == LOW_HEIGHT) {
            StepSign.column(canvas, SIDE - 1, LOW_SEALS_TOP, StepSign.SEAL, status);
        } else {
            StepSign.column(canvas, SIDE - 1, SEALS_TOP, WIDE_SEAL, status);
        }
    }

    /** The fill of the cursed energy. It streams upwards; its upper row and its end are lighter. */
    private static void energyBar(GuiGraphics graphics, int x, int y, int width, int height, EnergyStatus status) {
        int filled = CeHudLayout.filledPixels(status.energyShare(), width);
        if (filled == 0) {
            return;
        }
        GateArt art = GateArt.ENERGY;
        int start = (int) (status.seconds() * 7.0F) % art.height();
        int first = Math.min(height, art.height() - start);
        art.piece(graphics, x, y, 0, start, filled, first);
        art.piece(graphics, x, y + first, 0, 0, filled, height - first);
        graphics.drawManaged(() -> {
            graphics.fill(x, y, x + filled, y + 1, GateArt.ENERGY_LIGHT);
            graphics.fill(x, y + height * 2 / 3, x + filled, y + height, 0x302A1060);
            if (filled < width) {
                graphics.fill(x + filled - 1, y, x + filled, y + height,
                    status.motion().charging() ? GateArt.ENERGY_BRIGHT : GateArt.ENERGY_LIGHT);
            }
        });
        if (status.motion().charging()) {
            graphics.drawManaged(() -> GateBars.drops(graphics::fill, x, y + 2, filled, height - 1, status.seconds()));
        }
    }

    /** The fill of the Focus, each part in the color of its state, and everything that lies over it. */
    private static void focusBar(GuiGraphics graphics, GateArt art, int x, int y, int width, EnergyStatus status) {
        FocusBlows blows = status.blows();
        int filled = CeHudLayout.filledPixels(status.focus(), width);
        int height = art.height();
        int from = 0;
        for (int part = 0; part < blows.parts() && from < filled; part++) {
            int to = Math.min(filled, Math.round((part + 1.0F) * width / blows.parts()));
            int state = part >= blows.ready() ? GateArt.FOCUS_NOT_YET
                : part == blows.ready() - 1 ? GateArt.FOCUS_NEXT : GateArt.FOCUS_READY;
            art.piece(graphics, x + from, y, from, state * height, to - from, height);
            from = to;
        }
        graphics.drawManaged(() -> GateBars.overFocus(graphics::fill, x, y, width, height, status));
    }

    private static void flames(GuiGraphics graphics, int x, int width, EnergyStatus status) {
        int filled = CeHudLayout.filledPixels(status.energyShare(), width);
        graphics.drawManaged(() -> GateBars.flames(graphics::fill, x, ROOF + 1, filled, status.seconds(), status.motion().charging()));
    }

    /** The paper charm on the beam at the level cursed energy creeps back to, and its thread down to the bar. */
    private static void charm(GuiGraphics graphics, int barLeft, int barTop, int width, EnergyStatus status) {
        int column = CeHudLayout.reserveMarkColumn(status.reserve(), status.capacity(), width);
        if (column > 0) {
            GateArt.CHARM.draw(graphics, barLeft + column - 3, ROOF - 4);
            graphics.fill(barLeft + column, barTop, barLeft + column + 1, barTop + 2, GateArt.PAPER);
        }
    }

    /** Closed on an empty Focus, open when a blow is ready, in between as far as the Focus is full. A blow lights it up, also the last one. */
    private static void eye(GuiGraphics graphics, int x, int y, EnergyStatus status) {
        int number;
        if (status.motion().flash() && !status.calm()) {
            number = GateArt.EYE_FLASH;
        } else if (status.isReady()) {
            number = status.isFull() ? GateArt.EYE_FULL : GateArt.EYE_OPEN;
        } else {
            number = !(status.focus() > 0.0F) ? 0 : status.focus() < 0.35F ? 1 : 2;
        }
        GateArt.EYE.draw(graphics, number, x, y);
    }

    /** The spark and the damage of the strongest blow, or a dash while there is none. */
    private static void blow(GuiGraphics graphics, Font font, int x, int y, EnergyStatus status) {
        GateArt.SPARK.draw(graphics, status.blows().strongest() != null ? 0 : 1, x, y);
        text(graphics, font, status.blows().damageText(), x + GateArt.SPARK.width() + 1, y + 1, damageColor(status));
    }

    private static int damageColor(EnergyStatus status) {
        return status.blows().strongest() != null ? GateArt.GOLD : GateArt.GREY;
    }

    private static int blowWidth(Font font, EnergyStatus status) {
        return GateArt.SPARK.width() + 1 + width(font, status.blows().damageText());
    }

    /** "57" and small behind it "/100", ending at {@code right}. */
    private static void energyNumber(GuiGraphics graphics, Font font, int right, int y, EnergyStatus status) {
        String capacity = Integer.toString(CeHudLayout.wholeNumber(status.capacity()));
        int x = right - (capacity.length() + 1) * GateArt.DIGIT_STEP;
        String energy = energyText(status);
        text(graphics, font, energy, x - 1 - width(font, energy), y, GateArt.WHITE);
        // The dark edge of a digit starts one pixel further left and up than the digit.
        GateArt.DIGIT.draw(graphics, GateArt.SLASH, x, y + 1);
        for (int place = 0; place < capacity.length(); place++) {
            x += GateArt.DIGIT_STEP;
            GateArt.DIGIT.draw(graphics, capacity.charAt(place) - '0', x, y + 1);
        }
    }

    private static void focusNumber(GuiGraphics graphics, Font font, int right, int y, EnergyStatus status) {
        String text = focusText(status);
        text(graphics, font, text, right - width(font, text), y, focusTextColor(status));
    }

    private static String energyText(EnergyStatus status) {
        return Integer.toString(CeHudLayout.wholeNumber(status.energy()));
    }

    private static String focusText(EnergyStatus status) {
        return CeHudLayout.percent(status.focus()) + "%";
    }

    private static int focusTextColor(EnergyStatus status) {
        return status.isFull() ? GateArt.ICE : GateArt.FOCUS_LIGHT;
    }

    private static void text(GuiGraphics graphics, Font font, String text, int x, int y, int color) {
        // Without a shadow: the gates are dark enough behind the letters, and a shadow makes them thick.
        graphics.drawString(font, text, x, y, color, false);
    }

    /** The width of the letters themselves: the font counts one free pixel behind the last one. */
    private static int width(Font font, String text) {
        return font.width(text) - 1;
    }
}
