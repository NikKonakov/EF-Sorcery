package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.stance.StanceRules;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.entity.ModifyPlayerLivingMotionEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.animation.InitAnimatorEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * STAND-IN until roadmap step 3.1 gives a Sorcerer's empty hand the whole Divergent Fist moveset.
 * <p>
 * A Sorcerer with an empty main hand who stands still in battle mode takes the Divergent Fist
 * fighting stance instead of Epic Fight's plain idle (the author's request of Dec 20: "when I
 * turn battle mode on as a Sorcerer, I get into the Divergent Fist stance"). It plays the stance
 * clip this mod already has, {@code biped/living/divergent_fist_idle}; nothing new is animated
 * here. Only the standing pose changes: walking, running and the punches stay Epic Fight's own
 * until step 3.1. Step 3.1 makes this class unnecessary, because the moveset brings the same
 * clip as its idle; delete the class then.
 * <p>
 * How it works. Epic Fight decides every tick what a player is doing ("idle", "walk", "run", ...)
 * and plays the clip registered for that. Two hooks are used:
 * <ol>
 *   <li>When a player's animations are set up ({@code INIT_ANIMATOR}), the stance clip is
 *       registered for the motion "confront". Epic Fight defines that motion and never uses it
 *       for a player, so no clip of Epic Fight's is replaced.</li>
 *   <li>When Epic Fight has picked "idle" for a player
 *       ({@code MODIFY_PLAYER_LIVING_MOTION_BASE}), it is changed to "confront" if
 *       {@link StanceRules#takesStance} says so.</li>
 * </ol>
 * The plain idle is not replaced as a clip on purpose: a Human and every weapon without an idle
 * of its own would get the stance too.
 * <p>
 * Client only: the pose is drawn here, the server does not need to know it. Epic Fight runs the
 * same code for the other players a client sees, so they are shown in the stance as well.
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorcererStance {

    public SorcererStance() {
        EpicFightEventHooks.Animation.INIT_ANIMATOR.registerEvent(SorcererStance::onInitAnimator);
        EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_BASE.registerEvent(SorcererStance::onBaseMotion);
    }

    /** Fires when Epic Fight sets up the animations of an entity. Players get the stance clip under "confront". */
    private static void onInitAnimator(InitAnimatorEvent event) {
        if (event.getEntityPatch() instanceof PlayerPatch<?> && SorceryAnimations.DIVERGENT_FIST_IDLE != null) {
            event.getAnimator().addLivingAnimation(LivingMotions.CONFRONT, SorceryAnimations.DIVERGENT_FIST_IDLE);
        }
    }

    /** Fires every tick for every player this client draws, after Epic Fight picked the motion. */
    private static void onBaseMotion(ModifyPlayerLivingMotionEvent.BaseLayer event) {
        AbstractClientPlayerPatch<?> patch = event.getPlayerPatch();
        Player player = patch.getOriginal();
        boolean standingStill = event.getMotion() == LivingMotions.IDLE;
        if (StanceRules.takesStance(
                SorceryPlayers.isSorcerer(player), patch.isEpicFightMode(), player.getMainHandItem().isEmpty(), standingStill)) {
            event.setMotion(LivingMotions.CONFRONT);
        }
    }
}
