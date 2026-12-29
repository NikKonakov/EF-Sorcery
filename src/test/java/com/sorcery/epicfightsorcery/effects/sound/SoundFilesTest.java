package com.sorcery.epicfightsorcery.effects.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import org.junit.jupiter.api.Test;

/**
 * The sound files and {@code sounds.json} fit together. The game says nothing about a mistake here: a stereo file
 * is heard equally loud from everywhere, a missing subtitle shows its key, a forgotten file only makes the mod bigger.
 */
class SoundFilesTest {

    private static final Path ASSETS = Path.of("src", "main", "resources", "assets", "epicfight_sorcery");

    /** Music has no subtitle, as the game's own has none. */
    private static final String MUSIC = "music.";
    private static final Set<String> ZONE_MUSIC = Set.of("music.zone.start", "music.zone.loop", "music.zone.end");
    private static final Path TEMPLATE_PACK = Path.of("docs", "content", "zone-music", "template-pack", "assets", "epicfight_sorcery");
    /** The shortest Zone, in seconds. A start that is longer would be cut in the middle. */
    private static final double SHORTEST_ZONE = 7.0;

    private static JsonObject json(String file) throws IOException {
        return json(ASSETS, file);
    }

    private static JsonObject json(Path assets, String file) throws IOException {
        try (Reader reader = Files.newBufferedReader(assets.resolve(file), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void everyEventHasASubtitleAndEveryFileIsPlayedByOne() throws IOException {
        JsonObject lang = json("lang/en_us.json");
        Set<String> played = new TreeSet<>();
        for (var event : json("sounds.json").entrySet()) {
            JsonObject entry = event.getValue().getAsJsonObject();
            if (event.getKey().startsWith(MUSIC)) {
                assertFalse(entry.has("subtitle"), event.getKey() + " is music and has a subtitle");
                assertFalse(entry.getAsJsonArray("sounds").isEmpty(), event.getKey() + " plays nothing");
                for (JsonElement sound : entry.getAsJsonArray("sounds")) {
                    // Without "stream" a long file is unpacked whole into the memory.
                    assertTrue(sound.getAsJsonObject().get("stream").getAsBoolean(), event.getKey() + " is not streamed");
                    played.add(sound.getAsJsonObject().get("name").getAsString());
                }
                continue;
            }
            assertTrue(lang.has(entry.get("subtitle").getAsString()), event.getKey() + " has a subtitle with no text");
            assertFalse(entry.getAsJsonArray("sounds").isEmpty(), event.getKey() + " plays nothing");
            for (JsonElement sound : entry.getAsJsonArray("sounds")) {
                // Epic Fight's own sounds play at full volume, and the files are made as loud as those.
                assertTrue(sound.isJsonPrimitive(), event.getKey() + ": give the file's name alone, so that it plays at full volume");
                played.add(sound.getAsString());
            }
        }
        try (Stream<Path> files = Files.walk(ASSETS.resolve("sounds"))) {
            Set<String> present = files.filter(Files::isRegularFile)
                .map(file -> "epicfight_sorcery:" + ASSETS.resolve("sounds").relativize(file).toString()
                    .replace('\\', '/').replaceFirst("\\.ogg$", ""))
                .collect(Collectors.toCollection(TreeSet::new));
            assertEquals(present, played);
        }
    }

    /** Only a mono sound comes from a place in the world. In an OGG file the number of channels is byte 11 after "\1vorbis" begins. */
    @Test
    void everyFileIsMonoVorbis() throws IOException {
        try (Stream<Path> files = Files.walk(ASSETS.resolve("sounds"))) {
            // Music comes from no place, so it may be stereo.
            List<Path> placed = files.filter(Files::isRegularFile).filter(file -> !file.startsWith(ASSETS.resolve("sounds").resolve("music"))).toList();
            assertFalse(placed.isEmpty());
            for (Path file : placed) {
                byte[] bytes = Files.readAllBytes(file);
                String head = new String(bytes, 0, 64, StandardCharsets.ISO_8859_1);
                int vorbis = head.indexOf("\u0001vorbis");
                assertTrue(head.startsWith("OggS") && vorbis > 0, file + " is no OGG Vorbis file");
                assertEquals(1, bytes[vorbis + 11], file + " is not mono");
            }
        }
    }

    /** One file of the Zone's music as the game's own decoder gives it: stereo, left and right by turns. */
    private static float[] music(String slot) throws IOException {
        JsonElement sound = json("sounds.json").getAsJsonObject(slot).getAsJsonArray("sounds").get(0);
        String name = sound.getAsJsonObject().get("name").getAsString().replace("epicfight_sorcery:", "");
        FloatArrayList samples = new FloatArrayList();
        try (JOrbisAudioStream stream = new JOrbisAudioStream(Files.newInputStream(ASSETS.resolve("sounds").resolve(name + ".ogg")))) {
            assertEquals(2, stream.getFormat().getChannels(), slot + " is not stereo");
            assertEquals(44100.0F, stream.getFormat().getSampleRate(), slot);
            while (stream.readChunk(samples::add)) {
                // The next piece of the file.
            }
        }
        return samples.toFloatArray();
    }

    private static double seconds(float[] samples) {
        return samples.length / 2 / 44100.0;
    }

    @Test
    void theZoneHasMusicFromItsFirstMomentToItsEnd() throws IOException {
        for (String slot : ZONE_MUSIC) {
            float loudest = 0.0F;
            for (float sample : music(slot)) {
                loudest = Math.max(loudest, Math.abs(sample));
            }
            assertTrue(loudest > 0.1F && loudest <= 0.6F, slot + " has to be heard under the blows, and its peak is " + loudest);
        }
        assertTrue(seconds(music("music.zone.start")) < SHORTEST_ZONE, "the start is longer than a Zone");
        double loop = seconds(music("music.zone.loop"));
        assertTrue(loop >= 30.0 && loop <= 60.0, "the loop is " + loop + " s long");
    }

    /** The game plays the first sample right after the last one, so the step between them must be no larger than those inside the music. */
    @Test
    void theLoopOfTheZoneHasNoClickAtItsSeam() throws IOException {
        float[] loop = music("music.zone.loop");
        float[] steps = new float[loop.length - 2];
        for (int i = 0; i < steps.length; i++) {
            steps[i] = Math.abs(loop[i + 2] - loop[i]);
        }
        Arrays.sort(steps);
        float usual = steps[(int) (steps.length * 0.99)];
        for (int channel = 0; channel < 2; channel++) {
            float seam = Math.abs(loop[channel] - loop[loop.length - 2 + channel]);
            assertTrue(seam < usual, "the loop jumps by " + seam + " at its seam, 99 of 100 steps inside it are under " + usual);
        }
    }

    /**
     * A player's own music takes the place of the mod's and does not join it. His files have other names than the mod's: with the same
     * name, a slot he forgot to fill would play the mod's piece over his own.
     */
    @Test
    void theTemplatePackReplacesTheMusicOfTheZone() throws IOException {
        JsonObject pack = json(TEMPLATE_PACK, "sounds.json");
        assertEquals(ZONE_MUSIC, pack.keySet());
        for (String slot : ZONE_MUSIC) {
            JsonObject entry = pack.getAsJsonObject(slot);
            assertTrue(entry.get("replace").getAsBoolean(), slot + " is added to the mod's music");
            for (JsonElement sound : entry.getAsJsonArray("sounds")) {
                assertTrue(sound.getAsJsonObject().get("stream").getAsBoolean(), slot + " is not streamed");
                String name = sound.getAsJsonObject().get("name").getAsString().replace("epicfight_sorcery:", "");
                assertFalse(Files.exists(ASSETS.resolve("sounds").resolve(name + ".ogg")), name + " is a file of the mod too");
            }
        }
    }
}
