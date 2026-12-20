package com.sorcery.epicfightsorcery.ce;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The stand-still wind-up of the stance a Sorcerer takes on entering battle mode (added after
 * the author's play-test of milestone M2), one rule per test. Positions and health are plain
 * numbers and time moves only when the test calls {@code tick}, so no game is needed.
 */
class StanceWindupTest {

    /** One and a half seconds, the default of {@code buffer.battleModeWindupSeconds}. */
    private static final int WINDUP = 30;
    /** How far the player may drift and still count as standing still, in blocks. */
    private static final double DRIFT = 0.5;

    private final StanceWindup windup = new StanceWindup();

    private StanceWindup.Step tickAt(double x, double z, float health) {
        return windup.tick(x, z, health, WINDUP, DRIFT);
    }

    @Test
    void nothingHappensUntilTheStanceIsTaken() {
        assertFalse(windup.isActive());
        assertEquals(StanceWindup.Step.IDLE, tickAt(0.0, 0.0, 20.0F));
    }

    @Test
    void standingStillForTheWholeTimeCompletesTheStanceOnce() {
        windup.begin(10.0, -4.0, 20.0F);
        assertTrue(windup.isActive());
        for (int tick = 1; tick < WINDUP; tick++) {
            assertEquals(StanceWindup.Step.WINDING, tickAt(10.0, -4.0, 20.0F), "tick " + tick);
        }
        assertEquals(StanceWindup.Step.DONE, tickAt(10.0, -4.0, 20.0F));
        // It is over: the next tick gives nothing more until the stance is taken again.
        assertFalse(windup.isActive());
        assertEquals(StanceWindup.Step.IDLE, tickAt(10.0, -4.0, 20.0F));
    }

    @Test
    void walkingAwayCancelsTheStance() {
        windup.begin(0.0, 0.0, 20.0F);
        assertEquals(StanceWindup.Step.WINDING, tickAt(0.0, 0.0, 20.0F));
        assertEquals(StanceWindup.Step.CANCELLED, tickAt(0.6, 0.0, 20.0F));
        assertFalse(windup.isActive());
        // Standing still afterwards does not bring it back.
        assertEquals(StanceWindup.Step.IDLE, tickAt(0.6, 0.0, 20.0F));
    }

    @Test
    void aSmallShiftOnTheSpotStillCountsAsStandingStill() {
        windup.begin(0.0, 0.0, 20.0F);
        assertEquals(StanceWindup.Step.WINDING, tickAt(0.3, -0.3, 20.0F));
        // Diagonal movement counts by its real length: 0.4 and 0.4 are 0.57 away.
        assertEquals(StanceWindup.Step.CANCELLED, tickAt(0.4, 0.4, 20.0F));
    }

    @Test
    void beingHitCancelsTheStance() {
        windup.begin(0.0, 0.0, 20.0F);
        assertEquals(StanceWindup.Step.WINDING, tickAt(0.0, 0.0, 20.0F));
        assertEquals(StanceWindup.Step.CANCELLED, tickAt(0.0, 0.0, 17.0F));
    }

    @Test
    void healingDoesNotCancelTheStance() {
        windup.begin(0.0, 0.0, 10.0F);
        assertEquals(StanceWindup.Step.WINDING, tickAt(0.0, 0.0, 11.0F));
        // A hit that only takes back what was healed since is still a hit.
        assertEquals(StanceWindup.Step.CANCELLED, tickAt(0.0, 0.0, 10.5F));
    }

    @Test
    void leavingTheStanceCancelsItAndTakingItAgainStartsFromZero() {
        windup.begin(0.0, 0.0, 20.0F);
        for (int tick = 0; tick < WINDUP - 1; tick++) {
            tickAt(0.0, 0.0, 20.0F);
        }
        windup.cancel();
        assertFalse(windup.isActive());
        assertEquals(StanceWindup.Step.IDLE, tickAt(0.0, 0.0, 20.0F));

        // Taken again somewhere else: the full time counts again, from the new spot.
        windup.begin(50.0, 50.0, 20.0F);
        for (int tick = 1; tick < WINDUP; tick++) {
            assertEquals(StanceWindup.Step.WINDING, tickAt(50.0, 50.0, 20.0F), "tick " + tick);
        }
        assertEquals(StanceWindup.Step.DONE, tickAt(50.0, 50.0, 20.0F));
    }

    @Test
    void aWindupOfNoTimeCompletesOnTheFirstTick() {
        windup.begin(0.0, 0.0, 20.0F);
        assertEquals(StanceWindup.Step.DONE, windup.tick(0.0, 0.0, 20.0F, 0, DRIFT));
    }

    @Test
    void progressRunsFromZeroToOne() {
        assertEquals(0.0F, windup.progress(WINDUP), 0.0F);
        windup.begin(0.0, 0.0, 20.0F);
        assertEquals(0.0F, windup.progress(WINDUP), 0.0F);
        for (int tick = 0; tick < 15; tick++) {
            tickAt(0.0, 0.0, 20.0F);
        }
        assertEquals(0.5F, windup.progress(WINDUP), 0.0001F);
    }
}
