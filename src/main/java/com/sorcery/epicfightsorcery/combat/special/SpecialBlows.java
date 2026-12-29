package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlow;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import yesman.epicfight.api.event.EventContext;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Server. The blow of a special that is landing right now: its damage, the energy and Focus that go with it, and what
 * follows when it was dealt or stopped by a guard. {@code combat/divergent/DivergentFist}, {@code HitStop} and others ask here
 * whether a hit belongs to a special. What it does to the enemy is in {@link SpecialEffects}.
 */
public final class SpecialBlows {
    private SpecialBlows() {}

    /**
     * Whoever staggers is not braked by the floor ({@link SorcerySpecials#STAGGERED}): in the two seconds after a broken block
     * a push takes him so many times as far as it would slide him. Calculated, like every push.
     */
    private static final float STAGGER_GLIDES = 4.9F;

    /** The blow that is landing right now. */
    private record Blow(ServerPlayer player, SpecialHit hit, float damage, @Nullable Vec3 from, boolean givesEnergy) {}

    /** Epic Fight deals a hit's damage inside one call, so one slot is enough. Server thread only. */
    @Nullable
    private static Blow blow;

    // =====================================================================
    // A blow lands
    // =====================================================================

    /** Runs {@code strike} as this blow, with the damage of the config. Public for the server test of the damage numbers. */
    public static void during(ServerPlayerPatch patch, SpecialHit hit, Runnable strike) {
        during(patch, hit, SorceryConfig.BALANCE.damage(hit), null, true, strike);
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
        return blow == null ? 1.0F : blow.damage() * shareOf(SpecialMoves.castOf(blow.player()), blow.hit(), target);
    }

    /** How much of this blow he gets: all of it, or less when it weakens in a crowd and somebody was there before him. */
    private static float shareOf(SpecialCast cast, SpecialHit hit, Entity target) {
        return hit.weakensInACrowd() && cast.isOneMore(target) ? SorceryConfig.SPECIAL.crowdShare() : 1.0F;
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
        return isStriking(player) ? Optional.ofNullable(SpecialMoves.castOf(player).move) : Optional.empty();
    }

    /** True while this player's hit that is being worked out belongs to a special move. {@code DivergentFist} asks. */
    public static boolean isStriking(ServerPlayer player) {
        return blow != null && blow.player() == player;
    }

    /** Is this blow one of a special that has spent its Focus already, for a new part that is under way? */
    public static boolean isPaidWithFocus(ServerPlayer player) {
        return isStriking(player) && SpecialMoves.castOf(player).focusSpent;
    }

    /**
     * False once this special has spent its Focus, for a splash, and when the energy goes into the new part of a strengthened special. Asked
     * only while {@link #isStriking}.
     *
     * @param target whom the blow is about to hurt
     */
    public static boolean mayCarryFocus(ServerPlayer player, @Nullable LivingEntity target) {
        return blow != null && blow.hit().carriesFocus() && !SpecialMoves.castOf(player).focusSpent
            && !Strengthened.keepsTheEnergyBack(player, SpecialMoves.castOf(player), target);
    }

    /** False while a hit lands that fills no cursed energy: a splash, and all but one under a blow on the floor. {@code CursedEnergy} asks. */
    public static boolean mayGiveEnergy(ServerPlayer player) {
        return !isStriking(player) || blow.givesEnergy();
    }

    /**
     * The part of a full Focus the blow that is landing takes, 0 to 1, for a leap of the Trickster's
     * chase; 0 for every other special, whose price follows the style ladder.
     */
    public static float focusPart(ServerPlayer player) {
        SpecialCast cast = SpecialMoves.castOf(player);
        return isStriking(player) && cast.move != null && cast.move.isLeap() ? SpecialCharge.needed(player, cast) : 0.0F;
    }

    /** How many times the usual price that is, for the same energy: more after a late press ({@link LatePress}). */
    public static float timesTheUsualPrice(ServerPlayer player) {
        return isStriking(player) ? LatePress.times(SpecialMoves.castOf(player)) : 1.0F;
    }

    /** True while the blow that is landing is the last leap of a chase. {@code HitStop} asks: it weighs more. */
    public static boolean laysDown(ServerPlayer player) {
        return isStriking(player) && SpecialMoves.castOf(player).laysDown;
    }

    /** {@code DivergentFist} has put the energy of this special into the hit. */
    public static void focusSpent(ServerPlayer player) {
        SpecialMoves.castOf(player).focusSpent = true;
    }

    /** The blow of this special that is landing has filled the Focus by so much. */
    public static void focusGained(ServerPlayer player, float gained) {
        SpecialMoves.castOf(player).focusGained = gained;
    }

    /**
     * Does this player's last special have energy: from the beginning ({@link SpecialCharge#carriesEnergy}), or since a press that still counted
     * ({@link Strengthened})? {@code FocusCharge} asks while
     * {@link #isStriking}, {@code FocusSignals} while it is {@link SpecialMoves#moveRunning running}.
     */
    public static boolean beganWithEnergy(ServerPlayer player) {
        return SpecialMoves.castOf(player).withEnergy;
    }

