package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.defense.ZoneReady;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Four small arrows that point away from the crosshair as long as the special key gives the Zone. The moment is
 * too short to look down at the slot, which says the same. They are the arrows in the corners of the Zone's icon: away from him, to all
 * sides. The parry's sparks fly in the world, these lie flat on the screen. When the key gives nothing any more they are gone at once.
 */
public final class ZoneArrows {
    private ZoneArrows() {}

    /** A tester can take the arrows away to see a blow without them. */
    public static final ClientSwitch SHOWN = ClientSwitch.of("zonesign", "Zone sign", "The arrows at the crosshair while the special key gives the Zone");

    /** How long an arrow is, in pixels of the interface. */
    static final int LENGTH = 4;
    /** Pixels from the crosshair's middle to the tips, in the ticks after the blow; the last one stays. */
    private static final int[] TIPS = {8, 11, 12};
    /** The farthest pixel from the middle, with the dark edge. The arcs around the crosshair begin at 35. */
    static final int REACH = 13;
    private static final double WHITE_TICKS = 2.0;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int OPAQUE = 0xFF000000;

    /** The game's crosshair is 15 wide, and its middle is the eighth pixel. */
    private static final int CROSSHAIR = 15;

    static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "zone_arrows"), ZoneArrows::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker time) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayerPatch patch = EpicFightCapabilities.getEntityPatch(minecraft.player, LocalPlayerPatch.class);
        if (patch == null || minecraft.options.hideGui || !SHOWN.isOn()) {
            return;
        }
        ZoneReady.of(patch, time.getGameTimeDeltaPartialTick(false)).filter(ZoneReady::isThere).ifPresent(zone -> {
            UiAccent accent = StyleDodgeSkill.styleOf(patch).map(UiAccent::of).orElse(UiAccent.BASE);
            int middleX = (graphics.guiWidth() - CROSSHAIR) / 2 + CROSSHAIR / 2;
            int middleY = (graphics.guiHeight() - CROSSHAIR) / 2 + CROSSHAIR / 2;
            boolean calm = minecraft.options.hideLightningFlash().get();
            graphics.drawManaged(() -> paint(graphics::fill, middleX, middleY, zone.since(), accent, calm));
        });
    }

    /**
     * @param since ticks since the blow
     * @param calm  the player wants no flashes: no white, and no movement
     */
    static void paint(Canvas canvas, int middleX, int middleY, double since, UiAccent accent, boolean calm) {
        int tip = TIPS[calm ? TIPS.length - 1 : Math.min(TIPS.length - 1, (int) since)];
        int color = !calm && since < WHITE_TICKS ? WHITE : OPAQUE | accent.light();
        for (int right = -1; right <= 1; right += 2) {
            for (int down = -1; down <= 1; down += 2) {
                // First everything one pixel larger, then the arrow on it.
                arrow(canvas, middleX, middleY, right, down, tip + 1, LENGTH + 3, OPAQUE | accent.deep());
                arrow(canvas, middleX, middleY, right, down, tip, LENGTH, color);
            }
        }
    }

    /** A corner filled with color: its longest row is the outer one, and each row further in is one shorter. */
    private static void arrow(Canvas canvas, int middleX, int middleY, int right, int down, int tip, int length, int color) {
        for (int row = 0; row < length; row++) {
            int y = middleY + down * (tip - row);
            int outer = middleX + right * tip;
            int inner = outer - right * (length - row - 1);
            canvas.fill(Math.min(outer, inner), y, Math.max(outer, inner) + 1, y + 1, color);
        }
    }
}
