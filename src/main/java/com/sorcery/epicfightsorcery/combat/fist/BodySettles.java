package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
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
 * way to the stance or away from it, the hips sink, he works to keep his balance ({@link PauseBalance}), and both legs are
 * bent anew so that the feet stay where they are. Only the foot that has the longer way to the stance takes a small step.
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
    /** Blocks between a foot and its place in the stance from which on it steps after a landing. */
    private static final float STANDS_WIDE = 0.60F;
    /** Blocks from the shoulder to a fist right in front of it: such an arm would spin around itself. */
    private static final float SHORT_ARM = 0.12F;
    /** His eyes are on the enemy. The head swings with a blow by up to 62 degrees; from here on the blow itself went another way. */
    private static final float LOOKS_ASIDE = (float) Math.toRadians(75.0);
    /** How upright the chest stands: 1 upright, 0 level. Down to the first of these he leans on as far as ever, from the second on only by {@link #STILL_LEANS}. */
    private static final float BENDS_FREELY = 0.79F;
    private static final float BENT_DEEP = 0.45F;
    private static final float STILL_LEANS = 0.2F;
    /** Two arms that are out equally far have both struck. */
    private static final float BOTH_ARMS = 0.12F;
    /** The arm that struck keeps so much of its direction while the shoulders turn: else the fist would swing aside. */
    private static final float STAYS_OUT = 0.5F;
    /** A leg is not stretched further than this part of its length, and only at first as far as drawn: a straight knee snaps. */
    private static final float NEARLY_STRAIGHT = 0.98F;
    /** Blocks before that length from which the hips begin to give way. All at once, the knee would twitch. */
    private static final float GIVES_WAY = 0.02F;
    /** Blocks the hips may come down for the weight to go on over a stretched leg, and how far it goes even without room for it. */
    private static final float SINKS_ALONG = 0.05F;
    private static final float LEAST_ROOM = 0.01F;
    /** So much of the weight's way is left out when a knee he stands on is bent deep already: it would go on down to a squat. */
    private static final float SPARES_THE_KNEE = 0.9F;
    /** A leg is bent deep from the first of these parts of its length on, wholly at the second: about 74 and 94 degrees. */
    private static final float BENDS = 0.80F;
    private static final float DEEP = 0.68F;
    /** So much of what the working body lifts or lowers it, the fist that struck is brought back, and at most so many blocks. */
    private static final float FIST_STAYS = 0.7F;
    private static final float BRINGS_BACK = 0.12F;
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

    /**
     * What the struck pose says about the blow. It is the same for the whole pause.
     *
     * @param arms    which arms are out: {right, left}
     * @param turned  radians to the left from straight ahead to where the blow went. 0 for nearly all; a kick or a hook at the end of a
     *                way round the enemy goes aside or back
     * @param upright 1 = the chest can still lean on, less when it is bent deep already
     * @param hands   1 = the hands help to keep the balance, 0 = they stay up: he has just parried
     * @param wild    how far he threw himself into it, for {@link PauseBalance#of}. The pose alone does not say it: a leg that kicked is down again
     * @param hips    how high his hips are, in blocks
     */
    public record Blow(boolean[] arms, float turned, float upright, float hands, float wild, float hips) {
        /** The same behind a guard that is still up. */
        public Blow overTheGuard() {
            return new Blow(arms, turned, upright, 0.0F, PauseBalance.KNOCKED_ASIDE, hips);
        }

        /** The same when a leg struck and not a fist. */
        public Blow withALeg() {
            return new Blow(arms, turned, upright, hands, PauseBalance.THREW_A_LEG, hips);
        }

        /** The same when he has landed after it and stands: then no arm is out for the blow, and both come down. */
        public Blow landed() {
            return new Blow(new boolean[2], turned, upright, hands, PauseBalance.HAS_LANDED, hips);
        }

        boolean hasLanded() {
            return wild == PauseBalance.HAS_LANDED;
        }
    }

    /** Reads the struck pose, as that of a punch. */
    public static Blow blow(Pose struck, Armature body) {
        if (!isWhole(struck)) {
            return new Blow(new boolean[] {true, true}, 0.0F, 1.0F, 1.0F, PauseBalance.STRUCK_WITH_A_FIST, 0.0F);
        }
        float right = reach(struck, body, "_R");
        float left = reach(struck, body, "_L");
        Vector3f looks = axis(FeetOnTheFloor.bound(struck, body, "Head"), 2).negate();
        float aside = (float) Math.atan2(-looks.x, -looks.z);
        float bent = Math.clamp((BENDS_FREELY - axis(FeetOnTheFloor.bound(struck, body, "Chest"), 1).y) / (BENDS_FREELY - BENT_DEEP), 0.0F, 1.0F);
        return new Blow(new boolean[] {right > left - BOTH_ARMS, left > right - BOTH_ARMS}, Math.abs(aside) < LOOKS_ASIDE ? 0.0F : aside,
            1.0F - (1.0F - STILL_LEANS) * bent, 1.0F, PauseBalance.STRUCK_WITH_A_FIST, at(FeetOnTheFloor.bound(struck, body, "Root")).y);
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
     * @param blow   what the struck pose says, from {@link #blow}
     * @param style  whose blow it is, from {@link PauseMotion#styleOf}
     * @param stood  real seconds he has been standing in the pose
     * @param letsGo 1 in the pause, down to 0 when the clip goes on
     */
    public static void settle(Pose pose, Pose stance, Armature body, Blow blow, FightingStyle style, float stood, float letsGo) {
        boolean[] struck = blow.arms();
        PauseMotion motion = blow.hasLanded() ? PauseMotion.LANDS : PauseMotion.of(style);
        Leg[] legs = {new Leg(pose, stance, body, "_R"), new Leg(pose, stance, body, "_L")};
        Quaternionf looks = rotation(turned(FeetOnTheFloor.bound(pose, body, "Head")));
        Quaternionf[] points = new Quaternionf[SIDES.length];
        for (int side = 0; side < SIDES.length; side++) {
            points[side] = rotation(turned(FeetOnTheFloor.bound(pose, body, "Arm" + SIDES[side])));
        }
        float inTheAir = Math.max(legs[0].heldOut, legs[1].heldOut);
        PauseBalance balance = PauseBalance.of(style, stood, inTheAir, legs[1].heldOut > legs[0].heldOut ? 1.0F : -1.0F, blow.wild());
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
        Quaternionf goes = new Quaternionf().rotationY(blow.turned());
        Vector3f[] fists = {fist(pose, body, "_R"), fist(pose, body, "_L")};
        shift(pose, body, balance, legs, goes, blow.upright(), letsGo);
        // The eyes stay on the enemy whatever the shoulders do, and so does the arm that struck, mostly.
        Quaternionf ahead = rotation(turned(FeetOnTheFloor.bound(stance, body, "Head")));
        turnTo(pose, body, "Head", turn(balance.head(), goes, blow.upright(), letsGo).mul(looks.slerp(ahead, Math.max(0.0F, chest))).get(new Matrix3f()));
        for (int side = 0; side < SIDES.length; side++) {
            if (struck[side]) {
                Quaternionf carried = rotation(turned(FeetOnTheFloor.bound(pose, body, "Arm" + SIDES[side])));
                turnTo(pose, body, "Arm" + SIDES[side], carried.slerp(points[side], STAYS_OUT * letsGo).get(new Matrix3f()));
            }
            // After a kick no arm has anything to hold, and both work.
            Vector3f free = side == 0 ? balance.right() : balance.left();
            if (struck[side]) {
                // The body works under the fist that struck: the fist itself hardly goes up and down with it.
                float back = FIST_STAYS * (1.0F - inTheAir) * (fists[side].y - fist(pose, body, SIDES[side]).y);
                swing(pose, body, SIDES[side], new Vector3f(0.0F, Math.clamp(back, -BRINGS_BACK, BRINGS_BACK), 0.0F));
            }
            swing(pose, body, SIDES[side], goes.transform(ahead(struck[side] ? new Vector3f(balance.struck()).lerp(free, inTheAir) : free).mul(blow.hands() * letsGo)));
        }
        lower(pose, body, motion.sink(stood) * letsGo * moves);
        if (blow.hasLanded()) {
            // Up is up: on the way back he never comes down again to where the clip still is.
            lower(pose, body, -above(blow.hips() + motion.rises(stood) - at(FeetOnTheFloor.bound(pose, body, "Root")).y - motion.sink(stood) * letsGo));
        }
        Leg steps = legs[0].way.length() > legs[1].way.length() ? legs[0] : legs[1];
        for (Leg leg : legs) {
            // Out of a landing the feet stay where they came down, but legs far apart cannot carry him up: then one of them steps.
            if (blow.hasLanded() && (leg != steps || leg.way.length() < STANDS_WIDE)) {
                continue;
            }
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

    /** Where the knuckles are, in the body's space. */
    private static Vector3f fist(Pose pose, Armature body, String side) {
        return FeetOnTheFloor.bound(pose, body, "Hand" + side).transformPosition(new Vector3f(0.0F, FIST, 0.0F));
    }

    /** Hips and chest of {@link PauseBalance}. Whatever hangs on them goes along; the feet are put back afterwards. */
    private static void shift(Pose pose, Armature body, PauseBalance balance, Leg[] legs, Quaternionf goes, float upright, float part) {
        Quaternionf hips = rotation(turned(FeetOnTheFloor.bound(pose, body, "Root")));
        Quaternionf waist = rotation(turned(FeetOnTheFloor.bound(pose, body, "Torso")));
        Quaternionf chest = rotation(turned(FeetOnTheFloor.bound(pose, body, "Chest")));
        Quaternionf hipsTurn = turn(balance.hips(), goes, upright, part);
        Quaternionf chestTurn = turn(balance.chest(), goes, upright, part);
        Vector3f weight = goes.transform(ahead(balance.weight()).mul(part));
        weight.y = 0.0F;
        float blocks = weight.length();
        if (blocks > 1.0E-6F) {
            Vector3f there = new Vector3f(weight).div(blocks);
            float share = blocks / Math.min(legs[0].leaves(there), legs[1].leaves(there));
            weight.div((float) Math.sqrt(1.0F + share * share));
        }
        weight.y = balance.weight().y * part;
        weight.mul(1.0F - SPARES_THE_KNEE * Math.max(legs[0].deep(), legs[1].deep()));
        move(pose.get("Root").translation(), body.searchJointByName("Root"), weight);
        turnTo(pose, body, "Root", new Quaternionf(hipsTurn).mul(hips).get(new Matrix3f()));
        turnTo(pose, body, "Torso", new Quaternionf(hipsTurn).slerp(chestTurn, 0.5F).mul(waist).get(new Matrix3f()));
        turnTo(pose, body, "Chest", chestTurn.mul(chest).get(new Matrix3f()));
    }

    /** Right, up and forward, as {@link PauseBalance} counts them, in the body's space: his forward is its -z. */
    private static Vector3f ahead(Vector3f way) {
        return new Vector3f(way.x, way.y, -way.z);
    }

    /** x forward, y to the left, z over to the right, as {@link PauseBalance} counts them, in the body's space and seen the way the blow goes. */
    private static Quaternionf turn(Vector3f degrees, Quaternionf goes, float upright, float part) {
        float rad = (float) Math.toRadians(part);
        Quaternionf turn = new Quaternionf().rotationYXZ(degrees.y * rad, -degrees.x * upright * rad, -degrees.z * rad);
        return new Quaternionf(goes).mul(turn).mul(new Quaternionf(goes).conjugate());
    }

    /** Moves a hand by about so much, blocks in the body's space, by turning the arm at the shoulder. */
    private static void swing(Pose pose, Armature body, String side, Vector3f way) {
        Vector3f arm = FeetOnTheFloor.bound(pose, body, "Hand" + side).transformPosition(new Vector3f(0.0F, FIST, 0.0F))
            .sub(at(FeetOnTheFloor.bound(pose, body, "Arm" + side)));
        Vector3f axis = new Vector3f(arm).cross(way);
        float turns = axis.length();
        if (turns > 1.0E-6F && arm.length() > SHORT_ARM) {
            FeetOnTheFloor.turn(pose, body, "Arm" + side, axis.div(turns), turns / arm.lengthSquared());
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

    /** So many blocks when it is more than none, beginning softly. */
    private static float above(float blocks) {
        return blocks <= -GIVES_WAY ? 0.0F : blocks >= GIVES_WAY ? blocks : (blocks + GIVES_WAY) * (blocks + GIVES_WAY) / (4.0F * GIVES_WAY);
    }

    private static void lower(Pose pose, Armature body, float blocks) {
        move(pose.get("Root").translation(), body.searchJointByName("Root"), new Vector3f(0.0F, -blocks, 0.0F));
    }

    /** Moves a joint along the axes of its parent. A pose counts in the joint's own axes. */
    private static void move(Vec3f place, Joint joint, Vector3f by) {
        OpenMatrix4f toJoint = OpenMatrix4f.invert(new OpenMatrix4f(joint.getLocalTransform()).removeTranslation(), null);
        Vec3f way = OpenMatrix4f.transform3v(toJoint, new Vec3f(by.x, by.y, by.z), null);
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
        private final Vector3f drawnFromHip;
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
            this.drawnFromHip = new Vector3f(this.sole).sub(at(thigh));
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

        /** Blocks the hips can go this way along the floor before this leg is too short. A little sinking is counted in, a leg in the air never holds them. */
        float leaves(Vector3f there) {
            float down = -this.drawnFromHip.y - SINKS_ALONG;
            float reaches = (this.upper + FeetOnTheFloor.SOLE_BELOW_KNEE) * NEARLY_STRAIGHT;
            float level = this.drawnFromHip.x * this.drawnFromHip.x + this.drawnFromHip.z * this.drawnFromHip.z;
            float ahead = this.drawnFromHip.x * there.x + this.drawnFromHip.z * there.z;
            float room = ahead + (float) Math.sqrt(Math.max(0.0F, reaches * reaches - down * down - level + ahead * ahead));
            return Math.max(LEAST_ROOM, room) / Math.max(0.001F, 1.0F - this.heldOut);
        }

        /** How deep the leg is bent as drawn, while he stands on it: 0 = not, 1 = nearly a squat. */
        float deep() {
            float stretched = this.drawnLength / (this.upper + FeetOnTheFloor.SOLE_BELOW_KNEE);
            return this.height > FeetOnTheFloor.ON_PURPOSE ? 0.0F : Math.clamp((BENDS - stretched) / (BENDS - DEEP), 0.0F, 1.0F);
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
                move(pose.get(helper).translation(), body.searchJointByName(helper), new Vector3f(0.0F, kneeMoves(bend) - kneeMoves(before), 0.0F));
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
