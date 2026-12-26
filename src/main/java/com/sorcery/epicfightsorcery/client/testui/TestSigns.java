package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.hud.HudSigns;
import com.sorcery.epicfightsorcery.client.ui.UiSign;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * The signs in the row "Endless" of the test menu (the author, Dec 26: "in place of the names put icons, so that it all
 * takes a little less room"). What a player knows from the screen keeps its picture: Minecraft's heart and drumstick, and
 * the flame and the eye of the energy display. The lightning and the hourglass are drawn here.
 */
final class TestSigns {
    private TestSigns() {}

    static final UiSign HEALTH = UiSign.ofHud(minecraft("hud/heart/container"), minecraft("hud/heart/full"));
    static final UiSign FOOD = UiSign.ofHud(minecraft("hud/food_empty"), minecraft("hud/food_full"));
    static final UiSign FOCUS = HudSigns.FOCUS;
    static final UiSign ENERGY = HudSigns.ENERGY;

    /** Dark edge, light, body and shade of the two signs drawn here. */
    private static final Map<Character, Integer> BOLT = Map.of('k', 0xFF07050D, 'l', 0xFFFFF7B8, 'b', 0xFFF6CE3C, 's', 0xFFC98A1B);
    private static final Map<Character, Integer> GLASS = Map.of('k', 0xFF07050D, 'w', 0xFFB9793C, 'g', 0xFFBFE4EE, 's', 0xFFF6CE3C);

    static final UiSign STAMINA = UiSign.ofPixels(BOLT,
        "......kkkkk.",
        ".....klbbk..",
        "....klbbk...",
        "...klbbk....",
        "..klbbkkkk..",
        "..klbbbbbk..",
        "..kkkkbbk...",
        "....klbk....",
        "...klbk.....",
        "...kbsk.....",
        "..kbsk......",
        "..kkk.......");

    static final UiSign COOLDOWNS = UiSign.ofPixels(GLASS,
        ".kkkkkkkkkk.",
        ".kwwwwwwwwk.",
        ".kkkkkkkkkk.",
        "..kgggggsk..",
        "..kgssssgk..",
        "...kgssgk...",
        "...kggsgk...",
        "..kgggsggk..",
        "..kgssssgk..",
        ".kkkkkkkkkk.",
        ".kwwwwwwwwk.",
        ".kkkkkkkkkk.");

    private static ResourceLocation minecraft(String sprite) {
        return ResourceLocation.withDefaultNamespace(sprite);
    }
}
