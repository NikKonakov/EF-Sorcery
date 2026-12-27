package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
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
    /** Beyond so many blocks for a whole wave they stand further apart. */
    private static final double MOST = 1200.0;
    /** How long one block of a wave is seen, as part of the way of the whole wave, and at most in seconds: so it is a front and no carpet. */
    private static final double HOPS = 0.3;
    private static final double HOPS_LONGEST = 0.28;
    private static final double HOPS_HIGH = 0.30;
    /** So much before the rule's front, in seconds: a block has to be up when the front is there. */
    private static final double EARLIER = 0.05;
    /** A standing ring is above the pieces of a floor that is cracked. */
    private static final double STANDS_HIGH = 0.30;
    /** Blocks up and down from the middle in which a floor belongs to it, as in the rule. */
    private static final double FLOOR_WITHIN = 1.5;
    private static final double COMES = 0.12;
    private static final double GOES = 0.25;
    private static final double LARGE = 0.15;

    /** @param comes the second in which it appears @param lasts how long it is seen */
    private record Block(Vec3 place, double comes, double lasts, double size, float turn) {}

    private final List<Block> blocks = new ArrayList<>();
    private final ClientLevel level;
    private final boolean runs;
    private final double apart;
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
        this.level = level;
        this.runs = runs;
        this.seconds = seconds;
        this.apart = runs ? Math.max(1.0, reach * Math.sqrt(Math.PI / (RINGS_APART * APART * MOST))) : 1.0;
        if (runs) {
            double hops = Math.min(HOPS_LONGEST, Math.max(0.1, HOPS * seconds));
            for (double radius = FIRST; radius < reach; radius += RINGS_APART * apart) {
                ring(middle, radius, Math.max(0.0, seconds * radius / reach - EARLIER), hops, random);
            }
            ring(middle, reach, Math.max(0.0, seconds - EARLIER), hops, random);
        } else {
            ring(middle, reach, 0.0, seconds, random);
        }
    }

    private void ring(Vec3 middle, double radius, double comes, double lasts, RandomSource random) {
        int whole = (int) (2.0 * Math.PI * radius / (APART * apart));
        // A standing one says where it is dangerous: it is whole with few particles too.
        int count = runs ? FlyingPiece.asMany(whole) : whole;
        for (int i = 0; i < count; i++) {
            double angle = 2.0 * Math.PI * (i + 0.3 * random.nextDouble()) / count + radius;
            Vec3 place = middle.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
            double floor = floorAt(level, place, FLOOR_WITHIN, FLOOR_WITHIN);
            if (!Double.isNaN(floor)) {
                blocks.add(new Block(new Vec3(place.x, floor, place.z), comes, lasts, LARGE * (0.6 + 0.5 * random.nextDouble()), random.nextFloat() * 6.0F));
            }
        }
    }

    /** How high the uppermost floor is here that has room above it; no number where there is none so many blocks up and down from the place. */
    static double floorAt(Level level, Vec3 place, double up, double down) {
        for (BlockPos below = BlockPos.containing(place.x, place.y + up, place.z); below.getY() >= place.y - down - 1.0; below = below.below()) {
            VoxelShape shape = level.getBlockState(below).getCollisionShape(level, below);
            double top = shape.isEmpty() ? Double.NaN : below.getY() + shape.max(Direction.Axis.Y);
            if (top - place.y <= up && place.y - top <= down && level.getBlockState(below.above()).getCollisionShape(level, below.above()).isEmpty()) {
                return top;
            }
        }
        return Double.NaN;
    }

    @Override
    public boolean draw(Brush brush, float now, float partialTick) {
        if (Minecraft.getInstance().level != level || !EffectSwitches.ON_THE_FLOOR.isOn()) {
            return false;
        }
        for (Block block : blocks) {
            double age = now - block.comes();
            if (age < 0.0 || age >= block.lasts()) {
                continue;
            }
            double size = block.size() * Math.min(1.0, runs ? 1.0 : Math.min(age / COMES, (block.lasts() - age) / GOES));
            double high = runs ? HOPS_HIGH * Math.sin(Math.PI * age / block.lasts()) : STANDS_HIGH + 0.05 * Math.sin(age * 5.0 + block.turn());
            brush.block(block.place().add(0.0, size / 2.0 + high, 0.0), size, new Quaternionf().rotationY(block.turn() + (runs ? (float) age * 6.0F : 0.0F)), EffectColors.CURSED_ENERGY);
        }
        return now < seconds + (runs ? HOPS_LONGEST : 0.0);
    }
}
