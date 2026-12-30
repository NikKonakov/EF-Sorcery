package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.defense.PerfectDodgeRules;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The perfect dodge of the bare-hand styles: when a dodge counts as one and how often. Section {@code perfectDodge}.
 * Read the values through {@link #tuning}, only while a world is running.
 */
public final class PerfectDodgeConfig {
    public final ModConfigSpec.BooleanValue enabled;
    public final ModConfigSpec.DoubleValue lastMomentSeconds;
    public final ModConfigSpec.DoubleValue tricksterSeconds;
    public final ModConfigSpec.BooleanValue oneForOne;

    PerfectDodgeConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();
        PerfectDodgeRules.Tuning start = PerfectDodgeRules.Tuning.START;

        builder.comment("The perfect dodge: a dash or dodge of a bare-hand style that an enemy's blow goes past at the last moment gives back",
            "the stamina it cost, and its rest is over at once. Once in each move. An arrow, a slime's touch and the bite of a creature",
            "Epic Fight does not animate do not count, and neither do the dash of Base, which blocks, and that of the Powerhouse, which takes the blows.",
            "All numbers are first guesses for the playtest.").push("perfectDodge");
        enabled = file.track(builder.comment("The perfect dodge on or off.").define("enabled", start.on()));
        lastMomentSeconds = file.track(builder
            .comment("Base, Brawler and Powerhouse: the blow has to come within so many seconds after the dash or dodge began.",
                "A zombie's fist lands about half a second after its swing begins, so 0.2 means: dodge when the fist is on its way,",
                "not when it is raised.",
                "0.05 or more above the style's protected time, every blow it dodges counts.")
            .defineInRange("lastMomentSeconds", ConfigFile.asWritten(start.lastMomentSeconds()), 0.0, 2.0));
        tricksterSeconds = file.track(builder
            .comment("The same for the Trickster. The start value is longer than his protection, so the moment never matters for him.")
            .defineInRange("tricksterSeconds", ConfigFile.asWritten(start.tricksterSeconds()), 0.0, 2.0));
        oneForOne = file.track(builder
            .comment("After a perfect dodge the next one needs a blow of your own that landed, or the rest the style has after that move.",
                "Off: every dodge at the last moment comes back, also while running away.")
            .define("oneForOne", start.oneForOne()));
        builder.pop();
    }

    /** The numbers as plain values, for {@link PerfectDodgeRules}. Call it only while a world is running. */
    public PerfectDodgeRules.Tuning tuning() {
        return new PerfectDodgeRules.Tuning(enabled.get(), (float) SorceryConfig.BALANCE.timingWindow(lastMomentSeconds.get()),
            (float) SorceryConfig.BALANCE.timingWindow(tricksterSeconds.get()), oneForOne.get());
    }
}
