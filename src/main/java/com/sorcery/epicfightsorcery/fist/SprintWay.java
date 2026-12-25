package com.sorcery.epicfightsorcery.fist;

import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** How an attack out of a sprint covers its ground: {@link RunUp}, or {@code special/SpecialPaths.Run} for a clip not yet drawn for that. */
public interface SprintWay {

    /** Both sides: seconds at the beginning of the clip that are left out this time. */
    IndependentVariableKey<Float> LEFT_OUT = AnimationVariables.unsyncIndependent(animator -> 0.0F, true);

    /** Epic Fight's hook for the way of a clip, asked in every tick, also while the body blends into the clip. */
    MoveCoordSetter way();

    /** The same hook, asked once before the clip begins. Nobody is moved by it. */
    default MoveCoordSetter begins() {
        return way();
    }

    /** Blocks from the press to the end of the attack with nobody in the way. */
    float blocks(PhaseClock clock);

    /** Server, at the press. Seconds at the beginning of the clip that are left out because somebody is near. */
    float leavesOut(LivingEntityPatch<?> patch, PhasedClip clip);

    /** The clock of the clip when so much of it is left out. */
    default PhaseClock clock(PhaseClock whole, float leftOut) {
        return whole;
    }
}
