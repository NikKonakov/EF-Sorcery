package com.sorcery.epicfightsorcery.client.book.window;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;

/**
 * The measures of the book's window: how large its pictures are, where the page lies in them, and
 * how far along the frame a place is. No Minecraft classes.
 * <p>
 * All numbers are GUI pixels from the upper left corner of the window's picture. The still frame
 * keeps {@link #AIR} pixels away from the picture's edge. So with that air left out the window is
 * 320 x 240, Minecraft's smallest screen, and only flames and sparks reach outside.
 */
public final class WindowArea {

    public static final int WIDTH = 340;
    public static final int HEIGHT = 260;
    public static final int AIR = 10;

    /** Where the page's upper left corner lies in the window. */
    public static final int PAGE_X = 20;
    public static final int PAGE_Y = 44;
    static final int PAGE_RIGHT = PAGE_X + Backdrop.WIDTH;
    static final int PAGE_BOTTOM = PAGE_Y + Backdrop.HEIGHT;

    /** The line in the middle of the frame's four beams. */
    public static final int LEFT = 16;
    static final int TOP = 40;
    public static final int RIGHT = 324;
    public static final int BOTTOM = 244;

    /** The way around the frame along that line. */
    static final int AROUND = 2 * (RIGHT - LEFT) + 2 * (BOTTOM - TOP);

    /** How far along the frame a place is: clockwise from the upper left corner, 0 up to {@link #AROUND}. */
    static int along(int x, int y) {
        int nearX = Math.clamp(x, LEFT, RIGHT);
        int nearY = Math.clamp(y, TOP, BOTTOM);
        int toTop = Math.abs(y - TOP);
        int toRight = Math.abs(x - RIGHT);
        int toBottom = Math.abs(y - BOTTOM);
        int toLeft = Math.abs(x - LEFT);
        int nearest = Math.min(Math.min(toTop, toBottom), Math.min(toLeft, toRight));
        if (nearest == toTop) {
            return nearX - LEFT;
        }
        if (nearest == toRight) {
            return RIGHT - LEFT + nearY - TOP;
        }
        if (nearest == toBottom) {
            return RIGHT - LEFT + BOTTOM - TOP + RIGHT - nearX;
        }
        return (2 * (RIGHT - LEFT) + BOTTOM - TOP + BOTTOM - nearY) % AROUND;
    }

    /** The shorter way between two places on the frame. */
    static double between(double a, double b) {
        double way = Math.abs(a - b) % AROUND;
        return Math.min(way, AROUND - way);
    }

    /** Whether a pixel lies on the page. The frame is around it. */
    static boolean inPage(int x, int y) {
        return x >= PAGE_X && x < PAGE_RIGHT && y >= PAGE_Y && y < PAGE_BOTTOM;
    }

    /** Whether a pixel at one of the two sides lies on the rope around the beam. The upper one ends in a fringe. */
    static boolean onRope(int x, int y) {
        boolean side = x < PAGE_X + 5 || x >= PAGE_RIGHT - 5;
        return side && (y >= 57 && y <= 73 || y >= 213 && y <= 225);
    }

    private WindowArea() {
    }
}
