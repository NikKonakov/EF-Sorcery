package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShoulderViewTest {

    @Test
    void theRightShoulderIsBelowZeroAsEpicFightCountsIt() {
        assertEquals(-3, ShoulderView.besideSteps(0.6, false));
        assertEquals(3, ShoulderView.besideSteps(0.6, true));
        assertFalse(ShoulderView.isLeft(-3));
        assertTrue(ShoulderView.isLeft(3));
        assertFalse(ShoulderView.isLeft(0), "right behind the head counts as the right shoulder");
        assertEquals(0.6, ShoulderView.beside(-3), 1.0E-9);
    }

    @Test
    void blocksBecomeTheStepsEpicFightKeepsAndBack() {
        assertEquals(6, ShoulderView.behindSteps(3.0));
        assertEquals(3.0, ShoulderView.behind(6), 1.0E-9);
        assertEquals(1, ShoulderView.aboveSteps(0.2));
        assertEquals(-2, ShoulderView.aboveSteps(-0.4));
        assertEquals(0.2, ShoulderView.above(1), 1.0E-9);
    }

    @Test
    void aNumberOutsideOfEpicFightsScreenBecomesTheNearestInside() {
        assertEquals(10, ShoulderView.behindSteps(9.0));
        assertEquals(3, ShoulderView.behindSteps(0.0));
        assertEquals(-10, ShoulderView.besideSteps(5.0, false));
        // Never straight behind the head: there the side is lost, and "Left" could not find it again.
        assertEquals(-1, ShoulderView.besideSteps(0.0, false));
        assertEquals(1, ShoulderView.besideSteps(0.0, true));
        assertEquals(5, ShoulderView.aboveSteps(3.0));
    }

    @Test
    void aPlaceIsKnownOverEitherShoulder() {
        assertTrue(ShoulderView.SHOULDER.isAt(-3, 1, 6));
        assertTrue(ShoulderView.SHOULDER.isAt(3, 1, 6));
        assertFalse(ShoulderView.SHOULDER.isAt(-3, 1, 4), "that is the close one");
        assertTrue(ShoulderView.CLOSE.isAt(-3, 1, 4));
        assertTrue(ShoulderView.HIGH.isAt(-4, 3, 9));
    }

    @Test
    void onlyEpicFightsStartingPlaceGivesWayToTheModsOwn() {
        assertTrue(ShoulderView.isEpicFightsOwn(-5, 0));
        assertTrue(ShoulderView.isEpicFightsOwn(5, 0), "the same over the left shoulder");
        assertFalse(ShoulderView.isEpicFightsOwn(-3, 1), "the mod's own");
        assertFalse(ShoulderView.isEpicFightsOwn(-5, 2), "a player has raised it");
    }

    @Test
    void theCloseOneIsNearerThanEpicFightsFileKeeps() {
        assertTrue(ShoulderView.CLOSE.behind() < ShoulderView.KEPT_FROM);
        assertEquals(ShoulderView.KEPT_FROM, ShoulderView.SHOULDER.behind(), 1.0E-9);
    }
}
