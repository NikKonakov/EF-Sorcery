package com.sorcery.epicfightsorcery.combat.fist;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

/**
 * Puts both feet of a drawn pose on the floor. A blow is drawn in the middle of a step, with a foot up to a
 * seventh of a block in the air. In passing nobody sees that; held for half a second it looks like floating.
 * <p>
 * The leg is turned at the hip or at the knee, whichever moves the foot further down, by 30 degrees at most.
 * The rest of the body stays as drawn. A foot that is on the floor, or below it, is left alone, and so is a leg that is
 * drawn up on purpose: the knee of Folding's hit out of a sprint, held in the struck pose while he stands on the other foot.
 */
public final class FeetOnTheFloor {
    private FeetOnTheFloor() {}

    /** The shoe's sole, in blocks on the shin's own axes: y runs from the knee down. */
    static final float SOLE_BELOW_KNEE = 0.386F;
    private static final float[][] SOLE_CORNERS = {{-0.1F, -0.12F}, {-0.1F, 0.12F}, {0.1F, -0.12F}, {0.1F, 0.12F}};

    private static final float MOST_TURN = (float) Math.toRadians(30.0);
    /** A turn is worked out as if the foot moved in a straight line. Three rounds are exact to a hundredth of a block. */
    private static final int ROUNDS = 3;
    /** Good enough, in blocks. */
    private static final float ON_THE_FLOOR = 0.005F;
    /** A foot drawn this high, in blocks, is held up on purpose. A foot in the middle of a step is not above {@link #OF_A_STEP}. */
    public static final float ON_PURPOSE = 0.35F;
    private static final float OF_A_STEP = 0.2F;
    /** With the foot straight below the joint a turn does not lower it. */
    private static final float SHORTEST_LEVER = 0.1F;

    /** @param strength 0 = leave the pose as it is, 1 = all the way down */
    public static void plant(Pose pose, Armature body, float strength) {
        if (strength > 0.0F) {
            plant(pose, body, strength, "Thigh_R", "Leg_R");
            plant(pose, body, strength, "Thigh_L", "Leg_L");
        }
    }

    /** How high the lowest corner of this foot is above the floor, in blocks. For the tests, too. */
    public static float height(Pose pose, Armature body, String shin) {
        return lowestCorner(bound(pose, body, shin)).y;
    }

    /** How high the beginning of this joint is above the floor, in blocks. */
    public static float middleOf(Pose pose, Armature body, String joint) {
        return bound(pose, body, joint).m31();
    }

    private static void plant(Pose pose, Armature body, float strength, String thigh, String shin) {
        if (!pose.hasTransform(thigh) || !pose.hasTransform(shin)) {
            return;
        }
        float drawn = height(pose, body, shin);
        // Between the two it changes evenly, so that nothing jumps when the leg comes down on the way back.
        float down = strength * (1.0F - Math.clamp((drawn - OF_A_STEP) / (ON_PURPOSE - OF_A_STEP), 0.0F, 1.0F));
        if (down <= 0.0F) {
            return;
        }
        float floor = drawn * (1.0F - down);
        float turnLeft = MOST_TURN;
        for (int round = 0; round < ROUNDS; round++) {
            Vector3f foot = lowestCorner(bound(pose, body, shin));
            float gap = foot.y - floor;
            if (gap <= ON_THE_FLOOR) {
                return;
            }
            Vector3f fromHip = level(foot, bound(pose, body, thigh));
            Vector3f fromKnee = level(foot, bound(pose, body, shin));
            boolean atTheHip = fromHip.length() > fromKnee.length();
            Vector3f lever = atTheHip ? fromHip : fromKnee;
            float turn = lever.length() < SHORTEST_LEVER ? 0.0F : Math.min(gap / lever.length(), turnLeft);
            if (turn <= 0.0F) {
                return;
            }
            turnLeft -= turn;
            // Up x lever: the axis around which the far end of the lever goes down.
            turn(pose, body, atTheHip ? thigh : shin, new Vector3f(0.0F, 1.0F, 0.0F).cross(lever).normalize(), turn);
        }
    }

    /** Turns a joint around an axis of the body's space, on top of what is drawn. */
    static void turn(Pose pose, Armature body, String joint, Vector3f axis, float angle) {
        JointTransform drawn = pose.get(joint);
        Quaternionf toJoint = bound(pose, body, joint).getNormalizedRotation(new Quaternionf()).conjugate();
        Vector3f ownAxis = toJoint.transform(axis);
        // Epic Fight keeps every rotation the other way round (OpenMatrix4f.fromQuaternion): the opposite turn, from the left.
        Quaternionf turned = new Quaternionf().rotationAxis(-angle, ownAxis.x, ownAxis.y, ownAxis.z).mul(drawn.rotation());
        pose.putJointData(joint, new JointTransform(drawn.translation(), turned, drawn.scale()));
    }

    /** The middle of the sole. */
    static Vector3f sole(Matrix4f shin) {
        return shin.transformPosition(new Vector3f(0.0F, SOLE_BELOW_KNEE, 0.0F));
    }

    static Vector3f lowestCorner(Matrix4f shin) {
        Vector3f lowest = null;
        for (float[] corner : SOLE_CORNERS) {
            Vector3f point = shin.transformPosition(new Vector3f(corner[0], SOLE_BELOW_KNEE, corner[1]));
            if (lowest == null || point.y < lowest.y) {
                lowest = point;
            }
        }
        return lowest;
    }

    /** From the joint to the foot, without the height. */
    private static Vector3f level(Vector3f foot, Matrix4f joint) {
        Vector3f way = joint.getTranslation(new Vector3f()).negate().add(foot);
        way.y = 0.0F;
        return way;
    }

    /** Where the joint is in the body's space: y up, the floor at 0. */
    static Matrix4f bound(Pose pose, Armature body, String joint) {
        OpenMatrix4f m = body.getBoundTransformFor(pose, body.searchJointByName(joint));
        // Epic Fight has a method for this, but it goes through one buffer that both sides of a single-player game share.
        return new Matrix4f(m.m00, m.m01, m.m02, m.m03, m.m10, m.m11, m.m12, m.m13, m.m20, m.m21, m.m22, m.m23, m.m30, m.m31, m.m32, m.m33);
    }
}
