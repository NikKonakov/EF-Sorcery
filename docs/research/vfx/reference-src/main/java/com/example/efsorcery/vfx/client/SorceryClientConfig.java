package com.example.efsorcery.vfx.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Player-side effect settings (config/efsorcery-client.toml, also editable in the Mods menu).
 * All getters are safe to call before the file is loaded: they return the defaults.
 */
public final class SorceryClientConfig {
    public enum Backend { AUTO, LODESTONE, OWN_CODE }

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<Backend> BACKEND;
    private static final ModConfigSpec.DoubleValue PARTICLES;
    private static final ModConfigSpec.DoubleValue CAMERA_SHAKE;
    private static final ModConfigSpec.DoubleValue SCREEN_FLASH;
    private static final ModConfigSpec.BooleanValue DARK_FRAME;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("effects");
        BACKEND = b.comment("Who draws particles and shake. AUTO = Lodestone if installed, else the mod's own code.")
                .translation("efsorcery.config.backend")
                .defineEnum("backend", Backend.AUTO);
        PARTICLES = b.comment("Multiplier on Sorcery particle counts, on top of the vanilla Particles setting.")
                .translation("efsorcery.config.particles")
                .defineInRange("particles", 1.0, 0.0, 2.0);
        CAMERA_SHAKE = b.comment("Multiplier on Sorcery camera shake and kick. Vanilla Distortion Effects still applies.")
                .translation("efsorcery.config.cameraShake")
                .defineInRange("cameraShake", 1.0, 0.0, 1.0);
        SCREEN_FLASH = b.comment("Multiplier on the Black Flash and Zone screen overlays.")
                .translation("efsorcery.config.screenFlash")
                .defineInRange("screenFlash", 1.0, 0.0, 1.0);
        DARK_FRAME = b.comment("Show the dark frame on Black Flash. Turn off if flashing screens bother you.")
                .translation("efsorcery.config.darkFrame")
                .define("darkFrame", true);
        b.pop();
        SPEC = b.build();
    }

    private SorceryClientConfig() {}

    public static Backend backend() {
        return SPEC.isLoaded() ? BACKEND.get() : Backend.AUTO;
    }

    public static float particles() {
        return SPEC.isLoaded() ? PARTICLES.get().floatValue() : 1.0F;
    }

    public static float cameraShake() {
        return SPEC.isLoaded() ? CAMERA_SHAKE.get().floatValue() : 1.0F;
    }

    public static float screenFlash() {
        return SPEC.isLoaded() ? SCREEN_FLASH.get().floatValue() : 1.0F;
    }

    public static boolean darkFrame() {
        return !SPEC.isLoaded() || DARK_FRAME.get();
    }
}
