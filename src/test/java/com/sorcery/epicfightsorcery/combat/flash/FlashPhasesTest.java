package com.sorcery.epicfightsorcery.combat.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.flash.FlashPhases.Phase;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FlashPhasesTest {

    /** The freeze as it comes with the mod, the shortest and longest it can be set to in the test menu, and switched off. */
    private static final double[] HELD = {1.4, 0.4, 2.0, 0.0};

    @Test
    void withTheUsualFreezeTheRingsComeAfterASecondAndHeFliesAtTheEnd() {
        assertEquals(1.0, FlashPhases.ringsAt(1.4), 1.0E-9);
        assertEquals(1.4, FlashPhases.lasts(1.4), 1.0E-9);
        assertEquals(Phase.THROUGH, FlashPhases.at(0.99, 1.4, true));
        assertEquals(Phase.RINGS, FlashPhases.at(1.01, 1.4, true));
        assertEquals(Phase.THROW, FlashPhases.at(1.4, 1.4, true));
    }

    @Test
    void everyPartComesOnceAndInItsOrderHoweverLongTheTwoAreHeld() {
        for (double held : HELD) {
            assertEquals(List.of(Phase.BEFORE, Phase.THROUGH, Phase.RINGS, Phase.THROW), seen(held, true), "held for " + held);
            assertEquals(List.of(Phase.BEFORE, Phase.GROUND, Phase.OVER), seen(held, false), "held for " + held + ", and it throws nobody");
        }
    }

    @Test
    void anyLengthIsDividedAlike() {
        for (double held : HELD) {
            assertTrue(FlashPhases.lasts(held) > 0.0, "held for " + held + " nothing is seen");
            assertEquals(1.0 / 1.4, FlashPhases.ringsAt(held) / FlashPhases.lasts(held), 1.0E-9, "held for " + held);
        }
    }

    private static List<Phase> seen(double held, boolean throwsHim) {
        List<Phase> seen = new ArrayList<>();
        for (double seconds = -0.1; seconds < 2.5; seconds += 0.01) {
            Phase now = FlashPhases.at(seconds, held, throwsHim);
            if (seen.isEmpty() || seen.getLast() != now) {
                seen.add(now);
            }
        }
        return seen;
    }
}
