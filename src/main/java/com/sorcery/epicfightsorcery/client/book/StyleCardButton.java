package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookText;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * One of the four cards of {@link StyleChoiceScreen}: the style's sign, its name, how it fights, and
 * at the foot whether it is selected. The whole card can be clicked. A click only selects; the
 * choice is made with the button under the cards.
 */
final class StyleCardButton extends AbstractButton {

    /** Four of them stand side by side in Minecraft's smallest window. */
    static final int WIDTH = 68;
    static final int HEIGHT = 138;
    private static final int PADDING = 5;
    private static final int ICON_Y = 5;
    private static final int NAME_Y = 42;
    private static final int TEXT_Y = 58;
    /** How wide a line of the description may be, and how many there is room for ({@code StyleChoiceTextTest}). */
    static final int TEXT_WIDTH = WIDTH - 2 * PADDING + 1;
    static final int LINES = 6;
    private static final int FOOT_MARGIN = 6;
    private static final int FOOT_HEIGHT = 13;
    private static final int SOLID = 0xFF000000;

    private final FightingStyle style;
    private final boolean selected;
    private final Runnable action;

    StyleCardButton(int x, int y, FightingStyle style, boolean selected, Runnable action) {
        super(x, y, WIDTH, HEIGHT, Component.translatable(BookText.nameKey(style)));
        this.style = style;
        this.selected = selected;
        this.action = action;
    }

    @Override
    public void onPress() {
        this.action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        int x = this.getX();
        int y = this.getY();
        boolean lit = this.active && this.isHoveredOrFocused();

        BookPictures.styleCard(graphics, x, y, this.style, this.selected, lit);
        StyleSign.drawIcon(graphics, this.style, x + (WIDTH - StyleSign.SIZE) / 2, y + ICON_Y);
        drawCentred(graphics, font, this.getMessage(), x, y + NAME_Y, BookColors.GOLD);
        List<FormattedCharSequence> lines = font.split(Component.translatable(BookText.descriptionKey(this.style)), TEXT_WIDTH);
        for (int i = 0; i < Math.min(LINES, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), x + PADDING, y + TEXT_Y + i * font.lineHeight, BookColors.TEXT, false);
        }

        int footX = x + FOOT_MARGIN;
        int footY = y + HEIGHT - FOOT_MARGIN - FOOT_HEIGHT;
        int footWidth = WIDTH - 2 * FOOT_MARGIN;
        if (this.selected) {
            graphics.fill(footX, footY, footX + footWidth, footY + FOOT_HEIGHT, SOLID | UiAccent.DEEDS.dark());
            graphics.fill(footX + 1, footY + 1, footX + footWidth - 1, footY + FOOT_HEIGHT - 1, SOLID | UiAccent.DEEDS.deep());
        } else {
            UiTheme.button(graphics, footX, footY, footWidth, FOOT_HEIGHT, true, lit);
        }
        drawCentred(graphics, font, Component.translatable(this.selected
                ? "book.epicfight_sorcery.styles.selected" : "book.epicfight_sorcery.styles.select"), x, footY + 3,
                this.selected || lit ? BookColors.GOLD : BookColors.TEXT);
    }

    private static void drawCentred(GuiGraphics graphics, Font font, Component text, int x, int y, int color) {
        graphics.drawString(font, text, x + (WIDTH - font.width(text)) / 2, y, color, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
