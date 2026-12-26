package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.fist.StruckPicture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** Where a part of a body that Epic Fight animates is in the world, in the picture that is being drawn. */
final class LimbPlace {
    private LimbPlace() {}

    /** The far end of the limb with this joint: the fist or the sole. Of any other joint, such as the head's, the joint itself. */
    static Vec3 end(LivingEntityPatch<?> patch, Pose pose, String joint, float partialTick) {
        return inTheWorld(patch, pose, joint, new Vec3(0.0, StruckPicture.endOf(joint), 0.0), partialTick);
    }

    /** @param place in the joint's own space, in which the limb runs along y */
    static Vec3 inTheWorld(LivingEntityPatch<?> patch, Pose pose, String joint, Vec3 place, float partialTick) {
        LivingEntity entity = patch.getOriginal();
        Armature body = patch.getArmature();
        // The same way as Epic Fight's own trails: a model looks to the north, and half a turn makes it look where its owner does.
        OpenMatrix4f model = OpenMatrix4f.createTranslation(0.0F, 0.0F, 0.0F).rotateDeg(180.0F, Vec3f.Y_AXIS).mulBack(patch.getModelMatrix(partialTick));
        Vec3 fromHisFeet = OpenMatrix4f.transform(body.getBoundTransformFor(pose, body.searchJointByName(joint)).mulFront(model), place);
        // Half a turn around y changes nothing about a size, so the size other mods give him can come last. Epic Fight's own scale()
        // goes through one buffer that both sides of a single-player game share.
        Vector3f size = patch.getDrawnScale();
        return entity.getPosition(partialTick).add(fromHisFeet.x * size.x(), fromHisFeet.y * size.y(), fromHisFeet.z * size.z());
    }
}
