package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When a cursed sprint may begin, how far it goes and what has to happen before the next. Each test name is one rule. */
class CursedRunStateTest {

    private static final double CLOSE = 1.0E-6;

    private final CursedRunState state = new CursedRunState();

    private void ticks(int count, boolean keyOn) {
        for (int tick = 0; tick < count; tick++) {
            this.state.tick(keyOn);
        }
    }

    /** The key has to be on, and the wait is another test. */
    private boolean mayBegin() {
        return this.state.mayBegin(0);
    }

    @Test
    void itWaitsUntilTheKeyIsHeldForAWhile() {
        ticks(5, true);
        assertFalse(this.state.mayBegin(5), "a quarter of a second is for the dash");
        ticks(1, true);
        assertTrue(this.state.mayBegin(5));
        ticks(1, false);
        ticks(1, true);
        assertFalse(this.state.mayBegin(5), "each press counts by itself");
        assertTrue(this.state.mayBegin(0), "without a wait it comes at once");
    }

    @Test
    void aPressThatBroughtADashBringsNoRun() {
        ticks(2, true);
        this.state.pressIsSpent();
        ticks(100, true);
        assertFalse(mayBegin());
        ticks(1, false);
        ticks(1, true);
        assertTrue(mayBegin());
    }

    @Test
    void itGoesAsFarAsItMayHoweverLongThatTakes() {
        ticks(1, true);
        assertTrue(mayBegin());
        this.state.begin(16.0, 100.0, -50.0);
        for (int tick = 1; tick <= 200; tick++) {
            this.state.tick(true);
            this.state.goesTo(100.0 + tick * 0.05, -50.0);
        }
        assertEquals(6.0, this.state.blocksLeft(), CLOSE, "ten seconds through mud, and ten blocks of it are gone");
        this.state.goesTo(110.0, -44.1);
        assertEquals(0.1, this.state.blocksLeft(), CLOSE, "every direction over the floor counts");
        this.state.goesTo(111.0, -44.1);
        assertEquals(0.0, this.state.blocksLeft());
    }

    @Test
    void standingStillTakesNothingAndTheWayBackCountsToo() {
        this.state.begin(16.0, 0.0, 0.0);
        this.state.goesTo(0.0, 0.0);
        assertEquals(16.0, this.state.blocksLeft());
        this.state.goesTo(3.0, 0.0);
        this.state.goesTo(0.0, 0.0);
        assertEquals(10.0, this.state.blocksLeft(), CLOSE);
    }

    @Test
    void theNextRunHasItsWholeWayFromWhereItBegins() {
        this.state.begin(16.0, 0.0, 0.0);
        this.state.goesTo(10.0, 0.0);
        this.state.end(0);
        assertEquals(0.0, this.state.blocksLeft());
        this.state.begin(16.0, 500.0, 0.0);
        this.state.goesTo(501.0, 0.0);
        assertEquals(15.0, this.state.blocksLeft(), CLOSE);
    }

    @Test
    void aRestThatIsTakenAwayIsOver() {
        this.state.begin(16.0, 0.0, 0.0);
        this.state.end(160);
        this.state.hasRested();
        ticks(1, false);
        ticks(1, true);
        assertTrue(mayBegin());
    }

    @Test
    void theNextOneWaitsForTheRest() {
        this.state.begin(16.0, 0.0, 0.0);
        this.state.end(160);
        assertEquals(160, this.state.restLeft());
        ticks(1, false);
        ticks(158, true);
        assertFalse(mayBegin());
        ticks(1, true);
        assertTrue(mayBegin());
    }

    @Test
    void aKeyThatStaysDownBringsNoSecondRun() {
        this.state.begin(16.0, 0.0, 0.0);
        this.state.end(10);
        ticks(100, true);
        assertFalse(mayBegin(), "or the bar would run dry by itself");
        ticks(1, false);
        ticks(1, true);
        assertTrue(mayBegin());
    }

    @Test
    void rightAfterABlowNoneBegins() {
        this.state.blowTaken(20);
        ticks(10, true);
        this.state.blowTaken(20);
        ticks(19, true);
        assertFalse(mayBegin(), "the last blow counts");
        ticks(1, true);
        assertTrue(mayBegin(), "a key held since before the blow still brings the run");
    }

    /** What he does with the key pressed anew in the run is another skill. */
    @Test
    void theKeyPressedAnewIsAnotherPress() {
        this.state.tick(true);
        this.state.begin(16.0, 0.0, 0.0);
        ticks(3, true);
        assertTrue(this.state.isStillThatPress());
        this.state.tick(false);
        this.state.tick(true);
        assertFalse(this.state.isStillThatPress());
    }
}
