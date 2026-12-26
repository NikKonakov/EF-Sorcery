package com.sorcery.epicfightsorcery.client.hud;

/**
 * How fast energy is spent, for the fire of the energy ({@link EnergyFire#burn}). Two things count: the piece of the
 * Focus that a blow took, and the cursed energy itself where its number falls, at once or in a quick drain. In this
 * version only blows spend anything.
 */
final class BlowEffort {

    /** Tunes the flame of the smallest piece; a whole Focus gives 1. */
    static final float SMALLEST = 0.3F;
    /** Tunes how fast the flame rises, how long it stands, and how long until it is small again. */
    static final long RISE_MILLIS = 70L;
    static final long STAND_MILLIS = 200L;
    static final long SINK_MILLIS = 900L;

    /** Tunes how long spent energy keeps the fire up, and how much of the pool, spent within that time, makes it the highest. */
    private static final float BURNS_SECONDS = 0.35F;
    private static final float HIGHEST_FROM = 0.14F;

    private float effort;
    private long at = Long.MIN_VALUE;
    private boolean flash;
    private float energy;
    private float burning;
    private long seenAt = Long.MIN_VALUE;

    void forget() {
        this.at = Long.MIN_VALUE;
        this.flash = false;
        this.burning = 0.0F;
        this.seenAt = Long.MIN_VALUE;
    }

    /**
     * Tells it what this frame shows, and gives how high the fire burns, 0 to 1.
     *
     * @param pool how full the cursed energy is, 0 to 1
     */
    float update(EnergyMotion.Now motion, float focus, float pool, long millis) {
        if (motion.flash() && !this.flash) {
            this.spent(motion.spentUpTo() - focus, millis);
        }
        this.flash = motion.flash();
        return Math.max(this.now(millis), this.drain(pool, millis));
    }

    /** A piece at once and a quick drain both count, a refill does not. */
    private float drain(float pool, long millis) {
        boolean known = this.seenAt != Long.MIN_VALUE && millis >= this.seenAt && millis - this.seenAt <= EnergyMotion.FORGET_MILLIS;
        this.burning = !known ? 0.0F
            : this.burning * (float) Math.exp((this.seenAt - millis) / (1000.0 * BURNS_SECONDS)) + Math.max(0.0F, this.energy - pool);
        this.energy = pool;
        this.seenAt = millis;
        return Math.min(1.0F, this.burning / HIGHEST_FROM);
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
