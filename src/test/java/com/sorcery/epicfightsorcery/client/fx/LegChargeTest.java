package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LegChargeTest {

    private static final double PICTURE = 0.02;
    private final LegCharge charge = new LegCharge();

    private void charges(double share, double seconds) {
        charge.goesOn(true, share, false, seconds, PICTURE);
    }

    private void isLetGo(boolean jumps, double from, double until) {
        for (double seconds = from; seconds <= until; seconds += PICTURE) {
            charge.goesOn(false, 0.0, jumps, seconds, PICTURE);
        }
    }

    @Test
    void atFirstOnlyTheHeelsAreLit() {
        charges(0.0, 0.0);
        assertEquals(0.0, charge.lower() + charge.upper());
        charges(LegCharge.ONLY_THE_HEELS, 0.1);
        assertEquals(0.0, charge.lower() + charge.upper());
    }

    @Test
    void itClimbsTheLowerLegFirstAndThenTheThigh() {
        double before = -1.0;
        for (double share = 0.0; share <= 1.0; share += 0.05) {
            charges(share, share);
            assertTrue(charge.lower() + charge.upper() >= before, "it never sinks while he charges");
            assertTrue(charge.upper() == 0.0 || charge.lower() == 1.0, "no thigh burns over a leg that does not");
            before = charge.lower() + charge.upper();
        }
        charges(1.0, 1.0);
        assertEquals(1.0, charge.lower());
        assertEquals(1.0, charge.upper(), 1.0E-9);
        assertEquals(1.0, charge.burnsAt(0.80), 1.0E-9);
    }

    @Test
    void aFullChargeFlashesOnce() {
        charges(0.9, 0.7);
        assertFalse(charge.flashes(0.7));
        charges(1.0, 0.8);
        assertTrue(charge.flashes(0.8));
        charges(1.0, 0.8 + LegCharge.FLASH_LASTS + PICTURE);
        assertFalse(charge.flashes(0.8 + LegCharge.FLASH_LASTS + PICTURE), "he holds it on, and it is over");
    }

    @Test
    void aChargeThatIsToldLowerForAMomentNeitherSinksNorFlashesAgain() {
        charges(1.0, 1.0);
        charges(0.4, 1.0 + LegCharge.FLASH_LASTS);
        assertEquals(1.0, charge.level());
        charges(1.0, 1.02 + LegCharge.FLASH_LASTS);
        assertFalse(charge.flashes(1.02 + LegCharge.FLASH_LASTS));
        isLetGo(true, 1.3, 1.32);
        charges(0.0, 1.34);
        assertEquals(0.0, charge.level(), "the next charge begins anew");
    }

    @Test
    void theLegsBurnOnIntoTheJumpAndThenGoOut() {
        charges(1.0, 1.0);
        isLetGo(true, 1.02, 1.02 + LegCharge.STAYS - 2.0 * PICTURE);
        assertEquals(1.0, charge.level());
        isLetGo(true, 1.02 + LegCharge.STAYS, 1.02 + LegCharge.STAYS + LegCharge.GOES + 2.0 * PICTURE);
        assertEquals(0.0, charge.level());
    }

    @Test
    void aChargeThatIsBrokenOffGoesOutAtOnce() {
        charges(1.0, 1.0);
        isLetGo(false, 1.02, 1.02 + LegCharge.GOES + 2.0 * PICTURE);
        assertEquals(0.0, charge.level());
    }
}
