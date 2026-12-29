package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The heart at low health: nothing while he is well, calm when it is low, fast and without colours near death. */
class LowHealthSignTest {

    private static final double TICK = 0.05;

    private static LowHealthSign after(float healthShare, double seconds) {
        LowHealthSign sign = new LowHealthSign();
        for (double passed = 0.0; passed < seconds; passed += TICK) {
            sign.update(healthShare, TICK);
        }
        return sign;
    }

    /** Beats in six seconds: how often the pulse rises over three quarters. */
    private static int strongBeats(float healthShare) {
        LowHealthSign sign = after(healthShare, 2.0);
        int beats = 0;
        double last = sign.pulse();
        for (int tick = 0; tick < 120; tick++) {
            sign.update(healthShare, TICK);
            beats += last < 0.75 && sign.pulse() >= 0.75 ? 1 : 0;
            last = sign.pulse();
        }
        return beats;
    }

    @Test
    void aHealthyOrDeadPlayerSeesNothing() {
        for (float share : new float[] {1.0F, 0.31F, 0.0F}) {
            LowHealthSign sign = after(share, 3.0);
            assertEquals(0.0, sign.edge(), "edge at " + share);
            assertEquals(0.0, sign.push(), "push at " + share);
            assertEquals(0.0, sign.lostColors(), "colours at " + share);
        }
    }

    @Test
    void lowHealthBeatsButKeepsTheColours() {
        LowHealthSign sign = after(LowHealthSign.LOW, 3.0);
        assertTrue(sign.edge() > 0.0, "no edge");
        assertEquals(0.0, sign.lostColors());
    }

    @Test
    void nearDeathTheHeartBeatsFasterAndTheColoursGo() {
        assertTrue(strongBeats(LowHealthSign.NEAR_DEATH) > strongBeats(LowHealthSign.LOW), "it does not beat faster");
        assertTrue(after(LowHealthSign.NEAR_DEATH, 3.0).lostColors() > 0.2, "the colours stayed");
    }

    @Test
    void itGoesAwayWhenHeIsHealed() {
        LowHealthSign sign = after(LowHealthSign.NEAR_DEATH, 3.0);
        for (int tick = 0; tick < 20; tick++) {
            sign.update(1.0F, TICK);
        }
        assertEquals(0.0, sign.edge());
        assertEquals(0.0, sign.lostColors());
    }
}
