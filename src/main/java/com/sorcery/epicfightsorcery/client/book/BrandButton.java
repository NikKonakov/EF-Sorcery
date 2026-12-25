package com.sorcery.epicfightsorcery.client.book;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** The step that calls the player: the burned palm on its tile, which opens the window of the styles. */
final class BrandButton extends AbstractButton {

    /** What answers to the mouse is the tile and the name under it, as for every step of the diagram. */
    private static final int WIDTH = 44;
    private static final int ABOVE = 12;
    private static final int BELOW = 23;

    private final int middleX;
    private final int middleY;
    private final Runnable action;

    /** @param middleX the middle of the step's tile on the screen */
    BrandButton(int middleX, int middleY, Component name, Runnable action) {
        super(middleX - WIDTH / 2, middleY - ABOVE, WIDTH, ABOVE + BELOW, name);
        this.middleX = middleX;
        this.middleY = middleY;
        this.action = action;
    }

    @Override
    public void onPress() {
        this.action.run();
    }

    /** For the page, before it draws the lines of the diagram. */
    void drawCircles(GuiGraphics graphics) {
        graphics.drawManaged(() -> BrandMark.drawCircles(graphics::fill, this.middleX, this.middleY, Util.getMillis()));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.drawManaged(() -> BrandMark.drawPalm(graphics::fill, this.middleX, this.middleY, this.isHoveredOrFocused(),
                Util.getMillis()));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
