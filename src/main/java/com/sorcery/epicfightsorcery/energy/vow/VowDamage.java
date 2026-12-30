package com.sorcery.epicfightsorcery.energy.vow;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;

/**
 * The one place where an Ancient Vow changes what a player's damage is worth: his blows, special moves among them, and the damage of his skills. Each vow
 * says its factor, and the factors of vows he does not keep are 1.
 */
public final class VowDamage {
    private VowDamage() {}

    /** Call once from the mod's set-up. */
    public static void register() {
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(VowDamage::beforeABlow);
        NeoForge.EVENT_BUS.addListener(VowDamage::beforeASkillHurts);
        Weightlessness.register();
        BlindSight.register();
        Overtime.register();
        CrushingTide.register();
    }

    private static void beforeABlow(DealDamageEvent.Pre event) {
        // The second impact is worth what its Focus was worth, whatever the vow.
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player && !DivergentFist.isStriking() && MeleeHits.isBlowOf(event.getDamageSource(), player)) {
            float times = Weightlessness.blowPower(player) * BlindSight.counterPower(player, event.getDamageSource()) * Overtime.power(player);
            if (times != 1.0F) {
                event.getDamageSource().attachDamageModifier(ValueModifier.multiplier(times));
            }
        }
    }

    private static void beforeASkillHurts(LivingIncomingDamageEvent event) {
        if (event.getSource().is(SorceryTags.ENERGY_SKILL) && event.getSource().getEntity() instanceof ServerPlayer player) {
            event.setAmount(event.getAmount() * AshAndBlood.skillPower(player) * Overtime.power(player));
        }
    }
}
