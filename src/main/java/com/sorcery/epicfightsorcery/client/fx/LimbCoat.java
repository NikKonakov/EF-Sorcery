package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.fx.EffectSheet.Cell;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** The energy that runs over the skin of a limb: blue for the Focus, violet for cursed energy. */
final class LimbCoat {
    private LimbCoat() {}

    /** It lies so far over the skin. */
    private static final double COAT = 0.025;
    private static final double HALF_LIMB = 0.125;
    private static final int PIXELS_PER_BLOCK = 32;

    /**
     * Four sides and the end of a limb, a little larger than the skin.
     *
     * @param length   of the part with this joint, in blocks
     * @param violet   cursed energy and not the Focus
     * @param picture  which one of its pictures; it moves up by a pixel with each
     * @param strength 0 = nothing, 1 = the whole part is covered
     */
    static void draw(Brush brush, LivingEntityPatch<?> patch, Pose pose, String joint, double length, boolean violet, int picture, double strength, float partialTick) {
        // It grows from the end of the limb towards the joint.
        double begins = length * (1.0 - strength);
        if (length - begins < 1.0 / PIXELS_PER_BLOCK) {
            return;
        }
        double half = HALF_LIMB + COAT;
        double leans = LimbPlace.leans(joint);
        Vec3[] near = new Vec3[4];
        Vec3[] far = new Vec3[4];
        for (int corner = 0; corner < 4; corner++) {
            double x = corner == 0 || corner == 3 ? -half : half;
            double z = corner < 2 ? -half : half;
            near[corner] = LimbPlace.inTheWorld(patch, pose, joint, new Vec3(x, begins, z + leans * begins), partialTick);
            far[corner] = LimbPlace.inTheWorld(patch, pose, joint, new Vec3(x, length + COAT, z + leans * length), partialTick);
        }
        int across = (int) Math.round(2.0 * half * PIXELS_PER_BLOCK);
        Cell side = EffectSheet.coat(violet, across, (int) Math.round((length - begins) * PIXELS_PER_BLOCK), picture);
        for (int corner = 0; corner < 4; corner++) {
            int next = (corner + 1) % 4;
            brush.side(side, near[corner], far[corner], far[next], near[next]);
        }
        brush.side(EffectSheet.coat(violet, across, across, picture), far[0], far[1], far[2], far[3]);
    }
}
