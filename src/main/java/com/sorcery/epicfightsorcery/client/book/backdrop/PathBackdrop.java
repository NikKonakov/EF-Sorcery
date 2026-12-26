package com.sorcery.epicfightsorcery.client.book.backdrop;

/**
 * The Path page: one road of light comes up from below and parts into three, one towards each card.
 * Sparks travel along the roads.
 */
public final class PathBackdrop extends Backdrop {

    /** Human, Sorcerer, Heavenly Restriction: warm, violet, cold. */
    private static final int[] ROAD_COLORS = {0xC79A58, 0x8A4DF0, 0x4C86C8};
    /** How far left or right of the middle each road ends. */
    private static final int[] ROAD_ENDS = {-96, 0, 96};
    private static final int SPARK = 0xF0E8FF;
    private static final int SPARKS_PER_ROAD = 6;
    private static final int TRAVEL_MILLIS = 5200;

    public PathBackdrop() {
        super(0xFF05050D, new StarField(11L, 120, 0xC7A8FF));
    }

    @Override
    protected void drawEnergy(long millis) {
        for (int road = 0; road < ROAD_COLORS.length; road++) {
            int rgb = ROAD_COLORS[road];
            for (int y = 0; y < HEIGHT; y += 2) {
                int x = roadX(road, y, millis);
                double strength = 0.18 + 0.16 * y / HEIGHT;
                this.glow(x - 3, y, 7, 2, rgb, strength * 0.5);
                this.glow(x - 1, y, 3, 2, rgb, strength);
                this.glow(x, y, 1, 2, rgb, strength * 1.8);
            }
            for (int spark = 0; spark < SPARKS_PER_ROAD; spark++) {
                double way = part(turn(millis, TRAVEL_MILLIS) + spark / (double) SPARKS_PER_ROAD + road * 0.07);
                int y = (int) ((1.0 - way) * HEIGHT);
                double strength = Math.sin(way * Math.PI);
                for (int tail = 0; tail < 8; tail++) {
                    int x = roadX(road, y + tail, millis);
                    this.dot(x, y + tail, SPARK, strength * (0.95 - tail * 0.12));
                    this.glow(x - 1, y + tail, 3, 1, rgb, strength * (0.6 - tail * 0.07));
                }
            }
        }
    }

    /**
     * Makes the road of the path a player is on brighter. It goes over the finished backdrop.
     *
     * @param road the road's place, left to right from 0
     */
    public static void lightRoad(Canvas canvas, int road, long millis) {
        double breath = 0.7 + 0.3 * breathe(millis, 4200, 0.0);
        for (int y = 0; y < HEIGHT; y += 2) {
            int x = roadX(road, y, millis);
            for (int wide = 3; wide >= 0; wide--) {
                int alpha = (int) (breath * (wide == 0 ? 150 : 62 - wide * 14));
                canvas.fill(x - wide, y, x + wide + 1, y + 2, alpha << 24 | ROAD_COLORS[road]);
            }
        }
    }

    /** The roads are one at the foot of the page and stand apart from the middle of it upwards. */
    private static int roadX(int road, int y, long millis) {
        double up = Math.clamp((HEIGHT - y) / 70.0, 0.0, 1.0);
        double apart = up * up * (3.0 - 2.0 * up); // eases in and out, so the fork is round
        double sway = Math.sin(y / 19.0 + turn(millis, 9000) * 2.0 * Math.PI + road * 2.1) * 2.5 * up;
        return (int) Math.round(WIDTH / 2.0 + ROAD_ENDS[road] * apart + sway);
    }
}
