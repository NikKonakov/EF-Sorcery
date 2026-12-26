package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The middle of the crosshair, which every sign round it shares. */
class CrosshairPlaceTest {

    @Test
    void itIsTheEighthPixelOfThePictureTheGameCentres() {
        // The game draws its picture of 15 pixels at (size - 15) / 2, whether the interface is an even or an odd number of pixels long.
        assertEquals(206 + 7, CrosshairPlace.middle(427));
        assertEquals(232 + 7, CrosshairPlace.middle(480));
        assertEquals(120 + 7, CrosshairPlace.middle(255));
    }
}
