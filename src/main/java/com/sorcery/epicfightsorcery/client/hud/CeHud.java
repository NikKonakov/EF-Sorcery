package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiElement;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The energy display left of the hotbar: the cursed energy a Sorcerer holds, and the Focus, the
 * part already charged for the next hit (design doc section 11, roadmap step 2.5). Holding the
 * Charge key moves cursed energy into the Focus, and a hit spends it. A Human has no display.
 * <p>
 * It is one element of the interface with several looks, and the player switches them on the F7
 * screen. This class declares them. The gates are in {@link GateLooks}, the one with everything round
 * the eye in {@link EyeLook}, the round looks in {@link RoundLooks}, the two plain bars in {@link PlainLook}.
 * No look writes the Focus as a number: its fill shows it, and the exact percent is in the test panel on F7.
 * <p>
 * The client only draws. What a look shows comes from {@link EnergyStatus}.
 */
public final class CeHud {
    private CeHud() {}

    /** The display itself, once it is declared. */
    private static UiElement display;

    /**
     * Puts the display into the interface. {@link UiBuilder} makes it movable; its usual place is
     * left of the hotbar ({@link CeHudLayout}). "Above the hotbar layer" means: drawn right after
     * the hotbar, so it is part of the same picture and other mods can place theirs around it.
     * <p>
     * The looks stand here in the order the arrows go through them. A new one is one more line;
     * it reads what it shows from {@link EnergyStatus}. Each is wrapped in {@link FocusSignsMark#over},
     * which draws the one sign of the Focus that is the same in every look.
     */
    static void register() {
        display = UiBuilder.element("bars")
            .name("ui.epicfight_sorcery.bars")
            .look("gate_round", "ui.epicfight_sorcery.bars.look.gate_round",
                screen -> GateLooks.sizeFor(room(screen), GateLooks.ROUND_SMALLEST, GateLooks.ROUND_WIDTH, GateLooks.ROUND_HEIGHT),
                FocusSignsMark.over(GateLooks::drawRound))
            .look("eye", "ui.epicfight_sorcery.bars.look.eye",
                screen -> GateLooks.sizeFor(room(screen), EyeLook.WIDTH, EyeLook.WIDTH, EyeLook.HEIGHT), FocusSignsMark.over(EyeLook::draw))
            .look("gate_wide", "ui.epicfight_sorcery.bars.look.gate_wide",
                screen -> GateLooks.sizeFor(room(screen), GateLooks.WIDE_WIDTH, GateLooks.WIDE_WIDTH, GateLooks.GATE_HEIGHT), FocusSignsMark.over(GateLooks::drawWide))
            .look("gate_low", "ui.epicfight_sorcery.bars.look.gate_low",
                screen -> GateLooks.lowSizeFor(room(screen)), FocusSignsMark.over(GateLooks::drawLow))
            .look("ring_fire", "ui.epicfight_sorcery.bars.look.ring_fire", screen -> RoundLooks.RING, FocusSignsMark.over(RoundLooks::drawFire))
            // There was a fire ring with the energy as a number; whoever had chosen it gets this one.
            .formerLook("ring_fire_number", "ring_fire")
            .look("ring_fist", "ui.epicfight_sorcery.bars.look.ring_fist", screen -> RoundLooks.RING, FocusSignsMark.over(RoundLooks::drawFist))
            // The only one that stands somewhere else: round the crosshair.
            .look("arcs", "ui.epicfight_sorcery.bars.look.arcs", screen -> RoundLooks.ARCS, UiPlace.middle(0.5F), FocusSignsMark.over(RoundLooks::drawArcs))
            .look("plain", "ui.epicfight_sorcery.bars.look.plain", screen -> PlainLook.sizeFor(room(screen)), FocusSignsMark.over(PlainLook::draw))
            // Every look keeps its right and bottom edges next to the hotbar, whatever its size.
            .place((screen, element) -> CeHudLayout.place(screen, element, offhandSlotOnLeft()))
            .shownWhen(CeHud::isShown)
            .above(VanillaGuiLayers.HOTBAR)
            .register();
    }

    private static boolean isShown() {
        LocalPlayer player = Minecraft.getInstance().player;
        // A spectator has no hotbar to stand next to.
        return !player.isSpectator() && SorceryPlayers.view(player).isSorcerer();
    }

    /**
     * How wide a look can be on this screen: up to the hotbar or the offhand slot, or the whole
     * screen once the player has moved the display away from there.
     */
    private static int room(UiSize screen) {
        return display.isMoved() ? screen.width() : CeHudLayout.room(screen.width(), offhandSlotOnLeft());
    }

    /**
     * Vanilla draws the offhand slot on the side opposite the main hand, and only while
     * something is in the offhand. It is on the left only for a right-handed player.
     */
    private static boolean offhandSlotOnLeft() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getMainArm() == HumanoidArm.RIGHT && !player.getOffhandItem().isEmpty();
    }
}
