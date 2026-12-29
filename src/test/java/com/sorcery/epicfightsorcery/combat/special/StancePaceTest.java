package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** How fast the clip of a Zone special runs before he sets out: its stance alone is stretched or shortened. */
class StancePaceTest {

    private static final float CLOSE = 0.0001F;
    private static final float TICK = 0.1F;
    /** Drawn from 0.2 s to 0.8 s. */
    private static final StancePace STANCE = new StancePace(0.2F, 0.8F, 1.0F);
    /** Twice as long as drawn, so the clip runs at half its speed in it. */
    private static final float STANDS = 1.2F;

    @Test
    void onlyTheStanceIsStretched() {
        assertEquals(1.0F, STANCE.speed(0.1F, TICK, STANDS), CLOSE, "before it");
        assertEquals(0.5F, STANCE.speed(0.4F, TICK, STANDS), CLOSE, "in it");
        assertEquals(1.0F, STANCE.speed(0.8F, TICK, STANDS), CLOSE, "after it");
    }

    @Test
    void aTickAtTheBorderLiesInBothSpeeds() {
        assertEquals(0.75F, STANCE.speed(0.15F, TICK, STANDS), CLOSE, "half of it before the stance begins");
        assertEquals(0.8F, STANCE.speed(0.78F, TICK, STANDS), CLOSE, "the last 0.04 s of the stance and 0.06 s after it");
    }
}
