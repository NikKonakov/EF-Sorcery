package com.sorcery.epicfightsorcery.client.book.window;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * The Style page: every few seconds a blow lands on the frame and cracks it, and after a moment a
 * second shock runs out from the same spot. That is Divergent Fist: the hit, then its echo.
 */
public final class StrikeEdge implements LivingEdge {

    /** Tunes the time from one blow to the next, and when in it the blow and its echo come. */
    static final int BLOW_EVERY = 6500;
    static final int BLOW_AT = 300;
    static final int ECHO_AT = 1050;

    /** Where the blows land, one after the other: the right side, the foot, the left side. */
    static final int[][] SPOTS = {{325, 112}, {100, 245}, {14, 170}};

    /** Pixels a second at which a crack opens and at which a shock runs along the frame. */
    private static final double CRACK_SPEED = 300.0;
    private static final double SHOCK_SPEED = 210.0;
    /** More pixels than any crack has. */
    private static final int ALL_OPEN = 10_000;
    private static final int STAR_MILLIS = 200;
    private static final int CHIPS = 14;
    private static final int CHIPS_MILLIS = 800;

    private final UiAccent accent;
    private final BooleanSupplier calm;
    private final List<List<Crack>> cracks = new ArrayList<>();

    /** @param calm says true for a player who wants fewer flashes: the cracks glow, but nothing bursts */
    public StrikeEdge(UiAccent accent, FrameShape shape, BooleanSupplier calm) {
        this.accent = accent;
        this.calm = calm;
        for (int i = 0; i < SPOTS.length; i++) {
            this.cracks.add(crack(shape, SPOTS[i][0], SPOTS[i][1], new Random(60 + i)));
        }
    }

    /**
     * One line of a crack, pixel by pixel.
     *
     * @param starts how many pixels of the main crack are open before this line begins to open
     */
    private record Crack(int starts, int[] x, int[] y) {
    }

    /** A main crack both ways along the beam, and on each of them two short side branches. */
    private static List<Crack> crack(FrameShape shape, int x, int y, Random random) {
        boolean upright = Math.abs(x - WindowArea.WIDTH / 2) > 140;
        List<Crack> all = new ArrayList<>();
        for (int way = -1; way <= 1; way += 2) {
            Crack main = mainCrack(shape, x, y, way, upright, random);
            all.add(main);
            for (double part : new double[] {0.3, 0.62}) {
                int from = (int) (main.x().length * part);
                if (main.x().length > 8) {
                    all.add(branch(shape, main.x()[from], main.y()[from], way, upright, from, random.nextBoolean() ? 1 : -1));
                }
            }
        }
        return all;
    }

    private static Crack mainCrack(FrameShape shape, int x, int y, int way, boolean upright, Random random) {
        List<int[]> path = new ArrayList<>();
        int length = 30 + random.nextInt(22);
        int turn = 2 + random.nextInt(3);
        int side = 1;
        for (int i = 0; i < length; i++) {
            x += upright ? 0 : way;
            y += upright ? way : 0;
            if (--turn == 0) {
                // It steps to one side every few pixels, mostly back and forth.
                turn = 2 + random.nextInt(4);
                side = random.nextInt(4) < 3 ? -side : side;
                int asideX = x + (upright ? side : 0);
                int asideY = y + (upright ? 0 : side);
                if (shape.has(asideX, asideY)) {
                    x = asideX;
                    y = asideY;
                }
            }
            if (!shape.has(x, y)) {
                break;
            }
            path.add(new int[] {x, y});
        }
        return line(0, path);
    }

    private static Crack branch(FrameShape shape, int x, int y, int way, boolean upright, int starts, int side) {
        List<int[]> path = new ArrayList<>();
        for (int i = 1; i < 6; i++) {
            int across = side * i;
            int ahead = way * (i / 2 + 1);
            int atX = x + (upright ? across : ahead);
            int atY = y + (upright ? ahead : across);
            if (shape.has(atX, atY)) {
                path.add(new int[] {atX, atY});
            }
        }
        return line(starts, path);
    }

    private static Crack line(int starts, List<int[]> path) {
        return new Crack(starts, path.stream().mapToInt(at -> at[0]).toArray(), path.stream().mapToInt(at -> at[1]).toArray());
    }

    /** Which spot is hit now, and for how long this turn has been going on. */
    private static int spotAt(long millis) {
        return (int) Math.floorMod(Math.floorDiv(millis, (long) BLOW_EVERY), (long) SPOTS.length);
    }

    private static int sinceTurn(long millis) {
        return (int) Math.floorMod(millis, (long) BLOW_EVERY);
    }

