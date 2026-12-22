package com.sorcery.epicfightsorcery.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The clean series of the step Rhythm (plan rules 8 and 9), played without the game. */
class CleanSeriesTest {

    /** 3 seconds, the plan's pause between two hits. */
    private static final int GAP = 60;

    @Test
    void sixHitsInARowAreASeriesOfSix() {
        CleanSeries series = new CleanSeries();
        long tick = 1000;
        for (int hit = 1; hit <= 6; hit++) {
            assertEquals(hit, series.hit(tick, GAP));
            tick += 15;
        }
    }

    @Test
    void aPauseOfExactlyTheGapStillCounts() {
        CleanSeries series = new CleanSeries();
        series.hit(100, GAP);

        assertEquals(2, series.hit(160, GAP));
    }

    @Test
    void aLongerPauseStartsANewSeriesWithThatHit() {
        CleanSeries series = new CleanSeries();
        series.hit(100, GAP);
        series.hit(120, GAP);

        assertEquals(1, series.hit(181, GAP), "the hit after the pause is the first of a new series");
    }

    @Test
    void aHitTakenSetsTheCountToZero() {
        CleanSeries series = new CleanSeries();
        series.hit(100, GAP);
        series.hit(110, GAP);
        series.hit(120, GAP);

        series.hitTaken();

        assertEquals(0, series.hitsAt(121, GAP));
        assertEquals(1, series.hit(125, GAP));
    }

    @Test
    void oneSwingThatTouchesThreeMobsIsOneHit() {
        CleanSeries series = new CleanSeries();
        series.hit(100, GAP);

        assertEquals(2, series.hit(110, GAP));
        assertEquals(2, series.hit(110, GAP));
        assertEquals(2, series.hit(110, GAP));
        assertEquals(3, series.hit(111, GAP), "the next tick is the next swing");
    }

    @Test
    void theVeryFirstHitCountsAlsoAtTickZero() {
        CleanSeries series = new CleanSeries();

        assertEquals(1, series.hit(0, GAP));
        assertEquals(1, series.hit(0, GAP));
    }

    @Test
    void theCountShownFallsToZeroOnceThePauseIsOver() {
        CleanSeries series = new CleanSeries();
        series.hit(100, GAP);
        series.hit(110, GAP);

        assertEquals(2, series.hitsAt(170, GAP));
        assertEquals(0, series.hitsAt(171, GAP));
        // Asking changes nothing: a hit in time would still have been the third.
        assertEquals(2, series.hitsAt(150, GAP));
    }

    @Test
    void resetForgetsTheSeries() {
        CleanSeries series = new CleanSeries();
        series.hit(100, GAP);
        series.hit(110, GAP);

        series.reset();

        assertEquals(0, series.hitsAt(111, GAP));
        assertEquals(1, series.hit(112, GAP));
    }
}
