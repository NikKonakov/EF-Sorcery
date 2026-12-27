package com.sorcery.epicfightsorcery.client.fx;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * A shot that a guard without cursed energy has stopped. Blocked, it bounces off the arm with a few grey plates and falls beside him. Parried,
 * the arm throws it off with a gold blade and it has a thin gold tail. If he gets out of its way, blocks run behind it for as long as it is
 * level with him: gold after a parry, grey after a block.
 */
final class StoppedShot implements DrawnEffect {

    private static final double LASTS = 0.6;
    private static final double TAIL_FOR = 0.35;
    /** It has gone past, or never came, at the latest after so many seconds. */
    private static final double PASSES_WITHIN = 1.0;
    private static final int BLOCKS_BEHIND = 4;
    /** Blocks before and behind him in which it is level with him, and half of that in which the blocks are whole. */
    private static final double LEVEL = 0.95;
    private static final double HARDLY_MOVES = 0.1;

    /** Shots that go past somebody who has got out of their way: without this the client would let them hit him all the same, and they would bounce back. */
    private static final Set<Entity> PASSES = Collections.newSetFromMap(new WeakHashMap<>());

    private final Entity player;
    private final Entity shot;
    private final boolean parried;
    private final Vec3 place;
    private final Vec3 goes;
    private final RandomSource random;
    private final GuardPieces.Plates plates;
    private final Wake tail = new Wake(0.085, EffectColors.GOLD);
    @Nullable private GuardPieces.Lead lead;
    private float levelAt = Float.MAX_VALUE;
    private Vec3 beside = Vec3.ZERO;

    /**
     * @param place where the arm meets it
     * @param goes  the way it is sent off, one block long; {@link Vec3#ZERO} = he gets out of its way
     */
    static void at(ClientLevel level, @Nullable Entity player, int shot, boolean parried, Vec3 place, Vec3 goes, int seed) {
        Entity stopped = level.getEntity(shot);
        if (stopped != null && goes == Vec3.ZERO) {
            PASSES.add(stopped);
        }
        if (player != null && stopped != null && (parried ? EffectSwitches.PLAIN_PARRY : EffectSwitches.PLAIN_BLOCK).isOn()) {
            DrawnEffects.start(new StoppedShot(player, stopped, parried, place, goes, RandomSource.create(seed)), 0.0F);
        }
    }

    static void onImpact(ProjectileImpactEvent event) {
        if (event.getProjectile().level().isClientSide() && PASSES.contains(event.getProjectile()) && event.getRayTraceResult() instanceof EntityHitResult) {
            event.setCanceled(true);
        }
    }

    private StoppedShot(Entity player, Entity shot, boolean parried, Vec3 place, Vec3 goes, RandomSource random) {
        this.player = player;
        this.shot = shot;
        this.parried = parried;
        this.place = place;
        this.goes = goes;
        this.random = random;
        this.plates = new GuardPieces.Plates(4, 0.62, 0.17, 0.24, -0.2, random);
        this.lead = goes == Vec3.ZERO || !parried ? null : new GuardPieces.Lead(goes, 0.78, 0.13, 0.17, 11, 5.5, 0.45, random);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player)) {
            return false;
        }
        Vec3 now = shot.getPosition(partialTick).add(0.0, shot.getBbHeight() / 2.0, 0.0);
        if (goes == Vec3.ZERO) {
            return passes(brush, now, seconds);
        }
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        if (!parried) {
            GuardPieces.touch(brush, place, ahead, 0.24, seconds / 0.07);
            plates.draw(brush, place, ahead, seconds);
            return seconds < LASTS;
        }
        GuardPieces.star(brush, place, 0.24, GuardPieces.STAR, seconds);
        lead.draw(brush, place, seconds);
        if (seconds < TAIL_FOR && !shot.isRemoved() && now.subtract(place).dot(goes) > 0.2) {
            tail.goesOn(now, seconds);
        }
        return tail.draw(brush, seconds) || seconds < LASTS;
    }

    private boolean passes(Brush brush, Vec3 now, float seconds) {
        Vec3 motion = shot.getDeltaMovement();
        if (!shot.isRemoved() && motion.length() > HARDLY_MOVES) {
            Vec3 way = motion.normalize();
            for (int i = 0; i < BLOCKS_BEHIND; i++) {
                Vec3 middle = now.subtract(way.scale(0.86 + 0.30 * i));
                double off = Math.abs(middle.subtract(player.position()).dot(way));
                double wide = (0.135 - 0.026 * i) * (1.0 - GuardPieces.smooth((off - LEVEL * 0.45) / (LEVEL * 0.55)));
                if (wide > 0.0) {
                    brush.bar(middle.add(way.scale(0.09)), middle.subtract(way.scale(0.09)), wide, wide, parried ? EffectColors.GOLD : EffectColors.ASH, i < 2 ? 1 : 0);
                }
            }
            if (levelAt == Float.MAX_VALUE && now.subtract(player.position()).dot(way) > 0.0) {
                levelAt = seconds;
                beside = now;
                lead = new GuardPieces.Lead(way, 0.0, 0.0, 0.1, 7, 5.0, 0.35, random);
            }
        }
        if (parried && lead != null) {
            GuardPieces.star(brush, beside, 0.20, GuardPieces.STAR_BESIDE, seconds - levelAt);
            lead.draw(brush, beside, seconds - levelAt);
        }
        return seconds < (levelAt == Float.MAX_VALUE ? PASSES_WITHIN : levelAt + LASTS);
    }
}
