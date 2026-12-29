package com.sorcery.epicfightsorcery.client.fx;

/**
 * The one table of what an ordinary Black Flash looks like: how many bolts, how large, how long. Whoever wants it stronger or calmer changes a
 * number here and nothing else. When its parts begin is {@code combat/flash/FlashPhases}.
 * <p>
 * These are measures of a drawing, in blocks and seconds, and no rule of the game depends on them. Plain Java, proven by {@code FlashLookTest}.
 */
final class FlashLook {
    private FlashLook() {}

    /**
     * A bundle of bolts.
     *
     * @param count how many
     * @param reach how far they go, in blocks
     * @param wide  the black heart and its edges together at the thick end, in blocks
     * @param fan   how far they spread: 0 = all straight on, 1 = as far aside as ahead
     */
    record Bolts(int count, double reach, double wide, double fan) {}

    /** Straight through him and out of his back. The first one is the thick one. */
    static final Bolts THROUGH = new Bolts(6, 3.8, 0.36, 0.62);
    /** The part that comes back past the one who struck. */
    static final Bolts BACK = new Bolts(4, 2.5, 0.25, 0.75);
    /** Down into the ground behind him, and on over the floor. */
    static final Bolts GROUND = new Bolts(7, 2.2, 0.26, 1.0);

    /** A bundle that is seen along its way, from behind the fighter or from behind the enemy, spreads so much further: else one body hides it all. */
    static final double WIDER_ALONG_THE_VIEW = 1.0;
    /** No bolt is wider and no star larger than this share of its distance to the eyes: near ones would fill the picture. */
    static final double WIDEST_SEEN = 0.055;
    static final double LARGEST_STAR_SEEN = 0.30;
    /** A bolt that comes toward the eyes ends when it has come so far, as a share of the distance of the blow. */
    static final double COMES_NO_NEARER = 0.55;

    /** The jagged star where the fist has met him: so long, so wide, with so many points. */
    static final double STAR_LASTS = 0.10;
    static final double STAR_WIDE = 1.5;
    static final int STAR_POINTS = 11;

    /** Bolts jump from one shape to the next, so many times a second. With the game's setting against lightning flashes they hardly do. */
    static final double SHAPES_A_SECOND = 20.0;
    static final double CALM_SHAPES_A_SECOND = 4.0;

    /** So long they have their full strength. Then they wear down to the share they have when the rings open, and to the last one at the end. */
    static final double FULL_FOR = 0.18;
    static final double LEFT_AT_THE_RINGS = 0.70;
    static final double LEFT_AT_THE_END = 0.30;

    /** The torn space round the place of the blow: so long, and so many steps in which it jumps back. */
    static final double TORN_FOR = 0.25;
    static final int TORN_STEPS = 5;

    /** The trail of somebody else whom the same blow throws has so many clots, in place of the 44 behind the one it met. */
    static final int TRAIL_OF_OTHERS = 18;

    /** A Black Flash that comes so many seconds after the last one of the same fighter is smaller by a step. */
    static final double SOON_AFTER = 8.0;
    private static final double[] ONE_AFTER_ANOTHER = {1.0, 0.85, 0.7, 0.6};

    /** A share of all sizes and counts, so that several of them in one Zone do not fill the picture. @param before how many came right before it */
    static double share(int before) {
        return ONE_AFTER_ANOTHER[Math.clamp(before, 0, ONE_AFTER_ANOTHER.length - 1)];
    }

    /** How strong the bolts are now, from 1 down. @param ringsAt when the rings open @param lasts when the two are let go */
    static double strength(double seconds, double ringsAt, double lasts) {
        double full = Math.min(FULL_FOR, ringsAt * 0.5);
        if (seconds <= full) {
            return 1.0;
        }
        return seconds < ringsAt ? between(1.0, LEFT_AT_THE_RINGS, (seconds - full) / (ringsAt - full))
            : between(LEFT_AT_THE_RINGS, LEFT_AT_THE_END, (seconds - ringsAt) / (lasts - ringsAt));
    }

    /** @param wide of a bolt, in blocks @param distance of the place to the eyes */
    static double seenWide(double wide, double distance) {
        return Math.min(wide, WIDEST_SEEN * Math.max(0.0, distance));
    }

    /**
     * Which share of its way a bolt may go before it is too near to the eyes.
     *
     * @param from   distance of its beginning to the eyes
     * @param to     distance of its end
     * @param theBlow distance of the place of the blow
     */
    static double mayGo(double from, double to, double theBlow) {
        double nearest = COMES_NO_NEARER * theBlow;
        return to >= nearest || to >= from ? 1.0 : Math.clamp((from - nearest) / (from - to), 0.0, 1.0);
    }

    /** How many of a bundle are there at this strength: never none. */
    static int count(Bolts bolts, double strength) {
        return Math.max(1, (int) Math.round(bolts.count() * strength));
    }

    /** How far the picture is torn, 1 to 0, in hard steps. */
    static double torn(double seconds) {
        return seconds < 0.0 || seconds >= TORN_FOR ? 0.0 : 1.0 - Math.floor(seconds / TORN_FOR * TORN_STEPS) / TORN_STEPS;
    }

    private static double between(double from, double to, double share) {
        return from + (to - from) * Math.clamp(share, 0.0, 1.0);
    }
}
