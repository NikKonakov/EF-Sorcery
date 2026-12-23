package com.sorcery.epicfightsorcery.client.book;

import java.util.Random;

/**
 * When the black crack splits the Style page ({@code backdrop/BlackCrack}). No Minecraft classes.
 * <p>
 * It is meant to be seen rarely (the author, 2026-12-23: it must not annoy). When the page is
 * opened, one visit in {@link #ONE_VISIT_IN} gets a crack, a few seconds in, and only one. After a
 * crack was seen there is none for {@link #REST}. A page that is closed before its crack began has
 * not used it up.
 */
final class CrackClock {

    /** Tunes how long after a crack the next one may come, in milliseconds: ten minutes. */
    static final int REST = 600_000;
    /** Tunes how many visits it takes on average, once the rest is over. */
    static final int ONE_VISIT_IN = 3;
    /** Tunes when in a visit it comes: at the earliest, and how much later at most. In milliseconds. */
    static final int EARLIEST = 2500;
    static final int SPREAD = 4000;
    /** For the tester, who does not want to wait. */
    static final int EARLIEST_WHEN_TESTING = 700;

    /** When the crack of this visit begins, or null when this visit has none. */
    private Long begins;
    /** When a crack was last seen, or null. */
    private Long seenAt;
    /** The shape of this visit's crack. */
    private long seed;

    /** @param testing true gives every visit a crack at once ({@code /sorcery debug crack}) */
    void pageOpened(long now, Random random, boolean testing) {
        this.begins = null;
        if (testing) {
            this.begins = now + EARLIEST_WHEN_TESTING;
        } else if ((this.seenAt == null || now - this.seenAt >= REST) && random.nextInt(ONE_VISIT_IN) == 0) {
            this.begins = now + EARLIEST + random.nextInt(SPREAD);
        }
        this.seed = random.nextLong();
    }

    /** Asked with every frame of the open page. @return the milliseconds since the crack began, or -1 while there is none */
    long since(long now) {
        if (this.begins == null || now < this.begins) {
            return -1;
        }
        this.seenAt = this.begins;
        return now - this.begins;
    }

    long seed() {
        return this.seed;
    }
}
