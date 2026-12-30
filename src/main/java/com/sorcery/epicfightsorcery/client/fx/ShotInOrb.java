package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * The Arrow Catch: a shot he parried goes from his arm to his right shoulder and waits there between turning violet blocks, pointing ahead. In its last
 * second the blocks fall apart. When he strikes it bursts out of them; the shot itself is a real one again then ({@link TailOfAShot} follows it).
 * <p>
 * The orb is beside his head and a little ahead, so that it hides neither his fist nor the enemy, and in first person it is at the edge of the picture.
 */
final class ShotInOrb implements DrawnEffect {

    private static final int BLOCKS = 8;
    private static final double SIZE = 0.07;
    private static final double WIDE = 0.25;
    /** Seconds from his arm to his shoulder, after the shot has turned round there. */
    private static final double TURNS_ROUND = 0.10;
    private static final double GOES_UP = 0.20;
    private static final float FALLS_APART = 1.0F;
    private static final double BESIDE = 0.55;
    private static final double AHEAD = 0.2;
    private static final double AHEAD_IN_HIS_OWN_VIEW = 0.95;
    /** As a share of his height. */
    private static final double HIGH = 0.86;
    private static final double HALF_A_SHOT = 0.27;
    private static final double BURST_RING_LASTS = 0.22;
    private static final float TICKS_PER_SECOND = 20.0F;

    /** Those that wait, so that the one of the player who strikes is found. A client sees few at once. */
    private static final List<ShotInOrb> WAITING = new ArrayList<>();

    private final LivingEntity player;
    private final Vec3 arm;
    private final float lasts;
    @Nullable private Vec3 way;
    private int seed;
    private float leftAt;
    private Vec3 leftFrom = Vec3.ZERO;
    @Nullable private Scatter burst;

    /** @param arm where it was parried */
    static void at(@Nullable Entity somebody, Vec3 arm, int ticks) {
        WAITING.removeIf(orb -> !DrawnEffects.isThere(orb.player) || orb.player == somebody);
        if (somebody instanceof LivingEntity player && EffectSwitches.RICOCHET.isOn()) {
            ShotInOrb orb = new ShotInOrb(player, arm, ticks / TICKS_PER_SECOND);
            if (DrawnEffects.start(orb, 0.0F)) {
                WAITING.add(orb);
            }
        }
    }

    /** He has struck, and it is gone. @param way where to */
    static void goesOff(int playerId, Vec3 way, int seed) {
        WAITING.stream().filter(orb -> orb.player.getId() == playerId).forEach(orb -> {
            orb.way = way;
            orb.seed = seed;
        });
        WAITING.removeIf(orb -> orb.way != null);
    }

    private ShotInOrb(LivingEntity player, Vec3 arm, float lasts) {
        this.player = player;
        this.arm = arm;
        this.lasts = lasts;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player)) {
            return false;
        }
        if (way != null) {
            return bursts(brush, seconds, partialTick, way);
        }
        float left = lasts - seconds;
        if (left <= 0.0F) {
            WAITING.remove(this);
            return false;
        }
        Vec3 ahead = SpecialPaths.ahead(bodyYaw(partialTick));
        double up = Mth.clamp((seconds - TURNS_ROUND) / GOES_UP, 0.0, 1.0);
        Vec3 place = arm.lerp(shoulder(partialTick), up * up * (3.0 - 2.0 * up)).add(0.0, 0.3 * Math.sin(up * Math.PI), 0.0);
        double whole = Math.min(1.0, left / FALLS_APART);
        for (int i = 0; i < BLOCKS; i++) {
            double angle = i * 2.399 + seconds * 5.0;
            double high = (i + 0.5) / BLOCKS * 2.0 - 1.0;
            double round = Math.sqrt(1.0 - high * high);
            // They drift outwards and grow small as its time runs out.
            Vec3 aside = new Vec3(Math.cos(angle) * round, high, Math.sin(angle) * round).scale(WIDE * (1.6 - 0.6 * whole));
            brush.block(place.add(aside), SIZE * whole, new Quaternionf().rotationXYZ((float) angle, i, 0.0F), i % 4 == 0 ? EffectColors.WHITE : EffectColors.CURSED_ENERGY);
        }
        if (up > 0.0) {
            // Until then the real shot is seen at his arm.
            brush.bar(place.subtract(ahead.scale(HALF_A_SHOT)), place.add(ahead.scale(HALF_A_SHOT)), 0.05 * whole, 0.02 * whole, EffectColors.WHITE, 1);
        }
        return true;
    }

    private boolean bursts(Brush brush, float seconds, float partialTick, Vec3 goes) {
        if (burst == null) {
            leftAt = seconds;
            leftFrom = shoulder(partialTick);
            burst = Scatter.of(leftFrom, player.getY(), goes, 12, 5.0, 0.08, 0.4, EffectColors.CURSED_ENERGY, RandomSource.create(seed));
        }
        float since = seconds - leftAt;
        brush.energyRing(leftFrom, goes, since / BURST_RING_LASTS, 0.1, 0.55, 0.16);
        return burst.draw(brush, since) | since < BURST_RING_LASTS;
    }

    private Vec3 shoulder(float partialTick) {
        Vec3 ahead = SpecialPaths.ahead(bodyYaw(partialTick));
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        return player.getPosition(partialTick).add(0.0, player.getBbHeight() * HIGH, 0.0).add(right.scale(BESIDE))
            .add(ahead.scale(LimbPlace.isHisOwnView(player) ? AHEAD_IN_HIS_OWN_VIEW : AHEAD));
    }

    private float bodyYaw(float partialTick) {
        return Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
    }
}
