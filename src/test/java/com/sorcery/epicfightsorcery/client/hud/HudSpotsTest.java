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
    void aSpotIsTheGapToTheNearestEdgesAsAShareOfTheScreen() {
        // A part 100 wide, 100 from the left on a screen 500 wide: nearer the left edge, gap 100 of 500.
        Spot spot = HudSpots.fromPixels(100, 50, 500, 300, 100, 100);
        assertFalse(spot.fromRight());
        assertFalse(spot.fromBottom());
        assertEquals(0.2F, spot.fx(), TINY);
        assertEquals(50 / 300.0F, spot.fy(), TINY);
        assertEquals(100, HudSpots.x(spot, 500, 100));
        assertEquals(50, HudSpots.y(spot, 300, 100));
        // The same part on the right half is tied to the right edge.
        Spot right = HudSpots.fromPixels(350, 180, 500, 300, 100, 100);
        assertTrue(right.fromRight());
        assertTrue(right.fromBottom());
        assertEquals(0.1F, right.fx(), TINY);
        assertEquals(350, HudSpots.x(right, 500, 100));
        assertEquals(180, HudSpots.y(right, 300, 100));
    }

    @Test
    void aPartInACornerStaysInThatCornerWhenTheWindowChanges() {
        Spot bottomRight = HudSpots.fromPixels(400, 200, 500, 300, 100, 100);
        assertTrue(bottomRight.fromRight());
        assertTrue(bottomRight.fromBottom());
        assertEquals(0.0F, bottomRight.fx(), TINY);
        assertEquals(0.0F, bottomRight.fy(), TINY);
        // A larger window, then a smaller one: still flush with the right and bottom edges.
        assertEquals(1820, HudSpots.x(bottomRight, 1920, 100));
        assertEquals(980, HudSpots.y(bottomRight, 1080, 100));
        assertEquals(220, HudSpots.x(bottomRight, 320, 100));
        assertEquals(140, HudSpots.y(bottomRight, 240, 100));
    }

    @Test
    void aPartThatGrowsKeepsTheCornerNearestTheEdgeStill() {
        // The test panel gets wider and higher when a value gets longer or a group appears.
        Spot left = HudSpots.fromPixels(40, 30, 500, 300, 100, 60);
        assertEquals(40, HudSpots.x(left, 500, 100));
        assertEquals(40, HudSpots.x(left, 500, 180), "a part tied to the left edge must not move when it grows");
        assertEquals(30, HudSpots.y(left, 300, 120));

        Spot right = HudSpots.fromPixels(380, 220, 500, 300, 100, 60);
        // Its right side is 20 from the right edge and its bottom 20 from the bottom, before and after.
        assertEquals(500 - 20 - 100, HudSpots.x(right, 500, 100));
        assertEquals(500 - 20 - 180, HudSpots.x(right, 500, 180));
        assertEquals(300 - 20 - 120, HudSpots.y(right, 300, 120));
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
        assertEquals(0.0F, new Spot(Float.NaN, -1.0F, false, false).fx(), TINY);
        assertEquals(1.0F, new Spot(7.0F, 7.0F, false, false).fy(), TINY);
    }

    @Test
    void aPlaceIsPulledBackOntoTheScreenWhateverItWas() {
        // The place a part has when nobody moved it goes through the same rule.
        assertEquals(4, HudSpots.onScreen(4, 427, 261));
        assertEquals(240 - 229, HudSpots.onScreen(44, 240, 229), "a part that would end below the screen is moved up");
        assertEquals(0, HudSpots.onScreen(44, 240, 400), "a part higher than the screen starts at the top");
        assertEquals(0, HudSpots.onScreen(-5, 240, 100));
        // A part that grew after it was placed far right is pushed left, never off the screen.
        Spot farLeft = new Spot(0.9F, 0.9F, false, false);
        assertEquals(500 - 300, HudSpots.x(farLeft, 500, 300));
        assertEquals(300 - 200, HudSpots.y(farLeft, 300, 200));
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
        spots.put(HudSpots.PANEL, new Spot(0.0125F, 0.25F, false, true));
        spots.put(HudSpots.BARS, new Spot(1.0F, 0.0F, true, false));
        String text = HudSpots.write(spots);
        assertTrue(text.contains("panel = left 0.0125 bottom 0.2500"), text);
        Map<String, Spot> read = HudSpots.parse(text);
        assertEquals(2, read.size());
        assertEquals(spots.get(HudSpots.PANEL), read.get(HudSpots.PANEL));
        assertEquals(spots.get(HudSpots.BARS), read.get(HudSpots.BARS));
    }

    @Test
    void aDamagedFileLosesOnlyTheLinesThatCannotBeRead() {
        String text = "# a comment\n\npanel = left 0.5 top 0.5\nbars = half way\ncombat left 0.1 top 0.1\n = left 0.2 top 0.2\n"
            + "extra = left 0.1\nodd = left NaN top 0.3\nsideways = up 0.1 top 0.1\nold = 0.5 0.5\ncombat = right 2 bottom -1\r\n";
        Map<String, Spot> read = HudSpots.parse(text);
        assertEquals(2, read.size());
        assertEquals(0.5F, read.get("panel").fx(), TINY);
        // Out of range is pulled into range, not thrown away.
        assertEquals(1.0F, read.get("combat").fx(), TINY);
        assertEquals(0.0F, read.get("combat").fy(), TINY);
        assertTrue(read.get("combat").fromRight());
        assertEquals(0, HudSpots.parse(null).size());
        assertEquals(0, HudSpots.parse("").size());
    }
}
