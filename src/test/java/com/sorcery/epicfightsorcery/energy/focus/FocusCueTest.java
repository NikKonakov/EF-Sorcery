package com.sorcery.epicfightsorcery.energy.focus;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** What the ring at the crosshair says: only what the energy key would really do at this moment. */
class FocusCueTest {

    @Test
    void nothingIsShownWhileNothingWaitsForTheKey() {
        for (boolean keyPaysIt : new boolean[] {false, true}) {
            for (boolean focusCouldPay : new boolean[] {false, true}) {
                assertEquals(FocusCue.NONE, FocusCue.of(false, keyPaysIt, focusCouldPay));
            }
        }
    }

    @Test
    void theRingIsOpenOnlyWhileAPressWouldBePaid() {
        assertEquals(FocusCue.OPEN, FocusCue.of(true, false, true));
        assertEquals(FocusCue.NONE, FocusCue.of(true, false, false), "too little Focus, or not yet the step: a press would give nothing");
    }

    @Test
    void theKeyThatIsOnAndPaidIsShownAsTaken() {
        assertEquals(FocusCue.TAKEN, FocusCue.of(true, true, true));
        assertEquals(FocusCue.TAKEN, FocusCue.of(true, true, false), "a key that pays is believed before a guess about the Focus");
    }
}
