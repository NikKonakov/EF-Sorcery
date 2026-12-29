package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.flash.FlashPhases;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The energy of a Black Flash goes straight through the enemy. A hard star of black, white and red stands for a moment where the fist has met him;
 * black bolts with a white and a red edge enter there and tear out of his back, and a part of them, white with a black and a red edge, comes back past the one who struck. When the blow
 * throws nobody they bend down behind him, go into the ground and run on over it.
 * <p>
 * Between the place of the blow and his back nothing is drawn, so he himself stays to be seen. All numbers are in {@link FlashLook}.
 */
final class FlashThrough implements DrawnEffect {

    /** Nearer to the eyes than this, as in first person, everything has only a share of its size, and nothing comes back into the face. */
    private static final double CLOSE = 1.4;
    private static final double SIZE_CLOSE = 0.55;
    /** His body as seen from behind, and how far beside him the picture then stands: as in {@link BlackFlashPicture}. */
    private static final double HIS_BODY = 0.5;
    private static final double BESIDE_HIM = 0.7;
    /** How far a bend goes aside. */
    private static final double JAGGED = 0.26;
    private static final double BRANCH = 0.30;
    /** Of the thick bolt, against the others. */
    private static final double THICK = 1.5;
    /** The directions over the floor whose height is asked once, when the blow lands. */
    private static final int FLOOR_WAYS = 12;
    private static final double FLOOR_WITHIN = 1.6;
    private static final double SAME_FLOOR = 0.3;
    private static final double LAYER = 0.004;
    /** The tones of a bolt, from the edge to the heart: red, white, black on the way into him, and red, black, white for what comes back. */
    private static final int[] INTO_HIM = {2, 4, 0};
    private static final int[] BACK_AGAIN = {2, 0, 4};

    private final Vec3 place;
    /** Where the energy leaves his back. */
    private final Vec3 back;
    private final Vec3 way;
    /** The middle of the fighter at this computer when he sees himself; else null. */
    @Nullable private final Vec3 himself;
    private final double ringsAt;
    private final double lasts;
    private final double share;
    private final double size;
    private final boolean close;
    private final boolean calm;
    private final long luck = RandomSource.create().nextLong();
    /** Where the bolts reach the ground behind him; null when they do not go there. */
    @Nullable private final Vec3 floor;
    /** How far the floor goes on at that height, in {@link #FLOOR_WAYS} directions. */
    private final double[] free = new double[FLOOR_WAYS];

    /**
     * @param himself his middle when the one who strikes sees himself from outside; else null
     * @param deep  how thick his body is on the way of the blow, in blocks
     * @param held  for how many seconds the two stand
     * @param level where to look for the ground; null = the blow throws him, and nothing goes into the ground
     * @param share of its full size and number, {@link FlashLook#share}
     */
    FlashThrough(Vec3 place, Vec3 way, double deep, double held, @Nullable Vec3 himself, @Nullable Level level, double share) {
        this.place = place;
        this.way = way;
        this.back = place.add(way.scale(deep));
        this.himself = himself;
        this.ringsAt = FlashPhases.ringsAt(held);
        this.lasts = FlashPhases.lasts(held);
        this.share = share;
        this.close = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(place) < CLOSE;
        this.size = share * (close ? SIZE_CLOSE : 1.0);
        this.calm = !BlackFlashView.showsHardPictures();
        this.floor = level == null ? null : ground(level);
    }

    @Nullable
    private Vec3 ground(Level level) {
        Vec3 under = back.add(way.multiply(1.0, 0.0, 1.0).scale(0.35));
        double height = BlocksOnTheFloor.floorAt(level, under, 0.0, FLOOR_WITHIN);
        if (Double.isNaN(height)) {
            return null;
        }
        for (int i = 0; i < FLOOR_WAYS; i++) {
            for (double blocks = 0.5; blocks <= FlashLook.GROUND.reach(); blocks += 0.5) {
                Vec3 there = under.add(over(i).scale(blocks));
                double high = BlocksOnTheFloor.floorAt(level, new Vec3(there.x, height, there.z), SAME_FLOOR, SAME_FLOOR);
                if (Double.isNaN(high) || Math.abs(high - height) > FloorSplit.OVER_THE_FLOOR) {
                    break;
                }
                free[i] = blocks;
            }
        }
        return new Vec3(under.x, height + FloorSplit.OVER_THE_FLOOR, under.z);
    }

