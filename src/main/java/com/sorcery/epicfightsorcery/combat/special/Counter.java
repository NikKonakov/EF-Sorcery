package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.rules.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.CounterRules.Incoming;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Brawler's Counter Barrage on the server: he waits in a stance, and whoever strikes at him from close by meets
 * nobody and gets a hook, a storm of punches and a last blow. With Focus he answers a shot too ({@link VanishingForms.AnswersAShot}). {@link CounterRules} decides what sets it off, {@link SpecialMoves}
 * runs the clips and the blows like those of every special.
 */
final class Counter {
    private Counter() {}

    /** He goes into the stance. The server picks the picture, so that everybody who sees him sees the same one. */
    static void begins(ServerPlayer player, SpecialCast cast) {
        cast.stance = CounterRules.stance(player.getRandom().nextFloat(), SorceryConfig.SPECIAL.rareStanceChance.get().floatValue(),
            SorcerySpecials.COUNTER_STANCES.size() - 1);
    }

    /** A blow is about to reach him while this special runs. */
    static void isStruckAt(ServerPlayerPatch patch, SpecialCast cast, TakeDamageEvent.Income event) {
        Incoming what = whatIs(event.getDamageSource());
        if (what == Incoming.SHOT) {
            // It hits him as always. With Focus he has mostly seen it coming; this one was too fast for that.
            if (Strengthened.letsAShotPast(patch, cast, event.getDamageSource())) {
                event.cancel();
                event.setResult(AttackResult.ResultType.MISSED);
            }
            return;
        }
        if (!(event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker)
                || !CounterRules.slips(what, attacker.distanceTo(patch.getOriginal()), ForearmBlock.isInFront(patch, attacker))) {
            return;
        }
        if (!isListening(patch, cast)) {
            return; // In the answer nothing gets at him at all (Untouchable).
        }
        event.cancel();
        event.setResult(AttackResult.ResultType.MISSED);
        answers(patch, cast, attacker);
    }

    /** Does he stand in the stance right now, ready for a blow? */
    static boolean isListening(ServerPlayerPatch patch, SpecialCast cast) {
        if (cast.part != SpecialCast.Part.MOVE) {
            return false;
        }
        float time = SpecialMoves.timeIn(patch, SorcerySpecials.COUNTER_STANCES.get(cast.stance));
        return SorcerySpecials.COUNTER_STANCES.get(cast.stance).get().listensAt(time) || Strengthened.waitsOn(cast, time);
    }

    private static Incoming whatIs(DamageSource source) {
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            return Incoming.SHOT;
        }
        // The same question as Epic Fight's own dodge asks; a blow that no guard can stop goes past him too.
        boolean canBeDodged = DodgeAnimation.DODGEABLE_SOURCE_VALIDATOR.apply(source) == AttackResult.ResultType.MISSED;
        boolean overTheFloor = HitSplash.isStriking() || SpecialBlows.hitOfBlow().filter(SpecialHit::hitsTheFloor).isPresent();
        boolean byHimself = source.getDirectEntity() == source.getEntity() && !source.is(DamageTypes.THORNS);
        return canBeDodged && byHimself && !overTheFloor ? Incoming.CLOSE_BLOW : Incoming.ANYTHING_ELSE;
    }

    private static void answers(ServerPlayerPatch patch, SpecialCast cast, LivingEntity attacker) {
        ServerPlayer player = patch.getOriginal();
        cast.target = attacker;
        cast.next(SpecialCast.Part.ANSWER);
        HoldStun.hisBlowMissed(attacker);
        SpecialFx.wasReady(player, attacker, true);
        patch.playAnimationSynchronized(SorcerySpecials.COUNTER_ANSWER, 0.0F);
        patch.setModelYRot(SpecialPaths.yawTo(player, attacker), true);
        FightLog.add(player, cast.move.words() + " slipped " + attacker.getName().getString(), "The answer follows.");
    }

    /** Somebody else's blow has broken the answer off: whom he was at does not strike in the same moment. */
    static void brokenOff(SpecialCast cast) {
        if (cast.target != null && cast.target.isAlive() && cast.hits > 0 && !Stuns.isKnockedDown(cast.target)) {
            Stuns.stagger(cast.target, SpecialHit.STAGGER_SECONDS);
            HoldStun.seriesOver(cast.target);
        }
    }
}
