package com.sorcery.epicfightsorcery.defense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import org.junit.jupiter.api.Test;

/** The plain rules of block, dash, dodge and answer: {@link DefenseMove}, {@link DefenseNumbers}, {@link DefenseState}. */
class DefenseRulesTest {

    @Test
    void theDirectionOfTheOneKeyDecides() {
        assertEquals(DefenseMove.DASH, DefenseMove.of(false, 0.0F));
        assertEquals(DefenseMove.DASH, DefenseMove.of(false, -45.0F), "forward and left is still the dash");
        assertEquals(DefenseMove.DASH, DefenseMove.of(false, 45.0F));
        assertEquals(DefenseMove.LEFT, DefenseMove.of(false, -90.0F));
        assertEquals(DefenseMove.RIGHT, DefenseMove.of(false, 90.0F));
        assertEquals(DefenseMove.BACK, DefenseMove.of(true, 0.0F));
        assertEquals(DefenseMove.BACK, DefenseMove.of(true, -45.0F), "back and left goes back");
    }

    @Test
    void everyStylePaysAndGainsSomethingElse() {
        DefenseNumbers plain = DefenseNumbers.defaultsOf(FightingStyle.DIVERGENT);
        DefenseNumbers stepIn = DefenseNumbers.defaultsOf(FightingStyle.STEP_IN);
        DefenseNumbers braced = DefenseNumbers.defaultsOf(FightingStyle.BRACED);
        DefenseNumbers folding = DefenseNumbers.defaultsOf(FightingStyle.FOLDING);
        for (FightingStyle style : FightingStyle.values()) {
            DefenseNumbers numbers = DefenseNumbers.defaultsOf(style);
            assertTrue(plain.blockCost() <= numbers.blockCost(), "nobody blocks cheaper than the shield: " + style.id());
            assertTrue(folding.dodgeProtectedSeconds() >= numbers.dodgeProtectedSeconds(), "nobody is harder to hit than Folding: " + style.id());
            assertTrue(braced.answerPushBlocks() >= numbers.answerPushBlocks(), "nobody makes more room than the rock: " + style.id());
            assertTrue(numbers.stamina(DefenseMove.DASH) <= 5.0F && numbers.stamina(DefenseMove.BACK) <= 5.0F,
                "a full bar of 15 has to pay for three moves: " + style.id());
        }
        assertEquals(2.0F, stepIn.walkCorrection(), "Epic Fight halves the keys, and Step-in walks on as if there were no guard");
        assertEquals(0.0F, braced.walkCorrection(), "the rock stands");
        assertEquals(1.0F, plain.walkCorrection());
        assertEquals(folding.dashProtectedSeconds(), folding.protectedSeconds(DefenseMove.DASH));
        assertEquals(folding.dodgeProtectedSeconds(), folding.protectedSeconds(DefenseMove.LEFT));
        assertTrue(stepIn.answer().isNone(), "the counter of Step-in hits like any punch");
        assertTrue(plain.answer().stuns() && plain.answer().pushes());
    }

    @Test
    void oneStoppedBlowOpensOneAnswerForAWhile() {
        DefenseState state = new DefenseState();
        assertFalse(state.isOpen(0));
        state.open(100, 20, "a block");
        assertTrue(state.isOpen(100) && state.isOpen(119));
        assertFalse(state.isOpen(120));
        assertEquals("a block", state.why());
        state.close();
        assertFalse(state.isOpen(101));
        state.open(200, 0, "switched off in the config");
        assertFalse(state.isOpen(200));
    }

    @Test
    void nobodyIsShovedTwiceInARow() {
        DefenseState state = new DefenseState();
        assertTrue(state.mayShove(7, 100, 40));
        assertFalse(state.mayShove(7, 139, 40));
        assertTrue(state.mayShove(8, 139, 40), "another one");
        assertTrue(state.mayShove(7, 140, 40));
    }

    @Test
    void theWayRoundTheEnemyIsStretchedToWhereHeStands() {
        assertEquals(1.0F, DefensePaths.stretch(1.45), 0.001F, "as drawn");
        assertTrue(DefensePaths.stretch(2.4) > 1.3F);
        assertEquals(1.0F, DefensePaths.stretch(Double.POSITIVE_INFINITY), "nobody there");
        assertEquals(1.6F, DefensePaths.stretch(9.0), 0.001F, "no farther than this");
    }
}
