package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpendingFlashTest {

    private static final double NOW = 3.0;
    private final SpendingFlash flash = new SpendingFlash();

    @Test
    void nothingIsSeenBeforeAnythingIsSpent() {
        assertTrue(flash.isOver(0.0));
        assertEquals(0.0, flash.violetLine(0.0) + flash.blueLine(0.0) + flash.body(0.0));
        assertFalse(flash.isBlueFirst(0.0));
    }

    @Test
    void aSkillHasTheLineAtOnceAndNoBody() {
        flash.spends(NOW);
        assertEquals(1.0, flash.violetLine(NOW), 1.0E-9);
        assertTrue(flash.violetLine(NOW + 0.1) < flash.violetLine(NOW + 0.05), "it goes down");
        assertEquals(0.0, flash.violetLine(NOW + SpendingFlash.LINE_LASTS));
        assertEquals(0.0, flash.body(NOW));
        assertTrue(flash.isOver(NOW + SpendingFlash.LINE_LASTS));
    }

    @Test
    void theVioletWaitsForTheBlueAndIsNotLost() {
        flash.takesTheFocus(NOW);
        flash.growsStronger(NOW);
        assertEquals(1.0, flash.body(NOW), 1.0E-9);
        assertEquals(1.0, flash.blueLine(NOW), 1.0E-9);
        assertEquals(0.0, flash.violetLine(NOW + 0.1));
        assertTrue(flash.isBlueFirst(NOW + 0.1));
        double violet = NOW + SpendingFlash.GIVES_WAY;
        assertTrue(flash.violetLine(violet + 0.001) > 0.9);
        assertEquals(0.0, flash.blueLine(violet + 0.001), "one line and not two");
        assertFalse(flash.isBlueFirst(violet + 0.001));
        assertFalse(flash.isOver(violet - 0.001), "the violet is still to come");
        assertTrue(flash.isOver(violet + SpendingFlash.LINE_LASTS + 0.001));
    }

    /** The Focus was called in the middle of a special: it is stronger only later. */
    @Test
    void aSpecialThatGrowsStrongerLaterHasItsLineThen() {
        flash.takesTheFocus(NOW);
        flash.growsStronger(NOW + 0.30);
        assertEquals(1.0, flash.violetLine(NOW + 0.30), 1.0E-9);
    }

    @Test
    void severalSkillsAtOnceDoNotFlicker() {
        flash.spends(NOW);
        flash.spends(NOW + 0.3);
        assertEquals(0.0, flash.violetLine(NOW + 0.3));
        flash.spends(NOW + SpendingFlash.APART);
        assertEquals(1.0, flash.violetLine(NOW + SpendingFlash.APART), 1.0E-9);
    }

    @Test
    void aSpecialRightAfterASkillKeepsItsLine() {
        flash.spends(NOW);
        flash.takesTheFocus(NOW + 0.1);
        flash.growsStronger(NOW + 0.1);
        assertEquals(0.0, flash.violetLine(NOW + 0.15), "the line of the skill makes room for the blue one");
        assertTrue(flash.blueLine(NOW + 0.15) > 0.5);
        assertTrue(flash.violetLine(NOW + 0.1 + SpendingFlash.GIVES_WAY + 0.001) > 0.9);
    }

    @Test
    void whatNobodySawIsSeenWhenHeIsThereAgain() {
        flash.spends(NOW);
        double before = flash.violetLine(NOW + 0.05);
        for (int picture = 1; picture <= 20; picture++) {
            flash.waits(NOW + 0.05 + picture * 0.01, 0.01);
        }
        assertEquals(before, flash.violetLine(NOW + 0.25), 1.0E-9);
        assertTrue(flash.isOver(NOW + 0.25 + SpendingFlash.LINE_LASTS));
    }

    @Test
    void aBlackFlashEndsIt() {
        flash.takesTheFocus(NOW);
        flash.spends(NOW);
        flash.stops();
        assertTrue(flash.isOver(NOW + 0.01));
        assertEquals(0.0, flash.body(NOW + 0.01) + flash.violetLine(NOW + 0.23));
    }
}
