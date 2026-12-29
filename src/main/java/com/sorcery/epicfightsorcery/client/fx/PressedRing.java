package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Something heavy comes down and presses the air and the dust out over the floor: a broken ring, the low crest of a wave of dust, in
 * the colour of the ground it runs over. No part of it is higher than a knee, and it is gone before the fighters stand again.
 */
final class PressedRing implements DrawnEffect {

    private static final double RUNS = 0.30;
    private static final double BEGINS_AT = 0.28;
    /** Pieces for each block of reach, and at least so many. */
    private static final int PIECES = 6;
    private static final int FEWEST = 9;
    private static final double WIDE = 0.30;
    private static final double HIGHEST = 0.42;
    /** Dust is so much of its way from the colour of the ground to this pale one. */
    private static final double PALE = 0.42;
    private static final int DUST = 0xDDD6CA;

    /** @param out its way from the middle, one block long @param part how much of the circle it covers, in radians @param far its own reach as a share of the whole @param leans where on it the crest is highest, -1 to 1 */
    record Piece(Vec3 out, double part, double far, double high, double leans, int color, int light) {}

    private final Vec3 middle;
    private final double reach;
    private final List<Piece> pieces;

    PressedRing(Vec3 middle, double reach, List<Piece> pieces) {
        this.middle = middle.add(0.0, 0.02, 0.0);
        this.reach = reach;
        this.pieces = pieces;
    }

    /**
     * @param middle on the floor
     * @param reach  how far it runs, in blocks
     */
    static void at(ClientLevel level, Vec3 middle, double reach, int seed) {
        RandomSource random = RandomSource.create(seed);
        List<Piece> pieces = pieces(reach, random, out -> {
            Vec3 foot = middle.add(out.scale(reach));
            BlockPos below = BlockPos.containing(foot.x, foot.y - 0.2, foot.z);
            return SlabRing.isFloor(level, foot) ? new Ground(GroundColor.of(level, below, FloorWave.blockAt(level, below)), LevelRenderer.getLightColor(level, below.above())) : null;
        });
        DrawnEffects.start(new PressedRing(middle, reach, pieces), 0.0F);
    }

    /** @param color of the ground as the player sees it @param light of its place, as the game packs it */
    record Ground(int color, int light) {}

    /** What the floor is in one direction; null where there is none. */
    @FunctionalInterface
    interface GroundAt {
        @Nullable Ground of(Vec3 out);
    }

    /** No piece where there is no floor: the ring breaks off at an edge and at a wall. */
    static List<Piece> pieces(double reach, RandomSource random, GroundAt grounds) {
        List<Piece> pieces = new ArrayList<>();
        int count = Math.max(FEWEST, (int) (reach * PIECES));
        for (int i = 0; i < count; i++) {
            double angle = 2.0 * Math.PI * (i + 0.5 * random.nextDouble()) / count;
            Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
            double part = 2.0 * Math.PI / count * (0.60 + 0.50 * random.nextDouble());
            double far = 0.80 + 0.30 * random.nextDouble();
            double high = Math.min(HIGHEST, 0.14 + 0.12 * reach) * (0.5 + 0.5 * random.nextDouble());
            double leans = 1.2 * random.nextDouble() - 0.6;
            Ground ground = grounds.of(out);
            if (ground != null) {
                pieces.add(new Piece(out, part, far, high, leans, mixed(ground.color(), DUST, PALE), ground.light()));
            }
        }
        return pieces;
    }

    static int mixed(int from, int to, double share) {
        return (int) Mth.lerp(share, from >> 16 & 255, to >> 16 & 255) << 16 | (int) Mth.lerp(share, from >> 8 & 255, to >> 8 & 255) << 8 | (int) Mth.lerp(share, from & 255, to & 255);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double age = Splinter.stepped(seconds) / RUNS;
        // The place goes on smoothly, the shape in steps.
        double runs = 1.0 - Math.pow(1.0 - Math.min(1.0, seconds / RUNS), 2.2);
        if (age >= 1.0) {
            return false;
        }
        for (Piece piece : pieces) {
            double radius = reach * piece.far() * (BEGINS_AT + (1.0 - BEGINS_AT) * runs);
            double wide = WIDE * Math.min(1.0, 0.5 + 0.3 * reach) * (1.0 - 0.75 * age);
            double half = piece.part() / 2.0 * (1.0 - 0.45 * age);
            Vec3 aside = new Vec3(-piece.out().z, 0.0, piece.out().x);
            Vec3 left = turned(piece.out(), aside, -half);
            Vec3 right = turned(piece.out(), aside, half);
            Vec3 crown = turned(piece.out(), aside, half * piece.leans());
            // What it leaves behind on the floor: broad at the crest, a point inside.
            brush.flat(List.of(middle.add(left.scale(radius)), middle.add(right.scale(radius)), middle.add(piece.out().scale(Math.max(0.05, radius - wide)))),
                WeightlessAura.shaded(piece.color(), 3), piece.light());
            // The crest: low, broken, and tipped outwards as it runs.
            double high = piece.high() * Math.sin(Math.PI * Math.min(1.0, 0.25 + 0.75 * age));
            Vec3 top = middle.add(crown.scale(radius + high * 0.8)).add(0.0, high, 0.0);
            Vec3 leftTop = middle.add(left.scale(radius + high * 0.3)).add(0.0, high * 0.35, 0.0);
            Vec3 rightTop = middle.add(right.scale(radius + high * 0.4)).add(0.0, high * 0.5, 0.0);
            Vec3 foot = middle.add(crown.scale(radius));
            brush.flat(List.of(middle.add(left.scale(radius)), foot, top, leftTop), WeightlessAura.shaded(piece.color(), 2), piece.light());
            brush.flat(List.of(foot, middle.add(right.scale(radius)), rightTop, top), WeightlessAura.shaded(piece.color(), 1), piece.light());
            edge(brush, leftTop, top, high, piece);
            edge(brush, top, rightTop, high, piece);
        }
        return true;
    }

    /** The light along the crest, a strip that ends in a point at the lower end. */
    private static void edge(Brush brush, Vec3 from, Vec3 to, double high, Piece piece) {
        Vec3 down = new Vec3(0.0, -high * 0.28, 0.0);
        brush.flat(List.of(brush.nearer(from, 0.012), brush.nearer(to, 0.012), brush.nearer((from.y > to.y ? from : to).add(down), 0.012)), WeightlessAura.shaded(piece.color(), 4), piece.light());
    }

    private static Vec3 turned(Vec3 out, Vec3 aside, double by) {
        return out.scale(Math.cos(by)).add(aside.scale(Math.sin(by)));
    }
}
