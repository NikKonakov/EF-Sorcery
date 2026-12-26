package com.sorcery.epicfightsorcery.special;

/**
 * The part of a clip in which nothing gets at him (the author, Dec 26: some attacks have a second phase, "it must not be possible to
 * break it off, and it is to play to its end for sure; that is, he is invulnerable in it"). No damage, no stun and no push, until the clip's
 * last blow has landed or gone past. Never in the first part, in the ending of a miss, or after the last blow.
 * <p>
 * Each clip names its own once, in {@code registry/SorcerySpecials}; {@link SpecialProtection#isUntouchable} asks. Plain Java with no Minecraft
 * import, so {@code UntouchableTest} proves the rule.
 *
 * @param from      seconds in the clip from which it may hold
 * @param once      what has to have happened first
 * @param toItsEnd  the next blow is in another clip: it holds until this one is over, also after its own blow has landed
 */
public record Untouchable(float from, Once once, boolean toItsEnd) {

    /** What makes the second part of a special. */
    public enum Once {
        /** The clip is played only after the first part has worked. */
        IT_PLAYS,
        /** A blow of this same clip has landed. */
        A_BLOW_LANDED,
        /** The clip can also be the first part: only when a blow of the clip before it has landed. */
        THE_PART_BEFORE_HIT,
        /** Somebody stands in front of him to strike at. */
        SOMEBODY_IS_THERE
    }

    /** The whole clip is a second part. */
    public static final Untouchable ALL_OF_IT = new Untouchable(0.0F, Once.IT_PLAYS, false);
    /** Several blows in one clip: from the first one that lands. */
    public static final Untouchable AFTER_ITS_FIRST_BLOW = new Untouchable(0.0F, Once.A_BLOW_LANDED, false);
    /** Its blow holds the enemy for the next clip. */
    public static final Untouchable UNTIL_THE_NEXT_CLIP = new Untouchable(0.0F, Once.A_BLOW_LANDED, true);
    public static final Untouchable WHEN_THE_PART_BEFORE_HIT = new Untouchable(0.0F, Once.THE_PART_BEFORE_HIT, false);

    public static Untouchable withSomebodyThereFrom(float seconds) {
        return new Untouchable(seconds, Once.SOMEBODY_IS_THERE, false);
    }

    /**
     * How the move stands.
     *
     * @param hits          blows that have landed since this clip began
     * @param hitsBefore    blows that landed in the parts before
     * @param lastBlowDone  the clip's last blow has landed
     * @param somebodyThere somebody was in front of him when it mattered
     */
    public record State(int hits, int hitsBefore, boolean lastBlowDone, boolean somebodyThere) {}

    /**
     * @param time      seconds in the clip; negative = another one plays
     * @param lastBlow  seconds in the clip at which the window of its last blow closes
     */
    public boolean holdsAt(float time, float lastBlow, State state) {
        if (time < 0.0F || time < from || !toItsEnd && (state.lastBlowDone() || time >= lastBlow)) {
            return false;
        }
        return switch (once) {
            case IT_PLAYS -> true;
            case A_BLOW_LANDED -> state.hits() > 0;
            case THE_PART_BEFORE_HIT -> state.hitsBefore() > 0;
            case SOMEBODY_IS_THERE -> state.somebodyThere();
        };
    }
}
