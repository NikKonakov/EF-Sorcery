package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.combat.defense.GuardPunish;
import com.sorcery.epicfightsorcery.combat.defense.GuardZone;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.combat.fist.SprintHit;
import com.sorcery.epicfightsorcery.combat.special.HeavyImpact;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.AirSlashAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.animation.AnimationBeginEvent;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.StunType;

/**
 * An enemy is held in a stun while the answer to him runs: after his blow
 * was blocked or parried, and between the punches of a series. When and how long is in {@link HoldRules};
 * this class listens to the game, asks the rules and plays the stun ({@link Stuns}).
 * <p>
 * The one home of the rule. Whoever lets a Sorcerer stop a blow calls {@link #afterBlock} or
 * {@link #afterParry}; the last hit of a series calls {@link #beforeLastHit} and {@link #afterLastHit}, a special
 * {@link #seriesOver}, or {@link #goesOn} while more of it may follow. Attacks need no call: every attack
 * clip of Epic Fight, a special too, is noticed when it begins, and the moment it lands is read from the
 * clip itself. So he is held through the short pause after a punch and until the next punch or the special
 * the player chose in it arrives. A hold that a defence gave, though, goes on only for the next hit of the series or a counter
 * ({@link HoldRules#isByDefence}). A special that misses holds nobody during the rest of its clip: that time
 * is the player's punishment, and the enemy may strike.
 * <p>
 * Players are never held by it, only mobs. Whoever Epic Fight does not animate, a slime for example, has no stun to play: in every
 * place where a zombie is stunned he stands still for the same time ({@link HeldStill}), by the same rules and with the same turn
 * after it (every blow holds a slime on the spot like a zombie). Server thread only.
 */
public final class HoldStun {
    private HoldStun() {}

    /** An attack holds an enemy at most this many blocks away, in front of the player; a special out of a sprint as far as it goes. */
    private static final double REACH = 4.0;
    /** The hold ends this many ticks after the hit window closes, so that no blow comes a moment too late. */
    private static final int AFTER_CONTACT_TICKS = 2;
    /** An attack in the air lands on its target before the player lands on the floor, and only there his pause begins. */
    private static final int LANDING_TICKS = 4;

    /** The last hold a player caused, for the test panel. No rule reads it. */
    public record LastHold(String target, String why, int ticks, long gameTime) {}

    /**
     * A punch on its way: noted before its damage, used when Epic Fight stuns the target for it a moment later.
     *
     * @param defends it answers a blow that he has stopped, and is no hit of the series
     * @param whip    the picture of its stun; null = the flinch
     */
    private record Punch(ServerPlayer player, LivingEntity target, int ticks, long gameTime, boolean defends,
                         @Nullable AnimationAccessor<WhipAnimation> whip) {}

    @Nullable
    private static Punch punch;

    /** Called once from the mod constructor, after {@code FightingStyleEffects}: the last hit of a series is decided there. */
    public static void init() {
        // -1 = after the listeners of normal priority, one of which takes the last hit's stun over.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(HoldStun::beforePunch, -1);
        EpicFightEventHooks.Animation.BEGIN.registerEvent(HoldStun::onClipBegins);
        NeoForge.EVENT_BUS.addListener(HoldStun::afterPlayerHurt);
        HeldStill.init();
        TestPanelSources.register(HoldStun::panelRows);
    }

    // =====================================================================
    // What begins a hold
    // =====================================================================

    /**
     * A plain block stopped this enemy's blow. Call it after the block, so that a mob with a reaction of its
     * own to a blocked blow (the Vex) keeps that one.
     */
    public static void afterBlock(ServerPlayer player, LivingEntity attacker) {
        rulesOf(attacker).acted(now(attacker));
        LivingEntityPatch<?> patch = holdable(attacker);
        if (patch != null ? !patch.isStunned() : HeldStill.fits(attacker) && !HeldStill.isHeld(attacker)) {
            hold(player, attacker, ticks(SorceryConfig.DIVERGENT.holdAfterBlockSeconds), "his blow was blocked");
        }
    }

    /**
     * A parry stopped this enemy's blow. He staggers for the parry's own time, and the answer prolongs it.
     * Somebody this rule does not hold, a player for example, staggers for that time and no longer.
     */
    public static void afterParry(ServerPlayer player, LivingEntity attacker, float seconds) {
        rulesOf(attacker).acted(now(attacker));
        if (HeldStill.fits(attacker)) {
            offHisFeet(player, attacker, seconds);
        } else if (holdable(attacker) == null) {
            Stuns.apply(attacker, seconds);
        } else {
            hold(player, attacker, Math.round(seconds * 20.0F), "his blow was parried");
        }
    }