    private static Vec3 over(int which) {
        double angle = 2.0 * Math.PI * which / FLOOR_WAYS;
        return new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seconds >= lasts) {
            return false;
        }
        if (seconds < FlashLook.STAR_LASTS && !calm) {
            // From behind him it would be hidden by his own back.
            star(brush, himself != null && brush.isBefore(himself, place, HIS_BODY) ? place.add(brush.besides(himself, place, BESIDE_HIM)) : place, seconds);
        }
        double strength = FlashLook.strength(seconds, ringsAt, lasts);
        if (floor != null) {
            intoTheGround(brush, seconds, strength);
        } else {
            through(brush, seconds, strength);
        }
        comesBack(brush, seconds, strength);
        return true;
    }

    /**
     * The random numbers of one bolt. Each jumps at a moment of its own, so they never all change in one frame. A new row of numbers is asked for
     * with each jump, and the frames between draw the same.
     */
    private RandomSource now(float seconds, int which) {
        double shapes = calm ? FlashLook.CALM_SHAPES_A_SECOND : FlashLook.SHAPES_A_SECOND;
        // Two to three pictures of sixty in a second; a bolt with an odd number waits a third longer.
        double pace = which % 2 == 0 ? shapes : shapes * 0.75;
        RandomSource random = RandomSource.create(luck + (long) (seconds * pace + which * 0.37) * 341873128712L + which * 132897987541L);
        random.nextFloat(); // The first number hardly changes from one seed to the next.
        return random;
    }

    /** Aside from the way of the blow, as it is seen: a camera behind the fighter would find a fan of the world hidden behind his back. */
    private Vec3 aside(Brush brush, double angle) {
        Vec3 out = brush.right().scale(Math.cos(angle)).add(brush.up().scale(Math.sin(angle) * (Math.sin(angle) < 0.0 ? 0.45 : 1.0)));
        return out.subtract(way.scale(out.dot(way)));
    }

    /** How much of its way a bolt goes, so that none ends in the face of whoever looks. */
    private Vec3 beforeTheEyes(Brush brush, Vec3 from, Vec3 to) {
        return from.lerp(to, FlashLook.mayGo(brush.distanceTo(from), brush.distanceTo(to), brush.distanceTo(place)));
    }

    private void through(Brush brush, float seconds, double strength) {
        FlashLook.Bolts bolts = FlashLook.THROUGH;
        double wider = 1.0 + FlashLook.WIDER_ALONG_THE_VIEW * Math.abs(brush.distanceTo(place.add(way)) - brush.distanceTo(place));
        int count = Lightning.fewer(FlashLook.count(bolts, strength * share));
        for (int i = 0; i < count; i++) {
            RandomSource random = now(seconds, 10 + i);
            // The first goes nearly straight on, the others round it.
            double fan = bolts.fan() * wider * (i == 0 ? 0.25 : 0.7 + 0.5 * random.nextDouble());
            double angle = 2.0 * Math.PI * (i + 0.7 * random.nextDouble()) / Math.max(1, count - 1) + 0.6;
            Vec3 aim = way.add(aside(brush, angle).scale(fan)).normalize();
            double reach = bolts.reach() * size * (0.75 + 0.35 * random.nextDouble()) * (0.55 + 0.45 * strength);
            bolt(brush, back, beforeTheEyes(brush, back, back.add(aim.scale(reach))), bolts.wide() * size * strength * (i == 0 ? THICK : 0.8 + 0.4 * random.nextDouble()), random, true, INTO_HIM);
        }
    }

    private void comesBack(Brush brush, float seconds, double strength) {
        FlashLook.Bolts bolts = FlashLook.BACK;
        int count = Lightning.fewer(FlashLook.count(bolts, strength * share));
        for (int i = 0; i < count; i++) {
            RandomSource random = now(seconds, 30 + i);
            // To the left, to the right and over him, never at the middle, where the one who struck stands or the eyes are.
            double angle = Math.PI * (0.08 + 0.84 * (i + 0.3 + 0.4 * random.nextDouble()) / Math.max(1, count));
            Vec3 aim = way.scale(close ? -0.15 : -1.0).add(aside(brush, angle).scale(close ? 1.0 : bolts.fan() * (0.8 + 0.5 * random.nextDouble()))).normalize();
            double reach = bolts.reach() * size * (0.7 + 0.4 * random.nextDouble()) * (0.55 + 0.45 * strength);
            bolt(brush, place, beforeTheEyes(brush, place, place.add(aim.scale(reach))), bolts.wide() * size * strength * (0.8 + 0.4 * random.nextDouble()), random, false, BACK_AGAIN);
        }
    }

    private void intoTheGround(Brush brush, float seconds, double strength) {
        FlashLook.Bolts bolts = FlashLook.GROUND;
        int count = Lightning.fewer(FlashLook.count(bolts, strength * share));
        for (int i = 0; i < Math.max(2, count / 2); i++) {
            RandomSource random = now(seconds, 50 + i);
            Vec3 end = floor.add(over(random.nextInt(FLOOR_WAYS)).scale(0.5 * random.nextDouble()));
            bolt(brush, back, end, bolts.wide() * size * strength * (i == 0 ? THICK : 1.0), random, i == 0, INTO_HIM);
        }
        for (int i = 0; i < count; i++) {
            RandomSource random = now(seconds, 70 + i);
            int which = (i * FLOOR_WAYS / count + random.nextInt(2)) % FLOOR_WAYS;
            double reach = Math.min(free[which], bolts.reach() * size * (0.6 + 0.5 * random.nextDouble()));
            if (reach > 0.4) {
                overTheFloor(brush, floor.add(over(which).scale(reach)), bolts.wide() * size * (0.35 + 0.65 * strength), random);
            }
        }
    }

    /** A bolt that lies flat on the floor. */
    private void overTheFloor(Brush brush, Vec3 end, double wide, RandomSource random) {
        List<Vec3> path = new ArrayList<>();
        for (Vec3 bend : Lightning.path(floor, end, JAGGED * 0.8, random)) {
            path.add(new Vec3(bend.x, floor.y, bend.z));
        }
        int[] tones = INTO_HIM;
        double[] shares = {1.0, 0.62, 0.42};
        for (int layer = 0; layer < tones.length; layer++) {
            Vec3 above = new Vec3(0.0, LAYER * (layer + 1), 0.0);
            for (int i = 0; i + 1 < path.size(); i++) {
                double from = wide * shares[layer] * thins(i, path.size());
                double to = wide * shares[layer] * thins(i + 1, path.size());
                brush.lineOnTheFloor(path.get(i).add(above), path.get(i + 1).add(above), from, to, EffectColors.BLACK_FLASH.at(tones[layer]));
            }
        }
    }

    /** Wide where it begins, a point where it ends. */
    private static double thins(int which, int all) {
        return Math.pow(1.0 - (double) which / (all - 1), 0.65);
    }

    /** @param branches whether it has two short ones in place of one @param tones from the edge to the heart */
    private void bolt(Brush brush, Vec3 from, Vec3 to, double wide, RandomSource random, boolean branches, int[] tones) {
        double reach = to.distanceTo(from);
        if (reach < 0.1) {
            return;
        }
        List<Vec3> path = Lightning.path(from, to, JAGGED * Math.sqrt(reach) * 0.7, random);
        jagged(brush, path, wide, random, tones);
        for (int i = 0; i < (branches ? 2 : 1); i++) {
            Vec3 fork = path.get(1 + random.nextInt(path.size() - 2));
            Vec3 aim = to.subtract(from).normalize().add(Lightning.anywhere(random).scale(0.9)).normalize();
            jagged(brush, Lightning.path(fork, fork.add(aim.scale(reach * BRANCH * (0.6 + 0.6 * random.nextDouble()))), JAGGED * 0.5, random), wide * 0.45, random, tones);
        }
    }

    /** A heart with two thin edges. Its thickness jumps from bend to bend. */
    private static void jagged(Brush brush, List<Vec3> path, double wide, RandomSource random, int[] tones) {
        double[] edge = new double[path.size()];
        double[] rim = new double[path.size()];
        double[] heart = new double[path.size()];
        for (int i = 0; i < path.size(); i++) {
            double seen = FlashLook.seenWide(wide, brush.distanceTo(path.get(i)));
            heart[i] = seen * 0.52 * thins(i, path.size()) * (0.6 + 0.8 * random.nextDouble());
            // The edges keep their width, so a thin part of the bolt still has all three tones.
            rim[i] = heart[i] == 0.0 ? 0.0 : heart[i] + seen * 0.15;
            edge[i] = heart[i] == 0.0 ? 0.0 : heart[i] + seen * 0.42;
        }
        brush.strip(path, edge, EffectColors.BLACK_FLASH.at(tones[0]), 0.0);
        brush.strip(path, rim, EffectColors.BLACK_FLASH.at(tones[1]), 0.01);
        brush.strip(path, heart, EffectColors.BLACK_FLASH.at(tones[2]), 0.02);
    }

    /** Three flat jagged shapes, one in the other. It has two pictures: black in white, then white in black. */
    private void star(Brush brush, Vec3 there, float seconds) {
        boolean second = seconds >= FlashLook.STAR_LASTS / 2.0;
        RandomSource random = RandomSource.create(luck + (second ? 1L : 0L));
        random.nextFloat();
        double[] far = new double[2 * FlashLook.STAR_POINTS];
        double[] angle = new double[far.length];
        for (int i = 0; i < far.length; i++) {
            far[i] = i % 2 == 0 ? 0.55 + 0.45 * random.nextDouble() : 0.24 + 0.10 * random.nextDouble();
            angle[i] = 2.0 * Math.PI * (i + 0.5 * (random.nextDouble() - 0.5)) / far.length;
        }
        double wide = Math.min(FlashLook.STAR_WIDE / 2.0 * size, FlashLook.LARGEST_STAR_SEEN * brush.distanceTo(there)) * (second ? 1.15 : 1.0);
        int[] tones = second ? new int[] {2, 0, 4} : new int[] {2, 4, 0};
        double[] shares = {1.0, 0.82, 0.5};
        for (int layer = 0; layer < tones.length; layer++) {
            Vec3 middle = brush.nearer(there, 0.25 * size + 0.01 * layer);
            for (int i = 0; i < far.length; i++) {
                int next = (i + 1) % far.length;
                brush.flat(List.of(middle, onTheStar(brush, middle, far[i] * wide * shares[layer], angle[i]),
                    onTheStar(brush, middle, far[next] * wide * shares[layer], angle[next])), EffectColors.BLACK_FLASH.at(tones[layer]));
            }
        }
    }

    private static Vec3 onTheStar(Brush brush, Vec3 middle, double far, double angle) {
        return middle.add(brush.right().scale(far * Math.cos(angle))).add(brush.up().scale(far * Math.sin(angle)));
    }
}
