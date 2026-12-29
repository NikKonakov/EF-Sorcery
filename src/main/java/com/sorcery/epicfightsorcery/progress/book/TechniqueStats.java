package com.sorcery.epicfightsorcery.progress.book;

import java.util.List;

/**
 * The seven-stat circle of a technique (design doc section 8). In v0.1 the
 * only technique is Divergent Fist, so its circle is the only one here.
 */
public final class TechniqueStats {

    /** One spoke of the circle: a stat and its letter. */
    public record Stat(String id, StatGrade grade) {
        public String nameKey() {
            return "book.epicfight_sorcery.stat." + this.id;
        }
    }

    /**
     * Divergent Fist: Power D, Speed C, Range E, Cost B, Precision D,
     * Mastery A, Potential B (design doc section 7). 21 points in total.
     * The order is the order around the circle, clockwise from the top.
     */
    public static final List<Stat> DIVERGENT_FIST = List.of(
            new Stat("power", StatGrade.D),
            new Stat("speed", StatGrade.C),
            new Stat("range", StatGrade.E),
            new Stat("cost", StatGrade.B),
            new Stat("precision", StatGrade.D),
            new Stat("mastery", StatGrade.A),
            new Stat("potential", StatGrade.B)
    );

    /** Sum of the stats' points, to compare with the budget (21 in v0.1). */
    public static int totalPoints(List<Stat> stats) {
        int total = 0;
        for (Stat stat : stats) {
            total += stat.grade().points();
        }
        return total;
    }

    private TechniqueStats() {
    }
}
