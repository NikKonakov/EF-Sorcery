package com.sorcery.epicfightsorcery.client.book;

import java.util.List;
import java.util.function.Supplier;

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
        /** A card that can be picked. */
        NONE,
        /** Picked, waiting for the confirm button. */
        SELECTED,
        /** The player's path. */
        CURRENT,
        /** Can't be picked, not in this version or not any more: a chain and a padlock close it. */
        CLOSED
    }

    private static final int PADDING = 4;
    /** At most this many lines of description fit above the bottom line. */
    private static final int MAX_DESCRIPTION_LINES = 7;
    /** On a closed card the lower chain takes the room of the last line. The Sorcerer's English text just fits. */
    static final int MAX_LINES_ON_A_CLOSED_CARD = 6;

    private final SorceryPath path;
    private final Mark mark;
    /** The chain on the card at this moment, or null when there is none. */
    private final Supplier<ChainMotion> chain;
    private final Runnable action;

    PathCardButton(int x, int y, int width, int height, SorceryPath path, Mark mark, Supplier<ChainMotion> chain,
                   Runnable action) {
        super(x, y, width, height, Component.translatable(BookText.nameKey(path)));
        this.path = path;
        this.mark = mark;
        this.chain = chain;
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
        int bottom = y + this.getHeight();
        int centerX = x + this.getWidth() / 2;
        int textWidth = this.getWidth() - 2 * PADDING;

        ChainMotion chain = this.chain.get();
        // The card is dark only while the padlock is shut.
        boolean shut = chain != null && chain.shut();

        BookPictures.card(graphics, x, y, this.path, this.look(shut));

        // Name: up to two centred lines, because "Heavenly Restriction" is wider than a card.
        int nameColor = shut ? BookColors.TEXT_DIM : BookColors.GOLD;
        int lineY = y + 6;
        List<FormattedCharSequence> nameLines = font.split(this.getMessage(), textWidth);
        for (int i = 0; i < Math.min(2, nameLines.size()); i++) {
            FormattedCharSequence line = nameLines.get(i);
            graphics.drawString(font, line, centerX - font.width(line) / 2, lineY, nameColor, false);
            lineY += font.lineHeight;
        }

        // Description, wrapped to the card's width.
        int textColor = shut ? BookColors.TEXT_DIM : BookColors.TEXT;
        lineY = y + 32;
        List<FormattedCharSequence> lines = font.split(Component.translatable(BookText.descriptionKey(this.path)), textWidth);
        int maxLines = chain == null ? MAX_DESCRIPTION_LINES : MAX_LINES_ON_A_CLOSED_CARD;
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), x + PADDING, lineY, textColor, false);
            lineY += font.lineHeight;
        }

        // Bottom line: what this card is right now. On a closed card the padlock says it.
        Component status = switch (this.mark) {
            case SELECTED -> Component.translatable("book.epicfight_sorcery.path.mark.selected");
            case CURRENT -> Component.translatable("book.epicfight_sorcery.path.mark.current");
            case NONE, CLOSED -> Component.empty();
        };
        if (!shut) {
            graphics.drawString(font, status, centerX - font.width(status) / 2, bottom - font.lineHeight - 3,
                    this.signColor(), false);
        }
        if (chain != null) {
            graphics.drawManaged(() -> ChainArt.draw(graphics::fill, x, y, this.getWidth(), this.getHeight(), chain));
        }
    }

    private BookPictures.Card look(boolean shut) {
        if (shut) {
            return BookPictures.Card.CLOSED;
        }
        boolean hovered = this.active && this.isHoveredOrFocused();
        return switch (this.mark) {
            case SELECTED -> hovered ? BookPictures.Card.PICKED_HOVERED : BookPictures.Card.PICKED;
            case CURRENT -> BookPictures.Card.CHOSEN;
            case NONE, CLOSED -> hovered ? BookPictures.Card.HOVERED : BookPictures.Card.OPEN;
        };
    }

    /** The colour of the bottom line: gold for a card that is picked, the path's own for your path. */
    private int signColor() {
        return switch (this.mark) {
            case SELECTED -> BookColors.GOLD;
            case CURRENT -> BookColors.of(this.path);
            case NONE, CLOSED -> BookColors.BOX_BORDER;
        };
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
