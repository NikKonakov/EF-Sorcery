package com.sorcery.epicfightsorcery.energy;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Damage in a player's name that is no blow of his: a skill of cursed energy hurts somebody and leaves everything else about him as it was.
 * The {@link Thorns}, {@link Pierce} and the stone of the {@link Rubble} hurt this way; what else the stone does it does afterwards. Each has a damage type of its own, so it fills no Focus, gives no
 * cursed energy and counts for no step of the style ({@code combat/MeleeHits}); the types stand in vanilla's tag
 * {@code no_knockback}, and a plain damage source brings no stun of Epic Fight's.
 */
final class Prick {
    private Prick() {}

    /** Hurts him and keeps where he stands, where he moves, and the half second in which a weaker hit does nothing. @return whether it hurt */
    static boolean hurts(ServerPlayer player, LivingEntity target, ResourceKey<DamageType> type, float damage) {
        DamageSource source = new DamageSource(
            player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), player, player);
        return hurts(source, target, damage);
    }

    /** The same with a source of its own. */
    static boolean hurts(DamageSource source, LivingEntity target, float damage) {
        Vec3 motionBefore = target.getDeltaMovement();
        // After any hit a mob ignores weaker damage for half a second. A prick must neither be swallowed by that time
        // nor start it: else it would eat the player's own next punch.
        int invulnerableBefore = target.invulnerableTime;
        target.invulnerableTime = 0;
        boolean hurt;
        try {
            hurt = target.hurt(source, damage);
        } finally {
            target.invulnerableTime = invulnerableBefore;
        }
        if (target.isAlive()) {
            target.setDeltaMovement(motionBefore);
        }
        return hurt;
    }
}
