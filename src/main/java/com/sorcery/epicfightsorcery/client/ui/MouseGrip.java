package com.sorcery.epicfightsorcery.client.ui;

/**
 * The mouse holding something on the screen: from the press of the button until it is let go.
 * The thing follows with the point the mouse took hold of, so it does not jump under the cursor.
 */
final class MouseGrip {

    /** Tunes how far the mouse has to move with the button held before a press counts as dragging, in GUI pixels. */
    private static final double DRAG_START = 2.0;

    private final double pressX;
    private final double pressY;
    private final double insideX;
    private final double insideY;
    private boolean dragging;

    /**
     * @param left the left edge of what the mouse was pressed on
     * @param top  its top edge
     */
    MouseGrip(double mouseX, double mouseY, int left, int top) {
        this.pressX = mouseX;
        this.pressY = mouseY;
        this.insideX = mouseX - left;
        this.insideY = mouseY - top;
    }

    /**
     * The mouse is here now.
     *
     * @return true once it is dragging. A click with a small shake must not count as moved: a moved
     *         element no longer follows its usual place, such as the edge of the hotbar
     */
    boolean moveTo(double mouseX, double mouseY) {
        this.dragging |= Math.abs(mouseX - this.pressX) >= DRAG_START || Math.abs(mouseY - this.pressY) >= DRAG_START;
        return this.dragging;
    }

    /** True once the mouse moved far enough, also when it came back since. */
    boolean isDragging() {
        return this.dragging;
    }

    /** Where the left edge of the held thing belongs with the mouse here. */
    int left(double mouseX) {
        return (int) Math.round(mouseX - this.insideX);
    }

    int top(double mouseY) {
        return (int) Math.round(mouseY - this.insideY);
    }
}
