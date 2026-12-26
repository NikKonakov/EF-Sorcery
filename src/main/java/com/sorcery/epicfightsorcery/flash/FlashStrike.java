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
 * its special is there to do.
 * <ul>
 * <li>An ender: he flies farther than from any other blow, nothing follows, and the blow hurts more.
 * <li>An extender: he goes a short way only and stays on his feet without defence. While he stands so, the attack key takes
 * the fighter to him with a blow, and the series goes on. Nothing moves the fighter by itself.
 * <li>A starter: the energy goes into the ground, which breaks under the blow. He is not thrown and does not fall, because
 * nobody can hit a lying enemy: he staggers where he stands. When the fighter's own recovery is over, his next blow comes by
 * itself, and the series has begun. That blow is the first one of his series; after the Powerhouse's Dropkick it is the blow
 * from above with both hands.
 * </ul>
 * <p>
 * The far flight sends the enemy out of reach just when the Zone begins. Three things make up for that: he lies longer than
 * after any other blow, debuffs hang on him after he is up, and the rests of the player's dash and specials are over at the
 * blow.
 * <p>
 * Plain Java without a Minecraft import.
 */
public final class FlashStrike {
    private FlashStrike() {}

    /** A staggering enemy stands this much longer than the follow-up needs, so that a late tick does not free him first. */
    private static final int SPARE_TICKS = 4;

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
        if (throwsFar(type)) {
            hits *= Math.max(1.0F, tuning.enderDamageFactor());
        }
        return Math.max(0.0F, plainPunch) * hits;
    }

    /** What comes after the Black Flash on the fighter's side. */
    public enum FollowUp {
        /** Nothing: the enemy is gone or dead. */
        NONE,
        /** The attack key takes him to the enemy with a blow, for as long as the enemy stands. */
        ON_A_PRESS,
        /** His next blow comes when his recovery is over, without a key. */
        BY_ITSELF
    }

    /** Does the Black Flash of this type send the enemy far away? Only an ender's. */
    public static boolean throwsFar(FlashMove.Type type) {
        return type == FlashMove.Type.ENDER;
    }

    /** Does the ground break under the blow? A starter's energy goes into the ground and not into a throw. */
    public static boolean breaksTheGround(FlashMove.Type type) {
        return type == FlashMove.Type.STARTER;
    }

    /** Does he fall? Only after an ender: a lying enemy cannot be hit, and after the other two the fight goes on with him. */
    public static boolean fells(FlashMove.Type type) {
        return throwsFar(type);
    }

    /** What follows on the fighter's side. Nothing when the blow has killed: there is nobody to go on with. */
    public static FollowUp followUp(FlashMove.Type type, boolean enemyAlive) {
        if (!enemyAlive) {
            return FollowUp.NONE;
        }
        return switch (type) {
            case STARTER -> FollowUp.BY_ITSELF;
            case EXTENDER -> FollowUp.ON_A_PRESS;
            case ENDER -> FollowUp.NONE;
        };
    }

    /**
     * For how long after the freeze an extender's press is taken, in ticks: as long as the enemy stands without defence. After
     * that the attack key is an ordinary attack again.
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
        return followUp(type, enemyAlive) == FollowUp.ON_A_PRESS && ticksSinceFreeze >= 0 && ticksSinceFreeze < followUpTicks(tuning);
    }

    /**
     * Does a starter's follow-up come now, at the end of the fighter's recovery? Not when he left it himself: a dodge, a dash
     * or a raised guard before the blow begins breaks it off, like the end of every attack. Not when a blow he took has
     * stopped him, and not when the enemy is no longer in reach.
     *
     * @param leftItHimself he dodged, dashed or raised his guard in his recovery
     * @param wasStopped    a blow he took ended his recovery
     * @param enemyInReach  the enemy still stands where the next blow reaches him
     */
    public static boolean comesByItself(FlashMove.Type type, boolean enemyAlive, boolean leftItHimself, boolean wasStopped, boolean enemyInReach) {
        return followUp(type, enemyAlive) == FollowUp.BY_ITSELF && !leftItHimself && !wasStopped && enemyInReach;
    }

    /**
     * How long a starter's enemy staggers where he stands, in ticks: until the blow that comes by itself has landed, and at
     * least as long as an ender's enemy lies. It always ends.
     *
     * @param fighterRecoveryTicks how long the fighter's own recovery after this starter is
     * @param blowTicks            how long his next blow takes from its beginning to the touch
     */
    public static int staggerTicks(int fighterRecoveryTicks, int blowTicks, StrikeTuning tuning) {
        int untilTheBlow = Math.max(0, fighterRecoveryTicks) + Math.max(0, blowTicks) + SPARE_TICKS;
        return Math.max(recoveryTicks(false, false, tuning), untilTheBlow);
    }

    /**
     * How far the struck enemy goes after a Black Flash with this move, in blocks. An ender throws him as far as
     * {@link #flightBlocks(double, boolean, boolean, StrikeTuning)} says. An extender sends him a short way, and not at all
     * when the fighter could not follow him there: over an edge, into lava. After a starter he stays where he is, and a heavy
     * body stays after both.
     *
     * @param groundFree the fighter can get to where the short way would end
     */
    public static double flightBlocks(FlashMove move, boolean heavyBody, boolean groundFree, StrikeTuning tuning) {
        if (throwsFar(move.type())) {
            return flightBlocks(move.blow().defaultPush(), heavyBody, move.isLongRush(), tuning);
        }
        if (move.type() == FlashMove.Type.STARTER || heavyBody || !groundFree) {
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
     * How long he lies where he landed after an ender, in ticks. After an extender he stands without defence for as long; for a
     * starter see {@link #staggerTicks}. It always ends.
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
