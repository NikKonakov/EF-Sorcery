package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The flight of the Rubble, how wide it hits, and the moments of its two forms. */
class RubbleRulesTest {

    private static final double CLOSE = 0.0001;
    private static final double SPEED = 16.0;

    /** A quarter of a block wider at the hand, half a block from 8 blocks on, evenly between and never more. */
    @Test
    void theHitBoxGrowsWithTheDistanceAndThenStays() {
        assertEquals(0.25, RubbleRules.wider(0.0, 0.25, 0.5, 8.0), CLOSE);
        assertEquals(0.375, RubbleRules.wider(4.0, 0.25, 0.5, 8.0), CLOSE);
        assertEquals(0.5, RubbleRules.wider(8.0, 0.25, 0.5, 8.0), CLOSE);
        assertEquals(0.5, RubbleRules.wider(30.0, 0.25, 0.5, 8.0), CLOSE);
        assertEquals(0.25, RubbleRules.wider(Double.NaN, 0.25, 0.5, 8.0), CLOSE);
    }

    /** Flown out with the same gravity, the stone passes through the place it was thrown at. */
    @Test
    void theArcLeadsToThePlace() {
        for (double[] place : new double[][] {{3.0, -1.2}, {8.0, -1.2}, {11.0, -1.2}, {9.0, 2.5}, {10.0, -5.0}}) {
            double steep = Math.toRadians(RubbleRules.steepness(place[0], place[1], SPEED));
            double seconds = place[0] / (SPEED * Math.cos(steep));
            double up = SPEED * Math.sin(steep) * seconds - RubbleRules.GRAVITY * seconds * seconds / 2.0;
            assertEquals(place[1], up, 0.001, place[0] + " ahead, " + place[1] + " up");
        }
    }

    /**
     * He looks past an enemy eight blocks away at the horizon: the stone still passes where that enemy stands, and does not fly high over him. The
     * farther the place, the steeper the throw, without a jump at the edge of its reach.
     */
    @Test
    void aLookPastTheEnemyIsNoLob() {
        double before = RubbleRules.steepness(8.0, 0.0, SPEED);
        for (double ahead = 8.0; ahead < 60.0; ahead += 0.1) {
            double steep = RubbleRules.steepness(ahead, 0.0, SPEED);
            assertTrue(steep >= before - CLOSE && steep - before < 0.5, "a jump at " + ahead + " blocks: " + before + ", then " + steep);
            before = steep;
        }
        double steep = Math.toRadians(RubbleRules.steepness(60.0, -2.2, SPEED));
        double seconds = 8.0 / (SPEED * Math.cos(steep));
        double height = 2.2 + SPEED * Math.sin(steep) * seconds - RubbleRules.GRAVITY * seconds * seconds / 2.0;
        assertTrue(height - RubbleForm.BLOCK.halfHeight() - 0.5 < 1.95, "over the head of a zombie: " + height);
    }

    /** Right over his head or behind him it is still a throw ahead. */
    @Test
    void itIsAlwaysAThrowAhead() {
        // Right above him, and behind him: never straight up or over his head.
        assertEquals(80.0, RubbleRules.steepness(0.0, 6.0, SPEED), 10.0 - 0.5);
        assertEquals(0.0, RubbleRules.steepness(-3.0, -2.0, SPEED), 90.0 - 0.5);
    }

    /** The moments come in the order of the move, and the strengthened form is bigger and hits harder. */
    @Test
    void theMomentsOfBothFormsAreInOrder() {
        for (RubbleForm form : RubbleForm.values()) {
            assertTrue(0.0F < form.tears() && form.tears() < form.charges() && form.charges() < form.windsUp()
                && form.windsUp() < form.releases() && form.releases() < form.free(), form + ": the moments");
            assertTrue(form.releases() > 4.0F && form.releases() < 4.5F, form + ": about four seconds");
            assertTrue(form.tilt(1.0F) > form.tilt(0.0F), form + ": it tips forward");
        }
        assertTrue(RubbleForm.CHUNK.halfWidth() > RubbleForm.BLOCK.halfWidth());
        assertTrue(RubbleForm.CHUNK.damage().usual() > RubbleForm.BLOCK.damage().usual());
    }
}
