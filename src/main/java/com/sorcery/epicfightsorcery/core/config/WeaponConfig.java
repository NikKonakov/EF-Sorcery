package com.sorcery.epicfightsorcery.core.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The fighting styles with a weapon in the hand. Section {@code styleWeapon}. */
public final class WeaponConfig {
    public final ModConfigSpec.BooleanValue daggersTurnView;

    WeaponConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();
        builder.comment("A Sorcerer who fights with a weapon of his style.").push("styleWeapon");
        daggersTurnView = file.track(builder
            .comment("The Trickster's two daggers: when he comes out behind the enemy he has kicked, the player's view turns to that enemy in a quarter of a second.",
                "Off: it stays where it was.")
            .define("daggersTurnView", true));
        builder.pop();
    }
}
