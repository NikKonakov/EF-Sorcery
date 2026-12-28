package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.rules.FightVerdict.Limit;
import org.junit.jupiter.api.Test;

/** Who can be part of a real fight (roadmap step 2.2, design doc section 9). */
class CombatRulesTest {

    @Test
    void anOrdinaryMobCanBeAnOpponent() {
        assertEquals(Limit.NONE, CombatRules.limitOfOpponent(true, false, false, false));
    }

    @Test
    void aPlayerIsNeverAnOpponent() {
        assertEquals(Limit.NOT_A_MOB, CombatRules.limitOfOpponent(false, true, false, false));
        // Even if some mod made a player count as a mob.
        assertEquals(Limit.NOT_A_MOB, CombatRules.limitOfOpponent(true, true, false, false));
    }

    @Test
    void somethingThatIsNotAMobIsNeverAnOpponent() {
        // An armor stand, an arrow, a boat.
        assertEquals(Limit.NOT_A_MOB, CombatRules.limitOfOpponent(false, false, false, false));
    }

    @Test
    void aMobOnTheExclusionTagIsNoOpponent() {
        assertEquals(Limit.EXCLUDED, CombatRules.limitOfOpponent(true, false, true, false));
    }

    @Test
    void aMobFromASpawnerIsNoOpponent() {
        assertEquals(Limit.SPAWNER, CombatRules.limitOfOpponent(true, false, false, true));
    }

    @Test
    void aSurvivalPlayerOnNormalDifficultyCanFight() {
        assertEquals(Limit.NONE, CombatRules.limitOfPlayer(false, false, false, true));
    }

    @Test
    void nobodyFightsInCreativeSpectatorOrPeaceful() {
        assertEquals(Limit.CREATIVE, CombatRules.limitOfPlayer(true, false, false, true));
        assertEquals(Limit.SPECTATOR, CombatRules.limitOfPlayer(false, true, false, true));
        assertEquals(Limit.PEACEFUL, CombatRules.limitOfPlayer(false, false, true, true));
    }

    @Test
    void aDeadPlayerFightsNobodyNotEvenInCreative() {
        assertEquals(Limit.DEAD, CombatRules.limitOfPlayer(false, false, false, false));
        // Named before creative, because debug mode lifts creative and not this.
        assertEquals(Limit.DEAD, CombatRules.limitOfPlayer(true, false, true, false));
    }

    @Test
    void aBlowGivesSomethingAgainstAHostileKindOrWhoeverFightsBack() {
        assertTrue(CombatRules.givesAGain(true, true, false), "a zombie, also with the very first blow");
        assertTrue(CombatRules.givesAGain(true, false, true), "a wolf that fights him");
        assertFalse(CombatRules.givesAGain(true, false, false), "a cow");
        assertFalse(CombatRules.givesAGain(false, true, true), "whoever can be no opponent gives nothing, whatever he does");
    }
}
