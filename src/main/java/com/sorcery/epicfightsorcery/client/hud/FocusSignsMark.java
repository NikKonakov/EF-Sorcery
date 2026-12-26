package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

/**
 * The one sign of the Focus that no look of the display has a picture for: the glowing edge while attack
 * and defence are mixed (the new rules of the Focus, Dec 25). It is drawn over whichever look the player
 * chose, as four golden corners of the display, so every look tells it the same way.
 * <p>
 * The other signs need no picture of their own. A gain makes every look bright for a moment, and what the
 * next blow takes is the golden share each look already has; {@link EnergyStatus} switches both.
 */
final class FocusSignsMark {
    private FocusSignsMark() {}

    /** Tunes how long each leg of a corner is, in pixels of the interface. */
    static final int LEG = 4;
    /** Tunes how fast the corners breathe: one breath in this many milliseconds. */
    static final long BREATH_MILLIS = 900L;

    /** A look with the sign drawn over it. */
    static UiBuilder.Painter over(UiBuilder.Painter look) {
        return (graphics, size) -> {
            look.draw(graphics, size);
            draw(graphics, size);
        };
    }

    private static void draw(GuiGraphics graphics, UiSize size) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        long millis = Util.getMillis();
        if (player == null || !player.getData(SorceryAttachments.FOCUS_SIGNS).isMixing(millis)) {
            return;
        }
        int color = color(millis, minecraft.options.hideLightningFlash().get());
        graphics.drawManaged(() -> corners(graphics::fill, size.width(), size.height(), color));
    }

    /**
     * Gold that breathes between half and full strength. A player who turned flashes off gets a steady one.
     *
     * @return the colour as 0xAARRGGBB
     */
    static int color(long millis, boolean calm) {
        float breath = calm ? 0.75F : 0.75F + 0.25F * (float) Math.sin(millis % BREATH_MILLIS / (double) BREATH_MILLIS * 2.0 * Math.PI);
        int alpha = Math.round(255.0F * breath);
        return alpha << 24 | GateArt.GOLD & 0x00FFFFFF;
    }

    /** Four corners, one pixel thick, inside a box of the given size. Nothing for a box too small to have them. */
    static void corners(Canvas canvas, int width, int height, int color) {
        if (width < 2 * LEG || height < 2 * LEG) {
            return;
        }
        for (int corner = 0; corner < 4; corner++) {
            boolean right = corner % 2 == 1;
            boolean bottom = corner >= 2;
            int x = right ? width - LEG : 0;
            int y = bottom ? height - 1 : 0;
            canvas.fill(x, y, x + LEG, y + 1, color);
            int legX = right ? width - 1 : 0;
            int legY = bottom ? height - LEG : 1;
            canvas.fill(legX, legY, legX + 1, legY + LEG - 1, color);
        }
    }
}
