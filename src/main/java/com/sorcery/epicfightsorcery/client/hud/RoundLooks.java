package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The round looks of the energy display (the author's ask of Dec 23: a round status that says
 * everything by itself, without the old values on a plate beside it): the fire in its ring, with
 * or without a number, the two rings with the fist, and the two arcs by the crosshair.
 * <p>
 * This class gives them their size and place and puts them on the screen; what they look like is
 * in {@link RoundPictures}.
 */
final class RoundLooks {
    private RoundLooks() {}

    static final UiSize RING = new UiSize(RoundPictures.RING_SIZE, RoundPictures.RING_SIZE);
    static final UiSize ARCS = new UiSize(RoundPictures.ARCS_WIDTH, RoundPictures.ARCS_HEIGHT);

    /** The outer pixels of a ring's picture are only light, so they may lie in the gap beside the hotbar. */
    private static final int LIGHT = 2;
    /** Vanilla's offhand slot is this high, its frame included. */
    private static final int OFFHAND_SLOT_HEIGHT = 24;

    /**
     * Left of the hotbar or of the offhand slot. On a screen too narrow for a ring beside the
     * offhand slot it stands on top of the slot instead.
     */
    static UiPlace.Corner ringPlace(UiSize screen, UiSize ring, boolean offhandSlotOnLeft) {
        int left = CeHudLayout.rightEdge(screen.width(), offhandSlotOnLeft) + LIGHT - ring.width();
        int bottom = CeHudLayout.bottomEdge(screen.height());
        if (offhandSlotOnLeft && left < CeHudLayout.SCREEN_MARGIN) {
            left = CeHudLayout.rightEdge(screen.width(), false) + LIGHT - ring.width();
            bottom = screen.height() - OFFHAND_SLOT_HEIGHT;
        }
        return new UiPlace.Corner(left, bottom - ring.height());
    }

    static void drawFire(GuiGraphics graphics, UiSize size) {
        show(graphics, RoundPictures.fire(EnergyStatus.now()));
    }

    static void drawFireWithNumber(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        show(graphics, RoundPictures.fire(status));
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
        show(graphics, RoundPictures.fist(EnergyStatus.now()));
    }

    /** The arcs are in the middle of the view, so they are there only while they are of use. */
    static void drawArcs(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        if (status.awake() || status.focus() > 0.0F) {
            show(graphics, RoundPictures.arcs(status));
        }
    }

    private static void show(GuiGraphics graphics, PixelGrid picture) {
        // drawManaged sends all the small rectangles to the graphics card at once.
        graphics.drawManaged(() -> picture.draw(graphics::fill, 0, 0));
    }
}
