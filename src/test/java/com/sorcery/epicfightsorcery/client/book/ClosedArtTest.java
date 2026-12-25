package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import java.util.Arrays;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Paints a closed slot and a forbidden row into an array, with free room around them. */
class ClosedArtTest {

    private static final int ROOM = 20;
    private static final int WIDTH = ClosedArt.ROW_WIDTH + 2 * ROOM;
    private static final int HEIGHT = ClosedArt.ROW_HEIGHT + 2 * ROOM;
    /** The gold of the padlock's body. */
    private static final int GOLD = 0xFFE8B84A;
    private static final int INK = ClosedArt.INK;

    /** One part of a place, painted at the corner ROOM, ROOM. */
    private interface Part {
        void draw(Canvas canvas, int x, int y);
    }

    private static int[] paint(Part part) {
        int[] pixels = new int[WIDTH * HEIGHT];
        part.draw((x0, y0, x1, y1, color) -> {
            for (int y = y0; y < y1; y++) {
                Arrays.fill(pixels, y * WIDTH + x0, y * WIDTH + x1, color);
            }
        }, ROOM, ROOM);
        return pixels;
    }

    /** The colour at a pixel, counted from the corner of the place. */
    private static int at(int[] pixels, int x, int y) {
        return pixels[(y + ROOM) * WIDTH + x + ROOM];
    }

    private static boolean painted(int[] pixels, int x0, int y0, int x1, int y1) {
        return IntStream.range(y0, y1).anyMatch(y -> IntStream.range(x0, x1).anyMatch(x -> at(pixels, x, y) != 0));
    }

    /** Nothing beyond these edges, counted from the corner of the place. */
    private static void assertInside(int[] pixels, int left, int top, int right, int bottom, String when) {
        for (int y = -ROOM; y < HEIGHT - ROOM; y++) {
            for (int x = -ROOM; x < WIDTH - ROOM; x++) {
                if (x < left || x >= right || y < top || y >= bottom) {
                    assertEquals(0, at(pixels, x, y), when + ": painted at " + x + ", " + y);
                }
            }
        }
    }

    @Test
    void theCrossedChainsReachTheFourCornersAndThePadlockHangsOnTheCrossing() {
        int last = ClosedArt.SLOT - 1;
        for (long time = 0; time < 60_000; time += 40) {
            long now = time;
            int[] pixels = paint((canvas, x, y) -> ClosedArt.slot(1).drawChains(canvas, x, y, now));
            assertInside(pixels, 0, 0, ClosedArt.SLOT, ClosedArt.SLOT, "chains at " + time);
            for (int corner = 0; corner < 4; corner++) {
                assertTrue(at(pixels, corner % 2 * last, corner / 2 * last) != 0, "corner " + corner + " at " + time);
            }
            assertTrue(IntStream.range(7, 14).anyMatch(y -> IntStream.range(5, 13).anyMatch(x -> at(pixels, x, y) == GOLD)),
                    "no padlock at " + time);
        }
    }

    @Test
    void anIconInTheFightIsCrossedFromCornerToCornerAndLeavesHalfOfItselfFree() {
        int[] pixels = paint(ClosedArt::drawOnFightIcon);
        int size = ClosedArt.FIGHT_ICON;
        assertInside(pixels, 0, 0, size, size, "fight icon");
        long free = 0;
        for (int i = 0; i < size; i++) {
            assertTrue(at(pixels, i, i) != 0 && at(pixels, size - 1 - i, i) != 0, "a gap in the chain at " + i);
            int row = i;
            free += IntStream.range(0, size).filter(x -> at(pixels, x, row) == 0).count();
        }
        assertTrue(free * 2 > size * size, "only " + free + " pixels are free");
        assertTrue(IntStream.range(0, size * size).filter(i -> at(pixels, i % size, i / size) == GOLD).count() > 30, "no padlock");
    }

    @Test
    void theChainsLeaveAThirdOfTheIconFree() {
        int[] pixels = paint((canvas, x, y) -> ClosedArt.slot(0).drawChains(canvas, x, y, 0));
        long free = IntStream.range(0, ClosedArt.SLOT * ClosedArt.SLOT)
                .filter(i -> at(pixels, i % ClosedArt.SLOT, i / ClosedArt.SLOT) == 0).count();
        assertTrue(free * 3 > ClosedArt.SLOT * ClosedArt.SLOT, "only " + free + " pixels are free");
    }

    @Test
    void theChainOfARowRunsUnderTheNameWithoutAGap() {
        for (long time = 0; time < 60_000; time += 40) {
            long now = time;
            int[] pixels = paint((canvas, x, y) -> ClosedArt.row(2).drawChains(canvas, x, y, now));
            assertInside(pixels, 23, 0, ClosedArt.ROW_WIDTH, ClosedArt.ROW_HEIGHT, "chain at " + time);
            // Epic Fight writes the name from 26, 2 on; a long one, "Forbidden Strength", is 98 wide.
            assertFalse(painted(pixels, 26, 2, 124, 11), "over the name at " + time);
            for (int x = 23; x < ClosedArt.ROW_WIDTH; x++) {
                assertTrue(painted(pixels, x, 11, x + 1, ClosedArt.ROW_HEIGHT), "a gap at " + x + ", " + time);
            }
        }
    }

