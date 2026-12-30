package com.sorcery.epicfightsorcery.client.fx;

import javax.annotation.Nullable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The Phantom Wall: a flat seal opens upright in the air behind an enemy who flies past every wall, a ring round two crossed squares. It
 * gives a little as he meets it, throws him back with a violet tail, and turns away to nothing. Lines only, so the fight is seen through it.
 */
final class SealInTheAir implements DrawnEffect {

    private static final double OPENS = 0.08;
    private static final double GIVES = 0.16;
    private static final double CLOSES_FROM = 0.32;
    private static final double LASTS = 0.55;
    private static final double REACH = 1.05;
    private static final double THICK = 0.055;
    /** How far it gives in its middle, in blocks. */
    private static final double DEEP = 0.28;
    private static final int RING_PARTS = 24;
    private static final int PARTS_OF_A_SIDE = 4;
    private static final double TURNS = 1.1;
    private static final float TAIL_FROM = 0.12F;
    private static final float TAIL_UNTIL = 0.45F;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    private final LivingEntity target;
    private final Vec3 middle;
    private final Vec3 flew;
    private final Vec3 aside;
    private final Wake chest = new Wake(0.12);
    private final Scatter thrown;

    /** @param feet where the server has him @param flew the way he flew, level and one block long */
    static void at(@Nullable LivingEntity target, Vec3 feet, Vec3 flew, int seed) {
        if (target != null && EffectSwitches.REBOUND.isOn()) {
            DrawnEffects.start(new SealInTheAir(target, feet, flew, RandomSource.create(seed)), 0.0F);
        }
    }

    private SealInTheAir(LivingEntity target, Vec3 feet, Vec3 flew, RandomSource random) {
        this.target = target;
        this.flew = flew;
        this.aside = flew.cross(UP).normalize();
        this.middle = feet.add(0.0, target.getBbHeight() * 0.55, 0.0).add(flew.scale(target.getBbWidth() / 2.0 + 0.2));
        this.thrown = Scatter.of(middle, feet.y, flew.reverse().add(0.0, 0.2, 0.0).normalize(), 12, 4.0, 0.08, 0.5, EffectColors.CURSED_ENERGY, random);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (target.isRemoved()) {
            return false;
        }
        if (seconds < LASTS) {
            seal(brush, seconds);
        }
        if (seconds >= TAIL_FROM && seconds < TAIL_UNTIL) {
            chest.goesOn(target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.6, 0.0), seconds);
        }
        boolean goesOn = chest.draw(brush, seconds);
        goesOn |= thrown.draw(brush, seconds);
        return goesOn || seconds < LASTS;
    }

    private void seal(Brush brush, double seconds) {
        double open = Math.min(1.0, seconds / OPENS);
        double closes = Math.clamp((seconds - CLOSES_FROM) / (LASTS - CLOSES_FROM), 0.0, 1.0);
        double reach = REACH * (0.35 + 0.65 * open) * (1.0 - 0.25 * closes);
        double thick = THICK * (1.0 - closes) + 0.004;
        double deep = DEEP * Math.sin(Math.PI * Math.min(1.0, seconds / GIVES));
        double turned = TURNS * seconds;
        for (int part = 0; part < RING_PARTS; part++) {
            brush.bar(onIt(reach, angle(part, RING_PARTS) - turned, reach, deep), onIt(reach, angle(part + 1, RING_PARTS) - turned, reach, deep), thick, thick, EffectColors.CURSED_ENERGY, 1);
        }
        for (int square = 0; square < 2; square++) {
            for (int side = 0; side < 4; side++) {
                Vec3 from = flat(reach, angle(side, 4) + square * Math.PI / 4.0 + turned);
                Vec3 to = flat(reach, angle(side + 1, 4) + square * Math.PI / 4.0 + turned);
                // In parts, so that the lines bend with it as it gives.
                for (int part = 0; part < PARTS_OF_A_SIDE; part++) {
                    brush.bar(bent(from.lerp(to, part / (double) PARTS_OF_A_SIDE), reach, deep), bent(from.lerp(to, (part + 1.0) / PARTS_OF_A_SIDE), reach, deep),
                        thick * 0.75, thick * 0.75, EffectColors.CURSED_ENERGY, 2);
                }
            }
        }
    }

    private static double angle(int part, int of) {
        return 2.0 * Math.PI * part / of;
    }

    /** A point of the flat seal, seen from its middle. */
    private Vec3 flat(double away, double angle) {
        return aside.scale(away * Math.cos(angle)).add(UP.scale(away * Math.sin(angle)));
    }

    private Vec3 onIt(double away, double angle, double reach, double deep) {
        return bent(flat(away, angle), reach, deep);
    }

    /** Where this point is in the world: the nearer to the middle, the further it gives. */
    private Vec3 bent(Vec3 flat, double reach, double deep) {
        return middle.add(flat).add(flew.scale(deep * Math.max(0.0, 1.0 - flat.length() / reach)));
    }
}
