package com.sorcery.epicfightsorcery.combat.fist;

/**
 * Where the ordinary hit out of a run turns to: whose side of the look counts as "in front", and how the body goes after somebody
 * who steps aside. All angles are yaws in degrees. Plain Java without a Minecraft import, so {@code RunAimRulesTest} proves it
 * without the game.
 */
final class RunAimRules {
    private RunAimRules() {}

    /** Degrees he turns in one tick at most: a turn of half the cone takes two ticks, and the shortest wind-up has no more. */
    static final float TURNS_IN_A_TICK = 25.0F;
    /** In front of somebody near the wind-up is short. At least so much of it he turns. */
    private static final float TURNS_FOR = 2.0F / 3.0F;

    /** From one yaw to another the short way round, -180 to 180. */
    static float between(float from, float to) {
        float degrees = (to - from) % 360.0F;
        return degrees >= 180.0F ? degrees - 360.0F : degrees < -180.0F ? degrees + 360.0F : degrees;
    }

    /**
     * Is somebody in front?
     *
     * @param aside degrees between the look and him
     * @param cone  the whole cone, half of it on each side; 0 = nobody is
     */
    static boolean isInFront(float aside, double cone) {
        return cone > 0.0 && Math.abs(aside) <= cone / 2.0;
    }

    /**
     * May the body still turn? Not in the last moment before the blow, so whoever steps aside then is missed.
     *
     * @param windUp seconds from the press to the blow this time
     */
    static boolean stillTurns(float untilTheBlow, float windUp, double fixedFor) {
        return untilTheBlow > Math.min((float) fixedFor, windUp * (1.0F - TURNS_FOR));
    }

    /**
     * The yaw of the body a tick later.
     *
     * @param now     where it faces
     * @param first   where the enemy was at the press
     * @param to      where he is
     * @param follows degrees he is followed to each side of where he was
     */
    static float turned(float now, float first, float to, double follows) {
        float most = (float) follows;
        float wanted = first + Math.clamp(between(first, to), -most, most);
        return now + Math.clamp(between(now, wanted), -TURNS_IN_A_TICK, TURNS_IN_A_TICK);
    }
}
