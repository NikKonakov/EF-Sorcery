package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * How somebody with a human body stands in one picture: the boxes his body is made of, where each is and how it is turned. For effects
 * that follow the whole body and not one limb.
 *
 * @param feet  where he stands
 * @param parts for each of {@link #PARTS} the way from its own space to the world with his feet as the middle
 */
record BodyShape(Vec3 feet, List<Matrix4f> parts) {

    /**
     * A box of the body. It lies along the y of its joint.
     *
     * @param from   where along the joint it begins, in blocks
     * @param end    where it ends on the outside, with sleeve, trouser leg or hat
     * @param across half its width
     * @param depth  half its depth
     * @param armor  what he may wear over it
     */
    record Part(String joint, double from, double to, double end, double across, double depth, EquipmentSlot armor) {
        boolean isOfALeg() {
            return armor == EquipmentSlot.LEGS || armor == EquipmentSlot.FEET;
        }
    }

    private static final double LIMB = 0.115;
    static final List<Part> PARTS = List.of(
        new Part("Head", 0.02, 0.48, 0.511, 0.25, 0.25, EquipmentSlot.HEAD),
        new Part("Chest", 0.02, 0.38, 0.38, 0.25, 0.13, EquipmentSlot.CHEST),
        new Part("Torso", -0.04, 0.17, 0.17, 0.25, 0.13, EquipmentSlot.CHEST),
        new Part("Arm_R", -0.04, 0.24, 0.24, LIMB, LIMB, EquipmentSlot.CHEST),
        new Part("Arm_L", -0.04, 0.24, 0.24, LIMB, LIMB, EquipmentSlot.CHEST),
        new Part("Hand_R", 0.04, 0.33, 0.375, LIMB, LIMB, EquipmentSlot.CHEST),
        new Part("Hand_L", 0.04, 0.33, 0.375, LIMB, LIMB, EquipmentSlot.CHEST),
        new Part("Thigh_R", 0.03, 0.36, 0.36, LIMB, LIMB, EquipmentSlot.LEGS),
        new Part("Thigh_L", 0.03, 0.36, 0.36, LIMB, LIMB, EquipmentSlot.LEGS),
        new Part("Leg_R", 0.03, 0.38, 0.405, LIMB, LIMB, EquipmentSlot.FEET),
        new Part("Leg_L", 0.03, 0.38, 0.405, LIMB, LIMB, EquipmentSlot.FEET));

    /** The second layer of a skin and armor lie so far over these boxes. */
    private static final double CLOTHES = 0.025;
    private static final double ARMOR = 0.075;

    /** Is his body one of these boxes? A creature of Epic Fight with another body has other joints. */
    static boolean isKnown(LivingEntityPatch<?> patch) {
        return PARTS.stream().allMatch(part -> patch.getArmature().hasJoint(part.joint()));
    }

    /** As he is seen in this picture. Ask {@link #isKnown} once before. */
    static BodyShape of(LivingEntityPatch<?> patch, float partialTick) {
        Pose pose = patch.getAnimator().getPose(partialTick);
        return new BodyShape(HitStopClient.shownAt(patch.getOriginal(), partialTick),
            PARTS.stream().map(part -> OpenMatrix4f.exportToMojangMatrix(LimbPlace.fromHisFeet(patch, pose, part.joint(), partialTick))).toList());
    }

    /** The middle of a part, so many blocks along its joint. */
    Vec3 place(int part, double along) {
        return place(part, 0.0, along);
    }

    /** @param across so many blocks to the side of its middle, along its own x */
    Vec3 place(int part, double across, double along) {
        double leans = LimbPlace.leans(PARTS.get(part).joint()) * along;
        return feet.add(new Vec3(parts.get(part).transformPosition(new Vector3f((float) across, (float) along, (float) leans))));
    }

    Quaternionf turned(int part) {
        return parts.get(part).getUnnormalizedRotation(new Quaternionf());
    }

    /** A player is drawn a little smaller than his boxes are. */
    float scale(int part) {
        return parts.get(part).getScale(new Vector3f()).x;
    }

    /** So many blocks over the box of this part nothing he wears hides an effect. */
    static double outside(LivingEntity body, Part part) {
        // Leggings reach down to the boots.
        boolean armored = !body.getItemBySlot(part.armor()).isEmpty() || part.armor() == EquipmentSlot.FEET && !body.getItemBySlot(EquipmentSlot.LEGS).isEmpty();
        return armored ? ARMOR : CLOTHES;
    }

    /** Energy that covers his whole body. @param opaque from 0, not to be seen, to 1 */
    void cover(Brush brush, LivingEntity body, EffectColors colors, int brighter, double opaque) {
        cover(brush, body, part -> true, 0.0, colors, brighter, opaque);
    }

    /** The same over only these parts of him. @param over so many blocks further out, to lie over another coat of his */
    void cover(Brush brush, LivingEntity body, Predicate<Part> covered, double over, EffectColors colors, int brighter, double opaque) {
        for (int which = 0; which < PARTS.size(); which++) {
            Part part = PARTS.get(which);
            if (!covered.test(part)) {
                continue;
            }
            double out = over + outside(body, part);
            brush.seenThrough(place(which, (part.from() + part.end()) / 2.0),
                new Vector3f((float) (part.across() + out), (float) ((part.end() - part.from()) / 2.0 + over), (float) (part.depth() + out)).mul(2.0F * scale(which)),
                turned(which), colors, brighter, opaque);
        }
    }

    /** A line round his whole body. @param wide blocks */
    void rim(Brush brush, LivingEntity body, double wide, int color) {
        for (int which = 0; which < PARTS.size(); which++) {
            Part part = PARTS.get(which);
            double out = wide + outside(body, part);
            brush.rim(place(which, (part.from() + part.end()) / 2.0),
                new Vector3f((float) (part.across() + out), (float) ((part.end() - part.from()) / 2.0 + wide), (float) (part.depth() + out)).mul(2.0F * scale(which)),
                turned(which), color);
        }
    }
}
