package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.flash.FlashPhases;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FlashLookTest {

    /** Strongest at the touch, never growing again, and still there until the two are let go: for every length that can be set. */
    @Test
    void theBoltsWearDownAndNeverStopBeforeTheEnd() {
        for (double held : new double[] {0.0, 0.4, 1.4, 2.0}) {
            double lasts = FlashPhases.lasts(held);
            double before = FlashLook.strength(0.0, FlashPhases.ringsAt(held), lasts);
            assertEquals(1.0, before, 1.0E-9);
            for (double seconds = 0.01; seconds < lasts; seconds += 0.01) {
                double now = FlashLook.strength(seconds, FlashPhases.ringsAt(held), lasts);
                assertTrue(now <= before && now >= FlashLook.LEFT_AT_THE_END, "held for " + held + ", at " + seconds + ": " + now + " after " + before);
                assertTrue(FlashLook.count(FlashLook.THROUGH, now * FlashLook.share(9)) >= 1, "no bolt is left at " + seconds);
                before = now;
            }
            assertEquals(FlashLook.LEFT_AT_THE_RINGS, FlashLook.strength(FlashPhases.ringsAt(held), FlashPhases.ringsAt(held), lasts), 1.0E-9);
        }
    }

    @Test
    void theTornPictureJumpsBackInHardSteps() {
        assertEquals(1.0, FlashLook.torn(0.0), 1.0E-9);
        assertEquals(0.0, FlashLook.torn(-0.01), 1.0E-9, "before the touch nothing is torn");
        assertEquals(0.0, FlashLook.torn(FlashLook.TORN_FOR), 1.0E-9);
        long steps = IntStream.range(0, 250).mapToDouble(i -> FlashLook.torn(i * FlashLook.TORN_FOR / 250.0)).distinct().count();
        assertEquals(FlashLook.TORN_STEPS, steps);
    }

    /** Several in one Zone must not fill the picture. */
    @Test
    void eachThatComesSoonAfterIsSmaller() {
        FlashSeries series = new FlashSeries();
        double last = 2.0;
        for (int which = 0; which < 4; which++) {
            int before = series.another(7, 100.0 + 3.0 * which);
            assertEquals(which, before);
            assertTrue(FlashLook.share(before) < last, "the one after " + before + " others is not smaller");
            last = FlashLook.share(before);
        }
        assertEquals(last, FlashLook.share(50), 1.0E-9, "there is a smallest one");
        assertTrue(last >= 0.5, "even that one has to look like a Black Flash");
        assertEquals(0, series.another(7, 109.0 + FlashLook.SOON_AFTER), "a rest begins a new count");
        assertEquals(0, series.another(8, 110.0 + FlashLook.SOON_AFTER), "somebody else begins his own");
        assertEquals(0, series.another(8, 1.0), "another world, whose clock begins again");
    }

    /** The one who looks may stand where the bolts go. */
    @Test
    void noBoltFillsThePictureNearTheEyes() {
        assertEquals(0.3, FlashLook.seenWide(0.3, 8.0), 1.0E-9, "far away it has its own width");
        assertTrue(FlashLook.seenWide(0.3, 1.0) < 0.06);
        assertEquals(0.0, FlashLook.seenWide(0.3, -2.0), 1.0E-9, "behind the eyes");
        assertEquals(1.0, FlashLook.mayGo(4.0, 7.0, 4.0), 1.0E-9, "away from the eyes it goes all its way");
        assertEquals(1.0, FlashLook.mayGo(4.0, 3.5, 4.0), 1.0E-9);
        double share = FlashLook.mayGo(4.0, -1.0, 4.0);
        assertEquals(FlashLook.COMES_NO_NEARER * 4.0, 4.0 - share * 5.0, 1.0E-9, "toward the eyes it ends before them");
        assertEquals(0.0, FlashLook.mayGo(1.0, -1.0, 4.0), 1.0E-9, "it begins too near already");
    }
}
