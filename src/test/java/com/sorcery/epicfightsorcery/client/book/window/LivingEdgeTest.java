package com.sorcery.epicfightsorcery.client.book.window;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * Paints the living edges into an array, on the real frame's shape: they move, stay in the window,
 * leave the page and its text alone, and do not flash.
 */
class LivingEdgeTest {

    private static final int WIDTH = WindowArea.WIDTH;
    private static final int HEIGHT = WindowArea.HEIGHT;

    /** {@code GhostTab.left()} in the window; that class needs Minecraft. */
    private static final int GHOST_X = WindowArea.PAGE_X + 130;

    private static final Map<String, LivingEdge> EDGES = new LinkedHashMap<>();
    /** How much each pixel of a page's frame answers to light, 0 to 1. */
    private static final Map<String, double[]> ANSWERS = new LinkedHashMap<>();

    @BeforeAll
    static void makeTheEdges() throws IOException {
        EDGES.put("path", new MoonEdge(UiAccent.MOON));
        EDGES.put("ce", new FireEdge(UiAccent.ENERGY, shape("ce"), GHOST_X));
        EDGES.put("style", struckEdge());
        EDGES.put("feats", trials(TrialsLight.NONE));
        for (String page : EDGES.keySet()) {
            BufferedImage picture = picture("window_" + page + "_light");
            double[] answers = new double[WIDTH * HEIGHT];
            for (int i = 0; i < answers.length; i++) {
                answers[i] = (picture.getRGB(i % WIDTH, i / WIDTH) >>> 24) / 255.0;
            }
            ANSWERS.put(page, answers);
        }
    }

    /** When lightnings hit the Style page's frame in these tests: more often than in the game, and the last one hits two places. */
    private static final int[] HITS = {500, 7000, 13_500};
    private static final int[][] SPOTS = {{324, 112}, {100, 244}, {16, 170}, {324, 244}};

    private static StrikeEdge struck(StrikeEdge edge) {
        for (int i = 0; i < SPOTS.length; i++) {
            edge.struck(i, SPOTS[i][0], SPOTS[i][1], HITS[Math.min(i, HITS.length - 1)]);
        }
        return edge;
    }

    private static StrikeEdge struckEdge() throws IOException {
        return struck(new StrikeEdge(UiAccent.STRIKE, shape("style")));
    }

    private static BufferedImage picture(String name) throws IOException {
        try (InputStream in = LivingEdgeTest.class.getResourceAsStream(
                "/assets/epicfight_sorcery/textures/gui/book/" + name + ".png")) {
            return ImageIO.read(in);
        }
    }

