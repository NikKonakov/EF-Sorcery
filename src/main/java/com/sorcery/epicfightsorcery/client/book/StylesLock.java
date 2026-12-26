package com.sorcery.epicfightsorcery.client.book;

/**
 * Remembers whether the button that changes the style was closed when the player last saw it, so that its chain
 * closes and breaks before their eyes and not while the book is shut. No Minecraft classes.
 * <p>
 * It is only a picture. Whether the button can be pressed is asked anew every time.
 */
final class StylesLock {

    /** The number of the chain among those of {@link ChainMotion}: it gives the padlock its own pauses. */
    private static final int CHAIN = 1;

    /** Null until the button was looked at for the first time: then nothing moves. */
    private Boolean closed;
    /** When it closed or opened, or null when that was before the player looked. */
    private Long changedAt;

    /** As if the player had never looked. */
    void forget() {
        this.closed = null;
        this.changedAt = null;
    }

    /** The button is not on the page. When it comes, its chain runs in. */
    void isAbsent() {
        this.closed = false;
        this.changedAt = null;
    }

    /**
     * The chain at this moment, or null when there is none.
     *
     * @param closedNow true while the player carries no relic
     * @param millis    any clock that keeps running
     */
    ChainMotion motion(boolean closedNow, long millis) {
        if (this.closed == null) {
            this.closed = closedNow;
        } else if (this.closed != closedNow) {
            this.closed = closedNow;
            this.changedAt = millis;
        }
        if (closedNow) {
            return ChainMotion.at(CHAIN, this.changedAt == null ? ChainMotion.LONG_AGO : millis - this.changedAt, millis);
        }
        boolean breaks = this.changedAt != null && millis - this.changedAt < ChainMotion.BROKEN;
        return breaks ? ChainMotion.breaking(millis - this.changedAt) : null;
    }
}
