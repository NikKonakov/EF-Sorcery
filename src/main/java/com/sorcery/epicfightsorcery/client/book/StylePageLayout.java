package com.sorcery.epicfightsorcery.client.book;

/**
 * Where the lines of the Style tab are and where their hint goes, with no Minecraft classes.
 *
 * @param x     left edge of the lines
 * @param y     top of the first line
 * @param width width of a line
 * @param rows  how many lines there are
 */
record StylePageLayout(int x, int y, int width, int rows) {

    static final int ROW_HEIGHT = 20;
    /** Each line is a box, and this many pixels stay free below it. */
    static final int ROW_GAP = 2;

    /** How far the hint keeps from the cursor and from the edge of the screen. */
    private static final int CURSOR_GAP = 10;
    private static final int SCREEN_GAP = 4;

    /** The upper left corner of a hint. */
    record Corner(int x, int y) {
    }

    int rowY(int row) {
        return this.y + row * ROW_HEIGHT;
    }

    int bottom() {
        return this.rowY(this.rows);
    }

    /** The line under the cursor, or -1. The gap below a line belongs to it, so the hint does not flicker. */
    int rowAt(double mouseX, double mouseY) {
        if (mouseX < this.x || mouseX >= this.x + this.width || mouseY < this.y || mouseY >= this.bottom()) {
            return -1;
        }
        return (int) ((mouseY - this.y) / ROW_HEIGHT);
    }

    /**
     * Beside the cursor: right of it, or left of it where the screen ends. On a screen too narrow
     * for both it goes below or above the cursor. Always wholly on the screen.
     */
    static Corner hintCorner(int mouseX, int mouseY, int width, int height, int screenWidth, int screenHeight) {
        int x = mouseX + CURSOR_GAP;
        if (x + width + SCREEN_GAP > screenWidth) {
            x = mouseX - CURSOR_GAP - width;
        }
        int y = Math.min(mouseY - CURSOR_GAP, screenHeight - SCREEN_GAP - height);
        if (x < SCREEN_GAP) {
            x = SCREEN_GAP;
            y = mouseY + CURSOR_GAP;
            if (y + height + SCREEN_GAP > screenHeight) {
                y = mouseY - CURSOR_GAP - height;
            }
        }
        return new Corner(x, Math.max(SCREEN_GAP, y));
    }
}
