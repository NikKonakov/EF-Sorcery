package com.sorcery.epicfightsorcery.awakening;

import com.sorcery.epicfightsorcery.combat.MeleeHits;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;

/**
 * Reinforcement, the first step of the cursed energy track: a Sorcerer's bare
 * fists hit harder. Every Sorcerer has it from the moment of awakening; the
 * player data stores it as the CE step {@link CeStep#REINFORCEMENT}.
 * <p>
 * "Harder" is two config numbers: {@code reinforcement.fistDamageBonus} is
 * added to the fist's damage, then {@code reinforcement.fistDamageMultiplier}
 * multiplies the sum. With the defaults a fist of 1 becomes (1 + 2) x 1.25 = 3.75.
 * This needs no charge and costs no cursed energy; the charged hit of
 * {@code FocusCharge} comes on top.
 * <p>
 * It belongs to the player's own blow and to nothing else, so it stands where the game names the
 * damage it is dealing ({@link MeleeHits}). It used to hang on Epic Fight's base-damage hook,
 * {@code MODIFY_ATTACK_DAMAGE}, which runs for every damage a player causes and does not say
 * which: thorns and a thrown trident got the fist's bonus too.
 */
public final class Reinforcement {

    private Reinforcement() {
    }

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // An attack of Epic Fight's battle mode.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(Reinforcement::beforeHitDealt);
        // A plain vanilla punch, made outside battle mode. HIGH = before Epic Fight's own listener, the
        // style's multiplier (LOW) and the charge (LOWEST), which all work on the reinforced number.
        gameBus.addListener(EventPriority.HIGH, Reinforcement::beforeVanillaHitDealt);
    }

    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        // False for an arrow, a thrown trident and the second impact of Divergent Fist. In "mirror mode"
        // the main hand is empty and a weapon in the off hand does the swinging: that is no fist either.
        if (!(event.getEntityPatch().getOriginal() instanceof ServerPlayer player)
            || !MeleeHits.isBlowOf(event.getDamageSource(), player) || event.getEntityPatch().isMirrorMode()) {
            return;
        }
        ValueModifier modifier = fistModifier(player);
        if (modifier != null) {
            // attachDamageModifier is the way to change damage here (AGENTS.md, known traps).
            event.getDamageSource().attachDamageModifier(modifier);
        }
    }

    private static void beforeVanillaHitDealt(LivingDamageEvent.Pre event) {
        ServerPlayer player = MeleeHits.vanillaAttacker(event.getSource());
        ValueModifier modifier = player == null ? null : fistModifier(player);
        if (modifier != null) {
            event.setNewDamage(ValueModifier.calculator().attach(modifier).getResult(event.getNewDamage()));
        }
    }

    /** True when the player's next hit is a reinforced bare fist: a Sorcerer with an empty main hand. */
    public static boolean appliesTo(ServerPlayer player) {
        if (!player.getMainHandItem().isEmpty()) {
            return false;
        }
        SorceryData data = SorceryPlayers.get(player);
        return data.isSorcerer() && data.hasCeStep(CeStep.REINFORCEMENT);
    }

    /**
     * What Reinforcement does to the player's base damage right now, or null when it does
     * nothing (a Human, or something in the main hand).
     * <p>
     * Epic Fight works a set of modifiers out as (base + everything added) x everything
     * multiplied, in that order, whatever order they were attached in.
     */
    @Nullable
    public static ValueModifier fistModifier(ServerPlayer player) {
        if (!appliesTo(player)) {
            return null;
        }
        float bonus = SorceryConfig.REINFORCEMENT_FIST_DAMAGE_BONUS.get().floatValue();
        float multiplier = SorceryConfig.REINFORCEMENT_FIST_DAMAGE_MULTIPLIER.get().floatValue();
        return ValueModifier.calculator()
            .attach(ValueModifier.adder(bonus))
            .attach(ValueModifier.multiplier(multiplier));
    }
}
