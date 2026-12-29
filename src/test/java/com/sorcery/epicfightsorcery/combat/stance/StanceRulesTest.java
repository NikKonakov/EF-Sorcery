package com.sorcery.epicfightsorcery.combat.stance;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StanceRulesTest {

    @Test
    void theStanceIsShownWhileTheWindupLasts() {
        assertTrue(StanceRules.showsStance(true, true, false));
    }

    @Test
    void standingStillWithoutAWindupKeepsThePlainIdle() {
        assertFalse(StanceRules.showsStance(false, true, false));
    }

    @Test
    void crouchingSwimmingAndAttackingAreLeftAloneEvenInAWindup() {
        assertFalse(StanceRules.showsStance(true, false, false));
        assertFalse(StanceRules.showsStance(false, false, false));
    }

    @Test
    void bareHandsKeepTheStanceAndTheWalkOfTheirOwnStyle() {
        assertFalse(StanceRules.showsStance(true, true, true));
        assertFalse(StanceRules.showsStance(false, true, true));
    }
}
