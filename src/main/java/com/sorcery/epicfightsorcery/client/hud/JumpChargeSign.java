package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * "Charging" and a thin bar under the crosshair while he charges the cursed jump ({@link CursedJump}): he looks at the ledge he wants to reach, and the bar says how high he will come.
 * It turns pale when it is full, and it stops where his energy ends.
 */
public final class JumpChargeSign {
    private JumpChargeSign() {}

    /** A tester can take it away. */
    public static final ClientSwitch SHOWN = ClientSwitch.of("jumpcharge", "Jump charge", "The word and the bar at the crosshair while the cursed jump charges");

    private static final int UNDER = 14;
    private static final int LINE = 11;
    private static final int WIDTH = 50;
    private static final int HEIGHT = 2;

    private static final int WORD = 0xFFE6E0F0;
    private static final int BACK = 0xA0100A1E;
    private static final int CHARGE = 0xFF8648F0;
    private static final int FULL = 0xFFF6ECFF;

    static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "jump_charge"), JumpChargeSign::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker time) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch == null || minecraft.options.hideGui || !SHOWN.isOn() || !CursedJump.isCharging(patch)) {
            return;
        }
        Font font = minecraft.font;
        Component word = Component.translatable("hud.epicfight_sorcery.jump_charges");
        double charge = CursedJump.chargeShown(patch, time.getGameTimeDeltaPartialTick(false));
        int middle = CrosshairPlace.middle(graphics.guiWidth());
        int top = CrosshairPlace.middle(graphics.guiHeight()) + UNDER;
        int left = middle - WIDTH / 2;
        graphics.drawString(font, word, middle - font.width(word) / 2, top, WORD);
        graphics.fill(left - 1, top + LINE - 1, left + WIDTH + 1, top + LINE + HEIGHT + 1, BACK);
        graphics.fill(left, top + LINE, left + (int) Math.round(WIDTH * charge), top + LINE + HEIGHT, charge >= 1.0 ? FULL : CHARGE);
    }
}
