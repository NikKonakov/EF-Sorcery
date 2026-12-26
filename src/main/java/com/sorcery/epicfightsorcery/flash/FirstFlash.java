package com.sorcery.epicfightsorcery.flash;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.SpecialHit;

/**
 * The first Black Flash, as plain arithmetic. Black Flash is a step of its own after Mastery, closed until it is earned, and
 * nobody can do one at will before that: the first one comes by itself. A blow of the right kind that lands on a real enemy
 * may be a Black Flash. The chance starts near nothing and rises with every try that was none, and at a fixed number of tries
 * it is certain, so that nobody waits for days. That first one opens the step; from then on the gauge decides
 * ({@link FlashModel}), and chance has no part in it any more.
 * <p>
 * Three rules keep the rise from being rushed. Only a real enemy counts, as for every other rule about progress: no dummy and
 * no mob that never fought back. Tries are counted by time in a fight and not by blows: after one that counted, the next
 * counts only some seconds of real fighting later, so a hundred blows in that time are worth one. And the same kind of blow
 * as last time counts for a part only, so that he gets there sooner with more than one move. The ceiling does not look at
 * that part: it counts tries, whatever they weighed.
 * <p>
 * Plain Java without a Minecraft import.
 */
public final class FirstFlash {
    private FirstFlash() {}

    /** Which blows may be the first Black Flash. */
    public enum Carrier {
        /** An ordinary attack with a timed hit: the energy lands together with the fist. */
        TIMED_HIT,
        /** One of the moves of his style that deliver Black Flash later. */
        DELIVERING_MOVE,
        /** Both. */
        EITHER
    }

    /** Is this blow one of the moves of his style that deliver Black Flash? */
    public static boolean isDelivering(FightingStyle his, SpecialHit blow) {
        return FlashMove.of(blow).filter(move -> move.style() == his).isPresent();
    }

    /**
     * May this blow be the first Black Flash? Asked while the step is closed, for a blow that landed and was not stopped by a
     * guard.
     *
     * @param stepOpen   he has the step of Black Flash already: then the gauge decides, not this class
     * @param atMastery  he has the step before it
     * @param timedHit   the blow was a timed hit
     * @param delivering the blow is a delivering move of his style, see {@link #isDelivering}
     */
    public static boolean isATry(boolean stepOpen, boolean atMastery, boolean timedHit, boolean delivering, FirstFlashTuning tuning) {
        if (stepOpen || !atMastery) {
            return false;
        }
        return switch (tuning.carrier()) {
            case TIMED_HIT -> timedHit;
            case DELIVERING_MOVE -> delivering;
            case EITHER -> timedHit || delivering;
        };
    }

    /**
     * Does a try count: is it rolled, and does it raise the chance?
     *
     * @param realEnemy           the enemy counts for progress: not a dummy, not a mob that never fought back
     * @param fightTicksSinceLast ticks of real fighting since his last try that counted; any large number for the first
     */
    public static boolean counts(boolean realEnemy, int fightTicksSinceLast, FirstFlashTuning tuning) {
        return realEnemy && fightTicksSinceLast >= Math.round(Math.max(0.0F, tuning.gapSeconds()) * FlashModel.TICKS);
    }

    /**
     * How much of a whole try this one is.
     *
     * @param sameBlowAsLast the same delivering move as his last try that counted, or a timed hit after a timed hit
     */
    public static float weight(boolean sameBlowAsLast, FirstFlashTuning tuning) {
        return sameBlowAsLast ? Math.max(0.0F, Math.min(1.0F, tuning.sameBlowShare())) : 1.0F;
    }

    /**
     * The chance that a try is a Black Flash, from 0 to 1. The rise goes by the weighed tries, so one kind of blow over and
     * over rises slowly. The ceiling goes by the plain number of tries that counted, so that it holds for everybody.
     *
     * @param weighed the tries that have counted so far, this one included, each with its weight
     * @param counted how many tries have counted so far, this one included
     */
    public static float chance(float weighed, int counted, FirstFlashTuning tuning) {
        if (counted >= tuning.certainAt()) {
            return 1.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, weighed * Math.max(0.0F, tuning.risePerTry())));
    }

    /**
     * Is it one?
     *
     * @param roll a random number from 0 up to, not including, 1
     */
    public static boolean happens(float chance, float roll) {
        return roll < chance;
    }

    /**
     * How long the Zone of the first Black Flash is, in ticks; 0 when the first one opens none. A timed ordinary attack opens
     * the short Zone, a delivering move the Zone of its own situation.
     *
     * @param blow the delivering move it came with, or null for a timed ordinary attack
     */
    public static int zoneTicks(FlashMove blow, FirstFlashTuning tuning, ZoneTuning zone) {
        if (!tuning.opensZone()) {
            return 0;
        }
        return ZoneModel.openTicks(blow == null ? FlashMove.Situation.SERIES : blow.situation(), zone);
    }
}
