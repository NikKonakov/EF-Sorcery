package com.sorcery.epicfightsorcery.client.ui;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * The button of the mod's screens, with a sign or with a text, in the look of {@link UiTheme}.
 * <p>
 * It asks every frame what it shows and whether it can be pressed. So a button that switches
 * something says what it does now, and a screen has nothing to keep up to date. A button with a
 * sign says in words what it does when the mouse rests on it; the narrator reads the same words.
 */
public final class UiButton extends AbstractButton {

    /** Tunes the size of a button with a sign: large enough to hit without aiming. */
    public static final int SIZE = 20;

    private final Supplier<UiIcon> icon;
    private final Supplier<Component> words;
    private final BooleanSupplier enabled;
    private final Runnable action;
    private boolean hintShown = true;
    private String hintText = "";

    private UiButton(int width, Supplier<UiIcon> icon, Supplier<Component> words, BooleanSupplier enabled, Runnable action) {
        super(0, 0, width, SIZE, words.get());
        this.icon = icon;
        this.words = words;
        this.enabled = enabled;
        this.action = action;
        this.update();
    }

    /**
     * A square button with a sign.
     *
     * @param hint what pressing it does, in a few words
     */
    public static UiButton icon(Supplier<UiIcon> icon, Supplier<Component> hint, BooleanSupplier enabled, Runnable action) {
        return new UiButton(SIZE, icon, hint, enabled, action);
    }

    /**
     * The same without the hint on the cursor, which only the narrator reads: for a sign whose
     * effect is written right beside it, where the hint would cover those words.
     */
    public static UiButton iconBesideText(Supplier<UiIcon> icon, Supplier<Component> hint, Runnable action) {
        UiButton button = icon(icon, hint, () -> true, action);
        button.hintShown = false;
        button.setTooltip(null);
        return button;
    }

    /** A button with a text on it. */
    public static UiButton text(int width, Supplier<Component> text, BooleanSupplier enabled, Runnable action) {
        return new UiButton(width, null, text, enabled, action);
    }

    /** Asks again what it shows and whether it can be pressed. */
    public void update() {
        this.active = this.enabled.getAsBoolean();
        Component now = this.words.get();
        this.setMessage(now);
        // A new hint only when the words changed, not one every frame.
        if (this.icon != null && this.hintShown && !now.getString().equals(this.hintText)) {
            this.hintText = now.getString();
            this.setTooltip(Tooltip.create(now));
        }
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
        int color = UiTheme.onButton(this.active, lit);
        if (this.icon != null) {
            this.icon.get().draw(graphics, this.getX() + (this.getWidth() - UiIcon.SIZE) / 2,
                this.getY() + (this.getHeight() - UiIcon.SIZE) / 2, color);
        } else {
            Font font = minecraft.font;
            graphics.drawString(font, this.getMessage(), this.getX() + (this.getWidth() - font.width(this.getMessage())) / 2,
                this.getY() + (this.getHeight() - 8) / 2, color, false);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
