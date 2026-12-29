package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.Untouchable.State;
import org.junit.jupiter.api.Test;

/** When nothing gets at him in the second part of a special. The last blow of the clip has its window until 1.0 s. */
class UntouchableTest {

    private static final float LAST_BLOW = 1.0F;
    private static final State NOTHING_YET = new State(0, 0, false, false);
    private static final State ONE_LANDED = new State(1, 0, false, false);

    @Test
    void aClipThatIsASecondPartHoldsFromItsFirstPictureToItsLastBlow() {
        assertTrue(Untouchable.ALL_OF_IT.holdsAt(0.0F, LAST_BLOW, NOTHING_YET));
        assertTrue(Untouchable.ALL_OF_IT.holdsAt(0.99F, LAST_BLOW, ONE_LANDED));
        assertFalse(Untouchable.ALL_OF_IT.holdsAt(1.0F, LAST_BLOW, NOTHING_YET), "it has gone past");
        assertFalse(Untouchable.ALL_OF_IT.holdsAt(0.9F, LAST_BLOW, new State(1, 0, true, false)), "it has landed");
        assertFalse(Untouchable.ALL_OF_IT.holdsAt(-1.0F, LAST_BLOW, NOTHING_YET), "another clip plays");
    }

    @Test
    void severalBlowsInOneClipHoldFromTheFirstThatLands() {
        assertFalse(Untouchable.AFTER_ITS_FIRST_BLOW.holdsAt(0.5F, LAST_BLOW, NOTHING_YET));
        assertTrue(Untouchable.AFTER_ITS_FIRST_BLOW.holdsAt(0.5F, LAST_BLOW, ONE_LANDED));
        assertFalse(Untouchable.AFTER_ITS_FIRST_BLOW.holdsAt(0.9F, LAST_BLOW, new State(8, 0, true, false)));
    }

    @Test
    void whoStandsOnTheEnemyIsSafeUntilTheNextClip() {
        assertFalse(Untouchable.UNTIL_THE_NEXT_CLIP.holdsAt(0.2F, LAST_BLOW, NOTHING_YET));
        assertTrue(Untouchable.UNTIL_THE_NEXT_CLIP.holdsAt(1.6F, LAST_BLOW, new State(1, 0, true, false)));
        // The elbow after it, and the same elbow out of a plain fall.
        assertTrue(Untouchable.WHEN_THE_PART_BEFORE_HIT.holdsAt(0.2F, LAST_BLOW, new State(0, 1, false, false)));
        assertFalse(Untouchable.WHEN_THE_PART_BEFORE_HIT.holdsAt(0.2F, LAST_BLOW, NOTHING_YET));
    }

    @Test
    void afterAShortBlockItTakesAnEnemyInFront() {
        Untouchable blows = Untouchable.withSomebodyThereFrom(0.5F);
        assertFalse(blows.holdsAt(0.49F, LAST_BLOW, new State(0, 0, false, true)));
        assertTrue(blows.holdsAt(0.5F, LAST_BLOW, new State(0, 0, false, true)));
        assertFalse(blows.holdsAt(0.6F, LAST_BLOW, NOTHING_YET));
    }
}
