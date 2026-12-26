package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.sound.SoundStop;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * TEMPORARY stand-in effects for cursed energy, made of vanilla particles (asked for by the
 * author after the play-test of milestone M2). The mod's own particles (a Claude agent's work since 2026-12-22) replace every method in
 * this class with its own aura, particles and sound; see the M2 row in
 * {@code docs/agent-coordination.md}.
 * <p>
 * What it shows:
 * <ul>
 *   <li>the moments of a style's way into that stance: a clap, a cracking neck, energy at the fists ({@link #entryCue});</li>
 *   <li>the stance on entering battle mode: a purple aura around the body while the Sorcerer stands
 *       still, with particles pulled toward the fists, and one strong pull when the charge is given;</li>
 *   <li>a charged hit that lands: a burst on the target, bigger for a fuller Focus.</li>
 * </ul>
 * Everything is sent by the server ({@code ServerLevel.sendParticles}), so the player and
 * everybody within 32 blocks see the same thing, and the client needs no code and no packet of
 * the mod's own. That is also why it is plain: the server can only say "these particles, here".
 * <p>
 * The stance and the energy key also have the mod's own sounds, a drum and a small bowl (the author's picks of
 * Dec 25), which stay.
 * <p>
 * Each public method is one moment. Whoever replaces this class keeps the calls in
 * {@link FocusCharge} and {@link HitReport} and changes what they do.
 */
public final class ChargeEffects {
    private ChargeEffects() {}

    /** Tunes how often the aura of the stance is sent: every this many ticks. */
    private static final int AURA_INTERVAL_TICKS = 2;
    /** Tunes how far in front of the body the fists are taken to be, in blocks. */
    private static final double FIST_FORWARD = 0.4;
    /** Tunes the height of the fists above the feet, in blocks. */
    private static final double FIST_HEIGHT = 1.0;
    /** Tunes how far the energy of the plain style's entry flies from the middle to each side, in blocks. */
    private static final double FIST_APART = 0.45;

    /**
     * One tick of the stance's wind-up: a Sorcerer entered battle mode and stands still, and the
     * stance is about to charge the Focus.
     */
    public static void stanceWindup(ServerPlayer player) {
        if (hidden(player) || player.tickCount % AURA_INTERVAL_TICKS != 0) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 fists = fists(player);
        // Purple sparkles that rise around the whole body: the aura.
        send(level, ParticleTypes.WITCH, player.getX(), player.getY() + 0.9, player.getZ(), 2, 0.3, 0.5, 0.3, 0.0);
        // Portal particles start away from their point and fly into it: energy gathering in the fists.
        send(level, ParticleTypes.PORTAL, fists.x, fists.y, fists.z, 5, 0.1, 0.1, 0.1, 0.8);
    }

    /** The stance begins: the drum of the author's pick of Dec 25, as long as the usual wind-up. */
    public static void stanceBegun(ServerPlayer player) {
        if (!hidden(player)) {
            sound(player, SorcerySounds.BATTLE_MODE_ENTER.get());
        }
    }

    /**
     * A moment in the style's way into the stance. The clap is the one of the Powerhouse's Zone. The cracks and the hum
     * are stand-ins out of sounds that are there already, until they have their own. The energy is a handful of vanilla
     * sparks thrown to both sides, because the fists are in front of him and his own body hides them from his camera.
     */
    public static void entryCue(ServerPlayer player, EntryCue.Kind cue) {
        if (hidden(player)) {
            return;
        }
        switch (cue) {
            case CLAP -> sound(player, SorcerySounds.ZONE_CLAP.get());
            case CRACK -> sound(player, SoundEvents.BONE_BLOCK_HIT);
            case ENERGY -> {
                sound(player, SorcerySounds.ENERGY_ON.get());
                Vec3 fists = fists(player);
                Vec3 toHisSide = Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F).scale(FIST_APART);
                for (Vec3 fist : List.of(fists.add(toHisSide), fists.subtract(toHisSide))) {
                    send(player.serverLevel(), ParticleTypes.WITCH, fist.x, fist.y, fist.z, 10, 0.15, 0.12, 0.15, 0.0);
                }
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
        if (hidden(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 fists = fists(player);
        send(level, ParticleTypes.PORTAL, fists.x, fists.y, fists.z, 20, 0.1, 0.1, 0.1, 1.0);
        send(level, ParticleTypes.WITCH, fists.x, fists.y, fists.z, 6, 0.2, 0.15, 0.2, 0.0);
        sound(player, SorcerySounds.BATTLE_MODE_READY.get());
    }

    /**
     * A hit that spent the Focus has landed on {@code target}.
     *
     * @param focusSpent how full the Focus was, 0 to 1; a fuller one makes a bigger burst
     */
    public static void chargedHit(LivingEntity target, float focusSpent) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        float share = Math.max(0.0F, Math.min(1.0F, focusSpent));
        double x = target.getX();
        double y = target.getY() + target.getBbHeight() * 0.5;
        double z = target.getZ();
        send(level, ParticleTypes.ENCHANTED_HIT, x, y, z, 8 + Math.round(24 * share), 0.3, 0.3, 0.3, 0.6);
        send(level, ParticleTypes.WITCH, x, y, z, 2 + Math.round(6 * share), 0.3, 0.3, 0.3, 0.0);
    }

    /**
     * The next blow of this player really carries energy: the key is on and the Focus is enough. Violet
     * sparks at the fists, a few and quiet, because with a held key they are there for a long time.
     */
    public static void energyInFists(ServerPlayer player) {
        if (hidden(player)) {
            return;
        }
        Vec3 fists = fists(player);
        send(player.serverLevel(), ParticleTypes.WITCH, fists.x, fists.y, fists.z, 1, 0.12, 0.08, 0.12, 0.0);
    }

    /** The energy key went on for a blow that will carry energy: a low hum, touched by a small bowl. */
    public static void energyOn(ServerPlayer player) {
        if (!hidden(player)) {
            sound(player, SorcerySounds.ENERGY_ON.get());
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

    /**
     * Sends {@code count} particles to every player within 32 blocks. Each one starts at the
     * point plus a random offset of about the given spread, and gets a random push of about
     * the given speed.
     */
    private static void send(ServerLevel level, ParticleOptions particle, double x, double y, double z,
                             int count, double spreadX, double spreadY, double spreadZ, double speed) {
        level.sendParticles(particle, x, y, z, count, spreadX, spreadY, spreadZ, speed);
    }
}
