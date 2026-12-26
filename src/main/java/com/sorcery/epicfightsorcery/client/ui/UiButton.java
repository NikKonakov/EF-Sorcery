package com.sorcery.epicfightsorcery.client.ui;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * The button of the mod's screens, with a text, in the look of {@link UiTheme}. It asks every frame
 * what it says and whether it can be pressed, so a screen has nothing to keep up to date. The
 * small buttons with a sign, on the parts of the interface, are {@link PartButton}s.
 */
public final class UiButton extends AbstractButton {

    /** Tunes how high a button is: large enough to hit without aiming. */
    public static final int SIZE = 20;

    private final Supplier<Component> words;
    private final BooleanSupplier enabled;
    private final Runnable action;

    private UiButton(int width, Supplier<Component> words, BooleanSupplier enabled, Runnable action) {
        super(0, 0, width, SIZE, words.get());
        this.words = words;
        this.enabled = enabled;
        this.action = action;
        this.update();
    }

    /** A button with a text on it. */
    public static UiButton text(int width, Supplier<Component> text, BooleanSupplier enabled, Runnable action) {
        return new UiButton(width, text, enabled, action);
    }

    /** Asks again what it says and whether it can be pressed. */
    public void update() {
        this.active = this.enabled.getAsBoolean();
        this.setMessage(this.words.get());
    }

    @Override
    public void onPress() {
        this.action.run();
        this.update();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.update();
        Minecraft minecraft = Minecraft.getInstance();
        // A button clicked with the mouse keeps the keyboard's focus. It is lit up for that only
        // while the player uses the keyboard, or the last pressed button would look pressed.
        boolean lit = this.isHovered() || this.isFocused() && minecraft.getLastInputType().isKeyboard();
        UiTheme.button(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.active, lit);
        Font font = minecraft.font;
        graphics.drawString(font, this.getMessage(), this.getX() + (this.getWidth() - font.width(this.getMessage())) / 2,
            this.getY() + (this.getHeight() - 8) / 2, UiTheme.onButton(this.active, lit), false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
