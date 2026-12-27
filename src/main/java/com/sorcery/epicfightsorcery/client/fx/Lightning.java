package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The bolts of a Black Flash: a black heart in a thin glowing red edge, sharp at the end. No other effect of the mod has them, and
 * nothing else is black and red.
 * <p>
 * A bolt stands for two pictures of the fire's twenty in a second and is then another one. All of it comes from a number, so every
 * frame in between draws the same.
 */
final class Lightning {
    private Lightning() {}

    private static final int NEW_ONES_A_SECOND = 10;
    /** Blocks along a bolt from one bend to the next. */
    private static final double BEND = 0.21;
    /** Epic Fight's joints between which bolts run over a body, and how far along each part. */
    private static final String[] JOINTS = {"Head", "Chest", "Torso", "Arm_R", "Hand_R", "Arm_L", "Hand_L", "Thigh_R", "Leg_R", "Thigh_L", "Leg_L"};
    private static final double[] ALONG = {0.35, 0.25, 0.10, 0.15, 0.15, 0.15, 0.15, 0.20, 0.20, 0.20, 0.20};

    /** The random numbers of the bolts that stand now. */
    static RandomSource now(float seconds, int which) {
        RandomSource random = RandomSource.create((long) (seconds * NEW_ONES_A_SECOND) * 341873128712L + which * 132897987541L);
        random.nextFloat(); // The first number hardly changes from one seed to the next.
        return random;
    }

    /**
     * Many bolts out of one place.
     *
     * @param way   where most of them go, one block long
     * @param lean  how many: 0 = to all sides, 1 = all that way
     * @param reach blocks
     */
    static void burst(Brush brush, Vec3 from, Vec3 way, double lean, int count, double reach, double width, RandomSource random) {
        for (int i = 0; i < count; i++) {
            Vec3 aim = anywhere(random).scale(1.0 - lean).add(way.scale(lean * (0.4 + 1.2 * random.nextDouble()))).normalize();
            List<Vec3> bolt = path(from, from.add(aim.scale(reach * (0.55 + 0.55 * random.nextDouble()))), 0.20 * Math.sqrt(reach), random);
            draw(brush, bolt, width * (0.8 + 0.5 * random.nextDouble()), random.nextBoolean());
            Vec3 fork = bolt.get(1 + random.nextInt(bolt.size() - 2));
            draw(brush, path(fork, fork.add(aim.add(anywhere(random).scale(0.8)).normalize().scale(reach * 0.38)), 0.12, random), width * 0.55, false);
        }
    }

    /**
     * The bolts of the blow itself, the brightest thing in the picture. They break out to all sides of the view and not of the world: the
     * camera is mostly behind the fighter, and whatever goes the way of his blow is hidden by his back.
     */
    static void overTheView(Brush brush, Vec3 from, Vec3 way, int count, double reach, double width, RandomSource random) {
        double turned = random.nextDouble() * Math.PI;
        for (int i = 0; i < count; i++) {
            double angle = turned + 2.0 * Math.PI * (i + 0.5 * random.nextDouble()) / count;
            // The lower half goes into the floor soon, so it is flatter.
            double upwards = Math.sin(angle);
            Vec3 aim = brush.right().scale(Math.cos(angle)).add(brush.up().scale(upwards < 0.0 ? upwards * 0.45 : upwards)).add(way.scale(0.3)).normalize();
            List<Vec3> bolt = path(from, from.add(aim.scale(reach * (0.7 + 0.45 * random.nextDouble()))), 0.24 * Math.sqrt(reach), random);
            blazing(brush, bolt, width * (0.8 + 0.5 * random.nextDouble()));
            Vec3 fork = bolt.get(1 + random.nextInt(bolt.size() - 2));
            blazing(brush, path(fork, fork.add(aim.add(anywhere(random).scale(0.7)).normalize().scale(reach * 0.4)), 0.12, random), width * 0.5);
        }
    }

    /** Bolts that run over a body from one part to another. @param places of {@link #placesOn} */
    static void overTheBody(Brush brush, List<Vec3> places, int count, double width, RandomSource random) {
        for (int i = 0; i < count; i++) {
            int from = random.nextInt(places.size());
            int to = (from + 1 + random.nextInt(2)) % places.size();
            draw(brush, path(outside(brush, places.get(from), random), outside(brush, places.get(to), random), 0.12, random), width, random.nextBoolean());
        }
    }

    /** Before the skin and not in the body. */
    private static Vec3 outside(Brush brush, Vec3 place, RandomSource random) {
        return brush.nearer(place.add(anywhere(random).scale(0.10)), 0.14);
    }

