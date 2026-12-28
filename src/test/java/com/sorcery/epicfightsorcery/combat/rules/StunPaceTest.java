package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The clip of whoever a wide blow has met: at its own speed, then its last picture, and over when the stun is. */
class StunPaceTest {

    private static final float CLIP = 0.55F;
    private static final float TICK = 0.05F;

    /** As Epic Fight does it: the clip is over in the first tick past its end. */
    private static int ticksOf(StunPace pace, float from) {
        float time = from;
        int ticks = 0;
        while (time <= CLIP && ticks < 1000) {
            time += pace.inOneTick(time, CLIP);
            ticks++;
        }
        return ticks;
    }

    @Test
    void itTakesTheTicksItWasAskedFor() {
        for (float from : new float[] {0.0F, 0.13F, 0.35F, 0.50F}) {
            for (int ticks = 3; ticks <= 60; ticks++) {
                float seconds = StunPace.secondsAfterTheBlend(ticks);
                assertEquals(ticks, StunPace.ticksOf(seconds));
                StunPace pace = StunPace.filling(CLIP - from, seconds);
                // The blend takes two more.
                assertEquals(ticks - 2, ticksOf(pace, from), "from " + from + " in " + ticks + " ticks");
                assertEquals(seconds, pace.secondsLeft(from, CLIP), 0.001F);
            }
        }
    }

    @Test
    void aLongStunPlaysTheClipAsDrawnAndStaysInItsEnd() {
        StunPace pace = StunPace.filling(CLIP, 1.5F);
        assertEquals(TICK, pace.inOneTick(0.0F, CLIP), 0.0001F);
        assertEquals(TICK, pace.inOneTick(0.40F, CLIP), 0.0001F);
        assertTrue(pace.inOneTick(0.51F, CLIP) < 0.004F, "he does not stay in the last picture");
    }

    @Test
    void aStretchedOneNeverStandsStill() {
        for (int ticks = 3; ticks <= 60; ticks++) {
            StunPace pace = StunPace.stretched(CLIP, StunPace.secondsAfterTheBlend(ticks));
            assertEquals(ticks - 2, ticksOf(pace, 0.0F), "in " + ticks + " ticks");
            assertEquals(pace.inOneTick(0.0F, CLIP), pace.inOneTick(CLIP - 0.01F, CLIP), 0.0001F);
        }
    }

    @Test
    void aShortStunPlaysAllOfItFaster() {
        StunPace pace = StunPace.filling(CLIP, 0.275F);
        assertEquals(2.0F * TICK, pace.inOneTick(0.1F, CLIP), 0.0001F);
        assertEquals(0.0F, pace.stays());
    }
}
