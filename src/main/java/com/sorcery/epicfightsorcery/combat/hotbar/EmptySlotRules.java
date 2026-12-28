package com.sorcery.epicfightsorcery.combat.hotbar;

/**
 * The empty hotbar slot as plain rules: when it counts as chosen, and where the mouse wheel leads.
 * Plain Java, proven by {@code EmptySlotRulesTest}.
 */
public final class EmptySlotRules {
    private EmptySlotRules() {}

    /** In place of the number of a hotbar slot: the empty slot is not chosen. */
    public static final int NOT_CHOSEN = -1;

    /**
     * Minecraft always has one of its nine slots selected, also while the empty slot is chosen:
     * the one that was selected at that moment stands "beside" it. As soon as another one is
     * selected, by whatever way, the empty slot is no longer chosen.
     *
     * @param beside   the slot that was selected when the empty slot was chosen, or {@link #NOT_CHOSEN}
     * @param selected the slot Minecraft has selected now
     */
    public static boolean isChosen(int beside, int selected) {
        return beside != NOT_CHOSEN && beside == selected;
    }

    /** What one turn of the wheel does. */
    public enum Turn {
        /** Nothing that has to do with the empty slot. */
        LEFT_TO_THE_GAME,
        TO_EMPTY,
        TO_FIRST,
        TO_LAST
    }

    /**
     * The empty slot stands right of the last slot, and the row is a ring: after it comes the first.
     *
     * @param direction as Minecraft hands it on: above 0 goes one slot to the left, below 0 one to the right
     * @param slots     how many slots the hotbar has, 9 in Minecraft
     */
    public static Turn turn(boolean chosen, int selected, double direction, int slots) {
        if (direction == 0.0 || Double.isNaN(direction)) {
            return Turn.LEFT_TO_THE_GAME;
        }
        boolean left = direction > 0.0;
        if (chosen) {
            return left ? Turn.TO_LAST : Turn.TO_FIRST;
        }
        return selected == (left ? 0 : slots - 1) ? Turn.TO_EMPTY : Turn.LEFT_TO_THE_GAME;
    }
}