    /** Places all over a body, where it is seen: at its joints when Epic Fight animates a human-like one, else on its box. */
    static List<Vec3> placesOn(LivingEntity body, float partialTick) {
        List<Vec3> places = new ArrayList<>();
        Vec3 feet = HitStopClient.shownAt(body, partialTick);
        Vec3 shift = feet.subtract(body.getPosition(partialTick));
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(body, LivingEntityPatch.class);
        if (patch != null && patch.getArmature().hasJoint("Chest") && patch.getArmature().hasJoint("Hand_R")) {
            Pose pose = patch.getAnimator().getPose(partialTick);
            for (int i = 0; i < JOINTS.length; i++) {
                if (patch.getArmature().hasJoint(JOINTS[i])) {
                    places.add(LimbPlace.inTheWorld(patch, pose, JOINTS[i], new Vec3(0.0, ALONG[i], 0.0), partialTick).add(shift));
                }
            }
            return places;
        }
        double half = body.getBbWidth() * 0.4;
        for (int i = 0; i < 8; i++) {
            places.add(feet.add((i & 1) == 0 ? -half : half, body.getBbHeight() * ((i & 4) == 0 ? 0.3 : 0.8), (i & 2) == 0 ? -half : half));
        }
        return places;
    }

    static Vec3 anywhere(RandomSource random) {
        return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
    }

    /** From one place to another with bends. @param jagged how far a bend goes aside, in blocks */
    static List<Vec3> path(Vec3 from, Vec3 to, double jagged, RandomSource random) {
        Vec3 way = to.subtract(from);
        int pieces = Math.max(4, (int) (way.length() / BEND));
        List<Vec3> path = new ArrayList<>(pieces + 1);
        path.add(from);
        for (int i = 1; i < pieces; i++) {
            double along = (i + 0.5 * (random.nextDouble() - 0.5)) / pieces;
            path.add(from.add(way.scale(along)).add(anywhere(random).scale(jagged * (0.35 + Math.sin(Math.PI * i / pieces)))));
        }
        path.add(to);
        return path;
    }

    /** @param hot it glows brighter */
    static void draw(Brush brush, List<Vec3> path, double width, boolean hot) {
        double[] core = new double[path.size()];
        double[] edge = new double[path.size()];
        for (int i = 0; i < core.length; i++) {
            core[i] = i == core.length - 1 ? 0.0 : width * Math.pow(1.0 - (double) i / (core.length - 1), 0.8) * (i % 2 == 0 ? 1.2 : 0.85);
            edge[i] = core[i] == 0.0 ? 0.0 : core[i] + width * (hot ? 0.8 : 0.45);
        }
        brush.strip(path, edge, EffectColors.BLACK_FLASH.at(hot ? 3 : 2), 0.0);
        brush.strip(path, core, EffectColors.BLACK_FLASH.at(0), 0.02);
    }

    /** A bolt with a white-hot edge between its black heart and its red rim. */
    static void blazing(Brush brush, List<Vec3> path, double width) {
        layer(brush, path, width * 2.5, EffectColors.BLACK_FLASH.at(2), 0.0);
        layer(brush, path, width * 1.7, EffectColors.BLACK_FLASH.at(3), 0.01);
        layer(brush, path, width * 1.2, EffectColors.BLACK_FLASH.at(4), 0.02);
        layer(brush, path, width * 0.6, EffectColors.BLACK_FLASH.at(0), 0.03);
    }

    /** One strip of it, sharp at the end. */
    private static void layer(Brush brush, List<Vec3> path, double width, int color, double nearer) {
        double[] wide = new double[path.size()];
        for (int i = 0; i < wide.length - 1; i++) {
            wide[i] = width * Math.pow(1.0 - (double) i / (wide.length - 1), 0.7) * (i % 2 == 0 ? 1.15 : 0.9);
        }
        brush.strip(path, wide, color, nearer);
    }

    /** A black clot with a red glow behind it. */
    static void clot(Brush brush, Vec3 place, double size, Quaternionf turned) {
        brush.block(brush.nearer(place, -size * 0.7), size * 1.4, size * 1.4, turned, brightness -> EffectColors.BLACK_FLASH.at(2), LightTexture.FULL_BRIGHT);
        brush.block(place, size, size, turned, brightness -> EffectColors.BLACK_FLASH.at(brightness > 2 ? 1 : 0), LightTexture.FULL_BRIGHT);
    }

    /** With few particles there are half as many bolts. */
    static int fewer(int count) {
        return Minecraft.getInstance().options.particles().get() == ParticleStatus.ALL ? count : Math.max(1, count / 2);
    }
}
