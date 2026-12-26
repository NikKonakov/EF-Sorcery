package com.sorcery.epicfightsorcery.client.book.window;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/** The Path page, the calm start: moonlight walks slowly around the frame, and pale dust rises beside it. */
public final class MoonEdge implements LivingEdge {

    /** Tunes the time in which each of the two glints goes half way around. */
    private static final int WALK_MILLIS = 12_000;
    private static final int DUST = 26;

    private final UiAccent accent;

    public MoonEdge(UiAccent accent) {
        this.accent = accent;
    }

    @Override
    public void behind(Canvas canvas, long millis) {
        for (int i = 0; i < DUST; i++) {
            double way = Backdrop.part(Backdrop.turn(millis, 7000 + i * 977 % 6000) + i * 0.618034);
            boolean left = i % 2 == 0;
            int off = (int) Math.round(Backdrop.part(i * 0.381966) * 5.0 + Math.sin(way * 7.0 + i) * 2.0);
            int x = left ? 7 - off : WindowArea.WIDTH - 8 + off;
            int y = 252 - (int) (way * (60.0 + 120.0 * Backdrop.part(i * 0.7548)));
            double strength = 0.65 * Math.sin(way * Math.PI);
            LivingEdge.dot(canvas, x, y, this.accent.light(), strength);
            if (i % 4 == 0) {
                LivingEdge.dot(canvas, x, y + 1, this.accent.base(), strength * 0.5);
            }
        }
    }

    @Override
    public void shine(Light light, long millis) {
        double half = WindowArea.AROUND / 2.0;
        double at = Backdrop.turn(millis, WALK_MILLIS) * half;
        LivingEdge.around(light, along -> {
            // Two glints on opposite sides, so one of them is always on its way.
            double away = Math.min(WindowArea.between(along, at), WindowArea.between(along, at + half));
            return 0.5 * LivingEdge.bell(away, 12.0) + 0.32 * LivingEdge.bell(away, 36.0);
        });
    }
}
