package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.divergent.TimedHitRules;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The timed hit of the step Mastery. Section {@code timedHit}.
 * Read a value as {@code SorceryConfig.TIMED_HIT.name.get()}, only while a world is running.
 */
public final class TimedHitConfig {
    public final ModConfigSpec.BooleanValue enabled;
    public final ModConfigSpec.DoubleValue tapSeconds;
    public final ModConfigSpec.DoubleValue earlySeconds;
    public final ModConfigSpec.DoubleValue lagSeconds;
    public final ModConfigSpec.DoubleValue missSeconds;
    public final ModConfigSpec.DoubleValue damageTimes;

    TimedHitConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("The timed hit of the step Mastery: a tap of the energy key as the fist touches the enemy.",
            "The energy lands with the fist: at once in place of a second later, stronger, and without the stun of the second impact.",
            "Ordinary attacks of the bare hands only. A tap outside the window is a press like any other, and holds the next taps off for a moment. A held key times nothing.",
            "All numbers are first values; the balance comes later.").push("timedHit");
        enabled = file.track(builder.comment("The timed hit on or off. Off, the key works as before Mastery.").define("enabled", true));
        tapSeconds = file.track(builder
            .comment("Seconds after the touch in which a tap still counts, as the player sees it: 0.15 s are three game ticks.",
                "The server adds the way there and back of his connection, up to lagSeconds.")
            .defineInRange("tapSeconds", 0.15, 0.0, 2.0));
        earlySeconds = file.track(builder
            .comment("Seconds before the touch in which a tap counts already, for a hand that is a little early. 0.05 s is one game tick.",
                "Keep it short: the fastest fists land 0.1 s after the click, and a longer time here means 'press both keys together' for them.")
            .defineInRange("earlySeconds", 0.05, 0.0, 0.5));
        lagSeconds = file.track(builder
            .comment("By how many seconds at most the window grows for a slow connection: the server adds the way there and back it measures for the player.",
                "With a connection slower than this the tap arrives too late: the bonus is lost, the Focus is not. 0 = the window never grows.")
            .defineInRange("lagSeconds", 0.15, 0.0, 0.5));
        missSeconds = file.track(builder
            .comment("The pause after a miss: for this many seconds after a press of the energy key that timed nothing, no tap is a timed hit.",
                "That press still does what a press does. Without the pause, mashing the key would time every blow. 0 = no pause.")
            .defineInRange("missSeconds", 0.5, 0.0, 5.0));
        damageTimes = file.track(builder
            .comment("The energy of a timed hit deals this many times the damage of the second impact it replaces. 1 = the same.")
            .defineInRange("damageTimes", 1.5, 1.0, 10.0));
        builder.pop();
    }

    /** The numbers as plain values, for {@link TimedHitRules}. Like {@link SorceryConfig#ceTuning()}, call it only while a world is running. */
    public TimedHitRules.Tuning tuning() {
        return new TimedHitRules.Tuning(enabled.get(), tapSeconds.get().floatValue(),
            earlySeconds.get().floatValue(),
            lagSeconds.get().floatValue(),
            missSeconds.get().floatValue(),
            damageTimes.get().floatValue());
    }
}
