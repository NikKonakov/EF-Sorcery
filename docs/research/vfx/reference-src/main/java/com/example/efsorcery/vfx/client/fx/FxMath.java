package com.example.efsorcery.vfx.client.fx;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Small helpers shared by the adapters and the effect classes. */
public final class FxMath {
    private FxMath() {}

    /** Random direction, flattened a little so bursts spread sideways more than up and down. */
    public static Vec3 randomDirection(RandomSource random) {
        double y = random.nextDouble() * 2.0 - 1.0;
        double angle = random.nextDouble() * Math.PI * 2.0;
        double r = Math.sqrt(1.0 - y * y);
        return new Vec3(r * Math.cos(angle), y * 0.6, r * Math.sin(angle)).normalize();
    }
}
