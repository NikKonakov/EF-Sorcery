package com.sorcery.epicfightsorcery.energy.focus;

import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.effects.sound.SoundStop;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * What is heard of cursed energy, and the moments of it that are seen: the way into the stance, its end, and the energy key. The
 * sounds are played here; what is seen is drawn by every client itself ({@code effects/moments/SpecialFx}, {@code client/fx/Aura}).
 * <p>
 * Each public method is one moment, called by {@link FocusCharge} or {@link FocusSignals}, and {@link #focusGoesIn} by the special that takes it.
 */
public final class ChargeEffects {
    private ChargeEffects() {}

    /** Tunes how far in front of the body the fists are taken to be, in blocks. */
    private static final double FIST_FORWARD = 0.4;
    /** Tunes the height of the fists above the feet, in blocks. */
    private static final double FIST_HEIGHT = 1.0;

    /** Ticks between two knocks of a refused key: twice a second at most. */
    private static final int REFUSED_EVERY = 10;
    /** The game time at which each player heard it last. Server thread only; forgets a player who left. */
    private static final Map<ServerPlayer, Long> REFUSED_AT = new WeakHashMap<>();

    /** The stance begins: the drum of the author's pick, as long as the usual wind-up. */
    public static void stanceBegun(ServerPlayer player) {
        if (!hidden(player)) {
            sound(player, SorcerySounds.BATTLE_MODE_ENTER.get());
        }
    }

    /**
     * A moment in the style's way into the stance. The clap is the one of the Powerhouse's Zone. The cracks are a stand-in out of
     * sounds that are there already, until they have their own.
     */
    public static void entryCue(ServerPlayer player, EntryCue.Kind cue) {
        if (hidden(player)) {
            return;
        }
        switch (cue) {
            case CLAP -> sound(player, SorcerySounds.ZONE_CLAP.get());
            case CRACK -> sound(player, SoundEvents.BONE_BLOCK_HIT);
            case ENERGY -> {
                // Cursed energy and not the Focus, so its voice and not the bowl.
                EnergyVoice.burstsOutInTheStance(player);
                SpecialFx.energyBreaksOut(player);
            }
        }
    }

    /** The stance was broken off, by a blow or by leaving battle mode: the drum stops. */
    public static void stanceBroken(ServerPlayer player) {
        SoundStop.stop(player, SorcerySounds.BATTLE_MODE_ENTER.get());
    }

    private static void sound(ServerPlayer player, SoundEvent sound) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound, player.getSoundSource(), 1.0F, 1.0F);
    }

    /** The stance is complete and the Focus took its small charge. */
    public static void stanceCharged(ServerPlayer player) {
        if (!hidden(player)) {
            sound(player, SorcerySounds.BATTLE_MODE_READY.get());
        }
    }

    /** The energy key went on for a blow that will carry Focus: a low hum, touched by a small bowl, and the aura that brings it to his fists. */
    public static void energyOn(ServerPlayer player) {
        if (!hidden(player)) {
            sound(player, SorcerySounds.FOCUS_ON.get());
            SpecialFx.focusCalled(player);
        }
    }

    /** A special has taken its Focus: heard by everybody near. What is seen of it follows from the player's shown energy ({@link FocusSignals}). */
    public static void focusGoesIn(ServerPlayer player) {
        if (!hidden(player)) {
            sound(player, SorcerySounds.SET2_FOCUS_GOES_IN.get());
        }
    }

    /**
     * The energy key went on and the next blow will carry nothing: a quiet dull knock in place of silence, for him alone. Not more
     * often than {@link #REFUSED_EVERY}, or a key that is hammered would rattle.
     */
    public static void keyRefused(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long last = REFUSED_AT.get(player);
        if (player.connection != null && (last == null || now - last >= REFUSED_EVERY)) {
            REFUSED_AT.put(player, now);
            player.playNotifySound(SorcerySounds.FOCUS_REFUSED.get(), player.getSoundSource(), 1.0F, 1.0F);
        }
    }

    /** An invisible player must not be given away by an aura, and a spectator shows nothing. */
    public static boolean hidden(ServerPlayer player) {
        return player.isInvisible() || player.isSpectator();
    }

    /**
     * The server does not know where the arms of an animation are, so "the fists" are a point a
     * little in front of the chest, in the direction the player faces.
     */
    public static Vec3 fists(ServerPlayer player) {
        return player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(FIST_FORWARD)).add(0.0, FIST_HEIGHT, 0.0);
    }
}
