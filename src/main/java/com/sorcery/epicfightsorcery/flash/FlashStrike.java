package com.sorcery.epicfightsorcery.flash;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.SpecialHit;

/**
 * The Black Flash itself as plain arithmetic: how much it adds, how long the picture stands, how far the enemy flies, how
 * long he lies and how long he is marked.
 * <p>
 * The extra damage is a fixed amount and not a multiplier. Final Blow is worth more than nine plain punches by itself;
 * multiplied it would be worth more than twenty, and a quick blow multiplied would add next to nothing.
 * <p>
 * The enemy flies farther than from any other blow, which sends him out of reach just when the Zone begins. Three things
 * make up for that: he lies longer than after any other blow, debuffs hang on him after he is up, and the rests of the
 * player's dash and specials are over at the blow.
 * <p>
 * Plain Java without a Minecraft import.
 */
public final class FlashStrike {
    private FlashStrike() {}

    /**
     * Is this blow, which has just landed, a Black Flash? Asked before the gauge is fed with the blow.
     *
     * @param locked        his gauge is full and locked
     * @param stepOpen      he has the step from which Black Flash works
     * @param his           his fighting style
     * @param blow          the blow that landed on an enemy and was not stopped by a guard
     * @param zoneHasRoom   he is not in the Zone, or it can hold one more ({@link ZoneModel#mayFlashAgain})
     */
    public static boolean delivers(boolean locked, boolean stepOpen, FightingStyle his, SpecialHit blow, boolean zoneHasRoom) {
        return locked && stepOpen && zoneHasRoom && FlashMove.of(blow).filter(move -> move.style() == his).isPresent();
    }

    /**
     * The cursed energy that lands with the fist, on top of the blow's own damage.
     *
     * @param plainPunch the damage of one plain punch of his style
     */
    public static float extraDamage(float plainPunch, StrikeTuning tuning) {
        return Math.max(0.0F, plainPunch) * Math.max(0.0F, tuning.extraHits());
    }

    /**
     * How long the picture of the two stands. Nobody else is held. It is never close to the heaviest special's own hold, whichever
     * set of holds is in use: a difference of a twentieth of a second is not felt.
     *
     * @param flashesBefore   Black Flashes that have landed in the Zone he is in, 0 for the one that opens it
     * @param heaviestSeconds how long the heaviest special holds the picture with the settings in use
     */
    public static float freezeSeconds(int flashesBefore, float heaviestSeconds, StrikeTuning tuning) {
        float own = Math.max(0.0F, flashesBefore <= 0 ? tuning.freezeSeconds() : tuning.nextFreezeSeconds());
        return Math.max(own, Math.max(0.0F, heaviestSeconds) * Math.max(1.0F, tuning.overHeaviest()));
    }

    /**
     * How far the struck enemy goes, in blocks.
     *
     * A Black Flash takes the place of what the blow does to the enemy otherwise: he flies also from a blow that leaves him
     * standing or drives him into the floor, and also when it kills him.
     *
     * @param ownPush   how far this blow throws him without a Black Flash
     * @param heavyBody a body that does not fly: it only slides
     * @param longRush  the blow was the Trickster's long rush
     */
    public static double flightBlocks(double ownPush, boolean heavyBody, boolean longRush, StrikeTuning tuning) {
        if (heavyBody) {
            return Math.max(0.0, tuning.heavySlideBlocks());
        }
        if (longRush) {
            return Math.max(0.0, tuning.longRushFlightBlocks());
        }
        return Math.min(Math.max(0.0, tuning.maxFlightBlocks()), Math.max(0.0, ownPush) + Math.max(0.0, tuning.extraFlightBlocks()));
    }

    /**
     * How long he lies where he landed, in ticks. It always ends.
     *
     * @param atWall   a wall stopped his flight
     * @param longRush the blow was the Trickster's long rush
     */
    public static int recoveryTicks(boolean atWall, boolean longRush, StrikeTuning tuning) {
        float seconds = Math.max(0.0F, atWall ? tuning.wallRecoverySeconds() : tuning.recoverySeconds());
        if (longRush) {
            seconds *= Math.max(1.0F, tuning.longRushFactor());
        }
        return Math.round(seconds * FlashModel.TICKS);
    }

    /** How long the debuffs hang on him after he is up, in ticks. */
    public static int markTicks(boolean boss, StrikeTuning tuning) {
        float seconds = Math.max(0.0F, tuning.markSeconds());
        if (boss) {
            seconds *= clamp01(tuning.markBossShare());
        }
        return Math.round(seconds * FlashModel.TICKS);
    }

    /** What is left of a marked enemy's speed, 1 for all of it. */
    public static float markedSpeed(StrikeTuning tuning) {
        return 1.0F - clamp01(tuning.markSlower());
    }

    /** What is left of a marked enemy's damage, 1 for all of it. */
    public static float markedDamage(StrikeTuning tuning) {
        return 1.0F - clamp01(tuning.markWeaker());
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
