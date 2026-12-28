package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LandingSoundTest {

    @Test
    void thePunchesOfTheCounterGrowAndNeverReachTheBlowThatEndsThem() {
        assertEquals(0.5F, LandingSound.volume(SpecialHit.COUNTER_PUNCH, 0.0F), 0.001F);
        assertEquals(0.8F, LandingSound.volume(SpecialHit.COUNTER_PUNCH, 1.0F), 0.001F);
        assertTrue(LandingSound.pitch(SpecialHit.COUNTER_PUNCH, 1.0F) > LandingSound.pitch(SpecialHit.COUNTER_PUNCH, 0.0F));
        assertEquals(1.0F, LandingSound.volume(SpecialHit.COUNTER_LAST, 0.0F));
        assertEquals(1.0F, LandingSound.pitch(SpecialHit.COUNTER_LAST, 0.0F));
    }

    @Test
    void theShortBlowsInsideASeriesHaveNoWeight() {
        assertFalse(SpecialHit.LIVER_BLOW.soundsHeavy());
        assertFalse(SpecialHit.KNEE_CHIN.soundsHeavy());
        assertFalse(SpecialHit.KNEE_UP.soundsHeavy());
        assertTrue(SpecialHit.DROPKICK.soundsHeavy());
        assertTrue(SpecialHit.FLYING_KICK.soundsHeavy());
    }
}
