package com.sorcery.epicfightsorcery.client.dig;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The test switch "break blocks in battle mode": which clicks dig and which stay Epic Fight's hit. */
class BattleDigRulesTest {

    @Test
    void withTheCrosshairOnABlockTheClickDigs() {
        assertTrue(BattleDigRules.digs(true, false, false, true));
    }

    @Test
    void withTheCrosshairOnAMobOrInTheAirItStaysAHit() {
        assertFalse(BattleDigRules.digs(true, false, false, false));
    }

    @Test
    void lockedOnATargetItStaysAHit() {
        assertFalse(BattleDigRules.digs(true, true, false, true));
    }

    @Test
    void duringAComboOrBehindAGuardItStaysAHit() {
        assertFalse(BattleDigRules.digs(true, false, true, true));
    }

    @Test
    void outsideBattleModeTheSwitchDoesNothing() {
        assertFalse(BattleDigRules.digs(false, false, false, true));
    }
}
