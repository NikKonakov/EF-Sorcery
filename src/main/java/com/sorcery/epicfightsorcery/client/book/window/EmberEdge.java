package com.sorcery.epicfightsorcery.client.book.window;

import java.util.function.LongFunction;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * The Trials page: gold embers rise beside the frame, and the frame shows how far the player is
 * ({@link TrialsLight}). Gold light climbs a side with every deed of its branch. A finished branch
 * sets its side on fire, and when all is done the arch burns too, and the lower beam glows as strongly. The page inside stays dark.
 */
public final class EmberEdge implements LivingEdge {

    private static final int BREATH_MILLIS = 5200;
    private static final int EMBERS = 34;

    /** Tunes how strong the light on the frame is where the player has got to, and in the fire. */
    private static final double LIT = 0.62;
    private static final double BURNING = 0.95;
    /** Tunes the light that is always there: it breathes, stronger in the lower beam. */
    private static final double RESTING = 0.07;
    private static final double RESTING_FOOT = 0.16;

    /** The length of a side of the frame, and how far the light of a finished one runs on along the upper beam. */
    private static final int SIDE = WindowArea.BOTTOM - WindowArea.TOP;
    private static final int HALF_BEAM = (WindowArea.RIGHT - WindowArea.LEFT) / 2;
    private static final int RUNS_ON = 110;
    /** The light ends softly over so many pixels. */
    private static final double SOFT = 42.0;

    /** Tunes how far the gold flames reach. They are lower than those of the Cursed Energy page. */
    private static final double REACH = 4.4;
    private static final int[] FLAME_ALPHA = {140, 215, 245};
    /** The opacity of the thin glow that falls on the page, from the frame inwards. More would make the page yellow. */
    private static final int[] RIM_ALPHA = {92, 54, 26, 10};
    /** Where the page is seen inside the frame. */
    private static final int INNER_LEFT = 22;
    private static final int INNER_TOP = 46;
    private static final int INNER_BOTTOM = 238;

    private final UiAccent accent;
    private final LongFunction<TrialsLight> light;
    private final Flames left;
    private final Flames right;
    private final Flames top;

    /**
     * @param ghostX the left edge of the ghost tab in the window; it does not burn
     * @param light  the light of the page at a moment of the clock
     */
    public EmberEdge(UiAccent accent, FrameShape shape, int ghostX, LongFunction<TrialsLight> light) {
        this.accent = accent;
        this.light = light;
        float[] heat = FireEdge.heatAround(shape, ghostX);
        this.left = new Flames(only(heat, 0, INNER_LEFT, false), REACH, 11L);
        this.right = new Flames(only(heat, WindowArea.WIDTH - INNER_LEFT, WindowArea.WIDTH, false), REACH, 13L);
        this.top = new Flames(only(heat, 0, WindowArea.WIDTH, true), REACH, 17L);
    }

    /** The heat beside the frame between two columns, or that above it. */
    private static float[] only(float[] heat, int fromX, int toX, boolean above) {
        float[] part = heat.clone();
        for (int at = 0; at < part.length; at++) {
            int x = at % WindowArea.WIDTH;
            boolean isAbove = at / WindowArea.WIDTH < WindowArea.TOP;
            if (x < fromX || x >= toX || isAbove != above) {
                part[at] = FireEdge.TOO_FAR;
            }
        }
        return part;
    }

    @Override
    public void behind(Canvas canvas, long millis) {
        TrialsLight now = this.light.apply(millis);
        this.burn(this.left, canvas, millis, now.leftDone());
        this.burn(this.right, canvas, millis, now.rightDone());
        this.burn(this.top, canvas, millis, now.all());
        for (int i = 0; i < EMBERS; i++) {
            double way = Backdrop.part(Backdrop.turn(millis, 3400 + i * 571 % 2600) + i * 0.618034);
            double place = Backdrop.part(i * 0.381966 + 0.11);
            int x;
            int y;
            if (i % 4 == 3) {
                // Under the foot of the frame: short-lived.
                x = 20 + (int) (place * (WindowArea.WIDTH - 40));
                y = 257 - (int) (way * 6.0);
            } else {
                int off = (int) Math.round(place * 6.0 + Math.sin(way * 8.0 + i) * 2.4);
                x = i % 2 == 0 ? 7 - off : WindowArea.WIDTH - 8 + off;
                y = 250 - (int) (way * (60.0 + 130.0 * Backdrop.part(i * 0.7548)));
            }
            int rgb = way < 0.25 ? this.accent.shine() : way < 0.6 ? this.accent.light() : this.accent.base();
            LivingEdge.dot(canvas, x, y, rgb, Math.min(1.0, way * 8.0) * (1.0 - way));
        }
    }

