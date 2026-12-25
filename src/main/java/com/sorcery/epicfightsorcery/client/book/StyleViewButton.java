package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * One of the small buttons at the top of the Style page: Steps shows the diagram, Moves the guide to
 * the moves, Styles opens the window where the style is changed. The author picked this place for the
 * guide out of three on Dec 24. A button can hang in a chain; whoever makes it also sets it inactive.
 */
final class StyleViewButton extends AbstractButton {

    static final int HEIGHT = 13;
    private static final int SPACE = 10;
    private static final int SOLID = 0xFF000000;

    private final boolean open;
    /** The colour of the page. */
    private final UiAccent accent;
    /** The chain on the button at this moment, or null when there is none. */
    private final Supplier<ChainMotion> chain;
    private final Runnable action;

    /** @param open true for the button whose view is on the page now */
    StyleViewButton(Font font, int x, int y, Component name, boolean open, UiAccent accent, Runnable action) {
        this(font, x, y, name, open, accent, () -> null, action);
    }

    StyleViewButton(Font font, int x, int y, Component name, boolean open, UiAccent accent, Supplier<ChainMotion> chain, Runnable action) {
        super(x, y, widthOf(font, name), HEIGHT, name);
        this.open = open;
        this.accent = accent;
        this.chain = chain;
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
        UiAccent accent = this.accent;
        boolean lit = this.active && this.isHoveredOrFocused();
        int right = this.getX() + this.getWidth();
        int bottom = this.getY() + HEIGHT;
        graphics.fill(this.getX(), this.getY(), right, bottom, SOLID | (this.open || lit ? accent.base() : accent.dark()));
        graphics.fill(this.getX() + 1, this.getY() + 1, right - 1, bottom - 1, this.open ? SOLID | accent.deep() : UiTheme.HINT);
        int color = this.open ? BookColors.GOLD : lit ? BookColors.TEXT : this.active ? BookColors.TEXT_DIM : UiTheme.TEXT_OFF;
        graphics.drawString(Minecraft.getInstance().font, this.getMessage(), this.getX() + SPACE / 2, this.getY() + 3, color, false);
        ChainMotion motion = this.chain.get();
        if (motion != null) {
            graphics.drawManaged(() -> ButtonChain.draw(graphics::fill, this.getX(), this.getY(), this.getWidth(), HEIGHT, motion));
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
