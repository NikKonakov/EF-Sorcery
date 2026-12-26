package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import java.util.function.IntUnaryOperator;

/**
 * The dodges a style has left, as slanted strokes in the plate on the stamina's frame ({@link StaminaFrame}): one stroke
 * for each (the author's wish and his pick of Dec 26). A stroke in the color of the style is there, a dark one is spent
 * until it is back; then it shines once.
 * <p>
 * A dash forward that has a rest of its own has a mark of its own: an arrow head a little apart.
 * <p>
 * The mark that comes back next is a number instead: the seconds until then, as over a special that waits. With a rest of 4 to 5
 * seconds the filling alone does not say when to press (the author's numbers of Dec 26).
 * <p>
 * With too little stamina for a dodge the strokes are gray: the bar is red then, and the two must not contradict each other.
 * <p>
 * Plain rectangles from plain numbers; {@link StaminaView} reads them from the game.
 *
 * @param left     how many are there
 * @param most     how many the style has
 * @param next     how full the next one is, 0 to 1
 * @param together all the spent ones come back at the same time, not one after the other
 * @param seconds  seconds until the next one is there
 * @param dash     how full the mark of the dash is, 0 to 1, or {@link #NO_DASH}
 * @param dashSeconds seconds until the dash is there
 * @param enough   the stamina is enough for one
 * @param accent   the color of the style
 * @param motion   what just happened to them
 */
record DodgeMarks(int left, int most, float next, boolean together, float seconds, float dash, float dashSeconds, boolean enough, UiAccent accent, Motion.Now motion) {

    /** One stroke without its dark edge: how high it is, and how wide in each row. It leans one pixel in two rows. */
    static final int HEIGHT = 10;
    private static final int THICKNESS = 3;
    private static final int LEAN = (HEIGHT - 1) / 2;
    /** From one stroke to the next. */
    private static final int PITCH = LEAN + THICKNESS;
    /** The room of one stroke with its edge. */
    private static final int BOX_WIDTH = LEAN + THICKNESS + 2;
    static final int BOX_HEIGHT = HEIGHT + 2;

    /** The style's dash has no rest of its own, so there is no mark for it. */
    static final float NO_DASH = -1.0F;
    /** The arrow head: how wide it is in each row, and the free columns before it. */
    private static final int DASH_THICKNESS = 4;
    private static final int DASH_APART = 3;
    /** Its room with the edge. */
    private static final int DASH_WIDTH = LEAN + DASH_THICKNESS + 2;

    /** The seconds stand in the middle of a mark's height. Two digits have no room: before that the mark only fills. */
    private static final int NUMBER_TOP = (BOX_HEIGHT - MetalNumber.HEIGHT) / 2;
    private static final int MOST_SECONDS = 9;
    private static final int NUMBER = 0xFFFFF6E0;

    private static final int SPENT = 0xFF2E2642;
    private static final int GRAY = 0xFF96827A;
    private static final int GRAY_LIGHT = 0xFFC4B4A8;

    /** How much room the strokes take, with their dark edge. */
    int width() {
        return this.strokesWidth() + (this.hasDash() ? DASH_APART + DASH_WIDTH : 0);
    }

    private int strokesWidth() {
        return (this.most - 1) * PITCH + BOX_WIDTH;
    }

    boolean hasDash() {
        return this.dash >= 0.0F;
    }

    /** How full one stroke is, counted from the left: 1 is there. The ones on the right are spent first. */
    float filled(int number) {
        return number < this.left ? 1.0F : number == this.left || this.together ? Math.clamp(this.next, 0.0F, 1.0F) : 0.0F;
    }

    /** With the left upper corner of their dark edge at (x, y). */
    void draw(Canvas canvas, int x, int y) {
        PixelGrid grid = new PixelGrid(this.width(), BOX_HEIGHT);
        // All edges first: they lie on each other, never on a stroke.
        for (int number = 0; number < this.most; number++) {
            edge(grid, stroke(number), THICKNESS);
        }
        for (int number = 0; number < this.most; number++) {
            float filled = this.filled(number);
            this.fill(grid, stroke(number), THICKNESS, filled < 1.0F && hasNumber(this.seconds) ? 0.0F : filled,
                number >= this.motion.shinesFrom() ? this.motion.shine() : 0.0F);
        }
        if (this.left < this.most) {
            // Those that come back together have one number for all of them.
            int last = this.together ? this.most - 1 : this.left;
            number(grid, this.seconds, ((this.left + last) * PITCH + BOX_WIDTH + 1) / 2);
        }
        if (this.hasDash()) {
            int left = this.strokesWidth() + DASH_APART + 1;
            IntUnaryOperator arrow = row -> left + Math.min(row, HEIGHT - 1 - row);
            edge(grid, arrow, DASH_THICKNESS);
            this.fill(grid, arrow, DASH_THICKNESS, this.dash < 1.0F && hasNumber(this.dashSeconds) ? 0.0F : this.dash, this.motion.dashShine());
            number(grid, this.dashSeconds, left - 1 + DASH_WIDTH / 2);
        }
        grid.draw(canvas, x, y);
    }

