package com.sorcery.epicfightsorcery.combat;

/**
 * How far down the hit boxes of the bare hands reach (the author, Dec 26: "in third person it is hard to hit small things, so all hit boxes have to
 * be a little longer downwards"). The box of a fist or a foot stays as wide and as long as it is, and goes down to just above the floor.
 * <p>
 * Plain Java without a Minecraft import; {@link LowReach} asks it in the running game. Heights are those of the world.
 */
final class LowReachRules {

    /** Whoever stands lower than this under the attacker's floor stands on another one: a step or a slab is still his, a whole block is not. */
    static final double SAME_FLOOR = 0.6;

    private LowReachRules() {}

    /**
     * A box that goes down to the floor meets the same bodies as the drawn one would meet if every low body were as high as the attacker.
     * So this says how high a body counts.
     *
     * @param floor      the floor under the attacker, and where his own head is
     * @param downTo     how far above that floor the boxes end
     * @param feet       where the other one stands, and where his body ends
     * @param ceiling    the first block over him; a blow does not go through it
     */
    static double top(double floor, double head, double downTo, double feet, double top, double ceiling) {
        boolean isReached = feet >= floor - SAME_FLOOR && top > floor + downTo;
        return isReached ? Math.max(top, Math.min(head, ceiling)) : top;
    }
}
