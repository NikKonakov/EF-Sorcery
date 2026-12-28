package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.List;

/**
 * One special that has to wait before it may be used again: which one, since when, and for how long.
 * <p>
 * The specials that prolong a combo get a cooldown, each its own, so that no combo goes on for ever. It takes
 * the place of the rules "once in a series" and "a new chase has to wait". Those that wait for a blow have one since they come from
 * neutral too: nothing gets at him in their answer. Base's stance has none of its own, it shares that of Return Blow ({@link SpecialMove#strikesAs}). It starts with the move, whatever becomes of the move.
 * {@link SpecialCooldowns} keeps them in the running game, on the server and on the player's own client.
 * <p>
 * Plain Java without a Minecraft import. Time is the level's game time in ticks, which both sides know.
 *
 * @param move    the special that waits
 * @param begunAt the tick in which it was used
 * @param ticks   how long it waits, all in all
 */
public record SpecialCooldown(SpecialMove move, long begunAt, int ticks) {

    private static final float TICKS_PER_SECOND = 20.0F;

    /** What each of them starts with (the author: "let us try 12", and he thinks 20 may be fairer). */
    public static final double DEFAULT_SECONDS = 12.0;

    /** The specials that prolong a combo, and the ones that wait for a blow. All others come as often as the player finds the moment for them. */
    public static final List<SpecialMove> MOVES = List.of(SpecialMove.RETURN_BLOW, SpecialMove.LIVER_BLOW, SpecialMove.KNEE_UP, SpecialMove.SIDE_SWEEP,
        SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_ROUND, SpecialMove.CHASE_STORM, SpecialMove.COUNTER_BARRAGE, SpecialMove.BRACE_ANSWER);

    /** Does it stand and wait for the enemy's blow? */
    public static boolean waitsForABlow(SpecialMove move) {
        return move == SpecialMove.COUNTER_BARRAGE || move == SpecialMove.BRACE_ANSWER || move == SpecialMove.ANSWER_STANCE;
    }

    /** Does it have to rest after use? */
    public static boolean rests(SpecialMove move) {
        return MOVES.contains(move.strikesAs());
    }

    /**
     * While it waits, does its key give in the series what no key gives? Not one that prolongs the series: another special in its place would
     * end the series against the player's will.
     */
    static boolean leavesItsKey(SpecialMove move) {
        return waitsForABlow(move);
    }

    static int ticksOf(double seconds) {
        return (int) Math.round(seconds * TICKS_PER_SECOND);
    }

    /** The same one when the setting has changed meanwhile: it counts at once. */
    SpecialCooldown lasting(int newTicks) {
        return newTicks == ticks ? this : new SpecialCooldown(move, begunAt, newTicks);
    }

    /** A clock that was set back would let it wait for ever, so that ends it too. */
    public boolean isOver(long now) {
        return now - begunAt >= ticks || now < begunAt;
    }

    /** Seconds that are left, for the number on the icon. @param partialTick how much of the next tick has passed, 0 to 1 */
    public float secondsLeft(long now, float partialTick) {
        return isOver(now) ? 0.0F : Math.max(0.0F, (begunAt + ticks - now - partialTick) / TICKS_PER_SECOND);
    }

    /** The whole length in seconds. */
    public float seconds() {
        return ticks / TICKS_PER_SECOND;
    }

    /** Whoever changes his style leaves the cooldowns of the old one behind. */
    static boolean belongsTo(SpecialMove move, FightingStyle style) {
        return FollowUps.gives(style, move);
    }
}
