package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.book.BookMove;
import com.sorcery.epicfightsorcery.book.MovesPage;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MovesRoomTest {

    /** The height the page gives the list: MovesView.BOTTOM - TOP - HEAD. */
    private static final int PAGE = 178 - 30 - 16;
    /** So many specials have their descriptions on the page at least. */
    private static final int MOVES_WITH_TEXT = 3;

    private static int height(MovesRoom room, int[] lines, int noteLines) {
        int height = MovesRoom.NOTE_RULE + noteLines * MovesRoom.LINE;
        for (int count : lines) {
            height += MovesRoom.NAME + room.gap() + (room.descriptions() ? count * MovesRoom.LINE : 0);
        }
        return height;
    }

    @Test
    void fewMovesGetAirAndTheirDescriptions() {
        MovesRoom room = MovesRoom.share(new int[] {3, 3}, 2, PAGE);
        assertTrue(room.descriptions());
        assertEquals(8, room.gap());
    }

    @Test
    void fourMovesWithShortDescriptionsFit() {
        int[] lines = {1, 1, 1, 1};
        MovesRoom room = MovesRoom.share(lines, 3, PAGE);
        assertTrue(room.descriptions());
        assertTrue(height(room, lines, 3) <= PAGE);
    }

    /** As many specials as Folding has, and no longer a note. The descriptions move to the cursor and the names stay. */
    @Test
    void tenMovesStillFit() {
        int[] lines = {1, 1, 1, 1, 2, 1, 2, 2, 1, 1};
        MovesRoom room = MovesRoom.share(lines, 3, PAGE);
        assertFalse(room.descriptions());
        assertTrue(height(room, lines, 3) <= PAGE);
    }

    /**
     * The list of every style and its note end above the line at the foot of the page. With up to
     * three specials their descriptions stand on the page too; one line too many would leave them all to the cursor. From four
     * on there is no room for them: the names stand there, and the cursor tells the rest, as for Mahito's chase.
     */
    @Test
    void everyStyleFitsOnThePage() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(
            Path.of("src/main/resources/assets/epicfight_sorcery/lang/en_us.json"))).getAsJsonObject();
        for (FightingStyle style : FightingStyle.values()) {
            int[] lines = MovesPage.part(MovesPage.of(style), BookMove.Group.SPECIALS).stream()
                .mapToInt(move -> StyleChoiceTextTest.lines(lang.get(move.descriptionKey()).getAsString(), MovesView.RIGHT_WIDTH)).toArray();
            // Mastery is the longest name of a step the note can hold; its numbers have one digit.
            String text = lang.get(MovesPage.noteKey(style)).getAsString()
                .replace("%1$s", "3").replace("%2$s", "1").replace("%3$s", "Mastery").replace("%s", "Mastery");
            int note = StyleChoiceTextTest.lines(text, MovesView.RIGHT_WIDTH);
            MovesRoom room = MovesRoom.share(lines, note, PAGE);
            assertTrue(height(room, lines, note) <= PAGE, style.shownName() + ": the note runs into the foot of the page");
            assertTrue(room.descriptions() || lines.length > MOVES_WITH_TEXT, style.shownName() + ": shorten a description or the note");
        }
    }

    @Test
    void nothingToShareIsNoMistake() {
        assertEquals(0, MovesRoom.share(new int[0], 1, PAGE).gap());
    }
}
