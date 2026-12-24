package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The gray of an icon for a move that is not possible, and the shadow behind every icon. Colors are written as Minecraft keeps them: alpha, blue, green, red. */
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
    void theDistanceIsCountedFromTheSignAndReachesIntoTheMargin() {
        // Two pixels wide, one high: the left one is the sign, the right one only a soft edge.
        double[] distances = IconLook.distances(new int[] {0xFF000000, 0x80000000}, 2, 1, 1);
        double corner = Math.sqrt(2);
        double far = Double.POSITIVE_INFINITY;
        assertArrayEquals(new double[] {
            corner, 1, corner, far,
            1, 0, 1, far,
            corner, 1, corner, far}, distances, 1e-9);
    }

    @Test
    void theShadowIsDarkestBesideTheSignAndRunsOut() {
        assertEquals(0, IconLook.shadow(0));
        assertEquals(204, IconLook.shadow(1));
        for (int distance = 1; distance < 6; distance++) {
            assertTrue(IconLook.shadow(distance) > IconLook.shadow(distance + 1));
        }
        assertEquals(0, IconLook.shadow(6));
        // An empty picture has no sign and so no shadow.
        assertEquals(0, IconLook.shadow(Double.POSITIVE_INFINITY));
    }
}
