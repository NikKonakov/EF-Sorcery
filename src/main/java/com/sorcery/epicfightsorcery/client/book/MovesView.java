package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookMove;
import com.sorcery.epicfightsorcery.book.BookMove.Group;
import com.sorcery.epicfightsorcery.book.BookMove.When;
import com.sorcery.epicfightsorcery.book.MovesPage;
import com.sorcery.epicfightsorcery.client.EmptySlotClient;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Draws the guide to the moves of one fighting style on the Style page: one table (the author, Dec 26, in place of two lists).
 * On the left stands when, beside it the hit and the special of that moment; under them what the special key gives after a hit,
 * with its part in a combo, and at the foot the keys every Sorcerer has. The moves are {@link MovesPage}'s.
 * <p>
 * The page says when and what. What is special about a move stands on the cursor, as a {@link HintTable}.
 */
final class MovesView {

    // The page below its title, in GUI pixels from the page's corner.
    private static final int LEFT = 10;
    static final int WIDTH = 280;
    private static final int TOP = 28;
    static final int BOTTOM = 178;
    /** The first column says when, the second has the hits, the third the specials. */
    private static final int MOMENTS_X = 6;
    private static final int HITS_X = 78;
    private static final int SPECIALS_X = 178;
    static final int MOMENT_WIDTH = HITS_X - MOMENTS_X - 2;
    static final int HIT_WIDTH = SPECIALS_X - HITS_X - 4;
    static final int SPECIAL_WIDTH = WIDTH - SPECIALS_X;
    /** The keys at the foot, in two columns: a name and its key. */
    private static final int KEYS_Y = BOTTOM - 25;
    private static final int KEYS_X = SPECIALS_X - 22;
    private static final int KEY_NAME_WIDTH = 72;
    private static final int KEY_WIDTH = 60;
    private static final int KEY_ROW = 13;

    private static final int HEAD = 14;
    private static final int PART_GAP = 4;
    /** From a title to the thin line under it. */
    private static final int RULE = 10;
    private static final int SPACE = 5;
    private static final int WIDEST_ROW = 13;
    static final int CLOSEST_ROW = 10;
    /** The height for the rows of both parts. */
    static final int ROOM = KEYS_Y - TOP - 2 * HEAD - PART_GAP;

    private static final int SOLID = 0xFF000000;
    private static final String TEXT = "book.epicfight_sorcery.moves.";

    /** One moment that needs no hit before it, with what the two keys give then; the hit is null to the side. */
    record Moment(When when, BookMove hit, BookMove special) {}

    /** Where a move stands on the screen, for the hint on the cursor. */
    private record Cell(BookMove move, int x, int y, int width, int height) {
        boolean holds(int pointX, int pointY) {
            return pointX >= this.x && pointX < this.x + this.width && pointY >= this.y && pointY < this.y + this.height;
        }
    }

    private final Font font;
    private final UiAccent accent;
    private final FightingStyle style;
    private final List<Moment> moments;
    private final List<BookMove> afterAHit;
    private final List<BookMove> keys;
    private final int row;
    private final int left;
    private final int top;
    /** Filled anew by every drawing. */
    private final List<Cell> cells = new ArrayList<>();

    /** @param left the page's corner on the screen */
    MovesView(Font font, UiAccent accent, FightingStyle style, int left, int top) {
        this.font = font;
        this.accent = accent;
        this.style = style;
        List<BookMove> moves = MovesPage.of(style);
        this.moments = momentsOf(moves);
        this.afterAHit = afterAHit(moves);
        this.keys = MovesPage.part(moves, Group.ENERGY);
        this.row = Math.min(WIDEST_ROW, ROOM / (this.moments.size() + this.afterAHit.size()));
        this.left = left;
        this.top = top;
    }

