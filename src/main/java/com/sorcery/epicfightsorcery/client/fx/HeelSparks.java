package com.sorcery.epicfightsorcery.client.fx;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Small violet blocks that jump off a heel: there is energy in this foot. */
final class HeelSparks {
    private HeelSparks() {}

    private static final int A_HEEL = 5;
    private static final double SPARK = 0.055;
    private static final double A_SECOND = 2.2;
    /** How far behind the middle of the sole the heel is. */
    private static final double HEEL = 0.10;

    /**
     * @param leg    its place in {@link BodyShape#PARTS}
     * @param higher how much energy it is, 0 to 1: the more, the higher they jump
     * @param size   1 = the whole one, less while they come or go
     */
    static void draw(Brush brush, BodyShape body, LivingEntity somebody, int leg, double higher, double size, float seconds) {
        BodyShape.Part part = BodyShape.PARTS.get(leg);
        double back = Math.toRadians(somebody.getYRot()) - Math.PI / 2.0;
        // Boots reach further back than the skin.
        Vec3 heel = body.place(leg, part.to()).add(new Vec3(Math.cos(back), 0.0, Math.sin(back)).scale(HEEL + BodyShape.outside(somebody, part)));
        for (int i = 0; i < A_HEEL; i++) {
            double runs = seconds * A_SECOND + (double) i / A_HEEL + 0.1 * (leg % 2);
            double way = runs % 1.0;
            // Only to the back and the sides: before the heel is his foot.
            double angle = back + Math.sin(i * 2.4 + 1.3 * (int) runs) * 1.4;
            double out = 0.05 + 0.16 * way;
            double up = 0.02 + (0.26 + 0.45 * higher) * way - 0.10 * way * way;
            brush.block(heel.add(out * Math.cos(angle), up, out * Math.sin(angle)), SPARK * size * Math.sqrt(1.0 - way),
                new Quaternionf().rotationXYZ(seconds * 6.0F + i, i, 0.0F), EffectColors.CURSED_ENERGY);
        }
    }
}
