package com.sorcery.epicfightsorcery.combat;

import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.lang.ref.WeakReference;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.particle.HitParticleType;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageTypeTags;

/**
 * A blow stopped with the raised forearms during a move of the mod's own, with no guard held: two specials
 * ({@code special/SpecialMoves}) and the dash of the plain style ({@code defense/StyleDefense}) have such a moment.
 * It costs nothing, because the player has given up something else for it. Server thread only.
 */
public final class ForearmBlock {
    private ForearmBlock() {}

    /** The blow that was stopped last. Compared by identity, so that {@link #stopped} answers for this one blow only. */
    private static WeakReference<TakeDamageEvent.Income> last = new WeakReference<>(null);

    /**
     * Who deals this blow, if it comes from the front and Epic Fight's guard could stop it; null for any other. Nothing is
     * stopped: a special that only stands firm asks this too.
     */
    @Nullable
    public static LivingEntity couldStop(ServerPlayerPatch patch, TakeDamageEvent.Income event) {
        DamageSource source = event.getDamageSource();
        return source.getDirectEntity() instanceof LivingEntity attacker && canBeBlocked(source) && isInFront(patch, attacker) ? attacker : null;
    }

    /**
     * Stops this blow if it comes from the front and Epic Fight's guard could stop it too.
     *
     * @return who dealt it, or null when it goes through
     */
    @Nullable
    public static LivingEntity stop(ServerPlayerPatch patch, TakeDamageEvent.Income event) {
        // Bone on bone, not Epic Fight's clash of two weapons.
        return stop(patch, event, SorcerySounds.BLOCK_PLAIN.get());
    }

    /**
     * The same, heard as something else than the knock of a block: for a stance that does more with the blow than stop it.
     *
     * @return who dealt it, or null when it goes through
     */
    @Nullable
    public static LivingEntity stop(ServerPlayerPatch patch, TakeDamageEvent.Income event, SoundEvent heard) {
        DamageSource source = event.getDamageSource();
        LivingEntity attacker = couldStop(patch, event);
        if (attacker == null) {
            return null;
        }
        ServerPlayer player = patch.getOriginal();
        last = new WeakReference<>(event);
        event.cancel();
        event.setResult(AttackResult.ResultType.BLOCKED);
        patch.playSound(heard, 0.0F, 0.0F);
        EpicFightParticles.HIT_BLUNT.get().spawnParticleWithArgument(player.serverLevel(), HitParticleType.FRONT_OF_EYES,
            HitParticleType.ZERO, player, attacker);
        // A few mobs have a reaction of their own to a blocked attack (the Vex, the Ravager).
        LivingEntityPatch<?> attackerPatch = EpicFightCapabilities.getEntityPatch(attacker, LivingEntityPatch.class);
        if (attackerPatch != null) {
            attackerPatch.setLastAttackEntity(player);
            attackerPatch.onAttackBlocked(source, patch);
        }
        return attacker;
    }

    /** Was this blow stopped here, and so by no guard? It then earns no feat of the guard and has its own line in the fight log. */
    public static boolean stopped(TakeDamageEvent.Income event) {
        return last.get() == event;
    }

    /** The same list as Epic Fight's plain guard. */
    private static boolean canBeBlocked(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(EpicFightDamageTypeTags.UNBLOCKALBE)
            && !source.is(EpicFightDamageTypeTags.GUARD_PUNCTURE) && !source.is(DamageTypeTags.BYPASSES_ARMOR)
            && !source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.IS_EXPLOSION)
            && !source.is(DamageTypes.MAGIC) && !source.is(DamageTypeTags.IS_FIRE);
    }

    /** Does the other one stand in the half in front of him? */
    public static boolean isInFront(ServerPlayerPatch patch, LivingEntity other) {
        return isInFront(patch, other.position());
    }

    /** The same for a place. */
    public static boolean isInFront(ServerPlayerPatch patch, Vec3 place) {
        Vec3 to = place.subtract(patch.getOriginal().position());
        // The way the body faces: the camera can turn away from it while a move plays.
        Vec3 ahead = Vec3.directionFromRotation(0.0F, patch.getYRot());
        return to.x * ahead.x + to.z * ahead.z > 0.0;
    }
}
