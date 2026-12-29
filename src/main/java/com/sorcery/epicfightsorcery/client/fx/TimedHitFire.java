package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * A hit with the right timing has landed: the energy does not stop at the enemy. Blue fire goes in at the fist, stands out of his back while
 * the fighters are held, and tears away behind him when they move on.
 * <p>
 * He himself would hide it from the one who struck him, so the fire opens like a crown round his outline, the wider the more the eyes look
 * along the blow. Behind him there may be a wall: fire that meets it spreads over it.
 * <p>
 * It is drawn by hand, so to say: a new drawing a few times a second and none in between.
 */
final class TimedHitFire implements DrawnEffect {

    /** When the message brings no hold, because the freeze is switched off. */
    private static final float HOLDS = 0.15F;
    private static final double DRAWINGS_PER_SECOND = 14.0;
    /** Seconds after the hold in which it shoots out to its full length, and in which it then tears away from him. */
    private static final double SHOOTS_IN = 0.08;
    private static final double TEARS_IN = 0.42;
    /** Shares of the full length: in the very first picture, and at the end of the hold. */
    private static final double AT_ONCE = 0.42;
    private static final double WHILE_HELD = 0.66;

    /** The one in the middle, and those of the crown round it. */
    private static final int CROWN = 9;
    private static final double LONG = 1.75;
    private static final double WIDE = 0.34;
    /** Behind somebody broader than a man it is so many times longer at most. */
    private static final double LARGEST = 1.8;
    /** How far a tongue of the crown leans away from the blow, in radians, seen from the side and seen along the blow. */
    private static final double OPENS = Math.toRadians(20.0);
    private static final double OPENS_WIDE = Math.toRadians(56.0);
    /** Fire rises: so many blocks at the end of its way. */
    private static final double RISES = 0.20;

    /** The short ones at the fist. */
    private static final int AT_THE_FIST = 6;
    private static final double LONG_AT_THE_FIST = 0.46;
    private static final double WIDE_AT_THE_FIST = 0.15;
    /** Nearer to the eyes than this, as in first person, those have only a share of their size. */
    private static final double CLOSE = 1.4;
    private static final double SIZE_CLOSE = 0.5;

    /** Places along a tongue, and how wide it is at each: narrow at the root, then a belly, then a long torn tip. */
    private static final double[] OUTLINE = {0.42, 0.86, 1.0, 0.82, 0.62, 0.40, 0.22, 0.0};
    private static final double[] BLUE = {0.28, 0.64, 0.74, 0.58, 0.40, 0.22, 0.06, 0.0};
    private static final double[] CORE = {0.18, 0.40, 0.44, 0.28, 0.12, 0.0, 0.0, 0.0};
    private static final double JAGGED = 0.085;
    /** The licks at its sides: at which place. */
    private static final int[] LICKS = {2, 3, 4, 5};
    /** It stays so far before a wall, so that its broad side does not stand in the stone. */
    private static final double BEFORE_THE_WALL = 0.09;
    private static final double SPREADS = 0.75;

    private static final int EMBERS = 14;
    /** As far as the last ember behind it flies, as a share of the length of a tongue. */
    private static final double LONGEST = 1.7;

    /** Where the way of a tongue ends at a block. @param looks away from the block, one long */
    record Wall(Vec3 place, Vec3 looks) {}

    /** Asks the world for the first wall between two places. */
    @FunctionalInterface
    interface Walls {
        @Nullable
        Wall between(Vec3 from, Vec3 to);
    }

    /** @param out away from the way of the blow, one long; zero for the one in the middle */
    record Tongue(int which, Vec3 out, double length, double wide) {}

    /** A tongue in one drawing. @param wall it meets at its full length, or null */
    record Line(Tongue tongue, List<Vec3> places, @Nullable Wall wall) {}

    private final Vec3 fist;
    private final Vec3 inside;
    private final Vec3 way;
    private final double back;
    private final double larger;
    private final double hold;
    private final double sizeAtTheFist;
    private final int embers;
    private final boolean isStill;
    private final Walls walls;
    private final List<Tongue> behindHim = new ArrayList<>();
    private final List<Tongue> atTheFist = new ArrayList<>();
    /** The drawing that is shown, and the second it belongs to: between two of them nothing is worked out and the world is not asked. */
    private final List<Line> shownNow = new ArrayList<>();
    private double timeShown = -1.0;

