package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.HudSpots.Spot;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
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

    // =====================================================================
    // Sizes (the author's request of 2026-12-22)
    // =====================================================================

    @Test
    void aSizeStaysBetweenThirtyPercentAndOneAndAHalf() {
        assertEquals(0.3F, HudSpots.clampSize(0.1F), TINY);
        assertEquals(0.3F, HudSpots.clampSize(-3.0F), TINY);
        assertEquals(1.5F, HudSpots.clampSize(9.0F), TINY);
        assertEquals(0.7F, HudSpots.clampSize(0.7F), TINY);
        // Something that is no number is the designed size.
        assertEquals(1.0F, HudSpots.clampSize(Float.NaN), TINY);
        assertEquals(70, HudSpots.sizePercent(0.7F));
        assertEquals(67, HudSpots.sizePercent(2 / 3.0F));
    }

    @Test
    void oneTurnOfTheWheelIsTheNextTenPercent() {
        assertEquals(0.8F, HudSpots.stepSize(0.7F, true), TINY);
        assertEquals(0.6F, HudSpots.stepSize(0.7F, false), TINY);
        // A size between two steps goes to the nearest step on that side, so every turn shows.
        assertEquals(0.8F, HudSpots.stepSize(0.75F, true), TINY);
        assertEquals(0.7F, HudSpots.stepSize(0.75F, false), TINY);
        assertEquals(0.7F, HudSpots.stepSize(2 / 3.0F, true), TINY);
        assertEquals(0.6F, HudSpots.stepSize(2 / 3.0F, false), TINY);
        // A third, where the panel starts on a large screen, goes to 40% or to 30%.
        assertEquals(0.4F, HudSpots.stepSize(1 / 3.0F, true), TINY);
        assertEquals(0.3F, HudSpots.stepSize(1 / 3.0F, false), TINY);
        // The limits hold.
        assertEquals(0.3F, HudSpots.stepSize(0.3F, false), TINY);
        assertEquals(1.5F, HudSpots.stepSize(1.5F, true), TINY);
        // From one limit to the other in twelve turns, each a different size.
        float size = 0.3F;
        for (int turn = 1; turn <= 12; turn++) {
            float next = HudSpots.stepSize(size, true);
            assertTrue(next > size, "turn " + turn);
            size = next;
        }
        assertEquals(1.5F, size, TINY);
    }

    @Test
    void aPartTooLargeForTheScreenIsDrawnAtTheLargestSizeThatFits() {
        assertArrayEquals(new float[] {0.7F, 0.6F, 0.5F, 0.4F, 0.3F}, HudSpots.sizesDownFrom(0.7F), TINY);
        assertArrayEquals(new float[] {0.75F, 0.7F, 0.6F, 0.5F, 0.4F, 0.3F}, HudSpots.sizesDownFrom(0.75F), TINY);
        assertArrayEquals(new float[] {0.3F}, HudSpots.sizesDownFrom(0.3F), TINY);
        assertEquals(13, HudSpots.sizesDownFrom(1.5F).length);

        // A part 100 x 40 on a screen 200 wide: every size fits.
        assertEquals(1.5F, HudSpots.fitSize(1.5F, 100, 40, 200, 100), TINY);
        // On a screen 120 wide, 150% would be 150 wide: 120% is the largest that fits.
        assertEquals(1.2F, HudSpots.fitSize(1.5F, 100, 40, 120, 100), TINY);
        // The height counts too: 40 high at 150% is 60.
        assertEquals(1.0F, HudSpots.fitSize(1.5F, 100, 40, 500, 43), TINY);
        // When not even the smallest fits, the smallest it is: it covers the least.
        assertEquals(0.3F, HudSpots.fitSize(1.0F, 100, 40, 20, 100), TINY);
        // A size that fits is never changed.
        assertEquals(0.7F, HudSpots.fitSize(0.7F, 100, 40, 427, 240), TINY);
        assertEquals(70, HudSpots.scaled(100, 0.7F));
        assertEquals(8, HudSpots.scaled(11, 0.7F));
    }

    @Test
    void afterASizeChangeAPartIsStillWhollyOnTheScreen() {
        int screenWidth = 427;
        int screenHeight = 240;
        // A part 200 x 100 dragged into each corner and to the middle, then given every size.
        int[][] corners = {{0, 0}, {227, 0}, {0, 140}, {227, 140}, {110, 70}};
        for (int[] corner : corners) {
            Spot spot = HudSpots.fromPixels(corner[0], corner[1], screenWidth, screenHeight, 200, 100);
            for (float wanted = 0.3F; wanted < 1.55F; wanted += 0.1F) {
                float size = HudSpots.fitSize(wanted, 200, 100, screenWidth, screenHeight);
                int width = HudSpots.scaled(200, size);
                int height = HudSpots.scaled(100, size);
                int x = HudSpots.x(spot, screenWidth, width);
                int y = HudSpots.y(spot, screenHeight, height);
                assertTrue(x >= 0 && x + width <= screenWidth, "left " + x + ", width " + width + " at " + wanted);
                assertTrue(y >= 0 && y + height <= screenHeight, "top " + y + ", height " + height + " at " + wanted);
            }
        }
        // A part in the bottom right corner keeps that corner when it shrinks.
        Spot corner = HudSpots.fromPixels(227, 140, screenWidth, screenHeight, 200, 100);
        assertEquals(screenWidth, HudSpots.x(corner, screenWidth, 100) + 100);
        assertEquals(screenHeight, HudSpots.y(corner, screenHeight, 50) + 50);
    }

    @Test
    void theFileKeepsSizesNextToPlaces() {
        Map<String, Spot> spots = new LinkedHashMap<>();
        spots.put(HudSpots.PANEL, new Spot(0.0125F, 0.25F, true, false));
        Map<String, Float> sizes = new LinkedHashMap<>();
        sizes.put(HudSpots.PANEL, 0.7F);
        sizes.put(HudSpots.BARS, 1.2F);
        String text = HudSpots.write(spots, sizes);
        assertTrue(text.contains("panel.size = 0.70"), text);
        assertTrue(text.contains("bars.size = 1.20"), text);

        Map<String, Float> readSizes = HudSpots.parseSizes(text);
        assertEquals(2, readSizes.size());
        assertEquals(0.7F, readSizes.get(HudSpots.PANEL), TINY);
        assertEquals(1.2F, readSizes.get(HudSpots.BARS), TINY);
        // The places are read as before; a size line is not taken for a place.
        Map<String, Spot> readSpots = HudSpots.parse(text);
        assertEquals(1, readSpots.size());
        assertEquals(0.0125F, readSpots.get(HudSpots.PANEL).fx(), TINY);
        assertTrue(readSpots.get(HudSpots.PANEL).fromRight());
    }

    @Test
    void aFileFromBeforeSizesExistedStillLoads() {
        // What the mod wrote before Dec 22: places only.
        String old = "# EF Sorcery: where the movable HUD parts sit. Written by the game; delete the file to reset.\n"
            + "panel = right 0.0125 top 0.2500\ncombat = left 0.0100 top 0.0200\n";
        assertEquals(2, HudSpots.parse(old).size());
        // No size lines: every part has the size it starts with.
        assertTrue(HudSpots.parseSizes(old).isEmpty());
        assertTrue(HudSpots.parseSizes(null).isEmpty());
        // Writing places without sizes gives a file with no size line.
        assertFalse(HudSpots.write(HudSpots.parse(old)).contains(".size"));
    }

    @Test
    void aDamagedSizeLineIsSkippedAndAWildSizeIsPulledInside() {
        Map<String, Float> sizes = HudSpots.parseSizes(
            "panel.size = big\nbars.size = 7\ncombat_icon.size = 0.01\n.size = 0.8\nother.size = NaN\nlabel.size 0.9\n");
        assertFalse(sizes.containsKey(HudSpots.PANEL));
        assertEquals(1.5F, sizes.get(HudSpots.BARS), TINY);
        assertEquals(0.3F, sizes.get(HudSpots.COMBAT_ICON), TINY);
        assertEquals(2, sizes.size());
    }

    // =====================================================================
    // Hidden parts and the short view (the author's requests of 2026-12-22)
    // =====================================================================

    @Test
    void theFileKeepsWhatIsHiddenAndWhatIsShort() {
        Map<String, Spot> spots = new LinkedHashMap<>();
        spots.put(HudSpots.BARS, new Spot(0.1F, 0.1F, false, true));
        Map<String, Float> sizes = new LinkedHashMap<>();
        sizes.put(HudSpots.PANEL, 0.4F);
        String text = HudSpots.write(spots, sizes, Set.of(HudSpots.COMBAT_ICON), Set.of("combat_frame"), Set.of(HudSpots.PANEL), Set.of(HudSpots.LOG),
            Map.of(HudSpots.BARS, "plain"));
        assertTrue(text.contains("combat_icon.hidden = true"), text);
        assertTrue(text.contains("log.minimized = true"), text);
        assertTrue(text.contains("panel.short = true"), text);

        assertEquals(Set.of(HudSpots.COMBAT_ICON), HudSpots.parseHidden(text));
        assertEquals(Set.of("combat_frame"), HudSpots.parseShown(text));
        assertEquals(Set.of(HudSpots.PANEL), HudSpots.parseShort(text));
        assertEquals(Set.of(HudSpots.LOG), HudSpots.parseMinimized(text));
        // Places and sizes read back as before; none of the new lines is taken for one of them.
        assertEquals(Set.of(HudSpots.BARS), HudSpots.parse(text).keySet());
        assertEquals(Set.of(HudSpots.PANEL), HudSpots.parseSizes(text).keySet());
    }

    @Test
    void aPartIsShownAndFullUnlessTheFileSaysOtherwise() {
        // A file from before hiding existed, an empty one and none at all: nothing is hidden.
        String old = "panel = right 0.0125 top 0.2500\npanel.size = 0.70\n";
        assertTrue(HudSpots.parseHidden(old).isEmpty());
        assertTrue(HudSpots.parseShort(old).isEmpty());
        assertTrue(HudSpots.parseMinimized(old).isEmpty());
        assertTrue(HudSpots.parseHidden("").isEmpty());
        assertTrue(HudSpots.parseHidden(null).isEmpty());
        // Only the word "true" hides a part; a damaged line hides nothing.
        Set<String> hidden = HudSpots.parseHidden("panel.hidden = false\nbars.hidden = yes\ncombat.hidden\n.hidden = true\nlabel.hidden = true\n");
        assertEquals(Set.of("label"), hidden);
    }

    // =====================================================================
    // Looks (the author's request of 2026-12-23)
    // =====================================================================

    @Test
    void theFileKeepsTheChosenLook() {
        Map<String, String> looks = new LinkedHashMap<>();
        looks.put(HudSpots.BARS, "plain");
        looks.put("zone_timer", "ring_2");
        String text = HudSpots.write(Map.of(), Map.of(), Set.of(), Set.of(), Set.of(), Set.of(), looks);
        assertTrue(text.contains("bars.look = plain"), text);
        assertEquals(looks, HudSpots.parseLooks(text));
        // A look is neither a place nor a size nor a switch.
        assertTrue(HudSpots.parse(text).isEmpty());
        assertTrue(HudSpots.parseSizes(text).isEmpty());
        assertTrue(HudSpots.parseHidden(text).isEmpty());
    }

    @Test
    void thePlaceOfALookIsALineOfItsOwn() {
        Map<String, HudSpots.Spot> places = new LinkedHashMap<>();
        places.put(HudSpots.BARS, new HudSpots.Spot(0.25F, 0.5F, false, true));
        places.put(HudSpots.placeId(HudSpots.BARS, "plain"), new HudSpots.Spot(0.5F, 0.0F, true, false));
        String text = HudSpots.write(places);
        assertTrue(text.contains("bars@plain = right"), text);
        assertEquals(places, HudSpots.parse(text));
        assertTrue(HudSpots.isPlaceOf("bars@plain", "bars"));
        assertTrue(HudSpots.isPlaceOf("bars", "bars"));
        assertFalse(HudSpots.isPlaceOf("bars_2@plain", "bars"));
    }

    @Test
    void aLineOfALookThatCannotBeReadIsSkipped() {
        assertTrue(HudSpots.parseLooks(null).isEmpty());
        assertTrue(HudSpots.parseLooks("").isEmpty());
        // From before looks existed.
        assertTrue(HudSpots.parseLooks("panel = left 0.5 top 0.5\nbars.size = 0.70\nbars.hidden = true\n").isEmpty());
        assertEquals(Map.of("panel", "small"), HudSpots.parseLooks(
            "bars.look =\nbars.look = Two Words\n.look = plain\nbars.look\n# bars.look = plain\npanel.look = small\r\n"));
    }
}
