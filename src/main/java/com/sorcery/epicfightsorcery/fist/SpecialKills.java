package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.special.SpecialMove;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What Rhythm asks for (the author's rule of Dec 26): kills with each ordinary special of the style, so many
 * with each one. Plain arithmetic without a Minecraft import, like {@link StyleLadderRules}; {@link StyleLadder}
 * connects it to the game and remembers which special hit whom.
 * <p>
 * The rules:
 * <ul>
 *   <li>A kill is a special's when the enemy dies of it, or within {@code steps.rhythmKillSeconds} after it hit
 *       him, of whatever: a fall after a push is that push's kill.</li>
 *   <li>The newest special that hit him gets the kill, and it is one kill for one special.</li>
 *   <li>Each special has its own count. It never goes back, and more kills than it needs help no other special.</li>
 *   <li>The list is the style's own ({@code SpecialRules.all}): a special that comes into the game is asked for
 *       from then on, and one that leaves is not.</li>
 * </ul>
 */
public final class SpecialKills {
    private SpecialKills() {}

    /**
     * One special and how far it is. The book's row: special, done, goal.
     *
     * @param done kills that count, never more than {@code goal}
     * @param goal kills this special needs
     */
    public record Row(SpecialMove move, int done, int goal) {
        public boolean isDone() {
            return done >= goal;
        }
    }

    /** What a death is worth to the special that hit the enemy last. */
    public enum Outcome {
        COUNTS,
        /** This special has all its kills already. */
        HAS_ENOUGH,
        /** The style has no such special among those the key gives. */
        NOT_OF_THE_STYLE,
        /** He died too long after the special hit him. */
        TOO_LATE
    }

    /**
     * The specials of a style in their order, each with its kills.
     *
     * @param specials the style's ordinary specials
     * @param kills    kills saved for each special, by its id; a special that is not in there has none
     * @param each     kills one special needs
     */
    public static List<Row> rows(List<SpecialMove> specials, Map<String, Integer> kills, int each) {
        int goal = Math.max(1, each);
        List<Row> rows = new ArrayList<>();
        for (SpecialMove move : specials) {
            rows.add(new Row(move, Math.max(0, Math.min(goal, kills.getOrDefault(move.id(), 0))), goal));
        }
        return List.copyOf(rows);
    }

    /** The kills that count, of all specials together: the one number the ladder compares with its goal. */
    public static int done(List<Row> rows) {
        return rows.stream().mapToInt(Row::done).sum();
    }

    /**
     * What a death is worth.
     *
     * @param rows   the style's specials as they stand before this death
     * @param move   the newest special that hit the dead enemy
     * @param hitAt  the game tick in which it hit him
     * @param diedAt the game tick in which he died
     * @param ticks  how long after the hit a death is still the special's kill
     */
    public static Outcome outcome(List<Row> rows, SpecialMove move, long hitAt, long diedAt, int ticks) {
        Row row = rows.stream().filter(one -> one.move() == move).findFirst().orElse(null);
        if (row == null) {
            return Outcome.NOT_OF_THE_STYLE;
        }
        if (diedAt < hitAt || diedAt - hitAt > Math.max(0, ticks)) {
            return Outcome.TOO_LATE;
        }
        return row.isDone() ? Outcome.HAS_ENOUGH : Outcome.COUNTS;
    }
}
