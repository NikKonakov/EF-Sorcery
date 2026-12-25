package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.book.BookText;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** The cards of the four styles are narrow: a description that needs a seventh line would lose it. */
class StyleChoiceTextTest {

    @Test
    void everyDescriptionFitsItsCard() throws IOException {
        JsonObject lang;
        try (InputStream in = StyleChoiceTextTest.class.getResourceAsStream("/assets/epicfight_sorcery/lang/en_us.json")) {
            assertNotNull(in, "en_us.json is not on the test classpath");
            lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (FightingStyle style : FightingStyle.values()) {
            int lines = lines(lang.get(BookText.descriptionKey(style)).getAsString(), StyleCardButton.TEXT_WIDTH);
            assertTrue(lines <= StyleCardButton.LINES, style.id() + " needs " + lines + " lines");
        }
    }

    /** The lines a text needs in this width, as Minecraft breaks it. */
    static int lines(String text, int room) {
        int lines = 1;
        int used = 0;
        for (String word : text.split(" ")) {
            int width = word.chars().map(StyleChoiceTextTest::width).sum();
            assertTrue(width <= room, "'" + word + "' is wider than its place");
            int withSpace = used == 0 ? width : used + width(' ') + width;
            if (withSpace > room) {
                lines++;
                used = width;
            } else {
                used = withSpace;
            }
        }
        return lines;
    }

    /** The widths of Minecraft's own font, the empty column after each letter included. */
    private static int width(int letter) {
        return switch (letter) {
            case 'i', '.', ',', ':', ';', '!', '|' -> 2;
            case 'l', '\'' -> 3;
            case ' ', 't', 'I', '[', ']' -> 4;
            case 'f', 'k', '(', ')', '"' -> 5;
            default -> 6;
        };
    }
}
