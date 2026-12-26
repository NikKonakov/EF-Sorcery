package com.sorcery.epicfightsorcery.client.book.window;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * The flames of one burning edge. For every pixel near the edge it knows how far that is, and it
 * burns where the pixel is near enough to beat the random spot that is climbing past.
 * <p>
 * The flames are worked out {@value #FRAMES_A_SECOND} times a second and only painted in between.
 */
final class Flames {

    static final int FRAMES_A_SECOND = 20;
    /** After this time the spots are back where they were. A whole number of frames and of climbs. */
    static final int LOOP_MILLIS = 15_000;

    /** From how much heat on a flame has its outer, middle and inner colour. */
    private static final double[] BEGINS = {0.0, 0.17, 0.42};
    private static final int NONE = -1;

    /** The pixels that can burn, counted row by row, and how far each is from the edge: 1 is as far as the flames reach. */
    private final int[] pixels;
    private final double[] distance;

    private final ClimbingSpots large;
    private final ClimbingSpots small;
    private final ClimbingSpots wide;

    /** The flames that were worked out last, and for which frame of the loop. */
    private final List<Run> runs = new ArrayList<>();
    private long shown = -1L;

    /** Neighbouring pixels of one colour in a row: one rectangle. */
    private record Run(int x, int y, int end, int level) {
    }

    /**
     * @param heat  for each pixel of the window how far it is from the edge; 0 for the edge itself
     * @param reach how far the flames reach
     */
    Flames(float[] heat, double reach, long seed) {
        int[] near = new int[heat.length];
        int count = 0;
        for (int at = 0; at < heat.length; at++) {
            if (heat[at] > 0.0F && heat[at] < reach * 1.25) {
                near[count++] = at;
            }
        }
        this.pixels = Arrays.copyOf(near, count);
        this.distance = Arrays.stream(this.pixels).mapToDouble(at -> heat[at] / reach).toArray();
        // The last number is how many spots climb by in one loop: about 34, 52 and 10 pixels a second.
        this.large = new ClimbingSpots(seed, 4, 10, 51);
        this.small = new ClimbingSpots(seed + 1L, 2, 6, 130);
        this.wide = new ClimbingSpots(seed + 2L, 26, 30, 5);
    }

    /** @param alpha the opacity of the outer, the middle and the inner colour, 0 to 255 */
    void draw(Canvas canvas, long millis, UiAccent accent, int[] alpha) {
        long frame = Math.floorMod(millis, (long) LOOP_MILLIS) * FRAMES_A_SECOND / 1000L;
        if (frame != this.shown) {
            this.shown = frame;
            this.work(frame * 1000.0 / FRAMES_A_SECOND / LOOP_MILLIS);
        }
        int[] colors = {alpha[0] << 24 | accent.dark(), alpha[1] << 24 | accent.base(), alpha[2] << 24 | accent.light()};
        for (Run run : this.runs) {
            canvas.fill(run.x(), run.y(), run.end(), run.y() + 1, colors[run.level()]);
        }
    }

    /** Works out which pixels burn at this part of the loop, 0 to 1. */
    private void work(double loop) {
        this.runs.clear();
        int startX = 0;
        int level = NONE;
        for (int i = 0; i < this.pixels.length; i++) {
            int x = this.pixels[i] % WindowArea.WIDTH;
            int y = this.pixels[i] / WindowArea.WIDTH;
            int here = this.level(x, y, this.distance[i], loop);
            boolean follows = i > 0 && x > 0 && this.pixels[i - 1] == this.pixels[i] - 1;
            if (!follows || here != level) {
                this.endRun(i - 1, startX, level);
                startX = x;
                level = here;
            }
        }
        this.endRun(this.pixels.length - 1, startX, level);
    }

    /** Keeps the run whose last pixel is this one, if it burns. */
    private void endRun(int last, int startX, int level) {
        if (level != NONE) {
            int at = this.pixels[last];
            this.runs.add(new Run(startX, at / WindowArea.WIDTH, at % WindowArea.WIDTH + 1, level));
        }
    }

    private int level(int x, int y, double distance, double loop) {
        double spots = 0.62 * this.large.at(x, y, loop) + 0.38 * this.small.at(x, y, loop);
        // Parts of the edge burn higher than others.
        double fuel = 0.69 + 0.56 * this.wide.at(x, y, loop);
        double heat = fuel - distance - 0.95 * spots;
        int level = NONE;
        for (int i = 0; i < BEGINS.length && heat > BEGINS[i]; i++) {
            level = i;
        }
        return level;
    }
}
