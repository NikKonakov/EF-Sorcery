package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Moments;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Start;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.energy.vow.CrushingTide;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Where the phases of a special lie in one of its clips. How long they last comes from the config.
 *
 * @param phases    whose lengths count
 * @param loads     up to here the wind-up may be shown slowly: he still has the floor under his feet
 * @param strikes   the attack begins; 0 for a clip that begins in the middle of a move and plays as drawn up to
 *                  the end of its attack
 * @param closes    the (last) hit window closes; 0 for a clip that is nothing but the endlag
 * @param stands    the struck pose
 * @param next      the way back is over
 * @param onHisFeet false when he sits or lies in the struck pose
 * @param staggersOn an ending in which he is not held in the struck pose ({@link Moments#movesOn})
 * @param start     how he gets into the clip
 */
public record SpecialTiming(SpecialPhases phases, float loads, float strikes, float closes, float stands, float next, boolean onHisFeet,
                            boolean staggersOn, boolean ownSpeed, Start start) {

    private static final float A_TICK = 0.05F;

    /** A move whose blow leaves him on his feet. */
    public static SpecialTiming of(SpecialPhases phases, float loads, float strikes, float closes, float stands, float next) {
        return new SpecialTiming(phases, loads, strikes, closes, stands, next, true, false, false, Start.AT_ONCE);
    }

    /** A clip that begins in the middle of a move: the kick after the slide. */
    public static SpecialTiming goesOn(SpecialPhases phases, float closes, float stands, float next) {
        return of(phases, 0.0F, 0.0F, closes, stands, next);
    }

    /**
     * The ending of a move that met nobody.
     *
     * @param stands he has caught himself and stands open
     */
    public static SpecialTiming missed(SpecialPhases phases, float stands, float next) {
        return goesOn(phases, 0.0F, stands, next);
    }

    /** He kneels, sits or lies in the struck pose, so his feet are not pulled to the floor. */
    public SpecialTiming down() {
        return new SpecialTiming(phases, loads, strikes, closes, stands, next, false, staggersOn, ownSpeed, start);
    }

    /**
     * For an ending in which he loses his balance and catches himself: the clip moves all the time and is played
     * as slowly as the endlag is long. Every other ending holds the pose for half a second.
     */
    public SpecialTiming movingOn() {
        return new SpecialTiming(phases, loads, strikes, closes, stands, next, onHisFeet, true, ownSpeed, start);
    }

    /**
     * For the ending of a miss out of a run: it is drawn as long as he may ever stand open, and plays at that speed. The settings say only
     * when he is free in it, and with a short one he can walk off while he is still coming up. {@code next} is the last moment for that; for more seconds it is
     * played more slowly after all.
     */
    public SpecialTiming longAsDrawn() {
        return new SpecialTiming(phases, loads, strikes, closes, stands, next, onHisFeet, true, true, start);
    }

    /** The clip is begun later than at its first picture, and its wind-up is shorter by as much as these pictures last. */
    public SpecialTiming skipping(float seconds) {
        return new SpecialTiming(phases, loads, strikes, closes, stands, next, onHisFeet, staggersOn, ownSpeed, start.skipping(seconds));
    }

    /** The body blends into the clip for this long, as the clip's constructor says. */
    SpecialTiming blendedIn(float seconds) {
        return new SpecialTiming(phases, loads, strikes, closes, stands, next, onHisFeet, staggersOn, ownSpeed, start.blendedIn(seconds));
    }

    /** What the (last) strike of the clip needs as the moment from which the next hit may follow. */
    public float opens() {
        return PhasedClip.opensAt(stands);
    }

    /** What this player's special has come to. Both sides know it ({@link OutcomePayload}). */
    static BlowOutcome outcomeOf(LivingEntityPatch<?> patch) {
        return patch.getOriginal().getData(SorceryAttachments.SPECIAL_OUTCOME);
    }

    /** Seconds from the press to the attack when nothing is stretched. */
    private float windUpAsDrawn(Start begins) {
        return begins.lasts() + strikes - begins.enters();
    }

    /** The part of the seconds of the wind-up that is left when so much of the clip is left out. */
    float shareOfTheWindUp(float leftOut) {
        return windUpAsDrawn(start.skipping(leftOut)) / windUpAsDrawn(start);
    }

    PhaseClock clock(LivingEntityPatch<?> patch) {
        Lengths wanted = SorceryConfig.SPECIAL.lengths(phases);
        if (start.skips() > 0.0F) {
            wanted = new Lengths(wanted.windUp() * windUpAsDrawn(start) / windUpAsDrawn(start.skipping(0.0F)), wanted.attack(), wanted.endlagHit(),
                wanted.endlagBlock(), wanted.endlagMiss());
        }
        float longer = SpecialMove.endsHeavily(phases) ? CrushingTide.missLonger(patch) : 0.0F;
        if (longer > 0.0F) {
            wanted = new Lengths(wanted.windUp(), wanted.attack(), wanted.endlagHit(), wanted.endlagBlock(), wanted.endlagMiss() + longer);
        }
        float free = next;
        if (ownSpeed) {
            float open = wanted.endlagMiss() + SorceryConfig.SPECIAL.runMissLongerSeconds.get().floatValue();
            wanted = new Lengths(wanted.windUp(), wanted.attack(), wanted.endlagHit(), wanted.endlagBlock(), open);
            // Not before he has caught himself.
            free = Math.min(next, Math.max(closes + open, stands + A_TICK));
        }
        return new PhaseClock(new Moments(start, loads, strikes, closes, stands, free, staggersOn),
            strikes > 0.0F ? wanted : new Lengths(0.0F, closes, wanted.endlagHit(), wanted.endlagBlock(), wanted.endlagMiss()),
            outcomeOf(patch), SorceryConfig.STYLE.hitPauseSeconds.get().floatValue());
    }
}
