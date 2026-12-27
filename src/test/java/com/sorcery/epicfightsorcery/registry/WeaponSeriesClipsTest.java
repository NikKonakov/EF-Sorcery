package com.sorcery.epicfightsorcery.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/**
 * Reads the clips of the series with a weapon ({@link SorceryWeaponHits}). The author's rule: every hit starts where the one before has
 * ended. Only the way he faces may differ, because in the game he turns to the enemy with every hit; so the root is left out.
 */
class WeaponSeriesClipsTest {

    /** Of a number in a joint's matrix: a thousandth of a block, a twentieth of a degree. */
    private static final double SAME = 0.001;
    private static final double A_PICTURE = 1.0 / 60.0;

    /** A hit, and the second in its clip at which the next one may begin. */
    private record Hit(String clip, double ends) {}

    private static final List<List<Hit>> SERIES = List.of(
        List.of(new Hit("compact_b_sword_auto_1", 0.670), new Hit("compact_b_sword_auto_2", 0.680), new Hit("compact_b_sword_auto_3", 0.0)),
        List.of(new Hit("planted_b_great_auto_1", 1.320), new Hit("planted_b_great_auto_2", 0.0)),
        List.of(new Hit("planted_b_axe_auto_1", 1.040), new Hit("planted_b_axe_auto_2", 0.900), new Hit("planted_b_axe_auto_3", 0.0)),
        List.of(new Hit("planted_b_mace_auto_1", 0.980), new Hit("planted_b_mace_auto_2", 0.680), new Hit("planted_b_mace_auto_3", 0.0)),
        List.of(new Hit("loose_b_spear_auto_1", 0.740), new Hit("loose_b_spear_auto_2", 1.033), new Hit("loose_b_spear_auto_3", 0.850),
            new Hit("loose_b_spear_auto_4", 0.0)),
        List.of(new Hit("loose_b_long_auto_1", 0.700), new Hit("loose_b_long_auto_2", 0.720), new Hit("loose_b_long_auto_3", 0.0)),
        List.of(new Hit("loose_b_dual_dagger_auto_1", 0.460), new Hit("loose_b_dual_dagger_auto_2", 0.320), new Hit("loose_b_dual_dagger_auto_3", 0.350),
            new Hit("loose_b_dual_dagger_rush", 0.0)));

    /** Each joint with its matrix in the picture nearest to this second. */
    private static Map<String, JsonArray> picture(String clip, double second) throws IOException {
        String path = "/assets/epicfight_sorcery/animmodels/animations/biped/" + clip + ".json";
        try (InputStream file = WeaponSeriesClipsTest.class.getResourceAsStream(path)) {
            assertNotNull(file, path);
            Map<String, JsonArray> joints = new TreeMap<>();
            for (JsonElement element : JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("animation")) {
                JsonObject joint = element.getAsJsonObject();
                JsonArray times = joint.getAsJsonArray("time");
                int nearest = 0;
                for (int key = 1; key < times.size(); key++) {
                    if (Math.abs(times.get(key).getAsDouble() - second) < Math.abs(times.get(nearest).getAsDouble() - second)) {
                        nearest = key;
                    }
                }
                // A joint that never moves has two keys only, and both are the same.
                if (times.size() > 2) {
                    assertEquals(second, times.get(nearest).getAsDouble(), A_PICTURE, clip + " has no picture there");
                }
                joints.put(joint.get("name").getAsString(), joint.getAsJsonArray("transform").get(nearest).getAsJsonArray());
            }
            joints.remove("Root");
            return joints;
        }
    }

    private static void assertSame(Map<String, JsonArray> here, Map<String, JsonArray> there, String where) {
        assertEquals(here.keySet(), there.keySet(), where);
        here.forEach((joint, matrix) -> {
            for (int number = 0; number < matrix.size(); number++) {
                assertEquals(matrix.get(number).getAsDouble(), there.get(joint).get(number).getAsDouble(), SAME, where + ": " + joint + " jumps");
            }
        });
    }

    @Test
    void everyHitBeginsWhereTheOneBeforeHasEnded() throws IOException {
        for (List<Hit> series : SERIES) {
            for (int hit = 1; hit < series.size(); hit++) {
                Hit before = series.get(hit - 1);
                String clip = series.get(hit).clip();
                assertSame(picture("combat/" + before.clip(), before.ends()), picture("combat/" + clip, 0.0), before.clip() + " to " + clip);
            }
        }
    }

    @Test
    void theFirstHitBeginsInTheStance() throws IOException {
        for (List<Hit> series : SERIES) {
            String first = series.getFirst().clip();
            String stance = first.substring(0, first.indexOf("_auto_")) + "_idle";
            assertSame(picture("living/" + stance, 0.0), picture("combat/" + first, 0.0), stance + " to " + first);
        }
    }
}
