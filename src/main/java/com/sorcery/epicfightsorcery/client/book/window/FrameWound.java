package com.sorcery.epicfightsorcery.client.book.window;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * The small cracks that a {@link BlackCrack} leaves in the frame where it hit (the author's idea of
 * 2026-12-23). They run out from that spot along the beam, never twice the same way. At first they
 * glow, then they are black gaps with a chipped edge, and then they heal: each crack closes from its
 * tip back to the spot, and where it has just closed it glows for a moment.
 * <p>
 * Only pixels of the frame crack: not the page, which reaches two pixels under the beams, and not the
 * rope around them, where a crack goes on out of sight. The tabs are drawn later and cover what lies under
 * them. No Minecraft classes. Coordinates are those of the window's picture ({@link WindowArea}).
 */
public final class FrameWound {

    /** Tunes the healing, in milliseconds: how long the cracks stay whole, and how long the closing takes. */
    public static final int WHOLE = 4000;
    public static final int HEALS = 11_000;
    /** How long a closed place glows. */
    private static final int GLOWS = 700;
    /** Milliseconds after the hit until nothing is left. */
    public static final int LASTS = WHOLE + HEALS + GLOWS;

    /** Milliseconds until the cracks have cooled from red to black. */
    private static final int COOLS = 2600;
    /** Milliseconds a crack needs for one pixel when it opens. */
    private static final int OPENS = 4;

    /** Tunes how long a crack along the beam is, in pixels. */
    private static final int SHORTEST = 13;
    private static final int LONGEST = 25;
    /** A way on the frame that ends before so many pixels goes across the beam: there the crack only runs to the edge. */
    private static final int ACROSS = 10;

    private static final int GAP = 0x050206;
    private static final int CHIPPED = 0xB49AB4;
    private static final int HOT = 0xFF7078;
    private static final int GLOW = 0xE0304A;

    private static final int[][] WAYS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /**
     * One pixel of a crack.
     *
     * @param edge   true for the chipped edge beside the gap, false for the gap
     * @param opens  milliseconds after the hit
     * @param closes the same
     */
    private record Pixel(int x, int y, boolean edge, int opens, int closes) {
    }

    private record Spot(int x, int y) {
    }

    private final Random random;
    private final FrameShape frame;
    private final List<Pixel> pixels = new ArrayList<>();

    /** @param x where it was hit, on the frame */
    public FrameWound(long seed, int x, int y, FrameShape frame) {
        this.random = new Random(seed);
        this.frame = frame;
        for (int[] way : WAYS) {
            int room = 0;
            while (room < LONGEST && this.onFrame(x + way[0] * (room + 1), y + way[1] * (room + 1))) {
                room++;
            }
            if (room < ACROSS) {
                this.lay(this.walk(new Spot(x, y), way, room + 1), 0, 1.0);
                continue;
            }
            // One long crack, and mostly a second, shorter one beside it.
            int length = SHORTEST + this.random.nextInt(LONGEST - SHORTEST + 1);
            this.crack(new Spot(x, y), way, length);
            if (this.random.nextInt(3) > 0) {
                int aside = this.random.nextBoolean() ? 2 : -2;
                this.crack(new Spot(x + way[1] * aside, y + way[0] * aside), way, length / 2);
            }
        }
        this.addEdges();
    }

    private boolean onFrame(int x, int y) {
        return this.frame.has(x, y) && !WindowArea.inPage(x, y) && !WindowArea.onRope(x, y);
    }

    /** A crack along the beam with one or two short branches. */
    private void crack(Spot from, int[] way, int length) {
        List<Spot> main = this.walk(from, way, length);
        this.lay(main, 0, 1.0);
        for (int i = 1 + this.random.nextInt(2); i > 0 && main.size() > 6; i--) {
            int at = 2 + this.random.nextInt(main.size() - 4);
            int side = this.random.nextBoolean() ? 1 : -1;
            List<Spot> branch = new ArrayList<>();
            Spot spot = main.get(at);
            int branchLength = 3 + this.random.nextInt(4);
            for (int step = 0; step < branchLength; step++) {
                int ahead = step % 2;
                spot = new Spot(spot.x() + way[0] * ahead + way[1] * side, spot.y() + way[1] * ahead + way[0] * side);
                if (!this.onFrame(spot.x(), spot.y())) {
                    break;
                }
                branch.add(spot);
            }
            this.lay(branch, at, 1.0 - at / (double) main.size());
        }
    }

