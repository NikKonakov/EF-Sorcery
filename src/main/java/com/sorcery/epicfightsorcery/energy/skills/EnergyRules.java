package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;

/**
 * The rules of the skills of cursed energy as plain Java, so that {@code EnergyRulesTest} proves each
 * without the game. A skill's game side ({@link Outburst} and the others) asks here and only connects.
 */
public final class EnergyRules {
    private EnergyRules() {}

    /**
     * Does a skill come that the skill key asks for? Only for whoever has it, asks for it and can pay the whole price:
     * with too little energy the plain move comes, and nothing is taken.
     *
     * @param has    the skill is his: a Sorcerer, and the skill is switched on
     * @param asks   the skill key is on
     * @param canPay the bar holds the price
     */
    public static boolean comes(boolean has, boolean asks, boolean canPay) {
        return has && asks && canPay;
    }

    /**
     * Thorns: what a blow gives back to whoever struck the raised guard. A share of the blow the guard stopped, more for a parry,
     * never above {@code most}. A block never takes his last point of health: it pricks. A parry was timed, so it may kill.
     *
     * @param blow           the damage the guard stopped
     * @param share          {@code thornsShare}
     * @param parried        the block was a parry
     * @param parryFactor    {@code thornsParryFactor}: how many times as much a parry gives back
     * @param most           {@code thornsMost}: the most one blow gives back
     * @param parryKills     {@code thornsParryKills}
     * @param attackerHealth what the attacker has left
     */
    public static float thorns(float blow, float share, boolean parried, float parryFactor, float most, boolean parryKills, float attackerHealth) {
        float back = atLeastZero(blow) * atLeastZero(share) * (parried ? atLeastZero(parryFactor) : 1.0F);
        float allowed = Math.min(back, atLeastZero(most));
        return parried && parryKills ? allowed : Math.max(0.0F, Math.min(allowed, attackerHealth - 1.0F));
    }

    /**
     * Pierce: what each enemy beside the target takes of a blow.
     *
     * @param blow  what the blow did in the end
     * @param share {@code pierceShare}
     * @param most  {@code pierceMost}: the most one of them takes
     */
    public static float pierced(float blow, float share, float most) {
        return Math.min(atLeastZero(blow) * atLeastZero(share), atLeastZero(most));
    }

    /**
     * Stored pulse: what the guard holds after one more blow.
     *
     * @param had     what it holds already
     * @param blow    the damage of the blow it stopped
     * @param share   {@code storedPulseShare}
     * @param parried a parry keeps more
     * @param factor  {@code thornsParryFactor}
     * @param most    {@code storedPulseMost}
     */
    public static float stored(float had, float blow, float share, boolean parried, float factor, float most) {
        float more = atLeastZero(blow) * atLeastZero(share) * (parried ? atLeastZero(factor) : 1.0F);
        // A setting made smaller in the middle of a guard takes nothing away from it.
        return Math.max(atLeastZero(had), Math.min(atLeastZero(had) + more, atLeastZero(most)));
    }

    /**
     * Phantom reach: does he stand in the lane straight ahead?
     *
     * @param dx        from the one who strikes to him
     * @param dz        the same along the other axis
     * @param wayX      where the blow goes, with {@code wayZ} one block long
     * @param halfLane  half the width of the lane
     * @param bodyWidth how wide he is
     */
    public static boolean isInLane(double dx, double dz, double wayX, double wayZ, double halfLane, double bodyWidth) {
        double ahead = dx * wayX + dz * wayZ;
        double aside = Math.abs(dx * wayZ - dz * wayX);
        return ahead > 0.0 && aside <= halfLane + bodyWidth / 2.0;
    }

