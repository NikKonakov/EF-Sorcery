package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * The eye of a gate while the Focus is activated (the author, Dec 26: "when you activate the Focus, the
 * eye opens wider and shines"). It is nearly twice as high as the open eye of the picture, with a narrow
 * burning iris, so that it differs by its shape too from the eye of a full Focus, which shines as well.
 * <p>
 * It is painted with rectangles, because it moves: it tears open, a wave runs from it to the frame, and
 * then its light goes slowly up and down. A player who turned flashes off gets it open and still.
 */
final class ArmedEye {
    private ArmedEye() {}

    /** Tunes how long the light of the press lasts, and one breath of the eye after it, in seconds. */
    private static final float FLARE_SECONDS = 0.3F;
    private static final float BREATH_SECONDS = 1.3F;
    /** Tunes how long the lids take to open. */
    private static final float OPENS_SECONDS = 0.09F;

    /** Half the size of the eye in the window of the high gates, from its middle pixel. */
    static final int HALF_WIDTH = 10;
    static final int HALF_HEIGHT = 7;
    /** The same for the eye in the low gate's keystone. */
    static final int SMALL_HALF_WIDTH = 9;
    static final int SMALL_HALF_HEIGHT = 5;
    /** The wave of the press ends here, on the frame of the window. */
    private static final int WAVE_ENDS = 19;

    private static final int FLAMES = 3;
    private static final int FLAME_STEP = 4;

    private static final int NIGHT = 0xFF081A3C;
    private static final int DEEP = 0xFF123C86;
    private static final int BRIGHT = 0xFF2FD0F5;
    private static final int LIGHT_BEHIND = 0x1B62C8;

    /** The eye in the window of a high gate. (cx, cy) is its middle pixel. */
    static void large(Canvas canvas, int cx, int cy, EnergyStatus status) {
        float armed = status.press().armed();
        float breath = breath(armed, status.calm());
        for (int y = -HALF_WIDTH; y < HALF_WIDTH; y++) {
            int half = (int) Math.sqrt(HALF_WIDTH * HALF_WIDTH - y * y);
            canvas.fill(cx - half, cy + y, cx + half + 1, cy + y + 1, alpha(0.18F + 0.12F * breath) | LIGHT_BEHIND);
        }
        eye(canvas, cx, cy, HALF_WIDTH, HALF_HEIGHT, status);
        for (int flame = 0; flame < FLAMES; flame++) {
            int x = (flame - FLAMES / 2) * FLAME_STEP;
            int foot = cy - lid(x, HALF_WIDTH, HALF_HEIGHT * opening(armed)) - 1;
            boolean tall = !status.calm() && Math.sin(status.seconds() * 5.0F + flame * 2.3F) > 0.0;
            canvas.fill(cx + x, foot, cx + x + 1, foot + 1, GateArt.FOCUS_LIGHT);
            if (tall) {
                canvas.fill(cx + x, foot - 1, cx + x + 1, foot, GateArt.FOCUS_BLUE);
            }
        }
        float flare = flare(armed, status.calm());
        if (flare > 0.0F) {
            wave(canvas, cx, cy, HALF_WIDTH + (1.0F - flare) * (WAVE_ENDS - HALF_WIDTH), alpha(flare * 0.8F) | GateArt.WHITE & 0xFFFFFF);
        }
    }

    /** The eye in the low gate's keystone: it is larger than the stone. */
    static void small(Canvas canvas, int cx, int cy, EnergyStatus status) {
        eye(canvas, cx, cy, SMALL_HALF_WIDTH, SMALL_HALF_HEIGHT, status);
    }

    private static void eye(Canvas canvas, int cx, int cy, int halfWidth, int halfHeight, EnergyStatus status) {
        float armed = status.press().armed();
        float breath = breath(armed, status.calm());
        // The next blow of a held key lights it up as the press did.
        float flare = status.motion().flash() && !status.calm() ? 1.0F : flare(armed, status.calm());
        eye(canvas, cx, cy, halfWidth, halfHeight, opening(armed), breath, flare);
    }

    /** The same eye for whoever has no status, such as the sign on a button. */
    static void eye(Canvas canvas, int cx, int cy, int halfWidth, int halfHeight, float open, float breath, float flare) {
        float height = halfHeight * open;
        for (int x = -halfWidth; x <= halfWidth; x++) {
            int reach = lid(x, halfWidth, height);
            int nextReach = lid(Math.abs(x) + 1, halfWidth, height);
            canvas.fill(cx + x, cy - reach - 1, cx + x + 1, cy + reach + 2, GateArt.DARK);
            for (int y = -reach; y <= reach; y++) {
                int away = Math.abs(y);
                int color = away == reach || away >= nextReach
                    ? GateBars.mix(y < 0 ? GateArt.ICE : GateArt.FOCUS_LIGHT, GateArt.WHITE, 0.55F * breath)
                    : inside(Math.abs(x) / (float) halfWidth, away / (float) halfHeight, breath);
                canvas.fill(cx + x, cy + y, cx + x + 1, cy + y + 1,
                    flare > 0.7F ? GateArt.WHITE : GateBars.mix(color, GateArt.ICE, flare * 0.8F));
            }
        }
    }

    /** The iris is a narrow upright spindle: white in the middle, ice, then darker blue. Both numbers go from the middle, 0, to the lids, 1. */
    private static int inside(float beside, float up, float breath) {
        float iris = beside * 3.45F + up * 1.13F;
        if (beside == 0.0F && up < 0.65F) {
            return GateArt.WHITE;
        }
        return iris < 0.75F ? GateBars.mix(GateArt.ICE, GateArt.WHITE, 0.5F * breath)
            : iris < 1.25F ? BRIGHT
            : iris < 1.9F ? GateBars.mix(DEEP, GateArt.FOCUS_BLUE, 0.35F + 0.5F * breath)
            : NIGHT;
    }

    /** How far the lids are from the middle of the eye in this column. */
    static int lid(int x, int halfWidth, float height) {
        float side = Math.min(1.0F, Math.abs(x) / (halfWidth + 0.4F));
        return Math.round(height * (1.0F - side * side));
    }

    /** One thin ring, pixel by pixel. */
    private static void wave(Canvas canvas, int cx, int cy, float radius, int color) {
        int reach = (int) radius + 1;
        for (int y = -reach; y <= reach; y++) {
            for (int x = -reach; x <= reach; x++) {
                if (Math.abs(Math.sqrt(x * x + y * y) - radius) < 0.6) {
                    canvas.fill(cx + x, cy + y, cx + x + 1, cy + y + 1, color);
                }
            }
        }
    }

    private static float opening(float armed) {
        return Math.min(1.0F, 0.55F + 0.45F * armed / OPENS_SECONDS);
    }

    /** 1 at the press, 0 when its light has gone. */
    private static float flare(float armed, boolean calm) {
        return calm ? 0.0F : Math.max(0.0F, 1.0F - armed / FLARE_SECONDS);
    }

    /** The slow light of the waiting eye, 0 to 1. */
    static float breath(float armed, boolean calm) {
        return calm ? 0.6F : 0.5F + 0.5F * (float) Math.cos(armed / BREATH_SECONDS * 2.0 * Math.PI);
    }

    private static int alpha(float share) {
        return Math.round(255.0F * share) << 24;
    }
}
