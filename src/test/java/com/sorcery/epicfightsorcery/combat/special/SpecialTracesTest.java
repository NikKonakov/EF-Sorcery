package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.effects.moments.FxShape;
import org.junit.jupiter.api.Test;

class SpecialTracesTest {

    /** The dust travels with the moment of the blow, and a move without a shape sends none. */
    @Test
    void noMoveHasDustThatIsNeverSent() {
        for (SpecialMove move : SpecialMove.values()) {
            assertTrue(SpecialTraces.landingOf(move) == 0.0F || SpecialTraces.shapeOf(move) != FxShape.NONE, move + " would come down without a sign");
        }
    }
}
