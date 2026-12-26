package com.sorcery.epicfightsorcery.client.book;

/** The upper left corner of a hint on the cursor. No Minecraft classes. */
record HintCorner(int x, int y) {

    /** How far a hint keeps from the cursor and from the edge of the screen. */
    private static final int CURSOR_GAP = 10;
    private static final int SCREEN_GAP = 4;

    /**
     * Beside the cursor: right of it, or left of it where the screen ends. On a screen too narrow
     * for both it goes below or above the cursor. Always wholly on the screen.
     */
    static HintCorner of(int mouseX, int mouseY, int width, int height, int screenWidth, int screenHeight) {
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
        return new HintCorner(x, Math.max(SCREEN_GAP, y));
    }

    /** This place, moved only as far as it takes to stand wholly on the screen. */
    static HintCorner at(int x, int y, int width, int height, int screenWidth, int screenHeight) {
        return new HintCorner(Math.max(SCREEN_GAP, Math.min(x, screenWidth - SCREEN_GAP - width)),
                Math.max(SCREEN_GAP, Math.min(y, screenHeight - SCREEN_GAP - height)));
    }
}
