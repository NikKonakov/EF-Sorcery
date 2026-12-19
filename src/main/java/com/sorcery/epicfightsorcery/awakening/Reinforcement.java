package com.sorcery.epicfightsorcery.awakening;

import com.sorcery.epicfightsorcery.config.SorceryWorldConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.event.types.entity.ModifyBaseDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;

/**
 * Reinforcement, the first step of the cursed energy track: a Sorcerer's bare
 * fists hit harder. Every Sorcerer has it from the moment of awakening; the
 * player data stores it as the CE step {@link CeStep#REINFORCEMENT}.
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
        if (!(event.getEntityPatch().getOriginal() instanceof ServerPlayer player)
                || !player.getMainHandItem().isEmpty()) {
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        if (data.isSorcerer() && data.hasCeStep(CeStep.REINFORCEMENT)) {
            // attachValueModifier is the way to change damage here; Epic Fight
            // combines all attached modifiers into the final number.
            float multiplier = SorceryWorldConfig.REINFORCEMENT_FIST_DAMAGE_MULTIPLIER.get().floatValue();
            event.attachValueModifier(ValueModifier.multiplier(multiplier));
        }
    }
}
