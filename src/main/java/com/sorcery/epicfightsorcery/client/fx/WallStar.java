package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Somebody is thrown against a wall: a star of flat cracks bursts open on it behind his back, pieces of the wall fall, and a short ring of
 * pressed air in the attacker's colour says that this wall has just stunned him.
 */
final class WallStar implements DrawnEffect {

    private static final double LASTS = 1.6;
    private static final double CLOSES = 0.25;
    private static final double OPENS = 0.10;
    private static final double RING = 0.24;
    private static final int RAYS = 11;
    /** Blocks. The cracks begin behind his back, so even a short one has to come out beside him. */
    private static final double LONGEST = 1.7;
    private static final double SHORTEST = 0.75;
    private static final double WIDE = 0.13;
    private static final int STONES = 14;
    private static final double OFF_THE_WALL = 0.012;

    private final Vec3 middle;
    private final Vec3 away;
    private final Vec3 aside;
    private final Vec3 above;
    /** Each ray as its places on the wall, from the middle to its point. */
    private final List<List<Vec3>> rays = new ArrayList<>();
    private final AirLook look;
    private final int wall;
    private final int light;

    /** @param place on the face of the wall @param away from it, one block long */
    static void at(ClientLevel level, @Nullable Entity attacker, Vec3 place, Vec3 away, int seed) {
        if (attacker == null || !EffectSwitches.WALL_STAR.isOn()) {
            return;
        }
        RandomSource random = RandomSource.create(seed);
        BlockPos hit = BlockPos.containing(place.subtract(away.scale(0.1)));
        BlockState stone = FloorWave.blockAt(level, hit);
        BlockPos before = BlockPos.containing(place.add(away.scale(0.1)));
        DrawnEffects.start(new WallStar(place, away, AirLook.of(attacker), GroundColor.of(level, hit, stone), LevelRenderer.getLightColor(level, before), random, on -> {
            BlockPos block = BlockPos.containing(on.subtract(away.scale(0.1)));
            BlockPos open = BlockPos.containing(on.add(away.scale(0.1)));
            return !level.getBlockState(block).getCollisionShape(level, block).isEmpty() && level.getBlockState(open).getCollisionShape(level, open).isEmpty();
        }), 0.0F);
        stones(level, place, away, stone, hit, random);
    }

    /** @param isWall is this place on the face of the wall? No crack runs over its edge */
    WallStar(Vec3 place, Vec3 away, AirLook look, int wall, int light, RandomSource random, Predicate<Vec3> isWall) {
        this.middle = place.add(away.scale(OFF_THE_WALL));
        this.away = away;
        this.aside = away.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        this.above = aside.cross(away);
        this.look = look;
        this.wall = wall;
        this.light = light;
        for (int i = 0; i < RAYS; i++) {
            double angle = 2.0 * Math.PI * (i + 0.55 * random.nextDouble()) / RAYS;
            double length = SHORTEST + (LONGEST - SHORTEST) * Math.pow(random.nextDouble(), 1.6);
            List<Vec3> ray = new ArrayList<>();
            for (int corner = 1; corner <= 3; corner++) {
                Vec3 on = middle.add(onTheWall(angle).scale(length * corner / 3.0));
                angle += 0.75 * (random.nextDouble() - 0.5);
                if (!isWall.test(on)) {
                    break;
                }
                ray.add(on);
            }
            if (!ray.isEmpty()) {
                rays.add(ray);
            }
        }
    }

    private static void stones(ClientLevel level, Vec3 place, Vec3 away, BlockState stone, BlockPos hit, RandomSource random) {
        if (stone.isAir() || !stone.shouldSpawnTerrainParticles()) {
            return;
        }
        for (int i = FlyingPiece.asMany(STONES); i > 0; i--) {
            Vec3 from = place.add(away.scale(0.08)).add(away.cross(new Vec3(0.0, 1.0, 0.0)).scale(random.nextDouble() - 0.5)).add(0.0, random.nextDouble() - 0.4, 0.0);
            Particle flies = Minecraft.getInstance().particleEngine.createParticle(new BlockParticleOption(ParticleTypes.BLOCK, stone).setPos(hit), from.x, from.y, from.z, 0.0, 0.0, 0.0);
            if (flies != null) {
                double fast = 0.05 + 0.10 * random.nextDouble();
                flies.setParticleSpeed(away.x * fast + 0.04 * random.nextGaussian(), 0.08 + 0.10 * random.nextDouble(), away.z * fast + 0.04 * random.nextGaussian());
                flies.scale(0.9F + 0.9F * random.nextFloat());
                flies.setLifetime(20 + random.nextInt(14));
            }
        }
    }

    private Vec3 onTheWall(double angle) {
        return aside.scale(Math.cos(angle)).add(above.scale(Math.sin(angle)));
    }

    /** The places of the cracks, for a test. */
    List<List<Vec3>> rays() {
        return rays;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seconds >= LASTS) {
            return false;
        }
        double open = Math.min(1.0, (Splinter.stepped(seconds) + 0.05) / OPENS) * Math.min(1.0, (LASTS - seconds) / CLOSES);
        Vec3 lit = away.scale(0.008);
        for (List<Vec3> ray : rays) {
            crack(brush, ray, WIDE * 1.7 * open, open, Vec3.ZERO, WeightlessAura.shaded(wall, 4));
            crack(brush, ray, WIDE * open, open, lit, WeightlessAura.shaded(PressedRing.mixed(wall, 0x000000, 0.72), 1));
        }
        if (seconds < RING) {
            ring(brush, Splinter.stepped(seconds) / RING);
        }
        return true;
    }

    /** One crack from the middle to its point, lying on the wall. */
    private void crack(Brush brush, List<Vec3> ray, double wide, double open, Vec3 over, int color) {
        Vec3 from = middle;
        double wideFrom = wide;
        for (int i = 0; i < ray.size(); i++) {
            Vec3 to = middle.add(ray.get(i).subtract(middle).scale(open));
            double wideTo = i == ray.size() - 1 ? 0.0 : wide * (1.0 - (i + 1.0) / ray.size()) + wide * 0.12;
            Vec3 half = to.subtract(from).cross(away).normalize().scale(0.5);
            brush.flat(List.of(from.subtract(half.scale(wideFrom)).add(over), from.add(half.scale(wideFrom)).add(over), to.add(half.scale(wideTo)).add(over),
                to.subtract(half.scale(wideTo)).add(over)), color, light);
            from = to;
            wideFrom = wideTo;
        }
    }

    private void ring(Brush brush, double age) {
        double radius = 0.45 + 0.85 * (1.0 - Math.pow(1.0 - age, 2.0));
        for (int i = 0; i < look.lines; i++) {
            double angle = 2.0 * Math.PI * (i + 0.5 * Splinter.chance(3, i)) / look.lines;
            double half = Math.PI / look.lines * 0.62 * (1.0 - 0.5 * age);
            AirArc.draw(brush, middle.add(away.scale(0.05 + 0.10 * age)), aside, above, away, angle - half, angle + half, radius, 0.15 * Math.min(1.3, look.wide) * (1.0 - 0.7 * age), look.colors());
        }
    }
}
