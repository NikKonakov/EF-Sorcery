package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.dev.testui.TestDial;
import org.junit.jupiter.api.Test;

/** What a press on a dial asks for: the next number of its steps, and never one beside them. */
class UiDialTest {

    private static final double SAME = 1.0E-9;

    @Test
    void aNumberBetweenTwoStepsBecomesTheNearerOne() {
        UiDial.Range blocks = new UiDial.Range(4.0, 64.0, 2.0, 16.0);
        assertEquals(16.0, blocks.nearest(16.0), SAME);
        assertEquals(18.0, blocks.nearest(17.5), SAME);
        UiDial.Range seconds = new UiDial.Range(0.0, 1.0, 0.05, 0.15);
        assertEquals(0.15, seconds.nearest(0.17), SAME);
        assertEquals(0.2, seconds.nearest(0.18), SAME);
        UiDial.Range wide = new UiDial.Range(0.0, 100.0, 5.0, 10.0);
        assertEquals(15.0, wide.nearest(13.0), SAME);
    }

    @Test
    void itStaysBetweenItsEnds() {
        UiDial.Range blocks = new UiDial.Range(4.0, 64.0, 2.0, 16.0);
        assertEquals(4.0, blocks.nearest(-50.0), SAME);
        assertEquals(64.0, blocks.nearest(1000.0), SAME);
    }

    /** The number goes into the settings file and into a command, where 0.30000000000000004 would stand as it is. */
    @Test
    void theNumberHasNoLongTail() {
        UiDial.Range seconds = new UiDial.Range(0.0, 3.0, 0.1, 1.0);
        double number = 0.0;
        for (int press = 0; press < 30; press++) {
            number = seconds.nearest(number + 0.1);
            assertTrue(Double.toString(number).length() <= 3, "after press " + (press + 1) + " it is " + number);
        }
        assertEquals(3.0, number);
    }

    /** A usual number may lie between two steps (0.72 with steps of 0.05), so a press moves it by about one step and not always by a whole one. */
    @Test
    void aPressMovesEveryDialOfTheTestMenuAboutOneStep() {
        for (TestDial dial : TestDial.values()) {
            UiDial.Range range = new UiDial.Range(dial.min(), dial.max(), dial.step(), dial.usual());
            double up = range.nearest(dial.usual() + dial.step()) - dial.usual();
            double down = dial.usual() - range.nearest(dial.usual() - dial.step());
            assertMoves(up, dial.max() - dial.usual(), dial, "more");
            assertMoves(down, dial.usual() - dial.min(), dial, "less");
        }
    }

    private static void assertMoves(double way, double room, TestDial dial, String button) {
        double least = Math.min(room, dial.step() / 2.0) - SAME;
        double most = Math.min(room, dial.step() * 1.5) + SAME;
        assertTrue(way >= least && way <= most, dial + ": the button \"" + button + "\" moves it by " + way + ", its step is " + dial.step());
    }
}
