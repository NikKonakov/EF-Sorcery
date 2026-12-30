package com.sorcery.epicfightsorcery.effects.sound;

import com.sorcery.epicfightsorcery.energy.focus.ChargeEffects;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

/**
 * The voice of cursed energy: one sound in several shapes, heard wherever energy is spent, so that a player knows it from the bowl
 * of the Focus (the author: "the Focus and the energy have to differ"). It lies over the sound the move has anyway and takes
 * nothing away from it. Every skill of cursed energy that takes its price is heard with it, in the shape that fits what the energy does. The breath under a foot of the quick dash is played by the clients, where its print is drawn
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

    /** Energy takes hold of something: a shot stands at his palm before it flies back. */
    public static void takesHold(ServerPlayer player) {
        play(player, SorcerySounds.ENERGY_VOICE_HOLD.get(), 1.0F);
    }

    /**
     * Energy goes into something: into his legs for the quick dash, into the stone over his head, through one enemy into those beside him, into the sweep
     * that will be an Outburst, into the ring on the ground.
     */
    public static void flaresUp(ServerPlayer player) {
        play(player, SorcerySounds.ENERGY_VOICE_FLARE.get(), 1.0F);
    }

    /** Energy bursts out of him: an Outburst lands, he breaks free. */
    public static void burstsOut(ServerPlayer player) {
        play(player, SorcerySounds.ENERGY_VOICE_BURST.get(), 1.0F);
    }

    /** Focus goes into a special and makes it the strengthened one. It is heard before the blow it pays for, so it does not cover it. */
    public static void goesIntoASpecial(ServerPlayer player) {
        play(player, SorcerySounds.ENERGY_VOICE_STRIKE.get(), 1.0F);
    }

    /**
     * Energy throws him off the ground in the cursed jump: the burst, and under it a deep push that tells the charge. The push is a sound of
     * its own, so that a client may leave it out and hear the burst alone, as the jump was.
     *
     * @param volume how loud the push is, of 1
     * @param pitch  the pitch the game plays the push at
     */
    public static void pushesOff(ServerPlayer player, float volume, float pitch) {
        burstsOut(player);
        play(player, SorcerySounds.ENERGY_JUMP_LOW.get(), volume, pitch);
    }

    /** The same burst in the way into the plain style's stance. */
    public static void burstsOutInTheStance(ServerPlayer player) {
        play(player, SorcerySounds.ENERGY_VOICE_STANCE.get(), 1.0F);
    }

    private static void play(ServerPlayer player, SoundEvent sound, float volume) {
        play(player, sound, volume, 1.0F);
    }

    private static void play(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        // The pictures of these moments are held back for an invisible player, and the voice would give him away as well.
        if (ChargeEffects.hidden(player)) {
            return;
        }
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound, player.getSoundSource(), volume, pitch);
    }
}
