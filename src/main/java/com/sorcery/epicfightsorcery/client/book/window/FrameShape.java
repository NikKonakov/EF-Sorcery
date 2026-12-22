package com.sorcery.epicfightsorcery.client.book.window;

/**
 * Which pixels of the window belong to its frame. The living edges ask it where a flame can stand
 * and where a crack can run, so they follow the picture when the picture changes. No Minecraft
 * classes: {@code BookWindow} fills it from the texture, a test from the same file.
 */
public final class FrameShape {

    private final boolean[] solid = new boolean[WindowArea.WIDTH * WindowArea.HEIGHT];

    /** Adds one pixel. Outside the window it is ignored. */
    public void add(int x, int y) {
        if (inside(x, y)) {
            this.solid[y * WindowArea.WIDTH + x] = true;
        }
    }

    public boolean has(int x, int y) {
        return inside(x, y) && this.solid[y * WindowArea.WIDTH + x];
    }

    static boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < WindowArea.WIDTH && y < WindowArea.HEIGHT;
    }
}
