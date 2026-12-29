package com.sorcery.epicfightsorcery.world.spawn;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;

/** The roll that decides whether a vanilla spawn becomes a Cursed mob (roadmap step 5.5). */
class CursedSpawnsTest {

    private static final double WORLD = 0.005;
    private static final double STRUCTURES = 0.2;

    @Test
    void aRollAboveBothChancesIsNeverCursedAndSkipsTheStructureLookup() {
        boolean cursed = CursedSpawns.isCursed(0.5, WORLD, STRUCTURES, () -> {
            fail("the slow structure lookup ran although the roll had already failed");
            return true;
        });

        assertFalse(cursed);
    }

    @Test
    void aRollBetweenTheTwoChancesIsCursedOnlyOnCursedGround() {
        assertTrue(CursedSpawns.isCursed(0.1, WORLD, STRUCTURES, () -> true));
        assertFalse(CursedSpawns.isCursed(0.1, WORLD, STRUCTURES, () -> false));
    }

    @Test
    void aRollBelowBothChancesIsCursedEverywhere() {
        assertTrue(CursedSpawns.isCursed(0.001, WORLD, STRUCTURES, () -> true));
        assertTrue(CursedSpawns.isCursed(0.001, WORLD, STRUCTURES, () -> false));
    }

    @Test
    void itAlsoWorksWhenTheWorldChanceIsTheHigherOne() {
        // A pack author may set the numbers the other way round.
        assertTrue(CursedSpawns.isCursed(0.1, 0.5, 0.05, () -> false));
        assertFalse(CursedSpawns.isCursed(0.1, 0.5, 0.05, () -> true));
    }

    @Test
    void aChanceOfZeroNeverCursesAndAChanceOfOneAlwaysDoes() {
        assertFalse(CursedSpawns.isCursed(0.0, 0.0, 0.0, () -> true));
        assertTrue(CursedSpawns.isCursed(0.999, 1.0, 1.0, () -> false));
    }
}
