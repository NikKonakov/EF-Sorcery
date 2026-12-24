package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.data.StyleStep;

/**
 * Sees from the Focus alone what is happening to it: it is being charged, or a blow has just
 * taken a piece. The client gets no message about either; it only sees the number change.
 * The same goes for the step of the style ladder.
 * <p>
 * Plain arithmetic on the time it is given, so a unit test can play a fight through it.
 */
public final class EnergyMotion {

    /** The Focus counts as charging this long after it last grew: a little more than the gap between two updates. */
    static final long CHARGING_MILLIS = 300L;
    /** A smaller drop is the slow leak of a charged Focus (2% per second), not a blow. */
    static final float SMALLEST_BLOW = 0.06F;
    /** Tunes how long the spent piece stands white, and how long it takes in all to melt away. */
    static final long WHITE_MILLIS = 120L;
    static final long BLOW_MILLIS = 500L;
    /** After such a gap (the display was hidden, for example) the old number says nothing. */
    static final long FORGET_MILLIS = 1000L;

    /** Tunes how long the sign of the step shines after the step changed. */
    static final long STEP_NEWS_MILLIS = 900L;

    private float focus;
    private long seenAt = Long.MIN_VALUE;
    private long grewAt = Long.MIN_VALUE;
    private long blowAt = Long.MIN_VALUE;
    private float blowFrom;
    /** Null until a step was seen. */
    private StyleStep step;
    private long stepChangedAt = Long.MIN_VALUE;

    /**
     * What the display shows of it.
     *
     * @param charging  the Focus is growing right now. Usually that is the Charge key; a stance taken
     *                  or a blow given back also looks like it for a moment
     * @param flash     a blow landed a moment ago: the spent piece is still white
     * @param spentUpTo the spent piece reaches from the Focus up to here, 0 to 1; not above the Focus when there is none
     * @param fading    how far the spent piece has faded, 0 to 1
     */
    public record Now(boolean charging, boolean flash, float spentUpTo, float fading) {
    }

    /** The Focus belongs to another player object now, as after a respawn: the next number starts fresh. */
    public void forget() {
        this.seenAt = Long.MIN_VALUE;
        this.step = null;
        this.stepChangedAt = Long.MIN_VALUE;
    }

    /** Tells it the step of this frame, and gives how new it is: 1 when it changed just now, then falling to 0. */
    public float stepNews(StyleStep newStep, long millis) {
        if (this.step != null && this.step != newStep) {
            this.stepChangedAt = millis;
        }
        this.step = newStep;
        if (this.stepChangedAt == Long.MIN_VALUE || millis < this.stepChangedAt) {
            return 0.0F;
        }
        return Math.max(0.0F, 1.0F - (millis - this.stepChangedAt) / (float) STEP_NEWS_MILLIS);
    }

    /** Tells it the Focus of this frame. Asked every frame; the same number twice changes nothing. */
    public Now update(float newFocus, long millis) {
        boolean known = this.seenAt != Long.MIN_VALUE && millis - this.seenAt <= FORGET_MILLIS && millis >= this.seenAt;
        if (!known) {
            this.grewAt = Long.MIN_VALUE;
            this.blowAt = Long.MIN_VALUE;
        } else if (newFocus > this.focus) {
            this.grewAt = millis;
        } else if (this.focus - newFocus >= SMALLEST_BLOW) {
            this.blowAt = millis;
            this.blowFrom = this.focus;
            this.grewAt = Long.MIN_VALUE;
        }
        this.focus = newFocus;
        this.seenAt = millis;
        return this.at(millis);
    }

    private Now at(long millis) {
        boolean charging = this.grewAt != Long.MIN_VALUE && millis - this.grewAt < CHARGING_MILLIS;
        long since = this.blowAt == Long.MIN_VALUE ? BLOW_MILLIS : millis - this.blowAt;
        if (since >= BLOW_MILLIS || this.blowFrom <= this.focus) {
            return new Now(charging, false, this.focus, 1.0F);
        }
        if (since < WHITE_MILLIS) {
            return new Now(charging, true, this.blowFrom, 0.0F);
        }
        float fading = (since - WHITE_MILLIS) / (float) (BLOW_MILLIS - WHITE_MILLIS);
        // Slow at first, then fast: the piece is seen before it goes.
        float upTo = this.focus + (this.blowFrom - this.focus) * (1.0F - fading * fading);
        return new Now(charging, false, upTo, fading);
    }
}
