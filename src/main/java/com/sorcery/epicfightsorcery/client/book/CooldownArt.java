package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * The chains over a special move that is on cooldown: the crossed chains of a closed place
 * ({@link ClosedArt}), so that a player knows them. No Minecraft classes.
 * <p>
 * They run in from the four corners when the cooldown begins, hang lower and lower while it runs,
 * and tear in the middle when it is over; then a light goes over the icon. Under the
 * crossing, where a padlock would hang, a dark plate carries the number of seconds; the number
 * itself is the caller's.
 */
public final class CooldownArt {

    /** Where the chains lie. */
    public enum Place {
        /** Over the window of the slot, 40 pixels wide. */
        SLOT(40, ClosedArt.LARGE_LINK, 5.0, true),
        /**
         * Over the small window of a move that the slot does not show. One chain, from the upper right
         * to the lower left: two would hide the sign, and the number stands in the lower right corner,
         * as on a stack of items.
         */
        SMALL(18, ClosedArt.SMALL_LINK, 2.0, false);

        /** The width and the height, in GUI pixels. */
        public final int size;
        private final String[] link;
        /** How much lower the middle of the chains hangs at the end than at the start. */
        private final double loose;
        private final boolean crossed;

        Place(int size, String[] link, double loose, boolean crossed) {
            this.size = size;
            this.link = link;
            this.loose = loose;
            this.crossed = crossed;
        }
    }

    /** All times are in ticks. The chains are across after this long. */
    static final double ARRIVE = 5.0;
    /** After the end: the torn chains have fallen out of the place, and the light has gone over it. */
    static final double FALLEN = 9.0;
    public static final double OVER = 12.0;
    private static final double LIGHT_FROM = 4.0;

    /** How fast a torn chain falls, in places per tick and tick, and how far it flies to its side, in places per tick. */
    private static final double FALL = 0.016;
    private static final double FLING = 0.035;

    /** The plate: its height, how far its middle is below the middle of the slot, and the room beside the number. */
    private static final int PLATE_HEIGHT = 18;
    public static final int PLATE_BELOW = 9;
    private static final int PLATE_ROOM = 2;
    /** Dark enough for the number on every sign, and the sign still shows through. */
    private static final int PLATE = 0xC8120C22;

    private static final int LIGHT_WIDTH = 5;
    private static final int LIGHT = 0x90FFF6E0;

    /**
     * The chains. They stay inside the place.
     *
     * @param since ticks since the cooldown began
     * @param left  ticks until it is over; below zero it has been over for so long
     */
    public static void drawChains(Canvas canvas, Place place, int x, int y, double since, double left) {
        if (left <= -FALLEN) {
            return;
        }
        int size = place.size;
        int step = place.link.length;
        double middle = size / 2.0;
        double outside = (1.0 - smooth(since / ARRIVE)) * middle;
        double slack = slack(place, since, left);
        double torn = Math.max(0.0, -left);
        char[][] metal = new char[size][size];
        // Counted from the middle to both ends, so that the chain is the same on both sides of the tear.
        int links = (int) Math.ceil(middle / step);
        for (boolean mirrored : place.crossed ? new boolean[] {false, true} : new boolean[] {true}) {
            for (int link = -links; link < links; link++) {
                double start = middle + link * step;
                double fromMiddle = (start + step / 2.0 - middle) / middle;
                double side = Math.signum(fromMiddle);
                double along = side * outside;
                double hang = slack * Math.max(0.0, 1.0 - fromMiddle * fromMiddle);
                double fallen = FALL * size * torn * torn * (1.3 - 0.6 * Math.min(1.0, Math.abs(fromMiddle)));
                double flung = side * FLING * size * torn;
                stamp(metal, place.link, (int) Math.round(start + along + flung), (int) Math.round(start + along + hang + fallen), mirrored);
            }
        }
        ChainArt.drawRows(canvas, ClosedArt.outlined(metal), x, y);
    }

    private static double slack(Place place, double since, double left) {
        double way = Math.clamp(since / Math.max(1.0, since + left), 0.0, 1.0);
        return place.loose * way * way;
    }

    /**
     * The plate for the number, so that it can be read on every sign. Over the chains of the slot.
     *
     * @param number the width of the number that stands on it
     */
    public static void drawPlate(Canvas canvas, int x, int y, int number) {
        int width = number + 2 * PLATE_ROOM;
        int x0 = x + (Place.SLOT.size - width) / 2;
        int y0 = y + (Place.SLOT.size - PLATE_HEIGHT) / 2 + PLATE_BELOW;
        // Without its four corners.
        canvas.fill(x0 + 1, y0, x0 + width - 1, y0 + 1, PLATE);
        canvas.fill(x0, y0 + 1, x0 + width, y0 + PLATE_HEIGHT - 1, PLATE);
        canvas.fill(x0 + 1, y0 + PLATE_HEIGHT - 1, x0 + width - 1, y0 + PLATE_HEIGHT, PLATE);
    }

    /** A band of light that goes over the place once, from the upper left to the lower right, when the move is ready again. */
    public static void drawLight(Canvas canvas, Place place, int x, int y, double left) {
        double way = (-left - LIGHT_FROM) / (OVER - LIGHT_FROM);
        if (way <= 0.0 || way >= 1.0) {
            return;
        }
        int size = place.size;
        int front = (int) Math.round(way * (2 * size + LIGHT_WIDTH));
        for (int row = 0; row < size; row++) {
            int from = Math.max(0, front - LIGHT_WIDTH - row);
            int to = Math.min(size, front - row);
            if (from < to) {
                canvas.fill(x + from, y + row, x + to, y + row + 1, LIGHT);
            }
        }
    }

    /** The number on the chains: whole seconds, and never 0 while the move still waits. */
    public static int seconds(double left) {
        return (int) Math.ceil(left / 20.0);
    }

    private static void stamp(char[][] metal, String[] link, int left, int top, boolean mirrored) {
        int size = metal.length;
        for (int row = 0; row < link.length; row++) {
            for (int column = 0; column < link.length; column++) {
                char letter = link[row].charAt(column);
                int x = left + column;
                int y = top + row;
                if (letter != '.' && x >= 0 && y >= 0 && x < size && y < size) {
                    metal[y][mirrored ? size - 1 - x : x] = letter;
                }
            }
        }
    }

    /** From 0 to 1, slow at both ends. */
    private static double smooth(double way) {
        double inside = Math.clamp(way, 0.0, 1.0);
        return inside * inside * (3.0 - 2.0 * inside);
    }

    private CooldownArt() {
    }
}
