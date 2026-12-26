package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Cursed energy bursts out of both fists: a ring and violet blocks that are thrown outwards from each. To the sides and not
 * ahead, because the fists are before him and his own body hides them from his camera.
 */
final class EnergyBurst implements DrawnEffect {

    private static final int BLOCKS_A_FIST = 12;
    private static final float RING_LASTS = 0.30F;

    /** One fist: where it is, and the way out from the body. */
    private record Fist(Vec3 place, Vec3 out, List<FlyingPiece> blocks) {}

    private final List<Fist> fists = new ArrayList<>();

    private EnergyBurst(LivingEntityPatch<?> patch) {
        Pose pose = patch.getAnimator().getPose(1.0F);
        Vec3 right = Limb.RIGHT_ARM.at(patch, pose, 1.0, 1.0F);
        Vec3 left = Limb.LEFT_ARM.at(patch, pose, 1.0, 1.0F);
        Vec3 toHisRight = Vec3.directionFromRotation(0.0F, patch.getOriginal().getYRot() + 90.0F);
        ParticleStatus particles = Minecraft.getInstance().options.particles().get();
        int blocks = particles == ParticleStatus.ALL ? BLOCKS_A_FIST : particles == ParticleStatus.DECREASED ? BLOCKS_A_FIST / 2 : 0;
        RandomSource random = RandomSource.create();
        fists.add(new Fist(right, toHisRight, thrown(toHisRight, blocks, random)));
        fists.add(new Fist(left, toHisRight.reverse(), thrown(toHisRight.reverse(), blocks, random)));
    }

    /** At this player, or at nobody when the client does not know him any more. */
    static void at(@Nullable Entity player) {
        LivingEntityPatch<?> patch = player == null || !EffectSwitches.AURA.isOn() ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch != null) {
            DrawnEffects.start(new EnergyBurst(patch), 0.0F);
        }
    }

    private static List<FlyingPiece> thrown(Vec3 out, int count, RandomSource random) {
        List<FlyingPiece> pieces = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Vec3 speed = out.scale(0.8 + 2.2 * random.nextDouble()).add(random.nextGaussian() * 0.9, 0.4 + random.nextDouble() * 1.4, random.nextGaussian() * 0.9);
            pieces.add(new FlyingPiece(speed, 0.35F + 0.3F * random.nextFloat(), random.nextFloat() * 6.0F));
        }
        return pieces;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        boolean goesOn = seconds < RING_LASTS;
        for (Fist fist : fists) {
            if (seconds < RING_LASTS) {
                double age = seconds / RING_LASTS;
                double way = 1.0 - Math.pow(1.0 - age, 2.4);
                brush.wave(EffectSheet.energyWave((int) (age * EffectSheet.WAVE_PICTURES)), fist.place().add(fist.out().scale(0.35 * way)), fist.out(),
                    0.10 + 0.40 * way, 0.18 * (1.0 - 0.55 * age), 0.6);
            }
            for (FlyingPiece block : fist.blocks()) {
                if (seconds < block.seconds()) {
                    float turned = block.turn() + seconds * 7.0F;
                    brush.block(block.at(fist.place(), seconds, 3.0, 4.0), 0.08 * (1.0 - 0.6 * seconds / block.seconds()),
                        new Quaternionf().rotationXYZ(turned, turned * 0.7F, block.turn()), EffectColors.CURSED_ENERGY);
                    goesOn = true;
                }
            }
        }
        return goesOn;
    }
}
