package com.sorcery.epicfightsorcery.combat;

import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.damagesource.StunType;
import yesman.epicfight.registry.entries.EpicFightMobEffects;

/**
 * Stunning a target for a number of seconds the mod chooses.
 * <p>
 * Epic Fight keeps a "patch" object next to every entity it animates. A stun is the patch
 * playing the target's flinch animation, during which the target can do nothing. Normally Epic
 * Fight works the length out from the weight of the hit; the technique's second impact and the
 * last hit of a fighting style's combo set the length themselves, from the config, and both ask
 * here.
 */
public final class Stuns {
    private Stuns() {}

    /**
     * Stuns the target for this many seconds. False when nothing happened: no time given, the
     * target has Epic Fight's stun immunity, Epic Fight does not animate this kind of entity, or
     * the entity has no flinch animation.
     * <p>
     * Side effect to know about: Epic Fight stops the target where it stands and cancels every
     * vanilla knockback on it for the rest of this tick. A push meant to go with the stun has to
     * be given after this call, through the patch's own {@code knockBackEntity}.
     */
    public static boolean apply(LivingEntity target, float seconds) {
        if (!(seconds > 0.0F) || target.hasEffect(EpicFightMobEffects.STUN_IMMUNITY)) {
            return false;
        }
        // Null when Epic Fight does not animate this kind of entity.
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        // SHORT is the stun type whose length the caller sets. False when the mob has no flinch animation.
        return patch != null && patch.applyStun(StunType.SHORT, seconds);
    }

    /**
     * True while the target lies knocked down: Epic Fight plays its knockdown clip, the target
     * is on the ground and can do nothing until it has got up. A stun given now would replace
     * that clip with the short flinch and put the target back on its feet early, so whoever
     * wants to stun asks here first.
     */
    public static boolean isKnockedDown(LivingEntity target) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        return patch != null && patch.getEntityState() != null && patch.getEntityState().knockDown();
    }
}
