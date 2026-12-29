package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.client.SpecialFrame.Bite;
import com.sorcery.epicfightsorcery.client.SpecialFrame.Piece;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.combat.flash.FlashView;
import java.util.ArrayList;
import java.util.List;

/**
 * The gauge of Black Flash on the slot of the special moves, so that a player reads everything about it in the one place he looks at anyway
 * (roadmap question 462, "one book-style special seal"):
 * <ul>
 * <li>{@link #ring}: ink that stands in the border as high as the gauge is full. A full gauge breaks the window open, and from then on
 * the ink sinks with the time that is left;</li>
 * <li>{@link #glow}: the sign in the middle glows when a press now is a Black Flash;</li>
 * <li>{@link #beads}: what the special takes from the Focus, or that it is free.</li>
 * </ul>
 * The keys on its upper rim are {@link SealStamps}.
 * <p>
 * Plain numbers as in {@link SpecialFrame}, from the upper left corner of the window. {@link SpecialSlotIcon} draws them.
 */
final class SpecialSeal {
    private SpecialSeal() {}

    /**
     * The ink in the border.
     *
     * @param level  how high it stands, 0 to 1
     * @param isFull the gauge is locked: the window is broken open, and the level is the time that is left
     */
    record Ink(double level, boolean isFull) {
        static final Ink NONE = new Ink(0.0, false);

        /**
         * Outside the Zone the level goes up with his blows. In the Zone the gauge fills by itself between two Black Flashes, and once it is
         * full the lock is as long as the Zone: so there the same ink says when the next one is ready, and then how long he has.
         */
        static Ink of(FlashView flash, long now) {
            return switch (flash.stage(now)) {
                case ASLEEP -> NONE;
                case LOCKED -> new Ink(flash.lockLeft(now), true);
                case NOTHING, NEARLY_FULL -> new Ink(Math.clamp(flash.gauge(), 0.0F, 1.0F), false);
            };
        }

        /** How many rows of the window stand in ink. */
        private int rows() {
            return (int) Math.round(level * SpecialWindow.SIZE);
        }
    }

    /** What a bead says. */
    enum Bead {
        /** There is too little Focus for it. */
        TOO_LITTLE,
        /** There is enough. */
        ENOUGH,
        /** A press now is a Black Flash, and that one takes nothing. */
        FREE
    }

    /** The ink lies on the outer pixels of the window: black, red, black. The thread of the frame begins behind them. */
    private static final int WIDE = 3;
    /** Tunes the light in the ink of a full gauge, so that it does not look like one that still fills: one pixel of the red line in so many. */
    private static final int LIGHT_EVERY = 6;
    private static final int LIGHT = 0xFFFFE9E2;

    /** Tunes the glow over the edge of the sign, from the outside inwards. */
    private static final int[] GLOW = {0xE007050D, 0xC0D3122A, 0x80B00F24, 0x40D3122A};
    private static final int SIGN = SpecialWindow.SIZE - 2 * SpecialWindow.ICON;

    /** So many beads are a whole Focus. */
    static final int BEADS = 4;
    /** Tunes a bead and the gap between two. They hang on the lower edge of the sign and not on the rim: the bar of the energy lies over the last rows of the window. */
    private static final int BEAD = 4;
    private static final int BEAD_GAP = 2;
    private static final int BEADS_FROM = SpecialWindow.SIZE - BEAD - 3;

    /** The ink that was drawn last. The picture asks in every frame, and the level seldom stands in another row. */
    private record Made(int rows, boolean isFull, boolean isBitten, List<Piece> pieces) {}

    private static Made last = new Made(0, false, false, List.of());

    /** @param isBitten the window has the bites of {@link SpecialFrame}: no ink where nothing is left of it */
    static List<Piece> ring(Ink ink, boolean isBitten) {
        int rows = ink.rows();
        if (last.rows() != rows || last.isFull() != ink.isFull() || last.isBitten() != isBitten) {
            last = new Made(rows, ink.isFull(), isBitten, List.copyOf(make(rows, ink.isFull(), isBitten)));
        }
        return last.pieces();
    }

