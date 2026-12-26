package com.sorcery.epicfightsorcery.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sorcery.epicfightsorcery.client.ClosedSkillView;
import com.sorcery.epicfightsorcery.client.hud.StaminaView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.api.utils.math.Vec2i;
import yesman.epicfight.client.gui.BattleModeGui;
import yesman.epicfight.config.ClientConfig;

/**
 * What Epic Fight's battle interface shows differently to a Sorcerer.
 * <p>
 * It shows in a fight that the skill of the weapon in the hand is closed. The server has
 * taken the skill out of its slot, and Epic Fight draws nothing for an empty slot, so a player
 * would only miss the icon. What is drawn there instead is in {@link ClosedSkillView}.
 * <p>
 * "TAIL" is the last way out of the method: Epic Fight leaves earlier for a dead player, a
 * spectator and the screen on which its own icons are moved.
 */
@Mixin(value = BattleModeGui.class, remap = false)
public abstract class BattleModeGuiMixin {

    @Shadow
    private float getSliding(float partialTick) {
        throw new AssertionError("Mixin puts Epic Fight's own method here");
    }

    /** A Sorcerer's stamina bar also shows whether a dodge is left ({@link StaminaView}); a Human keeps Epic Fight's. */
    @Inject(method = "renderStaminaBar", at = @At("HEAD"), cancellable = true)
    private void sorcery$staminaBar(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo callback) {
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        if (StaminaView.draw(graphics, this.getSliding(partialTick), partialTick)) {
            callback.cancel();
        }
    }

    @Inject(method = "renderWeaponInnateSkill", at = @At("TAIL"))
    private void sorcery$closedWeaponSkill(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo callback) {
        // The icon's place, and its way in and out with the battle mode, are Epic Fight's own.
        Vec2i place = ClientConfig.getWeaponInnatePosition();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0.0F, this.getSliding(deltaTracker.getGameTimeDeltaPartialTick(false)), 0.0F);
        ClosedSkillView.drawWeaponSkill(graphics, place.x, place.y);
        pose.popPose();
    }
}
