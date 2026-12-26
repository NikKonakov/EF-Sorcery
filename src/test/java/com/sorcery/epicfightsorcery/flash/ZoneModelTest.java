package com.sorcery.epicfightsorcery.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.flash.FlashMove.Situation;
import org.junit.jupiter.api.Test;

/** The Zone, one rule per test, with the first values. */
class ZoneModelTest {
    private static final float CLOSE = 0.0001F;
    private static final ZoneTuning T = ZoneTuning.START;

    @Test
    void theHarderTheMoveTheLongerTheZone() {
        assertEquals(100, ZoneModel.openTicks(Situation.SERIES, T));
        assertEquals(140, ZoneModel.openTicks(Situation.DEFENCE, T));
        assertEquals(200, ZoneModel.openTicks(Situation.SIGNATURE, T));
    }

    @Test
    void aFurtherBlackFlashAddsThreeSeconds() {
        assertEquals(100, ZoneModel.afterNextFlash(40, T));
    }

    @Test
    void oneZoneHoldsFourBlackFlashes() {
        assertTrue(ZoneModel.mayFlashAgain(1, T));
        assertTrue(ZoneModel.mayFlashAgain(3, T));
        assertFalse(ZoneModel.mayFlashAgain(4, T));
    }

    @Test
    void theLongestZoneIsUnderTwentySeconds() {
        int ticks = ZoneModel.openTicks(Situation.SIGNATURE, T);
        for (int flashes = 1; ZoneModel.mayFlashAgain(flashes, T); flashes++) {
            ticks = ZoneModel.afterNextFlash(ticks, T);
        }
        assertEquals(380, ticks);
    }

    @Test
    void aBlowThatHurtsHimTakesASecond() {
        assertEquals(80, ZoneModel.afterBlowTaken(100, T));
        assertEquals(0, ZoneModel.afterBlowTaken(10, T));
    }

    @Test
    void theGaugeSleepsAsLongAsTheZoneLasted() {
        assertEquals(140, ZoneModel.sleepTicks(140, T));
    }

    @Test
    void everyBlowIsAFifthHarderInTheZoneAndOnlyThere() {
        assertEquals(1.2F, ZoneModel.damageFactor(true, T), CLOSE);
        assertEquals(1.0F, ZoneModel.damageFactor(false, T), CLOSE);
    }

    @Test
    void theRimShowsWhatIsLeft() {
        assertEquals(0.25F, ZoneModel.left(50, 200), CLOSE);
        assertEquals(1.0F, ZoneModel.left(260, 200), CLOSE);
    }
}
