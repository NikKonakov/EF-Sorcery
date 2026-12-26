package com.sorcery.epicfightsorcery.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Reads the clip files. Blows, parries and gestures begin and end in the first picture of the stance: they may not jump there. */
class StanceClipsTest {

    private static final List<String> STYLES = List.of("divergent_fist", "compact", "planted", "loose");
    /** Of a number in a joint's matrix: a thousandth of a block, a twentieth of a degree. */
    private static final double SAME = 0.001;

    private static JsonArray joints(String clip) throws IOException {
        String path = "/assets/epicfight_sorcery/animmodels/animations/biped/living/" + clip + ".json";
        try (InputStream file = StanceClipsTest.class.getResourceAsStream(path)) {
            assertNotNull(file, path);
            return JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("animation");
        }
    }

    private static JsonArray picture(JsonObject joint, boolean last) {
        JsonArray keys = joint.getAsJsonArray("transform");
        return keys.get(last ? keys.size() - 1 : 0).getAsJsonArray();
    }

    private static void assertSamePicture(String clip, boolean last, String other) throws IOException {
        JsonArray joints = joints(clip);
        JsonArray others = joints(other);
        assertEquals(others.size(), joints.size(), clip);
        for (JsonElement element : joints) {
            JsonObject joint = element.getAsJsonObject();
            String name = joint.get("name").getAsString();
            boolean found = false;
            for (JsonElement candidate : others) {
                if (name.equals(candidate.getAsJsonObject().get("name").getAsString())) {
                    found = true;
                    JsonArray here = picture(joint, last);
                    JsonArray there = picture(candidate.getAsJsonObject(), false);
                    for (int number = 0; number < there.size(); number++) {
                        assertEquals(there.get(number).getAsDouble(), here.get(number).getAsDouble(), SAME, clip + ": " + name + " jumps");
                    }
                }
            }
            assertTrue(found, clip + " has a joint " + name + " that " + other + " has not");
        }
    }

    @Test
    void theGestureBeginsAndEndsInTheStance() throws IOException {
        for (String style : STYLES) {
            assertSamePicture(style + "_b_series_end", false, style + "_b_idle");
            assertSamePicture(style + "_b_series_end", true, style + "_b_idle");
        }
    }

    private static void assertMeets(String clip, String next) throws IOException {
        assertSamePicture(clip, true, next);
    }

    @Test
    void aVariationBeginsAndEndsInTheStance() throws IOException {
        for (String style : STYLES) {
            for (String scene : List.of("_b_idle_var_1", "_b_idle_var_2")) {
                assertSamePicture(style + scene, false, style + "_b_idle");
                assertMeets(style + scene, style + "_b_idle");
            }
        }
    }

    /** He goes over into another stance, which repeats; the small scenes and the way back begin where a round of it ends. */
    @Test
    void theScenesOfAPlayerWhoIsAwayMeet() throws IOException {
        for (String style : STYLES) {
            assertSamePicture(style + "_b_afk_in", false, style + "_b_idle");
            assertMeets(style + "_b_afk_out", style + "_b_idle");
            for (String from : List.of("_b_afk_in", "_b_afk_loop", "_b_afk_1", "_b_afk_2")) {
                assertMeets(style + from, style + "_b_afk_loop");
            }
            for (String to : List.of("_b_afk_1", "_b_afk_2", "_b_afk_out")) {
                assertMeets(style + "_b_afk_loop", style + to);
            }
        }
    }

    @Test
    void theLoopsCloseWithoutAJump() throws IOException {
        for (String style : STYLES) {
            assertSamePicture(style + "_b_idle", true, style + "_b_idle");
            assertSamePicture(style + "_b_kneel", true, style + "_b_kneel");
        }
    }

    /** They begin in Epic Fight's own standing pose and not in ours; only the end has to meet. */
    @Test
    void theWaysIntoTheStanceEndInIt() throws IOException {
        assertMeets("divergent_fist_b_enter", "divergent_fist_b_idle");
        assertMeets("compact_b_enter_1", "compact_b_idle");
        assertMeets("compact_b_enter_2", "compact_b_idle");
        assertMeets("planted_b_enter", "planted_b_idle");
        assertMeets("loose_b_enter", "loose_b_idle");
    }
}
