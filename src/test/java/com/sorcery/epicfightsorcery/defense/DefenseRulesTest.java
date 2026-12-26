package com.sorcery.epicfightsorcery.defense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.defense.DefenseState.Opening;
import java.util.Optional;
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
            for (DefenseMove move : DefenseMove.values()) {
                float further = folding.blocks(move) - numbers.blocks(move);
                if (style == FightingStyle.STEP_IN && move == DefenseMove.DASH) {
                    assertTrue(further < 0.0F, "the strongest single dash is Step-in's");
                    continue;
                }
                assertTrue(style == FightingStyle.FOLDING || numbers.blocks(move) == plain.blocks(move) && further >= 0.0F,
                    "everybody dodges as far as the next, and Folding furthest: " + style.id() + " " + move);
            }
            assertEquals(style == FightingStyle.STEP_IN, numbers.dashRestSeconds() > 0.0F, "only the strongest dash has to come back: " + style.id());
        }
        assertEquals(1.0F, stepIn.guardWalk(), "Step-in walks on as if there were no guard");
        assertEquals(0.0F, braced.guardWalk(), "the rock stands");
        assertEquals(folding.dashProtectedSeconds(), folding.protectedSeconds(DefenseMove.DASH));
        assertEquals(folding.dodgeProtectedSeconds(), folding.protectedSeconds(DefenseMove.LEFT));
        assertTrue(stepIn.answer().isNone(), "the counter of Step-in hits like any punch");
        assertTrue(plain.answer().stuns() && plain.answer().pushes());
    }

    @Test
    void oneStoppedBlowOpensOneAnswerForAWhile() {
        DefenseState state = new DefenseState();
        assertFalse(state.isOpen(0));
        state.open(100, 20, Opening.BLOCK);
        assertTrue(state.isOpen(100) && state.isOpen(119));
        assertFalse(state.isOpen(120));
        assertEquals(Optional.of(Opening.BLOCK), state.opening(100));
        assertEquals(Optional.empty(), state.opening(120));
        state.close();
        assertFalse(state.isOpen(101));
        state.open(200, 0, Opening.DODGE);
        assertFalse(state.isOpen(200), "switched off in the config");
    }

    /** Whoever clicks fast after a Punish must not punch himself out of his guard. */
    @Test
    void aPunishUsesTheAnswerUpAndTheNextClicksDoNothing() {
        DefenseState state = new DefenseState();
        assertFalse(state.hasJustPunished(0));
        state.open(100, 20, Opening.BLOCK);
        state.punished();
        assertFalse(state.isOpen(105), "one for one blocked blow");
        assertTrue(state.hasJustPunished(119));
        assertFalse(state.hasJustPunished(120));
        state.open(110, 20, Opening.BLOCK);
        assertTrue(state.isOpen(110), "the next blow gives the next one");
        state.punishesByItself();
        assertTrue(state.isPunishingByItself());
        state.punished();
        assertFalse(state.isPunishingByItself(), "this one he has clicked for");
    }

    @Test
    void aDodgeMayHaveToWait() {
        DefenseState state = new DefenseState();
        assertEquals(0, state.missing(0, 1.5F));
        assertEquals(1.0F, state.next(0, 0.0F, 1.5F));
        state.begins(100, 1.5F, 0);
        assertEquals(1, state.missing(129, 1.5F));
        assertEquals(0, state.missing(130, 1.5F));
        assertEquals(0.5F, state.next(115, 0.0F, 1.5F), 0.001F);
        assertEquals(0, state.missing(101, 0.0F), "a style without a rest");
        state.begins(200, 0.0F, 0);
        assertEquals(0, state.missing(200, 1.5F), "a dash uses none up");
    }

    @Test
    void theStrongestDashHasToComeBack() {
        DefenseState state = new DefenseState();
        assertEquals(1.0F, state.dashNext(0, 0.0F, 2.0F), "never dashed");
        state.begins(100, 0.0F, 0);
        state.dashBegins(100, 2.0F);
        assertEquals(0.0F, state.dashNext(100, 0.0F, 2.0F));
        assertEquals(0.5125F, state.dashNext(120, 0.5F, 2.0F), 0.001F);
        assertTrue(state.dashNext(139, 0.0F, 2.0F) < 1.0F);
        assertEquals(1.0F, state.dashNext(140, 0.0F, 2.0F));
        assertEquals(1.0F, state.dashNext(101, 0.0F, 0.0F), "a dash without a rest");
        assertEquals(0, state.missing(101, 2.5F), "it uses no dodge up");
        state.begins(110, 2.5F, 0);
        assertTrue(state.dashNext(120, 0.0F, 2.0F) == 0.5F, "a dodge does not bring it back sooner or later");
    }

    @Test
    void usedDodgesComeBackOneAfterTheOther() {
        DefenseState state = new DefenseState();
        state.begins(100, 2.5F, 0);
        state.begins(110, 2.5F, 0);
        assertEquals(2, state.missing(110, 2.5F));
        assertEquals(0.2F, state.next(110, 0.0F, 2.5F), 0.001F);
        assertEquals(0.21F, state.next(110, 0.5F, 2.5F), 0.001F);
        assertEquals(2, state.missing(149, 2.5F));
        assertEquals(1, state.missing(150, 2.5F));
        assertEquals(0.0F, state.next(150, 0.0F, 2.5F), 0.001F);
        assertEquals(1, state.missing(199, 2.5F));
        assertEquals(0, state.missing(200, 2.5F));
    }

    @Test
    void theClientKnowsOfItsOwnDodge() {
        DefenseState state = new DefenseState();
        assertTrue(state.granted().isEmpty(), "nothing asked");
        state.asks(new DefenseState.Asked(DefenseMove.LEFT, false));
        assertEquals(0, state.missing(110, 1.5F), "asked is not granted");
        assertEquals(DefenseMove.LEFT, state.granted().orElseThrow().move());
        assertTrue(state.granted().isEmpty(), "one answer for one press");
    }

    @Test
    void aSecondDodgeMayFollowForAMoment() {
        DefenseState state = new DefenseState();
        assertFalse(state.maySecond(0));
        state.begins(100, 0.0F, 118);
        assertTrue(state.maySecond(118) && !state.maySecond(119));
        assertFalse(state.inSecond());
        assertEquals(10.0F / 19.0F, state.pairNext(110, 0.0F), 0.001F);
        state.secondBegins(110, 1.8F);
        assertTrue(state.inSecond());
        assertFalse(state.maySecond(110), "no third one");
        assertFalse(state.hasRestedFromAPair(145));
        assertTrue(state.hasRestedFromAPair(146));
        assertEquals(0.5F, state.pairNext(128, 0.0F), 0.001F);
        assertEquals(1.0F, state.pairNext(146, 0.0F));
        state.begins(150, 0.0F, 0);
        assertFalse(state.inSecond());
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

    /** A special may follow a dodge to its side for a moment. A dash, a dodge back or that special itself ends it. */
    @Test
    void theSideOfADodgeIsRememberedForAMoment() {
        DefenseState state = new DefenseState();
        assertEquals(0, state.sideJustDodgedTo(100L));
        state.stepBegins(100L, -1, 15);
        assertEquals(-1, state.sideJustDodgedTo(100L));
        assertEquals(-1, state.sideJustDodgedTo(114L));
        assertEquals(0, state.sideJustDodgedTo(115L));
        state.stepBegins(200L, 1, 15);
        assertEquals(1, state.sideJustDodgedTo(201L));
        state.stepBegins(202L, 0, 15);
        assertEquals(0, state.sideJustDodgedTo(203L));
    }
}
