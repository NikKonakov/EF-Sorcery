package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How fast energy is spent: nothing at rest, more the more a blow costs, and soon nothing again. */
class BlowEffortTest {

    /** The highest the flame gets after a blow that takes the Focus from one number to another. */
    private static float highest(float from, float to) {
        EnergyMotion motion = new EnergyMotion();
        BlowEffort effort = new BlowEffort();
        assertEquals(0.0F, effort.update(motion.update(from, 1000L), from, 1.0F, 1000L));
        float highest = 0.0F;
        for (long millis = 1016L; millis < 1016L + BlowEffort.SINK_MILLIS; millis += 16L) {
            highest = Math.max(highest, effort.update(motion.update(to, millis), to, 1.0F, millis));
        }
        assertEquals(0.0F, effort.update(motion.update(to, 1016L + BlowEffort.SINK_MILLIS), to, 1.0F, 1016L + BlowEffort.SINK_MILLIS));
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
        assertTrue(effort.update(new EnergyMotion.Now(false, false, 0.0F, 1.0F), 0.0F, 1.0F, 1200L) > 0.9F);
        effort.forget();
        assertEquals(0.0F, effort.update(new EnergyMotion.Now(false, false, 0.0F, 1.0F), 0.0F, 1.0F, 1216L));
    }

    private static final EnergyMotion.Now STILL = new EnergyMotion.Now(false, false, 0.0F, 1.0F);

    /** The highest it gets while the energy itself falls by the same share in every tick of a second. */
    private static float highestWhileItFalls(float eachTick) {
        BlowEffort effort = new BlowEffort();
        float highest = 0.0F;
        for (int tick = 0; tick < 20; tick++) {
            highest = Math.max(highest, effort.update(STILL, 0.0F, 1.0F - tick * eachTick, 1000L + tick * 50L));
        }
        assertEquals(0.0F, effort.update(STILL, 0.0F, 0.5F, 60_000L), "nobody looked for a minute");
        return highest;
    }

    @Test
    void theFasterTheEnergyFallsTheHigherTheFire() {
        assertEquals(0.0F, highestWhileItFalls(0.0F));
        assertEquals(0.0F, highestWhileItFalls(-0.01F), "a refill burns nothing");
        assertTrue(highestWhileItFalls(0.002F) > 0.05F);
        assertTrue(highestWhileItFalls(0.01F) > highestWhileItFalls(0.002F) * 3.0F);
        assertEquals(1.0F, highestWhileItFalls(0.04F));
        // A piece at once burns too, and is soon over.
        BlowEffort effort = new BlowEffort();
        effort.update(STILL, 0.0F, 0.8F, 1000L);
        assertTrue(effort.update(STILL, 0.0F, 0.6F, 1016L) > 0.9F);
        for (long millis = 1032L; millis < 3000L; millis += 16L) {
            effort.update(STILL, 0.0F, 0.6F, millis);
        }
        assertTrue(effort.update(STILL, 0.0F, 0.6F, 3000L) < 0.02F);
    }
}
