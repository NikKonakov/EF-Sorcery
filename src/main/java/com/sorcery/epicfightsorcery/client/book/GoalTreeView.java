package com.sorcery.epicfightsorcery.client.book;

import java.util.Arrays;
import java.util.List;

import com.sorcery.epicfightsorcery.book.StepNode;
import com.sorcery.epicfightsorcery.book.StepNode.State;
import com.sorcery.epicfightsorcery.book.TreeNode;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Draws a tree of goals that grows as the player does: wood of light with leaves up to the goals
 * that are done, running dashes to the next ones, and only a trace of the rest. Beside each next goal
 * stands what to do.
 * <p>
 * It draws any list of {@link TreeNode} in the colour of its page. Which goals there are and what is
 * hidden was decided by the page, for example in {@code book/TrialsPage}.
 */
final class GoalTreeView {

    /** From the middle of a goal to the side of its pane, of a large one and of a small one. */
    private static final int PANE = 12;
    private static final int SMALL_PANE = 7;
    private static final int TEXT_GAP = 6;
    private static final int LINE_HEIGHT = 9;
    /** The branches leave the fork sideways, so its texts stand a little lower than the others. */
    private static final int UNDER_THE_BRANCHES = 7;
    private static final int MAX_TASK_LINES = 3;
    /** The counter has a small square for each, up to this many; above it only the numbers are written. */
    private static final int MAX_PIPS = 8;
    private static final int PIP = 5;

    /** The gap between two lights that climb the wood, and the length of one. */
    private static final int SAP_GAP = 34;
    private static final int SAP_TAIL = 7;
    /** Leaves around the end of a way, besides those along it. */
    private static final int CROWN = 34;
    private static final int LEAF_FALLS_FOR = 5200;
    /** How strongly a place that is empty in this version is drawn. */
    private static final float BEYOND = 0.5F;

    private final Font font;
    private final UiAccent accent;
    private final List<TreeNode> nodes;
    private final GrowingTree tree;
    private final int nearest;
    private final int left;
    private final int right;
    private final int[] leaves;
    /** For each goal what stands beside it, or null. */
    private final Text[] texts;

    /**
     * @param accent  the colour of the page: the wood, the leaves and the frame of a hint
     * @param nearest the goal to point at, or -1
     * @param left    where texts may begin, in screen pixels, and {@code right} where they end
     * @param ground  where the tree stands
     */
    GoalTreeView(Font font, UiAccent accent, List<TreeNode> nodes, int nearest, int left, int right, int ground) {
        this.font = font;
        this.accent = accent;
        this.nodes = nodes;
        this.nearest = nearest;
        this.left = left;
        this.right = right;
        this.tree = GrowingTree.place(nodes.stream().mapToInt(node -> node.step().parent()).toArray(),
                (left + right) / 2, ground);
        this.texts = new Text[nodes.size()];
        Arrays.setAll(this.texts, this::textOf);
        this.leaves = new int[] {accent.light(), accent.shine(), accent.base(), BookColors.CURSED_ENERGY & 0xFFFFFF};
    }

    /** True when it helps to write how much of a goal is done: "0 of 1" says nothing. */
    static boolean isCounted(StepNode step) {
        return step.goalView() == StepNode.GoalView.COUNTED && step.goal() > 1;
    }

    private int x(int node) {
        return this.tree.diagram().x()[node];
    }

    private int y(int node) {
        return this.tree.diagram().y()[node];
    }

    private State state(int node) {
        return this.nodes.get(node).step().state();
    }

