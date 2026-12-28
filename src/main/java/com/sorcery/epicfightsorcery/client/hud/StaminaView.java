package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.SpecialSlotIcon;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.combat.defense.DodgesLeft;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.lang.ref.WeakReference;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.utils.math.Vec2i;
import yesman.epicfight.client.gui.screen.config.HUDLocationsScreen;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Reads the stamina and the dodges of the player at this computer and draws them in the place of Epic Fight's bar:
 * {@link StaminaBar} in its {@link StaminaFrame}, with {@link DodgeMarks} on the plate.
 * The mixin {@code BattleModeGuiMixin} asks it each frame. Where the bar stands is still Epic Fight's setting.
 */
public final class StaminaView {
    private StaminaView() {}

    /** How far below its set place Epic Fight draws the bar in battle mode ({@code BattleModeGui}); outside of it, much farther. */
    static final int LOWER = 4;

    /** Sees from the number alone that a move took a piece, as the energy display does for the Focus. */
    private static final EnergyMotion MOTION = new EnergyMotion();
    private static final DodgeMarks.Motion DODGES = new DodgeMarks.Motion();
    private static final Growth.News STYLE = new Growth.News();
    /** Whose dodges {@link #DODGES} has seen, and in which style. */
    private static WeakReference<Player> seen = new WeakReference<>(null);
    private static FightingStyle seenStyle;
    /** Whose step {@link #STYLE} has seen. */
    private static WeakReference<Player> seenStep = new WeakReference<>(null);

    /**
     * @param lower       how far below its place Epic Fight slides the bar in this frame
     * @param partialTick how far this frame is into the current tick, 0 to 1
     * @return false when this frame is Epic Fight's: for a Human, and wherever it draws no bar itself
     */
    public static boolean draw(GuiGraphics graphics, float lower, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch == null || !patch.getOriginal().isAlive() || patch.getOriginal().isSpectator()
                || minecraft.screen instanceof HUDLocationsScreen || !SorceryPlayers.isSorcerer(patch.getOriginal())
                // A server config has no values for a moment while a world is joined.
                || !SorceryConfig.SPEC.isLoaded() || patch.getMaxStamina() <= 0.0F) {
            return false;
        }
        long millis = Util.getMillis();
        boolean calm = minecraft.options.hideLightningFlash().get();
        float share = CeHudLayout.fraction(patch.getStamina(), patch.getMaxStamina());
        float price = CeHudLayout.fraction(StyleDodgeSkill.dodgePrice(patch), patch.getMaxStamina());
        DodgeMarks marks = marks(patch, share >= price, partialTick, calm, millis);
        Growth.Rung step = step(patch.getOriginal(), millis);

        UiSize screen = new UiSize(graphics.guiWidth(), graphics.guiHeight());
        Vec2i set = ClientConfig.getStaminaPosition();
        int hotbarEnds = EmptySlotCell.rightOfHotbar(screen);
        Vec2i special = ClientConfig.getWeaponInnatePosition();
        // Epic Fight slides both by the same way, so how far that is at the moment makes no difference between them.
        StaminaPlace place = marks == null ? StaminaPlace.barOn(screen, set.x, set.y + LOWER, hotbarEnds)
            : StaminaPlace.on(screen, set.x, set.y + LOWER, hotbarEnds, StaminaFrame.plateWidth(marks), SpecialSlotIcon.room(special.x, special.y + LOWER));
        StaminaBar bar = new StaminaBar(place.width(), share, price, MOTION.update(share, millis), calm);
        // In a fight it is always there, for it says whether he can move now. Outside of one only while something is missing.
        if (patch.isEpicFightMode() || bar.isNews() || marks != null && !marks.allBack()) {
            graphics.pose().pushPose();
            graphics.pose().translate(place.left(), set.y + lower, 0.0F);
            StaminaFrame.draw(graphics, place, bar, marks, step, calm);
            graphics.pose().popPose();
        }
        return true;
    }

    private static Growth.Rung step(Player player, long millis) {
        if (seenStep.get() != player) {
            seenStep = new WeakReference<>(player);
            STYLE.forget();
        }
        return STYLE.update(Growth.stylePlace(SorceryPlayers.view(player).styleStep()), millis);
    }

    /** Null with a weapon in hand: Epic Fight's Step has no count. */
    private static DodgeMarks marks(LocalPlayerPatch patch, boolean enough, float partialTick, boolean calm, long millis) {
        FightingStyle style = StyleDodgeSkill.styleOf(patch).orElse(null);
        if (seen.get() != patch.getOriginal() || seenStyle != style) {
            seen = new WeakReference<>(patch.getOriginal());
            seenStyle = style;
            DODGES.forget();
        }
        DodgesLeft dodges = DodgesLeft.of(patch, partialTick).orElse(null);
        if (style == null || dodges == null) {
            return null;
        }
        DodgesLeft.Coming dash = DodgesLeft.dashOf(patch, partialTick).orElse(new DodgesLeft.Coming(DodgeMarks.NO_DASH, 0.0F));
        return new DodgeMarks(dodges.left(), dodges.most(), dodges.next().done(), dodges.together(), dodges.next().seconds(), dash.done(), dash.seconds(), enough,
            UiAccent.of(style), DODGES.update(dodges.left(), dash.done(), calm, millis));
    }
}
