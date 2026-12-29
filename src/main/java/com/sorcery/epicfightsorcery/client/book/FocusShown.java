package com.sorcery.epicfightsorcery.client.book;

/**
 * Whether the Moves page shows the specials with Focus: while the energy key is held, as in a fight, or after a press where
 * {@code energyKey.toggle} makes it a switch. It also counts how far the names have turned ({@link BurningWord}).
 * <p>
 * No Minecraft classes, so that it can be tested without the game.
 */
final class FocusShown {
    /** Half way through the change the old name is gone. The words below it change there, and on the way back too. */
    private static final int HALF = BurningWord.CHANGE / 2;

    private boolean isDown;
    private boolean on;
    private int change;
    private int burns;
    private int age;

    /** A held key of the keyboard presses again and again: only the first one counts. */
    void press(boolean isASwitch) {
        if (!this.isDown) {
            this.on = !isASwitch || !this.on;
        }
        this.isDown = true;
    }

    void letGo(boolean isASwitch) {
        this.isDown = false;
        if (!isASwitch) {
            this.on = false;
        }
    }

    /** The page is gone: the next one begins with the ordinary moves. */
    void stop() {
        this.on = false;
        this.change = 0;
        this.burns = 0;
    }

    /** The page is there again: a key that is still held counts, though it was pressed elsewhere. */
    void isBack(boolean isASwitch) {
        this.on |= this.isDown && !isASwitch;
    }

    void tick() {
        this.age = (this.age + 1) % BurningWord.ROUND;
        if (!this.on) {
            this.change = Math.max(0, this.change - 1);
            this.burns = 0;
        } else if (this.change < BurningWord.CHANGE) {
            this.change++;
        } else {
            this.burns = (this.burns + 1) % BurningWord.ROUND;
        }
    }

    /** 0 for the ordinary names, {@link BurningWord#CHANGE} for the burning ones. */
    int change() {
        return this.change;
    }

    /** The place in the round of the quiet fire. */
    int burns() {
        return this.burns;
    }

    /** The same round for a fire that burns whether the key is on or not. */
    int age() {
        return this.age;
    }

    /** @param still nothing moves: the names change at once */
    boolean isShown(boolean still) {
        return still ? this.on : this.change > HALF;
    }
}
