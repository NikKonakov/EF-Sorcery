package com.sorcery.epicfightsorcery.fx;

/**
 * A client's memory of one player's Focus effects, built from the packets the server sent
 * ({@link FocusFxPayload}). The effect code asks it every tick: is this player charging, holding
 * a full Focus, winding the stance up, and how far along?
 * <p>
 * No Minecraft types, so it is unit tested without the game.
 */
public final class FocusFxState {

    private int lastSequence;

    private FocusFxTracker.Charge charge = FocusFxTracker.Charge.IDLE;
    private long chargeTick;
    private int chargeDurationTicks;

    private boolean stance;
    private long stanceTick;
    private int stanceDurationTicks;

    private float focus;

    /**
     * Takes one packet in.
     *
     * @return false when the packet is older than one already taken in (it is then ignored)
     */
    public boolean accept(FocusFxPhase phase, int sequence, long tick, int durationTicks, float focusNow) {
        if (sequence <= lastSequence) {
            return false;
        }
        lastSequence = sequence;
        focus = focusNow;
        switch (phase) {
            case CHARGE_START -> setCharge(FocusFxTracker.Charge.CHARGING, tick, durationTicks);
            case CHARGE_FULL, CHARGE_HOLD -> setCharge(FocusFxTracker.Charge.FULL, tick, durationTicks);
            case CHARGE_END -> setCharge(FocusFxTracker.Charge.IDLE, tick, 0);
            case STANCE_START -> {
                stance = true;
                stanceTick = tick;
                stanceDurationTicks = Math.max(0, durationTicks);
            }
            case STANCE_DONE, STANCE_CANCELLED -> stance = false;
            default -> { }
        }
        return true;
    }

    private void setCharge(FocusFxTracker.Charge now, long tick, int durationTicks) {
        charge = now;
        chargeTick = tick;
        chargeDurationTicks = Math.max(0, durationTicks);
    }

    /** What the Charge key is doing. */
    public FocusFxTracker.Charge charge() {
        return charge;
    }

    /** The game time at which the current charge phase began. */
    public long chargeTick() {
        return chargeTick;
    }

    /** How long the server expected the charge to take from its start, 0 when not known. */
    public int chargeDurationTicks() {
        return chargeDurationTicks;
    }

    /** True while the stance's wind-up runs. */
    public boolean stanceActive() {
        return stance;
    }

    /** The game time at which the wind-up began. */
    public long stanceTick() {
        return stanceTick;
    }

    public int stanceDurationTicks() {
        return stanceDurationTicks;
    }

    /** How far the wind-up has come at {@code gameTime}, from 0 to 1; 0 when no stance is being taken. */
    public float stanceProgress(long gameTime) {
        if (!stance) {
            return 0.0F;
        }
        if (stanceDurationTicks <= 0) {
            return 1.0F;
        }
        float done = (gameTime - stanceTick) / (float) stanceDurationTicks;
        return Math.max(0.0F, Math.min(1.0F, done));
    }

    /**
     * True when the wind-up should have ended long ago at {@code gameTime} but no packet said
     * so. That cannot happen in a normal game; it is a guard against an aura that never stops.
     */
    public boolean stanceOverdue(long gameTime, int graceTicks) {
        return stance && gameTime - stanceTick > (long) stanceDurationTicks + graceTicks;
    }

    /** Drops a stance that is {@link #stanceOverdue}. */
    public void dropStance() {
        stance = false;
    }

    /** The Focus, 0 to 1, at the moment of the last packet. */
    public float focus() {
        return focus;
    }

    /** True when there is nothing to draw: not charging and not in the stance. */
    public boolean isIdle() {
        return charge == FocusFxTracker.Charge.IDLE && !stance;
    }
}
