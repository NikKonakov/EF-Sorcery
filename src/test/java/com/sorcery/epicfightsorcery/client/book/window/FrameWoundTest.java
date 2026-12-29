package com.sorcery.epicfightsorcery.client.book.window;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Hits a frame of twelve pixels and looks which of them crack, and how they heal. */
class FrameWoundTest {

    private static final FrameShape FRAME = new FrameShape();
    static {
        for (int y = 34; y < 250; y++) {
            for (int x = 10; x < 330; x++) {
                // The page counts as solid here, as the rule under the title does in the real picture: it must not crack all the same.
                FRAME.add(x, y);
            }
        }
    }

    /** The left beam, the foot, a corner, and the beam below the torn tab. */
    private static final int[][] SPOTS = {{16, 120}, {230, 244}, {324, 244}, {162, 40}};

    /** The cracked pixels: those that are nearly black. */
    private static Set<Integer> gap(FrameWound wound, long since) {
        Set<Integer> gap = new HashSet<>();
        wound.draw((x0, y0, x1, y1, color) -> {
            assertTrue(FRAME.has(x0, y0) && !WindowArea.inPage(x0, y0) && !WindowArea.onRope(x0, y0),
                    "cracks at " + x0 + ", " + y0 + ", which is not the bare frame");
            assertTrue(x1 == x0 + 1 && y1 == y0 + 1);
            if ((color & 0xFFFFFF) < 0x101010) {
                gap.add(y0 * WindowArea.WIDTH + x0);
            }
        }, since);
        return gap;
    }

    private static double away(int at, int[] spot) {
        return Math.hypot(at % WindowArea.WIDTH - spot[0], at / WindowArea.WIDTH - spot[1]);
    }

    @Test
    void smallCracksRunOutFromTheSpotThatWasHit() {
        for (int seed = 0; seed < 200; seed++) {
            int[] spot = SPOTS[seed % SPOTS.length];
            Set<Integer> gap = gap(new FrameWound(seed, spot[0], spot[1], FRAME), 1000);
            assertTrue(gap.contains(spot[1] * WindowArea.WIDTH + spot[0]), "seed " + seed + ": the spot itself is whole");
            assertTrue(gap.size() > 25 && gap.size() < 170, "seed " + seed + ": " + gap.size() + " pixels");
            assertTrue(gap.stream().allMatch(at -> away(at, spot) < 36), "seed " + seed + " reaches too far");
        }
    }

    /** The rope is wider than the beam, so in the picture its rows are those that stand out to the side. */
    @Test
    void theRopeIsWhereThePictureHasIt() throws IOException {
        try (InputStream file = FrameWoundTest.class.getResourceAsStream("/assets/epicfight_sorcery/textures/gui/book/window_style.png")) {
            BufferedImage picture = ImageIO.read(file);
            for (int x : new int[] {9, 330}) {
                int rope = 0;
                for (int y = 50; y < 235; y++) {
                    if (picture.getRGB(x, y) >>> 24 != 0) {
                        assertTrue(WindowArea.onRope(x, y), "rope at " + x + ", " + y);
                        rope++;
                    }
                }
                assertTrue(rope > 10, "the picture has no rope at " + x);
            }
        }
    }

    @Test
    void noTwoAreAlike() {
        Set<Set<Integer>> shapes = new HashSet<>();
        for (int seed = 0; seed < 50; seed++) {
            shapes.add(gap(new FrameWound(seed, 16, 120, FRAME), 1000));
        }
        assertEquals(50, shapes.size());
    }

    /** They close from the tips to the spot. Nothing that has closed opens again. */
    @Test
    void theyHealFromTheTipsToTheSpot() {
        for (int seed = 0; seed < 40; seed++) {
            int[] spot = SPOTS[seed % SPOTS.length];
            FrameWound wound = new FrameWound(seed, spot[0], spot[1], FRAME);
            Set<Integer> before = gap(wound, 1000);
            assertEquals(before, gap(wound, FrameWound.WHOLE - 1), "it heals too early");
            double full = before.stream().mapToDouble(at -> away(at, spot)).max().orElseThrow();
            for (int part = 1; part <= 10; part++) {
                Set<Integer> now = gap(wound, FrameWound.WHOLE + FrameWound.HEALS * part / 10);
                assertTrue(before.containsAll(now) && now.size() < before.size(), "seed " + seed + ": no healing in tenth " + part);
                double reach = now.stream().mapToDouble(at -> away(at, spot)).max().orElse(0.0);
                assertTrue(reach <= full * (1.0 - part / 10.0) + 5.0, "seed " + seed + ": still open " + Math.round(reach) + " pixels away in tenth " + part);
                before = now;
            }
            assertTrue(before.isEmpty());
        }
    }

    @Test
    void nothingIsThereBeforeAndAfter() {
        FrameWound wound = new FrameWound(1, 16, 120, FRAME);
        for (long since : new long[] {Long.MIN_VALUE, -1, FrameWound.LASTS, Long.MAX_VALUE}) {
            wound.draw((x0, y0, x1, y1, color) -> fail("something is painted at " + since), since);
        }
    }
}
