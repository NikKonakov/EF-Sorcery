package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.combat.special.SpecialIcons;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.progress.book.BookMove;
import com.sorcery.epicfightsorcery.progress.book.MovesPage;
import com.sorcery.epicfightsorcery.progress.book.StyleProgress.SpecialGoal;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The plate beside the steps while the next one asks for kills with each special: the icon of every special, as in
 * the slot on the screen, and how many kills it still needs, or a tick once it has them all. On the cursor stands
 * what the Moves page says about that special, and its count.
 * <p>
 * It stands where the plate with the player's style stands later: nobody has chosen a style before Rhythm.
 */
final class KillsLeftView {

    static final int WIDTH = 66;
    /** The icons of the specials at half their size. */
    private static final float ICON_SCALE = 0.5F;
    private static final int ICON = (int) (StyleSign.SIZE * ICON_SCALE);
    private static final int ROW = ICON + 2;
    private static final int HEAD = 15;
    /** More rows than this would reach the last step of the spiral; then they stand in two columns. */
    private static final int ROWS_IN_ONE_COLUMN = 5;
    /** From an icon to its number. */
    private static final int GAP = 5;

    private final Font font;
    private final UiAccent accent;
    private final FightingStyle style;
    private final List<SpecialGoal> specials;
    private final int left;
    private final int top;
    private final int columns;

    /** @param left the plate's corner on the screen */
    KillsLeftView(Font font, UiAccent accent, FightingStyle style, List<SpecialGoal> specials, int left, int top) {
        this.font = font;
        this.accent = accent;
        this.style = style;
        this.specials = specials;
        this.left = left;
        this.top = top;
        this.columns = columnsFor(specials.size());
    }

    static int columnsFor(int specials) {
        return specials > ROWS_IN_ONE_COLUMN ? 2 : 1;
    }

    /** How high the plate is with this many specials. */
    static int heightFor(int specials) {
        int columns = columnsFor(specials);
        return HEAD + (specials + columns - 1) / columns * ROW + 2;
    }

    void draw(GuiGraphics graphics) {
        UiTheme.hint(graphics, this.left, this.top, WIDTH, heightFor(this.specials.size()), this.accent);
        Component head = Component.translatable("book.epicfight_sorcery.style.kills_left");
        graphics.drawString(this.font, head, this.left + (WIDTH - this.font.width(head) + 1) / 2, this.top + 4, BookColors.GOLD, false);
        for (int i = 0; i < this.specials.size(); i++) {
            this.drawSpecial(graphics, this.specials.get(i), this.xOf(i), this.yOf(i));
        }
    }

    private void drawSpecial(GuiGraphics graphics, SpecialGoal special, int x, int y) {
        boolean done = special.left() == 0;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(ICON_SCALE, ICON_SCALE, 1.0F);
        graphics.blit(BrawlerColour.ofIcon(SpecialIcons.of(special.move())), 0, 0, 0.0F, 0.0F, StyleSign.SIZE, StyleSign.SIZE, StyleSign.SIZE, StyleSign.SIZE);
        graphics.pose().popPose();
        int next = x + ICON + GAP;
        if (done) {
            PixelIcon.CHECK.draw(graphics, next - 1, y + (ICON - PixelIcon.CHECK.height()) / 2, BookColors.GREEN);
        } else {
            graphics.drawString(this.font, Component.literal(Integer.toString(special.left())), next, y + (ICON - this.font.lineHeight) / 2 + 1,
                    BookColors.TEXT, false);
        }
    }

    /** One column stands in the middle of the plate, two share it. */
    private int xOf(int place) {
        int column = WIDTH / this.columns;
        return this.left + place % this.columns * column + (this.columns == 1 ? (WIDTH - ICON - GAP - PixelIcon.CHECK.width()) / 2 : 3);
    }

    private int yOf(int place) {
        return this.top + HEAD + place / this.columns * ROW;
    }

    /** Draws the hint of the special under the cursor. Call it last, after the page's buttons. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        int column = WIDTH / this.columns;
        for (int i = 0; i < this.specials.size(); i++) {
            int x = this.left + i % this.columns * column;
            int y = this.yOf(i) - 1;
            if (mouseX >= x && mouseX < x + column && mouseY >= y && mouseY < y + ROW) {
                this.hintOf(this.specials.get(i)).draw(graphics, mouseX, mouseY, screenWidth, screenHeight);
                return;
            }
        }
    }

    private HintBox hintOf(SpecialGoal special) {
        SpecialMove move = special.move();
        HintBox hint = MovesPage.of(this.style).stream().filter(line -> line.id().equals(move.id())).findFirst()
                .map(line -> MovesView.hintWithMoment(this.font, this.accent, this.style, line))
                .orElseGet(() -> new HintBox(this.font, this.accent).add(Component.translatable(BookMove.nameKey(move.id())), BookColors.GOLD, 0));
        Component count = Component.translatable("book.epicfight_sorcery.style.count", special.done(), special.goal());
        return hint.add(Component.translatable("book.epicfight_sorcery.style.goal_and_count",
                Component.translatable("book.epicfight_sorcery.style.kills_with_it"), count),
                special.left() == 0 ? BookColors.GREEN : BookColors.GOLD, HintBox.GAP);
    }
}
