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
}
