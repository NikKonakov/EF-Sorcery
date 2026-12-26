package com.sorcery.epicfightsorcery.client.hud;

/**
 * How much energy a blow has just cost, for the flame under the energy bar (the author, Dec 26: "small when little is
 * spent, bright when much is"). Nothing spends cursed energy yet, so the piece of the Focus that a blow took is the
 * measure. Whatever spends the energy itself later calls {@link #spent} with its share, and the flame needs no change.
 */
final class BlowEffort {

    /** Tunes the flame of the smallest piece; a whole Focus gives 1. */
    static final float SMALLEST = 0.3F;
    /** Tunes how fast the flame rises, how long it stands, and how long until it is small again. */
    static final long RISE_MILLIS = 70L;
    static final long STAND_MILLIS = 200L;
    static final long SINK_MILLIS = 900L;

    private float effort;
    private long at = Long.MIN_VALUE;
    private boolean flash;

    void forget() {
        this.at = Long.MIN_VALUE;
        this.flash = false;
    }

    /** Tells it what the Focus does in this frame, and gives how high the flame burns, 0 to 1. */
    float update(EnergyMotion.Now motion, float focus, long millis) {
        if (motion.flash() && !this.flash) {
            this.spent(motion.spentUpTo() - focus, millis);
        }
        this.flash = motion.flash();
        return this.now(millis);
    }

    /** @param share how much was spent at once, 1 = as much as there can be */
    void spent(float share, long millis) {
        this.effort = Math.max(this.now(millis), Math.min(1.0F, SMALLEST + (1.0F - SMALLEST) * share));
        this.at = millis;
    }

    private float now(long millis) {
        if (this.at == Long.MIN_VALUE || millis < this.at || millis - this.at >= SINK_MILLIS) {
            return 0.0F;
        }
        long since = millis - this.at;
        if (since < STAND_MILLIS) {
            return this.effort * Math.min(1.0F, 0.3F + 0.7F * since / RISE_MILLIS);
        }
        float sunk = (since - STAND_MILLIS) / (float) (SINK_MILLIS - STAND_MILLIS);
        // Fast at first, then slower, as a fire that gets nothing more.
        return this.effort * (1.0F - sunk) * (1.0F - sunk);
    }
}
