package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What the display shows of the energy key, frame by frame. */
class FocusPressTest {

    private final FocusPress press = new FocusPress();

    @Test
    void theFocusIsActivatedWhileTheKeyIsOnAndABlowIsReady() {
        assertEquals(FocusPress.Now.NOTHING, this.press.update(false, true, 1000L));
        assertEquals(0.0F, this.press.update(true, true, 1100L).armed());
        assertEquals(0.5F, this.press.update(true, true, 1600L).armed(), 0.001F);
        assertEquals(FocusPress.Now.NOTHING, this.press.update(false, true, 1700L));
        assertEquals(0.0F, this.press.update(true, true, 1800L).armed(), "a new press begins anew");
    }

    @Test
    void aPressWithTooLittleFocusIsRefusedForAMoment() {
        assertEquals(new FocusPress.Now(-1.0F, 0.0F), this.press.update(true, false, 1000L));
        // Told once, also when the key was let go or is held on.
        assertTrue(this.press.update(false, false, 1200L).refused() > 0.0F);
        assertEquals(FocusPress.Now.NOTHING, this.press.update(false, false, 1000L + FocusPress.REFUSED_MILLIS));
        this.press.update(true, false, 5000L);
        assertEquals(FocusPress.Now.NOTHING, this.press.update(true, false, 6000L));
    }

    @Test
    void aHeldKeyWaitsForTheFocusAndIsNotRefusedAfterTheLastBlow() {
        this.press.update(true, false, 1000L);
        assertEquals(new FocusPress.Now(0.0F, -1.0F), this.press.update(true, true, 1300L), "the Focus grew while the key was held");
        assertEquals(FocusPress.Now.NOTHING, this.press.update(true, false, 1400L), "the blow took it");
    }

    @Test
    void afterARespawnNothingIsLeftOfTheOldPress() {
        this.press.update(true, true, 1000L);
        this.press.forget();
        assertEquals(0.0F, this.press.update(true, true, 2000L).armed());
    }
}
