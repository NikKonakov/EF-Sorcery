package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.GuardSkillLock;
import com.sorcery.epicfightsorcery.client.SkillLocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.skill.SkillContainer;

/**
 * Closes the guard slot of Epic Fight's skill screen for a Sorcerer: chains and a padlock over the icon, the
 * reason when the mouse is on it, and no list of guard skills behind it. Every other slot, and
 * every slot of a Human, is as Epic Fight made it.
 * <p>
 * A {@code SlotButton} is one of the squares at the left edge of that screen. It is a private
 * inner class that sets its own look and text on every frame, so it cannot be changed from
 * outside; the mixin adds to the end of its drawing. What the closed slot looks like is in
 * {@code client/ClosedSkillView}. The rows of the list are closed by {@link SkillRowButtonMixin}.
 * <p>
 * The one square of all passive slots is a subclass that draws itself, so it would get no chains
 * here, but it does take over {@link #onPress} and asks for the first passive slot. So a passive
 * slot must not be closed as a whole; forbid single skills instead ({@code SkillLocks.whyForbidden}).
 */
@Mixin(targets = "yesman.epicfight.client.gui.screen.SkillEditScreen$SlotButton", remap = false)
public abstract class SkillSlotButtonMixin extends Button {

    @Shadow
    @Final
    private SkillContainer skillContainer;

    /** Never called: a mixin that extends a class needs a constructor to compile. */
    private SkillSlotButtonMixin() {
        super(0, 0, 0, 0, Component.empty(), null, Button.DEFAULT_NARRATION);
    }

    @Inject(method = "renderWidget", at = @At("TAIL"))
    private void sorcery$closedForASorcerer(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callback) {
        // The square is switched on again at the start of its next drawing.
        SkillLocks.whyClosed(this.skillContainer).ifPresent(why -> GuardSkillLock.drawClosed(graphics, this, this.skillContainer, why));
    }

    /** New in this class: opens the list of skills only for a slot that is not closed. */
    @Override
    public void onPress() {
        if (SkillLocks.whyClosed(this.skillContainer).isEmpty()) {
            super.onPress();
        }
    }
}
