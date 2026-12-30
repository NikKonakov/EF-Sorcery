package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.lang.ref.WeakReference;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageTypeTags;

/**
 * A blow stopped with the raised forearms during a move of the mod's own, with no guard held: some specials
 * ({@code combat/special/SpecialProtection}) and the dash of the plain style ({@code combat/defense/StyleDefense}) have such a moment.
 * It costs nothing, because the player has given up something else for it. Server thread only.
 */
public final class ForearmBlock {
    private ForearmBlock() {}

    /** Blocks from his feet to the crossed forearms. */
    private static final double ARMS_AHEAD = 0.5;
    private static final double ARMS_HIGH = 1.2;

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
     * Stops this blow for something that is not his arms and guards him on every side ({@code energy/skills/WardingRing}). It counts as parried, and
     * nothing is shown at his arms.
     *
     * @return who dealt it, or null when it goes through: the same blows as for a guard
     */
    @Nullable
    public static LivingEntity stopFromAnySide(ServerPlayerPatch patch, TakeDamageEvent.Income event, SoundEvent heard) {
        if (!(event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker) || attacker == patch.getOriginal() || !canBeBlocked(event.getDamageSource())) {
            return null;
        }
        event.setParried(true);
        stopped(patch, event, attacker, heard);
        return attacker;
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
        LivingEntity attacker = couldStop(patch, event);
        if (attacker == null) {
            return null;
        }
        SpecialFx.blowBlocked(patch.getOriginal(), attacker, false);
        stopped(patch, event, attacker, heard);
        return attacker;
    }

    private static void stopped(ServerPlayerPatch patch, TakeDamageEvent.Income event, LivingEntity attacker, SoundEvent heard) {
        last = new WeakReference<>(event);
        event.cancel();
        event.setResult(AttackResult.ResultType.BLOCKED);
        patch.playSound(heard, 0.0F, 0.0F);
        // A few mobs have a reaction of their own to a blocked attack (the Vex, the Ravager).
        LivingEntityPatch<?> attackerPatch = EpicFightCapabilities.getEntityPatch(attacker, LivingEntityPatch.class);
        if (attackerPatch != null) {
            attackerPatch.setLastAttackEntity(patch.getOriginal());
            attackerPatch.onAttackBlocked(event.getDamageSource(), patch);
        }
    }

    /**
     * Stops what was shot at him if it comes from the front and a shield could stop it: it drops off the forearms. Not for an ordinary guard, which has rules of
     * its own for shots ({@code combat/guard/ShotAside}).
     *
     * @return what it was, or null when it goes through
     */
    @Nullable
    public static Entity stopShot(ServerPlayerPatch patch, TakeDamageEvent.Income event) {
        DamageSource source = event.getDamageSource();
        Entity shot = source.getDirectEntity();
        if (shot == null || !source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.BYPASSES_ARMOR) || !comesFromTheFront(patch, shot, source.getSourcePosition())) {
            return null;
        }
        ServerPlayer player = patch.getOriginal();
        last = new WeakReference<>(event);
        event.cancel();
        event.setResult(AttackResult.ResultType.BLOCKED);
        patch.playSound(SorcerySounds.BLOCK_PLAIN.get(), 0.0F, 0.0F);
        Vec3 arm = player.position().add(Vec3.directionFromRotation(0.0F, patch.getYRot()).scale(ARMS_AHEAD)).add(0.0, ARMS_HIGH, 0.0);
        SpecialFx.shotStopped(player, shot, false, arm, shot.getDeltaMovement().scale(-1.0));
        return shot;
    }

    /** Does a shot come from the half in front of him? By the way it flies, and only when it does not move by the place it came from. */
    public static boolean comesFromTheFront(ServerPlayerPatch patch, @Nullable Entity shot, @Nullable Vec3 from) {
        Vec3 way = shot == null ? Vec3.ZERO : shot.getDeltaMovement();
        return way.horizontalDistanceSqr() > 0.0 ? isInFront(patch, patch.getOriginal().position().subtract(way)) : from != null && isInFront(patch, from);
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
