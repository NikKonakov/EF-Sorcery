package com.sorcery.epicfightsorcery.sound;

import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

/**
 * The voice of cursed energy: one sound in several shapes, heard wherever energy is spent, so that a player knows it from the bowl
 * of the Focus (the author: "the Focus and the energy have to differ"). It lies over the sound the move has anyway and takes
 * nothing away from it. The breath under a foot of the quick dash is played by the clients, where its print is drawn
 * ({@code client/fx/QuickLegsLook}).
 * <p>
 * Server only. Each method is one moment, called after the rule has taken its price.
 */
public final class EnergyVoice {
    private EnergyVoice() {}

    /** Under the knock of a block or the ring of a parry, which stay the louder ones. */
    private static final float UNDER_A_GUARD = 0.7F;

    /** Energy went out of his guard, as with the Thorns. */
    public static void atAGuard(ServerPlayer player) {
        play(player, SorcerySounds.ENERGY_VOICE_HOLD.get(), UNDER_A_GUARD);
    }

    /** Energy goes into his legs: the quick dash begins. */
    public static void flaresUp(ServerPlayer player) {
        play(player, SorcerySounds.ENERGY_VOICE_FLARE.get(), 1.0F);
    }

    /** Energy bursts out of him, as in the way into the plain style's stance. */
    public static void burstsOut(ServerPlayer player) {
        play(player, SorcerySounds.ENERGY_VOICE_BURST.get(), 1.0F);
    }

    private static void play(ServerPlayer player, SoundEvent sound, float volume) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound, player.getSoundSource(), volume, 1.0F);
    }
}
