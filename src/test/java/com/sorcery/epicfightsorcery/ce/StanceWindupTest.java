package com.sorcery.epicfightsorcery.ce;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The stand-still wind-up of the stance a Sorcerer takes on entering battle mode (added after
 * the author's play-test of milestone M2), one rule per test. Health is a plain number and
 * time moves only when the test calls {@code tick}, so no game is needed.
 */
class StanceWindupTest {

    /** One and a half seconds, the default of {@code buffer.battleModeWindupSeconds}. */
    private static final int WINDUP = 30;
    private final StanceWindup windup = new StanceWindup();

    private StanceWindup.Step tickWith(float health) {
        return windup.tick(health, WINDUP);
    }

    @Test
    void nothingHappensUntilTheStanceIsTaken() {
        assertFalse(windup.isActive());
        assertEquals(StanceWindup.Step.IDLE, tickWith(20.0F));
    }

    @Test
    void holdingTheStanceForTheWholeTimeCompletesItOnce() {
        windup.begin(20.0F);
        assertTrue(windup.isActive());
        for (int tick = 1; tick < WINDUP; tick++) {
            assertEquals(StanceWindup.Step.WINDING, tickWith(20.0F), "tick " + tick);
        }
        assertEquals(StanceWindup.Step.DONE, tickWith(20.0F));
        // It is over: the next tick gives nothing more until the stance is taken again.
        assertFalse(windup.isActive());
        assertEquals(StanceWindup.Step.IDLE, tickWith(20.0F));
    }

    @Test
    void beingHitCancelsTheStance() {
        windup.begin(20.0F);
        assertEquals(StanceWindup.Step.WINDING, tickWith(20.0F));
        assertEquals(StanceWindup.Step.CANCELLED, tickWith(17.0F));
    }

    @Test
    void healingDoesNotCancelTheStance() {
        windup.begin(10.0F);
        assertEquals(StanceWindup.Step.WINDING, tickWith(11.0F));
        // A hit that only takes back what was healed since is still a hit.
        assertEquals(StanceWindup.Step.CANCELLED, tickWith(10.5F));
    }

    @Test
    void leavingTheStanceCancelsItAndTakingItAgainStartsFromZero() {
        windup.begin(20.0F);
        for (int tick = 0; tick < WINDUP - 1; tick++) {
            tickWith(20.0F);
        }
        windup.cancel();
        assertFalse(windup.isActive());
        assertEquals(StanceWindup.Step.IDLE, tickWith(20.0F));

        // Taken again: the full time counts again.
        windup.begin(20.0F);
        for (int tick = 1; tick < WINDUP; tick++) {
            assertEquals(StanceWindup.Step.WINDING, tickWith(20.0F), "tick " + tick);
        }
        assertEquals(StanceWindup.Step.DONE, tickWith(20.0F));
    }

    @Test
    void aWindupOfNoTimeCompletesOnTheFirstTick() {
        windup.begin(20.0F);
        assertEquals(StanceWindup.Step.DONE, windup.tick(20.0F, 0));
    }

    @Test
    void progressRunsFromZeroToOne() {
        assertEquals(0.0F, windup.progress(WINDUP), 0.0F);
        windup.begin(20.0F);
        assertEquals(0.0F, windup.progress(WINDUP), 0.0F);
        for (int tick = 0; tick < 15; tick++) {
            tickWith(20.0F);
        }
        assertEquals(0.5F, windup.progress(WINDUP), 0.0001F);
    }
}
