package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.energy.skills.StrideState.Under;
import org.junit.jupiter.api.Test;

/** When a fluid is a floor for him: it begins with a sprint, water holds him as long as he asks and pays, lava for one hop. */
class StrideStateTest {

    private static final int LAVA_TICKS = 10;

    private final StrideState stride = new StrideState();

    private void tick(boolean may, boolean runs, Under under) {
        this.stride.tick(may, runs, under, LAVA_TICKS);
    }

    @Test
    void itBeginsWithASprintAndGoesOnWhileHeStandsOnTheWater() {
        tick(true, false, Under.GROUND);
        assertFalse(this.stride.holdsOnWater(), "he walked in");
        tick(true, true, Under.GROUND);
        assertTrue(this.stride.holdsOnWater());
        tick(true, false, Under.WATER);
        tick(true, false, Under.AIR);
        assertTrue(this.stride.holdsOnWater(), "he stands and strikes, or hops");
        tick(true, false, Under.GROUND);
        assertFalse(this.stride.holdsOnWater(), "on the shore it begins anew");
    }

    @Test
    void withoutTheKeyOrTheEnergyHeSinks() {
        tick(true, true, Under.WATER);
        tick(false, true, Under.WATER);
        assertFalse(this.stride.holdsOnWater());
        assertFalse(this.stride.holdsOnLava());
    }

    @Test
    void lavaHoldsHimForItsTimeOnly() {
        tick(true, true, Under.GROUND);
        for (int tick = 1; tick < LAVA_TICKS; tick++) {
            tick(true, true, Under.LAVA);
            assertTrue(this.stride.holdsOnLava(), "tick " + tick);
        }
        tick(true, true, Under.LAVA);
        assertFalse(this.stride.holdsOnLava());
    }

    @Test
    void aHopDoesNotGiveLavaItsTimeAgain() {
        tick(true, true, Under.GROUND);
        tick(true, true, Under.LAVA);
        tick(true, true, Under.AIR);
        assertFalse(this.stride.holdsOnLava());
        assertTrue(this.stride.holdsOnWater(), "water beside it holds him");
        tick(true, true, Under.WATER);
        assertTrue(this.stride.holdsOnLava());
    }
}
