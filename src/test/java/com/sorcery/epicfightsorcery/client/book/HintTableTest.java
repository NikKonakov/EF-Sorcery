package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.google.gson.JsonObject;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.progress.book.BookMove;
import com.sorcery.epicfightsorcery.progress.book.GuideMove;
import com.sorcery.epicfightsorcery.progress.book.MovesPage;
import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The texts of the Moves page are written by hand: here they keep the form of a table, and the room there is for them. */
class HintTableTest {

    /** As few words as possible. A hint that needs more rows says how a move looks, and that he sees. */
    private static final int MOST_ROWS = 4;

    @Test
    void aTextBecomesRows() {
        assertEquals(List.of(new HintTable.Row("Hit", "throws"), new HintTable.Row("Miss", "you roll on")),
            HintTable.of("Hit|throws;Miss|you roll on").rows());
        assertFalse(HintTable.isTable("One plain sentence."));
    }

    @Test
    void everyMoveHasAShortTableThatFitsTheHint() throws IOException {
        JsonObject lang = StyleChoiceTextTest.lang();
        for (FightingStyle style : FightingStyle.values()) {
            for (BookMove move : MovesPage.of(style)) {
                String text = lang.get(move.descriptionKey()).getAsString();
                List<HintTable.Row> rows = HintTable.of(text).rows();
                assertTrue(rows.size() <= MOST_ROWS, move.id() + " has " + rows.size() + " rows");
                assertTrue(rows.stream().noneMatch(row -> row.label().isEmpty() || row.words().isEmpty()), move.id() + ": " + text);
                Stream<HintTable.Row> all = MovesPage.styleKey(style, move)
                    .map(own -> Stream.concat(rows.stream(), Stream.of(new HintTable.Row("This style", lang.get(own).getAsString()))))
                    .orElse(rows.stream());
                List<HintTable.Row> shown = all.toList();
                int labels = shown.stream().mapToInt(row -> StyleChoiceTextTest.width(row.label())).max().orElseThrow();
                int words = shown.stream().mapToInt(row -> StyleChoiceTextTest.width(row.words())).max().orElseThrow();
                assertTrue(labels + HintBox.COLUMN_GAP + words <= HintBox.TEXT_WIDTH, style + ", " + move.id() + " is too wide");
            }
        }
    }

    /** With Focus, under the row that says when it comes. */
    @Test
    void theTablesWithFocusFitTheHint() throws IOException {
        JsonObject lang = StyleChoiceTextTest.lang();
        int looked = 0;
        for (FightingStyle style : FightingStyle.values()) {
            for (BookMove move : MovesPage.of(style)) {
                if (!lang.has(move.focusDescriptionKey())) {
                    continue;
                }
                looked++;
                List<HintTable.Row> rows = HintTable.of("When|" + momentOf(lang, style, move) + ";" + lang.get(move.focusDescriptionKey()).getAsString()).rows();
                assertTrue(rows.size() <= MOST_ROWS, move.id() + " has " + rows.size() + " rows");
                assertTrue(rows.stream().noneMatch(row -> row.label().isEmpty() || row.words().isEmpty()), move.id());
                int labels = rows.stream().mapToInt(row -> StyleChoiceTextTest.width(row.label())).max().orElseThrow();
                int words = rows.stream().mapToInt(row -> StyleChoiceTextTest.width(row.words())).max().orElseThrow();
                assertTrue(labels + HintBox.COLUMN_GAP + words <= HintBox.TEXT_WIDTH, move.id() + " with Focus is too wide");
            }
        }
        assertTrue(looked >= FightingStyle.values().length, "only " + looked + " texts with Focus were found");
    }

    /** The words of the row "When", as the page has them. */
    private static String momentOf(JsonObject lang, FightingStyle style, BookMove move) {
        boolean toTheSide = GuideMove.of(style, StyleStep.BLACK_FLASH, SpecialHit::breaksBlockByDefault).stream().anyMatch(one -> one.line().equals(move) && one.isToTheSide());
        return lang.get(toTheSide ? "book.epicfight_sorcery.moves.side_or_dodge" : move.when().aloneKey()).getAsString();
    }

    /** The row about every attack stands under the texts of the series, beside the one about full hands. */
    @Test
    void theRowAboutEveryAttackFitsTheHint() throws IOException {
        JsonObject lang = StyleChoiceTextTest.lang();
        String text = "book.epicfight_sorcery.moves.";
        int label = Math.max(StyleChoiceTextTest.width(lang.get(text + "attacks").getAsString()), StyleChoiceTextTest.width(lang.get(text + "hands_full").getAsString()));
        int words = Math.max(StyleChoiceTextTest.width(lang.get(text + "wind_up").getAsString()),
            StyleChoiceTextTest.width(lang.get(text + "empty_slot_in_battle").getAsString().formatted("0")));
        assertTrue(label + HintBox.COLUMN_GAP + words <= HintBox.TEXT_WIDTH, "the row is too wide");
    }
}
