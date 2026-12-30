package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.EventContext;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Thorns: cursed thorns in the raised guard (the author: "a part of the attack goes back to the enemy. The attacker takes
 * damage, but he is not thrown back"). While he feeds the guard with the skill key ({@link StartedSkills}), every blow it stops
 * gives a share of itself back to whoever struck with his own hand, for a small price each time. A parry gives back more, and may kill.
 * The key is the player's say over his bar: thorns that were always out would eat it in every block, and each payment stops the
 * bar's refill for a while ({@code thornsNeedsKey = false} makes them so). The key stays as it is: a waiting press is not used up.
 * <p>
 * What goes back is no blow of the player ({@link Prick}): the attacker stays where he is. He flinches for a moment, which
 * breaks his series and is too short for a free blow. How much goes back, and when it may kill, is in {@link EnergyRules#thorns}.
 */
public final class Thorns {
    private Thorns() {}

    /** {@code epicfight_sorcery:thorns}. */
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "thorns"));

    /** After Epic Fight's guard has had its say, as {@code combat/defense/StyleDefense} listens. */
    private static final int AFTER_THE_GUARD = -100;

    /** Call once from the mod's set-up. */
    public static void register() {
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerContextAwareEvent(Thorns::afterTheGuard, "epicfight_sorcery:thorns", AFTER_THE_GUARD);
    }

    /** The guard stopped a blow. A guard that broke stops it too, but then he staggers and nothing goes back. */
    private static void afterTheGuard(TakeDamageEvent.Income event, EventContext context) {
        if (event.getResult() != AttackResult.ResultType.BLOCKED || ForearmBlock.stopped(event)
                || !(event.getEntityPatch() instanceof ServerPlayerPatch patch)
                || !(patch.getHoldingSkill() instanceof GuardSkill) || patch.getEntityState().hurt()) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        DamageSource blow = event.getDamageSource();
        // Only who struck with his own hand: the shooter of an arrow feels nothing.
        if (!(blow.getDirectEntity() instanceof LivingEntity attacker) || attacker != blow.getEntity() || attacker == player
                || !attacker.isAlive() || !areOut(player) || Redirect.hasJustLed(player, attacker)) {
            // A parry that led the blow away is the Redirect's: one blow, one skill, one price.
            return;
        }
        if (EnergySkill.STORED_PULSE.has(player)) {
            StoredPulse.keeps(player, attacker, event.getDamage(), event.isParried());
            return;
        }
        if (EnergySkill.SHOCK_SLOW.has(player)) {
            ShockSlow.slows(player, attacker);
            return;
        }
        float back = EnergyRules.thorns(event.getDamage(), SorceryConfig.ENERGY_SKILLS.thornsShare.get().floatValue(), event.isParried(),
            SorceryConfig.ENERGY_SKILLS.thornsParryFactor.get().floatValue(), SorceryConfig.ENERGY_SKILLS.thornsMost.get().floatValue(),
            SorceryConfig.ENERGY_SKILLS.thornsParryKills.get(), attacker.getHealth());
        // Paid only for a prick that hurt: whoever takes nothing from it costs nothing.
        if (back <= 0.0F || !EnergySkill.THORNS.canPay(player) || !Prick.hurts(player, attacker, DAMAGE_TYPE, back) || !EnergySkill.THORNS.pay(player)) {
            return;
        }
        if (attacker.isAlive()) {
            Stuns.apply(attacker, SorceryConfig.ENERGY_SKILLS.thornsFlinchSeconds.get().floatValue());
        }
        SpecialFx.thorns(player, attacker);
        EnergyVoice.atAGuard(player);
        FightLog.note(player, "Thorns gave " + NumberText.oneDecimal(back) + " back to " + attacker.getName().getString() + ".");
    }

    /** His skill, and he feeds the guard where the config asks for that. */
    private static boolean areOut(ServerPlayer player) {
        return EnergySkill.THORNS.has(player) && (!SorceryConfig.ENERGY_SKILLS.thornsNeedsKey.get() || StartedSkills.feedsHisGuard(player));
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        return !EnergySkill.THORNS.canPay(player) ? "too little energy"
            : areOut(player) ? "out: a blocked blow gives a part back" : "ready; needs the skill key";
    }
}
