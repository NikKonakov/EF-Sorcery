package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The Warding Ring on the ground: a violet circle with a thinner one inside, and thorns that go slowly round between them. The thorns say that it will
 * still parry. When it has, they burst out where the blow came from and only a thin pale circle stays. In its last second it goes out bit by bit.
 * <p>
 * It is flat, so it hides neither the enemy nor his fist, and it follows steps in the ground.
 */
final class RingOnTheFloor implements DrawnEffect {

    private static final double TICKS_PER_SECOND = 20.0;
    private static final double GROWS = 0.3;
    private static final double GOES_OUT = 1.0;
    private static final int PARTS = 40;
    private static final int THORNS = 8;
    private static final double THICK = 0.10;
    private static final double INNER = 0.84;
    private static final double THORN_HIGH = 0.45;
    private static final double TURNS = 0.35;
    /** Seconds in which the whole circle is bright after a parry. */
    private static final double FLASHES = 0.25;
    private static final double RING_LASTS = 0.35;

    /** The rings that lie on the ground now, for the moment one of them parries. */
    private static final List<RingOnTheFloor> LYING = new ArrayList<>();

    private final LivingEntity player;
    private final Vec3 middle;
    private final double reach;
    private final double lasts;
    private final CircleOnTheFloor edge;
    /** What it has parried: set from outside, and begins with the next picture. */
    @Nullable
    private Parry parry;

    /** @param since the second of the effect it began in; below 0 until it is drawn first */
    private record Parry(Vec3 at, Vec3 out, Scatter thrown, double since) {}

    static void at(ClientLevel level, @Nullable Entity somebody, Vec3 middle, double reach, int ticks) {
        LYING.removeIf(ring -> !DrawnEffects.isThere(ring.player) || ring.player == somebody);
        if (somebody instanceof LivingEntity player && EffectSwitches.WARDING_RING.isOn()) {
            RingOnTheFloor ring = new RingOnTheFloor(level, player, middle, reach, ticks / TICKS_PER_SECOND);
            if (DrawnEffects.start(ring, 0.0F)) {
                LYING.add(ring);
            }
        }
    }

    static void parries(int playerId, Vec3 at, Vec3 out, int seed) {
        LYING.stream().filter(ring -> ring.player.getId() == playerId).forEach(ring -> ring.parry = new Parry(at, out,
            Scatter.of(at, ring.middle.y, out.add(0.0, 0.5, 0.0).normalize(), 16, 5.0, 0.09, 0.6, EffectColors.CURSED_ENERGY, RandomSource.create(seed)), -1.0));
    }

    static void forgetAll() {
        LYING.clear();
    }

    private RingOnTheFloor(ClientLevel level, LivingEntity player, Vec3 middle, double reach, double lasts) {
        this.player = player;
        this.middle = middle;
        this.reach = reach;
        this.lasts = lasts;
        this.edge = new CircleOnTheFloor(level, middle, reach, PARTS);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seconds >= lasts || !DrawnEffects.isThere(player) || !player.isAlive()) {
            LYING.remove(this);
            return false;
        }
        if (parry != null && parry.since() < 0.0) {
            parry = new Parry(parry.at(), parry.out(), parry.thrown(), seconds);
        }
        double sinceParry = parry == null ? -1.0 : seconds - parry.since();
        circles(brush, seconds, sinceParry);
        if (parry == null) {
            thorns(brush, seconds);
        } else {
            brush.energyRing(parry.at(), parry.out(), sinceParry / RING_LASTS, 0.2, 1.1, 0.12);
            parry.thrown().draw(brush, (float) sinceParry);
        }
        return true;
    }

    private void circles(Brush brush, double seconds, double sinceParry) {
        double wide = grown(seconds);
        // How many of its parts have gone out.
        double gone = Math.clamp((seconds - (lasts - GOES_OUT)) / GOES_OUT, 0.0, 1.0) * PARTS;
        boolean isSpent = sinceParry >= FLASHES;
        int bright = sinceParry >= 0.0 && !isSpent ? 3 : 1;
        for (int part = 0; part < PARTS; part++) {
            int next = (part + 1) % PARTS;
            // They go out in an order that jumps round the circle, so it breaks up on all sides at once.
            if ((part * 27) % PARTS < gone || !edge.hasGround(part) || !edge.hasGround(next)) {
                continue;
            }
            double thick = isSpent ? THICK * 0.5 : THICK;
            brush.bar(edge.at(part, reach * wide), edge.at(next, reach * wide), thick, thick, isSpent ? EffectColors.ASH : EffectColors.CURSED_ENERGY, bright);
            if (!isSpent) {
                brush.bar(edge.at(part, reach * wide * INNER), edge.at(next, reach * wide * INNER), thick * 0.5, thick * 0.5, EffectColors.CURSED_ENERGY, bright + 1);
            }
        }
    }

    private void thorns(Brush brush, double seconds) {
        double wide = grown(seconds);
        double high = THORN_HIGH * wide * Math.clamp((lasts - seconds) / GOES_OUT, 0.0, 1.0);
        if (high <= 0.0) {
            return;
        }
        for (int thorn = 0; thorn < THORNS; thorn++) {
            double part = (thorn / (double) THORNS + TURNS * seconds / (2.0 * Math.PI)) * PARTS;
            if (edge.hasGround(part)) {
                Vec3 foot = edge.at(part, reach * wide * (1.0 + INNER) / 2.0);
                brush.thorn(foot, foot.add(0.0, high, 0.0), THICK, EffectColors.CURSED_ENERGY, 1);
            }
        }
    }

    /** From 0.2 to 1: it runs out from his feet and slows down at its edge. */
    private static double grown(double seconds) {
        double left = 1.0 - Math.min(1.0, seconds / GROWS);
        return 1.0 - 0.8 * left * left;
    }
}
