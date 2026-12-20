package com.sorcery.epicfightsorcery.ce;

/**
 * The wind-up of the stance a Sorcerer takes on entering battle mode (asked for by the author
 * after the play-test of milestone M2): the Sorcerer has to stand still for a moment, and only
 * then the Buffer gets its charge. Standing still is the price.
 * <p>
 * One of these belongs to each player, on the server. It is pure Java and knows nothing of
 * Minecraft: {@link BufferCharge} tells it where the player stands and how much health they
 * have, once a tick, and does what the answer says.
 * <p>
 * The rules:
 * <ul>
 *   <li>the stance is taken with {@link #begin} and takes a set number of ticks;</li>
 *   <li>walking away from the spot, or losing health, cancels it;</li>
 *   <li>a cancelled or completed stance does nothing more until it is taken again, and it may
 *       be taken again as often as the player likes.</li>
 * </ul>
 */
public final class StanceWindup {

    /** What one tick came to. */
    public enum Step {
        /** No stance is being taken. */
        IDLE,
        /** The player stands still and the time is running. */
        WINDING,
        /** This tick completed the stance. It is answered once per stance. */
        DONE,
        /** This tick cancelled the stance: the player moved or was hit. */
        CANCELLED
    }

    private boolean active;
    private int ticks;
    private double startX;
    private double startZ;
    private float lastHealth;

    /** The player takes the stance at this spot, with this much health. Starts the time from zero. */
    public void begin(double x, double z, float health) {
        active = true;
        ticks = 0;
        startX = x;
        startZ = z;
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
     * @param x           where the player stands now
     * @param z           (height does not count: a player on a moving platform or a slab stands still)
     * @param health      the player's health now; less than a tick ago means they were hit
     * @param windupTicks how long the stance takes, in ticks
     * @param maxDrift    how far from the starting spot still counts as standing still, in blocks
     */
    public Step tick(double x, double z, float health, int windupTicks, double maxDrift) {
        if (!active) {
            return Step.IDLE;
        }
        double dx = x - startX;
        double dz = z - startZ;
        // Squared distance against the squared limit avoids a square root.
        boolean moved = dx * dx + dz * dz > maxDrift * maxDrift;
        boolean hit = health < lastHealth;
        lastHealth = health;
        if (moved || hit) {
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
