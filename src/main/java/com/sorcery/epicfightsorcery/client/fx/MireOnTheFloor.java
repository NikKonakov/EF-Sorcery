package com.sorcery.epicfightsorcery.client.fx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The Heavy Ground: a dark violet edge, and inside it broken circles that creep to the middle and sink. They go inward, where every other wave of the mod runs
 * out, so it says "this holds you" and not "this throws you".
 */
final class MireOnTheFloor implements DrawnEffect {

    private static final double TICKS_PER_SECOND = 20.0;
    private static final double GROWS = 0.25;
    private static final double GOES_OUT = 0.8;
    private static final int PARTS = 36;
    private static final double THICK = 0.12;
    private static final int CIRCLES = 3;
    /** Seconds one circle takes from the edge to the middle. */
    private static final double CREEPS = 2.4;
    /** Nearer to the middle than this share of the reach nothing is left of a circle. */
    private static final double SINKS_AT = 0.12;
    /** Of so many parts of a circle one is missing, further on in each circle, so they look torn. */
    private static final int TORN = 3;

    private final double reach;
    private final double lasts;
    private final CircleOnTheFloor edge;

    static void at(ClientLevel level, Vec3 middle, double reach, int ticks) {
        if (EffectSwitches.HEAVY_GROUND.isOn()) {
            DrawnEffects.start(new MireOnTheFloor(level, middle, reach, ticks / TICKS_PER_SECOND), 0.0F);
        }
    }

    private MireOnTheFloor(ClientLevel level, Vec3 middle, double reach, double lasts) {
        this.reach = reach;
        this.lasts = lasts;
        this.edge = new CircleOnTheFloor(level, middle, reach, PARTS);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seconds >= lasts) {
            return false;
        }
        double there = Math.min(1.0, seconds / GROWS) * Math.min(1.0, (lasts - seconds) / GOES_OUT);
        for (int part = 0; part < PARTS; part++) {
            bar(brush, part, reach * Math.min(1.0, seconds / GROWS), THICK * there, 0);
            for (int circle = 0; circle < CIRCLES; circle++) {
                double way = (seconds / CREEPS + circle / (double) CIRCLES) % 1.0;
                double left = 1.0 - way * (1.0 - SINKS_AT);
                if ((part / 2 + circle) % TORN != 0) {
                    // Thickest half way: it comes out of the edge and goes under in the middle.
                    bar(brush, part, reach * left, THICK * there * Math.sin(Math.PI * way), 1);
                }
            }
        }
        return true;
    }

    private void bar(Brush brush, int part, double away, double thick, int bright) {
        int next = (part + 1) % PARTS;
        if (thick > 0.0 && edge.hasGround(part) && edge.hasGround(next)) {
            brush.bar(edge.at(part, away), edge.at(next, away), thick, thick, EffectColors.CURSED_ENERGY, bright);
        }
    }
}
