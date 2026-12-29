package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.combat.fist.RunAim;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.flash.FirstFlash;
import com.sorcery.epicfightsorcery.combat.flash.FlashForesight;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.flash.FlashImpact;
import com.sorcery.epicfightsorcery.combat.flash.FlashLandedPayload;
import com.sorcery.epicfightsorcery.combat.flash.FlashModel;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.FlashStep;
import com.sorcery.epicfightsorcery.combat.flash.FlashStrike;
import com.sorcery.epicfightsorcery.combat.flash.StrikeTuning;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlow;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlowRules;
import com.sorcery.epicfightsorcery.combat.rules.Pushes;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.ComboAttackEvent;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Black Flash in the game. While his gauge is full and locked, the next blow of a delivering move ({@link FlashMove}) that has its energy
 * ({@link Strengthened#hasEnergyForABlackFlash}, which also names those that need none; it takes nothing from the Focus) and takes health is one ({@link FlashStep} says when the very first one comes, which asks no gauge), and only the first enemy that blow meets gets it. What it does is decided by {@link FlashStrike}; in the order in which it is seen:
 * <ol>
 *   <li>{@link #lands}: the gauge is spent, the energy goes in with the fist, the rests of his dash and his specials are over, the Zone
 *       is on its way ({@link Zone}), and the
 *       picture of the two stands. It is the impact of a blow with weight ({@link HeavyImpact}), longer and for every delivering move: the
 *       clips of both wait. In that time nothing hurts him ({@link Protection}) and nothing hurts the enemy ({@link #nothingReachesHim}).</li>
 *   <li>{@link #goesOn}: the picture moves again, and the enemy flies, slides a short way or stays over the broken ground, by the type of
 *       the move. The mark begins.</li>
 *   <li>What follows: after a starter the next blow comes by itself ({@link #tick}; after the dropkick it is {@link RunsAfter}), after an
 *       extender the attack key takes him to the enemy ({@link #beforePunch}), after an ender nothing.</li>
 * </ol>
 * Everything about one of them is kept in the {@link SpecialCast} that delivered it, so the next special forgets it.
 */
public final class BlackFlash {
    private BlackFlash() {}

    /** One that has landed. */
    static final class Landed {
        private static final long STILL_STANDS = Long.MAX_VALUE;

        final FlashMove move;
        final LivingEntity target;
        /** The game time at which the picture moved again. */
        private long goesOnAt = STILL_STANDS;
        private int freeTicks;
        /** What follows it has begun, or will not come any more. */
        private boolean isOver;

        private Landed(FlashMove move, LivingEntity target) {
            this.move = move;
            this.target = target;
        }
    }

    /** However late in its clip a blow lands, the clip waits at least so long. */
    private static final float LEAST_IMPACT = 0.1F;
    /** As good as none, and still more than 0 when it is sent in milliseconds. */
    private static final float NO_IMPACT = 0.001F;
    /** From this share of resistance on a body does not fly: a ravager, a golem, a warden. */
    private static final double DOES_NOT_FLY = 0.7;
    /** Free again, he may still do something else for so many ticks before the next blow comes by itself. */
    private static final int CHOOSES = 3;
    /** The blend into the next blow and a tick for the message, in seconds. */
    private static final float BLENDS = 0.2F;
    /** So far his ordinary hit reaches; nearer than this the attack key needs no help after an extender. */
    private static final double ARM = 2.2;
    /** How clearly he looks at the enemy: 1 = straight at him. */
    private static final double LOOKS_AT_HIM = 0.7;

    /** Testers whose answer to a shot is never one. */
    private static final Testers SHOT_OFF_FOR_TEST = new Testers();
    /** Testers whose second Liver Blow is none when Focus was pressed only after the first. */
    private static final Testers SECOND_HOOK_OFF_FOR_TEST = new Testers();
    /** Testers whose specials are one without Focus too. */
    private static final Testers WITHOUT_FOCUS_FOR_TEST = new Testers();

    /** Called by {@link SpecialMoves#init}. */
    static void init() {
        EpicFightEventHooks.Player.COMBO_ATTACK.registerEvent(BlackFlash::beforePunch);
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(BlackFlash::nothingBeginsInThePicture);
        NeoForge.EVENT_BUS.addListener(BlackFlash::nothingReachesHim);
        NeoForge.EVENT_BUS.addListener(BlackFlash::theDeadStayInThePicture);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(FlashLandedPayload.TYPE, FlashLandedPayload.STREAM_CODEC, BlackFlash::onLanded);
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onLanded(FlashLandedPayload payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.targetId()) instanceof LivingEntity target) {
            target.setData(SorceryAttachments.FLASH_HOLD, FlashHold.begins(target, payload.seconds()));
        }
        if (payload.move().isEmpty() && context.player().level().getEntity(payload.attackerId()) instanceof LivingEntity attacker) {
            attacker.setData(SorceryAttachments.FLASH_HOLD, FlashHold.begins(attacker, payload.seconds(), payload.inABlow(), payload.standsAt() / 1000.0F));
        }
        if (context.player().getId() == payload.attackerId()) {
            // The rests of his dash and dodges are counted on his own computer too. Those of the specials come with a message of their own.
            StyleDefense.restsAreOver(context.player());
        }
    }

    // =====================================================================
    // It lands
    // =====================================================================

    /**
     * Server. He is about to vanish from a shot: will the blow at whoever shot be one? Asked before he comes out, because he then stands elsewhere and
     * strikes another blow. The lock has to last until then: a hook that is none would have cost nothing.
     */
    static boolean comesFromBehind(ServerPlayer player, SpecialCast cast) {
        Lengths hook = SorceryConfig.SPECIAL.lengths(SpecialPhases.COUNTER_BEHIND_HOOK);
        return !SHOT_OFF_FOR_TEST.has(player) && Strengthened.leavesItToTheBlackFlash(player, cast)
            && staysReadyFor(player, FlashForesight.ticks(Vanishing.IS_GONE_FOR + hook.windUp() + hook.attack()));
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isSecondHookOffForTest(ServerPlayer player) {
        return SECOND_HOOK_OFF_FOR_TEST.has(player);
    }

    public static void toggleSecondHookForTest(ServerPlayer player) {
        SECOND_HOOK_OFF_FOR_TEST.toggle(player);
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isShotOffForTest(ServerPlayer player) {
        return SHOT_OFF_FOR_TEST.has(player);
    }

    public static void toggleShotForTest(ServerPlayer player) {
        SHOT_OFF_FOR_TEST.toggle(player);
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean comesWithoutFocusForTest(ServerPlayer player) {
        return WITHOUT_FOCUS_FOR_TEST.has(player);
    }

    public static void toggleFocusForTest(ServerPlayer player) {
        WITHOUT_FOCUS_FOR_TEST.toggle(player);
    }

    /** Would this blow of his be one, if it takes health from him now? */
    private static boolean isReadyFor(ServerPlayer player, SpecialCast cast, LivingEntity target, SpecialHit hit) {
        if (hit == SpecialHit.COUNTER_SHOT && !cast.hooksTheShooter) {
            // The long lunge is the ordinary blow, whatever his gauge has done since.
            return false;
        }
        Optional<FightingStyle> style = Optional.ofNullable(EpicFightCapabilities.getServerPlayerPatch(player)).flatMap(SpecialPress::styleInHand);
        if (style.isEmpty() || HitSplash.isStriking() || SpecialForms.isOff(player, cast.move, SpecialCard.Form.BLACK_FLASH) || !Strengthened.hasEnergyForABlackFlash(player, cast)) {
            return false;
        }
        // The step from which it works is a part of the first question.
        if (FlashStrike.delivers(FlashGauge.isLockedBeforeThisBlow(player), true, style.get(), hit, !Zone.isFull(player))) {
            return true;
        }
        if (cast.firstFlash == null && FirstFlash.isDelivering(style.get(), hit)) {
            cast.firstFlash = FlashStep.comesWith(player, target, FlashMove.of(hit).orElseThrow());
        }
        return Boolean.TRUE.equals(cast.firstFlash);
    }

    /** The blow of this clip that can be one in his style; empty for a clip that has none. */
    static Optional<Phase> blowThatDelivers(ServerPlayer player, SpecialAnimation clip) {
        Optional<FightingStyle> style = Optional.ofNullable(EpicFightCapabilities.getServerPlayerPatch(player)).flatMap(SpecialPress::styleInHand);
        return style.flatMap(his -> Arrays.stream(clip.phases)
            .filter(phase -> FlashMove.of(clip.hitOf(phase)).filter(move -> move.style() == his).isPresent()).findFirst());
    }

    /** Would such a blow of his be one now, and still so many ticks from now? The very first one is not known before it lands. */
    static boolean staysReadyFor(ServerPlayer player, int ticks) {
        return !Zone.isFull(player) && FlashGauge.staysLockedFor(player, ticks);
    }

    /** Too heavy for a fist: a boss, a ravager, a golem. Both sides know it, so {@code client/fx/StyleHits} asks here too. */
    public static boolean isTooHeavy(LivingEntity target) {
        return target.getType().is(Tags.EntityTypes.BOSSES) || target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= DOES_NOT_FLY;
    }

    /**
     * Is the blow that is landing on this one a Black Flash? {@code HitStop} asks, which hears of the hit before or after {@link #lands}.
     */
    public static boolean isLandingOn(ServerPlayer player, LivingEntity target) {
        SpecialHit hit = SpecialBlows.isStriking(player) ? SpecialBlows.hitOfBlow().orElse(null) : null;
        if (hit == null) {
            return false;
        }
        SpecialCast cast = SpecialMoves.castOf(player);
        return cast.flash == null ? cast.move != null && isReadyFor(player, cast, target, hit) : cast.flash.target == target && cast.flash.move.blow() == hit;
    }

    /**
     * How long the picture of the two stands, at the first one and at every further one in the Zone. 0 with the hit-stop off.
     */
    public static float freezeSeconds() {
        return SorceryConfig.HIT_STOP.impactSeconds(HitKind.BLACK_FLASH);
    }

    /**
     * Server. A blow of a special has taken health. When it is a Black Flash, all that the blow does to the enemy otherwise is replaced.
     *
     * @param blockBroken it went through his guard
     * @return false when it is an ordinary blow
     */
    static boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
        ServerPlayer player = patch.getOriginal();
        if (cast.move == null || cast.flash != null || !isReadyFor(player, cast, target, hit)) {
            return false;
        }
        FlashMove move = FlashMove.of(hit).orElseThrow();
        float seconds = freezeSeconds();
        cast.flash = new Landed(move, target);
        // Whoever dies of a Black Flash stays in its picture, a tiny mob too.
        cast.torn.remove(target);
        FlashGauge.spent(player, cast.move);
        if (Boolean.TRUE.equals(cast.firstFlash)) {
            FlashStep.opens(player, Optional.of(move), seconds);
        } else {
            Zone.flashLanded(player, Optional.of(move), seconds);
        }
        if (blockBroken && target.isAlive()) {
            SpecialEffects.staysOnTheSpot(target, hit);
        }
        float energy = FlashStrike.extraDamage(SorceryConfig.BALANCE.plainPunch(move.style()), move.type(), SorceryConfig.FLASH.strikeTuning());
        if (target.isAlive()) {
            DivergentFist.energyLands(player, target, energy);
        }
        // That was his energy: a second impact of the same blow would be a third one.
        DivergentFist.noImpactFollows(player, target);
        SpecialCooldowns.clear(player);
        StyleDefense.restsAreOver(player);

        // With no picture that stands his clip does not wait, but it still has to know: his way forward ends here.
        cast.flashImpact = new FlashImpact(NO_IMPACT, 0.0F);
        if (seconds > 0.0F && SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip) {
            // The picture stands from the touch on, and his clip waits from the end of the attack on: both are over together.
            float time = Math.max(0.0F, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)));
            cast.flashImpact = new FlashImpact(Math.max(LEAST_IMPACT, seconds - clip.clock(patch).secondsBetween(time, clip.attackIsOverAt())), time);
        }
        // At once, because his own clip is asked below how long it takes.
        SpecialMoves.tellOutcome(player, BlowOutcome.HIT);
        // Before the enemy's clip begins, which asks how long it has to wait.
        target.setData(SorceryAttachments.FLASH_HOLD, FlashHold.begins(target, seconds));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new FlashLandedPayload(player.getId(), target.getId(), Optional.of(move), Math.round(seconds * 1000.0F), false, 0));
        isHeard(player, target);

        cast.struck.add(new HeavyImpact.Struck(target, hit, HeavyImpact.wayOf(patch, cast, target, hit), move, player.level().getGameTime()));
        if (target.isAlive()) {
            if (FlashStrike.fells(move.type())) {
                Stuns.knockDown(target, SorcerySpecials.THROWN_AFTER);
                HeavyImpact.turnsTo(target, player.position());
                HoldStun.seriesOver(target);
                HoldStun.waitsForTheThrow(target, seconds);
            } else {
                staysOnHisFeet(patch, cast, target, move, seconds);
            }
        }
        FightLog.add(player, "Black Flash: " + cast.move.words(),
            "The energy adds " + Math.round(energy * 10.0F) / 10.0F + " before armor. " + switch (move.type()) {
                case STARTER -> "The ground breaks, and the next blow comes by itself.";
                case EXTENDER -> "He stays near: the attack key goes after him.";
                case ENDER -> "He flies far, and nothing follows.";
            });
        return true;
    }

    /**
     * Server. Asked when an ordinary attack touches: is it the last hit of his series, and was his gauge full before it? Then it is a Black Flash
     * if he times its energy ({@code combat/divergent/TimedHit}). Without the timing it is none, or clicking through a series would be the easiest
     * way to one.
     */
    public static boolean mayEndTheSeries(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return patch != null && patch.isEpicFightMode() && !isSeriesEndOffForTest(player) && FlashGauge.isLockedBeforeThisBlow(player)
            && FightingStyleEffects.isInTheLastHit(patch);
    }

    /** Server. Is the end of the series never a Black Flash for this player, to test? */
    public static boolean isSeriesEndOffForTest(ServerPlayer player) {
        return player.hasData(SorceryAttachments.NO_SERIES_FLASH_FOR_TEST) && player.getData(SorceryAttachments.NO_SERIES_FLASH_FOR_TEST);
    }

    /** {@code /sorcery test seriesflash}. */
    public static void toggleSeriesEndForTest(ServerPlayer player) {
        boolean off = !isSeriesEndOffForTest(player);
        player.setData(SorceryAttachments.NO_SERIES_FLASH_FOR_TEST, off);
        FightLog.add(player, off ? "Black Flash at the end of a series: off" : "Black Flash at the end of a series: on", "");
    }

    /**
     * Everybody near hears the Black Flash of a special where it lands, over the blow's own sound: thunder that breaks apart. Most of it is over in half
     * a second, and what is left of it lies quietly in the time the picture stands.
     */
    private static void isHeard(ServerPlayer player, LivingEntity target) {
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SorcerySounds.FLASH_HIT.get(), player.getSoundSource(), 1.0F, 1.0F);
    }

    /**
     * Server. A Black Flash that comes with an ordinary attack whose energy was timed ({@code combat/divergent/TimedHit}): the very first one, with any of
     * them, and later ones with the last hit of a series ({@link #mayEndTheSeries}). Its damage has landed with that energy
     * ({@link #energyWithTheFist}). The enemy stays where he stands, as after a special out of the middle of a series, and the next
     * series can begin. The picture of the two begins when his arm is there and not at the touch, which
     * is up to a tenth of a second earlier ({@code combat/fist/StruckPicture}). As long as it stands the clip of his attack stands too
     * ({@code combat/fist/BlowPause}) and goes on from the same pose. Neither of them can be
     * hurt meanwhile, and he begins no new attack ({@link #beforePunch}), no special ({@link SpecialPress#moveNow}) and no other skill
     * ({@link #nothingBeginsInThePicture}).
     *
     * @param stillInTheBlow he is still in the clip of that attack. With lag he can be in his next one: that one goes on, only the enemy's
     *                       picture stands, and he can begin nothing and go nowhere all the same
     * @param first          it opens the step
     */
    public static void landsWithTheFist(ServerPlayer player, LivingEntity target, boolean stillInTheBlow, boolean first) {
        StrikeTuning tuning = SorceryConfig.FLASH.strikeTuning();
        HitStopPayload.From arrives = stillInTheBlow ? HitStop.arrives(player) : HitStopPayload.From.AT_ONCE;
        // The two are held from the touch on, and the picture is seen for its whole time after the arm is there.
        float seconds = freezeSeconds() > 0.0F ? freezeSeconds() + secondsUntil(player, arrives) : 0.0F;
        if (first) {
            FlashStep.opens(player, Optional.empty(), seconds);
        } else {
            FlashGauge.spent(player, null);
            Zone.flashLanded(player, Optional.empty(), seconds);
        }
        SpecialCooldowns.clear(player);
        StyleDefense.restsAreOver(player);
        player.setData(SorceryAttachments.FLASH_HOLD, FlashHold.begins(player, seconds, stillInTheBlow, arrives.seconds()));
        target.setData(SorceryAttachments.FLASH_HOLD, FlashHold.begins(target, seconds));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new FlashLandedPayload(player.getId(), target.getId(), Optional.empty(), Math.round(seconds * 1000.0F), stillInTheBlow, arrives.milliseconds()));
        // It is heard together with the picture ({@code client/hitstop/HitStopClient}).
        HitStop.flashLandedWithTheFist(player, target, stillInTheBlow, arrives);
        if (target.isAlive()) {
            int ticks = FlashStrike.recoveryTicks(false, false, tuning) + Math.round(seconds * FlashModel.TICKS);
            // The last hit of a series has pushed him already, and under the picture that stands he would slide away.
            target.setDeltaMovement(target.getDeltaMovement().multiply(0.0, 1.0, 0.0));
            target.hurtMarked = true;
            HoldStun.countsAnew(target);
            HoldStun.halfABlow(player, target, ticks / (float) FlashModel.TICKS);
            Stuns.staggerNear(target, ticks / (float) FlashModel.TICKS);
            int marked = FlashStrike.markTicks(target.getType().is(Tags.EntityTypes.BOSSES), tuning);
            marked = marked > 0 ? marked + ticks : 0;
            SpecialFx.flashMarks(player, target, marked);
            if (marked > 0) {
                target.addEffect(new MobEffectInstance(SorceryEffects.BLACK_FLASH_MARK, marked, 0, false, false, true), player);
            }
        }
        FightLog.add(player, "Black Flash: a timed hit", "The energy adds " + Math.round(energyWithTheFist(player) * 10.0F) / 10.0F + " before armor. He staggers where he stands.");
    }

    /** What the energy of a timed hit is worth more when it is a Black Flash. The two land as one: he sees the fist and one strong blow after it. */
    public static float energyWithTheFist(ServerPlayer player) {
        return FlashStrike.extraDamage(SorceryConfig.BALANCE.plainPunch(SorceryPlayers.get(player).getFightingStyle()), FlashMove.Type.EXTENDER,
            SorceryConfig.FLASH.strikeTuning());
    }

    /** Real seconds until his clip shows this picture; 0 when it is past it. */
    private static float secondsUntil(ServerPlayer player, HitStopPayload.From picture) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (picture.isAtOnce() || patch == null) {
            return 0.0F;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        float speed = Math.max(0.5F, playing.getAnimation().get().getPlaySpeed(patch, playing.getAnimation().get()));
        // The touch is in the hit window, and from its opening it is never longer than that.
        return Math.clamp(picture.seconds() - playing.getElapsedTime(), 0.0F, StruckPicture.LATEST) / speed;
    }

    /** After a starter and an extender the fight goes on with him, so he does not fall: nobody can hit whoever lies. */
    private static void staysOnHisFeet(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, FlashMove move, float freeze) {
        ServerPlayer player = patch.getOriginal();
        StrikeTuning tuning = SorceryConfig.FLASH.strikeTuning();
        int ticks = FlashStrike.recoveryTicks(false, false, tuning) + Math.round(freeze * FlashModel.TICKS);
        if (move == FlashMove.DROPKICK) {
            cast.runsAfter = target;
            ticks = Math.max(ticks, FlashStrike.staggerTicks(Math.round(RunsAfter.untilTheBlow(patch) * FlashModel.TICKS), 0, tuning));
        } else if (move.type() == FlashMove.Type.STARTER) {
            ticks = Math.max(ticks, FlashStrike.staggerTicks(ticksUntilHeIsFree(patch, cast) + CHOOSES, ticksOfTheNextBlow(patch), tuning));
        } else if (cast.extendsTheSeries) {
            Chasing.seriesGoesOn(patch, cast.nextOfTheSeries);
        }
        // However long he was held before: this blow begins a fight anew, and it always stuns.
        HoldStun.countsAnew(target);
        HoldStun.halfABlow(player, target, ticks / (float) FlashModel.TICKS);
        Stuns.staggerNear(target, ticks / (float) FlashModel.TICKS);
        if (!(target instanceof Player)) {
            // The stagger is drawn backwards, and what comes next is to meet his front.
            target.lookAt(EntityAnchorArgument.Anchor.FEET, player.position());
        }
    }

    /** At most: until the clip is over. */
    private static int ticksUntilHeIsFree(ServerPlayerPatch patch, SpecialCast cast) {
        return SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip ? (int) Math.ceil(FlashModel.TICKS * clip.clock(patch).after(BlowOutcome.HIT)
            .secondsBetween(Math.max(0.0F, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast))), clip.getTotalTime())) : 0;
    }

    private static int ticksOfTheNextBlow(ServerPlayerPatch patch) {
        return SpecialPress.styleInHand(patch).map(style -> (int) Math.ceil(FlashModel.TICKS
            * (SorceryStyleHits.of(style).combo().getFirst().get().phases[0].contact + BLENDS))).orElse(0);
    }

    /**
     * While the picture stands the enemy belongs to this one blow: whatever else would hurt him comes to nothing. The second impact of a blow
     * from before waits ({@code combat/divergent/DivergentFist}). The energy of this blow lands, and so does what nobody is safe from. A fist that stands in the air
     * hurts nobody who walks into it.
     */
    private static void nothingReachesHim(LivingIncomingDamageEvent event) {
        boolean byAFistThatStands = event.getSource().getDirectEntity() instanceof LivingEntity fighter && FlashHold.standsInABlow(fighter);
        if ((byAFistThatStands || FlashHold.isHeld(event.getEntity())) && !DivergentFist.isStriking() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !event.getEntity().level().isClientSide()) {
            event.setCanceled(true);
        }
    }

    /**
     * Server. The game takes a body away one second after its death, and the picture can stand longer than that: whoever a Black Flash has
     * killed, with a special or with an ordinary attack, begins to count that second only when the picture moves again.
     */
    private static void theDeadStayInThePicture(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity dead && dead.deathTime > 0 && !dead.level().isClientSide() && FlashHold.isHeld(dead)) {
            dead.deathTime = 0;
        }
    }

    /**
     * Both sides. A dodge, a block or a jump would take him out of the picture while it stands. Where his clip allows nothing anyway Epic Fight
     * refuses the press by itself, and there it is left alone: Epic Fight keeps it for a moment, so one just before the end is not lost.
     */
    private static void nothingBeginsInThePicture(SkillCastEvent event) {
        EntityState state = event.getPlayerPatch().getEntityState();
        if (FlashHold.isHeld(event.getPlayerPatch().getOriginal()) && (state.canUseSkill() || state.canBasicAttack())) {
            event.cancel();
        }
    }

    // =====================================================================
    // The picture moves again
    // =====================================================================

    /** Server. Called by {@link HeavyImpact#throwThem} for whom it has met, also when his clip was broken off. */
    static void goesOn(ServerPlayerPatch patch, SpecialCast cast, HeavyImpact.Struck struck) {
        ServerPlayer player = patch.getOriginal();
        LivingEntity target = struck.target();
        FlashMove move = struck.flash();
        if (cast.flash != null) {
            cast.flash.goesOnAt = player.level().getGameTime();
        }
        target.setData(SorceryAttachments.FLASH_HOLD, target.getData(SorceryAttachments.FLASH_HOLD).isOverAt(target.level().getGameTime()));
        if (target.isRemoved() || target.level() != player.level()) {
            return;
        }
        StrikeTuning tuning = SorceryConfig.FLASH.strikeTuning();
        boolean boss = target.getType().is(Tags.EntityTypes.BOSSES);
        int marked = FlashStrike.markTicks(boss, tuning);
        // It hangs on him after he is up, so the time in which he can do nothing comes on top.
        marked = marked > 0 ? marked + FlashStrike.recoveryTicks(false, move.isLongRush(), tuning) : 0;
        if (!target.isDeadOrDying()) {
            // Also when it is none: what is seen of it has begun with the blow.
            SpecialFx.flashMarks(player, target, marked);
        }
        double breaks = SorceryConfig.FLASH.crackBlocks.get();
        if (FlashStrike.breaksTheGround(move) && breaks > 0.0) {
            FloorWave.floorUnder(player, target.position(), 1.0).filter(floor -> FloorWave.breaksUnseen(player, floor, breaks))
                .ifPresent(floor -> SpecialFx.flashBreaksTheGround(player, floor, breaks));
        }
        HurtableEntityPatch<?> thrown = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        boolean heavyBody = isTooHeavy(target);
        double blocks = FlashStrike.flightBlocks(move, heavyBody, canFollowHim(player, target, struck.way().scale(tuning.nearFlightBlocks())), tuning);
        if (target.isDeadOrDying()) {
            LandingSound.tearsOff(cast, target, 0.0F);
            KillingBlow.throwDead(player, target, struck.pushedFrom(), FlashStrike.throwsFar(move.type()) ? (float) blocks : SorceryConfig.SPECIAL.push(struck.hit()),
                SorceryConfig.FLASH.flightHeightBlocks.get().floatValue(), struck.hit().whenItKills());
            ends(player, struck, move, !heavyBody, tuning);
            return;
        }
        boolean flies = !heavyBody && thrown != null && !SpecialProtection.cannotBeBrokenOff(target);
        if (blocks > 0.0 && heavyBody) {
            // His resistance would take all of a push.
            target.setDeltaMovement(target.getDeltaMovement().add(struck.way().scale(blocks * (1.0 - FightingStyleRules.GROUND_SLIDE_KEEP))));
            target.hurtMarked = true;
        } else if (blocks > 0.0 && flies) {
            if (FlashStrike.throwsFar(move.type())) {
                LandingSound.tearsOff(cast, target, 0.0F);
                fliesFar(target, thrown, struck.pushedFrom(), blocks);
            } else {
                SpecialEffects.pushNear(target, (float) blocks, struck.pushedFrom());
            }
        }
        ends(player, struck, move, flies, tuning);
        if (marked > 0) {
            target.addEffect(new MobEffectInstance(SorceryEffects.BLACK_FLASH_MARK, marked, 0, false, false, true), player);
        }
    }

    /**
     * What everybody sees of the end after a move that throws far: his flight, the energy that stays in a body too heavy for it, or the
     * energy that goes through one that nothing moves. That is a mob without a mind of its own, the training dummy.
     */
    private static void ends(ServerPlayer player, HeavyImpact.Struck struck, FlashMove move, boolean flies, StrikeTuning tuning) {
        LivingEntity target = struck.target();
        if (!FlashStrike.throwsFar(move.type())) {
            return;
        }
        if (target instanceof Mob mob && mob.isNoAi()) {
            SpecialFx.flashGoesThrough(player, target, struck.way(), FlashStrike.flightBlocks(move, false, true, tuning));
        } else if (flies) {
            SpecialFx.flashThrows(player, target);
        } else {
            SpecialFx.flashStaysIn(player, target, struck.way());
        }
    }

    /** So far in all, with the way up: in the air nothing brakes him, so the push over the floor is the smaller one. */
    private static void fliesFar(LivingEntity target, HurtableEntityPatch<?> patch, Vec3 from, double blocks) {
        double gravity = target.getGravity();
        double up = FightingStyleRules.liftSpeed(SorceryConfig.FLASH.flightHeightBlocks.get().floatValue(), gravity) * (1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        patch.knockBackEntity(from, Pushes.strengthNear(patch, KillingBlowRules.pushFor((float) blocks, up, gravity, HeavyImpact.isInTheAir(target) ? 1.0 : 0.0)));
        target.setDeltaMovement(target.getDeltaMovement().with(Direction.Axis.Y, up));
        target.hurtMarked = true;
    }

    /** Could the fighter get to where this way ends? Not over an edge, through a wall or into lava. */
    private static boolean canFollowHim(ServerPlayer player, LivingEntity target, Vec3 way) {
        Vec3 there = target.position().add(way);
        return !player.level().getFluidState(BlockPos.containing(there)).is(FluidTags.LAVA)
            && !player.level().getFluidState(BlockPos.containing(there).below()).is(FluidTags.LAVA)
            && SpecialPaths.canRunTo(target, there, RunsAfter.DEEPEST_EDGE);
    }

    // =====================================================================
    // What follows
    // =====================================================================

    /**
     * Server, every tick of the special that delivered it. After a starter his next blow comes when he is free: the first one of his
     * series. A dodge, a dash or a blow that stops him ends the clip, and then nobody asks here any more.
     */
    static void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        Landed flash = cast.flash;
        if (flash == null || flash.isOver || flash.goesOnAt == Landed.STILL_STANDS || flash.move == FlashMove.DROPKICK
                || flash.move.type() != FlashMove.Type.STARTER
                || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip) || !clip.isFreeAt(patch, time) || flash.freeTicks++ < CHOOSES) {
            return;
        }
        flash.isOver = true;
        ServerPlayer player = patch.getOriginal();
        FightingStyle style = SpecialPress.styleInHand(patch).orElse(null);
        double gap = flash.target.position().subtract(player.position()).horizontalDistance() - flash.target.getBbWidth() / 2.0;
        boolean inReach = style != null && player.onGround() && !player.isPassenger() && !flash.target.isRemoved() && flash.target.level() == player.level() && gap <= ARM;
        if (!FlashStrike.comesByItself(flash.move.type(), flash.target.isAlive(), patch.getHoldingSkill() instanceof GuardSkill, false, inReach)) {
            FightLog.note(player, "After the Black Flash no blow comes by itself: the enemy is dead or out of reach, or the guard is up.");
            return;
        }
        patch.playAnimationSynchronized(SorceryStyleHits.of(style).combo().getFirst(), 0.0F);
        // The attack key goes on with the second one.
        Chasing.seriesGoesOn(patch, 1);
        beginsAt(patch, flash.target);
        FightLog.note(player, "After the Black Flash the series begins by itself.");
    }

    /**
     * Epic Fight is about to choose his next punch. While the enemy of an extender's Black Flash stands without defence, out of reach of an
     * ordinary hit, and he looks at him, the hit out of a run comes in its place and takes him there.
     */
    private static void beforePunch(ComboAttackEvent event) {
        ServerPlayerPatch patch = event.getPlayerPatch();
        ServerPlayer player = patch.getOriginal();
        if (FlashHold.isHeld(player)) {
            // His picture stands, and the enemy could not be hurt by it.
            event.cancel();
            return;
        }
        Landed flash = SpecialMoves.castOf(player).flash;
        // An answer to a blow he has stopped goes first.
        if (flash == null || flash.isOver || flash.goesOnAt == Landed.STILL_STANDS || event.isCanceled() || StyleDefense.hasAnAnswer(player)) {
            return;
        }
        LivingEntity target = flash.target;
        FightingStyle style = SpecialPress.styleInHand(patch).orElse(null);
        long since = player.level().getGameTime() - flash.goesOnAt;
        if (style == null || target.isRemoved() || target.level() != player.level()
                || !FlashStrike.pressFollowsUp(flash.move.type(), target.isAlive(), (int) Math.min(since, Integer.MAX_VALUE), SorceryConfig.FLASH.strikeTuning())) {
            return;
        }
        Vec3 to = target.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
        double gap = to.length() - target.getBbWidth() / 2.0;
        boolean looksAtHim = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().dot(to.normalize()) >= LOOKS_AT_HIM;
        if (!player.onGround() || player.isPassenger() || patch.getHoldingSkill() instanceof GuardSkill || gap <= ARM || gap > SorceryConfig.FLASH.followsWithinBlocks.get() || !looksAtHim
                || !SpecialPaths.canRunTo(player, target.position(), RunsAfter.DEEPEST_EDGE)) {
            return;
        }
        flash.isOver = true;
        event.cancel();
        RunAim.goesAt(target, () -> patch.playAnimationSynchronized(SorceryStyleHits.of(style).sprint(), 0.0F));
        beginsAt(patch, target);
        FightLog.note(player, "After the Black Flash the attack key goes after " + target.getName().getString() + ".");
    }

    /** What has just begun is meant for this one. */
    private static void beginsAt(ServerPlayerPatch patch, LivingEntity target) {
        patch.setModelYRot(SpecialPaths.yawTo(patch.getOriginal(), target), true);
        patch.getOriginal().setSprinting(false);
        patch.resetSprintTickCount();
        // The list still holds whom the special has hit until this clip's own strike begins.
        patch.removeHurtEntities();
        patch.updateEntityState();
    }
}
