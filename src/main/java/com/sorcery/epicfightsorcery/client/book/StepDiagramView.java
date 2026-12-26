package com.sorcery.epicfightsorcery.client.book;

import java.util.Arrays;
import java.util.List;

import com.sorcery.epicfightsorcery.book.StepNode;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Draws a diagram of steps and the hint on the cursor, for the Style page and the Cursed Energy page.
 * What they say was decided in {@code book/StylePage} and {@code book/EnergyPage}; nothing here knows what a hidden goal is.
 */
final class StepDiagramView {

    /** Half the side of a node's tile; the icon stands in the middle of it. */
    private static final int TILE = 11;
    /** From the middle of a tile to the top of its name. */
    private static final int NAME_Y = TILE + 3;
    private static final int LINE_HEIGHT = 9;

    /** The gap between two sparks on a way that is walked, and the length of one. */
    private static final int SPARK_GAP = 30;
    private static final int SPARK_TAIL = 7;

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
        int next = LivingMarks.FIRST_ON_THE_PAGE;
        for (int i = 0; i < this.firstMark.length; i++) {
            this.firstMark[i] = next;
            if (nodes.get(i).nameHidden()) {
                next += LivingMarks.IN_A_NAME;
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
            StepArt.pane(graphics, this.nodes.get(i).state(), this.diagram.x()[i], this.diagram.y()[i], i == hovered, now);
        }
        graphics.drawManaged(() -> {
            for (int i = 0; i < this.nodes.size(); i++) {
                StepNode node = this.nodes.get(i);
                StepArt.icon(graphics, PixelIcon.of(node.state()), node.state(), this.diagram.x()[i], this.diagram.y()[i]);
            }
        });
        for (int i = 0; i < this.nodes.size(); i++) {
            this.drawName(graphics, this.nodes.get(i), this.diagram.x()[i], this.diagram.y()[i], this.firstMark[i]);
        }
    }

    /** The way to a step. Behind an earned step it is a line of violet light. */
    private void drawLink(GuiGraphics graphics, Diagram.Link link, long now) {
        switch (this.nodes.get(link.to()).state()) {
            case EARNED -> drawWalkedWay(graphics, link, now);
            case NEXT -> StepArt.wayToNext(graphics, link, now);
            case LOCKED -> StepArt.wayToLocked(graphics, link);
        }
    }

    private static void drawWalkedWay(GuiGraphics graphics, Diagram.Link link, long now) {
        long run = (long) (now / 1000.0 * StepArt.SPARK_SPEED);
        for (int i = 0; i < link.length(); i++) {
            int x = link.x()[i];
            int y = link.y()[i];
            graphics.fill(x - 1, y - 1, x + 2, y + 2, 0x30000000 | BookColors.LINK & 0xFFFFFF);
            graphics.fill(x, y, x + 1, y + 1, BookColors.LINK);
            double behind = Math.floorMod(run - i, (long) SPARK_GAP);
            if (behind < SPARK_TAIL) {
                int alpha = (int) (255.0 * (1.0 - behind / SPARK_TAIL));
                graphics.fill(x, y, x + 1, y + 1, alpha << 24 | BookColors.TEXT & 0xFFFFFF);
            }
        }
    }

    private void drawName(GuiGraphics graphics, StepNode node, int x, int y, int firstMark) {
        if (node.nameHidden()) {
            int width = LivingMarks.IN_A_NAME * LivingMarks.STEP;
            LivingMarks.draw(graphics, this.font, x - width / 2 + 2, y + NAME_Y + 1, LivingMarks.IN_A_NAME, firstMark);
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
        return node.nameHidden() ? LivingMarks.IN_A_NAME * LivingMarks.STEP : this.font.width(Component.translatable(node.nameKey()));
    }

    /** Draws the hint of the step under the cursor. Call it last, after the page's buttons. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        int hovered = this.nodeAt(mouseX, mouseY);
        if (hovered >= 0) {
            StepHint.of(this.font, this.accent, this.nodes.get(hovered)).draw(graphics, mouseX, mouseY, screenWidth, screenHeight);
        }
    }
}
