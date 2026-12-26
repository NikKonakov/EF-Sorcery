package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookMove;
import com.sorcery.epicfightsorcery.book.BookMove.Group;
import com.sorcery.epicfightsorcery.book.MovesPage;
import com.sorcery.epicfightsorcery.client.EmptySlotClient;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Draws the guide to the moves of one fighting style on the Style page, one of two lists at a time: the ordinary hits with what
 * every Sorcerer can do, or the specials by their part in a combo. Both look the same: parts with a title, and in
 * each line a move and when it comes. The list is {@link MovesPage}'s.
 * <p>
 * The words on the page are short. On the cursor stand whole sentences: when the move comes, what to
 * press, and what it does.
 */
final class MovesView {

    /** The two lists. */
    enum Shows {
        HITS("hits_and_guard"),
        SPECIALS("specials");

        private final String id;

        Shows(String id) {
            this.id = id;
        }

        String nameKey() {
            return "book.epicfight_sorcery.moves.tab." + this.id;
        }

        private boolean holds(Group group) {
            return group.special() == (this == SPECIALS);
        }
    }

    // The page below its title, in GUI pixels from the page's corner.
    private static final int LEFT = 10;
    static final int WIDTH = 280;
    /** The buttons of the two lists. */
    static final int TABS_X = LEFT;
    static final int TABS_Y = 24;
    private static final int TOP = 42;
    /** Below it stands the line at the foot of the page, which the screen draws. */
    static final int BOTTOM = 178;
    /** The line under the specials, at the bottom of the list. */
    private static final int NOTE_ROOM = 12;
    /** The height for the longest list ({@link MovesRoom}). */
    static final int ROOM = BOTTOM - NOTE_ROOM - TOP;
    private static final int NAMES_X = 6;
    private static final int MOMENTS_X = 140;
    private static final int SPACE = 5;
    /** From a part's title to the thin line under it. */
    private static final int RULE = 9;

    private static final int SOLID = 0xFF000000;
    private static final String LEAPS_BEFORE = "book.epicfight_sorcery.moves.at.leap";
    private static final String LEAPS_BEHIND = "book.epicfight_sorcery.moves.leaps_behind";
    private static final String AFTER_A_HIT_TOO = "book.epicfight_sorcery.moves.at.hit_too";

    /** One part of a list: its title and its moves. */
    private record Part(Group group, List<BookMove> moves) {}

    /** Where a move stands on the screen, for the hint on the cursor. */
    private record Row(BookMove move, int x, int y, int width, int height) {
        boolean holds(int pointX, int pointY) {
            return pointX >= this.x && pointX < this.x + this.width && pointY >= this.y && pointY < this.y + this.height;
        }
    }

    private final Font font;
    private final UiAccent accent;
    private final FightingStyle style;
    private final Shows shows;
    private final List<Part> parts = new ArrayList<>();
    private final MovesRoom room;
    private final Component note;
    private final int left;
    private final int top;
    /** Filled anew by every drawing. */
    private final List<Row> rows = new ArrayList<>();

    /** @param left the page's corner on the screen */
    MovesView(Font font, UiAccent accent, FightingStyle style, Shows shows, int left, int top) {
        this.font = font;
        this.accent = accent;
        this.style = style;
        this.shows = shows;
        List<BookMove> moves = MovesPage.of(style);
        for (Group group : Group.values()) {
            List<BookMove> own = MovesPage.part(moves, group);
            if (shows.holds(group) && !own.isEmpty()) {
                this.parts.add(new Part(group, own));
            }
        }
        this.room = MovesRoom.share(this.parts.size(), this.parts.stream().mapToInt(part -> part.moves().size()).sum(), ROOM);
        this.note = noteOf(style);
        this.left = left;
        this.top = top;
    }

    private static Component noteOf(FightingStyle style) {
        Component energyFrom = Component.translatable("book.epicfight_sorcery.style_step." + SorceryConfig.specialEnergyFrom().id());
        if (ChaseRules.chases(style)) {
            ChaseRules.Limits limits = SorceryConfig.chaseLimits();
            return Component.translatable(MovesPage.noteKey(style), limits.leaps(), Math.min(limits.leaps(), limits.leapsUncharged()), energyFrom);
        }
        return Component.translatable(MovesPage.noteKey(style), energyFrom);
    }

    /** These names with a comma between them. */
    private static String listOf(List<String> nameKeys) {
        return nameKeys.stream().map(key -> Component.translatable(key).getString()).collect(Collectors.joining(", "));
    }

