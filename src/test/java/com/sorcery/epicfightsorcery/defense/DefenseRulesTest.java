package com.sorcery.epicfightsorcery.defense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.defense.DefenseState.Kept;
import com.sorcery.epicfightsorcery.defense.DefenseState.Opening;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

/** The plain rules of block, dash, dodge and answer: {@link DefenseMove}, {@link DefenseNumbers}, {@link DefenseState}. */
class DefenseRulesTest {

    @Test
    void theDirectionOfTheOneKeyDecides() {
        assertEquals(DefenseMove.DASH, DefenseMove.of(false, 0.0F));
        assertEquals(DefenseMove.DASH, DefenseMove.of(false, -10.0F), "a hair aside is still the dash");
        assertEquals(DefenseMove.SLANT_LEFT, DefenseMove.of(false, -45.0F), "forward and left goes past the enemy");
        assertEquals(DefenseMove.SLANT_RIGHT, DefenseMove.of(false, 45.0F));
        assertEquals(DefenseMove.LEFT, DefenseMove.of(false, -90.0F));
        assertEquals(DefenseMove.RIGHT, DefenseMove.of(false, 90.0F));
        assertEquals(DefenseMove.BACK, DefenseMove.of(true, 0.0F));
        assertEquals(DefenseMove.BACK, DefenseMove.of(true, -45.0F), "back and left goes back");
    }

    /** The author, Dec 26: forward and aside is one more way to dodge, and no cheaper or safer one. */
    @Test
    void onTheSlantItIsADodgeToThatSide() {
        for (DefenseMove move : DefenseMove.values()) {
            assertEquals(move.side(), move.withoutSlant().side());
            assertEquals(move.isSlant(), move != move.withoutSlant());
        }
        assertEquals(DefenseMove.LEFT, DefenseMove.SLANT_LEFT.withoutSlant());
        for (FightingStyle style : FightingStyle.values()) {
            DefenseNumbers numbers = DefenseNumbers.defaultsOf(style);
            assertEquals(numbers.stamina(DefenseMove.LEFT), numbers.stamina(DefenseMove.SLANT_LEFT));
            assertEquals(numbers.protectedSeconds(DefenseMove.RIGHT), numbers.protectedSeconds(DefenseMove.SLANT_RIGHT));
        }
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
            assertEquals(switch (style) {
                case STEP_IN -> 2.0F;
                case FOLDING -> DefenseNumbers.REST / 2.0F;
                default -> DefenseNumbers.REST;
            }, numbers.dashRestSeconds(), "Folding's dash comes back twice as fast, the strongest one slowly: " + style.id());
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

    /** The author, Dec 26: "not within a second but within a quarter of a second", from when he hears the blow. */
    @Test
    void aBlockIsAnsweredWithinAQuarterOfASecond() {
        DefenseState state = new DefenseState();
        state.open(100, DefenseState.ticksToAnswerABlock(0.25F, 0), Opening.BLOCK);
        state.pressed(105);
        assertEquals(Optional.of(Opening.BLOCK), state.answeredByThePress());
        state.pressed(107);
        assertEquals(Optional.empty(), state.answeredByThePress());
        assertEquals(DefenseState.ticksToAnswerABlock(0.25F, 0) + 2, DefenseState.ticksToAnswerABlock(0.25F, 100), "he hears it later, and his key comes later");
        assertEquals(DefenseState.ticksToAnswerABlock(0.25F, 200), DefenseState.ticksToAnswerABlock(0.25F, 900), "but no more than a fifth of a second");
        assertEquals(0, DefenseState.ticksToAnswerABlock(0.0F, 100), "switched off in the config");
    }

    /** Whoever hammers the key would never have to look. */
    @Test
    void aPressFromBeforeTheBlowAnswersNothing() {
        DefenseState state = new DefenseState();
        state.pressed(99);
        state.open(100, 6, Opening.BLOCK);
        assertEquals(Optional.empty(), state.answeredByThePress());
        state.pressed(100);
        assertEquals(Optional.of(Opening.BLOCK), state.answeredByThePress());
    }

    @Test
    void oneBlowIsOneAnswerAndOnlyTheZoneRests() {
        DefenseState state = new DefenseState();
        assertTrue(state.mayZone(0));
        state.open(100, 6, Opening.BLOCK);
        state.punished();
        assertFalse(state.isOpen(101), "one for one blocked blow");
        state.open(110, 6, Opening.BLOCK);
        state.zoneBegins(111, 60);
        assertFalse(state.isOpen(111));
        assertFalse(state.mayZone(170));
        assertTrue(state.mayZone(171));
        state.open(120, 6, Opening.BLOCK);
        assertTrue(state.isOpen(120), "a Punish can be had all the same");
    }

    /** The special key is the counter after a parry and after nothing else. */
    @Test
    void theCounterIsOpenAfterAParry() {
        DefenseState state = new DefenseState();
        assertEquals(0, state.counterTicksLeft(100));
        state.open(100, 20, Opening.PARRY);
        assertEquals(20, state.counterTicksLeft(100));
        assertEquals(1, state.counterTicksLeft(119));
        assertEquals(0, state.counterTicksLeft(120));
        state.open(130, 20, Opening.DODGE);
        assertEquals(0, state.counterTicksLeft(130));
        state.open(140, 6, Opening.BLOCK);
        assertEquals(0, state.counterTicksLeft(140));
    }

    @Test
    void whatHePressesBeforeThePunishOfAParryHasLandedIsKept() {
        DefenseState state = new DefenseState();
        state.parried(OptionalInt.of(7));
        state.keep(Kept.ATTACK);
        state.keep(Kept.SPECIAL);
        state.punishesByItself();
        assertTrue(state.isPunishingByItself());
        assertEquals(Kept.SPECIAL, state.noPunishIsComing(), "the last one counts");
        assertFalse(state.isPunishingByItself());
        assertTrue(state.parried().isEmpty());
        assertEquals(Kept.NOTHING, state.noPunishIsComing(), "once");
        state.keep(Kept.ATTACK);
        state.parried(OptionalInt.empty());
        assertEquals(Kept.NOTHING, state.noPunishIsComing(), "a press in an old parry says nothing about the next");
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

        state.begins(200, 1.2F, 218);
        assertEquals(1, state.missing(219, 1.2F), "too late for the second one, and the first is not back");
        assertEquals(0, state.missing(224, 1.2F));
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
