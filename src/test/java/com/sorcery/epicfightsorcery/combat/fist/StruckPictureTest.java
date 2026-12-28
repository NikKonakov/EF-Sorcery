package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When a limb has arrived. The clips themselves are asked in {@code gametest/HitStopGameTests}. */
class StruckPictureTest {

    private static final float ONE_PICTURE = 1.0F / 120.0F + 0.0005F;

    @Test
    void aStraightHasArrivedWhenTheArmIsNearlyStretched() {
        // Seven blocks a second until 0.21, and then the fist creeps on by a hundredth.
        float arrives = StruckPicture.arrives(0.170F, 0.260F, seconds -> Math.min(1.0, (seconds - 0.070) * 7.0) + seconds * 0.1);
        assertEquals(0.210F, arrives, ONE_PICTURE);
    }

    @Test
    void aSwingHasArrivedWhereItIsFurthestAheadAndNotWhereItEnds() {
        float arrives = StruckPicture.arrives(0.140F, 0.290F, seconds -> 0.9 * Math.cos((seconds - 0.200) * 20.0));
        assertTrue(arrives > 0.180F && arrives < 0.200F, "the swing arrives at " + arrives);
    }

    @Test
    void anArmThatIsOutAlreadyIsHeldAtOnce() {
        assertEquals(0.415F, StruckPicture.arrives(0.415F, 0.500F, seconds -> 0.9 - (seconds - 0.415)), 0.0F);
    }

    @Test
    void nobodyWaitsLongerThanATenthOfASecond() {
        // A heel that comes down all through a long window.
        assertEquals(0.333F + StruckPicture.LATEST, StruckPicture.arrives(0.333F, 0.533F, seconds -> seconds * 7.0), ONE_PICTURE);
        assertEquals(0.400F, StruckPicture.arrives(0.333F, 0.400F, seconds -> seconds * 7.0), ONE_PICTURE);
    }
}
