package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.progress.book.EnergyPage;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The open stages stand close together in burning chains, the closed ones far apart, and the reaching chain never arrives. */
class StageRowTest {

    /** Half the pane of a closed stage. */
    private static final int HALF_PANE = 13;
    /** Half a stage with its chain. */
    private static final int HALF_WRAPPED = 17;

    /** What the chains of a page paint: how many pixels in each column. */
    private static int[] columns(int open, long millis) {
        int[] columns = new int[Backdrop.WIDTH];
        StageRow.drawChains((left, top, right, bottom, color) -> {
            for (int x = left; x < right; x++) {
                columns[x] += bottom - top;
            }
        }, 0, 0, open, millis);
        return columns;
    }

    private static int painted(int[] columns, int from, int to) {
        int sum = 0;
        for (int x = from; x < to; x++) {
            sum += columns[x];
        }
        return sum;
    }

    @Test
    void thereIsAPlaceForEveryStageOfTheBook() {
        assertEquals(EnergyPage.nodes(Set.of()).size(), StageRow.STAGES);
        for (int open = 0; open <= StageRow.STAGES; open++) {
            assertTrue(StageRow.x(0, open) - HALF_WRAPPED > 0 && StageRow.x(StageRow.STAGES - 1, open) + HALF_WRAPPED < Backdrop.WIDTH);
            for (int stage = 1; stage < StageRow.STAGES; stage++) {
                int apart = StageRow.x(stage, open) - StageRow.x(stage - 1, open);
                assertTrue(apart >= 2 * HALF_WRAPPED, "stage " + stage + " with open " + open);
            }
        }
    }

    @Test
    void openStagesStandCloserThanClosedOnes() {
        for (int open = 2; open < StageRow.STAGES; open++) {
            int between = StageRow.x(1, open) - StageRow.x(0, open);
            for (int stage = open; stage < StageRow.STAGES; stage++) {
                assertTrue(StageRow.x(stage, open) - StageRow.x(stage - 1, open) > between, "stage " + stage + " with open " + open);
            }
        }
    }

    @Test
    void anOpenStageStandsStillAndAClosedOneDrifts() {
        boolean moved = false;
        for (long millis = 0; millis < 6000; millis += 50) {
            assertEquals(StageRow.Y, StageRow.y(1, 2, millis));
            assertTrue(Math.abs(StageRow.y(2, 2, millis) - StageRow.Y) <= 7);
            moved |= StageRow.y(2, 2, millis) != StageRow.y(2, 2, 0);
        }
        assertTrue(moved);
    }

    @Test
    void theChainGoesRoundEveryOpenStage() {
        for (int stage = 0; stage < 3; stage++) {
            int middle = StageRow.x(stage, 3);
            for (int x = middle - HALF_WRAPPED + 3; x <= middle + HALF_WRAPPED - 3; x++) {
                assertTrue(columns(3, 0)[x] > 0, "a gap at " + x);
            }
        }
    }

    @Test
    void theReachingChainStopsBeforeTheNextStageAndNoClosedOneHasAChain() {
        for (int open = 1; open < StageRow.STAGES; open++) {
            for (long millis = 0; millis < 3000; millis += 100) {
                int[] columns = columns(open, millis);
                int last = StageRow.x(open - 1, open);
                assertTrue(painted(columns, last + HALF_WRAPPED, last + HALF_WRAPPED + 10) > 0, "no chain begins");
                assertEquals(0, painted(columns, StageRow.x(open, open) - HALF_PANE, Backdrop.WIDTH), "it arrives, with open " + open);
            }
        }
    }

    @Test
    void withNoStageOrWithAllOfThemNothingReachesOut() {
        assertEquals(0, painted(columns(0, 0), 0, Backdrop.WIDTH));
        assertEquals(0, painted(columns(StageRow.STAGES, 0), StageRow.x(StageRow.STAGES - 1, StageRow.STAGES) + HALF_WRAPPED, Backdrop.WIDTH));
    }
}
