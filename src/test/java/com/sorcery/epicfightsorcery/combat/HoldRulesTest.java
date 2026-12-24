package com.sorcery.epicfightsorcery.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.HoldRules.Limits;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The rules of the hold, tick by tick. The clock starts at 1000. */
class HoldRulesTest {

    private static final UUID NIK = new UUID(0, 1);
    private static final UUID OTHER = new UUID(0, 2);
    /** Four seconds in a row, then a turn of 1.2 seconds. */
    private static final Limits LIMITS = new Limits(80, 24);

    private final HoldRules enemy = new HoldRules();

    @Test
    void aHoldEndsByItselfWhenNoAnswerComes() {
        assertEquals(12, enemy.contact(1000, NIK, 12, LIMITS));
        assertTrue(enemy.isHeld(1011));
        assertEquals(4, enemy.ticksLeft(1008));
        assertFalse(enemy.isHeld(1012));
    }

    @Test
    void anAttackHoldsHimUntilItLands() {
        enemy.contact(1000, NIK, 12, LIMITS);
        assertEquals(15, enemy.prolong(1008, NIK, 15, LIMITS));
        assertTrue(enemy.isHeld(1022));
        assertFalse(enemy.isHeld(1023));
    }

    @Test
    void anAttackThatLandsInTimeChangesNothing() {
        enemy.contact(1000, NIK, 12, LIMITS);
        assertEquals(0, enemy.prolong(1002, NIK, 6, LIMITS));
        assertFalse(enemy.isHeld(1012));
    }

    @Test
    void attacksThatDoNotLandDoNotFollowEachOther() {
        enemy.contact(1000, NIK, 12, LIMITS);
        assertTrue(enemy.prolong(1008, NIK, 15, LIMITS) > 0);
        assertEquals(0, enemy.prolong(1015, NIK, 15, LIMITS));
        assertFalse(enemy.isHeld(1023));
    }

    @Test
    void anAttackNeverBeginsAHold() {
        assertEquals(0, enemy.prolong(1000, NIK, 15, LIMITS));
        enemy.contact(1000, NIK, 12, LIMITS);
        assertEquals(0, enemy.prolong(1012, NIK, 15, LIMITS), "he was free again");
    }

    @Test
    void theAttackOfSomebodyElseDoesNotProlong() {
        enemy.contact(1000, NIK, 12, LIMITS);
        assertEquals(0, enemy.prolong(1005, OTHER, 15, LIMITS));
        assertEquals(15, enemy.prolong(1005, NIK, 15, LIMITS), "and does not take the player's own away");
    }

    @Test
    void theLongerHoldCountsAndNeverTheSum() {
        enemy.contact(1000, NIK, 30, LIMITS);
        assertEquals(12, enemy.contact(1010, NIK, 12, LIMITS));
        assertFalse(enemy.isHeld(1022));
    }

    /** Punches for ever, one every 5 ticks: he is never held longer than the limit, and then has a whole turn. */
    @Test
    void punchesWithoutEndLetHimActAgainAndAgain() {
        int held = 0;
        int free = 0;
        int longest = 0;
        int turns = 0;
        for (long now = 1000; now < 2000; now++) {
            if (now % 5 == 0) {
                enemy.contact(now, NIK, 12, LIMITS);
            }
            if (enemy.isHeld(now)) {
                if (free > 0) {
                    assertTrue(free >= LIMITS.turn(), "a turn of only " + free + " ticks");
                    turns++;
                }
                free = 0;
                longest = Math.max(longest, ++held);
            } else {
                held = 0;
                free++;
            }
        }
        assertEquals(LIMITS.inARow(), longest);
        assertTrue(turns >= 8, "he had only " + turns + " turns in 50 seconds");
    }

    /** The same with a pause after each hold that is too short for him to do anything. */
    @Test
    void shortPausesDoNotStartTheCountAgain() {
        int total = 0;
        long now = 1000;
        for (; enemy.mayBeHeld(now); now += 15) {
            total += enemy.contact(now, NIK, 12, LIMITS);
        }
        assertEquals(LIMITS.inARow(), total);
    }

    @Test
    void aLongPauseStartsTheCountAgain() {
        enemy.contact(1000, NIK, 70, LIMITS);
        assertEquals(70, enemy.contact(1070 + 24, NIK, 70, LIMITS));
    }

    @Test
    void afterTheLastHitOfASeriesItIsHisTurn() {
        enemy.contact(1000, NIK, 12, LIMITS);
        enemy.seriesOver(1010, 20, LIMITS);
        assertFalse(enemy.mayBeHeld(1010), "the stun of the last hit must not be cut short either");
        assertEquals(0, enemy.prolong(1015, NIK, 30, LIMITS));
        assertEquals(0, enemy.contact(1030, NIK, 12, LIMITS));
        assertEquals(0, enemy.contact(1053, NIK, 12, LIMITS));
        assertEquals(12, enemy.contact(1054, NIK, 12, LIMITS));
    }

    @Test
    void hisOwnBlowEndsHisTurnSoABlockHoldsHimAtOnce() {
        enemy.seriesOver(1000, 20, LIMITS);
        assertEquals(0, enemy.contact(1025, NIK, 12, LIMITS));
        enemy.acted(1030);
        assertEquals(12, enemy.contact(1030, NIK, 12, LIMITS));
    }

