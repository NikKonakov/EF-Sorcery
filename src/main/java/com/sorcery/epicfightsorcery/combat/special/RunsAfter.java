package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.BracedSpecials;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What follows the Powerhouse's dropkick when it has broken a block (he lay on the floor and had nothing to go on
 * with): the enemy staggers far back, and out of his roll the Powerhouse runs after him by himself and strikes from above with both
 * hands. No key. When the block holds, or there was none, nothing of this happens: the enemy flies away.
 * <p>
 * The same run follows its Black Flash ({@link BlackFlash}), whether there was a block or not: then the enemy stays where he is.
 * <p>
 * {@link SpecialMoves} notes whose block broke and asks here when the roll has come to {@link BracedSpecials#CHASE_FOLLOWS},
 * and then in every tick of the run. The way itself is {@link SpecialPaths#runsUpTo}. Whoever hits him in the run stops him as
 * in every special: another clip plays then, and the run is over. Server thread only.
 */
final class RunsAfter {
    private RunsAfter() {}

    /** Nearer than this there is no room for the whole bound after the roll, and he begins in the middle of it. */
    private static final double NO_ROOM_FOR_THE_BOUND = 3.8;
    /** Ticks until the blow arrives: for so long the enemy still staggers on. */
    private static final int UNTIL_THE_BLOW = 19;
    /** An edge on the way may be so deep: he runs down a step, and nobody runs off a wall. */
    static final double DEEPEST_EDGE = 2.0;
    /** While he runs he turns after an enemy who steps aside, so many degrees at most, and not for less than a few. */
    private static final float TURNS_MOST = 30.0F;
    private static final float TURNS_LEAST = 3.0F;

    /** The roll has come to the picture in which the run begins. When he cannot get to the enemy he ends the roll as drawn. */
    static void begins(ServerPlayerPatch patch, SpecialCast cast) {
        ServerPlayer player = patch.getOriginal();
        LivingEntity enemy = cast.runsAfter;
        cast.runsAfter = null;
        if (enemy == null || !isThere(player, enemy)) {
            return;
        }
        double step = Math.hypot(enemy.getX() - enemy.xo, enemy.getZ() - enemy.zo);
        double blocks = enemy.position().subtract(player.position()).horizontalDistance() + SpecialRules.staggersOn(step, UNTIL_THE_BLOW);
        if (blocks > SorceryConfig.SPECIAL.dropkickChaseBlocks.get() || !SpecialPaths.canRunTo(player, enemy.position(), DEEPEST_EDGE)) {
            FightLog.note(player, "No run after " + enemy.getName().getString() + ": too far away, or something is in between.");
            return;
        }
        cast.next(SpecialCast.Part.RUN);
        cast.ran = true;
        cast.target = enemy;
        cast.ranTowards = SpecialPaths.yawTo(player, enemy);
        if (blocks < NO_ROOM_FOR_THE_BOUND) {
            patch.playAnimationSynchronized(SorcerySpecials.DROPKICK_CHASE, -BracedSpecials.CHASE_IN_THE_BOUND);
        } else {
            // Its first picture is the one of the roll he is in, so nothing is blended.
            patch.playAnimationInstantly(SorcerySpecials.DROPKICK_CHASE);
        }
        patch.setModelYRot(cast.ranTowards, true);
        // The list still holds whom the kick has hit until this clip's own strike begins.
        patch.removeHurtEntities();
        FightLog.note(player, "He runs after " + enemy.getName().getString() + ".");
    }

    /**
     * One tick of the run, up to the moment in which he raises his fists for the blow. When the enemy has died or gone he runs on the way he
     * was going and strikes the floor: a second part always plays to its end.
     */
    static void turnsAfterHim(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        LivingEntity enemy = cast.target;
        if (time >= BracedSpecials.CHASE_RAISES_HIS_FISTS || enemy == null || !isThere(player, enemy)) {
            return;
        }
        float aside = Mth.wrapDegrees(SpecialPaths.yawTo(player, enemy) - cast.ranTowards);
        float yaw = cast.ranTowards + Mth.clamp(aside, -TURNS_MOST, TURNS_MOST);
        if (Math.abs(Mth.wrapDegrees(yaw - patch.getYRot())) > TURNS_LEAST) {
            patch.setModelYRot(yaw, true);
        }
    }

    /** While the kick lands: seconds until the blow at the end of the run has landed at the latest. */
    static float untilTheBlow(ServerPlayerPatch patch) {
        SpecialCast cast = SpecialMoves.castOf(patch.getOriginal());
        AnimationAccessor<SpecialAnimation> kicks = cast.near == null ? SorcerySpecials.DROPKICK : cast.near;
        SpecialAnimation kick = kicks.get();
        SpecialAnimation run = SorcerySpecials.DROPKICK_CHASE.get();
        float time = Math.max(0.0F, SpecialMoves.timeIn(patch, kicks));
        return kick.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, BracedSpecials.CHASE_FOLLOWS)
            + run.clock(patch).after(BlowOutcome.MISSED).secondsUntil(run.phases[0].contact);
    }

    private static boolean isThere(ServerPlayer player, LivingEntity enemy) {
        return enemy.isAlive() && !enemy.isRemoved() && enemy.level() == player.level();
    }
}
