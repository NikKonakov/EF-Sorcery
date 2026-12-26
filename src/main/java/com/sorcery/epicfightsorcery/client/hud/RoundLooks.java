package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The round looks of the energy display (the author's ask of Dec 23: a round status that says
 * everything by itself, without the old values on a plate beside it): the fire in its ring,
 * the two rings with the fist, and the two arcs by the crosshair.
 * <p>
 * This class gives them their size and puts them on the screen; what they look like is
 * in {@link RoundPictures}.
 */
final class RoundLooks {
    private RoundLooks() {}

    /** A ring and the plate under it. */
    static final UiSize RING = new UiSize(RoundPictures.RING_SIZE, RoundPictures.PLATE_BOTTOM + 1);
    static final UiSize ARCS = new UiSize(RoundPictures.ARCS_WIDTH, RoundPictures.ARCS_HEIGHT);

    /** The lowest metal of a ring without a plate, below its middle: what hangs from the ring hangs this far lower from the plate. */
    private static final int RING_FOOT = 19;

    static void drawFire(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        drawRing(graphics, RoundPictures.fire(status), status);
    }

    static void drawFist(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        drawRing(graphics, RoundPictures.fist(status), status);
    }

    /** The arcs are in the middle of the view, so they are there only while they are of use. */
    static void drawArcs(GuiGraphics graphics, UiSize size) {
        EnergyStatus status = EnergyStatus.now();
        if (status.awake() || status.focus() > 0.0F) {
            show(graphics, RoundPictures.arcs(status));
        }
    }

    /** A ring, what stands on its frame and hangs under its plate at the player's step of the style, and the plate itself. */
    private static void drawRing(GuiGraphics graphics, PixelGrid ring, EnergyStatus status) {
        show(graphics, ring);
        int middle = RoundPictures.RING_SIZE / 2;
        GateFrame.style(graphics, GateFrame.RING_BODY, status.growth(), middle, middle, status.calm());
        GateFrame.style(graphics, GateFrame.RING_TAIL, status.growth(), middle, RoundPictures.PLATE_BOTTOM - RING_FOOT, status.calm());
        graphics.drawManaged(() -> RoundPictures.plate(graphics::fill, status));
    }

    private static void show(GuiGraphics graphics, PixelGrid picture) {
        // drawManaged sends all the small rectangles to the graphics card at once.
        graphics.drawManaged(() -> picture.draw(graphics::fill, 0, 0));
    }
}
