package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.combat.special.HeavyImpact;
import com.sorcery.epicfightsorcery.combat.special.SpecialProtection;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.ApplyStunEvent;
import yesman.epicfight.gameasset.Animations;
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
 * last hit of a fighting style's combo set the length themselves, from the config, and the special
 * moves set theirs; all of them ask here.
 * <p>
 * Epic Fight 21.17.3 loses the length on the way: its {@code ApplyStunEvent} never stores the time it is
 * given, so every short stun lasted about 0.15 seconds, whatever was asked. {@link #onApplyStun} puts the
 * length back in, for the stuns of this mod and the punches of a Sorcerer only. What a mob's blow does to a
 * player, and what other weapons do, stays as Epic Fight has it.
 */
public final class Stuns {
    private Stuns() {}

    /**
     * The stun {@link #apply} is starting right now. Server thread only.
     *
     * @param whip   its picture for a human's body; null = the flinch
     * @param goesOn whoever is in the middle of a whip goes on in it
     */
    private record Wanted(LivingEntity target, int ticks, @Nullable AnimationAccessor<WhipAnimation> whip, boolean goesOn) {}

    @Nullable
    private static Wanted wanted;

    /** The last stun given to somebody Epic Fight does not animate ({@link HeldStill}): {@link HoldStun#seriesOver} keeps it and no more. */
    private record Still(LivingEntity target, int ticks, long gameTime) {}

    @Nullable
    private static Still still;

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Entity.APPLY_STUN.registerEvent(Stuns::onApplyStun);
    }

    /** Epic Fight is about to play a flinch. Gives it the length it should have, and after some blows another picture. */
    private static void onApplyStun(ApplyStunEvent event) {
        LivingEntity target = event.getEntityPatch().getOriginal();
        StaticAnimation clip = event.getStunAnimation().get();
        boolean asked = wanted != null && wanted.target() == target;
        AnimationAccessor<WhipAnimation> whip = null;
        // The flinch and the stagger can be made longer; a fall takes as long as it takes.
        if (event.getStunType() == StunType.SHORT || event.getStunType() == StunType.LONG) {
            whip = hasAHumansBody(target) ? asked ? wanted.whip() : HoldStun.whipOfPunch(target) : null;
            int shortest = StunLength.ticks(0.0F, clip.getTransitionTime(), clip.getTotalTime());
            int ticks = asked ? wanted.ticks() : HoldStun.lengthOfPunch(target, shortest);
            // The new flinch replaces the old one. Of two stuns the longer counts, so it takes over what is left.
            ticks = Math.max(ticks, HoldStun.ticksLeft(target));
            WhipAnimation still = asked && wanted.goesOn() ? WhipAnimation.playedBy(event.getEntityPatch()) : null;
            if (ticks > 0 && (whip != null || still != null)) {
                event.setSTunAnimation(whip != null ? whip : still.getAccessor());
                event.setStunTime(whip != null ? StunPace.secondsAfterTheBlend(ticks) : -StunPace.secondsAfterTheBlend(ticks));
                HoldStun.stunnedByOther(target, ticks);
                return;
            }
            if (ticks > 0) {
                event.setStunTime(StunLength.extraBlend(ticks, clip.getTransitionTime(), clip.getTotalTime()));
            }
        }
        int lasts = StunLength.ticks(event.getStunTime(), clip.getTransitionTime(), clip.getTotalTime());
        HoldStun.stunnedByOther(target, lasts);
        if (event.getStunType() == StunType.KNOCKDOWN) {
            HoldStun.thrown(target, lasts);
        }
    }

    /**
     * Stuns the target for this many seconds. False when nothing happened: no time given, the
     * target has Epic Fight's stun immunity, the entity has no flinch animation, or it was held up to the
     * limit and must get its turn now ({@link HoldStun#mustGetHisTurn}), or nothing light breaks this one off
     * ({@link SpecialProtection#isSteady}). Just before that turn the stun is
     * cut to what is left of the hold. Whoever Epic Fight does not animate, a slime for example, stands still
     * for that time instead ({@link HeldStill}).
     * <p>
     * Side effect to know about: Epic Fight stops the target where it stands and cancels every
     * vanilla knockback on it for the rest of this tick. A push meant to go with the stun has to
     * be given after this call, through the patch's own {@code knockBackEntity}.
     */
    public static boolean apply(LivingEntity target, float seconds) {
        return apply(target, seconds, null, false);
    }

    /**
     * The same, but he goes the way of the blow with his whole body ({@link WhipAnimation}). A mob without a human's body gets
     * the short flinch.
     */
    public static boolean whip(LivingEntity target, float seconds, AnimationAccessor<WhipAnimation> whip) {
        return apply(target, seconds, whip, false);
    }

    /** The stun he is in becomes longer: from now on so many seconds. Whoever is in the middle of a whip goes on in it. */
    public static boolean prolong(LivingEntity target, float seconds) {
        return apply(target, seconds, null, true);
    }

    private static boolean apply(LivingEntity target, float seconds, @Nullable AnimationAccessor<WhipAnimation> whip, boolean goesOn) {
        if (!(seconds > 0.0F)) {
            return false;
        }
        int ticks = Math.min(Math.max(1, Math.round(seconds * 20.0F)), HoldStun.mostTicks(target));
        return ticks > 0 && !SpecialProtection.isSteady(target) && flinch(target, new Wanted(target, ticks, whip, goesOn));
    }

    /** Has he no flinch to play, a slime for example, so that a stun only makes him stand still? */
    public static boolean onlyStandsStill(LivingEntity target) {
        return HeldStill.fits(target);
    }

    /** Is a stun of the mod beginning for him right now? */
    public static boolean isGivenNow(LivingEntity target) {
        return wanted != null && wanted.target() == target;
    }

    private static boolean flinch(LivingEntity target, Wanted stun) {
        if (target.hasEffect(EpicFightMobEffects.STUN_IMMUNITY) || SpecialProtection.cannotBeBrokenOff(target)) {
            return false;
        }
        // Null when Epic Fight does not animate this kind of entity and its rule "globalStun" is off.
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        // He has no flinch to play, so he stands still for the same time. No event tells of it, so the turn rules hear of it here.
        boolean standsStill = HeldStill.fits(target);
        if (patch == null && !standsStill) {
            return false;
        }
        wanted = stun;
        try {
            // SHORT is the stun type whose length the caller sets. False when the mob has no flinch animation.
            boolean flinches = patch != null && patch.applyStun(StunType.SHORT, stun.ticks() / 20.0F);
            if (standsStill) {
                HeldStill.hold(target, stun.ticks());
                HoldStun.stunnedByOther(target, stun.ticks());
                still = new Still(target, stun.ticks(), target.level().getGameTime());
            }
            return flinches || standsStill;
        } finally {
            wanted = null;
        }
    }

    /** Asked by {@link HoldStun#seriesOver}: ticks for which a stun of this very tick holds somebody without a flinch; 0 for none. */
    static int stillSinceThisTick(LivingEntity target) {
        Still given = still;
        return given != null && given.target() == target && given.gameTime() == target.level().getGameTime() ? given.ticks() : 0;
    }

    /**
     * Throws the target on its back; it lies for a moment and gets up again. A push given after
     * this call still moves it, which Epic Fight's own knockdown does not allow: that one stops
     * the target in every tick. False when nothing happened, for the same reasons as {@link #apply}.
     */
    public static boolean knockDown(LivingEntity target) {
        return knockDown(target, SorcerySpecials.THROWN);
    }

    /**
     * Kicked on the side of the head: he folds over sideways, and when the impact is over he falls that way.
     *
     * @param toHisRight as he sees it, who looks at the player
     */
    public static boolean kickOver(LivingEntity target, boolean toHisRight) {
        return knockDown(target, toHisRight ? SorcerySpecials.KICKED_OVER_RIGHT : SorcerySpecials.KICKED_OVER_LEFT);
    }

    /**
     * @param wanted how he falls after this blow ({@link HeavyImpact#fallAfter}). Whoever has no human's body falls in his own way, and at once
     */
    public static boolean knockDown(LivingEntity target, AnimationAccessor<? extends StaticAnimation> wanted) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        // The short flinch first: it does all of Epic Fight's own bookkeeping of a stun, asks the
        // other mods, and cancels vanilla's knockback of the same hit. The next clip replaces it.
        // Not through apply: whoever must get his turn can still be thrown down, and gets it when he is up again.
        if (patch == null || !flinch(target, new Wanted(target, 2, null, false))) {
            return false;
        }
        AssetAccessor<? extends StaticAnimation> own = patch.getHitAnimation(StunType.KNOCKDOWN);
        if (own == null) {
            return true;
        }
        boolean human = own.registryName().equals(Animations.BIPED_KNOCKDOWN.registryName());
        // A spider or a ravager has a knockdown clip for its own body, or none.
        AssetAccessor<? extends StaticAnimation> fall = human ? wanted : own;
        patch.playAnimationSynchronized(fall, 0.0F);
        HoldStun.thrown(target, ticksOf(fall.get(), target));
        return true;
    }

    private static int ticksOf(StaticAnimation fall, LivingEntity who) {
        return StunLength.ticks(HeavyImpact.adds(fall, who), fall.getTransitionTime(), fall.getTotalTime());
    }

    /** So long somebody lies whom {@link #knockDown(LivingEntity)} has thrown over. */
    static int ticksOfAFall() {
        StaticAnimation fall = SorcerySpecials.THROWN.get();
        return StunLength.ticks(0.0F, fall.getTransitionTime(), fall.getTotalTime());
    }

    /**
     * The target bends over and stumbles, but keeps its feet: Epic Fight's long stagger, about 0.8
     * seconds, or longer when it is held for longer ({@link HoldStun}): it then bends over more slowly.
     * As with {@link #knockDown}, a push given after this call moves it, and nothing else does. A mob without a
     * human's body gets the short flinch for {@code seconds}. False when nothing happened, for the same reasons
     * as {@link #apply}.
     */
    public static boolean stagger(LivingEntity target, float seconds) {
        return staggers(target, seconds, SorcerySpecials.STAGGERED);
    }

    /** The same, but a push takes him no further than it says: over the floor he does not glide. */
    public static boolean staggerNear(LivingEntity target, float seconds) {
        return staggers(target, seconds, SorcerySpecials.STAGGERED_NEAR);
    }

    /** A blow into the body: he folds over the fist, holds his belly and gives half a block, in 0.8 seconds. The rest as with {@link #stagger}. */
    public static boolean bendOver(LivingEntity target, float seconds) {
        return staggers(target, seconds, SorcerySpecials.BENT_OVER);
    }

    /** A blow into the back: the back arches over it, and he stumbles half a block on. Longer than a second he holds the place that hurts. As with {@link #stagger}. */
    public static boolean archTheBack(LivingEntity target, float seconds) {
        return staggers(target, seconds, seconds > 1.0F ? SorcerySpecials.KICKED_IN_THE_BACK_LONG : SorcerySpecials.KICKED_IN_THE_BACK);
    }

    /**
     * Drives the target into the floor: he hits it with his back, comes up half a block, lands and gets up, all in about one
     * and a half seconds. To Epic Fight this is a stagger and no knockdown, so ordinary hits reach him all the time; the next
     * one puts him on his feet. A mob without a human's body gets the short flinch.
     */
    public static boolean bounce(LivingEntity target, float seconds) {
        return staggers(target, seconds, SorcerySpecials.BOUNCED);
    }

    /** In the clip of {@link #bounce}: his back is on the floor, and from here on he comes up. */
    private static final float LIES = 0.067F;

    /** The same for one whose back is on the floor already. */
    public static boolean bouncesUp(LivingEntity target, float seconds) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        if (patch == null || !hasAHumansBody(target)) {
            return bounce(target, seconds);
        }
        if (!apply(target, seconds)) {
            return false;
        }
        patch.playAnimationSynchronized(SorcerySpecials.BOUNCED, -LIES);
        return true;
    }

    /**
     * The head drives him down: he hangs at the brow as long as the impact lasts, and goes over backwards into the floor with whoever holds him there. As with
     * {@link #bounce}, which takes over when he has hit it. Ask {@link #hasAHumansBody} first.
     */
    public static boolean driveDown(LivingEntity target, float seconds) {
        return staggers(target, seconds, SorcerySpecials.DRIVEN_DOWN_ALIVE);
    }

    /**
     * Kicked off his feet by somebody who comes after him: he folds over to his right, flies, hits the floor, turns up in the air and comes down on his feet.
     * To Epic Fight a stagger like {@link #bounce}, so the next blow finds him all the time. In flight already he flies on. Ask {@link #hasAHumansBody} first.
     *
     * @param from seconds of the clip that have passed: what he has done since the kick met him
     */
    public static boolean kickOff(LivingEntity target, float seconds, float from) {
        Vec3 flies = target.getDeltaMovement();
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        if (patch == null || !apply(target, seconds)) {
            return false;
        }
        patch.playAnimationSynchronized(SorcerySpecials.KICKED_OFF, -from);
        target.setDeltaMovement(flies);
        target.hurtMarked = true;
        return true;
    }

    /**
     * Somebody stands on his head: he goes down to his knees under him and hangs there limp until something else happens to him,
     * so many seconds at most. False as for {@link #apply}. Ask {@link #hasAHumansBody} first: everybody else only flinches.
     */
    public static boolean pressDown(LivingEntity target, float seconds) {
        return staggers(target, seconds, SorcerySpecials.PRESSED_DOWN);
    }

    /** Does he move like a player or a zombie? Only then do the clips for whoever is hit fit him. */
    public static boolean hasAHumansBody(LivingEntity target) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        AssetAccessor<? extends StaticAnimation> own = patch == null ? null : patch.getHitAnimation(StunType.LONG);
        return own != null && own.registryName().equals(Animations.BIPED_HIT_LONG.registryName());
    }

    private static boolean staggers(LivingEntity target, float seconds, AnimationAccessor<? extends StaticAnimation> accessor) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        if (patch == null) {
            // Nothing to bend over with: he stands still for that time.
            return HeldStill.fits(target) && apply(target, seconds);
        }
        // The flinch first, for the bookkeeping: see knockDown.
        if (!apply(target, seconds)) {
            return false;
        }
        if (hasAHumansBody(target)) {
            StaticAnimation clip = accessor.get();
            // Just before his turn there may be too little time for the whole clip; then the short flinch stays.
            if (StunLength.ticks(0.0F, clip.getTransitionTime(), clip.getTotalTime()) <= HoldStun.mostTicks(target)) {
                patch.playAnimationSynchronized(accessor,
                    StunLength.extraBlend(HoldStun.ticksLeft(target), clip.getTransitionTime(), clip.getTotalTime()));
            }
        }
        return true;
    }

    /** False for whoever is immune to stuns, has a shield against them, or has no flinch at Epic Fight (golem, ravager, wither, dragon). */
    public static boolean canBeStunned(LivingEntity target) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        return patch != null && !target.hasEffect(EpicFightMobEffects.STUN_IMMUNITY) && patch.getStunShield() <= 0.0F
            && patch.getHitAnimation(StunType.SHORT) != null;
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
