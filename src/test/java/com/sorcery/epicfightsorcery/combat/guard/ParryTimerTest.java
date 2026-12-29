package com.sorcery.epicfightsorcery.combat.guard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.guard.ParryTimer.Verdict;
import org.junit.jupiter.api.Test;

/** The rules of the parry window: what counts as "the first moment of the block", and what tapping gets you. */
class ParryTimerTest {

    /** The config's defaults in ticks: 0.4 s and 0.8 s. */
    private static final int WINDOW = 8;
    private static final int REST = 16;

    private final ParryTimer timer = new ParryTimer();

    @Test
    void aHitInTheFirstMomentOfTheBlockIsParried() {
        assertTrue(timer.raised(100, REST, true));
        ParryTimer.Result result = timer.hit(103, WINDOW);
        assertTrue(result.parried());
        assertEquals(3, result.ticksHeld());
    }

    @Test
    void theWindowIsOpenOnItsFirstTickAndOverAfterItsLast() {
        timer.raised(100, REST, true);
        assertEquals(Verdict.PARRIED, timer.look(100, WINDOW).verdict());
        assertEquals(Verdict.PARRIED, timer.look(107, WINDOW).verdict());
        assertEquals(Verdict.RAISED_TOO_EARLY, timer.look(108, WINDOW).verdict());
    }

    @Test
    void aGuardRaisedTooEarlySaysByHowMuch() {
        timer.raised(100, REST, true);
        ParryTimer.Result result = timer.hit(114, WINDOW);
        assertEquals(new ParryTimer.Result(Verdict.RAISED_TOO_EARLY, 14, 6), result);
    }

    @Test
    void oneRaiseParriesOneHit() {
        timer.raised(100, REST, true);
        assertTrue(timer.hit(102, WINDOW).parried());
        assertEquals(Verdict.ALREADY_PARRIED, timer.hit(103, WINDOW).verdict());
    }

    @Test
    void aParryLetsTheNextRaiseParryAtOnce() {
        timer.raised(100, REST, true);
        timer.hit(102, WINDOW);
        assertEquals(0, timer.restLeft(103, REST));
        assertTrue(timer.raised(104, REST, true));
        assertTrue(timer.hit(105, WINDOW).parried());
    }

    @Test
    void raisingAgainTooSoonOpensNoWindow() {
        timer.raised(100, REST, true);
        assertFalse(timer.raised(110, REST, true));
        assertEquals(Verdict.TAPPED, timer.hit(111, WINDOW).verdict());
    }

    @Test
    void theWaitIsOverWhenItsTimeHasPassed() {
        timer.raised(100, REST, true);
        assertEquals(REST, timer.restLeft(100, REST), "in the tick of the press itself");
        assertEquals(1, timer.restLeft(115, REST));
        assertEquals(0, timer.restLeft(116, REST));
        assertTrue(timer.raised(116, REST, true));
        assertTrue(timer.hit(117, WINDOW).parried());
    }

    @Test
    void tappingWithoutABreakParriesOnlyTheFirstMoment() {
        // The button every 5 ticks for ten seconds. In Epic Fight's own rule about half of the hits would be parried.
        int parriedTicks = 0;
        for (long now = 100; now < 300; now++) {
            if ((now - 100) % 5 == 0) {
                timer.raised(now, REST, true);
            }
            if (timer.look(now, WINDOW).parried()) {
                parriedTicks++;
            }
        }
        assertEquals(5, parriedTicks, "only the first press has a window, until the second press");
    }

    @Test
    void aGuardThatComesUpByItselfHasNoWindow() {
        // The button stays down, a punch ends the block, and Epic Fight raises the guard again.
        timer.raised(100, REST, true);
        assertFalse(timer.raised(140, REST, false));
        assertEquals(Verdict.KEPT_HELD, timer.hit(141, WINDOW).verdict());
        // Also straight after a parry, where a new press would open one at once.
        timer.raised(200, REST, true);
        timer.hit(201, WINDOW);
        assertFalse(timer.raised(210, REST, false));
        assertEquals(Verdict.KEPT_HELD, timer.hit(211, WINDOW).verdict());
        assertTrue(timer.raised(212, REST, true), "the parry has ended the pause, also with such a block in between");
    }

    @Test
    void whatTheClientSaidCountsForOneRaise() {
        timer.announce(true);
        assertTrue(timer.raisedAsAnnounced(100, REST));
        // A second "yes" was on its way when the guard went up. The next request takes it back.
        timer.announce(true);
        timer.announce(false);
        assertFalse(timer.raisedAsAnnounced(140, REST));
        timer.announce(true);
        assertTrue(timer.raisedAsAnnounced(160, REST));
        assertFalse(timer.raisedAsAnnounced(200, REST), "nothing was said about this one");
    }

    @Test
    void aGuardThatComesUpByItselfDoesNotStartThePauseAgain() {
        timer.raised(100, REST, true);
        timer.raised(112, REST, false);
        assertEquals(1, timer.restLeft(115, REST));
        assertTrue(timer.raised(116, REST, true));
    }

    @Test
    void aLongBlockIsNoReasonToWait() {
        // Held for five seconds, let go, raised again for the next attack.
        timer.raised(100, REST, true);
        assertTrue(timer.raised(203, REST, true));
    }

    @Test
    void withoutARaiseOrWithTheParrySwitchedOffThereIsNoWindow() {
        assertEquals(Verdict.NO_WINDOW, timer.hit(100, WINDOW).verdict());
        timer.raised(100, REST, true);
        assertEquals(Verdict.NO_WINDOW, timer.hit(100, 0).verdict());
    }

    @Test
    void aRaiseFromAnotherClockNeverParries() {
        // Epic Fight's own check answers "parried" here: it only asks whether the difference is small.
        timer.raised(50_000, REST, true);
        assertEquals(Verdict.NO_WINDOW, timer.hit(20, WINDOW).verdict());
        assertEquals(0, timer.restLeft(20, REST));
        assertTrue(timer.raised(21, REST, true));
    }

    @Test
    void lookingUsesNothingUp() {
        timer.raised(100, REST, true);
        timer.look(101, WINDOW);
        assertTrue(timer.hit(102, WINDOW).parried());
    }
}
