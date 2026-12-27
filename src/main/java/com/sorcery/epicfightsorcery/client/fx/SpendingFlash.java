package com.sorcery.epicfightsorcery.client.fx;

/**
 * The moment in which a player spends his energy, as times: the line round him jumps out bright and wide, and when a special takes the Focus
 * his whole body is blue for a blink. It is meant for whoever stands before him: he is to see what comes. {@link BurningBody} draws it.
 * <p>
 * Blue comes before violet: while the blue is there, the violet line and the violet fire wait. Plain Java without a Minecraft import.
 */
public final class SpendingFlash {

    /** Seconds until the bright line is the thin one that stays. */
    static final double LINE_LASTS = 0.28;
    /** Seconds in which the body is blue as a whole, and until nothing is left of it. */
    static final double BODY_IS_FULL = 0.06;
    static final double BODY_LASTS = 0.34;
    /** After so many seconds the violet may come. */
    static final double GIVES_WAY = 0.22;
    /** Two violet ones of skills are so many seconds apart at least: several skills at once are not to make him flicker. */
    static final double APART = 0.60;
    private static final double LONG_AGO = -100.0;

    /** What the player at this computer has seen of it on himself in the last picture. Only the check of the game asks. */
    private static boolean lineIsSeen;
    private static boolean bodyIsSeen;

    private double violetFrom = LONG_AGO;
    private double blueFrom = LONG_AGO;

    /** A special takes the Focus. */
    void takesTheFocus(double seconds) {
        blueFrom = seconds;
    }

    /** Cursed energy is spent for a skill. */
    void spends(double seconds) {
        if (seconds - violetFrom >= APART) {
            growsStronger(seconds);
        }
    }

    /** A special has grown stronger. That is always seen, however short a time ago a skill was used. */
    void growsStronger(double seconds) {
        violetFrom = Math.max(seconds, blueFrom + GIVES_WAY);
    }

    /** Does the violet still wait for the blue? */
    boolean isBlueFirst(double seconds) {
        return seconds - blueFrom < GIVES_WAY;
    }

    /** How bright and wide the violet line is, from 1 down to 0. */
    double violetLine(double seconds) {
        // The later of the two takes the place of the other: one line and not two.
        return blueFrom > violetFrom ? 0.0 : line(seconds - violetFrom);
    }

    double blueLine(double seconds) {
        return violetFrom > blueFrom && seconds >= violetFrom ? 0.0 : line(seconds - blueFrom);
    }

    /** How much of his own colours the blue covers, 1 down to 0. */
    double body(double seconds) {
        double age = seconds - blueFrom;
        return age < 0.0 || age >= BODY_LASTS ? 0.0 : Math.min(1.0, 1.0 - (age - BODY_IS_FULL) / (BODY_LASTS - BODY_IS_FULL));
    }

    /** Is the blue in its first moment, in which it is palest? */
    boolean isFull(double seconds) {
        return seconds - blueFrom < BODY_IS_FULL;
    }

    boolean isOver(double seconds) {
        return seconds - blueFrom >= BODY_LASTS && seconds - violetFrom >= LINE_LASTS;
    }

    /** Nobody sees him: it goes on when he is there again. A dodge aside would otherwise swallow it. @param passed seconds since the last picture */
    void waits(double seconds, double passed) {
        if (!isOver(seconds)) {
            violetFrom += passed;
            blueFrom += passed;
        }
    }

    /** Nothing of it comes any more, such as in a Black Flash. */
    void stops() {
        violetFrom = LONG_AGO;
        blueFrom = LONG_AGO;
    }

    private static double line(double age) {
        return age < 0.0 || age >= LINE_LASTS ? 0.0 : Math.pow(1.0 - age / LINE_LASTS, 1.4);
    }

    static void isSeen(boolean line, boolean body) {
        lineIsSeen = line;
        bodyIsSeen = body;
    }

    /** For the check of the game. */
    public static boolean isLineSeen() {
        return lineIsSeen;
    }

    /** For the check of the game. */
    public static boolean isBodySeen() {
        return bodyIsSeen;
    }
}
