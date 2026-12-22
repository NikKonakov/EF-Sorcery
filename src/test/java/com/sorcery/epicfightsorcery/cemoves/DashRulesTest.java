package com.sorcery.epicfightsorcery.cemoves;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The dash of a Sorcerer: who is given it, when it goes backward by itself, and how long a
 * blocked hit holds the player.
 */
class DashRulesTest {

    @Test
    void aSorcererWithAnEmptyDodgeSlotGetsTheSkill() {
        assertTrue(DashRules.shouldGiveDodgeSkill(true, true));
    }

    @Test
    void aHumanAndAFilledSlotAreLeftAlone() {
        assertFalse(DashRules.shouldGiveDodgeSkill(false, true));
        assertFalse(DashRules.shouldGiveDodgeSkill(true, false));
        assertFalse(DashRules.shouldGiveDodgeSkill(false, false));
    }

    @Test
    void outOfABlockWithNoKeyTheDashGoesBackward() {
        assertTrue(DashRules.goesBackwardWithNoKey(true, true, false));
    }

    @Test
    void withAKeyHeldEpicFightsDirectionStands() {
        assertFalse(DashRules.goesBackwardWithNoKey(true, true, true));
    }

    @Test
    void outsideABlockAndForAHumanNothingChanges() {
        // Not guarding: Epic Fight's dodge with no key goes forward, as always.
        assertFalse(DashRules.goesBackwardWithNoKey(true, false, false));
        assertFalse(DashRules.goesBackwardWithNoKey(false, true, false));
        assertFalse(DashRules.goesBackwardWithNoKey(false, false, false));
    }

    @Test
    void theRecoilLockIsShorterThanTheGapBetweenTwoBlockedHits() {
        // A mob in touch lands a blocked hit every 10 ticks, half a second.
        assertTrue(DashRules.GUARD_RECOIL_LOCK_SECONDS < 0.5F);
    }
}
