package com.sorcery.epicfightsorcery.technique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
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
}
