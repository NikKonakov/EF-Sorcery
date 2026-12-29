package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.energy.focus.FocusCue;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.skill.SkillDataManager;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * The Trickster's chase in the running game: tells {@link ChaseState} which hits land and when a leap
 * begins, lands or misses, and tells the player's client which leap the key gives. The hits of the other styles come in here
 * too: what the key gives after them is a row of {@link FollowUps}. The leaps
 * themselves are special moves like all others and run in {@link SpecialMoves}.
 * <p>
 * After a parry the same key is the counter of the style, and after a block the Zone ({@code combat/defense/StyleDefense}). The client hears of all of it in one packet,
 * {@link ChasePayload}, so that is sent from here ({@link #tellOfTheCounter}).
 */
public final class Chasing {
    private Chasing() {}

    /** Called by {@link SpecialMoves#init}. */
    static void init() {
        EpicFightEventHooks.Entity.TAKE_DAMAGE_POST.registerEvent(Chasing::afterDamageTaken);
        NeoForge.EVENT_BUS.addListener(Chasing::onDeath);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(ChasePayload.TYPE, ChasePayload.STREAM_CODEC, Chasing::onPayload);
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onPayload(ChasePayload payload, IPayloadContext context) {
        context.player().setData(SorceryAttachments.CLIENT_CHASE_NEXT, payload.next());
        StyleDefense.hears(context.player(), payload.counterTicks(), payload.zoneTicks(), payload.zoneRestTicks());
        context.player().setData(SorceryAttachments.CLIENT_SERIES_CLIP, payload.seriesClip());
        context.player().getData(SorceryAttachments.FOCUS_SIGNS).toldCue(payload.energyCue(), Util.getMillis());
    }

    /** Server. This player's chase, also when none is running. */
    public static ChaseState of(ServerPlayer player) {
        return player.getData(SorceryAttachments.CHASE);
    }

    /**
     * Both sides. The leap that may follow the hit at once, with this movement key held; empty when none may, when it has to wait for its
     * cooldown, and in every style without a chase: its follow-ups wait for the pause after the hit, as every special does.
     */
    static Optional<SpecialMove> nextLeap(PlayerPatch<?> patch, ChaseRules.Held held) {
        return next(patch, held).filter(move -> move.isLeap() && SpecialCooldowns.isReady(patch.getOriginal(), move));
    }

    /**
     * Both sides, every style. What the key gives after the hit that has just landed, with this movement key held; empty when
     * the hit opened nothing for it. Where the way round the enemy is not free, or
     * the enemy is not the size it is drawn for, the leap without a key comes in its place. It is also the answer when the move has to wait for
     * its cooldown: then no other one takes its place, and whoever asks has to look at {@link SpecialCooldowns} too.
     */
    static Optional<SpecialMove> next(PlayerPatch<?> patch, ChaseRules.Held pressed) {
        ChaseRules.Held held = SpecialPress.keyAtHisStep(patch, pressed);
        return choice(patch).flatMap(choice -> {
            Optional<SpecialMove> waits = choice.ofKey(held).filter(move -> !SpecialCooldowns.isReady(patch.getOriginal(), move));
            if (waits.isPresent()) {
                return waits.filter(SpecialCooldown::leavesItsKey).isPresent() ? choice.fits() : waits;
            }
            SpecialMove wanted = choice.with(held);
            return wanted == null || hasTheWay(patch, wanted, held) ? Optional.ofNullable(wanted) : choice.fits();
        }).filter(move -> SpecialPress.isOpen(patch, move));
    }

    /** Both sides. Is there room for the way of this move, and the enemy it needs ({@link SpecialPaths#hasTheWay})? */
    static boolean hasTheWay(PlayerPatch<?> patch, SpecialMove move, ChaseRules.Held held) {
        return SpecialPaths.hasTheWay(move, patch.getOriginal(), patch.getOriginal().getYRot(), held == ChaseRules.Held.LEFT, false);
    }

    /**
     * Both sides. The special that the key will give after the ordinary hit he is in, once it lands, has to wait for its cooldown. Then a press that comes
     * early is worth nothing. Not asked where energy can open another leap in its place.
     */
    static boolean willHaveToWait(PlayerPatch<?> patch, ChaseRules.Held pressed) {
        ChaseRules.Held held = SpecialPress.keyAtHisStep(patch, pressed);
        ResourceLocation clip = patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName();
        if (clip == null || !SpecialMoves.isPlaying(patch, clip.toString())) {
            return false;
        }
        ChaseRules.Opening hit = openingOf(patch, clip);
        return hit != null && SpecialPress.styleInHand(patch)
            .filter(style -> !ChaseRules.chases(style) || !SorceryPlayers.view(patch.getOriginal()).styleStep().isAtLeast(SorceryConfig.SPECIAL.energyFrom()))
            .flatMap(style -> FollowUps.of(style, hit, held)
                .filter(move -> !SpecialCooldown.leavesItsKey(move) || SpecialCooldowns.isReady(patch.getOriginal(), move))
                .or(() -> FollowUps.of(style, hit, ChaseRules.Held.NONE)))
            .filter(move -> SpecialPress.isOpen(patch, move) && !SpecialCooldowns.isReady(patch.getOriginal(), move)).isPresent();
    }

    private static Optional<FollowUpChoice> choice(PlayerPatch<?> patch) {
        Optional<FollowUpChoice> given = patch.getOriginal() instanceof ServerPlayer player ? choiceNow(player)
            : patch.getOriginal().getData(SorceryAttachments.CLIENT_CHASE_NEXT);
        // Another style in hand since the hit, or a weapon: then the hit opens nothing any more.
        return given.filter(choice -> SpecialPress.styleInHand(patch).filter(style -> style == choice.style()).isPresent());
    }

    /** Server. The energy key may have gone on or off since the last {@link #tick}, in the same tick as the special key too. */
    private static Optional<FollowUpChoice> choiceNow(ServerPlayer player) {
        ChaseState chase = of(player);
        chase.energy(canPay(player), SorceryConfig.SPECIAL.chaseLimits());
        return Optional.ofNullable(chase.choice());
    }

    // =====================================================================
    // A parry
    // =====================================================================

    /** Server. The counter of the style or the Zone has come onto the special key, or has left it: the player's own client has to know. */
    public static void tellOfTheCounter(ServerPlayer player) {
        tellClient(player, of(player));
    }

    // =====================================================================
    // A running series
    // =====================================================================

    /**
     * Both sides. Is a series running that can still go on? He is in an ordinary hit on the ground before the last one, whether it has met
     * somebody, a guard or nobody, or in the special that has gone on with the series, and the pause in which he decides is not over
     * ({@code combat/fist/BlowPause}). From then on he is in neutral again. Each side looks at the clip that plays.
     */
    static boolean isInASeries(PlayerPatch<?> patch) {
        ResourceLocation clip = patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName();
        if (clip == null || !SpecialMoves.isPlaying(patch, clip.toString()) || BlowPause.isOver(patch)) {
            return false;
        }
        return openingOf(patch, clip) == ChaseRules.Opening.COMBO || seriesClip(patch).filter(clip.toString()::equals).isPresent();
    }

    /**
     * Server. Does the series still run that a special has gone on with: in that special, in an ordinary hit after it, or in the last hit until its pause
     * is over? Unlike {@link #isInASeries} it asks about what he has begun, and not whether he may go on.
     */
    static boolean isSeriesRunning(ServerPlayerPatch patch) {
        SpecialCast cast = SpecialMoves.castOf(patch.getOriginal());
        if (cast.part != SpecialCast.Part.OVER) {
            return cast.extendsTheSeries;
        }
        ResourceLocation clip = patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName();
        return clip != null && SpecialMoves.isPlaying(patch, clip.toString()) && openingOf(patch, clip) != null && !BlowPause.isOver(patch);
    }

    /**
     * Both sides. Is he in a special that has hit and gone on with the series ({@link FollowUps#extendsTheSeries}), and may still go on with the next
     * hit out of it? From its hit to the end of the pause after it.
     */
    public static boolean isInASpecialOfTheSeries(PlayerPatch<?> patch) {
        return seriesClip(patch).filter(clip -> SpecialMoves.isPlaying(patch, clip)).isPresent() && !BlowPause.isOver(patch);
    }

    private static Optional<String> seriesClip(PlayerPatch<?> patch) {
        return patch.getOriginal() instanceof ServerPlayer player ? Optional.ofNullable(of(player).seriesClip)
            : patch.getOriginal().getData(SorceryAttachments.CLIENT_SERIES_CLIP);
    }

    // =====================================================================
    // Hits and leaps
    // =====================================================================

    /** Server. An attack that is no special move has dealt damage: was it a hit of this style? */
    static void afterOrdinaryHit(DealDamageEvent.Post event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch) || DivergentFist.isStriking()
                || !(event.getModifiedDamage() > 0.0F)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        // The player's own fist or foot: no arrow, no thorns.
        boolean ownBlow = event.getDamageSource().is(DamageTypes.PLAYER_ATTACK) && event.getDamageSource().getDirectEntity() == player;
        Optional<FightingStyle> style = SpecialPress.styleInHand(patch);
        if (!ownBlow || style.isEmpty()) {
            return;
        }
        // Null for a hit without a clip: Epic Fight's "no animation" has no name.
        ResourceLocation clip = event.getDamageSource().getAnimation().registryName();
        ChaseRules.Opening opening = clip == null ? null : openingOf(patch, clip);
        if (opening == null) {
            return;
        }
        ChaseState chase = of(player);
        chase.struck(event.getTarget().getId(), clip.toString());
        chase.struckAt = now(player);
        if (ChaseRules.chases(style.get())) {
            chase.strikerId = OptionalInt.empty();
            chase.hitLanded(opening, canPay(player), now(player), SorceryConfig.SPECIAL.chaseLimits());
        } else {
            chase.hitOpens(style.get(), opening);
        }
        chase.openInClip = clip.toString();
        tellClient(player, chase);
    }

    /** Server. A guard or a shield has stopped a blow of this player: was it a hit of the ground combo? Then the kick from behind or the Brawler's knee may follow. */
    static void afterBlockedHit(ServerPlayer player, DamageSource source) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || !(source instanceof EpicFightDamageSource blow) || source.getDirectEntity() != player || !source.is(DamageTypes.PLAYER_ATTACK)
                || SpecialPress.styleInHand(patch).filter(style -> ChaseRules.chases(style) || FollowUps.any(style, ChaseRules.Opening.BLOCKED)).isEmpty()) {
            return;
        }
        ResourceLocation clip = blow.getAnimation().registryName();
        ChaseRules.Opening hit = clip == null ? null : openingOf(patch, clip);
        if (hit != ChaseRules.Opening.COMBO && hit != ChaseRules.Opening.LAST) {
            return;
        }
        FightingStyle style = SpecialPress.styleInHand(patch).orElseThrow();
        ChaseState chase = of(player);
        boolean wasOpen = chase.isWayOpen();
        if (ChaseRules.chases(style)) {
            chase.hitBlocked(canPay(player), now(player), SorceryConfig.SPECIAL.chaseLimits());
        } else if (!wasOpen && hit == ChaseRules.Opening.COMBO) {
            // The same blow may have landed on somebody else, and that opens more. After the last hit the enemy is the next to strike.
            chase.hitOpens(style, ChaseRules.Opening.BLOCKED);
        }
        if (!wasOpen && chase.isWayOpen()) {
            chase.strikerId = OptionalInt.empty();
            chase.openInClip = clip.toString();
        }
        tellClient(player, chase);
    }

    /**
     * Server. This player, who has the style of the chase, has just dodged a blow with this clip: until it is over,
     * the special key leaps back at whoever struck.
     */
    public static void dodged(ServerPlayer player, ResourceLocation clip, LivingEntity striker) {
        ChaseState chase = of(player);
        chase.strikerId = OptionalInt.of(striker.getId());
        chase.enemyMissed(canPay(player), now(player), SorceryConfig.SPECIAL.chaseLimits());
        chase.openInClip = clip.toString();
        tellClient(player, chase);
    }

    /**
     * Server. Whose blow this leap answers, when it follows a dodge: the dodge has taken him aside or away, so the leap has to turn to
     * the enemy first. Asked before {@link #leapBegins}, which forgets it.
     */
    static Optional<Entity> strikerOf(ServerPlayer player) {
        ChaseState chase = of(player);
        return chase.next() == null || chase.strikerId.isEmpty() ? Optional.empty()
            : Optional.ofNullable(player.level().getEntity(chase.strikerId.getAsInt())).filter(Entity::isAlive);
    }

    /** Server. Is this the one the player's last ordinary hit was about? */
    static boolean hasStruckLast(ServerPlayer player, LivingEntity other) {
        return of(player).struckLast().equals(OptionalInt.of(other.getId()));
    }

    /** Which kind of ordinary hit this clip is, by its place in the list of the bare hands; null when it is none. */
    private static ChaseRules.Opening openingOf(PlayerPatch<?> patch, ResourceLocation clip) {
        if (SorceryDefense.isAnswer(clip)) {
            return ChaseRules.Opening.COMBO; // It takes the place of a punch of the series.
        }
        List<AnimationAccessor<? extends AttackAnimation>> hits =
            patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
        for (int index = 0; hits != null && index < hits.size(); index++) {
            if (hits.get(index).registryName().equals(clip)) {
                return switch (FightingStyleRules.slotOf(index, hits.size())) {
                    case GROUND -> index == FightingStyleRules.finisherIndex(hits.size()) ? ChaseRules.Opening.LAST : ChaseRules.Opening.COMBO;
                    case DASH -> ChaseRules.Opening.SPRINT;
                    case AIR -> ChaseRules.Opening.AIR;
                };
            }
        }
        return null;
    }

    /**
     * Server. Can a leap of this player be paid at this moment? Every leap asks for itself: the plain ones go
     * without, each one after them opens only with it, and only a leap that began with it carries energy
     * ({@code SpecialMoves.start}). So before the step from which specials carry energy there are the plain ones only.
     */
    private static boolean canPay(ServerPlayer player) {
        return SpecialCharge.aLeapCarriesEnergy(player);
    }

    /** Server. Would a leap that begins now belong to his chase only because it is paid: one after the plain ones, or the one to the next enemy after a kill? */
    static boolean isThereOnlyWithFocus(ServerPlayer player) {
        ChaseState chase = of(player);
        return chase.nextEnemy().isPresent() || chase.isPastThePlainOnes(now(player), SorceryConfig.SPECIAL.chaseLimits());
    }

    /** Server. Does the long rush follow the leap that has just begun, going by the Focus he has now? */
    static boolean rushFollows(ServerPlayer player, SpecialMove leap, boolean paid, boolean isLast) {
        return ChaseRules.rushFollows(leap, paid, isLast, SorceryPlayers.get(player).getFocus(), SpecialCharge.ofTheNewPart(player, SpecialMove.CHASE_OFF, false));
    }

    /**
     * Server. A leap begins. True when it is the last one of its chase, which lays the enemy down.
     *
     * @param paid it carries energy and takes its share of the Focus when it lands
     */
    static boolean leapBegins(ServerPlayer player, SpecialMove leap, boolean paid) {
        ChaseRules.Limits limits = SorceryConfig.SPECIAL.chaseLimits();
        ChaseState chase = of(player);
        chase.strikerId = OptionalInt.empty();
        int together = ChaseRules.leapsIn(leap, paid, SorceryPlayers.get(player).getFocus(), SpecialCharge.ofTheNewPart(player, SpecialMove.CHASE_OFF, false));
        int number = chase.leapBegins(leap, together, paid, now(player), limits);
        tellClient(player, chase);
        FightLog.note(player, number == 0 ? "This leap belongs to no chase: the last one ended a moment ago, or it would have to be paid."
            : "Chase: leap " + number + " of " + limits.leaps() + (paid ? ", with energy." : ", plain."));
        return ChaseRules.laysDown(number, limits);
    }

    /** Server. Which ordinary hit comes next, counted from 0. Every special sets it back to the first. */
    static int nextOfTheSeries(ServerPlayerPatch patch) {
        return patch.getSkill(SkillSlots.COMBO_ATTACKS).getDataManager().getDataValueOptional(EpicFightSkillDataKeys.COMBO_COUNTER).orElse(0);
    }

    /** Server. The special that has just hit goes on with the series: next comes this ordinary hit. */
    static void seriesGoesOn(ServerPlayerPatch patch, int next) {
        SkillDataManager data = patch.getSkill(SkillSlots.COMBO_ATTACKS).getDataManager();
        if (data.hasData(EpicFightSkillDataKeys.COMBO_COUNTER)) {
            data.setData(EpicFightSkillDataKeys.COMBO_COUNTER, next);
        }
        ChaseState chase = of(patch.getOriginal());
        chase.seriesClip = String.valueOf(patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName());
        tellClient(patch.getOriginal(), chase);
        FightLog.note(patch.getOriginal(), "The series goes on with hit " + (next + 1) + ".");
    }

    /** Server. A special that is no leap of the chase has begun: what the last hit opened is used up. */
    static void followUpBegins(ServerPlayer player) {
        ChaseState chase = of(player);
        chase.followUpBegins();
        tellClient(player, chase);
    }

    /** Server. The leap that is running, as this clip, has hit somebody. @param stands he keeps his feet, so another leap may follow */
    static void leapLanded(ServerPlayer player, ResourceLocation clip, boolean stands) {
        ChaseState chase = of(player);
        chase.leapLanded(stands, canPay(player), now(player), SorceryConfig.SPECIAL.chaseLimits());
        chase.openInClip = clip.toString();
        tellClient(player, chase);
    }

    /** Server. The long rush comes by itself: until then the special key gives nothing. */
    static void theRushFollows(ServerPlayer player) {
        ChaseState chase = of(player);
        chase.nothingElseFollows();
        tellClient(player, chase);
    }

    /** Server. A leap hit nobody. */
    static void leapMissed(ServerPlayer player) {
        end(player, "The chase is over: the leap hit nobody.");
    }

    // =====================================================================
    // After a kill
    // =====================================================================

    /** How much higher or lower the next enemy may stand, and how deep the floor may lie on the way to him. */
    private static final double SAME_LEVEL = 1.0;
    private static final double FLOOR = 2.5;

    /** Server. A blow of his own or a second impact has killed: whether a leap goes on from there is asked when the blow is over ({@link #tick}). */
    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getSource().getDirectEntity() == player && event.getEntity() != player
                && SorceryPlayers.fightingStyleInUse(player).filter(ChaseRules::chases).isPresent() && !Strengthened.isOffForTest(player)) {
            of(player).hasKilled = true;
        }
    }

    /** Server. The nearest enemy to whom he can leap from here: in reach, on the same floor, in sight, and nobody and nothing in between. */
    static Optional<LivingEntity> nextOneFrom(ServerPlayer player) {
        double reach = SorceryConfig.STRENGTHENED.nextEnemyBlocks.get();
        return FloorWave.touched(player, player.position(), reach).stream().filter(other -> BlowTargets.isEnemy(player, other) && canLeapTo(player, other)).findFirst();
    }

    static boolean canLeapTo(ServerPlayer player, LivingEntity other) {
        double reach = SorceryConfig.STRENGTHENED.nextEnemyBlocks.get();
        return other.isAlive() && other.level() == player.level() && other.position().subtract(player.position()).horizontalDistance() <= reach + 1.0
            && Math.abs(other.getY() - player.getY()) <= SAME_LEVEL && player.hasLineOfSight(other)
            && SpecialPaths.whoIsAhead(player, SpecialPaths.yawTo(player, other), reach + 1.0).filter(first -> first.who() == other).isPresent()
            && SpecialPaths.canRunTo(player, other.position(), FLOOR);
    }

    /** Server. Once a tick: the kill of this tick opens the way to the next enemy, and that way closes in time. */
    private static void goesOnAfterAKill(ServerPlayerPatch patch, ChaseState chase) {
        ServerPlayer player = patch.getOriginal();
        if (chase.hasKilled || chase.nextEnemy().isPresent()) {
            chase.energy(canPay(player), SorceryConfig.SPECIAL.chaseLimits());
        }
        if (chase.hasKilled) {
            chase.hasKilled = false;
            chase.settle(now(player), SorceryConfig.SPECIAL.chaseLimits());
            if (SorceryPlayers.get(player).getStyleStep().isAtLeast(SorceryConfig.SPECIAL.energyFrom())) {
                nextOneFrom(player).ifPresent(enemy -> chase.goesOnTo(enemy.getId(), now(player) + Math.round(SorceryConfig.STRENGTHENED.nextEnemySeconds.get() * 20.0),
                    SorceryConfig.STRENGTHENED.nextEnemyLeaps.get()));
            }
        }
        if (chase.nextEnemy().isPresent()) {
            if (chase.isTooLateForTheNext(now(player)) && !WaitsForTheFocus.is(player) && !SpecialMoves.isPlaying(patch, chase.openInClip)) {
                chase.nextEnemyIs(OptionalInt.empty());
            } else if (!(player.level().getEntity(chase.nextEnemy().getAsInt()) instanceof LivingEntity enemy) || !canLeapTo(player, enemy)) {
                chase.nextEnemyIs(nextOneFrom(player).map(other -> OptionalInt.of(other.getId())).orElse(OptionalInt.empty()));
            }
        }
        putsTheCooldownAside(player, chase);
    }

    /** That leap is not one more of the same at the same enemy, so it does not wait. When he does not leap, or cannot pay, the cooldown is where it was. */
    private static void putsTheCooldownAside(ServerPlayer player, ChaseState chase) {
        boolean goesOn = chase.nextEnemy().isPresent() && chase.canPayNext();
        if (goesOn && chase.putAside == null) {
            chase.putAside = SpecialCooldowns.of(player, SpecialMove.CHASE_FORWARD).orElse(null);
            SpecialCooldowns.end(player, List.of(SpecialMove.CHASE_FORWARD));
        } else if (!goesOn && chase.putAside != null) {
            SpecialCooldowns.putBack(player, chase.putAside);
            chase.putAside = null;
        }
    }

    private static void afterDamageTaken(TakeDamageEvent.Post event) {
        // Somebody's blow or shot. Hunger, fire and a fall do not stop him, and neither do thorns: they
        // answer his own hit in the same tick, so no leap could ever follow one.
        if (event.getEntityPatch() instanceof ServerPlayerPatch patch && event.getDamage() > 0.0F
                && event.getDamageSource().getEntity() != null && !event.getDamageSource().is(DamageTypes.THORNS)) {
            WaitsForTheFocus.ends(patch.getOriginal());
            end(patch.getOriginal(), "The chase is over: " + event.getDamageSource().getEntity().getName().getString() + " hit you.");
        }
    }

    private static void end(ServerPlayer player, String why) {
        ChaseState chase = of(player);
        if (chase.leaps() > 0 && !chase.isOver()) {
            FightLog.note(player, why);
        }
        chase.end();
        tellClient(player, chase);
    }

    /**
     * Server. Is the energy key on, and does it open the leap that follows the one he is in, or has it just strengthened the special he is in? Then
     * a press during it is used by the special itself, and the display may show it at once ({@code energy/focus/FocusSignals}).
     */
    public static boolean keyCountsInTheSpecial(ServerPlayer player) {
        return cue(player, of(player)) == FocusCue.TAKEN;
    }

    /** Server. Is the ring at his crosshair open: would a press of the energy key bring something now? For the GameTests. */
    public static boolean isTheRingOpen(ServerPlayer player) {
        return cue(player, of(player)) == FocusCue.OPEN;
    }

    /**
     * Server. What the ring at his crosshair says: a leap waits for the energy key alone, it need not wait for its cooldown, his
     * fists are still in his hand, and the key pays the leap or would. The energy is asked anew and not taken from the chase,
     * which hears of it once a tick: so the ring and the Focus display turn in the same tick. Where no leap waits, the special he is in may
     * still become a strengthened one ({@link Strengthened#cue}).
     */
    private static FocusCue cue(ServerPlayer player, ChaseState chase) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        // In the push-off a press brings the long rush, and no other leap.
        boolean flips = SpecialMoves.moveRunning(player).filter(SpecialMove.CHASE_OFF::equals).isPresent() && chase.nextEnemy().isEmpty();
        boolean waits = patch != null && !flips && SpecialPress.styleInHand(patch).filter(ChaseRules::chases).isPresent()
            && (chase.nextEnemy().isPresent() || chase.leapWaitingForEnergy().filter(leap -> SpecialCooldowns.isReady(player, leap)).isPresent());
        if (!waits && patch != null) {
            return Strengthened.cue(patch);
        }
        return waits ? FocusCue.of(true, SpecialCharge.aLeapCarriesEnergy(player), SpecialCharge.aLeapCouldCarryEnergy(player)) : FocusCue.NONE;
    }

    /** Server. Is the way open for a leap? Then {@link #tick} has to close it in time. Public for the GameTests. */
    public static boolean isOpen(ServerPlayer player) {
        ChaseState chase = of(player);
        return chase.isWayOpen() || chase.hasKilled || chase.putAside != null;
    }

    /**
     * Server, every tick: once the clip in which the hit landed is over, the key gives no leap any more.
     */
    static void tick(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        ChaseState chase = of(player);
        goesOnAfterAKill(patch, chase);
        if (chase.isWayOpen()) {
            // The key goes on and off and the Focus changes while the way is open: the next leap is given only while it can be paid.
            chase.energy(canPay(player), SorceryConfig.SPECIAL.chaseLimits());
            if (!SpecialMoves.isPlaying(patch, chase.openInClip)) {
                chase.tooLate();
            }
        }
        if (chase.seriesClip != null && !SpecialMoves.isPlaying(patch, chase.seriesClip)) {
            chase.seriesClip = null;
        }
        tellClient(player, chase);
    }

    private static void tellClient(ServerPlayer player, ChaseState chase) {
        int counterTicks = StyleDefense.counterTicksLeft(player);
        int zoneTicks = StyleDefense.zoneTicksLeft(player);
        int zoneRestTicks = StyleDefense.zoneRestLeft(player);
        long counterUntil = until(player, counterTicks);
        long zoneUntil = until(player, zoneTicks);
        long zoneRestUntil = until(player, zoneRestTicks);
        FocusCue cue = cue(player, chase);
        if (!Objects.equals(chase.sentNext, chase.choice()) || chase.sentCounterUntil != counterUntil
                || chase.sentZoneUntil != zoneUntil || chase.sentZoneRestUntil != zoneRestUntil || !Objects.equals(chase.sentSeriesClip, chase.seriesClip)
                || chase.sentCue != cue) {
            chase.sentNext = chase.choice();
            chase.sentCounterUntil = counterUntil;
            chase.sentZoneUntil = zoneUntil;
            chase.sentZoneRestUntil = zoneRestUntil;
            chase.sentSeriesClip = chase.seriesClip;
            chase.sentCue = cue;
            PacketDistributor.sendToPlayer(player, new ChasePayload(Optional.ofNullable(chase.choice()), counterTicks, zoneTicks, zoneRestTicks,
                Optional.ofNullable(chase.seriesClip), cue));
        }
    }

    /** The tick in which it is over; 0 = it is over already. So the same thing keeps its number from tick to tick. */
    private static long until(Player player, int ticksLeft) {
        return ticksLeft > 0 ? now(player) + ticksLeft : 0L;
    }

    private static long now(Player player) {
        return player.level().getGameTime();
    }

    /** For the test panel: "leap 2 of 3, the next can be paid, now: chase down", and what the ring at the crosshair says while it is there. */
    static String words(ServerPlayer player) {
        ChaseState chase = of(player);
        if (chase.isForgotten(now(player), SorceryConfig.SPECIAL.chaseLimits())) {
            return "none";
        }
        String leaps = "leap " + chase.leaps() + " of " + SorceryConfig.SPECIAL.chaseLimits().leaps() + (chase.canPayNext() ? ", the next can be paid" : "");
        FocusCue cue = cue(player, chase);
        String ring = cue == FocusCue.NONE ? "" : cue == FocusCue.OPEN ? ", ring: the energy key opens the next" : ", ring: the key is on";
        return (chase.isOver() ? leaps + ", over" : chase.next() != null ? leaps + ", now: " + chase.next().words() : leaps) + ring;
    }
}
