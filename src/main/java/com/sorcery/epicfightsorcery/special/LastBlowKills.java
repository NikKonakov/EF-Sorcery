package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.MeleeHits;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * In a special of several blows only the last one kills (the author, Dec 26): the blows before it ({@link SpecialHit#leavesHimAlive})
 * take no more than down to half a heart, and go on landing. Whoever they have spared so dies of the last blow, whatever he wears.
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
                || !SpecialMoves.isStriking(player) || !MeleeHits.isBlowOf(event.getSource(), player)) {
            return;
        }
        LivingEntity target = event.getEntity();
        float damage = event.getNewDamage();
        float left = target.getHealth() + target.getAbsorptionAmount();
        SpecialCast cast = SpecialMoves.castOf(player);
        if (SpecialMoves.hitOfBlow().filter(SpecialHit::leavesHimAlive).isPresent()) {
            float sparing = SpecialRules.leavingHimAlive(damage, left);
            if (sparing < damage) {
                cast.spared.add(target);
                event.setNewDamage(sparing);
            }
        } else if (cast.spared.contains(target) && left <= SpecialRules.HALF_A_HEART) {
            event.setNewDamage(Math.max(damage, left));
        }
    }
}
