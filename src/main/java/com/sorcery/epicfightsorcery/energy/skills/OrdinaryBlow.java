package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/** What a skill means by "his blow": an ordinary hit of the combo with the bare hands. A special, the Zone and a counter have their own additions. */
final class OrdinaryBlow {
    private OrdinaryBlow() {}

    /** Is this damage the fist itself, and not a second impact or what splashes to others? */
    static boolean isIt(LivingEntityPatch<?> patch, EpicFightDamageSource source) {
        return patch.getOriginal() instanceof ServerPlayer player && !DivergentFist.isStriking() && !HitSplash.isStriking()
            && MeleeHits.isBlowOf(source, player) && isIt(patch, source.getAnimation());
    }

    static boolean isIt(LivingEntityPatch<?> patch, @Nullable AnimationAccessor<? extends StaticAnimation> clip) {
        return FightingStyleEffects.ordinaryHitOf(patch, clip).filter(hit -> hit != OrdinaryHit.ZONE && hit != OrdinaryHit.PUNISH).isPresent();
    }
}
