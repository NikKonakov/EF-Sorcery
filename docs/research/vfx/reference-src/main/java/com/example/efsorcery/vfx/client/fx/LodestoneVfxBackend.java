package com.example.efsorcery.vfx.client.fx;

import java.awt.Color;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import team.lodestar.lodestone.handlers.ScreenshakeHandler;
import team.lodestar.lodestone.registry.common.particle.LodestoneParticleTypes;
import team.lodestar.lodestone.systems.easing.Easing;
import team.lodestar.lodestone.systems.particle.builder.WorldParticleBuilder;
import team.lodestar.lodestone.systems.particle.data.GenericParticleData;
import team.lodestar.lodestone.systems.particle.data.color.ColorParticleData;
import team.lodestar.lodestone.systems.particle.data.spin.SpinParticleData;
import team.lodestar.lodestone.systems.particle.render_types.LodestoneWorldParticleRenderType;
import team.lodestar.lodestone.systems.screenshake.ScreenshakeBuilder;

/**
 * Lodestone adapter (written against Lodestone 1.8.2 for NeoForge 1.21.1).
 * Uses Lodestone's glowing additive particles and its screenshake.
 * Lodestone 1.8.3+ rewrites particles and drops screenshake: if you update, this is the only file to change.
 */
public final class LodestoneVfxBackend implements VfxBackend {
    // Cursed energy palette: hot red core fading to near black.
    private static final Color CE_HOT = new Color(255, 40, 40);
    private static final Color CE_DARK = new Color(60, 0, 10);

    @Override
    public String name() {
        return "Lodestone";
    }

    @Override
    public void impactSparks(ClientLevel level, Vec3 pos, RandomSource random, int count) {
        // Stretched sparks that fly out and slow down.
        WorldParticleBuilder.create(LodestoneParticleTypes.EXTRUDING_SPARK_PARTICLE)
                .setRenderType(LodestoneWorldParticleRenderType.ADDITIVE)
                .setScaleData(GenericParticleData.create(0.22F, 0.0F).setEasing(Easing.QUAD_OUT).build())
                .setLengthData(GenericParticleData.create(0.6F, 0.1F).setEasing(Easing.EXPO_OUT).build())
                .setTransparencyData(GenericParticleData.create(1.0F, 0.0F).setEasing(Easing.QUARTIC_OUT).build())
                .setColorData(ColorParticleData.create(CE_HOT, CE_DARK).setEasing(Easing.QUAD_IN).build())
                .setLifetime(10 + random.nextInt(6))
                .setFriction(0.82F)
                .setRandomMotion(0.45, 0.35)
                .setFullBrightLighting()
                .enableNoClip()
                .repeat(level, pos, count);

        // One soft glow puff at the centre, so the hit reads even without bolts.
        WorldParticleBuilder.create(LodestoneParticleTypes.WISP_PARTICLE)
                .setRenderType(LodestoneWorldParticleRenderType.ADDITIVE)
                .setScaleData(GenericParticleData.create(0.4F, 1.6F, 0.0F).setEasing(Easing.EXPO_OUT, Easing.QUAD_IN).build())
                .setTransparencyData(GenericParticleData.create(0.9F, 0.0F).setEasing(Easing.CUBIC_OUT).build())
                .setColorData(ColorParticleData.create(CE_HOT, CE_DARK).build())
                .setLifetime(8)
                .setFullBrightLighting()
                .spawn(level, pos);
    }

    @Override
    public void auraMote(ClientLevel level, double x, double y, double z, RandomSource random) {
        WorldParticleBuilder.create(LodestoneParticleTypes.WISP_PARTICLE)
                .setRenderType(LodestoneWorldParticleRenderType.ADDITIVE)
                .setScaleData(GenericParticleData.create(0.12F, 0.18F, 0.0F).setEasing(Easing.SINE_IN_OUT).build())
                .setTransparencyData(GenericParticleData.create(0.0F, 0.7F, 0.0F).setEasing(Easing.SINE_IN_OUT).build())
                .setColorData(ColorParticleData.create(CE_HOT, CE_DARK).setCoefficient(1.4F).build())
                .setSpinData(SpinParticleData.create(0.0F, (random.nextFloat() - 0.5F) * 0.4F).build())
                .setLifetime(18 + random.nextInt(10))
                .setMotion(0.0, 0.02 + random.nextDouble() * 0.03, 0.0)
                .setFullBrightLighting()
                .spawn(level, x, y, z);
    }

    @Override
    public void shake(float amount) {
        ScreenshakeHandler.addScreenshake(ScreenshakeBuilder.create()
                .setDuration(8 + (int) (amount * 10))
                .setStrength(amount * 1.2F, 0.0F)
                .setEasing(Easing.EXPO_OUT)
                .build());
    }

    @Override
    public void shakeAt(Vec3 center, double distance, float amount, double maxDistance) {
        // Lodestone does the distance falloff itself from the camera position.
        ScreenshakeHandler.addScreenshake(ScreenshakeBuilder.create()
                .setDuration(8 + (int) (amount * 10))
                .setStrength(amount * 1.2F, 0.0F)
                .setEasing(Easing.EXPO_OUT)
                .placedAt(center, (float) maxDistance)
                .build());
    }
}
