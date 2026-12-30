package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * The Cursed Sense: two quick taps of the skill key send his energy out, and for a moment he sees who is near through every wall, and which way the
 * nearest Cursed mob is. Only his own game is told, so nobody else learns that he looked or what he saw.
 */
public final class CursedSense {
    private CursedSense() {}

    /** Server. The skill key went down: is it the second of two quick taps? */
    static void onTheKeyDown(ServerPlayer player) {
        long now = player.level().getGameTime();
        long before = player.hasData(SorceryAttachments.SKILL_KEY_DOWN_AT) ? player.getData(SorceryAttachments.SKILL_KEY_DOWN_AT) : EnergyRules.NEVER_USED;
        if (!EnergyRules.isSecondTap(now, before)) {
            player.setData(SorceryAttachments.SKILL_KEY_DOWN_AT, now);
            return;
        }
        // A third tap begins anew.
        player.removeData(SorceryAttachments.SKILL_KEY_DOWN_AT);
        if (player.isAlive() && !player.isSpectator() && EnergySkill.CURSED_SENSE.has(player) && EnergySkill.CURSED_SENSE.pay(player)) {
            feels(player);
        }
    }

    private static void feels(ServerPlayer player) {
        double reach = SorceryConfig.ENERGY_SKILLS.cursedSenseReach.get();
        double far = SorceryConfig.ENERGY_SKILLS.cursedSenseTraceReach.get();
        List<LivingEntity> around = around(player, Math.max(reach, far));
        List<LivingEntity> seen = around.stream().filter(other -> other.distanceTo(player) <= reach).toList();
        Optional<LivingEntity> cursed = around.stream().filter(other -> other.getType().is(SorceryTags.CURSED_MOBS) && other.distanceTo(player) <= far).findFirst();
        SpecialFx.senses(player, seen, cursed, EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.cursedSenseSeconds.get()));
        FightLog.add(player, "Cursed sense: " + seen.size() + " near", cursed.map(mob -> "The nearest Cursed mob is " + Math.round(mob.distanceTo(player)) + " blocks away.")
            .orElse("No Cursed mob within " + Math.round(far) + " blocks."));
    }

    /** The nearest first. */
    private static List<LivingEntity> around(ServerPlayer player, double reach) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach),
                other -> other != player && other.isAlive() && !other.isSpectator() && other.distanceTo(player) <= reach)
            .stream().sorted(Comparator.comparingDouble(player::distanceToSqr)).toList();
    }
}
