package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.special.SpecialPaths;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.particle.HitParticleType;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;

/**
 * How everybody near hears and sees that a blow was really parried (the author, Dec 26: a sound of its own, "so that it can be heard
 * clearly", and small particles). Once for each parry, at the moment the blow meets the arm, and never for the mere press of the key.
 */
final class ParrySign {
    private ParrySign() {}

    /** Where the forearm meets the blow: so far in front of him and so high. */
    private static final double AHEAD = 0.6;
    private static final double HIGH = 1.25;

    /** At his forearm. @param yaw the way his body faces */
    static void show(ServerPlayer player, Entity offender, float yaw) {
        show(player, offender, player.position().add(SpecialPaths.ahead(yaw).scale(AHEAD)).add(0.0, HIGH, 0.0));
    }

    static void show(ServerPlayer player, Entity offender, Vec3 place) {
        sound(player);
        sparks(player, offender, place);
    }

    /**
     * The one place for the sound of a parry. Told apart from a block at once: the block's clash is higher here, and Epic Fight's
     * "perfect timing" sound of its Technician skill rings with it. Both are Epic Fight's own, until the mod has its own. They go through
     * the level: the two pitch numbers of Epic Fight's own playSound only set how far the pitch may stray at random.
     */
    private static void sound(ServerPlayer player) {
        player.serverLevel().playSound(null, player, EpicFightSounds.CLASH.get(), player.getSoundSource(), 1.0F, 1.35F);
        player.serverLevel().playSound(null, player, EpicFightSounds.TECHNICIAN.get(), player.getSoundSource(), 1.0F, 1.0F);
    }

    /** Epic Fight's flash and its ring of air between the two, and a small spray of sparks. */
    private static void sparks(ServerPlayer player, Entity offender, Vec3 place) {
        ServerLevel level = player.serverLevel();
        EpicFightParticles.HIT_BLUNT.get().spawnParticleWithArgument(level, HitParticleType.FRONT_OF_EYES, HitParticleType.ZERO, player, offender);
        EpicFightParticles.AIR_BURST.get().spawnParticleWithArgument(level, player, offender);
        // The count, the spread in blocks and the speed: a handful of sparks that are gone within half a second.
        level.sendParticles(ParticleTypes.CRIT, place.x, place.y, place.z, 9, 0.08, 0.08, 0.08, 0.35);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, place.x, place.y, place.z, 6, 0.06, 0.06, 0.06, 0.25);
    }
}
