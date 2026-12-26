package com.sorcery.epicfightsorcery.fist;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.QuaternionUtils;
import yesman.epicfight.api.utils.math.Vec3f;

/**
 * Puts the movement of the pause ({@link PauseMotion}) on a struck pose. Hips, chest, head and arms go a part of the
 * way to the stance or away from it, the hips sink, and both legs are bent anew so that the feet stay where they
 * are. Only the foot that has the longer way to the stance takes a small step.
 * <p>
 * After a kick that is held in the air ({@link Leg#heldOut}) no foot steps: he stands on one leg. The leg that struck goes
 * with the hips as drawn, and everything else moves much less, or the kick would be over before the pause is.
 * <p>
 * The lengths of the limbs never change, and knees keep pointing where they were drawn. At the first moment of the
 * pause nothing is changed at all, so the blow runs into it without a jump.
 */
public final class BodySettles {
    private BodySettles() {}

    private static final String[] SIDES = {"_R", "_L"};
    /** Blocks between the shoulder and the knuckles of a straight arm are 0.57. */
    private static final float FIST = 0.27F;
    /** Blocks a foot is raised in its small step, for a way of at least {@link #A_STEP}. */
    private static final float RAISED = 0.05F;
    private static final float A_STEP = 0.15F;
    /** Two arms that are out equally far have both struck. */
    private static final float BOTH_ARMS = 0.12F;
    /** The arm that struck keeps so much of its direction while the shoulders turn: else the fist would swing aside. */
    private static final float STAYS_OUT = 0.5F;
    /** A leg is not stretched further than this part of its length, and only at first as far as drawn: a straight knee snaps. */
    private static final float NEARLY_STRAIGHT = 0.98F;
    /** Blocks before that length from which the hips begin to give way. All at once, the knee would twitch. */
    private static final float GIVES_WAY = 0.02F;
    /** Of the way to the stance, of sinking and of leaning, so much is left while he stands on one leg behind a kick. */
    private static final float ON_ONE_LEG = 0.2F;
    /** A leg in the air counts as held out from the first of these parts of its length on, and wholly from the second. */
    private static final float BENT = 0.85F;
    private static final float STRETCHED = 0.95F;
    /** Blocks from the height of a foot held up on purpose to that of a kick. */
    private static final float UP_TO_A_KICK = 0.15F;
    /** Rounds in which the knee is bent until the sole is as high as it should be. */
    private static final int ROUNDS = 5;
    /** The helper joint of the knee moves down the thigh as the leg bends, so that the block of the knee closes. */
    private static final float KNEE_MOVES = 0.125F;
    private static final float KNEE_MOVES_AT_MOST = 0.105F;

    /** Which arms are out in this pose: {right, left}. */
    public static boolean[] struckArms(Pose struck, Armature body) {
        if (!isWhole(struck)) {
            return new boolean[] {true, true};
        }
        float right = reach(struck, body, "_R");
        float left = reach(struck, body, "_L");
        return new boolean[] {right > left - BOTH_ARMS, left > right - BOTH_ARMS};
    }

    /** How far the fist is out: ahead, where he looks, counts whole, up counts half. */
    private static float reach(Pose pose, Armature body, String side) {
        Vector3f fist = FeetOnTheFloor.bound(pose, body, "Hand" + side).transformPosition(new Vector3f(0.0F, FIST, 0.0F))
            .sub(at(FeetOnTheFloor.bound(pose, body, "Chest")));
        Vector3f ahead = axis(FeetOnTheFloor.bound(pose, body, "Head"), 2).negate();
        ahead.y = 0.0F;
        return fist.dot(ahead.normalize()) + 0.5F * fist.y;
    }

    /** Can this pose be moved? A dedicated server loads only the joints on the way to the limb that strikes. */
    public static boolean isWhole(Pose pose) {
        return pose.hasTransform("Root") && pose.hasTransform("Chest") && pose.hasTransform("Head")
            && pose.hasTransform("Leg_R") && pose.hasTransform("Leg_L") && pose.hasTransform("Hand_R") && pose.hasTransform("Hand_L");
    }

