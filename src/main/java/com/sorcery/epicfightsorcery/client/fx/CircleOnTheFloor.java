package com.sorcery.epicfightsorcery.client.fx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** The places of a flat circle that lies on the ground and follows its steps: the ground is looked for once, below each part of the edge. */
final class CircleOnTheFloor {

    private static final double OVER_THE_GROUND = 0.04;
    /** The ground is looked for so far above and below the middle, the nearest first. */
    private static final double[] STEPS = {0.0, 0.5, -0.5, 1.0, -1.0};

    private final Vec3 middle;
    /** How high the ground is at each part of the edge; not a number where there is none. */
    private final double[] ground;

    CircleOnTheFloor(ClientLevel level, Vec3 middle, double reach, int parts) {
        this.middle = middle;
        this.ground = new double[parts];
        for (int part = 0; part < parts; part++) {
            ground[part] = Double.NaN;
            for (double step : STEPS) {
                Vec3 foot = aside(part, reach).add(0.0, step, 0.0);
                if (SlabRing.isFloor(level, foot)) {
                    ground[part] = foot.y + OVER_THE_GROUND;
                    break;
                }
            }
        }
    }

    /** @param part counts on after a full turn; between two parts it is the ground of the first */
    boolean hasGround(double part) {
        return !Double.isNaN(ground[(int) part % ground.length]);
    }

    /** The place on the ground in the direction of this part, so far from the middle. */
    Vec3 at(double part, double away) {
        Vec3 there = aside(part, away);
        return new Vec3(there.x, ground[(int) part % ground.length], there.z);
    }

    private Vec3 aside(double part, double away) {
        double angle = 2.0 * Math.PI * part / ground.length;
        return middle.add(away * Math.cos(angle), 0.0, away * Math.sin(angle));
    }
}
