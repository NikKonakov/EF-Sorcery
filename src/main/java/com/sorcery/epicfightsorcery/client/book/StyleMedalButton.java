package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * One of the four medals of the {@link StyleTriangle}, in {@link StyleChoiceScreen} and in {@link StylesView}. A click only
 * selects the style the panel tells about; the choice is made with a button of its own. The panel also tells about the
 * style while the mouse rests here.
 */
final class StyleMedalButton extends AbstractButton {

    static final int SIZE = 46;

    private final FightingStyle style;
    private final boolean selected;
    private final Runnable action;

    /** @param x the page's corner on the screen; the rest says {@link StyleTriangle} */
    StyleMedalButton(int x, int y, FightingStyle style, boolean selected, Runnable action) {
        super(x + StyleTriangle.x(style) - SIZE / 2, y + StyleTriangle.y(style) - SIZE / 2, SIZE, SIZE, StyleSign.nameOf(style));
        this.style = style;
        this.selected = selected;
        this.action = action;
    }

    FightingStyle style() {
        return this.style;
    }

    /** The style of the medal under the mouse, or of the one the keyboard is at. */
    static Optional<FightingStyle> pointedAt(List<StyleMedalButton> medals) {
        return which(medals, AbstractWidget::isHovered).or(() -> which(medals, AbstractWidget::isFocused));
    }

    static Optional<FightingStyle> which(List<StyleMedalButton> medals, Predicate<StyleMedalButton> is) {
        return medals.stream().filter(medal -> medal.active && is.test(medal)).findFirst().map(StyleMedalButton::style);
    }

    @Override
    public void onPress() {
        this.action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int middleX = this.getX() + SIZE / 2;
        int middleY = this.getY() + SIZE / 2;
        BookPictures.styleMedal(graphics, middleX, middleY, this.style, this.selected ? BookPictures.Medal.SELECTED
                : this.active && this.isHoveredOrFocused() ? BookPictures.Medal.HOVERED : BookPictures.Medal.QUIET);
        StyleSign.drawIcon(graphics, this.style, middleX - StyleSign.SIZE / 2, middleY - StyleSign.SIZE / 2);
    }

    /** The narrator also reads what the pictures say. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
        output.add(NarratedElementType.HINT, StylePanel.goodAgainst(this.style));
    }
}
