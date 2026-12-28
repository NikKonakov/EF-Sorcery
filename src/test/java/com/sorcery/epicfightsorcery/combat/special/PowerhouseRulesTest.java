package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.PowerhouseRules.Place;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Whom the Powerhouse's cannonball flies into, and how the rake brings his enemies together. Plain arithmetic, no Minecraft needed. */
class PowerhouseRulesTest {

    private static final double CLOSE = 0.0001;
    private static final double WIDE = 0.6;

    @Test
    void heFliesIntoWhoeverStandsBehindHimOnHisWay() {
        assertTrue(PowerhouseRules.isInHisWay(2.0, 0.0, WIDE, WIDE, 6.0));
        assertTrue(PowerhouseRules.isInHisWay(2.0, 0.79, WIDE, WIDE, 6.0), "whoever he brushes");
        assertFalse(PowerhouseRules.isInHisWay(2.0, 0.81, WIDE, WIDE, 6.0), "whoever stands beside his way");
        assertFalse(PowerhouseRules.isInHisWay(-0.5, 0.0, WIDE, WIDE, 6.0), "whoever stands on the Powerhouse's side");
    }

    /** It is enough when the two bodies touch at the end of the flight. */
    @Test
    void onlyAsFarAsHeFlies() {
        assertTrue(PowerhouseRules.isInHisWay(6.6, 0.0, WIDE, WIDE, 6.0));
        assertFalse(PowerhouseRules.isInHisWay(6.61, 0.0, WIDE, WIDE, 6.0));
        assertTrue(PowerhouseRules.isInHisWay(6.61, 0.0, WIDE, 1.4, 6.0), "a wide one is met sooner");
    }

    @Test
    void theRakeBeginsToPullAndHasAllOfThemWhenItCloses() {
        assertEquals(0.0, PowerhouseRules.partOfTheRake(0.0, 0.05, 0.05, 0.30), CLOSE);
        assertEquals(0.2, PowerhouseRules.partOfTheRake(0.05, 0.10, 0.05, 0.30), CLOSE);
        assertEquals(1.0, PowerhouseRules.partOfTheRake(0.25, 0.30, 0.05, 0.30), CLOSE);
        assertEquals(1.0, PowerhouseRules.partOfTheRake(0.30, 0.35, 0.05, 0.30), CLOSE);
        double left = 1.0;
        double before = 0.0;
        for (int tick = 1; tick <= 6; tick++) {
            left *= 1.0 - PowerhouseRules.partOfTheRake(before, tick * 0.05, 0.05, 0.30);
            before = tick * 0.05;
        }
        assertEquals(0.0, left, CLOSE);
    }

    /** Tick by tick, from beside him and from behind his shoulder: round him, and never nearer than the nearer end of the way. */
    @Test
    void nobodyIsPulledThroughHim() {
        for (Place from : new Place[] {new Place(0.2, 2.0), new Place(-0.8, -1.6), new Place(1.2, 0.9), new Place(0.6, 0.6)}) {
            double nearest = Math.min(1.3, Math.hypot(from.ahead(), from.aside()));
            Place now = from;
            double before = 0.0;
            for (int tick = 1; tick <= 6; tick++) {
                now = PowerhouseRules.raked(now, 0, 1.3, PowerhouseRules.partOfTheRake(before, tick * 0.05, 0.05, 0.30));
                before = tick * 0.05;
                assertTrue(Math.hypot(now.ahead(), now.aside()) >= nearest - CLOSE, from + " came to " + now);
                assertTrue(now.aside() * from.aside() >= -CLOSE, from + " went round the other side to " + now);
            }
            assertEquals(1.3, now.ahead(), CLOSE);
            assertEquals(0.0, now.aside(), CLOSE);
        }
    }

    @Test
    void everybodyHasHisOwnPlaceInTheHeap() {
        Set<Place> places = new HashSet<>();
        for (int number = 0; number < 7; number++) {
            Place place = PowerhouseRules.inTheHeap(number, 1.3);
            assertTrue(places.add(place), number + " stands where somebody else stands");
            assertTrue(place.ahead() >= 1.3 - CLOSE && Math.abs(place.aside()) <= 0.7 + CLOSE, place + " is no heap");
        }
        assertEquals(new Place(1.3, 0.0), PowerhouseRules.inTheHeap(0, 1.3));
        assertEquals(new Place(2.0, 0.0), PowerhouseRules.inTheHeap(3, 1.3));
    }
}