    /**
     * @param pose   the pose of this moment; it is changed
     * @param stance the stance he goes back to
     * @param struck which arms struck, from {@link #struckArms}
     * @param stood  real seconds he has been standing in the pose
     * @param letsGo 1 in the pause, down to 0 when the clip goes on
     */
    public static void settle(Pose pose, Pose stance, Armature body, boolean[] struck, PauseMotion motion, float stood, float letsGo) {
        Leg[] legs = {new Leg(pose, stance, body, "_R"), new Leg(pose, stance, body, "_L")};
        Quaternionf looks = rotation(turned(FeetOnTheFloor.bound(pose, body, "Head")));
        Quaternionf[] points = new Quaternionf[SIDES.length];
        for (int side = 0; side < SIDES.length; side++) {
            points[side] = rotation(turned(FeetOnTheFloor.bound(pose, body, "Arm" + SIDES[side])));
        }
        float inTheAir = Math.max(legs[0].heldOut, legs[1].heldOut);
        float moves = 1.0F - (1.0F - ON_ONE_LEG) * inTheAir;
        float hips = motion.hips(stood, letsGo) * moves;
        float chest = motion.chest(stood, letsGo) * moves;
        mix(pose, stance, "Root", hips);
        mix(pose, stance, "Torso", 0.5F * (hips + chest));
        mix(pose, stance, "Chest", chest);
        for (int side = 0; side < SIDES.length; side++) {
            float part = (struck[side] ? motion.struckArm(stood) : motion.freeArm(stood)) * moves;
            for (String joint : new String[] {"Arm", "Hand", "Elbow"}) {
                mix(pose, stance, joint + SIDES[side], part);
            }
        }
        leanOn(pose, motion.lean(stood) * letsGo * moves);
        // The eyes stay on the enemy whatever the shoulders do, and so does the arm that struck, mostly.
        Quaternionf ahead = rotation(turned(FeetOnTheFloor.bound(stance, body, "Head")));
        turnTo(pose, body, "Head", looks.slerp(ahead, Math.max(0.0F, chest)).get(new Matrix3f()));
        for (int side = 0; side < SIDES.length; side++) {
            if (struck[side]) {
                Quaternionf carried = rotation(turned(FeetOnTheFloor.bound(pose, body, "Arm" + SIDES[side])));
                turnTo(pose, body, "Arm" + SIDES[side], carried.slerp(points[side], STAYS_OUT * letsGo).get(new Matrix3f()));
            }
        }
        lower(pose, body, motion.sink(stood) * letsGo * moves);
        Leg steps = legs[0].way.length() > legs[1].way.length() ? legs[0] : legs[1];
        for (Leg leg : legs) {
            leg.goTo(motion.step(stood) * (1.0F - inTheAir), leg == steps ? motion.foot(stood) * letsGo * (1.0F - inTheAir) : 0.0F);
        }
        // A leg that would have to grow: he sinks as much deeper.
        float soft = motion.softKnees(stood) * letsGo * moves;
        float missing = Math.max(legs[0].missing(pose, body, soft), legs[1].missing(pose, body, soft));
        if (missing > 0.0F) {
            lower(pose, body, missing);
        }
        for (Leg leg : legs) {
            leg.bend(pose, body);
        }
    }

    /**
     * Leans the chest on, the way Epic Fight itself bends it when the player looks up or down, and on top of that.
     *
     * @param degrees above 0 forward, below 0 back. Epic Fight's own pitch of a blow counts the other way: above 0 is up
     */
    public static void leanOn(Pose pose, float degrees) {
        pose.orElseEmpty("Chest").frontResult(JointTransform.rotation(QuaternionUtils.XP.rotationDegrees(degrees)),
            OpenMatrix4f::mulAsOriginInverse);
    }

    /** Moves a joint a part of the way to where it is in the other pose; below 0: away from it. */
    private static void mix(Pose pose, Pose other, String joint, float part) {
        if (part == 0.0F || !pose.hasTransform(joint) || !other.hasTransform(joint)) {
            return;
        }
        JointTransform here = pose.get(joint);
        JointTransform there = other.get(joint);
        Quaternionf from = here.rotation();
        Quaternionf to = there.rotation();
        float sign = from.dot(to) < 0.0F ? -1.0F : 1.0F;
        from.set((1.0F - part) * from.x + sign * part * to.x, (1.0F - part) * from.y + sign * part * to.y,
            (1.0F - part) * from.z + sign * part * to.z, (1.0F - part) * from.w + sign * part * to.w).normalize();
        if (!joint.equals("Root")) {
            Vec3f place = here.translation();
            place.x += (there.translation().x - place.x) * part;
            place.y += (there.translation().y - place.y) * part;
            place.z += (there.translation().z - place.z) * part;
        }
    }

    private static void lower(Pose pose, Armature body, float blocks) {
        move(pose.get("Root").translation(), body.searchJointByName("Root"), -blocks);
    }

    /** Moves a joint along the y axis of its parent. A pose counts in the joint's own axes. */
    private static void move(Vec3f place, Joint joint, float y) {
        OpenMatrix4f toJoint = OpenMatrix4f.invert(new OpenMatrix4f(joint.getLocalTransform()).removeTranslation(), null);
        Vec3f way = OpenMatrix4f.transform3v(toJoint, new Vec3f(0.0F, y, 0.0F), null);
        place.x += way.x;
        place.y += way.y;
        place.z += way.z;
    }

