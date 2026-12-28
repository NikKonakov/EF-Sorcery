package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.fx.BlackFlashView;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.energy.focus.FocusCue;
import com.sorcery.epicfightsorcery.energy.focus.FocusSigns;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * A small ring round the crosshair while the energy key can open the next part of the special he is in ({@link FocusCue}). Without
 * it a player presses the key during a special, sees that the Focus is not spent and that nothing follows, and cannot know when a
 * press would count. It lies where he looks in a fight, because the moment is too short to look down at the Focus display. When
 * the key gives nothing any more it is gone at once, like the Zone's arrows.
 * <p>
 * The Zone's arrows lie on the same pixels of the diagonals. The two are never there together: the arrows come out of his guard,
 * the ring out of a leap that has landed.
 * <p>
 * In the dark picture of a Black Flash it is gone: that one is black, red and white, and it comes only when he has called the Focus already.
 */
public final class FocusCueSign {
    private FocusCueSign() {}

    /** A tester can take the ring away to see a special without it. */
    public static final ClientSwitch SHOWN = ClientSwitch.of("focuscue", "Energy ring", "The ring at the crosshair while the energy key opens the next leap");
    /** The same ring says for a moment how much Focus was missing for a part of a special that did not come. The display of the Focus shows it with it. */
    public static final ClientSwitch TOO_LITTLE = ClientSwitch.of("focusshort", "Too little Focus",
        "A part of a special did not come for want of Focus: the ring at the crosshair and the Focus itself show the missing piece");

    static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "focus_cue"), FocusCueSign::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker time) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || BlackFlashView.isGrey()) {
            return;
        }
        FocusSigns signs = minecraft.player.getData(SorceryAttachments.FOCUS_SIGNS);
        long now = Util.getMillis();
        boolean calm = minecraft.options.hideLightningFlash().get();
        int middleX = CrosshairPlace.middle(graphics.guiWidth());
        int middleY = CrosshairPlace.middle(graphics.guiHeight());
        float needed = TOO_LITTLE.isOn() ? signs.neededAMomentAgo(now) : 0.0F;
        if (needed > 0.0F) {
            graphics.drawManaged(() -> FocusCueRing.paintTooLittle(graphics::fill, middleX, middleY, signs.partThatWasThere(), calm ? 0.0F : signs.secondsShort(now)));
            return;
        }
        FocusCue cue = signs.cue();
        if (cue == FocusCue.NONE || !SHOWN.isOn()) {
            return;
        }
        boolean fresh = signs.isCueFresh(now) && !calm;
        graphics.drawManaged(() -> FocusCueRing.paint(graphics::fill, middleX, middleY, cue, fresh));
    }
}
