package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.client.SpecialFrame.Piece;
import com.sorcery.epicfightsorcery.client.fx.SteadyChance;
import java.util.ArrayList;
import java.util.List;

/**
 * The black lightning of the edge of the screen ({@code fx/EdgeLightning}) round the slot of the special, with the same two meanings: a thin one
 * is the Zone, so the Zone special comes; a thick one with white in it is a full gauge, so a press now would be a Black Flash.
 * <p>
 * It stays on the frame of the window and off the sign in it. Plain numbers as in {@link SpecialFrame}, so that they can be tested.
 */
final class SlotLightning {
    private SlotLightning() {}

    /** How many different pictures it has; it goes through them in turn. */
    static final int BEATS = 5;
    /** So many pixels it may stand out of the window. */
    static final int OUT = 3;
    /** The sign begins so far in from the window's edge; over it nothing is drawn. */
    static final int FRAME = 6;

    private static final int WHITE = 0xFFFFE9E2;
    private static final int RED = 0xFFFF4A44;
    private static final int DEEP_RED = 0xFF7A0A1C;

    private static final int GRID = SpecialWindow.SIZE + 2 * OUT;
    /** How far in from the window's edge its middle runs, and the pixels between two bends. */
    private static final double INWARDS = 1.6;
    private static final double BEND = 6.3;

    /** What lies on a pixel; a later one stays over an earlier one. */
    private enum Layer { NOTHING, DEEP_RED, RED, BLACK, WHITE }

    /** The picture made last: the slot asks for the same one in every frame until the next beat. */
    private record Made(boolean thick, int windowsOver, int beat, List<Piece> pieces) {}

    private static Made last = new Made(false, 0, -1, List.of());

    /**
     * @param thick       a press now would be a Black Flash; else only the Zone special
     * @param windowsOver how many small windows of moves that rest stand over the slot: it keeps out of them
     * @param beat        which picture, from 0 to {@link #BEATS} - 1
     */
    static List<Piece> pieces(boolean thick, int windowsOver, int beat) {
        if (last.beat() != beat || last.thick() != thick || last.windowsOver() != windowsOver) {
            last = new Made(thick, windowsOver, beat, make(thick, windowsOver, beat));
        }
        return last.pieces();
    }

    private static List<Piece> make(boolean thick, int windowsOver, int beat) {
        Layer[][] grid = new Layer[GRID][GRID];
        int side = SpecialWindow.SIZE - 1;
        int round = 4 * side;
        int bends = (int) Math.round(round / BEND);
        for (int i = 0; i < bends; i++) {
            double[] from = bend(i, bends, round, thick, beat);
            double[] to = bend((i + 1) % bends, bends, round, thick, beat);
            double wide = (thick ? 2.3 : 1.6) * (0.75 + 0.5 * SteadyChance.of(i + 53, beat));
            line(grid, from, to, wide, wide, thick);
            if (SteadyChance.of(i + 97, beat) < (thick ? 0.5 : 0.25)) {
                // A thin piece breaks out of it, away from the window.
                double middle = side / 2.0;
                double outX = (from[0] - middle) / middle;
                double outY = (from[1] - middle) / middle;
                line(grid, from, new double[] {from[0] + 3.5 * outX + 2.0 * outY, from[1] + 3.5 * outY - 2.0 * outX}, 0.8, 0.2, false);
            }
        }
        return runs(grid, windowsOver);
    }

    private static double[] bend(int which, int bends, int round, boolean thick, int beat) {
        double along = (which + 0.6 * (SteadyChance.of(which, beat) - 0.5) + bends) % bends * round / bends;
        double inwards = INWARDS + ((which & 1) == 0 ? 1.0 : -1.0) * (thick ? 1.5 : 1.8) * (0.4 + 0.6 * SteadyChance.of(which + 31, beat));
        int side = round / 4;
        double on = along % side;
        return switch ((int) (along / side)) {
            case 0 -> new double[] {on, inwards};
            case 1 -> new double[] {side - inwards, on};
            case 2 -> new double[] {side - on, side - inwards};
            default -> new double[] {inwards, side - on};
        };
    }

    private static void line(Layer[][] grid, double[] from, double[] to, double wideFrom, double wideTo, boolean vein) {
        int steps = (int) Math.ceil(2.0 * Math.max(1.0, Math.max(Math.abs(to[0] - from[0]), Math.abs(to[1] - from[1]))));
        for (int step = 0; step <= steps; step++) {
            double share = (double) step / steps;
            double wide = wideFrom + (wideTo - wideFrom) * share;
            double x = from[0] + (to[0] - from[0]) * share + OUT;
            double y = from[1] + (to[1] - from[1]) * share + OUT;
            for (int row = Math.max(0, (int) (y - wide - 1)); row <= Math.min(GRID - 1, y + wide + 2); row++) {
                for (int column = Math.max(0, (int) (x - wide - 1)); column <= Math.min(GRID - 1, x + wide + 2); column++) {
                    double away = Math.hypot(column - x, row - y);
                    Layer layer = vein && away < 0.55 ? Layer.WHITE : away <= wide - 0.4 ? Layer.BLACK : away <= wide + 0.5 ? rim(column - OUT, row - OUT) : Layer.NOTHING;
                    if (grid[row][column] == null || layer.compareTo(grid[row][column]) > 0) {
                        grid[row][column] = layer;
                    }
                }
            }
        }
    }

    /** The bright red is on the side away from the window, so that the black lies between it and the sign and does not become a double red line. */
    private static Layer rim(int x, int y) {
        int fromTheEdge = Math.min(Math.min(x, y), Math.min(SpecialWindow.SIZE - 1 - x, SpecialWindow.SIZE - 1 - y));
        return fromTheEdge < INWARDS ? Layer.RED : Layer.DEEP_RED;
    }

    /** The pixels as pieces, those of one colour in a row together. */
    private static List<Piece> runs(Layer[][] grid, int windowsOver) {
        List<Piece> pieces = new ArrayList<>();
        for (int row = 0; row < GRID; row++) {
            int from = 0;
            for (int column = 1; column <= GRID; column++) {
                int colour = colourAt(grid, row, from, windowsOver);
                if (column == GRID || colourAt(grid, row, column, windowsOver) != colour) {
                    if (colour != 0) {
                        pieces.add(new Piece(from - OUT, row - OUT, column - from, 1, colour));
                    }
                    from = column;
                }
            }
        }
        return List.copyOf(pieces);
    }

    private static int colourAt(Layer[][] grid, int row, int column, int windowsOver) {
        int x = column - OUT;
        int y = row - OUT;
        boolean onTheSign = x >= FRAME && y >= FRAME && x < SpecialWindow.SIZE - FRAME && y < SpecialWindow.SIZE - FRAME;
        boolean onASmallWindow = y < -SpecialCooldownView.GAP_TO_SLOT && SpecialFrame.isUnderASmallWindow(x, windowsOver);
        if (grid[row][column] == null || onTheSign || onASmallWindow) {
            return 0;
        }
        return switch (grid[row][column]) {
            case NOTHING -> 0;
            case DEEP_RED -> DEEP_RED;
            case RED -> RED;
            case WHITE -> WHITE;
            case BLACK -> SpecialFrame.FLASH_BLACK;
        };
    }
}
