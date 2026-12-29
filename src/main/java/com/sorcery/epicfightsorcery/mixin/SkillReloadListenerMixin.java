package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import java.util.Collection;
import java.util.function.Predicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.data.reloader.SkillReloadListener;
import yesman.epicfight.skill.Skill;

/**
 * Leaves CE Guard out of the list of skills a player in creative mode may pick from. Epic Fight's
 * skill screen offers every registered skill of the slot's category there, so a Human would find
 * CE Guard next to Guard and Parrying, pick it, and lose it again a second later. The screen is
 * the only caller of this method in Epic Fight 21.17.3; the registry itself is not touched.
 */
@Mixin(value = SkillReloadListener.class, remap = false)
public abstract class SkillReloadListenerMixin {

    @Inject(method = "getSkills", at = @At("RETURN"), cancellable = true)
    private static void sorcery$notForPicking(Predicate<Skill> predicate, CallbackInfoReturnable<Collection<Skill>> callback) {
        callback.setReturnValue(callback.getReturnValue().stream().filter(skill -> !SorcererSkills.isOnlyForSorcerers(skill)).toList());
    }
}
