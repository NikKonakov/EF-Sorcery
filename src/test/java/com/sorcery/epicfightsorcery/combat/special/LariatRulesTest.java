package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LariatRulesTest {

    private static final double CLOSE = 0.0001;
    private static final float TICK = 0.05F;

    /** Where he is as the foot of the clip comes down, tick by tick, begun at this height; the clip waits as {@code Lariat.WAITS} has it. */
    private static double endsAt(double from) {
        double above = from;
        double fallen = 0.0;
        float time = 0.0F;
        for (int tick = 0; time < LariatRules.LANDS && tick < 100; tick++) {
            float now = time + TICK;
            if (now > LariatRules.THROWS && time <= LariatRules.THROWS && above > LariatRules.FROM + 0.01) {
                now = LariatRules.THROWS;
            }
            double step = LariatRules.sinks(above, time, now, SpecialRules.fallsIn((float) fallen, 1.0F));
            assertTrue(above + step > (now < LariatRules.LANDS ? 0.0 : -CLOSE), "from " + from + " he is in the floor at " + now);
            fallen += Math.max(0.0, -step);
            above += step;
            time = now;
        }
        return above;
    }

    @Test
    void heIsDownWithTheFootFromEveryHeight() {
        for (double from = 0.3; from < 9.0; from += 0.05) {
            assertEquals(0.0, endsAt(from), CLOSE, "begun " + from + " blocks above the floor");
        }
    }

    /** His clip goes on with a step after the landing, and code has no say in his height then. */
    @Test
    void onceHeIsDownTheGameHoldsHimThere() {
        assertEquals(0.0, LariatRules.sinks(0.0, LariatRules.LANDS, 0.650F, 0.1));
        assertEquals(0.0, LariatRules.sinks(0.3, 0.650F, 0.700F, 0.1));
    }

    /** Out of the first tick of a jump he still gets high enough for the arm to come round at a neck. */
    @Test
    void fromLowDownHeIsLifted() {
        double above = 0.3;
        for (int tick = 0; tick < 3; tick++) {
            above += LariatRules.sinks(above, 0.0F, 0.0F, 0.1);
        }
        assertEquals(LariatRules.LEAST, above, CLOSE);
        assertEquals(0.0, LariatRules.sinks(1.1, 0.0F, 0.05F, 0.3), CLOSE, "at the height of a jump he hangs");
    }

    @Test
    void somebodyNearShortensTheFlight() {
        double drawn = LariatRules.WAY;
        assertEquals(1.0, LariatRules.shareOfTheFlight(Double.POSITIVE_INFINITY, 0.0, 0.0F, drawn), CLOSE);
        assertEquals(1.0, LariatRules.shareOfTheFlight(3.7, 1.95, 0.0F, drawn), CLOSE);
        assertEquals(0.5, LariatRules.shareOfTheFlight(1.85, 1.95, 0.0F, drawn), CLOSE);
        assertEquals(0.5, LariatRules.shareOfTheFlight(2.05, 0.6, 0.0F, drawn), CLOSE);
        assertEquals(0.25, LariatRules.shareOfTheFlight(0.5, 1.95, 0.0F, drawn), CLOSE);
    }

    /** The wind-up carries him already, so the same enemy is nearer at its end, and the share stays the same. */
    @Test
    void whatHeHasGoneInTheWindUpIsBehindHim() {
        double share = LariatRules.shareOfTheFlight(2.0, 1.95, 0.0F, LariatRules.WAY);
        assertEquals(share, LariatRules.shareOfTheFlight(2.0 - 1.09 * share, 1.95, LariatRules.THROWS, LariatRules.WAY), CLOSE);
    }

    /** The setting: with nobody there he goes so far, and somebody near is met all the same. */
    @Test
    void theFlightCanBeSet() {
        assertEquals(2.3 / 3.6, LariatRules.shareOfTheFlight(Double.POSITIVE_INFINITY, 0.0, 0.0F, 2.3), CLOSE);
        assertEquals(0.5, LariatRules.shareOfTheFlight(1.85, 1.95, 0.0F, 2.3), CLOSE);
        assertEquals(4.5 / 3.6, LariatRules.shareOfTheFlight(9.0, 1.95, 0.0F, 4.5), CLOSE);
        assertTrue(LariatRules.looks(4.5) > LariatRules.looks(3.6) && LariatRules.looks(2.3) == LariatRules.looks(3.6));
    }

    private static boolean meets(double ahead, double right, double tall, float time) {
        return LariatRules.meets(ahead - 0.3, ahead + 0.3, right - 0.3, right + 0.3, -0.4, tall - 0.4, time, 1.0);
    }

    @Test
    void theArmMeetsWhoeverStandsBeforeIt() {
        assertTrue(meets(0.8, 0.36, 1.95, 0.505F), "straight ahead");
        assertTrue(meets(0.8, 1.36, 1.95, 0.505F), "a block to his right");
        assertTrue(meets(0.8, -0.14, 1.95, 0.505F), "half a block to his left");
        assertTrue(meets(0.8, -0.8, 1.95, 0.505F), "a block left of where he aims");
        assertFalse(meets(0.8, -1.0, 1.95, 0.505F), "further to his left");
        assertTrue(meets(0.8, 1.6, 1.95, 0.505F), "as far to his right");
        assertFalse(meets(0.8, 1.8, 1.95, 0.505F), "further to his right");
        assertTrue(meets(1.5, 0.36, 1.95, 0.505F), "a little beyond the fist");
        assertFalse(meets(1.7, 0.36, 1.95, 0.505F), "out of reach");
        assertTrue(meets(-0.5, 0.36, 1.95, 0.505F), "under him");
        assertFalse(meets(-0.7, 0.36, 1.95, 0.505F), "behind him");
    }

    /** The size the author sets while he plays: ahead and to the sides, and never behind him. */
    @Test
    void theSizeOfTheHitBoxesCountsForTheArmToo() {
        for (double times : new double[] {0.75, 1.0, 1.5}) {
            for (double off : new double[] {-0.01, 0.01}) {
                boolean inside = off < 0.0;
                assertEquals(inside, LariatRules.meets(1.3 * times + off, 3.0, 0.0, 0.6, 0.0, 1.95, 0.505F, times), "ahead, " + times);
                assertEquals(inside, LariatRules.meets(0.5, 1.1, 1.4 * times + off, 3.0, 0.0, 1.95, 0.505F, times), "right, " + times);
                assertEquals(inside, LariatRules.meets(0.5, 1.1, -3.0, -0.6 * times - off, 0.0, 1.95, 0.505F, times), "left, " + times);
            }
            assertFalse(LariatRules.meets(-1.0, -0.31, 0.0, 0.6, 0.0, 1.95, 0.505F, times), "behind him, " + times);
        }
    }

    /** The server sees him behind his own screen, and in the last tick the whole way counts all the same, never more than that. */
    @Test
    void theEndOfTheWayCountsWithADelayToo() {
        assertEquals(0.9, LariatRules.stillToGo(2.7, 0.55, 3.6), CLOSE, "two ticks behind");
        assertEquals(1.5, LariatRules.stillToGo(2.1, 0.5, 3.6), CLOSE, "three ticks behind");
        assertEquals(0.0, LariatRules.stillToGo(3.6, 0.3, 3.6), CLOSE, "he is there");
        assertEquals(0.0, LariatRules.stillToGo(3.9, 0.3, 3.6), CLOSE, "he has jumped with a run-up");
        assertEquals(0.0, LariatRules.stillToGo(2.1, 0.0, 3.6), CLOSE, "a wall has stopped him");
        assertEquals(0.2, LariatRules.stillToGo(2.1, 0.5, 2.3), CLOSE, "a shorter flight was set");
    }

    /** Whoever the arm would meet is among those who are asked at all, a wide body too. */
    @Test
    void nobodyInReachIsLeftOut() {
        for (double times : new double[] {0.75, 1.0, 1.5}) { // the setting for the size of the hit boxes
            for (double half : new double[] {0.2, 0.3, 0.7, 1.02}) {
                double middle = Math.hypot(1.3 * times + 1.5 + half, 1.4 * times + half);
                assertTrue(middle - half <= LariatRules.furthest(1.5, times), "half a body of " + half + ", hit boxes times " + times);
            }
        }
    }

    /** The arm goes over a low one at first, and meets him when it has come down. */
    @Test
    void itComesDownToALowOne() {
        assertFalse(meets(0.8, 0.36, 0.7, 0.470F));
        assertTrue(LariatRules.meets(0.5, 1.1, 0.0, 0.6, 0.0, 0.3, LariatRules.LANDS, 1.0), "a silverfish");
        assertTrue(LariatRules.armHeight(0.460F) > LariatRules.armHeight(0.530F));
    }

    /** The clip draws him 1.06 blocks up at the throw, 0.90 at 0.400 s and 0.42 at 0.490 s: from the height he really has he loses the same share. */
    @Test
    void afterTheThrowHeSinksAsHeIsDrawn() {
        assertEquals(-0.16, LariatRules.sinks(1.06, LariatRules.THROWS, 0.400F, 1.0), 0.001);
        assertEquals(-0.24, LariatRules.sinks(0.90, 0.400F, 0.445F, 1.0), 0.001, "half way between two poses");
        assertEquals(-0.12, LariatRules.sinks(0.45, 0.400F, 0.445F, 1.0), 0.001, "from half as high half as much");
    }
}
