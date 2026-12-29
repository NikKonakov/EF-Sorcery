package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Each sound that belongs to the specials alone can be switched off in the test menu, and the switch is on the menu. The classes cannot be
 * loaded here, because the game's registries are not filled in a unit test, so their text is read.
 */
class SwitchedSoundsTest {

    private static final Path CLIENT = Path.of("src/main/java/com/sorcery/epicfightsorcery/client");

    private static final Map<String, List<String>> SWITCHES = Map.of(
        "SPECIAL_HITS", List.of("HIT_QUICK_SOLE", "HIT_QUICK_SMASH", "HIT_QUICK_BONE", "HIT_MASSIVE_SMASH", "HIT_MASSIVE_RAM"),
        "SPECIAL_DEPTH", List.of("IMPACT_DEPTH"),
        "LEG_SWING", List.of("SWING_LEG_LIGHT", "SWING_LEG_HEAVY"),
        "COMES_DOWN", List.of("LAND_QUICK", "LAND_MASSIVE", "LAND_BODY"),
        "SPECIAL_VOICE", List.of("ENERGY_VOICE_STRIKE"));

    @Test
    void theSoundsOfTheSpecialsHaveTheirSwitches() throws IOException {
        String rules = Files.readString(CLIENT.resolve("fx/SwitchedSounds.java")) + Files.readString(CLIENT.resolve("fx/SoundMoment.java"));
        String menu = Files.readString(CLIENT.resolve("testui/TestTools.java"));
        String signs = Files.readString(CLIENT.resolve("testui/EffectSigns.java"));
        String all = Files.readString(CLIENT.resolve("fx/EffectSwitches.java")).split("ALL = List\\.of\\(")[1];
        SWITCHES.forEach((with, sounds) -> {
            for (String sound : sounds) {
                String asks = "(EffectSwitches." + with + ", SorcerySounds." + sound;
                assertTrue(rules.contains(asks + ".getId()") || rules.contains(asks + ", "), sound + " does not ask " + with);
            }
            assertTrue(menu.contains("EffectSwitches." + with + ".button()"), with + " has no button");
            assertTrue(signs.contains("EffectSwitches." + with + ".shownName()"), with + " has no sign");
            assertTrue(all.contains(" " + with + ","), with + " is not saved with the others");
        });
    }
}