    void draw(GuiGraphics graphics) {
        this.rows.clear();
        int x = this.left + LEFT;
        int y = this.top + TOP;
        // One dark ground for all texts: stars and dust would make them hard to read.
        graphics.fill(x - 4, this.top + TABS_Y + 1, x + WIDTH + 4, this.top + BOTTOM + 1, BookColors.PLATE);
        for (Part part : this.parts) {
            this.drawHead(graphics, part, x, y);
            y += this.room.head();
            for (BookMove move : part.moves()) {
                this.drawMove(graphics, move, x, y);
                y += this.room.row();
            }
            y += MovesRoom.PART_GAP;
        }
        if (this.shows == Shows.SPECIALS) {
            graphics.drawString(this.font, this.note, x + (WIDTH - this.font.width(this.note)) / 2, this.top + BOTTOM - RULE,
                    BookColors.TEXT_DIM, false);
        }
    }

    /** The title of a part. On the right stands what makes a special one of these, or the key all hits share. */
    private void drawHead(GuiGraphics graphics, Part part, int x, int y) {
        graphics.drawString(this.font, Component.translatable(part.group().nameKey()), x, y, BookColors.GOLD, false);
        if (part.group().special()) {
            Component rule = Component.translatable(part.group().ruleKey());
            graphics.drawString(this.font, rule, x + WIDTH - this.font.width(rule), y, BookColors.TEXT_DIM, false);
        } else if (part.group() == Group.HITS) {
            KeySign key = KeySign.of(part.moves().get(0).key());
            int most = WIDTH - MOMENTS_X;
            key.draw(graphics, this.font, x + WIDTH - key.width(this.font, most), y, most);
        }
        graphics.fill(x, y + RULE, x + WIDTH, y + RULE + 1, SOLID | this.accent.dark());
    }

    /** What every Sorcerer can do has a key of its own in each line; the others say when they come. */
    private void drawMove(GuiGraphics graphics, BookMove move, int x, int y) {
        graphics.drawString(this.font, Component.translatable(move.nameKey()), x + NAMES_X, y, BookColors.TEXT, false);
        int second = x + MOMENTS_X;
        if (move.group() == Group.ENERGY) {
            Component press = move.press() == BookMove.Press.TAP ? Component.empty() : Component.translatable(move.press().nameKey());
            int most = WIDTH - MOMENTS_X - SPACE - this.font.width(press);
            KeySign key = KeySign.of(move.key());
            key.draw(graphics, this.font, second, y, most);
            graphics.drawString(this.font, press, second + key.width(this.font, most) + SPACE, y, BookColors.TEXT_DIM, false);
        } else {
            graphics.drawString(this.font, Component.translatable(move.when().nameKey()), second, y, SOLID | this.accent.light(), false);
        }
        this.rows.add(new Row(move, x, y - 1, WIDTH, this.room.row()));
    }

    /** Draws the hint of the move under the cursor. Call it last, after the page's buttons. */
    void drawHint(GuiGraphics graphics, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        for (Row row : this.rows) {
            if (row.holds(mouseX, mouseY)) {
                hintOf(this.font, this.accent, this.style, row.move()).draw(graphics, mouseX, mouseY, screenWidth, screenHeight);
                return;
            }
        }
    }

    /** What the hint of a move says, on every page that shows one. */
    static HintBox hintOf(Font font, UiAccent accent, FightingStyle style, BookMove move) {
        // "Hold Right Button": here the key's whole name has room, also one that is cut on the page.
        Component how = Component.translatable(KeySign.pressOf(move).sentenceKey(), KeySign.of(move.key()).name());
        HintBox hint = new HintBox(font, accent).add(Component.translatable(move.nameKey()), BookColors.GOLD, 0);
        int moment = SOLID | accent.light();
        if (move.when() != BookMove.When.ALWAYS) {
            hint.add(Component.translatable(move.when().sentenceKey(), KeySign.movementNames()), moment, HintBox.GAP);
        }
        if (MovesPage.alsoAfterAHit(style, move)) {
            hint.add(Component.translatable(AFTER_A_HIT_TOO), moment, 0);
        }
        List<String> before = MovesPage.leapsBefore(move);
        if (!before.isEmpty()) {
            hint.add(Component.translatable(LEAPS_BEFORE, listOf(before)), moment, 0);
        }
        hint.add(how, BookColors.TEXT_DIM, HintBox.GAP).add(Component.translatable(move.descriptionKey()), BookColors.TEXT, HintBox.GAP);
        List<String> behind = MovesPage.leapsBehind(move);
        if (!behind.isEmpty()) {
            hint.add(Component.translatable(LEAPS_BEHIND, listOf(behind)), BookColors.TEXT, HintBox.GAP);
        }
        if (move.when() == BookMove.When.IN_A_ROW && EmptySlotClient.isReachable()) {
            hint.add(Component.translatable("book.epicfight_sorcery.moves.empty_slot", EmptySlotClient.KEY.getTranslatedKeyMessage()),
                    BookColors.TEXT_DIM, HintBox.GAP);
        }
        MovesPage.styleKey(style, move).ifPresent(own -> hint.add(Component.translatable("book.epicfight_sorcery.style.this_style", Component.translatable(own)), BookColors.TEXT, HintBox.GAP));
        return hint;
    }
}
