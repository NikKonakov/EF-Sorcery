package com.sorcery.epicfightsorcery.client.ui;

import java.util.List;

/**
 * The buttons beside a part of the interface that is no window, as plain arithmetic, so
 * {@code PartStripTest} checks at every interface scale that each of them can be hit. The F7
 * screen shows one strip at a time, that of the part the mouse is on, so two strips never lie on
 * each other.
 *
 * @param x       the left edge
 * @param y       the top edge
 * @param size    how wide and high a button is
 * @param buttons the buttons, from left to right
 */
record PartStrip(int x, int y, int size, List<PartButton> buttons) {

    /** Tunes the width and height of a button: a sign with two free pixels around it. */
    private static final int BUTTON = UiIcon.SIZE + 4;
    /** Tunes the free space between two buttons. */
    static final int BETWEEN = 1;
    /** Tunes the free space between the strip and the part: the part's frame stands out by 2. */
    static final int GAP = 4;

    /**
     * How wide and high a button is: at least 32 pixels of the screen. Only at the "GUI Scale" 1
     * that takes a button of twice the size.
     */
    static int buttonSize(int guiScale) {
        return guiScale <= 1 ? 2 * BUTTON : BUTTON;
    }

    /**
     * The strip of a part: above its top left corner, or below it where there is no room above,
     * and always wholly on the screen.
     *
     * @param freeAbove the top edge of the highest look at this place, {@link UiElement#topOfLooks}:
     *                  the strip stands above that, so the next look does not grow under it
     */
    static PartStrip of(HudBox part, int freeAbove, List<PartButton> buttons, UiSize screen, int guiScale) {
        int size = buttonSize(guiScale);
        int width = buttons.size() * (size + BETWEEN) - BETWEEN;
        int above = freeAbove - GAP - size;
        int top = above >= 0 ? above : part.y() + part.height() + GAP;
        // The frame's corners stand out by 2 at the left, so the strip starts with them.
        return new PartStrip(HudSpots.onScreen(part.x() - 2, screen.width(), width),
            HudSpots.onScreen(top, screen.height(), size), size, buttons);
    }

    HudBox box() {
        return new HudBox(x, y, buttons.size() * (size + BETWEEN) - BETWEEN, size);
    }

    HudBox buttonBox(int index) {
        return new HudBox(x + index * (size + BETWEEN), y, size, size);
    }

    /** The button at this point of the screen, or null. */
    PartButton buttonAt(double pointX, double pointY) {
        for (int i = 0; i < buttons.size(); i++) {
            if (buttonBox(i).contains(pointX, pointY)) {
                return buttons.get(i);
            }
        }
        return null;
    }

    /**
     * True on the strip, in the narrow space around it, and on all of the way between it and its part:
     * the strip stands above the part's highest look, so that way can be long. The mouse on it does not
     * lose the strip.
     */
    boolean keeps(HudBox part, double pointX, double pointY) {
        HudBox box = box();
        if (new HudBox(box.x() - GAP, box.y() - GAP, box.width() + 2 * GAP, box.height() + 2 * GAP).contains(pointX, pointY)) {
            return true;
        }
        if (part == null) {
            return false;
        }
        int top = Math.min(box.y() + box.height(), part.y() + part.height());
        int bottom = Math.max(box.y(), part.y());
        HudBox both = box.around(part);
        return bottom > top && new HudBox(both.x(), top, both.width(), bottom - top).contains(pointX, pointY);
    }
}
