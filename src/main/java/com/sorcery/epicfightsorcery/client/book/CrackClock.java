package com.sorcery.epicfightsorcery.client.book;

import java.util.Random;

/**
 * When a black lightning strikes on the Style page ({@code window/BlackCrack}). No Minecraft classes.
 * <p>
 * The author's numbers (2026-12-23): once or twice a minute, three times at most. So the next one
 * comes {@link #SHORTEST_GAP} to {@link #LONGEST_GAP} after the last. Only the time in which the page
 * is open counts, and the rest of a gap is kept for the next visit. So many short looks into the
 * book show as few of them as one long look, and not one at each opening.
 */
final class CrackClock {

    /** Tunes the time from one strike to the next, in milliseconds. At the shortest gap three fit into a minute, never four. */
    static final int SHORTEST_GAP = 25_000;
    static final int LONGEST_GAP = 50_000;
    /** Tunes how long an opened page stays quiet at least: the player looks at it first. */
    static final int QUIET_START = 1500;

    /** For the tester, who does not want to wait. Longer than any lightning lasts. */
    static final int GAP_WHEN_TESTING = 2000;
    static final int QUIET_START_WHEN_TESTING = 400;

    private final int shortest;
    private final int longest;
    private final int quietStart;

    /** Milliseconds of open page until the next one. */
    private long left;
    private long lastLook;

    private CrackClock(int shortest, int longest, int quietStart, Random random) {
        this.shortest = shortest;
        this.longest = longest;
        this.quietStart = quietStart;
        this.left = random.nextInt(shortest); // the first one after the start of the game does not take a whole gap
    }

    static CrackClock usual(Random random) {
        return new CrackClock(SHORTEST_GAP, LONGEST_GAP, QUIET_START, random);
    }

    /** One after the other, for {@code /sorcery test lightning}. */
    static CrackClock testing(Random random) {
        return new CrackClock(GAP_WHEN_TESTING, GAP_WHEN_TESTING, QUIET_START_WHEN_TESTING, random);
    }

    void pageOpened(long now) {
        this.lastLook = now;
        this.left = Math.max(this.left, this.quietStart);
    }

    /** Asked with every frame of the open page. @return true when one strikes now */
    boolean strikes(long now, Random random) {
        this.left -= now - this.lastLook;
        this.lastLook = now;
        if (this.left > 0) {
            return false;
        }
        this.left = this.shortest + random.nextInt(this.longest - this.shortest + 1);
        return true;
    }
}
