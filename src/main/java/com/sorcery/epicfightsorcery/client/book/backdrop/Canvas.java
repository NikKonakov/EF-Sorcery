package com.sorcery.epicfightsorcery.client.book.backdrop;

/**
 * What a backdrop paints on: filled rectangles, and nothing else. In the game this is
 * {@code GuiGraphics.fill}; a test paints into an array.
 */
@FunctionalInterface
public interface Canvas {

    /** Fills from (x0, y0) up to, not including, (x1, y1). The colour is 0xAARRGGBB. */
    void fill(int x0, int y0, int x1, int y1, int color);
}