    @Test
    void theFlamesAroundAPlaceStayLowAndLeaveItsInsideToTheGround() {
        int highest = 0;
        for (long time = 0; time < 15_000; time += 50) {
            long now = time;
            int[] slot = paint((canvas, x, y) -> ClosedArt.slot(1).drawGround(canvas, x, y, now, false));
            // The slot above begins right here: half of it stays free at any moment.
            assertInside(slot, -4, -9, ClosedArt.SLOT + 4, ClosedArt.SLOT + 3, "slot at " + time);
            assertEquals(INK, at(slot, 0, 0));
            for (int y = 1; y <= 9; y++) {
                highest = painted(slot, 0, -y, ClosedArt.SLOT, 1 - y) ? Math.max(highest, y) : highest;
            }
            int[] row = paint((canvas, x, y) -> ClosedArt.row(1).drawGround(canvas, x, y, now, false));
            assertInside(row, -4, -9, ClosedArt.ROW_WIDTH + 4, ClosedArt.ROW_HEIGHT + 3, "row at " + time);
        }
        assertTrue(highest >= 3, "the flames are too low to be seen: " + highest);
    }

    @Test
    void theFlamesInsideAPlaceBurnAllTheTimeAndLeaveItsFrameFree() {
        for (long time = 0; time < 15_000; time += 50) {
            long now = time;
            int[] slot = paint((canvas, x, y) -> ClosedArt.slot(3).drawFlames(canvas, x, y, now));
            assertInside(slot, 1, 1, ClosedArt.SLOT - 1, ClosedArt.SLOT - 1, "slot at " + time);
            assertTrue(painted(slot, 0, 0, ClosedArt.SLOT, ClosedArt.SLOT), "no fire at " + time);
        }
    }

    @Test
    void aRowHasTheCardsPadlockAndBurnsToo() {
        for (long time = 0; time < 15_000; time += 50) {
            long now = time;
            int[] chains = paint((canvas, x, y) -> ClosedArt.row(3).drawChains(canvas, x, y, now));
            long gold = IntStream.range(0, 24 * 24).filter(i -> at(chains, 122 + i % 24, i / 24) == GOLD).count();
            assertTrue(gold > 30, "the padlock has only " + gold + " golden pixels at " + time);
            int[] flames = paint((canvas, x, y) -> ClosedArt.row(3).drawFlames(canvas, x, y, now));
            assertInside(flames, 1, 1, ClosedArt.ROW_WIDTH - 1, ClosedArt.ROW_HEIGHT - 1, "row at " + time);
            assertTrue(painted(flames, 0, 0, ClosedArt.ROW_WIDTH, ClosedArt.ROW_HEIGHT), "no fire at " + time);
        }
    }

    @Test
    void theFireAroundMovesAndThePadlockSwingsNowAndThen() {
        for (ClosedArt place : new ClosedArt[] {ClosedArt.slot(2), ClosedArt.row(2)}) {
            int[] around = paint((canvas, x, y) -> place.drawGround(canvas, x, y, 1_000, false));
            assertFalse(Arrays.equals(around, paint((canvas, x, y) -> place.drawGround(canvas, x, y, 1_500, false))));
            long looks = IntStream.range(0, 400).mapToObj(i -> Arrays.hashCode(
                    paint((canvas, x, y) -> place.drawChains(canvas, x, y, i * 50L)))).distinct().count();
            assertTrue(looks > 3, "the padlock hangs still");
        }
    }

    @Test
    void theGroundHidesWhatEpicFightHasDrawn() {
        int[] pixels = paint((canvas, x, y) -> ClosedArt.slot(0).drawGround(canvas, x, y, 0, false));
        for (int i = 0; i < ClosedArt.SLOT * ClosedArt.SLOT; i++) {
            assertEquals(0xFF, at(pixels, i % ClosedArt.SLOT, i / ClosedArt.SLOT) >>> 24);
        }
    }

    @Test
    void neighboursDoNotBurnAlikeAndTheSameSlotKeepsItsFire() {
        int[] first = paint((canvas, x, y) -> ClosedArt.slot(0).drawFlames(canvas, x, y, 1_000));
        assertFalse(Arrays.equals(first, paint((canvas, x, y) -> ClosedArt.slot(1).drawFlames(canvas, x, y, 1_000))));
        assertFalse(Arrays.equals(first, paint((canvas, x, y) -> ClosedArt.slot(0).drawFlames(canvas, x, y, 1_500))));
        assertTrue(Arrays.equals(first, paint((canvas, x, y) -> ClosedArt.slot(4).drawFlames(canvas, x, y, 1_000))));
    }

    @Test
    void aPlaceUnderTheMouseHasALightFrame() {
        int[] pixels = paint((canvas, x, y) -> ClosedArt.slot(0).drawGround(canvas, x, y, 0, true));
        assertTrue(at(pixels, 0, 0) != INK);
        assertEquals(at(pixels, 0, 0), at(pixels, ClosedArt.SLOT - 1, ClosedArt.SLOT - 1));
    }
}
