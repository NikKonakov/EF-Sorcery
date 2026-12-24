package com.sorcery.epicfightsorcery.client.ui;

/**
 * The strip with the two arrows at the top left of an element that has several looks, as plain
 * arithmetic, so {@code LookStripTest} checks it without a game window. Beside the arrows it has
 * two lines of text: the element's name, and the look's name with its place in the row.
 *
 * @param x     the left edge
 * @param y     the top edge
 * @param width the width, with the room for the text
 */
record LookStrip(int x, int y, int width) {

    static final int HEIGHT = UiButton.SIZE;
    /** Tunes the free space between the strip and the element: its frame on the arranging screen stands out by 2. */
    static final int GAP = 4;
    /** Tunes the free space between the arrows, and around the text. */
    static final int BETWEEN = 2;
    private static final int TEXT_PAD = 4;
    /** The two arrows alone. */
    static final int ARROWS = 2 * UiButton.SIZE + BETWEEN;

    /**
     * The strip of an element: above its top left corner, or below it where there is no room
     * above, and always on the screen.
     *
     * @param freeAbove the top edge of the highest look at this place, {@link UiElement#topOfLooks}:
     *                  the strip stands above that, so the next look does not grow under it
     * @param textWidth the width of the longer of the two lines
     */
    static LookStrip of(HudBox element, int freeAbove, int textWidth, UiSize screen) {
        int width = ARROWS + 2 * TEXT_PAD + textWidth;
        int above = freeAbove - GAP - HEIGHT;
        int top = above >= 0 ? above : element.y() + element.height() + GAP;
        return new LookStrip(HudSpots.onScreen(element.x() - BETWEEN, screen.width(), width),
            HudSpots.onScreen(top, screen.height(), HEIGHT), width);
    }

    int previousX() {
        return x;
    }

    int nextX() {
        return x + UiButton.SIZE + BETWEEN;
    }

    int textX() {
        return x + ARROWS + TEXT_PAD;
    }

    /** The whole strip, with the text. */
    HudBox box() {
        return new HudBox(x, y, width, HEIGHT);
    }

    /** The two arrows as a rectangle: what must not lie under the list, and what the mouse is on while it clicks through. */
    HudBox arrows() {
        return new HudBox(x, y, ARROWS, HEIGHT);
    }
}
