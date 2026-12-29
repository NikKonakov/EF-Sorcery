package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The flight of a shot that a parry sends back. */
class RicochetRulesTest {

    private static final double ARROW = 0.05;
    private static final double SNOWBALL = 0.03;

    /** Flown out tick by tick as the game does it, the shot passes through the enemy's chest: near and far, above and below, fast and slow. */
    @Test
    void theShotPassesThroughThePlace() {
        for (double gravity : new double[] {ARROW, SNOWBALL, 0.0}) {
            for (double speed : new double[] {1.2, 1.6, 3.0}) {
                for (double[] place : new double[][] {{1.0, 0.0}, {3.7, -0.1}, {8.0, 0.2}, {16.0, 0.0}, {10.0, 4.0}, {10.0, -4.0}}) {
                    RicochetRules.Start start = RicochetRules.to(place[0], place[1], speed, gravity);
                    assertTrue(start.speed() <= speed + 1.0E-9, "never faster than it came");
                    assertEquals(0.0, misses(start, place[0], place[1], gravity), 0.1, place[0] + " ahead, " + place[1] + " up at " + speed);
                }
            }
        }
    }

    /** It keeps what it came with: over a few blocks it starts hardly slower, so it hurts as much. */
    @Test
    void itFliesAsFastAsItCame() {
        assertEquals(1.6, RicochetRules.to(6.0, 0.0, 1.6, ARROW).speed(), 0.05);
        assertEquals(3.0, RicochetRules.to(15.0, 0.0, 3.0, ARROW).speed(), 0.05);
    }

    /** One too slow for the way is given just as much as it needs, and still arrives. */
    @Test
    void aSlowShotStillArrives() {
        RicochetRules.Start start = RicochetRules.to(16.0, 0.0, 0.2, ARROW);
        assertTrue(start.speed() > 0.2 && start.speed() < 1.2, "starts at " + start.speed());
        assertEquals(0.0, misses(start, 16.0, 0.0, ARROW), 0.1);
    }

    @Test
    void theArmGoesAheadOrToItsSide() {
        assertFalse(RicochetRules.isToTheSide(0.0) || RicochetRules.isToTheSide(20.0) || RicochetRules.isToTheSide(-20.0));
        assertTrue(RicochetRules.isToTheSide(35.0) && RicochetRules.isToTheSide(-90.0));
    }

    /** Blocks by which it passes above or below the place. The game moves it on a straight line in each tick. */
    private static double misses(RicochetRules.Start start, double over, double up, double gravity) {
        double x = 0.0;
        double y = 0.0;
        double goes = start.over();
        double rises = start.up();
        for (int tick = 0; tick < 200; tick++) {
            if (x + goes >= over) {
                return y + rises * (over - x) / goes - up;
            }
            x += goes;
            y += rises;
            goes *= RicochetRules.KEEPS;
            rises = rises * RicochetRules.KEEPS - gravity;
        }
        return Double.NaN;
    }
}