    /** @param middle of the one who was struck @param way where the blow went, one block long @param hold seconds the fighters are held */
    static TimedHitFire at(Entity target, Vec3 middle, Vec3 fist, Vec3 way, float hold) {
        Minecraft game = Minecraft.getInstance();
        ParticleStatus particles = game.options.particles().get();
        ClientLevel level = game.level;
        return new TimedHitFire(fist, middle, way, target.getBbWidth(), hold, game.gameRenderer.getMainCamera().getPosition().distanceTo(fist) < CLOSE,
            particles == ParticleStatus.ALL ? EMBERS : particles == ParticleStatus.DECREASED ? EMBERS / 2 : 0, game.options.hideLightningFlash().get(), (from, to) -> {
                BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
                return hit.getType() == HitResult.Type.MISS ? null : new Wall(hit.getLocation(), Vec3.atLowerCornerOf(hit.getDirection().getNormal()));
            });
    }

    TimedHitFire(Vec3 fist, Vec3 middle, Vec3 way, double hisWidth, float hold, boolean isClose, int embers, boolean isStill, Walls walls) {
        this.fist = fist;
        this.way = way;
        this.hold = hold > 0.0F ? hold : HOLDS;
        this.sizeAtTheFist = isClose ? SIZE_CLOSE : 1.0;
        this.embers = embers;
        this.isStill = isStill;
        this.walls = walls;
        // On the line of the blow, as deep in him as his middle.
        this.inside = fist.add(way.scale(Math.max(0.0, middle.subtract(fist).dot(way))));
        this.back = hisWidth / 2.0;
        this.larger = Math.clamp(1.0 + 0.5 * (hisWidth - 0.6), 1.0, LARGEST);
        Vec3 aside = way.cross(Math.abs(way.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)).normalize();
        Vec3 upwards = aside.cross(way);
        behindHim.add(new Tongue(0, Vec3.ZERO, LONG * 1.12, WIDE * 1.15));
        for (int i = 1; i <= CROWN; i++) {
            double angle = 2.0 * Math.PI * (i + 0.5 * SteadyChance.of(i, 1)) / CROWN;
            behindHim.add(new Tongue(i, aside.scale(Math.cos(angle)).add(upwards.scale(Math.sin(angle))), LONG * (0.66 + 0.40 * SteadyChance.of(i, 2)), WIDE * (0.72 + 0.4 * SteadyChance.of(i, 3))));
        }
        for (int i = 0; i < AT_THE_FIST; i++) {
            double angle = 2.0 * Math.PI * (i + 0.6 * SteadyChance.of(i, 4)) / AT_THE_FIST;
            atTheFist.add(new Tongue(40 + i, aside.scale(Math.cos(angle)).add(upwards.scale(Math.sin(angle))), LONG_AT_THE_FIST * (0.7 + 0.6 * SteadyChance.of(i, 5)), WIDE_AT_THE_FIST));
        }
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        int drawing = (int) (seconds * DRAWINGS_PER_SECOND);
        // The moment the fighters move on is a new drawing of its own, or the fire would shoot out late.
        double shown = seconds < hold ? drawing / DRAWINGS_PER_SECOND : hold + (int) ((seconds - hold) * DRAWINGS_PER_SECOND) / DRAWINGS_PER_SECOND;
        int turn = isStill ? 0 : (int) Math.round(shown * DRAWINGS_PER_SECOND * 2.0);
        double broken = shown - hold;
        if (seconds - hold >= SHOOTS_IN + TEARS_IN) {
            return false;
        }
        double reach = reach(shown, hold);
        double root = root(shown, hold);
        if (shown != timeShown) {
            timeShown = shown;
            shownNow.clear();
            shownNow.addAll(behindHim(brush.eye(), reach, root, turn));
        }
        for (Line line : shownNow) {
            tongue(brush, line.places(), line.tongue().wide() * larger * (1.0 - 0.45 * root), line.tongue().which(), turn, root > 0.0);
        }
        if (broken < SHOOTS_IN + TEARS_IN * 0.4) {
            double opens = Math.min(1.0, 0.55 + 0.45 * shown / hold) * sizeAtTheFist;
            double leaves = Math.max(0.0, broken) / (SHOOTS_IN + TEARS_IN * 0.4);
            for (Tongue tongue : atTheFist) {
                tongue(brush, atTheFist(tongue, opens, leaves, turn), tongue.wide() * sizeAtTheFist * (1.0 - 0.6 * leaves), tongue.which(), turn, leaves > 0.0);
            }
        }
        if (broken >= 0.0) {
            embers(brush, seconds - hold);
        }
        return true;
    }

