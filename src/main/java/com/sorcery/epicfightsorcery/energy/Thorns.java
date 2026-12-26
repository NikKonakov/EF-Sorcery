package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.ForearmBlock;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.text.NumberText;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.EventContext;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Thorns: cursed thorns in the raised guard (the author, Dec 26: "a part of the attack goes back to the enemy. The attacker takes
 * damage, but he is not thrown back, and it does nothing to his combo"). While the skill key is on, every blow the guard stops
 * gives a share of itself back to whoever struck with his own hand, for a small price each time. A parry gives back more.
 * The key is the player's say over his bar: thorns that were always out would eat it in every block, and each payment stops the
 * bar's refill for a while ({@code thornsNeedsKey = false} makes them so). The key stays as it is: a waiting press is not used up.
 * <p>
 * What goes back is no blow of the player: it has a damage type of its own, so it fills no Focus, gives no cursed energy and
 * counts for no step of the style ({@code combat/MeleeHits}). The type stands in vanilla's tag {@code no_knockback}, and a plain
 * damage source brings no stun of Epic Fight's: the attacker stays where he is, and his series goes on. It never takes his last
 * health ({@link EnergyRules#thorns}).
 */
public final class Thorns {
    private Thorns() {}

    /** {@code epicfight_sorcery:thorns}. */
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "thorns"));

    /** After Epic Fight's guard has had its say, as {@code defense/StyleDefense} listens. */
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
        float back = EnergyRules.thorns(event.getDamage(), SorceryConfig.ENERGY_SKILLS.thornsShare.get().floatValue(), event.isParried(),
            SorceryConfig.ENERGY_SKILLS.thornsParryFactor.get().floatValue(), SorceryConfig.ENERGY_SKILLS.thornsMost.get().floatValue(), attacker.getHealth());
        // Paid only for a prick that hurt: whoever takes nothing from it costs nothing.
        if (back <= 0.0F || !EnergySkill.THORNS.canPay(player) || !prick(player, attacker, back) || !EnergySkill.THORNS.pay(player)) {
            return;
        }
        FightLog.note(player, "Thorns gave " + NumberText.oneDecimal(back) + " back to " + attacker.getName().getString() + ".");
    }

    /** His skill, and the key is on where the config asks for it. */
    private static boolean areOut(ServerPlayer player) {
        return EnergySkill.THORNS.has(player) && (!SorceryConfig.ENERGY_SKILLS.thornsNeedsKey.get() || SkillKey.isOn(player));
    }

    /** Hurts him and leaves everything else as it was: where he stands, where he moves, and the half second in which a weaker hit does nothing. */
    private static boolean prick(ServerPlayer player, LivingEntity attacker, float damage) {
        DamageSource source = new DamageSource(
            player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE), player, player);
        Vec3 motionBefore = attacker.getDeltaMovement();
        // After any hit a mob ignores weaker damage for half a second. The thorns must neither be swallowed by that time
        // nor start it: else they would eat the player's own next punch.
        int invulnerableBefore = attacker.invulnerableTime;
        attacker.invulnerableTime = 0;
        boolean hurt;
        try {
            hurt = attacker.hurt(source, damage);
        } finally {
            attacker.invulnerableTime = invulnerableBefore;
        }
        if (attacker.isAlive()) {
            attacker.setDeltaMovement(motionBefore);
        }
        return hurt;
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        return !EnergySkill.THORNS.canPay(player) ? "too little energy"
            : areOut(player) ? "out: a blocked blow gives a part back" : "ready; needs the skill key";
    }
}
