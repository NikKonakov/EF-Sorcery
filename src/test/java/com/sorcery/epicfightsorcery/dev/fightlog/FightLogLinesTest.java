package com.sorcery.epicfightsorcery.dev.fightlog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The screen keeps the last eight lines of the fight log and draws the old ones dimmer. */
class FightLogLinesTest {

    @Test
    void theLastEightLinesAreKeptNewestLast() {
        FightLogLines log = new FightLogLines();
        for (int i = 1; i <= 11; i++) {
            log.add("line " + i, i * 100L);
        }
        List<FightLogLines.Line> lines = log.lines();
        assertEquals(FightLogLines.KEPT, lines.size());
        assertEquals("line 4", lines.get(0).text());
        assertEquals("line 11", lines.get(lines.size() - 1).text());
        assertEquals(1100L, lines.get(lines.size() - 1).addedAt());
    }

    @Test
    void theShortViewHasTheNewestLines() {
        FightLogLines log = new FightLogLines();
        log.add("line 1", 1L);
        assertEquals(1, log.lines(FightLogLines.KEPT_SHORT).size());
        for (int i = 2; i <= 6; i++) {
            log.add("line " + i, i);
        }
        List<FightLogLines.Line> lines = log.lines(FightLogLines.KEPT_SHORT);
        assertEquals(FightLogLines.KEPT_SHORT, lines.size());
        assertEquals("line 4", lines.get(0).text());
        assertEquals("line 6", lines.get(2).text());
        assertEquals(6, log.lines(FightLogLines.KEPT).size());
    }

    @Test
    void anEmptyLineIsNotALine() {
        FightLogLines log = new FightLogLines();
        log.add("", 1L);
        log.add("   ", 1L);
        log.add(null, 1L);
        assertTrue(log.lines().isEmpty());
    }

    @Test
    void leavingTheWorldForgetsTheLines() {
        FightLogLines log = new FightLogLines();
        log.add("Punch 1: 3.8 to Zombie", 1L);
        log.clear();
        assertTrue(log.lines().isEmpty());
    }

    @Test
    void aVeryLongLineIsCut() {
        String cut = FightLogLines.fit("x".repeat(500));
        assertEquals(FightLogLines.LONGEST, cut.length());
        assertTrue(cut.endsWith("..."));
        assertEquals("short", FightLogLines.fit("short"));
    }

    @Test
    void theLogStartsAtHalfSizeOrTheNearestEvenSizeBelow() {
        // GUI scale 4 (a 1920x1080 screen) and 2 (the small development window): half size is even.
        assertEquals(0.5F, FightLogLines.startSize(new float[] {1.0F, 0.75F, 0.5F}), 0.0001F);
        assertEquals(0.5F, FightLogLines.startSize(new float[] {1.0F, 0.5F}), 0.0001F);
        // GUI scale 6 (2560x1440): 3/6 is one half.
        assertEquals(0.5F, FightLogLines.startSize(new float[] {1.0F, 5 / 6.0F, 4 / 6.0F, 3 / 6.0F, 2 / 6.0F}), 0.0001F);
        // GUI scale 5: no even half, the next one below is taken.
        assertEquals(0.4F, FightLogLines.startSize(new float[] {1.0F, 0.8F, 0.6F, 0.4F}), 0.0001F);
        // GUI scale 3: nothing at or below half is even, so the smallest even size.
        assertEquals(2 / 3.0F, FightLogLines.startSize(new float[] {1.0F, 2 / 3.0F}), 0.0001F);
        assertEquals(1.0F, FightLogLines.startSize(new float[] {1.0F}), 0.0001F);
        assertEquals(1.0F, FightLogLines.startSize(new float[0]), 0.0001F);
    }

    @Test
    void aLineIsBrightWhileFreshThenDimsAndStaysReadable() {
        assertEquals(1.0F, FightLogLines.brightness(0L), 0.0001F);
        assertEquals(1.0F, FightLogLines.brightness(FightLogLines.FRESH_MILLIS), 0.0001F);
        float halfway = FightLogLines.brightness(FightLogLines.FRESH_MILLIS + FightLogLines.FADE_MILLIS / 2L);
        assertTrue(halfway < 1.0F && halfway > FightLogLines.DIMMEST);
        assertEquals(FightLogLines.DIMMEST, FightLogLines.brightness(FightLogLines.FRESH_MILLIS + FightLogLines.FADE_MILLIS), 0.0001F);
        // An hour later it is as dim as it gets and no dimmer.
        assertEquals(FightLogLines.DIMMEST, FightLogLines.brightness(3_600_000L), 0.0001F);
        // The computer's clock was set back: the line counts as new.
        assertEquals(1.0F, FightLogLines.brightness(-5L), 0.0001F);
    }
}
