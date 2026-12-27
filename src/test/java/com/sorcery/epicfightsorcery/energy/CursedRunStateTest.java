package com.sorcery.epicfightsorcery.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When a cursed sprint may begin, how long it lasts and what has to happen before the next. Each test name is one rule. */
class CursedRunStateTest {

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
    void itLastsForItsTimeAndNotLonger() {
        ticks(1, true);
        assertTrue(mayBegin());
        this.state.begin(40);
        ticks(39, true);
        assertTrue(this.state.hasTimeLeft());
        ticks(1, true);
        assertFalse(this.state.hasTimeLeft());
    }

    @Test
    void theNextOneWaitsForTheRest() {
        this.state.begin(40);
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
        this.state.begin(40);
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
}
