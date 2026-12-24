package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Holding and dragging on the arranging screen, the same for an element, a window and the list. */
class MouseGripTest {

    @Test
    void aClickWithASmallShakeIsNoDrag() {
        MouseGrip grip = new MouseGrip(100.0, 50.0, 90, 40);
        assertFalse(grip.moveTo(101.5, 48.5));
        assertFalse(grip.isDragging());
        assertTrue(grip.moveTo(102.0, 50.0));
        // Back at the start it is still a drag: the element has to follow back too.
        assertTrue(grip.moveTo(100.0, 50.0));
        assertTrue(grip.isDragging());
    }

    @Test
    void whatIsHeldKeepsThePointUnderTheMouse() {
        MouseGrip grip = new MouseGrip(100.5, 50.25, 90, 40);
        assertEquals(90, grip.left(100.5));
        assertEquals(40, grip.top(50.25));
        assertEquals(110, grip.left(120.5));
        assertEquals(0, grip.top(10.25));
    }
}
