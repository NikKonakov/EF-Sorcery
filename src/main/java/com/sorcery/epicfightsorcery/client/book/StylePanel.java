package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.progress.book.BookMove;
import com.sorcery.epicfightsorcery.progress.book.BookText;
import com.sorcery.epicfightsorcery.progress.book.StyleStrengths;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The panel right of the triangle in {@link StyleChoiceScreen}: how one style fights, the enemy it is good against, and three
 * bars with its {@link StyleStrengths}. The bars compare the four styles with each other.
 */
final class StylePanel {

    static final int WIDTH = 97;
    static final int HEIGHT = 141;
    /** How wide a line of the description may be, and how many there is room for ({@code StyleChoiceTextTest}). */
    static final int TEXT_WIDTH = WIDTH - 13;
    static final int LINES = 4;
    /** The same for the words beside the charm, and for the name of a bar. */
    static final int AGAINST_WIDTH = WIDTH - 45;
    static final int AGAINST_LINES = 3;
    static final int BAR_NAME_WIDTH = 44;

    private static final int PADDING = 7;
    private static final int NAME_Y = 8;
    private static final int RULE_Y = 18;
    private static final int TEXT_Y = 24;
    private static final int AGAINST_Y = 66;
    private static final int BARS_Y = 100;
    /** In {@link #drawToRead}. */
    static final int READ_HEIGHT = 141;
    /** How many lines each text there has room for. */
    static final int READ_LINES = 2;
    private static final int GOOD_Y = 45;
    private static final int WEAK_Y = GOOD_Y + 10;
    private static final int SECOND_RULE_Y = WEAK_Y + 12;
    private static final int GUARDS_Y = SECOND_RULE_Y + 6;
    private static final int GUARD_STEP = 32;
    /** The keys every style has a way of its own with ({@code MovesPage}). */
    static final List<String> GUARDS = List.of("block", "dash");
    private static final int BAR_STEP = 13;
    private static final int BAR_X = WIDTH - 45;
    private static final int PART_WIDTH = 6;
    private static final int PART_HEIGHT = 6;
    private static final int PART_STEP = 8;
    private static final int EMPTY = 0xFF2A2536;
    private static final int GROOVE = 0xFF050409;
    private static final int SOLID = 0xFF000000;

    /** Worked out once, from the numbers the mod starts with: a changed config does not move the bars. */
    private static final Map<FightingStyle, StyleStrengths> STRENGTHS = new EnumMap<>(FightingStyle.class);

    static {
        for (FightingStyle style : FightingStyle.values()) {
            STRENGTHS.put(style, StyleStrengths.of(style).inParts());
        }
    }

    static Component goodAgainst(FightingStyle style) {
        return Component.translatable(BookText.againstKey(style));
    }

    static void draw(GuiGraphics graphics, Font font, FightingStyle style, int x, int y) {
        UiAccent accent = StyleLook.of(style).accent();
        drawHead(graphics, font, style, x, y, HEIGHT);

        boolean corner = StyleTriangle.isCorner(style);
        drawLines(graphics, font, goodAgainst(style), x + PADDING, y + AGAINST_Y + 1, corner ? AGAINST_WIDTH : TEXT_WIDTH, AGAINST_LINES, BookColors.TEXT_DIM);
        if (corner) {
            BookPictures.looseStyleSign(graphics, x + WIDTH - PADDING - BookPictures.LOOSE_SIGN + 1, y + AGAINST_Y, style);
        }

        StyleStrengths strengths = STRENGTHS.get(style);
        drawBar(graphics, font, "hit", strengths.hit(), x, y + BARS_Y, accent);
        drawBar(graphics, font, "reach", strengths.reach(), x, y + BARS_Y + BAR_STEP, accent);
        drawBar(graphics, font, "crowds", strengths.enemies(), x, y + BARS_Y + 2 * BAR_STEP, accent);
    }

    /** The plate itself with the style's name and how it fights: the part {@link StylesView} has too. */
    private static void drawHead(GuiGraphics graphics, Font font, FightingStyle style, int x, int y, int height) {
        UiAccent accent = StyleLook.of(style).accent();
        UiTheme.hint(graphics, x, y, WIDTH, height, accent);
        Component name = StyleSign.nameOf(style);
        graphics.drawString(font, name, x + (WIDTH - font.width(name) + 1) / 2, y + NAME_Y, BookColors.GOLD, false);
        drawRule(graphics, accent, x, y + RULE_Y);
        drawLines(graphics, font, Component.translatable(BookText.descriptionKey(style)), x + PADDING, y + TEXT_Y, TEXT_WIDTH, LINES, BookColors.TEXT);
    }

    private static void drawRule(GuiGraphics graphics, UiAccent accent, int x, int y) {
        graphics.fill(x + PADDING, y, x + WIDTH - PADDING, y + 1, SOLID | accent.dark());
    }

    /** The plate of {@link StylesView}: how the style fights, where it is good and where it is weak, and how it blocks and dashes. */
    static void drawToRead(GuiGraphics graphics, Font font, FightingStyle style, int x, int y) {
        drawHead(graphics, font, style, x, y, READ_HEIGHT);
        boolean corner = StyleTriangle.isCorner(style);
        graphics.drawString(font, goodAgainst(style), x + PADDING, y + GOOD_Y, corner ? BookColors.GREEN : BookColors.TEXT_DIM, false);
        graphics.drawString(font, Component.translatable(BookText.weakKey(style)), x + PADDING, y + WEAK_Y, corner ? BookColors.WEAK : BookColors.TEXT_DIM, false);
        drawRule(graphics, StyleLook.of(style).accent(), x, y + SECOND_RULE_Y);
        for (int i = 0; i < GUARDS.size(); i++) {
            int row = y + GUARDS_Y + i * GUARD_STEP;
            graphics.drawString(font, Component.translatable("book.epicfight_sorcery.styles.about." + GUARDS.get(i)), x + PADDING, row, BookColors.TEXT_DIM, false);
            drawLines(graphics, font, Component.translatable(BookMove.nameKey(GUARDS.get(i)) + "." + style.id()), x + PADDING, row + font.lineHeight,
                    TEXT_WIDTH, READ_LINES, BookColors.TEXT);
        }
    }

    /** @param filledParts how many parts are filled; the last one may be filled in part */
    private static void drawBar(GuiGraphics graphics, Font font, String id, double filledParts, int x, int y, UiAccent accent) {
        graphics.drawString(font, Component.translatable("book.epicfight_sorcery.styles.bar." + id), x + PADDING, y, BookColors.TEXT, false);
        for (int part = 0; part < StyleStrengths.PARTS; part++) {
            int left = x + BAR_X + part * PART_STEP;
            int filled = (int) Math.round(Math.clamp(filledParts - part, 0.0, 1.0) * PART_WIDTH);
            graphics.fill(left - 1, y - 1, left + PART_WIDTH + 1, y + PART_HEIGHT + 1, GROOVE);
            graphics.fill(left, y, left + PART_WIDTH, y + PART_HEIGHT, EMPTY);
            if (filled > 0) {
                graphics.fill(left, y, left + filled, y + PART_HEIGHT, SOLID | accent.base());
                graphics.fill(left, y, left + filled, y + 1, SOLID | accent.light());
            }
        }
    }

    private static void drawLines(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int most, int color) {
        List<FormattedCharSequence> lines = font.split(text, width);
        for (int i = 0; i < Math.min(most, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), x, y + i * font.lineHeight, color, false);
        }
    }

    private StylePanel() {
    }
}
