package com.sorcery.epicfightsorcery.cemoves;

/**
 * When a raised guard parries: the clock of one player's parry window. {@link CeGuardSkill} asks
 * it twice, when the guard goes up and when a hit reaches the guard.
 * <p>
 * It follows Epic Fight's own Parrying skill ({@code skill/guard/ParryingSkill.java}): the first
 * moment of a block is the window, one raise parries one hit, and a parry lets the next raise
 * open a window at once. One rule is stricter. Epic Fight counts the pause between two windows
 * from the last window, so tapping the button without a break parries about half of the time.
 * Here the pause is counted from the last raise, so tapping never parries.
 * <p>
 * Plain Java with no game classes, so {@code ParryTimerTest} can prove every rule. Times are the
 * level's game time in ticks (20 ticks are one second). One object per player, kept in
 * {@code SorceryAttachments.PARRY_TIMER} and never saved.
 */
public final class ParryTimer {

    /** What a hit on the raised guard is. */
    public enum Verdict {
        /** The hit came inside the window. */
        PARRIED,
        /** The guard was already up for longer than the window. */
        RAISED_TOO_EARLY,
        /** The guard was raised again too soon after the last time, so it had no window. */
        TAPPED,
        /** This raise has already parried a hit. */
        ALREADY_PARRIED,
        /** The guard was never raised, or the parry is switched off in the config. */
        NO_WINDOW
    }

    /**
     * The answer to one hit.
     *
     * @param verdict    what the hit is
     * @param ticksHeld  how long the guard had been up when the hit came
     * @param ticksLate  how long the window had been closed; 0 unless the guard was raised too early
     */
    public record Result(Verdict verdict, int ticksHeld, int ticksLate) {
        public boolean parried() {
            return verdict == Verdict.PARRIED;
        }
    }

    private enum Window { NONE, OPEN, TAPPED, USED }

    /** The last raise. Only means something while {@link #window} is not NONE. */
    private long raisedAt;
    private Window window = Window.NONE;

    /**
     * The guard goes up.
     *
     * @param restTicks how long after the last raise a new one opens a window again
     * @return true when this raise opened a window
     */
    public boolean raised(long now, int restTicks) {
        // After a parry there is no pause. A last raise "in the future" is from another clock.
        boolean rested = window == Window.NONE || window == Window.USED || now < raisedAt || now - raisedAt >= restTicks;
        raisedAt = now;
        window = rested ? Window.OPEN : Window.TAPPED;
        return rested;
    }

    /** A hit the guard could parry has arrived. A parry uses the window up. */
    public Result hit(long now, int windowTicks) {
        Result result = look(now, windowTicks);
        if (result.parried()) {
            window = Window.USED;
        }
        return result;
    }

    /** What a hit would be right now, without using anything up. For the test panel. */
    public Result look(long now, int windowTicks) {
        if (window == Window.NONE || windowTicks <= 0 || now < raisedAt) {
            return new Result(Verdict.NO_WINDOW, 0, 0);
        }
        int held = (int) Math.min(Integer.MAX_VALUE, now - raisedAt);
        return switch (window) {
            case TAPPED -> new Result(Verdict.TAPPED, held, 0);
            case USED -> new Result(Verdict.ALREADY_PARRIED, held, 0);
            default -> held < windowTicks
                ? new Result(Verdict.PARRIED, held, 0)
                : new Result(Verdict.RAISED_TOO_EARLY, held, held - windowTicks);
        };
    }

    /** Ticks until a new raise opens a window again; 0 when it would open one now. */
    public int restLeft(long now, int restTicks) {
        if (window == Window.NONE || window == Window.USED || now < raisedAt) {
            return 0;
        }
        return (int) Math.max(0L, restTicks - (now - raisedAt));
    }
}
