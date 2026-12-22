package com.sorcery.epicfightsorcery.client.book.window;

import java.util.Arrays;
import java.util.Random;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * The Cursed Energy page: the outer edge of the frame burns.
 * <p>
 * How the fire is made: once, for every pixel around the frame, how far it is from the frame for
 * something that rises easily, goes sideways less easily and hardly sinks. Soft random spots climb
 * through that, and a pixel burns where it is near enough to beat the spot it lies in. So the
 * flames lick upwards, tear off and never leave the frame.
 * <p>
 * The flames are worked out {@value #FRAMES_A_SECOND} times a second and only painted in between.
 */
public final class FireEdge implements LivingEdge {

    static final int FRAMES_A_SECOND = 20;
    /** After this time the spots are back where they were. A whole number of frames and of climbs. */
    static final int LOOP_MILLIS = 15_000;

    /** Tunes how far the flames reach from the frame, and the low ones at its foot. */
    private static final double REACH = 6.2;
    private static final double FOOT_REACH = 4.0;
    /** The price of one pixel upwards, sideways and downwards. */
    private static final float UP = 0.42F;
    private static final float SIDEWAYS = 1.0F;
    private static final float DOWN = 2.4F;
    private static final float TOO_FAR = 99.0F;

    /** The torn trace of the Technique tab does not burn, and the tabs burn low. */
    private static final int GHOST_FROM = 146;
    private static final int GHOST_TO = 184;
    private static final int TABS_FROM = 20;

    /** From how much heat on the flame has its outer, middle and inner colour. */
    private static final double[] BEGINS = {0.0, 0.17, 0.42};
    private static final int[] AROUND_ALPHA = {150, 222, 250};
    private static final int[] FOOT_ALPHA = {90, 160, 205};

    private static final int SPARKS = 18;

    private final UiAccent accent;
    private final Flames around;
    private final Flames foot;

    public FireEdge(UiAccent accent, FrameShape shape) {
        this.accent = accent;
        this.around = new Flames(heatAround(shape), REACH, 5L);
        float[] line = field();
        for (int x = 9; x < WindowArea.WIDTH - 9; x++) {
            line[(WindowArea.HEIGHT - WindowArea.AIR + 1) * WindowArea.WIDTH + x] = 0.0F;
        }
        this.foot = new Flames(spread(line), FOOT_REACH, 7L);
    }

    @Override
    public void behind(Canvas canvas, long millis) {
        this.around.draw(canvas, millis, this.accent, AROUND_ALPHA);
        for (int i = 0; i < SPARKS; i++) {
            double way = Backdrop.part(Backdrop.turn(millis, 2200 + i * 311 % 2000) + i * 0.618034);
            int off = (int) Math.round(1.0 + way * 6.0 + Math.sin(way * 9.0 + i) * 1.5);
            int x = i % 2 == 0 ? 8 - off : WindowArea.WIDTH - 9 + off;
            int y = 245 - (int) (Backdrop.part(i * 0.381966) * 170.0 + way * 60.0);
            LivingEdge.dot(canvas, x, y, way < 0.4 ? this.accent.light() : this.accent.base(), 1.0 - way);
        }
    }

    @Override
    public void onTop(Canvas canvas, long millis) {
        this.foot.draw(canvas, millis, this.accent, FOOT_ALPHA);
    }

    @Override
    public void shine(Light light, long millis) {
        // The frame shines where it burns: waves of light climb both sides.
        double time = Backdrop.turn(millis, LOOP_MILLIS) * 2.0 * Math.PI;
        for (int y = WindowArea.PAGE_Y; y < WindowArea.HEIGHT - WindowArea.AIR; y += 2 * STRIP) {
            double wave = 0.5 + 0.3 * Math.sin(y / 9.0 + time * 9.0) + 0.2 * Math.sin(y / 4.0 + time * 14.0);
            light.shine(0, y, 13, y + 2 * STRIP, 0.6 * wave);
            light.shine(WindowArea.WIDTH - 13, y, WindowArea.WIDTH, y + 2 * STRIP, 0.6 * wave);
        }
    }

    private static float[] field() {
        float[] field = new float[WindowArea.WIDTH * WindowArea.HEIGHT];
        Arrays.fill(field, TOO_FAR);
        return field;
    }

    /** How far each pixel around the frame is from it, for heat. */
    private static float[] heatAround(FrameShape shape) {
        float[] heat = field();
        for (int y = 0; y < WindowArea.HEIGHT; y++) {
            for (int x = 0; x < WindowArea.WIDTH; x++) {
                boolean ghost = y < 46 && x >= GHOST_FROM && x < GHOST_TO;
                if (shape.has(x, y) && !ghost) {
                    heat[y * WindowArea.WIDTH + x] = 0.0F;
                }
            }
        }
        spread(heat);
        for (int y = 0; y < WindowArea.HEIGHT; y++) {
            for (int x = 0; x < WindowArea.WIDTH; x++) {
                int at = y * WindowArea.WIDTH + x;
                boolean page = x >= WindowArea.PAGE_X && x < WindowArea.WIDTH - WindowArea.PAGE_X
                        && y >= WindowArea.PAGE_Y && y < WindowArea.HEIGHT - WindowArea.PAGE_X;
                if (page || shape.has(x, y)) {
                    heat[at] = TOO_FAR;
                } else if (y < 46 && x >= TABS_FROM && x < GHOST_TO + 40) {
                    // Low flames on the tabs, none at the ghost, and back to the full height behind it.
                    double nearGhost = x < GHOST_FROM - 4 ? 0.0 : x < GHOST_TO ? 1.0 : 1.0 - (x - GHOST_TO) / 40.0;
                    heat[at] *= (float) (nearGhost == 0.0 ? 2.0 : 1.0 + 9.0 * nearGhost * nearGhost);
                }
            }
        }
        return heat;
    }

    /** Lets the heat run on from the pixels that have it, until nothing gets warmer. */
    private static float[] spread(float[] heat) {
        int width = WindowArea.WIDTH;
        boolean warmer = true;
        while (warmer) {
            warmer = false;
            // Rising heat runs through in one pass from below; the other ways take a few passes.
            for (int y = WindowArea.HEIGHT - 1; y >= 0; y--) {
                for (int x = 0; x < width; x++) {
                    int at = y * width + x;
                    float best = heat[at];
                    best = y + 1 < WindowArea.HEIGHT ? Math.min(best, heat[at + width] + UP) : best;
                    best = x > 0 ? Math.min(best, heat[at - 1] + SIDEWAYS) : best;
                    best = x + 1 < width ? Math.min(best, heat[at + 1] + SIDEWAYS) : best;
                    best = y > 0 ? Math.min(best, heat[at - width] + DOWN) : best;
                    // Farther than any flame reaches is not worth another pass.
                    if (best < heat[at] && best < 2.0 * REACH) {
                        heat[at] = best;
                        warmer = true;
                    }
                }
            }
        }
        return heat;
    }

    /** The flames of one edge. */
    private static final class Flames {

        private final int[] pixels;
        private final double[] distance;
        private final Spots large;
        private final Spots small;
        private final Spots wide;

        /** The rectangles of the frame that was worked out last: x, y, end, level, one after the other. */
        private int[] runs = new int[1024];
        private int runCount;
        private long shown = -1L;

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
            // Climbs in one loop. Together with the height of a spot: about 34, 52 and 9 pixels a second.
            this.large = new Spots(seed, 4, 10, 51);
            this.small = new Spots(seed + 1L, 2, 6, 130);
            this.wide = new Spots(seed + 2L, 26, 30, 5);
        }

        void draw(Canvas canvas, long millis, UiAccent accent, int[] alpha) {
            long frame = Math.floorMod(millis, (long) LOOP_MILLIS) * FRAMES_A_SECOND / 1000L;
            if (frame != this.shown) {
                this.shown = frame;
                this.work(frame * 1000.0 / FRAMES_A_SECOND / LOOP_MILLIS);
            }
            int outer = alpha[0] << 24 | accent.dark();
            int middle = alpha[1] << 24 | accent.base();
            int inner = alpha[2] << 24 | accent.light();
            for (int i = 0; i < this.runCount; i += 4) {
                int level = this.runs[i + 3];
                canvas.fill(this.runs[i], this.runs[i + 1], this.runs[i + 2], this.runs[i + 1] + 1,
                        level == 0 ? outer : level == 1 ? middle : inner);
            }
        }

        /** Which pixels burn at this part of the loop. Neighbours of one colour become one rectangle. */
        private void work(double loop) {
            this.runCount = 0;
            int lastAt = -2;
            int lastLevel = -1;
            for (int i = 0; i < this.pixels.length; i++) {
                int at = this.pixels[i];
                int level = this.level(at % WindowArea.WIDTH, at / WindowArea.WIDTH, this.distance[i], loop);
                boolean goesOn = at == lastAt + 1 && level == lastLevel && at % WindowArea.WIDTH != 0;
                if (level >= 0) {
                    if (goesOn) {
                        this.runs[this.runCount - 2]++;
                    } else {
                        this.add(at % WindowArea.WIDTH, at / WindowArea.WIDTH, level);
                    }
                }
                lastAt = at;
                lastLevel = level;
            }
        }

        private void add(int x, int y, int level) {
            if (this.runCount + 4 > this.runs.length) {
                this.runs = Arrays.copyOf(this.runs, this.runs.length * 2);
            }
            this.runs[this.runCount++] = x;
            this.runs[this.runCount++] = y;
            this.runs[this.runCount++] = x + 1;
            this.runs[this.runCount++] = level;
        }

        private int level(int x, int y, double distance, double loop) {
            double spots = 0.62 * this.large.at(x, y, loop) + 0.38 * this.small.at(x, y, loop);
            // Parts of the edge burn higher than others.
            double fuel = 0.69 + 0.56 * this.wide.at(x, y, loop);
            double heat = fuel - distance - 0.95 * spots;
            int level = -1;
            for (int i = 0; i < BEGINS.length && heat > BEGINS[i]; i++) {
                level = i;
            }
            return level;
        }
    }

    /** Soft random spots that climb, and after a loop are back where they were. */
    private static final class Spots {

        private final int width;
        private final int height;
        private final float[][] spots;

        /** @param climb how many spots it climbs in a loop */
        Spots(long seed, int width, int height, int climb) {
            this.width = width;
            this.height = height;
            this.spots = new float[climb][WindowArea.WIDTH / width + 2];
            Random random = new Random(seed);
            for (float[] row : this.spots) {
                for (int i = 0; i < row.length; i++) {
                    row[i] = random.nextFloat();
                }
            }
        }

        double at(int x, int y, double loop) {
            double down = y / (double) this.height + loop * this.spots.length;
            int upper = (int) Math.floor(down);
            double fall = soft(down - upper);
            int column = x / this.width;
            double along = soft(x % this.width / (double) this.width);
            float[] first = this.spots[Math.floorMod(upper, this.spots.length)];
            float[] second = this.spots[Math.floorMod(upper + 1, this.spots.length)];
            double a = first[column] + (first[column + 1] - first[column]) * along;
            double b = second[column] + (second[column + 1] - second[column]) * along;
            return a + (b - a) * fall;
        }

        private static double soft(double value) {
            return value * value * (3.0 - 2.0 * value);
        }
    }
}
