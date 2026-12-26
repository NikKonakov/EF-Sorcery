package com.sorcery.epicfightsorcery.client.fx;

import java.util.Set;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The parts of a body that can burn. Epic Fight's boxes of a blow hang at many joints; for the eye there are two arms, two
 * legs and, for whatever else strikes, the head or the chest.
 * <p>
 * An arm and a leg have two joints: at the upper one hangs the upper arm or the thigh, at the lower one everything below the
 * elbow or the knee.
 */
enum Limb {
    RIGHT_ARM("Arm_R", "Hand_R", 0.33, 0.36),
    LEFT_ARM("Arm_L", "Hand_L", 0.33, 0.36),
    RIGHT_LEG("Thigh_R", "Leg_R", 0.32, 0.40),
    LEFT_LEG("Thigh_L", "Leg_L", 0.32, 0.40),
    HEAD("Head", "Head", 0.30, 0.50),
    CHEST("Torso", "Chest", 0.15, 0.30);

    /** Both hands: where the energy waits for the next blow. */
    static final Set<Limb> FISTS = Set.of(RIGHT_ARM, LEFT_ARM);

    private final String upper;
    private final String lower;
    private final double end;
    private final double length;

    /**
     * @param upper         the joint of the upper part
     * @param lower         the joint of the part that strikes
     * @param end           blocks along that part to where it burns hottest, the knuckles or the instep
     * @param length        of that part, in blocks
     */
    Limb(String upper, String lower, double end, double length) {
        this.upper = upper;
        this.lower = lower;
        this.end = end;
        this.length = length;
    }

    /** The part of the body at which this joint of a blow's box sits. */
    static Limb of(String joint) {
        boolean right = joint.endsWith("_R");
        if (joint.startsWith("Leg") || joint.startsWith("Thigh") || joint.startsWith("Knee")) {
            return right ? RIGHT_LEG : LEFT_LEG;
        }
        if (joint.startsWith("Tool") || joint.startsWith("Hand") || joint.startsWith("Arm") || joint.startsWith("Elbow")) {
            return right ? RIGHT_ARM : LEFT_ARM;
        }
        return joint.equals("Head") ? HEAD : CHEST;
    }

    /** An arm or a leg, whose skin can be covered with fire. The head keeps its face. */
    boolean isLong() {
        return this != HEAD && this != CHEST;
    }

    String upper() {
        return upper;
    }

    String lower() {
        return lower;
    }

    double length() {
        return length;
    }

    /**
     * A place on it in the picture that is being drawn; for a player in first person on the arm that he sees before him.
     *
     * @param share 0 = the joint between its two parts, 1 = where it burns hottest; a little more or less is beyond them
     */
    Vec3 at(LivingEntityPatch<?> patch, Pose pose, double share, float partialTick) {
        return LimbPlace.seen(patch, pose, lower, new Vec3(0.0, end * share, 0.0), partialTick);
    }
}
