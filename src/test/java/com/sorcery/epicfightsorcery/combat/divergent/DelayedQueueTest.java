package com.sorcery.epicfightsorcery.combat.divergent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The waiting list behind the delayed second impact (roadmap step 3.2). Plain Java, no Minecraft. */
class DelayedQueueTest {

    @Test
    void nothingIsDueBeforeItsTime() {
        DelayedQueue<String> queue = new DelayedQueue<>();
        queue.add("impact", 106L);
        assertEquals(List.of(), queue.takeDue(105L));
        assertFalse(queue.isEmpty());
    }

    @Test
    void anEntryIsHandedOutOnceWhenItsTimeHasCome() {
        DelayedQueue<String> queue = new DelayedQueue<>();
        queue.add("impact", 106L);
        assertEquals(List.of("impact"), queue.takeDue(106L));
        assertEquals(List.of(), queue.takeDue(107L));
        assertTrue(queue.isEmpty());
    }

    @Test
    void aMissedTickDoesNotLoseAnEntry() {
        // If the server skips a tick the entry is still handed out on the next one.
        DelayedQueue<String> queue = new DelayedQueue<>();
        queue.add("impact", 106L);
        assertEquals(List.of("impact"), queue.takeDue(110L));
    }

    @Test
    void entriesComeOutInTheOrderTheyWentIn() {
        DelayedQueue<String> queue = new DelayedQueue<>();
        queue.add("first", 100L);
        queue.add("later", 200L);
        queue.add("second", 100L);
        assertEquals(List.of("first", "second"), queue.takeDue(150L));
        assertEquals(1, queue.size());
        assertEquals(List.of("later"), queue.takeDue(200L));
    }

    @Test
    void theNextDueTimeIsTheEarliestOne() {
        DelayedQueue<String> queue = new DelayedQueue<>();
        assertEquals(-1L, queue.nextDue());
        queue.add("second", 120L);
        queue.add("first", 106L);
        assertEquals(106L, queue.nextDue());
        queue.takeDue(106L);
        assertEquals(120L, queue.nextDue());
        queue.takeDue(120L);
        assertEquals(-1L, queue.nextDue());
    }

    @Test
    void entriesThatAreCalledOffLeaveTheListWhateverTheirTime() {
        DelayedQueue<String> queue = new DelayedQueue<>();
        queue.add("here", 100L);
        queue.add("there", 200L);
        queue.add("here", 300L);
        assertEquals(2, queue.removeIf("here"::equals));
        assertEquals(1, queue.size());
        assertEquals(List.of("there"), queue.takeDue(1000L));
        assertEquals(0, queue.removeIf(item -> true));
    }

    @Test
    void oneEntryCanBeTakenBeforeItsTime() {
        DelayedQueue<String> queue = new DelayedQueue<>();
        queue.add("first impact", 120L);
        queue.add("second impact", 130L);
        queue.add("second impact", 140L);
        assertEquals(Optional.of("second impact"), queue.takeFirst("second impact"::equals));
        assertEquals(2, queue.size(), "only the oldest one that fits is taken");
        assertEquals(Optional.empty(), queue.takeFirst("no such impact"::equals));
        assertEquals(List.of("first impact", "second impact"), queue.takeDue(1000L), "the others still come at their time");
    }

    @Test
    void whoseClockStandsComesLaterAndKeepsItsPlace() {
        DelayedQueue<String> queue = new DelayedQueue<>();
        queue.add("held", 104L);
        queue.add("free", 105L);
        queue.add("held", 107L);
        for (long now = 100L; now < 128L; now++) {
            queue.postpone("held"::equals, 1L);
            assertEquals(now == 105L ? List.of("free") : List.of(), queue.takeDue(now));
        }
        assertEquals(List.of(), queue.takeDue(131L));
        assertEquals(List.of("held"), queue.takeDue(132L));
        assertEquals(List.of(), queue.takeDue(134L));
        assertEquals(List.of("held"), queue.takeDue(135L));
    }
}
