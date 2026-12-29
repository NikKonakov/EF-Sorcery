package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.rules.HoldRules.Limits;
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
    void anAttackThatIsBrokenOffLetsHimGo() {
        enemy.contact(1000, NIK, 12, LIMITS);
        assertFalse(enemy.isHeldForAnAttackOf(NIK, 1005), "the pause after a hit is no attack on its way");
        assertEquals(40, enemy.prolongBySpecial(1008, NIK, 40, LIMITS));
        assertTrue(enemy.isHeldForAnAttackOf(NIK, 1010));
        assertFalse(enemy.isHeldForAnAttackOf(OTHER, 1010));
        enemy.letGo(1010, 6, LIMITS);
        assertFalse(enemy.isHeldForAnAttackOf(NIK, 1010));
        assertTrue(enemy.isHeld(1015));
        assertFalse(enemy.isHeld(1016));
        assertFalse(enemy.mayBeHeld(1016), "then it is his turn");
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
    void afterTheLimitNoOtherStunReachesIntoHisTurn() {
        assertEquals(Integer.MAX_VALUE, enemy.mostTicks(1000, LIMITS));
        enemy.contact(1000, NIK, 80, LIMITS);
        assertEquals(20, enemy.mostTicks(1060, LIMITS), "only what is left of the hold");
        assertEquals(0, enemy.mostTicks(1080, LIMITS));
        enemy.lastHit(1090, NIK, 0, LIMITS);
        assertEquals(0, enemy.mostTicks(1103, LIMITS));
        assertEquals(Integer.MAX_VALUE, enemy.mostTicks(1104, LIMITS), "a last hit that did not stun him begins no new turn");
    }

    /** One or two players, a second impact with every hit, from punches without a break to a whole pause after each. */
    @Test
    void impactsWithEveryHitDoNotTakeHisTurn() {
        for (int between : new int[] {5, 8, 12, 16}) {
            for (int players = 1; players <= 2; players++) {
                assertTrue(longestWithoutAChance(between, players) <= LIMITS.inARow() + 40,
                    players + " with " + between + " ticks between the hits: no chance for " + longestWithoutAChance(between, players));
            }
        }
    }

    /** Plays 200 seconds as {@code HoldStun} and {@code Stuns} do. Returns the most ticks in which he was never free for a whole turn. */
    private static int longestWithoutAChance(int between, int players) {
        HoldRules enemy = new HoldRules();
        long stunned = 0;
        long lastTurn = 0;
        int free = 0;
        int longest = 0;
        for (long now = 0; now < 4000; now++) {
            for (int player = 0; player < players; player++) {
                long since = now - player * 3;
                UUID who = player == 0 ? NIK : OTHER;
                if (since >= 0 && since % between == 0) {
                    int held = enemy.contact(now, who, 16, LIMITS);
                    boolean last = since / between % 4 == 3;
                    int stun = last ? Math.min(16, enemy.mostTicks(now, LIMITS)) : held;
                    stunned = stun(enemy, now, stun, stunned);
                    if (last) {
                        enemy.lastHit(now, who, (int) Math.max(0, stunned - now), LIMITS);
                    }
                }
                // The impact comes a second after its hit.
                if (since >= 20 && (since - 20) % between == 0) {
                    stunned = stun(enemy, now, Math.min(16, enemy.mostTicks(now, LIMITS)), stunned);
                }
            }
            free = now < stunned ? 0 : free + 1;
            lastTurn = free >= LIMITS.turn() ? now : lastTurn;
            longest = (int) Math.max(longest, now - lastTurn);
        }
        return longest;
    }

    private static long stun(HoldRules enemy, long now, int ticks, long before) {
        if (ticks <= 0) {
            return before;
        }
        int longer = Math.max(ticks, enemy.ticksLeft(now));
        enemy.stunnedByOther(now, longer, LIMITS);
        return now + longer;
    }

    @Test
    void nobodyIsThrownAgainBeforeHeHasStoodForATurn() {
        assertTrue(enemy.mayBeThrown(1000, LIMITS));
        enemy.thrown(1000, 48);
        assertFalse(enemy.mayBeThrown(1052, LIMITS), "he has only just got up");
        assertTrue(enemy.mayBeThrown(1048 + LIMITS.turn(), LIMITS));
        enemy.thrown(2000, 48);
        enemy.acted(2055);
        assertTrue(enemy.mayBeThrown(2056, LIMITS), "he has had his blow");
    }

    @Test
    void aThrowThatIsTakenBackCountsForNothing() {
        fall(1000);
        enemy.seriesOver(1000, 48, LIMITS);
        enemy.throwTakenBack(1005, LIMITS);
        assertEquals(0, enemy.ticksLeft(1005), "the length of the fall does not hold him");
        assertTrue(enemy.mayBeThrown(1006 + LIMITS.turn(), LIMITS));
        enemy.stunnedByOther(1005, 16, LIMITS);
        assertEquals(16, enemy.ticksLeft(1005), "the stagger that takes its place does");
    }

    @Test
    void aPunchInBetweenIsNoStanding() {
        fall(1000);
        // Up at 1048, a punch at 1055 holds him for 16 ticks.
        enemy.contact(1055, NIK, 16, LIMITS);
        enemy.stunnedByOther(1055, 16, LIMITS);
        assertFalse(enemy.mayBeThrown(1048 + LIMITS.turn(), LIMITS), "he has not stood free since he got up");
        assertTrue(enemy.mayBeThrown(1071 + LIMITS.turn(), LIMITS));
    }

    @Test
    void whoHasStoodOnceIsThrownOutOfASeries() {
        fall(1000);
        long later = 1048 + LIMITS.turn();
        enemy.contact(later, NIK, 16, LIMITS);
        enemy.stunnedByOther(later, 16, LIMITS);
        assertTrue(enemy.mayBeThrown(later + 10, LIMITS), "the old throw still counts after he has had his chance");
    }

    /** Sprint hit, three punches, sprint hit, for a minute: he always gets a moment long enough for a blow (11 ticks). */
    @Test
    void sprintHitsWithPunchesBetweenDoNotKeepHimFromStriking() {
        long stunned = 0;
        int free = 0;
        int longest = 0;
        long lastChance = 0;
        for (long now = 0; now < 1200; now++) {
            long moment = now % 80;
            boolean lies = now < stunned && !enemy.mayBeThrown(now, LIMITS) && stunned - now > 16;
            if (moment == 0 && enemy.mayBeThrown(now, LIMITS)) {
                fall(now);
                stunned = now + 49;
            } else if ((moment == 0 || moment == 33 || moment == 44 || moment == 56) && !lies) {
                int held = enemy.contact(now, NIK, 16, LIMITS);
                if (held > 0) {
                    stunned = stun(enemy, now, held, stunned);
                }
            }
            free = now < stunned ? 0 : free + 1;
            lastChance = free >= 11 ? now : lastChance;
            longest = (int) Math.max(longest, now - lastChance);
        }
        assertTrue(longest <= 140, "for " + longest + " ticks he had no chance to strike");
    }

    private void fall(long now) {
        enemy.stunnedByOther(now, 48, LIMITS);
        enemy.thrown(now, 48);
    }

    /** The touch of the slide and its kick are one blow: neither the limit nor his turn comes between them, and the turn waits. */
    @Test
    void nothingComesBetweenTheTwoHalvesOfABlow() {
        assertEquals(10, enemy.halfABlow(1000, NIK, 10, LIMITS), "a fresh enemy");
        assertEquals(10, enemy.ticksLeft(1000));
        assertTrue(enemy.mayBeHeld(1010), "the kick after it had its whole time, so no turn has begun");
        enemy.contact(2000, NIK, LIMITS.inARow(), LIMITS);
        long hisTurn = 2000 + LIMITS.inARow();
        assertFalse(enemy.mayBeHeld(hisTurn));
        assertEquals(10, enemy.halfABlow(hisTurn, NIK, 10, LIMITS), "in his turn");
        assertTrue(enemy.isHeld(hisTurn + 9));
        assertTrue(enemy.mostTicks(hisTurn, LIMITS) >= 10, "the stun of the touch is cut off");
        assertFalse(enemy.mayBeHeld(hisTurn + 10 + LIMITS.turn() - 1), "the turn after the kick is not whole");
        assertTrue(enemy.mayBeHeld(hisTurn + 10 + LIMITS.turn()));
    }

    /** To wait may not be worth more than to attack: a defence holds for the series and the counter, not for a heavy blow. */
    @Test
    void aHoldByDefenceIsKnownAsOneUntilAHitOfTheSeriesLands() {
        assertEquals(16, enemy.byDefence(1000, NIK, 16, LIMITS), "a parry");
        assertTrue(enemy.isByDefence());
        assertEquals(6, enemy.byDefence(1006, NIK, 6, LIMITS), "the Punish of the parry");
        assertEquals(6, enemy.ticksLeft(1006), "the Punish does not end the longer stagger");
        assertEquals(9, enemy.prolong(1008, NIK, 9, LIMITS), "the first hit of the series");
        assertTrue(enemy.isByDefence(), "a hit that has only begun is no contact");
        enemy.contact(1017, NIK, 16, LIMITS);
        assertFalse(enemy.isByDefence(), "that hit has landed");
        assertEquals(40, enemy.prolongBySpecial(1020, NIK, 40, LIMITS), "a special out of the series");
    }

    @Test
    void zeroSecondsSwitchAHoldOff() {
        assertEquals(0, enemy.contact(1000, NIK, 0, LIMITS));
        assertTrue(enemy.mayBeHeld(1000));
    }

    /** A special that never lands stuns nobody. His turn is there all the same, as soon as the hold for it is over. */
    @Test
    void aSpecialThatMissesTakesNothingOfHisTurn() {
        enemy.lastHit(1000, NIK, 16, LIMITS);
        assertEquals(20, enemy.prolongBySpecial(1012, NIK, 20, LIMITS));
        assertTrue(enemy.isHeld(1031));
        assertFalse(enemy.isHeld(1032));
        assertFalse(enemy.mayBeHeld(1032 + 23));
        assertTrue(enemy.mayBeHeld(1032 + 24));
    }

    /** An attack that lands while he is held anyway needs no hold of its own: nothing gets longer, and nothing shorter. */
    @Test
    void anAttackThatLandsWithinTheHoldChangesNothing() {
        for (int ticks : new int[] {8, 5}) {
            HoldRules bySpecial = new HoldRules();
            bySpecial.lastHit(1000, NIK, 12, LIMITS);
            assertEquals(0, bySpecial.prolongBySpecial(1004, NIK, ticks, LIMITS));
            HoldRules byPunch = new HoldRules();
            byPunch.contact(1000, NIK, 12, LIMITS);
            assertEquals(0, byPunch.prolong(1004, NIK, ticks, LIMITS));
            for (HoldRules held : new HoldRules[] {bySpecial, byPunch}) {
                assertEquals(8, held.ticksLeft(1004));
                assertFalse(held.isHeldForAnAttackOf(NIK, 1004));
            }
        }
    }

    /** Held for exactly as long as the limit allows. Blows that try to go on in his turn hold him no more and do not make it begin anew. */
    @Test
    void theTurnAtExactlyTheLimitIsHis() {
        enemy.contact(1000, NIK, LIMITS.inARow(), LIMITS);
        assertEquals(0, enemy.goesOn(1079, NIK, 12, LIMITS));
        assertEquals(0, enemy.goesOn(1090, NIK, 12, LIMITS));
        assertEquals(0, enemy.byDefence(1090, NIK, 12, LIMITS));
        assertFalse(enemy.isByDefence(), "a block that no longer holds him");
        assertEquals(12, enemy.goesOn(1080 + 24, NIK, 12, LIMITS));
    }

    @Test
    void aBlowThatHoldsNobodyDoesNotTakeHisTurnBack() {
        enemy.seriesOver(1000, 20, LIMITS);
        assertEquals(0, enemy.goesOn(1010, NIK, 0, LIMITS));
        assertFalse(enemy.mayBeHeld(1043));
        assertTrue(enemy.mayBeHeld(1044));
    }

    /** The first tick after his turn is no longer his: a stun in it does not give him a second one. */
    @Test
    void aStunInTheTickAfterHisTurnGivesHimNoSecondOne() {
        enemy.seriesOver(1000, 20, LIMITS);
        enemy.stunnedByOther(1044, 16, LIMITS);
        assertTrue(enemy.mayBeHeld(1044));
    }

    /** He got up and stood for a whole turn: a stun after that does not make him one who lies on the floor. */
    @Test
    void aStunAfterHeHasStoodDoesNotProtectHimFromTheNextThrow() {
        enemy.thrown(1000, 20);
        enemy.stunnedByOther(1020 + 24, 10, LIMITS);
        assertTrue(enemy.mayBeThrown(1045, LIMITS));
    }
}
