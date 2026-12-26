package com.sorcery.epicfightsorcery.special;

import java.util.List;
import javax.annotation.Nullable;

/**
 * Finished moves that nobody can do: taken out of the game, not thrown away (the author, Dec 25). No key gives one, the book
 * and the slot do not name it, and the config has no number for it: its blows and phases have their start values. Its key
 * does what the special does without a key.
 * <p>
 * This is the only place that says so. Take the line away and the move is back, with its key, its text, its icon and its
 * numbers. What each of them was, and why it went, is in {@code docs/unused-moves/}.
 * <p>
 * Plain Java without a Minecraft import.
 */
public final class PutAside {
    private PutAside() {}

    /**
     * @param move   null when only one way to do a move has gone and the move itself is still there
     * @param blows  that no other move strikes
     * @param phases that no other move has; null when it has none of its own
     */
    private record Aside(@Nullable SpecialMove move, List<SpecialHit> blows, @Nullable SpecialPhases phases) {}

    private static final List<Aside> ALL = List.of(
        // Nine specials are too many, and the spinning top goes round already.
        new Aside(SpecialMove.CHASE_LOW, List.of(SpecialHit.CHASE_LOW), SpecialPhases.CHASE_LOW),
        // The author did not like it as it is; the liver blow took its key. It is to come back (docs/unused-moves/itadori-cartwheel.md).
        new Aside(SpecialMove.CARTWHEEL_KICK, List.of(SpecialHit.CARTWHEEL_KICK), SpecialPhases.CARTWHEEL_KICK),
        // Base's flying kick took its key. It waits for a key of its own (docs/unused-moves/guard-crash.md).
        new Aside(SpecialMove.GUARD_CRASH, List.of(SpecialHit.CRASH_RAM), SpecialPhases.GUARD_CRASH),
        // The leap from standing: the spinning top took its key. Out of a run the leap stays, with phases of its own.
        new Aside(null, List.of(), SpecialPhases.CHASE_START),
        // The jump onto the enemy's head before the elbow, and the elbow out of a hop: the lariat took the key out of a jump. The elbow stays for a
        // long fall (docs/unused-moves/todo-stomp.md).
        new Aside(null, List.of(SpecialHit.ELBOW_STOMP), null));

    public static boolean is(SpecialMove move) {
        return ALL.stream().anyMatch(aside -> aside.move() == move);
    }

    public static boolean is(SpecialHit blow) {
        return ALL.stream().anyMatch(aside -> aside.blows().contains(blow));
    }

    public static boolean is(SpecialPhases phases) {
        return ALL.stream().anyMatch(aside -> aside.phases() == phases);
    }
}
