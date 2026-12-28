package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * An Outburst: a ring of slabs of cursed energy runs out of the floor to the edge of its reach, and pieces of the ground with them.
 * They stay below the knee, so that whoever falls is seen falling.
 */
final class SlabRing implements DrawnEffect {

    /** Seconds in which the ring runs from him to the edge, and in which one slab has gone again. */
    private static final double RUNS = 0.24;
    private static final double STANDS = 0.20;
    private static final double COMES = 0.045;
    /** From one ring of slabs to the next, in blocks, and where the first one is. */
    private static final double APART = 0.63;
    private static final double FIRST = 0.75;
    private static final int GROUND_EVERY = 4;
    private static final double CRACKS_LAST = 0.9;
    private static final double CRACKS_WIDE = 1.5;
    private static final double RING_LASTS = 0.26;
    private static final double EDGE_LASTS = 0.34;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    /** @param out the way from the middle, one block long @param ground the colour of the ground, or -1 for energy */
    private record Slab(Vec3 foot, Vec3 out, double comes, double wide, double high, int ground, int light) {}

    private record Thrown(Scatter blocks, double comes) {}

    private final Vec3 floor;
    private final double reach;
    private final List<Slab> slabs = new ArrayList<>();
    private final List<Thrown> thrown = new ArrayList<>();

    /** @param floor the middle, at the height on which he stands @param met whom it meets */
    static void at(ClientLevel level, Vec3 floor, double reach, List<Integer> met, int seed) {
        if (EffectSwitches.OUTBURST.isOn()) {
            DrawnEffects.start(new SlabRing(level, floor, reach, met, RandomSource.create(seed)), 0.0F);
        }
    }

    private SlabRing(ClientLevel level, Vec3 floor, double reach, List<Integer> met, RandomSource random) {
        this.floor = floor.add(0.0, 0.02, 0.0);
        this.reach = reach;
        for (double radius = FIRST; radius < reach; radius += APART) {
            int count = FlyingPiece.asMany((int) (6 + radius * 5.5));
            for (int i = 0; i < count; i++) {
                double angle = 2.0 * Math.PI * (i + 0.24 * random.nextDouble()) / count + radius;
                Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
                Vec3 foot = floor.add(out.scale(radius + 0.2 * random.nextDouble() - 0.1));
                BlockPos below = BlockPos.containing(foot.x, foot.y - 0.2, foot.z);
                BlockState ground = FloorWave.blockAt(level, below);
                if (isFloor(level, foot)) {
                    slabs.add(new Slab(foot, out, RUNS * radius / reach, 0.20 + 0.10 * random.nextDouble(), (0.34 + 0.10 * radius / reach) * (0.8 + 0.4 * random.nextDouble()),
                        i % GROUND_EVERY == 0 ? GroundColor.of(level, below, ground) : -1, LevelRenderer.getLightColor(level, below.above())));
                }
            }
        }
        thrown.add(new Thrown(Scatter.of(floor.add(0.0, 0.1, 0.0), floor.y, UP, 22, 5.5, 0.11, 0.6, EffectColors.CURSED_ENERGY, random), 0.0));
        for (int id : met) {
            Entity other = level.getEntity(id);
            if (other != null) {
                Vec3 way = other.position().subtract(floor);
                thrown.add(new Thrown(Scatter.of(other.position().add(0.0, other.getBbHeight() * 0.35, 0.0), floor.y, way.normalize().add(UP).normalize(), 6, 4.0, 0.08, 0.5,
                    EffectColors.CURSED_ENERGY, random), RUNS * Math.min(1.0, way.length() / reach)));
            }
        }
    }

    /** None in the air beyond an edge and none in a wall; a carpet is no wall. */
    static boolean isFloor(ClientLevel level, Vec3 foot) {
        BlockPos below = BlockPos.containing(foot.x, foot.y - 0.2, foot.z);
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty() && level.getBlockState(below.above()).getCollisionShape(level, below.above()).max(Direction.Axis.Y) < 0.5;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seconds < CRACKS_LAST) {
            // They close towards the middle at the end.
            brush.onTheFloor(EffectSheet.cracks(seconds < 0.3), floor, EffectSheet.CRACKS_BLOCKS * CRACKS_WIDE * Math.min(1.0, (CRACKS_LAST - seconds) / 0.25));
        }
        brush.energyRing(floor.add(0.0, 0.10, 0.0), UP, seconds / RING_LASTS, 0.3, 1.5, 0.30);
        // A low one runs on to the edge: it shows who is met.
        brush.energyRing(floor.add(0.0, 0.10, 0.0), UP, seconds / EDGE_LASTS, 0.5, reach, 0.10);
        for (Slab slab : slabs) {
            double since = seconds - slab.comes();
            double grown = Math.min(1.0, since / COMES) * Math.min(1.0, (STANDS - since) / (STANDS - COMES));
            if (since < 0.0 || grown <= 0.02) {
                continue;
            }
            Vec3 foot = slab.foot().add(slab.out().scale(0.10 * grown));
            // It leans outwards, the way the energy goes.
            Vec3 top = foot.add(slab.out().scale(0.34 * slab.high() * grown)).add(0.0, slab.high() * grown, 0.0);
            if (slab.ground() >= 0) {
                brush.bar(foot, top, slab.wide(), slab.wide() * 0.8, brightness -> WeightlessAura.shaded(slab.ground(), brightness), slab.light());
            } else {
                brush.bar(foot, top, slab.wide(), slab.wide() * 0.8, EffectColors.CURSED_ENERGY, since < 0.12 ? 1 : 0);
                brush.bar(top, top.add(top.subtract(foot).scale(0.22)), slab.wide() * 0.8, slab.wide() * 0.5, EffectColors.CURSED_ENERGY, 2);
            }
        }
        boolean goesOn = seconds < CRACKS_LAST;
        for (Thrown each : thrown) {
            goesOn |= each.blocks().draw(brush, seconds - each.comes());
        }
        return goesOn;
    }
}
