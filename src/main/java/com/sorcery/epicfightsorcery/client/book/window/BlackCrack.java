package com.sorcery.epicfightsorcery.client.book.window;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * A black lightning with a red edge: it breaks out of the "???" step of the Style page, strikes one
 * or two parts of the book and fades. A hint at what may stand at that step one day, nothing more.
 * <p>
 * No two are alike (the author, 2026-12-23): the way, the side branches, the splinters where it hits
 * and how long it stays are rolled anew from the seed. It opens fast and fades evenly, and it keeps
 * one shape while it is there, so it does not flicker. Its pixels are laid out once, when it is made.
 * <p>
 * No Minecraft classes. Coordinates are those of the window's picture ({@link WindowArea}).
 * {@code client/book/CrackView} decides when one comes and what it strikes.
 */
public final class BlackCrack {

    /** What a struck part is. */
    public enum Kind {
        /** A step of the diagram: its tile is drawn over the lightning, so the splinters must reach out from behind it. */
        STEP,
        /** The frame around the page: it keeps a {@link FrameWound}. */
        FRAME,
        /** A tab, the eye, the book in the title. */
        OTHER
    }

    /** A part of the book that is struck. */
    public record End(int x, int y, Kind kind) {
    }

    /** @param after how many milliseconds after its beginning the lightning gets there */
    public record Hit(End end, int after) {
    }

    /**
     * What one lightning does.
     *
     * @param seed    rolls everything that is left to chance
     * @param x       where it breaks out
     * @param y       the same
     * @param first   what it strikes
     * @param second  the other part it strikes, or null
     * @param onwards true when it jumps on from the first part to the second, false when it forks on its way
     */
    public record Strike(long seed, int x, int y, End first, End second, boolean onwards) {
    }

    /** From the outside in: a glow, the red edge, and the black. Each is one pixel further in than the one before. */
    private static final int[] COLORS = {0x8A0C22, 0xD81E3A, 0x000000};
    private static final double[] STRENGTHS = {0.35, 0.90, 1.0};

    /** Milliseconds: the longest any lightning is on the screen. */
    static final int LONGEST = 1400;

    /** A way is bent in its middle again and again, until its pieces are this short. */
    private static final double PIECE = 7.0;
    /** How far the ways keep from the edge of the page, so that they do not run along the frame. */
    private static final int MARGIN = 4;

    /**
     * One pixel of the lightning.
     *
     * @param layer its place in {@link #COLORS}
     * @param step  how many pixels lie between it and the start, along the lightning. They open in this order
     */
    private record Pixel(int x, int y, int layer, int step) {
    }

    private record Point(double x, double y) {
    }

    private final Random random;
    private final FrameShape frame;
    private final List<Pixel> onPage = new ArrayList<>();
    private final List<Pixel> onFrame = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private final int farthest;
    private final int opens;
    private final int fades;
    private final int lasts;

    /** Only while it is laid out: for each pixel of the window 0, or its layer plus 1, and its step. */
    private int[] layers = new int[WindowArea.WIDTH * WindowArea.HEIGHT];
    private int[] steps = new int[WindowArea.WIDTH * WindowArea.HEIGHT];

    /** @param frame which pixels outside the page belong to the frame and the tabs. Beside them, in the air, nothing cracks */
    public BlackCrack(Strike strike, FrameShape frame) {
        this.random = new Random(strike.seed());
        this.frame = frame;
        Point start = new Point(strike.x(), strike.y());
        Point first = new Point(strike.first().x(), strike.first().y());

        // A few short ones around the start: it breaks out of the step.
        int roots = 2 + this.random.nextInt(3);
        double turned = this.random.nextDouble();
        for (int i = 0; i < roots; i++) {
            double heading = (i + turned + 0.5 * this.random.nextDouble()) / roots * 2.0 * Math.PI;
            this.splinter(start.x(), start.y(), heading, 0, 16 + this.random.nextInt(18), 1);
        }
        List<Point> way = this.bend(start, first);
        int length = this.lightning(way, 0, 3);
        this.hit(strike.first(), length);
        int secondLength = 0;
        if (strike.second() != null) {
            Point second = new Point(strike.second().x(), strike.second().y());
            int from = strike.onwards() ? length : length / 4 + this.random.nextInt(length / 3 + 1);
            secondLength = this.lightning(this.bend(strike.onwards() ? first : at(way, from), second), from, 2);
            this.hit(strike.second(), secondLength);
        }

        int last = 1;
        for (int at = 0; at < this.layers.length; at++) {
            if (this.layers[at] > 0) {
                int x = at % WindowArea.WIDTH;
                int y = at / WindowArea.WIDTH;
                (WindowArea.inPage(x, y) ? this.onPage : this.onFrame).add(new Pixel(x, y, this.layers[at] - 1, this.steps[at]));
                last = Math.max(last, this.steps[at]);
            }
        }
        this.layers = null;
        this.steps = null;
        this.farthest = last;
        this.opens = 90 + this.random.nextInt(90) + (strike.onwards() ? 90 : 0);
        this.hits.add(new Hit(strike.first(), length * this.opens / last));
        if (strike.second() != null) {
            this.hits.add(new Hit(strike.second(), secondLength * this.opens / last));
        }
        this.fades = this.opens + 220 + this.random.nextInt(200);
        this.lasts = Math.min(LONGEST, this.fades + 500 + this.random.nextInt(280));
    }

