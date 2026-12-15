package com.example.efsorcery.vfx.client;

import com.example.efsorcery.vfx.SorcerySounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/**
 * Adaptive combat music by vertical layering:
 * all stems start together and loop in sync; intensity only changes each stem's volume.
 *
 *   calm      : vanilla music
 *   combat    : base + drums
 *   Zone      : base + drums + zone lead
 *   Black Flash: one-shot stinger on top
 *
 * Combat ends 8 seconds after the last hit dealt or taken; the stems fade out and vanilla music returns.
 */
public final class CombatMusic {
    /** Off for v0.1 (Dec 14 decision): no combat music in the first release. Flip to true once the .ogg stems exist. */
    public static final boolean ENABLED = false;

    private static final int COMBAT_TIMEOUT_TICKS = 8 * 20;

    private static LayerSound base;
    private static LayerSound drums;
    private static LayerSound zone;
    private static int ticksSinceCombat = Integer.MAX_VALUE;
    private static boolean inZone;

    private CombatMusic() {}

    /** Call on every hit the local player deals or takes (e.g. from a tiny server ping, or BlackFlashFx). */
    public static void markCombat() {
        ticksSinceCombat = 0;
    }

    public static void setZone(boolean active) {
        inZone = active;
        if (active) markCombat();
    }

    public static void stinger() {
        if (!ENABLED) return;
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forMusic(SorcerySounds.STINGER_BLACK_FLASH.get()));
    }

    static boolean isPlaying() {
        return base != null;
    }

    static void tick() {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            clear();
            return;
        }
        // Fallback combat detection that needs no packet: the player was just hurt.
        if (mc.player.hurtTime > 0) markCombat();
        // Zone keeps the fight music going even between hits.
        if (inZone) markCombat();
        if (ticksSinceCombat < Integer.MAX_VALUE) ticksSinceCombat++;

        boolean inCombat = ticksSinceCombat < COMBAT_TIMEOUT_TICKS;
        if (inCombat && base == null) start(mc.getSoundManager());
        if (base == null) return;

        base.setTarget(inCombat ? 1.0F : 0.0F);
        drums.setTarget(inCombat ? 1.0F : 0.0F);
        zone.setTarget(inCombat && inZone ? 1.0F : 0.0F);

        if (!inCombat && base.isSilent() && drums.isSilent() && zone.isSilent()) {
            clear();
        }
    }

    private static void start(SoundManager sounds) {
        // Stop vanilla music now instead of waiting for its track to end.
        Minecraft.getInstance().getMusicManager().stopPlaying();
        base = new LayerSound(SorcerySounds.COMBAT_BASE.get());
        drums = new LayerSound(SorcerySounds.COMBAT_DRUMS.get());
        zone = new LayerSound(SorcerySounds.COMBAT_ZONE.get());
        // Same tick, so the stems start (almost) together.
        sounds.play(base);
        sounds.play(drums);
        sounds.play(zone);
    }

    static void clear() {
        if (base != null) {
            base.kill();
            drums.kill();
            zone.kill();
        }
        base = drums = zone = null;
        ticksSinceCombat = Integer.MAX_VALUE;
    }

    /** Keeps vanilla music from starting on top of ours. */
    static void onSelectMusic(SelectMusicEvent event) {
        if (isPlaying()) {
            event.overrideMusic(null);
        }
    }
}
