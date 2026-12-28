package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A name that turns into another one by resonance and then burns quietly: the author's pick of Dec 26. The letters themselves are what
 * trembles and what burns; everything is worked out from their shape, so any name in any language works.
 * <p>
 * It gives plain pictures, row by row, one number per pixel: alpha, red, green, blue. It knows nothing of Minecraft. A page works them
 * out once when it opens and then draws one picture per name and frame.
 * <p>
 * A name has one counter, 0 to {@link #CHANGE}. While the key is on it goes up by one in every tick, while it is off it goes down: the
 * way back is the same change backwards, and a key pressed in between turns round where it is. At the upper end the pictures of
 * {@link #quiet} follow, from 0 on and round again.
 */
final class BurningWord {
    /** The last tick of the change. At 0 the old name stands there untouched. */
    static final int CHANGE = 22;
    /** One round of the quiet fire, in ticks. */
    static final int ROUND = 64;
    /** The room around the letters, which are 8 high. */
    static final int SIDE = 8;
    static final int ABOVE = 10;
    static final int BELOW = 5;
    private static final int LETTERS = 8;

    /** The fire and its flecks stay this low, so that they do not reach the name above when the names are 14 apart. */
    private static final int HIGHEST = 5;

    /** What the name burns in. */
    enum Fire {
        /** The special with Focus: the fire is blue, and so are the letters. */
        FOCUS(DEEP, DARK, BLUE, SKY, ICE),
        /** The ordinary special that is another move in the Zone: only the fire is reddish, the letters stay as they are. */
        ZONE(0x5A1428, 0xB02A34, 0xF0503C, 0xFFB08A, 0xFFB08A);

        private final int deep;
        private final int dark;
        private final int middle;
        private final int bright;
        private final int fleck;

        Fire(int deep, int dark, int middle, int bright, int fleck) {
            this.deep = deep;
            this.dark = dark;
            this.middle = middle;
            this.bright = bright;
            this.fleck = fleck;
        }
    }

    // The colors of the Focus bar (GateArt, FocusRing), dark to light.
    private static final int DEEP = 0x0C295E;
    private static final int DARK = 0x1E55AE;
    private static final int BLUE = 0x2F7BEA;
    private static final int SKY = 0x74C2FF;
    private static final int ICE = 0x9FF4FF;
    private static final int WHITE = 0xFFFFFF;

    // The change, in ticks.
    private static final int TREMBLES = 4;
    private static final double APART = 4;
    private static final double TOGETHER_FROM = 7;
    private static final double TOGETHER = 5;
    private static final int FIRE_FROM = 17;
    /** The change runs from left to right: this many pixels of the name in a tick. */
    private static final double RUNS = 26;
    private static final int PIECE = 3;

    private static final int NOISE = 32;

    private final boolean[] before;
    private final boolean[] after;
    private final int color;
    private final Fire fire;
    private final int width;
    private final int length;
    private final double[] fine;
    private final double[] slow;
    private final double[] holes;
    private final int[] top;
    private final double[] light;
    private final double[] pieceAngle = new double[PIECES];
    private final double[] pieceWay = new double[PIECES];
    private static final int PIECES = 256;
    private final List<Fleck> flecks = new ArrayList<>();
    private final List<Arc> arcs = new ArrayList<>();
    private final List<Arc> changeArcs = new ArrayList<>();

    private int[] rgb;
    private double[] alpha;

    private record Fleck(int column, int born, double side, double speed) {}

    private record Arc(int born, int[] xs, int[] ys) {}

    /**
     * @param before the old name, row by row, 8 rows: true where a letter is
     * @param after  the new name in the same way
     * @param color  the old name's own color
     * @param fire   what the new name burns in
     * @param seed   another number for every name of a page, so that they do not move alike
     */
    BurningWord(boolean[] before, boolean[] after, int color, Fire fire, long seed) {
        this.length = Math.max(before.length, after.length) / LETTERS;
        this.width = this.length + 2 * SIDE;
        this.before = placed(before);
        this.after = placed(after);
        this.color = color;
        this.fire = fire;
        Random random = new Random(seed);
        this.fine = noise(random, 1.6, 1.0);
        this.slow = noise(random, 2.0, 1.6);
        this.holes = noise(random, 1.3, 1.1);
        this.top = tops(this.after);
        this.light = light(this.after);
        for (int i = 0; i < PIECES; i++) {
            this.pieceAngle[i] = random.nextDouble() * 2 * Math.PI;
            this.pieceWay[i] = 3 + 5 * random.nextDouble();
        }
        List<Integer> columns = new ArrayList<>();
        for (int x = 0; x < this.width; x++) {
            if (this.top[x] >= 0) {
                columns.add(x);
            }
        }
        if (columns.isEmpty()) {
            return;
        }
        for (int i = 0; i < 4 + this.length / 6; i++) {
            this.flecks.add(new Fleck(columns.get(random.nextInt(columns.size())), random.nextInt(ROUND), random.nextDouble() * 2 - 1,
                0.25 + 0.2 * random.nextDouble()));
        }
        if (fire == Fire.FOCUS) {
            // The Zone's fire is there all the time, so it is a quieter one.
            this.arc(random, columns, 18, this.arcs);
            this.arc(random, columns, 50, this.arcs);
        }
        for (int tick = 7; tick <= 15; tick += 2) {
            this.arc(random, columns, tick, this.changeArcs);
        }
    }

    int width() {
        return this.width;
    }

    int height() {
        return ABOVE + LETTERS + BELOW;
    }

    // ---- the three kinds of picture ----

    /** The name at this tick of the change, 0 to {@link #CHANGE}. */
    int[] change(int tick) {
        this.clear();
        if (tick <= 0) {
            this.fill(this.before, this.color, 1);
        } else if (tick < TREMBLES) {
            double k = (double) tick / TREMBLES;
            this.outline(this.before, 0, k, false, tick);
            boolean[] letters = new boolean[this.before.length];
            for (int i = 0; i < letters.length; i++) {
                int y = i / this.width;
                int x = i % this.width;
                boolean slips = (y / 2 + tick) % 3 == 0;
                letters[i] = slips ? this.is(this.before, x - (tick % 2 * 2 - 1), y) : this.before[i];
            }
            this.fill(letters, mix(this.color, WHITE, k), 1);
        } else if (tick < FIRE_FROM) {
            this.pieces(this.before, tick, false);
            this.pieces(this.after, tick, true);
            this.arcs(this.changeArcs, tick);
        } else {
            double k = (double) (tick - FIRE_FROM + 1) / (CHANGE - FIRE_FROM + 1);
            this.burn(Math.floorMod(tick - CHANGE, ROUND), k);
        }
        return this.picture();
    }

    /** The new name while it burns: tick 0 to {@link #ROUND} - 1, then from 0 again without a jump. */
    int[] quiet(int tick) {
        this.clear();
        this.burn(tick, 1);
        this.arcs(this.arcs, tick);
        return this.picture();
    }

    /** The new name for a player who wants little motion: it takes the place of the old one at once and stands still. */
    int[] still() {
        this.clear();
        if (this.fire == Fire.ZONE) {
            this.edge();
            this.fill(this.after, this.color, 1);
        } else {
            this.outline(this.after, 0, 1, false, 1);
            this.fill(this.after, mix(ICE, WHITE, 0.6), 1);
        }
        return this.picture();
    }

    /** In place of a fire that is not blue: its color right above the letters. */
    private void edge() {
        for (int x = 0; x < this.width; x++) {
            if (this.top[x] > 0) {
                this.put(x, this.top[x] - 1, this.fire.middle, 1);
            }
        }
    }

    // ---- the resonance ----

    /** A name in pieces that fly apart, or come together out of the air. */
    private void pieces(boolean[] letters, int tick, boolean comes) {
        for (int row = 0; row < LETTERS; row += PIECE) {
            for (int column = 0; column < this.length; column += PIECE) {
                double late = column / RUNS;
                double k = comes ? 1 - (tick - TOGETHER_FROM - late) / TOGETHER : (tick - TREMBLES - late) / APART;
                k = clamp(k);
                if (k >= 1) {
                    continue;
                }
                int piece = (row / PIECE * 61 + column / PIECE) % PIECES;
                double way = Math.pow(k, 1.4) * this.pieceWay[piece];
                int right = (int) Math.round(way * Math.cos(this.pieceAngle[piece]) * 1.2);
                int down = (int) Math.round(way * Math.sin(this.pieceAngle[piece]) * 0.8);
                int shade = k < 0.5 ? mix(WHITE, SKY, 2 * k) : mix(SKY, BLUE, 2 * k - 1);
                for (int y = ABOVE + row; y < Math.min(ABOVE + LETTERS, ABOVE + row + PIECE); y++) {
                    for (int x = SIDE + column; x < Math.min(this.width - SIDE, SIDE + column + PIECE); x++) {
                        if (letters[y * this.width + x]) {
                            this.put(x + right, y + down, shade, 1 - 0.75 * k);
                        }
                    }
                }
            }
        }
    }

    /** The dark edge of the letters, and a second outline that comes off them and falls back. */
    private void outline(boolean[] letters, double wave, double strength, boolean waves, int tick) {
        int[][] ways = {{1, 0}, {0, -1}, {-1, 0}, {0, 1}, {1, -1}, {-1, 1}};
        int[] way = ways[tick / 2 % ways.length];
        for (int y = 0; y < this.height(); y++) {
            for (int x = 0; x < this.width; x++) {
                if (this.near(letters, x, y, 1)) {
                    if (!letters[y * this.width + x]) {
                        this.put(x, y, DEEP, 0.95 * strength);
                        this.put(x, y, DARK, 0.5 * strength);
                    }
                } else if (!waves && tick % 2 == 0 && this.near(letters, x - way[0], y - way[1], 2)) {
                    this.put(x, y, BLUE, 0.45 * strength);
                }
            }
        }
    }

    /** Thin arcs from the top of one letter to the top of another; each is there for four ticks. */
    private void arcs(List<Arc> list, int tick) {
        int[] shades = {WHITE, ICE, SKY, BLUE};
        for (Arc arc : list) {
            int age = tick - arc.born();
            if (age < 0 || age >= shades.length) {
                continue;
            }
            for (int i = 0; i < arc.xs().length; i++) {
                int from = i == 0 ? arc.ys()[0] : Math.min(arc.ys()[i], arc.ys()[i - 1] + Integer.signum(arc.ys()[i] - arc.ys()[i - 1]));
                int to = i == 0 ? from : Math.max(arc.ys()[i], arc.ys()[i - 1] + Integer.signum(arc.ys()[i] - arc.ys()[i - 1]));
                for (int y = from; y <= to; y++) {
                    this.put(arc.xs()[i], y, shades[age], age < 3 ? 1 : 0.7);
                }
            }
        }
    }

    private void arc(Random random, List<Integer> columns, int born, List<Arc> list) {
        int first = columns.get(random.nextInt(columns.size()));
        List<Integer> others = columns.stream().filter(x -> Math.abs(x - first) >= 6 && Math.abs(x - first) <= 17).toList();
        if (others.isEmpty()) {
            return;
        }
        int second = others.get(random.nextInt(others.size()));
        int from = Math.min(first, second);
        int to = Math.max(first, second);
        double lift = 1.5 + random.nextDouble() * 2.5;
        int[] xs = new int[to - from + 1];
        int[] ys = new int[xs.length];
        int shake = 0;
        for (int i = 0; i < xs.length; i++) {
            double way = (double) i / (xs.length - 1);
            shake = Math.clamp(shake + random.nextInt(3) - 1, -1, 1);
            boolean end = i == 0 || i == xs.length - 1;
            xs[i] = from + i;
            ys[i] = (int) Math.round(this.top[from] * (1 - way) + this.top[to] * way - 1 - lift * Math.sin(Math.PI * way)) + (end ? 0 : shake);
        }
        list.add(new Arc(born, xs, ys));
    }

    // ---- the quiet fire ----

    private void burn(int tick, double strength) {
        double turn = 2 * Math.PI * tick / ROUND;
        // White letters would drown in a glow that blue ones need.
        double glow = this.fire == Fire.ZONE ? 0.35 : 0.8;
        for (int i = 0; i < this.light.length; i++) {
            this.put(i % this.width, i / this.width, this.fire.dark, this.light[i] * (0.55 + 0.1 * Math.sin(4 * turn)) * glow * strength);
        }
        for (int x = 0; x < this.width; x++) {
            for (int up = HIGHEST - 1; up >= 0; up--) {
                this.thread(x, up, tick, turn, strength);
            }
        }
        for (Fleck fleck : this.flecks) {
            int age = Math.floorMod(tick - fleck.born(), ROUND);
            double rise = 2 + fleck.speed() * age;
            if (age < 12 && rise <= HIGHEST + 0.5) {
                int x = (int) Math.round(fleck.column() + fleck.side() * age * 0.2);
                this.put(x, (int) Math.round(this.top[fleck.column()] - rise), age < 4 ? this.fire.fleck : age < 8 ? this.fire.bright : this.fire.middle, (1 - age / 14.0) * strength);
            }
        }
        // The wave of the resonance goes on through the word, once in a round.
        double wave = (double) tick / ROUND * (this.length + 44) - 14 + SIDE;
        for (int y = 0; y < this.height(); y++) {
            for (int x = 0; x < this.width; x++) {
                double bright = Math.exp(-Math.pow((x - wave + (y - ABOVE) * 0.5) / 4.5, 2));
                int i = y * this.width + x;
                if (this.fire == Fire.ZONE) {
                    if (this.after[i]) {
                        this.put(x, y, this.color, 1);
                    }
                } else if (this.after[i]) {
                    double heat = clamp(0.25 + 0.95 * this.slow[this.at(tick + y / 2, x)] - 0.07 * (y - ABOVE));
                    this.put(x, y, mix(mix(ICE, WHITE, heat), WHITE, 0.9 * bright * strength), 1);
                } else if (y >= ABOVE && this.near(this.after, x, y, 1)) {
                    this.put(x, y, BLUE, Math.clamp(bright - 0.2, 0.0, 0.6) * strength);
                }
            }
        }
    }

    /** One pixel of the thread of fire over a column of a letter: it grows, bends, tears near its tip and is gone. */
    private void thread(int x, int up, int tick, double turn, double strength) {
        double bend = 0.22 * up * Math.sin(2 * turn + x * 0.19) + 0.3 * up * (this.slow[this.at(tick / 2 - up, x)] - 0.5);
        int root = x - (int) Math.round(bend);
        if (root < 0 || root >= this.width || this.top[root] < 0) {
            return;
        }
        double grows = 0.55 * this.fine[this.at(tick / 2, root)] + 0.6 * this.slow[this.at(tick / 2 + 7, root)];
        double high = Math.min(HIGHEST, 1.3 + 7 * Math.pow(grows, 2.1)) * strength;
        int y = this.top[root] - 1 - up;
        if (up >= high || y < 0 || this.after[y * this.width + x]) {
            return;
        }
        double part = up / high;
        if (part > 0.45 && this.holes[this.at(y + tick, x)] > 0.92 - 0.45 * part) {
            return;
        }
        boolean between = y >= ABOVE && this.near(this.after, x, y, 1);
        int shade = between ? this.fire.deep : part < 0.16 && !this.near(this.after, x, y, 1) ? this.fire.bright : part < 0.45 ? this.fire.middle : part < 0.75 ? this.fire.dark : this.fire.deep;
        this.put(x, y, shade, between ? 0.8 : part < 0.75 ? 1 : 0.85);
    }

    // ---- the shape of the letters ----

    private boolean[] placed(boolean[] letters) {
        int wide = letters.length / LETTERS;
        boolean[] placed = new boolean[this.width * this.height()];
        for (int i = 0; i < letters.length; i++) {
            placed[(ABOVE + i / wide) * this.width + SIDE + i % wide] = letters[i];
        }
        return placed;
    }

    /** The highest pixel of a letter in each column, or -1. */
    private int[] tops(boolean[] letters) {
        int[] tops = new int[this.width];
        for (int x = 0; x < this.width; x++) {
            tops[x] = -1;
            for (int y = this.height() - 1; y >= 0; y--) {
                if (letters[y * this.width + x]) {
                    tops[x] = y;
                }
            }
        }
        return tops;
    }

    /** The light around the letters: their shape, washed out twice. */
    private double[] light(boolean[] letters) {
        double[] now = new double[letters.length];
        for (int i = 0; i < now.length; i++) {
            now[i] = letters[i] ? 1 : 0;
        }
        for (int pass = 0; pass < 2; pass++) {
            double[] next = new double[now.length];
            for (int y = 1; y < this.height() - 1; y++) {
                for (int x = 1; x < this.width - 1; x++) {
                    int i = y * this.width + x;
                    next[i] = Math.min(1, (now[i] + now[i - 1] + now[i + 1] + now[i - this.width] + now[i + this.width]) / 3.2);
                }
            }
            now = next;
        }
        return now;
    }

    private boolean is(boolean[] letters, int x, int y) {
        return x >= 0 && x < this.width && y >= 0 && y < this.height() && letters[y * this.width + x];
    }

    private boolean near(boolean[] letters, int x, int y, int reach) {
        for (int down = -reach; down <= reach; down++) {
            for (int right = -reach; right <= reach; right++) {
                if (this.is(letters, x + right, y + down)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---- numbers that look like chance but repeat ----

    private int at(int row, int x) {
        return Math.floorMod(row, NOISE) * this.width + x;
    }

    /** Soft hills between 0 and 1 that repeat after {@link #NOISE} rows and after the width. */
    private double[] noise(Random random, double softDown, double softAcross) {
        double[] rough = new double[NOISE * this.width];
        for (int i = 0; i < rough.length; i++) {
            rough[i] = random.nextDouble();
        }
        double[] soft = soften(soften(rough, softDown, true), softAcross, false);
        double mean = 0;
        double spread = 0;
        for (double value : soft) {
            mean += value / soft.length;
        }
        for (double value : soft) {
            spread += (value - mean) * (value - mean) / soft.length;
        }
        for (int i = 0; i < soft.length; i++) {
            soft[i] = clamp(0.5 + 0.28 * (soft[i] - mean) / Math.sqrt(spread));
        }
        return soft;
    }

    private double[] soften(double[] from, double soft, boolean down) {
        double[] to = new double[from.length];
        for (int i = 0; i < from.length; i++) {
            double sum = 0;
            double weights = 0;
            for (int step = -5; step <= 5; step++) {
                double weight = Math.exp(-0.5 * step * step / (soft * soft));
                int y = down ? i / this.width + step : i / this.width;
                int x = down ? i % this.width : Math.floorMod(i % this.width + step, this.width);
                sum += weight * from[this.at(y, x)];
                weights += weight;
            }
            to[i] = sum / weights;
        }
        return to;
    }

    // ---- painting ----

    private void clear() {
        this.rgb = new int[this.width * this.height()];
        this.alpha = new double[this.rgb.length];
    }

    private void fill(boolean[] letters, int shade, double opacity) {
        for (int i = 0; i < letters.length; i++) {
            if (letters[i]) {
                this.put(i % this.width, i / this.width, shade, opacity);
            }
        }
    }

    /** Lays a color over what is there. */
    private void put(int x, int y, int shade, double opacity) {
        if (x < 0 || x >= this.width || y < 0 || y >= this.height() || opacity <= 0) {
            return;
        }
        int i = y * this.width + x;
        double both = opacity + this.alpha[i] * (1 - opacity);
        this.rgb[i] = mix(this.rgb[i], shade, opacity / both);
        this.alpha[i] = both;
    }

    private int[] picture() {
        int[] picture = new int[this.rgb.length];
        for (int i = 0; i < picture.length; i++) {
            picture[i] = (int) Math.round(255 * this.alpha[i]) << 24 | this.rgb[i];
        }
        return picture;
    }

    private static int mix(int from, int to, double part) {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255;
            int b = to >> shift & 255;
            mixed |= (int) Math.round(a + (b - a) * part) << shift;
        }
        return mixed;
    }

    private static double clamp(double value) {
        return Math.clamp(value, 0.0, 1.0);
    }
}
