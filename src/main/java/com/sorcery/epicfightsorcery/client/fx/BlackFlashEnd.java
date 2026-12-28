package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.config.ClientConfig;

/**
 * How a Black Flash of a move that begins a fight ends, once the two are let go: all the energy goes into the ground. Black cracks with
 * red light run out from under his feet and slabs of the floor tilt up. Nothing is thrown and nobody is hurt by the ground. That of a move
 * that ends a fight is {@link BlackFlashTrail}, or {@link BlackFlashStaysIn}; the server says which it is.
 */
final class BlackFlashEnd {
    private BlackFlashEnd() {}

    /**
     * Not for whoever has switched the broken ground off in Epic Fight's settings.
     *
     * @param blocks how far round the place on the floor it breaks
     */
    static void breaksTheGround(Level level, Vec3 floor, double blocks) {
        if (EffectSwitches.FLASH.isOn() && ClientConfig.groundSlams) {
            DrawnEffects.start(new BrokenGround(level, floor, blocks), 0.0F);
        }
    }

    /** The cracks, the slabs and what flies up. */
    private static final class BrokenGround implements DrawnEffect {

        private static final int SLABS = 30;
        /** The cracks run a little further than the slabs lie, and are measured across. */
        private static final double CRACKS_WIDE = 2.24;
        private static final double SPREADS = 0.10;
        private static final double TILTS_IN = 0.07;
        private static final double LIES = 3.0;
        private static final double SINKS = 0.5;
        private static final int SPLINTERS = 34;
        private static final double SPLINTERS_FALL = 14.0;
        private static final double SPLINTERS_DRAG = 0.8;
        private static final float BOLTS_FOR = 0.35F;
        /** The blocks that Epic Fight lifts reach so high. */
        private static final double OVER_THE_BLOCKS = 0.38;

        /**
         * One slab of the floor. Epic Fight lifts and tilts the blocks here as well, so whatever lies on the floor is under them: the slabs
         * stand up out of the gaps, higher toward the edge, and near the fighters they stay low.
         *
         * @param angle where it lies round the middle, and so the way it tilts
         * @param away  the share of the radius, 0 to 1
         */
        private record Slab(double angle, double away, double size, double high, double tilt, boolean black) {}

        private final Vec3 middle;
        private final double blocks;
        private final int ground;
        private final int light;
        private final List<Slab> slabs = new ArrayList<>();
        private final List<FlyingPiece> splinters = new ArrayList<>();

        private BrokenGround(Level level, Vec3 floor, double blocks) {
            BlockPos block = BlockPos.containing(floor.subtract(0.0, 0.1, 0.0));
            this.middle = floor.add(0.0, 0.03, 0.0);
            this.blocks = blocks;
            this.ground = GroundColor.of(level, block, FloorWave.blockAt(level, block));
            this.light = LevelRenderer.getLightColor(level, block.above());
            RandomSource random = RandomSource.create();
            for (int i = 0; i < SLABS; i++) {
                double away = 0.28 + 0.67 * random.nextDouble();
                slabs.add(new Slab(2.0 * Math.PI * i / SLABS + 0.16 * (random.nextDouble() - 0.5), away, (0.16 + 0.18 * random.nextDouble()) * (1.15 - 0.5 * away),
                    0.18 + 0.42 * away * (0.55 + 0.45 * random.nextDouble()), 0.25 + 0.45 * random.nextDouble(), i % 3 != 0));
            }
            for (int i = 0; i < Lightning.fewer(SPLINTERS); i++) {
                Vec3 speed = Lightning.anywhere(random).multiply(1.6, 0.0, 1.6).add(0.0, 2.5 + 4.0 * random.nextDouble(), 0.0);
                splinters.add(new FlyingPiece(speed, 0.6F + 0.5F * random.nextFloat(), random.nextFloat() * 6.0F));
            }
        }

        @Override
        public boolean draw(Brush brush, float seconds, float partialTick) {
            double there = Math.min(1.0, (LIES + SINKS - seconds) / SINKS);
            if (there <= 0.0) {
                return false;
            }
            brush.onTheFloor(EffectSheet.blackCracks(seconds < 0.9F), middle, CRACKS_WIDE * blocks * Math.min(1.0, 0.3 + seconds / 0.12) * (0.6 + 0.4 * there));
            for (Slab slab : slabs) {
                double tilted = Math.clamp((seconds - slab.away() * SPREADS) / TILTS_IN, 0.0, 1.0) * there;
                if (tilted > 0.0) {
                    Vec3 out = new Vec3(Math.sin(slab.angle()), 0.0, Math.cos(slab.angle()));
                    double size = slab.size() * 0.95;
                    Quaternionf turned = new Quaternionf().rotationY((float) slab.angle()).rotateX((float) (slab.tilt() * tilted));
                    Vec3 place = middle.add(out.scale(blocks * slab.away())).add(0.0, slab.high() * (0.5 * tilted - 0.15), 0.0);
                    if (slab.black()) {
                        // Red light behind it, so that black is seen on dark ground and at night.
                        brush.block(brush.nearer(place, -size * 0.5), size * 1.3, slab.high() + size * 0.25, turned, brightness -> EffectColors.BLACK_FLASH.at(2), LightTexture.FULL_BRIGHT);
                        brush.block(place, size, slab.high(), turned, brightness -> EffectColors.BLACK_FLASH.at(brightness > 3 ? 1 : 0), LightTexture.FULL_BRIGHT);
                    } else {
                        brush.block(place, size * 1.3, slab.high() * 0.7, turned, brightness -> WeightlessAura.shaded(ground, brightness - 1), light);
                    }
                }
            }
            for (int i = 0; i < splinters.size(); i++) {
                FlyingPiece splinter = splinters.get(i);
                if (seconds < splinter.seconds()) {
                    float turned = splinter.turn() + seconds * 8.0F;
                    Quaternionf turn = new Quaternionf().rotationXYZ(turned, turned * 0.7F, splinter.turn());
                    double size = 0.14 * (1.0 - seconds / splinter.seconds());
                    Vec3 place = splinter.at(middle, seconds, SPLINTERS_DRAG, SPLINTERS_FALL);
                    if (i % 3 == 0) {
                        brush.block(place, size * 0.7, turn, EffectColors.BLACK_FLASH);
                    } else {
                        brush.block(place, size, size, turn, brightness -> WeightlessAura.shaded(ground, brightness), light);
                    }
                }
            }
            // Bolts creep over the broken blocks for as long as they lie there, fewer and thinner toward the end.
            RandomSource creeps = Lightning.now(seconds, 11);
            for (int i = 0; i < Lightning.fewer(4) * there; i++) {
                double angle = 2.0 * Math.PI * creeps.nextDouble();
                Vec3 out = new Vec3(Math.sin(angle), 0.0, Math.cos(angle));
                double from = 0.25 + 0.35 * creeps.nextDouble();
                Lightning.draw(brush, Lightning.path(middle.add(out.scale(blocks * from)).add(0.0, OVER_THE_BLOCKS, 0.0),
                    middle.add(out.yRot(0.5F).scale(blocks * (from + 0.4))).add(0.0, OVER_THE_BLOCKS, 0.0), 0.10, creeps), 0.07 * (1.0 - 0.6 * seconds / (LIES + SINKS)), true);
            }
            if (seconds < BOLTS_FOR) {
                Lightning.burst(brush, middle.add(0.0, 0.1, 0.0), new Vec3(0.0, 0.2, 0.0), 0.1, Lightning.fewer(5), 2.4, 0.08, Lightning.now(seconds, 9));
            }
            return true;
        }
    }
}
