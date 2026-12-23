package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where the two arrows for an element's looks stand, without a game window. */
class LookStripTest {

    private static final UiSize SCREEN = new UiSize(320, 240);

    @Test
    void theArrowsStandAboveTheElementsTopLeftCorner() {
        HudBox element = new HudBox(20, 200, 100, 36);
        LookStrip strip = LookStrip.of(element, element.y(), 80, SCREEN);
        assertEquals(18, strip.x());
        assertEquals(200 - LookStrip.GAP - LookStrip.HEIGHT, strip.y());
        assertTrue(strip.nextX() >= strip.previousX() + UiButton.SIZE, "the arrows must not lie on each other");
        assertTrue(strip.textX() >= strip.nextX() + UiButton.SIZE, "nor the text on them");
        assertTrue(strip.x() + strip.width() >= strip.textX() + 80, "the text has its room");
        assertFalse(strip.arrows().overlaps(element));
    }

    @Test
    void atTheTopOfTheScreenTheyStandBelowTheElement() {
        HudBox element = new HudBox(100, 5, 41, 25);
        LookStrip strip = LookStrip.of(element, element.y(), 80, SCREEN);
        assertEquals(5 + 25 + LookStrip.GAP, strip.y());
        assertFalse(strip.arrows().overlaps(element));
    }

    @Test
    void theyAreAlwaysOnTheScreen() {
        for (HudBox element : new HudBox[] {
            new HudBox(0, 0, 30, 10), new HudBox(290, 0, 30, 10), new HudBox(0, 230, 30, 10), new HudBox(290, 230, 30, 10),
            new HudBox(0, 0, 320, 240)}) {
            LookStrip strip = LookStrip.of(element, element.y(), 100, SCREEN);
            assertTrue(strip.x() >= 0 && strip.x() + strip.width() <= SCREEN.width(), element + " " + strip);
            assertTrue(strip.y() >= 0 && strip.y() + LookStrip.HEIGHT <= SCREEN.height(), element + " " + strip);
        }
    }
}