    private static FrameShape shape(String page) throws IOException {
        BufferedImage picture = picture("window_" + page);
        FrameShape shape = new FrameShape();
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                if (picture.getRGB(x, y) >>> 24 != 0) {
                    shape.add(x, y);
                }
            }
        }
        return shape;
    }

    /** One moment: how much light each pixel gives, 0 to 1, without the still picture. */
    private static double[] paint(String name, LivingEdge edge, long millis) {
        double[] light = new double[WIDTH * HEIGHT];
        edge.behind((x0, y0, x1, y1, color) -> fill(name, light, x0, y0, x1, y1, color), millis);
        edge.shine((x0, y0, x1, y1, strength) -> {
            assertTrue(strength > 0.0 && strength <= 1.0, name + " shines with " + strength);
            assertTrue(x0 >= 0 && y0 >= 0 && x0 < x1 && y0 < y1 && x1 <= WIDTH && y1 <= HEIGHT, name + " shines outside the window");
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    int at = y * WIDTH + x;
                    double answer = ANSWERS.get(name)[at] * strength;
                    light[at] = light[at] * (1.0 - answer) + answer;
                }
            }
        }, millis);
        edge.onTop((x0, y0, x1, y1, color) -> fill(name, light, x0, y0, x1, y1, color), millis);
        return light;
    }

    private static void fill(String name, double[] light, int x0, int y0, int x1, int y1, int color) {
        if (x0 < 0 || y0 < 0 || x1 > WIDTH || y1 > HEIGHT || x0 >= x1 || y0 >= y1) {
            fail(name + " paints outside the window: " + x0 + ", " + y0 + " to " + x1 + ", " + y1);
        }
        double alpha = (color >>> 24) / 255.0;
        double above = (0.2126 * (color >> 16 & 255) + 0.7152 * (color >> 8 & 255) + 0.0722 * (color & 255)) / 255.0;
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int at = y * WIDTH + x;
                light[at] = light[at] * (1.0 - alpha) + above * alpha;
            }
        }
    }

    private static double average(double[] light) {
        return Arrays.stream(light).average().orElseThrow();
    }

    @Test
    void everyEdgeMovesAndTheSameMomentLooksTheSame() {
        EDGES.forEach((name, edge) -> {
            double[] now = paint(name, edge, 900);
            double[] later = paint(name, edge, 1500);
            assertArrayEquals(now, paint(name, edge, 900), name);
            int changed = 0;
            for (int i = 0; i < now.length; i++) {
                changed += Math.abs(now[i] - later[i]) > 0.01 ? 1 : 0;
            }
            assertTrue(changed > 40, name + " stands still: " + changed);
        });
    }

    @Test
    void nothingIsPaintedOnThePageWhereTextStands() {
        // Texts begin 10 pixels from the page's edge. The light of the strips is cut off by its picture instead.
        EDGES.forEach((name, edge) -> {
            for (long time = 0; time < 21_000; time += 350) {
                double[] light = new double[WIDTH * HEIGHT];
                edge.onTop((x0, y0, x1, y1, color) -> fill(name, light, x0, y0, x1, y1, color), time);
                for (int y = WindowArea.PAGE_Y + 8; y < WindowArea.PAGE_Y + 192; y++) {
                    for (int x = WindowArea.PAGE_X + 6; x < WIDTH - WindowArea.PAGE_X - 6; x++) {
                        assertEquals(0.0, light[y * WIDTH + x], name + " paints on the page at " + x + ", " + y);
                    }
                }
            }
        });
    }

    @Test
    void theLightPictureIsDarkWhereTextStands() {
        for (String page : EDGES.keySet()) {
            for (int y = WindowArea.PAGE_Y + 8; y < WindowArea.PAGE_Y + 192; y++) {
                for (int x = WindowArea.PAGE_X + 6; x < WIDTH - WindowArea.PAGE_X - 6; x++) {
                    assertEquals(0.0, ANSWERS.get(page)[y * WIDTH + x], page + " answers to light on the page at " + x + ", " + y);
                }
            }
        }
    }

    @Test
    void theWindowAsAWholeNeverFlashes() {
        EDGES.forEach((name, edge) -> {
            double before = average(paint(name, edge, 0));
            for (long time = 50; time < 21_000; time += 50) {
                double now = average(paint(name, edge, time));
                // A hit on the Style page is a short light on one or two spots. It may be seen, but not light the window up.
                double most = name.equals("style") ? 0.012 : 0.006;
                assertTrue(Math.abs(now - before) < most, name + " flashes at " + time + " by " + (now - before));
                before = now;
            }
        });
    }

    @Test
    void theFireBurnsAroundTheFrameAndNotOverTheGhost() {
        double[] sum = new double[WIDTH * HEIGHT];
        for (long time = 0; time < Flames.LOOP_MILLIS; time += 500) {
            double[] light = new double[WIDTH * HEIGHT];
            EDGES.get("ce").behind((x0, y0, x1, y1, color) -> fill("ce", light, x0, y0, x1, y1, color), time);
            for (int i = 0; i < sum.length; i++) {
                sum[i] += light[i];
            }
        }
        assertTrue(total(sum, 0, 60, 10, 240) > 50.0, "no fire at the left side");
        assertTrue(total(sum, 330, 60, WIDTH, 240) > 50.0, "no fire at the right side");
        assertTrue(total(sum, 225, 0, 330, 40) > 50.0, "no fire on the arch");
        assertEquals(0.0, total(sum, 150, 0, 180, 42), "the ghost of the Technique tab burns");
    }

    private static double total(double[] light, int x0, int y0, int x1, int y1) {
        double total = 0.0;
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                total += light[y * WIDTH + x];
            }
        }
        return total;
    }

    private static LivingEdge trials(TrialsLight light) throws IOException {
        return new EmberEdge(UiAccent.DEEDS, shape("feats"), GHOST_X, millis -> light);
    }

    /** The light on one side beam from one height to another. */
    private static double side(double[] light, boolean left, int fromY, int toY) {
        return left ? total(light, 0, fromY, 24, toY) : total(light, WIDTH - 24, fromY, WIDTH, toY);
    }

    /** The author's wish of 2026-12-25: the gold is on the frame. It climbs a side deed by deed. */
    @Test
    void theGoldClimbsTheSideOfTheBranch() throws IOException {
        double[] before = paint("feats", trials(TrialsLight.of(1.0, 0.0, 0.0, false)), 900);
        for (int deeds = 1; deeds <= 3; deeds++) {
            double[] now = paint("feats", trials(TrialsLight.of(1.0, deeds / 3.0, 0.0, false)), 900);
            int top = WindowArea.BOTTOM - deeds * 68;
            assertTrue(side(now, true, top, top + 68) > 1.3 * side(before, true, top, top + 68), "deed " + deeds + " is not seen");
            if (deeds < 3) {
                assertEquals(side(before, true, 40, top - 24), side(now, true, 40, top - 24), 1.0E-6, "the gold is too high after " + deeds);
            }
            assertEquals(side(before, false, 0, HEIGHT), side(now, false, 0, HEIGHT), 1.0E-6, "the other side stays as it was");
            before = now;
        }
    }

    /** The corner stones belong to the lower beam: the light of the trunk must not end in the middle of one. */
    @Test
    void theFootOfTheFrameIsLitFromCornerToCorner() throws IOException {
        double[] strengths = new double[WIDTH];
        trials(TrialsLight.of(1.0, 0.0, 0.0, false)).shine((x0, y0, x1, y1, strength) -> {
            for (int x = x0; x < x1 && y1 == HEIGHT - WindowArea.AIR; x++) {
                strengths[x] = strength;
            }
        }, 900);
        for (int x = WindowArea.AIR; x < WIDTH - WindowArea.AIR; x++) {
            assertTrue(strengths[x] > 0.4, "dark at " + x + ": " + strengths[x]);
        }
    }

    @Test
    void theFirstGoldOfABranchComesUpSoftly() throws IOException {
        double[] dark = paint("feats", trials(TrialsLight.of(1.0, 0.0, 0.0, false)), 900);
        double[] first = paint("feats", trials(TrialsLight.of(1.0, 0.01, 0.0, false)), 900);
        assertEquals(total(dark, 0, 0, WIDTH, HEIGHT), total(first, 0, 0, WIDTH, HEIGHT), 20.0);
    }

    /** Only a finished branch burns, on its own side, and the arch burns when everything is done. */
    @Test
    void theFrameBurnsWhereABranchIsFinished() throws IOException {
        assertEquals(0, flames(TrialsLight.of(1.0, 2.0 / 3.0, 0.0, false), 0, 0, WIDTH, HEIGHT));
        TrialsLight left = TrialsLight.of(1.0, 1.0, 0.0, false);
        assertTrue(flames(left, 0, 44, 22, HEIGHT) > 100, "no fire on the left");
        assertEquals(0, flames(left, 22, 0, WIDTH, HEIGHT));
        TrialsLight all = TrialsLight.of(1.0, 1.0, 1.0, true);
        assertTrue(flames(all, WIDTH - 22, 44, WIDTH, HEIGHT) > 100, "no fire on the right");
        assertTrue(flames(all, 225, 0, 330, 40) > 100, "no fire on the arch");
        assertEquals(0, flames(all, GHOST_X, 0, GHOST_X + 30, 42), "the ghost of the Technique tab burns");
    }

    /** How many pixels of a part of the window burn in some moments, compared with the frame where nothing is done. */
    private static int flames(TrialsLight light, int x0, int y0, int x1, int y1) throws IOException {
        LivingEdge edge = trials(light);
        int burning = 0;
        for (long time = 0; time < 3000; time += 500) {
            double[] now = new double[WIDTH * HEIGHT];
            double[] dark = new double[WIDTH * HEIGHT];
            edge.behind((a, b, c, d, color) -> fill("feats", now, a, b, c, d, color), time);
            EDGES.get("feats").behind((a, b, c, d, color) -> fill("feats", dark, a, b, c, d, color), time);
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    burning += now[y * WIDTH + x] != dark[y * WIDTH + x] ? 1 : 0;
                }
            }
        }
        return burning;
    }

    /** The first drawings had a golden page, and the author took it back: the sky stays black. */
    @Test
    void theBurningFrameLeavesThePageDarkAndDoesNotFlash() throws IOException {
        LivingEdge burning = trials(TrialsLight.of(1.0, 1.0, 1.0, true));
        double before = average(paint("feats", burning, 0));
        for (long time = 50; time < 15_000; time += 50) {
            double[] now = paint("feats", burning, time);
            assertEquals(0.0, total(now, WindowArea.PAGE_X + 6, WindowArea.PAGE_Y + 8, WIDTH - WindowArea.PAGE_X - 6, WindowArea.PAGE_Y + 190));
            assertTrue(Math.abs(average(now) - before) < 0.006, "flashes at " + time);
            before = average(now);
        }
    }

    /** The author, 2026-12-25: a crack comes only from a lightning, never by itself. */
    @Test
    void theStylePagesFrameIsStillUntilALightningHitsIt() throws IOException {
        StrikeEdge edge = new StrikeEdge(UiAccent.STRIKE, shape("style"));
        for (long time = 0; time < 60_000; time += 50) {
            assertStill(edge, time);
        }
        edge.struck(1, 324, 112, 61_000);
        assertStill(edge, 60_999);
        assertTrue(average(paint("style", edge, 61_200)) > 0.0, "the hit does nothing");
        assertStill(edge, 61_000 + FrameWound.LASTS);
    }

    private static void assertStill(StrikeEdge edge, long time) {
        assertEquals(0.0, average(paint("style", edge, time)), "something moves by itself at " + time);
    }

    @Test
    void everyHitCracksItsOwnSpot() {
        for (int i = 0; i < SPOTS.length; i++) {
            int hit = HITS[Math.min(i, HITS.length - 1)];
            assertEquals(0, cracked(SPOTS[i], hit - 1), "spot " + i + " cracks before it is hit");
            assertTrue(cracked(SPOTS[i], hit + 3000) > 50, "spot " + i + " does not crack");
            assertEquals(0, cracked(SPOTS[i], hit + FrameWound.LASTS), "spot " + i + " does not heal");
        }
    }

    /** How much is painted within the length of a crack from a spot. The spots are farther apart than that. */
    private static int cracked(int[] spot, long millis) {
        int[] fills = new int[1];
        EDGES.get("style").onTop((x0, y0, x1, y1, color) -> {
            if (Math.abs(x0 - spot[0]) < 50 && Math.abs(y0 - spot[1]) < 50) {
                fills[0]++;
            }
        }, millis);
        return fills[0];
    }

    @Test
    void theClockMayBeAnything() {
        EDGES.forEach((name, edge) -> {
            paint(name, edge, -12_345L);
            paint(name, edge, Long.MAX_VALUE / 2);
        });
    }

    /** A resource pack can take the picture away. */
    @Test
    void aFrameWithoutAPictureBreaksNothing() {
        paint("ce", new FireEdge(UiAccent.ENERGY, new FrameShape(), GHOST_X), 5000);
        paint("style", struck(new StrikeEdge(UiAccent.STRIKE, new FrameShape())), 5000);
    }
}
