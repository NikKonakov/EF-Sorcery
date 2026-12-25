package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.special.SpecialPaths;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Keyframe;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.api.animation.types.ActionAnimation;

/**
 * The way of Folding's dash round an enemy. It runs on the player's own client, which moves the player; nothing here
 * names a client class. All other ways are {@code special/SpecialPaths}'.
 */
public final class DefensePaths {
    private DefensePaths() {}

    /** In the drawing the enemy stands here, in blocks ahead of the first picture, and he ends up twice as far. */
    private static final float DRAWN_FOR = 1.45F;
    /** The enemy may stand this near or far; as {@link SpecialPaths#mayGoRound} asks. */
    private static final double REACH = 3.0;
    private static final float SHORTEST = 0.75F;
    private static final float LONGEST = 1.6F;

    /** Stretches the way forward so that he passes beside the enemy and ends behind him. How far he swings out stays as drawn. */
    public static MoveCoordSetter roundTheFirst() {
        return (self, patch, sheet) -> {
            TransformSheet path = self.getCoord().copyAll();
            if (!self.isLinkAnimation()) {
                Vec3 start = patch.getAnimator().getVariables().getOrDefault(ActionAnimation.BEGINNING_LOCATION, self.getRealAnimation());
                float stretch = stretch(SpecialPaths.distanceToFirst(patch.getOriginal(),
                    start == null ? patch.getOriginal().position() : start, patch.getYRot(), REACH, other -> true));
                for (Keyframe key : path.getKeyframes()) {
                    key.transform().translation().z *= stretch;
                }
            }
            sheet.readFrom(path);
        };
    }

    /** @param enemy blocks to the enemy's middle; infinite when he is gone */
    static float stretch(double enemy) {
        // As much behind him as drawn, and the part before him as long as it is.
        return Double.isInfinite(enemy) ? 1.0F
            : Math.max(SHORTEST, Math.min(LONGEST, ((float) enemy + DRAWN_FOR) / (2.0F * DRAWN_FOR)));
    }
}
