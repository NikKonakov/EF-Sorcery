package com.sorcery.epicfightsorcery.hint;

/**
 * When a dying Cursed mob speaks to one player, and which line it says. The rules exist so that the
 * hint stays rare: the author's word of 2026-12-23 is that it must not annoy.
 * <ul>
 *   <li>After a mob has spoken, the next {@link #QUIET_KILLS} kills are silent, whatever the dice say.</li>
 *   <li>The same line never comes twice in a row.</li>
 *   <li>The line comes {@link #SILENCE_TICKS} ticks after the death, not with the blow.</li>
 * </ul>
 * Plain Java with no Minecraft import, so {@code LastWordsStateTest} can play it without a game. One
 * per player, not saved: after a relog or a death it starts fresh.
 */
public final class LastWordsState {

    /** The texts are {@code hint.epicfight_sorcery.last_words.1} up to this number. */
    static final int LINES = 3;
    /** Tunes how many kills are silent after a mob has spoken. */
    static final int QUIET_KILLS = 3;
    /**
     * Tunes the silence between the death and the line, in ticks. The blow that kills often writes a
     * line of its own above the hotbar ({@code DivergentFist}) and would cover one that came at once.
     */
    static final int SILENCE_TICKS = 12;

    private static final int NONE = 0;

    private boolean always;
    private int quietKills;
    /** The number of the line said last, or {@link #NONE}. */
    private int lastLine = NONE;
    private int ticksLeft;

    /** The tester's switch: every kill speaks, but still never the same line twice in a row. */
    void setAlways(boolean always) {
        this.always = always;
    }

    boolean always() {
        return this.always;
    }

    /** How many more kills are silent for certain. */
    int quietKills() {
        return this.quietKills;
    }

    /**
     * The player killed a Cursed mob.
     *
     * @param chance how likely a line is, 0 to 1
     * @param roll   a random number from 0 up to, not including, 1
     * @param pick   any random whole number from 0 up; it chooses the line
     * @return true when the mob will speak
     */
    boolean killed(double chance, double roll, int pick) {
        if (this.ticksLeft > 0) {
            // Another one died a moment ago and is about to speak. They do not talk over each other.
            return false;
        }
        if (!this.always) {
            if (this.quietKills > 0) {
                this.quietKills--;
                return false;
            }
            if (roll >= chance) {
                return false;
            }
        }
        this.lastLine = nextLine(this.lastLine, pick);
        this.quietKills = QUIET_KILLS;
        this.ticksLeft = SILENCE_TICKS;
        return true;
    }

    /** Any line but the last one, each as likely as the others. */
    private static int nextLine(int last, int pick) {
        if (last == NONE) {
            return 1 + pick % LINES;
        }
        return 1 + (last + pick % (LINES - 1)) % LINES;
    }

    /** Once per tick. @return the number of the line to say now, from 1, or 0 for silence */
    int tick() {
        if (this.ticksLeft == 0 || --this.ticksLeft > 0) {
            return NONE;
        }
        return this.lastLine;
    }
}
