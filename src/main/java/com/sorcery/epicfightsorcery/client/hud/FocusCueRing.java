package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.energy.focus.FocusCue;
import java.util.function.DoubleToIntFunction;

/**
 * The picture of the ring round the crosshair that {@link FocusCueSign} shows: a thin band with a dark edge on both sides, so that
 * it reads on a bright sky and on a dark cave alike. Light blue says "the energy key opens the next part now", the blue of the
 * Focus says "the key is on: the special key gives it", with a white blink at the moment of the press. Gold is left to the timed
 * hit, and black to the Black Flash.
 * <p>
 * Worked out pixel by pixel, so no edge is blurred and a unit test can look at every pixel. Plain Java.
 */
final class FocusCueRing {
    private FocusCueRing() {}

    /** The farthest pixel from the middle, the dark edge included. The Zone's arrows reach 13, and the crosshair itself 4. */
    static final int REACH = 9;
    /** The colored band lies between these two distances from the middle; a dark pixel lies inside and outside it. */
    private static final float BAND_FROM = 6.5F;
    private static final float BAND_TO = 8.5F;
    private static final int SIZE = 2 * REACH + 1;

    /** Seconds in which the missing piece is bright, then dark, then bright again. */
    private static final float BLINK_SECONDS = 0.18F;

    /**
     * Something did not come for want of Focus: the ring is what would have been needed, blue from the top on as far as the Focus went, and the piece that
     * was missing blinks.
     *
     * @param there   the part of it that the Focus holds, 0 to 1
     * @param seconds since it did not come; it stays bright for 0
     */
    static void paintTooLittle(Canvas canvas, int middleX, int middleY, float there, float seconds) {
        int missing = (int) (seconds / BLINK_SECONDS) % 2 == 0 ? GateArt.PAPER : GateArt.GREY;
        paint(canvas, middleX, middleY, turn -> turn < there ? GateArt.FOCUS_BLUE : missing);
    }

    /**
     * @param cue   what the ring says; nothing is painted for {@link FocusCue#NONE}
     * @param fresh the key has been taken this moment: white for a blink. The caller leaves it out for a player who wants no flashes
     */
    static void paint(Canvas canvas, int middleX, int middleY, FocusCue cue, boolean fresh) {
        if (cue == FocusCue.NONE) {
            return;
        }
        int band = cue == FocusCue.OPEN ? GateArt.ICE : fresh ? GateArt.WHITE : GateArt.FOCUS_BLUE;
        paint(canvas, middleX, middleY, turn -> band);
    }

    /** @param band its color at each place of the way round, 0 to 1 clockwise from the top */
    private static void paint(Canvas canvas, int middleX, int middleY, DoubleToIntFunction band) {
        PixelGrid grid = new PixelGrid(SIZE, SIZE);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double distance = Math.hypot(x - REACH, y - REACH);
                if (distance >= BAND_FROM && distance < BAND_TO) {
                    double turn = Math.atan2(x - REACH, REACH - y) / (2.0 * Math.PI);
                    grid.set(x, y, band.applyAsInt(turn < 0.0 ? turn + 1.0 : turn));
                } else if (distance >= BAND_FROM - 1.0F && distance < BAND_TO + 1.0F) {
                    grid.set(x, y, GateArt.DARK);
                }
            }
        }
        grid.draw(canvas, middleX - REACH, middleY - REACH);
    }
}
