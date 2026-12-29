package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** A broken piece of a ring of pressed air: thick in its middle, with pointed ends, in the three hard tones of {@link Splinter}. It lies in a plane and does not turn to the camera. */
final class AirArc {
    private AirArc() {}

    private static final int CORNERS = 6;

    /**
     * @param aside  the first of the two directions of its plane, from which the angle is counted
     * @param above  the second one
     * @param before out of the plane, to the side from which it is mostly seen
     * @param wide   where it is thickest, in blocks
     */
    static void draw(Brush brush, Vec3 middle, Vec3 aside, Vec3 above, Vec3 before, double from, double to, double radius, double wide, EffectColors colors) {
        sickle(brush, middle, aside, above, from, to, radius, wide, colors.at(0));
        double tenth = (to - from) * 0.08;
        for (int side = -1; side <= 1; side += 2) {
            // The lighter tones lie on both sides of the dark one: a ring is seen from the front and from behind.
            sickle(brush, middle.add(before.scale(0.012 * side)), aside, above, from + tenth, to - tenth, radius, wide * 0.62, colors.at(2));
            sickle(brush, middle.add(before.scale(0.022 * side)), aside, above, from + 2.5 * tenth, to - 2.5 * tenth, radius + wide * 0.06, wide * 0.24, colors.at(4));
        }
    }

    private static void sickle(Brush brush, Vec3 middle, Vec3 aside, Vec3 above, double from, double to, double radius, double wide, int color) {
        List<Vec3> outer = new ArrayList<>();
        List<Vec3> inner = new ArrayList<>();
        for (int i = 0; i <= CORNERS; i++) {
            double share = (double) i / CORNERS;
            double angle = from + (to - from) * share;
            double half = wide / 2.0 * Math.sqrt(Math.max(0.0, Math.sin(Math.PI * share)));
            Vec3 out = aside.scale(Math.cos(angle)).add(above.scale(Math.sin(angle)));
            outer.add(middle.add(out.scale(radius + half)));
            inner.add(middle.add(out.scale(radius - half)));
        }
        for (int i = 0; i < CORNERS; i++) {
            brush.flat(List.of(outer.get(i), outer.get(i + 1), inner.get(i + 1), inner.get(i)), color);
        }
    }
}
