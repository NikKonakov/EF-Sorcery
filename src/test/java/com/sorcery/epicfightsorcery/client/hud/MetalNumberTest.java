package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The damage in the metal: readable on every metal, and each of its three states looks different. */
class MetalNumberTest {

    private static final int WIDTH = 40;
    private static final int HEIGHT = 16;
    private static final int MIDDLE = WIDTH / 2;
    private static final int TOP = 4;

    private static PixelGrid picture(float damage, int ready, FocusPress.Now press, int step, boolean calm) {
        FocusBlows blows = new FocusBlows(2, 0.5F, ready, ready > 0 ? new FocusBlows.Share(0.0F, 0.5F) : null, damage);
        EnergyStatus status = new EnergyStatus(57.0F, 100.0F, 30.0F, 0.8F, blows, new EnergyMotion.Now(false, false, 0.8F, 1.0F), press,
            1234L, calm, true, Growth.settled(step, 0), EnergyFlow.Now.still(0.57F), 0.0F);
        PixelGrid grid = new PixelGrid(WIDTH, HEIGHT);
        for (int row = 0; row < HEIGHT; row++) {
            grid.fill(0, row, WIDTH, row + 1, MetalNumber.metal(status, row, HEIGHT, true));
        }
        MetalNumber.draw((x0, y0, x1, y1, color) -> {
            int half = MetalNumber.width(blows.damageText()) / 2 + MetalNumber.FIELD + 1;
            assertTrue(x0 >= MIDDLE - half && x1 <= MIDDLE + half && y0 >= TOP - MetalNumber.FIELD && y1 <= TOP + MetalNumber.HEIGHT + MetalNumber.FIELD, "in its field");
            grid.fill(x0, y0, x1, y1, color);
        }, MIDDLE, TOP, status);
        return grid;
    }

    private static final FocusPress.Now ARMED = new FocusPress.Now(1.0F, -1.0F, 0.0F);

    /** How light a color is, 0 to 255. */
    private static double light(int color) {
        return 0.3 * (color >> 16 & 255) + 0.59 * (color >> 8 & 255) + 0.11 * (color & 255);
    }

    @Test
    void everyDigitStandsOutFromItsGroundInEveryStateOnEveryMetal() {
        // The upper bar of the 7, two columns left of the number's middle, and the free place under it.
        for (int step = 0; step < Growth.STEPS; step++) {
            for (int state = 0; state < 3; state++) {
                PixelGrid grid = picture(7.0F, state == 0 ? 0 : 1, state == 2 ? ARMED : FocusPress.Now.NOTHING, step, false);
                double number = light(grid.at(MIDDLE - 1, TOP));
                double ground = light(grid.at(MIDDLE - 3, TOP + 6));
                assertTrue(Math.abs(number - ground) > 60.0, "step " + step + ", state " + state + ": " + number + " on " + ground);
            }
        }
    }

    @Test
    void theThreeStatesDiffer() {
        for (int step = 0; step < Growth.STEPS; step++) {
            int tooLittle = picture(7.0F, 0, FocusPress.Now.NOTHING, step, false).at(MIDDLE, TOP);
            int enough = picture(7.0F, 1, FocusPress.Now.NOTHING, step, false).at(MIDDLE, TOP);
            assertNotEquals(tooLittle, enough);
            assertEquals(GateArt.WHITE, picture(7.0F, 1, ARMED, step, false).at(MIDDLE, TOP));
        }
    }

    @Test
    void inGoldTheWholePlateIsSunkSoThatNoBoxStandsRoundTheNumber() {
        for (FocusPress.Now press : new FocusPress.Now[] {FocusPress.Now.NOTHING, ARMED}) {
            PixelGrid grid = picture(3.0F, 1, press, GateFrame.GOLD_STEP, false);
            for (int y = 2; y < HEIGHT - 2; y++) {
                assertEquals(grid.at(0, 2), grid.at(0, y), "one ground");
                assertEquals(grid.at(0, 2), grid.at(MIDDLE - 6, y), "no edge beside the number at " + y);
            }
        }
    }

    @Test
    void itFillsWithLightFromTheLeftAndAtOnceWithoutFlashes() {
        FocusPress.Now justNow = new FocusPress.Now(0.0F, -1.0F, 0.0F);
        // The last column of the 8 on the right.
        assertNotEquals(GateArt.WHITE, picture(8.8F, 1, justNow, 1, false).at(MIDDLE + 6, TOP + 1));
        assertEquals(GateArt.WHITE, picture(8.8F, 1, justNow, 1, true).at(MIDDLE + 6, TOP + 1));
    }

    @Test
    void theLineUnderItBurnsDownUntilTheSecondImpactLands() {
        int before = WIDTH;
        for (float left : new float[] {1.0F, 0.6F, 0.3F, 0.01F, 0.0F}) {
            PixelGrid grid = picture(4.5F, 0, new FocusPress.Now(-1.0F, -1.0F, left), 1, false);
            int length = 0;
            for (int x = 0; x < WIDTH; x++) {
                length += grid.at(x, TOP + MetalNumber.HEIGHT + MetalNumber.FIELD - 1) == GateArt.ICE ? 1 : 0;
            }
            assertTrue(length < before, "at " + left);
            assertEquals(left > 0.0F, length > 0);
            before = length;
        }
    }

    @Test
    void aPlateMadeForItsNumberHoldsItsField() {
        for (String number : new String[] {"3", "4.5", "12", "12.5"}) {
            assertTrue(MetalNumber.plateHalf(number) >= MetalNumber.width(number) / 2 + MetalNumber.FIELD + 1, number);
        }
    }

    @Test
    void everyDigitHasEightRowsAndTheWidthCounts() {
        for (int digit = 0; digit <= 9; digit++) {
            assertEquals(digit == 1 ? 4 : 6, MetalNumber.width(Integer.toString(digit)));
        }
        assertEquals(6 + 1 + 2 + 1 + 6, MetalNumber.width("4.5"));
    }
}