    /** Goes ahead pixel by pixel and steps to one side now and then, but never off the frame. */
    private List<Spot> walk(Spot from, int[] way, int length) {
        List<Spot> path = new ArrayList<>();
        int x = from.x();
        int y = from.y();
        int straight = 1 + this.random.nextInt(3);
        for (int i = 0; i < length && this.onFrame(x, y); i++) {
            path.add(new Spot(x, y));
            x += way[0];
            y += way[1];
            if (straight-- == 0) {
                straight = 1 + this.random.nextInt(3);
                int side = this.random.nextBoolean() ? 1 : -1;
                if (!this.onFrame(x + way[1] * side, y + way[0] * side)) {
                    side = -side;
                }
                x += way[1] * side;
                y += way[0] * side;
            }
        }
        return path;
    }

    /**
     * Adds a line of gap pixels.
     *
     * @param before how many pixels lead to its beginning
     * @param share  the part of the healing after which it is closed down to its beginning: a branch is gone before the main crack passes it
     */
    private void lay(List<Spot> line, int before, double share) {
        for (int i = 0; i < line.size(); i++) {
            // A little uneven, so that it closes like something that grows and not like a bar.
            double fromTip = Math.clamp((line.size() - i - 0.6 + 1.2 * this.random.nextDouble()) / line.size(), 0.0, 1.0);
            this.add(line.get(i).x(), line.get(i).y(), false, (before + i) * OPENS, WHOLE + (int) (HEALS * share * fromTip));
        }
    }

    /** The light falls from the upper left: right of a gap and below it the chipped edge catches it. */
    private void addEdges() {
        for (Pixel gap : List.copyOf(this.pixels)) {
            for (int[] beside : new int[][] {{1, 0}, {0, 1}}) {
                if (this.onFrame(gap.x() + beside[0], gap.y() + beside[1])) {
                    this.add(gap.x() + beside[0], gap.y() + beside[1], true, gap.opens(), gap.closes());
                }
            }
        }
    }

    /** Each pixel is there once. Where two lines meet the first one counts. */
    private void add(int x, int y, boolean edge, int opens, int closes) {
        for (Pixel pixel : this.pixels) {
            if (pixel.x() == x && pixel.y() == y) {
                return;
            }
        }
        this.pixels.add(new Pixel(x, y, edge, opens, closes));
    }

    /** @param since milliseconds since the hit. Before it and after {@link #LASTS} nothing is drawn */
    public void draw(Canvas canvas, long since) {
        if (since < 0 || since >= LASTS) {
            return;
        }
        double heat = Math.max(0.0, 1.0 - since / (double) COOLS);
        for (Pixel pixel : this.pixels) {
            if (since < pixel.opens()) {
                continue;
            }
            if (since >= pixel.closes()) {
                double glow = 1.0 - (since - pixel.closes()) / (double) GLOWS;
                if (glow > 0.0 && !pixel.edge()) {
                    LivingEdge.dot(canvas, pixel.x(), pixel.y(), GLOW, 0.9 * glow);
                }
            } else if (pixel.edge()) {
                LivingEdge.dot(canvas, pixel.x(), pixel.y(), CHIPPED, 0.60 * (1.0 - heat));
                LivingEdge.dot(canvas, pixel.x(), pixel.y(), GLOW, 0.25 * heat);
            } else {
                LivingEdge.dot(canvas, pixel.x(), pixel.y(), GAP, 1.0);
                // It cools like a coal: bright, then deep red, then black.
                LivingEdge.dot(canvas, pixel.x(), pixel.y(), GLOW, 2.0 * heat);
                LivingEdge.dot(canvas, pixel.x(), pixel.y(), HOT, 2.0 * heat - 1.0);
            }
        }
    }
}
