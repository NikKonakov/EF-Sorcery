package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.book.EnergyPage;
import com.sorcery.epicfightsorcery.book.StepNode;
import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.EnergyCore;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Everything on the Cursed Energy page has room: the core, the tiles with their names, and the numbers. */
class SunArmsTest {

    private static final int CENTER_X = SorceryBookScreen.CORE_X;
    private static final int CENTER_Y = SorceryBookScreen.CORE_Y;
    private static final int CORE = EnergyCore.REACH + 2;

    /** Half a tile with its glow, and half the longest name, "Reinforcement", with its plate. */
    private static final int HALF_TILE = 14;
    private static final int HALF_LONGEST_NAME = 41;
    private static final int HALF_SHORT_NAME = 26;
    /** Three question marks in place of a name. */
    private static final int HALF_MARKS = 19;
    private static final int NAME_TOP = 13;
    private static final int NAME_BOTTOM = 24;
    /** "CE 100/100" and "Focus 100%" with their plate. */
    private static final int NUMBERS_WIDTH = 62;
    private static final int NUMBERS_HEIGHT = 20;

    /** A rectangle, its right and lower edge not in it. */
    private record Box(int left, int top, int right, int bottom) {

        boolean touches(Box other) {
            return this.left < other.right && other.left < this.right && this.top < other.bottom && other.top < this.bottom;
        }

        double distanceTo(int x, int y) {
            return Math.hypot(Math.max(0, Math.max(this.left - x, x - this.right)),
                    Math.max(0, Math.max(this.top - y, y - this.bottom)));
        }
    }

    private static Diagram thePage() {
        return place(StepNode.parents(EnergyPage.nodes(Set.of())));
    }

    private static Diagram place(int... parents) {
        return SunArms.place(parents, CENTER_X, CENTER_Y, CORE, SorceryBookScreen.ARMS_X, SorceryBookScreen.ARMS_Y);
    }

    private static Box tile(Diagram diagram, int node) {
        int x = diagram.x()[node];
        int y = diagram.y()[node];
        return new Box(x - HALF_TILE, y - HALF_TILE, x + HALF_TILE, y + HALF_TILE);
    }

    private static Box name(Diagram diagram, int node) {
        int half = node == 0 ? HALF_LONGEST_NAME : node == 1 ? HALF_SHORT_NAME : HALF_MARKS;
        int x = diagram.x()[node];
        int y = diagram.y()[node];
        return new Box(x - half, y + NAME_TOP, x + half, y + NAME_BOTTOM);
    }

    @Test
    void nothingOnThePageLiesOnAnotherThing() {
        Diagram page = thePage();
        Box numbers = new Box(SorceryBookScreen.NUMBERS_X - 2, SorceryBookScreen.NUMBERS_Y - 2,
                SorceryBookScreen.NUMBERS_X - 2 + NUMBERS_WIDTH, SorceryBookScreen.NUMBERS_Y - 2 + NUMBERS_HEIGHT);
        for (int a = 0; a < page.size(); a++) {
            for (Box mine : List.of(tile(page, a), name(page, a))) {
                assertTrue(mine.left() >= 0 && mine.right() <= Backdrop.WIDTH && mine.top() >= 21
                        && mine.bottom() <= Backdrop.HEIGHT, "node " + a + " leaves the page: " + mine);
                assertTrue(!mine.touches(numbers), "node " + a + " lies on the numbers");
                for (int b = a + 1; b < page.size(); b++) {
                    assertTrue(!mine.touches(tile(page, b)) && !mine.touches(name(page, b)),
                            "nodes " + a + " and " + b + " lie on each other");
                }
            }
            assertTrue(tile(page, a).distanceTo(CENTER_X, CENTER_Y) >= EnergyCore.REACH, "node " + a + " stands in the core");
        }
        assertTrue(numbers.right() <= Backdrop.WIDTH && numbers.bottom() <= Backdrop.HEIGHT);
        assertTrue(numbers.distanceTo(CENTER_X, CENTER_Y) >= EnergyCore.REACH);
    }

    @Test
    void everyWayRunsWithoutGapsAndStaysOutOfTheCore() {
        Diagram page = thePage();
        assertEquals(page.size(), page.links().size());
        for (Diagram.Link link : page.links()) {
            int last = link.length() - 1;
            assertEquals(page.x()[link.to()], link.x()[last]);
            assertEquals(page.y()[link.to()], link.y()[last]);
            assertTrue(last > 10, "the way to node " + link.to() + " is too short to see");
            for (int i = 0; i <= last; i++) {
                assertTrue(Math.hypot(link.x()[i] - CENTER_X, link.y()[i] - CENTER_Y) >= EnergyCore.REACH,
                        "the way to node " + link.to() + " runs through the core");
                assertTrue(i == 0 || Math.abs(link.x()[i] - link.x()[i - 1]) <= 1
                        && Math.abs(link.y()[i] - link.y()[i - 1]) <= 1, "a gap at pixel " + i);
            }
            if (link.from() >= 0) {
                assertEquals(page.x()[link.from()], link.x()[0]);
                assertEquals(page.y()[link.from()], link.y()[0]);
            }
        }
    }

    @Test
    void anArmOfOneNodeIsADiagramToo() {
        assertEquals(1, place(-1).size());
        assertEquals(1, place(-1).links().size());
        assertEquals(0, place().size());
    }
}
