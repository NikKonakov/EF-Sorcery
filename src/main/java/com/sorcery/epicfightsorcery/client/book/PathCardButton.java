package com.sorcery.epicfightsorcery.client.book;

import java.util.List;
import java.util.function.LongSupplier;

import com.sorcery.epicfightsorcery.book.BookText;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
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
    /** On a closed card the lower chain takes the room of the last line. */
    static final int MAX_LINES_ON_A_CLOSED_CARD = 6;

    private final SorceryPath path;
    private final Mark mark;
    /** Milliseconds since the card began to close; only a closed card asks. */
    private final LongSupplier sinceClosed;
    private final Runnable action;

    PathCardButton(int x, int y, int width, int height, SorceryPath path, Mark mark, LongSupplier sinceClosed,
                   Runnable action) {
        super(x, y, width, height, Component.translatable(BookText.nameKey(path)));
        this.path = path;
        this.mark = mark;
        this.sinceClosed = sinceClosed;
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

        long since = this.mark == Mark.CLOSED ? this.sinceClosed.getAsLong() : 0L;
        ChainMotion chain = this.mark == Mark.CLOSED
                ? ChainMotion.at(this.path.ordinal(), since, Util.getMillis()) : null;
        // The card goes dark when the padlock snaps shut, not before.
        boolean shut = chain != null && chain.shut();

        int border = switch (this.mark) {
            case SELECTED -> BookColors.GOLD;
            case CURRENT -> BookColors.GREEN;
            default -> BookColors.BOX_BORDER;
        };
        int inside = shut ? BookColors.BOX_LOCKED
                : this.active && this.isHoveredOrFocused() ? BookColors.BOX_HOVER : BookColors.BOX;
        graphics.fill(x, y, right, bottom, border);
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1, inside);

        // Name: up to two centred lines, because "Heavenly Restriction" is wider than a card.
        int nameColor = shut ? BookColors.TEXT_DIM : BookColors.GOLD;
        int lineY = y + 6;
        List<FormattedCharSequence> nameLines = font.split(this.getMessage(), textWidth);
        for (int i = 0; i < Math.min(2, nameLines.size()); i++) {
            FormattedCharSequence line = nameLines.get(i);
            graphics.drawString(font, line, centerX - font.width(line) / 2, lineY, nameColor, false);
            lineY += font.lineHeight;
        }
        graphics.fill(x + PADDING, y + 27, right - PADDING, y + 28, BookColors.RULE);

        // Description, wrapped to the card's width.
        int textColor = shut ? BookColors.TEXT_DIM : BookColors.TEXT;
        lineY = y + 32;
        List<FormattedCharSequence> lines = font.split(Component.translatable(BookText.descriptionKey(this.path)), textWidth);
        int maxLines = chain == null ? MAX_DESCRIPTION_LINES : MAX_LINES_ON_A_CLOSED_CARD;
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), x + PADDING, lineY, textColor, false);
            lineY += font.lineHeight;
        }

        if (chain != null) {
            graphics.drawManaged(() -> ChainArt.draw(graphics::fill, x, y, this.getWidth(), this.getHeight(), chain, since));
            return;
        }

        // Bottom line: what this card is right now.
        Component status = switch (this.mark) {
            case SELECTED -> Component.translatable("book.epicfight_sorcery.path.mark.selected");
            case CURRENT -> Component.translatable("book.epicfight_sorcery.path.mark.current");
            case NONE, CLOSED -> Component.empty();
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
        if (this.mark == Mark.CLOSED) {
            output.add(NarratedElementType.HINT, Component.translatable("book.epicfight_sorcery.path.mark.locked"));
        }
    }
}
