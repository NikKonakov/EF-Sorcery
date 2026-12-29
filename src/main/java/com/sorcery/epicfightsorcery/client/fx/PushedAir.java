package com.sorcery.epicfightsorcery.client.fx;

import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Both palms push: the air before them goes as a wall. Broken arcs of three rings, one behind the other, run forwards and widen, and
 * their middle stays open, because the enemy stands there.
 */
final class PushedAir implements DrawnEffect {

    private static final double RUNS = 0.27;
    private static final double GOES = 2.3;
    private static final double BEGINS = 0.55;
    /** One ring is so much later than the one before it, as a share of the whole time, and smaller. */
    private static final double LATER = 0.16;
    private static final double[] SIZE = {1.0, 0.78, 0.58};
    private static final double SMALLEST = 0.42;
    private static final double WIDEST = 1.15;
    private static final int ARCS = 6;

    private final Vec3 from;
    private final Vec3 way;
    private final AirLook look;

    static void at(@Nullable Entity player) {
        if (player != null && EffectSwitches.PUSHED_AIR.isOn()) {
            // Where the body looks, for the palms go there; a head may be turned aside.
            Vec3 way = Vec3.directionFromRotation(0.0F, player.getYRot());
            DrawnEffects.start(new PushedAir(player.position().add(0.0, player.getBbHeight() * 0.68, 0.0), way, AirLook.of(player)), 0.0F);
        }
    }

    PushedAir(Vec3 from, Vec3 way, AirLook look) {
        this.from = from;
        this.way = way;
        this.look = look;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double now = seconds / RUNS;
        Vec3 aside = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 above = aside.cross(way);
        boolean goesOn = false;
        for (int ring = 0; ring < SIZE.length; ring++) {
            double age = now - ring * LATER;
            goesOn |= age < 1.0;
            if (age < 0.0 || age >= 1.0) {
                continue;
            }
            double drawn = Math.min(1.0, Splinter.stepped(age * RUNS) / RUNS);
            double gone = 1.0 - Math.pow(1.0 - age, 2.0);
            double radius = (SMALLEST + (WIDEST - SMALLEST) * gone) * SIZE[ring];
            Vec3 middle = from.add(way.scale(BEGINS + GOES * gone));
            for (int arc = 0; arc < ARCS; arc++) {
                double angle = 2.0 * Math.PI * (arc + 0.45 * Splinter.chance(ring, arc)) / ARCS + ring * 0.5;
                double half = Math.PI / ARCS * (0.80 - 0.45 * drawn);
                AirArc.draw(brush, middle, aside, above, way, angle - half, angle + half, radius, (0.20 - 0.13 * drawn) * SIZE[ring] * Math.min(1.3, look.wide), look.colors());
                if (ring == 0 && arc % 2 == 0) {
                    // What the air drags after itself: it gives the ring its way.
                    Vec3 edge = middle.add(aside.scale(Math.cos(angle)).add(above.scale(Math.sin(angle))).scale(radius * 1.04));
                    new Splinter(edge, edge.subtract(way.scale(0.35 + 0.75 * gone)), 0.075 * (1.0 - 0.6 * drawn), false).draw(brush, look.colors());
                }
            }
        }
        return goesOn;
    }
}
