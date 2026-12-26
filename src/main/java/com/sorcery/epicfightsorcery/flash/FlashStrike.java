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
 * What it does to the enemy goes by the type of the move ({@link FlashMove.Type}), so that a Black Flash never undoes what
 * its special is there to do. From an ender he flies farther than from any other blow, nothing follows, and the blow hurts
 * more. From a starter or an extender he goes a short way only and stays on his feet without defence. While he stands so, the
 * attack key takes the fighter to him with a blow, so the combo begins or goes on. Nothing moves the fighter by itself: who
 * does not press stays where he is, and the enemy recovers.
 * <p>
 * The far flight sends the enemy out of reach just when the Zone begins. Three things make up for that: he lies longer than
 * after any other blow, debuffs hang on him after he is up, and the rests of the player's dash and specials are over at the
 * blow.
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
     * The cursed energy that lands with the fist, on top of the blow's own damage. An ender carries more of it: its Black
     * Flash is the one that ends the combo.
     *
     * @param plainPunch the damage of one plain punch of his style
     */
    public static float extraDamage(float plainPunch, FlashMove.Type type, StrikeTuning tuning) {
        float hits = Math.max(0.0F, tuning.extraHits());
        if (throwsFar(type, tuning)) {
            hits *= Math.max(1.0F, tuning.enderDamageFactor());
        }
        return Math.max(0.0F, plainPunch) * hits;
    }

    /**
     * Does the Black Flash of this type send the enemy far away? An ender's always, an extender's never. A starter's goes by
     * the setting: the author named the type and gave it no rule yet.
     */
    public static boolean throwsFar(FlashMove.Type type, StrikeTuning tuning) {
        return type == FlashMove.Type.ENDER || type == FlashMove.Type.STARTER && !tuning.starterLikeExtender();
    }

    /**
     * May the attack key take the fighter to the enemy with a blow, so that the combo begins or goes on? Never after an ender,
     * and there is nobody to follow when the blow has killed. Only a press does it; nothing moves him by itself.
     */
    public static boolean followsUp(FlashMove.Type type, boolean enemyAlive, StrikeTuning tuning) {
        return enemyAlive && !throwsFar(type, tuning);
    }

    /**
     * For how long after the freeze the press is taken, in ticks: as long as the enemy stands without defence. After that the
     * attack key is an ordinary attack again.
     */
    public static int followUpTicks(StrikeTuning tuning) {
        return recoveryTicks(false, false, tuning);
    }

    /**
     * Is a press of the attack key the follow-up?
     *
     * @param ticksSinceFreeze ticks since the picture moved again
     */
    public static boolean pressFollowsUp(FlashMove.Type type, boolean enemyAlive, int ticksSinceFreeze, StrikeTuning tuning) {
        return followsUp(type, enemyAlive, tuning) && ticksSinceFreeze >= 0 && ticksSinceFreeze < followUpTicks(tuning);
    }

    /**
     * How far the struck enemy goes after a Black Flash with this move, in blocks. An ender throws him as far as
     * {@link #flightBlocks(double, boolean, boolean, StrikeTuning)} says. A starter or an extender sends him a short way,
     * and not at all when the fighter could not follow him there: over an edge, into lava. A heavy body stays where it is.
     *
     * @param groundFree the fighter can get to where the short way would end
     */
    public static double flightBlocks(FlashMove move, boolean heavyBody, boolean groundFree, StrikeTuning tuning) {
        if (throwsFar(move.type(), tuning)) {
            return flightBlocks(move.blow().defaultPush(), heavyBody, move.isLongRush(), tuning);
        }
        if (heavyBody || !groundFree) {
            return 0.0;
        }
        return Math.min(Math.max(0.0, tuning.maxFlightBlocks()), Math.max(0.0, tuning.nearFlightBlocks()));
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
     * How far an ender's enemy goes, in blocks.
     *
     * The Black Flash of an ender takes the place of what the blow does to the enemy otherwise: he flies also from a blow that
     * drives him into the floor, and also when it kills him.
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
     * How long he lies where he landed after an ender, in ticks. After a starter or an extender he stands without defence for as
     * long, and the fighter is with him. It always ends.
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