    /** One leg: where its foot stood before the body moved, and where it goes. */
    private static final class Leg {
        private final String side;
        private final Vector3f sole;
        private final Vector3f pole;
        private final Vector3f stancePole;
        /** From the foot to its place in the stance, on the floor. */
        private final Vector3f way;
        /** Blocks its lowest corner is above the floor as drawn, and how much higher it is raised now. */
        private final float height;
        private float raised;
        private final float upper;
        /** From the hip to the sole as drawn. */
        private final float drawnLength;
        /**
         * 1 = this leg is a kick that is still out: high in the air and stretched. 0 = anything else. In between it comes
         * back, and so the body goes over into its usual movement without a jump.
         */
        private final float heldOut;
        /** How the shin was turned against a plain hinge: kept, or the foot would twist. */
        private final Quaternionf twist;

        Leg(Pose pose, Pose stance, Armature body, String side) {
            this.side = side;
            Matrix4f thigh = FeetOnTheFloor.bound(pose, body, "Thigh" + side);
            Matrix4f shin = FeetOnTheFloor.bound(pose, body, "Leg" + side);
            this.sole = FeetOnTheFloor.sole(shin);
            this.height = FeetOnTheFloor.lowestCorner(shin).y;
            this.pole = axis(thigh, 2);
            this.upper = at(thigh).distance(at(shin));
            this.drawnLength = Math.min(at(thigh).distance(this.sole), (this.upper + FeetOnTheFloor.SOLE_BELOW_KNEE) * 0.9995F);
            float stretched = this.drawnLength / (this.upper + FeetOnTheFloor.SOLE_BELOW_KNEE);
            this.heldOut = Math.clamp((this.height - FeetOnTheFloor.ON_PURPOSE) / UP_TO_A_KICK, 0.0F, 1.0F)
                * Math.clamp((stretched - BENT) / (STRETCHED - BENT), 0.0F, 1.0F);
            Matrix4f thighThere = FeetOnTheFloor.bound(stance, body, "Thigh" + side);
            this.stancePole = axis(thighThere, 2);
            this.way = FeetOnTheFloor.sole(FeetOnTheFloor.bound(stance, body, "Leg" + side))
                .sub(at(FeetOnTheFloor.bound(stance, body, "Root"))).sub(this.sole).add(at(FeetOnTheFloor.bound(pose, body, "Root")));
            this.way.y = 0.0F;
            Matrix3f drawn = turned(thigh);
            this.twist = rotation(hinge(drawn, bendOf(drawn, turned(shin)))).conjugate().mul(rotation(turned(shin)));
        }

        void goTo(float part, float up) {
            this.sole.fma(part, this.way);
            this.raised = up * RAISED * Math.min(1.0F, this.way.length() / A_STEP);
            this.sole.y += this.raised;
            this.pole.lerp(this.stancePole, part).normalize();
        }

        private Vector3f fromHip(Pose pose, Armature body) {
            return new Vector3f(this.sole).sub(at(FeetOnTheFloor.bound(pose, body, "Thigh" + this.side)));
        }

        /**
         * Blocks the hips have to come down so that the leg reaches the foot.
         *
         * @param soft 0 = the leg may be as straight as it is drawn, 1 = it stays a little bent. A straight leg that
         *             has given way must not snap straight again when he comes up
         */
        float missing(Pose pose, Armature body, float soft) {
            Vector3f way = fromHip(pose, body);
            float straight = (this.upper + FeetOnTheFloor.SOLE_BELOW_KNEE) * 0.9995F;
            float length = way.length();
            float reaches = Math.min(straight, length - tooLong(length) + (1.0F - soft) * tooLong(this.drawnLength));
            float level = way.x * way.x + way.z * way.z;
            // A kick goes down with the hips, so it never pulls them.
            return reaches >= length || level >= reaches * reaches ? 0.0F
                : (1.0F - this.heldOut) * (-way.y - (float) Math.sqrt(reaches * reaches - level));
        }

        /** Blocks a leg of this length is over the longest one, beginning softly. */
        private float tooLong(float length) {
            float over = length - (this.upper + FeetOnTheFloor.SOLE_BELOW_KNEE) * NEARLY_STRAIGHT;
            if (over <= -GIVES_WAY) {
                return 0.0F;
            }
            return over >= GIVES_WAY ? over : (over + GIVES_WAY) * (over + GIVES_WAY) / (4.0F * GIVES_WAY);
        }