    private static List<Piece> make(int rows, boolean isFull, boolean isBitten) {
        List<Piece> pieces = new ArrayList<>();
        int surface = SpecialWindow.SIZE - rows;
        for (int y = surface; y < SpecialWindow.SIZE; y++) {
            for (int x = 0, end; x < SpecialWindow.SIZE; x = end) {
                int colour = inkAt(x, y, surface, isFull, isBitten);
                // Neighbours of one colour become one piece.
                for (end = x + 1; end < SpecialWindow.SIZE && inkAt(end, y, surface, isFull, isBitten) == colour; end++) {
                }
                if (colour != 0) {
                    pieces.add(new Piece(x, y, end - x, 1, colour));
                }
            }
        }
        return pieces;
    }

    /** The colour of the ink on this pixel of the window, or 0 where none is. */
    private static int inkAt(int x, int y, int surface, boolean isFull, boolean isBitten) {
        int far = SpecialWindow.SIZE - 1;
        int fromEdge = Math.min(Math.min(x, y), Math.min(far - x, far - y));
        // The bites bring a red and a dark edge of their own.
        if (fromEdge >= WIDE || isBitten && SpecialFrame.biteAt(x, y) != Bite.WHOLE) {
            return 0;
        }
        if (y == surface) {
            // A red line on top, so that the level is seen on a dark window.
            return SpecialFrame.FLASH_RED;
        }
        if (fromEdge != 1) {
            return SpecialFrame.FLASH_BLACK;
        }
        return isFull && (x + y) % LIGHT_EVERY == 0 ? LIGHT : SpecialFrame.FLASH_RED;
    }

    /**
     * A press now is a Black Flash: black and red light that comes in over the edge of the sign.
     *
     * @param isBitten the window is broken open: no light where nothing is left of it
     */
    static List<Piece> glow(boolean isBitten) {
        List<Piece> pieces = new ArrayList<>();
        for (int in = 0; in < GLOW.length; in++) {
            int from = SpecialWindow.ICON + in;
            int size = SIGN - 2 * in;
            pieces.add(new Piece(from, from, size, 1, GLOW[in]));
            pieces.add(new Piece(from, from + size - 1, size, 1, GLOW[in]));
            pieces.add(new Piece(from, from + 1, 1, size - 2, GLOW[in]));
            pieces.add(new Piece(from + size - 1, from + 1, 1, size - 2, GLOW[in]));
        }
        return isBitten ? SpecialFrame.whatTheBitesLeave(pieces) : pieces;
    }

    /** How many beads a price is: every begun quarter of the Focus is one. @param price what it takes, 1 is a whole Focus */
    static int beadsFor(float price) {
        return Math.clamp((int) Math.ceil(price * BEADS - 0.001F), 0, BEADS);
    }

    static List<Piece> beads(int count, Bead bead) {
        int middle = switch (bead) {
            case TOO_LITTLE -> UiTheme.PAPER_DIM;
            case ENOUGH -> UiTheme.FOCUS_FULL;
            case FREE -> SpecialFrame.FLASH_RED;
        };
        List<Piece> pieces = new ArrayList<>();
        int left = (SpecialWindow.SIZE - count * BEAD - (count - 1) * BEAD_GAP) / 2;
        for (int i = 0; i < count; i++) {
            int x = left + i * (BEAD + BEAD_GAP);
            // Round: a square of four without its corners.
            pieces.add(new Piece(x + 1, BEADS_FROM, BEAD - 2, BEAD, UiTheme.INK));
            pieces.add(new Piece(x, BEADS_FROM + 1, BEAD, BEAD - 2, UiTheme.INK));
            pieces.add(new Piece(x + 1, BEADS_FROM + 1, BEAD - 2, BEAD - 2, middle));
        }
        return pieces;
    }
}
