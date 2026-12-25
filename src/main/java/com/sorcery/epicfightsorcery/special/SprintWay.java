package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.fist.PhaseClock;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** How a special out of a sprint covers its ground: {@link RunUp}, or {@link SpecialPaths.Run} for a clip not yet drawn for that. */
public interface SprintWay {

    /** Epic Fight's hook for the way of a clip, asked in every tick, also while the body blends into the clip. */
    MoveCoordSetter way();

    /** The same hook, asked once before the clip begins. Nobody is moved by it. */
    default MoveCoordSetter begins() {
        return way();
    }

    /** Blocks from the press to the end of the attack with nobody in the way. */
    float blocks(PhaseClock clock);

    /** Server, at the press. Seconds at the beginning of the clip that are left out because somebody is near. */
    float leavesOut(LivingEntityPatch<?> patch, SpecialAnimation clip);

    /** The clock of the clip when so much of it is left out. */
    default PhaseClock clock(PhaseClock whole, float leftOut) {
        return whole;
    }
}
