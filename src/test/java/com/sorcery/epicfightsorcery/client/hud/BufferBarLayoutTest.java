package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where the Buffer bar sits and how far it is filled (roadmap step 2.5). */
class BufferBarLayoutTest {

    /** A 1280 x 720 window at GUI scale 3 is 427 x 240 GUI pixels; the hotbar runs from x 122 to 304. */
    private static final int GUI_WIDTH = 427;
    private static final int GUI_HEIGHT = 240;
    private static final int HOTBAR_LEFT = GUI_WIDTH / 2 - 91;
    private static final int HOTBAR_RIGHT = GUI_WIDTH / 2 + 91;

    @Test
    void forARightHandedPlayerTheBarStandsJustLeftOfTheHotbar() {
        int x = BufferBarLayout.x(GUI_WIDTH, true, false);
        assertEquals(HOTBAR_LEFT - 2 - BufferBarLayout.WIDTH, x);
        assertTrue(x + BufferBarLayout.WIDTH < HOTBAR_LEFT, "the bar must not touch the hotbar");
    }

    @Test
    void withAnItemInTheOffhandTheBarMovesOutsideTheOffhandSlot() {
        int x = BufferBarLayout.x(GUI_WIDTH, true, true);
        // Vanilla's offhand slot is 29 wide and ends where the hotbar starts.
        int slotLeft = HOTBAR_LEFT - 29;
        assertTrue(x + BufferBarLayout.WIDTH <= slotLeft, "the bar covers the offhand slot");
    }

    @Test
    void forALeftHandedPlayerEverythingIsMirrored() {
        int x = BufferBarLayout.x(GUI_WIDTH, false, false);
        assertEquals(HOTBAR_RIGHT + 2, x);
        int withOffhand = BufferBarLayout.x(GUI_WIDTH, false, true);
        assertEquals(HOTBAR_RIGHT + 29 + 2, withOffhand);
    }

    @Test
    void theBarStaysOnScreenOnTheSmallestWindow() {
        // Minecraft's smallest window is 320 GUI pixels wide.
        assertTrue(BufferBarLayout.x(320, true, true) >= 0);
        assertTrue(BufferBarLayout.x(320, false, true) + BufferBarLayout.WIDTH <= 320);
    }

    @Test
    void theBarStandsOnTheSameLineAsTheHotbar() {
        int y = BufferBarLayout.y(GUI_HEIGHT);
        assertEquals(GUI_HEIGHT - 1, y + BufferBarLayout.HEIGHT, "its bottom edge");
        // The hotbar is 22 high and ends at the bottom of the screen.
        assertTrue(y >= GUI_HEIGHT - 22, "the bar must not be taller than the hotbar");
    }

    @Test
    void anEmptyBufferFillsNothing() {
        assertEquals(0, BufferBarLayout.filledPixels(0.0F));
        assertEquals(0, BufferBarLayout.filledPixels(-0.5F));
        assertEquals(0, BufferBarLayout.filledPixels(Float.NaN));
    }

    @Test
    void aFullBufferFillsTheWholeBar() {
        assertEquals(BufferBarLayout.INNER_HEIGHT, BufferBarLayout.filledPixels(1.0F));
        assertEquals(BufferBarLayout.INNER_HEIGHT, BufferBarLayout.filledPixels(1.5F));
    }

    @Test
    void aHalfFullBufferFillsHalfTheBar() {
        assertEquals(BufferBarLayout.INNER_HEIGHT / 2, BufferBarLayout.filledPixels(0.5F));
    }

    @Test
    void theSmallestChargeStillShowsOnePixel() {
        assertEquals(1, BufferBarLayout.filledPixels(0.001F));
    }

    @Test
    void anAlmostFullBufferDoesNotLookFull() {
        assertEquals(BufferBarLayout.INNER_HEIGHT - 1, BufferBarLayout.filledPixels(0.999F));
    }

    @Test
    void theFillNeverShrinksWhileTheBufferGrows() {
        int before = 0;
        for (int step = 0; step <= 1000; step++) {
            int now = BufferBarLayout.filledPixels(step / 1000.0F);
            assertTrue(now >= before, "the fill dropped at " + step / 1000.0F);
            before = now;
        }
    }
}
