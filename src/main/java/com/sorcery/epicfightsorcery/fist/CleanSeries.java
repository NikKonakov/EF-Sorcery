package com.sorcery.epicfightsorcery.fist;

/**
 * One player's running series of hits, the way the step Rhythm asks for it (build plan
 * {@code docs/plans/divergent-fist-v0.1.md}, block 2, rules 8 and 9): hits landed one after the
 * other with no long pause, and none taken in between.
 * <p>
 * What counts as one hit:
 * <ul>
 *   <li>One swing is one hit, however many mobs it touches: a second hit in the same game tick
 *       adds nothing, and {@link StyleLadder} does not report one that comes a tick later.</li>
 *   <li>The second impact of a punch is not a hit. The caller does not report it.</li>
 * </ul>
 * What breaks the series:
 * <ul>
 *   <li>A pause longer than the gap between two hits. The next hit then starts a new series.</li>
 *   <li>A hit taken, which means health lost. A blocked hit that takes no health does not
 *       break it; the caller reports only lost health.</li>
 * </ul>
 * Plain Java with no Minecraft import: time is the game tick the caller passes in, so
 * {@code CleanSeriesTest} can play a series without a game. It is not saved: after a relog the
 * pause is over anyway.
 */
public final class CleanSeries {

    private int hits;
    private long lastHitTick;

    /**
     * A melee hit of the player landed.
     *
     * @param tick     the game tick of the hit
     * @param gapTicks the longest pause between two hits, in ticks
     * @return how many hits the series has now, this one included
     */
    public int hit(long tick, int gapTicks) {
        if (hits > 0 && tick == lastHitTick) {
            // Another mob touched by the same swing.
            return hits;
        }
        if (hits > 0 && tick - lastHitTick > gapTicks) {
            // Too slow: the old series is over, and this hit is the first of a new one.
            hits = 0;
        }
        hits++;
        lastHitTick = tick;
        return hits;
    }

    /** The player lost health: the series is broken. */
    public void hitTaken() {
        hits = 0;
    }

    /**
     * How many hits the series is worth at {@code tick}: its count while the pause since the
     * last hit is not longer than the gap, and 0 after that.
     */
    public int hitsAt(long tick, int gapTicks) {
        return hits > 0 && tick - lastHitTick > gapTicks ? 0 : hits;
    }

    /** Forgets the series, for example when the step it counted for has opened. */
    public void reset() {
        hits = 0;
    }
}
