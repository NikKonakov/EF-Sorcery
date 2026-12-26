package com.sorcery.epicfightsorcery.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the specials become with Focus ({@code special/StrengthenedForm}). Section {@code strengthened}. From which step on they may carry energy at all is
 * {@code special.energyFrom}, and how late something comes by itself is {@code divergent.impactDelaySeconds}.
 * Read a value as {@code SorceryConfig.STRENGTHENED.name.get()}, only while a world is running.
 */
public final class StrengthenedConfig {
    public final ModConfigSpec.DoubleValue lateSeconds;
    public final ModConfigSpec.DoubleValue pushStaysSeconds;
    public final ModConfigSpec.DoubleValue returnJabShare;

    StrengthenedConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();
        builder.comment("Specials with Focus: the same move, and a new part. All of these are first guesses; nobody has played them yet.").push("strengthened");
        lateSeconds = file.track(builder
            .comment("Focus may still be pressed so many seconds after the blow of a special whose new part comes later than the blow.",
                "0 = only until it lands.")
            .defineInRange("lateSeconds", 0.5, 0.0, 3.0));
        pushStaysSeconds = file.track(builder
            .comment("Base's push with both hands: the one enemy who stays is bent over until Base can act again, and so many seconds more. The next hit takes the hold over.",
                "No single hold is longer than divergent.hold.longestAnswerSeconds, whatever stands here.")
            .defineInRange("pushStaysSeconds", 1.5, 0.0, 3.0));
        returnJabShare = file.track(builder
            .comment("Base's Return Blow: the part of the price that each of the two jabs takes when it lands, and that its echo carries. The last blow gets the rest.")
            .defineInRange("returnJabShare", 0.25, 0.0, 0.5));
        builder.pop();
    }
}