    /** Somebody was run down, without a blow: for so long he can do nothing. In his turn he only gives way. */
    public static void offHisFeet(ServerPlayer player, LivingEntity enemy, float seconds) {
        int ticks = Math.round(seconds * 20.0F);
        if (HeldStill.fits(enemy)) {
            standsStill(enemy, rulesOf(enemy).byDefence(now(enemy), player.getUUID(), ticks, limits()));
        } else if (holdable(enemy) != null) {
            hold(player, enemy, ticks, "he was run down");
        }
    }

    /**
     * A blow with a stun of its own landed, and the attack goes on: the same special hits again, or another leap of
     * the Trickster's chase may follow. He is held until then, and a leap begun in that time prolongs it as any attack does.
     * The limit in a row still ends it. After the last blow call {@link #seriesOver} instead.
     * <p>
     * Call it before the blow's own stun ({@link Stuns}), which then lasts at least that long.
     */
    public static void goesOn(ServerPlayer player, LivingEntity target, float seconds) {
        if (holdable(target) == null && !HeldStill.fits(target)) {
            return;
        }
        int next = (int) Math.ceil(seconds * 20.0F) + AFTER_CONTACT_TICKS;
        int ticks = Math.min(next, ticks(SorceryConfig.DIVERGENT.holdLongestAttackSeconds));
        int granted = rulesOf(target).goesOn(now(target), player.getUUID(), ticks, limits());
        if (granted > 0) {
            standsStill(target, granted);
            remember(player, target, "more of the attack may follow", granted);
        }
    }

    /** As {@link #goesOn}, but the next blow is the second half of this one and comes by itself: nothing cuts the hold short before it. */
    public static void halfABlow(ServerPlayer player, LivingEntity target, float seconds) {
        if (holdable(target) != null || HeldStill.fits(target)) {
            int ticks = (int) Math.ceil(seconds * 20.0F) + AFTER_CONTACT_TICKS;
            int granted = rulesOf(target).halfABlow(now(target), player.getUUID(), ticks, limits());
            standsStill(target, granted);
            remember(player, target, "the other half of the blow follows", granted);
        }
    }

    /** Whoever has a flinch gets it with the blow; for everybody else this is the hold. */
    private static void standsStill(LivingEntity target, int ticks) {
        if (HeldStill.fits(target)) {
            HeldStill.hold(target, ticks);
        }
    }

    /** This enemy's blow went past a player who waited for it: he has had his chance, and what follows is counted anew. */
    public static void hisBlowMissed(LivingEntity attacker) {
        if (attacker.hasData(SorceryAttachments.HOLD_RULES)) {
            rulesOf(attacker).acted(now(attacker));
        }
    }

    private static void hold(ServerPlayer player, LivingEntity enemy, int ticks, String why) {
        int granted = rulesOf(enemy).byDefence(now(enemy), player.getUUID(), ticks, limits());
        if (granted > 0 && Stuns.apply(enemy, granted / 20.0F)) {
            remember(player, enemy, why, granted);
        }
    }

