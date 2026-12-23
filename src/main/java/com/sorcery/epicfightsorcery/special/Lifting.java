package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.api.utils.LevelUtil;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * The server's half of the moves that do not hit with a limb: who can be lifted and how he is
 * held, the slam against the floor with its shock wave, and the kick that only goes to the enemy
 * the slide has touched. The three {@code strike...} methods are {@link SpecialAnimation.Aim}s.
 * <p>
 * <b>Holding.</b> Epic Fight has a grab of its own that ties the attacker to the enemy. Here it is
 * the other way round, because that needs nothing on the player's own client: at the grip the
 * enemy is set to the one spot both drawings were made for, and from then on two clips that
 * began in the same tick keep the bodies together. Only the drawing goes up; the enemy's real
 * place stays on the floor, so he can never be dropped into a wall or a ceiling.
 */
public final class Lifting {
    private Lifting() {}

    /** Blocks from the player's middle to the enemy's within which the hands find him. */
    private static final double GRAB_REACH = 1.9;
    /** He has to be this far in front: the cosine of 60 degrees. */
    private static final double GRAB_FRONT = 0.5;
    /** The spot of the grip as drawn: ahead of the player and a little to his left. */
    private static final double GRIP_AHEAD = 0.72;
    private static final double GRIP_LEFT = 0.12;

    /** Blocks from the middle of a slam to the edge of a body that still gets the full blow. */
    private static final double SLAM_REACH = 0.9;
    /** A shock wave runs along the floor: nobody this much higher or lower feels it. */
    private static final double WAVE_HEIGHT = 1.5;
    /** The slide has just touched him; further away than this he is gone. */
    private static final double KICK_REACH = 2.6;
    /** The held enemy stands within arm's length; when something has moved him away, the blow meets only the floor. */
    private static final double HELD_REACH = 2.0;
    /** Seconds somebody staggers who is let go because the one who held him was hit. */
    private static final float LET_GO_STUN = 0.4F;

    // =====================================================================
    // The grip
    // =====================================================================

    /** The hands close: the enemy goes up, or both fists swing at the floor. */
    static void grip(ServerPlayerPatch patch, SpecialCast cast) {
        ServerPlayer player = patch.getOriginal();
        LivingEntity target = findTarget(player, patch.getYRot());
        LivingEntityPatch<?> targetPatch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        if (target == null || targetPatch == null || !setToTheGrip(player, patch.getYRot(), target)) {
            cast.next(SpecialCast.Part.SMASH);
            patch.playAnimationInstantly(SorcerySpecials.SMASH);
            FightLog.note(player, "Nobody to lift here: both fists hit the floor.");
            return;
        }
        cast.target = target;
        cast.next(SpecialCast.Part.LIFT);
        patch.playAnimationInstantly(SorcerySpecials.LIFT_SLAM);
        targetPatch.playAnimationInstantly(SorcerySpecials.LIFT_SLAM_TARGET);
        FightLog.note(player, "Lifted " + target.getName().getString() + ".");
    }

