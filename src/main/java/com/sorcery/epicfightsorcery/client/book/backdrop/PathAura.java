package com.sorcery.epicfightsorcery.client.book.backdrop;

/**
 * The light around the card of the path a player is on, in the path's own colour: a soft glow, slow
 * motes, and small flames for a Sorcerer. At the moment of the choice sparks fly off the card.
 * <p>
 * It lies outside the card and knows nothing of the card's frame or text. No Minecraft classes and
 * no state, like the backdrops.
 */
public final class PathAura {

    /** How far the light reaches from the card. The sparks of the choice fly to {@link #BURST_REACH}. */
    public static final int REACH = 6;
    public static final int BURST_REACH = 12;
    /** How long the sparks of the choice fly, in milliseconds. */
    public static final int BURST_LASTS = 900;

    private static final double[] GLOW = {0.34, 0.20, 0.10, 0.05};
    private static final int MOTES = 22;
    /** Without flames the motes are all there is to see, so there are more of them. */
    private static final int MOTES_ALONE = 48;
    private static final int BURST_SPARKS = 44;

    /**
     * @param rgb    the path's colour
     * @param flames true for small flames along the edges, false for motes alone
     * @param burst  how long ago the choice was made, 0 to 1 of {@link #BURST_LASTS}; 1 for long ago
     */
    public static void draw(Canvas canvas, int x, int y, int width, int height, int rgb, boolean flames,
                            double burst, long millis) {
        double strength = 0.75 + 0.25 * Backdrop.breathe(millis, 4200, 0.0) + 0.9 * (1.0 - burst);
        for (int ring = 0; ring < GLOW.length; ring++) {
            drawFrame(canvas, x, y, width, height, ring + 1, color(rgb, GLOW[ring] * strength));
        }
        if (flames) {
            drawFlames(canvas, x, y, width, height, rgb, millis);
        }
        drawMotes(canvas, x, y, width, height, rgb, flames ? MOTES : MOTES_ALONE, millis);
    }

    /** A frame one pixel wide, this far outside the card. */
    private static void drawFrame(Canvas canvas, int x, int y, int width, int height, int away, int color) {
        canvas.fill(x - away, y - away, x + width + away, y - away + 1, color);
        canvas.fill(x - away, y + height + away - 1, x + width + away, y + height + away, color);
        canvas.fill(x - away, y - away + 1, x - away + 1, y + height + away - 1, color);
        canvas.fill(x + width + away - 1, y - away + 1, x + width + away, y + height + away - 1, color);
    }

    /** Flames that lick up from the upper edge and climb along both sides. */
    private static void drawFlames(Canvas canvas, int x, int y, int width, int height, int rgb, long millis) {
        // Whole numbers of turns a minute, so that nothing jumps when the clock wraps.
        double time = Backdrop.turn(millis, 60_000) * 2.0 * Math.PI;
        int inner = brighter(rgb);
        for (int column = 0; column < width; column++) {
            double wave = Math.sin(column / 2.7 + time * 41.0) + Math.sin(column / 4.9 - time * 29.0)
                    + 0.8 * Math.sin(column / 1.7 + time * 67.0);
            int high = (int) Math.round(1.6 + wave * 1.4);
            if (high > 0) {
                canvas.fill(x + column, y - Math.min(high, REACH - 1), x + column + 1, y, color(rgb, 0.75));
            }
            if (high > 2) {
                canvas.fill(x + column, y - high + 2, x + column + 1, y, color(inner, 0.85));
            }
        }
        for (int row = 0; row < height; row++) {
            for (int side = 0; side < 2; side++) {
                double wave = Math.sin(row / 3.3 + time * 53.0 + side * 2.0) + Math.sin(row / 6.1 + time * 31.0 + side * 5.0);
                int wide = (int) Math.round(0.5 + wave * 1.1);
                if (wide > 0) {
                    int left = side == 0 ? x - wide : x + width;
                    canvas.fill(left, y + row, left + wide, y + row + 1, color(rgb, 0.6));
                }
            }
        }
    }

    /** Motes that leave the card's edge, float upwards and go out. */
    private static void drawMotes(Canvas canvas, int x, int y, int width, int height, int rgb, int motes,
                                  long millis) {
        for (int i = 0; i < motes; i++) {
            double way = Backdrop.part(Backdrop.turn(millis, 3700 + i * 431 % 2900) + i * 0.618034);
            double place = Backdrop.part(i * 0.381966 + 0.07);
            double drift = Math.sin(way * 6.0 + i) * 1.5;
            int moteX;
            int moteY;
            if (i % 3 == 0) {
                // Under the card.
                moteX = x + (int) Math.round(place * (width - 1) + drift);
                moteY = y + height + 5 - (int) (way * 5.0);
            } else {
                boolean left = i % 3 == 1;
                double off = 1.5 + 2.0 * way + drift * 0.5;
                moteX = left ? (int) Math.floor(x - 1 - off) : (int) Math.ceil(x + width + off);
                moteY = y + (int) (place * (height - 18)) + 18 - (int) (way * 18.0);
            }
            canvas.fill(moteX, moteY, moteX + 1, moteY + 1, color(i % 2 == 0 ? brighter(rgb) : rgb, Math.sin(way * Math.PI)));
        }
    }

    /** The sparks of the choice, for a moment in front of everything else. */
    public static void drawBurst(Canvas canvas, int x, int y, int width, int height, int rgb, double burst) {
        if (burst < 0.0 || burst >= 1.0) {
            return;
        }
        double middleX = x + width / 2.0;
        double middleY = y + height / 2.0;
        for (int i = 0; i < BURST_SPARKS; i++) {
            double angle = (i + Backdrop.part(i * 0.618034)) / BURST_SPARKS * 2.0 * Math.PI;
            double outX = Math.cos(angle);
            double outY = Math.sin(angle);
            // From the card's edge outwards.
            double edge = Math.min(width / 2.0 / Math.max(1.0E-6, Math.abs(outX)), height / 2.0 / Math.max(1.0E-6, Math.abs(outY)));
            double away = edge + 1.0 + (4.0 + i * 7 % 6) * Math.sqrt(burst);
            int sparkX = (int) Math.round(middleX + outX * away);
            int sparkY = (int) Math.round(middleY + outY * away);
            int size = i % 3 == 0 ? 2 : 1;
            canvas.fill(sparkX, sparkY, sparkX + size, sparkY + size, color(i % 2 == 0 ? brighter(rgb) : rgb, 1.0 - burst));
        }
    }

    /** Half way to white. */
    private static int brighter(int rgb) {
        return (rgb >> 1 & 0x7F7F7F) + 0x808080;
    }

    private static int color(int rgb, double strength) {
        return (int) Math.round(Math.clamp(strength, 0.0, 1.0) * 255.0) << 24 | rgb;
    }

    private PathAura() {
    }
}
