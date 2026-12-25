package com.sorcery.epicfightsorcery.client.ui;

/**
 * The rectangle a part of the HUD takes on the screen, in GUI pixels. The arranging screen draws a
 * frame around it and tests whether the mouse is on it.
 */
public record HudBox(int x, int y, int width, int height) {

    /** True when the point is on the rectangle. */
    public boolean contains(double pointX, double pointY) {
        return HudSpots.contains(x, y, width, height, pointX, pointY);
    }

    /** True when the two rectangles have any part in common. */
    public boolean overlaps(HudBox other) {
        return sharedArea(other) > 0;
    }

    /**
     * This rectangle, moved straight up when it lies on that bar until one pixel is free between
     * them, or down below it when there is no room above. It is not moved sideways.
     */
    public HudBox clearOf(HudBox bar) {
        if (!overlaps(bar)) {
            return this;
        }
        int above = bar.y() - 1 - height;
        return new HudBox(x, above >= 0 ? above : bar.y() + bar.height() + 1, width, height);
    }

    /** The smallest rectangle that holds both. */
    HudBox around(HudBox other) {
        int left = Math.min(x, other.x());
        int top = Math.min(y, other.y());
        return new HudBox(left, top, Math.max(x + width, other.x() + other.width()) - left,
            Math.max(y + height, other.y() + other.height()) - top);
    }

    /** How many pixels the two rectangles have in common. */
    int sharedArea(HudBox other) {
        int wide = Math.min(x + width, other.x() + other.width()) - Math.max(x, other.x());
        int high = Math.min(y + height, other.y() + other.height()) - Math.max(y, other.y());
        return Math.max(0, wide) * Math.max(0, high);
    }
}
