package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.config.ClientConfig;

/**
 * How a Black Flash ends, once the two are let go. A move that ends the fight throws the enemy far, and black clots hang in the
 * air along his way. A move that begins one sends all the energy into the ground: black cracks with red light run out from under
 * his feet and slabs of the floor tilt up. Nothing is thrown and nobody is hurt by the ground; the server says which it is.
 */
final class BlackFlashEnd {
    private BlackFlashEnd() {}

    /** At nobody when the client does not know him. */
    static void flies(@Nullable LivingEntity body) {
        if (body != null && EffectSwitches.FLASH.isOn()) {
            DrawnEffects.start(new Trail(body), 0.0F);
        }
    }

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

    /** Black clots stay where he flew through, fall slowly and are gone after two seconds. */
    private static final class Trail implements DrawnEffect {

        private static final double GROWS_FOR = 1.2;
        private static final double STAYS = 2.2;
        private static final double APART = 0.28;
        private static final int MOST = 40;

        private record Clot(Vec3 from, double born, double size, float turn) {}

        private final LivingEntity body;
        private final RandomSource random = RandomSource.create();
        private final List<Clot> clots = new ArrayList<>();
        private Vec3 last;

        private Trail(LivingEntity body) {
            this.body = body;
            this.last = middle(1.0F);
        }

        private Vec3 middle(float partialTick) {
            return body.getPosition(partialTick).add(0.0, body.getBbHeight() * 0.55, 0.0);
        }

        @Override
        public boolean draw(Brush brush, float seconds, float partialTick) {
            if (seconds < GROWS_FOR && !body.isRemoved() && body.level() == Minecraft.getInstance().level) {
                Vec3 now = middle(partialTick);
                double way = now.distanceTo(last);
                for (double at = APART; at <= way && way < 6.0 && clots.size() < MOST; at += APART) {
                    Vec3 aside = Lightning.anywhere(random).scale(0.16);
                    clots.add(new Clot(last.lerp(now, at / way).add(aside), seconds, 0.12 + 0.12 * random.nextDouble(), random.nextFloat() * 6.0F));
                }
                if (way >= APART) {
                    last = now;
                }
            }
            for (Clot clot : clots) {
                double age = (seconds - clot.born()) / STAYS;
                if (age < 1.0) {
                    double size = clot.size() * Math.min(1.0, 0.4 + age * 20.0) * (1.0 - age * age);
                    Vec3 place = clot.from().add(0.0, -0.5 * age * age, 0.0);
                    Quaternionf turned = new Quaternionf().rotationXYZ(clot.turn(), clot.turn() * 2.0F, (float) age);
                    Lightning.clot(brush, place, size, turned);
                }
            }
            return seconds < GROWS_FOR + STAYS;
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

        /**
         * One slab of the floor.
         *
         * @param angle where it lies round the middle, and so the way it tilts
         * @param away  the share of the radius, 0 to 1
         */
        private record Slab(double angle, double away, double size, double tilt, boolean black) {}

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
                    0.25 + 0.45 * random.nextDouble(), i % 3 == 0));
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
                    double size = slab.size() * 1.2;
                    brush.block(middle.add(out.scale(blocks * slab.away())).add(0.0, size * (0.45 * tilted - 0.30), 0.0), size, size * 0.7,
                        new Quaternionf().rotationY((float) slab.angle()).rotateX((float) (-slab.tilt() * tilted)),
                        slab.black() ? brightness -> EffectColors.BLACK_FLASH.at(brightness > 3 ? 1 : 0) : brightness -> WeightlessAura.shaded(ground, brightness - 1), light);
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
            if (seconds < BOLTS_FOR) {
                Lightning.burst(brush, middle.add(0.0, 0.1, 0.0), new Vec3(0.0, 0.2, 0.0), 0.1, Lightning.fewer(5), 2.4, 0.08, Lightning.now(seconds, 9));
            }
            return true;
        }
    }
}
