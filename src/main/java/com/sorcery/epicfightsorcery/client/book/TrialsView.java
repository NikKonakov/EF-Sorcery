package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookRules;
import com.sorcery.epicfightsorcery.book.BookState;
import com.sorcery.epicfightsorcery.book.StepNode;
import com.sorcery.epicfightsorcery.book.TrialsPage;
import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.TrialsDawn;
import com.sorcery.epicfightsorcery.client.book.backdrop.TrialsLight;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The Trials page: the tree of deeds and, at the foot, the one that is closest. What is on it was
 * decided in {@code book/TrialsPage}.
 */
final class TrialsView {

    private static final int MARGIN = 10;
    /** Where the tree stands, and the line with the next deed under it. */
    static final int GROUND = 178;
    private static final int LINE_Y = Backdrop.HEIGHT - 12;

    /** The light of the page. It is kept while the game runs, so that new gold is seen growing also at the next opening. */
    private static final TrialsDawn DAWN = new TrialsDawn();

    private final Font font;
    private final TrialsPage page;
    private final GoalTreeView tree;
    private final int left;
    private final int top;
    /** True while a new player can become a Sorcerer also with the cards of the Path page. */
    private final boolean canChoose;

    /** @param left the page's corner on the screen */
    TrialsView(Font font, UiAccent accent, BookState state, int left, int top) {
        this.font = font;
        this.page = TrialsPage.of(state);
        this.canChoose = BookRules.canStillChoose(state.path(), state.pathChosen());
        this.left = left;
        this.top = top;
        this.tree = new GoalTreeView(font, accent, this.page.nodes(), this.page.nearest(),
                left + MARGIN, left + Backdrop.WIDTH - MARGIN, top + GROUND);
        showLight(this.page);
    }

    /**
     * Tells the background what the player has done. The screen calls it at the click on the tab: the
     * background shows at once, and the page is made one tick later.
     */
    static void showLight(BookState state) {
        showLight(TrialsPage.of(state));
    }

    private static void showLight(TrialsPage page) {
        DAWN.show(TrialsLight.of(page.trunk(), page.fists(), page.defense(), page.allDone()), Util.getMillis());
    }

    /** For the backdrop and the frame of the page. */
    static TrialsLight lightAt(long millis) {
        return DAWN.at(millis);
    }

    /** "Trials: 3 of 6 done". */
    Component title(Component name) {
        return Component.translatable("book.epicfight_sorcery.trials.count", name, this.page.done(), this.page.total());
    }

    void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        this.tree.draw(graphics, mouseX, mouseY);
        this.drawLine(graphics, this.nextDeed(), this.left + MARGIN, BookColors.GOLD);
        if (this.canChoose) {
            Component or = Component.translatable("book.epicfight_sorcery.trials.or_choose");
            this.drawLine(graphics, or, this.left + Backdrop.WIDTH - MARGIN - this.font.width(or), BookColors.TEXT_DIM);
        }
    }

    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        this.tree.drawHint(graphics, mouseX, mouseY, screenWidth, screenHeight);
    }

    private Component nextDeed() {
        if (this.page.nearest() < 0) {
            return Component.translatable("book.epicfight_sorcery.trials.all_done");
        }
        StepNode deed = this.page.nodes().get(this.page.nearest()).step();
        Component name = Component.translatable(deed.nameKey());
        return GoalTreeView.isCounted(deed)
                ? Component.translatable("book.epicfight_sorcery.trials.next_counted", name, StepHint.countOf(deed))
                : Component.translatable("book.epicfight_sorcery.trials.next", name);
    }

    private void drawLine(GuiGraphics graphics, Component text, int x, int color) {
        int y = this.top + LINE_Y;
        graphics.fill(x - 3, y - 2, x + this.font.width(text) + 2, y + this.font.lineHeight, GoalTreeView.PLATE);
        graphics.drawString(this.font, text, x, y, color, false);
    }
}
