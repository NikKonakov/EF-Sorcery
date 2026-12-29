package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.fx.EdgeLightning.Course;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The one lightning at the edge says two things that must not be mixed up: a closed frame is the Zone, thick corners are a gauge that has just locked. */
class EdgeLightningTest {

    private static final int RIGHT = 239;
    private static final int BOTTOM = ScreenEdge.ROWS - 1;
    private static final int ROUND = 2 * (RIGHT + BOTTOM);
    /** The middle of the upper edge and of the right one. */
    private static final int[] FAR_FROM_THE_CORNERS = {RIGHT / 2, RIGHT + BOTTOM / 2};

    private static Course course(double zone, double ink, double seconds, boolean calm) {
        return new Course(RIGHT, BOTTOM, 1.0, zone, ink, seconds, calm);
    }

    private static long there(Course course) {
        return IntStream.range(0, ROUND).filter(along -> course.half(along) > 0.0).count();
    }

    @Test
    void theFrameIsClosedInTheZoneAndOnlyThere() {
        for (double ink : new double[] {0.0, 0.1, 0.5, 1.0}) {
            assertEquals(ROUND, there(course(8.0, ink, 3.3, false)), "in the Zone, ink " + ink);
            for (int along : FAR_FROM_THE_CORNERS) {
                assertEquals(0.0, course(0.0, ink, 3.3, false).half(along), "outside of it, ink " + ink);
            }
        }
        assertEquals(0, there(course(0.0, 0.0, 3.3, false)));
    }

    @Test
    void theFresherTheInkTheThickerTheCornersAndNothingElse() {
        double before = course(8.0, 0.0, 1.0, false).half(0);
        for (double ink = 0.125; ink <= 1.0; ink += 0.125) {
            double here = course(8.0, ink, 1.0, false).half(0);
            assertTrue(here > before, "ink " + ink + ": " + here + " after " + before);
            before = here;
            assertEquals(EdgeLightning.THIN, course(8.0, ink, 1.0, false).half(RIGHT / 2.0), "in the middle of the edge");
        }
        assertEquals(EdgeLightning.CORNER_MOST, before);
    }

    @Test
    void theInkStandsForHalfASecondAfterTheLockAndNoLonger() {
        assertEquals(1.0, EdgeLightning.inkAfter(0.0));
        assertEquals(0.5, EdgeLightning.inkAfter(0.25));
        assertEquals(0.0, EdgeLightning.inkAfter(EdgeLightning.INK_LASTS));
        assertEquals(0.0, EdgeLightning.inkAfter(7.0), "for the rest of the lock the edge is quiet");
        assertEquals(0.0, EdgeLightning.inkAfter(-0.1));
    }

    @Test
    void theWhiteVeinDrawsBackAsTheInkThinsOut() {
        assertFalse(course(8.0, 0.0, 1.0, false).hasVein(0));
        long before = 0;
        for (double left : new double[] {0.1, 0.5, 1.0}) {
            Course course = course(0.0, left, 1.0, false);
            long veins = IntStream.range(0, ROUND).filter(course::hasVein).count();
            assertTrue(veins > before, "with " + left + " left: " + veins);
            before = veins;
            for (int along : FAR_FROM_THE_CORNERS) {
                assertFalse(course.hasVein(along));
            }
        }
    }

    @Test
    void inTheLastTwoSecondsTheFrameBreaksAndTheGaugeStays() {
        Course ends = course(0.8, 1.0, 2.6, false);
        int[] frame = IntStream.range(0, ROUND).filter(along -> ends.fromTheCorner(along) > ScreenEdge.ROWS / 2.0).toArray();
        long left = IntStream.of(frame).filter(along -> ends.half(along) > 0.0).count();
        assertTrue(left > 0 && left < 0.75 * frame.length, "still there: " + left + " of " + frame.length);
        assertEquals(EdgeLightning.CORNER_MOST, ends.half(0));
        assertTrue(there(course(0.1, 0.0, 2.6, false)) < there(course(1.8, 0.0, 2.6, false)));
    }

    @Test
    void itStaysAtTheFrame() {
        for (double seconds = 0.0; seconds < 3.0; seconds += 0.11) {
            Course course = course(8.0, 1.0, seconds, false);
            for (int bend = 0; bend < course.bends(); bend++) {
                double inwards = course.bend(bend)[1];
                assertTrue(inwards > -3.0 && inwards + course.half(course.bend(bend)[0]) < 0.14 * ScreenEdge.ROWS, "in from the edge: " + inwards);
            }
        }
    }

    @Test
    void itIsDrawnAnewInStepsAndStandsStillForWhoWantsNoFlashes() {
        double step = 1.0 / EdgeLightning.PICTURES_A_SECOND;
        assertArrayEquals(course(8.0, 1.0, 0.1 * step, false).bend(5), course(8.0, 1.0, 0.9 * step, false).bend(5));
        assertFalse(course(8.0, 1.0, 0.1 * step, false).bend(5)[1] == course(8.0, 1.0, 1.1 * step, false).bend(5)[1]);
        assertArrayEquals(course(8.0, 1.0, 0.0, true).bend(5), course(8.0, 1.0, 2.7, true).bend(5));
    }
}
