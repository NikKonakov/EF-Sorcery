package com.sorcery.epicfightsorcery.energy.skills;

/**
 * The flight of a shot that a parry with energy sends back ({@link Ricochet}), as plain Java, so that {@code RicochetRulesTest} proves without the
 * game that it arrives.
 */
public final class RicochetRules {
    private RicochetRules() {}

    /** The game's air: what an arrow or a snowball keeps of its speed from one tick to the next. */
    static final double KEEPS = 0.99;
    /** Ticks between two flights that are tried, and the longest one: four seconds. */
    private static final double TRIES_EVERY = 0.05;
    private static final double LONGEST = 80.0;
    /** An arrow from a fully drawn bow, in blocks a tick: no flight begins to be tried later than that of one. */
    private static final double FAST = 3.0;

    /**
     * How a shot starts, in blocks a tick.
     *
     * @param over  along the floor
     * @param up    upward
     * @param ticks when it is there
     */
    public record Start(double over, double up, double ticks) {
        double speed() {
            return Math.hypot(this.over, this.up);
        }
    }

    /**
     * The flattest way to a place that needs no more than this speed. A shot too slow to get there starts as slowly as one that does.
     *
     * @param over    blocks to the place along the floor
     * @param up      blocks it lies higher; below 0 lower
     * @param speed   blocks a tick the shot has
     * @param gravity blocks a tick it loses upward in each tick
     */
    public static Start to(double over, double up, double speed, double gravity) {
        Start slowest = null;
        for (double ticks = Math.max(TRIES_EVERY, Math.hypot(over, up) / Math.max(speed, FAST)); ticks <= LONGEST; ticks += TRIES_EVERY) {
            Start start = in(ticks, over, up, gravity);
            if (start.speed() <= speed) {
                return start;
            }
            if (slowest == null || start.speed() < slowest.speed()) {
                slowest = start;
            }
        }
        return slowest == null ? in(LONGEST, over, up, gravity) : slowest;
    }

    /** The start that is there after so many ticks. In each tick the game moves the shot first, then slows it, then lets it fall. */
    private static Start in(double ticks, double over, double up, double gravity) {
        double goes = (1.0 - Math.pow(KEEPS, ticks)) / (1.0 - KEEPS);
        double falls = gravity * (ticks - goes) / (1.0 - KEEPS);
        return new Start(over / goes, (up + falls) / goes, ticks);
    }

    /** Which of the two drawings of an arm it is: straight ahead, or out to the side of that arm ({@code registry/SorceryDefense}). */
    static final double AHEAD_UNTIL = 20.0;

    /** @param degrees where the enemy is, from where his body faces; to his right above 0 */
    public static boolean isToTheSide(double degrees) {
        return Math.abs(degrees) > AHEAD_UNTIL;
    }
}
