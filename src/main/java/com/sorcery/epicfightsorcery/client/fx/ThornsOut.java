package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Thorns shoot out of the raised guard at whoever struck it. Each leaves the forearms sideways, bends and stabs: so they are seen from
 * behind his back too, where his own body hides everything that goes straight ahead.
 */
final class ThornsOut implements DrawnEffect {

    private static final double LASTS = 0.32;
    /** They go back into the arms from here on. */
    private static final double BACK_FROM = 0.15;
    /** Seconds until a thorn has reached its bend, and from there the enemy. */
    private static final double TO_THE_BEND = 0.035;
    private static final double TO_THE_ENEMY = 0.045;
    private static final double WIDE = 0.15;
    /** Which way each leaves, in degrees from his right hand side upwards. None goes straight up or down. */
    private static final double[] LEAVE = {4.0, 38.0, 142.0, 176.0, 208.0, -28.0};
    private static final double PRICKS_AT = 0.05;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    /** One thorn. Right and up are its way out of the arms, across his way to the enemy; the bend is so many blocks out. */
    private record Thorn(double right, double up, double bend, float turned) {}

    private final LivingEntity player;
    private final LivingEntityPatch<?> patch;
    private final LivingEntity attacker;
    private final List<Thorn> thorns = new ArrayList<>();
    private final Scatter pricked;

    static void at(@Nullable Entity player, @Nullable LivingEntity attacker, int seed) {
        LivingEntityPatch<?> patch = player == null || attacker == null || !EffectSwitches.THORNS.isOn() ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch != null) {
            DrawnEffects.start(new ThornsOut(patch, attacker, RandomSource.create(seed)), 0.0F);
        }
    }

    private ThornsOut(LivingEntityPatch<?> patch, LivingEntity attacker, RandomSource random) {
        this.player = patch.getOriginal();
        this.patch = patch;
        this.attacker = attacker;
        for (double leaves : LEAVE) {
            double angle = Math.toRadians(leaves + 16.0 * random.nextDouble() - 8.0);
            thorns.add(new Thorn(Math.cos(angle), Math.sin(angle), 0.60 + 0.12 * random.nextDouble(), (float) angle));
        }
        pricked = Scatter.of(LimbPlace.chestOf(attacker, 1.0F), attacker.getY(), UP, 9, 2.4, 0.075, 0.3, EffectColors.CURSED_ENERGY, random);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player) || attacker.isRemoved()) {
            return false;
        }
        boolean goesOn = pricked.draw(brush, seconds - PRICKS_AT);
        if (seconds >= LASTS) {
            return goesOn;
        }
        Pose pose = patch.getAnimator().getPose(partialTick);
        Vec3 guard = Limb.RIGHT_ARM.at(patch, pose, 0.25, partialTick).lerp(Limb.LEFT_ARM.at(patch, pose, 0.25, partialTick), 0.5);
        Vec3 enemy = LimbPlace.chestOf(attacker, partialTick);
        Vec3 ahead = enemy.subtract(guard).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 right = ahead.cross(UP);
        double back = Mth.clamp((seconds - BACK_FROM) / (LASTS - 0.01 - BACK_FROM), 0.0, 1.0);
        double toTheBend = Math.min(1.0, seconds / TO_THE_BEND);
        double toTheEnemy = Mth.clamp((seconds - 0.03) / TO_THE_ENEMY, 0.0, 1.0);
        double wide = WIDE * (1.0 - 0.75 * back);
        for (Thorn thorn : thorns) {
            Vec3 out = right.scale(thorn.right()).add(0.0, thorn.up(), 0.0);
            Vec3 leaves = guard.add(out.scale(0.16));
            Vec3 bend = guard.add(out.scale(thorn.bend())).add(ahead.scale(0.22));
            Vec3 stabs = enemy.add(right.scale(0.20 * thorn.right())).add(0.0, 0.22 * thorn.up(), 0.0).subtract(ahead.scale(attacker.getBbWidth() * 0.35));
            brush.bar(leaves.lerp(bend, back), leaves.lerp(bend, Math.max(toTheBend, back)), wide, wide * 0.9, EffectColors.CURSED_ENERGY, 0);
            if (toTheEnemy > 0.0) {
                brush.thorn(bend.lerp(stabs, 0.6 * back), bend.lerp(stabs, Math.max(toTheEnemy, 0.62 * back)), wide * 0.95, EffectColors.CURSED_ENERGY, seconds < 0.12 ? 1 : 0);
                brush.block(bend, wide * 1.15, new Quaternionf().rotationY(thorn.turned()), EffectColors.CURSED_ENERGY);
            }
        }
        return true;
    }
}
