package com.sorcery.epicfightsorcery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.world.item.VowScrollItem;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The data files of the Cursed mobs point at each other by id: a tag lists entity ids, a loot
 * modifier names a tag and a loot table, and so on. The build does not load datapacks, so a
 * mistyped id would only show in game, as a Cursed mob that drops no relic or drowns. This test
 * follows the links.
 * <p>
 * It reads the files as plain JSON. It cannot check that the game accepts them.
 */
class DataFilesTest {

    private static final String MOD = "epicfight_sorcery";

    /**
     * The mod's resource folder, relative to the project folder that Gradle runs the tests in.
     * The files are read from disk and not from the classpath, because vanilla has files of the
     * same name (for example tags/entity_type/zombies.json) and the classpath may hand back those.
     */
    private static final Path RESOURCES = Path.of("src", "main", "resources");

    private static Path file(String path) {
        return RESOURCES.resolve(path.substring(1));
    }

    private static JsonObject json(String path) throws IOException {
        assertTrue(Files.isRegularFile(file(path)), "missing file: " + file(path));
        try (Reader reader = Files.newBufferedReader(file(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static boolean exists(String path) {
        return Files.isRegularFile(file(path));
    }

    private static List<String> values(String tagPath) throws IOException {
        List<String> ids = new ArrayList<>();
        for (JsonElement value : json(tagPath).getAsJsonArray("values")) {
            ids.add(value.getAsString());
        }
        return ids;
    }

    private static List<String> cursedMobs() throws IOException {
        return values("/data/" + MOD + "/tags/entity_type/cursed_mobs.json");
    }

    /** The list is written by hand. A mob that is missing on it has no relic to drop and is not looked at by any other check here. */
    @Test
    void everyMobTheModRegistersIsOnTheListOfCursedMobs() throws IOException {
        String code = Files.readString(Path.of("src/main/java/com/sorcery/epicfightsorcery/registry/SorceryEntities.java"));
        Matcher entity = Pattern.compile("REGISTRY\\.register\\(\\s*\"(\\w+)\".*?MobCategory\\.(\\w+)", Pattern.DOTALL).matcher(code);
        Set<String> mobs = new TreeSet<>();
        while (entity.find()) {
            if (!entity.group(2).equals("MISC")) {
                mobs.add(MOD + ":" + entity.group(1));
            }
        }
        assertFalse(mobs.isEmpty());
        assertEquals(mobs, new TreeSet<>(cursedMobs()));
    }

    @Test
    void everyCursedMobHasItsLootTableItsNameAndItsSpawnEgg() throws IOException {
        JsonObject lang = json("/assets/" + MOD + "/lang/en_us.json");
        List<String> mobs = cursedMobs();
        assertFalse(mobs.isEmpty());

        for (String id : mobs) {
            assertTrue(id.startsWith(MOD + ":"), id + " is not one of this mod's entities");
            String name = id.substring(MOD.length() + 1);
            assertTrue(exists("/data/" + MOD + "/loot_table/entities/" + name + ".json"), "no loot table for " + id);
            assertTrue(lang.has("entity." + MOD + "." + name), "no name in en_us.json for " + id);
            assertTrue(lang.has("item." + MOD + "." + name + "_spawn_egg"), "no spawn egg name for " + id);
            assertTrue(exists("/assets/" + MOD + "/models/item/" + name + "_spawn_egg.json"), "no spawn egg model for " + id);
        }
    }

    @Test
    void everyCursedMobIsInExactlyOneVanillaKindTag() throws IOException {
        // Without these tags a Cursed Zombie is not undead: it drowns, Smite does nothing and
        // healing potions heal it. A spider needs "arthropod" for Bane of Arthropods.
        List<String> inVanillaTags = new ArrayList<>();
        for (String tag : List.of("zombies", "skeletons", "arthropod")) {
            JsonObject file = json("/data/minecraft/tags/entity_type/" + tag + ".json");
            assertFalse(file.get("replace").getAsBoolean(), tag + ".json must add to the vanilla tag, not replace it");
            inVanillaTags.addAll(values("/data/minecraft/tags/entity_type/" + tag + ".json"));
        }

        for (String id : cursedMobs()) {
            assertEquals(1, inVanillaTags.stream().filter(id::equals).count(),
                id + " must be in exactly one of zombies.json, skeletons.json and arthropod.json");
        }
        for (String id : inVanillaTags) {
            assertTrue(cursedMobs().contains(id), id + " is in a vanilla tag file but not in cursed_mobs.json");
        }
    }

    @Test
    void theRelicDropIsLinkedFromTheModifierListToTheItem() throws IOException {
        JsonObject lang = json("/assets/" + MOD + "/lang/en_us.json");

        // NeoForge reads this list to find the mod's loot modifiers.
        JsonObject list = json("/data/neoforge/loot_modifiers/global_loot_modifiers.json");
        String modifierId = list.getAsJsonArray("entries").get(0).getAsString();
        assertEquals(MOD + ":cursed_relic_drop", modifierId);

        JsonObject modifier = json("/data/" + MOD + "/loot_modifiers/cursed_relic_drop.json");
        String tag = modifier.getAsJsonArray("conditions").get(0).getAsJsonObject()
            .getAsJsonObject("predicate").get("type").getAsString();
        assertEquals("#" + MOD + ":cursed_mobs", tag);

        String table = modifier.get("table").getAsString();
        assertEquals(MOD + ":gameplay/cursed_relic_drop", table);
        JsonObject relicTable = json("/data/" + MOD + "/loot_table/gameplay/cursed_relic_drop.json");

        String item = relicTable.getAsJsonArray("pools").get(0).getAsJsonObject()
            .getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString();
        assertEquals(MOD + ":cursed_relic", item);
        assertTrue(lang.has("item." + MOD + ".cursed_relic"));
        assertTrue(exists("/assets/" + MOD + "/models/item/cursed_relic.json"));
    }

    /** That the scroll really lies in the chest is asked in the game ({@code AncientVowGameTests}). */
    @Test
    void theScrollOfEveryVowHasItsModelItsPictureAndItsLoot() throws IOException {
        String modifiers = json("/data/neoforge/loot_modifiers/global_loot_modifiers.json").getAsJsonArray("entries").toString();
        for (AncientVow vow : AncientVow.values()) {
            String scroll = VowScrollItem.idOf(vow);
            JsonObject model = json("/assets/" + MOD + "/models/item/" + scroll + ".json");
            assertEquals(MOD + ":item/" + scroll, model.getAsJsonObject("textures").get("layer0").getAsString());
            assertTrue(exists("/assets/" + MOD + "/textures/item/" + scroll + ".png"), scroll);
            assertTrue(modifiers.contains("\"" + MOD + ":" + scroll + "\""), scroll);
        }
    }
}
