package com.example.efsorcery.vfx.client.fx;

import com.example.efsorcery.vfx.SorceryParticles;
import com.example.efsorcery.vfx.client.CameraShake;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Fallback adapter: the starter code's own particles and camera shake. Needs no other mod. */
public final class VanillaVfxBackend implements VfxBackend {
    @Override
    public String name() {
        return "vanilla (own code)";
    }

    @Override
    public void impactSparks(ClientLevel level, Vec3 pos, RandomSource random, int count) {
        for (int i = 0; i < count; i++) {
            Vec3 v = FxMath.randomDirection(random).scale(0.25 + random.nextDouble() * 0.35);
            level.addParticle(SorceryParticles.CE_EMBER.get(), pos.x, pos.y, pos.z, v.x, v.y, v.z);
        }
    }

    @Override
    public void auraMote(ClientLevel level, double x, double y, double z, RandomSource random) {
        level.addParticle(SorceryParticles.CE_EMBER.get(), x, y, z, 0.0, 0.02 + random.nextDouble() * 0.03, 0.0);
    }

    @Override
    public void shake(float amount) {
        CameraShake.add(amount);
    }

    @Override
    public void shakeAt(Vec3 center, double distance, float amount, double maxDistance) {
        CameraShake.addAt(distance, amount, maxDistance);
    }
}