    @Test
    void hisTurnWaitsForAStunFromSomethingElse() {
        enemy.seriesOver(1000, 20, LIMITS);
        enemy.stunnedByOther(1030, 16, LIMITS);
        assertFalse(enemy.mayBeHeld(1046 + 23));
        assertTrue(enemy.mayBeHeld(1046 + 24));
    }

    @Test
    void aStunFromSomethingElseOutsideHisTurnIsNoBusinessOfTheHold() {
        enemy.stunnedByOther(1000, 16, LIMITS);
        assertEquals(12, enemy.contact(1005, NIK, 12, LIMITS));
    }

    /** Thrown down out of a series and hit again as he gets up: lying there was no chance to act. */
    @Test
    void lyingOnTheFloorDoesNotStartTheCountAgain() {
        assertEquals(60, enemy.contact(1000, NIK, 60, LIMITS));
        enemy.stunnedByOther(1060, 40, LIMITS);
        assertEquals(20, enemy.contact(1100, NIK, 60, LIMITS));
    }

    /** Leap after leap of a chase that the last hit of a series opened: each is begun late and holds him until it lands. */
    @Test
    void aSeriesThatGoesOnTakesHisTurnBackUntilItsLastBlow() {
        enemy.contact(1000, NIK, 12, LIMITS);
        enemy.seriesOver(1010, 16, LIMITS);
        assertEquals(16, enemy.goesOn(1010, NIK, 16, LIMITS));
        assertEquals(12, enemy.prolong(1024, NIK, 12, LIMITS));
        assertEquals(18, enemy.goesOn(1034, NIK, 18, LIMITS));
        assertEquals(10, enemy.prolong(1050, NIK, 10, LIMITS));
        assertTrue(enemy.isHeld(1059));
        enemy.seriesOver(1059, 5, LIMITS);
        assertEquals(0, enemy.contact(1070, NIK, 12, LIMITS), "after the last blow it is his turn");
        assertEquals(12, enemy.contact(1064 + 24, NIK, 12, LIMITS));
    }

    @Test
    void aSeriesThatCouldGoOnAndDoesNotLetsHimGo() {
        enemy.goesOn(1000, NIK, 18, LIMITS);
        assertFalse(enemy.isHeld(1018));
        assertEquals(0, enemy.prolong(1018, NIK, 12, LIMITS));
    }

    /** Somebody whose every blow "goes on", one every 5 ticks: the limit counts all of it, and his turn after it is whole. */
    @Test
    void nothingTakesTheTurnAfterTheLimitBack() {
        long now = 1000;
        while (enemy.goesOn(now, NIK, 12, LIMITS) > 0) {
            enemy.seriesOver(now, 12, LIMITS);
            now += 5;
        }
        // The last blow's own stun still runs out; it was given before the limit.
        long free = now + enemy.ticksLeft(now);
        assertTrue(free <= 1000 + LIMITS.inARow() + 12, "held until " + free);
        for (long tick = now; tick < free + LIMITS.turn(); tick++) {
            assertEquals(0, enemy.goesOn(tick, NIK, 12, LIMITS));
        }
        assertEquals(12, enemy.goesOn(free + LIMITS.turn(), NIK, 12, LIMITS), "then the count starts again");
    }

    /** Out of the pause after the last hit: a special holds him until it lands, a new punch does not, and his turn only waits. */
    @Test
    void aSpecialMayEndTheSeriesAfterItsLastHit() {
        enemy.contact(1000, NIK, 16, LIMITS);
        enemy.lastHit(1000, NIK, 16, LIMITS);
        assertEquals(0, enemy.prolong(1010, NIK, 20, LIMITS), "a new punch");
        assertEquals(0, enemy.prolongBySpecial(1010, OTHER, 20, LIMITS), "somebody else's special");
        assertEquals(20, enemy.prolongBySpecial(1012, NIK, 20, LIMITS));
        enemy.stunnedByOther(1012, 20, LIMITS);
        assertTrue(enemy.isHeld(1031));
        assertFalse(enemy.isHeld(1032));
        assertEquals(0, enemy.prolongBySpecial(1020, NIK, 40, LIMITS), "only once");
        assertEquals(0, enemy.contact(1032 + 23, NIK, 12, LIMITS), "it missed: his turn comes at once");
        assertEquals(12, enemy.contact(1032 + 24, NIK, 12, LIMITS));
    }

    @Test
    void noSpecialHoldsHimOnceHisTurnHasBegunOrTheLimitIsReached() {
        enemy.lastHit(1000, NIK, 16, LIMITS);
        assertEquals(0, enemy.prolongBySpecial(1016, NIK, 20, LIMITS));

        HoldRules other = new HoldRules();
        other.contact(1000, NIK, 70, LIMITS);
        other.lastHit(1060, NIK, 16, LIMITS);
        assertEquals(10, other.prolongBySpecial(1070, NIK, 30, LIMITS), "up to the limit");
    }

    @Test
    void zeroSecondsSwitchAHoldOff() {
        assertEquals(0, enemy.contact(1000, NIK, 0, LIMITS));
        assertTrue(enemy.mayBeHeld(1000));
    }
}
