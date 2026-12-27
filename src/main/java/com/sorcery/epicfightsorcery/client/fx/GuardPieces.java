package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What the pictures of a guard without cursed energy are made of. Grey says: his body has taken it. Gold says: it worked, and it has a
 * direction, for a parry leads a blow somewhere. Neither goes up, where the enemy's face is.
 */
final class GuardPieces {
    private GuardPieces() {}

    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    /** So long a thing is as bright as at the touch, in seconds. */
    private static final double TOUCH = 0.022;

    static Vec3 toTheRight(Vec3 ahead) {
        return ahead.cross(UP);
    }

    // =====================================================================
    // Grey
    // =====================================================================

    /** Flat plates that burst out of the guard to both sides and downwards: a blow breaks on his arms. From behind him they come out past his body. */
    static final class Plates {

        private static final double FALLS = 6.6;

        private record Plate(double angle, double far, double size, double lives, float turnsA, float turnsB) {}

        private final List<Plate> plates = new ArrayList<>();
        private final double reach;
        private final double size;
        private final double lasts;

        /** @param eachSide how many fly to each side @param reach blocks @param low the way they mostly go, in radians from his side upwards */
        Plates(int eachSide, double reach, double size, double lasts, double low, RandomSource random) {
            this.reach = reach;
            this.size = size;
            this.lasts = lasts;
            for (int side = 0; side < 2; side++) {
                for (int i = 0; i < eachSide; i++) {
                    double angle = low + 1.9 * ((i + 0.5) / eachSide - 0.5) + 0.2 * (random.nextDouble() - 0.5);
                    boolean large = i % 2 == 0;
                    plates.add(new Plate(side == 0 ? angle : Math.PI - angle, (large ? 0.82 : 0.50) + 0.32 * random.nextDouble(), (large ? 0.80 : 0.40) + 0.28 * random.nextDouble(),
                        0.8 + 0.3 * random.nextDouble(), 18.0F * random.nextFloat() - 9.0F, 16.0F * random.nextFloat() - 8.0F));
                }
            }
        }

        void draw(Brush brush, Vec3 guard, Vec3 ahead, double seconds) {
            Vec3 right = toTheRight(ahead);
            for (Plate plate : plates) {
                double age = seconds / (lasts * plate.lives());
                if (age >= 1.0) {
                    continue;
                }
                double out = Math.min(1.0, 1.0 - 0.95 * Math.exp(-34.0 * seconds));
                double far = 0.16 + (reach * plate.far() - 0.16) * out;
                Vec3 place = guard.add(right.scale(Math.cos(plate.angle()) * far)).add(0.0, Math.sin(plate.angle()) * far - FALLS * seconds * seconds, 0.0)
                    .subtract(ahead.scale(0.2 * out * plate.far()));
                double large = size * plate.size() * (1.0 - smooth((age - 0.55) / 0.45)) * (0.6 + 0.4 * Math.min(1.0, seconds / 0.04));
                float turned = (float) Math.max(0.0, seconds - 0.05);
                boolean touch = seconds < TOUCH;
                brush.bar(place.subtract(right.scale(large * 0.6)), place.add(right.scale(large * 0.6)).add(0.0, large * 0.8 * Math.sin(plate.turnsA() * turned), 0.0),
                    large * 0.42, large * 0.30, EffectColors.ASH, touch ? 2 : age < 0.45 ? 1 : 0);
                brush.block(place, large * 0.62, new Quaternionf().rotationXYZ(plate.turnsA() * turned, plate.turnsB() * turned, (float) plate.angle()), EffectColors.ASH);
            }
        }
    }

    /** The touch: two flat squares of light between the blow and the arms. @param size blocks @param age 0 to 1 */
    static void touch(Brush brush, Vec3 place, Vec3 ahead, double size, double age) {
        if (age < 0.0 || age >= 1.0) {
            return;
        }
        double large = size * (0.75 + 0.5 * age) * (1.0 - 0.5 * age * age);
        float thin = (float) (0.05 * (1.0 - age) + 0.01);
        float yaw = (float) Mth.atan2(ahead.x, ahead.z);
        brush.plate(place, new Vector3f((float) large, (float) large, thin), new Quaternionf().rotationY(yaw).rotateZ((float) (Math.PI / 4.0 + 0.3 * age)), EffectColors.ASH);
        brush.plate(place, new Vector3f((float) (large * 0.8), (float) (large * 0.8), thin * 1.3F), new Quaternionf().rotationY(yaw).rotateZ((float) (0.3 * age)), EffectColors.WHITE);
    }

    // =====================================================================
    // Gold
    // =====================================================================

