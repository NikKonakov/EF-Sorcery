package com.sorcery.epicfightsorcery.mixin.client;

import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.client.gui.screen.SkillEditScreen;

/**
 * Lets Epic Fight's skill screen follow the slots while it is open. Epic Fight marks a skill in
 * its list as equipped only after a click of the player's own, and for a marked one it draws the
 * name of the slot, which is null once the server has taken the skill out: the game would crash.
 * This mod does take skills out ({@code combat/guard/SorcererSkills}: another path, a refused change),
 * so the marks are set anew before every drawing, by Epic Fight's own method.
 */
@Mixin(value = SkillEditScreen.class, remap = false)
public abstract class SkillEditScreenMixin {

    @Shadow
    private void refreshEquipSkillButtonStates() {
        throw new AssertionError("Mixin puts Epic Fight's own method here");
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void sorcery$marksFollowTheSlots(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callback) {
        this.refreshEquipSkillButtonStates();
    }
}
