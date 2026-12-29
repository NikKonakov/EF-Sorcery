package com.sorcery.epicfightsorcery.combat.special;

/**
 * The arithmetic of the strengthened specials ({@link StrengthenedForm}): until when a press still counts, and how the price is split. Plain Java
 * without a Minecraft import, so {@code StrengthenedRulesTest} proves it without the game.
 */
public final class StrengthenedRules {
    private StrengthenedRules() {}

    /** Not since anything: no blow has landed yet. */
    public static final long NEVER = -1L;
    private static final int TICKS_PER_SECOND = 20;

    /** What a special is for the Focus ({@link WhenFocusCounts}). */
    public enum Kind {
        /** He can prepare for it: only at its start. */
        SLOW,
        /** Short, or it comes in the middle of a series, where nobody can prepare: until its blow lands. */
        FAST,
        /** Until its blow for the move, after it for the follow-up. */
        WITH_A_FOLLOW_UP,
        /** A stance: as long as he waits. */
        WAITS
    }

    /** The start of a slow move is never shorter than this, or nobody could react to it. */
    static final double SHORTEST_START_SECONDS = 0.25;

    /**
     * @param windUpSeconds of this move
     * @param slowFrom      from this wind-up on a move is slow, unless it comes in a series
     */
    public static Kind kindOf(SpecialMove move, double windUpSeconds, double slowFrom) {
        return switch (move) {
            case AXE_KICK, BACK_KICK, RISING_UPPERCUT, LIVER_BLOW, KNEE_UP, AIR_KICK, CHASE_OFF, CHASE_START, CHASE_FORWARD, CHASE_UP, CHASE_DOWN, CHASE_STORM -> Kind.WITH_A_FOLLOW_UP;
            case ANSWER_STANCE, COUNTER_BARRAGE, BRACE_ANSWER -> Kind.WAITS;
            // The author, of the Hammer: "it is in the series".
            case RETURN_BLOW, HAMMER, SHOULDER_SHOVE, SIDE_SWEEP, CHASE_ROUND, CHASE_HEADBUTT -> Kind.FAST;
            default -> windUpSeconds >= slowFrom ? Kind.SLOW : Kind.FAST;
        };
    }

    /** Ticks from its beginning in which a slow move takes Focus. @param share the part of its wind-up */
    public static long ticksOfTheStart(double windUpSeconds, double share) {
        return Math.round(Math.max(SHORTEST_START_SECONDS, windUpSeconds * share) * TICKS_PER_SECOND);
    }

    /** Does a press in this tick still count for a blow that landed then? @param landedAt game time of the blow, or {@link #NEVER} */
    public static boolean isInTime(long now, long landedAt, double lateSeconds) {
        return landedAt != NEVER && now >= landedAt && now - landedAt <= Math.round(lateSeconds * TICKS_PER_SECOND);
    }

    /** Ticks from now until what follows a blow by so much, also after a press that came late. Never in this very tick. */
    public static int ticksLeft(int delay, long now, long landedAt) {
        return (int) Math.max(1L, delay - Math.max(0L, now - landedAt));
    }

    /** Blocks to each side of its line to which the burst of the Final Blow reaches, so many blocks behind the enemy: half a block at him, and wider and wider. */
    public static double halfWidthOfTheBurst(double along, double length, double widest) {
        double done = length > 0.0 ? Math.min(1.0, Math.max(0.0, along / length)) : 1.0;
        return (1.0 + (Math.max(1.0, widest) - 1.0) * done) / 2.0;
    }

    /**
     * Does that burst meet somebody? Whoever is only brushed is met too.
     *
     * @param along  blocks behind the enemy, along the way of the fist; below 0 is on the player's side
     * @param aside  blocks beside that line
     * @param radius half the width of his body
     */
    public static boolean isInTheBurst(double along, double aside, double radius, double length, double widest) {
        return along > 0.0 && along - radius <= length && aside - radius <= halfWidthOfTheBurst(along, length, widest);
    }

    /**
     * The picture in which somebody is by now whom a kick has sent off, in seconds of the clip of his flight: he hangs folded over the leg until the impact
     * is over, however long that takes, and then flies.
     *
     * @param since  seconds since the kick met him
     * @param impact seconds the impact lasts
     * @param folded seconds of the clip in which he hangs there
     */
    public static float kickedOff(float since, float impact, float folded) {
        return since < impact ? folded * Math.max(0.0F, since) / impact : folded + since - impact;
    }

    /**
     * The part of the price that a blow of Return Blow takes and its echo carries: each of the first two the same, the last one the rest.
     *
     * @param blow 0, 1 or 2
     * @param jab  the part of one of the first two, 0 to 0.5
     */
    public static float echoPart(int blow, float jab) {
        float each = Math.min(0.5F, Math.max(0.0F, jab));
        return blow < 2 ? each : 1.0F - 2.0F * each;
    }
}
