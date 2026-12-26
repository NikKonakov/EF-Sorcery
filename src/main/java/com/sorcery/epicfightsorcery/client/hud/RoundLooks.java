package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The round looks of the energy display (the author's ask of Dec 23: a round status that says
 * everything by itself, without the old values on a plate beside it): the fire in its ring, with
 * or without a number, the two rings with the fist, and the two arcs by the crosshair.
 * <p>
 * This class gives them their size and puts them on the screen; what they look like is
 * in {@link RoundPictures}.
 */
final class RoundLooks {
    private RoundLooks() {}

    static final UiSize RING = new UiSize(RoundPictures.RING_SIZE, RoundPictures.RING_SIZE);
    static final UiSize ARCS = new UiSize(RoundPictures.ARCS_WIDTH, RoundPictures.ARCS_HEIGHT);

    static void drawFire(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        show(graphics, RoundPictures.fire(status));
        ornaments(graphics, status);
    }

    static void drawFireWithNumber(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        show(graphics, RoundPictures.fire(status));
        ornaments(graphics, status);
        Font font = Minecraft.getInstance().font;
        String energy = Integer.toString(CeHudLayout.wholeNumber(status.energy()));
        // The font counts one free pixel behind the last letter.
        int left = Math.round((size.width() - (font.width(energy) - 1)) / 2.0F);
        int top = size.height() / 2 + 1;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx != 0 || dy != 0) {
                    graphics.drawString(font, energy, left + dx, top + dy, GateArt.DARK, false);
                }
            }
        }
        graphics.drawString(font, energy, left, top, GateArt.WHITE, false);
    }

    static void drawFist(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        show(graphics, RoundPictures.fist(status));
        ornaments(graphics, status);
    }

    /** The arcs are in the middle of the view, so they are there only while they are of use. */
    static void drawArcs(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        if (status.awake() || status.focus() > 0.0F) {
            show(graphics, RoundPictures.arcs(status));
        }
    }

    /** What stands on the ring's frame at the player's step of the style; the metal itself is in the picture. */
    private static void ornaments(GuiGraphics graphics, EnergyStatus status) {
        GateFrame.style(graphics, GateFrame.RING_ORNAMENTS, status.growth(), RING.width() / 2, RING.height() / 2, status.calm());
    }

    private static void show(GuiGraphics graphics, PixelGrid picture) {
        // drawManaged sends all the small rectangles to the graphics card at once.
        graphics.drawManaged(() -> picture.draw(graphics::fill, 0, 0));
    }
}
