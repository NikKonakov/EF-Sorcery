package com.sorcery.epicfightsorcery.hitstop;

/**
 * The time of one hold on a client: first the picture stands still, then it catches up with the
 * game. Plain Java with no Minecraft import, proven by {@code HoldTimelineTest}.
 * <p>
 * All times are in game ticks with a fraction (1 tick = 1/20 of a second), because a picture is
 * drawn between two ticks. The end is fixed when the hold starts, so a hold cannot last forever,
 * whatever happens to the entity or the connection.
 */
public final class HoldTimeline {
    private static final float TICKS_PER_SECOND = 20.0F;

    private final double start;
    private float holdTicks;

    public HoldTimeline(double start, float holdSeconds) {
        this.start = start;
        this.holdTicks = Math.max(0.0F, holdSeconds) * TICKS_PER_SECOND;
    }

    /**
     * Another hit asked for a hold while this one stands. The longer one counts, measured from
     * the start of this one. Holds are never added up: a swing through five mobs must not hold
     * five times as long as a swing through one.
     */
    public void alsoHold(float holdSeconds) {
        holdTicks = Math.max(holdTicks, holdSeconds * TICKS_PER_SECOND);
    }

    /** True while the picture stands still. */
    public boolean isHolding(double now) {
        return now < start + holdTicks;
    }

    /** True once the picture is where the game is again and the hold can be forgotten. */
    public boolean isOver(double now) {
        return now >= start + holdTicks + catchUpTicks();
    }

    /**
     * How much of the picture is the held one: 1 while it stands still, then falling to 0. It
     * falls fast at first and gently at the end, so the release looks like a snap and still
     * joins the running animation without a jerk.
     */
    public float heldShare(double now) {
        if (isHolding(now)) {
            return 1.0F;
        }
        if (isOver(now)) {
            return 0.0F;
        }
        float left = 1.0F - (float) (now - start - holdTicks) / catchUpTicks();
        return left * left;
    }

    private float catchUpTicks() {
        return HitStopRules.catchUpSeconds(holdTicks / TICKS_PER_SECOND) * TICKS_PER_SECOND;
    }
}