    /** Has the key called the Focus for the special he is in, and it is not there yet? {@code FocusSignals} asks. */
    public static boolean isTheFocusComing(ServerPlayer player) {
        return SpecialMoves.castOf(player).focusComesIn != SpecialCast.NOT_CALLED;
    }

    /**
     * May the blow of this special that is landing fill the Focus? A plain special fills like one blow, so only
     * its first blow that asks; one that carries energy fills nothing, because it was paid from the same bar.
     * {@code FocusGain} asks while {@link #isStriking}, and the answer "yes" is used up by asking.
     */
    public static boolean fillsFocusNow(ServerPlayer player) {
        SpecialCast cast = SpecialMoves.castOf(player);
        if (cast.focusSpent || cast.filledFocus || Strengthened.carriesTheEnergy(player, cast)) {
            return false;
        }
        cast.filledFocus = true;
        return true;
    }

    /** That blow took nothing or killed at once, and the Focus went back: the next one may carry it. */
    public static void focusGivenBack(ServerPlayer player) {
        SpecialMoves.castOf(player).focusSpent = false;
    }

    /** Server. The damage is known: stun or knock down, then push. A blow that took nothing does neither. */
    static void afterHitDealt(DealDamageEvent.Post event) {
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
        SpecialCast cast = SpecialMoves.castOf(now.player());
        if (now.hit().countsAsAHit()) {
            cast.hits++;
            cast.landedAt = cast.landedAt == StrengthenedRules.NEVER ? StrengthenedForm.now(now.player()) : cast.landedAt;
        }
        cast.damage += damage;
        // A blow without a move that began has no clip to ask; only a test deals one.
        cast.lastBlowDone |= cast.move != null && SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip && clip.endsWith(now.hit());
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
            Chasing.leapLanded(now.player(), SpecialMoves.clipOf(cast).registryName(),
                staggers || ChaseRules.leavesHimStanding(cast.move) && cast.part != SpecialCast.Part.RUSH && now.hit() != SpecialHit.ZONE_SHADOW);
        }
        LandingSound.lands(cast, event.getTarget(), now.hit());
        // Whoever gets less than the whole blow is one more in the crowd, and never the first it meets.
        if (share == 1.0F && BlackFlash.lands(patch, cast, event.getTarget(), now.hit(), blockBroken)) {
            return;
        }
        if (share == 1.0F) {
            LandingSound.focusLands(now.player(), cast, event.getTarget(), now.hit());
        }
        if (now.hit().isHeavy()) {
            HeavyImpact.lands(patch, cast, event.getTarget(), now.hit(), !staggers && !falls && share == 1.0F);
        }
        if (!event.getTarget().isAlive() && !now.hit().leavesHimAlive() && !(now.hit().isHeavy() && share == 1.0F)) {
            KillingBlow.notes(now.player(), event.getTarget(), now.from() != null ? now.from() : SpecialEffects.pushesFrom(patch, cast, event.getTarget(), now.hit()),
                share * SpecialEffects.pushOf(cast, event.getTarget(), now.hit()), SorceryConfig.SPECIAL.lift(now.hit()), now.hit().whenItKills());
        }
        boolean goesOnWithHim = cast.extendsTheSeries && (cast.staysInReach == null || cast.staysInReach == event.getTarget());
        if (cast.move != null && now.hit().throwsLoudly() && !staggers && !falls && !goesOnWithHim && share == 1.0F && !Strengthened.keepsThemNear(cast)
                && SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip) {
            LandingSound.tearsOff(cast, event.getTarget(), clip.pictureSeconds(patch));
            SpecialTraces.tearsOff(now.player(), event.getTarget(), clip.pictureSeconds(patch));
        }
        if (goesOnWithHim) {
            Chasing.seriesGoesOn(patch, cast.nextOfTheSeries);
        }
        if (blockBroken && now.hit() == SpecialHit.DROPKICK && cast.runsAfter == null && event.getTarget().isAlive()) {
            cast.runsAfter = event.getTarget();
        }
        if (event.getTarget().isAlive() && !Strengthened.lands(patch, cast, event.getTarget(), now.hit(), blockBroken)) {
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
                SpecialEffects.staysOnTheSpot(event.getTarget(), now.hit(), share, now.player().position());
                if (now.hit().drivesBackWhoeverBlocks()) {
                    SpecialEffects.push(event.getTarget(), SorceryConfig.SPECIAL.dropkickBrokenPush.get().floatValue() / STAGGER_GLIDES, now.player().position());
                }
                if (falls && SorceryConfig.SPECIAL.headbuttBrokenCrack.get() > 0.0) {
                    FloorWave.crack(now.player(), event.getTarget().position(), SorceryConfig.SPECIAL.headbuttBrokenCrack.get());
                }
            } else {
                Vec3 from = now.from() != null ? now.from() : SpecialEffects.pushesFrom(patch, cast, event.getTarget(), now.hit());
                if (share < 1.0F) {
                    SpecialEffects.weakEffect(event.getTarget(), now.hit(), share, from);
                } else {
                    SpecialEffects.effect(patch, cast, event.getTarget(), now.hit(), from, next > 0.0F);
                }
            }
            if (now.hit().isHeavy()) {
                HeavyImpact.turns(patch, cast, event.getTarget(), now.hit());
            }
            if (!(next > 0.0F)) {
                HoldStun.seriesOver(event.getTarget());
            }
            if (now.hit().isHeavy()) {
                HoldStun.waitsForTheThrow(event.getTarget(), SorceryConfig.HIT_STOP.impactSeconds(now.hit()));
            }
        }
    }

    /**
     * Seconds within which the attack may hit again after this blow: the special's own next blow, the new part after it, or as long as the
     * key gives another leap of the chase. 0 after the last one.
     */
    static float untilNextBlow(ServerPlayerPatch patch, SpecialCast cast, SpecialHit hit) {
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
        if (!(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
            return 0.0F;
        }
        float time = Math.max(0.0F, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)));
        if (hit.leadsOn()) {
            return clip.untilNextBlow(patch, time);
        }
        if (cast.extendsTheSeries) {
            // The next ordinary hit: he stands again a while before this clip is over, and a hit begun in that time prolongs the hold.
            return clip.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, clip.getTotalTime());
        }
        if (cast.flipsFar && cast.part == SpecialCast.Part.MOVE) {
            return untilTheRush(patch, clip, time, SpecialMoves.rushBegins(cast));
        }
        if (cast.move.isLeap()) {
            // The key gives the next one until this clip is over, and after a hit he stands a while in it.
            float leap = Chasing.of(patch.getOriginal()).next() == null ? 0.0F
                : clip.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, clip.getTotalTime());
            // Whoever bounces waits for the next punch as well: it is not his turn yet.
            return hit.bounces() && !cast.laysDown ? Math.max(leap, SpecialEffects.BOUNCES_SECONDS) : leap;
        }
        float newPart = Strengthened.untilTheNewPart(patch, cast, time);
        return newPart > 0.0F ? newPart : clip.untilNextBlow(patch, time);
    }

    /** Seconds from this moment of the flip until the fist of the long rush out of it can meet somebody. */
    static float untilTheRush(ServerPlayerPatch patch, SpecialAnimation flip, float time, float begins) {
        SpecialAnimation rush = SorcerySpecials.CHASE_RUSH.get();
        return flip.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, Math.max(time, begins))
            + rush.clock(patch).after(BlowOutcome.MISSED).secondsUntil(rush.phases[0].contact);
    }

    /**
     * Server. Has a guard just stopped the blow that is landing? Epic Fight tells the attacker only "nobody was
     * hurt", the same as after a dodge, so the blocker's own answer is read here.
     */
    static void afterAGuardDecided(TakeDamageEvent.Income event, EventContext context) {
        if (event.isCanceled() && event.getResult() == AttackResult.ResultType.BLOCKED) {
            blockedBy(event.getEntityPatch().getOriginal(), event.getDamageSource());
        }
    }

    /** The same for a plain shield. */
    static void onShieldBlock(LivingShieldBlockEvent event) {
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
            SpecialMoves.castOf(now.player()).blockers.add(blocker);
        }
    }

    /** Has he his guard or a plain shield up, and does he look at the attacker? The same question as Epic Fight's guard asks. */
    public static boolean isGuardingAgainst(LivingEntity target, ServerPlayer attacker) {
        ServerPlayerPatch patch = target instanceof ServerPlayer other ? EpicFightCapabilities.getServerPlayerPatch(other) : null;
        if ((patch == null || !(patch.getHoldingSkill() instanceof GuardSkill)) && !target.isBlocking()) {
            return false;
        }
        Vec3 look = target.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize();
        return attacker.position().subtract(target.position()).normalize().dot(look) > 0.0;
    }

    /** Does this blow pass a raised guard of this one? By its setting; and nobody who has been thrown up and is off his feet holds off the blow that is drawn for him there. */
    static boolean goesThroughAGuard(SpecialHit hit, Entity target) {
        return SorceryConfig.SPECIAL.breaksBlock(hit)
            || hit.throwsOutOfTheAir() && target instanceof LivingEntity struck && !struck.onGround() && Stuns.isKnockedDown(struck);
    }

    /**
     * A blow has gone through a raised guard. Both have to notice, so it looks like Epic Fight's own broken guard and sounds like a
     * Sorcerer's guard that breaks ({@code combat/guard/BlockSound}): glass, heard as far as Epic Fight's sound for it.
     */
    public static void blockBroken(ServerPlayer player, LivingEntity target) {
        player.serverLevel().playSound(null, target, SorcerySounds.BLOCK_BROKEN.get(), target.getSoundSource(), 3.0F, 1.0F);
        EpicFightParticles.AIR_BURST.get().spawnParticleWithArgument(player.serverLevel(), target, player);
        FightLog.note(player, "The blow broke the block of " + target.getName().getString() + ".");
    }
}
