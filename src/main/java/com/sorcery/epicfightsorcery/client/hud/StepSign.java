package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.data.StyleStep;

/**
 * The sign of the style ladder's step: four red seals, as many of them lit as the step is high.
 * One is Lag, two Echo, three Rhythm, four Mastery. Red is the color of the book's Style page.
 * <p>
 * Every look of the energy display has it, each in a place of its own. The marks on the Focus
 * change with the step too, but they are thin, and on an empty Focus nobody saw them move (the
 * author, Dec 24: "I go to another step and the interface does not change"). The seals say the
 * step whatever the Focus holds and whatever is in the hand. For a moment after the step
 * changed the lit ones shine.
 */
final class StepSign {
    private StepSign() {}

    /** One seal for each step. */
    static final int SEALS = StyleStep.values().length;
    /** A seal is this high, and this wide unless a look has room for more. A dark edge of one pixel goes round it. */
    static final int SEAL = 3;
    /** From one seal to the next in a row or a column. */
    private static final int PITCH = SEAL + 1;
    /** The length of a row or column of seals, dark edges included. */
    static final int LENGTH = SEALS * PITCH + 1;
    /** The other side of a row or column. */
    static final int THICKNESS = SEAL + 2;

    private static final int LIT = 0xFF000000 | UiAccent.STRIKE.light();
    private static final int LIT_LOWER = 0xFF000000 | UiAccent.STRIKE.base();
    private static final int LIT_CORNER = 0xFF000000 | UiAccent.STRIKE.shine();
    private static final int OUT = 0xFF4A3970;
    private static final int OUT_LOWER = 0xFF372759;

    /** The left top corners of the seals beside the ring, along its lower left, the first one at the bottom. */
    private static final int[][] BY_THE_RING = {{10, 40}, {6, 37}, {3, 33}, {1, 29}};

    /**
     * A column of seals, the first one at the bottom.
     *
     * @param left  the left edge, dark edge included
     * @param top   the top edge, dark edge included; the column is {@link #LENGTH} high
     * @param width how wide one seal is
     */
    static void column(Canvas canvas, int left, int top, int width, EnergyStatus status) {
        for (int number = 0; number < SEALS; number++) {
            edge(canvas, left + 1, top + 1 + (SEALS - 1 - number) * PITCH, width);
        }
        for (int number = 0; number < SEALS; number++) {
            seal(canvas, left + 1, top + 1 + (SEALS - 1 - number) * PITCH, width, number, status);
        }
    }

    /** A row of seals, the first one on the left. {@code left} and {@code top} count with the dark edge. */
    static void row(Canvas canvas, int left, int top, EnergyStatus status) {
        for (int number = 0; number < SEALS; number++) {
            edge(canvas, left + 1 + number * PITCH, top + 1, SEAL);
        }
        for (int number = 0; number < SEALS; number++) {
            seal(canvas, left + 1 + number * PITCH, top + 1, SEAL, number, status);
        }
    }

    /** The seals along the lower left of a ring, counted from the corner of its picture. */
    static void byTheRing(Canvas canvas, EnergyStatus status) {
        for (int[] place : BY_THE_RING) {
            edge(canvas, place[0], place[1], SEAL);
        }
        for (int number = 0; number < SEALS; number++) {
            seal(canvas, BY_THE_RING[number][0], BY_THE_RING[number][1], SEAL, number, status);
        }
    }

    private static void edge(Canvas canvas, int x, int y, int width) {
        canvas.fill(x - 1, y - 1, x + width + 1, y + SEAL + 1, GateArt.DARK);
    }

    private static void seal(Canvas canvas, int x, int y, int width, int number, EnergyStatus status) {
        boolean lit = number <= status.step().place();
        // A player who wants no flashes gets no white here either.
        float shine = lit && !status.calm() ? status.stepNews() : 0.0F;
        canvas.fill(x, y, x + width, y + SEAL - 1, GateBars.mix(lit ? LIT : OUT, GateArt.WHITE, shine));
        canvas.fill(x, y + SEAL - 1, x + width, y + SEAL, GateBars.mix(lit ? LIT_LOWER : OUT_LOWER, GateArt.WHITE, shine));
        if (lit) {
            canvas.fill(x, y, x + 1, y + 1, LIT_CORNER);
        }
    }
}
