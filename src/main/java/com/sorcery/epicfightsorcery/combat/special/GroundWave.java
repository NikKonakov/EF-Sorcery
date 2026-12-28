package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The wave of cursed energy that the Powerhouse tears out of the floor after his blow on the ground, with Focus ({@link PowerhouseForms.TearsOutAWave}): a
 * ring that starts where the fists came down and runs outward. Each enemy is hit once, when its front gets to
 * him: energy damage of the second impact's own type, its stagger, and a push away from the middle. It is the late
 * second impact of Divergent Fist, spread over the ground.
 * <p>
 * It belongs to a place and not to an enemy, and once it has left it runs on without the player. Server only.
 */
final class GroundWave implements LeftBehind {

    private static final int TICKS_PER_SECOND = 20;

    private final ServerLevel level;
    private final Vec3 middle;
    private final double reach;
    /** Who stood under the blow gets the whole energy, everybody else a part. */
    private final SharedEnergy energy;

    private final Set<LivingEntity> met = new HashSet<>();
    /** Ticks since it left. */
    private int age;

    /**
     * @param energy 0 to 1, before the armor weakens it
     * @param main   who stood under the blow; null = nobody
     */
    GroundWave(ServerPlayer player, Vec3 middle, double reach, StyleStep step, float energy, @Nullable LivingEntity main) {
        this.level = player.serverLevel();
        this.middle = middle;
        this.reach = reach;
        this.energy = new SharedEnergy(step, energy, main, DamageKey.WAVE_OTHERS_SHARE);
    }

    /** Is an enemy within this reach, so that a wave makes sense? */
    static boolean wouldMeet(ServerPlayer player, Vec3 middle, double reach) {
        return !enemiesWithin(player, middle, reach).isEmpty();
    }

    private static List<LivingEntity> enemiesWithin(ServerPlayer player, Vec3 middle, double reach) {
        return FloorWave.touchedFromTheMiddle(player, middle, reach).stream().filter(other -> BlowTargets.isEnemy(player, other)).toList();
    }

    /** Over once it has reached its edge. */
    @Override
    public boolean runsOn(ServerPlayer player) {
        if (!player.isAlive() || player.level() != level) {
            return false;
        }
        int lasts = Math.max(1, (int) Math.round(SorceryConfig.SPECIAL.chargedWaveSeconds.get() * TICKS_PER_SECOND));
        if (age == 0) {
            leave(player);
            SpecialFx.energyRunsOut(player, middle, reach, lasts);
        }
        double front = SpecialRules.frontOfWave(reach, age, lasts);
        for (LivingEntity other : enemiesWithin(player, middle, front)) {
            if (met.add(other)) {
                hit(player, other);
            }
        }
        age++;
        return age < lasts;
    }

    /** The parts are fixed now: whoever walks into the wave later gets only what is left. */
    private void leave(ServerPlayer player) {
        energy.isSharedBy((int) enemiesWithin(player, middle, reach).stream().filter(other -> !energy.isMeantFor(other)).count());
        FloorWave.crack(player, middle, reach);
    }

    private void hit(ServerPlayer player, LivingEntity other) {
        // Whoever lies already takes the damage and stays down.
        boolean lies = Stuns.isKnockedDown(other);
        DivergentFist.Impact impact = energy.strikes(player, other).orElse(null);
        // While the picture of a Black Flash stands, what becomes of him is its own.
        if (impact == null || FlashHold.isHeld(other)) {
            return;
        }
        if (impact.landed() && other.isAlive() && !lies) {
            SpecialEffects.push(other, SorceryConfig.SPECIAL.chargedPushBlocks.get().floatValue(), middle);
        }
        HoldStun.seriesOver(other);
    }
}
