package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where the cursed energy bar and the Focus bar sit and how far they are filled. */
class CeHudLayoutTest {

    /** A 1280 x 720 window at GUI scale 3 is 427 x 240 GUI pixels; the hotbar runs from x 122 to 304. */
    private static final int GUI_WIDTH = 427;
    private static final int GUI_HEIGHT = 240;
    private static final int HOTBAR_LEFT = GUI_WIDTH / 2 - 91;

    /** The inner width of a bar at full size. */
    private static final int INNER = CeHudLayout.MAX_WIDTH - 2;

    // ---------------------------------------------------------------
    // Place
    // ---------------------------------------------------------------

    @Test
    void theBarsStandJustLeftOfTheHotbarAtFullWidth() {
        int width = CeHudLayout.width(GUI_WIDTH, false);
        int x = CeHudLayout.x(GUI_WIDTH, false);
        assertEquals(CeHudLayout.MAX_WIDTH, width);
        assertEquals(HOTBAR_LEFT - 3, x + width);
        assertTrue(x + width < HOTBAR_LEFT, "the bars must not touch the hotbar");
        assertTrue(x >= 1, "the bars leave the screen");
    }

    @Test
    void withAnItemInTheOffhandTheBarsMoveOutsideTheOffhandSlot() {
        int width = CeHudLayout.width(GUI_WIDTH, true);
        int x = CeHudLayout.x(GUI_WIDTH, true);
        // Vanilla's offhand slot is 29 wide and ends where the hotbar starts.
        int slotLeft = HOTBAR_LEFT - 29;
        assertTrue(x + width < slotLeft, "the bars cover the offhand slot");
        assertEquals(CeHudLayout.MAX_WIDTH, width);
    }

    @Test
    void onANarrowScreenTheBarsShrinkAndStayOnTheScreen() {
        // 1280 wide at GUI scale 4 is 320 GUI pixels: 69 pixels are free left of the hotbar.
        int width = CeHudLayout.width(320, false);
        int x = CeHudLayout.x(320, false);
        assertEquals(65, width);
        assertEquals(1, x);

        // With the offhand slot shown only 36 are left.
        assertEquals(36, CeHudLayout.width(320, true));
        assertEquals(1, CeHudLayout.x(320, true));
    }

    @Test
    void whereNothingUsefulFitsNothingIsDrawn() {
        // 240 GUI pixels wide: 29 free pixels left of the hotbar, none with the offhand slot.
        assertEquals(25, CeHudLayout.width(240, false));
        assertEquals(0, CeHudLayout.width(240, true));
    }

    @Test
    void theTwoBarsTogetherAreAsTallAsTheHotbarAndDoNotOverlap() {
        int ceTop = CeHudLayout.cursedEnergyY(GUI_HEIGHT);
        int focusTop = CeHudLayout.focusY(GUI_HEIGHT);
        assertEquals(ceTop + CeHudLayout.BAR_HEIGHT, focusTop);
        assertEquals(GUI_HEIGHT - 1, focusTop + CeHudLayout.BAR_HEIGHT);
        assertEquals(22, focusTop + CeHudLayout.BAR_HEIGHT - ceTop);
    }

    // ---------------------------------------------------------------
    // Fill
    // ---------------------------------------------------------------

    @Test
    void aBarFillsFromNothingToAll() {
        assertEquals(0, CeHudLayout.filledPixels(0.0F, INNER));
        assertEquals(INNER / 2, CeHudLayout.filledPixels(0.5F, INNER));
        assertEquals(INNER, CeHudLayout.filledPixels(1.0F, INNER));
    }

    @Test
    void aLittleIsNeverDrawnAsEmptyAndAlmostFullNeverAsFull() {
        assertEquals(1, CeHudLayout.filledPixels(0.001F, INNER));
        assertEquals(INNER - 1, CeHudLayout.filledPixels(0.999F, INNER));
    }

    @Test
    void brokenNumbersDrawAnEmptyBar() {
        assertEquals(0, CeHudLayout.filledPixels(Float.NaN, INNER));
        assertEquals(0, CeHudLayout.filledPixels(-1.0F, INNER));
        assertEquals(INNER, CeHudLayout.filledPixels(7.0F, INNER));
        assertEquals(0, CeHudLayout.filledPixels(0.5F, 0));
        assertEquals(0.0F, CeHudLayout.fraction(50.0F, 0.0F), 0.0F);
        assertEquals(0.0F, CeHudLayout.fraction(Float.NaN, 100.0F), 0.0F);
        assertEquals(0.0F, CeHudLayout.fraction(50.0F, Float.NaN), 0.0F);
        assertEquals(1.0F, CeHudLayout.fraction(500.0F, 100.0F), 0.0F);
    }

