package com.sorcery.epicfightsorcery.ce;

/**
 * The wind-up of the stance a Sorcerer takes on entering battle mode (asked for by the author
 * after the play-test of milestone M2): for a moment the Sorcerer is slowed almost to a
 * standstill, and only then the Buffer gets its charge. That moment of being an easy target is
 * the price.
 * <p>
 * One of these belongs to each player, on the server. It is pure Java and knows nothing of
 * Minecraft: {@link BufferCharge} tells it how much health the player has, once a tick, does
 * what the answer says, and slows the player while {@link #isActive} is true.
 * <p>
 * The rules:
 * <ul>
 *   <li>the stance is taken with {@link #begin} and takes a set number of ticks;</li>
 *   <li>losing health cancels it;</li>
 *   <li>a cancelled or completed stance does nothing more until it is taken again, and it may
 *       be taken again as often as the player likes.</li>
 * </ul>
 */
public final class StanceWindup {

    /** What one tick came to. */
    public enum Step {
        /** No stance is being taken. */
        IDLE,
        /** The stance is held and the time is running. */
        WINDING,
        /** This tick completed the stance. It is answered once per stance. */
        DONE,
        /** This tick cancelled the stance: the player was hit. */
        CANCELLED
    }

    private boolean active;
    private int ticks;
    private float lastHealth;

    /** The player takes the stance, with this much health. Starts the time from zero. */
    public void begin(float health) {
        active = true;
        ticks = 0;
        lastHealth = health;
    }

    /** The player gave the stance up, for example by leaving battle mode. */
    public void cancel() {
        active = false;
    }

    /** True from {@link #begin} until the stance is completed or cancelled. */
    public boolean isActive() {
        return active;
    }

    /**
     * How far the wind-up has come, from 0 (just taken, or no stance) to 1 (about to complete).
     * For whoever draws the stance.
     */
    public float progress(int windupTicks) {
        if (!active || windupTicks <= 0) {
            return 0.0F;
        }
        return Math.min(1.0F, ticks / (float) windupTicks);
    }

    /**
     * One game tick.
     *
     * @param health      the player's health now; less than a tick ago means they were hit
     * @param windupTicks how long the stance takes, in ticks
     */
    public Step tick(float health, int windupTicks) {
        if (!active) {
            return Step.IDLE;
        }
        boolean hit = health < lastHealth;
        lastHealth = health;
        if (hit) {
            active = false;
            return Step.CANCELLED;
        }
        ticks++;
        if (ticks >= windupTicks) {
            active = false;
            return Step.DONE;
        }
        return Step.WINDING;
    }
}
