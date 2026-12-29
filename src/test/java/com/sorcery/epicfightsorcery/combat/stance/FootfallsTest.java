package com.sorcery.epicfightsorcery.combat.stance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** One sound for one foot that comes down, at the moment the drawing puts it there. */
class FootfallsTest {

    private static final List<String> STYLES = List.of("divergent_fist", "compact", "planted", "loose");
    /** The game looks at a clip once in a tick. */
    private static final float TICK = 0.05F;
    /** A sole stands when its lowest corner is this low, and is off the floor when it is this high, in blocks. */
    private static final double DOWN = 0.0;
    private static final double UP = 0.02;

    private static List<String> clips() {
        List<String> clips = new ArrayList<>();
        STYLES.forEach(style -> clips.addAll(List.of(style + "_b_walk", style + "_b_run")));
        return clips;
    }

    @Test
    void everyWalkAndRunHasItsFootfallsAndNoOtherClip() {
        assertEquals(clips().size(), Footfalls.OF_THE_CLIPS.size());
        for (String clip : clips()) {
            Footfalls falls = Footfalls.of("biped/living/" + clip);
            assertNotNull(falls, clip);
            assertEquals(falls.lands().length, falls.lifts().length, clip);
        }
        assertNull(Footfalls.of("biped/living/compact_b_idle"));
    }

    /** Slower than a walk, a sprint, twice a sprint; from every moment the clip can stand at in a tick; forward and backward. */
    @Test
    void aRoundOfTheClipSoundsOnceForEveryFoot() {
        for (String clip : clips()) {
            Footfalls falls = Footfalls.of(clip);
            float length = 2.5F;
            for (float speed : new float[] {0.3F, 1.0F, 1.16F, 2.4F}) {
                for (boolean backward : new boolean[] {false, true}) {
                    int rounds = 40;
                    int heard = 0;
                    double at = 0.013;
                    double end = at + rounds * length;
                    while (at < end) {
                        double next = Math.min(end, at + TICK * speed);
                        float from = (float) (at % length);
                        float to = (float) (next % length);
                        heard += falls.between(length, backward ? length - from : from, backward ? length - to : to, backward);
                        at = next;
                    }
                    assertEquals(rounds * falls.lands().length, heard, clip + " at speed " + speed + (backward ? " backward" : ""));
                }
            }
        }
    }

    @Test
    void aClipThatStandsStillIsSilent() {
        Footfalls falls = Footfalls.of("compact_b_run");
        float lands = falls.lands()[0];
        assertEquals(1, falls.between(2.0F, lands - 0.01F, lands, false));
        assertEquals(0, falls.between(2.0F, lands, lands, false));
        assertEquals(0, falls.between(2.0F, lands, lands + 0.01F, false));
    }

    /** Reads the clips. When this fails a walk or run was redrawn: the message has the numbers for {@link Footfalls}. */
    @Test
    void theNumbersAreThoseOfTheDrawing() throws IOException {
        for (String clip : clips()) {
            Drawing drawing = Drawing.read(clip);
            List<Float> lands = new ArrayList<>();
            List<Float> lifts = new ArrayList<>();
            for (String side : List.of("_R", "_L")) {
                drawing.follow(side, lands, lifts);
            }
            assertSame(clip + " lands", lands, Footfalls.of(clip).lands());
            assertSame(clip + " lifts", lifts, Footfalls.of(clip).lifts());
        }
    }

    private static void assertSame(String what, List<Float> drawn, float[] written) {
        drawn.sort(null);
        boolean same = drawn.size() == written.length;
        for (int i = 0; same && i < written.length; i++) {
            same = Math.abs(drawn.get(i) - written[i]) <= 0.02F;
        }
        assertTrue(same, what + " at " + drawn);
    }

    /** The joints a foot hangs on, and their pictures. All of them have the same moments. */
    private record Drawing(JsonArray times, Map<String, JsonArray> joints) {

        static Drawing read(String clip) throws IOException {
            String path = "/assets/epicfight_sorcery/animmodels/animations/biped/living/" + clip + ".json";
            try (InputStream file = FootfallsTest.class.getResourceAsStream(path)) {
                assertNotNull(file, path);
                Map<String, JsonArray> joints = new HashMap<>();
                JsonArray times = null;
                for (JsonElement element : JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8))
                        .getAsJsonObject().getAsJsonArray("animation")) {
                    JsonObject joint = element.getAsJsonObject();
                    joints.put(joint.get("name").getAsString(), joint.getAsJsonArray("transform"));
                    if ("Leg_R".equals(joint.get("name").getAsString())) {
                        times = joint.getAsJsonArray("time");
                    }
                }
                return new Drawing(times, joints);
            }
        }

        private double[][] matrix(String joint, int picture) {
            JsonArray keys = this.joints.get(joint);
            JsonArray numbers = keys.get(Math.min(picture, keys.size() - 1)).getAsJsonArray();
            double[][] matrix = new double[4][4];
            for (int i = 0; i < 16; i++) {
                matrix[i / 4][i % 4] = numbers.get(i).getAsDouble();
            }
            return matrix;
        }

        /** Height of the lowest corner of the shoe. */
        private double sole(String side, int picture) {
            double[][] leg = times(times(matrix("Root", picture), matrix("Thigh" + side, picture)), matrix("Leg" + side, picture));
            double lowest = Double.MAX_VALUE;
            for (double x : new double[] {-0.125, 0.125}) {
                for (double z : new double[] {-0.125, 0.125}) {
                    lowest = Math.min(lowest, leg[2][0] * x + leg[2][1] * 0.375 + leg[2][2] * z + leg[2][3]);
                }
            }
            return lowest;
        }

        private static double[][] times(double[][] a, double[][] b) {
            double[][] product = new double[4][4];
            for (int row = 0; row < 4; row++) {
                for (int column = 0; column < 4; column++) {
                    for (int i = 0; i < 4; i++) {
                        product[row][column] += a[row][i] * b[i][column];
                    }
                }
            }
            return product;
        }

        /** Once round the loop, beginning where the foot is highest. The last picture is the first one again. */
        void follow(String side, List<Float> lands, List<Float> lifts) {
            int pictures = this.times.size() - 1;
            int highest = 0;
            for (int i = 1; i < pictures; i++) {
                highest = sole(side, i) > sole(side, highest) ? i : highest;
            }
            boolean stands = false;
            for (int i = 1; i <= pictures; i++) {
                int picture = (highest + i) % pictures;
                double height = sole(side, picture);
                if (stands ? height > UP : height <= DOWN) {
                    stands = !stands;
                    (stands ? lands : lifts).add(this.times.get(picture).getAsFloat());
                }
            }
        }
    }

    /** Played backward a sole comes down where the drawing lifts it. */
    @Test
    void backwardAFootIsHeardWhereItIsLifted() {
        Footfalls falls = Footfalls.of("compact_b_walk");
        float lifts = falls.lifts()[0];
        assertEquals(1, falls.between(2.0F, lifts + 0.01F, lifts, true));
        assertEquals(0, falls.between(2.0F, lifts, lifts, true));
        assertEquals(0, falls.between(2.0F, lifts, lifts - 0.01F, true));
    }
}
