package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.stance.StanceRules;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import com.sorcery.epicfightsorcery.registry.SorceryWeaponHits;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.entity.ModifyPlayerLivingMotionEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.animation.InitAnimatorEvent;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The pose of the battle-mode stance for a Sorcerer with a weapon in the main hand.
 * <p>
 * A Sorcerer who turns battle mode on takes a stance: for a moment they are slowed, then the
 * Focus gets a small charge (milestone M2, {@code energy/focus/FocusCharge.beginStance}; the author's
 * request). With bare hands nothing has to be done here: {@link EntryIntoStance} shows
 * how he gets ready, and under it lie the stance and the walk of the player's fighting style.
 * A weapon that belongs to the player's style has a stance of its own ({@code combat/weapon/StyleWithWeapon}), and it stays. With any
 * other one Epic Fight would show its idle for that weapon, so while the wind-up lasts this class shows the plain style's
 * stance instead, {@code biped/living/divergent_fist_b_idle}. When the wind-up ends or is cancelled the player is
 * back in Epic Fight's clips.
 * <p>
 * The server knows who is winding up and says so in the synced state of the player
 * ({@code SorceryView.entry}), also to somebody who comes into view half way through.
 * <p>
 * How the pose is swapped. Epic Fight decides every tick what a player is doing ("idle", "walk",
 * "run", ...) and plays the clip registered for that. Two hooks are used:
 * <ol>
 *   <li>When a player's animations are set up ({@code INIT_ANIMATOR}), the stance clip is
 *       registered for the motion "confront". Epic Fight defines that motion and never uses it
 *       for a player, so no clip of Epic Fight's is replaced. This happens once per player,
 *       before a style is known, so there is one stance here and not four.</li>
 *   <li>When Epic Fight has picked the motion of a player
 *       ({@code MODIFY_PLAYER_LIVING_MOTION_BASE}), it is changed to "confront" if
 *       {@link StanceRules#showsStance} says so.</li>
 * </ol>
 * The idle is not replaced as a clip on purpose: every player and every weapon without an idle
 * of its own would get the stance, at all times
 * ({@code docs/research/epic-fight-animator-traps.md}, traps 3.6 and 3.8).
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
    }

    /** Fires when Epic Fight sets up the animations of an entity. Players get the stance clip under "confront". */
    private static void onInitAnimator(InitAnimatorEvent event) {
        if (event.getEntityPatch() instanceof PlayerPatch<?> && SorceryAnimations.DIVERGENT_FIST_B_IDLE != null) {
            event.getAnimator().addLivingAnimation(LivingMotions.CONFRONT, SorceryAnimations.DIVERGENT_FIST_B_IDLE);
        }
    }

    /** Fires every tick for every player this client draws, after Epic Fight picked the motion. */
    private static void onBaseMotion(ModifyPlayerLivingMotionEvent.BaseLayer event) {
        LivingMotion motion = event.getMotion();
        boolean onFeet = motion == LivingMotions.IDLE || motion == LivingMotions.WALK || motion == LivingMotions.RUN;
        boolean windingUp = SorceryPlayers.view(event.getPlayerPatch().getOriginal()).inStance();
        // The clip registered for standing still tells whether a style's moveset is on the hands. Epic
        // Fight's server sends it to everyone who sees the player, so this works for other players too.
        boolean ownStance = windingUp && isOwnStance(
            event.getPlayerPatch().getAnimator().getLivingAnimation(LivingMotions.IDLE, null));
        if (StanceRules.showsStance(windingUp, onFeet, ownStance)) {
            event.setMotion(LivingMotions.CONFRONT);
        }
    }

    /** The stance of a style, with bare hands or with a weapon it knows. */
    private static boolean isOwnStance(AssetAccessor<? extends StaticAnimation> idle) {
        return SorceryFightingStyles.isStyleStance(idle) || SorceryWeaponHits.isStance(idle);
    }
}