    @Nullable
    private static LivingEntity findTarget(ServerPlayer player, float yaw) {
        Vec3 ahead = SpecialPaths.ahead(yaw);
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(GRAB_REACH, 0.5, GRAB_REACH),
                other -> {
                    Vec3 to = other.position().subtract(player.position());
                    double distance = to.horizontalDistance();
                    return other != player && distance <= GRAB_REACH && to.x * ahead.x + to.z * ahead.z >= distance * GRAB_FRONT
                        && canBeLifted(other) && player.hasLineOfSight(other);
                })
            .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    /**
     * Grown mobs of a human's size and shape, from the tag {@code epicfight_sorcery:liftable}: the
     * enemy's clip is drawn for that body. Everybody else gets the two fists.
     */
    private static boolean canBeLifted(LivingEntity entity) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(entity, LivingEntityPatch.class);
        return patch != null && entity.isAlive() && entity.getType().is(SorceryTags.LIFTABLE) && !entity.isBaby()
            && !entity.isPassenger() && !entity.isVehicle() && !entity.isInvulnerable() && patch.getStunShield() <= 0.0F
            && !entity.hasEffect(EpicFightMobEffects.STUN_IMMUNITY) && !Stuns.isKnockedDown(entity);
    }

    /** Pulls the enemy to the spot of the grip, face to face. False when a wall is in the way. */
    private static boolean setToTheGrip(ServerPlayer player, float yaw, LivingEntity target) {
        Vec3 ahead = SpecialPaths.ahead(yaw);
        // Left of somebody who looks along "ahead".
        Vec3 left = new Vec3(ahead.z, 0.0, -ahead.x);
        Vec3 spot = player.position().add(ahead.scale(GRIP_AHEAD)).add(left.scale(GRIP_LEFT));
        AABB there = target.getBoundingBox().move(spot.subtract(target.position()));
        if (target.level().getBlockCollisions(target, there.deflate(0.05)).iterator().hasNext()) {
            return false;
        }
        float facing = Mth.wrapDegrees(yaw + 180.0F);
        target.moveTo(spot.x, spot.y, spot.z, facing, 0.0F);
        target.setYBodyRot(facing);
        target.setYHeadRot(facing);
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0.0F;
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        return true;
    }

    /** The one who holds him was hit or killed before the slam: the enemy is set down and staggers. */
    static void letGo(SpecialCast cast) {
        LivingEntityPatch<?> held = EpicFightCapabilities.getEntityPatch(cast.target, LivingEntityPatch.class);
        if (held != null && cast.target.isAlive() && SpecialMoves.timeIn(held, SorcerySpecials.LIFT_SLAM_TARGET) >= 0.0F) {
            Stuns.apply(cast.target, LET_GO_STUN);
        }
    }

    // =====================================================================
    // The blows
    // =====================================================================

    /** The kick of the slide: only the enemy who was touched. */
    public static void strikeTouched(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        LivingEntity target = patch.getOriginal().getData(SorceryAttachments.SPECIAL_CAST).target;
        if (target != null && target.level() == patch.getOriginal().level() && target.distanceTo(patch.getOriginal()) <= KICK_REACH) {
            SpecialMoves.during(patch, clip.hitOf(phase), () -> hit(patch, clip, phase, target));
        }
    }

    /** The lifted enemy meets the floor, and the wave runs from him. */
    public static void strikeLifted(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        SpecialCast cast = patch.getOriginal().getData(SorceryAttachments.SPECIAL_CAST);
        LivingEntity held = cast.target;
        boolean stillHeld = held != null && held.isAlive() && held.level() == patch.getOriginal().level()
            && held.distanceTo(patch.getOriginal()) <= HELD_REACH;
        Vec3 middle = stillHeld ? held.position() : inFront(patch, 1.2);
        slam(patch, clip, phase, middle, stillHeld ? held : null, SorceryConfig.specialDamage(clip.hitOf(phase)), SpecialHit.SLAM_WAVE);
    }

    /** Both fists on the floor. */
    public static void strikeFloor(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        slam(patch, clip, phase, inFront(patch, 1.4), null, SorceryConfig.specialDamage(clip.hitOf(phase)), SpecialHit.SLAM_WAVE);
    }

    /** The elbow: harder the further he has fallen. */
    public static void strikeWithElbow(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        ServerPlayer player = patch.getOriginal();
        double fallen = player.getData(SorceryAttachments.SPECIAL_CAST).highest - player.getY();
        slam(patch, clip, phase, inFront(patch, 0.6), null, SpecialRules.elbowDamage(SorceryConfig.specialDamage(clip.hitOf(phase)),
            (float) fallen, SorceryConfig.SPECIAL_ELBOW_PER_BLOCK.get().floatValue(), SorceryConfig.SPECIAL_ELBOW_MOST.get().floatValue()),
            SpecialHit.ELBOW_WAVE);
    }

    private static Vec3 inFront(ServerPlayerPatch patch, double blocks) {
        return patch.getOriginal().position().add(SpecialPaths.ahead(patch.getYRot()).scale(blocks));
    }

    /**
     * One blow against the floor: the full hit for whoever is right there, a weaker one with a
     * push for enemies around, and cracks in the ground. The cracks are Epic Fight's; they are
     * only drawn, no block changes.
     *
     * @param only the one who gets the full hit; null = everybody within reach of the middle
     */
    private static void slam(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase, Vec3 middle, @Nullable LivingEntity only,
                             float damage, SpecialHit wave) {
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = player.getData(SorceryAttachments.SPECIAL_CAST);
        if (cast.slammed) {
            return; // The hit window is open for more than one tick; the floor is hit once.
        }
        cast.slammed = true;

        double waveReach = SorceryConfig.SPECIAL_WAVE_RADIUS.get();
        double most = Math.max(waveReach, SLAM_REACH) + 2.0;
        List<LivingEntity> near = player.level().getEntitiesOfClass(LivingEntity.class,
            AABB.ofSize(middle, most * 2.0, WAVE_HEIGHT * 2.0 + 2.0, most * 2.0), other -> other != player && other.isAlive());
        // The nearest first: he is the one the move was meant for, and the Focus goes into him.
        near.sort(Comparator.comparingDouble(other -> other == only ? -1.0 : other.distanceToSqr(middle)));
        for (LivingEntity other : near) {
            double distance = other.position().subtract(middle).horizontalDistance() - other.getBbWidth() / 2.0;
            if (other != only && (Math.abs(other.getY() - middle.y) > WAVE_HEIGHT || !player.hasLineOfSight(other))) {
                continue;
            }
            if (other == only || only == null && distance <= SLAM_REACH) {
                SpecialMoves.during(patch, clip.hitOf(phase), damage, middle, () -> hit(patch, clip, phase, other));
            } else if (distance <= waveReach && isEnemyOf(player, other)) {
                SpecialMoves.during(patch, wave, SorceryConfig.specialDamage(wave), middle, () -> hit(patch, clip, phase, other));
            }
        }
        // The point has to lie inside the block that cracks, so a little below the feet.
        LevelUtil.circleSlamFracture(player, player.level(), new Vec3(middle.x, player.getY() - 0.5, middle.z), waveReach,
            false, false, false);
    }

    /** The wave leaves villagers, pets and grazing animals alone, and endermen and piglins who are not angry at the player. */
    private static boolean isEnemyOf(ServerPlayer player, LivingEntity other) {
        return other instanceof Enemy && !(other instanceof NeutralMob) || other instanceof Mob mob && mob.getTarget() == player;
    }

    /** One hit on one target: the inner part of Epic Fight's {@code AttackAnimation.hurtCollidingEntities}. */
    private static void hit(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase, LivingEntity target) {
        if (!target.isAlive() || patch.getCurrentlyAttackTriedEntities().contains(target) || patch.isTargetInvulnerable(target)) {
            return;
        }
        EpicFightDamageSource source = clip.getEpicFightDamageSource(patch, target, phase);
        // After any hit a mob ignores weaker damage for half a second; Epic Fight clears that for its own hits too.
        int invulnerableBefore = target.invulnerableTime;
        target.invulnerableTime = 0;
        AttackResult result = patch.attack(source, target, InteractionHand.MAIN_HAND);
        target.invulnerableTime = invulnerableBefore;
        if (result.resultType.dealtDamage()) {
            SoundEvent sound = EpicFightSounds.BLUNT_HIT_HARD.get();
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(), sound, target.getSoundSource(), 1.0F, 1.0F);
            EpicFightParticles.AIR_BURST.get().spawnParticleWithArgument((ServerLevel) target.level(), target, patch.getOriginal());
        }
        patch.getCurrentlyAttackTriedEntities().add(target);
        if (result.resultType.shouldCount()) {
            patch.getCurrentlyActuallyHitEntities().add(target);
        }
    }
}
