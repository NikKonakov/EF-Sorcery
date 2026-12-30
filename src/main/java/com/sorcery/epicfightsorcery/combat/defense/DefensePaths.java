package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.energy.vow.CrushingTide;
import java.util.function.Supplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Keyframe;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.utils.math.Vec3f;

/**
 * How far the dashes and dodges go, and the way of Folding's dash round an enemy. They run on the player's own client,
 * which moves the player; nothing here names a client class. All other ways are {@code combat/special/SpecialPaths}'.
 */
public final class DefensePaths {
    private DefensePaths() {}

    /** In the drawing the enemy stands here, in blocks ahead of the first picture, and he ends up twice as far. */
    private static final float DRAWN_FOR = 1.45F;
    private static final float SHORTEST = 0.75F;
    private static final float LONGEST = 1.6F;

    /** Folding's dash: whoever is small he runs down, and is not stopped by him ({@link StyleDefense#runsDown}). Both sides ask. */
    public static boolean isInTheWay(LivingEntity other) {
        return SorceryConfig.STYLE.foldingRunDownSeconds.get() <= 0.0 || !SpecialPaths.isSmall(other);
    }

    /** That dash: no further than {@code standOff} blocks before the first one who is in the way. */
    public static MoveCoordSetter throughTheSmall(MoveCoordSetter whole, float standOff) {
        return SpecialPaths.stopsInFront(whole, standOff, DefensePaths::isInTheWay);
    }

    /** Stretches the way forward so that he passes beside the enemy and ends behind him. How far he swings out stays as drawn. */
    public static MoveCoordSetter roundTheFirst() {
        return (self, patch, sheet) -> {
            TransformSheet path = self.getCoord().copyAll();
            if (!self.isLinkAnimation()) {
                Vec3 start = patch.getAnimator().getVariables().getOrDefault(ActionAnimation.BEGINNING_LOCATION, self.getRealAnimation());
                float stretch = stretch(SpecialPaths.distanceToFirst(patch.getOriginal(),
                    start == null ? patch.getOriginal().position() : start, patch.getYRot(), SorceryConfig.SPECIAL.roundReach.get(), DefensePaths::isInTheWay));
                for (Keyframe key : path.getKeyframes()) {
                    key.transform().translation().z *= stretch;
                }
            }
            sheet.readFrom(path);
        };
    }

    /**
     * The whole way as drawn, stretched or shortened to so many blocks in its main direction, straight or aside. Away from
     * the drawn length his feet slide a little.
     *
     * @param blocks asked while the move plays, because it is a config value
     */
    public static MoveCoordSetter asLongAs(Supplier<Float> blocks) {
        return (self, patch, sheet) -> {
            TransformSheet path = self.getCoord().copyAll();
            if (!self.isLinkAnimation()) {
                Vec3f end = path.getInterpolatedTranslation(self.getTotalTime());
                float drawn = Math.max(Math.abs(end.x), Math.abs(end.z));
                float stretch = drawn > 0.0F ? blocks.get() * CrushingTide.dodgeShare(patch) / drawn : 1.0F;
                for (Keyframe key : path.getKeyframes()) {
                    Vec3f at = key.transform().translation();
                    at.x *= stretch;
                    at.z *= stretch;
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
