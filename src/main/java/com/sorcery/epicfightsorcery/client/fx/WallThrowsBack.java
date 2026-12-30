package com.sorcery.epicfightsorcery.client.fx;

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Rebound: square frames of blocks run over the face of the wall, which gives like a skin; the blocks of the wall that hold the energy
 * light up along their edges; and he comes back out of it with a violet tail.
 */
final class WallThrowsBack implements DrawnEffect {

    private static final int FRAMES = 3;
    private static final double FRAME_LATER = 0.05;
    private static final double FRAME_LASTS = 0.28;
    private static final double EDGES_LAST = 0.7;
    /** Blocks of the wall further than this from where he met it do not light up. */
    private static final double LIGHTS_UP = 1.7;
    private static final float TAIL_LASTS = 0.34F;
    private static final double TOUCHES = 0.6;
    private static final double WAITS_LONGEST = 0.9;

    private final ClientLevel level;
    private final LivingEntity target;
    /** Where he met the wall, and the way out of it; none when this client sees no wall there. */
    @Nullable private final Vec3 met;
    private final Vec3 out;
    private final Vec3 aside;
    private final Wake chest = new Wake(0.12);
    private final Wake hips = new Wake(0.09);
    private final Scatter thrown;
    /** When he was first seen coming out of the wall, or no time as yet. */
    private float comesBack = Float.MAX_VALUE;
    @Nullable private Vec3 lastSeen;

    /**
     * @param feet where the server has him: here he may still be on his way to the wall
     * @param flew the way he went into it, level and one block long
     */
    static void at(ClientLevel level, @Nullable LivingEntity target, Vec3 feet, Vec3 flew, int seed) {
        if (target != null && EffectSwitches.REBOUND.isOn()) {
            DrawnEffects.start(new WallThrowsBack(level, target, feet, flew, RandomSource.create(seed)), 0.0F);
        }
    }

    private WallThrowsBack(ClientLevel level, LivingEntity target, Vec3 feet, Vec3 flew, RandomSource random) {
        this.level = level;
        this.target = target;
        Vec3 middle = feet.add(0.0, target.getBbHeight() * 0.55, 0.0);
        Optional<BlockHitResult> wall = wallBefore(level, target, middle, flew);
        this.met = wall.map(BlockHitResult::getLocation).orElse(null);
        this.out = wall.map(hit -> Vec3.atLowerCornerOf(hit.getDirection().getNormal())).orElse(flew.reverse());
        this.aside = out.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        this.thrown = Scatter.of(middle, feet.y, out.add(0.0, 0.2, 0.0).normalize(), 16, 5.0, 0.10, 0.6, EffectColors.CURSED_ENERGY, random);
    }

    /** The wall he met. He may have flown along it as much as into it: the face that is nearest along one of the two axes is the one. */
    static Optional<BlockHitResult> wallBefore(ClientLevel level, LivingEntity target, Vec3 middle, Vec3 flew) {
        return Stream.of(new Vec3(Math.signum(flew.x), 0.0, 0.0), new Vec3(0.0, 0.0, Math.signum(flew.z)))
            .filter(axis -> Math.abs(axis.dot(flew)) > 0.2)
            .map(axis -> level.clip(new ClipContext(middle, middle.add(axis.scale(target.getBbWidth() / 2.0 + TOUCHES)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)))
            .filter(hit -> hit.getType() == HitResult.Type.BLOCK)
            .min(Comparator.comparingDouble(hit -> hit.getLocation().distanceToSqr(middle)));
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (target.isRemoved() || seconds > WAITS_LONGEST) {
            return false;
        }
        if (met != null) {
            for (int which = 0; which < FRAMES; which++) {
                double age = (seconds - which * FRAME_LATER) / FRAME_LASTS;
                if (age >= 0.0 && age < 1.0) {
                    frame(brush, which, age);
                }
            }
            if (seconds < EDGES_LAST) {
                edges(brush, seconds);
            }
        }
        Vec3 middle = target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.6, 0.0);
        if (comesBack == Float.MAX_VALUE && lastSeen != null && middle.subtract(lastSeen).dot(out) > 0.01) {
            comesBack = seconds;
        }
        lastSeen = middle;
        if (seconds >= comesBack && seconds < comesBack + TAIL_LASTS) {
            chest.goesOn(middle, seconds);
            hips.goesOn(middle.add(0.0, -0.35, 0.0), seconds);
        }
        boolean goesOn = chest.draw(brush, seconds);
        goesOn |= hips.draw(brush, seconds);
        goesOn |= thrown.draw(brush, seconds);
        return goesOn || seconds < EDGES_LAST;
    }

