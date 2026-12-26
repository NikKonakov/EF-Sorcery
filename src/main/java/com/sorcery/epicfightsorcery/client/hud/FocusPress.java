package com.sorcery.epicfightsorcery.client.hud;

/**
 * What the energy key does to the display (the author, Dec 26: "the interface shows not only an amount
 * but also a state"). The key is on and a blow is ready: the Focus is activated, and stays so until the
 * blow or the key ends it. The key came on and no blow is ready: that press is refused for a moment.
 * <p>
 * Plain arithmetic on the time it is given, so a unit test can play a fight through it.
 */
final class FocusPress {

    /** Tunes how long a refused press is shown. */
    static final long REFUSED_MILLIS = 700L;
    private static final long NEVER = Long.MIN_VALUE;

    private boolean keyOn;
    private long armedAt = NEVER;
    private long refusedAt = NEVER;

    /**
     * @param armed   seconds since the Focus was activated, below 0 while it is not
     * @param refused seconds since a press that the Focus was too low for, below 0 when that is over
     */
    record Now(float armed, float refused) {
        static final Now NOTHING = new Now(-1.0F, -1.0F);
    }

    /** The player at this computer is another object now, as after a respawn. */
    void forget() {
        this.keyOn = false;
        this.armedAt = NEVER;
        this.refusedAt = NEVER;
    }

    /**
     * Tells it how things stand in this frame.
     *
     * @param key   the next blow asks for energy
     * @param ready the Focus pays for one
     */
    Now update(boolean key, boolean ready, long millis) {
        if (key && ready) {
            this.armedAt = this.armedAt == NEVER ? millis : this.armedAt;
            this.refusedAt = NEVER;
        } else {
            this.armedAt = NEVER;
            // Only the press itself: a key that is held through the last blow has not been refused.
            if (key && !this.keyOn) {
                this.refusedAt = millis;
            }
        }
        this.keyOn = key;
        if (this.refusedAt != NEVER && (millis < this.refusedAt || millis - this.refusedAt >= REFUSED_MILLIS)) {
            this.refusedAt = NEVER;
        }
        return new Now(since(this.armedAt, millis), since(this.refusedAt, millis));
    }

    private static float since(long moment, long millis) {
        return moment == NEVER ? -1.0F : Math.max(0.0F, (millis - moment) / 1000.0F);
    }
}