    @Override
    public void behind(Canvas canvas, long millis) {
        if (this.calm.getAsBoolean()) {
            return;
        }
        int[] spot = SPOTS[spotAt(millis)];
        for (int start : new int[] {BLOW_AT, ECHO_AT}) {
            int since = sinceTurn(millis) - start;
            if (since < 0) {
                continue;
            }
            if (since < STAR_MILLIS) {
                this.drawStar(canvas, spot, since / (double) STAR_MILLIS);
            }
            if (since < CHIPS_MILLIS) {
                this.drawChips(canvas, spot, since / 1000.0, start);
            }
        }
    }

    /** Short rays around the spot. */
    private void drawStar(Canvas canvas, int[] spot, double way) {
        for (int ray = 0; ray < 10; ray++) {
            double angle = ray / 10.0 * 2.0 * Math.PI + 0.2;
            int end = (int) (5.0 + 12.0 * way + 4.0 * Backdrop.part(ray * 0.618034));
            for (int away = 3; away < end; away++) {
                LivingEdge.dot(canvas, spot[0] + (int) Math.round(Math.cos(angle) * away), spot[1] + (int) Math.round(Math.sin(angle) * away),
                        away < 9 ? this.accent.light() : this.accent.base(), 1.3 * (1.0 - way));
            }
        }
    }

    /** Chips of the frame that fly off and fall. */
    private void drawChips(Canvas canvas, int[] spot, double seconds, int number) {
        for (int i = 0; i < CHIPS; i++) {
            double angle = Backdrop.part(i * 0.618034 + number * 0.37) * 2.0 * Math.PI;
            double speed = 22.0 + 34.0 * Backdrop.part(i * 0.381966 + number * 0.11);
            int x = spot[0] + (int) Math.round(Math.cos(angle) * speed * seconds);
            int y = spot[1] + (int) Math.round(Math.sin(angle) * speed * seconds + 50.0 * seconds * seconds);
            LivingEdge.dot(canvas, x, y, i % 3 == 0 ? this.accent.shine() : this.accent.light(), 1.0 - seconds * 1000.0 / CHIPS_MILLIS);
        }
    }

    @Override
    public void shine(Light light, long millis) {
        this.drawShocks(light, SPOTS[spotAt(millis)], sinceTurn(millis));
    }

    @Override
    public void onTop(Canvas canvas, long millis) {
        int now = spotAt(millis);
        int since = sinceTurn(millis);
        double slow = Backdrop.breathe(millis, 3700, 0.0);
        for (int i = 0; i < SPOTS.length; i++) {
            if (i == now) {
                this.drawFresh(canvas, this.cracks.get(i), since);
            } else {
                // The older cracks keep a low glow until the next blow on their spot.
                this.drawCracks(canvas, this.cracks.get(i), ALL_OPEN, this.accent.base(), 0.34 + 0.12 * slow);
            }
        }
    }

    private void drawShocks(Light light, int[] spot, int since) {
        if (since < BLOW_AT) {
            return;
        }
        int from = WindowArea.along(spot[0], spot[1]);
        double most = this.calm.getAsBoolean() ? 0.3 : 0.55;
        LivingEdge.around(light, along -> {
            double away = WindowArea.between(along, from);
            return most * (0.75 * shock(away, since - BLOW_AT) + shock(away, since - ECHO_AT));
        });
    }

    /** A front that runs out from the spot and leaves a short trail. */
    private static double shock(double away, int millis) {
        if (millis < 0) {
            return 0.0;
        }
        double ahead = away - millis / 1000.0 * SHOCK_SPEED;
        return Math.exp(-millis / 530.0) * LivingEdge.bell(ahead, ahead > 0.0 ? 6.0 : 30.0);
    }

    private void drawFresh(Canvas canvas, List<Crack> crack, int since) {
        if (since < BLOW_AT) {
            // The frame heals just before it is hit again.
            this.drawCracks(canvas, crack, ALL_OPEN, this.accent.base(), 0.34 * (1.0 - since / (double) BLOW_AT));
            return;
        }
        int open = (int) ((since - BLOW_AT) / 1000.0 * CRACK_SPEED);
        double heat = Math.exp(-(since - BLOW_AT) / 900.0);
        if (since > ECHO_AT) {
            heat = Math.max(heat, Math.exp(-(since - ECHO_AT) / 1100.0));
        }
        int rgb = heat > 0.9 && !this.calm.getAsBoolean() ? this.accent.shine() : heat > 0.42 ? this.accent.light() : this.accent.base();
        this.drawCracks(canvas, crack, open, rgb, 0.40 + 0.45 * Math.min(1.0, heat * 1.3));
    }

    private void drawCracks(Canvas canvas, List<Crack> cracks, int open, int rgb, double strength) {
        for (Crack crack : cracks) {
            int length = Math.min(crack.x().length, open - crack.starts());
            for (int i = 0; i < length; i++) {
                // A dark lip beside the light makes it a gap and not a wire.
                LivingEdge.dot(canvas, crack.x()[i] + 1, crack.y()[i], 0x060308, strength * 0.7);
                LivingEdge.dot(canvas, crack.x()[i], crack.y()[i], rgb, strength);
            }
        }
    }
}