    /** Whole seconds, as many as have begun: 1 stands there until the mark shines. */
    private static void number(PixelGrid grid, float seconds, int middle) {
        if (hasNumber(seconds)) {
            MetalNumber.over(grid::fill, Integer.toString((int) Math.ceil(seconds)), middle, NUMBER_TOP, NUMBER);
        }
    }

    private static boolean hasNumber(float seconds) {
        return seconds > 0.0F && seconds <= MOST_SECONDS;
    }

    /** The first column of a stroke in each of its rows, in the grid with the edge. */
    private static IntUnaryOperator stroke(int number) {
        return row -> 1 + number * PITCH + LEAN - row / 2;
    }

    private static void edge(PixelGrid grid, IntUnaryOperator start, int thickness) {
        for (int row = 0; row < HEIGHT; row++) {
            grid.fill(start.applyAsInt(row) - 1, row, start.applyAsInt(row) + thickness + 1, row + 3, GateArt.DARK);
        }
    }

    /**
     * One mark, lit when it is there and else filled from below.
     *
     * @param start its first column in each row
     * @param shine 1 when it came back in this frame, falling to 0
     */
    private void fill(PixelGrid grid, IntUnaryOperator start, int thickness, float filled, float shine) {
        boolean there = filled >= 1.0F;
        // An almost full one leaves a row free: it is not there yet.
        int top = there ? 0 : HEIGHT - Math.min(HEIGHT - 1, Math.round(filled * HEIGHT));
        int light = PixelGrid.mix(0xFF000000 | this.accent.light(), GateArt.WHITE, shine);
        int base = 0xFF000000 | this.accent.base();
        int middle = PixelGrid.mix(base, GateArt.WHITE, shine);
        for (int row = 0; row < HEIGHT; row++) {
            for (int column = 0; column < thickness; column++) {
                boolean lit = row == 0 || column == 0;
                int color = there ? this.enough ? lit ? light : middle : lit ? GRAY_LIGHT : GRAY
                    : row < top ? SPENT : row > top ? 0xFF000000 | this.accent.dark() : this.enough ? base : GRAY;
                grid.set(start.applyAsInt(row) + column, row + 1, color);
            }
        }
    }

    /** True while nothing is missing. */
    boolean allBack() {
        return this.left >= this.most && (!this.hasDash() || this.dash >= 1.0F);
    }

    /** Sees from the numbers of each frame that a dodge or the dash came back. */
    static final class Motion {
        /** Tunes how long a mark that came back shines. */
        static final long SHINE_MILLIS = 250L;

        private final Count strokes = new Count();
        private final Count dashes = new Count();

        /**
         * @param shinesFrom the first stroke that came back just now
         * @param shine      1 when it came back in this frame, falling to 0; always 0 for a player who wants no flashes
         * @param dashShine  the same for the mark of the dash
         */
        record Now(int shinesFrom, float shine, float dashShine) {}

        /** Another style, a weapon in the hand or another player: what was spent before says nothing. */
        void forget() {
            this.strokes.forget();
            this.dashes.forget();
        }

        /**
         * Asked every frame. Where none was missing at first there is nothing to tell.
         *
         * @param dash as in {@link DodgeMarks}
         */
        Now update(int left, float dash, boolean calm, long millis) {
            this.strokes.update(left, millis);
            this.dashes.update(dash < 0.0F || dash >= 1.0F ? 1 : 0, millis);
            return new Now(this.strokes.before, calm ? 0.0F : this.strokes.shine(millis), calm ? 0.0F : this.dashes.shine(millis));
        }

        /** One number that goes down when something is spent and up when it comes back. */
        private static final class Count {
            private int now = Integer.MAX_VALUE;
            private int before;
            private long roseAt = Long.MIN_VALUE;

            void forget() {
                this.now = Integer.MAX_VALUE;
                this.roseAt = Long.MIN_VALUE;
            }

            void update(int number, long millis) {
                if (number > this.now) {
                    this.before = this.now;
                    this.roseAt = millis;
                }
                this.now = number;
            }

            long since(long millis) {
                return this.roseAt == Long.MIN_VALUE || millis < this.roseAt ? Long.MAX_VALUE : millis - this.roseAt;
            }

            float shine(long millis) {
                long since = this.since(millis);
                return since >= SHINE_MILLIS ? 0.0F : 1.0F - since / (float) SHINE_MILLIS;
            }
        }
    }
}
