package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.sorcery.epicfightsorcery.book.BookMove;
import com.sorcery.epicfightsorcery.book.BookMove.Group;
import com.sorcery.epicfightsorcery.book.MovesPage;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The texts of the Moves page are written by hand: here they keep the form of a table, and the room there is for them. */
class HintTableTest {

    /** The author, Dec 26: as few words as possible. A hint that needs more rows says how a move looks, and that he sees. */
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

    @Test
    void everyNameFitsItsColumnAndEveryRowThePage() throws IOException {
        JsonObject lang = StyleChoiceTextTest.lang();
        for (FightingStyle style : FightingStyle.values()) {
            List<BookMove> moves = MovesPage.of(style);
            for (BookMove move : moves) {
                if (move.group() == Group.ENERGY) {
                    continue;
                }
                assertFits(lang, move.nameKey(), move.group().special() ? MovesView.SPECIAL_WIDTH : MovesView.HIT_WIDTH);
                assertFits(lang, move.when().nameKey(), MovesView.MOMENT_WIDTH);
                if (move.group().special() && move.when().afterAHit()) {
                    assertFits(lang, move.group().roleKey(), MovesView.HIT_WIDTH);
                }
            }
            int rows = MovesView.momentsOf(moves).size() + MovesView.afterAHit(moves).size();
            assertTrue(rows * MovesView.CLOSEST_ROW <= MovesView.ROOM, style + " has " + rows + " rows");
        }
    }

    /** The table shares a row between a hit and a special of the same moment: no hit may fall out of it. */
    @Test
    void theTableShowsEveryMove() {
        for (FightingStyle style : FightingStyle.values()) {
            List<BookMove> moves = MovesPage.of(style);
            List<MovesView.Moment> moments = MovesView.momentsOf(moves);
            assertEquals(MovesPage.part(moves, Group.HITS), moments.stream().map(MovesView.Moment::hit).filter(hit -> hit != null).toList());
            assertEquals(moves.stream().filter(move -> move.group() != Group.ENERGY).count(),
                moments.stream().filter(moment -> moment.hit() != null).count() + moments.size() + MovesView.afterAHit(moves).size());
        }
    }

    private static void assertFits(JsonObject lang, String key, int width) {
        assertTrue(StyleChoiceTextTest.width(lang.get(key).getAsString()) <= width, key + " is too wide");
    }
}
