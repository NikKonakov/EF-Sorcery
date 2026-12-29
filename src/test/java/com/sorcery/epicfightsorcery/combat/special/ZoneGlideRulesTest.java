package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The stance and the turning of the Brawler's glide in the Zone. */
class ZoneGlideRulesTest {

    private static final float TICK = 0.05F;
    /** From the press to the burst as drawn: two ticks of blend, and the clip from 0.04 on. */
    private static final float DRAWN = 0.10F + ZoneGlideRules.BURSTS - 0.04F;

    /** Real seconds from the press to the burst with this setting. */
    private static float seconds(float windUp) {
        float stands = ZoneGlideRules.STANCE.stands(windUp, DRAWN);
        float time = 0.04F;
        int ticks = 2;
        while (time < ZoneGlideRules.BURSTS - 0.001F) {
            time += TICK * ZoneGlideRules.STANCE.speed(time, TICK, stands);
            ticks++;
        }
        return ticks * TICK;
    }

    @Test
    void theBurstComesWhenTheSettingSays() {
        for (float windUp : new float[] {0.9F, 1.2F, 1.6F, 2.0F, 3.0F}) {
            assertEquals(windUp, seconds(windUp), TICK + 0.001F, "set to " + windUp);
        }
    }

    @Test
    void onlyTheStanceIsPlayedSlowerOrFaster() {
        for (float windUp : new float[] {0.9F, 3.0F}) {
            float stands = ZoneGlideRules.STANCE.stands(windUp, DRAWN);
            assertEquals(1.0F, ZoneGlideRules.STANCE.speed(0.30F, TICK, stands), 0.001F, "the stamp");
            assertEquals(1.0F, ZoneGlideRules.STANCE.speed(ZoneGlideRules.STANDS_UNTIL, TICK, stands), 0.001F, "the push");
            assertTrue(windUp < DRAWN == ZoneGlideRules.STANCE.speed(1.0F, TICK, stands) > 1.0F, "the stance");
        }
    }

    @Test
    void howeverShortItIsSetTheStanceIsSeen() {
        assertEquals(StancePace.SHORTEST, ZoneGlideRules.STANCE.stands(0.0F, DRAWN), 0.001F);
    }

    @Test
    void heTurnsTheShortWayAndNoFasterThanTheLimit() {
        assertEquals(4.0F, ZoneGlideRules.turned(0.0F, 90.0F, 4.0F), 0.001F);
        assertEquals(-4.0F, ZoneGlideRules.turned(0.0F, 270.0F, 4.0F), 0.001F);
        assertEquals(182.0F, ZoneGlideRules.turned(179.0F, -178.0F, 4.0F), 0.001F);
        assertEquals(3.0F, ZoneGlideRules.turned(0.0F, 3.0F, 4.0F), 0.001F);
        assertEquals(10.0F, ZoneGlideRules.turned(10.0F, 90.0F, 0.0F), 0.001F);
    }

    @Test
    void onlyTheGlideItselfGoesFurther() {
        assertEquals(0.6F, ZoneGlideRules.WAY.stretched(0.6F, ZoneGlideRules.BURSTS, 20.0), 0.001F, "the way into the stance");
        assertEquals(20.0F, ZoneGlideRules.WAY.stretched(ZoneGlideRules.WAY.drawnBlocks(), ZoneGlideRules.ENDS, 20.0), 0.001F, "the glide");
        assertEquals(ZoneGlideRules.WAY.drawnBlocks(), ZoneGlideRules.WAY.stretched(ZoneGlideRules.WAY.drawnBlocks(), ZoneGlideRules.ENDS, ZoneGlideRules.WAY.drawnBlocks()), 0.001F, "as drawn");
    }
}
