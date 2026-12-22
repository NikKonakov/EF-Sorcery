package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.StyleRow;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The small one-colour signs of the Style and Technique tabs, drawn from rows of characters.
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

    static PixelIcon of(StyleRow.State state) {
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

    /** @param pixel how many GUI pixels one character is wide and high */
    void draw(GuiGraphics graphics, int x, int y, int pixel, int color) {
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
                graphics.fill(x + column * pixel, y + row * pixel, x + end * pixel, y + (row + 1) * pixel, color);
                column = end;
            }
        }
    }
}
