package com.sorcery.epicfightsorcery.client.fx;

import net.minecraft.util.Mth;

/**
 * The heart of a player who is badly hurt, as he sees and feels it: with every beat the edge of the picture closes in, a strong
 * beat and a weaker one after it, and then it rests. Near death it beats twice as fast and the colours of the world go.
 * <p>
 * Pure numbers, so that they can be tested; {@link ScreenSigns} draws them.
 */
final class LowHealthSign {

    /** Shares of the full health. Between hits low health can last for minutes, so the first one is not high. */
    static final float LOW = 0.30F;
    static final float NEAR_DEATH = 0.15F;
    private static final double SECONDS_TO_CHANGE = 0.4;
    private static final double BEAT = 1.2;
    private static final double FAST_BEAT = 0.6;
    private static final double COLORS_LOST = 0.75;

    /** 0 = he is well, 1 = low, 2 = near death; it glides from one to the next. */
    private double danger;
    /** Where the heart is between one beat and the next, 0 to 1. */
    private double beat;

    void update(float healthShare, double secondsPassed) {
        double now = healthShare <= 0.0F || healthShare > LOW ? 0.0 : healthShare > NEAR_DEATH ? 1.0 : 2.0;
        danger += Mth.clamp(now - danger, -secondsPassed / SECONDS_TO_CHANGE, secondsPassed / SECONDS_TO_CHANGE);
        beat = danger <= 0.0 ? 0.0 : (beat + secondsPassed / period()) % 1.0;
    }

    void forget() {
        danger = 0.0;
        beat = 0.0;
    }

    private double period() {
        return Mth.lerp(near(), BEAT, FAST_BEAT);
    }

    private double near() {
        return Mth.clamp(danger - 1.0, 0.0, 1.0);
    }

    private double isThere() {
        return Math.min(1.0, danger);
    }

    private double depth() {
        return isThere() * Mth.lerp(near(), 1.0, 1.6);
    }

    /** How strong the beat is in this moment, 0 to 1. */
    double pulse() {
        double seconds = beat * period();
        return isThere() * Math.max(blow(seconds - 0.08, 0.10), 0.72 * blow(seconds - 0.30, 0.14));
    }

    private static double blow(double seconds, double fades) {
        double share = seconds / (seconds < 0.0 ? 0.035 : fades);
        return Math.exp(-share * share);
    }

    /** The strength of the edge, 0 to 1. */
    double edge() {
        return isThere() * Math.min(1.0, (0.16 + 0.84 * pulse()) * (0.62 + 0.38 * depth() / 1.6));
    }

    /** How far the edge comes in, for {@link ScreenEdge#closes}. */
    double deep() {
        return 0.30 + 0.22 * depth();
    }

    /** The share of the picture that is cut off at each side: it gives way a little with every beat. */
    double push() {
        return 0.012 * depth() * pulse();
    }

    /** How much of its colours the world has lost, 0 to 1. A beat brings some of them back. */
    double lostColors() {
        return COLORS_LOST * near() * (1.0 - 0.55 * pulse());
    }
}
