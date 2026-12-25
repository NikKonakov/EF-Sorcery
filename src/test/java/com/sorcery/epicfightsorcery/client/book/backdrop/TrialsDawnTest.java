package com.sorcery.epicfightsorcery.client.book.backdrop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** New gold on the Trials page spreads slowly, and only new gold does. */
class TrialsDawnTest {

    private static final TrialsLight ONE_DEED = TrialsLight.of(1.0, 1.0 / 3.0, 0.0, false);
    private static final TrialsLight TWO_DEEDS = TrialsLight.of(1.0, 2.0 / 3.0, 0.0, false);
    private static final long NOW = 50_000L;
    private static final long LATER = NOW + 10_000L;

    private static TrialsDawn dawnWithOneDeed() {
        TrialsDawn dawn = new TrialsDawn();
        dawn.show(ONE_DEED, NOW);
        return dawn;
    }

    @Test
    void beforeThePageWasOpenItIsDark() {
        assertEquals(TrialsLight.NONE, new TrialsDawn().at(NOW));
    }

    @Test
    void theFirstLookShowsWhatIsDoneAtOnce() {
        assertEquals(ONE_DEED, dawnWithOneDeed().at(NOW));
    }

    @Test
    void aNewDeedSpreadsWithoutAJump() {
        TrialsDawn dawn = dawnWithOneDeed();
        dawn.show(TWO_DEEDS, LATER);
        double before = dawn.at(LATER).left();
        assertEquals(ONE_DEED.left(), before);
        for (int time = 20; time <= TrialsDawn.GROWS_FOR; time += 20) {
            double now = dawn.at(LATER + time).left();
            assertTrue(now >= before && now - before < 0.01, "a jump at " + time);
            before = now;
        }
        assertEquals(TWO_DEEDS.left(), dawn.at(LATER + TrialsDawn.GROWS_FOR).left(), 1.0E-9);
    }

    /** The page is made again whenever the player's data changes, which must not start the light again. */
    @Test
    void theSameProgressAgainChangesNothing() {
        TrialsDawn dawn = dawnWithOneDeed();
        dawn.show(TWO_DEEDS, LATER);
        TrialsLight halfway = dawn.at(LATER + 900);
        dawn.show(TrialsLight.of(1.0, 2.0 / 3.0, 0.0, false), LATER + 800);
        assertEquals(halfway, dawn.at(LATER + 900));
    }

    /** The frame begins to glow with the last deed of a branch, and it spreads like the rest. */
    @Test
    void theFrameWaitsForTheWholeBranch() {
        TrialsDawn dawn = dawnWithOneDeed();
        dawn.show(TWO_DEEDS, LATER);
        assertEquals(0.0, dawn.at(LATER + TrialsDawn.GROWS_FOR).frameLeft());
        dawn.show(TrialsLight.of(1.0, 1.0, 0.0, false), 2 * LATER);
        double halfway = dawn.at(2 * LATER + TrialsDawn.GROWS_FOR / 2).frameLeft();
        assertTrue(halfway > 0.2 && halfway < 0.8, "the frame jumps: " + halfway);
        assertEquals(1.0, dawn.at(2 * LATER + TrialsDawn.GROWS_FOR).frameLeft());
        assertEquals(0.0, dawn.at(2 * LATER + TrialsDawn.GROWS_FOR).frameRight());
    }

    @Test
    void aSecondDeedInTheMiddleGoesOnFromThere() {
        TrialsDawn dawn = dawnWithOneDeed();
        dawn.show(TWO_DEEDS, LATER);
        double halfway = dawn.at(LATER + 900).left();
        dawn.show(TrialsLight.of(1.0, 1.0, 0.0, false), LATER + 900);
        assertEquals(halfway, dawn.at(LATER + 900).left(), 1.0E-9);
    }

    /** After {@code /sorcery reset}, or in another world. */
    @Test
    void progressThatWasTakenBackIsGoneAtOnce() {
        TrialsDawn dawn = dawnWithOneDeed();
        dawn.show(TrialsLight.NONE, LATER);
        assertEquals(TrialsLight.NONE, dawn.at(LATER));
    }
}
