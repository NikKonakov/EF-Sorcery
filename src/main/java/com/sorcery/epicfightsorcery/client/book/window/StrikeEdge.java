package com.sorcery.epicfightsorcery.client.book.window;

import java.util.ArrayList;
import java.util.List;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * The Style page: the frame is still until a black lightning hits it. Then chips fly, a shock runs
 * around the frame, and after a moment a second shock runs out from the same spot. That is Divergent
 * Fist: the hit, then its echo. The spot keeps a {@link FrameWound} that heals.
 * <p>
 * Nothing cracks by itself (the author, 2026-12-25). Until then blows without a cause landed here
 * every few seconds.
 */
public final class StrikeEdge implements LivingEdge {

    /** Milliseconds from the hit to its echo. */
    static final int ECHO_AFTER = 750;

    /** Pixels a second at which a shock runs along the frame, and how brightly it shines. */
    private static final double SHOCK_SPEED = 210.0;
    private static final double SHOCK_LIGHT = 0.55;
    private static final int STAR_MILLIS = 200;
    private static final int CHIPS = 14;
    private static final int CHIPS_MILLIS = 800;

    private final UiAccent accent;
    private final FrameShape shape;
    /** The hits whose wounds may not have healed yet. */
    private final List<Blow> blows = new ArrayList<>();

    /**
     * One hit.
     *
     * @param when the clock's milliseconds at which it lands
     */
    private record Blow(int x, int y, long when, FrameWound wound) {
    }

    public StrikeEdge(UiAccent accent, FrameShape shape) {
        this.accent = accent;
        this.shape = shape;
    }

    @Override
    public void struck(long seed, int x, int y, long when) {
        this.blows.removeIf(blow -> when - blow.when() >= FrameWound.LASTS);
        this.blows.add(new Blow(x, y, when, new FrameWound(seed, x, y, this.shape)));
    }

    @Override
    public void behind(Canvas canvas, long millis) {
        for (Blow blow : this.blows) {
            for (int start : new int[] {0, ECHO_AFTER}) {
                long since = millis - blow.when() - start;
                if (since >= 0 && since < STAR_MILLIS) {
                    this.drawStar(canvas, blow, since / (double) STAR_MILLIS);
                }
                if (since >= 0 && since < CHIPS_MILLIS) {
                    this.drawChips(canvas, blow, since / 1000.0, start);
                }
            }
        }
    }

    /** Short rays around the spot. */
    private void drawStar(Canvas canvas, Blow blow, double way) {
        for (int ray = 0; ray < 10; ray++) {
            double angle = ray / 10.0 * 2.0 * Math.PI + 0.2;
            int end = (int) (5.0 + 12.0 * way + 4.0 * Backdrop.part(ray * 0.618034));
            for (int away = 3; away < end; away++) {
                LivingEdge.dot(canvas, blow.x() + (int) Math.round(Math.cos(angle) * away), blow.y() + (int) Math.round(Math.sin(angle) * away),
                        away < 9 ? this.accent.light() : this.accent.base(), 1.3 * (1.0 - way));
            }
        }
    }

    /** Chips of the frame that fly off and fall. */
    private void drawChips(Canvas canvas, Blow blow, double seconds, int number) {
        for (int i = 0; i < CHIPS; i++) {
            double angle = Backdrop.part(i * 0.618034 + number * 0.37) * 2.0 * Math.PI;
            double speed = 22.0 + 34.0 * Backdrop.part(i * 0.381966 + number * 0.11);
            int x = blow.x() + (int) Math.round(Math.cos(angle) * speed * seconds);
            int y = blow.y() + (int) Math.round(Math.sin(angle) * speed * seconds + 50.0 * seconds * seconds);
            LivingEdge.dot(canvas, x, y, i % 3 == 0 ? this.accent.shine() : this.accent.light(), 1.0 - seconds * 1000.0 / CHIPS_MILLIS);
        }
    }

    @Override
    public void shine(Light light, long millis) {
        if (this.blows.isEmpty()) {
            return;
        }
        LivingEdge.around(light, along -> {
            double strength = 0.0;
            for (Blow blow : this.blows) {
                double away = WindowArea.between(along, WindowArea.along(blow.x(), blow.y()));
                long since = millis - blow.when();
                strength += 0.75 * shock(away, since) + shock(away, since - ECHO_AFTER);
            }
            // A lightning can hit two places at once: their shocks do not add up to more than one.
            return SHOCK_LIGHT * Math.min(1.0, strength);
        });
    }

    /** A front that runs out from the spot and leaves a short trail. */
    private static double shock(double away, long millis) {
        if (millis < 0) {
            return 0.0;
        }
        double ahead = away - millis / 1000.0 * SHOCK_SPEED;
        return Math.exp(-millis / 530.0) * LivingEdge.bell(ahead, ahead > 0.0 ? 6.0 : 30.0);
    }

    @Override
    public void onTop(Canvas canvas, long millis) {
        for (Blow blow : this.blows) {
            blow.wound().draw(canvas, millis - blow.when());
        }
    }
}
