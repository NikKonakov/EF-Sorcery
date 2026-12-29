package com.sorcery.epicfightsorcery.client;

import java.util.ArrayList;
import java.util.List;

/**
 * The looks of the frame round the special's icon, which say what a press of the special key gives now. The author: "the
 * ordinary frame, as it is now", for a strengthened special "the frame as if it burns", and for the Zone special "when the
 * black and red bits of the Black Flash have eaten the frame".
 * <p>
 * They differ in outline and not in colour alone, since the slot is small and the author plays in the third person: a whole
 * square, a square with flames on it, a square with bites out of it. A full gauge of Black Flash breaks the window open with the same
 * bites ({@link SpecialSeal}); the bits that drift off it, and its own sign, belong to the Zone special alone.
 * <p>
 * Everything here is plain numbers, so {@code SpecialFrameTest} checks it without the game. {@link SpecialSlotIcon} draws.
 */
final class SpecialFrame {
    private SpecialFrame() {}

    enum Look {
        /** The window of the style as it is. */
        ORDINARY,
        /** The energy key is on and the Focus is enough: the strengthened special comes. */
        BURNING,
        /** In the Zone, without Focus: the Zone special comes. */
        BITTEN
    }

    /** What the bites leave of one pixel of the window. */
    enum Bite {
        WHOLE,
        /** Nothing is drawn here: the world shows through. */
        GONE,
        /** The edge of a bite, and the dark line behind it that keeps the red apart from a red sign. */
        RIM_RED,
        RIM_BLACK
    }

    /** One filled piece. From the upper left corner of the window; above it y is below 0. */
    record Piece(int x, int y, int width, int height, int colour) {

        static Piece dot(int x, int y, int colour) {
            return new Piece(x, y, 1, 1, colour);
        }
    }

    /** The colours of the Focus as its eye in the display has them ({@code hud/ArmedEye}). */
    private static final int FOCUS_WHITE = 0xFFE2FAFF;
    private static final int FOCUS_BRIGHT = 0xFF2FD0F5;
    private static final int FOCUS_MID = 0xFF1B62C8;
    private static final int FOCUS_DEEP = 0xFF123C86;
    /** The colours of the Black Flash. */
    static final int FLASH_BLACK = 0xFF07050D;
    static final int FLASH_RED = 0xFFD3122A;

    /** The frame's two lines lie so far from the window's edge; between the threads of its corners they are free. */
    private static final int LINE = 3;
    private static final int LINE_FROM = 9;
    private static final int LINE_TO = 34;
    /** Tunes the flames on the upper edge: where the middle of each stands, how high it is and how wide its foot. A few that can be told apart, not a fringe. */
    private static final int[][] FLAMES = {{9, 4, 1}, {15, 8, 2}, {22, 5, 1}, {28, 10, 2}, {34, 6, 1}};
    /** Tunes the small flames that lick up the two sides: the row of each foot and its height. */
    private static final int[][] LICKS = {{31, 3}, {21, 4}, {12, 3}};
    /** A flame's foot stands on this row of the window, on the thread of its upper edge. */
    private static final int FOOT = 1;
    /** How many different pictures the fire has; it goes through them in turn. */
    static final int BEATS = 3;

    /**
     * Tunes the bites: the middle of each and how far it reaches, in pixels of the window. Two at opposite corners and a small one
     * at the top: so the outline is broken on every side but stays one piece.
     */
    private static final double[][] BITES = {{41, 3, 12.5}, {3, 41, 10.0}, {13, -1, 5.5}};
    /** Tunes how wide the red edge of a bite is, and the red and the dark line together. */
    private static final double RED = 1.3;
    private static final double RIM = 2.5;
    /** Tunes where the bits sit that drift off a bite, as the upper left corner of each. None stands higher than the gap to the row of moves that rest. */
    private static final int[][] BITS = {{33, -2}, {43, 12}, {40, 9}, {-2, 33}, {8, 43}, {4, 37}, {18, -2}};

