package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookMove;
import com.sorcery.epicfightsorcery.book.BookMove.Group;
import com.sorcery.epicfightsorcery.book.MovesPage;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Draws the guide to the moves of one fighting style on the Style page: on the left the ordinary
 * hits and what every Sorcerer can do, on the right the specials. The list is
 * {@link MovesPage}'s; the key of a part stands once, at its head.
 * <p>
 * The words on the page are short. The whole description of a move shows on the cursor.
 */
final class MovesView {

    // The page below its title, in GUI pixels from the page's corner.
    private static final int LEFT_X = 10;
    private static final int LEFT_WIDTH = 124;
    private static final int RIGHT_X = 146;
    private static final int RIGHT_WIDTH = 144;
    private static final int TOP = 30;
    private static final int ENERGY_TOP = 96;
    private static final int BOTTOM = 192;
    /** From the top of a part's title to its first move. */
    private static final int HEAD = 16;
    private static final int HIT_ROW = 14;
    private static final int ENERGY_ROW = 17;
    /** Where the names begin on the left. They move aside for a long key name, but not further than this. */
    private static final int NAMES_X = 53;
    private static final int NAMES_X_MOST = 80;
    private static final int SPACE = 5;

    private static final int HINT_WIDTH = 170;
    private static final int HINT_PADDING = 5;
    private static final int HINT_GAP = 3;
    /** In front of the page and its buttons, where Minecraft puts its own tooltips. */
    private static final float HINT_DEPTH = 400.0F;
    private static final int SOLID = 0xFF000000;

    /** Where a move stands on the screen, for the hint on the cursor. */
    private record Row(BookMove move, int x, int y, int width, int height) {
        boolean holds(int pointX, int pointY) {
            return pointX >= this.x && pointX < this.x + this.width && pointY >= this.y && pointY < this.y + this.height;
        }
    }

    private final Font font;
    private final UiAccent accent;
    private final List<BookMove> moves;
    private final Component note;
    private final int left;
    private final int top;
    /** Filled anew by every drawing. */
    private final List<Row> rows = new ArrayList<>();

    /** @param left the page's corner on the screen */
    MovesView(Font font, UiAccent accent, FightingStyle style, int left, int top) {
        this.font = font;
        this.accent = accent;
        this.moves = MovesPage.of(style);
        this.note = noteOf(style);
        this.left = left;
        this.top = top;
    }

    private static Component noteOf(FightingStyle style) {
        if (style == FightingStyle.FOLDING) {
            ChaseRules.Limits limits = SorceryConfig.chaseLimits();
            return Component.translatable(MovesPage.noteKey(style), limits.leaps(), Math.min(limits.leaps(), limits.leapsUncharged()));
        }
        return Component.translatable(MovesPage.noteKey(style));
    }

    void draw(GuiGraphics graphics) {
        this.rows.clear();
        // One dark ground for all texts: stars and dust would make them hard to read.
        graphics.fill(this.left + LEFT_X - 4, this.top + TOP - 5, this.left + RIGHT_X + RIGHT_WIDTH + 4, this.top + BOTTOM + 1,
                BookColors.PLATE);
        this.drawHits(graphics, this.left + LEFT_X, this.top + TOP);
        this.drawEnergy(graphics, this.left + LEFT_X, this.top + ENERGY_TOP);
        this.drawSpecials(graphics, this.left + RIGHT_X, this.top + TOP);
    }

    private void drawHits(GuiGraphics graphics, int x, int y) {
        List<BookMove> hits = MovesPage.part(this.moves, Group.HITS);
        this.drawHead(graphics, Group.HITS, hits.get(0), x, y, LEFT_WIDTH);
        y += HEAD;
        for (BookMove move : hits) {
            graphics.drawString(this.font, Component.translatable(move.when().nameKey()), x, y, BookColors.TEXT_DIM, false);
            graphics.drawString(this.font, Component.translatable(move.nameKey()), x + NAMES_X, y, BookColors.TEXT, false);
            this.rows.add(new Row(move, x, y - 2, LEFT_WIDTH, HIT_ROW));
            y += HIT_ROW;
        }
    }

    /** Here every move has a key of its own, so the key stands in its line. */
    private void drawEnergy(GuiGraphics graphics, int x, int y) {
        List<BookMove> energy = MovesPage.part(this.moves, Group.ENERGY);
        this.drawHead(graphics, Group.ENERGY, null, x, y, LEFT_WIDTH);
        y += HEAD + 1;
        int most = NAMES_X_MOST - SPACE;
        int names = NAMES_X;
        for (BookMove move : energy) {
            names = Math.max(names, KeySign.of(move.key()).width(this.font, most) + SPACE);
        }
        for (BookMove move : energy) {
            KeySign.of(move.key()).draw(graphics, this.font, x, y, most);
            Component name = Component.translatable(move.nameKey());
            graphics.drawString(this.font, name, x + names, y, BookColors.TEXT, false);
            Component press = Component.translatable(move.press().nameKey());
            int pressX = names + this.font.width(name) + SPACE;
            if (move.press() != BookMove.Press.TAP && pressX + this.font.width(press) <= LEFT_WIDTH) {
                graphics.drawString(this.font, press, x + pressX, y, BookColors.TEXT_DIM, false);
            }
            this.rows.add(new Row(move, x, y - 4, LEFT_WIDTH, ENERGY_ROW));
            y += ENERGY_ROW;
        }
    }

