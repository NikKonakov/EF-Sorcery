package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The gray of an icon for a move that is not possible, and the red of the Brawler turned to raspberry. Colors are written as Minecraft keeps them: alpha, blue, green, red. */
class IconLookTest {

    @Test
    void grayKeepsTheLightAndTheOpacity() {
        assertEquals(0xFFFFFFFF, IconLook.gray(0xFFFFFFFF));
        assertEquals(0x80000000, IconLook.gray(0x80000000));
        // Red, green, blue: the eye sees green brightest.
        assertEquals(0xFF4C4C4C, IconLook.gray(0xFF0000FF));
        assertEquals(0xFF969696, IconLook.gray(0xFF00FF00));
        assertEquals(0xFF1D1D1D, IconLook.gray(0xFFFF0000));
        // Open stays open.
        assertEquals(0, IconLook.gray(0x00FFFFFF) >>> 24);
    }

    @Test
    void aColorIsWrittenIntoAPictureWithRedAndBlueChangedOver() {
        assertEquals(0xFF2A12D3, IconLook.asThePictureKeepsIt(0xFFD3122A));
        assertEquals(0x80112233, IconLook.asThePictureKeepsIt(0x80332211));
        assertEquals(0xFFD3122A, IconLook.asThePictureKeepsIt(IconLook.asThePictureKeepsIt(0xFFD3122A)), "twice is the color itself");
    }

    @Test
    void onlyRedTurnsToRaspberry() {
        // Halfway from red to magenta, as strong and as light as before.
        assertEquals(0xFF7F00FF, IconLook.raspberry(0xFF0000FF));
        assertEquals(0x808C2FEA, IconLook.raspberry(0x80452FEA));
        // The rope of the book's frame, amber, paper, the violet of cursed energy, white.
        for (int other : new int[] {0xFF6C9AD0, 0xFF1C9AF0, 0xFFBDE2EF, 0xFFEF457D, 0xFFFFFFFF, 0}) {
            assertEquals(other, IconLook.raspberry(other));
        }
    }
}
