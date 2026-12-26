package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The metal round the stamina and the plate with the dodges (the author, Dec 26: the energy stands left of the hotbar,
 * the body right of it, in the same metal). It grows with the step of the style, because it is about the body: plain
 * metal, bone horns, a red thread, gold with a crest.
 */
final class StaminaFrame {
    private StaminaFrame() {}

    /** From the plate's edge to the strokes in it. */
    private static final int AROUND = 2;
    /** The windings of the red thread on the beam: from one to the next, and the free end where the special's window stands on it. */
    private static final int WINDING = 9;
    private static final int UNWOUND = 46;

    static int plateWidth(DodgeMarks marks) {
        return marks.width() + 2 * AROUND;
    }

    /**
     * With the bar's upper left corner at (0, 0).
     *
     * @param marks null when there are no dodges to show; then there is no plate
     */
    static void draw(GuiGraphics graphics, StaminaPlace place, StaminaBar bar, DodgeMarks marks, Growth.Rung step, boolean calm) {
        int plate = marks == null ? 0 : plateWidth(marks);
        graphics.drawManaged(() -> {
            beams(graphics::fill, place.width(), marks != null && place.isPlateOnFrame() ? place.plateLeft() + plate : 0, step, calm);
            if (marks != null) {
                plate(graphics::fill, place.plateLeft(), place.plateTop(), plate, step, calm);
            }
        });
        if (marks != null) {
            GateFrame.part(graphics, GateFrame.HORN_LEFT, step, place.plateLeft(), place.plateTop(), calm);
            GateFrame.part(graphics, GateFrame.HORN_RIGHT, step, place.plateLeft() + plate, place.plateTop(), calm);
            GateFrame.part(graphics, GateFrame.CREST, step, place.plateLeft() + plate / 2, place.plateTop(), calm);
        }
        graphics.drawManaged(() -> {
            bar.draw(graphics::fill);
            if (marks != null) {
                marks.draw(graphics::fill, place.plateLeft() + AROUND, place.plateTop() + AROUND);
            }
        });
    }

    /** @param threadFrom the first column where the beam is free */
    static void beams(Canvas canvas, int width, int threadFrom, Growth.Rung step, boolean calm) {
        int left = 1 - StaminaPlace.FRAME_LEFT;
        int right = width + StaminaPlace.FRAME_RIGHT;
        int bottom = StaminaBar.HEIGHT + StaminaPlace.FRAME_BELOW;
        canvas.fill(left - 1, -StaminaPlace.FRAME_ABOVE, right, bottom, GateArt.IRON_DARK);
        canvas.fill(left, -3, right, -2, metal(step, 0, calm));
        canvas.fill(left, -2, right, -1, metal(step, 1, calm));
        canvas.fill(left, -2, left + 1, bottom - 1, metal(step, 0, calm));
        canvas.fill(left + 1, -1, left + 2, bottom - 1, metal(step, 1, calm));
        canvas.fill(left, bottom - 2, right, bottom - 1, metal(step, 2, calm));
        if (step.shown(calm) >= GateFrame.FIRST_WITH_THREAD) {
            for (int x = threadFrom + 4; x < width - UNWOUND; x += WINDING) {
                canvas.fill(x, -3, x + 1, -2, GateFrame.THREAD[2]);
                canvas.fill(x + 1, -3, x + 2, -1, GateFrame.THREAD[1]);
                canvas.fill(x + 2, -2, x + 3, -1, GateFrame.THREAD[0]);
            }
        }
    }

    /** The metal with a dark field sunk into it, in which the strokes stand. */
    static void plate(Canvas canvas, int left, int top, int width, Growth.Rung step, boolean calm) {
        int right = left + width;
        int bottom = top + StaminaPlace.PLATE_HEIGHT;
        canvas.fill(left - 1, top, right + 1, bottom, GateArt.IRON_DARK);
        canvas.fill(left, top - 1, right, bottom, GateArt.IRON_DARK);
        for (int row = 0; row < StaminaPlace.PLATE_HEIGHT; row++) {
            canvas.fill(left, top + row, right, top + row + 1, GateFrame.plate(step, row, StaminaPlace.PLATE_HEIGHT, calm));
        }
        int fieldBottom = top + AROUND + DodgeMarks.BOX_HEIGHT;
        canvas.fill(left + AROUND, top + AROUND, right - AROUND, fieldBottom, GateArt.IRON_DARK);
        canvas.fill(left + AROUND - 1, top + AROUND + 1, right - AROUND + 1, fieldBottom - 1, GateArt.IRON_DARK);
    }

    private static int metal(Growth.Rung step, int shade, boolean calm) {
        return PixelGrid.mix(GateFrame.METAL[step.shown(calm)][shade], GateArt.WHITE, step.light(calm));
    }
}