    /**
     * The fire of a strengthened special: the frame's lines in the colour of the Focus, flames on the upper edge and small ones
     * up the sides.
     *
     * @param windowsOver how many small windows of moves that rest stand over the slot ({@link SpecialCooldownView}); under
     *                    them a flame is only as high as the gap, so that it never runs into them
     * @param beat        which picture of the fire, from 0 to {@link #BEATS} - 1
     * @param isBitten    the window under it is broken open: the lines of the frame stop at the bites
     */
    static List<Piece> burning(int windowsOver, int beat, boolean isBitten) {
        List<Piece> pieces = new ArrayList<>();
        int far = SpecialWindow.SIZE - 1 - LINE;
        int length = LINE_TO - LINE_FROM + 1;
        pieces.add(new Piece(LINE_FROM, LINE, length, 1, FOCUS_BRIGHT));
        pieces.add(new Piece(LINE_FROM, LINE + 1, length, 1, FOCUS_MID));
        pieces.add(new Piece(LINE_FROM, far, length, 1, FOCUS_BRIGHT));
        pieces.add(new Piece(LINE_FROM, far - 1, length, 1, FOCUS_MID));
        pieces.add(new Piece(LINE, LINE_FROM, 1, length, FOCUS_BRIGHT));
        pieces.add(new Piece(LINE + 1, LINE_FROM, 1, length, FOCUS_MID));
        pieces.add(new Piece(far, LINE_FROM, 1, length, FOCUS_BRIGHT));
        pieces.add(new Piece(far - 1, LINE_FROM, 1, length, FOCUS_MID));
        if (isBitten) {
            pieces = whatTheBitesLeave(pieces);
        }
        for (int i = 0; i < FLAMES.length; i++) {
            // Each flame breathes by a pixel, and not all at once.
            int high = FLAMES[i][1] + (beat + i) % BEATS - 1;
            for (int up = 0; up < high; up++) {
                int half = (int) Math.round(FLAMES[i][2] * (1.0 - (double) up / high));
                int lean = up > high * 0.6 ? 1 : 0;
                for (int across = -half; across <= half; across++) {
                    int x = FLAMES[i][0] + across + lean;
                    int y = FOOT - up;
                    if (y >= -SpecialCooldownView.GAP_TO_SLOT || !isUnderASmallWindow(x, windowsOver)) {
                        pieces.add(Piece.dot(x, y, flameColour(up, high, across, half)));
                    }
                }
            }
        }
        for (int side = 0; side < 2; side++) {
            for (int[] lick : LICKS) {
                for (int up = 0; up < lick[1]; up++) {
                    int out = up / 2;
                    int x = side == 0 ? FOOT - out : SpecialWindow.SIZE - 1 - FOOT + out;
                    pieces.add(Piece.dot(x, lick[0] - up, up < lick[1] - 1 ? FOCUS_BRIGHT : FOCUS_MID));
                }
            }
        }
        return pieces;
    }

    /** The same pieces without their pixels that lie in a bite or on its edge. */
    static List<Piece> whatTheBitesLeave(List<Piece> whole) {
        List<Piece> left = new ArrayList<>();
        for (Piece piece : whole) {
            for (int x = piece.x(); x < piece.x() + piece.width(); x++) {
                for (int y = piece.y(); y < piece.y() + piece.height(); y++) {
                    if (biteAt(x, y) == Bite.WHOLE) {
                        left.add(Piece.dot(x, y, piece.colour()));
                    }
                }
            }
        }
        return left;
    }

    /** White at the foot of a high flame, then bright, darker at its edge and towards its tip. */
    private static int flameColour(int up, int high, int across, int half) {
        if (up >= high - 1) {
            return FOCUS_DEEP;
        }
        if (half > 0 && Math.abs(across) == half || up >= high - 3) {
            return FOCUS_MID;
        }
        return across == 0 && up < high * 0.4 ? FOCUS_WHITE : FOCUS_BRIGHT;
    }

    /** The small windows stand in a row that ends over the slot's right edge, the newest at the right ({@link SpecialCooldownView#drawOthers}). */
    static boolean isUnderASmallWindow(int x, int windowsOver) {
        int right = SpecialWindow.SIZE - 2;
        int left = right - windowsOver * SpecialCooldownView.SMALL - Math.max(0, windowsOver - 1) * SpecialCooldownView.GAP;
        return windowsOver > 0 && x >= left && x < right;
    }

    /** @param x a pixel of the window, from 0 to its size less one; y the same */
    static Bite biteAt(int x, int y) {
        double inside = -Double.MAX_VALUE;
        for (double[] bite : BITES) {
            // A little ragged, the same at every pixel each time: an edge drawn with compasses would read as a cut corner.
            double ragged = ((x * 7 + y * 13) % 5 - 2) * 0.18;
            inside = Math.max(inside, bite[2] + ragged - Math.hypot(x - bite[0], y - bite[1]));
        }
        if (inside >= 0) {
            return Bite.GONE;
        }
        return inside >= -RED ? Bite.RIM_RED : inside >= -RIM ? Bite.RIM_BLACK : Bite.WHOLE;
    }

    /** The bits that drift off the bites: black, each with a red edge, so that they are seen on a dark ground too. */
    static List<Piece> bits() {
        List<Piece> pieces = new ArrayList<>();
        for (int[] bit : BITS) {
            pieces.add(new Piece(bit[0], bit[1], 2, 2, FLASH_BLACK));
            pieces.add(Piece.dot(bit[0] + 1, bit[1] + 1, FLASH_RED));
            pieces.add(Piece.dot(bit[0] + 2, bit[1], FLASH_RED));
            pieces.add(Piece.dot(bit[0], bit[1] + 2, FLASH_RED));
        }
        return pieces;
    }
}
