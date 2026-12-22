package com.sorcery.epicfightsorcery.client.book;

/**
 * How one living question mark moves: it sways on its line, hops, leans over in the air and lands.
 * <p>
 * No Minecraft classes, so it can be tested. Every mark has a rhythm of its own: the time from hop
 * to hop, the first hop, the height, the tilt and the size all follow from its number. No two of
 * the marks on one page share a rhythm, so they never move in step.
 *
 * @param lift  how far the mark is above its line, in GUI pixels
 * @param tilt  how far it leans, in degrees; positive is clockwise
 * @param scale its size; 1 is normal text
 */
record MarkMotion(float lift, float tilt, float scale) {

    /** The part of its time a mark spends in the air; the rest it only sways. */
    private static final double HOP_PART = 0.4;

    /** Milliseconds from hop to hop. The numbers have no common factor, so the marks drift apart. */
    private static final int[] PERIODS = {1103, 1409, 937, 1259, 1571, 1013, 1327, 881, 1481, 1163, 1621,
            1213, 1061, 1523, 1367, 977, 1291, 1447, 853, 907};

    /** How many marks can move at once before a rhythm comes back. */
    static final int DIFFERENT_MARKS = PERIODS.length;

    /**
     * @param mark   the mark's number on the page, from 0
     * @param millis any clock that keeps running
     */
    static MarkMotion at(int mark, long millis) {
        int number = Math.floorMod(mark, PERIODS.length);
        int period = PERIODS[number];
        // Its own start as well, so that the marks do not all hop when the clock is at zero.
        double turn = Math.floorMod(millis + number * 389L, (long) period) / (double) period;

        float height = 2.0F + 0.5F * (number % 3);     // 2 to 3 pixels
        float lean = number % 2 == 0 ? 14.0F : -17.0F; // neighbours lean to different sides
        float size = 1.1F + 0.1F * ((number * 2) % 3); // 1.1, 1.3, 1.2: a little larger than text

        if (turn >= HOP_PART) {
            // On the ground: a slow sway.
            double sway = Math.sin((turn - HOP_PART) / (1.0 - HOP_PART) * 2.0 * Math.PI);
            return new MarkMotion(0.0F, (float) (sway * lean * 0.3), size);
        }
        double hop = turn / HOP_PART;
        double up = Math.sin(hop * Math.PI);
        return new MarkMotion((float) (up * height), (float) (Math.sin(hop * 2.0 * Math.PI) * lean), size);
    }
}
