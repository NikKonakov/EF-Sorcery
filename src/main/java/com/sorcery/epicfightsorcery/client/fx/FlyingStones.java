package com.sorcery.epicfightsorcery.client.fx;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.world.level.block.FractureBlockState;

/**
 * Stones of the floor's own colour that fly out of a wide crack and fall. They stand in for Epic Fight's cloud over it: that one has
 * smoke in clouds larger than a man, which rises where the fighters stand and hides the enemy from a camera behind the player.
 */
final class FlyingStones {
    private FlyingStones() {}

    private static final int PER_BLOCK_OF_REACH = 9;
    private static final int MOST = 60;
    /** Where they leave the floor, as a share of the reach: a ring, so that they fly up round the blow and not out of the fist. */
    private static final double NEAREST = 0.35;
    private static final double FARTHEST = 0.85;

    /** @param inTheFloor a place inside the block under the middle */
    static void at(ClientLevel level, Vec3 inTheFloor, double reach, int seed) {
        if (EffectSwitches.DUST.isOn()) {
            // The numbers Epic Fight itself gives its cloud for a crack of this reach.
            level.addParticle(EpicFightParticles.GROUND_SLAM.get(), inTheFloor.x, Math.floor(inTheFloor.y), inTheFloor.z, 1.0, reach * 10.0, 0.5);
            return;
        }
        if (!ClientConfig.groundSlams) {
            return; // Epic Fight's setting for a floor that breaks up counts for the stones too.
        }
        RandomSource random = RandomSource.create(seed);
        for (int i = FlyingPiece.asMany(Math.min(MOST, (int) (PER_BLOCK_OF_REACH * reach))); i > 0; i--) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double out = reach * Mth.lerp(random.nextDouble(), NEAREST, FARTHEST);
            Vec3 way = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
            BlockPos under = BlockPos.containing(inTheFloor.add(way.scale(out)));
            BlockState stone = stoneOf(level, under);
            if (stone == null || !stone.shouldSpawnTerrainParticles()) {
                continue;
            }
            Particle flies = Minecraft.getInstance().particleEngine.createParticle(new BlockParticleOption(ParticleTypes.BLOCK, stone).setPos(under),
                inTheFloor.x + way.x * out, under.getY() + 1.05, inTheFloor.z + way.z * out, 0.0, 0.0, 0.0);
            if (flies != null) {
                double fast = 0.04 + 0.12 * random.nextDouble();
                // In blocks a tick: up to one and a half blocks high, lower than the head of whoever stands there.
                flies.setParticleSpeed(way.x * fast, 0.15 + 0.22 * random.nextDouble(), way.z * fast);
                flies.scale(0.9F + 0.9F * random.nextFloat());
                flies.setLifetime(24 + random.nextInt(16));
            }
        }
    }

    /** The block that is really there, also where the floor is broken up already; null when nobody knows it. */
    @Nullable
    private static BlockState stoneOf(ClientLevel level, BlockPos place) {
        BlockState state = level.getBlockState(place);
        BlockState real = state instanceof FractureBlockState broken ? broken.getOriginalBlockState(place) : state;
        return real == null || real.isAir() ? null : real;
    }
}
