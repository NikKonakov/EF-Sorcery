package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sorcery.epicfightsorcery.book.StepNode;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Draws a diagram of steps and the hint on the cursor, for the Style page and the Cursed Energy page.
 * What they say was decided in {@code book/StylePage} and {@code book/EnergyPage}; nothing here knows what a hidden goal is.
 * <p>
 * The hint is the page's own and not a Minecraft tooltip, because a tooltip holds only text that
 * stands still, and the question marks move.
 */
final class StepDiagramView {

    /** Half the side of a node's tile; the icon stands in the middle of it. */
    private static final int TILE = 11;
    /** From the middle of a tile to the top of its name. */
    private static final int NAME_Y = TILE + 3;
    private static final int LINE_HEIGHT = 9;

    /** Pixels per second that light travels along a link, and the gap between two sparks. */
    private static final double SPARK_SPEED = 22.0;
    private static final int SPARK_GAP = 30;
    private static final int SPARK_TAIL = 7;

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
    private static final int HINT_NAME_MARKS = 0;
    private static final int HINT_GOAL_MARKS = HINT_NAME_MARKS + MARKS_IN_A_NAME;
    private static final int NODE_MARKS = HINT_GOAL_MARKS + MARKS_IN_A_GOAL;

    private final Font font;
    private final UiAccent accent;
    private final List<StepNode> nodes;
    private final Diagram diagram;
    /** For each node the number of its first question mark. */
    private final int[] firstMark;

    /**
     * @param accent  the colour of the page, for the frame of a hint
     * @param diagram the places of the nodes, in screen pixels
     */
    StepDiagramView(Font font, UiAccent accent, List<StepNode> nodes, Diagram diagram) {
        this.font = font;
        this.accent = accent;
        this.nodes = nodes;
        this.diagram = diagram;
        this.firstMark = new int[nodes.size()];
        int next = NODE_MARKS;
        for (int i = 0; i < this.firstMark.length; i++) {
            this.firstMark[i] = next;
            if (nodes.get(i).nameHidden()) {
                next += MARKS_IN_A_NAME;
            }
        }
    }

    /** The place among the nodes of the first step without a name, or -1. */
    int firstNameless() {
        for (int i = 0; i < this.nodes.size(); i++) {
            if (this.nodes.get(i).nameHidden()) {
                return i;
            }
        }
        return -1;
    }

    /** The middles of the steps, counted from this place on the screen. */
    int[] xFrom(int left) {
        return Arrays.stream(this.diagram.x()).map(x -> x - left).toArray();
    }

    int[] yFrom(int top) {
        return Arrays.stream(this.diagram.y()).map(y -> y - top).toArray();
    }

