package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.book.EnergyPage;
import com.sorcery.epicfightsorcery.book.StepNode;
import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.EnergyFlame;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Everything on the Cursed Energy page has room: the fire, the tiles with their names, and the numbers. */
class SunArmsTest {

    private static final int CENTER_X = SorceryBookScreen.CORE_X;
    private static final int CENTER_Y = SorceryBookScreen.CORE_Y;
    private static final int CORE = SorceryBookScreen.CORE;

    /** Half a tile with its glow, and half the longest name, "Reinforcement", with its plate. */
    private static final int HALF_TILE = 14;
    private static final int HALF_LONGEST_NAME = 41;
    private static final int HALF_SHORT_NAME = 26;
    /** Three question marks in place of a name. */
    private static final int HALF_MARKS = 19;
    private static final int NAME_TOP = 13;
    private static final int NAME_BOTTOM = 24;
    /**
     * "CE 100/100" and "Focus 100%" with their plate, which begins three pixels above them. A capacity
     * of 10000 or more in the config makes the plate wider, and it can then cover a part of a padlock.
     */
    private static final int NUMBERS_WIDTH = 66;
    private static final int NUMBERS_HEIGHT = 22;

    /** A rectangle, its right and lower edge not in it. */
    private record Box(int left, int top, int right, int bottom) {

        boolean touches(Box other) {
            return this.left < other.right && other.left < this.right && this.top < other.bottom && other.top < this.bottom;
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

    private static Box numbers() {
        int top = SorceryBookScreen.NUMBERS_Y - 3;
        return new Box(CENTER_X - NUMBERS_WIDTH / 2, top, CENTER_X + NUMBERS_WIDTH / 2, top + NUMBERS_HEIGHT);
    }

    @Test
    void theTilesTheNamesAndTheNumbersHaveRoom() {
        Diagram page = thePage();
        Box numbers = numbers();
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
        }
        assertTrue(numbers.bottom() <= Backdrop.HEIGHT);
    }

    /** The fire at its largest, painted for some seconds over the whole page. */
    @Test
    void theFireLeavesRoomForEverythingElse() {
        Diagram page = thePage();
        boolean[] way = new boolean[Backdrop.WIDTH * Backdrop.HEIGHT];
        for (Diagram.Link link : page.links()) {
            for (int i = 0; i < link.length(); i++) {
                way[link.y()[i] * Backdrop.WIDTH + link.x()[i]] = true;
            }
        }
        for (long time = 0; time < 20_000; time += 50) {
            EnergyFlame.draw((x0, y0, x1, y1, color) -> {
                Box painted = new Box(x0, y0, x1, y1);
                assertTrue(!painted.touches(numbers()), "the fire burns over the numbers");
                for (int node = 0; node < page.size(); node++) {
                    assertTrue(!painted.touches(tile(page, node)) && !painted.touches(name(page, node)),
                            "the fire burns over node " + node);
                }
                for (int y = y0; y < y1; y++) {
                    for (int x = x0; x < x1; x++) {
                        assertTrue(!way[y * Backdrop.WIDTH + x], "the fire burns over a way at " + x + ", " + y);
                    }
                }
            }, CENTER_X, CENTER_Y, 1.0F, 1.0F, time);
        }
    }

    @Test
    void everyWayRunsWithoutGapsAndBeginsOutsideTheFire() {
        Diagram page = thePage();
        assertEquals(page.size(), page.links().size());
        for (Diagram.Link link : page.links()) {
            int last = link.length() - 1;
            assertEquals(page.x()[link.to()], link.x()[last]);
            assertEquals(page.y()[link.to()], link.y()[last]);
            assertTrue(last > 10, "the way to node " + link.to() + " is too short to see");
            for (int i = 0; i <= last; i++) {
                assertTrue(Math.hypot(link.x()[i] - CENTER_X, link.y()[i] - CENTER_Y) >= CORE,
                        "the way to node " + link.to() + " runs through the fire");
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
