package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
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
 *   <li>while a Sorcerer charges the Focus: a purple aura around the body, with particles
 *       pulled toward the fists;</li>
 *   <li>the moment the Focus becomes full: a burst of sparks at the fists, then small blue
 *       flames for as long as the key is held;</li>
 *   <li>the stance on entering battle mode: the same aura while the Sorcerer stands still,
 *       and one strong pull of particles to the fists when the charge is given;</li>
 *   <li>a charged hit that lands: a burst on the target, bigger for a fuller Focus.</li>
 * </ul>
 * Everything is sent by the server ({@code ServerLevel.sendParticles}), so the player and
 * everybody within 32 blocks see the same thing, and the client needs no code and no packet of
 * the mod's own. That is also why it is plain: the server can only say "these particles, here".
 * <p>
 * The stance also has the mod's own sound, a drum (the author's pick of Dec 25), which stays.
 * <p>
 * Each public method is one moment. Whoever replaces this class keeps the calls in
 * {@link FocusCharge} and {@link HitReport} and changes what they do.
 */
public final class ChargeEffects {
    private ChargeEffects() {}

    /** Tunes how often the aura is sent while charging: every this many ticks. */
    private static final int AURA_INTERVAL_TICKS = 2;
    /** Tunes how often the flames of a full, held Focus are sent. */
    private static final int FULL_INTERVAL_TICKS = 4;
    /** Tunes how far in front of the body the fists are taken to be, in blocks. */
    private static final double FIST_FORWARD = 0.4;
    /** Tunes the height of the fists above the feet, in blocks. */
    private static final double FIST_HEIGHT = 1.0;

    /** One tick of holding the Charge key, with what that tick did to the Focus. */
    public static void charging(ServerPlayer player, CeModel.ChargeLook look) {
        if (look == CeModel.ChargeLook.NONE || hidden(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 fists = fists(player);
        switch (look) {
            case CHARGING -> {
                if (player.tickCount % AURA_INTERVAL_TICKS == 0) {
                    // Purple sparkles that rise around the whole body: the aura.
                    send(level, ParticleTypes.WITCH, player.getX(), player.getY() + 0.9, player.getZ(), 2, 0.3, 0.5, 0.3, 0.0);
                    // Portal particles start away from their point and fly into it: energy
                    // gathering in the fists.
                    send(level, ParticleTypes.PORTAL, fists.x, fists.y, fists.z, 5, 0.1, 0.1, 0.1, 0.8);
                }
            }
            case JUST_FULL ->
                // One clear moment: sparks fly out of the fists.
                send(level, ParticleTypes.ELECTRIC_SPARK, fists.x, fists.y, fists.z, 24, 0.2, 0.2, 0.2, 0.4);
            case FULL -> {
                if (player.tickCount % FULL_INTERVAL_TICKS == 0) {
                    // Blue, like the Focus bar: the charge is held and ready.
                    send(level, ParticleTypes.SOUL_FIRE_FLAME, fists.x, fists.y, fists.z, 2, 0.15, 0.1, 0.15, 0.01);
                }
            }
            default -> { }
        }
    }

    /**
     * One tick of the stance's wind-up: a Sorcerer entered battle mode and stands still, and the
     * stance is about to charge the Focus. It looks like charging with the key.
     */
    public static void stanceWindup(ServerPlayer player) {
        charging(player, CeModel.ChargeLook.CHARGING);
    }

    /** The stance begins: the drum of the author's pick of Dec 25, as long as the usual wind-up. */
    public static void stanceBegun(ServerPlayer player) {
        if (!hidden(player)) {
            sound(player, SorcerySounds.BATTLE_MODE_ENTER.get());
        }
    }

    /**
     * The stance was broken off, by a blow or by leaving battle mode: the drum stops. The packet names the sound and
     * not the player, so another Sorcerer's drum near by stops too; that is rare and costs nothing but the sound.
     */
    public static void stanceBroken(ServerPlayer player) {
        // "And send" = to the player too, not only to those who see him.
        player.serverLevel().getChunkSource().broadcastAndSend(player,
            new ClientboundStopSoundPacket(SorcerySounds.BATTLE_MODE_ENTER.getId(), player.getSoundSource()));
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
