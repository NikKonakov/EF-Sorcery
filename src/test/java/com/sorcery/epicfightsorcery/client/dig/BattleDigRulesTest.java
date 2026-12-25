package com.sorcery.epicfightsorcery.client.dig;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Hit or dig in battle mode: a Sorcerer's bare hands, and the test switch "break blocks in battle mode". */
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
    void aComboGoesOnForAsLongAsEpicFightWouldContinueIt() {
        assertTrue(BattleDigRules.comboCanGoOn(0));
        assertTrue(BattleDigRules.comboCanGoOn(16));
        assertFalse(BattleDigRules.comboCanGoOn(17));
    }

    @Test
    void outsideBattleModeTheSwitchDoesNothing() {
        assertFalse(BattleDigRules.digs(false, false, false, true));
    }

    /** The author, Dec 25: in a fight the special matters more than the block under the crosshair. */
    @Test
    void aSorcerersBareHandsStrikeWithTheCrosshairOnABlock() {
        assertTrue(BattleDigRules.fistsStrike(true, true, true, false));
    }

    @Test
    void outsideBattleModeASorcererDigs() {
        assertFalse(BattleDigRules.fistsStrike(false, true, true, false));
    }

    /** {@code BattleDigGameTests} proves who has a Sorcerer's bare hands and who has not. */
    @Test
    void aHumanAndAHandWithAToolOrAWeaponDigAsBefore() {
        assertFalse(BattleDigRules.fistsStrike(true, false, true, false));
    }

    @Test
    void theTestSwitchDigsWithBareHandsToo() {
        assertFalse(BattleDigRules.fistsStrike(true, true, true, true));
    }

    @Test
    void onAnItemFrameEpicFightsAnswerStands() {
        assertFalse(BattleDigRules.fistsStrike(true, true, false, false));
    }
}
