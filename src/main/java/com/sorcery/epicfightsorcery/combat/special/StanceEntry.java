package com.sorcery.epicfightsorcery.combat.special;

import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * How he goes into a stance that waits for a blow. The clip of the stance has a drawn entry; before Dec 27 he was in the stance after a few pictures. A
 * tester can see that short way again: then the first pictures come from a second clip, and nothing but the picture is another one. Both are equally long.
 */
public final class StanceEntry {
    private static volatile BooleanSupplier isDrawn = () -> true;

    private StanceEntry() {}

    /** Client, and the server tests: asked for every picture. @return what was asked before */
    public static BooleanSupplier isDrawnWhile(BooleanSupplier drawn) {
        BooleanSupplier before = isDrawn;
        isDrawn = drawn;
        return before;
    }

    /**
     * The picture of the short entry, or null when the clip of the stance has it.
     *
     * @param shortEntry the first pictures as they were, at the same seconds; null for a stance with one entry only
     */
    @Nullable
    static Pose asBefore(ActionAnimation stance, @Nullable AnimationAccessor<? extends StaticAnimation> shortEntry, LivingEntityPatch<?> patch, float time, float partialTicks) {
        if (shortEntry == null || isDrawn.getAsBoolean() || time >= shortEntry.get().getTotalTime()) {
            return null;
        }
        Pose before = shortEntry.get().getRawPose(time);
        stance.modifyPose(stance, before, patch, time, partialTicks);
        return before;
    }
}
