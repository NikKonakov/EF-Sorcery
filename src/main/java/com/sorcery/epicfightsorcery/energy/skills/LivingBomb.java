package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Living Bomb: the second impact finds the enemy in flight, because the blow or a kick has thrown him, and with the skill key on it bursts out of him.
 * Whoever stands round him staggers. It hurts nobody: the damage stays with the second impact.
 */
public final class LivingBomb {
    private LivingBomb() {}

    /** So far over the floor he counts as thrown up. */
    private static final double OFF_THE_FLOOR = 0.6;
    private static final int RUNS_OUT_TICKS = 6;

    /** Server, asked before the second impact strikes: that pushes him too. */
    public static boolean isThrown(LivingEntity target) {
        // A mob the game moves by itself is as fast as its speed says; for a player only his client knows, and the game keeps what it tells.
        Vec3 goes = target.getKnownMovement();
        return EnergyRules.fliesFastEnough(goes.horizontalDistance(), SorceryConfig.ENERGY_SKILLS.livingBombSpeed.get())
            || !target.onGround() && target.level().noCollision(target, target.getBoundingBox().expandTowards(0.0, -OFF_THE_FLOOR, 0.0));
    }

    /** Server. The second impact has met an enemy in flight. @return how many stagger */
    public static int bursts(ServerPlayer player, LivingEntity target) {
        double reach = SorceryConfig.ENERGY_SKILLS.livingBombReach.get();
        List<LivingEntity> round = player.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(reach),
            other -> other != target && other.isAlive() && other.distanceTo(target) <= reach && BlowTargets.isEnemy(player, other));
        // With nobody there it would burn energy for nothing.
        if (round.isEmpty() || !EnergySkill.LIVING_BOMB.takesWithTheKey(player)) {
            return 0;
        }
        float seconds = SorceryConfig.ENERGY_SKILLS.livingBombSeconds.get().floatValue();
        int staggered = 0;
        for (LivingEntity other : round) {
            staggered += Stuns.stagger(other, seconds) ? 1 : 0;
        }
        // They stand on the floor, and he may fly high over it.
        Vec3 middle = target.position();
        BlockHitResult floor = player.level().clip(new ClipContext(middle, middle.subtract(0.0, reach, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
        SpecialFx.energyRunsOut(player, floor.getLocation(), reach, RUNS_OUT_TICKS);
        EnergyVoice.flaresUp(player);
        FightLog.add(player, "Living bomb: " + staggered + " stagger", round.size() + " enemies within " + reach + " blocks of " + target.getName().getString() + ".");
        return staggered;
    }
}
