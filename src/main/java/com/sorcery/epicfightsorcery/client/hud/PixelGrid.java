package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * A small picture that is worked out pixel by pixel and then drawn as short rows of rectangles.
 * The round looks of the energy display are made this way: no edge is ever blurred, and a unit
 * test can look at every pixel without a game window. Colors are 0xAARRGGBB, 0 is "nothing here".
 */
final class PixelGrid {

    private final int width;
    private final int height;
    private final int[] pixels;

    PixelGrid(int width, int height) {
        this.width = width;
        this.height = height;
        this.pixels = new int[width * height];
    }

    int width() {
        return this.width;
    }

    int height() {
        return this.height;
    }

    int at(int x, int y) {
        return this.pixels[y * this.width + x];
    }

    /** Colors one pixel. Outside the picture nothing happens, so a sign may reach over its edge. */
    void set(int x, int y, int color) {
        if (x >= 0 && x < this.width && y >= 0 && y < this.height) {
            this.pixels[y * this.width + x] = color;
        }
    }

    /** Colors a rectangle; right and bottom are not part of it. So whatever paints on a {@link Canvas} can paint here. */
    void fill(int left, int top, int right, int bottom, int color) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                this.set(x, y, color);
            }
        }
    }

    /** Lays a color over what is there, 0 = not at all, 1 = fully. */
    void over(int x, int y, int color, float share) {
        if (x >= 0 && x < this.width && y >= 0 && y < this.height) {
            int below = this.at(x, y);
            this.set(x, y, below == 0 ? Math.round(share * 255.0F) << 24 | color & 0xFFFFFF : mix(below, color, share));
        }
    }

    /** Paints the picture with its top left corner at (left, top): one rectangle for each run of one color in a row. */
    void draw(Canvas canvas, int left, int top) {
        for (int y = 0; y < this.height; y++) {
            int start = 0;
            while (start < this.width) {
                int color = this.at(start, y);
                int end = start + 1;
                while (end < this.width && this.at(end, y) == color) {
                    end++;
                }
                if (color != 0) {
                    canvas.fill(left + start, top + y, left + end, top + y + 1, color);
                }
                start = end;
            }
        }
    }

    /** A color between two others: 0 gives the first, 1 the second. The first one's opacity stays. */
    static int mix(int from, int to, float share) {
        int color = from & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 0xFF;
            int b = to >> shift & 0xFF;
            color |= Math.round(a + (b - a) * share) << shift;
        }
        return color;
    }
}
