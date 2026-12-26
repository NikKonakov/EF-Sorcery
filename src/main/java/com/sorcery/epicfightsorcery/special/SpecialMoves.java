package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.Airborne;
import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.combat.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.combat.KillingBlow;
import com.sorcery.epicfightsorcery.combat.Pushes;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.defense.StyleDefense;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.defense.GuardZone;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.fist.BlowPause;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fist.SorcererFist;
import com.sorcery.epicfightsorcery.fist.SeriesEnd;
import com.sorcery.epicfightsorcery.fist.SprintHit;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.EventContext;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.event.types.entity.StunnedEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPSkillFeedback;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The special moves in the running game (build plan, block 3). {@link SpecialRules} decides,
 * {@code registry/SorcerySpecials} holds the clips and their moments, {@link StyleSpecialSkill}
 * brings the key press, and this class runs the move on the server:
 * <ol>
 *   <li>{@link #start}: the first clip begins.</li>
 *   <li>{@link #tick}: some moves have a second clip that depends on what happened: the slide's
 *       kick, the elbow after the jump onto an enemy, the run after a dropkick that has broken a block, the wave after a charged
 *       blow on the ground, the ending of a move that met nobody.</li>
 *   <li>{@link #during} and {@link #afterHitDealt}: a blow lands and does to the enemy what its
 *       {@link SpecialHit} says.</li>
 *   <li>{@link #tellOutcome}: hit, blocked or missed. How long the player stands open after the move depends
 *       on it ({@code fist/PhaseClock}), and his own client has to know.</li>
 *   <li>{@link #beforeDamageTaken}: the two moves with raised forearms stop a blow from the front, and Todo, braced, takes one
 *       and answers it.</li>
 * </ol>
 * The energy of the Focus is not dealt here: {@code technique/DivergentFist} asks
 * {@link #isStriking} and gives a special one impact, about a second after the blow.
 */
public final class SpecialMoves {
    private SpecialMoves() {}

    /** The part of a throw to the side that does not go to the side. */
    private static final double RUSH_GOES_BACK = 0.3;

    /** How far ahead somebody may stand for the long rush, when the push-off has left nobody to go back to. */
    private static final double RUSH_LOOKS = 11.0;

    /**
     * Whoever staggers is not braked by the floor ({@link SorcerySpecials#STAGGERED}): in the two seconds after a broken block
     * a push takes him so many times as far as it would slide him. Calculated, like every push.
     */
    private static final float STAGGER_GLIDES = 4.9F;
    /** Whoever blocks the cartwheel is shoved aside with his guard up, by this part of the throw. */
    private static final float SHOVES_A_GUARD = 0.4F;

    /** The Air Kick throws somebody who is up already as far as one who stands. Calculated for two or three blocks of height. */
    private static final float PUSH_IN_THE_AIR = 0.55F;

    /** A series of blows after a short block begins at whoever is so many blocks away: its first step goes that far. */
    private static final double SOMEBODY_IS_NEAR = 3.5;

    /** For so long whoever bounces off the floor can do nothing: Mahito stands up in it, and his next punch still finds him. */
    private static final float BOUNCES_SECONDS = 1.2F;

    /** Whoever was held for a blow that the player has broken off can act after so many seconds, and never later than the player himself. */
    private static final float BROKEN_OFF_LETS_GO = 0.3F;

    /** The blow that is landing right now. */
    private record Blow(ServerPlayer player, SpecialHit hit, float damage, @Nullable Vec3 from, boolean givesEnergy) {}

    /** Epic Fight deals a hit's damage inside one call, so one slot is enough. Server thread only. */
    @Nullable
    private static Blow blow;

    /** Epic Fight runs listeners with a higher number first; its guard, and ours, listen at 1 and 0. */
    private static final int AFTER_EVERY_GUARD = -100;

    /** Epic Fight's number for the part of an attack in which its hit window has closed. */
    private static final int AFTER_THE_BLOW = 3;

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(SpecialMoves::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SpecialMoves::onFall);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerEvent(SpecialMoves::beforeDamageTaken);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerContextAwareEvent(
            SpecialMoves::afterAGuardDecided, "epicfight_sorcery:special_blocked", AFTER_EVERY_GUARD);
        NeoForge.EVENT_BUS.addListener(SpecialMoves::onShieldBlock);
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(SpecialMoves::afterHitDealt);
        EpicFightEventHooks.Entity.ON_STUNNED.registerEvent(SpecialMoves::beforeHeIsStunned);
        NeoForge.EVENT_BUS.addListener(SpecialMoves::beforeHeIsPushed);
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(SpecialMoves::forgetsAPressForNothing);
        Chasing.init();
        SpecialCooldowns.init();
        LastBlowKills.init();
        TestPanelSources.register(SpecialMoves::panelRows);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(OutcomePayload.TYPE, OutcomePayload.STREAM_CODEC, SpecialMoves::onOutcome);
        registrar.playToServer(FeintPayload.TYPE, FeintPayload.STREAM_CODEC, (payload, context) -> {
            ServerPlayerPatch patch = context.player() instanceof ServerPlayer player ? EpicFightCapabilities.getServerPlayerPatch(player) : null;
            if (patch != null) {
                feints(patch);
            }
        });
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onOutcome(OutcomePayload payload, IPayloadContext context) {
        Entity whose = context.player().level().getEntity(payload.entityId());
        if (whose instanceof Player) {
            whose.setData(SorceryAttachments.SPECIAL_OUTCOME, payload.outcome());
        }
    }

    /** Server. What the special has come to, for this side's clock and for everybody who sees the player. */
    private static void tellOutcome(ServerPlayer player, BlowOutcome outcome) {
        if (player.getData(SorceryAttachments.SPECIAL_OUTCOME) != outcome) {
            player.setData(SorceryAttachments.SPECIAL_OUTCOME, outcome);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new OutcomePayload(player.getId(), outcome));
        }
    }

    // =====================================================================
    // Which move, and may it start? Both sides ask.
    // =====================================================================

    /** The style of the bare hands that swing right now; empty for a Human and for a weapon in either hand. */
    public static Optional<FightingStyle> styleInHand(PlayerPatch<?> patch) {
        return patch.isMirrorMode() ? Optional.empty()
            : SorcererFist.styleOf(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND));
    }

    /**
     * Whether that hand is really empty. A block, a torch or shears in it swing as fists too (roadmap row 3.1), but
     * they are there to work with: the left button goes on digging with them ({@code client/dig/BattleDig}).
     */
    public static boolean hasBareFists(PlayerPatch<?> patch) {
        return patch.getOriginal().getMainHandItem().isEmpty() && styleInHand(patch).isPresent();
    }

    /** The special the key would give now without a movement key, whether or not the player is free to start it. */
    public static Optional<SpecialMove> moveNow(PlayerPatch<?> patch) {
        return moveNow(patch, ChaseRules.Held.NONE);
    }

    /** The same with this movement key held. */
    public static Optional<SpecialMove> moveNow(PlayerPatch<?> patch, ChaseRules.Held held) {
        return moveAsked(patch, held).filter(move -> SpecialCooldowns.isReady(patch.getOriginal(), move));
    }

    /** The special this movement key asks for now, also when its cooldown is not over. Then the key gives nothing, and no other special in its place. */
    private static Optional<SpecialMove> moveAsked(PlayerPatch<?> patch, ChaseRules.Held held) {
        Optional<SpecialMove> afterADodge = SideAfterDodge.of(patch, held).map(SideAfterDodge.Aim::move);
        if (afterADodge.isPresent()) {
            return afterADodge;
        }
        SpecialRules.Situation situation = situation(patch);
        if (situation.isInTheAir() && isPlaying(patch, SorcerySpecials.RISING_UPPERCUT.registryName().toString())) {
            return Optional.empty(); // The kick at the top belongs to the strengthened uppercut, which comes with a later step.
        }
        // A hit has just landed: what follows it in this style. In the air only the leaps of the chase do.
        Optional<SpecialMove> followUp = situation == SpecialRules.Situation.NONE ? Optional.empty()
            : Chasing.next(patch, held).filter(move -> move.isLeap() || !situation.isInTheAir());
        return (followUp.isPresent() ? followUp
            : styleInHand(patch).flatMap(style -> SpecialRules.pick(style, situation, held, Chasing.isInASeries(patch), move -> canBegin(patch, move, held)))
                .filter(move -> !SpecialRules.onlyFromNeutral(move) || !Chasing.isInASeries(patch)))
            .filter(move -> hasStaminaFor(patch, move));
    }

    /** From standing: may the move that belongs to this movement key begin, or does the key give the one without a key ({@link SpecialRules#pick})? */
    private static boolean canBegin(PlayerPatch<?> patch, SpecialMove move, ChaseRules.Held held) {
        return canBeginNow(patch, move) && Chasing.hasTheWay(patch, move, held);
    }

    /** Is its cooldown over, and is there stamina for it? */
    static boolean canBeginNow(PlayerPatch<?> patch, SpecialMove move) {
        return SpecialCooldowns.isReady(patch.getOriginal(), move) && hasStaminaFor(patch, move);
    }

    private static boolean hasStaminaFor(PlayerPatch<?> patch, SpecialMove move) {
        return staminaFor(patch, move) <= 0.0F || patch.hasStamina(staminaFor(patch, move));
    }

    /** Both sides. Is this press gone, or does Epic Fight keep it for 8 ticks and try again? The rules are in {@link SpecialRules#isGone}. */
    private static void forgetsAPressForNothing(SkillCastEvent event) {
        if (!(event.getSkillContainer().getSkill() instanceof StyleSpecialSkill) || event.getArguments() == null
                || StyleDefense.takesTheSpecialKey(event.getPlayerPatch())) {
            return;
        }
        PlayerPatch<?> patch = event.getPlayerPatch();
        ChaseRules.Held held = ChaseRules.Held.read(event.getArguments().getInt(StyleSpecialSkill.HELD));
        boolean waits = moveAsked(patch, held).filter(move -> !SpecialCooldowns.isReady(patch.getOriginal(), move)).isPresent();
        if (SpecialRules.isGone(patch.isLogicalClient(), waits || patch.getEntityState().getLevel() < AFTER_THE_BLOW && Chasing.willHaveToWait(patch, held),
                patch.getEntityState().canUseSkill() && moveNow(patch, held).isEmpty() && Chasing.isInASeries(patch))) {
            event.cancel();
        }
    }

    /** What this move costs him in stamina; 0 for nearly all of them. As for a dodge, heavy armor makes it dearer. */
    private static float staminaFor(PlayerPatch<?> patch, SpecialMove move) {
        return move == SpecialMove.BACK_KICK ? patch.getModifiedStaminaConsume(SorceryConfig.SPECIAL_BACK_KICK_STAMINA.get().floatValue()) : 0.0F;
    }

    /** The special whose icon the slot shows ({@link SpecialRules#shown}), also while it waits for its cooldown; empty for a Human and with a weapon in hand. */
    public static Optional<SpecialMove> moveShown(PlayerPatch<?> patch, ChaseRules.Held held) {
        return styleInHand(patch).flatMap(style -> SpecialRules.shown(style, moveAsked(patch, held)));
    }

    /**
     * Both sides. Right after the last hit of a series he can do nothing ({@link SeriesEnd}), but for one thing: the special
     * that follows it, when it has landed, or the kick from behind, when a shield has stopped it. Whichever movement key is held.
     */
    public static boolean endsTheSeries(PlayerPatch<?> patch) {
        // Not while the blow itself is still going on.
        return patch.getEntityState().getLevel() == AFTER_THE_BLOW && BlowPause.isInEndlag(patch)
            && Arrays.stream(ChaseRules.Held.values()).anyMatch(held -> followsTheHit(patch, held));
    }

    /** The hit that has just landed has opened a special for this key, and that one does not have to wait. */
    private static boolean followsTheHit(PlayerPatch<?> patch, ChaseRules.Held held) {
        return Chasing.next(patch, held).filter(move -> SpecialCooldowns.isReady(patch.getOriginal(), move)).isPresent();
    }

    /** True when the punch, dodge or other clip the player is in lets a special follow, whichever movement key is held. */
    public static boolean mayFollow(PlayerPatch<?> patch) {
        return Arrays.stream(ChaseRules.Held.values()).anyMatch(held -> mayFollow(patch, held));
    }

    /** The same with this movement key held: out of a hit that a shield stopped, only the kick from behind comes at once. */
    static boolean mayFollow(PlayerPatch<?> patch, ChaseRules.Held held) {
        GoesOn early = goesOnNow(patch);
        if (early != null) {
            return early == GoesOn.LEAP && Chasing.nextLeap(patch, held).isPresent();
        }
        if (BlowPause.isInEndlag(patch) && !followsTheHit(patch, held)) {
            return false;
        }
        // The pause after a hit is there to decide in: a special may end the series out of it, at every step.
        boolean inAction = patch.getEntityState().inaction() && !BlowPause.hasBegun(patch);
        // A hit out of a sprint opens no series at once: only the leap follows it, also from Rhythm on.
        boolean closesTheDistance = inAction && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SprintHit;
        return Chasing.nextLeap(patch, held).isPresent() || !closesTheDistance && SpecialRules.mayFollow(SorceryPlayers.view(patch.getOriginal()).styleStep(),
            inAction);
    }

    /** Both sides. He still lands after a special that has hit: what may he begin already? Null for nothing, and when he is free or in no such move. */
    @Nullable
    private static GoesOn goesOnNow(PlayerPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return !playing.isEnd() && playing.getAnimation().get() instanceof SpecialAnimation clip ? clip.goesOnAt(patch, playing.getElapsedTime()) : null;
    }

    /** Both sides. He still lands after a leap that has hit, and the next one may begin already, with one of the movement keys. */
    public static boolean leapsOn(PlayerPatch<?> patch) {
        return goesOnNow(patch) == GoesOn.LEAP && mayFollow(patch);
    }

    /**
     * Both sides. A blow has thrown him up or over an edge, and he is not down again (the author, Dec 26): the special key gives nothing, and a press
     * is kept until he lands ({@code client/EarlyPunch}). Out of a small hop it begins at once, or every push would cost him his answer.
     */
    public static boolean waitsForTheLanding(PlayerPatch<?> patch) {
        Player player = patch.getOriginal();
        return player.isAlive() && !player.isInWater() && !player.isInLava() && !player.onClimbable() && isInTheThrow(player);
    }

    private static boolean isInTheThrow(Player player) {
        if (player.onGround() || !Airborne.isThrown(player)) {
            return false;
        }
        // His own client knows how fast he still rises, so there the throw counts from its first moment.
        double rises = player.isLocalPlayer() ? Math.max(0.0, player.getDeltaMovement().y) : 0.0;
        return SpecialRules.stillRises(rises) > SpecialRules.SMALL_HOP_BLOCKS
            || player.level().noCollision(player, player.getBoundingBox().move(0.0, -SpecialRules.SMALL_HOP_BLOCKS, 0.0));
    }

    static SpecialRules.Situation situation(PlayerPatch<?> patch) {
        Player player = patch.getOriginal();
        boolean canAct = player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isFallFlying()
            && !player.getAbilities().flying && !player.isSwimming() && !player.isInLava() && !player.onClimbable()
            && (player.onGround() || !player.isInWater());
        if (canAct && isInTheThrow(player)) {
            return SpecialRules.Situation.NONE;
        }
        // Thrown off the floor by a blow he has not jumped, and he does not run either.
        boolean thrown = Airborne.isThrown(player);
        boolean floorNear = player.onGround() || thrown
            || !player.level().noCollision(player, player.getBoundingBox().move(0.0, -SpecialRules.AIR_FROM_BLOCKS, 0.0));
        return SpecialRules.situation(canAct, floorNear, player.isSprinting() && !thrown ? sprintTicks(patch) : 0, player.fallDistance);
    }

    /**
     * For how many ticks the player has been sprinting. Epic Fight counts them on the server only:
     * on a client its count is always 0, so the player's own client keeps one itself. That one does
     * not begin anew when a special starts, which nobody sees: the move plays longer than
     * {@link SpecialRules#SPRINT_TICKS}.
     */
    private static int sprintTicks(PlayerPatch<?> patch) {
        return patch.isLogicalClient() ? patch.getOriginal().getData(SorceryAttachments.CLIENT_SPRINT_TICKS) : patch.getSprintTickCount();
    }

    // =====================================================================
    // The move runs
    // =====================================================================

    static SpecialCast castOf(ServerPlayer player) {
        return player.getData(SorceryAttachments.SPECIAL_CAST);
    }

    /** Server. True from the start of a special until its clip, a wave it sent out, or the flight of whom it sent away is over. */
    public static boolean isUnderWay(ServerPlayer player) {
        SpecialCast cast = castOf(player);
        return cast.part != SpecialCast.Part.OVER || !cast.waves.isEmpty() || !cast.sentAway.isEmpty();
    }

    /** Server. The special that is running; empty when none is. */
    public static Optional<SpecialMove> moveRunning(ServerPlayer player) {
        SpecialCast cast = castOf(player);
        return cast.part == SpecialCast.Part.OVER ? Optional.empty() : Optional.ofNullable(cast.move);
    }

    /** Both sides. Does he wind up for a special that the block key breaks off ({@link SpecialAnimation#givesWayToTheGuard}), and is there still time? */
    public static boolean givesWayToTheGuard(PlayerPatch<?> patch) {
        return patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SpecialAnimation clip
            && clip.givesWayToTheGuardAt(patch, timeIn(patch, clip.getAccessor()));
    }

    /**
     * Server. The block key was pressed: if he winds up for such a special and there is still time, that is over, and with it his hyper armor. He
     * has to get back into his stance first ({@link FeintAnimation}); a guard that the key still asks for comes up after it.
     */
    public static void feints(ServerPlayerPatch patch) {
        if (!givesWayToTheGuard(patch) || !patch.isEpicFightMode()) {
            return;
        }
        float seconds = SorceryConfig.SPECIAL_FINAL_BLOW_FEINT_SECONDS.get().floatValue();
        ServerPlayer player = patch.getOriginal();
        castOf(player).part = SpecialCast.Part.OVER;
        WindUpSound.stop(player, castOf(player));
        patch.playAnimationSynchronized(seconds > 0.0F ? SorcerySpecials.FINAL_BLOW_FEINT : Animations.BIPED_IDLE, 0.0F);
        // Else a wind-up and a block would hold an enemy for two seconds.
        HoldStun.attackBrokenOff(player, seconds > 0.0F ? Math.min(seconds, BROKEN_OFF_LETS_GO) : BROKEN_OFF_LETS_GO);
        FightLog.note(player, "The block key broke the special off.");
    }

    /** Server. Begins the move that fits. Nothing happens when there is none. */
    static void start(ServerPlayerPatch patch, ChaseRules.Held held) {
        SideAfterDodge.Aim aim = SideAfterDodge.of(patch, held).orElse(null);
        moveNow(patch, held).filter(move -> paysFor(patch, move))
            .ifPresent(move -> start(patch, move, aim == null ? held == ChaseRules.Held.LEFT : aim.toTheLeft(), aim));
    }

    /** Server. Takes the stamina through Epic Fight, so that what others say about the price of a skill counts here too. */
    private static boolean paysFor(ServerPlayerPatch patch, SpecialMove move) {
        float price = staminaFor(patch, move);
        return price <= 0.0F || patch.consumeForSkill(patch.getSkill(SkillSlots.WEAPON_INNATE).getSkill(), Skill.Resource.STAMINA, price);
    }

    /** Server. Begins this move, whatever the player is doing, and takes no stamina for it. Public for the GameTests. */
    public static void start(ServerPlayerPatch patch, SpecialMove move) {
        start(patch, move, false);
    }

    /** @param toTheLeft only for a move with a clip for each side: the way round an enemy, the sweep, the cartwheel, and the back kick */
    public static void start(ServerPlayerPatch patch, SpecialMove move, boolean toTheLeft) {
        start(patch, move, toTheLeft, null);
    }

    /** @param afterADodge null when it does not follow a dodge */
    private static void start(ServerPlayerPatch patch, SpecialMove move, boolean toTheLeft, @Nullable SideAfterDodge.Aim afterADodge) {
        ServerPlayer player = patch.getOriginal();
        // From here on it waits, whatever becomes of it: a hit, a block, a miss, or a blow that breaks it off.
        SpecialCooldowns.begins(player, move);
        SpecialCast cast = new SpecialCast(move, SpecialCast.Part.MOVE);
        cast.waves.addAll(castOf(player).waves);
        cast.sentAway.addAll(castOf(player).sentAway);
        cast.outOfARun = move == SpecialMove.CHASE_START && situation(patch) == SpecialRules.Situation.RUNNING;
        cast.hopsUp = move == SpecialMove.CHASE_STORM && player.onGround();
        cast.near = nearClip(patch, cast).orElse(null);
        // A special asks for energy when it begins: its picture has to be true from the start.
        cast.withEnergy = SpecialCharge.carriesEnergy(player, move);
        Optional<Entity> striker = move.isLeap() ? Chasing.strikerOf(player) : Optional.empty();
        if (move.isLeap()) {
            joinsTheChase(player, cast);
            cast.flipsFar = Chasing.rushFollows(player, move, cast.withEnergy, cast.laysDown);
        }
        // With energy the others throw him: that is the blow that ends a series.
        cast.extendsTheSeries = (!cast.withEnergy || move == SpecialMove.LIVER_BLOW || move == SpecialMove.KNEE_UP) && Chasing.of(player).mayExtend(move);
        cast.nextOfTheSeries = Chasing.nextOfTheSeries(patch);
        boolean afterAHit = Chasing.of(player).followsAHit();
        if (!move.isLeap()) {
            Chasing.followUpBegins(player);
        }
        cast.toTheLeft = toTheLeft && SorcerySpecials.leftOf(move).isPresent();
        if (afterADodge != null) {
            // He steps up to him, so the blow asks from where he is then.
            cast.target = SpecialAims.looksForOne(move) ? afterADodge.enemy() : null;
        } else if (SpecialAims.looksForOne(move)) {
            cast.tookOff = player.position();
            cast.target = SpecialAims.reachedFrom(player, cast.tookOff, patch.getYRot(), move).stream().findFirst().orElse(null);
        }
        if (move == SpecialMove.AIR_LARIAT) {
            cast.tookOff = player.position();
        }
        if (move == SpecialMove.SIDE_SWEEP && cast.extendsTheSeries) {
            cast.tookOff = player.position();
            cast.staysInReach = SpecialAims.whoStaysInReach(player, patch.getYRot(), cast.toTheLeft).orElse(null);
            // With nobody in front of him there is nobody to go on with.
            cast.extendsTheSeries = cast.staysInReach != null;
        }
        if (move == SpecialMove.ELBOW_DROP) {
            AirDrop.begins(player, cast);
            AirDrop.tellsWhom(patch, cast);
        }
        if (move == SpecialMove.COUNTER_BARRAGE) {
            Counter.begins(player, cast);
        }
        WindUpSound.stop(player, castOf(player));
        player.setData(SorceryAttachments.SPECIAL_CAST, cast);
        // Before the clip: the clock of both sides begins with "nobody hit yet". Whoever waits for a blow right after his own hit has hit already:
        // when nobody strikes back he is free sooner than from neutral (BraceAnimation).
        tellOutcome(player, move == SpecialMove.BRACE_ANSWER && afterAHit ? BlowOutcome.HIT : BlowOutcome.MISSED);
        cast.leavesOut = !(clipOf(cast).get() instanceof SpecialAnimation clip) ? 0.0F
            : afterADodge != null && clip.later() != null ? clip.later().skips() : clip.leavesOut();
        // A negative time lets a clip begin later on its own timeline.
        patch.playAnimationSynchronized(clipOf(cast), -cast.leavesOut);
        striker.or(() -> Optional.ofNullable(cast.turnsTo)).ifPresent(enemy -> patch.setModelYRot(SpecialPaths.yawTo(player, enemy), true));
        if (afterADodge != null) {
            patch.setModelYRot(afterADodge.yaw(), true);
            StyleDefense.dodgeIsAnswered(player);
            FightLog.note(player, SideAfterDodge.words(afterADodge));
        } else if (SpecialAims.looksForOne(move) && cast.target != null) {
            // The way goes to the side of whom he strikes, so he looks at him first.
            patch.setModelYRot(SpecialPaths.yawTo(player, cast.target), true);
        }
        // Whatever opened the counter of the style: this move is the answer now.
        StyleDefense.close(player);
        if (move != SpecialMove.SLIDE) {
            // As after Epic Fight's own sprint attack. A slide goes on as a run when it meets nobody.
            player.setSprinting(false);
        }
        patch.resetSprintTickCount();
        // The list still holds whom the last punch hit until this clip's own first strike begins.
        patch.removeHurtEntities();
        FightLog.note(player, "Special move: " + move.id() + (cast.withEnergy ? ", with energy." : "."));
        if (!cast.withEnergy && FocusCharge.asksEnergy(player)) {
            FightLog.note(player, SpecialCharge.whyPlain(player));
        }
    }

    /** From here on it is a leap of the chase, with its number and its price. */
    private static void joinsTheChase(ServerPlayer player, SpecialCast cast) {
        cast.inTheChase = true;
        cast.laysDown = Chasing.leapBegins(player, cast.move, cast.withEnergy);
        if (cast.move != SpecialMove.CHASE_STOMP) {
            // He leaves the ground, or the enemy he stood on, anew: only the fall from here on counts. The stomp needs no enemy,
            // so with it that would be a way to survive any fall ({@link #onFall}).
            player.resetFallDistance();
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().isLocalPlayer()) {
            Player player = event.getEntity();
            player.setData(SorceryAttachments.CLIENT_SPRINT_TICKS,
                player.isSprinting() ? player.getData(SorceryAttachments.CLIENT_SPRINT_TICKS) + 1 : 0);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        SpecialCooldowns.tick(player);
        if (isUnderWay(player) || Chasing.isOpen(player)) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch != null) {
                tick(patch);
            }
        } else {
            // The last hit of a series kills too, and a body may still be on its way when the special is over.
            KillingBlow.tick(player);
        }
    }

    /**
     * Server, once a tick after Epic Fight has played the clip on and dealt its hits. Public for
     * the GameTests, whose stand-in players have no ticks of their own.
     */
    public static void tick(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = castOf(player);
        Chasing.tick(patch);
        LastBlowKills.takesTheOthers(patch, cast);
        KillingBlow.tick(player);
        cast.waves.removeIf(wave -> !wave.runsOn(player));
        cast.sentAway.removeIf(enemy -> !enemy.mayStillHit(player));
        if (cast.part == SpecialCast.Part.OVER) {
            return;
        }
        float time = timeIn(patch, clipOf(cast));
        if (time < 0.0F) {
            // The clip is over, or a blow or another skill has ended it. Whoever was carried only staggers on, and a wave
            // that has not left yet never does. Whom a heavy blow has met flies at once.
            HeavyImpact.throwThem(patch, cast);
            if (cast.move == SpecialMove.COUNTER_BARRAGE && cast.part == SpecialCast.Part.ANSWER && patch.getEntityState().hurt()) {
                Counter.brokenOff(cast);
            }
            if (cast.inTheChase && cast.hits == 0 && cast.part != SpecialCast.Part.MISSED) {
                Chasing.leapMissed(player);
            }
            cast.held = null;
            if (cast.air != null) {
                AirDrop.letsGo(cast);
                AirDrop.paysForTheFall(player, cast);
            }
            cast.part = SpecialCast.Part.OVER;
            WindUpSound.stop(player, cast);
            return;
        }
        WindUpSound.tick(patch, cast, clipOf(cast).get(), time);
        // Epic Fight empties this list when the next strike of the clip begins, so it is read every tick.
        List<LivingEntity> hit = patch.getCurrentlyActuallyHitEntities();
        boolean blockedOnlyNow = !cast.touched && !cast.blockers.isEmpty();
        // Epic Fight's list holds whom the splash of the axe kick has reached too.
        cast.touched |= (cast.move == SpecialMove.AXE_KICK ? cast.hits > 0 : !hit.isEmpty()) || !cast.blockers.isEmpty();
        if (cast.outcome() == BlowOutcome.BLOCKED && blockedOnlyNow && cast.move == SpecialMove.GUARD_CRASH) {
            Ramming.pushBack(patch, cast.blockers);
        } else if (cast.outcome() == BlowOutcome.BLOCKED && blockedOnlyNow && cast.move == SpecialMove.CARTWHEEL_KICK) {
            for (LivingEntity blocker : cast.blockers) {
                push(blocker, SorceryConfig.specialPush(SpecialHit.CARTWHEEL_KICK) * SHOVES_A_GUARD,
                    blocker.position().subtract(HeavyImpact.wayOf(patch, cast, blocker, SpecialHit.CARTWHEEL_KICK)));
            }
        }

        if (cast.move == SpecialMove.BRACE_ANSWER && cast.part == SpecialCast.Part.MOVE) {
            // No blow yet, so there is nothing to miss.
            if (cast.target != null && player.isAlive()) {
                beginAnswer(patch, cast, cast.target);
            }
            return;
        }

        if (cast.part == SpecialCast.Part.RUN && !cast.touched) {
            RunsAfter.turnsAfterHim(patch, cast, time);
        }
        if (!cast.somebodyThere && clipOf(cast).get() instanceof SpecialAnimation clip && clip.untouchable() instanceof Untouchable when
                && when.once() == Untouchable.Once.SOMEBODY_IS_THERE && time >= when.from()) {
            cast.somebodyThere = SpecialPaths.whoIsAhead(player, patch.getYRot(), SOMEBODY_IS_NEAR).isPresent();
        }
        boolean jumpsOnSomebody = AirDrop.isJumping(cast);
        // The author, Dec 25: whoever was touched gets the kick. Only somebody who blocks stops the slide: no kick, and he sits
        // there in front of him. Whoever has died in that moment, of something else, he leaves behind and slides on.
        Optional<LivingEntity> kicked = cast.part == SpecialCast.Part.MOVE && cast.move == SpecialMove.SLIDE && cast.blockers.isEmpty()
            ? hit.stream().filter(LivingEntity::isAlive).findFirst() : Optional.empty();
        if (kicked.isPresent()) {
            cast.target = kicked.get();
            cast.next(SpecialCast.Part.KICK);
            patch.playAnimationSynchronized(SorcerySpecials.SLIDE_KICK, 0.0F);
            FightLog.note(player, "The slide touched " + cast.target.getName().getString() + ": the kick follows.");
        } else if (cast.part == SpecialCast.Part.MOVE && !cast.carried.isEmpty()) {
            if (time < SorcerySpecials.CRASH_THROWS) {
                Ramming.carry(patch, cast);
            } else {
                Ramming.throwAhead(patch, cast);
            }
        } else if (cast.part == SpecialCast.Part.MOVE && cast.held != null && time >= SorcerySpecials.GROUND_BLOW_ENDS - 0.001F) {
            // The wave is his own second movement, and he makes it only when it will meet somebody.
            if (cast.held.wouldMeetSomebody(player)) {
                cast.part = SpecialCast.Part.WAVE;
                cast.lastBlowDone = false;
                patch.playAnimationInstantly(SorcerySpecials.GROUND_WAVE);
            } else {
                cast.held = null;
            }
        } else if (cast.part == SpecialCast.Part.MOVE && cast.flipsFar && cast.touched && !cast.rushAsked && time >= SorcerySpecials.RUSH_BEGINS - 0.001F) {
            cast.rushAsked = true;
            LivingEntity enemy = whomToRushAt(patch, cast, hit);
            if (enemy != null && Chasing.canPayTheRush(player)) {
                beginRush(patch, cast, enemy);
            }
        } else if (jumpsOnSomebody) {
            AirDrop.jumps(patch, cast, time);
        } else if (cast.part == SpecialCast.Part.MOVE && cast.runsAfter != null && time >= SorcerySpecials.CHASE_FOLLOWS - 0.001F) {
            RunsAfter.begins(patch, cast);
        } else if ((cast.part == SpecialCast.Part.MOVE || cast.part == SpecialCast.Part.RUSH || cast.part == SpecialCast.Part.RUN
                || cast.part == SpecialCast.Part.ANSWER || cast.part == SpecialCast.Part.DROP) && !cast.touched) {
            missOf(cast).filter(miss -> time >= miss.from() - 0.001F).ifPresent(miss -> {
                cast.part = SpecialCast.Part.MISSED;
                patch.playAnimationInstantly(miss.clip());
                FightLog.note(player, (cast.flipsFar ? "The long rush" : cast.ran ? "The blow after the run" : cast.move.words()) + " met nobody.");
                if (cast.move.isLeap()) {
                    Chasing.leapMissed(player);
                }
                if (cast.move == SpecialMove.AXE_KICK) {
                    hurtsHisFoot(player);
                }
            });
        }
        tellOutcome(player, cast.outcome());
        if (cast.air != null && !jumpsOnSomebody && (cast.part == SpecialCast.Part.MISSED || time >= SorcerySpecials.ELBOW_DROP_ENDS - 0.001F)) {
            AirDrop.letsGo(cast);
            AirDrop.paysForTheFall(player, cast);
        }
        HeavyImpact.holdInTheAir(cast);
        HeavyImpact.holdTheDead(patch.getOriginal(), cast);
        // After the outcome is known: only then does the clip's clock know of the impact.
        if (!cast.struck.isEmpty() && clipOf(cast).get() instanceof SpecialAnimation clip && time >= clip.clock(patch).goesOnAt() - 0.001F) {
            HeavyImpact.throwThem(patch, cast);
        }
        cast.lastPlace = player.position();
        if (cast.part == SpecialCast.Part.RUSH && time <= SorcerySpecials.RUSH_TAKES_OFF) {
            cast.tookOff = cast.lastPlace;
        }
    }

    /** Whom the push-off has met; when it has killed him, whoever stands on the line behind him. Null: he stays where he landed. */
    @Nullable
    private static LivingEntity whomToRushAt(ServerPlayerPatch patch, SpecialCast cast, List<LivingEntity> hit) {
        ServerPlayer player = patch.getOriginal();
        return Stream.concat(hit.stream(), cast.blockers.stream()).filter(LivingEntity::isAlive).findFirst()
            .or(() -> SpecialPaths.whoIsAhead(player, patch.getYRot(), RUSH_LOOKS).map(SpecialPaths.Ahead::who))
            .filter(player::hasLineOfSight).orElse(null);
    }

    /** The far flip has landed: he draws his fist back, the floor breaks, and he is back at the enemy. A leap of its own, with its own price. */
    private static void beginRush(ServerPlayerPatch patch, SpecialCast cast, LivingEntity enemy) {
        ServerPlayer player = patch.getOriginal();
        cast.next(SpecialCast.Part.RUSH);
        cast.focusSpent = false;
        cast.tookOff = player.position();
        cast.laysDown = Chasing.leapBegins(player, SpecialMove.CHASE_OFF, true);
        player.resetFallDistance();
        // Its first picture is the one of the flip he is in, so nothing is blended.
        patch.playAnimationInstantly(SorcerySpecials.CHASE_RUSH);
        patch.setModelYRot(SpecialPaths.yawTo(player, enemy), true);
        // The list still holds whom the push-off has hit until the rush's own strike begins.
        patch.removeHurtEntities();
        FightLog.note(player, "The long rush at " + enemy.getName().getString() + " follows.");
    }

    /** The blow has come, he slides back under it, and whoever dealt it stands there until the answer arrives. */
    private static void beginAnswer(ServerPlayerPatch patch, SpecialCast cast, LivingEntity attacker) {
        ServerPlayer player = patch.getOriginal();
        SpecialAnimation answer = SorcerySpecials.BRACE_ANSWER_STRIKE.get();
        cast.next(SpecialCast.Part.ANSWER);
        tellOutcome(player, cast.outcome());
        patch.playAnimationSynchronized(SorcerySpecials.BRACE_ANSWER_STRIKE, 0.0F);
        patch.setModelYRot(SpecialPaths.yawTo(player, attacker), true);
        patch.removeHurtEntities();
        if (attacker.isAlive()) {
            HoldStun.afterParry(player, attacker, answer.clock(patch).after(BlowOutcome.MISSED).secondsUntil(answer.phases[0].contact));
        }
        FightLog.note(player, "Braced against " + attacker.getName().getString() + ": the answer follows.");
    }

    /**
     * The heel has met nothing but the floor (the author, Dec 25: "a miss: a little damage to himself"). Health and not a blow: a blow
     * would break the ending off and could be blocked by armor. It never kills him.
     */
    private static void hurtsHisFoot(ServerPlayer player) {
        float left = SpecialRules.healthAfterAMiss(player.getHealth(), SorceryConfig.SPECIAL_AXE_MISS_HURTS.get().floatValue());
        if (player.getAbilities().invulnerable || left >= player.getHealth()) {
            return;
        }
        player.setHealth(left);
        player.serverLevel().playSound(null, player, SoundEvents.PLAYER_HURT, player.getSoundSource(), 0.7F, 1.0F);
        FightLog.note(player, "His heel hits the floor, and it hurts him.");
    }

    /** At the press: the drawing for somebody who is near, when the move has one and somebody is. */
    private static Optional<AnimationAccessor<SpecialAnimation>> nearClip(ServerPlayerPatch patch, SpecialCast cast) {
        if (cast.move == SpecialMove.TWO_HAND_PUSH) {
            ServerPlayer player = patch.getOriginal();
            boolean near = SpecialPaths.whoIsAhead(player, patch.getYRot(), SorcerySpecials.PUSH_WITH_ONE_STEP).filter(there -> there.blocks() <= SorcerySpecials.PUSH_WITH_ONE_STEP).isPresent();
            return near || SpecialAims.isOneStepEnough(player, patch.getYRot()) ? Optional.of(SorcerySpecials.TWO_HAND_PUSH_NEAR) : Optional.empty();
        }
        SpecialPhases phases = cast.outOfARun ? SpecialPhases.CHASE_RUN : SpecialPhases.of(cast.move);
        return SorcerySpecials.nearOf(phases).isEmpty() || !(clipOf(cast).get() instanceof SpecialAnimation clip) ? Optional.empty()
            : SorcerySpecials.nearOf(phases, clip.roomForItsRun(patch));
    }

    /** The clip that goes on when this part of the move has met nobody. */
    private static Optional<SorcerySpecials.Miss> missOf(SpecialCast cast) {
        return cast.move == SpecialMove.CARTWHEEL_KICK ? Optional.of(SorcerySpecials.cartwheel(cast.toTheLeft).miss())
            : cast.move == SpecialMove.LIVER_BLOW ? Optional.of(SorcerySpecials.liverBlow(cast.toTheLeft).miss())
            : cast.move == SpecialMove.KNEE_UP ? Optional.of(SorcerySpecials.kneeMiss())
            : cast.move == SpecialMove.BACK_KICK ? Optional.of(SorcerySpecials.backKick(cast.toTheLeft).miss())
            : cast.ran ? Optional.of(SorcerySpecials.missOfTheChase())
            : cast.flipsFar ? Optional.of(SorcerySpecials.missOfTheRush()).filter(miss -> cast.part != SpecialCast.Part.MOVE)
            : cast.hopsUp ? Optional.of(SorcerySpecials.missOfTheHop())
            : cast.near == SorcerySpecials.TWO_HAND_PUSH_NEAR ? Optional.of(SorcerySpecials.missOfThePushWithOneStep())
            : cast.toTheLeft && cast.move == SpecialMove.SIDE_SWEEP ? Optional.of(SorcerySpecials.missOfTheLeftSweep())
            : cast.toTheLeft ? Optional.of(SorcerySpecials.missOfTheWayLeft())
            : SorcerySpecials.missOf(cast.move, cast.outOfARun);
    }

    static AnimationAccessor<? extends StaticAnimation> clipOf(SpecialCast cast) {
        return switch (cast.part) {
            case KICK -> SorcerySpecials.SLIDE_KICK;
            case WAVE -> SorcerySpecials.GROUND_WAVE;
            case RUSH -> SorcerySpecials.CHASE_RUSH;
            case RUN -> SorcerySpecials.DROPKICK_CHASE;
            case ANSWER -> cast.move == SpecialMove.COUNTER_BARRAGE ? SorcerySpecials.COUNTER_ANSWER : SorcerySpecials.BRACE_ANSWER_STRIKE;
            case DROP -> AirDrop.clipOf(cast);
            case DRIVES_DOWN -> SorcerySpecials.CHASE_HEADBUTT_KILL;
            case MISSED -> missOf(cast).orElseThrow().clip();
            default -> cast.air != null ? AirDrop.clipOf(cast) : cast.near != null ? cast.near
                : cast.flipsFar ? SorcerySpecials.CHASE_OFF_FAR : cast.outOfARun ? SorcerySpecials.CHASE_RUN
                : cast.toTheLeft ? SorcerySpecials.leftOf(cast.move).orElseThrow()
                : cast.hopsUp ? SorcerySpecials.CHASE_STORM_HOP
                : cast.move == SpecialMove.COUNTER_BARRAGE ? SorcerySpecials.COUNTER_STANCES.get(cast.stance) : SorcerySpecials.of(cast.move);
        };
    }

    /**
     * Server. By how many real seconds the wind-up of his last special was shorter than its clip's own clock says,
     * because it began out of a dodge or in the middle of the drop; 0 for any other clip.
     */
    public static float shorterWindUp(ServerPlayerPatch patch, SpecialAnimation clip) {
        SpecialCast cast = castOf(patch.getOriginal());
        return cast.move == null || SorcerySpecials.of(cast.move).get() != clip ? 0.0F : clip.comesEarlier(patch, cast.leavesOut);
    }

    /** Is this clip the part of his special that is under way? */
    static boolean isUnderWayWith(ServerPlayer player, SpecialAnimation clip) {
        SpecialCast cast = castOf(player);
        return cast.part != SpecialCast.Part.OVER && clipOf(cast).get() == clip;
    }

    /** Seconds this clip has played for the entity; 0 while Epic Fight still blends into it, -1 when another clip plays. */
    static float timeIn(LivingEntityPatch<?> patch, AnimationAccessor<? extends StaticAnimation> clip) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (!isPlaying(patch, clip.registryName().toString())) {
            return -1.0F;
        }
        return playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
    }

    /** Does the entity play the clip with this name, or blend into it? */
    public static boolean isPlaying(LivingEntityPatch<?> patch, String clip) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        // By name: Epic Fight may hand out more than one accessor object for one clip.
        // The server's "no clip" after the end of one has no name at all, so it is turned into text here.
        return !playing.isEnd() && String.valueOf(playing.getRealAnimation().registryName()).equals(clip);
    }

    /** What a leap has lifted him by itself does not hurt him; what he had fallen before the stomp does. What a fall on the elbow costs is known a moment later ({@link AirDrop}). */
    private static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && castOf(player).part != SpecialCast.Part.OVER) {
            double safe = AirDrop.waitsWithTheFall(player, castOf(player)) ? event.getDistance() : switch (castOf(player).move) {
                case CHASE_STOMP -> SorceryConfig.SPECIAL_STOMP_HOP.get();
                case RISING_UPPERCUT -> SorceryConfig.SPECIAL_UPPERCUT_HEIGHT.get();
                case null, default -> 0.0;
            };
            event.setDistance((float) Math.max(0.0, event.getDistance() - safe));
        }
    }

    // =====================================================================
    // A blow lands
    // =====================================================================

    /** Runs {@code strike} as this blow, with the damage of the config. Public for the server test of the damage numbers. */
    public static void during(ServerPlayerPatch patch, SpecialHit hit, Runnable strike) {
        during(patch, hit, SorceryConfig.specialDamage(hit), null, true, strike);
    }

    /**
     * Runs {@code strike} as this blow: every hit Epic Fight deals inside it has this damage and
     * these effects.
     *
     * @param damage      multiplier of a plain punch
     * @param from        where a push comes from; null = the player
     * @param givesEnergy false = the hit fills the player's pool of cursed energy with nothing
     */
    static void during(ServerPlayerPatch patch, SpecialHit hit, float damage, @Nullable Vec3 from, boolean givesEnergy, Runnable strike) {
        blow = new Blow(patch.getOriginal(), hit, damage, from, givesEnergy);
        try {
            strike.run();
        } finally {
            blow = null;
        }
    }

    /** The multiplier of the blow that is landing on him; 1 when none is. */
    static float damageOfBlow(Entity target) {
        return blow == null ? 1.0F : blow.damage() * shareOf(castOf(blow.player()), blow.hit(), target);
    }

    /** How much of this blow he gets: all of it, or less when it weakens in a crowd and somebody was there before him. */
    private static float shareOf(SpecialCast cast, SpecialHit hit, Entity target) {
        return hit.weakensInACrowd() && cast.isOneMore(target) ? SorceryConfig.crowdShare() : 1.0F;
    }

    /** Which blow is landing. */
    public static Optional<SpecialHit> hitOfBlow() {
        return Optional.ofNullable(blow).map(Blow::hit);
    }

    /**
     * The special whose blow is landing for this player; empty when no blow of his is. A wave that goes on after the clip
     * still belongs to its special. The style ladder asks: a kill by a special counts for Rhythm.
     */
    public static Optional<SpecialMove> moveOfBlow(ServerPlayer player) {
        return isStriking(player) ? Optional.ofNullable(castOf(player).move) : Optional.empty();
    }

    /** True while this player's hit that is being worked out belongs to a special move. {@code DivergentFist} asks. */
    public static boolean isStriking(ServerPlayer player) {
        return blow != null && blow.player() == player;
    }

    /** False once this special has spent its Focus, for a splash, and when the energy goes into a wave. Asked only while {@link #isStriking}. */
    public static boolean mayCarryFocus(ServerPlayer player) {
        return blow != null && blow.hit().carriesFocus() && !castOf(player).focusSpent && !castOf(player).charged;
    }

    /** False while a hit lands that fills no cursed energy: a splash, and all but one under a blow on the floor. {@code CursedEnergy} asks. */
    public static boolean mayGiveEnergy(ServerPlayer player) {
        return !isStriking(player) || blow.givesEnergy();
    }

    /**
     * The part of a full Focus the blow that is landing takes, 0 to 1, for a leap of Mahito's
     * chase; 0 for every other special, whose price follows the style ladder.
     */
    public static float focusPart(ServerPlayer player) {
        SpecialMove move = castOf(player).move;
        return isStriking(player) && move != null && move.isLeap() ? SorceryConfig.chaseLimits().focusShare() : 0.0F;
    }

    /** True while the blow that is landing is the last leap of a chase. {@code HitStop} asks: it weighs more. */
    public static boolean laysDown(ServerPlayer player) {
        return isStriking(player) && castOf(player).laysDown;
    }

    /** {@code DivergentFist} has put the energy of this special into the hit. */
    public static void focusSpent(ServerPlayer player) {
        castOf(player).focusSpent = true;
    }

    /**
     * Did this player's last special begin with energy ({@link SpecialCharge#carriesEnergy})? {@code FocusCharge} asks while
     * {@link #isStriking}, {@code FocusSignals} while it is {@link #moveRunning running}.
     */
    public static boolean beganWithEnergy(ServerPlayer player) {
        return castOf(player).withEnergy;
    }

    /**
     * May the blow of this special that is landing fill the Focus? A plain special fills like one blow, so only
     * its first blow that asks; one that carries energy fills nothing, because it was paid from the same bar.
     * {@code FocusGain} asks while {@link #isStriking}, and the answer "yes" is used up by asking.
     */
    public static boolean fillsFocusNow(ServerPlayer player) {
        SpecialCast cast = castOf(player);
        if (cast.focusSpent || cast.charged || cast.filledFocus) {
            return false;
        }
        cast.filledFocus = true;
        return true;
    }

    /** That blow took nothing or killed at once, and the Focus went back: the next one may carry it. */
    public static void focusGivenBack(ServerPlayer player) {
        castOf(player).focusSpent = false;
    }

    /** Server. The damage is known: stun or knock down, then push. A blow that took nothing does neither. */
    private static void afterHitDealt(DealDamageEvent.Post event) {
        Blow now = blow;
        if (now == null) {
            Chasing.afterOrdinaryHit(event);
            return;
        }
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch) || patch.getOriginal() != now.player()) {
            return;
        }
        float damage = event.getModifiedDamage();
        if (!(damage > 0.0F)) {
            return;
        }
        SpecialCast cast = castOf(now.player());
        if (now.hit().countsAsAHit()) {
            cast.hits++;
        }
        cast.damage += damage;
        // A blow without a move that began has no clip to ask; only a test deals one.
        cast.lastBlowDone |= cast.move != null && clipOf(cast).get() instanceof SpecialAnimation clip && clip.endsWith(now.hit());
        if (event.getTarget() == cast.pressed) {
            // The elbow has come: whatever it does to him takes the place of the hold.
            cast.pressed = null;
        }
        if (!now.hit().leavesHimAlive() && !cast.spared.isEmpty()) {
            cast.lastBlow = now.hit();
        }
        float share = shareOf(cast, now.hit(), event.getTarget());
        boolean blockBroken = goesThroughAGuard(now.hit(), event.getTarget()) && isGuardingAgainst(event.getTarget(), now.player());
        if (blockBroken) {
            blockBroken(now.player(), event.getTarget());
        }
        boolean staggers = blockBroken && now.hit().staggersWhoeverBlocks() && event.getTarget().isAlive();
        boolean falls = blockBroken && now.hit().fellsWhoeverBlocks() && event.getTarget().isAlive();
        // After the far flip the rush comes by itself, so the key gives nothing then, and the rush throws him out of reach.
        if (cast.move != null && cast.move.isLeap() && !now.hit().leadsOn() && !(cast.flipsFar && cast.part == SpecialCast.Part.MOVE)) {
            Chasing.leapLanded(now.player(), clipOf(cast).registryName(),
                staggers || ChaseRules.leavesHimStanding(cast.move) && cast.part != SpecialCast.Part.RUSH);
        }
        LandingSound.lands(cast, event.getTarget(), now.hit());
        if (now.hit().isHeavy()) {
            HeavyImpact.lands(patch, cast, event.getTarget(), now.hit(), !staggers && !falls && share == 1.0F);
        }
        if (!event.getTarget().isAlive() && !now.hit().leavesHimAlive() && !(now.hit().isHeavy() && share == 1.0F)) {
            KillingBlow.notes(now.player(), event.getTarget(), now.from() != null ? now.from() : pushesFrom(patch, cast, event.getTarget(), now.hit()),
                share * pushOf(cast, event.getTarget(), now.hit()), SorceryConfig.specialLift(now.hit()), now.hit().whenItKills());
        }
        boolean goesOnWithHim = cast.extendsTheSeries && (cast.staysInReach == null || cast.staysInReach == event.getTarget());
        if (cast.move != null && now.hit().throwsLoudly() && !staggers && !falls && !goesOnWithHim && share == 1.0F
                && clipOf(cast).get() instanceof SpecialAnimation clip) {
            LandingSound.tearsOff(cast, event.getTarget(), clip.pictureSeconds(patch));
        }
        if (goesOnWithHim) {
            Chasing.seriesGoesOn(patch, cast.nextOfTheSeries);
        }
        if (blockBroken && now.hit() == SpecialHit.DROPKICK && cast.runsAfter == null && event.getTarget().isAlive()) {
            cast.runsAfter = event.getTarget();
        }
        if (event.getTarget().isAlive()) {
            boolean heRunsAfterHim = event.getTarget() == cast.runsAfter;
            float next = heRunsAfterHim ? RunsAfter.untilTheBlow(patch)
                : cast.extendsTheSeries && !goesOnWithHim ? 0.0F : untilNextBlow(patch, cast, now.hit());
            // Before the blow's own stun, so that it lasts until the next one.
            if (now.hit() == SpecialHit.SLIDE_TOUCH || now.hit() == SpecialHit.ELBOW_STOMP || heRunsAfterHim) {
                HoldStun.halfABlow(now.player(), event.getTarget(), next);
            } else if (next > 0.0F && share == 1.0F) {
                HoldStun.goesOn(now.player(), event.getTarget(), next);
            }
            if (staggers || falls) {
                staysOnTheSpot(event.getTarget(), now.hit(), share, now.player().position());
                if (now.hit().drivesBackWhoeverBlocks()) {
                    push(event.getTarget(), SorceryConfig.SPECIAL_DROPKICK_BROKEN_PUSH.get().floatValue() / STAGGER_GLIDES, now.player().position());
                }
                if (falls && SorceryConfig.SPECIAL_HEADBUTT_BROKEN_CRACK.get() > 0.0) {
                    FloorWave.crack(now.player(), event.getTarget().position(), SorceryConfig.SPECIAL_HEADBUTT_BROKEN_CRACK.get());
                }
            } else {
                Vec3 from = now.from() != null ? now.from() : pushesFrom(patch, cast, event.getTarget(), now.hit());
                if (share < 1.0F) {
                    weakEffect(event.getTarget(), now.hit(), share, from);
                } else {
                    effect(patch, cast, event.getTarget(), now.hit(), from, next > 0.0F);
                }
            }
            if (now.hit().isHeavy()) {
                HeavyImpact.turns(patch, cast, event.getTarget(), now.hit());
            }
            if (!(next > 0.0F)) {
                HoldStun.seriesOver(event.getTarget());
            }
            if (now.hit().isHeavy()) {
                HoldStun.waitsForTheThrow(event.getTarget(), SorceryConfig.impactSeconds(now.hit()));
            }
        }
    }

    /**
     * Seconds within which the attack may hit again after this blow: the special's own next blow, the wave after it, or as long as the
     * key gives another leap of the chase. 0 after the last one.
     */
    private static float untilNextBlow(ServerPlayerPatch patch, SpecialCast cast, SpecialHit hit) {
        if (cast.move == null) {
            return 0.0F;
        }
        if (hit == SpecialHit.SLIDE_TOUCH) {
            // The kick begins in this tick. The enemy waits a little longer than until its window closes.
            SpecialAnimation kick = SorcerySpecials.SLIDE_KICK.get();
            return kick.clock(patch).after(BlowOutcome.MISSED).secondsUntil(kick.phases[0].contact);
        }
        if (hit == SpecialHit.ELBOW_STOMP) {
            return AirDrop.HOLDS;
        }
        if (!(clipOf(cast).get() instanceof SpecialAnimation clip)) {
            return 0.0F;
        }
        float time = Math.max(0.0F, timeIn(patch, clipOf(cast)));
        if (hit.leadsOn()) {
            return clip.untilNextBlow(patch, time);
        }
        if (cast.extendsTheSeries) {
            // The next ordinary hit: he stands again a while before this clip is over, and a hit begun in that time prolongs the hold.
            return clip.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, clip.getTotalTime());
        }
        if (cast.flipsFar && cast.part == SpecialCast.Part.MOVE) {
            SpecialAnimation rush = SorcerySpecials.CHASE_RUSH.get();
            return clip.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, SorcerySpecials.RUSH_BEGINS)
                + rush.clock(patch).after(BlowOutcome.MISSED).secondsUntil(rush.phases[0].contact);
        }
        if (cast.move.isLeap()) {
            // The key gives the next one until this clip is over, and after a hit he stands a while in it.
            float leap = Chasing.of(patch.getOriginal()).next() == null ? 0.0F
                : clip.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, clip.getTotalTime());
            // Whoever bounces waits for the next punch as well: it is not his turn yet.
            return hit.bounces() && !cast.laysDown ? Math.max(leap, BOUNCES_SECONDS) : leap;
        }
        if (cast.charged && cast.move == SpecialMove.GROUND_BLOW) {
            // He tears the wave out next, and whoever the blow has met is to wait for it.
            SpecialAnimation wave = SorcerySpecials.GROUND_WAVE.get();
            return clip.clock(patch).secondsBetween(time, SorcerySpecials.GROUND_BLOW_ENDS) + wave.clock(patch).secondsUntil(wave.phases[0].contact)
                + SorceryConfig.SPECIAL_CHARGED_WAVE_SECONDS.get().floatValue();
        }
        return clip.untilNextBlow(patch, time);
    }

    /**
     * Does a blow that reaches this one now only hurt him? He neither staggers nor flies, and what he does goes on: a special whose blow
     * has begun, or that has hit, until he is free again ({@link Protection}, the one rule for all of them), the Zone out of a block until
     * its blow has landed, and Todo when the blow he was braced for has come. Where nothing gets at him it does not even hurt him
     * ({@link #isUntouchable}).
     * Everything that stuns or pushes asks here ({@code combat/Stuns}, {@link #push}, Epic Fight's own events, and with them the push of
     * a slime's touch).
     */
    public static boolean cannotBeBrokenOff(LivingEntity target) {
        return target instanceof ServerPlayer player && player.isAlive()
            && (protectionOf(player) != Protection.NONE || standsFirm(player) || isInAZone(player) || ofHisOrdinaryHit(player) != Protection.NONE);
    }

    private static boolean isInAZone(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return patch != null && GuardZone.isOnItsWay(patch);
    }

    /** Server. The same rule for an ordinary hit of his fists: only while its blow is under way. Epic Fight's weapons are not asked. */
    private static Protection ofHisOrdinaryHit(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || styleInHand(patch).isEmpty()) {
            return Protection.NONE;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (playing.getAnimation().get().isLinkAnimation() || !(playing.getRealAnimation().get() instanceof AttackAnimation hit) || hit instanceof SpecialAnimation) {
            return Protection.NONE;
        }
        AttackAnimation.Phase blow = hit.getPhaseByTime(playing.getElapsedTime());
        return Protection.ofAnOrdinaryHit(playing.getElapsedTime(), blow.preDelay, blow.contact);
    }

    /**
     * Server. Does nothing get at him now: the second part of a special ({@link Untouchable}; which clip has one stands in
     * {@code registry/SorcerySpecials}), or the held picture of a blow with weight that has hit ({@link Protection})? No blow, shot, fire
     * or spell hurts him then, and nothing stuns or pushes him. Only a fall, the void and {@code /kill} do.
     */
    public static boolean isUntouchable(ServerPlayer player) {
        return protectionOf(player) == Protection.UNTOUCHABLE;
    }

    /** Server. What the special he is in gives him at this moment. Nothing in the ending of a miss, and nothing when no special plays. */
    static Protection protectionOf(ServerPlayer player) {
        SpecialCast cast = castOf(player);
        ServerPlayerPatch patch = cast.part == SpecialCast.Part.OVER || cast.part == SpecialCast.Part.MISSED ? null
            : EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || !(clipOf(cast).get() instanceof SpecialAnimation clip)) {
            return Protection.NONE;
        }
        float time = timeIn(patch, clipOf(cast));
        return Protection.at(time, clip.forProtection(patch), cast.outcome(), cast.lastBlowDone, clip.isFreeAt(patch, time),
            clip.isUntouchableAt(time, cast.forUntouchable()));
    }

    /** Has the blow he was braced for just come? It costs him its damage, but he neither staggers nor flies. */
    private static boolean standsFirm(ServerPlayer player) {
        SpecialCast cast = castOf(player);
        return cast.move == SpecialMove.BRACE_ANSWER && cast.part == SpecialCast.Part.MOVE && cast.target != null;
    }

    private static void beforeHeIsStunned(StunnedEvent event) {
        if (cannotBeBrokenOff(event.getEntityPatch().getOriginal())) {
            event.cancel();
        }
    }

    private static void beforeHeIsPushed(LivingKnockBackEvent event) {
        if (cannotBeBrokenOff(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /**
     * Server. Has a guard just stopped the blow that is landing? Epic Fight tells the attacker only "nobody was
     * hurt", the same as after a dodge, so the blocker's own answer is read here.
     */
    private static void afterAGuardDecided(TakeDamageEvent.Income event, EventContext context) {
        if (event.isCanceled() && event.getResult() == AttackResult.ResultType.BLOCKED) {
            blockedBy(event.getEntityPatch().getOriginal(), event.getDamageSource());
        }
    }

    /** The same for a plain shield. */
    private static void onShieldBlock(LivingShieldBlockEvent event) {
        if (event.getBlocked()) {
            blockedBy(event.getEntity(), event.getDamageSource());
        }
    }

    private static void blockedBy(LivingEntity blocker, DamageSource source) {
        Blow now = blow;
        if (now == null) {
            if (source.getEntity() instanceof ServerPlayer player && !DivergentFist.isStriking()) {
                Chasing.afterBlockedHit(player, source);
            }
        } else if (source.getEntity() == now.player() && now.hit().countsAsAHit()) {
            castOf(now.player()).blockers.add(blocker);
        }
    }

    /** Has he his guard or a plain shield up, and does he look at the attacker? The same question as Epic Fight's guard asks. */
    static boolean isGuardingAgainst(LivingEntity target, ServerPlayer attacker) {
        ServerPlayerPatch patch = target instanceof ServerPlayer other ? EpicFightCapabilities.getServerPlayerPatch(other) : null;
        if ((patch == null || !(patch.getHoldingSkill() instanceof GuardSkill)) && !target.isBlocking()) {
            return false;
        }
        Vec3 look = target.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();
        return attacker.position().subtract(target.position()).normalize().dot(look) > 0.0;
    }

    /** Does this blow pass a raised guard of this one? By its setting; and nobody who has been thrown up and is off his feet holds off the blow that is drawn for him there. */
    static boolean goesThroughAGuard(SpecialHit hit, Entity target) {
        return SorceryConfig.specialBreaksBlock(hit)
            || hit.throwsOutOfTheAir() && target instanceof LivingEntity struck && !struck.onGround() && Stuns.isKnockedDown(struck);
    }

    /** A blow has gone through a raised guard. Both have to notice, so it sounds and looks like Epic Fight's own broken guard. */
    private static void blockBroken(ServerPlayer player, LivingEntity target) {
        player.serverLevel().playSound(null, target, EpicFightSounds.NEUTRALIZE_MOBS.get(), target.getSoundSource(), 3.0F, 1.0F);
        EpicFightParticles.AIR_BURST.get().spawnParticleWithArgument(player.serverLevel(), target, player);
        FightLog.note(player, "The blow broke the block of " + target.getName().getString() + ".");
    }

    /**
     * His block broke under a blow that throws everybody else: the guard goes down, and he falls over or staggers where he
     * stands ({@link SpecialHit#fellsWhoeverBlocks}, {@link SpecialHit#staggersWhoeverBlocks}). Nothing here pushes him. Public
     * for the GameTests, whose stand-in players cannot be hit.
     */
    public static void staysOnTheSpot(LivingEntity target, SpecialHit hit) {
        staysOnTheSpot(target, hit, 1.0F, null);
    }

    /**
     * @param share of the time he staggers, see {@link #shareOf}
     * @param from  where the blow comes from; null when nobody asks
     */
    private static void staysOnTheSpot(LivingEntity target, SpecialHit hit, float share, @Nullable Vec3 from) {
        target.stopUsingItem();
        if (target instanceof ServerPlayer player && EpicFightCapabilities.getServerPlayerPatch(player) instanceof ServerPlayerPatch patch
                && patch.getHoldingSkill() instanceof GuardSkill guard) {
            // As Epic Fight itself ends a skill that is held; the player's own client is told, or it would go on holding.
            patch.getSkillContainerFor(guard).ifPresent(slot -> {
                guard.cancelOnServer(slot, null);
                EpicFightNetworkManager.sendToPlayer(SPSkillFeedback.expired(slot.getSlot()), player);
            });
            patch.resetHolding();
        }
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        if (patch != null && !Stuns.isKnockedDown(target) && patch.getStunShield() <= 0.0F) {
            if (hit.fellsWhoeverBlocks()) {
                fallsOver(target, hit);
            } else if (hit.meetsTheBack() && hasHisBackTo(target, from)) {
                Stuns.archTheBack(target, SorceryConfig.brokenBlockSeconds(hit) * share);
            } else {
                staggersFor(target, SorceryConfig.brokenBlockSeconds(hit) * share);
            }
        }
    }

    /** Does his chest look away from this place? */
    private static boolean hasHisBackTo(LivingEntity target, @Nullable Vec3 place) {
        return place != null && target.position().subtract(place).dot(SpecialPaths.ahead(target.yBodyRot)) > 0.0;
    }

    /** Thrown down again as soon as he is up, he would never get to strike: then he only staggers. */
    private static void fallsOver(LivingEntity target, SpecialHit hit) {
        if (HoldStun.mayBeThrown(target)) {
            Stuns.knockDown(target, HeavyImpact.fallAfter(hit));
        } else {
            Stuns.stagger(target, SpecialHit.STAGGER_SECONDS);
        }
    }

    /**
     * What a blow does to its target. The stun comes first, because it stops the target where it
     * stands. Someone who cannot be stunned is only pushed, and someone who lies already stays down.
     *
     * @param moreFollows the attack may hit him again: he must not fly out of its reach
     */
    private static void effect(ServerPlayerPatch player, SpecialCast cast, LivingEntity target, SpecialHit hit, Vec3 from, boolean moreFollows) {
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        if (patch == null) {
            return; // Epic Fight does not animate this kind of entity.
        }
        if (hit.throwsOutOfTheAir() && Stuns.isKnockedDown(target) && !target.onGround()) {
            Stuns.knockDown(target, HeavyImpact.fallAfter(hit)); // He has not been up since the throw before: it only goes on, further away.
        } else if (!Stuns.isKnockedDown(target) && patch.getStunShield() <= 0.0F) {
            if (hit == SpecialHit.ELBOW_STOMP) {
                AirDrop.pressesDown(cast, target);
            } else if (hit.leavesHimStanding()) {
                Stuns.whip(target, SorceryConfig.impactSeconds(hit) + hit.stunSeconds(), HeavyImpact.standsAfter(hit));
            } else if (hit.stunsLonger()) {
                // To the player's left it is his own right, because he looks at the player.
                Stuns.whip(target, SorceryConfig.SPECIAL_POWERHOUSE_STUN_SECONDS.get().floatValue(),
                    !cast.extendsTheSeries || target != cast.staysInReach ? SorceryStyleHits.SHAKEN
                        : cast.toTheLeft ? SorceryStyleHits.WHIRLED_TO_HIS_RIGHT : SorceryStyleHits.WHIRLED_TO_HIS_LEFT);
            } else if (cast.extendsTheSeries) {
                Stuns.staggerNear(target, SpecialHit.STAGGER_SECONDS);
            } else if (hit.throwsToHisSide() && HoldStun.mayBeThrown(target)) {
                // To the player's right it is his own left, because he looks at the player.
                Stuns.kickOver(target, cast.toTheLeft);
            } else if (hit.knocksDown() || cast.laysDown && !hit.leadsOn()) {
                fallsOver(target, hit);
            } else if (hit.bendsOver()) {
                Stuns.bendOver(target, hit.stunSeconds());
            } else if (hit.meetsTheBack() && hasHisBackTo(target, from)) {
                Stuns.archTheBack(target, hit.stunSeconds());
            } else if (hit.bounces()) {
                Stuns.bounce(target, BOUNCES_SECONDS);
            } else if (hit.stopsWhereThePushEnds() || (cast.flipsFar || hit.leadsOn()) && hit.staggers()) {
                // What follows is drawn for somebody who is still about there.
                Stuns.staggerNear(target, hit.stunSeconds());
            } else if (hit.staggers()) {
                Stuns.stagger(target, hit.stunSeconds());
            } else if (Stuns.apply(target, hit.stunSeconds())) {
                if (hit == SpecialHit.CRASH_RAM) {
                    cast.carried.add(target);
                    return; // He goes along on the forearms first; the push comes when they open.
                }
            } else if (hit == SpecialHit.SLIDE_TOUCH) {
                return; // Pushed away and not held, he would stand too far off for the kick.
            }
        } else if (hit == SpecialHit.SLIDE_TOUCH) {
            return;
        }
        if (cast.extendsTheSeries && target == cast.staysInReach) {
            float faces = TurnRound.facesThen(player);
            pushNear(target, SpecialAims.asideToTheNextHit(cast, target, faces), from);
            if (!(target instanceof Player)) {
                // The next hit is to meet his front.
                target.lookAt(EntityAnchorArgument.Anchor.FEET, target.position().subtract(SpecialPaths.ahead(faces)));
            }
            return;
        }
        if (!hit.isHeavy()) {
            throwAway(target, patch, hit, pushOf(cast, target, hit), from, moreFollows);
        }
        if (hit.sweepsAside() && !(target instanceof Player) && Stuns.hasAHumansBody(target)) {
            // The arm whirls him round. The stagger is drawn backwards, so he looks against the way he goes, or he would glide sideways.
            target.lookAt(EntityAnchorArgument.Anchor.FEET, from);
        }
        if (hit.stunsAtAWall()) {
            cast.sentAway.add(new AgainstTheWall(target, from, Math.round(SorceryConfig.SPECIAL_SHOVE_WALL_WITHIN_SECONDS.get().floatValue() * 20.0F)));
        }
    }

    /** One more in the crowd ({@link #shareOf}): he keeps his feet, and stagger and push are as much smaller as the damage. */
    private static void weakEffect(LivingEntity target, SpecialHit hit, float share, Vec3 from) {
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        if (patch != null && !Stuns.isKnockedDown(target) && patch.getStunShield() <= 0.0F) {
            staggersFor(target, share * (hit.knocksDown() ? SpecialHit.STAGGER_SECONDS : hit.stunSeconds()));
        }
        push(target, share * SorceryConfig.specialPush(hit), from);
    }

    /** The clip of the stagger cannot be shorter than it is drawn; a shorter one is Epic Fight's flinch. */
    private static void staggersFor(LivingEntity target, float seconds) {
        if (seconds < SpecialHit.STAGGER_SECONDS) {
            Stuns.apply(target, seconds);
        } else {
            Stuns.stagger(target, seconds);
        }
    }

    /** Blocks this blow sends him away. The sweep that leaves one near him sends all the others further, so that one sees at a glance who is still his. */
    private static float pushOf(SpecialCast cast, LivingEntity target, SpecialHit hit) {
        return hit.sweepsAside() && cast.staysInReach != null && target != cast.staysInReach
            ? SorceryConfig.SPECIAL_SWEEP_OTHERS_PUSH.get().floatValue() : SorceryConfig.specialPush(hit);
    }

    /**
     * The push of a blow, and its way up for the few that have one.
     *
     * @param blocks    as in {@link #push}
     * @param staysNear as in {@link #pushNear}
     */
    static void throwAway(LivingEntity target, HurtableEntityPatch<?> patch, SpecialHit hit, float blocks, Vec3 from, boolean staysNear) {
        // A push is measured over the floor, which takes most of it at once. In the air nothing does.
        push(target, blocks * (hit.throwsOutOfTheAir() && HeavyImpact.isInTheAir(target) ? PUSH_IN_THE_AIR : 1.0F), from, staysNear);
        // Weight and resistance count for the way up as Epic Fight counts them for the way back.
        double lift = FightingStyleRules.liftSpeed(SorceryConfig.specialLift(hit), target.getGravity())
            * Math.min(1.0, FightingStyleRules.REFERENCE_WEIGHT / patch.getWeight())
            * (1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (lift > 0.0) {
            target.setDeltaMovement(target.getDeltaMovement().with(Direction.Axis.Y, Math.max(lift, target.getDeltaMovement().y)));
            target.hurtMarked = true;
        }
    }

    /** Where a push of this blow comes from. One to the side goes by the way the player will face ({@link TurnRound}), wherever the target stands or looks. */
    private static Vec3 pushesFrom(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit) {
        if (hit.sweepsAside()) {
            return target.position().subtract(SpecialPaths.ahead(TurnRound.facesThen(patch) + (cast.toTheLeft ? -90.0F : 90.0F)));
        }
        if (!hit.throwsToTheRight()) {
            return patch.getOriginal().position();
        }
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        // It is the rush, and that one goes back too: he is about to stand behind the enemy.
        Vec3 goes = right.subtract(ahead.scale(RUSH_GOES_BACK));
        return target.position().subtract(goes);
    }

    /** Slides somebody away from a place, as many blocks as a target of a zombie's weight goes; a lighter one a little further ({@link Pushes}). */
    public static void push(LivingEntity target, float blocks, Vec3 from) {
        push(target, blocks, from, false);
    }

    /**
     * The same for a blow after which the attack goes on: whoever is lighter than a zombie goes no further than one, or the next blow
     * would meet nobody.
     */
    static void pushNear(LivingEntity target, float blocks, Vec3 from) {
        push(target, blocks, from, true);
    }

    private static void push(LivingEntity target, float blocks, Vec3 from, boolean staysNear) {
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        if (patch == null || cannotBeBrokenOff(target)) {
            return;
        }
        float strength = staysNear ? Pushes.strengthNear(patch, blocks) : Pushes.strength(patch, blocks);
        if (strength > 0.0F) {
            patch.knockBackEntity(from, strength);
        }
    }

    // =====================================================================
    // The short block of Return Blow and Guard Crash, and Todo's stand
    // =====================================================================

    /**
     * Server. A blow is about to reach a player. While the forearms are up it is stopped, if it
     * comes from the front and Epic Fight's guard could stop it too. It costs nothing: the
     * player has given up moving and dodging for it. In the second part of a special nothing hurts him at all. When Todo stands braced, the first such blow goes through and
     * is answered in the next tick.
     */
    private static void beforeDamageTaken(TakeDamageEvent.Income event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = castOf(player);
        DamageSource source = event.getDamageSource();
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypeTags.IS_FALL) && isUntouchable(player)) {
            event.cancel();
            event.setResult(AttackResult.ResultType.MISSED);
            return;
        }
        if (isBraced(patch) && !event.isCanceled()) {
            cast.target = ForearmBlock.couldStop(patch, event);
            return;
        }
        if (cast.move == SpecialMove.COUNTER_BARRAGE && cast.part != SpecialCast.Part.OVER) {
            Counter.isStruckAt(patch, cast, event);
            return;
        }
        if (!shortBlockUp(patch)) {
            return;
        }
        LivingEntity attacker = ForearmBlock.stop(patch, event);
        if (attacker == null) {
            return;
        }
        FightLog.add(player, cast.move.words() + " blocked " + attacker.getName().getString(),
            "Stopped with the raised forearms, at no cost.");
    }

    /** Server. True while he stands braced and nobody has struck him yet. */
    private static boolean isBraced(ServerPlayerPatch patch) {
        SpecialCast cast = castOf(patch.getOriginal());
        return cast.move == SpecialMove.BRACE_ANSWER && cast.part == SpecialCast.Part.MOVE && cast.target == null
            && SorcerySpecials.BRACE.get().isBracedAt(timeIn(patch, SorcerySpecials.BRACE));
    }

    /** Server. True while a special of this player holds the forearms up. */
    private static boolean shortBlockUp(ServerPlayerPatch patch) {
        SpecialCast cast = castOf(patch.getOriginal());
        return cast.part == SpecialCast.Part.MOVE && cast.move.blocksAt(timeIn(patch, SorcerySpecials.of(cast.move)));
    }

    // =====================================================================
    // The test panel
    // =====================================================================

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || SorceryPlayers.fightingStyleInUse(player).isEmpty()) {
            return;
        }
        SpecialCast cast = castOf(player);
        panel.section("Special moves")
            .row("The key gives now", moveNow(patch).map(SpecialMove::words).orElse("nothing"))
            .row("Has to wait", SpecialCooldowns.of(player).isEmpty() ? "none" : SpecialCooldowns.of(player).stream()
                .map(one -> String.format(Locale.ROOT, "%s %.0f of %.0f s", one.move().words(), one.secondsLeft(player.level().getGameTime(), 0.0F), one.seconds()))
                .collect(Collectors.joining(", ")))
            .row("It may start now", !mayFollow(patch) ? "no, this move plays out first" : StyleDefense.takesTheSpecialKey(patch) ? "no, the key is Zone or counter" : "yes")
            .row("Last special", cast.move == null ? "none yet" : cast.move.words()
                + (cast.part == SpecialCast.Part.OVER ? "" : ", " + cast.part.name().toLowerCase(Locale.ROOT)))
            .row("It came to", cast.move == null ? "none yet"
                : player.getData(SorceryAttachments.SPECIAL_OUTCOME).name().toLowerCase(Locale.ROOT))
            .row("Its hits", cast.move == null ? "none yet"
                : String.format(Locale.ROOT, "%d, %.1f damage%s", cast.hits, cast.damage, cast.focusSpent ? ", with Focus" : ""));
        if (SorceryPlayers.fightingStyleInUse(player).filter(ChaseRules::chases).isPresent()) {
            panel.row("Chase", Chasing.words(player));
        }
    }
}