    private void frame(Brush brush, int which, double age) {
        double half = 0.16 + (0.98 + 0.10 * which) * (1.0 - Math.pow(1.0 - age, 2.2));
        double thick = 1.5 * (0.105 * Math.pow(1.0 - age, 0.8) + 0.012);
        double comesOut = 0.05 + 0.16 * Math.sin(Math.min(1.0, age * 2.2) * Math.PI) * (1.0 - age);
        int blocks = Math.max(4, (int) (half * 2.0 / 0.24));
        Quaternionf turned = new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), out.toVector3f());
        for (int side = 0; side < 4; side++) {
            for (int i = 0; i < blocks; i++) {
                double along = -half + 2.0 * half * (i + 0.5) / blocks;
                double x = side < 2 ? along : side == 2 ? half : -half;
                double y = side == 0 ? half : side == 1 ? -half : along;
                Vec3 place = met.add(aside.scale(x)).add(0.0, y, 0.0);
                // On the wall only: not over its edge and not in the floor.
                if (isFace(BlockPos.containing(place.subtract(out.scale(0.1))))) {
                    brush.block(place.add(out.scale(comesOut)), thick * 1.15, thick * 0.6, turned, EffectColors.CURSED_ENERGY::at, LightTexture.FULL_BRIGHT);
                }
            }
        }
    }

    /** Is this block a part of the wall whose face is open on his side? */
    private boolean isFace(BlockPos block) {
        BlockPos before = BlockPos.containing(Vec3.atCenterOf(block).add(out));
        return !level.getBlockState(block).getCollisionShape(level, block).isEmpty() && level.getBlockState(before).getCollisionShape(level, before).isEmpty();
    }

    /** A bright line round each block of the wall near him; the nearest shines longest. */
    private void edges(Brush brush, float seconds) {
        BlockPos nearest = BlockPos.containing(met.subtract(out.scale(0.1)));
        for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 1; y++) {
                BlockPos block = nearest.offset((int) Math.round(aside.x * x), y, (int) Math.round(aside.z * x));
                Vec3 face = Vec3.atCenterOf(block).add(out.scale(0.512));
                double away = face.distanceTo(met);
                double age = (seconds - 0.03 * away) / (0.36 - 0.10 * away);
                if (away >= LIGHTS_UP || age < 0.0 || age >= 1.0 || !isFace(block)) {
                    continue;
                }
                double half = 0.5 * (1.0 - 0.25 * age) - 0.02;
                double thick = 0.05 * (1.0 - age) + 0.01;
                Vec3 across = aside.scale(half);
                Vec3 up = new Vec3(0.0, half, 0.0);
                brush.bar(face.subtract(across).add(up), face.add(across).add(up), thick, thick, EffectColors.CURSED_ENERGY, 1);
                brush.bar(face.subtract(across).subtract(up), face.add(across).subtract(up), thick, thick, EffectColors.CURSED_ENERGY, 1);
                brush.bar(face.subtract(across).subtract(up), face.subtract(across).add(up), thick, thick, EffectColors.CURSED_ENERGY, 1);
                brush.bar(face.add(across).subtract(up), face.add(across).add(up), thick, thick, EffectColors.CURSED_ENERGY, 1);
            }
        }
    }
}
