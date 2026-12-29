package com.sorcery.epicfightsorcery.combat.hitstop;

/**
 * The time of one hold on a client: first the picture stands still, then it catches up with the
 * game. Plain Java with no Minecraft import, proven by {@code HoldTimelineTest}.
 * <p>
 * All times are in game ticks with a fraction (1 tick = 1/20 of a second), because a picture is
 * drawn between two ticks. The end is known from the start and nothing has to arrive for it to
 * come, so a hold cannot last forever, whatever happens to the entity or the connection.
 */
public final class HoldTimeline {
    private static final float TICKS_PER_SECOND = 20.0F;

    private final double start;
    private float holdTicks;
    /** The longest hold any hit asked for so far. Not always {@link #holdTicks}, see {@link #alsoHold}. */
    private float heaviestTicks;

    public HoldTimeline(double start, float holdSeconds) {
        this.start = start;
        this.holdTicks = Math.max(0.0F, holdSeconds) * TICKS_PER_SECOND;
        this.heaviestTicks = holdTicks;
    }

    /**
     * Another hit asked for a hold while this one stands. A heavier hit gets its full length
     * from now on. One that is not heavier changes nothing: a flurry of light hits must not add
     * up to a long stop.
     */
    public void alsoHold(double now, float holdSeconds) {
        float asked = holdSeconds * TICKS_PER_SECOND;
        if (asked > heaviestTicks) {
            heaviestTicks = asked;
            holdTicks = (float) (now - start) + asked;
        }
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

    /** How far a body that shudders is from its held place now, in blocks. */
    public float shudder(double now) {
        return HitStopRules.shudder((float) (now - start) / TICKS_PER_SECOND, holdTicks / TICKS_PER_SECOND);
    }

    private float catchUpTicks() {
        return HitStopRules.catchUpSeconds(holdTicks / TICKS_PER_SECOND) * TICKS_PER_SECOND;
    }
}
