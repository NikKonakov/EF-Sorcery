package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlow;
import com.sorcery.epicfightsorcery.combat.rules.WhipAnimation;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.KnockdownAnimation;
import yesman.epicfight.api.animation.types.LongHitAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.math.QuaternionUtils;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The impact of a blow with weight ({@link SpecialHit#isHeavy}; the author on Final Blow: "no impact is felt",
 * although he gathers all his power in the fist). In the order in which it is seen:
 * <ol>
 *   <li>The enemy folds over the fist, or his head flies back when it came from below ({@link #throwsTheHeadBack}), and the picture of both is held ({@code combat/hitstop/}, {@code HitKind.HEAVY}). The enemy
 *       shudders. Unlike after every other hit the clips of both wait as well: the attacker's by
 *       {@code combat/fist/PhaseClock.withImpact}, the enemy's by {@link #foldsAndWaits}. Otherwise what is drawn after the
 *       contact, the braking of the one and the fall of the other, would run off behind the held picture.</li>
 *   <li>When the attacker's clip goes on, the enemy flies: {@link #throwThem}, asked by {@link SpecialMoves#tick}.</li>
 * </ol>
 * Nothing here can keep anybody: both waits are a stretch of a clip's own timeline, and when the attacker's clip is broken
 * off the enemy flies at once. The length is the one of the hit-stop for this kind of blow
 * ({@link SpecialHit#impact}, the section {@code hitStop} of the settings); 0 there switches the wait off as well.
 */
public final class HeavyImpact {
    private HeavyImpact() {}

    /**
     * Somebody the blow has met, with what, and which way the fist went.
     *
     * @param flash the blow was a Black Flash of this move ({@link BlackFlash}); null for every other one
     * @param at    the game time of the touch
     */
    record Struck(LivingEntity target, SpecialHit hit, Vec3 way, @Nullable FlashMove flash, long at) {

        /** From here the push comes: he flies the way of the fist, also when the attacker has gone on past him. */
        Vec3 pushedFrom() {
            return target.position().subtract(way);
        }

        private Fall fall() {
            return flash != null ? new Fall(SorcerySpecials.THROWN_AFTER, SorcerySpecials.DIES_THROWN) : Fall.of(hit);
        }
    }

    /**
     * How somebody falls after a heavy blow.
     *
     * @param thrown the fall he gets up from
     * @param dies   the same for whoever it has killed
     */
    private record Fall(AnimationAccessor<KnockdownAnimation> thrown, AnimationAccessor<LongHitAnimation> dies) {

        private static Fall of(SpecialHit hit) {
            return hit == SpecialHit.RISING_UPPERCUT || hit == SpecialHit.KNEE_UP ? new Fall(SorcerySpecials.THROWN_UP, SorcerySpecials.DIES_THROWN_UP)
                : hit.leavesHimStanding() ? new Fall(SorcerySpecials.THROWN_AFTER, SorcerySpecials.DIES_FOLDED)
                : hit.drivesDownWhomItKills() ? new Fall(SorcerySpecials.THROWN_AFTER, SorcerySpecials.DRIVEN_INTO_THE_FLOOR)
                : hit == SpecialHit.AIR_LARIAT ? new Fall(SorcerySpecials.FLIPPED, SorcerySpecials.DIES_FLIPPED)
                : hit.impact() == HitKind.HEAVIEST ? new Fall(SorcerySpecials.THROWN_LAST, SorcerySpecials.DIES_THROWN_LAST)
                : new Fall(SorcerySpecials.THROWN_AFTER, SorcerySpecials.DIES_THROWN);
        }
    }

    /** Degrees the chest and, on top of that, the head are bent back by a blow from below, as long as he hangs over the fist. */
    private static final float CHEST_BACK = 35.0F;
    private static final float HEAD_BACK = 50.0F;
    /** Moments of the fall's clip at which the clip itself has laid the chest and the head so far back that nothing is added any more. */
    private static final float CHEST_FALLS = 0.25F;
    private static final float HEAD_FALLS = 0.35F;

    /** The falls that wait folded over, each with the kind of blow whose impact it waits for: a clip knows only itself, not the blow. */
    private static final Map<StaticAnimation, HitKind> WAIT_FOR = new IdentityHashMap<>();

    /** Up to here on the fall's own clip he is folded over, and that part passes slowly: hardly a move. */
    private static final float FOLDED = 0.05F;
    private static final float TICK = 0.05F;
    /** Degrees from straight ahead in which the cartwheel throws: the way its leg goes, as the fall is drawn. */
    private static final float TO_THE_SIDE = 49.0F;
    /** Blocks ahead of him at which an enemy stands whom he wants to go on hitting, and the furthest the leg takes somebody there. */
    private static final double STANDS_IN_FRONT = 1.2;
    private static final double FURTHEST_IN_FRONT = 3.0;

    /**
     * Server. The blow has taken health.
     *
     * @param flies false = his block broke and he stays where he is
     */
    static void lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean flies) {
        if (flies) {
            cast.struck.add(new Struck(target, hit, wayOf(patch, cast, target, hit), null, target.level().getGameTime()));
        }
    }

    /**
     * The way the player will face ({@link TurnRound}); away from him for a blow that goes round and for whoever dies of it at his side ({@link LastBlowKills}); between ahead and his side for the cartwheel. Somebody
     * right inside him has no way of his own, so he goes ahead too.
     */
    static Vec3 wayOf(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit) {
        if (hit.throwsToHisSide() && !cast.takenAlong.contains(target)) {
            return SpecialPaths.ahead(patch.getYRot() + (cast.toTheLeft ? -TO_THE_SIDE : TO_THE_SIDE));
        }
        Vec3 away = target.position().subtract(patch.getOriginal().position()).multiply(1.0, 0.0, 1.0).normalize();
        return (hit.goesRound() || cast.takenAlong.contains(target)) && away.lengthSqr() > 0.0 ? away : SpecialPaths.ahead(TurnRound.facesThen(patch));
    }

    /**
     * Server, once the fall has begun. He turns to the player, as Epic Fight turns whoever it stuns itself. Else somebody
     * hit from behind would fall over backwards towards the fist, and fly the other way. The falls to the side are drawn for
     * somebody who looks against the way the player faces, wherever the wheel has taken him meanwhile.
     */
    static void turns(ServerPlayerPatch player, SpecialCast cast, LivingEntity target, SpecialHit hit) {
        if ((cast.extendsTheSeries || hit.leavesHimStanding()) && !(target instanceof Player)) {
            // He will stand in front of him, and his own clip takes him back along that line.
            target.lookAt(EntityAnchorArgument.Anchor.FEET, target.position().subtract(SpecialPaths.ahead(TurnRound.facesThen(player))));
            return;
        }
        turnsTo(target, hit.throwsToHisSide() ? target.position().subtract(SpecialPaths.ahead(player.getYRot())) : player.getOriginal().position());
    }

    static void turnsTo(LivingEntity target, Vec3 place) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        if (patch != null && !(target instanceof Player) && Stream.of(SorcerySpecials.THROWN_AFTER, SorcerySpecials.DIES_THROWN, SorcerySpecials.THROWN_UP,
                SorcerySpecials.DIES_THROWN_UP, SorcerySpecials.DIES_FOLDED, SorcerySpecials.DRIVEN_INTO_THE_FLOOR, SorcerySpecials.FLIPPED, SorcerySpecials.DIES_FLIPPED, SorcerySpecials.THROWN_LAST, SorcerySpecials.DIES_THROWN_LAST, SorcerySpecials.KICKED_OVER_RIGHT, SorcerySpecials.KICKED_OVER_LEFT)
                .anyMatch(fall -> SpecialMoves.isPlaying(patch, fall.registryName().toString()))) {
            target.lookAt(EntityAnchorArgument.Anchor.FEET, place);
        }
    }

    /**
     * Server, in every tick of the impact. Whoever it has met in the air stays there: he would fall away under the picture that stands
     * still. Somebody with the floor under him is left alone, whatever the game says of him: gravity has to press him onto it, or he
     * would take off without the floor's friction and fly half as far again.
     */
    static void holdInTheAir(SpecialCast cast) {
        for (Struck struck : cast.struck) {
            LivingEntity target = struck.target();
            if (isInTheAir(target)) {
                target.setDeltaMovement(Vec3.ZERO);
                target.hurtMarked = true;
            }
        }
    }

    /** Has he no floor right under him? */
    static boolean isInTheAir(LivingEntity target) {
        return !target.onGround() && target.level().noCollision(target, target.getBoundingBox().move(0.0, -SpecialRules.AIR_FROM_BLOCKS, 0.0));
    }

    /**
     * Server, in every tick of the impact. Whoever the blow has killed folds over and waits like the others: he gets our
     * own clip in place of Epic Fight's death, which takes every push away, and the game's own push is taken back. Not in
     * {@link #lands}, because the game lets him die only after that.
     */
    static void holdTheDead(ServerPlayer player, SpecialCast cast) {
        for (Struck struck : cast.struck) {
            LivingEntity target = struck.target();
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
            Fall fall = struck.fall();
            if (patch != null && target.isDeadOrDying() && KillingBlow.diesLikeAHuman(patch)
                    && !SpecialMoves.isPlaying(patch, fall.dies().registryName().toString())) {
                patch.playAnimationSynchronized(fall.dies(), 0.0F);
                // Whoever dies falls over backwards, so he looks against the way he will fly.
                turnsTo(target, struck.hit().throwsToHisSide() ? struck.pushedFrom() : player.position());
                target.setDeltaMovement(Vec3.ZERO);
                target.hurtMarked = true;
            }
        }
    }

    /** Server. The impact is over: everybody it has met flies the way of the fist, and whoever it has killed further ({@link KillingBlow}). */
    static void throwThem(ServerPlayerPatch patch, SpecialCast cast) {
        throwThem(patch, cast, cast.struck);
        cast.struck.clear();
    }

    /**
     * Server, in every tick of a Black Flash's impact. It holds only the one it has met: whoever else stood in the way of the same blow flies
     * when the impact of an ordinary one is over.
     */
    static void throwTheOthers(ServerPlayerPatch patch, SpecialCast cast) {
        long now = patch.getOriginal().level().getGameTime();
        List<Struck> fly = cast.struck.stream().filter(struck -> struck.flash() == null
            && now - struck.at() >= Math.round(SorceryConfig.HIT_STOP.impactSeconds(struck.hit()) * 20.0F)).toList();
        throwThem(patch, cast, fly);
        cast.struck.removeAll(fly);
    }

    private static void throwThem(ServerPlayerPatch patch, SpecialCast cast, List<Struck> all) {
        for (Struck struck : all) {
            LivingEntity target = struck.target();
            if (struck.flash() != null) {
                BlackFlash.goesOn(patch, cast, struck);
                continue;
            }
            HurtableEntityPatch<?> thrown = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
            if (thrown == null || target.isRemoved() || target.level() != patch.getOriginal().level()) {
                continue;
            }
            if (target.isDeadOrDying() && struck.hit().drivesDownWhomItKills()) {
                DrivenDown.begins(patch, cast, target);
                continue;
            }
            if (target.isDeadOrDying()) {
                LandingSound.tearsOff(cast, target, 0.0F);
                KillingBlow.throwDead(patch.getOriginal(), target, struck.pushedFrom(), SorceryConfig.SPECIAL.push(struck.hit()), SorceryConfig.SPECIAL.lift(struck.hit()),
                    struck.hit().whenItKills());
                leavesATrail(patch, cast, target);
                continue;
            }
            if (struck.hit().leavesHimStanding()) {
                continue; // His own clip gives half a block, and he stays in reach.
            }
            if (cast.extendsTheSeries) {
                pushesInFrontOfHim(patch, cast, target);
            } else {
                LandingSound.tearsOff(cast, target, 0.0F);
                float inReach = Strengthened.throwsSoFar(cast, target);
                if (inReach > 0.0F) {
                    SpecialEffects.throwSoFar(patch.getOriginal(), target, thrown, struck.hit(), inReach, struck.pushedFrom());
                } else {
                    SpecialEffects.throwAway(target, thrown, struck.hit(), SorceryConfig.SPECIAL.push(struck.hit()), struck.pushedFrom(), false);
                }
                leavesATrail(patch, cast, target);
            }
        }
    }

    /**
     * What whoever he throws leaves behind: the trail of a Black Flash when the blow was one for somebody else, and the way of every other
     * special if not. Never both, they would lie over each other. {@link BlackFlash} sees to the one the Black Flash has met.
     */
    private static void leavesATrail(ServerPlayerPatch patch, SpecialCast cast, LivingEntity thrown) {
        boolean staysThere = thrown instanceof Mob mob && mob.isNoAi() || BlackFlash.isTooHeavy(thrown) || SpecialProtection.cannotBeBrokenOff(thrown);
        if (cast.flash != null && !staysThere) {
            SpecialFx.flashThrowsAnother(patch.getOriginal(), thrown);
        } else {
            SpecialTraces.tearsOff(patch.getOriginal(), thrown, 0.0F);
        }
    }

    /** The leg takes him along to that side, no further than right in front of the place where the move ends: there the next hit finds him. */
    private static void pushesInFrontOfHim(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
        ServerPlayer player = patch.getOriginal();
        Vec3 way = SpecialPaths.whereItEnds(player, cast, patch.getYRot()).add(SpecialPaths.ahead(patch.getYRot()).scale(STANDS_IN_FRONT))
            .subtract(target.position()).multiply(1.0, 0.0, 1.0);
        double blocks = Math.min(way.length(), FURTHEST_IN_FRONT);
        if (blocks > 0.1) {
            SpecialEffects.pushNear(target, (float) blocks, target.position().subtract(way));
        }
    }

    /** The picture of whoever this blow leaves standing ({@link SpecialHit#leavesHimStanding}): it waits out the impact by itself. */
    static AnimationAccessor<WhipAnimation> standsAfter(SpecialHit hit) {
        return hit == SpecialHit.KNEE_UP ? SorcerySpecials.REELS_FROM_THE_KNEE : SorcerySpecials.FOLDED_OVER_THE_HOOK;
    }

    /** How whoever this blow throws falls: after a heavy one only when its impact is over. */
    static AnimationAccessor<KnockdownAnimation> fallAfter(SpecialHit hit) {
        return hit.isHeavy() ? Fall.of(hit).thrown() : SorcerySpecials.THROWN;
    }

    /** Bends the chest and the head back in the first pictures of a fall: the blow came from below, under his chin. */
    public static <A extends LongHitAnimation> A throwsTheHeadBack(A fall) {
        fall.addProperty(StaticAnimationProperty.POSE_MODIFIER, (playing, pose, patch, time, partialTicks) -> {
            bendBack(pose, "Chest", CHEST_BACK * stillAdded(time, CHEST_FALLS));
            bendBack(pose, "Head", HEAD_BACK * stillAdded(time, HEAD_FALLS));
        });
        return fall;
    }

    /** 1 as long as he waits, then less and less until the clip has done the same by itself. */
    private static float stillAdded(float time, float until) {
        return Mth.clamp((until - time) / (until - FOLDED), 0.0F, 1.0F);
    }

    /** The joint's own rotation is changed, so that the blend into the fall shows it too. A dedicated server may not have loaded it. */
    private static void bendBack(Pose pose, String joint, float degrees) {
        if (degrees > 0.0F && pose.hasTransform(joint)) {
            // As when Epic Fight bends a player's chest for a look up.
            pose.get(joint).rotation().premul(QuaternionUtils.XP.rotationDegrees(-degrees));
        }
    }

    /**
     * Makes a fall wait in its first picture, folded over, as long as the attacker's clip waits.
     *
     * @param kind the blows it is played after
     */
    public static <A extends LongHitAnimation> A foldsAndWaits(A fall, HitKind kind) {
        WAIT_FOR.put(fall, kind);
        fall.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) ->
            // The blend into it runs in real time. While Epic Fight works that blend out it asks with two different times.
            playing.isLinkAnimation() || before != now || before >= FOLDED ? speed
                : Math.min(speed, (FOLDED - enters(fall)) / Math.max(0.001F, waits(fall, patch.getOriginal()))));
        return fall;
    }

    /**
     * The same for a fall of our own whose first pictures already show how he folds over: they last as long as the impact.
     *
     * @param folded seconds of those pictures in its clip
     * @param hit    whose impact it is
     */
    public static <A extends LongHitAnimation> A foldsFirst(A fall, float folded, SpecialHit hit) {
        fall.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) ->
            playing.isLinkAnimation() || before != now || before >= folded ? speed
                : (folded - enters(fall)) / Math.max(TICK, SorceryConfig.HIT_STOP.impactSeconds(hit) - blend(fall)));
        return fall;
    }

    /** Real seconds of the blend into the fall: whole ticks. */
    private static float blend(StaticAnimation fall) {
        return (float) Math.ceil(fall.getTransitionTime() / TICK - 0.001F) * TICK;
    }

    /** Where the fall's clip begins after that: what is left of the last tick is taken off it. */
    private static float enters(StaticAnimation fall) {
        return blend(fall) - fall.getTransitionTime();
    }

    /** Real seconds he is folded over after the blend: as long as blows of that kind are held, or as the Black Flash that has met him. */
    private static float waits(StaticAnimation fall, LivingEntity who) {
        float flash = FlashHold.secondsOf(who);
        return Math.max(0.0F, (flash > 0.0F ? flash : SorceryConfig.HIT_STOP.impactSeconds(WAIT_FOR.get(fall))) - blend(fall));
    }

    /** Seconds by which the wait makes this fall longer than its file for this one; 0 for every other clip. */
    public static float adds(StaticAnimation clip, LivingEntity who) {
        return WAIT_FOR.containsKey(clip) ? Math.max(0.0F, waits(clip, who) - (FOLDED - enters(clip))) : 0.0F;
    }

    /** The part of {@link #adds} that is still to come. */
    public static float stillAdds(AnimationPlayer playing, LivingEntity who) {
        StaticAnimation clip = playing.getRealAnimation().get();
        float gone = playing.getAnimation().get().isLinkAnimation() ? 0.0F : (playing.getElapsedTime() - enters(clip)) / (FOLDED - enters(clip));
        return adds(clip, who) * Math.max(0.0F, Math.min(1.0F, 1.0F - gone));
    }
}
