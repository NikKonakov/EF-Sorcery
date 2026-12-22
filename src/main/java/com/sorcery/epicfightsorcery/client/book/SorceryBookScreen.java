package com.sorcery.epicfightsorcery.client.book;

import java.util.List;

import com.sorcery.epicfightsorcery.book.BookFeat;
import com.sorcery.epicfightsorcery.book.BookRules;
import com.sorcery.epicfightsorcery.book.BookState;
import com.sorcery.epicfightsorcery.book.BookText;
import com.sorcery.epicfightsorcery.book.StandInStyle;
import com.sorcery.epicfightsorcery.book.StylePage;
import com.sorcery.epicfightsorcery.book.network.BookOpenedPayload;
import com.sorcery.epicfightsorcery.book.network.ChoosePathPayload;
import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.StyleBackdrop;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Sorcery book: the mod's own screen with the tabs Path, CE, Style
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
    private static final int PANEL_WIDTH = Backdrop.WIDTH;
    private static final int PANEL_HEIGHT = Backdrop.HEIGHT;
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
    /** The diagram of the Style tab; null on every other tab and for a Human. */
    private StyleDiagramView diagram;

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
        this.diagram = this.tab == BookTab.STYLE && this.shown.isSorcerer() ? this.createDiagram() : null;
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
        if (newTab == BookTab.STYLE && this.tab == BookTab.STYLE) {
            // Part of the stand-in: a second click shows the next made-up state.
            StandInStyle.next();
            ClientBookState.refresh();
        }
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
        this.drawBackdrop(graphics);
        GhostTab.draw(graphics, this.left + MARGIN - 2 + BookTab.values().length * (BookTabButton.WIDTH + TAB_GAP) + 2,
                this.top - BookTabButton.HEIGHT, Util.getMillis(), GhostTab.calm());

        graphics.fill(this.left, this.top, this.left + PANEL_WIDTH, this.top + TITLE_Y + 12, BookColors.PLATE);
        graphics.drawString(this.font, this.tabTitle(), this.left + MARGIN, this.top + TITLE_Y, BookColors.GOLD, false);
        BookIcon.draw(graphics, this.left + PANEL_WIDTH - MARGIN - BookIcon.SIZE, this.top + 3);
        graphics.fill(this.left + MARGIN, this.top + TITLE_Y + 12, this.left + PANEL_WIDTH - MARGIN,
                this.top + TITLE_Y + 13, BookColors.RULE);

        switch (this.tab) {
            case PATH -> this.drawPathTab(graphics);
            case CE -> this.drawCeTab(graphics);
            case STYLE -> this.drawStyleTab(graphics, mouseX, mouseY);
            case FEATS -> this.drawFeatsTab(graphics);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick); // the background with the page, then the buttons
        if (this.tab == BookTab.STYLE && this.diagram != null) {
            this.diagram.drawHint(graphics, mouseX, mouseY, this.width, this.height);
        }
    }

    /** The moving picture of the open page. Collected first, then sent to the graphics card in one go. */
    private void drawBackdrop(GuiGraphics graphics) {
        graphics.pose().pushPose();
        graphics.pose().translate(this.left, this.top, 0.0F);
        graphics.drawManaged(() -> this.tab.backdrop().draw(graphics::fill, Util.getMillis()));
        graphics.pose().popPose();
    }

    private Component tabTitle() {
        Component title = Component.translatable(this.tab.titleKey());
        if (this.tab == BookTab.STYLE) {
            return Component.translatable("book.epicfight_sorcery.style.title", title,
                    Component.translatable("book.epicfight_sorcery.technique.divergent_fist"));
        }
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
        this.plate(graphics, this.left + MARGIN, this.top + BODY_Y + CARD_HEIGHT + 6,
                Math.min(CONTENT_WIDTH, this.font.width(hint)), this.linesOf(hint, CONTENT_WIDTH, 2));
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

            Component what = Component.translatable(BookText.descriptionKey(step));
            int lines = this.linesOf(what, CONTENT_WIDTH - CE_BADGE_SIZE - 6, 2);
            int nameWidth = this.font.width(Component.translatable(BookText.nameKey(step)));
            this.plate(graphics, textX, y, nameWidth, 1);
            this.plate(graphics, textX, y + 11, this.widthOf(what, CONTENT_WIDTH - CE_BADGE_SIZE - 6), lines);
            graphics.drawString(this.font, Component.translatable(BookText.nameKey(step)), textX, y,
                    open ? BookColors.TEXT : BookColors.TEXT_DIM, false);
            Component status = Component.translatable(open
                    ? "book.epicfight_sorcery.state.open" : "book.epicfight_sorcery.state.locked");
            this.plate(graphics, this.left + PANEL_WIDTH - MARGIN - this.font.width(status), y, this.font.width(status), 1);
            graphics.drawString(this.font, status, this.left + PANEL_WIDTH - MARGIN - this.font.width(status), y,
                    open ? BookColors.GREEN : BookColors.TEXT_DIM, false);

            this.drawWrapped(graphics, what, textX, y + 11,
                    CONTENT_WIDTH - CE_BADGE_SIZE - 6, BookColors.TEXT_DIM, 2);

            y += CE_ROW_HEIGHT;
            number++;
        }
    }

    // ------------------------------------------------------------------ Style tab

    private StyleDiagramView createDiagram() {
        return new StyleDiagramView(this.font, StylePage.nodes(this.shown.style()),
                this.left + StyleBackdrop.CENTER_X, this.top + StyleBackdrop.CENTER_Y);
    }

    private void drawStyleTab(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!this.shown.isSorcerer()) {
            this.drawSorcererOnly(graphics);
            return;
        }
        if (this.diagram == null) {
            // The tab was clicked a moment ago; init() makes the diagram at the next tick.
            return;
        }
        this.diagram.draw(graphics, mouseX, mouseY);
        Component preview = Component.translatable("book.epicfight_sorcery.style.preview",
                StandInStyle.number(), StandInStyle.count());
        int y = this.top + PANEL_HEIGHT - 12;
        this.plate(graphics, this.left + MARGIN, y, this.font.width(preview), 1);
        graphics.drawString(this.font, preview, this.left + MARGIN, y, BookColors.TEXT_DIM, false);
    }

    // ------------------------------------------------------------------ Feats tab

    private void drawFeatsTab(GuiGraphics graphics) {
        List<BookFeat> feats = this.shown.feats();
        if (feats.isEmpty()) {
            Component none = Component.translatable("book.epicfight_sorcery.feats.none");
            this.plate(graphics, this.left + MARGIN, this.top + BODY_Y + 4, this.font.width(none), 1);
            this.drawWrapped(graphics, none, this.left + MARGIN, this.top + BODY_Y + 4, CONTENT_WIDTH, BookColors.TEXT_DIM, 3);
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
                Component what = Component.translatable(feat.descriptionKey());
                this.plate(graphics, x, y, columnWidth, 1 + this.linesOf(what, columnWidth, 3));
                graphics.drawString(this.font, Component.translatable(feat.nameKey()), x, y, BookColors.GOLD, false);
                this.drawWrapped(graphics, what, x, y + 10,
                        columnWidth, BookColors.TEXT_DIM, 3);
            } else {
                // A feat that is not found yet keeps its secret.
                this.plate(graphics, x, y, this.font.width("???"), 1);
                graphics.drawString(this.font, "???", x, y, BookColors.TEXT_DIM, false);
            }
        }
    }

    // ------------------------------------------------------------------ Shared helpers

    /** The message a Human sees on the CE and Style tabs. */
    private void drawSorcererOnly(GuiGraphics graphics) {
        // A Human who already used the cards cannot choose any more; only the relic is left.
        boolean canChoose = BookRules.canStillChoose(this.shown.path(), this.shown.pathChosen());
        Component text = Component.translatable(canChoose
                ? "book.epicfight_sorcery.sorcerer_only" : "book.epicfight_sorcery.sorcerer_only.chosen");
        this.plate(graphics, this.left + MARGIN, this.top + BODY_Y + 4, CONTENT_WIDTH, this.linesOf(text, CONTENT_WIDTH, 4));
        this.drawWrapped(graphics, text,
                this.left + MARGIN, this.top + BODY_Y + 4, CONTENT_WIDTH, BookColors.TEXT_DIM, 4);
    }

    /** The dark ground behind {@code lines} lines of text at (x, y). */
    private void plate(GuiGraphics graphics, int x, int y, int width, int lines) {
        graphics.fill(x - 3, y - 3, x + width + 3, y + lines * this.font.lineHeight + 1, BookColors.PLATE);
    }

    /** The width of the longest line that {@link #drawWrapped} will draw. */
    private int widthOf(Component text, int width) {
        int longest = 0;
        for (FormattedCharSequence line : this.font.split(text, width)) {
            longest = Math.max(longest, this.font.width(line));
        }
        return longest;
    }

    /** How many lines {@link #drawWrapped} will draw. */
    private int linesOf(Component text, int width, int maxLines) {
        return Math.min(maxLines, this.font.split(text, width).size());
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
