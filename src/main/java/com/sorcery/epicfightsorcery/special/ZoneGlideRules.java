package com.sorcery.epicfightsorcery.special;

/**
 * The Brawler's glide in the Zone ({@link ZoneGlide}) as plain arithmetic: the moments of its clip and how fast he turns while he glides.
 * How long he stands and charges is in {@link StancePace}. Plain Java without a Minecraft import, so {@code ZoneGlideRulesTest} proves it without the game.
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
    static final StancePace STANCE = new StancePace(STANDS_FROM, STANDS_UNTIL, BURSTS);
    /** The last picture of the glide. */
    public static final float ENDS = 2.350F;
    /** Blocks between these two moments, as drawn. How many it really is says {@code strengthened.glideBlocks}. */
    public static final float DRAWN_BLOCKS = 10.38F;
    /** The last picture in which the blow may still take over by itself, a tick and a hair before the clip would be over. */
    public static final float STRIKES_AT_LAST = ENDS - 0.053F;

    /**
     * How far the glide takes him between two moments of the clip: from the burst on longer or shorter steps than drawn, in the same time.
     *
     * @param drawn  blocks as drawn
     * @param until  the later moment, in seconds
     * @param blocks the whole way from the burst to the last picture
     */
    static float stretched(float drawn, float until, double blocks) {
        return until <= BURSTS ? drawn : (float) (drawn * blocks / DRAWN_BLOCKS);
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
}
