package com.sorcery.epicfightsorcery.combat.defense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Kept;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Opening;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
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

    /** Forward and aside is one more way to dodge, and no cheaper or safer one. */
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
                if (move == DefenseMove.DASH) {
                    // As far as the hit out of a run, and only the rock's is short.
                    assertTrue(style == FightingStyle.BRACED ? further > 0.0F : further == 0.0F, "the dash of " + style.id() + " goes " + numbers.blocks(move));
                    assertTrue(numbers.blocks(move) >= DefenseNumbers.drawnDashBlocks(style), "no dash is shorter than drawn: " + style.id());
                    continue;
                }
                assertTrue(style == FightingStyle.FOLDING || numbers.blocks(move) == plain.blocks(move) && further >= 0.0F,
                    "everybody dodges as far as the next, and Folding furthest: " + style.id() + " " + move);
            }
            for (float rest : new float[] {numbers.dashRestSeconds(), numbers.dodgeRestSeconds()}) {
                assertTrue(rest >= 4.0F && rest <= 5.0F, "the author's base for every rest is 4 to 5 seconds: " + style.id());
                assertTrue(rest <= braced.dodgeRestSeconds(), "the rock rests longest: " + style.id());
            }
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

    /** The author: "not within a second but within a quarter of a second", from when he hears the blow. */
    @Test
    void aBlockIsAnsweredWithinTheTimeOfTheConfig() {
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

    /**
     * The server hears of a press a little later, of the special on the held attack key 0.15 s later. In a crowd the next blow is blocked by then,
     * and the press still answers the one before.
     */
    @Test
    void theNextBlowDoesNotTakeAPressAway() {
        DefenseState state = new DefenseState();
        state.open(100, 6, Opening.BLOCK);
        state.open(103, 6, Opening.BLOCK);
        state.open(103, 6, Opening.BLOCK);
        state.pressed(102);
        assertEquals(Optional.of(Opening.BLOCK), state.answeredByThePress(), "pressed between two blows");
        state.pressed(108);
        assertEquals(Optional.of(Opening.BLOCK), state.answeredByThePress());
        state.pressed(99);
        assertEquals(Optional.empty(), state.answeredByThePress(), "before the first one");
        state.pressed(102);
        state.zoneBegins(105, 60);
        state.open(106, 6, Opening.BLOCK);
        assertEquals(Optional.empty(), state.answeredByThePress(), "it has its answer already");

        state = new DefenseState();
        state.open(200, 20, Opening.PARRY);
        state.open(203, 6, Opening.BLOCK);
        state.pressed(202);
        assertEquals(Optional.of(Opening.PARRY), state.answeredByThePress(), "it was meant for the parry");
        state.pressed(204);
        assertEquals(Optional.of(Opening.BLOCK), state.answeredByThePress());
        state.open(300, 6, Opening.BLOCK);
        state.pressed(290);
        assertEquals(Optional.empty(), state.answeredByThePress(), "in the time of neither");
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

    /** No sign on his screen may outlast the key: a press in the last tick in which it stands there still counts, whatever the way there and back takes. */
    @Test
    void theSignOfTheZoneIsGoneBeforeTheKeyIs() {
        for (int ping = 0; ping <= 1000; ping += 25) {
            DefenseState server = new DefenseState();
            server.openAfterABlock(100, 0.4F, ping);
            int shown = server.zoneTicksLeft(100);
            assertEquals(DefenseState.ticksToShowIt(0.4F, ping), shown);
            if (shown > 0) {
                // His client hears of the blow, he presses in the last tick, and the server counts the key one tick after it came.
                server.pressed(100 + Math.round(ping / 50.0F) + shown - 1 + 1);
                assertEquals(Optional.of(Opening.BLOCK), server.answeredByThePress(), "ping " + ping);
            }
        }
        assertEquals(8, DefenseState.ticksToShowIt(0.4F, 0));
        assertEquals(8, DefenseState.ticksToShowIt(0.4F, 200));
        assertEquals(6, DefenseState.ticksToShowIt(0.4F, 300));
        assertEquals(0, DefenseState.ticksToShowIt(0.4F, 900));
    }

    @Test
    void theZoneIsShownAfterABlockAndNotWhileItRests() {
        DefenseState state = new DefenseState();
        assertEquals(0, state.zoneTicksLeft(100));
        state.open(100, 20, Opening.PARRY);
        assertEquals(0, state.zoneTicksLeft(100), "after a parry the key is the counter");
        state.openAfterABlock(110, 0.4F, 0);
        assertEquals(8, state.zoneTicksLeft(110));
        assertEquals(1, state.zoneTicksLeft(117));
        assertEquals(0, state.zoneTicksLeft(118));
        state.openAfterABlock(120, 0.4F, 0);
        state.punished();
        assertEquals(0, state.zoneTicksLeft(121), "one answer for one blow");
        state.openAfterABlock(130, 0.4F, 0);
        state.zoneBegins(131, 60);
        assertEquals(60, state.zoneRestLeft(131));
        state.openAfterABlock(140, 0.4F, 0);
        assertEquals(0, state.zoneTicksLeft(140), "it rests");
        state.openAfterABlock(188, 0.4F, 0);
        assertEquals(0, state.zoneTicksLeft(190));
        assertEquals(5, state.zoneTicksLeft(191), "it has rested while the blow can still be answered");
        assertTrue(state.zoneRestLeft(192) < 0);
        assertTrue(new DefenseState().zoneRestLeft(5) < -100, "it has never been used");
    }

    @Test
    void hisClientHearsWhatTheKeyIs() {
        DefenseState client = new DefenseState();
        client.hears(500, 0, 8, 0);
        assertEquals(8, client.zoneTicksLeft(500));
        assertEquals(0, client.counterTicksLeft(500));
        client.clicksInTheBlock();
        assertEquals(0, client.zoneTicksLeft(501), "his click is the Punish");
        client.hears(510, 20, 0, 40);
        assertEquals(20, client.counterTicksLeft(510));
        assertEquals(40, client.zoneRestLeft(510));
        client.clicksInTheBlock();
        assertEquals(20, client.counterTicksLeft(510), "the counter stays: the click waits for the Punish of the parry");
        client.hears(520, 0, 0, 0);
        assertEquals(0, client.counterTicksLeft(520));
        assertTrue(client.mayZone(520), "the server has ended the rest");
    }

    @Test
    void theSignCountsFromTheBlowAndTheRestFromTheZone() {
        ZoneReady atOnce = ZoneReady.of(8, 0.4F, -500, 3.0F, 0.0F);
        assertTrue(atOnce.isThere() && !atOnce.rests());
        assertEquals(0.0, atOnce.since(), 0.001);
        ZoneReady later = ZoneReady.of(5, 0.4F, -500, 3.0F, 0.5F);
        assertEquals(3.5, later.since(), 0.001);
        ZoneReady rests = ZoneReady.of(0, 0.4F, 40, 3.0F, 0.5F);
        assertTrue(rests.rests() && !rests.isThere());
        assertEquals(20.5, rests.restSince(), 0.001);
        assertEquals(39.5, rests.restLeft(), 0.001);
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

    /** The rest counts from the end of the move on, and what is left of the move stands with it. */
    @Test
    void aDodgeMayHaveToWait() {
        DefenseState state = new DefenseState();
        assertEquals(0, state.missing(0));
        assertEquals(1.0F, state.nextDodge(0).done(0, 0.0F));
        assertEquals(0.0F, state.nextDodge(0).secondsLeft(0, 0.0F));
        state.begins(100, 0);
        state.usesDodgeUp(108, 1.5F);
        assertEquals(1, state.missing(100));
        assertEquals(0.0F, state.nextDodge(104).done(104, 0.0F), "he is still dodging");
        assertEquals(1.7F, state.nextDodge(104).secondsLeft(104, 0.0F), 0.001F);
        assertEquals(0.5F, state.nextDodge(123).done(123, 0.0F), 0.001F);
        assertEquals(0.725F, state.nextDodge(123).secondsLeft(123, 0.5F), 0.001F);
        assertEquals(1, state.missing(137));
        assertEquals(0, state.missing(138));
        state.begins(200, 0);
        state.usesDodgeUp(208, 0.0F);
        assertEquals(0, state.missing(200), "a style without a rest");
        state.begins(300, 0);
        assertEquals(0, state.missing(300), "a dash uses none up");
    }

    @Test
    void theDashHasARestOfItsOwn() {
        DefenseState state = new DefenseState();
        assertTrue(state.mayDash(0), "never dashed");
        state.begins(100, 0);
        state.usesDashUp(110, 2.0F);
        assertFalse(state.mayDash(100));
        assertEquals(0.0F, state.dashRest().done(100, 0.0F));
        assertEquals(0.5125F, state.dashRest().done(130, 0.5F), 0.001F);
        assertFalse(state.mayDash(149));
        assertTrue(state.mayDash(150));
        assertEquals(0, state.missing(101), "it uses no dodge up");
        state.begins(120, 0);
        state.usesDodgeUp(128, 2.5F);
        assertEquals(0.5F, state.dashRest().done(130, 0.0F), 0.001F, "a dodge does not bring it back sooner or later");
        state.usesDashUp(210, 0.0F);
        assertTrue(state.mayDash(200), "a dash without a rest");
    }

    @Test
    void usedDodgesComeBackOneAfterTheOther() {
        DefenseState state = new DefenseState();
        state.begins(100, 0);
        state.usesDodgeUp(108, 2.5F);
        state.begins(110, 0);
        state.usesDodgeUp(118, 2.5F);
        assertEquals(2, state.missing(110));
        assertEquals(0.04F, state.nextDodge(110).done(110, 0.0F), 0.001F);
        assertEquals(2, state.missing(157));
        assertEquals(1, state.missing(158));
        assertEquals(0.0F, state.nextDodge(158).done(158, 0.0F), 0.001F, "only now the second one begins to rest");
        assertEquals(1, state.missing(207));
        assertEquals(0, state.missing(208));
    }

    @Test
    void theClientKnowsOfItsOwnDodge() {
        DefenseState state = new DefenseState();
        assertTrue(state.granted().isEmpty(), "nothing asked");
        state.asks(new DefenseState.Asked(DefenseMove.LEFT, false));
        assertEquals(0, state.missing(110), "asked is not granted");
        assertEquals(DefenseMove.LEFT, state.granted().orElseThrow().move());
        assertTrue(state.granted().isEmpty(), "one answer for one press");
    }

    @Test
    void aSecondDodgeMayFollowForAMoment() {
        DefenseState state = new DefenseState();
        assertFalse(state.maySecond(0));
        state.begins(100, 118);
        state.usesDodgeUp(111, 4.0F);
        assertTrue(state.maySecond(118) && !state.maySecond(119));
        assertFalse(state.inSecond());
        assertEquals(1, state.missing(119), "too late for the second one, and the first is not back");
        assertEquals(0, state.missing(191));

        state.begins(200, 218);
        state.usesDodgeUp(211, 4.0F);
        state.secondBegins();
        state.usesDodgeUp(224, 4.0F);
        assertTrue(state.inSecond());
        assertFalse(state.maySecond(210), "no third one");
        assertEquals(1, state.missing(303), "both come back with the second one, and not one after the other");
        assertEquals(0, state.missing(304));
        state.begins(310, 0);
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

    /** A Zone remembers whether it has cursed energy in it, until the next one begins: the Outburst asks that when it lands. */
    @Test
    void aZoneWithEnergyIsRememberedUntilTheNextZone() {
        DefenseState state = new DefenseState();
        assertFalse(state.zoneHasEnergy());
        state.zoneBegins(100, 200, true);
        assertTrue(state.zoneHasEnergy());
        assertFalse(state.mayZone(299), "it rests for its own time");
        assertTrue(state.mayZone(300));
        state.zoneBegins(300, 60);
        assertFalse(state.zoneHasEnergy(), "the next one is plain");
    }

    /** The Brawler dodges twice to the side, and only there. */
    @Test
    void theBrawlersSecondDodgeGoesAside() {
        for (DefenseMove move : DefenseMove.values()) {
            assertTrue(SideDodges.mayDodge(FightingStyle.STEP_IN, move, 0, 2, false), move + " as the first");
            assertEquals(move != DefenseMove.BACK, SideDodges.mayDodge(FightingStyle.STEP_IN, move, 1, 2, false), move + " as the second");
            assertTrue(SideDodges.mayDodge(FightingStyle.STEP_IN, move, 1, 2, true), move + " as the second, as before");
            assertEquals(move, SideDodges.wayOf(FightingStyle.STEP_IN, move, 0, false));
            assertEquals(move.withoutSlant(), SideDodges.wayOf(FightingStyle.STEP_IN, move, 1, false));
            assertEquals(move, SideDodges.wayOf(FightingStyle.STEP_IN, move, 1, true));
            assertEquals(move, SideDodges.wayOf(FightingStyle.FOLDING, move, 1, false));
        }
    }

    /** The dash has the price of the dash, and every way to dodge that of a dodge: the rock pays 3 for the one and 4 for the other. */
    @Test
    void theDashAndTheDodgesHaveTheirOwnPriceAndProtection() {
        DefenseNumbers rock = DefenseNumbers.defaultsOf(FightingStyle.BRACED);
        assertEquals(3.0F, rock.stamina(DefenseMove.DASH));
        assertEquals(0.0F, rock.protectedSeconds(DefenseMove.DASH), "nothing but the distance protects him");
        for (DefenseMove dodge : new DefenseMove[] {DefenseMove.LEFT, DefenseMove.RIGHT, DefenseMove.BACK, DefenseMove.SLANT_LEFT, DefenseMove.SLANT_RIGHT}) {
            assertEquals(4.0F, rock.stamina(dodge), dodge + " costs");
            assertEquals(0.41F, rock.protectedSeconds(dodge), dodge + " protects");
        }
    }

    /** Eight ways of 45 degrees, each up to the middle between two: what lies on the middle belongs to the wider one. */
    @Test
    void aWayHalfBetweenTwoIsTheWiderOne() {
        assertEquals(DefenseMove.DASH, DefenseMove.of(false, 22.4F));
        assertEquals(DefenseMove.SLANT_RIGHT, DefenseMove.of(false, 22.5F));
        assertEquals(DefenseMove.SLANT_LEFT, DefenseMove.of(false, -22.5F));
        assertEquals(DefenseMove.SLANT_RIGHT, DefenseMove.of(false, 67.4F));
        assertEquals(DefenseMove.RIGHT, DefenseMove.of(false, 67.5F));
        assertEquals(DefenseMove.LEFT, DefenseMove.of(false, -67.5F));
    }

    @Test
    void aPressInTheTickInWhichTheTimeIsOverIsTooLate() {
        DefenseState state = new DefenseState();
        state.open(100, 6, Opening.BLOCK);
        state.pressed(105);
        assertEquals(Optional.of(Opening.BLOCK), state.answeredByThePress());
        state.pressed(106);
        assertEquals(Optional.empty(), state.answeredByThePress());
        assertFalse(state.isOpen(106), "and the sign is gone in the same tick");
    }

    /** With the answers switched off in the config a blocked blow neither opens one nor takes the running one away. */
    @Test
    void aBlowThatOpensNothingLeavesTheAnswerBeforeItAlone() {
        DefenseState state = new DefenseState();
        state.open(100, 20, Opening.PARRY);
        state.open(105, 0, Opening.BLOCK);
        assertEquals(Optional.of(Opening.PARRY), state.opening(105));
        assertEquals(15, state.counterTicksLeft(105));
    }

    /** The server ends a rest early, after a perfect dodge or in the Zone, and his client has to stop to show it. */
    @Test
    void hisClientStopsTheRestWhenTheServerSaysSo() {
        DefenseState client = new DefenseState();
        client.hears(500, 0, 0, 40);
        assertFalse(client.mayZone(510));
        client.hears(510, 0, 8, 0);
        assertTrue(client.mayZone(510));
        assertEquals(8, client.zoneTicksLeft(510));
    }

    @Test
    void whatHasEndedToTheTickNeitherRestsNorStandsThere() {
        ZoneReady over = ZoneReady.of(0, 0.4F, 0, 3.0F, 0.0F);
        assertFalse(over.isThere());
        assertFalse(over.rests());
        ZoneReady betweenTicks = ZoneReady.of(0, 0.4F, 0, 3.0F, 0.5F);
        assertEquals(0.0, betweenTicks.left(), 0.001, "no time is left, and none is owed");
        assertEquals(8.0, betweenTicks.since(), 0.001);
    }

    /** The arm goes to the side the shot comes from; one from straight ahead is met by the other arm than the last. */
    @Test
    void aShotIsMetOnItsOwnSideAndTheNextOneFromAheadOnTheOther() {
        DefenseState state = new DefenseState();
        state.meetsAShot(0.51);
        assertTrue(state.isShotOnTheRight());
        state.meetsAShot(0.9);
        assertTrue(state.isShotOnTheRight(), "two from the right are both met on the right");
        state.meetsAShot(0.5);
        assertFalse(state.isShotOnTheRight());
        state.meetsAShot(0.0);
        assertTrue(state.isShotOnTheRight());
        state.meetsAShot(-0.51);
        assertFalse(state.isShotOnTheRight());
        state.meetsAShot(-0.9);
        assertFalse(state.isShotOnTheRight());
    }
}
