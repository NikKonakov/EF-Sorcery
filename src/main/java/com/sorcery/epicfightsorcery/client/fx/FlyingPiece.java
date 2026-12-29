package com.sorcery.epicfightsorcery.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * A small piece of an effect on its way, a block or a tongue of fire. All of it is known when it starts, so any moment of it can be
 * drawn and nothing has to be moved in a tick.
 *
 * @param speed   at the start, in blocks a second
 * @param seconds how long it is seen
 * @param turn    how it is turned at the start, in radians
 */
record FlyingPiece(Vec3 speed, float seconds, float turn) {

    /** How many of the small pieces of an effect are drawn: fewer with fewer particles in the game's settings. */
    static int asMany(int most) {
        return switch (Minecraft.getInstance().options.particles().get()) {
            case ALL -> most;
            case DECREASED -> most / 2;
            case MINIMAL -> most / 4;
        };
    }

    /**
     * Where it is.
     *
     * @param drag  how much the air slows it down; 3 takes most of the speed within a second
     * @param falls blocks a second faster downwards in every second; below 0 it rises
     */
    Vec3 at(Vec3 from, double after, double drag, double falls) {
        return from.add(speed.scale((1.0 - Math.exp(-drag * after)) / drag)).add(0.0, -falls * after * after / 2.0, 0.0);
    }
}