    @Test
    void theCursedEnergyBarShowsThePoolAsAShareOfTheCapacity() {
        assertEquals(0.2F, CeHudLayout.fraction(20.0F, 100.0F), 0.0001F);
        assertEquals(14, CeHudLayout.filledPixels(CeHudLayout.fraction(20.0F, 100.0F), INNER));
    }

    @Test
    void theReserveMarkSitsAtTheReserveLevel() {
        // 20 of 100 on 70 pixels.
        assertEquals(14, CeHudLayout.reserveMarkColumn(20.0F, 100.0F, INNER));
        assertEquals(35, CeHudLayout.reserveMarkColumn(50.0F, 100.0F, INNER));
    }

    @Test
    void thereIsNoReserveMarkWhenItWouldSayNothing() {
        assertEquals(-1, CeHudLayout.reserveMarkColumn(0.0F, 100.0F, INNER));
        assertEquals(-1, CeHudLayout.reserveMarkColumn(100.0F, 100.0F, INNER));
        assertEquals(-1, CeHudLayout.reserveMarkColumn(20.0F, 0.0F, INNER));
        assertEquals(-1, CeHudLayout.reserveMarkColumn(Float.NaN, 100.0F, INNER));
    }

    // ---------------------------------------------------------------
    // The Focus bar in parts (build plan decision 4.10)
    // ---------------------------------------------------------------

    @Test
    void theFocusBarIsSplitIntoAsManyPartsAsAFullFocusHoldsImpacts() {
        // On 70 pixels. Lag: one impact, one part, no mark.
        assertArrayEquals(new int[0], CeHudLayout.focusPartMarks(1, INNER));
        // Echo: two halves. Rhythm: three thirds. Mastery: four quarters.
        assertArrayEquals(new int[] {35}, CeHudLayout.focusPartMarks(2, INNER));
        assertArrayEquals(new int[] {23, 47}, CeHudLayout.focusPartMarks(3, INNER));
        assertArrayEquals(new int[] {18, 35, 53}, CeHudLayout.focusPartMarks(4, INNER));
    }

    @Test
    void theMarksOfTheFocusBarStayInsideTheBarAndInOrder() {
        for (int parts = 2; parts <= CeHudLayout.MAX_FOCUS_PARTS; parts++) {
            for (int inner = 22; inner <= 70; inner++) {
                int[] marks = CeHudLayout.focusPartMarks(parts, inner);
                int before = 0;
                for (int mark : marks) {
                    assertTrue(mark > before && mark < inner - 1, parts + " parts on " + inner + " pixels: mark at " + mark);
                    before = mark;
                }
            }
        }
    }

    @Test
    void aFocusBarTooNarrowForItsPartsHasNoMarks() {
        // Ten parts need 39 pixels: nine marks and ten parts of three pixels.
        assertEquals(9, CeHudLayout.focusPartMarks(10, 39).length);
        assertEquals(0, CeHudLayout.focusPartMarks(10, 38).length);
        // A number of parts that makes no sense draws nothing.
        assertEquals(0, CeHudLayout.focusPartMarks(0, INNER).length);
        assertEquals(0, CeHudLayout.focusPartMarks(-2, INNER).length);
        assertEquals(0, CeHudLayout.focusPartMarks(11, INNER).length);
    }

    // ---------------------------------------------------------------
    // Labels
    // ---------------------------------------------------------------

    @Test
    void cursedEnergyIsShownAsAWholeNumberRoundedDown() {
        assertEquals(0, CeHudLayout.wholeNumber(0.0F));
        assertEquals(19, CeHudLayout.wholeNumber(19.99F));
        assertEquals(20, CeHudLayout.wholeNumber(20.0F));
        assertEquals(0, CeHudLayout.wholeNumber(-3.0F));
        assertEquals(0, CeHudLayout.wholeNumber(Float.NaN));
    }

    @Test
    void theFocusIsShownAsAPercentageThatNeverLiesAboutEmptyOrFull() {
        assertEquals(0, CeHudLayout.percent(0.0F));
        assertEquals(1, CeHudLayout.percent(0.001F));
        assertEquals(50, CeHudLayout.percent(0.5F));
        assertEquals(99, CeHudLayout.percent(0.999F));
        assertEquals(100, CeHudLayout.percent(1.0F));
        assertEquals(0, CeHudLayout.percent(Float.NaN));
    }

    @Test
    void aLabelIsCenteredAndLeftOutWhenTheBarIsTooNarrowForIt() {
        // "Focus 100%" is about 60 pixels wide in Minecraft's font.
        assertTrue(CeHudLayout.textFits(60, CeHudLayout.MAX_WIDTH));
        assertFalse(CeHudLayout.textFits(60, 36));
        assertEquals(100 + 6, CeHudLayout.textX(100, 72, 60));
        assertEquals(202, CeHudLayout.textY(200));
    }
}