    /** How far out of him it is, as a share of the full length. */
    static double reach(double seconds, double hold) {
        return seconds < hold ? AT_ONCE + (WHILE_HELD - AT_ONCE) * seconds / hold : WHILE_HELD + (1.0 - WHILE_HELD) * Math.min(1.0, (seconds - hold) / SHOOTS_IN + 0.5);
    }

    /** Where it begins, as a share of its length: 0 at him, 1 when nothing is left of it. */
    static double root(double seconds, double hold) {
        double tears = Math.clamp((seconds - hold - SHOOTS_IN) / TEARS_IN, 0.0, 1.0);
        return Math.pow(tears, 0.8);
    }

    /** All tongues behind him in one drawing. */
    List<Line> behindHim(Vec3 eye, double reach, double root, int turn) {
        double alongTheView = Math.abs(way.dot(inside.subtract(eye).normalize()));
        double open = OPENS + (OPENS_WIDE - OPENS) * alongTheView * alongTheView;
        return behindHim.stream().map(tongue -> {
            Vec3 goes = way.scale(tongue.which() == 0 ? 1.0 : Math.cos(open)).add(tongue.out().scale(Math.sin(open)));
            Vec3 from = inside.add(way.scale(back * 0.7)).add(tongue.out().scale(0.10 + 0.5 * back * alongTheView));
            Wall wall = walls.between(inside, from.add(goes.scale(tongue.length() * larger * LONGEST)));
            List<Vec3> places = middleLine(tongue, from, goes, reach, root, turn);
            return new Line(tongue, wall == null ? places : places.stream().map(place -> beforeTheWall(place, tongue, wall)).toList(), wall);
        }).toList();
    }

