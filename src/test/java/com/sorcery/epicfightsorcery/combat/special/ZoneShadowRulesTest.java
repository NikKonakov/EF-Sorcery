package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The stance, the way and the images of the Trickster's special in the Zone. */
class ZoneShadowRulesTest {

    private static final float TICK = 0.05F;
    /** From the press until he is gone as drawn, about. */
    private static final float DRAWN = ZoneShadowRules.GONE;

    /** Blocks he has gone when he is there again. @param walks blocks the enemy goes away from him in a tick */
    private static double gone(double blocks, double walks) {
        double gone = 0.0;
        double left = blocks;
        for (int tick = 0; tick * TICK < ZoneShadowRules.IS_GONE_FOR - 0.001F; tick++) {
            double step = ZoneShadowRules.blocks(left, tick * TICK, (tick + 1) * TICK, ZoneShadowRules.IS_GONE_FOR, ZoneShadowRules.MOST_IN_A_TICK);
            gone += step;
            left += walks - step;
        }
        return gone;
    }

    @Test
    void onlyTheStanceGetsLongerOrShorter() {
        for (float windUp : new float[] {1.2F, 2.5F, 4.0F}) {
            float stands = ZoneShadowRules.STANCE.stands(windUp, DRAWN);
            float time = 0.0F;
            int ticks = 0;
            while (time < ZoneShadowRules.GONE - 0.001F) {
                float speed = ZoneShadowRules.STANCE.speed(time, TICK, stands);
                assertTrue(time > ZoneShadowRules.BRAKES_UNTIL || Math.abs(speed - 1.0F) < 0.001F, "the run-in is played as drawn");
                time += TICK * speed;
                ticks++;
            }
            assertEquals(windUp, ticks * TICK, TICK + 0.001F, "set to " + windUp);
        }
    }

    @Test
    void heIsThereInTimeHoweverFarItIs() {
        for (double blocks : new double[] {0.5, 6.0, 12.0}) {
            assertEquals(blocks, gone(blocks, 0.0), 0.001, blocks + " blocks");
        }
        assertEquals(0.0, gone(-1.0, 0.0), 0.0, "he stands nearer already");
    }

    @Test
    void whoeverWalksAwayIsReachedAndNoTickIsAJump() {
        // A player on the run goes less than a third of a block in a tick.
        assertEquals(6.0 + 9 * 0.28, gone(6.0, 0.28), 0.001);
        assertEquals(10 * ZoneShadowRules.MOST_IN_A_TICK, gone(40.0, 0.0), 0.001, "too far for one way");
    }

    @Test
    void heIsSeenThreeTimesOnTheWayAndNeitherAtItsBeginningNorAtItsEnd() {
        int times = 0;
        boolean was = false;
        for (int moment = 0; moment < 1000; moment++) {
            boolean is = ZoneShadowRules.isSeen(moment * ZoneShadowRules.IS_GONE_FOR / 1000.0F);
            times += is && !was ? 1 : 0;
            was = is;
        }
        assertEquals(3, times);
        assertFalse(ZoneShadowRules.isSeen(0.0F));
        assertFalse(ZoneShadowRules.isSeen(ZoneShadowRules.IS_GONE_FOR));
    }

    @Test
    void afterTheWayHeGoesNoFurther() {
        assertEquals(0.0, ZoneShadowRules.blocks(3.0, ZoneShadowRules.IS_GONE_FOR, ZoneShadowRules.IS_GONE_FOR + TICK, ZoneShadowRules.IS_GONE_FOR, 1.6), 0.0);
    }
}
