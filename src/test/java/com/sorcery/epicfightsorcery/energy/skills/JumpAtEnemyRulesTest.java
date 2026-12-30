package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.energy.skills.JumpAtEnemyRules.Flight;
import com.sorcery.epicfightsorcery.energy.skills.JumpAtEnemyRules.Place;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The way of the cursed jump at an enemy who stands higher: it ends at him, a little above his floor, and not higher than the charge goes. */
class JumpAtEnemyRulesTest {

    private static final double FLOOR = 0.6;

    @Test
    void everyWayEndsInFrontOfHimAndALittleAboveHisFloor() {
        for (double away : new double[] {0.0, 1.5, 6.0}) {
            for (double higher : new double[] {1.0, 2.5, 5.0}) {
                List<Flight> flights = JumpAtEnemyRules.flights(away, higher, 6.0, FLOOR);
                assertFalse(flights.isEmpty());
                double before = 0.0;
                for (Flight flight : flights) {
                    Place end = JumpAtEnemyRules.after(flight, flight.ticks(), FLOOR);
                    String words = away + " away, " + higher + " higher: " + flight + " ends at " + end;
                    assertEquals(away, end.ahead(), 1.0e-9, words);
                    assertTrue(end.up() > higher + 0.1, words);
                    assertTrue(flight.height() > before && flight.height() <= 6.0, "the flattest first, none higher than the charge: " + words);
                    assertTrue(JumpAtEnemyRules.after(flight, flight.ticks() + 1, FLOOR).up() < higher + 0.2, "a tick later he is down: " + words);
                    before = flight.height();
                }
            }
        }
    }

    @Test
    void whoeverStandsTooHighIsNotReached() {
        assertTrue(JumpAtEnemyRules.flights(2.0, 3.0, 3.0, FLOOR).isEmpty());
        assertEquals(1, JumpAtEnemyRules.flights(2.0, 2.7, 3.0, FLOOR).size(), "with nothing to spare there is one way");
    }

    /** On ice the first tick takes less of his speed, so he leaves the ground slower. */
    @Test
    void theFloorUnderHimCounts() {
        Flight stone = JumpAtEnemyRules.flights(4.0, 2.0, 6.0, FLOOR).getFirst();
        Flight ice = JumpAtEnemyRules.flights(4.0, 2.0, 6.0, 0.98).getFirst();
        assertTrue(ice.ahead() < stone.ahead());
        assertEquals(4.0, JumpAtEnemyRules.after(ice, ice.ticks(), 0.98).ahead(), 1.0e-9);
    }

    /** Whoever is thrown up in the air comes down at the place he is meant for, to a tick of his way. */
    @Test
    void aKickInTheAirEndsAtItsPlace() {
        for (double higher : new double[] {-2.0, 0.0, 1.0}) {
            double ahead = JumpAtEnemyRules.aheadFor(4.0, higher, 2.0);
            double way = 0.0;
            double y = 0.0;
            double goes = ahead;
            double up = CursedJumpRules.speedFor(2.0);
            while (up > 0.0 || y > higher) {
                way += goes;
                y += up;
                goes *= 0.91;
                up = CursedJumpRules.nextTick(up);
            }
            assertEquals(4.0, way, ahead, higher + " higher");
        }
    }

    @Test
    void heIsMeantInsideTheAngleOnly() {
        assertTrue(JumpAtEnemyRules.isLookedAt(Math.cos(Math.toRadians(11.0)), 12.0));
        assertFalse(JumpAtEnemyRules.isLookedAt(Math.cos(Math.toRadians(13.0)), 12.0));
        assertFalse(JumpAtEnemyRules.isLookedAt(-1.0, 90.0));
    }
}
