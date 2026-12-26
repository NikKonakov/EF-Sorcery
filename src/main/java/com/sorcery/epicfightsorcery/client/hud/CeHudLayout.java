package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;

/**
 * Where the two cursed energy bars sit and how much of each is filled, as plain arithmetic.
 * {@link CeHud} draws what this class works out; {@code CeHudLayoutTest} checks it without a
 * game window.
 * <p>
 * The bars lie flat, one above the other, left of the hotbar. The upper one is the cursed energy a Sorcerer holds; the lower one is the Focus,
 * the part already charged for the next hit. Each is wide enough to carry its own label.
 * <p>
 * They are always on the left. The right side is busy in Epic Fight's battle mode, where the
 * stamina bar and the skill icons are drawn. A right-handed player's offhand slot is also on
 * the left, right next to the hotbar, so the bars move outside it while it is shown.
 * <p>
 * All numbers are GUI pixels, the unit Minecraft scales with the "GUI Scale" option.
 */
public final class CeHudLayout {
    private CeHudLayout() {}

    /** Tunes the height of one bar, frame included. Two bars are 22, the height of the hotbar. */
    public static final int BAR_HEIGHT = 11;

    /** Tunes the width of the bars, frame included, where the screen has room for it. */
    static final int MAX_WIDTH = 72;

    /** Narrower than this, the bars are not drawn at all: they would say nothing. */
    static final int MIN_WIDTH = 24;

    /** Tunes the gap between the bars and what they stand next to. */
    static final int GAP = 3;

    /** The bars keep this far from the left edge of the screen. */
    static final int SCREEN_MARGIN = 1;

    /** Vanilla's hotbar is 182 wide and centered; its offhand slot sprite is 29 wide and 24 high. */
    static final int HOTBAR_HALF_WIDTH = 91;
    static final int OFFHAND_SLOT_WIDTH = 29;
    static final int OFFHAND_SLOT_HEIGHT = 24;

    /** Free pixels a label keeps on each side inside the frame. */
    static final int TEXT_PADDING = 2;

    /**
     * The width of the bars: {@link #MAX_WIDTH} where there is room, less on a narrow screen,
     * and 0 (draw nothing) where not even {@link #MIN_WIDTH} fits.
     *
     * @param guiWidth          the width of the screen in GUI pixels
     * @param offhandSlotOnLeft true while vanilla draws the offhand slot left of the hotbar:
     *                          a right-handed player with an item in the offhand
     */
    public static int width(int guiWidth, boolean offhandSlotOnLeft) {
        int available = room(guiWidth, offhandSlotOnLeft);
        if (available < MIN_WIDTH) {
            return 0;
        }
        return Math.min(MAX_WIDTH, available);
    }

    /** How wide a look of the energy display can be at most between the edge of the screen and the hotbar; may be negative. */
    static int room(int guiWidth, boolean offhandSlotOnLeft) {
        return rightEdge(guiWidth, offhandSlotOnLeft) - SCREEN_MARGIN;
    }

    /** The left edge of both bars. */
    public static int x(int guiWidth, boolean offhandSlotOnLeft) {
        return rightEdge(guiWidth, offhandSlotOnLeft) - width(guiWidth, offhandSlotOnLeft);
    }

    /** Where the bars end on the right: a gap away from the hotbar, or from the offhand slot. */
    static int rightEdge(int guiWidth, boolean offhandSlotOnLeft) {
        return guiWidth / 2 - HOTBAR_HALF_WIDTH - GAP - (offhandSlotOnLeft ? OFFHAND_SLOT_WIDTH : 0);
    }

    /**
     * Where every look ends at the bottom: one pixel above the bottom of the screen, and above the ornaments that
     * hang under a gate or a ring ({@link GateFrame}).
     */
    static int bottomEdge(int guiHeight) {
        return guiHeight - 1 - GateFrame.BELOW;
    }

    /**
     * The usual place of a look: its right and bottom edges are next to the hotbar or the offhand
     * slot. A look of one fixed width may be too wide for a narrow screen with the offhand slot;
     * then it stands on top of the slot.
     */
    static UiPlace.Corner place(UiSize screen, UiSize look, boolean offhandSlotOnLeft) {
        int left = rightEdge(screen.width(), offhandSlotOnLeft) - look.width();
        int bottom = bottomEdge(screen.height());
        if (offhandSlotOnLeft && left < SCREEN_MARGIN) {
            left = rightEdge(screen.width(), false) - look.width();
            bottom = screen.height() - OFFHAND_SLOT_HEIGHT - GateFrame.BELOW;
        }
        return new UiPlace.Corner(left, bottom - look.height());
    }

