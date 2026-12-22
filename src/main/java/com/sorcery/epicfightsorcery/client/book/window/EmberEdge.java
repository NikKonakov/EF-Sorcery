package com.sorcery.epicfightsorcery.client.book.window;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/** The page of deeds: the frame glows from below like metal over a hearth, and gold embers rise at its sides. */
public final class EmberEdge implements LivingEdge {

    private static final int BREATH_MILLIS = 5200;
    private static final int EMBERS = 34;
    private static final int BAND = 4;
    /** Above this height only the breath is seen, not the hearth. */
    private static final int WARM_FROM = 150;

    private final UiAccent accent;

    public EmberEdge(UiAccent accent) {
        this.accent = accent;
    }

    @Override
    public void behind(Canvas canvas, long millis) {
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

    @Override
    public void shine(Light light, long millis) {
        double breath = Backdrop.breathe(millis, BREATH_MILLIS, 0.0);
        for (int y = 0; y < WindowArea.HEIGHT; y += BAND) {
            double warm = Math.max(0.0, (y - WARM_FROM) / 100.0);
            double strength = Math.min(1.0, warm) * (0.22 + 0.30 * breath) + 0.09 * breath;
            if (strength >= FAINTEST) {
                light.shine(0, y, WindowArea.WIDTH, y + BAND, strength);
            }
        }
    }
}
