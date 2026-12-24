package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The gray of an icon for a move that is not possible. Colors are written as Minecraft keeps them: alpha, blue, green, red. */
class GrayTextureTest {

    @Test
    void grayKeepsTheLightAndTheOpacity() {
        assertEquals(0xFFFFFFFF, GrayTexture.gray(0xFFFFFFFF));
        assertEquals(0x80000000, GrayTexture.gray(0x80000000));
        // Red, green, blue: the eye sees green brightest.
        assertEquals(0xFF4C4C4C, GrayTexture.gray(0xFF0000FF));
        assertEquals(0xFF969696, GrayTexture.gray(0xFF00FF00));
        assertEquals(0xFF1D1D1D, GrayTexture.gray(0xFFFF0000));
        // Open stays open.
        assertEquals(0, GrayTexture.gray(0x00FFFFFF) >>> 24);
    }
}
