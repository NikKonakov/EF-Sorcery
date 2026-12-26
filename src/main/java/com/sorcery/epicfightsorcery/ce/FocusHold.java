package com.sorcery.epicfightsorcery.ce;

/**
 * Remembers when a player's Focus last grew. A charged Focus keeps its level for a while before
 * it starts to leak ({@code focus.holdSeconds}, asked for by the author on 2026-12-21), and that
 * while is counted from the last charge: by the Charge key, by the battle-mode stance or by a
 * command.
 * <p>
 * Plain Java with no Minecraft import, so {@code FocusHoldTest} proves it without a game.
 * {@link FocusCharge} keeps one per player. It is not saved: after a relog the hold starts again when the
 * Focus is first looked at, which only ever gives a player a little more time. A respawn starts
 * with an empty Focus, and the next charge starts a new hold.
 */
public final class FocusHold {

    /** False until the first call: nothing is known about this player's Focus yet. */
    private boolean known;

    /** The game time, in ticks, at which the Focus last grew. */
    private long chargedAt;

    /** The Focus as it was at the last look, to notice growth nobody reported. */
    private float lastFocus;

    /**
     * The Focus grew just now. Called on every tick of charging that adds something.
     *
     * @param focus the Focus after it grew, 0 to 1
     */
    public void charged(float focus, long gameTime) {
        known = true;
        chargedAt = gameTime;
        lastFocus = focus;
    }

    /**
     * How many ticks ago the Focus last grew.
     * <p>
     * It also notices growth that nobody reported with {@link #charged}: a Focus that is higher
     * than at the last look was charged in between. And if the game time is earlier than the
     * remembered moment (an operator set the clock back), the hold starts again instead of
     * lasting until the clock catches up.
     *
     * @param focus    the Focus as it is now, 0 to 1
     * @param gameTime the level's game time, in ticks
     */
    public long ticksSinceCharged(float focus, long gameTime) {
        if (!known || focus > lastFocus || gameTime < chargedAt) {
            known = true;
            chargedAt = gameTime;
        }
        lastFocus = focus;
        return gameTime - chargedAt;
    }
}
