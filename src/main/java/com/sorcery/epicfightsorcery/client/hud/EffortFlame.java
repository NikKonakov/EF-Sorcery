package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/** The flame in the gates that says how much energy a blow costs ({@link BlowEffort}). It stands where the number was. */
final class EffortFlame {
    private EffortFlame() {}

    /** The room it needs at its highest: this many rows, and this many columns to each side of its middle. */
    static final int TALLEST = 16;
    static final int WIDEST = 13;
    /** Tunes its size at rest and what the highest effort adds, for the full room. */
    private static final float TALL = 6.5F;
    private static final float TALLER = 9.5F;
    private static final float WIDE = 5.0F;
    private static final float WIDER = 6.0F;

    /**
     * @param middle its middle column
     * @param foot   the row under its lowest one
     * @param room   how many rows are free above that
     * @param half   how many columns are free on each side of the middle one
     */
    static void draw(Canvas canvas, int middle, int foot, int room, int half, EnergyStatus status) {
        draw(canvas, middle, foot, room, half, status.effort(), status.calm() ? 0.0F : status.seconds());
    }

    /** The same flame for whoever has no status, such as the sign on a button: it stands still while {@code moves} does. */
    static void draw(Canvas canvas, int middle, int foot, int room, int half, float effort, float moves) {
        // In a small room even the resting flame has to be seen, so it shrinks less than the high one.
        float tall = Math.min(room, TALL * Math.min(1.0F, 0.4F + 0.6F * room / TALLEST) + TALLER * effort);
        float wide = (WIDE + WIDER * effort) * Math.min(1.0F, (float) half / WIDEST);
        for (int up = 0; up < tall; up++) {
            float height = (up + 0.5F) / tall;
            float swing = (float) Math.sin(moves * (3.0F + 4.0F * effort) + height * 3.0F) * height * (0.8F + effort);
            for (int beside = -Math.min(half, WIDEST); beside <= Math.min(half, WIDEST); beside++) {
                int color = color(beside, up, height, swing, wide, effort, moves);
                if (color != 0) {
                    canvas.fill(middle + beside, foot - up - 1, middle + beside + 1, foot - up, color);
                }
            }
        }
    }

    /** 0 outside the flame. A high middle tongue with a lower one on each side; the more effort, the more of it is white. */
    private static int color(int beside, int up, float height, float swing, float wide, float effort, float moves) {
        float tongue = 0.72F + 0.28F * (float) Math.cos((beside - swing) * Math.PI * 2.0F / (wide * 0.95F));
        if (height >= 1.0F || height > tongue) {
            return 0;
        }
        float ragged = (RoundPictures.noise(beside * 0.5F + 40.0F, up * 0.35F - moves * (3.0F + 6.0F * effort), 3) - 0.5F) * (0.35F + 0.35F * effort);
        float half = wide * (float) Math.pow(1.0F - height, 0.7F) * (0.85F + 0.9F * height) * Math.min(1.0F, 0.62F + 2.2F * height) * (1.0F + ragged);
        float away = Math.abs(beside - swing) / Math.max(0.6F, half);
        if (away > 1.0F) {
            return 0;
        }
        float heat = (1.0F - away) * (1.15F - height) * (0.55F + 0.75F * effort);
        return heat > 0.86F ? GateArt.WHITE : heat > 0.6F ? GateArt.ENERGY_BRIGHT : heat > 0.34F ? GateArt.ENERGY_LIGHT
            : heat > 0.12F ? GateArt.ENERGY_BASE : GateArt.ENERGY_DEEP;
    }
}
