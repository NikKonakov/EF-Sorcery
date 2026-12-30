package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * How much of a blow reaches a Sorcerer in the balance profile in use ({@link ProfileNumber#DAMAGE_TAKEN}). It is a number of
 * its own because a profile that only made the fists stronger would change how long a fight lasts, and not how dangerous it is.
 * <p>
 * Only what somebody does to him counts: a blow, a shot, a blast. A fall, fire and hunger are the world's and not the fight's.
 */
public final class DamageTaken {
    private DamageTaken() {}

    public static void register() {
        // Before armor and before everybody who asks how hard the blow was, so all of them see the same number.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, DamageTaken::beforeHeIsHurt);
    }

    private static void beforeHeIsHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isFromSomebody(event.getSource(), player) && SorceryPlayers.get(player).isSorcerer()) {
            event.setAmount(event.getAmount() * SorceryConfig.BALANCE.number(ProfileNumber.DAMAGE_TAKEN));
        }
    }

    /** What ignores every protection, such as /kill, is no blow either, even when somebody stands behind it. */
    private static boolean isFromSomebody(DamageSource source, ServerPlayer player) {
        return source.getEntity() != null && source.getEntity() != player && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }
}
