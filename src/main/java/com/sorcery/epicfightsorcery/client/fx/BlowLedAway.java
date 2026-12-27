package com.sorcery.epicfightsorcery.client.fx;

import java.util.HashMap;
import java.util.Map;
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
 * Redirect: a thick bow with a head takes the blow at his hand and carries it round into the other enemy. Then a low bow of small
 * blocks joins the heads of the two for as long as they fight each other.
 */
final class BlowLedAway implements DrawnEffect {

    private static final double RUNS = 0.13;
    /** The bow is gone so long after its head has arrived. */
    private static final double TAIL = 0.30;
    private static final int PIECES = 22;
    private static final double RING_LASTS = 0.22;

    private static final int LINKS = 9;
    private static final double JOINS_AT = 0.45;
    private static final double JOINS = 0.18;
    private static final double PARTS = 0.20;
    private static final double RISES = 0.26;
    /** Further apart than this the two no longer fight each other in a way that could be seen. */
    private static final double TOO_FAR = 12.0;

    /** Whose blow was led away last, by network id: a new chain takes the place of the old one. */
    private static final Map<Integer, BlowLedAway> SEEN = new HashMap<>();

    private final LivingEntity striker;
    private final LivingEntity other;
    private final Vec3 hand;
    private final Vec3 bend;
    private final Vec3 arrives;
    private final Vec3 way;
    private final Scatter thrown;
    private final double parts;

    /** @param ticks in which the two fight each other */
    static void at(@Nullable Entity player, @Nullable LivingEntity striker, @Nullable Entity other, int ticks, int seed) {
        LivingEntityPatch<?> patch = player == null || !EffectSwitches.REDIRECT.isOn() ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch != null && striker != null && other instanceof LivingEntity living) {
            BlowLedAway led = new BlowLedAway(patch, striker, living, ticks / 20.0, RandomSource.create(seed));
            if (DrawnEffects.start(led, 0.0F)) {
                SEEN.put(striker.getId(), led);
                SEEN.put(living.getId(), led);
            }
        }
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    /** Neither of the two was led into somebody else since. */
    private boolean isTheLast() {
        return SEEN.get(striker.getId()) == this && SEEN.get(other.getId()) == this;
    }

    private BlowLedAway(LivingEntityPatch<?> patch, LivingEntity striker, LivingEntity other, double seconds, RandomSource random) {
        this.striker = striker;
        this.other = other;
        Pose pose = patch.getAnimator().getPose(1.0F);
        Vec3 right = Limb.RIGHT_ARM.at(patch, pose, 1.0, 1.0F);
        Vec3 left = Limb.LEFT_ARM.at(patch, pose, 1.0, 1.0F);
        Vec3 blow = LimbPlace.chestOf(striker, 1.0F);
        this.hand = right.distanceToSqr(blow) < left.distanceToSqr(blow) ? right : left;
        Vec3 ahead = blow.subtract(hand).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 over = LimbPlace.chestOf(other, 1.0F).subtract(hand);
        Vec3 aside = ahead.cross(new Vec3(0.0, 1.0, 0.0));
        aside = aside.dot(over) < 0.0 ? aside.reverse() : aside;
        // Out to the side and back past him, so that the bow stands clear of his own back.
        this.bend = hand.add(aside.scale(0.80)).subtract(ahead.scale(0.50)).add(0.0, 0.28, 0.0);
        this.arrives = LimbPlace.chestOf(other, 1.0F).subtract(over.normalize().scale(other.getBbWidth() * 0.4));
        this.way = arrives.subtract(bend).normalize();
        this.parts = seconds;
        this.thrown = Scatter.of(arrives, other.getY(), way, 14, 5.0, 0.10, 0.6, EffectColors.CURSED_ENERGY, random);
    }

    private Vec3 at(double share) {
        return hand.scale((1.0 - share) * (1.0 - share)).add(bend.scale(2.0 * share * (1.0 - share))).add(arrives.scale(share * share));
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seconds < RUNS + TAIL) {
            bow(brush, seconds);
        }
        brush.energyRing(arrives.subtract(way.scale(0.15)), way, (seconds - RUNS) / RING_LASTS, 0.10, 0.55, 0.16);
        boolean goesOn = thrown.draw(brush, seconds - RUNS) || seconds < RUNS + TAIL;
        if (seconds < parts && isTheLast() && DrawnEffects.isThere(striker) && DrawnEffects.isThere(other) && striker.distanceTo(other) < TOO_FAR) {
            links(brush, seconds, partialTick);
            goesOn = true;
        }
        if (!goesOn) {
            SEEN.remove(striker.getId(), this);
            SEEN.remove(other.getId(), this);
        }
        return goesOn;
    }

    private void bow(Brush brush, float seconds) {
        double head = Math.min(1.0, seconds / RUNS);
        double tail = Math.max(0.0, (seconds - 0.16) / (RUNS + 0.16));
        for (int i = 0; i < PIECES; i++) {
            double from = (double) i / PIECES;
            double to = (i + 1.0) / PIECES;
            if (to <= head + 1.0E-6 && from >= tail) {
                // Thicker and brighter towards its head.
                double fresh = (from - tail) / Math.max(head - tail, 1.0E-3);
                Vec3 begins = at(from);
                Vec3 ends = at(to);
                brush.bar(begins, ends.add(ends.subtract(begins).scale(0.12)), 0.06 + 0.17 * fresh, 0.06 + 0.17 * fresh, EffectColors.CURSED_ENERGY, fresh > 0.8 ? 2 : fresh > 0.4 ? 1 : 0);
            }
        }
        if (head < 1.0) {
            Vec3 tip = at(head);
            brush.bar(tip, tip.add(tip.subtract(at(head - 0.03)).normalize().scale(0.30)), 0.36, 0.0, EffectColors.CURSED_ENERGY, 2);
        }
    }

    private void links(Brush brush, float seconds, float partialTick) {
        double reached = Mth.clamp((seconds - JOINS_AT) / JOINS, 0.0, 1.0);
        double large = Mth.clamp((parts - seconds) / PARTS, 0.0, 1.0);
        Vec3 from = overTheHead(striker, partialTick);
        Vec3 to = overTheHead(other, partialTick);
        for (int i = 0; i < LINKS; i++) {
            double share = (i + 0.5) / LINKS;
            if (share <= reached) {
                // A light runs from the one to the other.
                boolean lit = ((seconds * 1.4 - share) % 1.0 + 1.0) % 1.0 < 0.22;
                brush.block(from.lerp(to, share).add(0.0, RISES * 4.0 * share * (1.0 - share), 0.0), (lit ? 0.085 : 0.070) * large, new Quaternionf().rotationY(0.4F * i),
                    lit ? EffectColors.WHITE : EffectColors.CURSED_ENERGY);
            }
        }
    }

    private static Vec3 overTheHead(LivingEntity somebody, float partialTick) {
        return somebody.getPosition(partialTick).add(0.0, somebody.getBbHeight() + 0.12, 0.0);
    }
}
