package com.sorcery.epicfightsorcery.client.fx;

import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/** Where the fire on a body that moves burns to: it stays behind, but never so far that it hangs down. It goes by the places it is told, since no client is told the speed of another player. */
final class FireLeans {

    /** Seconds in which it catches up. */
    private static final double CATCHES_UP = 0.08;
    private static final double LEANS = 1.2;
    private static final double AT_MOST = 0.6;

    @Nullable private Vec3 follows;

    /** Asked in every picture. @param passed seconds since the last one @return its top, seen from its foot */
    Vec3 top(Vec3 place, double passed) {
        follows = follows == null ? place : follows.lerp(place, 1.0 - Math.exp(-passed / CATCHES_UP));
        Vec3 lean = place.subtract(follows).scale(LEANS);
        double length = lean.length();
        return new Vec3(0.0, 1.0, 0.0).subtract(length > AT_MOST ? lean.scale(AT_MOST / length) : lean);
    }
}
