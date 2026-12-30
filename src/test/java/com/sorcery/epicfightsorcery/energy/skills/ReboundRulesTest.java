package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.energy.skills.ReboundRules.AtTheWall;
import com.sorcery.epicfightsorcery.energy.skills.ReboundRules.Way;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The way off a wall, and one bounce until he stands again. */
class ReboundRulesTest {

    private static final double HALF = Math.sqrt(0.5);
    private static final int A_SECOND = 20;

    @Test
    void offAWallHeGoesAtARightAngleHoweverHeCame() {
        assertEquals(Optional.of(new Way(0.0, -1.0)), ReboundRules.off(0.0, 1.0, false, true));
        assertEquals(Optional.of(new Way(0.0, -1.0)), ReboundRules.off(0.8, 0.6, false, true), "at a slant");
        assertEquals(Optional.of(new Way(1.0, 0.0)), ReboundRules.off(-0.8, 0.6, true, false));
    }

    @Test
    void outOfACornerHeGoesBetweenItsWalls() {
        Way way = ReboundRules.off(0.8, 0.6, true, true).orElseThrow();
        assertEquals(-HALF, way.x(), 1.0E-9);
        assertEquals(-HALF, way.z(), 1.0E-9);
    }

    @Test
    void aWallHeOnlyGrazesSendsNobodyBack() {
        assertTrue(ReboundRules.off(0.2, 0.98, true, false).isEmpty());
        assertEquals(Optional.of(new Way(0.0, -1.0)), ReboundRules.off(0.2, 0.98, true, true), "the wall ahead counts and not the one beside him");
        assertTrue(ReboundRules.off(0.8, 0.6, false, false).isEmpty());
    }

    @Test
    void heHangsAndThenHasToStandFreeForASecond() {
        Optional<AtTheWall> at = Optional.of(new AtTheWall(new Way(0.0, 1.0), 3, 0));
        for (int tick = 0; tick < 3; tick++) {
            assertTrue(at.orElseThrow().hangsStill());
            at = at.get().next(true, A_SECOND);
        }
        assertFalse(at.orElseThrow().hangsStill());
        for (int tick = 0; tick < A_SECOND - 1; tick++) {
            at = at.orElseThrow().next(false, A_SECOND);
        }
        at = at.orElseThrow().next(true, A_SECOND);
        assertEquals(0, at.orElseThrow().stood(), "the next blow holds him, and the second begins anew");
        for (int tick = 0; tick < A_SECOND - 1; tick++) {
            at = at.orElseThrow().next(false, A_SECOND);
        }
        assertTrue(at.orElseThrow().next(false, A_SECOND).isEmpty());
    }

    @Test
    void whoIsPressedToTheWallIsHeldAndGoesNowhere() {
        assertFalse(ReboundRules.Way.NONE.leadsAway());
        assertTrue(new ReboundRules.Way(0.0, -1.0).leadsAway());
        ReboundRules.AtTheWall at = new ReboundRules.AtTheWall(ReboundRules.Way.NONE, 2, 0);
        assertTrue(at.hangsStill());
        ReboundRules.AtTheWall next = at.next(true, 20).orElseThrow().next(true, 20).orElseThrow();
        assertFalse(next.hangsStill());
        assertFalse(next.way().leadsAway());
    }
}
