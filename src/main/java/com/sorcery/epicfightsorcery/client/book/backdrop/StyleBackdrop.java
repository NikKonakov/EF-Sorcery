package com.sorcery.epicfightsorcery.client.book.backdrop;

import java.util.Random;

/**
 * The Style page: a slow galaxy that turns around the first step of the diagram. Its arms wind the
 * same way as the diagram. Its {@link StarTrail} says in which colours it shines.
 */
public final class StyleBackdrop extends Backdrop {

    /** The middle of the galaxy, and of the diagram in front of it. */
    public static final int CENTER_X = WIDTH / 2;
    public static final int CENTER_Y = 98;

    /** The one the book draws, on the Style page and in the window where a style is chosen. */
    public static final StyleBackdrop GALAXY = new StyleBackdrop();

    /** Half the height of the light in the middle. */
    private static final int CORE = 48;
    private static final int DUST = 620;
    private static final int ARMS = 2;
    private static final int TURN_MILLIS = 90_000;

    private final double[] distance = new double[DUST];
    private final double[] angle = new double[DUST];
    private final double[] strength = new double[DUST];
    private final int[] size = new int[DUST];
    /** The colours of the frame being drawn. */
    private StarTrail trail = StarTrail.VIOLET;

    public StyleBackdrop() {
        super(0xFF04040B, new StarField(37L, 110, 0xC08CFF));
        Random random = new Random(41L);
        for (int i = 0; i < DUST; i++) {
            double out = Math.sqrt(random.nextDouble());
            double spread = random.nextGaussian() * (0.16 + 0.22 * (1.0 - out));
            this.distance[i] = out;
            this.angle[i] = i % ARMS * (2.0 * Math.PI / ARMS) + out * 5.2 + spread;
            this.strength[i] = (0.30 + random.nextDouble() * 0.45) * (1.25 - out * 0.8);
            this.size[i] = random.nextInt(5) == 0 ? 2 : 1;
        }
    }

    /** Paints the frame for this moment in these colours. */
    public void draw(Canvas target, long millis, StarTrail colours) {
        this.trail = colours;
        this.draw(target, millis);
        this.trail = StarTrail.VIOLET;
    }

    @Override
    protected void drawEnergy(long millis) {
        double pulse = breathe(millis, 5200, 0.0);
        for (int row = -CORE; row < CORE; row += 2) {
            // A soft light in the middle: three ovals inside each other, drawn in strips.
            for (int oval = 1; oval <= 3; oval++) {
                double high = CORE * oval / 3.0;
                double part = (row + 1) / high;
                if (Math.abs(part) < 1.0) {
                    int half = (int) Math.round(Math.sqrt(1.0 - part * part) * high * 1.9);
                    this.glow(CENTER_X - half, CENTER_Y + row, 2 * half, 2, this.trail.core(), 0.06 + 0.035 * pulse);
                }
            }
        }
        double turned = turn(millis, TURN_MILLIS) * 2.0 * Math.PI;
        for (int i = 0; i < DUST; i++) {
            double out = this.distance[i];
            double at = this.angle[i] + turned;
            int x = CENTER_X + (int) Math.round(Math.cos(at) * out * 165.0);
            int y = CENTER_Y + (int) Math.round(Math.sin(at) * out * 92.0);
            // A wave of light runs outwards along the arms.
            double wave = breathe(millis, 4600, -out * 1.5);
            this.glow(x, y, this.size[i], this.size[i], this.trail.at(out), this.trail.strength() * this.strength[i] * (0.65 + 0.95 * wave));
        }
    }
}