    void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        long now = Util.getMillis();
        int hovered = this.nodeAt(mouseX, mouseY);
        List<Diagram.Link> ways = this.tree.diagram().links();
        // Every fill is a draw call of its own for the graphics card, unless they are collected first.
        graphics.drawManaged(() -> {
            for (Diagram.Link way : ways) {
                this.drawWay(graphics, way, now);
            }
            if (this.state(0) == State.EARNED) {
                this.drawRoots(graphics, ways.getFirst());
            }
            for (Diagram.Link way : ways) {
                if (this.state(way.to()) == State.EARNED) {
                    this.drawLeaves(graphics, way, now);
                }
            }
        });
        // The panes are pictures. A picture is drawn at once, so the tree had to be sent off before.
        for (int i = 0; i < this.nodes.size(); i++) {
            if (this.state(i) == State.LOCKED) {
                BookPictures.smallPane(graphics, this.x(i), this.y(i), i == hovered, this.nodes.get(i).beyond() ? BEYOND : 1.0F);
            } else {
                StepArt.pane(graphics, this.state(i), this.x(i), this.y(i), i == hovered, now);
            }
        }
        graphics.drawManaged(() -> {
            for (int i = 0; i < this.nodes.size(); i++) {
                if (this.state(i) != State.LOCKED) {
                    StepArt.icon(graphics, this.state(i) == State.EARNED ? PixelIcon.CHECK : PixelIcon.STAR,
                            this.state(i), this.x(i), this.y(i));
                }
            }
        });
        for (int i = 0; i < this.nodes.size(); i++) {
            this.drawMark(graphics, i);
            if (this.texts[i] != null) {
                this.drawText(graphics, this.texts[i], this.nodes.get(i).step());
            }
            if (this.nodes.get(i).branchKey() != null) {
                this.drawBranchName(graphics, i);
            }
        }
    }

    // ------------------------------------------------------------------ The tree

    private void drawWay(GuiGraphics graphics, Diagram.Link way, long now) {
        int half = this.tree.onTrunk(way.to()) ? 2 : 1; // the trunk is thicker than its branches
        switch (this.state(way.to())) {
            case EARNED -> this.drawWood(graphics, way, half, now);
            case NEXT -> StepArt.wayToNext(graphics, way, now);
            case LOCKED -> {
                int strength = this.nodes.get(way.to()).beyond() ? 0x20 : 0x30;
                for (int i = 0; i < way.length(); i++) {
                    dot(graphics, way.x()[i], way.y()[i], half, BookColors.LINK_CLOSED, strength); // where the tree will grow
                }
                if (!this.nodes.get(way.to()).beyond()) {
                    StepArt.wayToLocked(graphics, way);
                }
            }
        }
    }

    /** Wood with a dark bark, and light that climbs in it. */
    private void drawWood(GuiGraphics graphics, Diagram.Link way, int half, long now) {
        for (int i = 0; i < way.length(); i++) {
            dot(graphics, way.x()[i], way.y()[i], half + 1, this.accent.deep(), 0xFF);
        }
        for (int i = 0; i < way.length(); i++) {
            dot(graphics, way.x()[i], way.y()[i], half, this.accent.dark(), 0xFF);
        }
        for (int i = 0; i < way.length(); i++) {
            dot(graphics, way.x()[i], way.y()[i], half - 1, this.accent.base(), 0xFF);
        }
        long run = (long) (now / 1000.0 * StepArt.SPARK_SPEED);
        for (int i = 0; i < way.length(); i++) {
            int behind = (int) Math.floorMod(run - i, (long) SAP_GAP);
            if (behind < SAP_TAIL) {
                dot(graphics, way.x()[i], way.y()[i], 0, this.accent.shine(), 255 - behind * 255 / SAP_TAIL);
            }
        }
    }

    /** Two short roots, once the first goal is done and the tree stands. */
    private void drawRoots(GuiGraphics graphics, Diagram.Link trunk) {
        int x = trunk.x()[0];
        int y = trunk.y()[0];
        for (int i = 3; i < 17; i++) {
            int strength = 255 - i * 12;
            int half = i < 8 ? 1 : 0;
            dot(graphics, x - i, y - 2 + i / 5, half, this.accent.dark(), strength);
            dot(graphics, x + i, y - 2 + i / 5, half, this.accent.dark(), strength);
        }
    }

    /** Leaves of light along a way that is done, thickest at its end. They sway and shine in their own time. */
    private void drawLeaves(GuiGraphics graphics, Diagram.Link way, long now) {
        if (way.from() < 0) {
            return; // none at the foot of the trunk
        }
        int last = way.length() - 1;
        for (int i = 0; i < way.length() + CROWN; i++) {
            int number = way.to() * 131 + i * 17;
            int at = Math.min(i, last);
            double turn = now / 1000.0 * (0.5 + number % 5 * 0.13) + number;
            double angle = number * 2.399; // the golden angle: leaves spread evenly
            double away = i > last ? 15.0 + number % 12 : 3.0 + number % 9;
            int x = way.x()[at] + (int) Math.round(Math.cos(angle) * away + Math.sin(turn) * 1.2);
            int y = way.y()[at] + (int) Math.round(Math.sin(angle) * away * 0.85);
            this.drawLeaf(graphics, x, y, number, 0.72 + 0.28 * Math.sin(turn * 1.7));
        }
        // One leaf at a time comes loose and sinks.
        double fall = Math.floorMod(now + way.to() * 1733L, (long) LEAF_FALLS_FOR) / (double) LEAF_FALLS_FOR;
        int x = way.x()[last] + 12 - way.to() * 7 % 25 + (int) Math.round(Math.sin(fall * 13.0) * 5.0);
        this.drawLeaf(graphics, x, way.y()[last] + (int) (fall * 46.0), way.to(), Math.sin(fall * Math.PI));
    }

    private void drawLeaf(GuiGraphics graphics, int x, int y, int number, double strength) {
        for (Text text : this.texts) {
            if (text != null && text.covers(x, y)) {
                return; // a leaf between its letters would make it hard to read
            }
        }
        int color = this.leaves[number % this.leaves.length];
        int alpha = (int) (strength * 235.0);
        graphics.fill(x, y, x + 2, y + 1, alpha << 24 | color);
        graphics.fill(x + number % 2, y - 1, x + number % 2 + 1, y, alpha * 3 / 4 << 24 | color);
    }

    private static void dot(GuiGraphics graphics, int x, int y, int half, int rgb, int alpha) {
        graphics.fill(x - half, y - half, x + half + 1, y + half + 1, alpha << 24 | rgb & 0xFFFFFF);
    }

    // ------------------------------------------------------------------ Texts

    /** The question mark on a goal nobody is told about yet. Only one that can be reached is alive. */
    private void drawMark(GuiGraphics graphics, int number) {
        if (this.state(number) != State.LOCKED) {
            return;
        }
        int x = this.x(number) - 2;
        int y = this.y(number) - 3;
        if (this.nodes.get(number).beyond()) {
            graphics.drawString(this.font, "?", x, y, BookColors.LINK_CLOSED, false);
        } else {
            LivingMarks.draw(graphics, this.font, x, y, 1, LivingMarks.FIRST_ON_THE_PAGE + number);
        }
    }

    /**
     * What stands beside a goal: its name, and under the name of a next goal what to do and how much
     * of it is done.
     *
     * @param near the end of the lines at the goal's pane; they run away from it
     * @param top  the upper edge of the first line
     */
    private record Text(int near, int top, int width, boolean toTheRight, Component name, List<FormattedCharSequence> task,
                        boolean counted) {

        private int lines() {
            return 1 + this.task.size() + (this.counted ? 1 : 0);
        }

        /** The left end of a line that is this wide. */
        private int left(int lineWidth) {
            return this.toTheRight ? this.near : this.near - lineWidth;
        }

        /** True for the text itself and one pixel around it. */
        private boolean covers(int x, int y) {
            int left = this.left(this.width);
            return x >= left - 2 && x <= left + this.width && y >= this.top - 1 && y <= this.top + this.lines() * LINE_HEIGHT;
        }
    }

    /** The text of a goal, or null while its name is hidden. */
    private Text textOf(int number) {
        StepNode step = this.nodes.get(number).step();
        if (step.nameHidden()) {
            return null;
        }
        boolean toTheRight = this.tree.side()[number] > 0;
        int near = this.x(number) + (toTheRight ? PANE + TEXT_GAP + 1 : -PANE - TEXT_GAP);
        Component name = Component.translatable(step.nameKey());
        boolean next = step.state() == State.NEXT;
        List<FormattedCharSequence> task = !next || step.goalKey() == null ? List.of()
                : this.font.split(Component.translatable(step.goalKey()), toTheRight ? this.right - near : near - this.left);
        task = task.subList(0, Math.min(MAX_TASK_LINES, task.size()));
        boolean counted = next && isCounted(step);
        int width = Math.max(this.font.width(name), counted ? this.countWidth(step) : 0);
        for (FormattedCharSequence line : task) {
            width = Math.max(width, this.font.width(line));
        }
        int lines = 1 + task.size() + (counted ? 1 : 0);
        int top = this.y(number) + (number == this.tree.fork() ? UNDER_THE_BRANCHES - LINE_HEIGHT / 2
                : lines == 1 ? -LINE_HEIGHT / 2 : 1 - lines * LINE_HEIGHT / 2);
        return new Text(near, top, width, toTheRight, name, task, counted);
    }

    private void drawText(GuiGraphics graphics, Text text, StepNode step) {
        int color = switch (step.state()) {
            case EARNED -> BookColors.TEXT;
            case NEXT -> BookColors.GOLD;
            case LOCKED -> BookColors.TEXT_DIM;
        };
        int y = text.top();
        graphics.drawString(this.font, text.name(), text.left(this.font.width(text.name())), y, color, false);
        for (FormattedCharSequence line : text.task()) {
            y += LINE_HEIGHT;
            graphics.drawString(this.font, line, text.left(this.font.width(line)), y, BookColors.TEXT, false);
        }
        if (text.counted()) {
            this.drawCount(graphics, step, text.left(this.countWidth(step)), y + LINE_HEIGHT);
        }
    }

    private static int pipsWidth(StepNode step) {
        return step.goal() <= MAX_PIPS ? step.goal() * PIP + 3 : 0;
    }

    private int countWidth(StepNode step) {
        return pipsWidth(step) + this.font.width(StepHint.countOf(step));
    }

    /** "3 of 5" with a small square for each, filled when it is done. */
    private void drawCount(GuiGraphics graphics, StepNode step, int x, int y) {
        int pips = pipsWidth(step);
        for (int i = 0; pips > 0 && i < step.goal(); i++) {
            int pipX = x + i * PIP;
            graphics.fill(pipX, y + 2, pipX + 4, y + 6, BookColors.GOLD);
            if (i >= step.count()) {
                graphics.fill(pipX + 1, y + 3, pipX + 3, y + 5, BookColors.BOX);
            }
        }
        graphics.drawString(this.font, StepHint.countOf(step), x + pips, y, BookColors.GOLD, false);
    }

    private void drawBranchName(GuiGraphics graphics, int number) {
        int tip = this.tree.tip()[number];
        Component name = Component.translatable(this.nodes.get(number).branchKey());
        int width = this.font.width(name);
        int above = this.state(tip) == State.LOCKED ? SMALL_PANE + 3 : PANE + 3;
        int x = this.x(tip) - width / 2;
        int y = this.y(tip) - above - LINE_HEIGHT;
        graphics.drawString(this.font, name, x, y, BookColors.TEXT_DIM, false);
    }

    // ------------------------------------------------------------------ The hint

    /** Draws the hint of the goal under the cursor. Call it last, after the page's buttons. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        int hovered = this.nodeAt(mouseX, mouseY);
        if (hovered < 0) {
            return;
        }
        TreeNode node = this.nodes.get(hovered);
        HintBox hint = StepHint.of(this.font, this.accent, node.step());
        if (node.beyond()) {
            hint.add(Component.translatable("book.epicfight_sorcery.trials.beyond"), BookColors.TEXT_DIM, HintBox.GAP);
        }
        if (node.opensKey() != null) {
            hint.add(Component.translatable("book.epicfight_sorcery.trials.opens", Component.translatable(node.opensKey()),
                    Component.translatable(node.pageKey())), BookColors.CURSED_ENERGY, HintBox.GAP);
        }
        hint.draw(graphics, mouseX, mouseY, screenWidth, screenHeight);
    }

    /** The goal whose pane is under the cursor, or -1. */
    private int nodeAt(int mouseX, int mouseY) {
        for (int i = 0; i < this.nodes.size(); i++) {
            int half = this.state(i) == State.LOCKED ? SMALL_PANE : PANE;
            if (Math.abs(mouseX - this.x(i)) <= half && Math.abs(mouseY - this.y(i)) <= half) {
                return i;
            }
        }
        return -1;
    }
}
