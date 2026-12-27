package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import yesman.epicfight.particle.HitParticleType;
import yesman.epicfight.registry.entries.EpicFightParticles;

/**
 * How everybody near hears and sees that a blow was really parried (a sound of its own, "so that it can be heard
 * clearly", and small particles). Once for each parry, at the moment the blow meets the arm or passes him, and never for the mere press of the key.
 */
final class ParrySign {
    private ParrySign() {}

    /** Where the forearm meets the blow: so far in front of him and so high. */
    private static final double AHEAD = 0.6;
    private static final double HIGH = 1.25;

    /**
     * In front of him, where a forearm would meet it.
     *
     * @param yaw       the way his body faces
     * @param slipsPast he got out of its line and nothing met his arm ({@code StyleDefense.getsOutOfTheLine})
     */
    static void show(ServerPlayer player, Entity offender, float yaw, boolean slipsPast) {
        show(player, offender, player.position().add(SpecialPaths.ahead(yaw).scale(AHEAD)).add(0.0, HIGH, 0.0), slipsPast);
    }

    static void show(ServerPlayer player, Entity offender, Vec3 place) {
        show(player, offender, place, false);
    }

    private static void show(ServerPlayer player, Entity offender, Vec3 place, boolean slipsPast) {
        sound(player, offender, slipsPast);
        sparks(player, offender, place);
    }

    /**
     * The one place for the sound of a parry: wood and iron, and a smaller one for a shot. It rings, a block
     * never does, so the two are told apart at once. What slips past him meets no arm and does not ring: it is heard as a dodge,
     * though not as the perfect dodge is.
     */
    private static void sound(ServerPlayer player, Entity offender, boolean slipsPast) {
        boolean shot = offender instanceof Projectile;
        DeferredHolder<SoundEvent, SoundEvent> heard = slipsPast ? (shot ? SorcerySounds.PARRY_SLIP_SHOT : SorcerySounds.PARRY_SLIP)
            : (shot ? SorcerySounds.PARRY_SHOT : SorcerySounds.PARRY_HIT);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), heard.get(), player.getSoundSource(), 1.0F, 1.0F);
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
