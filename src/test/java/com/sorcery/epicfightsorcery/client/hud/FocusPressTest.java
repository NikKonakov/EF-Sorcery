package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.energy.focus.FocusSigns;
import org.junit.jupiter.api.Test;

/** What the display shows of the energy key, frame by frame. */
class FocusPressTest {

    private final FocusPress press = new FocusPress();

    @Test
    void theFocusIsActivatedWhileTheKeyIsOnAndABlowIsReady() {
        assertEquals(FocusPress.Now.NOTHING, this.press.update(false, true, false, 1.0F, 1000L));
        assertEquals(0.0F, this.press.update(true, true, false, 1.0F, 1100L).armed());
        assertEquals(0.5F, this.press.update(true, true, false, 1.0F, 1600L).armed(), 0.001F);
        assertEquals(FocusPress.Now.NOTHING, this.press.update(false, true, false, 1.0F, 1700L));
        assertEquals(0.0F, this.press.update(true, true, false, 1.0F, 1800L).armed(), "a new press begins anew");
    }

    @Test
    void aPressWithTooLittleFocusIsRefusedForAMoment() {
        assertEquals(new FocusPress.Now(-1.0F, 0.0F, 0.0F), this.press.update(true, false, false, 1.0F, 1000L));
        // Told once, also when the key was let go or is held on.
        assertTrue(this.press.update(false, false, false, 1.0F, 1200L).refused() > 0.0F);
        assertEquals(FocusPress.Now.NOTHING, this.press.update(false, false, false, 1.0F, 1000L + FocusPress.REFUSED_MILLIS));
        this.press.update(true, false, false, 1.0F, 5000L);
        assertEquals(FocusPress.Now.NOTHING, this.press.update(true, false, false, 1.0F, 6000L));
    }

    @Test
    void aHeldKeyWaitsForTheFocusAndIsNotRefusedAfterTheLastBlow() {
        this.press.update(true, false, false, 1.0F, 1000L);
        assertEquals(new FocusPress.Now(0.0F, -1.0F, 0.0F), this.press.update(true, true, false, 1.0F, 1300L), "the Focus grew while the key was held");
        assertEquals(FocusPress.Now.NOTHING, this.press.update(true, false, false, 1.0F, 1400L), "the blow took it");
    }

    @Test
    void afterARespawnNothingIsLeftOfTheOldPress() {
        this.press.update(true, true, false, 1.0F, 1000L);
        this.press.forget();
        assertEquals(0.0F, this.press.update(true, true, false, 1.0F, 2000L).armed());
    }

    @Test
    void afterAPunchWithEnergyItsSecondImpactIsOnItsWay() {
        this.press.update(true, true, false, 1.0F, 1000L);
        assertEquals(1.0F, this.press.update(true, false, true, 1.0F, 1100L).flying());
        assertEquals(0.5F, this.press.update(false, false, false, 1.0F, 1600L).flying(), 0.001F);
        assertEquals(0.0F, this.press.update(false, false, false, 1.0F, 2100L).flying());

        // The end of the key may be told a moment before the blow. Long after it, a smaller Focus is something else.
        this.press.update(true, true, false, 1.0F, 5000L);
        this.press.update(false, true, false, 1.0F, 5050L);
        assertEquals(1.0F, this.press.update(false, false, true, 1.0F, 5100L).flying());
        this.press.update(false, true, false, 1.0F, 9000L);
        assertEquals(0.0F, this.press.update(false, false, true, 1.0F, 9100L).flying());
    }

    @Test
    void aWeaponHasNoSecondImpact() {
        this.press.update(true, true, false, 0.0F, 1000L);
        assertEquals(0.0F, this.press.update(true, false, true, 0.0F, 1100L).flying());
    }

    /** A part of a special that did not come is shown like a refused press, with what it would have needed. */
    @Test
    void whatASpecialWasShortOfTakesTheSameSign() {
        FocusSigns signs = new FocusSigns();
        assertEquals(FocusPress.Now.NOTHING, FocusPress.Now.NOTHING.with(signs, 1000L));
        signs.toldShort(0.5F, 0.2F, 1000L);
        assertEquals(new FocusPress.Now(-1.0F, 0.0F, 0.0F, 0.5F), FocusPress.Now.NOTHING.with(signs, 1000L));
    }
}