    /**
     * A jagged way between two points: the middle of a line is pushed aside, and so are the middles
     * of its two halves, down to short pieces. It always arrives, and it stays on the page until it
     * leaves for the frame.
     */
    private List<Point> bend(Point from, Point to) {
        List<Point> way = new ArrayList<>();
        way.add(from);
        this.bend(from, to, 0.15 + 0.12 * this.random.nextDouble(), way);
        return way;
    }

    private void bend(Point from, Point to, double rough, List<Point> way) {
        double length = Math.hypot(to.x() - from.x(), to.y() - from.y());
        if (length <= PIECE) {
            way.add(to);
            return;
        }
        double aside = (2.0 * this.random.nextDouble() - 1.0) * rough * length;
        Point middle = new Point(
                Math.clamp((from.x() + to.x()) / 2.0 - (to.y() - from.y()) / length * aside,
                        WindowArea.PAGE_X + MARGIN, WindowArea.PAGE_RIGHT - MARGIN),
                Math.clamp((from.y() + to.y()) / 2.0 + (to.x() - from.x()) / length * aside,
                        WindowArea.PAGE_Y + MARGIN, WindowArea.PAGE_BOTTOM - MARGIN));
        if (Math.hypot(middle.x() - from.x(), middle.y() - from.y()) >= length
                || Math.hypot(to.x() - middle.x(), to.y() - middle.y()) >= length) {
            way.add(to); // a piece outside the page: its middle is pulled back to the page's edge, and it would never get shorter
            return;
        }
        this.bend(from, middle, rough, way);
        this.bend(middle, to, rough, way);
    }

    /** Where a way is after so many pixels. */
    private static Point at(List<Point> way, int pixels) {
        double left = pixels;
        for (int i = 1; i < way.size(); i++) {
            Point from = way.get(i - 1);
            Point to = way.get(i);
            double length = Math.hypot(to.x() - from.x(), to.y() - from.y());
            if (left <= length) {
                double part = left / Math.max(length, 1.0E-6);
                return new Point(from.x() + (to.x() - from.x()) * part, from.y() + (to.y() - from.y()) * part);
            }
            left -= length;
        }
        return way.getLast();
    }

    /**
     * Lays out a way with its side branches.
     *
     * @param before how many pixels of the lightning lead to its beginning
     * @param width  how wide the black is at its beginning; the last third is a pixel thinner
     * @return how many pixels lead to its end
     */
    private int lightning(List<Point> way, int before, int width) {
        double length = 0.0;
        for (int i = 1; i < way.size(); i++) {
            length += Math.hypot(way.get(i).x() - way.get(i - 1).x(), way.get(i).y() - way.get(i - 1).y());
        }
        int nextBranch = 10 + this.random.nextInt(24);
        int done = 0;
        for (int i = 1; i < way.size(); i++) {
            Point from = way.get(i - 1);
            Point to = way.get(i);
            double heading = Math.atan2(to.y() - from.y(), to.x() - from.x());
            int pieces = Math.max(1, (int) Math.ceil(Math.hypot(to.x() - from.x(), to.y() - from.y())));
            for (int piece = 0; piece < pieces; piece++, done++) {
                double part = piece / (double) pieces;
                double x = from.x() + (to.x() - from.x()) * part;
                double y = from.y() + (to.y() - from.y()) * part;
                this.dab(x, y, done > length * 0.66 ? width - 1 : width, before + done);
                if (--nextBranch == 0) {
                    nextBranch = 14 + this.random.nextInt(34);
                    double aside = (0.5 + 0.7 * this.random.nextDouble()) * (this.random.nextBoolean() ? 1.0 : -1.0);
                    this.splinter(x, y, heading + aside, before + done, 12 + this.random.nextInt(30), 1);
                }
            }
        }
        return before + done;
    }

