package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * The stamina of a Sorcerer, drawn at the place of Epic Fight's own bar (the author's yes of Dec 26), in its frame
 * ({@link StaminaFrame}). It says two things more than how much there is:
 * <ul>
 *   <li>a mark stands on it at the price of one dodge, so it can be seen before the key is pressed whether it can be paid;</li>
 *   <li>below the mark the rest is red and cut into pieces: no dodge.</li>
 * </ul>
 * And the piece a move has just cost stays light for a moment. Nothing on it moves by itself.
 * <p>
 * Plain rectangles from plain numbers; {@link StaminaView} reads them from the game.
 *
 * @param width   how long it is ({@link StaminaPlace})
 * @param share   how full it is, 0 to 1
 * @param price   what one dodge takes from a full bar, 0 to 1; 0 when there is no dodge to show
 * @param spent   the piece that a move has just cost
 * @param calm    the player turned lightning flashes off: the spent piece has no white moment
 */
record StaminaBar(int width, float share, float price, EnergyMotion.Now spent, boolean calm) {

    /** Epic Fight's own size ({@code BattleModeGui}). */
    static final int WIDTH = 118;
    static final int HEIGHT = 4;
    /** How far the drawing reaches beyond that: the standing mark above, the dark edge on the other sides. */
    static final int ABOVE = 4;
    static final int EDGE = 1;

    /** Tunes the length of the pieces below the mark, and of the gap between two. */
    private static final int PIECE = 6;
    private static final int GAP = 2;

    private static final int TRACK = 0xFF3A2E18;
    private static final int ENOUGH = 0xFFFFC440;
    private static final int ENOUGH_TOP = 0xFFFFF672;
    private static final int TOO_LITTLE = 0xFFE85434;
    private static final int TOO_LITTLE_TOP = 0xFFFF8666;
    private static final int SPENT = 0xFFFFF6DC;
    private static final int SPENT_CALM = 0xFFB9A274;
    private static final int MARK_OFF = 0xFF96827A;

    /** Something is missing, or was a moment ago. */
    boolean isNews() {
        return this.share < 1.0F || this.spent.spentUpTo() > this.share;
    }

    /** Enough for one dodge. */
    boolean isEnough() {
        return this.share >= this.price;
    }

    /** The column of the mark: the fill reaches it as soon as a dodge can be paid. */
    int markColumn() {
        return Math.clamp((int) Math.ceil(this.price * this.width) - 1, 0, this.width - 1);
    }

    /** From the top left corner of Epic Fight's bar. */
    void draw(Canvas canvas) {
        canvas.fill(-EDGE, -EDGE, this.width + EDGE, HEIGHT + EDGE, GateArt.DARK);
        canvas.fill(0, 0, this.width, HEIGHT, TRACK);
        int filled = this.filled();
        boolean enough = this.isEnough();
        canvas.fill(0, 0, filled, HEIGHT, enough ? ENOUGH : TOO_LITTLE);
        canvas.fill(0, 0, filled, 1, enough ? ENOUGH_TOP : TOO_LITTLE_TOP);
        int spentTo = Math.round(this.spent.spentUpTo() * this.width);
        if (spentTo > filled) {
            canvas.fill(filled, 0, spentTo, HEIGHT, this.calm ? SPENT_CALM : SPENT);
        }
        if (!enough) {
            for (int x = PIECE - GAP; x < this.width; x += PIECE) {
                canvas.fill(x, 0, x + GAP, HEIGHT, GateArt.DARK);
            }
        }
        if (this.price > 0.0F) {
            this.mark(canvas, enough ? GateArt.PAPER : MARK_OFF);
        }
    }

    private void mark(Canvas canvas, int color) {
        int column = this.markColumn();
        canvas.fill(column - 1, -ABOVE, column + 2, HEIGHT + EDGE, GateArt.DARK);
        canvas.fill(column, 1 - ABOVE, column + 1, HEIGHT, color);
    }

    /** Rounded so that the fill and {@link #isEnough} never disagree about the mark. */
    private int filled() {
        int filled = Math.clamp(Math.round(this.share * this.width), 0, this.width);
        int mark = this.markColumn();
        return this.price <= 0.0F ? filled : this.isEnough() ? Math.max(filled, mark + 1) : Math.min(filled, mark);
    }
}
