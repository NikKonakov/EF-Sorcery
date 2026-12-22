package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sorcery.epicfightsorcery.book.StyleRow;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Draws the lines of the Style tab and the hint on the cursor. What they say was decided in
 * {@code book/StylePage}; nothing here knows what a hidden goal is.
 * <p>
 * The hint is the page's own and not a Minecraft tooltip, because a tooltip holds only text that
 * stands still, and the question marks move.
 */
final class StylePageView {

    private static final int ICON_X = 6;
    private static final int NAME_X = 22;
    private static final int TEXT_Y = 5;

    private static final int HINT_TEXT_WIDTH = 200;
    private static final int HINT_PADDING = 5;
    private static final int HINT_GAP = 3;
    /** In front of the page and its buttons, where Minecraft puts its own tooltips. */
    private static final float HINT_DEPTH = 400.0F;

    private static final String MARK = "?";
    private static final int MARK_STEP = 11;
    private static final int MARKS_IN_A_NAME = 3;
    private static final int MARKS_IN_A_GOAL = 5;
    /** Room above the text line for the hop of a mark. */
    private static final int MARK_HEADROOM = 5;

    // Each group of marks starts at its own number, so that no two marks on the screen share a rhythm.
    private static final int LINE_MARKS = 0;
    private static final int HINT_NAME_MARKS = LINE_MARKS + MARKS_IN_A_NAME;
    private static final int HINT_GOAL_MARKS = HINT_NAME_MARKS + MARKS_IN_A_NAME;

    private final Font font;
    private final List<StyleRow> rows;
    private final StylePageLayout layout;

    StylePageView(Font font, List<StyleRow> rows, int x, int y, int width) {
        this.font = font;
        this.rows = rows;
        this.layout = new StylePageLayout(x, y, width, rows.size());
    }

    /** The y position just below the last line. */
    int bottom() {
        return this.layout.bottom();
    }

    void drawRows(GuiGraphics graphics, int mouseX, int mouseY) {
        int hovered = this.layout.rowAt(mouseX, mouseY);
        for (int i = 0; i < this.rows.size(); i++) {
            this.drawRow(graphics, this.rows.get(i), this.layout.rowY(i), i == hovered);
        }
    }

    private void drawRow(GuiGraphics graphics, StyleRow row, int y, boolean hovered) {
        int x = this.layout.x();
        int right = x + this.layout.width();
        int bottom = y + StylePageLayout.ROW_HEIGHT - StylePageLayout.ROW_GAP;
        boolean locked = row.state() == StyleRow.State.LOCKED;
        int color = colorOf(row.state());

        graphics.fill(x, y, right, bottom, row.state() == StyleRow.State.NEXT ? BookColors.GOLD : BookColors.BOX_BORDER);
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1,
                hovered ? BookColors.BOX_HOVER : locked ? BookColors.BOX_LOCKED : BookColors.BOX);

