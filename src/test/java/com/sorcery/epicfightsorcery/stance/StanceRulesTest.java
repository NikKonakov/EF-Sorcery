package com.sorcery.epicfightsorcery.stance;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StanceRulesTest {

    @Test
    void theStanceIsShownWhileTheWindupLasts() {
        assertTrue(StanceRules.showsStance(true, true));
    }

    @Test
    void standingStillWithoutAWindupKeepsThePlainIdle() {
        assertFalse(StanceRules.showsStance(false, true));
    }

    @Test
    void crouchingSwimmingAndAttackingAreLeftAloneEvenInAWindup() {
        assertFalse(StanceRules.showsStance(true, false));
        assertFalse(StanceRules.showsStance(false, false));
    }
}
