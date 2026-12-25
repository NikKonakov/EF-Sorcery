package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import org.junit.jupiter.api.Test;

/** Where the empty slot stands beside the hotbar, and that it lies on nothing that is drawn there. */
class EmptySlotPlaceTest {

    private static final UiSize CELL = new UiSize(EmptySlotPlace.WIDTH, EmptySlotPlace.HEIGHT);
    /** A full HD screen at the automatic GUI scale, a 1280 x 720 window at scale 3, and one at scale 4. */
    private static final UiSize[] SCREENS = {new UiSize(480, 270), new UiSize(427, 240), new UiSize(320, 180)};

    /** Epic Fight's stamina bar with its own settings, where it is seen in battle mode. */
    private static HudBox stamina(UiSize screen) {
        return new HudBox(screen.width() - 120, screen.height() - 6, 118, 4);
    }

    /** Vanilla's hotbar with its frame around the last slot, which reaches one pixel further. */
    private static HudBox hotbar(UiSize screen) {
        return new HudBox(screen.width() / 2 - 92, screen.height() - 23, 184, 23);
    }

    private static HudBox cell(UiSize screen, boolean offhand, boolean indicator) {
        UiPlace.Corner corner = EmptySlotPlace.on(screen, CELL, offhand, indicator, stamina(screen));
        return new HudBox(corner.left(), corner.top(), CELL.width(), CELL.height());
    }

    @Test
    void itLiesOnNothingAndIsOnTheScreen() {
        for (UiSize screen : SCREENS) {
            int right = screen.width() / 2 + 91;
            // Minecraft's off hand slot for a left-handed player, and the attack indicator set to "Hotbar" for a right-handed one.
            HudBox offhandSlot = new HudBox(right, screen.height() - 23, 29, 24);
            HudBox indicator = new HudBox(right + 6, screen.height() - 20, 18, 18);
            assertFree(screen, cell(screen, false, false));
            assertFree(screen, cell(screen, true, false), offhandSlot);
            assertFree(screen, cell(screen, false, true), indicator);
        }
    }

    private static void assertFree(UiSize screen, HudBox cell, HudBox... besides) {
        assertFalse(cell.overlaps(hotbar(screen)), screen + ": it lies on the hotbar");
        assertFalse(cell.overlaps(stamina(screen)), screen + ": it lies on the stamina bar");
        for (HudBox other : besides) {
            assertFalse(cell.overlaps(other), screen + ": it lies on " + other);
        }
        assertTrue(cell.x() + cell.width() <= screen.width() && cell.y() + cell.height() <= screen.height(), screen + ": it leaves the screen");
    }

    @Test
    void onAnOrdinaryScreenItStandsInLineWithTheHotbar() {
        HudBox cell = cell(SCREENS[0], false, false);
        assertEquals(hotbar(SCREENS[0]).x() + hotbar(SCREENS[0]).width(), cell.x(), "it touches the frame of the ninth slot");
        assertEquals(SCREENS[0].height(), cell.y() + cell.height());
    }

    @Test
    void aChosenSlotLooksDifferentAndBothShowAHand() {
        PixelGrid atRest = EmptySlotPicture.of(false);
        PixelGrid chosen = EmptySlotPicture.of(true);
        assertEquals(EmptySlotPlace.WIDTH, atRest.width());
        assertEquals(EmptySlotPlace.HEIGHT, atRest.height());
        assertEquals(0, atRest.at(0, 0), "the frame is there only while it is chosen");
        assertNotEquals(0, chosen.at(0, 0));
        assertNotEquals(atRest.at(11, 13), chosen.at(11, 13), "the hand is not lit");
        assertNotEquals(atRest.at(4, 4), atRest.at(11, 13), "no hand is drawn");
    }
}
