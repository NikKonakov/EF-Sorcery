package com.sorcery.epicfightsorcery.client.book;

/**
 * How the chain and the padlock on a closed path card move. No Minecraft classes.
 * <p>
 * When a card closes, the chain runs in from its sides, hangs loose for a moment and tightens; the
 * open padlock drops onto it and snaps shut with a jolt. From then on the padlock hangs still and
 * now and then swings a little. The pauses are irregular and different on every card.
 * <p>
 * When a path opens after all, because a Human has awakened, the padlock shakes and springs open,
 * and the chain snaps; both fall out of the card.
 *
 * @param reach how far the chain has come in: 0 is still outside the card, 1 is all the way
 * @param slack how loose the chain hangs, in GUI pixels; a jolt pulls it down too
 * @param drop  how far above its place the padlock is, in GUI pixels
 * @param shown true once the padlock is there
 * @param shut  true while the padlock is shut; only then the card is dark
 * @param angle how far the padlock hangs to the side, in degrees
 * @param torn  seconds since the chain snapped, 0 while it is whole
 * @param sparks how far the sparks of the padlock have flown, 0 to 1, or {@link #NO_SPARKS}
 */
record ChainMotion(double reach, double slack, double drop, boolean shown, boolean shut, double angle,
                   double torn, double sparks) {

    static final double NO_SPARKS = -1.0;
    private static final int SPARKS_LAST = 320;

    /** For a card that was closed before the book was opened. */
    static final long LONG_AGO = Long.MAX_VALUE;

    /** The closing, in milliseconds after its start. */
    static final int REACHED = 480;
    static final int SNAPS_SHUT = 900;
    static final int CLOSED = 1500;
    private static final int LOCK_APPEARS = 620;

    /** The breaking, in milliseconds after its start: the padlock springs open, the chain snaps, all has fallen. */
    static final int SPRINGS_OPEN = 500;
    static final int CHAIN_SNAPS = 620;
    static final int BROKEN = 1450;

    private static final double LOOSE = 8.0;
    private static final double LOCK_FALLS_FROM = 12.0;
    /** How fast what is broken falls: this many pixels in the first second. */
    static final double FALL = 240.0;

    static final int SWING_LASTS = 2_500;
    static final int SHORTEST_PAUSE = 3_000;
    /**
     * The clock is cut into pieces, with one swing in each. The swing starts at a random moment, but
     * early enough to leave the shortest pause before the next piece. Two swings in a row can so be
     * three to twelve seconds apart. Each card's pieces have a length of their own, so two cards do
     * not keep step.
     */
    private static final int[] PIECES = {8_900, 9_500, 10_000};

    private static final double SWING_PERIOD = 880.0;

    /**
     * @param card   the card's number; it gives the card its own pauses
     * @param since  milliseconds since the card began to close, or {@link #LONG_AGO}
     * @param millis any clock that keeps running
     */
    static ChainMotion at(int card, long since, long millis) {
        if (since >= CLOSED) {
            return new ChainMotion(1.0, 0.0, 0.0, true, true, idleAngle(card, since, millis), 0.0, NO_SPARKS);
        }
        double reach = smooth(since / (double) REACHED);
        // Loose while it runs in, then pulled tight before the padlock lands.
        double slack = LOOSE * (1.0 - smooth((since - REACHED) / (double) (SNAPS_SHUT - 80 - REACHED)));
        double fall = Math.clamp((since - LOCK_APPEARS) / (double) (SNAPS_SHUT - LOCK_APPEARS), 0.0, 1.0);
        double drop = LOCK_FALLS_FROM * (1.0 - fall * fall);
        double angle = 0.0;
        if (since >= SNAPS_SHUT) {
            double after = (since - SNAPS_SHUT) / (double) (CLOSED - SNAPS_SHUT);
            double fading = (1.0 - after) * (1.0 - after);
            slack += 3.0 * fading * Math.cos(after * 5.0 * Math.PI);
            angle = 11.0 * fading * Math.sin(after * 4.0 * Math.PI);
        }
        return new ChainMotion(reach, slack, drop, since >= LOCK_APPEARS, since >= SNAPS_SHUT, angle, 0.0,
                sparks(since - SNAPS_SHUT));
    }

    /** @param since milliseconds since the breaking began; below zero the chain still hangs as before */
    static ChainMotion breaking(long since) {
        if (since < SPRINGS_OPEN) {
            double way = Math.max(0.0, since / (double) SPRINGS_OPEN);
            // The padlock shakes harder and harder.
            double angle = 10.0 * way * Math.sin(way * 9.0 * Math.PI);
            return new ChainMotion(1.0, 0.0, 0.0, true, true, angle, 0.0, NO_SPARKS);
        }
        double falling = (since - SPRINGS_OPEN) / 1000.0;
        double torn = Math.max(0.0, (since - CHAIN_SNAPS) / 1000.0);
        return new ChainMotion(1.0, 0.0, -FALL * falling * falling, true, false, 80.0 * falling, torn,
                sparks(since - SPRINGS_OPEN));
    }

    private static double sparks(long since) {
        return since < 0 || since >= SPARKS_LAST ? NO_SPARKS : since / (double) SPARKS_LAST;
    }

    private static double idleAngle(int card, long since, long millis) {
        int length = PIECES[Math.floorMod(card, PIECES.length)];
        long mixed = mix(Math.floorDiv(millis, (long) length) * 31L + card);
        long start = Math.floorMod(mixed, length - SWING_LASTS - SHORTEST_PAUSE + 1L);
        double way = Math.floorMod(millis, (long) length) - start;
        // A padlock that has just snapped shut rests first, also when a swing would be under way.
        boolean tooSoon = since - CLOSED - way < SHORTEST_PAUSE;
        if (way < 0.0 || way >= SWING_LASTS || tooSoon) {
            return 0.0;
        }
        // From 7 to 13 degrees, to the left or to the right first.
        double size = 7.0 + Math.floorMod(mixed >>> 20, 7L);
        double side = (mixed >>> 32 & 1L) == 0L ? 1.0 : -1.0;
        double fading = Math.pow(1.0 - way / SWING_LASTS, 1.6);
        return side * size * fading * Math.sin(way / SWING_PERIOD * 2.0 * Math.PI);
    }

    /** Looks random, but the same number always gives the same answer. Never below zero. */
    private static long mix(long number) {
        long mixed = (number ^ number >>> 30) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
        return (mixed ^ mixed >>> 31) >>> 1;
    }

    /** From 0 to 1, slow at both ends. */
    private static double smooth(double way) {
        double inside = Math.clamp(way, 0.0, 1.0);
        return inside * inside * (3.0 - 2.0 * inside);
    }
}
