package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import com.sorcery.epicfightsorcery.combat.FloorWave;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.config.ClientConfig;

/**
 * How a Black Flash ends, once the two are let go. A move that ends the fight throws the enemy far, black clots hang in the
 * air along his way and the floor splits under it. A move that begins one sends all the energy into the ground: black cracks with red light run out from under
 * his feet and slabs of the floor tilt up. Nothing is thrown and nobody is hurt by the ground; the server says which it is.
 */
final class BlackFlashEnd {
    private BlackFlashEnd() {}

    /** At nobody when the client does not know the two. */
    static void flies(@Nullable Entity fighter, @Nullable LivingEntity body) {
        if (fighter != null && body != null && EffectSwitches.FLASH.isOn()) {
            DrawnEffects.start(new Trail(fighter, body), 0.0F);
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

    /**
     * Black clots stay where he flew through, fall slowly and are gone after two seconds, and under his way the floor splits in black and
     * red. The camera is mostly behind the fighter and looks along the way: so the clots are not on one line, where each would hide the
     * next, but all round it.
     */
    private static final class Trail implements DrawnEffect {

        private static final double GROWS_FOR = 1.2;
        private static final double STAYS = 2.2;
        private static final double APART = 0.28;
        private static final double TELEPORTED = 6.0;
        private static final double BEHIND_HIM = 0.07;
        private static final double GLOWS_FROM = 0.10;
        private static final double BOLT_LASTS = 0.65;
        private static final int MOST = 44;
        private static final double ROUND_THE_WAY = 0.50;
        /** The split in the floor: over the pieces of a floor that is broken too, and so many blocks below him it still belongs to him. */
        private static final double OVER_THE_FLOOR = 0.05;
        private static final double FLOOR_WITHIN = 4.0;
        private static final double GLOWS_FOR = 1.0;

        private record Clot(Vec3 from, double born, double size, float turn) {}

        /** @param twig it leaves the split to one side */
        private record Crack(Vec3 from, Vec3 to, double born, double wide, boolean twig) {}

        private final LivingEntity body;
        private final Vec3 way;
        private final RandomSource random = RandomSource.create();
        private final List<Clot> clots = new ArrayList<>();
        private final List<Crack> cracks = new ArrayList<>();
        private Vec3 last;
        @Nullable private Vec3 lastCrack;

        private Trail(Entity fighter, LivingEntity body) {
            this.body = body;
            Vec3 out = body.position().subtract(fighter.position()).multiply(1.0, 0.0, 1.0);
            this.way = out.length() < 0.1 ? Vec3.directionFromRotation(0.0F, fighter.getYRot()) : out.normalize();
            this.last = middle(1.0F);
        }

        private Vec3 middle(float partialTick) {
            return HitStopClient.shownAt(body, partialTick).add(0.0, body.getBbHeight() * 0.55, 0.0);
        }

        @Override
        public boolean draw(Brush brush, float seconds, float partialTick) {
            if (seconds < GROWS_FOR && !body.isRemoved() && body.level() == Minecraft.getInstance().level) {
                Vec3 now = middle(partialTick);
                double gone = now.distanceTo(last);
                for (double at = APART; at <= gone && gone < TELEPORTED && clots.size() < MOST; at += APART) {
                    Vec3 place = last.lerp(now, at / gone);
                    double angle = clots.size() * 2.4;
                    Vec3 aside = way.cross(new Vec3(0.0, 1.0, 0.0)).scale(Math.cos(angle)).add(0.0, Math.sin(angle), 0.0);
                    clots.add(new Clot(place.add(aside.scale(ROUND_THE_WAY * (0.45 + 0.55 * random.nextDouble()))), seconds, 0.07 + 0.10 * random.nextDouble(), random.nextFloat() * 6.0F));
                    splits(place, seconds);
                }
                if (gone >= TELEPORTED) {
                    lastCrack = null;
                }
                if (gone >= APART) {
                    last = now;
                }
            }
            for (Crack crack : cracks) {
                draw(brush, crack, seconds - crack.born());
            }
            double dies = 1.0 - (seconds - GLOWS_FROM) / BOLT_LASTS;
            if (clots.size() > 2 && dies > 0.0) {
                // One bolt from him back to where he stood: that is what is seen of the way from behind the one who struck.
                Lightning.blazing(brush, Lightning.path(clots.getLast().from(), clots.getFirst().from(), 0.16, Lightning.now(seconds, 7)), 0.075 * Math.min(1.0, dies));
            }
            for (Clot clot : clots) {
                // Behind him and not on him, or he flies as a lump.
                double age = (seconds - clot.born() - BEHIND_HIM) / STAYS;
                if (age > 0.0 && age < 1.0) {
                    double size = clot.size() * Math.min(1.0, 0.4 + age * 20.0) * (1.0 - age * age);
                    Vec3 place = clot.from().add(0.0, -0.5 * age * age, 0.0);
                    Quaternionf turned = new Quaternionf().rotationXYZ(clot.turn(), clot.turn() * 2.0F, (float) age);
                    Lightning.clot(brush, place, size, turned);
                }
            }
            return seconds < GROWS_FOR + STAYS;
        }

        /** The floor under this place of his way splits on. Over a drop it does not. */
        private void splits(Vec3 place, double seconds) {
            double floor = BlocksOnTheFloor.floorAt(body.level(), place, 0.0, FLOOR_WITHIN);
            if (Double.isNaN(floor)) {
                lastCrack = null;
                return;
            }
            Vec3 aside = way.cross(new Vec3(0.0, 1.0, 0.0));
            Vec3 here = new Vec3(place.x, floor + OVER_THE_FLOOR, place.z).add(aside.scale(0.44 * (random.nextDouble() - 0.5)));
            if (lastCrack != null && Math.abs(lastCrack.y - here.y) < 0.3) {
                cracks.add(new Crack(lastCrack, here, seconds, 0.13 + 0.10 * random.nextDouble(), false));
                if (random.nextInt(3) > 0) {
                    Vec3 to = here.add(aside.scale((random.nextBoolean() ? 1.0 : -1.0) * (0.18 + 0.32 * random.nextDouble()))).add(way.scale(0.12 + 0.25 * random.nextDouble()));
                    cracks.add(new Crack(here, to, seconds, 0.10, true));
                }
            }
            lastCrack = here;
        }

        private void draw(Brush brush, Crack crack, double age) {
            double there = Math.min(1.0, (STAYS - age) / 0.5);
            if (there <= 0.0) {
                return;
            }
            double wide = crack.wide() * there * Math.min(1.0, 0.4 + age * 12.0);
            double end = crack.twig() ? 0.45 : 1.0;
            if (age < GLOWS_FOR) {
                double glows = 1.0 + 1.6 * (1.0 - age / GLOWS_FOR);
                brush.lineOnTheFloor(crack.from(), crack.to(), wide * glows, wide * glows * end, EffectColors.BLACK_FLASH.at(age < 0.25 ? 3 : 2));
            }
            Vec3 above = new Vec3(0.0, 0.012, 0.0);
            brush.lineOnTheFloor(crack.from().add(above), crack.to().add(above), wide, wide * end, EffectColors.BLACK_FLASH.at(0));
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
