package com.sorcery.epicfightsorcery.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Borrowed time: so many blows on the one who struck him. Every blow he takes meanwhile adds one. */
class DebtTest {

    @Test
    void nobodyOwesAnythingAtFirst() {
        assertFalse(Debt.NONE.runs());
        assertEquals(Debt.NONE, Debt.NONE.hit());
        assertEquals(Debt.NONE, Debt.NONE.struck(), "a blow on somebody who owes nothing starts no debt");
    }

    @Test
    void theLastBlowThatWasOwedPaysIt() {
        Debt debt = Debt.of(7, 3);
        assertTrue(debt.runs());
        assertEquals(7, debt.creditor());
        debt = debt.hit().hit();
        assertTrue(debt.runs(), "one blow is still owed");
        debt = debt.hit();
        assertFalse(debt.runs());
        assertEquals(debt, debt.hit(), "a blow more changes nothing");
    }

    @Test
    void everyBlowHeTakesAddsOneToWhatHeOwes() {
        Debt debt = Debt.of(7, 3).struck();
        assertEquals(4, debt.hitsLeft(), "owed three, took one, owes four");
        debt = debt.hit().struck().struck();
        assertEquals(5, debt.hitsLeft());
        assertEquals(7, debt.creditor(), "whoever strikes him, he still owes the first one");
    }

    @Test
    void aBlowAfterTheDebtIsPaidOpensItNoMore() {
        Debt paid = Debt.of(7, 1).hit();
        assertFalse(paid.struck().runs());
    }

    @Test
    void aDebtOfNothingIsADebtOfOneBlow() {
        assertEquals(1, Debt.of(7, 0).hitsLeft());
        assertEquals(1, Debt.of(7, -4).hitsLeft());
    }

    @Test
    void theCountNeverTurnsRound() {
        Debt most = new Debt(7, Integer.MAX_VALUE);
        assertEquals(most, most.struck());
    }
}