    /** The struck part: splinters all around the place. */
    private void hit(End end, int before) {
        int rays = 5 + this.random.nextInt(4);
        double turned = this.random.nextDouble();
        for (int i = 0; i < rays; i++) {
            double heading = (i + turned + 0.6 * this.random.nextDouble()) / rays * 2.0 * Math.PI;
            this.splinter(end.x(), end.y(), heading, before, (end.kind() == Kind.STEP ? 18 : 7) + this.random.nextInt(9), 0);
        }
    }

    /**
     * A short side branch that wanders.
     *
     * @param forks how many times a branch of a branch may leave from it
     */
    private void splinter(double x, double y, double heading, int before, int length, int forks) {
        double angle = heading;
        int straight = 0;
        for (int step = 0; step < length; step++) {
            if (straight-- == 0) {
                straight = 3 + this.random.nextInt(7);
                angle = heading + (this.random.nextDouble() - 0.5) * 1.6;
                if (forks > 0 && step > 4 && this.random.nextInt(3) == 0) {
                    this.splinter(x, y, angle + (this.random.nextBoolean() ? 0.9 : -0.9), before + step, length / 2, forks - 1);
                }
            }
            this.dab(x, y, step < length / 3 ? 2 : 1, before + step);
            x += Math.cos(angle);
            y += Math.sin(angle);
        }
    }

    /** One pixel of a line, with its edge and its glow around it. */
    private void dab(double x, double y, int width, int step) {
        for (int layer = 0; layer < COLORS.length; layer++) {
            int around = COLORS.length - 1 - layer;
            this.square((int) Math.floor(x) - width / 2 - around, (int) Math.floor(y) - width / 2 - around,
                    width + 2 * around, layer, step);
        }
    }

    /**
     * Gives the pixels of a square to a layer. A pixel belongs to the innermost layer that touches it
     * and to no other. Were it painted once for each square that covers it, the see-through colours
     * would add up, and the crack would stay dark to the end and then snap off instead of fading.
     */
    private void square(int left, int top, int size, int layer, int step) {
        for (int y = top; y < top + size; y++) {
            for (int x = left; x < left + size; x++) {
                if (!WindowArea.inPage(x, y) && !this.frame.has(x, y)) {
                    continue; // in the air beside the window, or outside its picture
                }
                int at = y * WindowArea.WIDTH + x;
                if (layer + 1 > this.layers[at]) {
                    this.layers[at] = layer + 1;
                    this.steps[at] = step;
                } else if (layer + 1 == this.layers[at]) {
                    this.steps[at] = Math.min(this.steps[at], step);
                }
            }
        }
    }

    /** The struck parts, one or two. */
    public List<Hit> hits() {
        return List.copyOf(this.hits);
    }

    /** How many milliseconds it is on the screen. */
    public int lasts() {
        return this.lasts;
    }

    /** The part on the page. Draw it before the steps and the texts, so that it covers none of them. @param since milliseconds since it began */
    public void drawOnPage(Canvas canvas, long since) {
        this.draw(this.onPage, canvas, since);
    }

    /** The part on the frame and the tabs. Draw it after them. */
    public void drawOnFrame(Canvas canvas, long since) {
        this.draw(this.onFrame, canvas, since);
    }

    private void draw(List<Pixel> pixels, Canvas canvas, long since) {
        if (since < 0 || since >= this.lasts) {
            return;
        }
        double open = since * this.farthest / (double) this.opens;
        double strength = since < this.fades ? 1.0 : 1.0 - (since - this.fades) / (double) (this.lasts - this.fades);
        for (Pixel pixel : pixels) {
            if (pixel.step() <= open) {
                int alpha = (int) Math.round(STRENGTHS[pixel.layer()] * strength * 255.0);
                canvas.fill(pixel.x(), pixel.y(), pixel.x() + 1, pixel.y() + 1, alpha << 24 | COLORS[pixel.layer()]);
            }
        }
    }
}
