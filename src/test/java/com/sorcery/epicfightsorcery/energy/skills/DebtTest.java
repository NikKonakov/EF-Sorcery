package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Borrowed time: so many blows on the one who struck him. Every blow he takes meanwhile adds one. */
class DebtTest {

    private static final int SECOND = 20;

    @Test
    void nobodyOwesAnythingAtFirst() {
        assertFalse(Debt.NONE.runs());
        assertEquals(Debt.NONE, Debt.NONE.hit(0));
        assertEquals(Debt.NONE, Debt.NONE.struck(8, 100, SECOND), "a blow on somebody who owes nothing starts no debt");
    }

    @Test
    void theLastBlowThatWasOwedPaysIt() {
        Debt debt = Debt.of(7, 3, 100);
        assertTrue(debt.runs());
        assertEquals(7, debt.creditor());
        debt = debt.hit(7).hit(7);
        assertTrue(debt.runs(), "one blow is still owed");
        debt = debt.hit(7);
        assertFalse(debt.runs());
        assertEquals(debt, debt.hit(7), "a blow more changes nothing");
    }

    @Test
    void everyBlowHeTakesAddsOneToWhatHeOwes() {
        Debt debt = Debt.of(7, 3, 100).struck(8, 101, SECOND);
        assertEquals(4, debt.hitsLeft(), "owed three, took one, owes four");
        debt = debt.hit(7).struck(9, 102, SECOND).struck(7, 120, SECOND);
        assertEquals(5, debt.hitsLeft());
        assertEquals(7, debt.creditor(), "whoever strikes him, he still owes the first one");
    }

    /** A slime strikes in every tick, because a stopped blow gives no rest. */
    @Test
    void oneEnemyAddsOneBlowInHisPauseHoweverOftenHeStrikes() {
        Debt debt = Debt.of(7, 3, 100);
        for (int tick = 100; tick < 120; tick++) {
            debt = debt.struck(7, tick, SECOND);
        }
        assertEquals(3, debt.hitsLeft(), "the killing blow was his last one so far");
        for (int tick = 120; tick < 160; tick++) {
            debt = debt.struck(7, tick, SECOND);
        }
        assertEquals(5, debt.hitsLeft(), "one a second, counted from the last that added one");
    }

    @Test
    void everyEnemyHasAPauseOfHisOwn() {
        Debt debt = Debt.of(7, 3, 100).struck(8, 101, SECOND).struck(9, 101, SECOND).struck(8, 102, SECOND);
        assertEquals(5, debt.hitsLeft(), "a crowd still adds up");
    }

    @Test
    void withoutAPauseEveryBlowCounts() {
        assertEquals(5, Debt.of(7, 3, 100).struck(7, 100, 0).struck(7, 100, 0).hitsLeft());
    }

    @Test
    void aBlowAfterTheDebtIsPaidOpensItNoMore() {
        Debt paid = Debt.of(7, 1, 100).hit(7);
        assertFalse(paid.struck(8, 101, SECOND).runs());
    }

    @Test
    void aDebtOfNothingIsADebtOfOneBlow() {
        assertEquals(1, Debt.of(7, 0, 100).hitsLeft());
        assertEquals(1, Debt.of(7, -4, 100).hitsLeft());
    }

    @Test
    void theCountNeverTurnsRound() {
        Debt most = new Debt(7, Integer.MAX_VALUE, Map.of(), false);
        assertEquals(most, most.struck(8, 101, SECOND));
    }

    @Test
    void onlyBlowsOnTheCreditorPay() {
        Debt debt = Debt.of(7, 3, 100);
        assertEquals(debt, debt.hit(8));
    }

    @Test
    void whenAnyBloodPaysEveryEnemyCountsAndTheLastOneBearsTheSigns() {
        Debt debt = Debt.ofAnybody(Debt.NOBODY, 5, 100).hit(8).hit(9);
        assertEquals(3, debt.hitsLeft());
        assertEquals(9, debt.creditor());
        assertEquals(4, debt.struck(8, 101, SECOND).hitsLeft(), "blows he takes still add up");
        assertTrue(debt.struck(8, 101, SECOND).anybody());
        assertFalse(debt.hit(7).hit(7).hit(7).runs());
    }
}