    /**
     * A punch is about to deal its damage. Epic Fight stuns for it by itself right after this. That stun gets
     * the length of the hold, see {@link #lengthOfPunch}; in the enemy's turn it is switched off, a stagger only in
     * the turn after the limit. The hit out of a sprint holds for a time of its own, a setting of its style
     * ({@code style.<name>.sprint.sprintStunSeconds}), a Punish and a Zone for theirs, and never whom Epic Fight protects from stuns.
     * Whoever Epic Fight does not animate is held right here for the same ticks ({@link HeldStill}).
     */
    private static void beforePunch(DealDamageEvent.Pre event) {
        punch = null;
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        LivingEntity target = event.getTarget();
        EpicFightDamageSource source = event.getDamageSource();
        FightingStyle style = FightingStyleEffects.fistStyleOf(event.getEntityPatch()).orElse(null);
        if (player == null || !MeleeHits.isBlowOf(source, player) || HitSplash.isStriking() || style == null) {
            return;
        }
        // Null for a hit without a clip.
        boolean outOfASprint = source.getAnimation() != null && source.getAnimation().get() instanceof SprintHit;
        boolean zone = source.getAnimation() != null && source.getAnimation().get() instanceof GuardZone;
        boolean punish = source.getAnimation() != null && source.getAnimation().get() instanceof GuardPunish;
        boolean ofAParry = punish && StyleDefense.isPunishingByItself(player);
        // Somebody without a flinch of Epic Fight's: held by the same rules, but here and now, because no stun asks for its length later.
        boolean still = HeldStill.fits(target);
        if (holdable(target) == null && !still) {
            // Epic Fight gives the stun of a hold to everybody. Whoever it protects from stuns keeps his feet in front of a run too.
            if (outOfASprint && !(target instanceof Player) && !Stuns.canBeStunned(target)) {
                source.setStunType(StunType.NONE);
            }
            return;
        }
        // The short flinch and the stagger. Whoever is thrown down lies longer than any pause.
        boolean flinch = source.getStunType() == StunType.HOLD || source.getStunType() == StunType.SHORT;
        boolean stagger = source.getStunType() == StunType.LONG;
        // A light blow, but never shorter than what holds him already. The one of a parry is what ends the long stagger of the parry.
        int ticks = ofAParry ? ticks(SorceryConfig.STYLE.punishParryStunSeconds)
            : punish ? Math.max(ticks(SorceryConfig.STYLE.punishFlinchSeconds), ticksLeft(target))
            : ticks(zone ? SorceryConfig.STYLE.zoneStunSeconds : outOfASprint ? SorceryConfig.STYLE.sprintOf(style).stun() : SorceryConfig.DIVERGENT.holdAfterHitSeconds);
        if (outOfASprint && ticks <= 0) {
            source.setStunType(StunType.NONE);
        }
        if (!flinch && !stagger || ticks <= 0) {
            return;
        }
        if (rulesOf(target).mayBeHeld(now(target))) {
            boolean inTheAir = source.getAnimation() != null && source.getAnimation().get() instanceof AirSlashAnimation;
            boolean defends = punish || SorceryDefense.isAnswer(source.getAnimation() == null ? null : source.getAnimation().registryName());
            int wanted = ticks + (inTheAir ? LANDING_TICKS : 0);
            if (still) {
                int granted = defends ? rulesOf(target).byDefence(now(target), player.getUUID(), wanted, limits())
                    : rulesOf(target).contact(now(target), player.getUUID(), wanted, limits());
                // What the rules give from now on, also when it is shorter than before: the Punish of a parry ends the parry's long hold.
                HeldStill.letGo(target);
                HeldStill.hold(target, granted);
                remember(player, target, "a punch landed", granted);
                // Held before the damage: neither the game's knockback nor the push Epic Fight gives with every flinch carries him off.
                source.setStunType(StunType.NONE);
            } else {
                punch = new Punch(player, target, wanted, now(target), defends, flinch ? SorceryStyleHits.whipOf(source.getAnimation()).orElse(null) : null);
            }
        } else if (flinch || mustGetHisTurn(target)) {
            source.setStunType(StunType.NONE);
        }
    }

    /** Asked by {@link Stuns} before {@link #lengthOfPunch}: which way this punch takes his body with it; null = he only flinches. */
    @Nullable
    static AnimationAccessor<WhipAnimation> whipOfPunch(LivingEntity target) {
        return punch != null && punch.target() == target && punch.gameTime() == now(target) ? punch.whip() : null;
    }

    /**
     * Asked by {@link Stuns} when Epic Fight begins a stun nobody gave a length: how many ticks, 0 for "not ours".
     *
     * @param shortest the ticks this stun takes at least
     */
    static int lengthOfPunch(LivingEntity target, int shortest) {
        Punch noted = punch;
        punch = null;
        if (noted == null || noted.target() != target || noted.gameTime() != now(target)) {
            return 0;
        }
        int ticks = Math.max(shortest, noted.ticks());
        int granted = noted.defends() ? rulesOf(target).byDefence(noted.gameTime(), noted.player().getUUID(), ticks, limits())
            : rulesOf(target).contact(noted.gameTime(), noted.player().getUUID(), ticks, limits());
        remember(noted.player(), target, "a punch landed", granted);
        return granted;
    }

    // =====================================================================
    // What prolongs it
    // =====================================================================

