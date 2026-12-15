package com.example.efsorcery.vfx;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registered particle types. Same pattern Epic Fight uses in EpicFightParticles. */
public final class SorceryParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, SorceryVfx.MODID);

    /** Glowing cursed-energy ember: red that cools to black. Used for sparks and the Zone aura. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CE_EMBER =
            PARTICLE_TYPES.register("ce_ember", () -> new SimpleParticleType(true));

    private SorceryParticles() {}
}
