package com.sorcery.epicfightsorcery.combat.divergent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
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
    private static final List<String> ABOUT_THE_FISTS = List.of("message.epicfight_sorcery.", "book.epicfight_sorcery.style_",
        "feat.epicfight_sorcery.style_step_", "death.attack.epicfight_sorcery.divergent_fist", "notice.epicfight_sorcery.style_step");

    private static boolean isAboutTheFists(String key) {
        return ABOUT_THE_FISTS.stream().anyMatch(key::startsWith);
    }

    @Test
    void noTextAboutTheFistsSaysTechniqueOrStage() throws IOException {
        Set<String> found = new TreeSet<>();
        for (Map.Entry<String, JsonElement> entry : lang().entrySet()) {
            if (!isAboutTheFists(entry.getKey())) {
                continue;
            }
            ABOUT_THE_FISTS.stream().filter(entry.getKey()::startsWith).forEach(found::add);
            String text = entry.getValue().getAsString().toLowerCase(Locale.ROOT);
            assertFalse(text.contains("technique"), entry.getKey() + " calls Divergent Fist a technique: " + text);
            assertFalse(text.contains("stage"), entry.getKey() + " speaks of a stage, which is the old technique ladder's word: " + text);
        }
        assertEquals(new TreeSet<>(ABOUT_THE_FISTS), found, "no text begins like this any more; the keys may have been renamed");
    }

    @Test
    void everyStepHasItsNameAndTheNoticeHasItsTexts() throws IOException {
        JsonObject lang = lang();
        for (StyleStep step : StyleStep.values()) {
            // StyleLadder.nameKey, which is the book's key: the title uses it too.
            assertTrue(lang.has("book.epicfight_sorcery.style_step." + step.id()), step.id());
        }
        for (String text : new String[] {"", ".punches", ".punch", ".specials", ".black_flash"}) {
            assertTrue(lang.has("notice.epicfight_sorcery.style_step" + text), text);
        }
    }
}