    /**
     * A player begins an attack: whoever he holds stays held until it lands. A broken attack changes nothing more. Whom his defence
     * holds stays so only for the next hit of the series and for a counter: from every other attack he gets free in the wind-up.
     */
    private static void onClipBegins(AnimationBeginEvent event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch)
                || !(event.getAnimation().get() instanceof AttackAnimation clip)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        int longest = ticks(SorceryConfig.DIVERGENT.holdLongestAttackSeconds);
        if (longest <= 0 || !SorceryPlayers.isSorcerer(player)) {
            return;
        }
        int needed = Math.min(longest, ticksToContact(patch, clip) + AFTER_CONTACT_TICKS);
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        double reach = clip instanceof SpecialAnimation special ? Math.max(REACH, special.blocksOfItsRun(patch)) : REACH;
        for (LivingEntity enemy : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach),
                other -> other != player && other.isAlive() && other.hasData(SorceryAttachments.HOLD_RULES))) {
            if (enemy.position().subtract(player.position()).dot(ahead) <= 0.0 || holdable(enemy) == null && !HeldStill.isHeld(enemy)) {
                continue;
            }
            if (rulesOf(enemy).isByDefence() && !(clip instanceof ComboAttackAnimation)) {
                continue;
            }
            int granted = clip instanceof SpecialAnimation
                ? rulesOf(enemy).prolongBySpecial(now(enemy), player.getUUID(), needed, limits())
                : rulesOf(enemy).prolong(now(enemy), player.getUUID(), needed, limits());
            if (granted > 0 && HeldStill.isHeld(enemy)) {
                HeldStill.hold(enemy, granted);
                remember(player, enemy, "until the attack lands", granted);
            } else if (granted > 0 && Stuns.prolong(enemy, granted / 20.0F)) {
                remember(player, enemy, "until the attack lands", granted);
            }
        }
    }

    /**
     * Ticks from the first moment of an attack until its first hit window closes, read from the clip: the
     * blend into it, then the clip, at the speed Epic Fight plays both ({@code StaticAnimation.setLinkAnimation}).
     * A clip whose phases have settings of their own runs at another speed in each: its own clock is asked.
     */
    public static int ticksToContact(LivingEntityPatch<?> patch, AttackAnimation clip) {
        if (clip instanceof PhasedClip phased) {
            float shorter = clip instanceof SpecialAnimation special && patch instanceof ServerPlayerPatch player
                ? SpecialMoves.shorterWindUp(player, special) : 0.0F;
            return (int) Math.ceil((phased.clock(patch).secondsUntil(clip.phases[0].contact) - shorter) * 20.0F - 0.001F);
        }
        float speed = clip.getPlaySpeed(patch, clip);
        PlaybackSpeedModifier modifier = clip.getProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER).orElse(null);
        if (modifier != null) {
            speed = modifier.modify(clip, patch, speed, 0.0F, speed);
        }
        float seconds = clip.getTransitionTime() + clip.phases[0].contact;
        return (int) Math.ceil(seconds * 20.0F / Math.max(0.1F, Math.abs(speed)));
    }

    // =====================================================================
    // What ends it for a while: his turn
    // =====================================================================

    /**
     * The last hit of a series landed and is about to stun. It holds no shorter than the punches before it, because
     * the player has the same pause after it. Returns for how many seconds at least, 0 in the enemy's turn.
     */
    public static float beforeLastHit(ServerPlayer player, LivingEntity target) {
        int ticks = ticks(SorceryConfig.DIVERGENT.holdAfterHitSeconds);
        return holdable(target) == null && !HeldStill.fits(target) ? 0.0F
            : rulesOf(target).contact(now(target), player.getUUID(), ticks, limits()) / 20.0F;
    }

    /** That stun was given. After it comes the target's turn, unless the player ends the series with a special first. */
    public static void afterLastHit(ServerPlayer player, LivingEntity target) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        if ((patch != null || HeldStill.fits(target)) && target.isAlive() && !(target instanceof Player)) {
            rulesOf(target).lastHit(now(target), player.getUUID(), stunLeft(target), limits());
        }
    }

    /** Whatever he was held for before no longer counts: a blow has landed after which the limit and his turn begin from the start. */
    public static void countsAnew(LivingEntity target) {
        if (target.hasData(SorceryAttachments.HOLD_RULES)) {
            rulesOf(target).acted(now(target));
        }
    }

    /**
     * The last blow of a special landed, which ends a series as well. When the stun or the
     * fall it brought is over, the target gets his turn. Call it after that stun was given.
     */
    public static void seriesOver(LivingEntity target) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        // He was held for a blow that has come. What the last blow's own stun gave him stays, and no more.
        int stunned = Stuns.stillSinceThisTick(target);
        HeldStill.letGo(target);
        HeldStill.hold(target, stunned);
        if ((patch != null || target.hasData(SorceryAttachments.HOLD_RULES)) && target.isAlive() && !(target instanceof Player)) {
            rulesOf(target).seriesOver(now(target), stunLeft(target), limits());
        }
    }

    /**
     * A heavy blow has landed, and he flies only when its impact is over. Whoever has a picture for it waits in that; everybody
     * else stands still. Call it after {@link #seriesOver}.
     */
    public static void waitsForTheThrow(LivingEntity target, float seconds) {
        standsStill(target, (int) Math.ceil(seconds * 20.0F));
    }

    /**
     * Something throws him over whom Epic Fight does not animate: he stands still for as long as everybody else lies.
     *
     * @return false for everybody who can fall
     */
    static boolean standsStillInPlaceOfAFall(LivingEntity target) {
        if (!HeldStill.fits(target)) {
            return false;
        }
        if (mayBeThrown(target)) {
            int ticks = Stuns.ticksOfAFall();
            HeldStill.hold(target, ticks);
            thrown(target, ticks);
        }
        return true;
    }

    /** The blow he was held for has missed, or whoever held him was stopped: in so many seconds he can act again. Mobs only. */
    public static void letGo(LivingEntity target, float seconds) {
        int ticks = Math.round(seconds * 20.0F);
        if (target.hasData(SorceryAttachments.HOLD_RULES) && rulesOf(target).ticksLeft(now(target)) > ticks) {
            rulesOf(target).letGo(now(target), ticks, limits());
            // In place of the long clip he hangs in.
            Stuns.apply(target, seconds);
            if (HeldStill.isHeld(target)) {
                HeldStill.letGo(target);
                HeldStill.hold(target, ticks);
            }
        }
    }

    /** This player has broken his attack off by himself: whoever was held until it lands can act in so many seconds, and then it is his turn. */
    public static void attackBrokenOff(ServerPlayer player, float seconds) {
        for (LivingEntity enemy : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH),
                other -> other != player && other.isAlive() && other.hasData(SorceryAttachments.HOLD_RULES))) {
            if (rulesOf(enemy).isHeldForAnAttackOf(player.getUUID(), now(enemy))) {
                letGo(enemy, seconds);
            }
        }
    }

    /** Told by {@link Stuns}: somebody is thrown on his back and gets up in so many ticks. */
    static void thrown(LivingEntity target, int ticks) {
        if (!(target instanceof Player)) {
            rulesOf(target).thrown(now(target), ticks);
        }
    }

    /**
     * He bends over a blow that was to throw him, and is not thrown after all. What follows gives him a stun of its own, and he may be thrown again.
     * Only for somebody this blow has thrown: whoever lay already keeps what the throw before gave him.
     */
    public static void throwTakenBack(LivingEntity target) {
        if (!(target instanceof Player) && Stuns.isKnockedDown(target)) {
            rulesOf(target).throwTakenBack(now(target), limits());
        }
    }

    /** False for a mob that has only just got up from a throw: a second one in a row may only make him stagger. */
    public static boolean mayBeThrown(LivingEntity target) {
        return !target.hasData(SorceryAttachments.HOLD_RULES) || rulesOf(target).mayBeThrown(now(target), limits());
    }

    /** Ticks the stun or the fall he is in still lasts, 0 when he is in none. For whoever has no flinch: ticks he still stands still. */
    public static int stunLeft(LivingEntity target) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        if (patch == null) {
            return HeldStill.ticksLeft(target);
        }
        boolean stunned = patch != null && patch.getHitAnimation(StunType.SHORT) != null
            && (patch.isStunned() || Stuns.isKnockedDown(target));
        return stunned ? ticksOfClip(patch) : 0;
    }

    /** Ticks until the clip a mob plays is over, the blend into it included. */
    private static int ticksOfClip(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getServerAnimator().animationPlayer;
        WhipAnimation whip = WhipAnimation.playedBy(patch);
        if (whip != null) {
            return (int) Math.ceil(whip.secondsLeft(patch, playing) * 20.0F);
        }
        return (int) Math.ceil((secondsOfClip(playing) + HeavyImpact.stillAdds(playing, patch.getOriginal())) * 20.0F);
    }

    /** Both sides: seconds until the clip somebody plays is over, the blend into it included. */
    public static float secondsOfClip(AnimationPlayer playing) {
        DynamicAnimation clip = playing.getAnimation().get();
        float seconds = clip.getTotalTime() - playing.getElapsedTime();
        if (clip.isLinkAnimation()) {
            seconds += playing.getRealAnimation().get().getTotalTime();
        }
        return seconds;
    }

    /** Asked by {@link Stuns}: ticks a mob is still held. The second impact of a punch lands in the middle of an answer. */
    static int ticksLeft(LivingEntity target) {
        return target.hasData(SorceryAttachments.HOLD_RULES) ? rulesOf(target).ticksLeft(now(target)) : 0;
    }

    /** Asked by {@link Stuns} before every stun of the mod: how long it may be, see {@link HoldRules#mostTicks}. */
    static int mostTicks(LivingEntity target) {
        return target.hasData(SorceryAttachments.HOLD_RULES) ? rulesOf(target).mostTicks(now(target), limits()) : Integer.MAX_VALUE;
    }

    /**
     * True while an enemy who was held up to the limit has his turn: no stun of the mod reaches him, except that he
     * can still be thrown down. A blow keeps its damage and its push.
     */
    public static boolean mustGetHisTurn(LivingEntity target) {
        return mostTicks(target) <= 0;
    }

    /** Told by {@link Stuns} about every stun that is not one of this class's own. */
    static void stunnedByOther(LivingEntity target, int ticks) {
        if (target.hasData(SorceryAttachments.HOLD_RULES)) {
            rulesOf(target).stunnedByOther(now(target), ticks, limits());
        }
    }

    /** A blow of this enemy got through: he has acted. */
    private static void afterPlayerHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer && event.getSource().getDirectEntity() instanceof LivingEntity attacker
                && attacker.hasData(SorceryAttachments.HOLD_RULES)) {
            rulesOf(attacker).acted(now(attacker));
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    /**
     * Epic Fight's object of an enemy who can be held now, or null: for a player, for a mob without a flinch
     * (golem, ravager, wither, dragon), for one who is immune to stuns or has a shield against them, and
     * for one who lies on the floor, whom a flinch would put on his feet.
     */
    @Nullable
    private static LivingEntityPatch<?> holdable(LivingEntity enemy) {
        return enemy instanceof Player || !enemy.isAlive() || !Stuns.canBeStunned(enemy) || Stuns.isKnockedDown(enemy)
            ? null : EpicFightCapabilities.getEntityPatch(enemy, LivingEntityPatch.class);
    }

    /** Would a stun of the mod hold this one now? Not a golem or a boss, nobody who lies on the floor, and nobody whose turn it is. */
    public static boolean canBeHeld(LivingEntity enemy) {
        return (holdable(enemy) != null || HeldStill.fits(enemy)) && !mustGetHisTurn(enemy);
    }

    private static HoldRules rulesOf(LivingEntity enemy) {
        return enemy.getData(SorceryAttachments.HOLD_RULES);
    }

    private static HoldRules.Limits limits() {
        return new HoldRules.Limits(ticks(SorceryConfig.DIVERGENT.holdMostInARowSeconds), ticks(SorceryConfig.DIVERGENT.holdTurnSeconds));
    }

    private static long now(LivingEntity enemy) {
        return enemy.level().getGameTime();
    }

    private static int ticks(ModConfigSpec.DoubleValue seconds) {
        return (int) Math.round(seconds.get() * 20.0);
    }

    private static void remember(ServerPlayer player, LivingEntity enemy, String why, int ticks) {
        player.setData(SorceryAttachments.LAST_HOLD,
            Optional.of(new LastHold(enemy.getName().getString(), why, ticks, now(enemy))));
    }

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        if (!SorceryPlayers.isSorcerer(player)) {
            return;
        }
        String last = player.getData(SorceryAttachments.LAST_HOLD).map(hold -> String.format(Locale.ROOT, "%s, %.2f s: %s, %.1f s ago",
            hold.target(), hold.ticks() / 20.0F, hold.why(), Math.max(0L, player.level().getGameTime() - hold.gameTime()) / 20.0F))
            .orElse("none yet");
        panel.section("Hold").row("Last enemy held", last)
            .row("Hold values", String.format(Locale.ROOT, "block %.2f s, punch %.2f s, most in a row %.1f s, his turn %.1f s",
                SorceryConfig.DIVERGENT.holdAfterBlockSeconds.get(), SorceryConfig.DIVERGENT.holdAfterHitSeconds.get(),
                SorceryConfig.DIVERGENT.holdMostInARowSeconds.get(), SorceryConfig.DIVERGENT.holdTurnSeconds.get()));
    }
}
