package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** Where a part of a body that Epic Fight animates is in the world, in the picture that is being drawn. */
final class LimbPlace {
    private LimbPlace() {}

    /** Blocks from the joint of a forearm, which is the elbow, to the knuckles. */
    static final double FIST = 0.33;
    /** The forearm of the model does not lie quite along its joint: so many blocks along z for each block along y. */
    private static final double FOREARM_LEANS = 0.11;
    /** Epic Fight draws a player's own arms in first person so far below his eyes, and with an angle of view of its own. */
    private static final double BELOW_THE_EYES = 0.05;
    private static final double HALF_ANGLE_OF_THE_HANDS = Math.toRadians(35.0);

    /** The far end of the limb with this joint: the fist or the sole. Of any other joint, such as the head's, the joint itself. */
    static Vec3 end(LivingEntityPatch<?> patch, Pose pose, String joint, float partialTick) {
        return inTheWorld(patch, pose, joint, new Vec3(0.0, joint.startsWith("Hand") ? FIST : StruckPicture.endOf(joint), 0.0), partialTick);
    }

    /** How far a part of the body leans away from the y of its joint, along z, for each block. */
    static double leans(String joint) {
        return joint.startsWith("Hand") ? FOREARM_LEANS : 0.0;
    }

    /** @param place in the joint's own space, in which the limb runs along y */
    static Vec3 inTheWorld(LivingEntityPatch<?> patch, Pose pose, String joint, Vec3 place, float partialTick) {
        return patch.getOriginal().getPosition(partialTick).add(OpenMatrix4f.transform(fromHisFeet(patch, pose, joint, partialTick), place));
    }

    /** Leads from the joint's own space to the world, with his feet as the middle: where the part is, how it is turned and how large it is. */
    static OpenMatrix4f fromHisFeet(LivingEntityPatch<?> patch, Pose pose, String joint, float partialTick) {
        Armature body = patch.getArmature();
        // The same way as Epic Fight's own trails: a model looks to the north, and half a turn makes it look where its owner does.
        OpenMatrix4f model = OpenMatrix4f.createTranslation(0.0F, 0.0F, 0.0F).rotateDeg(180.0F, Vec3f.Y_AXIS).mulBack(patch.getModelMatrix(partialTick));
        return body.getBoundTransformFor(pose, body.searchJointByName(joint)).mulFront(model);
    }

    /**
     * The same, but where the player sees it: in first person his arms are not at his body, Epic Fight draws them fixed to the
     * camera.
     */
    static Vec3 seen(LivingEntityPatch<?> patch, Pose pose, String joint, Vec3 place, float partialTick) {
        if (!isHisOwnView(patch.getOriginal())) {
            return inTheWorld(patch, pose, joint, place, partialTick);
        }
        Minecraft minecraft = Minecraft.getInstance();
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Armature body = patch.getArmature();
        Vec3 fromHisFeet = OpenMatrix4f.transform(body.getBoundTransformFor(pose, body.searchJointByName(joint)), place);
        double eyes = patch.getOriginal().getDimensions(net.minecraft.world.entity.Pose.STANDING).eyeHeight() + BELOW_THE_EYES;
        // So much wider that it lies on the hands although the world is seen with another angle.
        double wider = Math.tan(Math.toRadians(minecraft.options.fov().get() / 2.0)) / Math.tan(HALF_ANGLE_OF_THE_HANDS);
        return camera.getPosition().add(new Vec3(camera.getLeftVector()).scale(-fromHisFeet.x * wider))
            .add(new Vec3(camera.getUpVector()).scale((fromHisFeet.y - eyes) * wider)).add(new Vec3(camera.getLookVector()).scale(-fromHisFeet.z));
    }

    /** Where somebody is met who may have no body that Epic Fight animates. */
    static Vec3 chestOf(LivingEntity somebody, float partialTick) {
        return somebody.getPosition(partialTick).add(0.0, somebody.getBbHeight() * 0.65, 0.0);
    }

    /** The player at this computer looks out of his own eyes. */
    static boolean isHisOwnView(LivingEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        return entity == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
    }

    /** The joints of the limbs that strike with these boxes. A blow may have a second box on the elbow or the hips, to meet somebody who stands close. That is not what strikes, unless it is all there is. */
    static List<String> thatStrike(JointColliderPair[] boxes) {
        List<String> all = Arrays.stream(boxes).map(box -> box.getFirst().getName()).distinct().toList();
        List<String> ends = all.stream().filter(joint -> !joint.equals("Root") && !joint.startsWith("Elbow")).toList();
        return ends.isEmpty() ? all : ends;
    }
}
