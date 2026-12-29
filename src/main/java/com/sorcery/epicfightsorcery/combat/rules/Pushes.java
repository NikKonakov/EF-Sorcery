package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * How hard a blow of the mod pushes somebody, for his weight. Every push goes through here: those the mod gives itself, and the one Epic Fight gives
 * for a hit in the air ({@code mixin/VanillaEntityEventHooksMixin}).
 */
public final class Pushes {
    private Pushes() {}

    /** The strength for {@code HurtableEntityPatch.knockBackEntity}. @param blocks how far a zombie slides */
    public static float strength(HurtableEntityPatch<?> target, float blocks) {
        return FightingStyleRules.pushStrength(blocks, FightingStyleRules.weightForAPush(target.getWeight(), SorceryConfig.STYLE.lightFlyTimes.get().floatValue()));
    }

    /** The same for a push after which the attack goes on, or a punch follows: whoever is lighter than a zombie goes as far as one and no further. */
    public static float strengthNear(HurtableEntityPatch<?> target, float blocks) {
        return FightingStyleRules.pushStrength(blocks, FightingStyleRules.weightForAPush(target.getWeight(), 1.0F));
    }

    /** The weight Epic Fight counts with in its own push. Only a blow of the bare hands is ours; weapons keep Epic Fight's rule. */
    public static float weightInTheHit(DamageSource source, float weight) {
        boolean isOurs = source instanceof EpicFightDamageSource blow && source.getEntity() instanceof ServerPlayer player && MeleeHits.isBlowOf(blow, player)
            && blow.getAnimation() != null && blow.getAnimation().registryName() != null
            && EpicFightSorcery.MOD_ID.equals(blow.getAnimation().registryName().getNamespace());
        return isOurs ? FightingStyleRules.weightForAPush(weight, SorceryConfig.STYLE.lightFlyTimes.get().floatValue()) : weight;
    }
}
