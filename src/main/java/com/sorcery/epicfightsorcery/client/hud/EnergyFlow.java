package com.sorcery.epicfightsorcery.client.hud;

/**
 * Sees from the cursed energy alone that a piece of it came or went. The client gets no message about either; it
 * only sees the number change. A slow refill, a little every tick, is neither: it only moves the level.
 * <p>
 * Plain arithmetic on the time it is given, so a unit test can play a fight through it.
 */
final class EnergyFlow {

    /** A smaller step is the slow refill, not a piece. */
    static final float SMALLEST_PIECE = 0.02F;
    /** Tunes how long a piece takes to flow in, and how long it stays light after that. */
    static final long FLOW_MILLIS = 350L;
    static final long LIGHT_MILLIS = 900L;
    /** Tunes how long a spent piece burns. */
    static final long BURN_MILLIS = 800L;
    private static final long NEVER = Long.MIN_VALUE;

    private float share;
    private long seenAt = NEVER;
    private long cameAt = NEVER;
    private float cameFrom;
    private long wentAt = NEVER;
    private float wentFrom;
    private long fullAt = NEVER;

    /**
     * @param level     where the fill ends now, 0 to 1. While a piece flows in it is still on its way to the true amount
     * @param lightFrom the new piece reaches from here to the level
     * @param light     how bright the new piece still is, 1 to 0
     * @param burnsTo   the spent piece reaches from the level to here; not above the level when there is none
     * @param burnt     how much of the spent piece has burnt, 0 to 1
     * @param full      seconds since the pool became full, below 0 while it is not
     */
    record Now(float level, float lightFrom, float light, float burnsTo, float burnt, float full) {
        /** Nothing has happened for long. */
        static Now still(float share) {
            return new Now(share, share, 0.0F, share, 1.0F, share >= 1.0F ? 60.0F : -1.0F);
        }
    }

    void forget() {
        this.seenAt = NEVER;
        this.cameAt = NEVER;
        this.wentAt = NEVER;
        this.fullAt = NEVER;
    }

    /** Tells it how full the pool is in this frame, 0 to 1. */
    Now update(float newShare, long millis) {
        boolean known = this.seenAt != NEVER && millis >= this.seenAt && millis - this.seenAt <= EnergyMotion.FORGET_MILLIS;
        if (!known) {
            this.forget();
        } else if (newShare - this.share >= SMALLEST_PIECE) {
            // A second piece while the first still flows: they are one.
            this.cameFrom = this.cameAt != NEVER && millis - this.cameAt < FLOW_MILLIS ? Math.min(this.cameFrom, this.share) : this.share;
            this.cameAt = millis;
            this.wentAt = NEVER;
        } else if (this.share - newShare >= SMALLEST_PIECE) {
            this.wentFrom = this.wentAt != NEVER && millis - this.wentAt < BURN_MILLIS / 2 ? Math.max(this.wentFrom, this.share) : this.share;
            this.wentAt = millis;
            this.cameAt = NEVER;
        }
        if (newShare < 1.0F) {
            this.fullAt = NEVER;
        } else if (this.fullAt == NEVER) {
            // A pool that was full before anybody looked does not flash. One that a piece fills does when the piece is in.
            this.fullAt = !known ? millis - 60_000L : this.cameAt == millis ? millis + FLOW_MILLIS : millis;
        }
        this.share = newShare;
        this.seenAt = millis;
        float full = this.fullAt == NEVER || millis < this.fullAt ? -1.0F : (millis - this.fullAt) / 1000.0F;
        if (this.cameAt != NEVER && millis - this.cameAt < LIGHT_MILLIS && this.cameFrom < newShare) {
            float flowed = Math.min(1.0F, (millis - this.cameAt) / (float) FLOW_MILLIS);
            // Fast at first, then slower: it arrives, it does not jump.
            float eased = 1.0F - (1.0F - flowed) * (1.0F - flowed);
            float light = 1.0F - Math.max(0.0F, (millis - this.cameAt - FLOW_MILLIS) / (float) (LIGHT_MILLIS - FLOW_MILLIS));
            return new Now(this.cameFrom + (newShare - this.cameFrom) * eased, this.cameFrom, light, newShare, 1.0F, full);
        }
        if (this.wentAt != NEVER && millis - this.wentAt < BURN_MILLIS && this.wentFrom > newShare) {
            return new Now(newShare, newShare, 0.0F, this.wentFrom, (millis - this.wentAt) / (float) BURN_MILLIS, full);
        }
        return new Now(newShare, newShare, 0.0F, newShare, 1.0F, full);
    }
}
