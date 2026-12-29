package com.sorcery.epicfightsorcery.combat.rules;

/**
 * What one rule that counts a swing once remembers of one player ({@link OncePerSwing}): has it happened in the swing that runs, and when did it
 * happen last?
 * <p>
 * Both are needed. A swing often meets the second enemy a tick after the first, so the tick alone is not enough. And outside Epic Fight's battle
 * mode there are no swings, so there the tick is all there is.
 * <p>
 * Plain Java without a Minecraft import.
 */
final class SwingMemory {

    private static final long NEVER = Long.MIN_VALUE;

    private boolean inThisSwing;
    private long at = NEVER;

    /** It happens now. @param swinging a clip with a blow in it is playing for him */
    void done(long now, boolean swinging) {
        this.at = now;
        this.inThisSwing = swinging;
    }

    /** The hit window has closed, or it is taken back: from the next tick on it may happen again. In this tick it is still the same blow. */
    void fromTheNextTickOn() {
        this.inThisSwing = false;
    }

    /** A tick has gone by that the clock does not know of, and the swing runs on. */
    void aTickPasses() {
        this.at = NEVER;
    }

    /** Has it happened in this tick, or in the swing that runs? */
    boolean isDone(long now, boolean swinging) {
        return wasDoneAt(now) || isDoneInSwing(swinging);
    }

    boolean isDoneInSwing(boolean swinging) {
        return this.inThisSwing && swinging;
    }

    boolean wasDoneAt(long gameTime) {
        return this.at != NEVER && this.at == gameTime;
    }
}
