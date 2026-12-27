package com.sorcery.epicfightsorcery.special;

/**
 * The Brawler's glide in the Zone ({@link ZoneGlide}) as plain arithmetic: the moments of its clip, how long he stands and charges, and how fast he turns
 * while he glides. Plain Java without a Minecraft import, so {@code ZoneGlideRulesTest} proves it without the game.
 */
public final class ZoneGlideRules {
    private ZoneGlideRules() {}

    // Seconds in the clip.
    /** The right foot stamps in front of him. */
    public static final float STAMPS = 0.500F;
    /** He hardly moves between these two: this part alone is played slower or faster. */
    public static final float STANDS_FROM = 0.610F;
    public static final float STANDS_UNTIL = 1.460F;
    /** The right leg stretches and drives him off. From here on he glides. */
    public static final float BURSTS = 1.550F;
    /** The last picture of the glide. */
    public static final float ENDS = 2.350F;
    /** The last picture in which the blow may still take over by itself, a tick and a hair before the clip would be over. */
    public static final float STRIKES_AT_LAST = ENDS - 0.053F;

    /** Until this moment of the clip of the slide he still runs: his left foot lets go of the floor right after it. */
    static final float SLIDE_STILL_RUNS = 0.500F;

    /** However short the setting, the stance is seen for a moment. */
    static final float SHORTEST_STANCE = 0.10F;

    /**
     * Seconds of the stance.
     *
     * @param windUp seconds from the press to the burst, as set
     * @param drawn  the same as drawn
     */
    static float stands(float windUp, float drawn) {
        return Math.max(SHORTEST_STANCE, windUp - (drawn - (STANDS_UNTIL - STANDS_FROM)));
    }

    /**
     * How fast the clip has to run before the burst.
     *
     * @param from   the moment of the clip
     * @param tick   real seconds from then on
     * @param stands seconds of the stance ({@link #stands})
     * @return seconds of the clip for each real one; a tick at the border of the stance lies in both speeds
     */
    static float speed(float from, float tick, float stands) {
        float slow = (STANDS_UNTIL - STANDS_FROM) / stands;
        float time = from;
        float left = tick;
        if (time < STANDS_FROM) {
            float until = Math.min(left, STANDS_FROM - time);
            time += until;
            left -= until;
        }
        if (left > 0.0F && time < STANDS_UNTIL) {
            float until = Math.min(left, (STANDS_UNTIL - time) / slow);
            time += until * slow;
            left -= until;
        }
        return (time + left - from) / tick;
    }

    /**
     * The yaw of the body a tick later, in degrees.
     *
     * @param now  where it faces
     * @param to   where the player looks
     * @param most degrees in this tick at most
     */
    static float turned(float now, float to, float most) {
        float degrees = (to - now) % 360.0F;
        degrees = degrees >= 180.0F ? degrees - 360.0F : degrees < -180.0F ? degrees + 360.0F : degrees;
        return now + Math.clamp(degrees, -most, most);
    }

    /** Ticks from the press until its blow is over at the latest, for the question whether the Zone lasts for it. */
    static int ticks(float seconds) {
        return (int) Math.ceil(seconds * 20.0F - 0.001F);
    }
}
