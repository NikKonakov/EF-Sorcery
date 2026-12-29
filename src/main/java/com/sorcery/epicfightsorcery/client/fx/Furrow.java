package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.types.AttackAnimation;

/**
 * Feet that plough the floor: a dark groove with raised edges, low teeth of dust at its fresh end and a stone now and then. The foot of
 * the slide leaves one, and the heels of somebody who is driven backwards leave two, which shows that he braces himself.
 */
final class Furrow implements DrawnEffect {

    /** Stones fly every so many blocks. */
    private static final double STONES_EVERY = 0.8;
    private static final double STONES_REACH = 0.25;
    /** Half of the way between two heels, as a share of the body's width. */
    private static final double HEELS = 0.28;
    /** A foot higher over the floor than this leaves none. */
    private static final double TOUCHES = 0.30;

    private final ClientLevel level;
    /** Asked with the seconds since it began. */
    private final Predicate<Float> isOver;
    private final Function<Float, List<Vec3>> feet;
    private final List<Groove> grooves;
    private final int seed;
    private double untilAStone;

    /** The foot with which he slides. */
    static void ofAFoot(ClientLevel level, @Nullable Entity player, Optional<ResourceLocation> clip, int seed) {
        if (EffectSwitches.FURROW.isOn()) {
            MoveClip.of(player, clip).ifPresent(move -> DrawnEffects.start(new Furrow(level,
                seconds -> move.isOver(seconds) || move.playing().filter(attack -> move.seconds() > lastContact(attack)).isPresent(),
                partialTick -> move.playing().filter(attack -> !move.isHidden(partialTick)).map(attack -> MoveClip.strikesWith(attack, move.seconds()).stream()
                    .filter(limb -> limb == Limb.LEFT_LEG || limb == Limb.RIGHT_LEG).limit(1).map(limb -> move.footOf(limb, partialTick)).toList()).orElse(List.of()),
                1, seed), 0.0F));
        }
    }

    private static float lastContact(AttackAnimation attack) {
        return attack.phases[attack.phases.length - 1].contact;
    }

    /** The heels of the one who is driven before the player. */
    static void ofHeels(ClientLevel level, @Nullable Entity player, @Nullable LivingEntity target, int ticks, int seed) {
        if (player == null || target == null || !EffectSwitches.FURROW.isOn()) {
            return;
        }
        long until = level.getGameTime() + ticks;
        DrawnEffects.start(new Furrow(level, seconds -> !DrawnEffects.isThere(target) || level.getGameTime() > until, partialTick -> {
            Vec3 middle = target.getPosition(partialTick);
            Vec3 way = middle.subtract(player.getPosition(partialTick)).multiply(1.0, 0.0, 1.0).normalize();
            Vec3 aside = new Vec3(-way.z, 0.0, way.x).scale(target.getBbWidth() * HEELS);
            return List.of(middle.add(aside), middle.subtract(aside));
        }, 2, seed), 0.0F);
    }

    private Furrow(ClientLevel level, Predicate<Float> isOver, Function<Float, List<Vec3>> feet, int count, int seed) {
        this.level = level;
        this.isOver = isOver;
        this.feet = feet;
        this.grooves = IntStream.range(0, count).mapToObj(Groove::new).toList();
        this.seed = seed;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        boolean goesOn = !isOver.test(seconds);
        if (goesOn) {
            List<Vec3> now = feet.apply(partialTick);
            for (int i = 0; i < Math.min(now.size(), grooves.size()); i++) {
                goesOn(grooves.get(i), now.get(i), seconds);
            }
        }
        for (Groove groove : grooves) {
            goesOn |= groove.draw(brush, seconds);
        }
        return goesOn;
    }

    private void goesOn(Groove groove, Vec3 foot, float seconds) {
        double floor = foot.y + 0.1 - Landing.overTheFloor(level, foot.add(0.0, 0.1, 0.0));
        if (foot.y - floor > TOUCHES) {
            groove.breaksOff();
            return;
        }
        Vec3 place = new Vec3(foot.x, floor, foot.z);
        BlockPos below = BlockPos.containing(place.x, place.y - 0.2, place.z);
        double went = groove.goesOn(place, GroundColor.of(level, below, FloorWave.blockAt(level, below)), LevelRenderer.getLightColor(level, below.above()), seconds);
        untilAStone -= went;
        if (went > 0.0 && untilAStone <= 0.0) {
            untilAStone = STONES_EVERY;
            FlyingStones.fly(level, place.add(0.0, -0.2, 0.0), STONES_REACH, seed + (int) (seconds * 100.0F));
        }
    }

