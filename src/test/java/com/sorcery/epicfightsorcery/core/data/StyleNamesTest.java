package com.sorcery.epicfightsorcery.core.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.progress.book.BookText;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * For the player the fighting styles are Base, Brawler, Powerhouse and Trickster. The names of the
 * characters three of them were built from stay in ids, clips and comments; no text a player can see holds one.
 */
class StyleNamesTest {

    private static final Path LANG = Path.of("src/main/resources/assets/epicfight_sorcery/lang/en_us.json");
    private static final Path CODE = Path.of("src/main/java");
    /** As a word of a sentence. An id is written small and is no text: "itadori". */
    private static final Pattern CHARACTER = Pattern.compile("\\b(Itadori|Yuji|Todo|Aoi|Mahito)\\b");
    private static final Pattern LITERAL = Pattern.compile("\"(?:[^\"\\\\]|\\\\.)*\"");

    private static JsonObject lang() throws IOException {
        return JsonParser.parseString(Files.readString(LANG)).getAsJsonObject();
    }

    @Test
    void theNameInTheCodeIsTheOneInTheLangFile() throws IOException {
        JsonObject lang = lang();
        for (FightingStyle style : FightingStyle.values()) {
            assertEquals(lang.get(BookText.nameKey(style)).getAsString(), style.shownName());
        }
    }

    @Test
    void noTextOfTheLangFileNamesACharacter() throws IOException {
        TreeSet<String> found = new TreeSet<>();
        for (Map.Entry<String, JsonElement> text : lang().entrySet()) {
            if (CHARACTER.matcher(text.getValue().getAsString()).find()) {
                found.add(text.getKey() + ": " + text.getValue());
            }
        }
        assertEquals(List.of(), List.copyOf(found), "say Brawler, Powerhouse or Trickster");
    }

    /** Commands, the settings' explanations, the test tools and the fight log are written in the code. GameTests nobody reads in the game. */
    @Test
    void noTextInTheCodeNamesACharacter() throws IOException {
        TreeSet<String> found = new TreeSet<>();
        int texts = 0;
        try (Stream<Path> files = Files.walk(CODE)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                for (String line : Files.readAllLines(file)) {
                    String code = line.strip();
                    if (code.startsWith("*") || code.startsWith("/")) {
                        continue;
                    }
                    Matcher literal = LITERAL.matcher(code);
                    while (literal.find()) {
                        texts++;
                        if (CHARACTER.matcher(literal.group()).find()) {
                            found.add(file.getFileName() + ": " + literal.group());
                        }
                    }
                }
            }
        }
        assertTrue(texts > 1000, "only " + texts + " texts were looked at");
        assertEquals(List.of(), List.copyOf(found), "say Brawler, Powerhouse or Trickster");
    }
}
