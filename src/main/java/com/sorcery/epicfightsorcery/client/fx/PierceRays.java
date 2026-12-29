package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Pierce: straight rays shoot out of the enemy he hit, one into each enemy beside that one and a little out of his back. A straight line is what no
 * other effect has: the blow goes on and does not spread.
 */
final class PierceRays implements DrawnEffect {

    private static final double SHOOTS = 0.05;
    private static final double THINS_FROM = 0.10;
    private static final double LASTS = 0.27;
    private static final double WIDE = 0.18;
    /** So far it comes out behind him. */
    private static final double COMES_OUT = 0.45;
    private static final double RING_LASTS = 0.22;

    /** @param meets where it goes in at the one it scratches */
    private record Ray(Vec3 to, Vec3 way, Vec3 meets, Scatter thrown) {}

    private final Vec3 from;
    private final List<Ray> rays = new ArrayList<>();

    /** @param ids the one he hit and then the ones beside him; whom this client does not know is left out */
    static void at(ClientLevel level, List<Integer> ids, int seed) {
        if (!EffectSwitches.PIERCE.isOn() || ids.size() < 2 || !(level.getEntity(ids.getFirst()) instanceof LivingEntity hit)) {
            return;
        }
        PierceRays pierce = new PierceRays(hit, ids.subList(1, ids.size()).stream().map(level::getEntity)
            .filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).toList(), RandomSource.create(seed));
        if (!pierce.rays.isEmpty()) {
            DrawnEffects.start(pierce, 0.0F);
        }
    }

    private PierceRays(LivingEntity hit, List<LivingEntity> beside, RandomSource random) {
        this.from = chestOf(hit);
        for (LivingEntity other : beside) {
            Vec3 middle = chestOf(other);
            Vec3 way = middle.subtract(from).normalize();
            Vec3 meets = middle.subtract(way.scale(other.getBbWidth() * 0.3));
            rays.add(new Ray(middle.add(way.scale(COMES_OUT)), way, meets, Scatter.of(meets, other.getY(), way, 12, 4.2, 0.095, 0.6, EffectColors.CURSED_ENERGY, random)));
        }
    }

    /** Where he is seen: the blow may still hold him in his place while he has been pushed away already. */
    private static Vec3 chestOf(LivingEntity somebody) {
        return LimbPlace.chestOf(somebody, 1.0F).add(HitStopClient.shownAt(somebody, 1.0F).subtract(somebody.getPosition(1.0F)));
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        boolean goesOn = seconds < LASTS;
        double reached = Math.min(1.0, (seconds + 0.02) / SHOOTS);
        double thins = Mth.clamp((seconds - THINS_FROM) / (LASTS - THINS_FROM), 0.0, 1.0);
        double wide = WIDE * (seconds < 0.06 ? 1.35 : 1.0) * (1.0 - thins * thins * (3.0 - 2.0 * thins));
        // Where they come from: a flat ring round the one he hit.
        brush.energyRing(from.add(0.0, 0.05, 0.0), new Vec3(0.0, 1.0, 0.0), (seconds - 0.02) / 0.20, 0.12, 0.50, 0.16);
        for (Ray ray : rays) {
            if (seconds < LASTS) {
                Vec3 tip = from.lerp(ray.to(), reached);
                brush.bar(from, from.lerp(tip, 0.72), wide, wide * 0.8, EffectColors.CURSED_ENERGY, 0);
                brush.bar(from.lerp(tip, 0.70), tip, wide * 0.8, 0.0, EffectColors.CURSED_ENERGY, 1);
                // Its bright heart, before it for the eye.
                brush.bar(brush.nearer(from, 0.09), brush.nearer(from.lerp(tip, 0.9), 0.09), wide * 0.42, wide * 0.3, EffectColors.CURSED_ENERGY, 2);
            }
            brush.energyRing(ray.meets(), ray.way(), (seconds - 0.04) / RING_LASTS, 0.08, 0.42, 0.14);
            goesOn |= ray.thrown().draw(brush, seconds - 0.04);
        }
        return goesOn;
    }
}
