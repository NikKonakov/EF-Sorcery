package com.sorcery.epicfightsorcery.energy.focus;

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

    /** One and a half seconds, the default of {@code focus.battleModeWindupSeconds}. */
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
        assertEquals(0.0F, windup.progress(0), 0.0F, "there is no way to show");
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

    // =====================================================================
    // Once per fight
    // =====================================================================

    private static final boolean IN_A_FIGHT = true;
    private static final boolean NO_FIGHT = false;

    /** The check of the design: battle mode off and on five times in one fight, and the quarter comes once. */
    @Test
    void inOneFightTheChargeComesOnce() {
        StanceWindup stance = new StanceWindup();
        int given = 0;
        for (int time = 1; time <= 5; time++) {
            if (stance.mayGive(IN_A_FIGHT)) {
                stance.begin(20.0F);
                assertEquals(StanceWindup.Step.DONE, stance.tick(20.0F, 1));
                stance.given();
                given++;
            }
        }
        assertEquals(1, given);
        assertTrue(stance.wasGivenInThisFight());
    }

    @Test
    void outsideAFightItMayBeTakenAsOftenAsHeLikes() {
        StanceWindup stance = new StanceWindup();
        for (int time = 1; time <= 5; time++) {
            assertTrue(stance.mayGive(NO_FIGHT), "time " + time);
            stance.begin(20.0F);
            stance.tick(20.0F, 1);
            stance.given();
        }
    }

    @Test
    void theNextFightHasItsOwnCharge() {
        StanceWindup stance = new StanceWindup();
        assertTrue(stance.mayGive(IN_A_FIGHT));
        stance.given();
        assertFalse(stance.mayGive(IN_A_FIGHT));
        // The fight is over: the game says so once a second.
        stance.fightIs(NO_FIGHT);
        assertFalse(stance.wasGivenInThisFight());
        assertTrue(stance.mayGive(IN_A_FIGHT), "the first stance of the next fight");
    }

    /** A stance that was broken by a hit gave nothing, so the next one in the same fight still may. */
    @Test
    void aStanceThatGaveNothingDoesNotCount() {
        StanceWindup stance = new StanceWindup();
        assertTrue(stance.mayGive(IN_A_FIGHT));
        stance.begin(20.0F);
        assertEquals(StanceWindup.Step.CANCELLED, stance.tick(15.0F, 30));
        assertTrue(stance.mayGive(IN_A_FIGHT));
    }

    /** Every time, but without a gift it is only a moment. */
    @Test
    void aStanceThatIsOnlyShownHasHalfOfEverything() {
        StanceWindup stance = new StanceWindup();
        stance.begin(20.0F, false);
        assertFalse(stance.gives());
        assertEquals(0.5F, stance.share(), 0.0F);
        stance.begin(20.0F);
        assertTrue(stance.gives());
        assertEquals(1.0F, stance.share(), 0.0F);
    }

    /** Every style has its own way into the stance, and the time for it. */
    @Test
    void itLastsAtLeastAsLongAsItsClip() {
        StanceWindup stance = new StanceWindup();
        assertEquals(0, stance.entry());
        stance.begin(20.0F, false, 2, 41);
        assertEquals(2, stance.entry());
        assertEquals(41, stance.lasts(WINDUP));
        assertEquals(50, stance.lasts(100));
        assertEquals(0, stance.lasts(0), "a config of 0 means at once");
        stance.cancel();
        assertEquals(0, stance.entry());

        stance.begin(20.0F, true, 1, 0);
        assertEquals(WINDUP, stance.lasts(WINDUP));
    }

    /** A clap is heard once, at its moment, and not at all when a blow came before it. */
    @Test
    void aMomentOfTheClipComesOnceAndNotAfterABlow() {
        StanceWindup stance = new StanceWindup();
        stance.begin(20.0F, true, 1, WINDUP);
        int heard = 0;
        for (int tick = 0; tick < WINDUP; tick++) {
            stance.tick(20.0F, WINDUP);
            heard += stance.entryIsAt(9) ? 1 : 0;
        }
        assertEquals(1, heard);

        stance.begin(20.0F, true, 1, WINDUP);
        stance.tick(20.0F, WINDUP);
        stance.breakEntry();
        for (int tick = 1; tick < WINDUP; tick++) {
            assertEquals(StanceWindup.Step.WINDING.equals(stance.tick(20.0F, WINDUP)), stance.isActive());
            assertFalse(stance.entryIsAt(9));
        }
    }

    /** Taken just before the fight: the fight that begins right after it has had its charge. */
    @Test
    void aChargeGivenRightBeforeTheFightCountsForIt() {
        StanceWindup stance = new StanceWindup();
        assertTrue(stance.mayGive(NO_FIGHT));
        stance.given();
        assertFalse(stance.mayGive(IN_A_FIGHT));
    }
}
