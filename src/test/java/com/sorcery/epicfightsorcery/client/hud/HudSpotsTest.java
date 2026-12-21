package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.hud.HudSpots.Spot;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Where the movable HUD parts sit and how their places are kept in a file, without a game window. */
class HudSpotsTest {

    private static final float TINY = 0.0001F;

    @Test
    void aSpotIsAShareOfTheFreeRoom() {
        // A part 100 wide on a screen 500 wide can move over 400 pixels.
        Spot spot = HudSpots.fromPixels(100, 50, 500, 300, 100, 100);
        assertEquals(0.25F, spot.fx(), TINY);
        assertEquals(0.25F, spot.fy(), TINY);
        assertEquals(100, HudSpots.x(spot, 500, 100));
        assertEquals(50, HudSpots.y(spot, 300, 100));
    }

    @Test
    void aPartInACornerStaysInThatCornerWhenTheWindowChanges() {
        Spot bottomRight = HudSpots.fromPixels(400, 200, 500, 300, 100, 100);
        assertEquals(1.0F, bottomRight.fx(), TINY);
        assertEquals(1.0F, bottomRight.fy(), TINY);
        // A larger window, then a smaller one: still flush with the right and bottom edges.
        assertEquals(1820, HudSpots.x(bottomRight, 1920, 100));
        assertEquals(980, HudSpots.y(bottomRight, 1080, 100));
        assertEquals(220, HudSpots.x(bottomRight, 320, 100));
        assertEquals(140, HudSpots.y(bottomRight, 240, 100));
    }

    @Test
    void noPartCanBeDraggedOffTheScreen() {
        Spot outside = HudSpots.fromPixels(-50, 9000, 500, 300, 100, 100);
        assertEquals(0, HudSpots.x(outside, 500, 100));
        assertEquals(200, HudSpots.y(outside, 300, 100));
        // A part larger than the screen has no room: it sits at the top left.
        Spot tooLarge = HudSpots.fromPixels(30, 30, 100, 100, 400, 400);
        assertEquals(0, HudSpots.x(tooLarge, 100, 400));
        assertEquals(0, HudSpots.y(tooLarge, 100, 400));
        assertEquals(0.0F, new Spot(Float.NaN, -1.0F).fx(), TINY);
        assertEquals(1.0F, new Spot(7.0F, 7.0F).fy(), TINY);
    }

    @Test
    void aPointIsOnAPartInsideItsRectangle() {
        assertTrue(HudSpots.contains(10, 10, 50, 20, 10, 10));
        assertTrue(HudSpots.contains(10, 10, 50, 20, 59.9, 29.9));
        assertFalse(HudSpots.contains(10, 10, 50, 20, 60, 15));
        assertFalse(HudSpots.contains(10, 10, 50, 20, 9.9, 15));
    }

    @Test
    void theFileGivesBackWhatWasWritten() {
        Map<String, Spot> spots = new LinkedHashMap<>();
        spots.put(HudSpots.PANEL, new Spot(0.0125F, 0.25F));
        spots.put(HudSpots.BARS, new Spot(1.0F, 0.0F));
        Map<String, Spot> read = HudSpots.parse(HudSpots.write(spots));
        assertEquals(2, read.size());
        assertEquals(0.0125F, read.get(HudSpots.PANEL).fx(), TINY);
        assertEquals(0.25F, read.get(HudSpots.PANEL).fy(), TINY);
        assertEquals(1.0F, read.get(HudSpots.BARS).fx(), TINY);
    }

    @Test
    void aDamagedFileLosesOnlyTheLinesThatCannotBeRead() {
        String text = "# a comment\n\npanel = 0.5 0.5\nbars = half way\ncombat 0.1 0.1\n = 0.2 0.2\nextra = 0.1\nodd = NaN 0.3\ncombat = 2 -1\r\n";
        Map<String, Spot> read = HudSpots.parse(text);
        assertEquals(2, read.size());
        assertEquals(0.5F, read.get("panel").fx(), TINY);
        // Out of range is pulled into range, not thrown away.
        assertEquals(1.0F, read.get("combat").fx(), TINY);
        assertEquals(0.0F, read.get("combat").fy(), TINY);
        assertEquals(0, HudSpots.parse(null).size());
        assertEquals(0, HudSpots.parse("").size());
    }
}
