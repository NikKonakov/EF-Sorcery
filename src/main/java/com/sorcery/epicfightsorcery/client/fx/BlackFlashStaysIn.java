package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * The end of a Black Flash in a body too heavy to fly, a golem or a boss. The energy stays in him: it tears black clots out of his back,
 * and the floor under him splits in a star, away from the blow the furthest.
 */
final class BlackFlashStaysIn implements DrawnEffect {

    private static final int CLOTS = 26;
    private static final int RAYS = 9;
    private static final int PIECES = 4;
    private static final double LASTS = 2.4;
    private static final double BOLTS_FOR = 0.30;
    private static final double DRAG = 2.6;
    private static final double FALLS = 5.0;
    /** The clots leave within so many seconds, the star runs out within so many. */
    private static final double LEAVE_WITHIN = 0.12;
    private static final double SPLITS_IN = 0.10;

    private record Clot(FlyingPiece flies, Vec3 from, double leaves, double size) {}

    private final Vec3 back;
    private final Vec3 way;
    private final double wide;
    private final List<Clot> clots = new ArrayList<>();
    private final FloorSplit floor = new FloorSplit();

    /** @param way of the blow, one block long and level */
    static void in(@Nullable LivingEntity body, Vec3 way) {
        if (body != null && EffectSwitches.FLASH.isOn()) {
            DrawnEffects.start(new BlackFlashStaysIn(body, way, RandomSource.create()), 0.0F);
        }
    }

    private BlackFlashStaysIn(LivingEntity body, Vec3 way, RandomSource random) {
        this.way = way;
        this.wide = body.getBbWidth();
        Vec3 stands = HitStopClient.shownAt(body, 1.0F);
        this.back = stands.add(0.0, body.getBbHeight() * 0.6, 0.0).add(way.scale(wide * 0.5));
        Vec3 aside = way.cross(new Vec3(0.0, 1.0, 0.0));
        for (int i = 0; i < Lightning.fewer(CLOTS); i++) {
            Vec3 from = back.add(aside.scale(wide * 0.7 * (random.nextDouble() - 0.5))).add(0.0, body.getBbHeight() * 0.4 * (random.nextDouble() - 0.5), 0.0);
            Vec3 speed = way.scale(3.5 + 6.5 * random.nextDouble()).add(aside.scale(5.0 * (random.nextDouble() - 0.5))).add(0.0, 0.5 + 3.0 * random.nextDouble(), 0.0);
            clots.add(new Clot(new FlyingPiece(speed, 0.9F + 0.7F * random.nextFloat(), random.nextFloat() * 6.0F), from, LEAVE_WITHIN * random.nextDouble(), 0.08 + 0.12 * random.nextDouble()));
        }
        double height = BlocksOnTheFloor.floorAt(body.level(), stands, 0.5, 1.5);
        if (!Double.isNaN(height)) {
            star(new Vec3(stands.x, height + FloorSplit.OVER_THE_FLOOR, stands.z), random);
        }
    }

    private void star(Vec3 middle, RandomSource random) {
        double toHisBack = Math.atan2(way.z, way.x);
        for (int ray = 0; ray < RAYS; ray++) {
            double angle = 2.0 * Math.PI * (ray + 0.5 * random.nextDouble()) / RAYS;
            double reach = (wide * 0.5 + 0.9 + 0.7 * random.nextDouble()) * (1.0 + 0.5 * Math.max(0.0, Math.cos(angle)));
            Vec3 from = middle;
            for (int piece = 1; piece <= PIECES; piece++) {
                double turned = toHisBack + angle + (piece == PIECES ? 0.0 : 0.5 * (random.nextDouble() - 0.5));
                double away = reach * piece / PIECES;
                Vec3 to = middle.add(Math.cos(turned) * away, 0.0, Math.sin(turned) * away);
                floor.splits(from, to, SPLITS_IN * (piece - 1) / PIECES, 0.20 - 0.04 * piece, 0.75);
                from = to;
            }
        }
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        floor.draw(brush, seconds);
        if (seconds < BOLTS_FOR) {
            Lightning.burst(brush, back, way.scale(0.8).add(0.0, 0.2, 0.0), 0.1, Lightning.fewer(5), wide * 0.5 + 1.5, 0.09 * (1.0 - 0.6 * seconds / BOLTS_FOR), Lightning.now(seconds, 5));
        }
        for (Clot clot : clots) {
            double since = seconds - clot.leaves();
            double age = since / clot.flies().seconds();
            if (age > 0.0 && age < 1.0) {
                float turned = clot.flies().turn() + (float) since * 5.0F;
                Lightning.clot(brush, clot.flies().at(clot.from(), since, DRAG, FALLS), clot.size() * (1.0 - age * age), new Quaternionf().rotationXYZ(turned, turned * 0.7F, clot.flies().turn()));
            }
        }
        return seconds < LASTS;
    }
}
