package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UiAccentTest {

    private static double light(int rgb) {
        return 0.2126 * (rgb >> 16 & 255) + 0.7152 * (rgb >> 8 & 255) + 0.0722 * (rgb & 255);
    }

    @Test
    void theFiveStepsGetLighterAndHaveNoOpacity() {
        for (UiAccent accent : UiAccent.values()) {
            int[] steps = {accent.deep(), accent.dark(), accent.base(), accent.light(), accent.shine()};
            for (int i = 0; i < steps.length; i++) {
                assertTrue(steps[i] >>> 24 == 0, accent + " has opacity in step " + i);
                assertTrue(i == 0 || light(steps[i]) > light(steps[i - 1]) + 10.0, accent + " step " + i);
            }
        }
    }

    @Test
    void noTwoPagesShareAColour() {
        Set<Integer> seen = new HashSet<>();
        for (UiAccent accent : UiAccent.values()) {
            assertTrue(seen.add(accent.base()), accent + " is used twice");
        }
    }
}
