package com.sorcery.epicfightsorcery.technique;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The texts a player reads about the fists, in the language file: none calls Divergent Fist a
 * technique (build plan decision 2.10). The style and a technique are two things, and the word
 * is kept for the technique ladder of a later release.
 */
class DivergentFistLangTest {

    private static JsonObject lang() throws IOException {
        try (InputStream in = DivergentFistLangTest.class.getResourceAsStream("/assets/epicfight_sorcery/lang/en_us.json")) {
            assertNotNull(in, "en_us.json is not on the test classpath");
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }

    /** The lines above the hotbar, the book's Style tab, the step's announcement and the death messages. */
    private static boolean isAboutTheFists(String key) {
        return key.startsWith("message.epicfight_sorcery.")
            || key.startsWith("book.epicfight_sorcery.style_")
            || key.startsWith("feat.epicfight_sorcery.style_step_")
            || key.startsWith("death.attack.epicfight_sorcery.divergent_fist")
            || key.startsWith("notice.epicfight_sorcery.style_step");
    }

    @Test
    void noTextAboutTheFistsSaysTechniqueOrStage() throws IOException {
        int read = 0;
        for (Map.Entry<String, JsonElement> entry : lang().entrySet()) {
            if (!isAboutTheFists(entry.getKey())) {
                continue;
            }
            read++;
            String text = entry.getValue().getAsString().toLowerCase(Locale.ROOT);
            assertFalse(text.contains("technique"), entry.getKey() + " calls Divergent Fist a technique: " + text);
            assertFalse(text.contains("stage"), entry.getKey() + " speaks of a stage, which is the old technique ladder's word: " + text);
        }
        assertTrue(read >= 10, "only " + read + " texts about the fists were found; the keys may have been renamed");
    }

    @Test
    void everyStepHasItsNameAndTheNoticeHasItsTexts() throws IOException {
        JsonObject lang = lang();
        for (String step : new String[] {"lag", "echo", "rhythm", "mastery"}) {
            // StyleLadder.nameKey, which is the book's key: the title, the chat and the toast use it too.
            assertTrue(lang.has("book.epicfight_sorcery.style_step." + step), step);
        }
        for (String text : new String[] {"", ".punches", ".punch", ".specials", ".chat", ".chat.two"}) {
            assertTrue(lang.has("notice.epicfight_sorcery.style_step" + text), text);
        }
        assertTrue(lang.has("toast.epicfight_sorcery.style_step"));
    }
}
