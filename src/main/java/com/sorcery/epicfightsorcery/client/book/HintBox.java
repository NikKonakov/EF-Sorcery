package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The hint on the cursor of every page of the book. A page fills it from top to bottom, each part in
 * its own colour, and draws it after its buttons.
 * <p>
 * It is the book's own and not a Minecraft tooltip, because a tooltip holds only text that stands
 * still, and the question marks of a hidden step move: they come in as a {@link Part}.
 */
final class HintBox {

    /** Text wider than this goes on in the next line. */
    static final int TEXT_WIDTH = 200;
    /** The space above a new paragraph. */
    static final int GAP = 3;

    /** Between the labels of a table and its words. */
    static final int COLUMN_GAP = 8;

    private static final int PADDING = 5;
    /** In front of the page and its buttons, where Minecraft puts its own tooltips. */
    private static final float DEPTH = 400.0F;

    /** One line that draws itself. */
    interface Part {
        int width();

        int height();

        void draw(GuiGraphics graphics, int x, int y);
    }

    private record Row(Part part, int gapAbove) {
    }

    private final Font font;
    private final UiAccent accent;
    private final List<Row> rows = new ArrayList<>();

    /** @param accent the colour of the page, for the frame */
    HintBox(Font font, UiAccent accent) {
        this.font = font;
        this.accent = accent;
    }

    /** @param gapAbove empty pixels above it: 0 or {@link #GAP} */
    HintBox add(Part part, int gapAbove) {
        this.rows.add(new Row(part, gapAbove));
        return this;
    }

    /** Adds a paragraph, in as many lines as it needs. */
    HintBox add(Component text, int color, int gapAbove) {
        for (FormattedCharSequence line : this.font.split(text, TEXT_WIDTH)) {
            this.add(new TextLine(this.font, line, color), gapAbove);
            gapAbove = 0; // only above the first line of a paragraph
        }
        return this;
    }

    /**
     * What a move, a step or a goal is about: a text written as a {@link HintTable} comes as one, with the labels dim and the
     * words in a column of their own, and a sentence as a paragraph.
     */
    HintBox tell(Component text, int gapAbove) {
        if (!HintTable.isTable(text.getString())) {
            return this.add(text, BookColors.TEXT, gapAbove);
        }
        List<HintTable.Row> table = HintTable.of(text.getString()).rows();
        int column = table.stream().mapToInt(row -> this.font.width(row.label())).max().orElse(0) + COLUMN_GAP;
        for (HintTable.Row row : table) {
            this.add(new TableLine(this.font, row, column), gapAbove);
            gapAbove = 0;
        }
        return this;
    }

    private record TableLine(Font font, HintTable.Row row, int column) implements Part {
        @Override
        public int width() {
            return this.column + this.font.width(this.row.words());
        }

        @Override
        public int height() {
            return this.font.lineHeight + 1;
        }

        @Override
        public void draw(GuiGraphics graphics, int x, int y) {
            graphics.drawString(this.font, this.row.label(), x, y, BookColors.TEXT_DIM, false);
            graphics.drawString(this.font, this.row.words(), x + this.column, y, BookColors.TEXT, false);
        }
    }

    private record TextLine(Font font, FormattedCharSequence text, int color) implements Part {
        @Override
        public int width() {
            return this.font.width(this.text);
        }

        @Override
        public int height() {
            return this.font.lineHeight;
        }

        @Override
        public void draw(GuiGraphics graphics, int x, int y) {
            graphics.drawString(this.font, this.text, x, y, this.color, false);
        }
    }

    /** Beside the cursor. */
    void draw(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        this.draw(graphics, (width, height) -> HintCorner.of(mouseX, mouseY, width, height, screenWidth, screenHeight));
    }

    /** At a place of its own, where it leaves something in sight; as near to it as the screen allows. */
    void drawAt(GuiGraphics graphics, int x, int y, int screenWidth, int screenHeight) {
        this.draw(graphics, (width, height) -> HintCorner.at(x, y, width, height, screenWidth, screenHeight));
    }

    private void draw(GuiGraphics graphics, BiFunction<Integer, Integer, HintCorner> place) {
        int width = 0;
        int height = 0;
        for (Row row : this.rows) {
            width = Math.max(width, row.part().width());
            height += row.gapAbove() + row.part().height();
        }
        width += 2 * PADDING;
        height += 2 * PADDING - 1; // a text line has one empty pixel row at its foot
        HintCorner corner = place.apply(width, height);

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, DEPTH);
        UiTheme.hint(graphics, corner.x(), corner.y(), width, height, this.accent);
        int x = corner.x() + PADDING;
        int y = corner.y() + PADDING;
        for (Row row : this.rows) {
            y += row.gapAbove();
            row.part().draw(graphics, x, y);
            y += row.part().height();
        }
        graphics.pose().popPose();
    }
}
