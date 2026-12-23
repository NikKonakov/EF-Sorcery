package com.sorcery.epicfightsorcery.stance;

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

    @Test
    void clientsHearOfTheStartAndTheEndOfAWindup() {
        assertTrue(StanceRules.mustTellClients(true, false));
        assertTrue(StanceRules.mustTellClients(false, true));
    }

    @Test
    void clientsHearNothingWhileNothingChanges() {
        assertFalse(StanceRules.mustTellClients(true, true));
        assertFalse(StanceRules.mustTellClients(false, false));
    }
}
