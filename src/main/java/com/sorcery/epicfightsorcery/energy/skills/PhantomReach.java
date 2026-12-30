package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Phantom reach, a variation of the {@link Pierce}: a blow that would meet nobody grows a fist of energy and meets the enemy straight ahead of it.
 * That enemy is handed to Epic Fight as if the fist itself had touched him ({@code mixin/AttackPhaseMixin}), so it is a whole blow of the player
 * with its damage, its stun and its sound, and nothing of that is written a second time here.
 */
public final class PhantomReach {
    private PhantomReach() {}

    /** So far the longest of the ordinary hits comes by itself, body to body: measured by {@code VariationGameTests}. Whoever is nearer is left to the fist. */
    public static final double FIST_REACHES = 1.6;
    /** Half as wide as the lane the fist flies in, without the body it meets: a fist is no wave. */
    private static final double HALF_LANE = 0.4;

    private static final OncePerSwing GREW = new OncePerSwing();

    /** Server, each tick a blow can meet somebody. @param met whom it meets by itself @return those, or the one the fist of energy reaches */
    public static List<Entity> reached(LivingEntityPatch<?> anybody, AttackAnimation attack, List<Entity> met) {
        if (!(anybody instanceof ServerPlayerPatch patch) || !EnergySkill.PHANTOM_REACH.has(patch.getOriginal())
                || met.stream().anyMatch(LivingEntity.class::isInstance) || !patch.getCurrentlyActuallyHitEntities().isEmpty()
                || !Pierce.isItsBlow(patch, attack.getAccessor())) {
            return met;
        }
        ServerPlayer player = patch.getOriginal();
        if (GREW.isDoneInSwing(player) || !EnergySkill.PHANTOM_REACH.canPay(player)) {
            return met;
        }
        Optional<LivingEntity> enemy = ahead(player, patch.getYRot());
        if (enemy.isEmpty() || !EnergySkill.PHANTOM_REACH.pay(player)) {
            return met;
        }
        GREW.done(player);
        SpecialFx.fistGrows(player, enemy.get());
        EnergyVoice.flaresUp(player);
        FightLog.note(player, "Phantom reach meets " + enemy.get().getName().getString() + ".");
        return List.of(enemy.get());
    }

    /** The nearest enemy straight ahead, when he is out of the reach of the fist and within that of the energy. Public for the GameTests. */
    public static Optional<LivingEntity> ahead(ServerPlayer player, float yaw) {
        double most = FIST_REACHES + SorceryConfig.ENERGY_SKILLS.phantomReachBlocks.get();
        Vec3 way = SpecialPaths.ahead(yaw);
        double room = most + 3.0; // Wide bodies stand with their middle farther away than their skin.
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(room, 0.0, room),
                other -> other != player && other.isAlive() && BlowTargets.isMeant(player, other)
                    && EnergyRules.isInLane(other.getX() - player.getX(), other.getZ() - player.getZ(), way.x, way.z, HALF_LANE, other.getBbWidth())
                    && gap(player, other) <= most && player.hasLineOfSight(other))
            .stream().min(Comparator.comparingDouble(other -> gap(player, other)))
            .filter(nearest -> gap(player, nearest) > FIST_REACHES);
    }

    /** Blocks between the two bodies, seen from above. */
    private static double gap(ServerPlayer player, LivingEntity other) {
        return other.position().subtract(player.position()).horizontalDistance() - (player.getBbWidth() + other.getBbWidth()) / 2.0;
    }
}
