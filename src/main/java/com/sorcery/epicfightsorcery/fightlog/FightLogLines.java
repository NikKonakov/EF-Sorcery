package com.sorcery.epicfightsorcery.fightlog;

import java.util.ArrayDeque;
import java.util.List;

/**
 * The lines of the fight log that a client shows: the last {@link #KEPT}, the newest last. The
 * server sends one line at a time ({@link FightLogPayload}); nothing here is saved.
 * <p>
 * Old lines are not removed, they are drawn dimmer: after a combo the tester still wants to
 * read what happened, and the newest line must stand out from the ones before it.
 * <p>
 * Plain Java with no Minecraft import, so {@code FightLogLinesTest} can prove the counting and
 * the dimming without a game. Time is passed in, in milliseconds, for the same reason.
 */
public final class FightLogLines {

    /** Tunes how many lines the screen keeps. */
    public static final int KEPT = 8;
    /** Tunes how many of them the short view shows. */
    public static final int KEPT_SHORT = 3;
    /** The longest line the server sends, in letters. The screen cuts what does not fit its width anyway. */
    public static final int LONGEST = 120;
    /** Tunes how long a line stays at full brightness, in milliseconds. */
    public static final long FRESH_MILLIS = 5000L;
    /** Tunes how long a line takes to go from full brightness to {@link #DIMMEST}. */
    public static final long FADE_MILLIS = 3000L;
    /** Tunes how bright an old line stays, 1 = like a new one. */
    public static final float DIMMEST = 0.5F;

    /**
     * The lines of the player at this computer. Only a game client touches it: the packet's
     * handler adds, the HUD reads, both on the client's main thread. On a dedicated server it
     * stays empty.
     */
    public static final FightLogLines ON_THIS_CLIENT = new FightLogLines();

    /**
     * One line and when it arrived.
     *
     * @param text    the line as the server sent it
     * @param addedAt the clock when it arrived, in milliseconds
     */
    public record Line(String text, long addedAt) {}

    private final ArrayDeque<Line> lines = new ArrayDeque<>();

    /** Adds a line at the end; the oldest goes when there are more than {@link #KEPT}. */
    public synchronized void add(String text, long now) {
        if (text == null || text.isBlank()) {
            return;
        }
        lines.addLast(new Line(fit(text), now));
        while (lines.size() > KEPT) {
            lines.removeFirst();
        }
    }

    /** The lines, oldest first. A copy: it does not change when a line arrives. */
    public synchronized List<Line> lines() {
        return List.copyOf(lines);
    }

    /** The newest lines, oldest first, no more than this many. */
    public List<Line> lines(int most) {
        List<Line> all = lines();
        return all.subList(Math.max(0, all.size() - most), all.size());
    }

    /** Forgets every line: the player left the world. */
    public synchronized void clear() {
        lines.clear();
    }

    /** Cuts a line to {@link #LONGEST} letters. */
    public static String fit(String text) {
        return text.length() <= LONGEST ? text : text.substring(0, LONGEST - 3) + "...";
    }

    /**
     * The size the log starts at while the player has not given it one, 1 = full size: half
     * size, or the nearest size below it that keeps the letters even on this screen. The log is
     * read at a glance beside the fight, so it starts small; the arranging screen makes it larger.
     *
     * @param evenSizes the sizes at which a letter's pixels are whole screen pixels, largest
     *                  first ({@code TestPanelLayout.scalesFor})
     * @return the largest of them that is not above one half; the smallest of them when all are larger
     */
    public static float startSize(float[] evenSizes) {
        if (evenSizes == null || evenSizes.length == 0) {
            return 1.0F;
        }
        for (float size : evenSizes) {
            // The tiny amount lets 3/6 count as one half in spite of rounding.
            if (size <= 0.5F + 0.0001F) {
                return size;
            }
        }
        return evenSizes[evenSizes.length - 1];
    }

    /**
     * How bright a line of this age is drawn: 1 while it is fresh, then down to {@link #DIMMEST}
     * and never below.
     *
     * @param ageMillis milliseconds since the line arrived; a negative age (the clock was set back) counts as new
     */
    public static float brightness(long ageMillis) {
        if (ageMillis <= FRESH_MILLIS) {
            return 1.0F;
        }
        if (ageMillis >= FRESH_MILLIS + FADE_MILLIS) {
            return DIMMEST;
        }
        float faded = (ageMillis - FRESH_MILLIS) / (float) FADE_MILLIS;
        return 1.0F - faded * (1.0F - DIMMEST);
    }
}
