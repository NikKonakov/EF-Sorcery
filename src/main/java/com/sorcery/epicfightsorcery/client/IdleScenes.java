package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.stance.IdleClock;
import com.sorcery.epicfightsorcery.combat.stance.IdleScene;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import com.sorcery.epicfightsorcery.registry.SorceryIdleScenes;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.entity.ModifyPlayerLivingMotionEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;

/**
 * A fighter who stands for a while does something: now and then a habit of his style, and after half a minute he puts
 * the guard away, so that everybody sees that the player is away ({@link SorceryIdleScenes}). {@link IdleClock} counts;
 * this class tells it what is going on, for every player this client draws, and names the scene's motion instead of
 * "idle", the way {@link SeriesGesture} does.
 * <p>
 * <b>What breaks it off.</b> A step, a jump, a blow, a dodge, a parry and a stun by themselves, because they are other
 * motions or clips. Asked for here: a block or an item in use, a swing of the hand, a wound, an enemy near by or one
 * who is after somebody twice as far away, the stance he takes on entering battle mode ({@link EntryIntoStance}), and a
 * running fight, which only the player's own client knows of. Then he
 * goes straight into his guard, in the short blend of every stance and not through the way back, and the count begins
 * anew. Only whoever just looks round takes the guard up again without a hurry, and that too ends with his first step.
 * <p>
 * <b>Everybody sees the same scenes</b> without a message: the dice are the player's id and the moment he began to
 * stand, in steps of five seconds. Somebody who came into view later may see others.
 * <p>
 * Client only: it is drawn and nothing else. The setting {@code style.idle.scenes} turns it off.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class IdleScenes {

    /** Ticks between two looks for an enemy near by. */
    private static final int LOOK_EVERY = 5;
    /** Two clients notice a tick or two apart that a player stands; so the dice only change every this many ticks. */
    private static final int SAME_DICE_FOR = 100;

    /** One entry per player this client draws; it goes with the player. */
    private static final Map<AbstractClientPlayerPatch<?>, Standing> STANDING = new WeakHashMap<>();

    /** What this client knows of one player from tick to tick. */
    private static final class Standing {
        /** Null while he does not stand quietly. */
        @Nullable
        private IdleClock clock;
        @Nullable
        private IdleScene scene;
        private int askedInTick = -1;
        private float roundPlayedUntil;
        private float looksTo;
        private boolean enemyIsNear;

        private void isOver() {
            this.clock = null;
            this.scene = null;
        }
    }

    public IdleScenes() {
        EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_BASE.registerEvent(IdleScenes::onBaseMotion);
    }

    /** Fires for every player this client draws, whenever Epic Fight has picked the motion: up to twice in a tick. */
    private static void onBaseMotion(ModifyPlayerLivingMotionEvent.BaseLayer event) {
        AbstractClientPlayerPatch<?> patch = event.getPlayerPatch();
        Standing standing = STANDING.computeIfAbsent(patch, player -> new Standing());
        if (event.getMotion() != LivingMotions.IDLE || !SorceryConfig.STYLE.idleScenes.get()) {
            standing.isOver();
            return;
        }
        int now = patch.getOriginal().tickCount;
        if (standing.askedInTick != now) {
            standing.askedInTick = now;
            tick(patch, standing);
        }
        if (standing.scene != null) {
            event.setMotion(SorceryIdleScenes.motionOf(standing.scene));
        }
    }

    private static void tick(AbstractClientPlayerPatch<?> patch, Standing standing) {
        Player player = patch.getOriginal();
        AssetAccessor<? extends StaticAnimation> stance = patch.getAnimator().getLivingAnimation(LivingMotions.IDLE, null);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        AssetAccessor<? extends StaticAnimation> clip = playing.getRealAnimation();
        boolean inTheStance = clip.equals(stance);
        if (!SorceryFightingStyles.isStyleStance(stance) || !inTheStance && !SorceryIdleScenes.isScene(clip) || hasSomethingToDo(patch, standing)) {
            standing.isOver();
            return;
        }

        IdleClock.Times times = times();
        if (standing.clock == null) {
            standing.clock = new IdleClock(new SplittableRandom(dice(player)), times);
            standing.looksTo = player.getYHeadRot();
            standing.roundPlayedUntil = 0.0F;
        }

        // A stance is a loop: its clip never ends, its clock jumps back. While Epic Fight blends, neither counts.
        boolean isLoop = inTheStance || standing.scene != null && standing.scene.isLoop();
        float played = !isLoop || playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
        boolean roundIsOver = isLoop ? played < standing.roundPlayedUntil : playing.isEnd();
        standing.roundPlayedUntil = played;
        standing.scene = standing.clock.tick(roundIsOver, times);

        if (Mth.degreesDifferenceAbs(standing.looksTo, player.getYHeadRot()) > SorceryConfig.STYLE.idleLookDegrees.get()) {
            standing.looksTo = player.getYHeadRot();
            standing.scene = standing.clock.lookedRound(times);
        }
    }

    private static boolean hasSomethingToDo(AbstractClientPlayerPatch<?> patch, Standing standing) {
        Player player = patch.getOriginal();
        if (player.tickCount % LOOK_EVERY == 0) {
            double near = SorceryConfig.STYLE.idleEnemyBlocks.get();
            standing.enemyIsNear = !player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(2.0 * near),
                mob -> mob instanceof Enemy && mob.isAlive() && (mob.isAggressive() || mob.distanceTo(player) <= near)).isEmpty();
        }
        return standing.enemyIsNear || player.hurtTime > 0 || player.swinging || BlowPause.hasBusyHands(patch) || patch.currentCompositeMotion == LivingMotions.BLOCK
            || SorceryPlayers.view(player).inCombat() || SorceryPlayers.view(player).inStance();
    }

    private static long dice(Player player) {
        return player.getUUID().getMostSignificantBits() ^ player.getUUID().getLeastSignificantBits()
            ^ player.level().getGameTime() / SAME_DICE_FOR;
    }

    private static IdleClock.Times times() {
        return new IdleClock.Times(SorceryConfig.STYLE.idleVariationRound.get(), SorceryConfig.STYLE.idleAfkSeconds.get(),
            SorceryConfig.STYLE.idleAfkSceneRound.get());
    }
}
