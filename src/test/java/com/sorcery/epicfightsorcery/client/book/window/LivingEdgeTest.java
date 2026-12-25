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

import com.sorcery.epicfightsorcery.client.book.backdrop.TrialsLight;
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
        EDGES.put("style", new StrikeEdge(UiAccent.STRIKE, shape("style"), () -> false));
        EDGES.put("feats", new EmberEdge(UiAccent.DEEDS, millis -> TrialsLight.NONE));
        for (String page : EDGES.keySet()) {
            BufferedImage picture = picture("window_" + page + "_light");
            double[] answers = new double[WIDTH * HEIGHT];
            for (int i = 0; i < answers.length; i++) {
                answers[i] = (picture.getRGB(i % WIDTH, i / WIDTH) >>> 24) / 255.0;
            }
            ANSWERS.put(page, answers);
        }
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
                // The blow on the Style page is a short light on one spot. It may be seen, but not light the window up.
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

    /** On the Trials page a finished branch lights the frame on its side. */
    @Test
    void aFinishedBranchLightsItsSideOfTheFrame() {
        double[] dark = paint("feats", EDGES.get("feats"), 900);
        double[] left = paint("feats", new EmberEdge(UiAccent.DEEDS, millis -> TrialsLight.of(1.0, 1.0, 0.0, false)), 900);
        double[] unfinished = paint("feats", new EmberEdge(UiAccent.DEEDS, millis -> TrialsLight.of(1.0, 2.0 / 3.0, 0.0, false)), 900);
        assertArrayEquals(dark, unfinished, "the frame waits until the branch is finished");
        double[] all = paint("feats", new EmberEdge(UiAccent.DEEDS, millis -> TrialsLight.of(1.0, 1.0, 1.0, true)), 900);
        int half = WIDTH / 2;
        assertTrue(total(left, 0, 60, 14, 200) > 1.5 * total(dark, 0, 60, 14, 200), "the left side stays dark");
        assertEquals(total(dark, half, 0, WIDTH, HEIGHT), total(left, half, 0, WIDTH, HEIGHT), 1.0E-6, "the right side stays as it was");
        assertTrue(total(all, WIDTH - 14, 60, WIDTH, 200) > 1.5 * total(dark, WIDTH - 14, 60, WIDTH, 200), "the right side stays dark");
    }

    @Test
    void aPlayerWhoWantsFewerFlashesSeesNoBurst() throws IOException {
        LivingEdge calm = new StrikeEdge(UiAccent.STRIKE, shape("style"), () -> true);
        for (long time = 0; time < 3L * StrikeEdge.BLOW_EVERY; time += 40) {
            calm.behind((x0, y0, x1, y1, color) -> fail("a burst"), time);
        }
        double[] most = new double[2];
        long blow = StrikeEdge.ECHO_AT + 60;
        calm.shine((x0, y0, x1, y1, strength) -> most[0] = Math.max(most[0], strength), blow);
        EDGES.get("style").shine((x0, y0, x1, y1, strength) -> most[1] = Math.max(most[1], strength), blow);
        assertTrue(most[0] < 0.7 * most[1], "calm " + most[0] + ", usual " + most[1]);
    }

    @Test
    void everyBlowLeavesACrack() {
        for (int blow = 0; blow < 3; blow++) {
            int[] spot = StrikeEdge.SPOTS[blow];
            long turn = (long) blow * StrikeEdge.BLOW_EVERY;
            int before = cracked(spot, turn + StrikeEdge.BLOW_AT);
            int after = cracked(spot, turn + 3000);
            assertEquals(0, before, "blow " + blow + " has not landed yet");
            // Each pixel of a crack is painted twice: the light and the dark lip beside it.
            assertTrue(after > 120, "after blow " + blow + " only " + after + " fills near its spot");
        }
    }

    /** How much is painted within the length of a crack from a spot. The three spots are farther apart than that. */
    private static int cracked(int[] spot, long millis) {
        int[] fills = new int[1];
        EDGES.get("style").onTop((x0, y0, x1, y1, color) -> {
            if (Math.abs(x0 - spot[0]) < 60 && Math.abs(y0 - spot[1]) < 60) {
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
        paint("style", new StrikeEdge(UiAccent.STRIKE, new FrameShape(), () -> false), 5000);
    }
}
