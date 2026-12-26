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

    private static StaminaBar bar(float share, float price) {
        return new StaminaBar(StaminaBar.WIDTH, share, price, new EnergyMotion.Now(false, false, share, 1.0F), false);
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
    void aFullBarHasNoNewsUntilTheLastPieceHasFaded() {
        assertFalse(bar(1.0F, PRICE).isNews());
        assertTrue(bar(0.99F, PRICE).isNews());
        assertTrue(new StaminaBar(StaminaBar.WIDTH, 0.8F, PRICE, new EnergyMotion.Now(false, true, 1.0F, 0.0F), false).isNews());
    }

    @Test
    void aShorterBarKeepsTheSameShares() {
        for (int width = StaminaPlace.SHORTEST; width <= StaminaBar.WIDTH; width++) {
            StaminaBar half = new StaminaBar(width, 0.5F, 0.5F, new EnergyMotion.Now(false, false, 0.5F, 1.0F), false);
            assertEquals(width / 2.0F, half.markColumn() + 1, 1.0F);
        }
    }

    @Test
    void theMarkStandsAboveTheBar() {
        int column = bar(0.6F, PRICE).markColumn();
        assertEquals(GateArt.PAPER, at(drawn(bar(0.6F, PRICE)), column, -2));
    }

    @Test
    void belowTheMarkTheBarIsInPieces() {
        PixelGrid enough = drawn(bar(PRICE, PRICE));
        PixelGrid tooLittle = drawn(bar(PRICE - 0.001F, PRICE));
        assertNotEquals(at(enough, 0, 2), at(tooLittle, 0, 2));
        assertEquals(at(enough, 0, 2), at(enough, 4, 2), "whole while a dodge is left");
        assertEquals(GateArt.DARK, at(tooLittle, 4, 2), "cut below the mark");
    }

    @Test
    void theFillNeverContradictsTheMark() {
        for (int price = 1; price <= 100; price++) {
            for (int share = 0; share <= 100; share++) {
                StaminaBar bar = bar(share / 100.0F, price / 100.0F);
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
        PixelGrid bright = drawn(new StaminaBar(StaminaBar.WIDTH, 0.6F, PRICE, spent, false));
        PixelGrid calm = drawn(new StaminaBar(StaminaBar.WIDTH, 0.6F, PRICE, spent, true));
        int inside = Math.round(0.7F * StaminaBar.WIDTH);
        int empty = at(bright, StaminaBar.WIDTH - 2, 2);
        assertNotEquals(empty, at(bright, inside, 2));
        assertNotEquals(empty, at(calm, inside, 2), "seen without the flash too");
        assertNotEquals(at(bright, inside, 2), at(calm, inside, 2));
    }

    @Test
    void withoutADodgeThereIsNoMark() {
        PixelGrid grid = drawn(bar(0.5F, 0.0F));
        for (int x = 0; x < StaminaBar.WIDTH; x++) {
            assertEquals(0, at(grid, x, -2));
        }
    }

    @Test
    void aPriceAboveTheWholeBarLeavesTheMarkAtItsEnd() {
        StaminaBar bar = bar(1.0F, 1.0F);
        assertEquals(StaminaBar.WIDTH - 1, bar.markColumn());
        assertTrue(bar.isEnough());
    }
}
