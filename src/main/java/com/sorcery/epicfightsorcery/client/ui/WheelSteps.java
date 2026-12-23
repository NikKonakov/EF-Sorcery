package com.sorcery.epicfightsorcery.client.ui;

/**
 * Turns the movement of the mouse wheel into whole steps. A wheel notch is 1. A touchpad or a
 * free-spinning wheel sends many small numbers; they are added up and each whole 1 is a step,
 * so one swipe is not ten steps.
 */
final class WheelSteps {
    /** Movement not yet turned into a step, and what the wheel was turned over. */
    private double rest;
    private String over;

    /**
     * Adds a movement.
     *
     * @param what what the mouse is on, for example an element's id: a rest from something else is forgotten
     * @return how many steps that makes now: above 0 away from the player, below 0 toward them
     */
    int add(String what, double turned) {
        if (!what.equals(this.over)) {
            this.over = what;
            this.rest = 0.0;
        }
        this.rest += turned;
        int steps = (int) this.rest;
        this.rest -= steps;
        return steps;
    }

    /** The mouse is on nothing the wheel works on. */
    void forget() {
        this.over = null;
    }
}