        PixelIcon icon = PixelIcon.of(row.state());
        icon.draw(graphics, x + ICON_X, y + (bottom - y - icon.height()) / 2, 1, color);
        if (row.nameHidden()) {
            this.drawMarks(graphics, x + NAME_X, y + TEXT_Y, MARKS_IN_A_NAME, LINE_MARKS);
        } else {
            graphics.drawString(this.font, Component.translatable(row.nameKey()), x + NAME_X, y + TEXT_Y,
                    locked ? BookColors.TEXT_DIM : BookColors.TEXT, false);
        }
        Component state = Component.translatable(row.state().key());
        graphics.drawString(this.font, state, right - ICON_X - this.font.width(state), y + TEXT_Y, color, false);
    }

    private static int colorOf(StyleRow.State state) {
        return switch (state) {
            case EARNED -> BookColors.GREEN;
            case NEXT -> BookColors.GOLD;
            case LOCKED -> BookColors.TEXT_DIM;
        };
    }

    /** One line of a hint: text, or a number of question marks when {@code text} is null. */
    private record HintLine(FormattedCharSequence text, int color, int marks, int firstMark, int gapAbove) {
    }

    /** Draws the hint of the line under the cursor. Call it last, after the page's buttons. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        int hovered = this.layout.rowAt(mouseX, mouseY);
        if (hovered < 0) {
            return;
        }
        List<HintLine> lines = this.hintLines(this.rows.get(hovered));

        int width = 0;
        int height = 0;
        for (HintLine line : lines) {
            width = Math.max(width, line.text() == null ? line.marks() * MARK_STEP : this.font.width(line.text()));
            height += line.gapAbove() + this.heightOf(line);
        }
        width += 2 * HINT_PADDING;
        height += 2 * HINT_PADDING - 1; // a text line has one empty pixel row at its foot
        StylePageLayout.Corner corner =
                StylePageLayout.hintCorner(mouseX, mouseY, width, height, screenWidth, screenHeight);

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0.0F, 0.0F, HINT_DEPTH);
        graphics.fill(corner.x() - 1, corner.y() - 1, corner.x() + width + 1, corner.y() + height + 1,
                BookColors.PANEL_BORDER);
        graphics.fill(corner.x(), corner.y(), corner.x() + width, corner.y() + height, BookColors.HINT);
        int x = corner.x() + HINT_PADDING;
        int y = corner.y() + HINT_PADDING;
        for (HintLine line : lines) {
            y += line.gapAbove();
            if (line.text() == null) {
                this.drawMarks(graphics, x, y + MARK_HEADROOM, line.marks(), line.firstMark());
            } else {
                graphics.drawString(this.font, line.text(), x, y, line.color(), false);
            }
            y += this.heightOf(line);
        }
        pose.popPose();
    }

    private int heightOf(HintLine line) {
        return line.text() == null ? this.font.lineHeight + MARK_HEADROOM : this.font.lineHeight;
    }

    private List<HintLine> hintLines(StyleRow row) {
        List<HintLine> lines = new ArrayList<>();
        if (row.nameHidden()) {
            lines.add(new HintLine(null, 0, MARKS_IN_A_NAME, HINT_NAME_MARKS, 0));
        } else {
            this.addText(lines, Component.translatable(row.nameKey()), colorOf(row.state()), 0);
        }
        if (row.descriptionKey() != null) {
            this.addText(lines, Component.translatable(row.descriptionKey()), BookColors.TEXT, HINT_GAP);
        }
        switch (row.goalView()) {
            case NONE -> {
            }
            case COUNTED -> this.addCountedGoal(lines, row);
            case WORDS -> this.addText(lines, Component.translatable(row.goalKey()), BookColors.TEXT_DIM, HINT_GAP);
            case MARKS -> lines.add(new HintLine(null, 0, MARKS_IN_A_GOAL, HINT_GOAL_MARKS, 0));
        }
        if (row.showsMinutes()) {
            this.addText(lines, Component.translatable("book.epicfight_sorcery.style.minutes",
                    row.minutes(), row.minutesGoal()), BookColors.TEXT_DIM, HINT_GAP);
        }
        return lines;
    }

    /** "Kills by the second impact: 0 of 5". A goal too long for one line gets its count on a line of its own. */
    private void addCountedGoal(List<HintLine> lines, StyleRow row) {
        Component words = Component.translatable(row.goalKey());
        Component count = Component.translatable("book.epicfight_sorcery.style.count", row.count(), row.goal());
        Component both = Component.translatable("book.epicfight_sorcery.style.goal_and_count", words, count);
        if (this.font.width(both) <= HINT_TEXT_WIDTH) {
            this.addText(lines, both, BookColors.TEXT, HINT_GAP);
        } else {
            this.addText(lines, words, BookColors.TEXT, HINT_GAP);
            this.addText(lines, count, BookColors.TEXT, 0);
        }
    }

    private void addText(List<HintLine> lines, Component text, int color, int gapAbove) {
        for (FormattedCharSequence part : this.font.split(text, HINT_TEXT_WIDTH)) {
            lines.add(new HintLine(part, color, 0, 0, gapAbove));
            gapAbove = 0; // only above the first line of a paragraph
        }
    }

    /**
     * Living question marks: each one hops and leans by {@link MarkMotion}, in a violet that no
     * text of the book uses, with a dark twin behind it.
     */
    private void drawMarks(GuiGraphics graphics, int x, int y, int marks, int firstMark) {
        long now = Util.getMillis();
        float halfWidth = this.font.width(MARK) / 2.0F;
        // A letter is 7 pixels high. The mark turns around its foot, so it stands on the line.
        float foot = 7.0F;
        PoseStack pose = graphics.pose();
        for (int i = 0; i < marks; i++) {
            MarkMotion motion = MarkMotion.at(firstMark + i, now);
            pose.pushPose();
            pose.translate(x + i * MARK_STEP + halfWidth, y + foot - motion.lift(), 0.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(motion.tilt()));
            pose.scale(motion.scale(), motion.scale(), 1.0F);
            pose.translate(-halfWidth, -foot, 0.0F);
            graphics.drawString(this.font, MARK, 1, 1, BookColors.MARK_SHADE, false);
            graphics.drawString(this.font, MARK, 0, 0, BookColors.MARK, false);
            pose.popPose();
        }
    }
}
