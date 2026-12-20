package com.sorcery.epicfightsorcery.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Who can be part of a real fight (roadmap step 2.2, design doc section 9). */
class CombatRulesTest {

    @Test
    void anOrdinaryMobCanBeAnOpponent() {
        assertTrue(CombatRules.canBeOpponent(true, false, false, false));
    }

    @Test
    void aPlayerIsNeverAnOpponent() {
        assertFalse(CombatRules.canBeOpponent(false, true, false, false));
        // Even if some mod made a player count as a mob.
        assertFalse(CombatRules.canBeOpponent(true, true, false, false));
    }

    @Test
    void somethingThatIsNotAMobIsNeverAnOpponent() {
        // An armor stand, an arrow, a boat.
        assertFalse(CombatRules.canBeOpponent(false, false, false, false));
    }

    @Test
    void aMobOnTheExclusionTagIsNeverAnOpponent() {
        assertFalse(CombatRules.canBeOpponent(true, false, true, false));
    }

    @Test
    void aMobFromASpawnerIsNeverAnOpponent() {
        assertFalse(CombatRules.canBeOpponent(true, false, false, true));
    }

    @Test
    void aSurvivalPlayerOnNormalDifficultyCanFight() {
        assertTrue(CombatRules.canFight(false, false, false, true));
    }

    @Test
    void nobodyFightsInCreativeSpectatorOrPeaceful() {
        assertFalse(CombatRules.canFight(true, false, false, true));
        assertFalse(CombatRules.canFight(false, true, false, true));
        assertFalse(CombatRules.canFight(false, false, true, true));
    }

    @Test
    void aDeadPlayerFightsNobody() {
        assertFalse(CombatRules.canFight(false, false, false, false));
    }
}
