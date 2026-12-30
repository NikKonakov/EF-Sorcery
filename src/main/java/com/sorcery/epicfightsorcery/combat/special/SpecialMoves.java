package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.flash.FlashImpact;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlow;
import com.sorcery.epicfightsorcery.combat.rules.Stamina;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.BracedSpecials;
import com.sorcery.epicfightsorcery.registry.FoldingSpecials;
import com.sorcery.epicfightsorcery.registry.PlainSpecials;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The special moves in the running game (build plan, block 3). {@link SpecialRules} decides, {@link SpecialPress} asks it
 * for the player as he is now, {@code registry/SorcerySpecials} holds the clips and their moments, {@link StyleSpecialSkill}
 * brings the key press, and this class runs the move on the server:
 * <ol>
 *   <li>{@link #start}: the first clip begins.</li>
 *   <li>{@link #tick}: some moves have a second clip that depends on what happened: the slide's
 *       kick, the elbow after the jump onto an enemy, the run after a dropkick that has broken a block, the new part of a special with Focus, the ending of a move that met nobody.</li>
 *   <li>{@link SpecialBlows#during} and {@link SpecialBlows#afterHitDealt}: a blow lands and does to the enemy what its
 *       {@link SpecialHit} says ({@link SpecialEffects}).</li>
 *   <li>{@link #tellOutcome}: hit, blocked or missed. How long the player stands open after the move depends
 *       on it ({@code combat/fist/PhaseClock}), and his own client has to know.</li>
 *   <li>{@link SpecialProtection#beforeDamageTaken}: the two moves with raised forearms stop a blow from the front, and the Powerhouse, braced, takes one
 *       and answers it.</li>
 * </ol>
 * The energy of the Focus is not dealt here: {@code combat/divergent/DivergentFist} asks
 * {@link SpecialBlows#isStriking} and gives a special one impact, about a second after the blow, unless its
 * strengthened form carries the energy ({@link Strengthened}).
 */
public final class SpecialMoves {
    private SpecialMoves() {}

    /** How far ahead somebody may stand for the long rush, when the push-off has left nobody to go back to. */
    private static final double RUSH_LOOKS = 11.0;
    /** They go on with the series with Focus too. With it every other special throws him, unless its form keeps him near. */
    private static final Set<SpecialMove> STAYS_AN_EXTENDER = EnumSet.of(SpecialMove.RETURN_BLOW, SpecialMove.LIVER_BLOW, SpecialMove.KNEE_UP);
    /** Seconds after the picture out of which the rush is drawn in which it still fits, and the blending when it begins later. */
    private static final float RUSH_NEEDS_NO_BLEND = 0.06F;
    private static final float RUSH_BLENDS = 0.10F;
    /** Whoever blocks the cartwheel is shoved aside with his guard up, by this part of the throw. */
    private static final float SHOVES_A_GUARD = 0.4F;

    /** A series of blows after a short block begins at whoever is so many blocks away: its first step goes that far. */
    private static final double SOMEBODY_IS_NEAR = 3.5;

    /** Whoever was held for a blow that the player has broken off can act after so many seconds, and never later than the player himself. */
    private static final float BROKEN_OFF_LETS_GO = 0.3F;

    /** Epic Fight runs listeners with a higher number first; its guard, and ours, listen at 1 and 0. */
    private static final int AFTER_EVERY_GUARD = -100;

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(SpecialMoves::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SpecialMoves::onFall);
        NeoForge.EVENT_BUS.addListener(SpecialMoves::onLogout);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerEvent(SpecialProtection::beforeDamageTaken);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerContextAwareEvent(
            SpecialBlows::afterAGuardDecided, "epicfight_sorcery:special_blocked", AFTER_EVERY_GUARD);
        NeoForge.EVENT_BUS.addListener(SpecialBlows::onShieldBlock);
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(SpecialBlows::afterHitDealt);
        EpicFightEventHooks.Entity.ON_STUNNED.registerEvent(SpecialProtection::beforeHeIsStunned);
        NeoForge.EVENT_BUS.addListener(SpecialProtection::beforeHeIsPushed);
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(SpecialPress::forgetsAPressForNothing);
        Chasing.init();
        SpecialCooldowns.init();
        LastBlowKills.init();
        BlackFlash.init();
        FlashCheck.init();
        Strengthened.init();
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
            if (whose.getData(SorceryAttachments.SPECIAL_FLASH_IMPACT).seconds() != payload.flashSeconds()) {
                whose.setData(SorceryAttachments.SPECIAL_FLASH_IMPACT, new FlashImpact(payload.flashSeconds(), timeInHisSpecial(whose)));
            }
        }
    }

    /** The moment of the special that plays on this client; 0 while he blends into it. */
    private static float timeInHisSpecial(Entity whose) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(whose, LivingEntityPatch.class);
        AnimationPlayer playing = patch == null ? null : patch.getAnimator().getPlayerFor(null);
        return playing != null && playing.getAnimation().get() instanceof SpecialAnimation ? playing.getElapsedTime() : 0.0F;
    }

    /** Server. What the special has come to, for this side's clock and for everybody who sees the player. */
    static void tellOutcome(ServerPlayer player, BlowOutcome outcome) {
        FlashImpact flash = castOf(player).flashImpact;
        if (player.getData(SorceryAttachments.SPECIAL_OUTCOME) != outcome || !player.getData(SorceryAttachments.SPECIAL_FLASH_IMPACT).equals(flash)) {
            player.setData(SorceryAttachments.SPECIAL_OUTCOME, outcome);
            player.setData(SorceryAttachments.SPECIAL_FLASH_IMPACT, flash);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new OutcomePayload(player.getId(), outcome, Math.round(flash.seconds() * 1000.0F)));
        }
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
        float seconds = SorceryConfig.SPECIAL.finalBlowFeintSeconds.get().floatValue();
        ServerPlayer player = patch.getOriginal();
        castOf(player).part = SpecialCast.Part.OVER;
        WindUpSound.stop(player, castOf(player));
        FlashCheck.isOver(player, castOf(player));
        patch.playAnimationSynchronized(seconds > 0.0F ? SorcerySpecials.FINAL_BLOW_FEINT : Animations.BIPED_IDLE, 0.0F);
        // Else a wind-up and a block would hold an enemy for two seconds.
        HoldStun.attackBrokenOff(player, seconds > 0.0F ? Math.min(seconds, BROKEN_OFF_LETS_GO) : BROKEN_OFF_LETS_GO);
        FightLog.note(player, "The block key broke the special off.");
    }

    /** Server. Begins the move that fits. Nothing happens when there is none. */
    static void start(ServerPlayerPatch patch, ChaseRules.Held pressed) {
        ChaseRules.Held held = AnswerStance.keyThatCounts(patch.getOriginal(), pressed);
        SideAfterDodge.Aim aim = SideAfterDodge.of(patch, held).orElse(null);
        SpecialPress.moveNow(patch, held).filter(move -> !WaitsForTheFocus.begins(patch, move, held))
            .ifPresent(move -> paysAndStarts(patch, move, aim == null ? held == ChaseRules.Held.LEFT : aim.toTheLeft(), aim));
    }

    /** Server. The move that has waited for the Focus begins, whatever the key would give by now. */
    static void startAfterTheWait(ServerPlayerPatch patch, SpecialMove move, ChaseRules.Held held) {
        paysAndStarts(patch, move, held == ChaseRules.Held.LEFT, null);
    }

    private static void paysAndStarts(ServerPlayerPatch patch, SpecialMove move, boolean toTheLeft, @Nullable SideAfterDodge.Aim afterADodge) {
        float before = patch.getStamina();
        if (paysFor(patch, move)) {
            float paid = before - patch.getStamina();
            start(patch, move, toTheLeft, afterADodge);
            castOf(patch.getOriginal()).staminaPaid = paid;
        }
    }

    /** Server. The Focus has come into a special that began without it: now that pays, and the stamina comes back. */
    static void focusPaysAfterAll(ServerPlayer player, SpecialCast cast) {
        Stamina.give(player, cast.staminaPaid);
        cast.staminaPaid = 0.0F;
    }

    /** Server. Takes the stamina through Epic Fight, so that what others say about the price of a skill counts here too. */
    private static boolean paysFor(ServerPlayerPatch patch, SpecialMove move) {
        float price = SpecialPress.staminaFor(patch, move);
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
    private static void start(ServerPlayerPatch patch, SpecialMove asked, boolean toTheLeft, @Nullable SideAfterDodge.Aim afterADodge) {
        ServerPlayer player = patch.getOriginal();
        // From here on it waits, whatever becomes of it: a hit, a block, a miss, or a blow that breaks it off.
        SpecialCooldowns.begins(player, asked);
        SpecialMove move = Strengthened.becomes(player, asked);
        TornApart.finishes(player, castOf(player));
        SpecialCast cast = new SpecialCast(move, SpecialCast.Part.MOVE);
        cast.waves.addAll(castOf(player).waves);
        cast.sentAway.addAll(castOf(player).sentAway);
        cast.outOfARun = move == SpecialMove.CHASE_START && SpecialPress.situation(patch) == SpecialRules.Situation.RUNNING;
        cast.hopsUp = move == SpecialMove.CHASE_STORM && player.onGround();
        cast.near = nearClip(patch, cast).orElse(null);
        float needed = SpecialCharge.needed(player, move);
        // A special asks for energy when it begins: its picture has to be true from the start.
        asksForTheFocus(player, cast);
        if (move == SpecialMove.ELBOW_DROP) {
            AirDrop.begins(player, cast);
        }
        Strengthened.begins(patch, cast);
        Optional<Entity> striker = move.isLeap() ? Chasing.strikerOf(player) : Optional.empty();
        if (move.isLeap()) {
            joinsTheChase(player, cast);
            cast.flipsFar = Chasing.rushFollows(player, move, cast.withEnergy, cast.laysDown);
        }
        // With energy the others throw him: that is the blow that ends a series.
        cast.mayExtend = Chasing.of(player).mayExtend(move);
        cast.extendsTheSeries = (!cast.withEnergy || STAYS_AN_EXTENDER.contains(move) || Strengthened.keepsThemNear(cast)) && cast.mayExtend;
        cast.nextOfTheSeries = SpecialCard.of(move).nextInTheSeries();
        boolean afterAHit = Chasing.of(player).followsAHit();
        if (!move.isLeap()) {
            Chasing.followUpBegins(player);
        }
        cast.toTheLeft = toTheLeft && SpecialClips.leftOf(move).isPresent();
        if (afterADodge != null) {
            cast.near = SpecialClips.afterADodge(move, cast.toTheLeft).orElse(cast.near);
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
            // With nobody in front of him there is nobody to go on with, unless this sweep brings them there.
            cast.extendsTheSeries = cast.staysInReach != null || Strengthened.keepsThemNear(cast);
        }
        if (move == SpecialMove.ELBOW_DROP) {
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
        // Whom the move itself was meant for comes before whoever he has just dodged.
        Optional.<Entity>ofNullable(cast.turnsTo).or(() -> striker).ifPresent(enemy -> patch.setModelYRot(SpecialPaths.yawTo(player, enemy), true));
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
        if (move != SpecialMove.SLIDE || cast.part == SpecialCast.Part.NEW) {
            // As after Epic Fight's own sprint attack. A slide goes on as a run when it meets nobody.
            player.setSprinting(false);
        }
        patch.resetSprintTickCount();
        // The list still holds whom the last punch hit until this clip's own first strike begins.
        patch.removeHurtEntities();
        FightLog.note(player, "Special move: " + move.id() + (cast.withEnergy ? ", with energy." : "."));
        if (cast.focusComesIn != SpecialCast.NOT_CALLED) {
            FightLog.note(player, "The Focus is on its way.");
        } else if (!cast.withEnergy && FocusCharge.asksEnergy(player)) {
            FightLog.note(player, SpecialCharge.whyPlain(player));
            // Without its energy most are no Black Flash either, so with a full gauge he has to hear of it all the more.
            cast.saidTooLittle = !Strengthened.leavesItToTheBlackFlash(player, cast) && SpecialCharge.tellsOfTooLittle(player, needed, 0.0F);
        } else if (move == SpecialMove.CHASE_OFF && cast.withEnergy && !cast.flipsFar && !cast.laysDown) {
            FightLog.note(player, "The long rush will not follow: it needs the Focus of two leaps.");
            cast.saidTooLittle = SpecialCharge.tellsOfTooLittle(player, SpecialCharge.ofTheNewPart(player, SpecialMove.CHASE_OFF, false), 0.0F);
        }
    }

    /**
     * The move that runs ends here, and this one follows by itself, at this enemy: the second blow of a strengthened special that is a move of its own.
     * It is paid, and it starts no cooldown. Out of the same move it goes on with the series as that one does.
     *
     * @param from seconds of its clip that are left out
     */
    static void goesOnAs(ServerPlayerPatch patch, SpecialMove move, LivingEntity enemy, float from, StrengthenedForm form) {
        SpecialCast before = castOf(patch.getOriginal());
        SpecialCast cast = after(before, move);
        cast.withEnergy = true;
        cast.energyCameAfterTheBlow = before.energyCameAfterTheBlow;
        cast.focusSpent = true;
        cast.form = form;
        cast.target = enemy;
        cast.isForHimAlone = true;
        cast.toTheLeft = before.toTheLeft && SpecialClips.leftOf(move).isPresent();
        cast.extendsTheSeries = move == before.move && before.extendsTheSeries;
        cast.leavesOut = from;
        follows(patch, before, cast, enemy);
    }

    /**
     * The stance that runs has caught a blow, and this move is the answer: from here on it is that move and nothing else, with its blows for whoever they
     * meet, its form with Focus and its kills. Its rest began with the stance.
     *
     * @param clip     the clip of that move that goes on where the stance has ended; it says itself how much of the drawing it leaves out
     * @param attacker whose blow it was
     */
    static void answersWith(ServerPlayerPatch patch, SpecialMove move, AnimationAccessor<SpecialAnimation> clip, LivingEntity attacker) {
        ServerPlayer player = patch.getOriginal();
        SpecialCast before = castOf(player);
        SpecialCast cast = after(before, move);
        cast.answersACaughtBlow = true;
        cast.near = clip;
        cast.leavesOut = clip.get().leavesOut();
        // The energy key counts from before the stance, and from while he waited.
        cast.askedInTime = before.askedInTime;
        cast.withEnergy = before.withEnergy && SpecialCharge.couldCarryEnergy(player, move, 0.0F);
        if (!cast.withEnergy) {
            asksForTheFocus(player, cast);
        }
        Strengthened.begins(patch, cast);
        cast.somebodyThere = SpecialPaths.whoIsAhead(player, SpecialPaths.yawTo(player, attacker), SOMEBODY_IS_NEAR).isPresent();
        follows(patch, before, cast, attacker);
    }

    /** The energy key is on, he has the step for it and the Focus holds the price: it is there for this move, or on its way to it. */
    private static void asksForTheFocus(ServerPlayer player, SpecialCast cast) {
        cast.calledAfterTheHit = cast.move.isLeap() && WhenFocusCounts.isCalledAfterTheHit(player, castOf(player));
        boolean called = SpecialCharge.carriesEnergy(player, cast.move);
        int comesIn = FocusCharge.ticksUntilTheFocusComes(player);
        cast.withEnergy = called && comesIn == 0;
        cast.askedInTime = called;
        // Its first tick counts already.
        cast.focusComesIn = called && comesIn > 0 ? comesIn - 1 : SpecialCast.NOT_CALLED;
    }

    /** What a move that follows by itself takes over from the one before. */
    private static SpecialCast after(SpecialCast before, SpecialMove move) {
        SpecialCast cast = new SpecialCast(move, SpecialCast.Part.MOVE);
        cast.waves.addAll(before.waves);
        cast.sentAway.addAll(before.sentAway);
        cast.torn.addAll(before.torn);
        cast.nextOfTheSeries = before.nextOfTheSeries;
        cast.focusGoesInHeard = before.focusGoesInHeard;
        cast.focusLandsHeard = before.focusLandsHeard;
        return cast;
    }

    /** It takes the place of the one before, turned to this enemy. */
    private static void follows(ServerPlayerPatch patch, SpecialCast before, SpecialCast cast, LivingEntity enemy) {
        ServerPlayer player = patch.getOriginal();
        HeavyImpact.throwThem(patch, before);
        WindUpSound.stop(player, before);
        FlashCheck.isOver(player, before);
        cast.tookOff = player.position();
        player.setData(SorceryAttachments.SPECIAL_CAST, cast);
        tellOutcome(player, BlowOutcome.MISSED);
        patch.playAnimationSynchronized(clipOf(cast), -cast.leavesOut);
        patch.setModelYRot(SpecialPaths.yawTo(player, enemy), true);
        patch.removeHurtEntities();
        FightLog.note(player, "Special move: " + cast.move.id() + " follows by itself.");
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
        if (isUnderWay(player) || Chasing.isOpen(player) || WaitsForTheFocus.is(player)) {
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
        WaitsForTheFocus.tick(patch);
        SpecialCast cast = castOf(player);
        Chasing.tick(patch);
        LastBlowKills.takesTheOthers(patch, cast);
        TornApart.tick(patch, cast);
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
            if (cast.air != null) {
                AirDrop.letsGo(cast);
                AirDrop.paysForTheFall(player, cast);
            }
            Strengthened.isOver(player, cast);
            cast.part = SpecialCast.Part.OVER;
            LeapsGoOn.isOver(player, cast);
            WindUpSound.stop(player, cast);
            FlashCheck.isOver(player, cast);
            return;
        }
        WindUpSound.tick(patch, cast, clipOf(cast).get(), time);
        ComesDownSound.tick(patch, cast, clipOf(cast).get(), time);
        FlashCheck.tick(patch, cast, time);
        // Epic Fight empties this list when the next strike of the clip begins, so it is read every tick.
        List<LivingEntity> hit = patch.getCurrentlyActuallyHitEntities();
        boolean blockedOnlyNow = !cast.touched && !cast.blockers.isEmpty();
        // Epic Fight's list holds whom the splash of the axe kick has reached too.
        cast.touched |= (cast.move == SpecialMove.AXE_KICK ? cast.hits > 0 : !hit.isEmpty()) || !cast.blockers.isEmpty();
        if (cast.outcome() == BlowOutcome.BLOCKED && blockedOnlyNow && cast.move == SpecialMove.GUARD_CRASH) {
            Ramming.pushBack(patch, cast.blockers);
        } else if (cast.outcome() == BlowOutcome.BLOCKED && blockedOnlyNow && cast.move == SpecialMove.CARTWHEEL_KICK) {
            for (LivingEntity blocker : cast.blockers) {
                SpecialEffects.push(blocker, SorceryConfig.SPECIAL.push(SpecialHit.CARTWHEEL_KICK) * SHOVES_A_GUARD,
                    blocker.position().subtract(HeavyImpact.wayOf(patch, cast, blocker, SpecialHit.CARTWHEEL_KICK)));
            }
        }

        if (cast.move == SpecialMove.BRACE_ANSWER && cast.part == SpecialCast.Part.MOVE) {
            // No blow yet, so there is nothing to miss.
            if (cast.target == null) {
                Strengthened.tick(patch, cast, time);
            } else if (player.isAlive()) {
                beginAnswer(patch, cast, cast.target);
            }
            return;
        }
        if (cast.move == SpecialMove.ANSWER_STANCE) {
            Strengthened.tick(patch, cast, time);
            AnswerStance.tick(patch, cast, time);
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
        // Whoever was touched gets the kick. Only somebody who blocks stops the slide: no kick, and he sits
        // there in front of him. Whoever has died in that moment, of something else, he leaves behind and slides on.
        Optional<LivingEntity> kicked = cast.part == SpecialCast.Part.MOVE && cast.move == SpecialMove.SLIDE && cast.blockers.isEmpty()
            ? hit.stream().filter(LivingEntity::isAlive).findFirst() : Optional.empty();
        if (kicked.isPresent()) {
            cast.target = kicked.get();
            cast.next(SpecialCast.Part.KICK);
            patch.playAnimationSynchronized(SorcerySpecials.SLIDE_KICK, 0.0F);
            FightLog.note(player, "The slide touched " + cast.target.getName().getString() + ": the kick follows.");
        } else if (cast.part == SpecialCast.Part.MOVE && !cast.carried.isEmpty()) {
            if (time < PlainSpecials.CRASH_THROWS) {
                Ramming.carry(patch, cast);
            } else {
                Ramming.throwAhead(patch, cast);
            }
        } else if (cast.part == SpecialCast.Part.MOVE && cast.flipsFar && cast.touched && !cast.rushAsked && time >= rushBegins(cast) - 0.001F) {
            cast.rushAsked = true;
            LivingEntity enemy = whomToRushAt(patch, cast, hit);
            if (enemy != null && StrengthenedForm.price(player, cast) > 0.0F) {
                beginRush(patch, cast, enemy, time);
            } else if (enemy != null) {
                SpecialCharge.tellsOfTooLittle(player, SpecialCharge.needed(player, cast), 0.0F);
            }
        } else if (jumpsOnSomebody) {
            AirDrop.jumps(patch, cast, time);
        } else if (cast.part == SpecialCast.Part.MOVE && cast.runsAfter != null && time >= BracedSpecials.CHASE_FOLLOWS - 0.001F) {
            RunsAfter.begins(patch, cast);
        } else if ((cast.part == SpecialCast.Part.MOVE || cast.part == SpecialCast.Part.RUSH || cast.part == SpecialCast.Part.RUN
                || cast.part == SpecialCast.Part.ANSWER || cast.part == SpecialCast.Part.DROP) && !cast.touched) {
            missOf(cast).filter(miss -> time >= miss.from() - 0.001F && !Strengthened.goesOnAfterAMiss(player, cast)).ifPresent(miss -> {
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
        notesAMissWithoutAClip(player, cast, time);
        tellOutcome(player, cast.outcome());
        Strengthened.tick(patch, cast, time);
        if (cast.air != null && !jumpsOnSomebody && (cast.part == SpecialCast.Part.MISSED || time >= BracedSpecials.ELBOW_DROP_ENDS - 0.001F)) {
            AirDrop.letsGo(cast);
            AirDrop.paysForTheFall(player, cast);
        }
        HeavyImpact.holdInTheAir(cast);
        HeavyImpact.holdTheDead(patch.getOriginal(), cast);
        if (cast.flash != null) {
            HeavyImpact.throwTheOthers(patch, cast);
        }
        // After the outcome is known: only then does the clip's clock know of the impact.
        if (!cast.struck.isEmpty() && clipOf(cast).get() instanceof SpecialAnimation clip && time >= clip.clock(patch).goesOnAt() - 0.001F) {
            HeavyImpact.throwThem(patch, cast);
        }
        BlackFlash.tick(patch, cast, time);
        cast.lastPlace = player.position();
        if (cast.part == SpecialCast.Part.RUSH && time <= FoldingSpecials.RUSH_TAKES_OFF) {
            cast.tookOff = cast.lastPlace;
        }
        LeapsGoOn.tick(patch, cast);
    }

    /**
     * For the fight log alone. A special with a clip for its miss says so when that begins; one without it, as Final Blow, would say nothing, and a blow
     * that got lost could not be told from one that never came. The server strikes from where it knows him: so his place now and a tick ago.
     */
    private static void notesAMissWithoutAClip(ServerPlayer player, SpecialCast cast, float time) {
        if (cast.missIsNoted || cast.touched || cast.part != SpecialCast.Part.MOVE || missOf(cast).isPresent()
                || !(clipOf(cast).get() instanceof SpecialAnimation clip) || time <= clip.phases[clip.phases.length - 1].contact) {
            return;
        }
        cast.missIsNoted = true;
        String named = cast.foreseen == null ? "No enemy was named before it."
            : String.format(Locale.ROOT, "%s, who had been in reach, is %.2f blocks away.", cast.foreseen.target().getName().getString(), player.distanceTo(cast.foreseen.target()));
        FightLog.note(player, String.format(Locale.ROOT, "%s met nobody. He is at %s, a tick ago %s. %s", cast.move.words(), inWords(player.position()),
            cast.lastPlace == null ? "unknown" : inWords(cast.lastPlace), named));
    }

    private static String inWords(Vec3 place) {
        return String.format(Locale.ROOT, "(%.2f, %.2f, %.2f)", place.x, place.y, place.z);
    }

    /** Is one of those alive whom the blow of this part has met, or who has stopped it? */
    static boolean hasMetSomebodyAlive(ServerPlayer player, SpecialCast cast) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return patch != null && Stream.concat(patch.getCurrentlyActuallyHitEntities().stream(), cast.blockers.stream()).anyMatch(LivingEntity::isAlive);
    }

    /** Seconds in the flip that plays at which the rush begins. */
    static float rushBegins(SpecialCast cast) {
        return cast.rushesOutOfTheShortFlip ? FoldingSpecials.LANDS_FROM_THE_FLIP : FoldingSpecials.RUSH_BEGINS;
    }

    /** Whom the push-off has met; when it has killed him, whoever stands on the line behind him. Null: he stays where he landed. */
    @Nullable
    private static LivingEntity whomToRushAt(ServerPlayerPatch patch, SpecialCast cast, List<LivingEntity> hit) {
        ServerPlayer player = patch.getOriginal();
        return Stream.concat(hit.stream(), cast.blockers.stream()).filter(LivingEntity::isAlive).findFirst()
            .or(() -> SpecialPaths.whoTakesTheBlow(player, patch.getYRot(), RUSH_LOOKS).map(SpecialPaths.Ahead::who))
            .filter(player::hasLineOfSight).orElse(null);
    }

    /** The far flip has landed: he draws his fist back, the floor breaks, and he is back at the enemy. A leap of its own, with its own price. */
    private static void beginRush(ServerPlayerPatch patch, SpecialCast cast, LivingEntity enemy, float time) {
        ServerPlayer player = patch.getOriginal();
        cast.next(SpecialCast.Part.RUSH);
        cast.focusSpent = false;
        // A plain kick may have gone on with the series. The rush throws him away.
        cast.extendsTheSeries = false;
        cast.tookOff = player.position();
        cast.laysDown = Chasing.leapBegins(player, SpecialMove.CHASE_OFF, true);
        player.resetFallDistance();
        // Its first picture is the one of the flip he is in, so nothing is blended, unless the Focus came when he was already getting up.
        if (time < rushBegins(cast) + RUSH_NEEDS_NO_BLEND) {
            patch.playAnimationInstantly(SorcerySpecials.CHASE_RUSH);
        } else {
            patch.playAnimationSynchronized(SorcerySpecials.CHASE_RUSH, RUSH_BLENDS);
        }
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
        SpecialFx.wasReady(player, attacker, false);
        FightLog.note(player, "Braced against " + attacker.getName().getString() + ": the answer follows.");
    }

    /**
     * The heel has met nothing but the floor (the author: "a miss: a little damage to himself"). Health and not a blow: a blow
     * would break the ending off and could be blocked by armor. It never kills him.
     */
    private static void hurtsHisFoot(ServerPlayer player) {
        float left = SpecialRules.healthAfterAMiss(player.getHealth(), SorceryConfig.SPECIAL.axeMissHurts.get().floatValue());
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
            boolean near = SpecialPaths.whoIsAhead(player, patch.getYRot(), PlainSpecials.PUSH_WITH_ONE_STEP).filter(there -> there.blocks() <= PlainSpecials.PUSH_WITH_ONE_STEP).isPresent();
            return near || SpecialAims.isOneStepEnough(player, patch.getYRot()) ? Optional.of(SorcerySpecials.TWO_HAND_PUSH_NEAR) : Optional.empty();
        }
        SpecialPhases phases = cast.outOfARun ? SpecialPhases.CHASE_RUN : cast.move.phases();
        return SpecialClips.nearOf(phases).isEmpty() || !(clipOf(cast).get() instanceof SpecialAnimation clip) ? Optional.empty()
            : SpecialClips.nearOf(phases, clip.roomForItsRun(patch));
    }

    /** The clip that goes on when this part of the move has met nobody. */
    private static Optional<SpecialClips.Miss> missOf(SpecialCast cast) {
        return cast.ran ? Optional.of(SpecialClips.missOfTheChase())
            : cast.flipsFar ? Optional.of(SpecialClips.missOfTheRush()).filter(miss -> cast.part != SpecialCast.Part.MOVE)
            : cast.hopsUp ? Optional.of(SpecialClips.missOfTheHop())
            : cast.near == SorcerySpecials.CHASE_RUN_OVER ? Optional.of(SpecialClips.missOfTheLeapOverThem())
            : cast.near == SorcerySpecials.TWO_HAND_PUSH_NEAR ? Optional.of(SpecialClips.missOfThePushWithOneStep())
            : SpecialClips.missOf(cast.move, cast.toTheLeft, cast.outOfARun);
    }

    static AnimationAccessor<? extends StaticAnimation> clipOf(SpecialCast cast) {
        return switch (cast.part) {
            case KICK -> SorcerySpecials.SLIDE_KICK;
            case RUSH -> SorcerySpecials.CHASE_RUSH;
            case RUN -> SorcerySpecials.DROPKICK_CHASE;
            case ANSWER -> cast.move == SpecialMove.COUNTER_BARRAGE ? SorcerySpecials.COUNTER_ANSWER
                : cast.move == SpecialMove.ANSWER_STANCE ? SorcerySpecials.ANSWER_CATCH : SorcerySpecials.BRACE_ANSWER_STRIKE;
            case DROP -> AirDrop.clipOf(cast);
            case DRIVES_DOWN -> SorcerySpecials.CHASE_HEADBUTT_KILL;
            case NEW -> cast.form.clip;
            case MISSED -> missOf(cast).orElseThrow().clip();
            default -> cast.air != null ? AirDrop.clipOf(cast) : cast.near != null ? cast.near
                : cast.flipsFar && !cast.rushesOutOfTheShortFlip ? SorcerySpecials.CHASE_OFF_FAR : cast.outOfARun ? SorcerySpecials.CHASE_RUN
                : cast.toTheLeft ? SpecialClips.leftOf(cast.move).orElseThrow()
                : cast.hopsUp ? SorcerySpecials.CHASE_STORM_HOP
                : cast.move == SpecialMove.COUNTER_BARRAGE ? SorcerySpecials.COUNTER_STANCES.get(cast.stance) : SpecialClips.firstOf(cast.move);
        };
    }

    /**
     * Server. By how many real seconds the wind-up of his last special was shorter than its clip's own clock says,
     * because it began out of a dodge or in the middle of the drop; 0 for any other clip.
     */
    public static float shorterWindUp(ServerPlayerPatch patch, SpecialAnimation clip) {
        SpecialCast cast = castOf(patch.getOriginal());
        boolean isIt = cast.move != null && (SpecialClips.firstOf(cast.move).get() == clip
            || SpecialClips.afterADodge(cast.move, cast.toTheLeft).filter(own -> own.get() == clip).isPresent());
        return isIt ? clip.comesEarlier(patch, cast.leavesOut) : 0.0F;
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

    /** Between the two blows: whom the second one was to tear does not live on at half a heart. */
    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TornApart.finishes(player, castOf(player));
        }
    }

    /** What a leap has lifted him by itself does not hurt him; what he had fallen before the stomp does. What a fall on the elbow costs is known a moment later ({@link AirDrop}). */
    private static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && castOf(player).part != SpecialCast.Part.OVER) {
            double safe = AirDrop.waitsWithTheFall(player, castOf(player)) ? event.getDistance() : switch (castOf(player).move) {
                case CHASE_STOMP -> Math.max(SorceryConfig.SPECIAL.stompHop.get(), castOf(player).form == null ? 0.0 : castOf(player).form.safeFall());
                case RISING_UPPERCUT -> SorceryConfig.SPECIAL.uppercutHeight.get();
                case null, default -> castOf(player).form == null ? 0.0 : castOf(player).form.safeFall();
            };
            event.setDistance((float) Math.max(0.0, event.getDistance() - safe));
        }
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
            .row("The key gives now", SpecialPress.moveNow(patch).map(SpecialMove::words).orElse("nothing"))
            .row("Has to wait", SpecialCooldowns.of(player).isEmpty() ? "none" : SpecialCooldowns.of(player).stream()
                .map(one -> String.format(Locale.ROOT, "%s %.0f of %.0f s", one.move().words(), one.secondsLeft(player.level().getGameTime(), 0.0F), one.seconds()))
                .collect(Collectors.joining(", ")))
            .row("It may start now", !SpecialPress.mayFollow(patch) ? "no, this move plays out first" : StyleDefense.takesTheSpecialKey(patch) ? "no, the key is Zone or counter" : "yes")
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
