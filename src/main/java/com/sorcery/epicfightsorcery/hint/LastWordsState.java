package com.sorcery.epicfightsorcery.hint;

/**
 * When a dying Cursed mob speaks to one player, and which line it says. The rules exist so that the
 * hint stays rare: the author's word of 2026-12-23 is that it must not annoy.
 * <ul>
 *   <li>After a mob has spoken, none speaks for {@link #REST_TICKS}. The rest is counted in time and
 *       not in kills: Cursed mobs are very rare in the open world and common at a spawner.</li>
 *   <li>The same line never comes twice in a row.</li>
 *   <li>The line comes {@link #SILENCE_TICKS} after the death, and waits for a second impact of the
 *       player that is still on its way: that one writes about the fight in the same place, above the
 *       hotbar, and a decoration must not wipe it away.</li>
 * </ul>
 * Plain Java with no Minecraft import, so {@code LastWordsStateTest} can play it without a game. One
 * per player and not saved: it starts fresh after a relog, a death or the way back from the End.
 */
public final class LastWordsState {

    /** The texts are {@code hint.epicfight_sorcery.last_words.1} up to this number. */
    static final int LINES = 3;
    /** Tunes how long no mob speaks after one has spoken: ten minutes, at 20 ticks a second. */
    static final int REST_TICKS = 10 * 60 * 20;
    /** Tunes the silence before the line, after the death and after the last second impact: a second and a half. */
    static final int SILENCE_TICKS = 30;
    /** A line that could not be said within this time after the death is dropped: nobody would know whose it is. */
    static final int TOO_LATE_TICKS = 160;

    private static final int NONE = 0;

    private boolean always;
    /** The number of the line said last, or {@link #NONE}. */
    private int lastLine = NONE;
    private int restLeft;
    /** The line a mob is about to say, or {@link #NONE}. */
    private int nextLine = NONE;
    private int silenceLeft;
    private int sinceDeath;

    /** The tester's switch: every kill speaks, but still never the same line twice in a row. */
    void setAlways(boolean always) {
        this.always = always;
    }

    boolean always() {
        return this.always;
    }

    /** True from the death of a mob that speaks until its line is said. */
    boolean aboutToSpeak() {
        return this.nextLine != NONE;
    }

    /** For how many more ticks no mob speaks. */
    int restLeft() {
        return this.restLeft;
    }

    /**
     * The player killed a Cursed mob.
     *
     * @param chance how likely a line is when the rest is over, 0 to 1
     * @param roll   a random number from 0 up to, not including, 1
     * @param pick   any random whole number from 0 up; it chooses the line
     */
    void killed(double chance, double roll, int pick) {
        // Another one that died a moment ago and is about to speak is not talked over.
        if (this.aboutToSpeak() || !this.always && (this.restLeft > 0 || roll >= chance)) {
            return;
        }
        // Any line but the last one, each as likely as the others.
        this.nextLine = this.lastLine == NONE ? 1 + pick % LINES : 1 + (this.lastLine + pick % (LINES - 1)) % LINES;
        this.silenceLeft = SILENCE_TICKS;
        this.sinceDeath = 0;
    }

    /**
     * Once per tick.
     *
     * @param impactOnItsWay true while a second impact of the player has not landed yet
     * @return the number of the line to say now, from 1, or 0 for silence
     */
    int tick(boolean impactOnItsWay) {
        if (this.restLeft > 0) {
            this.restLeft--;
        }
        if (!this.aboutToSpeak()) {
            return NONE;
        }
        if (++this.sinceDeath > TOO_LATE_TICKS) {
            this.nextLine = NONE;
            return NONE;
        }
        if (impactOnItsWay) {
            this.silenceLeft = SILENCE_TICKS;
            return NONE;
        }
        if (--this.silenceLeft > 0) {
            return NONE;
        }
        this.lastLine = this.nextLine;
        this.nextLine = NONE;
        this.restLeft = REST_TICKS;
        return this.lastLine;
    }
}
