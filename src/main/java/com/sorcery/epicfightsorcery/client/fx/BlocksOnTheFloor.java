package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Cursed energy that a strengthened special leaves on the floor: small violet blocks on a ring. The ring runs outwards, as the wave of the
 * Powerhouse does, or it stands and shows an edge: that of his crater, or of the place where Base's second heel will come down.
 */
final class BlocksOnTheFloor implements DrawnEffect {

    /** From one ring of a wave to the next, and from one block of a ring to the next, in blocks. */
    private static final double RINGS_APART = 0.4;
    private static final double APART = 0.42;
    private static final double FIRST = 0.5;
    /** Seconds in which one block of a wave hops up and is gone. */
    private static final double HOPS = 0.28;
    private static final double HOPS_HIGH = 0.30;
    private static final double COMES = 0.12;
    private static final double GOES = 0.25;
    private static final double LARGE = 0.15;

    /** @param comes the second in which it appears @param lasts how long it is seen */
    private record Block(Vec3 place, double comes, double lasts, double size, float turn) {}

    private final List<Block> blocks = new ArrayList<>();
    private final boolean runs;
    private final double seconds;

    /**
     * @param middle at the height of the floor
     * @param reach  how far it runs, or how far from the middle it stands
     */
    static void at(ClientLevel level, Vec3 middle, double reach, boolean runs, int ticks, int seed) {
        if (EffectSwitches.ON_THE_FLOOR.isOn() && ticks > 0) {
            DrawnEffects.start(new BlocksOnTheFloor(level, middle, reach, runs, ticks / 20.0, RandomSource.create(seed)), 0.0F);
        }
    }

    private BlocksOnTheFloor(ClientLevel level, Vec3 middle, double reach, boolean runs, double seconds, RandomSource random) {
        this.runs = runs;
        this.seconds = seconds;
        if (runs) {
            for (double radius = FIRST; radius < reach; radius += RINGS_APART) {
                ring(level, middle, radius, seconds * radius / reach, HOPS, random);
            }
            ring(level, middle, reach, seconds, HOPS, random);
        } else {
            ring(level, middle, reach, 0.0, seconds, random);
        }
    }

    private void ring(ClientLevel level, Vec3 middle, double radius, double comes, double lasts, RandomSource random) {
        int count = FlyingPiece.asMany((int) (2.0 * Math.PI * radius / APART));
        for (int i = 0; i < count; i++) {
            double angle = 2.0 * Math.PI * (i + 0.3 * random.nextDouble()) / count + radius;
            Vec3 place = middle.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
            if (SlabRing.isFloor(level, place)) {
                blocks.add(new Block(place, comes, lasts, LARGE * (0.6 + 0.5 * random.nextDouble()), random.nextFloat() * 6.0F));
            }
        }
    }

    @Override
    public boolean draw(Brush brush, float now, float partialTick) {
        for (Block block : blocks) {
            double age = now - block.comes();
            if (age < 0.0 || age >= block.lasts()) {
                continue;
            }
            double size = block.size() * Math.min(1.0, runs ? 1.0 : Math.min(age / COMES, (block.lasts() - age) / GOES));
            double high = runs ? HOPS_HIGH * Math.sin(Math.PI * age / block.lasts()) : 0.05 + 0.05 * Math.sin(age * 5.0 + block.turn());
            brush.block(block.place().add(0.0, size / 2.0 + high, 0.0), size, new Quaternionf().rotationY(block.turn() + (runs ? (float) age * 6.0F : 0.0F)), EffectColors.CURSED_ENERGY);
        }
        return now < seconds + (runs ? HOPS : 0.0);
    }
}
