package com.sorcery.epicfightsorcery.cemoves;

/**
 * When a raised guard parries: the clock of one player's parry window. {@link CeGuardSkill} asks
 * it twice, when the guard goes up and when a hit reaches the guard.
 * <p>
 * It follows Epic Fight's own Parrying skill ({@code skill/guard/ParryingSkill.java}): the first
 * moment of a block is the window, one raise parries one hit, and a parry lets the next press
 * open a window at once. Two rules are stricter:
 * <ul>
 *   <li>Epic Fight counts the pause between two windows from the last window, so tapping the
 *       button without a break parries about half of the time. Here the pause is counted from the
 *       last press, so of a series of taps only the first can parry (or the first after a parry).</li>
 *   <li>While the button stays down, Epic Fight raises the guard again by itself after a punch, a
 *       stagger or a dash, and that counts as a new block. Here only a new press opens a window;
 *       otherwise holding the button and punching would parry without any timing.</li>
 * </ul>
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
        /** The button was pressed again too soon after the last time, so the block had no window. */
        TAPPED,
        /** The guard came up again by itself while the button stayed down. */
        KEPT_HELD,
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

    private enum Window { NONE, OPEN, TAPPED, KEPT_HELD, USED }

    /** The last raise. Only means something while {@link #window} is not NONE. */
    private long raisedAt;
    /** The last press of the button that raised the guard. Only means something while {@link #waiting}. */
    private long pressedAt;
    /** A press has started a pause, and no parry has ended it. */
    private boolean waiting;
    private Window window = Window.NONE;
    /** What the client said about the next raise. Used up by it. */
    private boolean announcedPress;

    /** The client says whether the button was pressed for the block it asks for next. */
    public void announce(boolean newPress) {
        announcedPress = newPress;
    }

    /** Has the client said that the button was pressed for the block it asks for? */
    public boolean isPressed() {
        return announcedPress;
    }

    /** The guard goes up, and it is a new press only if the client said so for this block. */
    public boolean raisedAsAnnounced(long now, int restTicks) {
        boolean newPress = announcedPress;
        announcedPress = false;
        return raised(now, restTicks, newPress);
    }

    /**
     * The guard goes up.
     *
     * @param restTicks how long after the last press a new one opens a window again
     * @param newPress  the button was pressed for this block; false when it only stayed down
     * @return true when this raise opened a window
     */
    public boolean raised(long now, int restTicks, boolean newPress) {
        raisedAt = now;
        if (!newPress) {
            window = Window.KEPT_HELD;
            return false;
        }
        boolean rested = restLeft(now, restTicks) == 0;
        pressedAt = now;
        waiting = true;
        window = rested ? Window.OPEN : Window.TAPPED;
        return rested;
    }

    /** A hit the guard could parry has arrived. A parry uses the window up. */
    public Result hit(long now, int windowTicks) {
        Result result = look(now, windowTicks);
        if (result.parried()) {
            window = Window.USED;
            waiting = false;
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
            case KEPT_HELD -> new Result(Verdict.KEPT_HELD, held, 0);
            case USED -> new Result(Verdict.ALREADY_PARRIED, held, 0);
            default -> held < windowTicks
                ? new Result(Verdict.PARRIED, held, 0)
                : new Result(Verdict.RAISED_TOO_EARLY, held, held - windowTicks);
        };
    }

    /** Ticks until a new press opens a window again; 0 when it would open one now. */
    public int restLeft(long now, int restTicks) {
        // A last press "in the future" is from another clock.
        if (!waiting || now < pressedAt) {
            return 0;
        }
        return (int) Math.max(0L, restTicks - (now - pressedAt));
    }
}
