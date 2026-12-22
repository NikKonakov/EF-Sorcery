package com.sorcery.epicfightsorcery.awakening;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import net.minecraft.server.level.ServerPlayer;
import javax.annotation.Nullable;
import yesman.epicfight.api.event.types.entity.ModifyBaseDamageEvent;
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
 */
public final class Reinforcement {

    private Reinforcement() {
    }

    /**
     * Epic Fight fires this hook whenever it works out the base damage of an
     * attacker (VanillaEntityEventHooks#onCalculateDamagePre). On a client it
     * also fires for tooltips; the check for ServerPlayer keeps this
     * server-only, because the server decides damage.
     * <p>
     * The hook does not say which attack the damage belongs to, so "fists"
     * is read as "the main hand is empty".
     */
    public static void onModifyAttackDamage(ModifyBaseDamageEvent event) {
        if (!(event.getEntityPatch().getOriginal() instanceof ServerPlayer player)) {
            return;
        }
        if (DivergentFist.isStriking()) {
            // Epic Fight also asks for the "base damage" of the technique's second impact,
            // because the player causes it. That impact is not a punch: its number is
            // the balance profile's energy damage, and Reinforcement leaves it alone.
            return;
        }
        ValueModifier modifier = fistModifier(player);
        if (modifier != null) {
            // attachValueModifier is the way to change damage here; Epic Fight
            // combines all attached modifiers into the final number.
            event.attachValueModifier(modifier);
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
