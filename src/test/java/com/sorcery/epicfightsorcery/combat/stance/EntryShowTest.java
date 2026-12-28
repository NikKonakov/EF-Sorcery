package com.sorcery.epicfightsorcery.combat.stance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The way into the stance as one client shows it. Each line of a test is one question of a tick; no game is needed. */
class EntryShowTest {

    private static final boolean ON_FEET = true;
    private static final boolean HANDS_FREE = true;
    private static final boolean PLAYS = true;
    private static final boolean WALKS = true;

    private final EntryShow show = new EntryShow();

    private void begins(int number) {
        show.look(number, ON_FEET, !WALKS);
        assertFalse(show.isOver());
        assertTrue(show.goesOn(HANDS_FREE, !PLAYS));
        assertTrue(show.goesOn(HANDS_FREE, PLAYS));
    }

    @Test
    void withoutAStanceThereIsNothingToShow() {
        assertTrue(show.isOver());
        show.look(0, ON_FEET, !WALKS);
        assertTrue(show.isOver());
    }

    @Test
    void itIsShownOnceToItsEnd() {
        begins(2);
        assertEquals(2, show.number());
        assertFalse(show.goesOn(HANDS_FREE, !PLAYS), "the clip ran out and begins again");
        show.look(2, ON_FEET, !WALKS);
        assertTrue(show.isOver(), "the stance is still on, and the clip begins again");
    }

    @Test
    void aBlowOrAJumpBreaksItOffForGood() {
        begins(1);
        show.look(1, !ON_FEET, !WALKS);
        assertTrue(show.isOver());
        show.look(1, ON_FEET, !WALKS);
        assertTrue(show.isOver(), "it came back after the blow");
    }

    @Test
    void aBlockBreaksItOffForGood() {
        begins(1);
        assertFalse(show.goesOn(!HANDS_FREE, PLAYS));
        assertTrue(show.isOver());
        assertFalse(show.goesOn(HANDS_FREE, PLAYS));
    }

    @Test
    void aStepDoesNotBreakItOffAndTakesTheLegsForGood() {
        begins(1);
        assertFalse(show.leavesHimHisLegs());
        show.look(1, ON_FEET, WALKS);
        assertTrue(show.goesOn(HANDS_FREE, PLAYS));
        show.look(1, ON_FEET, !WALKS);
        assertTrue(show.leavesHimHisLegs(), "he stands again and the clip pulls at his legs");
        assertFalse(show.goesOn(HANDS_FREE, !PLAYS));
        assertFalse(show.leavesHimHisLegs());
        show.look(0, ON_FEET, !WALKS);
        begins(1);
        assertFalse(show.leavesHimHisLegs(), "the step of the last stance counts in this one");
    }

    @Test
    void theNextStanceShowsItAgain() {
        begins(1);
        show.look(0, ON_FEET, !WALKS);
        assertTrue(show.isOver());
        begins(1);
        begins(2);
    }
}
