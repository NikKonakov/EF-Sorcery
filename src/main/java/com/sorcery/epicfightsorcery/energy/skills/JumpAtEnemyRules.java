package com.sorcery.epicfightsorcery.energy.skills;

import java.util.List;
import java.util.stream.IntStream;

/**
 * The way through the air of a cursed jump at an enemy who stands higher ({@link JumpAtEnemy}): with which speed he leaves the ground so that the game's own gravity
 * and drag bring him down beside that enemy. Plain Java, no Minecraft.
 */
public final class JumpAtEnemyRules {
    private JumpAtEnemyRules() {}

    /** What the air leaves of his speed ahead in each tick. */
    private static final double AIR = 0.91;
    /** He comes so far over the enemy's floor at least, in blocks, or his feet would catch on its edge. */
    private static final double OVER_THE_EDGE = 0.6;
    /** The highest jump may come over it by less, but not by nothing. */
    private static final double AT_LEAST_OVER = 0.25;
    /** He is there when he is so near to that floor, still above it. */
    private static final double JUST_ABOVE = 0.15;
    /** The ways that are tried, from the flattest to the steepest. */
    private static final int WAYS = 4;
    private static final int LONGEST = 200;

    /**
     * @param ahead  speed towards him as he leaves the ground, in blocks a tick
     * @param up     speed upwards
     * @param height how high he comes, in blocks
     * @param ticks  until he is there
     */
    public record Flight(double ahead, double up, double height, int ticks) {}

    /** Where he is, seen from the place he jumped from. */
    public record Place(double ahead, double up) {}

    /**
     * The ways to a place that stands higher, the flattest first; none when the jump does not reach so high.
     *
     * @param away    blocks to that place, level
     * @param higher  blocks up to its floor
     * @param highest blocks this jump can lift him
     * @param floor   what the block under him leaves of his speed in the tick in which he leaves it, 0.6 for most
     */
    public static List<Flight> flights(double away, double higher, double highest, double floor) {
        if (higher + AT_LEAST_OVER > highest) {
            return List.of();
        }
        double lowest = Math.min(higher + OVER_THE_EDGE, highest);
        return IntStream.range(0, WAYS).mapToObj(way -> flight(away, higher, lowest + (highest - lowest) * way / (WAYS - 1), floor)).distinct().toList();
    }

    private static Flight flight(double away, double higher, double height, double floor) {
        double up = CursedJumpRules.speedFor(height);
        int ticks = 0;
        double y = 0.0;
        double speed = up;
        do {
            y += speed;
            speed = CursedJumpRules.nextTick(speed);
            ticks++;
        } while (ticks < LONGEST && (speed > 0.0 || y + speed > higher + JUST_ABOVE));
        return new Flight(Math.max(0.0, away) / goesAhead(ticks, floor), up, height, ticks);
    }

    /**
     * The speed ahead of somebody who is in the air already and is thrown up from there, so that he comes down at a place.
     *
     * @param away   blocks to that place, level
     * @param higher blocks up to its floor, below 0 = it lies lower
     * @param height how high he is thrown
     */
    static double aheadFor(double away, double higher, double height) {
        return flight(away, higher, height, 1.0).ahead();
    }

    /** Where he is after so many ticks. */
    public static Place after(Flight flight, int ticks, double floor) {
        double y = 0.0;
        double speed = flight.up();
        for (int tick = 0; tick < ticks; tick++) {
            y += speed;
            speed = CursedJumpRules.nextTick(speed);
        }
        return new Place(flight.ahead() * goesAhead(ticks, floor), y);
    }

    /** How far a speed of one block a tick takes him in so many ticks. */
    private static double goesAhead(int ticks, double floor) {
        double way = 0.0;
        double speed = 1.0;
        for (int tick = 0; tick < ticks; tick++) {
            way += speed;
            speed *= tick == 0 ? AIR * floor : AIR;
        }
        return way;
    }

    /** Is he the one he looks at? @param cosine of the angle between his look and the way to the enemy's middle */
    public static boolean isLookedAt(double cosine, double degrees) {
        return cosine >= Math.cos(Math.toRadians(Math.clamp(degrees, 0.0, 180.0)));
    }
}