    void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        long now = Util.getMillis();
        int hovered = this.nodeAt(mouseX, mouseY);
        // Every fill is a draw call of its own for the graphics card, unless they are collected first.
        graphics.drawManaged(() -> {
            for (Diagram.Link link : this.diagram.links()) {
                this.drawLink(graphics, link, now);
            }
        });
        // The panes are pictures. A picture is drawn at once, so the lines above had to be sent off before.
        for (int i = 0; i < this.nodes.size(); i++) {
            drawPane(graphics, this.nodes.get(i), this.diagram.x()[i], this.diagram.y()[i], i == hovered, now);
        }
        graphics.drawManaged(() -> {
            for (int i = 0; i < this.nodes.size(); i++) {
                StepNode node = this.nodes.get(i);
                PixelIcon icon = PixelIcon.of(node.state());
                icon.draw(graphics, this.diagram.x()[i] - icon.width() / 2, this.diagram.y()[i] - icon.height() / 2, colorOf(node.state()));
            }
        });
        for (int i = 0; i < this.nodes.size(); i++) {
            this.drawName(graphics, this.nodes.get(i), this.diagram.x()[i], this.diagram.y()[i], this.firstMark[i]);
        }
    }

    /**
     * The way to a step. Behind an earned step it is a line of violet light, to the next step golden
     * dashes that run towards it, and to a locked step only dots.
     */
    private void drawLink(GuiGraphics graphics, Diagram.Link link, long now) {
        StepNode.State end = this.nodes.get(link.to()).state();
        double run = now / 1000.0 * SPARK_SPEED;
        for (int i = 0; i < link.length(); i++) {
            int x = link.x()[i];
            int y = link.y()[i];
            switch (end) {
                case EARNED -> {
                    graphics.fill(x - 1, y - 1, x + 2, y + 2, 0x30000000 | BookColors.LINK & 0xFFFFFF);
                    graphics.fill(x, y, x + 1, y + 1, BookColors.LINK);
                    double behind = Math.floorMod((long) run - i, (long) SPARK_GAP);
                    if (behind < SPARK_TAIL) {
                        int alpha = (int) (255.0 * (1.0 - behind / SPARK_TAIL));
                        graphics.fill(x, y, x + 1, y + 1, alpha << 24 | BookColors.TEXT & 0xFFFFFF);
                    }
                }
                case NEXT -> {
                    boolean dash = Math.floorMod(i - (long) (run * 0.6), 9L) < 5;
                    if (dash) {
                        graphics.fill(x - 1, y - 1, x + 2, y + 2, 0x28000000 | BookColors.GOLD & 0xFFFFFF);
                    }
                    graphics.fill(x, y, x + 1, y + 1, dash ? BookColors.GOLD : 0x50000000 | BookColors.GOLD & 0xFFFFFF);
                }
                case LOCKED -> {
                    if (i % 5 < 2) {
                        graphics.fill(x, y, x + 1, y + 1, BookColors.LINK_CLOSED);
                    }
                }
            }
        }
    }

    private static void drawPane(GuiGraphics graphics, StepNode node, int x, int y, boolean hovered, long now) {
        if (node.state() == StepNode.State.NEXT) {
            // A slow golden breath around the step the player is working on.
            double breath = 0.5 - 0.5 * Math.cos(now % 2600 / 2600.0 * 2.0 * Math.PI);
            BookPictures.paneGlow(graphics, x, y, (float) (0.4 + 0.6 * breath));
        }
        BookPictures.pane(graphics, x, y, node.state(), hovered);
    }

    private void drawName(GuiGraphics graphics, StepNode node, int x, int y, int firstMark) {
        if (node.nameHidden()) {
            int width = MARKS_IN_A_NAME * MARK_STEP;
            this.drawMarks(graphics, x - width / 2 + 2, y + NAME_Y + 1, MARKS_IN_A_NAME, firstMark);
            return;
        }
        Component name = Component.translatable(node.nameKey());
        int width = this.font.width(name);
        int left = x - width / 2;
        graphics.fill(left - 2, y + NAME_Y - 1, left + width + 1, y + NAME_Y + LINE_HEIGHT - 1, BookColors.PLATE);
        graphics.drawString(this.font, name, left, y + NAME_Y,
                node.state() == StepNode.State.LOCKED ? BookColors.TEXT_DIM : BookColors.TEXT, false);
    }

    /** The node under the cursor, its name included, or -1. */
    private int nodeAt(int mouseX, int mouseY) {
        for (int i = 0; i < this.nodes.size(); i++) {
            int x = this.diagram.x()[i];
            int y = this.diagram.y()[i];
            int toTheSide = Math.max(TILE, this.nameWidth(this.nodes.get(i)) / 2) + 2;
            if (Math.abs(mouseX - x) <= toTheSide && mouseY >= y - TILE - 1 && mouseY < y + NAME_Y + LINE_HEIGHT) {
                return i;
            }
        }
        return -1;
    }

    private int nameWidth(StepNode node) {
        return node.nameHidden() ? MARKS_IN_A_NAME * MARK_STEP : this.font.width(Component.translatable(node.nameKey()));
    }

    private static int colorOf(StepNode.State state) {
        return switch (state) {
            case EARNED -> BookColors.GREEN;
            case NEXT -> BookColors.GOLD;
            case LOCKED -> BookColors.TEXT_DIM;
        };
    }

    /** One line of a hint: text, or a number of question marks when {@code text} is null. */
    private record HintLine(FormattedCharSequence text, int color, int marks, int firstMark, int gapAbove) {
    }

    /** Draws the hint of the step under the cursor. Call it last, after the page's buttons. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        int hovered = this.nodeAt(mouseX, mouseY);
        if (hovered < 0) {
            return;
        }
        List<HintLine> lines = this.hintLines(this.nodes.get(hovered));

        int width = 0;
        int height = 0;
        for (HintLine line : lines) {
            width = Math.max(width, line.text() == null ? line.marks() * MARK_STEP : this.font.width(line.text()));
            height += line.gapAbove() + this.heightOf(line);
        }
        width += 2 * HINT_PADDING;
        height += 2 * HINT_PADDING - 1; // a text line has one empty pixel row at its foot
        HintCorner corner =
                HintCorner.of(mouseX, mouseY, width, height, screenWidth, screenHeight);

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0.0F, 0.0F, HINT_DEPTH);
        UiTheme.hint(graphics, corner.x(), corner.y(), width, height, this.accent);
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

    private List<HintLine> hintLines(StepNode node) {
        List<HintLine> lines = new ArrayList<>();
        if (node.nameHidden()) {
            lines.add(new HintLine(null, 0, MARKS_IN_A_NAME, HINT_NAME_MARKS, 0));
        } else {
            this.addText(lines, Component.translatable(node.nameKey()), colorOf(node.state()), 0);
        }
        if (node.descriptionKey() != null) {
            this.addText(lines, Component.translatable(node.descriptionKey()), BookColors.TEXT, HINT_GAP);
        }
        switch (node.goalView()) {
            case NONE -> {
            }
            case COUNTED -> this.addCountedGoal(lines, node);
            case WORDS -> this.addText(lines, Component.translatable(node.goalKey()), BookColors.TEXT_DIM, HINT_GAP);
            case MARKS -> lines.add(new HintLine(null, 0, MARKS_IN_A_GOAL, HINT_GOAL_MARKS, 0));
        }
        if (node.showsMinutes()) {
            this.addText(lines, Component.translatable("book.epicfight_sorcery.style.minutes",
                    node.minutes(), node.minutesGoal()), BookColors.TEXT_DIM, HINT_GAP);
        }
        return lines;
    }

    /** "Kills by the second impact: 0 of 5". A goal too long for one line gets its count on a line of its own. */
    private void addCountedGoal(List<HintLine> lines, StepNode node) {
        Component words = Component.translatable(node.goalKey());
        Component count = Component.translatable("book.epicfight_sorcery.style.count", node.count(), node.goal());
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
