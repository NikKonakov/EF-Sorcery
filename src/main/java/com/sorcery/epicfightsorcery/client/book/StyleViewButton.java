package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * One of the two small buttons at the top of the Style page: Steps shows the diagram, Moves the
 * guide to the moves. The author picked this place for the guide out of three on Dec 24.
 */
final class StyleViewButton extends AbstractButton {

    static final int HEIGHT = 13;
    private static final int SPACE = 10;
    private static final int SOLID = 0xFF000000;

    private final boolean open;
    private final Runnable action;

    /** @param open true for the button whose view is on the page now */
    StyleViewButton(Font font, int x, int y, Component name, boolean open, Runnable action) {
        super(x, y, widthOf(font, name), HEIGHT, name);
        this.open = open;
        this.action = action;
    }

    static int widthOf(Font font, Component name) {
        return font.width(name) + SPACE;
    }

    @Override
    public void onPress() {
        this.action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        UiAccent accent = BookTab.STYLE.accent();
        boolean lit = this.isHoveredOrFocused();
        int right = this.getX() + this.getWidth();
        int bottom = this.getY() + HEIGHT;
        graphics.fill(this.getX(), this.getY(), right, bottom, SOLID | (this.open || lit ? accent.base() : accent.dark()));
        graphics.fill(this.getX() + 1, this.getY() + 1, right - 1, bottom - 1, this.open ? SOLID | accent.deep() : UiTheme.HINT);
        int color = this.open ? BookColors.GOLD : lit ? BookColors.TEXT : BookColors.TEXT_DIM;
        graphics.drawString(Minecraft.getInstance().font, this.getMessage(), this.getX() + SPACE / 2, this.getY() + 3, color, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