    /**
     * Redirect: does this one stand beside the attacker, near enough to take his blow? The Pierce asks the same about the one it goes through.
     *
     * @param distance      blocks from the middle of the one to the middle of the other
     * @param reach         {@code redirectReach}: blocks between the two bodies at most
     * @param attackerWidth how wide the attacker is
     * @param otherWidth    how wide the other one is
     */
    public static boolean isBeside(double distance, double reach, double attackerWidth, double otherWidth) {
        return distance >= 0.0 && distance <= atLeastZero((float) reach) + (atLeastZero((float) attackerWidth) + atLeastZero((float) otherWidth)) / 2.0;
    }

    /**
     * Rebound: was he flying when the wall stopped him, or did he only walk against it?
     *
     * @param blocksATick      his speed over the floor at the end of the tick before
     * @param blocksASecondMin {@code reboundSpeed}: the slowest flight that still bounces, in blocks a second
     */
    public static boolean fliesFastEnough(double blocksATick, double blocksASecondMin) {
        return blocksATick > 0.0 && blocksATick * 20.0 >= blocksASecondMin;
    }

    /** A press of the energy key that is over sooner is a quick tap: shorter than what counts as holding it. */
    private static final int QUICK_TAP_TICKS = 6;
    /** Two presses of the skill key so close together are one double tap. */
    private static final int DOUBLE_TAP_TICKS = 8;

    /** The Energy Surge: was it only a tap? Below 0 means that the press was used up already. */
    public static boolean isQuickTap(long ticksDown) {
        return ticksDown >= 0 && ticksDown < QUICK_TAP_TICKS;
    }

    /** The Cursed Sense: is this press the second one of a double tap? @param before the game time of the press before, or {@link #NEVER_USED} */
    public static boolean isSecondTap(long now, long before) {
        return before != NEVER_USED && now >= before && now - before <= DOUBLE_TAP_TICKS;
    }

    /** The Cursed Shroud: cells of Focus for the damage it kept off. @param damagePerCell {@code cursedShroudDamagePerCell}; 0 = none */
    public static float cellsOf(float damage, float damagePerCell) {
        return damagePerCell > 0.0F ? atLeastZero(damage) / damagePerCell : 0.0F;
    }

    /** {@link #rested}: this skill was never used. */
    public static final long NEVER_USED = Long.MIN_VALUE;

    /**
     * A skill with a rest of its own, such as breaking free: may it be used again?
     *
     * @param now       the game time in ticks
     * @param usedAt    the game time at which it was last used, or {@link #NEVER_USED}
     * @param restTicks how long it rests after a use
     */
    public static boolean rested(long now, long usedAt, int restTicks) {
        return restLeft(now, usedAt, restTicks) == 0;
    }

    /** Ticks until it may be used again; 0 when it may. A clock that went back, as in another world, counts as rested. */
    public static int restLeft(long now, long usedAt, int restTicks) {
        if (usedAt == NEVER_USED || restTicks <= 0 || now < usedAt) {
            return 0;
        }
        return (int) Math.max(0L, Math.min(restTicks, usedAt + restTicks - now));
    }

    /** The same as a span of time; {@link Rest#OVER} when it may be used again. */
    public static Rest rest(long now, long usedAt, int restTicks) {
        return rested(now, usedAt, restTicks) ? Rest.OVER : new Rest(usedAt, usedAt + restTicks);
    }

    /**
     * The Warding Ring: how far it is from a place inside a circle to its edge, along a level way.
     *
     * @param x    the place, seen from the middle, and {@code z} with it
     * @param wayX the way, one block long, and {@code wayZ} with it
     */
    public static double toTheEdge(double x, double z, double wayX, double wayZ, double reach) {
        double along = x * wayX + z * wayZ;
        double left = reach * reach - (x * x + z * z) + along * along;
        return left <= 0.0 ? 0.0 : Math.max(0.0, Math.sqrt(left) - along);
    }

    /** A number that cannot be used, such as NaN, counts as 0. */
    private static float atLeastZero(float value) {
        return value > 0.0F ? value : 0.0F;
    }

    /** Seconds as game ticks, never below 0. */
    public static int ticks(double seconds) {
        return (int) Math.max(0L, Math.round(seconds * 20.0));
    }
}
