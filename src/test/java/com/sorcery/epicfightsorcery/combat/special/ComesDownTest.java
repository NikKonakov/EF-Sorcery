package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.combat.special.ComesDown.With;
import org.junit.jupiter.api.Test;

class ComesDownTest {

    private final ComesDown fighter = new ComesDown();

    /** So many ticks with the lower foot and the trunk so high. */
    private With goesOn(int ticks, double foot, double trunk) {
        With last = With.NOTHING;
        for (int tick = 0; tick < ticks; tick++) {
            last = fighter.tick(foot, trunk);
        }
        return last;
    }

    @Test
    void aLeapEndsOnTheFeetOnce() {
        assertEquals(With.NOTHING, goesOn(8, 0.8, 1.6));
        assertEquals(With.NOTHING, goesOn(1, 0.2, 1.0), "still falling");
        assertEquals(With.FEET, goesOn(1, 0.02, 0.8));
        assertEquals(With.NOTHING, goesOn(20, 0.0, 0.8), "he stands and is not heard again");
    }

    @Test
    void whoeverLandsOnHisBackIsHeardAsABody() {
        goesOn(8, 1.0, 1.0);
        assertEquals(With.BODY, goesOn(1, 0.5, 0.15), "his feet are still up");
    }

    @Test
    void aStepAndAShortHopAreSilent() {
        goesOn(20, 0.3, 0.9);
        assertEquals(With.NOTHING, goesOn(1, 0.0, 0.9), "no foot was high");
        goesOn(2, 0.5, 1.2);
        assertEquals(With.NOTHING, goesOn(1, 0.0, 0.9), "too short");
    }

    @Test
    void theNextLeapIsHeardAgain() {
        goesOn(5, 0.8, 1.6);
        goesOn(1, 0.0, 0.8);
        goesOn(5, 0.8, 1.6);
        assertEquals(With.FEET, goesOn(1, 0.0, 0.8));
    }
}
