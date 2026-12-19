package com.sorcery.epicfightsorcery.client.book;

import java.util.List;

import com.sorcery.epicfightsorcery.book.BookText;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * One of the three path cards on the Path tab. Clicking a card only selects
 * it; the choice is sent when the player presses the confirm button.
 */
final class PathCardButton extends AbstractButton {

    /** What the card's bottom line and frame say about it. */
    enum Mark {
        /** Nothing special: a card that can be picked. */
        NONE,
        /** Picked, waiting for the confirm button. */
        SELECTED,
        /** The player's path. */
        CURRENT,
        /** Can't be picked in this version. */
        LOCKED
    }

    private static final int PADDING = 4;
    /** At most this many lines of description fit above the bottom line. */
    private static final int MAX_DESCRIPTION_LINES = 7;

    private final SorceryPath path;
    private final Mark mark;
    private final Runnable action;

    PathCardButton(int x, int y, int width, int height, SorceryPath path, Mark mark, Runnable action) {
        super(x, y, width, height, Component.translatable(BookText.nameKey(path)));
        this.path = path;
        this.mark = mark;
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
        int right = x + this.getWidth();
        int bottom = y + this.getHeight();
        int centerX = x + this.getWidth() / 2;
        int textWidth = this.getWidth() - 2 * PADDING;

        int border = switch (this.mark) {
            case SELECTED -> BookColors.GOLD;
            case CURRENT -> BookColors.GREEN;
            default -> BookColors.BOX_BORDER;
        };
        int inside = this.mark == Mark.LOCKED ? BookColors.BOX_LOCKED
                : this.active && this.isHoveredOrFocused() ? BookColors.BOX_HOVER : BookColors.BOX;
        graphics.fill(x, y, right, bottom, border);
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1, inside);

        // Name: up to two centred lines, because "Heavenly Restriction" is wider than a card.
        int nameColor = this.mark == Mark.LOCKED ? BookColors.TEXT_DIM : BookColors.GOLD;
        int lineY = y + 6;
        List<FormattedCharSequence> nameLines = font.split(this.getMessage(), textWidth);
        for (int i = 0; i < Math.min(2, nameLines.size()); i++) {
            FormattedCharSequence line = nameLines.get(i);
            graphics.drawString(font, line, centerX - font.width(line) / 2, lineY, nameColor, false);
            lineY += font.lineHeight;
        }
        graphics.fill(x + PADDING, y + 27, right - PADDING, y + 28, BookColors.RULE);

        // Description, wrapped to the card's width.
        int textColor = this.mark == Mark.LOCKED ? BookColors.TEXT_DIM : BookColors.TEXT;
        lineY = y + 32;
        List<FormattedCharSequence> lines = font.split(Component.translatable(BookText.descriptionKey(this.path)), textWidth);
        for (int i = 0; i < Math.min(MAX_DESCRIPTION_LINES, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), x + PADDING, lineY, textColor, false);
            lineY += font.lineHeight;
        }

        // Bottom line: what this card is right now.
        Component status = switch (this.mark) {
            case SELECTED -> Component.translatable("book.epicfight_sorcery.path.mark.selected");
            case CURRENT -> Component.translatable("book.epicfight_sorcery.path.mark.current");
            case LOCKED -> Component.translatable("book.epicfight_sorcery.path.mark.locked");
            case NONE -> Component.empty();
        };
        int statusColor = switch (this.mark) {
            case SELECTED -> BookColors.GOLD;
            case CURRENT -> BookColors.GREEN;
            default -> BookColors.TEXT_DIM;
        };
        graphics.drawString(font, status, centerX - font.width(status) / 2, bottom - font.lineHeight - 3,
                statusColor, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
