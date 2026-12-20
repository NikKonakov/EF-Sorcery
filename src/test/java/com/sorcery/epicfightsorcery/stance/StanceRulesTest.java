package com.sorcery.epicfightsorcery.stance;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StanceRulesTest {

    @Test
    void aSorcererWithEmptyHandsStandsInTheStanceInBattleMode() {
        assertTrue(StanceRules.takesStance(true, true, true, true));
    }

    @Test
    void aHumanKeepsThePlainIdle() {
        assertFalse(StanceRules.takesStance(false, true, true, true));
    }

    @Test
    void vanillaModeKeepsThePlainIdle() {
        assertFalse(StanceRules.takesStance(true, false, true, true));
    }

    @Test
    void anythingInTheMainHandKeepsThePlainIdle() {
        assertFalse(StanceRules.takesStance(true, true, false, true));
    }

    @Test
    void walkingCrouchingAndAttackingAreLeftAlone() {
        assertFalse(StanceRules.takesStance(true, true, true, false));
    }
}
