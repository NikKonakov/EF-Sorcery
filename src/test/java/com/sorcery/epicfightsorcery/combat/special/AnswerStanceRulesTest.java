package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Opening;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The plain rules of Base's answer stance: {@link AnswerStanceRules}, its keys and its rest. */
class AnswerStanceRulesTest {

    /** Blocks between the two: as near as a zombie comes. */
    private static final double NEAR = 1.2;

    @Test
    void aBlowFromTheFrontIsCaughtWhileHeWaits() {
        assertTrue(AnswerStanceRules.catches(true, true, NEAR));
        assertTrue(AnswerStanceRules.catches(true, true, CounterRules.REACH));
    }

    @Test
    void aBlowFromFurtherThanHisAnswerGetsHitsHim() {
        assertFalse(AnswerStanceRules.catches(true, true, CounterRules.REACH + 0.01));
    }

    /** What bare hands cannot stop: a blow from behind, a shot, fire. */
    @Test
    void whatNoBareHandGuardStopsHitsHim() {
        assertFalse(AnswerStanceRules.catches(true, false, NEAR));
    }

    /** On the way in, when he lowers his arms, and once he has caught one: he catches one blow and is no wall against the others. */
    @Test
    void besidesTheWaitHeCatchesNothing() {
        assertFalse(AnswerStanceRules.catches(false, true, NEAR));
    }

    /** One rest for both ways into Return Blow. While it runs, "sneak" is no dead key from standing: it gives what no key gives. */
    @Test
    void itRestsTogetherWithReturnBlow() {
        assertEquals(SpecialMove.RETURN_BLOW, SpecialMove.ANSWER_STANCE.strikesAs());
        assertEquals(SpecialMove.RETURN_BLOW.hits(), SpecialMove.ANSWER_STANCE.hits());
        assertTrue(SpecialCooldown.rests(SpecialMove.ANSWER_STANCE) && SpecialCooldown.MOVES.contains(SpecialMove.RETURN_BLOW));
        assertTrue(!SpecialCooldown.MOVES.contains(SpecialMove.ANSWER_STANCE), "a rest of its own would be a second one");
        assertTrue(SpecialCooldown.waitsForABlow(SpecialMove.ANSWER_STANCE) && SpecialCooldown.leavesItsKey(SpecialMove.ANSWER_STANCE));
        assertEquals(Optional.of(SpecialMove.TWO_HAND_PUSH), SpecialRules.pick(FightingStyle.DIVERGENT, Situation.STANDING, Held.SNEAK, true, move -> false));
    }

    /** With "sneak" from standing and after a hit of the series before its last one, for Base alone. No other key gives it. */
    @Test
    void onlySneakGivesIt() {
        for (FightingStyle style : FightingStyle.values()) {
            for (Held held : Held.values()) {
                boolean his = style == FightingStyle.DIVERGENT && held == Held.SNEAK;
                assertEquals(his, SpecialRules.pick(style, Situation.STANDING, held).equals(Optional.of(SpecialMove.ANSWER_STANCE)), style + " " + held);
                for (Opening hit : Opening.values()) {
                    assertEquals(his && hit == Opening.COMBO, FollowUps.of(style, hit, held).equals(Optional.of(SpecialMove.ANSWER_STANCE)), style + " " + hit + " " + held);
                }
            }
        }
    }

    /** It is Return Blow in the count of kills and in the strength bars, so the list of a style's specials leaves it out. */
    @Test
    void itIsNoSpecialOfItsOwnInTheList() {
        for (FightingStyle style : FightingStyle.values()) {
            assertTrue(!SpecialRules.all(style).contains(SpecialMove.ANSWER_STANCE), style.name());
        }
        assertTrue(SpecialRules.all(FightingStyle.DIVERGENT).contains(SpecialMove.RETURN_BLOW));
    }
}
