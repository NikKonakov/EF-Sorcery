package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.ClosedSkillView;
import com.sorcery.epicfightsorcery.client.SkillLocks;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.skill.Skill;

/**
 * A skill that the player's path forbids, in the list of Epic Fight's skill screen: chains, a
 * padlock and cursed fire over its row ({@link ClosedSkillView}), the reason when the mouse is on
 * it, and a click does not equip it. Its page still opens with the right button. Every other row
 * is as Epic Fight made it.
 * <p>
 * The row must not be made inactive for this: on that screen "not active" means "equipped", and
 * Epic Fight then asks for the slot the skill is in, which is null for a skill that is in none.
 */
@Mixin(targets = "yesman.epicfight.client.gui.screen.SkillEditScreen$EquipSkillButton", remap = false)
public abstract class SkillRowButtonMixin extends Button {

    @Shadow
    @Final
    private Skill skill;

    /** Never called: a mixin that extends a class needs a constructor to compile. */
    private SkillRowButtonMixin() {
        super(0, 0, 0, 0, Component.empty(), null, Button.DEFAULT_NARRATION);
    }

    @Inject(method = "renderWidget", at = @At("TAIL"))
    private void sorcery$forbiddenForThisPath(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callback) {
        Optional<Component> why = SkillLocks.whyForbidden(this.skill);
        // Epic Fight gives its rows no text of their own, so nothing is lost here.
        this.setTooltip(why.map(Tooltip::create).orElse(null));
        if (why.isPresent()) {
            ClosedSkillView.drawRow(graphics, this, this.skill);
        }
    }

    /** New in this class: the left button does nothing on a forbidden skill, and makes no sound. */
    @Override
    protected boolean isValidClickButton(int button) {
        return super.isValidClickButton(button) && SkillLocks.whyForbidden(this.skill).isEmpty();
    }

    /** New in this class: the Enter key does nothing either, apart from its sound. */
    @Override
    public void onPress() {
        if (SkillLocks.whyForbidden(this.skill).isEmpty()) {
            super.onPress();
        }
    }
}
