package com.sorcery.epicfightsorcery.energy.skills;

/**
 * Was the dodge key pressed because he is held, or before the blow came? Epic Fight repeats a press it could not
 * fulfil for eight ticks, so a dodge that came too late would otherwise turn into a break free, and take a third of
 * the bar for something the player did not ask for. Plain Java; {@code client/BreakFreeKey} tells it what happens.
 */
public final class DodgePress {

    private static final long NEVER = Long.MIN_VALUE;

    private long lastAsked = NEVER;
    private boolean downBefore;
    private boolean pressedWhileHeld;
    private boolean fresh;

    /**
     * Epic Fight asks for the dodge: for a press, or once more for the same one.
     *
     * @param tick    the player's own clock
     * @param keyDown the key is down now
     * @param held    a stun or a fall that can be broken holds him now
     * @return true when the press came in such a stun, and he is still in one
     */
    public boolean asks(long tick, boolean keyDown, boolean held) {
        // It repeats in every tick. A gap means that this is a new press, also one that was too short to be seen down.
        fresh = lastAsked == NEVER || tick < lastAsked || tick - lastAsked > 1 || keyDown && !downBefore;
        if (fresh) {
            pressedWhileHeld = held;
        }
        lastAsked = tick;
        // Asked twice in one tick it is one press.
        downBefore |= keyDown;
        return pressedWhileHeld && held;
    }

    /** Was the last question a new press and no repetition? */
    public boolean isFresh() {
        return fresh;
    }

    /** At the end of every tick. */
    public void tick(boolean keyDown) {
        downBefore = keyDown;
    }
}
