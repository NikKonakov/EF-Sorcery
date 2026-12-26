package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import org.junit.jupiter.api.Test;

/** Where the round looks stand: beside the hotbar, never on it and never off the screen. */
class RoundLooksTest {

    @Test
    void theRingStandsBesideTheHotbar() {
        UiPlace.Corner place = CeHudLayout.place(new UiSize(480, 270), RoundLooks.RING, false);
        // The hotbar begins at 149.
        assertEquals(149 - CeHudLayout.GAP, place.left() + RoundLooks.RING.width());
        // Everything that hangs under the ring is on the screen.
        assertEquals(269 - GateFrame.BELOW, place.top() + RoundLooks.RING.height());
    }

    @Test
    void theRingIsWholeOverItsPlateAndWhatHangsFromItIsOnTheScreen() {
        assertEquals(RoundPictures.PLATE_BOTTOM + 1, RoundLooks.RING.height());
        // Its own frame ends 41 rows below the top of the box; the plate begins behind it.
        assertTrue(RoundPictures.PLATE_TOP < RoundPictures.RING_SIZE - 2 && RoundPictures.PLATE_TOP > RoundPictures.RING_SIZE / 2 + 17);
    }

    @Test
    void theRingNeverLiesOnTheHotbarOrTheOffhandSlot() {
        for (int width = 320; width <= 1000; width++) {
            for (boolean offhand : new boolean[] {false, true}) {
                UiPlace.Corner place = CeHudLayout.place(new UiSize(width, 240), RoundLooks.RING, offhand);
                int right = place.left() + RoundLooks.RING.width();
                int bottom = place.top() + RoundLooks.RING.height();
                int hotbar = width / 2 - CeHudLayout.HOTBAR_HALF_WIDTH;
                assertTrue(place.left() >= 0, "on the screen at " + width);
                assertTrue(right <= hotbar, "beside the hotbar at " + width);
                boolean besideSlot = right <= hotbar - CeHudLayout.OFFHAND_SLOT_WIDTH;
                boolean aboveSlot = bottom <= 240 - 23;
                assertTrue(!offhand || besideSlot || aboveSlot, "clear of the offhand slot at " + width);
            }
        }
    }

    @Test
    void theArcsHaveTheCrosshairInTheirMiddle() {
        // Even sizes, or the picture would stand half a pixel beside the crosshair.
        assertEquals(0, RoundLooks.ARCS.width() % 2);
        assertEquals(0, RoundLooks.ARCS.height() % 2);
        UiPlace.Corner place = UiPlace.middle(0.5F).on(new UiSize(480, 270), RoundLooks.ARCS);
        assertEquals(240, place.left() + RoundLooks.ARCS.width() / 2);
        assertEquals(135, place.top() + RoundLooks.ARCS.height() / 2);
    }
}
