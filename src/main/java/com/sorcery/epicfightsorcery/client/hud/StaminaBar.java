package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * The stamina of a Sorcerer, drawn at the place and in the size of Epic Fight's own bar (the author's yes of Dec 26).
 * It says three things more than how much there is:
 * <ul>
 *   <li>a mark stands on it at the price of one dodge, so it can be seen before the key is pressed whether one is left;</li>
 *   <li>below the mark the rest is red and cut into pieces: no dodge;</li>
 *   <li>while the style makes him wait after a dodge the mark lies on the bar, and stands up when the next one is free.</li>
 * </ul>
 * And the piece a move has just cost stays light for a moment. Nothing on it moves by itself.
 * <p>
 * Plain rectangles from plain numbers; {@link StaminaView} reads them from the game.
 *
 * @param share   how full it is, 0 to 1
 * @param price   what one dodge takes from a full bar, 0 to 1; 0 when there is no dodge to show
 * @param resting he cannot dodge again yet, whatever is left
 * @param spent   the piece that a move has just cost
 * @param calm    the player turned lightning flashes off: the spent piece has no white moment
 */
record StaminaBar(float share, float price, boolean resting, EnergyMotion.Now spent, boolean calm) {

    /** Epic Fight's own size ({@code BattleModeGui}). */
    static final int WIDTH = 118;
    static final int HEIGHT = 4;
    /** How far the drawing reaches beyond that: the standing mark above, the dark edge on the other sides. */
    static final int ABOVE = 3;
    static final int EDGE = 1;

    /** Tunes the length of the pieces below the mark, and of the gap between two. */
    private static final int PIECE = 6;
    private static final int GAP = 2;
    /** Tunes how long the lying mark is, without its dark edge. */
    private static final int LYING = 9;

    private static final int TRACK = 0xFF3A2E18;
    private static final int ENOUGH = 0xFFFFC440;
    private static final int ENOUGH_TOP = 0xFFFFF672;
    private static final int TOO_LITTLE = 0xFFE85434;
    private static final int TOO_LITTLE_TOP = 0xFFFF8666;
    private static final int SPENT = 0xFFFFF6DC;
    private static final int SPENT_CALM = 0xFFB9A274;
    private static final int MARK_OFF = 0xFF96827A;

    /** Epic Fight hides its bar when it is full. This one also stays until the rest after a dodge is over. */
    boolean isSeen() {
        return this.share < 1.0F || this.resting || this.spent.spentUpTo() > this.share;
    }

    /** Enough for one dodge. */
    boolean isEnough() {
        return this.share >= this.price;
    }

    /** The column of the mark: the fill reaches it as soon as a dodge can be paid. */
    int markColumn() {
        return Math.clamp((int) Math.ceil(this.price * WIDTH) - 1, 0, WIDTH - 1);
    }

    /** From the top left corner of Epic Fight's bar. */
    void draw(Canvas canvas) {
        canvas.fill(-EDGE, -EDGE, WIDTH + EDGE, HEIGHT + EDGE, GateArt.DARK);
        canvas.fill(0, 0, WIDTH, HEIGHT, TRACK);
        int filled = this.filled();
        boolean enough = this.isEnough();
        canvas.fill(0, 0, filled, HEIGHT, enough ? ENOUGH : TOO_LITTLE);
        canvas.fill(0, 0, filled, 1, enough ? ENOUGH_TOP : TOO_LITTLE_TOP);
        int spentTo = Math.round(this.spent.spentUpTo() * WIDTH);
        if (spentTo > filled) {
            canvas.fill(filled, 0, spentTo, HEIGHT, this.calm ? SPENT_CALM : SPENT);
        }
        if (!enough) {
            for (int x = PIECE - GAP; x < WIDTH; x += PIECE) {
                canvas.fill(x, 0, x + GAP, HEIGHT, GateArt.DARK);
            }
        }
        if (this.price > 0.0F) {
            this.mark(canvas, enough ? GateArt.PAPER : MARK_OFF);
        }
    }

    private void mark(Canvas canvas, int color) {
        int column = this.markColumn();
        if (this.resting) {
            int left = Math.clamp(column - LYING / 2, 0, WIDTH - LYING);
            canvas.fill(left - 1, 0, left + LYING + 1, HEIGHT, GateArt.DARK);
            canvas.fill(left, 1, left + LYING, 3, color);
        } else {
            canvas.fill(column - 1, -ABOVE, column + 2, HEIGHT + EDGE, GateArt.DARK);
            canvas.fill(column, 1 - ABOVE, column + 1, HEIGHT, color);
        }
    }

    /** Rounded so that the fill and {@link #isEnough} never disagree about the mark. */
    private int filled() {
        int filled = Math.clamp(Math.round(this.share * WIDTH), 0, WIDTH);
        int mark = this.markColumn();
        return this.price <= 0.0F ? filled : this.isEnough() ? Math.max(filled, mark + 1) : Math.min(filled, mark);
    }
}
