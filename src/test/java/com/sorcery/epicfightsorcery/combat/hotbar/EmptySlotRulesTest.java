package com.sorcery.epicfightsorcery.combat.hotbar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlotRules.Turn;
import org.junit.jupiter.api.Test;

/** When the empty slot counts as chosen, and where the mouse wheel goes. */
class EmptySlotRulesTest {

    private static final int SLOTS = 9;
    /** As Minecraft hands the wheel on: towards the player goes one slot to the right. */
    private static final double RIGHT = -1.0;
    private static final double LEFT = 1.0;

    @Test
    void itIsChosenOnlyWhileTheSlotBesideItStaysSelected() {
        assertTrue(EmptySlotRules.isChosen(0, 0));
        assertTrue(EmptySlotRules.isChosen(8, 8));
        assertFalse(EmptySlotRules.isChosen(4, 5), "another slot was selected");
        assertFalse(EmptySlotRules.isChosen(EmptySlotRules.NOT_CHOSEN, 0));
        assertFalse(EmptySlotRules.isChosen(EmptySlotRules.NOT_CHOSEN, EmptySlotRules.NOT_CHOSEN), "no slot is not the empty slot");
    }

    @Test
    void theWheelGoesThroughAllTenPlacesInBothDirections() {
        for (double direction : new double[] {RIGHT, LEFT}) {
            int step = direction == RIGHT ? 1 : -1;
            // Place 9 is the empty slot.
            int place = 4;
            for (int turned = 0; turned < 30; turned++) {
                int before = place;
                place = turnOnce(place, direction);
                assertEquals(Math.floorMod(before + step, SLOTS + 1), place);
            }
        }
    }

    /** One turn, with Minecraft's own step where the rule leaves it to the game. */
    private static int turnOnce(int place, double direction) {
        boolean chosen = place == SLOTS;
        // While the empty slot is chosen, some slot is selected beside it; which one must not matter.
        int selected = chosen ? 3 : place;
        return switch (EmptySlotRules.turn(chosen, selected, direction, SLOTS)) {
            case TO_EMPTY -> SLOTS;
            case TO_FIRST -> 0;
            case TO_LAST -> SLOTS - 1;
            case LEFT_TO_THE_GAME -> Math.floorMod(selected - (int) Math.signum(direction), SLOTS);
        };
    }

    @Test
    void aWheelThatDoesNotTurnChangesNothing() {
        for (boolean chosen : new boolean[] {true, false}) {
            assertEquals(Turn.LEFT_TO_THE_GAME, EmptySlotRules.turn(chosen, 8, 0.0, SLOTS));
            assertEquals(Turn.LEFT_TO_THE_GAME, EmptySlotRules.turn(chosen, 0, Double.NaN, SLOTS));
        }
    }

    /** Several notches at once, or a small turn of a touchpad, are one step for Minecraft too. */
    @Test
    void onlyTheDirectionOfTheTurnCounts() {
        assertEquals(Turn.TO_EMPTY, EmptySlotRules.turn(false, 8, -3.0, SLOTS));
        assertEquals(Turn.TO_EMPTY, EmptySlotRules.turn(false, 0, 0.2, SLOTS));
    }
}
