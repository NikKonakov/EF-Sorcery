package com.sorcery.epicfightsorcery.special;

/**
 * The jump key of a style whose special begins out of the crouch: Mahito's stomp (the author, Dec 25: only while he
 * crouches, stands still and holds the jump key). The key belongs to the move from the press until it is let go, so no
 * ordinary jump comes out of it, neither after a short press nor when the move is over and the key still down.
 * <p>
 * Kept by the player's own client ({@code client/CrouchJumpKey}), once a tick. The server is only told of a press and of
 * letting go, and decides by itself ({@link SpecialMoves#jumpKey}).
 * <p>
 * Plain Java without a Minecraft import.
 */
public final class CrouchJump {

    /** What the server has to be told now. */
    public enum Tell { NOTHING, PRESSED, LET_GO }

    private boolean wasDown;
    private boolean ours;
    private boolean told;

    /**
     * @param down  the jump key is held
     * @param ready he crouches, stands still, and his style has such a move
     * @param free  nothing he does keeps the move from beginning. Until then a key that is held waits
     */
    public Tell tick(boolean down, boolean ready, boolean free) {
        if (!down) {
            boolean over = told;
            wasDown = false;
            ours = false;
            told = false;
            return over ? Tell.LET_GO : Tell.NOTHING;
        }
        ours |= ready && !wasDown;
        wasDown = true;
        if (ours && !told && ready && free) {
            told = true;
            return Tell.PRESSED;
        }
        return Tell.NOTHING;
    }

    /** The key is the move's now, and nothing else may read it. Ask it before {@link #tick} as well: letting go ends it. */
    public boolean isOurs() {
        return ours;
    }
}
