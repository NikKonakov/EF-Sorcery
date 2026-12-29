package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * In a special of several blows only the last one kills: the blows before it ({@link SpecialHit#leavesHimAlive})
 * take no more than down to half a heart, and go on landing. Whoever they have spared so dies of the last blow, whatever he wears. And when it
 * lands on anybody, everybody else near him whom they have spared dies with that one ({@link #takesTheOthers}); after the spinning top everybody, wherever
 * he is by then and whether it lands or not ({@link SpecialHit#takesThemFromAnywhere}).
 * <p>
 * A tiny mob that a strengthened special is to tear apart is left alive by its first blow in the same way ({@link TornApart}).
 * <p>
 * Only the player's own blows are held back. Fire, another player and the second impact of an earlier punch still kill in between.
 */
final class LastBlowKills {
    private LastBlowKills() {}

    static void init() {
        // After Epic Fight has worked the damage out in its own listener, and after armor: what is left takes health, or absorption first.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LastBlowKills::beforeDamage);
    }

    private static void beforeDamage(LivingDamageEvent.Pre event) {
        // 0 for a blow a shield has stopped or that he is immune to: nothing is added to it.
        if (!(event.getNewDamage() > 0.0F) || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || !SpecialBlows.isStriking(player) || !MeleeHits.isBlowOf(event.getSource(), player)) {
            return;
        }
        LivingEntity target = event.getEntity();
        float damage = event.getNewDamage();
        float left = target.getHealth() + target.getAbsorptionAmount();
        SpecialCast cast = SpecialMoves.castOf(player);
        if (cast.torn.contains(target)) {
            event.setNewDamage(Math.max(damage, left));
        } else if (TornApart.keeps(player, cast, target)) {
            cast.torn.add(target);
            event.setNewDamage(SpecialRules.leavingHimAlive(damage, left));
        } else if (SpecialBlows.hitOfBlow().filter(SpecialHit::leavesHimAlive).isPresent()) {
            float sparing = SpecialRules.leavingHimAlive(damage, left);
            if (sparing < damage) {
                cast.spared.add(target);
                event.setNewDamage(sparing);
            }
        } else if (cast.spared.contains(target) && left <= SpecialRules.HALF_A_HEART) {
            event.setNewDamage(Math.max(damage, left));
        }
    }

    /**
     * Server, in the tick of the last blow, once it has landed on somebody (the author: "not only the enemy who struck me, but all for whom
     * the condition holds"). Everybody else whom the blows before it have left half a heart is struck by it too, if he is near and seen and
     * holds no block against the player. The top goes on through the crowd and leaves them behind, so of its last kick they die at any distance, behind
     * any wall or guard, and also when it meets nobody (the author: "yes, they always die"). It is the same blow in every way, so he dies of it and flies away from the player. Nobody healthier is touched.
     */
    static void takesTheOthers(ServerPlayerPatch patch, SpecialCast cast) {
        SpecialHit last = cast.lastBlow;
        cast.lastBlow = null;
        double reach = SorceryConfig.SPECIAL.lastBlowReach.get();
        boolean fromAnywhere = last != null && last.takesThemFromAnywhere();
        if (last == null || !(reach > 0.0) || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        Phase phase = Stream.of(clip.phases).filter(one -> clip.hitOf(one) == last).findFirst().orElse(null);
        if (phase == null) {
            return;
        }
        Vec3 from = player.position();
        for (LivingEntity other : List.copyOf(cast.spared)) {
            if (other.isAlive() && other.level() == player.level() && other.getHealth() + other.getAbsorptionAmount() <= SpecialRules.HALF_A_HEART
                    && (fromAnywhere || other.distanceTo(player) <= reach && player.hasLineOfSight(other) && !SpecialBlows.isGuardingAgainst(other, player))) {
                cast.takenAlong.add(other);
                SpecialBlows.during(patch, last, SorceryConfig.BALANCE.damage(last), from, false, () -> SpecialAims.hit(patch, clip, phase, other));
            }
        }
        cast.lastBlow = null;
    }
}
