package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import java.lang.ref.WeakReference;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Crushing touch, a variation of the {@link Pierce}: the energy stays in the one the blow meets first. It wears down his guard or his shield and goes
 * past a part of his armor. It needs a hook before the enemy answers the blow, where the Pierce needs one after it.
 */
public final class CrushingTouch {
    private CrushingTouch() {}

    /** Epic Fight counts the armor a blow goes past in hundredths. */
    private static final float WHOLE_ARMOR = 100.0F;

    private static final OncePerSwing CRUSHED = new OncePerSwing();

    /** The blow that crushes now: a shield of the game asks within the same call. Weak, so that it keeps no world alive. Server thread only. */
    private static WeakReference<DamageSource> crushes = new WeakReference<>(null);

    /** Call once from the mod's set-up. */
    public static void register() {
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_INCOME.registerEvent(CrushingTouch::beforeHitDealt);
        NeoForge.EVENT_BUS.addListener(CrushingTouch::onShield);
    }

    /** Server, battle mode. A blow is about to meet somebody, whose guard has not been asked yet. */
    private static void beforeHitDealt(DealDamageEvent.Income event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch) || !Pierce.isItsBlow(patch, event.getDamageSource())) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        if (!EnergySkill.CRUSHING_TOUCH.has(player) || CRUSHED.isDoneInSwing(player) || !EnergySkill.CRUSHING_TOUCH.pay(player)) {
            return;
        }
        CRUSHED.done(player);
        crushes = new WeakReference<>(event.getDamageSource());
        event.getDamageSource().attachArmorNegationModifier(
            ValueModifier.adder(SorceryConfig.ENERGY_SKILLS.crushingTouchArmorIgnored.get().floatValue() * WHOLE_ARMOR));
        LivingEntityPatch<?> target = EpicFightCapabilities.getEntityPatch(event.getTarget(), LivingEntityPatch.class);
        // The impact is what a guard pays its stamina by. Without a guard it would make the stun longer, which this skill does not promise.
        if (target instanceof PlayerPatch<?> guarding && guarding.getHoldingSkill() instanceof GuardSkill) {
            event.getDamageSource().attachImpactModifier(ValueModifier.multiplier(guardTimes()));
        }
        SpecialFx.isCrushed(player, event.getTarget());
        EnergyVoice.flaresUp(player);
        FightLog.note(player, "Crushing touch on " + event.getTarget().getName().getString() + ".");
    }

    private static void onShield(LivingShieldBlockEvent event) {
        if (event.getBlocked() && event.getDamageSource() == crushes.get()) {
            event.setShieldDamage(event.shieldDamage() * guardTimes());
        }
    }

    private static float guardTimes() {
        return SorceryConfig.ENERGY_SKILLS.crushingTouchGuardTimes.get().floatValue();
    }
}
