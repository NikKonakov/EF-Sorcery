package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** From how high he has come down: from the highest point of the flight, and from where water or a ladder let him go. */
class HeavyGroundStateTest {

    private final HeavyGroundState state = new HeavyGroundState();

    @Test
    void theHighestPointCounts() {
        assertEquals(0.0, this.state.landsFrom(64.0, true, false));
        assertEquals(0.0, this.state.landsFrom(65.0, false, false));
        assertEquals(0.0, this.state.landsFrom(67.0, false, false));
        assertEquals(0.0, this.state.landsFrom(66.0, false, false));
        assertEquals(3.0, this.state.landsFrom(64.0, true, false));
        assertEquals(0.0, this.state.landsFrom(64.0, true, false), "he lands once");
    }

    @Test
    void fromALadderItCountsAnew() {
        this.state.landsFrom(80.0, false, false);
        assertEquals(0.0, this.state.landsFrom(66.0, false, true));
        this.state.landsFrom(65.0, false, false);
        assertEquals(1.0, this.state.landsFrom(64.0, true, false));
    }

    @Test
    void onAHigherFloorHeHasNotFallen() {
        this.state.landsFrom(64.0, false, false);
        assertEquals(0.0, this.state.landsFrom(65.0, true, false));
    }
}
