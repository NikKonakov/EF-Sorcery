package com.sorcery.epicfightsorcery.fist;

/**
 * How long a click for the next punch is remembered while a hit of the ground combo still runs.
 * <p>
 * Epic Fight remembers a click it cannot use yet for 8 ticks (0.4 seconds) and then drops it. Its own
 * fists strike faster than that. Braced takes up to a second for a hit, so a click in the first half of
 * a hit was lost and the series stopped. A click made during one of the mod's ground hits is therefore
 * kept until the moment the next hit may start.
 * <p>
 * Plain Java without a Minecraft import, so {@code KeptClickTest} proves it without the game.
 */
public final class KeptClick {
    private KeptClick() {}

    private static final float TICKS_PER_SECOND = 20.0F;

    /** The clip's clock moves once a tick, and the click is tried once a tick: a little room for both. */
    private static final int SPARE_TICKS = 3;

    /** Never longer than two seconds, whatever an attack speed near zero would ask for. */
    private static final int MOST_TICKS = 40;

    /**
     * @param clipSecondsLeft seconds on the clip's own timeline until the next hit may start
     * @param playSpeed       how fast the clip runs; 1 = as drawn
     * @param epicFightsTicks what Epic Fight would do. The answer is never less.
     */
    public static int ticks(float clipSecondsLeft, float playSpeed, int epicFightsTicks) {
        if (!(clipSecondsLeft > 0.0F) || !(playSpeed > 0.0F)) {
            return epicFightsTicks;
        }
        double wait = Math.ceil(clipSecondsLeft / playSpeed * TICKS_PER_SECOND) + SPARE_TICKS;
        return Math.max(epicFightsTicks, (int) Math.min(wait, MOST_TICKS));
    }
}
