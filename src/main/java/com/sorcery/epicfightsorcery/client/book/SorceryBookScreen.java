package com.sorcery.epicfightsorcery.client.book;

import java.util.List;

import com.sorcery.epicfightsorcery.book.BookFeat;
import com.sorcery.epicfightsorcery.book.BookRules;
import com.sorcery.epicfightsorcery.book.BookState;
import com.sorcery.epicfightsorcery.book.BookText;
import com.sorcery.epicfightsorcery.book.StatGrade;
import com.sorcery.epicfightsorcery.book.TechniqueStats;
import com.sorcery.epicfightsorcery.book.network.BookOpenedPayload;
import com.sorcery.epicfightsorcery.book.network.ChoosePathPayload;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Sorcery book: the mod's own screen with the tabs Path, CE, Technique
 * and Feats (design doc section 11). It is a plain Minecraft screen, so an
 * Epic Fight update cannot break it.
 * <p>
 * The screen only draws {@link ClientBookState}. The one thing it can ask
 * for is the path choice, and the server decides that.
 * <p>
 * Buttons (tabs, cards, confirm) are widgets, created in {@link #init()}.
 * Everything else is painted in {@link #renderBackground}, which Minecraft
 * calls before it draws the widgets.
 */
public class SorceryBookScreen extends Screen {

    // --- Layout, in GUI pixels. With the tabs the book is 300 x 220, which fits
    // --- Minecraft's smallest GUI of 320 x 240, so it works at every GUI scale.
    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 196;
    private static final int MARGIN = 10;
    private static final int CONTENT_WIDTH = PANEL_WIDTH - 2 * MARGIN;
    private static final int TITLE_Y = 8;
    /** Where a tab's own content starts, below the title and its rule. */
    private static final int BODY_Y = 26;
    private static final int TAB_GAP = 2;

    private static final int CARD_GAP = 6;
    private static final int CARD_WIDTH = (CONTENT_WIDTH - 2 * CARD_GAP) / 3;
    private static final int CARD_HEIGHT = 114;
    private static final int CONFIRM_WIDTH = 170;
    private static final int CONFIRM_HEIGHT = 20;

    private static final int CE_ROW_HEIGHT = 38;
    private static final int CE_BADGE_SIZE = 20;

    private static final int STAT_CIRCLE_RADIUS = 36;
    private static final int FEAT_COLUMNS = 2;
    private static final int FEAT_ROW_HEIGHT = 40;
    private static final int FEAT_COLUMN_GAP = 8;

    /** The tab that was open last time, so the book reopens where the player left it. */
    private static BookTab lastTab = BookTab.PATH;

    private BookTab tab = lastTab;
    /** The snapshot the widgets were built from. A newer one triggers a rebuild. */
    private BookState shown = BookState.EMPTY;
    /** The card the player clicked but has not confirmed yet, or null. */
    private SorceryPath selected;
    /** Set when the widgets must be rebuilt; done in {@link #tick()}, never in the middle of a click. */
    private boolean needsRebuild;

    private int left;
    private int top;

    public SorceryBookScreen() {
        super(Component.translatable("book.epicfight_sorcery.title"));
    }

    /** Opens the book and tells the server, which then hides the "!" icon. */
    public static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        PacketDistributor.sendToServer(new BookOpenedPayload());
        minecraft.setScreen(new SorceryBookScreen());
    }

    @Override
    protected void init() {
        this.shown = ClientBookState.get();
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = (this.height - PANEL_HEIGHT - BookTabButton.HEIGHT) / 2 + BookTabButton.HEIGHT;

        int tabX = this.left + MARGIN - 2;
        // The tabs overlap the panel's top border by one pixel, so the open tab joins the page.
        int tabY = this.top - BookTabButton.HEIGHT + 1;
        for (BookTab bookTab : BookTab.values()) {
            this.addRenderableWidget(new BookTabButton(tabX, tabY, bookTab, bookTab == this.tab,
                    () -> this.selectTab(bookTab)));
            tabX += BookTabButton.WIDTH + TAB_GAP;
        }

        if (this.tab == BookTab.PATH) {
            this.initPathTab();
        }
    }

    private void initPathTab() {
        boolean canChoose = BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen());
        if (!canChoose) {
            this.selected = null;
        }

        int cardX = this.left + MARGIN;
        for (SorceryPath path : SorceryPath.values()) {
            PathCardButton card = new PathCardButton(cardX, this.top + BODY_Y, CARD_WIDTH, CARD_HEIGHT,
                    path, this.markFor(path, canChoose), () -> this.selectCard(path));
            // An inactive widget ignores clicks: locked cards, and every card once the choice is made.
            card.active = canChoose && path.playable();
            this.addRenderableWidget(card);
            cardX += CARD_WIDTH + CARD_GAP;
        }

        if (canChoose && this.selected != null) {
            Component label = Component.translatable("book.epicfight_sorcery.path.confirm",
                    Component.translatable(BookText.nameKey(this.selected)));
            this.addRenderableWidget(Button.builder(label, button -> this.confirmChoice())
                    .bounds(this.left + (PANEL_WIDTH - CONFIRM_WIDTH) / 2,
                            this.top + PANEL_HEIGHT - MARGIN - CONFIRM_HEIGHT,
                            CONFIRM_WIDTH, CONFIRM_HEIGHT)
                    .build());
        }
    }

    private PathCardButton.Mark markFor(SorceryPath path, boolean canChoose) {
        if (!path.playable()) {
            return PathCardButton.Mark.LOCKED;
        }
        if (!canChoose) {
            return path == this.shown.path() ? PathCardButton.Mark.CURRENT : PathCardButton.Mark.NONE;
        }
        return path == this.selected ? PathCardButton.Mark.SELECTED : PathCardButton.Mark.NONE;
    }

    private void selectTab(BookTab newTab) {
        this.tab = newTab;
        lastTab = newTab;
        this.selected = null;
        this.needsRebuild = true;
    }

    private void selectCard(SorceryPath path) {
        this.selected = path;
        this.needsRebuild = true;
    }

    private void confirmChoice() {
        if (this.selected != null) {
            // Only a request: the server checks it. If it agrees, the player data changes and the
            // client gets the new state on the next tick.
            PacketDistributor.sendToServer(new ChoosePathPayload(this.selected));
            this.selected = null;
            this.needsRebuild = true;
        }
    }

    @Override
    public void tick() {
        super.tick();
        // A new snapshot is a new object, so comparing references is enough to notice it.
        BookState latest = ClientBookState.get();
        if (latest != this.shown && latest.hasNew()) {
            // Progress arrived while the book is open. The player is looking at it, so tell the
            // server again that the book was seen; otherwise the "!" icon would show on closing.
            // This cannot repeat forever: the server's answer has the flag cleared.
            PacketDistributor.sendToServer(new BookOpenedPayload());
        }
        if (this.needsRebuild || latest != this.shown) {
            this.needsRebuild = false;
            this.rebuildWidgets(); // removes all widgets and runs init() again
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // The key that opens the book also closes it. Escape is handled by Screen itself.
        if (BookKeys.OPEN_BOOK.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** False keeps a single-player world running while the book is open. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick); // the usual blur and dimming

        graphics.fill(this.left - 1, this.top - 1, this.left + PANEL_WIDTH + 1, this.top + PANEL_HEIGHT + 1,
                BookColors.PANEL_BORDER);
        graphics.fill(this.left, this.top, this.left + PANEL_WIDTH, this.top + PANEL_HEIGHT, BookColors.PANEL);

        graphics.drawString(this.font, this.tabTitle(), this.left + MARGIN, this.top + TITLE_Y, BookColors.GOLD, false);
        BookIcon.draw(graphics, this.left + PANEL_WIDTH - MARGIN - BookIcon.SIZE, this.top + 3);
        graphics.fill(this.left + MARGIN, this.top + TITLE_Y + 12, this.left + PANEL_WIDTH - MARGIN,
                this.top + TITLE_Y + 13, BookColors.RULE);

        switch (this.tab) {
            case PATH -> this.drawPathTab(graphics);
            case CE -> this.drawCeTab(graphics);
            case TECHNIQUE -> this.drawTechniqueTab(graphics);
            case FEATS -> this.drawFeatsTab(graphics);
        }
    }

    private Component tabTitle() {
        Component title = Component.translatable(this.tab.titleKey());
        if (this.tab == BookTab.FEATS) {
            return Component.translatable("book.epicfight_sorcery.feats.count", title,
                    this.shown.doneFeatCount(), this.shown.feats().size());
        }
        return title;
    }

    // ------------------------------------------------------------------ Path tab

    private void drawPathTab(GuiGraphics graphics) {
        // The cards and the confirm button are widgets; only the line under the cards is painted here.
        Component hint;
        if (!BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen())) {
            hint = Component.translatable("book.epicfight_sorcery.path.hint.chosen",
                    Component.translatable(BookText.nameKey(this.shown.path())));
        } else if (this.selected != null) {
            hint = Component.translatable("book.epicfight_sorcery.path.hint.confirm");
        } else {
            hint = Component.translatable("book.epicfight_sorcery.path.hint.pick");
        }
        this.drawWrapped(graphics, hint, this.left + MARGIN, this.top + BODY_Y + CARD_HEIGHT + 6,
                CONTENT_WIDTH, BookColors.TEXT_DIM, 2);
    }

    // ------------------------------------------------------------------ CE tab

    private void drawCeTab(GuiGraphics graphics) {
        if (!this.shown.isSorcerer()) {
            this.drawSorcererOnly(graphics);
            return;
        }

        int x = this.left + MARGIN;
        int y = this.top + BODY_Y + 2;
        int textX = x + CE_BADGE_SIZE + 6;
        int number = 1;
        for (CeStep step : CeStep.values()) {
            boolean open = this.shown.ceSteps().contains(step);

            // A numbered box: gold frame when the step is open.
            graphics.fill(x, y, x + CE_BADGE_SIZE, y + CE_BADGE_SIZE, open ? BookColors.GOLD : BookColors.BOX_BORDER);
            graphics.fill(x + 1, y + 1, x + CE_BADGE_SIZE - 1, y + CE_BADGE_SIZE - 1,
                    open ? BookColors.BOX : BookColors.BOX_LOCKED);
            String digit = Integer.toString(number);
            graphics.drawString(this.font, digit, x + (CE_BADGE_SIZE - this.font.width(digit)) / 2 + 1, y + 6,
                    open ? BookColors.GOLD : BookColors.TEXT_DIM, false);

            graphics.drawString(this.font, Component.translatable(BookText.nameKey(step)), textX, y,
                    open ? BookColors.TEXT : BookColors.TEXT_DIM, false);
            Component status = Component.translatable(open
                    ? "book.epicfight_sorcery.state.open" : "book.epicfight_sorcery.state.locked");
            graphics.drawString(this.font, status, this.left + PANEL_WIDTH - MARGIN - this.font.width(status), y,
                    open ? BookColors.GREEN : BookColors.TEXT_DIM, false);

            this.drawWrapped(graphics, Component.translatable(BookText.descriptionKey(step)), textX, y + 11,
                    CONTENT_WIDTH - CE_BADGE_SIZE - 6, BookColors.TEXT_DIM, 2);

            y += CE_ROW_HEIGHT;
            number++;
        }
    }

    // ------------------------------------------------------------------ Technique tab

    private void drawTechniqueTab(GuiGraphics graphics) {
        if (!this.shown.isSorcerer()) {
            this.drawSorcererOnly(graphics);
            return;
        }

        List<TechniqueStats.Stat> stats = TechniqueStats.DIVERGENT_FIST;
        int bodyTop = this.top + BODY_Y;

        // Left: the stat circle.
        this.drawStatCircle(graphics, stats, this.left + MARGIN + 52, bodyTop + 52);

        // Middle: the same stats as a list, in the circle's order.
        int listX = this.left + 124;
        int y = bodyTop + 4;
        graphics.drawString(this.font, Component.translatable("book.epicfight_sorcery.technique.divergent_fist"),
                listX, y, BookColors.GOLD, false);
        y += 12;
        for (TechniqueStats.Stat stat : stats) {
            graphics.drawString(this.font, Component.translatable(stat.nameKey()), listX, y, BookColors.TEXT, false);
            graphics.drawString(this.font, stat.grade().letter(), listX + 62, y, stat.grade().color(), false);
            y += 10;
        }

        // Right: the ladder. Reached stages are green, the current one gold, later ones dim.
        int ladderX = this.left + 214;
        y = bodyTop + 4;
        graphics.drawString(this.font, Component.translatable("book.epicfight_sorcery.technique.ladder"),
                ladderX, y, BookColors.GOLD, false);
        y += 12;
        TechniqueStage current = this.shown.stage();
        for (TechniqueStage stage : TechniqueStage.values()) {
            if (stage == TechniqueStage.NONE) {
                continue;
            }
            boolean isCurrent = stage == current;
            int color = isCurrent ? BookColors.GOLD : this.shown.hasReached(stage) ? BookColors.GREEN : BookColors.TEXT_DIM;
            if (isCurrent) {
                graphics.drawString(this.font, ">", ladderX, y, color, false);
            }
            graphics.drawString(this.font, Component.translatable(BookText.nameKey(stage)), ladderX + 8, y, color, false);
            y += 10;
        }

        // Bottom: what the technique does, then what the current stage adds.
        int textY = bodyTop + 108;
        graphics.fill(this.left + MARGIN, textY - 4, this.left + PANEL_WIDTH - MARGIN, textY - 3, BookColors.RULE);
        textY = this.drawWrapped(graphics, Component.translatable("book.epicfight_sorcery.technique.divergent_fist.desc"),
                this.left + MARGIN, textY, CONTENT_WIDTH, BookColors.TEXT_DIM, 2);
        Component stageLine = Component.translatable("book.epicfight_sorcery.technique.stage_line",
                Component.translatable(BookText.nameKey(current)), Component.translatable(BookText.descriptionKey(current)));
        this.drawWrapped(graphics, stageLine, this.left + MARGIN, textY + 3, CONTENT_WIDTH, BookColors.TEXT, 3);
    }

    /**
     * Draws the seven-sided stat circle: guide rings, spokes, the filled shape
     * of this technique, and a coloured letter at each corner.
     */
    private void drawStatCircle(GuiGraphics graphics, List<TechniqueStats.Stat> stats, int centerX, int centerY) {
        int corners = stats.size();
        float pixelsPerPoint = STAT_CIRCLE_RADIUS / (float) StatGrade.MAX_POINTS;

        // Guide rings at C and S (3 and 6 points), and a spoke to every corner.
        for (int points = 3; points <= StatGrade.MAX_POINTS; points += 3) {
            StatCircleGeometry.outline(StatCircleGeometry.ring(corners, centerX, centerY, points * pixelsPerPoint),
                    (px, py) -> graphics.fill(px, py, px + 1, py + 1, BookColors.RULE));
        }
        float[][] outer = StatCircleGeometry.ring(corners, centerX, centerY, STAT_CIRCLE_RADIUS);
        for (float[] corner : outer) {
            StatCircleGeometry.line(centerX, centerY, Math.round(corner[0]), Math.round(corner[1]),
                    (px, py) -> graphics.fill(px, py, px + 1, py + 1, BookColors.RULE));
        }

        // The technique's own shape: each corner sits as far out as its letter is good.
        float[] radii = new float[corners];
        for (int i = 0; i < corners; i++) {
            radii[i] = Math.min(stats.get(i).grade().ringPoints(), StatGrade.MAX_POINTS) * pixelsPerPoint;
        }
        float[][] shape = StatCircleGeometry.polygon(radii, centerX, centerY);
        for (StatCircleGeometry.Span span : StatCircleGeometry.fill(shape)) {
            graphics.fill(span.x0(), span.y(), span.x1(), span.y() + 1, 0x807A5CC8); // see-through purple
        }
        StatCircleGeometry.outline(shape, (px, py) -> graphics.fill(px, py, px + 1, py + 1, BookColors.PANEL_BORDER));

        // Letters just outside the outer ring, in the grade's colour.
        float[][] labels = StatCircleGeometry.ring(corners, centerX, centerY, STAT_CIRCLE_RADIUS + 8);
        for (int i = 0; i < corners; i++) {
            StatGrade grade = stats.get(i).grade();
            String letter = grade.letter();
            graphics.drawString(this.font, letter, Math.round(labels[i][0]) - this.font.width(letter) / 2,
                    Math.round(labels[i][1]) - this.font.lineHeight / 2, grade.color(), false);
        }
    }

    // ------------------------------------------------------------------ Feats tab

    private void drawFeatsTab(GuiGraphics graphics) {
        List<BookFeat> feats = this.shown.feats();
        if (feats.isEmpty()) {
            this.drawWrapped(graphics, Component.translatable("book.epicfight_sorcery.feats.none"),
                    this.left + MARGIN, this.top + BODY_Y + 4, CONTENT_WIDTH, BookColors.TEXT_DIM, 3);
            return;
        }

        int columnWidth = (CONTENT_WIDTH - FEAT_COLUMN_GAP) / FEAT_COLUMNS;
        int rows = (PANEL_HEIGHT - BODY_Y - MARGIN / 2) / FEAT_ROW_HEIGHT;
        // Feats fill the left column top to bottom, then the right one. Extra feats are not drawn yet.
        for (int i = 0; i < Math.min(feats.size(), rows * FEAT_COLUMNS); i++) {
            BookFeat feat = feats.get(i);
            int x = this.left + MARGIN + (i / rows) * (columnWidth + FEAT_COLUMN_GAP);
            int y = this.top + BODY_Y + 2 + (i % rows) * FEAT_ROW_HEIGHT;
            if (feat.done()) {
                graphics.drawString(this.font, Component.translatable(feat.nameKey()), x, y, BookColors.GOLD, false);
                this.drawWrapped(graphics, Component.translatable(feat.descriptionKey()), x, y + 10,
                        columnWidth, BookColors.TEXT_DIM, 3);
            } else {
                // A feat that is not found yet keeps its secret.
                graphics.drawString(this.font, "???", x, y, BookColors.TEXT_DIM, false);
            }
        }
    }

    // ------------------------------------------------------------------ Shared helpers

    /** The message a Human sees on the CE and Technique tabs. */
    private void drawSorcererOnly(GuiGraphics graphics) {
        // A Human who already used the cards cannot choose any more; only the relic is left.
        boolean canChoose = BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen());
        Component text = Component.translatable(canChoose
                ? "book.epicfight_sorcery.sorcerer_only" : "book.epicfight_sorcery.sorcerer_only.chosen");
        this.drawWrapped(graphics, text,
                this.left + MARGIN, this.top + BODY_Y + 4, CONTENT_WIDTH, BookColors.TEXT_DIM, 4);
    }

    /**
     * Draws text wrapped to a width, at most {@code maxLines} lines.
     *
     * @return the y position just below the last line drawn
     */
    private int drawWrapped(GuiGraphics graphics, Component text, int x, int y, int width, int color, int maxLines) {
        List<FormattedCharSequence> lines = this.font.split(text, width);
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            graphics.drawString(this.font, lines.get(i), x, y, color, false);
            y += this.font.lineHeight;
        }
        return y;
    }
}
