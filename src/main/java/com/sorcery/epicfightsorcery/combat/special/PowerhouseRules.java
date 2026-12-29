package com.sorcery.epicfightsorcery.combat.special;

/**
 * The arithmetic of the Powerhouse's strengthened specials ({@link PowerhouseForms}). Plain Java without a Minecraft import, so
 * {@code PowerhouseRulesTest} proves it without the game.
 */
public final class PowerhouseRules {
    private PowerhouseRules() {}

    /** Whoever the flying one only brushes is met too. */
    private static final double BRUSHES = 0.2;
    /** In the heap: the next one stands so many blocks beside the one before, a second row so many behind the first, and three make a row. */
    private static final double BESIDE = 0.7;
    private static final double ROW = 0.7;
    private static final int IN_A_ROW = 3;

    /**
     * Will somebody whom a blow throws fly into another one?
     *
     * @param along  blocks behind him along the way he flies; below 0 is on the player's side
     * @param aside  blocks beside that way
     * @param width  how wide he is
     * @param others how wide the other one is
     * @param flies  blocks he flies
     */
    public static boolean isInHisWay(double along, double aside, double width, double others, double flies) {
        double bodies = (width + others) / 2.0;
        return along > 0.0 && along - bodies <= flies && aside <= bodies + BRUSHES;
    }

    /** Somebody's place seen by the Powerhouse. @param ahead blocks in front of him @param aside blocks to his right */
    public record Place(double ahead, double aside) {}

    /** The part of what is left of the way that this tick of the rake takes, 0 to 1. The hand bites, pulls and closes the heap. */
    public static double partOfTheRake(double before, double now, double pulls, double closes) {
        double from = Math.max(before, pulls);
        return now <= pulls ? 0.0 : closes - from <= 0.0001 ? 1.0 : Math.min(1.0, (now - from) / (closes - from));
    }

    /** Where the one with this number stands in the heap, counted from 0: the first in the middle, the next two beside him, then a second row. */
    static Place inTheHeap(int number, double heap) {
        int beside = number % IN_A_ROW;
        return new Place(heap + number / IN_A_ROW * ROW, beside == 0 ? 0.0 : beside == 1 ? BESIDE : -BESIDE);
    }

    /**
     * One tick on the way into the heap: round the Powerhouse on the short side, and never through him.
     *
     * @param now    where he is
     * @param number his number in the heap
     * @param heap   blocks in front of the Powerhouse at which it lies
     * @param part   {@link #partOfTheRake}
     */
    public static Place raked(Place now, int number, double heap, double part) {
        Place goal = inTheHeap(number, heap);
        double angle = Math.atan2(now.aside(), now.ahead());
        double turned = angle + (Math.atan2(goal.aside(), goal.ahead()) - angle) * part;
        double far = Math.hypot(now.ahead(), now.aside());
        double blocks = far + (Math.hypot(goal.ahead(), goal.aside()) - far) * part;
        return new Place(Math.cos(turned) * blocks, Math.sin(turned) * blocks);
    }
}
