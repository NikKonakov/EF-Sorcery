package com.sorcery.epicfightsorcery.special;

import java.util.List;
import java.util.stream.Stream;

/**
 * The rules of how the Brawler vanishes, out of a run and out of his stance, as plain arithmetic. No Minecraft import, so {@code VanishRulesTest} proves
 * them without the game; {@link Vanishing} connects them to it.
 */
public final class VanishRules {
    private VanishRules() {}

    /** Degrees round the enemy at which he looks for a place, right behind him first; the last one is in front of him. */
    public static final List<Integer> PLACES_ROUND_HIM = List.of(0, 15, -15, 30, -30, 45, -45, 60, -60, 75, -75, 90, -90, 180);
    /** Blocks from the enemy's middle to where he comes out, for an enemy as wide as a player. From the drawing. */
    private static final double FROM_THE_ENEMY = 1.42;
    private static final double A_PLAYERS_WIDTH = 0.6;
    /** Seconds in which the player's view follows him, and turns to the enemy. */
    public static final float VIEW_SECONDS = 0.26F;

    /** A place round the enemy: degrees from right behind him, and blocks from his middle when he is as wide as a player. */
    public record Place(int degrees, double blocks) {}

    /**
     * For the lunge at whoever shot he wants more room: as far off as it is drawn, or nearer in steps of half a block when something is in
     * the way. Behind the enemy first, then on his right and on his left.
     */
    public static final List<Place> PLACES_FOR_A_LUNGE = Stream.of(0, 90, -90)
        .flatMap(degrees -> Stream.of(3.5, 3.0, 2.5, 2.0, 1.5, 1.3).map(blocks -> new Place(degrees, blocks))).toList();

    /** For the hook he comes out within one step of him. */
    public static final List<Place> PLACES_FOR_A_HOOK = Stream.of(0, 90, -90)
        .flatMap(degrees -> Stream.of(1.8, 1.5, 1.3).map(blocks -> new Place(degrees, blocks))).toList();

    /** How far from an enemy's middle he comes out, in blocks. @param width of the enemy's body */
    public static double standsOff(double width) {
        return fromTheMiddle(FROM_THE_ENEMY, width);
    }

    /** Blocks from the middle of an enemy of this width, for a distance that is meant for one as wide as a player. */
    public static double fromTheMiddle(double blocks, double width) {
        return blocks + Math.max(0.0, width - A_PLAYERS_WIDTH) / 2.0;
    }

    /**
     * Where a stance goes on when it is to wait longer than it is drawn: seconds in its clip from which it is played again.
     *
     * @param still  seconds it is still to wait
     * @param again  the earliest picture it may go on from
     * @param ends   it waits up to here
     * @param lasts  real seconds from {@code again} to {@code ends}
     */
    public static float waitsOnFrom(float still, float again, float ends, float lasts) {
        float share = lasts > 0.0F ? Math.min(1.0F, Math.max(0.0F, still / lasts)) : 0.0F;
        return ends - (ends - again) * share;
    }

    /** How much of its way the view has done after so many seconds, 0 to 1: slow, fast, slow. */
    public static float viewDone(float seconds) {
        float done = Math.min(1.0F, Math.max(0.0F, seconds / VIEW_SECONDS));
        return done * done * (3.0F - 2.0F * done);
    }
}