    private void drawSpecials(GuiGraphics graphics, int x, int y) {
        List<BookMove> specials = MovesPage.part(this.moves, Group.SPECIALS);
        this.drawHead(graphics, Group.SPECIALS, specials.get(0), x, y, RIGHT_WIDTH);
        y += HEAD;
        List<List<FormattedCharSequence>> texts = specials.stream()
                .map(move -> this.font.split(Component.translatable(move.descriptionKey()), RIGHT_WIDTH)).toList();
        List<FormattedCharSequence> noteLines = this.font.split(this.note, RIGHT_WIDTH);
        MovesRoom room = MovesRoom.share(texts.stream().mapToInt(List::size).toArray(), noteLines.size(), this.top + BOTTOM - y);

        for (int i = 0; i < specials.size(); i++) {
            BookMove move = specials.get(i);
            int start = y;
            graphics.drawString(this.font, Component.translatable(move.nameKey()), x, y, BookColors.TEXT, false);
            Component when = Component.translatable(move.when().nameKey());
            graphics.drawString(this.font, when, x + RIGHT_WIDTH - this.font.width(when), y, SOLID | this.accent.light(), false);
            y += MovesRoom.NAME;
            if (room.descriptions()) {
                y = this.drawLines(graphics, texts.get(i), x, y);
            }
            this.rows.add(new Row(move, x, start - 1, RIGHT_WIDTH, y - start + 1));
            y += room.gap();
        }
        graphics.fill(x, y, x + RIGHT_WIDTH, y + 1, SOLID | this.accent.dark());
        this.drawLines(graphics, noteLines, x, y + MovesRoom.NOTE_RULE);
    }

    private int drawLines(GuiGraphics graphics, List<FormattedCharSequence> lines, int x, int y) {
        for (FormattedCharSequence line : lines) {
            graphics.drawString(this.font, line, x, y, BookColors.TEXT_DIM, false);
            y += MovesRoom.LINE;
        }
        return y;
    }

    /** @param pressed one of the part's moves when they all share a key, or null */
    private void drawHead(GuiGraphics graphics, Group group, BookMove pressed, int x, int y, int width) {
        Component title = Component.translatable(group.nameKey());
        graphics.drawString(this.font, title, x, y, BookColors.GOLD, false);
        if (pressed != null) {
            KeySign key = KeySign.of(pressed.key());
            BookMove.Press press = KeySign.pressOf(pressed);
            Component how = press == BookMove.Press.TAP ? Component.empty() : Component.translatable(press.nameKey());
            int howWidth = this.font.width(how);
            int most = width - this.font.width(title) - howWidth - 2 * SPACE;
            int keyX = x + width - key.width(this.font, most);
            key.draw(graphics, this.font, keyX, y, most);
            graphics.drawString(this.font, how, keyX - SPACE - howWidth, y, BookColors.TEXT_DIM, false);
        }
        graphics.fill(x, y + 11, x + width, y + 12, SOLID | this.accent.dark());
        graphics.fill(x, y + 11, x + width / 3, y + 12, SOLID | this.accent.base());
    }

    /** Draws the hint of the move under the cursor. Call it last, after the page's buttons. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        for (Row row : this.rows) {
            if (row.holds(mouseX, mouseY)) {
                this.drawHint(graphics, row.move(), mouseX, mouseY, screenWidth, screenHeight);
                return;
            }
        }
    }

    private void drawHint(GuiGraphics graphics, BookMove move, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        Component name = Component.translatable(move.nameKey());
        // "Hold Right Button": here the key's whole name has room, also one that is cut on the page.
        Component key = Component.translatable(KeySign.pressOf(move).sentenceKey(), KeySign.of(move.key()).name());
        List<FormattedCharSequence> how = this.font.split(key, HINT_WIDTH);
        List<FormattedCharSequence> what = this.font.split(Component.translatable(move.descriptionKey()), HINT_WIDTH);
        int width = this.font.width(name);
        for (List<FormattedCharSequence> lines : List.of(how, what)) {
            for (FormattedCharSequence line : lines) {
                width = Math.max(width, this.font.width(line));
            }
        }
        width += 2 * HINT_PADDING;
        int height = (1 + how.size() + what.size()) * MovesRoom.LINE + 2 * HINT_GAP + 2 * HINT_PADDING - 1;
        HintCorner corner = HintCorner.of(mouseX, mouseY, width, height, screenWidth, screenHeight);

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, HINT_DEPTH);
        UiTheme.hint(graphics, corner.x(), corner.y(), width, height, this.accent);
        int x = corner.x() + HINT_PADDING;
        int y = corner.y() + HINT_PADDING;
        graphics.drawString(this.font, name, x, y, BookColors.GOLD, false);
        y = this.drawLines(graphics, how, x, y + MovesRoom.LINE + HINT_GAP) + HINT_GAP;
        for (FormattedCharSequence line : what) {
            graphics.drawString(this.font, line, x, y, BookColors.TEXT, false);
            y += MovesRoom.LINE;
        }
        graphics.pose().popPose();
    }
}