    private void burn(Flames flames, Canvas canvas, long millis, double strength) {
        if (strength > 0.0) {
            int[] alpha = new int[FLAME_ALPHA.length];
            for (int i = 0; i < alpha.length; i++) {
                alpha[i] = (int) Math.round(FLAME_ALPHA[i] * strength);
            }
            flames.draw(canvas, millis, this.accent, alpha);
        }
    }

    @Override
    public void shine(Light light, long millis) {
        TrialsLight now = this.light.apply(millis);
        double breath = Backdrop.breathe(millis, BREATH_MILLIS, 0.0);
        double time = Backdrop.turn(millis, Flames.LOOP_MILLIS) * 2.0 * Math.PI;
        LivingEdge.around(light, along -> {
            double fromLeft = fromLeftCorner(along);
            double fromRight = fromLeftCorner(mirrored(along));
            double wave = 0.9 + 0.1 * Math.sin(along / 7.0 + time * 6.0);
            double lit = Math.max(climbed(fromLeft, now.left(), now.leftDone()), climbed(fromRight, now.right(), now.rightDone()));
            double foot = fromLeft <= 0.0 || fromRight <= 0.0 ? 1.0 : 0.0; // the corners belong to the foot;
            double resting = RESTING * breath + foot * (RESTING_FOOT * breath + LIT * now.foot());
            return Math.max(Math.max(lit, resting), BURNING * now.all()) * wave;
        });
    }

    /**
     * How far a place on the frame is from the lower left corner: above zero up the left side and on
     * along the upper beam, below zero along the lower beam.
     */
    private static double fromLeftCorner(double along) {
        double upperBeam = 2.0 * HALF_BEAM;
        if (along <= upperBeam) {
            return SIDE + along;
        }
        if (along <= upperBeam + SIDE) {
            return 2.0 * SIDE + upperBeam; // the other side
        }
        double onLowerBeam = 2.0 * upperBeam + SIDE - along; // the way to the corner; none on the left side
        return -onLowerBeam;
    }

    /** The place on the other side of the frame that is as high. */
    private static double mirrored(double along) {
        return (2.0 * HALF_BEAM - along + WindowArea.AROUND) % WindowArea.AROUND;
    }

    /** The light of one branch at a place this far from its corner. */
    private static double climbed(double from, double share, double done) {
        if (share <= 0.0 || from < 0.0) {
            return 0.0;
        }
        double reach = share * SIDE + done * RUNS_ON;
        // The first gleam comes up softly too, not only the edge of the light.
        double strength = (LIT + (BURNING - LIT) * done) * Math.min(1.0, share * 8.0);
        return strength * Math.clamp((reach - from) / SOFT + 0.5, 0.0, 1.0);
    }

    /** The glow on the page's outermost pixels, where the frame burns. */
    @Override
    public void onTop(Canvas canvas, long millis) {
        TrialsLight now = this.light.apply(millis);
        double breath = 0.8 + 0.2 * Backdrop.breathe(millis, BREATH_MILLIS, 0.0);
        for (int i = 0; i < RIM_ALPHA.length; i++) {
            int strength = (int) Math.round(RIM_ALPHA[i] * breath);
            int leftX = INNER_LEFT + i;
            int rightX = WindowArea.WIDTH - INNER_LEFT - 1 - i;
            this.rim(canvas, leftX, INNER_TOP, leftX + 1, INNER_BOTTOM, strength * Math.max(now.leftDone(), now.all()));
            this.rim(canvas, rightX, INNER_TOP, rightX + 1, INNER_BOTTOM, strength * Math.max(now.rightDone(), now.all()));
            this.rim(canvas, INNER_LEFT, INNER_TOP + i, WindowArea.WIDTH - INNER_LEFT, INNER_TOP + i + 1, strength * now.all());
            this.rim(canvas, INNER_LEFT, INNER_BOTTOM - 1 - i, WindowArea.WIDTH - INNER_LEFT, INNER_BOTTOM - i, strength * now.all());
        }
    }

    private void rim(Canvas canvas, int x0, int y0, int x1, int y1, double strength) {
        int alpha = (int) Math.round(strength);
        if (alpha > 0) {
            canvas.fill(x0, y0, x1, y1, alpha << 24 | this.accent.base());
        }
    }
}
