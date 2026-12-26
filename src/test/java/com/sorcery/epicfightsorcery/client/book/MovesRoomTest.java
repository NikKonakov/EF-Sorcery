package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.book.BookMove;
import com.sorcery.epicfightsorcery.book.MovesPage;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class MovesRoomTest {

    @Test
    void fewMovesGetAir() {
        assertEquals(14, MovesRoom.share(1, 2, MovesView.ROOM).row());
        assertEquals(14, MovesRoom.share(1, 1, MovesView.ROOM).row());
    }

    @Test
    void linesNeverRunIntoEachOther() {
        assertEquals(MovesRoom.CLOSEST, MovesRoom.share(4, 30, MovesView.ROOM).row());
    }

    /** Both lists of every style end above the note and the line at the foot of the page. */
    @Test
    void everyStyleFitsOnThePage() {
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean special : new boolean[] {false, true}) {
                List<BookMove> moves = MovesPage.of(style).stream().filter(move -> move.group().special() == special).toList();
                int parts = (int) moves.stream().map(BookMove::group).distinct().count();
                MovesRoom room = MovesRoom.share(parts, moves.size(), MovesView.ROOM);
                assertTrue(room.height(parts, moves.size()) <= MovesView.ROOM, style.shownName() + ": too many moves for the page");
            }
        }
    }

    /** The note under the specials has one line. */
    @Test
    void theNoteOfEveryStyleIsOneLine() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(
            Path.of("src/main/resources/assets/epicfight_sorcery/lang/en_us.json"))).getAsJsonObject();
        for (FightingStyle style : FightingStyle.values()) {
            // Mastery is the longest name of a step the note can hold; its numbers have one digit.
            String text = lang.get(MovesPage.noteKey(style)).getAsString()
                .replace("%1$s", "3").replace("%2$s", "1").replace("%3$s", "Mastery").replace("%s", "Mastery");
            assertEquals(1, StyleChoiceTextTest.lines(text, MovesView.WIDTH), style.shownName());
        }
    }
}
