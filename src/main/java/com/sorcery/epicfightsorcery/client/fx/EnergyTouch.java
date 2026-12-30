package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * What the variations of the Thorns and the Pierce do between the player and one enemy. Four short looks out of the same rings and blocks, so that a tester
 * tells them apart by how they move: into the guard, down at the legs, shut round the body, out of the fist.
 */
final class EnergyTouch implements DrawnEffect {
    /** @param lasts seconds */
    enum Look {
        /** The guard draws the blow in. */
        KEPT(0.30),
        /** Rings sink down the enemy and hold his legs. */
        SLOWED(0.60),
        /** Two rings close round the enemy. */
        CRUSHED(0.30),
        /** A fist of energy flies on to the enemy. */
        GREW(0.32);

        private final double lasts;

        Look(double lasts) {
            this.lasts = lasts;
        }
    }

    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    /** So long the grown fist needs to its target: the blow meets in the same moment, so it may not lag behind. */
    private static final double FLIES = 0.06;
    private static final double FIST = 0.36;
    private static final int SINKING_RINGS = 3;

    private final Look look;
    private final LivingEntity enemy;
    /** At the chest of the player. */
    private final Vec3 from;
    /** At the body of the enemy, on the side of the player. */
    private final Vec3 to;
    private final Vec3 way;
    @Nullable
    private final Scatter thrown;

    static void at(ClientLevel level, int playerId, @Nullable Entity other, Look look, int seed) {
        boolean shown = look == Look.KEPT || look == Look.SLOWED ? EffectSwitches.THORNS.isOn() : EffectSwitches.PIERCE.isOn();
        if (shown && level.getEntity(playerId) instanceof LivingEntity player && other instanceof LivingEntity enemy) {
            DrawnEffects.start(new EnergyTouch(look, player, enemy, RandomSource.create(seed)), 0.0F);
        }
    }

    private EnergyTouch(Look look, LivingEntity player, LivingEntity enemy, RandomSource random) {
        this.look = look;
        this.enemy = enemy;
        this.from = LimbPlace.chestOf(player, 1.0F);
        // Where he is seen: a blow may hold him in his place while he has been pushed away already.
        Vec3 middle = LimbPlace.chestOf(enemy, 1.0F).add(HitStopClient.shownAt(enemy, 1.0F).subtract(enemy.getPosition(1.0F)));
        Vec3 between = middle.subtract(from);
        this.way = between.lengthSqr() < 1.0E-4 ? player.getLookAngle() : between.normalize();
        this.to = middle.subtract(way.scale(enemy.getBbWidth() * 0.4));
        this.thrown = look == Look.CRUSHED || look == Look.GREW
            ? Scatter.of(to, enemy.getY(), way, 10, 3.2, 0.09, 0.5, EffectColors.CURSED_ENERGY, random) : null;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double age = seconds / look.lasts;
        boolean goesOn = age < 1.0;
        if (goesOn) {
            switch (look) {
                case KEPT -> kept(brush, age);
                case SLOWED -> slowed(brush, age, partialTick);
                case CRUSHED -> crushed(brush, age);
                case GREW -> grew(brush, seconds);
            }
        }
        return thrown == null ? goesOn : thrown.draw(brush, seconds - (look == Look.GREW ? (float) FLIES : 0.0F)) | goesOn;
    }

    private void kept(Brush brush, double age) {
        Vec3 guard = from.add(way.scale(0.55));
        brush.energyRing(guard, way, age, 0.70, 0.12, 0.16);
        brush.energyRing(guard, way, (age - 0.3) / 0.7, 0.55, 0.08, 0.12);
    }

    private void slowed(Brush brush, double age, float partialTick) {
        Vec3 feet = enemy.getPosition(partialTick); // They stay with him: he may walk on in them.
        double round = enemy.getBbWidth() * 0.5 + 0.35;
        for (int i = 0; i < SINKING_RINGS; i++) {
            double of = (age - 0.15 * i) / 0.7;
            brush.energyRing(feet.add(0.0, 0.08 + enemy.getBbHeight() * 0.55 * Math.pow(1.0 - Math.clamp(of, 0.0, 1.0), 2.0), 0.0), UP, of, round * 1.25, round * 0.8, 0.12);
        }
    }

    private void crushed(Brush brush, double age) {
        double round = enemy.getBbWidth() * 0.5 + 0.55;
        brush.energyRing(to, way, age, round, 0.15, 0.20);
        brush.energyRing(to, UP, age, round, 0.25, 0.16);
    }

    private void grew(Brush brush, float seconds) {
        double flown = Math.min(1.0, (seconds + 0.015) / FLIES);
        double thins = Math.clamp((seconds - FLIES) / (look.lasts - FLIES), 0.0, 1.0);
        Vec3 fist = from.lerp(to, flown);
        double size = FIST * (1.0 - 0.75 * thins);
        Quaternionf turned = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float) way.x, (float) way.y, (float) way.z);
        brush.block(fist, size, turned, EffectColors.CURSED_ENERGY);
        // The arm it grew out of, thin where it leaves him.
        brush.bar(from.lerp(fist, thins), fist, 0.05, size * 0.55, EffectColors.CURSED_ENERGY, 1);
        brush.energyRing(to, way, (seconds - FLIES) / 0.22, 0.15, 0.65, 0.16);
    }
}
