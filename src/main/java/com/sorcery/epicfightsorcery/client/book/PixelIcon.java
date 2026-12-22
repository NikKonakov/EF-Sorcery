package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.StyleNode;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The small one-colour signs of the Style tab, drawn from rows of characters.
 * They are placeholders without art files; the final look comes with roadmap step 8.4.
 */
enum PixelIcon {

    /** The step is earned. */
    CHECK(
            "         ",
            "        #",
            "       ##",
            "      ## ",
            "#    ##  ",
            "##  ##   ",
            " ####    ",
            "  ##     ",
            "         "),
    /** The next step: a padlock with its bow swung open. */
    OPEN(
            "     ### ",
            "    #   #",
            "    #   #",
            "    #    ",
            "#######  ",
            "### ###  ",
            "### ###  ",
            "#######  ",
            "#######  "),
    /** A later step. */
    PADLOCK(
            "  ###  ",
            " #   # ",
            " #   # ",
            " #   # ",
            "#######",
            "### ###",
            "### ###",
            "#######",
            "#######"),
    /** The Style tab: four steps going up. */
    STEPS(
            "            ###",
            "            ###",
            "            ###",
            "        #######",
            "        #######",
            "        #######",
            "    ###########",
            "    ###########",
            "    ###########",
            "###############",
            "###############",
            "###############");

    private final String[] rows;

    PixelIcon(String... rows) {
        this.rows = rows;
    }

    static PixelIcon of(StyleNode.State state) {
        return switch (state) {
            case EARNED -> CHECK;
            case NEXT -> OPEN;
            case LOCKED -> PADLOCK;
        };
    }

    int width() {
        return this.rows[0].length();
    }

    int height() {
        return this.rows.length;
    }

    /** One character is one GUI pixel. */
    void draw(GuiGraphics graphics, int x, int y, int color) {
        for (int row = 0; row < this.rows.length; row++) {
            String line = this.rows[row];
            int column = 0;
            while (column < line.length()) {
                if (line.charAt(column) != '#') {
                    column++;
                    continue;
                }
                // Neighbouring characters become one rectangle.
                int end = column;
                while (end < line.length() && line.charAt(end) == '#') {
                    end++;
                }
                graphics.fill(x + column, y + row, x + end, y + row + 1, color);
                column = end;
            }
        }
    }
}
