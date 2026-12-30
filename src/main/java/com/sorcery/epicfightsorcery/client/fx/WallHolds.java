package com.sorcery.epicfightsorcery.client.fx;

import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The Wall Crush: two thin violet bands come out of the wall on both sides of the enemy, close before his chest and his hips and hold him for
 * as long as he is pressed there; then they go back into the wall. They follow him, because a push may still move him.
 */
final class WallHolds implements DrawnEffect {

    private static final double CLOSES_IN = 0.12;
    private static final double OPENS_IN = 0.18;
    private static final double[] HEIGHTS = {0.72, 0.42};
    private static final double THICK = 0.07;
    private static final double ROOM = 0.10;
    /** Parts of the bend before him; one more on each side goes to the wall. */
    private static final int PARTS = 10;
    private static final double BEATS_A_SECOND = 2.5;

    private final LivingEntity target;
    private final Vec3 out;
    private final Vec3 aside;
    private final float lasts;

    static void at(ClientLevel level, @Nullable LivingEntity target, Vec3 flew, float seconds) {
        if (target != null && seconds > 0.0F && EffectSwitches.REBOUND.isOn()) {
            Vec3 middle = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
            Vec3 out = WallThrowsBack.wallBefore(level, target, middle, flew).map(hit -> Vec3.atLowerCornerOf(hit.getDirection().getNormal())).orElse(flew.reverse());
            DrawnEffects.start(new WallHolds(target, out, seconds), 0.0F);
        }
    }

    private WallHolds(LivingEntity target, Vec3 out, float lasts) {
        this.target = target;
        this.out = out;
        this.aside = out.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        this.lasts = lasts;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seconds >= lasts || target.isRemoved() || target.isDeadOrDying()) {
            return false;
        }
        double closed = Math.clamp(Math.min(seconds / CLOSES_IN, (lasts - seconds) / OPENS_IN), 0.0, 1.0);
        double thick = THICK * (1.0 + 0.2 * Math.sin(2.0 * Math.PI * BEATS_A_SECOND * seconds));
        Vec3 feet = target.getPosition(partialTick);
        double away = target.getBbWidth() / 2.0 + ROOM;
        for (double height : HEIGHTS) {
            Vec3 middle = feet.add(0.0, target.getBbHeight() * height, 0.0);
            for (int side = -1; side <= 1; side += 2) {
                half(brush, middle, side, away, closed, thick);
            }
        }
        return true;
    }

    /** From the wall to the middle before him, as far as it has come. */
    private void half(Brush brush, Vec3 middle, int side, double away, double closed, double thick) {
        Vec3 before = middle.add(aside.scale(side * away)).subtract(out.scale(away));
        int parts = PARTS / 2;
        for (int part = 0; part <= parts && part < closed * (parts + 1); part++) {
            double angle = Math.PI / 2.0 * part / parts;
            Vec3 to = middle.add(aside.scale(side * away * Math.cos(angle))).add(out.scale(away * Math.sin(angle)));
            brush.bar(before, to, thick, thick, EffectColors.CURSED_ENERGY, 1);
            before = to;
        }
    }
}
