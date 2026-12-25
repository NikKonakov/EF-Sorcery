package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.animation.AnimationBeginEvent;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The sound of a Sorcerer's dash (the author's pick of Dec 25). Epic Fight's own, a tap of the block
 * underfoot, is part of its clip and still plays with it.
 * <p>
 * It hangs on the clip and not on the skill, because the dash is Epic Fight's own Step: {@link SorcererSkills}
 * only puts it into the slot.
 */
final class DashSound {
    private DashSound() {}

    /** Called once from the mod constructor, through {@link SorcererSkills#init}. */
    static void init() {
        EpicFightEventHooks.Animation.BEGIN.registerEvent(DashSound::onClipBegins);
    }

    /** The clip and not the key: a dash that Epic Fight refuses, for want of stamina, makes no sound. */
    private static void onClipBegins(AnimationBeginEvent event) {
        if (event.getEntityPatch() instanceof ServerPlayerPatch patch && isStep(event.getAnimation().registryName())
                && SorceryPlayers.isSorcerer(patch.getOriginal())) {
            patch.playSound(SorcerySounds.DASH_STEP.get(), 0.0F, 0.0F);
        }
    }

    private static boolean isStep(ResourceLocation clip) {
        return clip.equals(Animations.BIPED_STEP_FORWARD.registryName()) || clip.equals(Animations.BIPED_STEP_BACKWARD.registryName());
    }
}
