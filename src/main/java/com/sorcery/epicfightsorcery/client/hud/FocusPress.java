package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.energy.focus.FocusSigns;

/**
 * What the energy key does to the display (the author: "the interface shows not only an amount
 * but also a state"). The key is on and a blow is ready: the Focus is activated, and stays so until the
 * blow or the key ends it. The key came on and no blow is ready: that press is refused for a moment. And
 * after a punch with energy its second impact is on its way.
 * <p>
 * Plain arithmetic on the time it is given, so a unit test can play a fight through it.
 */
final class FocusPress {

    /** Tunes how long a refused press is shown. */
    static final long REFUSED_MILLIS = 700L;
    /** The blow and the end of the key reach this computer in either order, at most this far apart. */
    static final long BLOW_AFTER_KEY_MILLIS = 300L;
    private static final long NEVER = Long.MIN_VALUE;

    private boolean keyOn;
    private long armedAt = NEVER;
    private long refusedAt = NEVER;
    private long lastArmedAt = NEVER;
    private boolean blow;
    private long flyingFrom = NEVER;
    private long flyingUntil = NEVER;

    /**
     * @param armed   seconds since the Focus was activated, below 0 while it is not
     * @param refused seconds since a press that the Focus was too low for, below 0 when that is over
     * @param flying  how much of the way the second impact of the last punch still has before it, 1 to 0
     * @param needed  while something is refused: what the Focus would have had to hold for it, 0 to 1; 0 = the price of a blow
     */
    record Now(float armed, float refused, float flying, float needed) {
        static final Now NOTHING = new Now(-1.0F, -1.0F, 0.0F);

        Now(float armed, float refused, float flying) {
            this(armed, refused, flying, 0.0F);
        }

        /** The same, and a part of a special has not come for want of Focus. @param signs what the server said */
        Now with(FocusSigns signs, long millis) {
            float seconds = signs.secondsShort(millis);
            return seconds < 0.0F ? this : new Now(this.armed, seconds, this.flying, signs.neededAMomentAgo(millis));
        }
    }

    /** The player at this computer is another object now, as after a respawn. */
    void forget() {
        this.keyOn = false;
        this.armedAt = NEVER;
        this.refusedAt = NEVER;
        this.lastArmedAt = NEVER;
        this.blow = false;
        this.flyingUntil = NEVER;
    }

    /**
     * Tells it how things stand in this frame.
     *
     * @param key   the energy key is shown as on ({@code energy/focus/FocusSigns.showsKeyOn})
     * @param ready the Focus pays for one
     * @param blow  a blow took a piece of the Focus just now; it may stay true for some frames
     * @param secondImpactSeconds how long after that blow its second impact lands, 0 when it has none
     */
    Now update(boolean key, boolean ready, boolean blow, float secondImpactSeconds, long millis) {
        if (blow && !this.blow && this.lastArmedAt != NEVER && millis - this.lastArmedAt <= BLOW_AFTER_KEY_MILLIS) {
            this.flyingFrom = millis;
            this.flyingUntil = millis + (long) (secondImpactSeconds * 1000.0F);
        }
        this.blow = blow;
        if (key && ready) {
            this.armedAt = this.armedAt == NEVER ? millis : this.armedAt;
            this.refusedAt = NEVER;
            this.lastArmedAt = millis;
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
        return new Now(since(this.armedAt, millis), since(this.refusedAt, millis), this.flying(millis));
    }

    private float flying(long millis) {
        return this.flyingUntil == NEVER || millis < this.flyingFrom || millis >= this.flyingUntil ? 0.0F
            : (this.flyingUntil - millis) / (float) (this.flyingUntil - this.flyingFrom);
    }

    private static float since(long moment, long millis) {
        return moment == NEVER ? -1.0F : Math.max(0.0F, (millis - moment) / 1000.0F);
    }
}
