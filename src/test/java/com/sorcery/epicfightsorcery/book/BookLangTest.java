package com.sorcery.epicfightsorcery.book;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import com.sorcery.epicfightsorcery.item.RelicOutcome;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * Every text key the code builds from an id must exist in the English lang file. A missing key
 * does not break the build; the game just shows the raw key, so this test is the only guard.
 */
class BookLangTest {

    private static JsonObject lang() throws IOException {
        try (InputStream in = BookLangTest.class.getResourceAsStream("/assets/epicfight_sorcery/lang/en_us.json")) {
            assertNotNull(in, "en_us.json is not on the test classpath");
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }

    @Test
    void everyKeyBuiltFromAnIdHasAText() throws IOException {
        List<String> keys = new ArrayList<>();
        for (SorceryPath path : SorceryPath.values()) {
            keys.add(BookText.nameKey(path));
            keys.add(BookText.descriptionKey(path));
        }
        for (CeStep step : CeStep.values()) {
            keys.add(BookText.nameKey(step));
            keys.add(BookText.descriptionKey(step));
        }
        for (TechniqueStage stage : TechniqueStage.values()) {
            keys.add(BookText.nameKey(stage));
            keys.add(BookText.descriptionKey(stage));
        }
        for (TechniqueStats.Stat stat : TechniqueStats.DIVERGENT_FIST) {
            keys.add(stat.nameKey());
        }
        for (ResourceLocation feat : BookFeats.ALL) {
            BookFeat line = new BookFeat(feat, true);
            keys.add(line.nameKey());
            keys.add(line.descriptionKey());
        }
        for (RelicOutcome outcome : RelicOutcome.values()) {
            keys.add(outcome.messageKey());
        }
        for (String tab : List.of("path", "ce", "technique", "feats")) {
            // The same keys client/book/BookTab builds. That class is client code, so it is not used here.
            keys.add("book.epicfight_sorcery.tab." + tab);
            keys.add("book.epicfight_sorcery.tab." + tab + ".hint");
        }
        keys.add("item.epicfight_sorcery.cursed_relic.tooltip");
        keys.add("book.epicfight_sorcery.sorcerer_only");
        keys.add("book.epicfight_sorcery.sorcerer_only.chosen");

        JsonObject lang = lang();
        for (String key : keys) {
            assertTrue(lang.has(key), "en_us.json has no text for '" + key + "'");
        }
    }
}
