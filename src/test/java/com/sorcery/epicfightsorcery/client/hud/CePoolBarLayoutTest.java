package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where the cursed energy bar and its number sit and how far the bar is filled. */
class CePoolBarLayoutTest {

    /** A 1280 x 720 window at GUI scale 3 is 427 x 240 GUI pixels; the hotbar runs from x 122 to 304. */
    private static final int GUI_WIDTH = 427;
    private static final int HOTBAR_LEFT = GUI_WIDTH / 2 - 91;
    private static final int HOTBAR_RIGHT = GUI_WIDTH / 2 + 91;

    /** "100" in Minecraft's font is 18 pixels wide. */
    private static final int WIDEST_TEXT = 18;

    @Test
    void theCursedEnergyBarStandsOnePixelOutsideTheBufferBar() {
        int bufferLeft = BufferBarLayout.x(GUI_WIDTH, true, false);
        int ceLeft = CePoolBarLayout.x(bufferLeft, true);
        assertEquals(bufferLeft - 1 - BufferBarLayout.WIDTH, ceLeft);

        int bufferRight = BufferBarLayout.x(GUI_WIDTH, false, false);
        int ceRight = CePoolBarLayout.x(bufferRight, false);
        assertEquals(bufferRight + BufferBarLayout.WIDTH + 1, ceRight);
    }

    @Test
    void theBarShowsThePoolAsAShareOfTheCapacity() {
        assertEquals(0, CePoolBarLayout.filledPixels(0.0F, 100.0F));
        assertEquals(BufferBarLayout.INNER_HEIGHT / 2, CePoolBarLayout.filledPixels(50.0F, 100.0F));
        assertEquals(BufferBarLayout.INNER_HEIGHT, CePoolBarLayout.filledPixels(100.0F, 100.0F));
        // A little is never drawn as nothing, and almost full is never drawn as full.
        assertEquals(1, CePoolBarLayout.filledPixels(0.5F, 100.0F));
        assertEquals(BufferBarLayout.INNER_HEIGHT - 1, CePoolBarLayout.filledPixels(99.9F, 100.0F));
    }

    @Test
    void brokenNumbersDrawAnEmptyBar() {
        assertEquals(0, CePoolBarLayout.filledPixels(50.0F, 0.0F));
        assertEquals(0, CePoolBarLayout.filledPixels(Float.NaN, 100.0F));
        assertEquals(0, CePoolBarLayout.filledPixels(50.0F, Float.NaN));
        assertEquals(BufferBarLayout.INNER_HEIGHT, CePoolBarLayout.filledPixels(500.0F, 100.0F));
    }

    @Test
    void theReserveMarkSitsAtTheReserveLevel() {
        // 20 of 100 on 18 pixels is 3.6, so the fourth pixel row.
        assertEquals(4, CePoolBarLayout.reserveMarkRow(20.0F, 100.0F));
        assertEquals(9, CePoolBarLayout.reserveMarkRow(50.0F, 100.0F));
    }

    @Test
    void thereIsNoReserveMarkWhenItWouldSayNothing() {
        assertEquals(-1, CePoolBarLayout.reserveMarkRow(0.0F, 100.0F));
        assertEquals(-1, CePoolBarLayout.reserveMarkRow(100.0F, 100.0F));
        assertEquals(-1, CePoolBarLayout.reserveMarkRow(20.0F, 0.0F));
        assertEquals(-1, CePoolBarLayout.reserveMarkRow(Float.NaN, 100.0F));
    }

    @Test
    void theNumberIsWholeCursedEnergyRoundedDown() {
        assertEquals("0", CePoolBarLayout.text(0.0F));
        assertEquals("19", CePoolBarLayout.text(19.99F));
        assertEquals("20", CePoolBarLayout.text(20.0F));
        assertEquals("100", CePoolBarLayout.text(100.0F));
        assertEquals("0", CePoolBarLayout.text(-3.0F));
        assertEquals("0", CePoolBarLayout.text(Float.NaN));
    }

    @Test
    void theNumberNeverReachesOverTheHotbarWhereTheExperienceBarRuns() {
        int bufferLeft = BufferBarLayout.x(GUI_WIDTH, true, false);
        int textLeft = CePoolBarLayout.textX(bufferLeft, WIDEST_TEXT, true);
        assertTrue(textLeft + WIDEST_TEXT < HOTBAR_LEFT, "the number reaches over the hotbar on the left side");

        int bufferRight = BufferBarLayout.x(GUI_WIDTH, false, false);
        int textRight = CePoolBarLayout.textX(bufferRight, WIDEST_TEXT, false);
        assertTrue(textRight > HOTBAR_RIGHT, "the number reaches over the hotbar on the right side");
    }

    @Test
    void theNumberStandsJustAboveTheBars() {
        int barTop = BufferBarLayout.y(240);
        int textTop = CePoolBarLayout.textY(barTop);
        assertEquals(barTop - 9, textTop);
        assertTrue(textTop + 8 < barTop, "the number touches the bars");
    }
}