    /** The rows of the upper part. The series of hits begins from standing, so it shares the row of that special. */
    static List<Moment> momentsOf(List<BookMove> moves) {
        List<BookMove> hits = MovesPage.part(moves, Group.HITS);
        return MovesPage.part(moves, Group.STARTERS).stream().map(special -> new Moment(special.when(),
                hits.stream().filter(hit -> (hit.when() == When.IN_A_ROW ? When.STANDING : hit.when()) == special.when()).findFirst().orElse(null),
                special)).toList();
    }

    static List<BookMove> afterAHit(List<BookMove> moves) {
        return moves.stream().filter(move -> move.group().special() && move.group() != Group.STARTERS).toList();
    }

    void draw(GuiGraphics graphics) {
        this.cells.clear();
        int x = this.left + LEFT;
        int y = this.top + TOP;
        // One dark ground for all texts: stars and dust would make them hard to read.
        graphics.fill(x - 4, y - 3, x + WIDTH + 4, this.top + BOTTOM + 14, BookColors.PLATE);
        this.drawHead(graphics, "starters", null, x, y);
        this.drawColumnHead(graphics, "hit", this.moments.get(0).hit(), x + HITS_X, y);
        this.drawColumnHead(graphics, "special", this.moments.get(0).special(), x + SPECIALS_X, y);
        y += HEAD;
        for (Moment moment : this.moments) {
            this.drawWhen(graphics, moment.when(), x, y);
            if (moment.hit() != null) {
                this.drawMove(graphics, moment.hit(), x + HITS_X, y, HIT_WIDTH);
            }
            this.drawMove(graphics, moment.special(), x + SPECIALS_X, y, SPECIAL_WIDTH);
            y += this.row;
        }
        y += PART_GAP;
        this.drawHead(graphics, "after", "rest", x, y); // their cooldown: how long shows the slot
        y += HEAD;
        for (BookMove move : this.afterAHit) {
            this.drawWhen(graphics, move.when(), x, y);
            graphics.drawString(this.font, Component.translatable(move.group().roleKey()), x + HITS_X, y, BookColors.TEXT_DIM, false);
            this.drawMove(graphics, move, x + SPECIALS_X, y, SPECIAL_WIDTH);
            y += this.row;
        }
        this.drawKeys(graphics, x, this.top + KEYS_Y);
    }

    /** @param note a few words on the right, or null */
    private void drawHead(GuiGraphics graphics, String id, String note, int x, int y) {
        graphics.drawString(this.font, Component.translatable(TEXT + id), x, y, BookColors.GOLD, false);
        if (note != null) {
            Component words = Component.translatable(TEXT + note);
            graphics.drawString(this.font, words, x + WIDTH - this.font.width(words), y, BookColors.TEXT_DIM, false);
        }
        graphics.fill(x, y + RULE, x + WIDTH, y + RULE + 1, SOLID | this.accent.dark());
    }

    /** "Special", its key, and "hold" while that key also gives the ordinary hit. */
    private void drawColumnHead(GuiGraphics graphics, String id, BookMove move, int x, int y) {
        Component name = Component.translatable(TEXT + id);
        graphics.drawString(this.font, name, x, y, BookColors.GOLD, false);
        KeySign key = KeySign.of(move.key());
        int next = x + this.font.width(name) + SPACE;
        int room = HIT_WIDTH - this.font.width(name) - SPACE;
        key.draw(graphics, this.font, next, y, room);
        if (KeySign.pressOf(move) == BookMove.Press.HOLD) {
            graphics.drawString(this.font, Component.translatable(TEXT + "hold"), next + key.width(this.font, room) + SPACE, y, BookColors.TEXT_DIM, false);
        }
    }

    private void drawWhen(GuiGraphics graphics, When when, int x, int y) {
        graphics.drawString(this.font, Component.translatable(when.nameKey()), x + MOMENTS_X, y, SOLID | this.accent.light(), false);
    }

    private void drawMove(GuiGraphics graphics, BookMove move, int x, int y, int width) {
        graphics.drawString(this.font, Component.translatable(move.nameKey()), x, y, BookColors.TEXT, false);
        this.cells.add(new Cell(move, x - 2, y - 2, width, this.row));
    }

