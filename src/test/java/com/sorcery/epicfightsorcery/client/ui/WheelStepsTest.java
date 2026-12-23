package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** One notch of a wheel is one step, and so is one swipe on a touchpad. */
class WheelStepsTest {

    @Test
    void smallMovementsAreAddedUpToWholeSteps() {
        WheelSteps wheel = new WheelSteps();
        assertEquals(1, wheel.add("panel", 1.0));
        assertEquals(0, wheel.add("panel", 0.5));
        assertEquals(1, wheel.add("panel", 0.5));
        assertEquals(-2, wheel.add("panel", -2.25));
        assertEquals(-1, wheel.add("panel", -0.75));
    }

    @Test
    void aRestIsForgottenOnSomethingElse() {
        WheelSteps wheel = new WheelSteps();
        assertEquals(0, wheel.add("panel", 0.75));
        assertEquals(0, wheel.add("log", 0.5));
        wheel.forget();
        assertEquals(0, wheel.add("log", 0.75));
    }
}
