package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.DamageKey;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.feat.FeatGrants;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The wave of cursed energy that a charged blow on the floor sends out (the author's picks of 2026-12-24): a
 * ring that starts where the fists came down and runs outward. Each enemy is hit once, when its front gets to
 * him: energy damage of the second impact's own type, its stagger, and a push away from the middle. It is the late
 * second impact of Divergent Fist, spread over the ground.
 * <p>
 * It belongs to a place and not to an enemy, and once it has left it runs on without the player. Server only.
 */
final class GroundWave {

    private static final int TICKS_PER_SECOND = 20;
    /** Dots of the stand-in ring for each block of its radius. */
    private static final double DOTS_PER_BLOCK = 5.0;

    private final ServerLevel level;
    private final Vec3 middle;
    private final double reach;
    private final StyleStep step;
    private final float energy;
    /** Who stood under the blow: he gets the whole energy, everybody else a part. */
    @Nullable
    private final LivingEntity main;

    private final Set<LivingEntity> met = new HashSet<>();
    /** Ticks since it left; below 0 it still waits. */
    private int age;
    private float shareOfEach;
    /** What the others together may still get, as a part of the energy. */
    private float leftForOthers = 1.0F;
    private boolean killed;

    /**
     * @param energy 0 to 1, before the armor weakens it
     * @param main   who stood under the blow; null = nobody
     */
    GroundWave(ServerPlayer player, Vec3 middle, double reach, StyleStep step, float energy, @Nullable LivingEntity main) {
        this.level = player.serverLevel();
        this.middle = middle;
        this.reach = reach;
        this.step = step;
        this.energy = energy;
        this.main = main;
    }

    /** Is an enemy within this reach, so that a wave makes sense? */
    static boolean wouldMeet(ServerPlayer player, Vec3 middle, double reach) {
        return !enemiesWithin(player, middle, reach).isEmpty();
    }

    private static List<LivingEntity> enemiesWithin(ServerPlayer player, Vec3 middle, double reach) {
        return FloorWave.touchedFromTheMiddle(player, middle, reach).stream().filter(other -> FloorWave.isEnemyOf(player, other)).toList();
    }

    boolean wouldMeetSomebody(ServerPlayer player) {
        return player.level() == level && wouldMeet(player, middle, reach);
    }

    /** It leaves by itself after so many ticks; 0 = in this one. */
    GroundWave leavingIn(int ticks) {
        age = -ticks;
        return this;
    }

    /** One tick. @return false once it has reached its edge, or when the player died or went to another world */
    boolean runsOn(ServerPlayer player) {
        if (!player.isAlive() || player.level() != level) {
            return false;
        }
        if (age < 0) {
            age++;
            return true;
        }
        if (age == 0) {
            leave(player);
        }
        int lasts = Math.max(1, (int) Math.round(SorceryConfig.SPECIAL.chargedWaveSeconds.get() * TICKS_PER_SECOND));
        double front = SpecialRules.frontOfWave(reach, age, lasts);
        for (LivingEntity other : enemiesWithin(player, middle, front)) {
            if (met.add(other)) {
                hit(player, other);
            }
        }
        standInRing(front);
        age++;
        return age < lasts;
    }

    /** The parts are fixed now: whoever walks into the wave later gets only what is left. */
    private void leave(ServerPlayer player) {
        int others = (int) enemiesWithin(player, middle, reach).stream().filter(other -> other != main).count();
        shareOfEach = SpecialRules.shareOfOthers(Math.max(1, others), SorceryConfig.BALANCE.damage(DamageKey.WAVE_OTHERS_SHARE));
        FloorWave.crack(player, middle, reach);
    }

    private void hit(ServerPlayer player, LivingEntity other) {
        float share = 1.0F;
        if (other != main) {
            share = Math.min(shareOfEach, leftForOthers);
            leftForOthers -= share;
        }
        if (!(share > 0.0F)) {
            return;
        }
        // Whoever lies already takes the damage and stays down.
        boolean lies = Stuns.isKnockedDown(other);
        // However many it kills, one wave is one kill for the style ladder. One that counts for nothing does not use it up.
        boolean counts = FeatGrants.mayEarn(player) && FeatGrants.counts(player, other);
        DivergentFist.Impact impact = DivergentFist.strikeInAWave(player, other, step, energy * share, !killed);
        killed |= impact.killed() && counts;
        if (impact.landed() && other.isAlive() && !lies) {
            SpecialEffects.push(other, SorceryConfig.SPECIAL.chargedPushBlocks.get().floatValue(), middle);
        }
        HoldStun.seriesOver(other);
    }

    /** STAND-IN, to be replaced by the mod's own effect: vanilla's violet sparks along the front. */
    private void standInRing(double front) {
        int dots = (int) Math.ceil(front * DOTS_PER_BLOCK);
        for (int dot = 0; dot < dots; dot++) {
            double angle = 2.0 * Math.PI * dot / dots;
            level.sendParticles(ParticleTypes.WITCH, middle.x + Math.cos(angle) * front, middle.y + 0.15, middle.z + Math.sin(angle) * front,
                1, 0.05, 0.05, 0.05, 0.0);
        }
    }
}
