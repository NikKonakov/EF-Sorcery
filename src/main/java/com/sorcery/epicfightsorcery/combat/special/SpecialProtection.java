package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.defense.GuardZone;
import com.sorcery.epicfightsorcery.combat.rules.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.types.entity.StunnedEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * Server. What can get at a player while he is in a special: the forearms that stop a blow, the parts of a move in which
 * nothing finds him, and the blows that hurt him but do not break him off.
 */
public final class SpecialProtection {
    private SpecialProtection() {}

    /**
     * Does a blow that reaches this one now only hurt him? He neither staggers nor flies, and what he does goes on: a special whose blow
     * has begun, or that has hit, until he is free again ({@link Protection}, the one rule for all of them), the Zone out of a block until
     * its blow has landed, and the Powerhouse when the blow he was braced for has come. Where nothing gets at him it does not even hurt him
     * ({@link #isUntouchable}).
     * Everything that stuns or pushes asks here ({@code combat/rules/Stuns}, {@link SpecialEffects#push}, Epic Fight's own events, and with them the push of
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
        if (patch == null || SpecialPress.styleInHand(patch).isEmpty()) {
            return Protection.NONE;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (playing.getAnimation().get().isLinkAnimation() || !(playing.getRealAnimation().get() instanceof AttackAnimation hit) || hit instanceof SpecialAnimation) {
            return Protection.NONE;
        }
        AttackAnimation.Phase phase = hit.getPhaseByTime(playing.getElapsedTime());
        return Protection.ofAnOrdinaryHit(playing.getElapsedTime(), phase.preDelay, phase.contact);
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
        SpecialCast cast = SpecialMoves.castOf(player);
        ServerPlayerPatch patch = cast.part == SpecialCast.Part.OVER || cast.part == SpecialCast.Part.MISSED ? null
            : EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) {
            return Protection.NONE;
        }
        float time = SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast));
        if (!(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
            return cast.part == SpecialCast.Part.NEW && time >= 0.0F ? cast.form.protection(patch, time) : Protection.NONE;
        }
        return Protection.at(time, clip.forProtection(patch), cast.outcome(), cast.lastBlowDone, clip.isFreeAt(patch, time),
            clip.isUntouchableAt(time, cast.forUntouchable()));
    }

    /** Has the blow he was braced for just come? It costs him its damage, but he neither staggers nor flies. */
    private static boolean standsFirm(ServerPlayer player) {
        SpecialCast cast = SpecialMoves.castOf(player);
        return cast.move == SpecialMove.BRACE_ANSWER && cast.part == SpecialCast.Part.MOVE
            && (cast.target != null || Strengthened.standsFirm(cast));
    }

    /**
     * Do light blows not break him off, from the Brawler's Rising Knee with Focus to the end of the series, in its older form ({@link BrawlerForms.Steady})? Their damage
     * counts, but he neither flinches nor is pushed. A blow that throws, or that breaks his guard, still does what it does.
     */
    public static boolean isSteady(LivingEntity who) {
        return who instanceof ServerPlayer player && SpecialMoves.castOf(player).waves.stream().anyMatch(BrawlerForms.Steady.class::isInstance);
    }

    /** The two kinds of stun a light blow gives. */
    private static boolean isLight(StunType stun) {
        return stun == StunType.SHORT || stun == StunType.LONG;
    }

    static void beforeHeIsStunned(StunnedEvent event) {
        LivingEntity who = event.getEntityPatch().getOriginal();
        // A throw of the mod begins with the short flinch, and that one has to come through.
        if (cannotBeBrokenOff(who) || isLight(event.getStunType()) && isSteady(who) && !Stuns.isGivenNow(who)) {
            event.cancel();
        }
    }

    static void beforeHeIsPushed(LivingKnockBackEvent event) {
        // A stun takes the game's own push of the same hit away. Whoever has been held up to the limit gets none, and a blow that leaves him in reach
        // would send him three blocks off.
        boolean hasToStay = SpecialBlows.hitOfBlow().filter(SpecialHit::leavesHimStanding).isPresent();
        if (hasToStay || cannotBeBrokenOff(event.getEntity()) || isSteady(event.getEntity()) && !Stuns.isKnockedDown(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // =====================================================================
    // The short block of Return Blow and Guard Crash, and the Powerhouse's stand
    // =====================================================================

    /**
     * Server. A blow is about to reach a player. While the forearms are up it is stopped, if it
     * comes from the front and Epic Fight's guard could stop it too. It costs nothing: the
     * player has given up moving and dodging for it. In the second part of a special nothing hurts him at all. When the Powerhouse stands braced, the first such blow goes through and
     * is answered in the next tick.
     */
    static void beforeDamageTaken(TakeDamageEvent.Income event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = SpecialMoves.castOf(player);
        DamageSource source = event.getDamageSource();
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypeTags.IS_FALL) && isUntouchable(player)) {
            event.cancel();
            event.setResult(AttackResult.ResultType.MISSED);
            return;
        }
        if (isBraced(patch) && !event.isCanceled()) {
            cast.target = ForearmBlock.couldStop(patch, event);
            if (cast.target == null) {
                // A shot hits him as always. With Focus he may have an answer for it.
                Strengthened.letsAShotPast(patch, cast, source);
            }
            return;
        }
        if (cast.move == SpecialMove.COUNTER_BARRAGE && cast.part != SpecialCast.Part.OVER) {
            Counter.isStruckAt(patch, cast, event);
            return;
        }
        if (cast.move == SpecialMove.ANSWER_STANCE && cast.part != SpecialCast.Part.OVER) {
            AnswerStance.isStruckAt(patch, cast, event);
            return;
        }
        if (Strengthened.coversTheFront(cast) && !event.isCanceled() && ForearmBlock.stopShot(patch, event) != null) {
            FightLog.add(player, "The run behind the forearms stopped a shot", "It came from the front, at no cost.");
            return;
        }
        if (!shortBlockUp(patch) && !Strengthened.coversTheFront(cast)) {
            return;
        }
        LivingEntity attacker = ForearmBlock.stop(patch, event);
        if (attacker == null) {
            return;
        }
        FightLog.add(player, (Strengthened.coversTheFront(cast) ? "The run behind the forearms" : cast.move.words()) + " blocked " + attacker.getName().getString(),
            "Stopped with the raised forearms, at no cost.");
    }

    /** Server. True while he stands braced and nobody has struck him yet. */
    private static boolean isBraced(ServerPlayerPatch patch) {
        SpecialCast cast = SpecialMoves.castOf(patch.getOriginal());
        return cast.move == SpecialMove.BRACE_ANSWER && cast.part == SpecialCast.Part.MOVE && cast.target == null
            && (SorcerySpecials.BRACE.get().isBracedAt(SpecialMoves.timeIn(patch, SorcerySpecials.BRACE))
                || Strengthened.waitsOn(cast, SpecialMoves.timeIn(patch, SorcerySpecials.BRACE)));
    }

    /** Server. True while a special of this player holds the forearms up. */
    private static boolean shortBlockUp(ServerPlayerPatch patch) {
        SpecialCast cast = SpecialMoves.castOf(patch.getOriginal());
        return cast.part == SpecialCast.Part.MOVE && cast.move.blocksAt(SpecialMoves.timeIn(patch, SpecialClips.firstOf(cast.move)));
    }
}
