package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.stance.StanceRules;
import com.sorcery.epicfightsorcery.stance.StanceSync;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.entity.ModifyPlayerLivingMotionEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.animation.InitAnimatorEvent;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * STAND-IN: the pose of the battle-mode stance.
 * <p>
 * A Sorcerer who turns battle mode on takes a stance: for a moment they are slowed, then the
 * Buffer gets a small charge (milestone M2, {@code ce/BufferCharge.beginStance}; the author's
 * request of Dec 20). While that wind-up lasts, this class shows the player in the Divergent
 * Fist stance instead of Epic Fight's idle or walk. It plays the stance clip this mod already
 * has, {@code biped/living/divergent_fist_idle}; nothing new is animated here. When the wind-up
 * ends or is cancelled the player is back in Epic Fight's own clips.
 * <p>
 * The server knows who is winding up; {@code stance/StanceSync} passes that on to the clients.
 * <p>
 * How the pose is swapped. Epic Fight decides every tick what a player is doing ("idle", "walk",
 * "run", ...) and plays the clip registered for that. Two hooks are used:
 * <ol>
 *   <li>When a player's animations are set up ({@code INIT_ANIMATOR}), the stance clip is
 *       registered for the motion "confront". Epic Fight defines that motion and never uses it
 *       for a player, so no clip of Epic Fight's is replaced.</li>
 *   <li>When Epic Fight has picked the motion of a player
 *       ({@code MODIFY_PLAYER_LIVING_MOTION_BASE}), it is changed to "confront" if
 *       {@link StanceRules#showsStance} says so.</li>
 * </ol>
 * The idle is not replaced as a clip on purpose: every player and every weapon without an idle
 * of its own would get the stance, at all times
 * ({@code docs/research/epic-fight-animator-traps.md}, traps 3.6 and 3.8).
 * <p>
 * What roadmap step 3.1 changes: it puts the whole Divergent Fist moveset on a Sorcerer's empty
 * hand, and that moveset uses the same clip as its idle. The wind-up then needs a clip of its
 * own, or this class goes (roadmap question 48).
 * <p>
 * Client only: the pose is drawn here. Epic Fight runs the same code for the other players a
 * client sees, so they are shown in the stance as well.
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorcererStance {

    public SorcererStance() {
        EpicFightEventHooks.Animation.INIT_ANIMATOR.registerEvent(SorcererStance::onInitAnimator);
        EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_BASE.registerEvent(SorcererStance::onBaseMotion);
        // Leaving a world: the list of players in the stance belongs to that world.
        NeoForge.EVENT_BUS.addListener(SorcererStance::onLoggingOut);
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        StanceSync.clearShown();
    }

    /** Fires when Epic Fight sets up the animations of an entity. Players get the stance clip under "confront". */
    private static void onInitAnimator(InitAnimatorEvent event) {
        if (event.getEntityPatch() instanceof PlayerPatch<?> && SorceryAnimations.DIVERGENT_FIST_IDLE != null) {
            event.getAnimator().addLivingAnimation(LivingMotions.CONFRONT, SorceryAnimations.DIVERGENT_FIST_IDLE);
        }
    }

    /** Fires every tick for every player this client draws, after Epic Fight picked the motion. */
    private static void onBaseMotion(ModifyPlayerLivingMotionEvent.BaseLayer event) {
        LivingMotion motion = event.getMotion();
        boolean onFeet = motion == LivingMotions.IDLE || motion == LivingMotions.WALK || motion == LivingMotions.RUN;
        boolean windingUp = StanceSync.isShown(event.getPlayerPatch().getOriginal().getId());
        if (StanceRules.showsStance(windingUp, onFeet)) {
            event.setMotion(LivingMotions.CONFRONT);
        }
    }
}
