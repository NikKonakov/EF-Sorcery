package com.sorcery.epicfightsorcery.client.fx;

/**
 * Chance that can be asked again: a jagged shape keeps its bends from frame to frame, and gets others only when its turn goes on. Without it a
 * shape would have to be kept, or would be another one in every frame.
 */
public final class SteadyChance {
    private SteadyChance() {}

    /** Always the same for the same two numbers, 0 to 1. @param which the piece of the shape; turn which of its pictures */
    public static double of(int which, int turn) {
        int mixed = which * 73856093 ^ (turn + 1) * 19349663;
        mixed = (mixed ^ mixed >>> 15) * 0x2C1B3C6D;
        mixed = (mixed ^ mixed >>> 12) * 0x297A2D39;
        return ((mixed ^ mixed >>> 15) & 0xFFFF) / 65536.0;
    }
}
