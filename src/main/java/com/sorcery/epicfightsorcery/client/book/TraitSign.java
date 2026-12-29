package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.progress.book.MoveTrait;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The small signs of what a move is good for, on the Moves page: white paper with a black edge, and red where something breaks, joins or
 * ends. {@code #} is paper, {@code o} ink, {@code r} red. A new {@link MoveTrait} needs its sign here, or the class does not load ({@code TraitSignTest}).
 */
enum TraitSign {
    /** Two who stand apart. */
    NEUTRAL(
            "           ",
            " ##     ## ",
            " ##     ## ",
            "           ",
            "####   ####",
            "####   ####",
            " ##     ## ",
            " ##     ## ",
            " ##     ## ",
            " # #   # # ",
            " # #   # # "),
    /** One disc of two halves. */
    BOTH(
            "           ",
            "    ###    ",
            "  #####rr  ",
            " ######rrr ",
            " ######rrr ",
            "#######rrrr",
            " ######rrr ",
            " ######rrr ",
            "  #####rr  ",
            "    ###    ",
            "           "),
    /** A fist. */
    COMBO(
            "           ",
            "  #######  ",
            " #o#o#o### ",
            " #o#o#o####",
            " #o#o#o####",
            " ##########",
            " ######oo##",
            " ##########",
            "  ######## ",
            "   ######  ",
            "           "),
    STARTER(
            "           ",
            "  ##       ",
            "  ####     ",
            "  ######   ",
            "  ######## ",
            "  #########",
            "  ######## ",
            "  ######   ",
            "  ####     ",
            "  ##       ",
            "           "),
    /** Two links of a chain. */
    EXTENDER(
            "           ",
            "           ",
            " #####     ",
            "##   ##    ",
            "##  rr#rr  ",
            "## rr ##rr ",
            " ##r###  rr",
            "   rr    rr",
            "    rr  rr ",
            "     rrrr  ",
            "           "),
    /** What comes is sent back. */
    COUNTER(
            "           ",
            "   #       ",
            "  ##       ",
            " ########  ",
            "########## ",
            " ##########",
            "  ##     ##",
            "   #     ##",
            "        ###",
            "  ######## ",
            "  #######  "),
    /** An arrow up to a wall. */
    ENDER(
            "           ",
            "        rr ",
            "  #     rr ",
            "  ##    rr ",
            "#####   rr ",
            "######  rr ",
            "#####   rr ",
            "  ##    rr ",
            "  #     rr ",
            "        rr ",
            "           "),
    /** A shield with a crack. */
    BREAKS(
            "#####r#####",
            "#####r#####",
            "####r######",
            "####rr#####",
            "#####rr####",
            "######r####",
            " ####rr### ",
            " ###rr#### ",
            "  ##r####  ",
            "   #r###   ",
            "    r##    "),
    /** A shield with an arrow through it. */
    THROUGH(
            " #######   ",
            " #######   ",
            " #######r  ",
            " #######rr ",
            "rrrrrrrrrrr",
            "rrrrrrrrrrr",
            " #######rr ",
            "  ##### r  ",
            "  #####    ",
            "   ###     ",
            "    #      "),
    /** A shield that holds. */
    STOPPED(
            "###########",
            "#ooooooooo#",
            "#o#######o#",
            "#o#######o#",
            "#o#######o#",
            "#o#######o#",
            " #o#####o# ",
            " #o#####o# ",
            "  #o###o#  ",
            "   #ooo#   ",
            "    ###    "),
    CROWD(
            "           ",
            "    ###    ",
            "    ###    ",
            " ## ### ## ",
            " ##     ## ",
            "   #####   ",
            "##o#####o##",
            "##o#####o##",
            "##o#####o##",
            "##o#####o##",
            "##o#####o##");

    static final int SIZE = 11;
    private static final int PAPER = 0xFFF0E6CC;
    private static final int INK = 0xFF1A1320;
    private static final int RED = 0xFFD8343A;

    private final String[] rows;

    TraitSign(String... rows) {
        this.rows = rows;
    }

    static TraitSign of(MoveTrait trait) {
        return valueOf(trait.name());
    }

    String[] rows() {
        return this.rows;
    }

    /** One character is one GUI pixel; the edge goes one further on every side. */
    void draw(GuiGraphics graphics, int x, int y) {
        // Many small rectangles, collected first and sent to the graphics card in one go.
        graphics.drawManaged(() -> {
            this.drawRuns(graphics, x, y, true);
            this.drawRuns(graphics, x, y, false);
        });
    }

    /** Neighbouring characters of one colour become one rectangle. */
    private void drawRuns(GuiGraphics graphics, int x, int y, boolean edge) {
        for (int row = 0; row < SIZE; row++) {
            String line = this.rows[row];
            int column = 0;
            while (column < SIZE) {
                char sign = line.charAt(column);
                int end = column + 1;
                while (end < SIZE && line.charAt(end) == sign) {
                    end++;
                }
                if (sign != ' ' && edge) {
                    graphics.fill(x + column - 1, y + row, x + end + 1, y + row + 1, INK);
                    graphics.fill(x + column, y + row - 1, x + end, y + row + 2, INK);
                } else if (sign != ' ') {
                    graphics.fill(x + column, y + row, x + end, y + row + 1, sign == '#' ? PAPER : sign == 'r' ? RED : INK);
                }
                column = end;
            }
        }
    }
}
