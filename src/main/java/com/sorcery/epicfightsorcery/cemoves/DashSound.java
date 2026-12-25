package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.defense.DefenseStep;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import net.minecraft.sounds.SoundEvent;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.types.animation.AnimationBeginEvent;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The sound of a Sorcerer's dash (the author's pick of Dec 25): for the dash and the dodges of his fighting
 * style ({@link DefenseStep}), and for Epic Fight's own Step if he has that skill on. Epic Fight's own sound, a tap
 * of the block underfoot, is part of the Step's clip and still plays with it; a style's clip has only this one.
 * Folding's dash round behind the enemy is gone before one sees it, and has the swift sound, as the special that
 * does the same.
 * <p>
 * It hangs on the clip and not on the skill or the key: a dash that is refused, for want of stamina, makes no sound.
 */
final class DashSound {
    private DashSound() {}

    /** Called once from the mod constructor, through {@link SorcererSkills#init}. */
    static void init() {
        EpicFightEventHooks.Animation.BEGIN.registerEvent(DashSound::onClipBegins);
    }

    private static void onClipBegins(AnimationBeginEvent event) {
        if (event.getEntityPatch() instanceof ServerPlayerPatch patch && isStep(event.getAnimation())
                && SorceryPlayers.isSorcerer(patch.getOriginal())) {
            patch.playSound(soundOf(event.getAnimation()), 0.0F, 0.0F);
        }
    }

    private static SoundEvent soundOf(AnimationAccessor<? extends StaticAnimation> clip) {
        return clip.get() == SorceryDefense.dashRound().get() ? SorcerySounds.DASH_SWIFT.get() : SorcerySounds.DASH_STEP.get();
    }

    /** Asked this way round: Epic Fight's empty clip has no name. */
    private static boolean isStep(AnimationAccessor<? extends StaticAnimation> clip) {
        return clip.get() instanceof DefenseStep
                || Animations.BIPED_STEP_FORWARD.registryName().equals(clip.registryName())
                || Animations.BIPED_STEP_BACKWARD.registryName().equals(clip.registryName());
    }
}