    /** As if there were no wall. */
    private List<Vec3> middleLine(Tongue tongue, Vec3 from, Vec3 goes, double reach, double root, int turn) {
        Vec3 across = tongue.which() == 0 ? new Vec3(0.0, 1.0, 0.0) : tongue.out();
        double ends = tongue.length() * larger * reach * (0.88 + 0.24 * SteadyChance.of(tongue.which(), turn + 11));
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < OUTLINE.length; i++) {
            double along = root + (1.0 - root) * i / (OUTLINE.length - 1.0);
            double bends = i == 0 ? 0.0 : JAGGED * (2.0 * SteadyChance.of(tongue.which() * 16 + i, turn) - 1.0) * (0.4 + along);
            places.add(from.add(goes.scale(ends * along)).add(across.scale(bends)).add(0.0, RISES * along * along * reach, 0.0));
        }
        return places;
    }

    private List<Vec3> atTheFist(Tongue tongue, double opens, double leaves, int turn) {
        Vec3 goes = tongue.out().subtract(way.scale(0.35)).normalize();
        double ends = tongue.length() * opens * (0.8 + 0.4 * SteadyChance.of(tongue.which(), turn + 11));
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < OUTLINE.length; i++) {
            double along = leaves + (1.0 - leaves) * i / (OUTLINE.length - 1.0);
            double bends = i == 0 ? 0.0 : 0.4 * JAGGED * (2.0 * SteadyChance.of(tongue.which() * 16 + i, turn) - 1.0) * sizeAtTheFist;
            places.add(fist.add(goes.scale(ends * (0.12 + 0.88 * along))).add(way.scale(bends)));
        }
        return places;
    }

    /** A place that would be in the wall lies on it, further out by a part of what was cut off. */
    private static Vec3 beforeTheWall(Vec3 place, Tongue tongue, Wall wall) {
        double before = place.subtract(wall.place()).dot(wall.looks()) - BEFORE_THE_WALL;
        if (before >= 0.0) {
            return place;
        }
        Vec3 out = onTheWall(tongue.out().lengthSqr() > 0.0 ? tongue.out() : new Vec3(0.0, 1.0, 0.0), wall);
        Vec3 spreads = out.length() < 0.05 ? Vec3.ZERO : out.normalize();
        return place.add(wall.looks().scale(-before)).add(spreads.scale(-before * SPREADS));
    }

    private static Vec3 onTheWall(Vec3 direction, Wall wall) {
        return direction.subtract(wall.looks().scale(direction.dot(wall.looks())));
    }

    /** @param isTorn off its root, so that it is pointed there too */
    private static void tongue(Brush brush, List<Vec3> places, double wide, int which, int turn, boolean isTorn) {
        brush.strip(places, widths(OUTLINE, wide, isTorn), EffectColors.FOCUS.at(0), 0.0);
        brush.strip(places, widths(BLUE, wide, isTorn), EffectColors.FOCUS.at(2), 0.02);
        for (int i = 0; i < LICKS.length; i++) {
            int at = LICKS[i];
            Vec3 along = places.get(at + 1).subtract(places.get(at - 1));
            Vec3 seen = brush.seenOf(along);
            if (seen.length() < 0.02) {
                continue;
            }
            Vec3 across = seen.cross(brush.ahead()).normalize().scale(i % 2 == 0 ? 1.0 : -1.0);
            double long_ = wide * (0.75 + 0.7 * SteadyChance.of(which * 16 + 100 + i, turn));
            Vec3 foot = places.get(at);
            Vec3 tip = foot.add(across.scale(0.62 * long_ + 0.2 * wide)).add(seen.normalize().scale(long_));
            brush.strip(List.of(foot, tip), new double[] {wide * 0.62, 0.0}, EffectColors.FOCUS.at(0), 0.001);
            brush.strip(List.of(foot, foot.lerp(tip, 0.72)), new double[] {wide * 0.40, 0.0}, EffectColors.FOCUS.at(2), 0.021);
        }
        brush.strip(places, widths(CORE, wide * 1.35, isTorn), EffectColors.FOCUS.at(3), 0.04);
        brush.strip(places, widths(CORE, wide * 0.80, isTorn), EffectColors.FOCUS.at(4), 0.05);
        // The tip is torn off and flies on by itself.
        Vec3 last = places.getLast();
        Vec3 flies = last.subtract(places.get(places.size() - 3));
        Vec3 from = last.add(flies.scale(0.25));
        List<Vec3> scrap = List.of(from, from.add(flies.scale(0.35)), from.add(flies.scale(1.0)));
        brush.strip(scrap, new double[] {0.0, wide * 0.30, 0.0}, EffectColors.FOCUS.at(1), 0.0);
        brush.strip(scrap, new double[] {0.0, wide * 0.13, 0.0}, EffectColors.FOCUS.at(3), 0.02);
    }

    private static double[] widths(double[] shares, double wide, boolean isTorn) {
        double[] widths = ZoneShape.times(shares, wide);
        if (isTorn) {
            widths[0] = 0.0;
            widths[1] *= 0.55;
        }
        return widths;
    }

    private void embers(Brush brush, double seconds) {
        double age = seconds / (SHOOTS_IN + TEARS_IN);
        for (int i = 0; i < embers; i++) {
            Line line = shownNow.get(i % shownNow.size());
            Tongue near = line.tongue();
            double far = (0.5 + 1.6 * SteadyChance.of(i, 21)) * (1.0 - Math.pow(1.0 - age, 2.0));
            Vec3 place = inside.add(way.scale(back + far)).add(near.out().scale(0.15 + 0.7 * far * SteadyChance.of(i, 22))).add(0.0, 0.5 * age * SteadyChance.of(i, 23), 0.0);
            Vec3 stands = line.wall() == null ? place : beforeTheWall(place, near, line.wall());
            double size = (0.035 + 0.045 * SteadyChance.of(i, 24)) * (1.0 - age);
            brush.block(stands, size, new Quaternionf().rotationXYZ(i, i * 2.0F, (float) age * 5.0F), EffectColors.FOCUS);
        }
    }
}
