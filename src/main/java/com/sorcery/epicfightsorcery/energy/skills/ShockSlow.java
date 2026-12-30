package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.rules.AttributeMark;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Shock slow, a variation of the {@link Thorns}: whoever strikes the guard is not hurt, but walks and strikes slower for a while. For somebody who
 * wants time and not damage. This class is the effect on the enemy and the moment he gets it; when the guard asks is decided in {@link Thorns}.
 */
public final class ShockSlow extends AttributeMark {
    private static final int COLOR = 0x7A3CE0;

    public ShockSlow() {
        super("shock_slow", COLOR, Map.of(Attributes.MOVEMENT_SPEED, ShockSlow::left, Attributes.ATTACK_SPEED, ShockSlow::left));
    }

    private static double left() {
        return 1.0 - SorceryConfig.ENERGY_SKILLS.shockSlowShare.get();
    }

    /**
     * Both sides: how fast a mob strikes with this mark on it, 1 without. A mob of the game has no {@code ATTACK_SPEED} the mark could take from, and
     * Epic Fight plays its blows at a fixed pace, so {@code mixin/LivingEntityPatchMixin} asks here.
     */
    public static float paceOfAMob(LivingEntity body) {
        return body.getAttributes().hasAttribute(Attributes.ATTACK_SPEED) ? 1.0F
            : (float) SorceryEffects.SHOCK_SLOW.get().leftOf(body, Attributes.MOVEMENT_SPEED);
    }

    /** Server. The guard of this player has stopped a blow of his: takes the price and slows him. */
    static void slows(ServerPlayer player, LivingEntity attacker) {
        int ticks = (int) Math.round(SorceryConfig.ENERGY_SKILLS.shockSlowSeconds.get() * 20.0);
        // Paid only when it takes: some bodies are proof against every effect.
        if (ticks <= 0 || !EnergySkill.SHOCK_SLOW.canPay(player)
                || !attacker.addEffect(new MobEffectInstance(SorceryEffects.SHOCK_SLOW, ticks, 0, false, true, true), player)
                || !EnergySkill.SHOCK_SLOW.pay(player)) {
            return;
        }
        SpecialFx.isSlowed(player, attacker);
        EnergyVoice.atAGuard(player);
        FightLog.note(player, "Shock slow: " + attacker.getName().getString() + " is slower for " + ticks + " ticks.");
    }
}