    /** Which ways the points of a star look, in radians to the right and upwards. */
    static final double[] STAR = {1.15, -0.35, -1.6};
    /** Of a shot that goes past him. */
    static final double[] STAR_BESIDE = {Math.PI, 2.2, -2.2};
    private static final double STAR_LASTS = 0.12;

    /** A small star with square ends: here the arm met it. */
    static void star(Brush brush, Vec3 place, double size, double[] points, double seconds) {
        double age = seconds / STAR_LASTS;
        if (age < 0.0 || age >= 1.0) {
            return;
        }
        double long_ = size * (0.8 + 0.4 * Math.min(1.0, age * 3.0)) * (1.0 - 0.7 * smooth((age - 0.5) / 0.5));
        double wide = 0.11 * (1.0 - 0.6 * age);
        Vec3 middle = brush.nearer(place, 0.25);
        for (double angle : points) {
            Vec3 way = brush.right().scale(Math.cos(angle)).add(brush.up().scale(Math.sin(angle)));
            brush.bar(middle.add(way.scale(0.10)), middle.add(way.scale(long_)), wide, wide * 0.62, EffectColors.GOLD, age < 0.45 ? 2 : 1);
        }
        brush.block(middle, 0.17 * (1.0 - 0.6 * age), new Quaternionf().rotationZ((float) (Math.PI / 4.0)), EffectColors.GOLD);
    }

    /** A gold blade the way the arm throws the blow, and sparks that fly the same way. */
    static final class Lead {

        private static final double DRAG = 3.5;
        private static final double FALLS = 9.0;
        private static final int PIECES = 4;

        private final Vec3 way;
        private final double reach;
        private final double wide;
        private final double lasts;
        private final List<FlyingPiece> sparks = new ArrayList<>();
        private final double[] sizes;

        /**
         * @param way    one block long
         * @param reach  of the blade; 0 = only sparks
         * @param speed  of the sparks, blocks a second
         * @param spread how far they fly apart
         */
        Lead(Vec3 way, double reach, double wide, double lasts, int most, double speed, double spread, RandomSource random) {
            this.way = way;
            this.reach = reach;
            this.wide = wide;
            this.lasts = lasts;
            Vec3 aside = way.cross(Math.abs(way.y) < 0.9 ? UP : new Vec3(1.0, 0.0, 0.0)).normalize();
            Vec3 above = aside.cross(way);
            int count = FlyingPiece.asMany(most);
            this.sizes = new double[count];
            for (int i = 0; i < count; i++) {
                double angle = i * 2.399;
                double apart = spread * (0.15 + 0.85 * random.nextDouble());
                Vec3 flies = way.add(aside.scale(Math.cos(angle) * apart)).add(above.scale(Math.sin(angle) * apart)).normalize();
                sparks.add(new FlyingPiece(flies.scale(speed * (0.5 + 0.65 * random.nextDouble())), 0.24F + 0.18F * random.nextFloat(), 0.0F));
                sizes[i] = 0.045 + 0.03 * random.nextDouble();
            }
        }

        void draw(Brush brush, Vec3 from, double seconds) {
            if (seconds < 0.0) {
                return;
            }
            double age = seconds / lasts;
            if (age < 1.0 && reach > 0.0) {
                double head = reach * (1.0 - Math.pow(1.0 - Math.min(1.0, 0.5 + seconds / 0.07), 2.0));
                double tail = reach * Math.pow(Math.max(0.0, (age - 0.2) / 0.8), 1.4);
                double thick = wide * Math.pow(1.0 - age, 0.6);
                for (int i = 0; i < PIECES && head - tail > 0.02; i++) {
                    double large = thick * (1.0 - 0.62 * i / (PIECES - 1));
                    brush.bar(from.add(way.scale(tail + (head - tail) * (i / (double) PIECES - 0.02))), from.add(way.scale(tail + (head - tail) * (i + 1) / PIECES)), large, large, EffectColors.GOLD,
                        (age < 0.45 ? 1 : age < 0.75 ? 0 : -1) + (i > 0 ? 1 : 0));
                }
            }
            for (int i = 0; i < sparks.size(); i++) {
                FlyingPiece spark = sparks.get(i);
                double left = 1.0 - seconds / spark.seconds();
                if (left > 0.0) {
                    double thick = sizes[i] * Math.pow(left, 0.6);
                    brush.bar(spark.at(from, Math.max(0.0, seconds - 0.022), DRAG, FALLS), spark.at(from, seconds + 0.012, DRAG, FALLS), thick, thick, EffectColors.GOLD, left > 0.65 ? 1 : left > 0.3 ? 0 : -1);
                }
            }
        }
    }

    static double smooth(double share) {
        double within = Math.clamp(share, 0.0, 1.0);
        return within * within * (3.0 - 2.0 * within);
    }
}