    /** One line in the floor. Plain geometry. */
    static final class Groove {
        private static final double LASTS = 1.1;
        private static final double CLOSES = 0.35;
        private static final double PIECE = 0.12;
        /** Farther than this between two pictures the foot was moved. */
        private static final double MOVED = 1.6;
        private static final double WIDE = 0.15;
        private static final double EDGE = 0.045;
        private static final double TEETH_LAST = 0.22;
        private static final double TOOTH = 0.26;

        private record Piece(Vec3 from, Vec3 to, int color, int light, double at, int number) {}

        private final int which;
        private final Deque<Piece> pieces = new ArrayDeque<>();
        @Nullable private Vec3 last;
        private int count;

        Groove(int which) {
            this.which = which;
        }

        void breaksOff() {
            last = null;
        }

        /** @return how many blocks longer it is now */
        double goesOn(Vec3 place, int ground, int light, double seconds) {
            double went = last == null ? 0.0 : place.distanceTo(last);
            if (last == null || went > MOVED) {
                last = place;
                return 0.0;
            }
            if (went < PIECE) {
                return 0.0;
            }
            pieces.addLast(new Piece(last, place, ground, light, seconds, count++));
            last = place;
            return went;
        }

        boolean draw(Brush brush, double seconds) {
            while (!pieces.isEmpty() && seconds - pieces.getFirst().at() >= LASTS) {
                pieces.removeFirst();
            }
            int number = 0;
            Piece before = null;
            for (Iterator<Piece> each = pieces.iterator(); each.hasNext(); number++) {
                Piece piece = each.next();
                double since = seconds - piece.at();
                double open = Math.min(1.0, (LASTS - since) / CLOSES);
                // It begins in a point.
                double from = number == 0 ? 0.0 : open;
                Vec3 aside = piece.to().subtract(piece.from()).cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                Vec3 asideBefore = before == null ? aside : before.to().subtract(before.from()).cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                double rough = 0.8 + 0.4 * Splinter.chance(piece.number(), which);
                line(brush, piece, asideBefore, aside, (WIDE / 2.0 + EDGE) * from, (WIDE / 2.0 + EDGE * rough) * open, 0.012, WeightlessAura.shaded(piece.color(), 4));
                line(brush, piece, asideBefore, aside, WIDE / 2.0 * from, WIDE / 2.0 * open, 0.020, WeightlessAura.shaded(dark(piece.color()), 1));
                if (since < TEETH_LAST) {
                    tooth(brush, piece, aside, since);
                }
                before = piece;
            }
            return !pieces.isEmpty();
        }

        private static void line(Brush brush, Piece piece, Vec3 asideFrom, Vec3 asideTo, double from, double to, double over, int color) {
            Vec3 up = new Vec3(0.0, over, 0.0);
            brush.flat(List.of(piece.from().subtract(asideFrom.scale(from)).add(up), piece.from().add(asideFrom.scale(from)).add(up),
                piece.to().add(asideTo.scale(to)).add(up), piece.to().subtract(asideTo.scale(to)).add(up)), color, piece.light());
        }

        /** The dust leans to the side and back, away from the foot. */
        private void tooth(Brush brush, Piece piece, Vec3 aside, double since) {
            double age = Splinter.stepped(since) / TEETH_LAST;
            double high = TOOTH * (0.55 + 0.45 * Splinter.chance(piece.number(), which + 7)) * (1.0 - age) * (0.6 + age);
            Vec3 side = aside.scale((piece.number() % 2 == 0 ? 1.0 : -1.0) * WIDE * 0.5);
            Vec3 foot = piece.to().add(side.scale(1.0 + 1.5 * age));
            Vec3 broad = brush.right().scale(high * 0.45);
            Vec3 top = foot.add(side.normalize().scale(high * 0.7)).add(0.0, high, 0.0);
            brush.flat(List.of(foot.subtract(broad), foot.add(broad), top), WeightlessAura.shaded(PressedRing.mixed(piece.color(), 0xDDD6CA, 0.4), 3), piece.light());
        }

        private static int dark(int color) {
            return PressedRing.mixed(color, 0x000000, 0.55);
        }
    }
}