    /**
     * How many pixels of a bar are filled, from the left.
     * <p>
     * Anything above nothing shows at least one pixel, so "a little" never looks like "empty",
     * and only a completely full bar fills the last pixel, so "almost full" never looks like "full".
     *
     * @param fraction   how full, 0 to 1
     * @param innerWidth the width of the bar without its frame
     */
    public static int filledPixels(float fraction, int innerWidth) {
        if (!(fraction > 0.0F) || innerWidth <= 0) {
            // Also true for NaN.
            return 0;
        }
        if (fraction >= 1.0F) {
            return innerWidth;
        }
        int pixels = (int) (fraction * innerWidth);
        return Math.max(1, Math.min(innerWidth - 1, pixels));
    }

    /** How full the cursed energy pool is, 0 to 1. A capacity of 0 or less counts as empty. */
    public static float fraction(float cursedEnergy, float capacity) {
        if (!(cursedEnergy > 0.0F) || !(capacity > 0.0F)) {
            return 0.0F;
        }
        return Math.min(1.0F, cursedEnergy / capacity);
    }

    /**
     * How many pixels from the inner left the reserve mark sits, or -1 for no mark.
     * <p>
     * The mark shows the level cursed energy creeps back to out of combat. There is none when
     * the reserve is 0 or is the whole bar.
     */
    public static int reserveMarkColumn(float reserve, float capacity, int innerWidth) {
        if (!(reserve > 0.0F) || !(capacity > 0.0F) || reserve >= capacity || innerWidth < 2) {
            return -1;
        }
        int column = Math.round(reserve / capacity * innerWidth);
        return Math.max(1, Math.min(innerWidth - 1, column));
    }

    /** The most parts the Focus bar is split into; a config that asks for more gets no marks at all. */
    static final int MAX_FOCUS_PARTS = 10;

    /** The narrowest a part of the Focus bar may be, in pixels, its mark not counted. */
    static final int MIN_PART_WIDTH = 3;

    /**
     * Where the marks that split the Focus bar into equal parts are (build plan decision 4.10):
     * one part for each second impact a full Focus holds at the Sorcerer's step of the style
     * ladder, so 1 to 4 parts with the default config. Each mark is one dark column of the
     * bar's inside, counted from its left edge.
     *
     * @return the columns of the marks from left to right, one fewer than the parts; empty for
     *     one part, for a bar too narrow to show the parts, and for a number of parts that makes
     *     no sense
     */
    public static int[] focusPartMarks(int parts, int innerWidth) {
        if (parts < 2 || parts > MAX_FOCUS_PARTS || innerWidth < parts * (MIN_PART_WIDTH + 1) - 1) {
            return new int[0];
        }
        int[] marks = new int[parts - 1];
        for (int mark = 1; mark < parts; mark++) {
            // Rounded to the nearest pixel: on 70 pixels, three parts have their marks at 23 and 47.
            marks[mark - 1] = Math.round((float) mark * innerWidth / parts);
        }
        return marks;
    }

    /**
     * Cursed energy as a whole number, rounded down, so "20" always means "enough for something
     * that costs 20".
     */
    public static int wholeNumber(float amount) {
        if (!(amount > 0.0F)) {
            return 0;
        }
        return (int) Math.floor(amount);
    }

    /**
     * The Focus as a whole percentage. Like the fill: any charge shows at least 1, and only a
     * completely full Focus shows 100.
     */
    public static int percent(float focus) {
        if (!(focus > 0.0F)) {
            return 0;
        }
        if (focus >= 1.0F) {
            return 100;
        }
        return Math.max(1, Math.min(99, (int) (focus * 100.0F)));
    }

    /** True when a label of this width fits inside a bar of this width with room to spare. */
    public static boolean textFits(int textWidth, int barWidth) {
        return textWidth + 2 * TEXT_PADDING + 2 <= barWidth;
    }

    /** The left edge of a label centered in a bar. */
    public static int textX(int barX, int barWidth, int textWidth) {
        return barX + (barWidth - textWidth) / 2;
    }

    /** The top edge of a label inside a bar. Minecraft's letters are 7 high, 8 with a tail below the line. */
    public static int textY(int barY) {
        return barY + 2;
    }
}