        void bend(Pose pose, Armature body) {
            float lower = FeetOnTheFloor.SOLE_BELOW_KNEE;
            float floor = this.height;
            if (this.heldOut > 0.0F) {
                // Where the hips have carried the leg by now, instead of where the foot was.
                Matrix4f carried = FeetOnTheFloor.bound(pose, body, "Leg" + this.side);
                this.sole.lerp(FeetOnTheFloor.sole(carried), this.heldOut);
                this.pole.lerp(axis(FeetOnTheFloor.bound(pose, body, "Thigh" + this.side), 2), this.heldOut).normalize();
                floor += (FeetOnTheFloor.lowestCorner(carried).y - floor) * this.heldOut;
            }
            Vector3f way = fromHip(pose, body);
            Vector3f hip = at(FeetOnTheFloor.bound(pose, body, "Thigh" + this.side));
            float wanted = floor + this.raised;
            Matrix3f thigh = new Matrix3f();
            Matrix3f shin = new Matrix3f();
            float bend = 0.0F;
            for (int round = 0; round < ROUNDS; round++) {
                float length = Math.min(Math.max(way.length(), Math.abs(this.upper - lower) + 0.02F), (this.upper + lower) * 0.9995F);
                Vector3f along = new Vector3f(way).normalize();
                float cos = (this.upper * this.upper + length * length - lower * lower) / (2.0F * this.upper * length);
                float sin = (float) Math.sqrt(Math.max(0.0F, 1.0F - cos * cos));
                Vector3f knee = new Vector3f(this.pole).fma(-this.pole.dot(along), along).normalize();
                Vector3f down = new Vector3f(along).mul(cos).fma(sin, knee).normalize();
                Vector3f front = new Vector3f(knee).fma(-knee.dot(down), down).normalize();
                thigh = new Matrix3f(new Vector3f(down).cross(front), down, front);
                float inside = (this.upper * this.upper + lower * lower - length * length) / (2.0F * this.upper * lower);
                bend = (float) (Math.PI - Math.acos(Math.min(1.0F, Math.max(-1.0F, inside))));
                shin = hinge(thigh, bend).mul(new Matrix3f().rotation(this.twist));
                Vector3f kneeAt = new Vector3f(down).mul(this.upper).add(hip);
                way.y += wanted - FeetOnTheFloor.lowestCorner(new Matrix4f().set(shin).setTranslation(kneeAt)).y;
            }
            float before = bendOf(turned(FeetOnTheFloor.bound(pose, body, "Thigh" + this.side)), turned(FeetOnTheFloor.bound(pose, body, "Leg" + this.side)));
            turnTo(pose, body, "Thigh" + this.side, thigh);
            turnTo(pose, body, "Leg" + this.side, shin);
            String helper = "Knee" + this.side;
            if (pose.hasTransform(helper)) {
                move(pose.get(helper).translation(), body.searchJointByName(helper), kneeMoves(bend) - kneeMoves(before));
            }
        }
    }

    private static float kneeMoves(float bend) {
        return Math.min(KNEE_MOVES_AT_MOST, KNEE_MOVES * (float) Math.tan(Math.min(bend, 2.6F) / 2.0F));
    }

    private static Vector3f at(Matrix4f joint) {
        return joint.getTranslation(new Vector3f());
    }

    private static Vector3f axis(Matrix4f joint, int column) {
        return joint.getColumn(column, new Vector3f()).normalize();
    }

    private static Matrix3f turned(Matrix4f joint) {
        return new Matrix3f(axis(joint, 0), axis(joint, 1), axis(joint, 2));
    }

    private static Quaternionf rotation(Matrix3f axes) {
        return axes.getNormalizedRotation(new Quaternionf());
    }

    private static float bendOf(Matrix3f thigh, Matrix3f shin) {
        return thigh.getColumn(1, new Vector3f()).angle(shin.getColumn(1, new Vector3f()));
    }

    /** The shin of a leg bent by this angle: turned backwards around the thigh's own x axis. */
    private static Matrix3f hinge(Matrix3f thigh, float bend) {
        return new Matrix3f(thigh).rotateX(-bend);
    }

    /** Turns a joint so that it stands like this in the body's space. */
    private static void turnTo(Pose pose, Armature body, String joint, Matrix3f axes) {
        Quaternionf turn = rotation(axes).mul(rotation(turned(FeetOnTheFloor.bound(pose, body, joint))).conjugate());
        Vector3f axis = new Vector3f(turn.x, turn.y, turn.z);
        float sine = axis.length();
        if (sine > 1.0E-6F) {
            FeetOnTheFloor.turn(pose, body, joint, axis.div(sine), 2.0F * (float) Math.atan2(sine, turn.w));
        }
    }
}
