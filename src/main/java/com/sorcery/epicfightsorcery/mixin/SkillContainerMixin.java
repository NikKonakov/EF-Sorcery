package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.cemoves.SorcererGuardSkill;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;

/**
 * Keeps CE Guard in a Sorcerer's guard slot. A {@code SkillContainer} is one skill slot of one
 * player, and {@code setSkill} is the one method through which Epic Fight's server changes it, whether the
 * change comes from its skill screen, a skill book or a command. There is no event to refuse a
 * change with in Epic Fight 21.17.3, so the mod asks its own rule at the start of the method.
 * "Refused" is the method's own answer {@code false}, which every caller already handles.
 * <p>
 * The rule is {@link SorcererGuardSkill#refuses}; it says no only for CE Guard's slot, on the
 * server, and never to the mod itself. The dodge and all other slots pass untouched.
 */
@Mixin(value = SkillContainer.class, remap = false)
public abstract class SkillContainerMixin {

    @Inject(method = "setSkill(Lyesman/epicfight/skill/Skill;Z)Z", at = @At("HEAD"), cancellable = true)
    private void sorcery$ceGuardStays(Skill skill, boolean initialize, CallbackInfoReturnable<Boolean> callback) {
        if (SorcererGuardSkill.refuses((SkillContainer) (Object) this, skill)) {
            callback.setReturnValue(false);
        }
    }
}
