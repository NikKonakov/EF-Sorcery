package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.function.BiFunction;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Vector3d;
import yesman.epicfight.particle.HitParticleType;

/**
 * The mod's particle types. There is one, and it is no picture: the mod draws its effects itself ({@code client/fx/DrawnEffects}),
 * because they stand at a limb, turn with a blow and have depth, which a vanilla particle cannot.
 */
public final class SorceryParticles {
    private SorceryParticles() {}

    public static final DeferredRegister<ParticleType<?>> REGISTRY = DeferredRegister.create(Registries.PARTICLE_TYPE, EpicFightSorcery.MOD_ID);

    /**
     * What Epic Fight shows at a blow of the bare hands: nothing. It asks every blow for a particle and has no way to say
     * "none". The picture of the style comes with the hit-stop's message instead ({@code client/fx/StyleHits}).
     */
    public static final DeferredHolder<ParticleType<?>, HitParticleType> DRAWN_BLOW = REGISTRY.register("drawn_blow", SentToNobody::new);

    private static final class SentToNobody extends HitParticleType {
        private SentToNobody() {
            super(false);
        }

        @Override
        public void spawnParticleWithArgument(ServerLevel level, BiFunction<Entity, Entity, Vector3d> place, BiFunction<Entity, Entity, Vector3d> argument,
                                              Entity target, Entity attacker) {
            // The one method all of Epic Fight's calls for a blow end in.
        }
    }
}
