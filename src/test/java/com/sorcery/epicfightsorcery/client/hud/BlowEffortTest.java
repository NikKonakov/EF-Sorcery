package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** The flame of the gates: small at rest, higher the more a blow costs, and soon small again. */
class BlowEffortTest {

    /** The highest the flame gets after a blow that takes the Focus from one number to another. */
    private static float highest(float from, float to) {
        EnergyMotion motion = new EnergyMotion();
        BlowEffort effort = new BlowEffort();
        assertEquals(0.0F, effort.update(motion.update(from, 1000L), from, 1000L));
        float highest = 0.0F;
        for (long millis = 1016L; millis < 1016L + BlowEffort.SINK_MILLIS; millis += 16L) {
            highest = Math.max(highest, effort.update(motion.update(to, millis), to, millis));
        }
        assertEquals(0.0F, effort.update(motion.update(to, 1016L + BlowEffort.SINK_MILLIS), to, 1016L + BlowEffort.SINK_MILLIS));
        return highest;
    }

    @Test
    void theMoreABlowTakesTheHigherTheFlame() {
        float before = 0.0F;
        for (float piece : new float[] {0.25F, 0.5F, 0.9F, 1.0F}) {
            float highest = highest(1.0F, 1.0F - piece);
            assertTrue(highest > before, "a piece of " + piece);
            before = highest;
        }
        assertEquals(1.0F, before, 0.001F);
    }

    @Test
    void theSlowLeakOfTheFocusAndItsGrowthCostNothing() {
        assertEquals(0.0F, highest(1.0F, 0.98F));
        assertEquals(0.0F, highest(0.2F, 0.6F));
    }

    @Test
    void aSmallBlowDoesNotPushAHighFlameDown() {
        BlowEffort effort = new BlowEffort();
        effort.spent(1.0F, 1000L);
        effort.spent(0.1F, 1100L);
        assertTrue(effort.update(new EnergyMotion.Now(false, false, 0.0F, 1.0F), 0.0F, 1200L) > 0.9F);
        effort.forget();
        assertEquals(0.0F, effort.update(new EnergyMotion.Now(false, false, 0.0F, 1.0F), 0.0F, 1216L));
    }

    @Test
    void theFlameStaysInItsRoomAndGrowsWithTheEffort() {
        for (int[] room : new int[][] {{EffortFlame.TALLEST, EffortFlame.WIDEST}, {9, 7}, {8, 9}}) {
            int before = 0;
            for (float effort : new float[] {0.0F, 0.5F, 1.0F}) {
                int most = 0;
                for (float seconds = 0.0F; seconds < 3.0F; seconds += 0.1F) {
                    EnergyStatus status = new EnergyStatus(57.0F, 100.0F, 30.0F, 0.5F, FocusBlows.NONE, new EnergyMotion.Now(false, false, 0.5F, 1.0F),
                        FocusPress.Now.NOTHING, (long) (seconds * 1000.0F), false, true, Growth.settled(0, 0), EnergyFlow.Now.still(0.57F), effort);
                    AtomicInteger pixels = new AtomicInteger();
                    EffortFlame.draw((x0, y0, x1, y1, color) -> {
                        assertTrue(x0 >= -room[1] && x1 <= room[1] + 1 && y0 >= -room[0] && y1 <= 0, x0 + ", " + y0);
                        pixels.addAndGet((x1 - x0) * (y1 - y0));
                    }, 0, 0, room[0], room[1], status);
                    most = Math.max(most, pixels.get());
                }
                assertTrue(most > before, "effort " + effort + " in a room of " + room[0]);
                before = most;
            }
        }
    }
}
