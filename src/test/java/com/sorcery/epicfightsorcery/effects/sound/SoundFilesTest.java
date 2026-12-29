package com.sorcery.epicfightsorcery.effects.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The sound files and {@code sounds.json} fit together. The game says nothing about a mistake here: a stereo file
 * is heard equally loud from everywhere, a missing subtitle shows its key, a forgotten file only makes the mod bigger.
 */
class SoundFilesTest {

    private static final Path ASSETS = Path.of("src", "main", "resources", "assets", "epicfight_sorcery");

    /** Music has no subtitle, as the game's own has none, and a slot may wait for a resource pack to fill it. */
    private static final String MUSIC = "music.";

    private static JsonObject json(String file) throws IOException {
        try (Reader reader = Files.newBufferedReader(ASSETS.resolve(file), StandardCharsets.UTF_8)) {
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
}