    /** What every Sorcerer has a key for, and the mode of Epic Fight without which none of the moves comes. */
    private void drawKeys(GuiGraphics graphics, int x, int y) {
        this.drawHead(graphics, "keys", "bare", x, y);
        y += HEAD + 1;
        for (int i = 0; i <= this.keys.size(); i++) {
            int left = x + (i % 2 == 0 ? MOMENTS_X : KEYS_X);
            int top = y + i / 2 * KEY_ROW;
            BookMove move = i < this.keys.size() ? this.keys.get(i) : null;
            graphics.drawString(this.font, Component.translatable(move == null ? TEXT + "battle" : move.nameKey()), left, top, BookColors.TEXT, false);
            KeySign.of(move == null ? BookMove.Key.BATTLE_MODE : move.key()).draw(graphics, this.font, left + KEY_NAME_WIDTH, top, KEY_WIDTH);
            if (move != null) {
                this.cells.add(new Cell(move, left - 2, top - 3, KEY_NAME_WIDTH + KEY_WIDTH, KEY_ROW));
            }
        }
    }

    /** Draws the hint of the move under the cursor. Call it last, after the page's buttons. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        for (Cell cell : this.cells) {
            if (cell.holds(mouseX, mouseY)) {
                hintOf(this.font, this.accent, this.style, cell.move()).draw(graphics, mouseX, mouseY, screenWidth, screenHeight);
                return;
            }
        }
    }

    /** What the hint of a move says on this page, where the table says already when it comes. */
    static HintBox hintOf(Font font, UiAccent accent, FightingStyle style, BookMove move) {
        return hintOf(font, accent, style, move, "");
    }

    /** The same for a page that does not say when the move comes. */
    static HintBox hintWithMoment(Font font, UiAccent accent, FightingStyle style, BookMove move) {
        Component when = Component.translatable(move.when().nameKey());
        // "Last hit" says by itself that it comes after one.
        Component whole = move.when().afterAHit() && move.when() != When.AFTER_LAST ? Component.translatable(TEXT + "after_a_hit", when) : when;
        return hintOf(font, accent, style, move, row("when", whole));
    }

    private static HintBox hintOf(Font font, UiAccent accent, FightingStyle style, BookMove move, String first) {
        StringBuilder table = new StringBuilder(first).append(Component.translatable(move.descriptionKey(), numbersOf(move)).getString());
        if (move.when() == When.IN_A_ROW && EmptySlotClient.isReachable()) {
            table.append(HintTable.ROW_END).append(Component.translatable(TEXT + "hands_full").getString()).append(HintTable.LABEL_END)
                    .append(Component.translatable(TEXT + "empty_slot", EmptySlotClient.KEY.getTranslatedKeyMessage()).getString());
        }
        MovesPage.styleKey(style, move).ifPresent(own -> table.append(HintTable.ROW_END)
                .append(Component.translatable(TEXT + "this_style").getString()).append(HintTable.LABEL_END).append(Component.translatable(own).getString()));
        return new HintBox(font, accent).add(Component.translatable(move.nameKey()), BookColors.GOLD, 0).tell(Component.literal(table.toString()), HintBox.GAP);
    }

    private static String row(String label, Component words) {
        return Component.translatable(TEXT + label).getString() + HintTable.LABEL_END + words.getString() + HintTable.ROW_END;
    }

    /** What the texts of two moves take from the settings: the step from which specials carry energy, and how many leaps come in a row. */
    private static Object[] numbersOf(BookMove move) {
        if (move.key() == BookMove.Key.CHARGE) {
            return new Object[] {Component.translatable("book.epicfight_sorcery.style_step." + SorceryConfig.specialEnergyFrom().id())};
        }
        if (move.id().equals(SpecialMove.CHASE_FORWARD.id())) {
            ChaseRules.Limits limits = SorceryConfig.chaseLimits();
            return new Object[] {Math.min(limits.leaps(), limits.leapsUncharged()), limits.leaps()};
        }
        return new Object[0];
    }
}
