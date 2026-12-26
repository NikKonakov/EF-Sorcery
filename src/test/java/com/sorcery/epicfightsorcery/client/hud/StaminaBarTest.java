package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The stamina bar tells whether a dodge is left, and by its shape, not by its color alone. */
class StaminaBarTest {

    private static final int LEFT = StaminaBar.EDGE;
    private static final int TOP = StaminaBar.ABOVE;
    private static final float PRICE = 0.2F;

    private static StaminaBar bar(float share, float price, boolean resting) {
        return new StaminaBar(share, price, resting, new EnergyMotion.Now(false, false, share, 1.0F), false);
    }

    private static PixelGrid drawn(StaminaBar bar) {
        PixelGrid grid = new PixelGrid(StaminaBar.WIDTH + 2 * LEFT, TOP + StaminaBar.HEIGHT + StaminaBar.EDGE);
        bar.draw((x0, y0, x1, y1, color) -> {
            assertTrue(x0 >= -LEFT && y0 >= -TOP && x1 <= StaminaBar.WIDTH + LEFT && y1 <= StaminaBar.HEIGHT + StaminaBar.EDGE,
                "it stays inside the room it asks for");
            grid.fill(LEFT + x0, TOP + y0, LEFT + x1, TOP + y1, color);
        });
        return grid;
    }

    private static int at(PixelGrid grid, int x, int y) {
        return grid.at(LEFT + x, TOP + y);
    }

    @Test
    void aFullBarIsHiddenUntilTheRestIsOver() {
        assertFalse(bar(1.0F, PRICE, false).isSeen());
        assertTrue(bar(1.0F, PRICE, true).isSeen());
        assertTrue(bar(0.99F, PRICE, false).isSeen());
    }

    @Test
    void theMarkStandsAboveTheBarAndLiesOnItWhileHeRests() {
        int column = bar(0.6F, PRICE, false).markColumn();
        assertEquals(GateArt.PAPER, at(drawn(bar(0.6F, PRICE, false)), column, -2));
        PixelGrid resting = drawn(bar(0.6F, PRICE, true));
        assertEquals(0, at(resting, column, -2), "nothing stands above it");
        assertEquals(GateArt.PAPER, at(resting, column - 3, 1));
        assertEquals(GateArt.PAPER, at(resting, column + 3, 1));
    }

    @Test
    void belowTheMarkTheBarIsInPieces() {
        PixelGrid enough = drawn(bar(PRICE, PRICE, false));
        PixelGrid tooLittle = drawn(bar(PRICE - 0.001F, PRICE, false));
        assertNotEquals(at(enough, 0, 2), at(tooLittle, 0, 2));
        assertEquals(at(enough, 0, 2), at(enough, 4, 2), "whole while a dodge is left");
        assertEquals(GateArt.DARK, at(tooLittle, 4, 2), "cut below the mark");
    }

    @Test
    void theFillNeverContradictsTheMark() {
        for (int price = 1; price <= 100; price++) {
            for (int share = 0; share <= 100; share++) {
                StaminaBar bar = bar(share / 100.0F, price / 100.0F, false);
                // Beside the mark, whose own dark edge covers the columns next to it.
                int before = bar.markColumn() - 2;
                if (bar.isEnough() && before >= 0) {
                    assertEquals(at(drawn(bar), 0, 2), at(drawn(bar), before, 2), "filled up to the mark at " + share + " of " + price);
                }
            }
        }
    }

    @Test
    void thePieceAMoveCostStaysLight() {
        EnergyMotion.Now spent = new EnergyMotion.Now(false, true, 0.8F, 0.0F);
        PixelGrid bright = drawn(new StaminaBar(0.6F, PRICE, false, spent, false));
        PixelGrid calm = drawn(new StaminaBar(0.6F, PRICE, false, spent, true));
        int inside = Math.round(0.7F * StaminaBar.WIDTH);
        int empty = at(bright, StaminaBar.WIDTH - 2, 2);
        assertNotEquals(empty, at(bright, inside, 2));
        assertNotEquals(empty, at(calm, inside, 2), "seen without the flash too");
        assertNotEquals(at(bright, inside, 2), at(calm, inside, 2));
    }

    @Test
    void withoutADodgeThereIsNoMark() {
        PixelGrid grid = drawn(bar(0.5F, 0.0F, false));
        for (int x = 0; x < StaminaBar.WIDTH; x++) {
            assertEquals(0, at(grid, x, -2));
        }
    }

    @Test
    void aPriceAboveTheWholeBarLeavesTheMarkAtItsEnd() {
        StaminaBar bar = bar(1.0F, 1.0F, false);
        assertEquals(StaminaBar.WIDTH - 1, bar.markColumn());
        assertTrue(bar.isEnough());
    }
}
