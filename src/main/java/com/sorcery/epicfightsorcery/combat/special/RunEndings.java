package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * How the four specials out of a run end. The author (Dec 27): "very often it looks very strange, very unnatural, as if the character hops". They are drawn
 * anew since then, and a miss leaves him open for longer ({@code special.runMissLongerSeconds}). The endings of before stay in the mod for later: a tester
 * sees them again with one press ({@link TestSwitch#RUN_ENDINGS}), a miss with its old length too.
 * <ul>
 *   <li><b>After a miss</b> the server plays another clip, the one of before ({@code registry/SpecialClips#asBefore}).</li>
 *   <li><b>After a hit</b> nothing but the picture is another one ({@link Before}): both drawings are equally long, and he is free at the same moment.</li>
 * </ul>
 */
public final class RunEndings {
    private RunEndings() {}

    private static final Testers AS_BEFORE = new Testers();

    public static boolean areAsBeforeForTest(ServerPlayer player) {
        return AS_BEFORE.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        AS_BEFORE.toggle(player);
    }

    /** Both sides. A client knows it of its own player only: everybody else ends in the new way there. */
    private static boolean areAsBefore(LivingEntityPatch<?> patch) {
        if (patch.getOriginal() instanceof ServerPlayer player) {
            return areAsBeforeForTest(player);
        }
        return patch.getOriginal() instanceof Player own && TestSwitch.RUN_ENDINGS.isChangedIn(own.getData(SorceryAttachments.CLIENT_TEST_PANEL));
    }

    /**
     * The drawing of before for the last part of a clip.
     *
     * @param clip  it holds the same pictures at the same seconds, up to {@code later}
     * @param from  from this moment of the clip that plays on the two differ
     * @param later by so many seconds everything comes later in the clip that plays
     */
    record Before(AnimationAccessor<? extends StaticAnimation> clip, float from, float later) {

        /** Its picture, or null when the clip that plays shows its own. */
        @Nullable
        Pose pictureFor(ActionAnimation plays, LivingEntityPatch<?> patch, float time, float partialTicks) {
            if (time < from || !areAsBefore(patch)) {
                return null;
            }
            Pose before = clip.get().getRawPose(time - later);
            plays.modifyPose(plays, before, patch, time, partialTicks);
            return before;
        }
    }
}
