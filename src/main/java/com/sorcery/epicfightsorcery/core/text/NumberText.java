package com.sorcery.epicfightsorcery.core.text;

import java.util.Locale;

/**
 * How the mod writes a number in chat, in the fight log and on the test panel.
 * <p>
 * Locale.ROOT keeps the decimal point a point on every computer; without it a Russian or a
 * German one writes "1,5".
 */
public final class NumberText {
    private static final float TICKS_PER_SECOND = 20.0F;

    private NumberText() {}

    public static String oneDecimal(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    public static String twoDecimals(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    /** Game ticks as seconds: 30 ticks are 1.5. */
    public static float inSeconds(long ticks) {
        return ticks / TICKS_PER_SECOND;
    }

    /**
     * A share from 0 to 1 as a rounded percentage, kept between 0 and 100.
     * <p>
     * A bar on the screen needs the other rule, {@code TestPanel.percent}: it never says 0% while
     * something is left, nor 100% before the bar is full.
     */
    public static int percent(float share) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, share)) * 100.0F);
    }
}
