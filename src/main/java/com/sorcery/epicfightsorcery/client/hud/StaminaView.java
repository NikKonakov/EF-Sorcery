package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.defense.StyleDodgeSkill;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import yesman.epicfight.api.utils.math.Vec2i;
import yesman.epicfight.client.gui.screen.config.HUDLocationsScreen;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Reads the stamina of the player at this computer and draws {@link StaminaBar} in the place of Epic Fight's bar.
 * The mixin {@code BattleModeGuiMixin} asks it each frame. Where the bar stands is still Epic Fight's setting.
 */
public final class StaminaView {
    private StaminaView() {}

    /** Sees from the number alone that a move took a piece, as the energy display does for the Focus. */
    private static final EnergyMotion MOTION = new EnergyMotion();

    /**
     * @param lower how far below its place Epic Fight slides the bar in this frame
     * @return false when this frame is Epic Fight's: for a Human, and wherever it draws no bar itself
     */
    public static boolean draw(GuiGraphics graphics, float lower) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch == null || !patch.getOriginal().isAlive() || patch.getOriginal().isSpectator()
                || minecraft.screen instanceof HUDLocationsScreen || !SorceryPlayers.isSorcerer(patch.getOriginal())
                // A server config has no values for a moment while a world is joined.
                || !SorceryConfig.SPEC.isLoaded() || patch.getMaxStamina() <= 0.0F) {
            return false;
        }
        float share = CeHudLayout.fraction(patch.getStamina(), patch.getMaxStamina());
        StaminaBar bar = new StaminaBar(share, CeHudLayout.fraction(StyleDodgeSkill.dodgePrice(patch), patch.getMaxStamina()),
            StyleDodgeSkill.isResting(patch), MOTION.update(share, Util.getMillis()), minecraft.options.hideLightningFlash().get());
        if (bar.isSeen()) {
            Vec2i place = ClientConfig.getStaminaPosition();
            graphics.pose().pushPose();
            graphics.pose().translate(place.x, place.y + lower, 0.0F);
            graphics.drawManaged(() -> bar.draw(graphics::fill));
            graphics.pose().popPose();
        }
        return true;
    }
}
