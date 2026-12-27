package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.sorcery.epicfightsorcery.book.GuideMove;
import com.sorcery.epicfightsorcery.book.MoveOrder;
import com.sorcery.epicfightsorcery.book.MoveOrder.Section;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The Moves page does not scroll: whatever order the player picks, every move of every style has its place on it. */
class MovesViewTest {

    private static List<Section> sections(FightingStyle style, MoveOrder order) {
        return order.sections(GuideMove.of(style, SpecialHit::breaksBlockByDefault));
    }

    /** Every move with the heading it stands under, in the order of the page. */
    private static List<String> moves(List<Section> sections) {
        return sections.stream().flatMap(section -> section.moves().stream().map(move -> section.head() + ": " + move.line().id())).toList();
    }

    @Test
    void everyOrderFitsThePage() {
        for (FightingStyle style : FightingStyle.values()) {
            for (MoveOrder order : MoveOrder.values()) {
                List<List<Section>> columns = MovesView.columnsOf(sections(style, order));
                assertEquals(moves(sections(style, order)), moves(columns.stream().flatMap(List::stream).toList()), style + ", " + order);
                for (List<Section> column : columns) {
                    assertTrue(column.stream().noneMatch(section -> section.moves().isEmpty()), style + ", " + order + ": a heading without a move");
                    int height = MovesView.heightOf(column);
                    assertTrue(height <= MovesView.ROOM, style + ", " + order + " is " + (height - MovesView.ROOM) + " pixels too high");
                }
            }
        }
    }

    @Test
    void everyTextFitsItsPlace() throws IOException {
        JsonObject lang = StyleChoiceTextTest.lang();
        for (FightingStyle style : FightingStyle.values()) {
            for (MoveOrder order : MoveOrder.values()) {
                for (Section section : sections(style, order)) {
                    assertFits(lang, section.head().nameKey(), MovesView.HEAD_WIDTH);
                    for (GuideMove move : section.moves()) {
                        String when = move.whenKey(order == MoveOrder.WHEN);
                        if (move.isHit()) {
                            int both = StyleChoiceTextTest.width(lang.get(move.line().nameKey()).getAsString()) + StyleChoiceTextTest.width(lang.get(when).getAsString());
                            assertTrue(both <= MovesView.TEXT_WIDTH, move.line().id() + " and its moment are too wide");
                        } else {
                            assertFits(lang, move.line().nameKey(), MovesView.TEXT_WIDTH);
                            assertFits(lang, when, MovesView.whenWidth(order.signsOf(move).size()));
                        }
                    }
                }
            }
        }
    }

    private static void assertFits(JsonObject lang, String key, int width) {
        assertTrue(StyleChoiceTextTest.width(lang.get(key).getAsString()) <= width, key + " is too wide");
    }
}
