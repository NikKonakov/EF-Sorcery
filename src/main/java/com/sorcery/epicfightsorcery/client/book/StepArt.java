package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.progress.book.StepNode;
import net.minecraft.client.gui.GuiGraphics;

/** What a step and an open or closed way to it look like, the same on every page that has them. */
final class StepArt {

    /** Pixels per second that light travels along a way. */
    static final double SPARK_SPEED = 22.0;

    /** The pane of a step at its middle. Behind the one the player is working on breathes a slow golden light. */
    static void pane(GuiGraphics graphics, StepNode.State state, int x, int y, boolean hovered, long now) {
        if (state == StepNode.State.NEXT) {
            double breath = 0.5 - 0.5 * Math.cos(now % 2600 / 2600.0 * 2.0 * Math.PI);
            BookPictures.paneGlow(graphics, x, y, (float) (0.4 + 0.6 * breath));
        }
        BookPictures.pane(graphics, x, y, state, hovered);
    }

    /** The drawing of a pane has its middle a pixel higher than its tile, and the icon stands in the middle of the drawing. */
    static final int PANE_MIDDLE = -1;

    static void icon(GuiGraphics graphics, PixelIcon icon, StepNode.State state, int x, int y) {
        icon.draw(graphics, x - icon.width() / 2, y + PANE_MIDDLE - icon.height() / 2, StepHint.colorOf(state));
    }

    /** To the next step: golden dashes that run towards it. */
    static void wayToNext(GuiGraphics graphics, Diagram.Link link, long now) {
        long run = (long) (now / 1000.0 * SPARK_SPEED * 0.6);
        for (int i = 0; i < link.length(); i++) {
            int x = link.x()[i];
            int y = link.y()[i];
            boolean dash = Math.floorMod(i - run, 9L) < 5;
            if (dash) {
                graphics.fill(x - 1, y - 1, x + 2, y + 2, 0x28000000 | BookColors.GOLD & 0xFFFFFF);
            }
            graphics.fill(x, y, x + 1, y + 1, dash ? BookColors.GOLD : 0x50000000 | BookColors.GOLD & 0xFFFFFF);
        }
    }

    /** To a locked step: only dots. */
    static void wayToLocked(GuiGraphics graphics, Diagram.Link link) {
        for (int i = 0; i < link.length(); i++) {
            if (i % 5 < 2) {
                graphics.fill(link.x()[i], link.y()[i], link.x()[i] + 1, link.y()[i] + 1, BookColors.LINK_CLOSED);
            }
        }
    }

    private StepArt() {
    }
}
