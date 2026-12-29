package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.progress.book.BookMove;
import com.sorcery.epicfightsorcery.progress.book.BookText;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The panel about a style is small: a text that needs one more line than there is room for would lose it. */
class StyleChoiceTextTest {

    @Test
    void everyTextFitsThePanel() throws IOException {
        JsonObject lang = lang();
        for (FightingStyle style : FightingStyle.values()) {
            assertFits(lang, BookText.descriptionKey(style), StylePanel.TEXT_WIDTH, StylePanel.LINES);
            assertFits(lang, BookText.againstKey(style), StylePanel.AGAINST_WIDTH, StylePanel.AGAINST_LINES);
        }
        for (String bar : List.of("hit", "reach", "crowds")) {
            assertFits(lang, "book.epicfight_sorcery.styles.bar." + bar, StylePanel.BAR_NAME_WIDTH, 1);
        }
    }

    @Test
    void everyTextFitsThePlateOfTheBook() throws IOException {
        JsonObject lang = lang();
        for (FightingStyle style : FightingStyle.values()) {
            assertFits(lang, BookText.descriptionKey(style), StylePanel.TEXT_WIDTH, StylePanel.READ_LINES);
            for (String key : List.of(BookText.againstKey(style), BookText.weakKey(style))) {
                assertFits(lang, key, StylePanel.TEXT_WIDTH, 1);
            }
            for (String guard : StylePanel.GUARDS) {
                assertFits(lang, BookMove.nameKey(guard) + "." + style.id(), StylePanel.TEXT_WIDTH, StylePanel.READ_LINES);
            }
        }
    }

    @Test
    void noStyleIsWeakWhereItIsGood() throws IOException {
        JsonObject lang = lang();
        for (FightingStyle style : FightingStyle.values()) {
            assertNotEquals(afterTheFirstWord(lang, BookText.againstKey(style)), afterTheFirstWord(lang, BookText.weakKey(style)), style.id());
        }
    }

    /** "Good in a duel." and "Weak in a crowd.": what the style is good or weak at. */
    private static String afterTheFirstWord(JsonObject lang, String key) {
        String text = lang.get(key).getAsString();
        return text.substring(text.indexOf(' '));
    }

    /** The arrows of the triangle: who beats whom. */
    @Test
    void theThreeAtTheCornersBeatEachOtherInACircle() {
        for (FightingStyle style : FightingStyle.values()) {
            assertEquals(StyleTriangle.isCorner(style), StyleTriangle.beats(style).isPresent());
            StyleTriangle.beats(style).flatMap(StyleTriangle::beats).flatMap(StyleTriangle::beats).ifPresent(last -> assertEquals(style, last));
        }
    }

    static JsonObject lang() throws IOException {
        try (InputStream in = StyleChoiceTextTest.class.getResourceAsStream("/assets/epicfight_sorcery/lang/en_us.json")) {
            assertNotNull(in, "en_us.json is not on the test classpath");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static void assertFits(JsonObject lang, String key, int width, int most) {
        int lines = lines(lang.get(key).getAsString(), width);
        assertTrue(lines <= most, key + " needs " + lines + " lines");
    }

    /** The lines a text needs in this width, as Minecraft breaks it. */
    static int lines(String text, int room) {
        int lines = 1;
        int used = 0;
        for (String word : text.split(" ")) {
            int width = width(word);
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

    static int width(String text) {
        return text.chars().map(StyleChoiceTextTest::width).sum();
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
