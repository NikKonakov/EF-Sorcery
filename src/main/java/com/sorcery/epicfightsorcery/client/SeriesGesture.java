package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.SorceryGestures;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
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
 * Shows a style's gesture ({@link SorceryGestures}) when the last hit of a series is over and the player has
 * pressed nothing.
 * <p>
 * Epic Fight decides every tick what a player is doing and plays the clip registered for that. When a clip has run
 * to its end and he only stands there, it would go back to the stance; at that moment, after the last hit of a
 * series, this class names the gesture's motion instead, and goes on naming it until the gesture is over. So
 * nothing has to be remembered for a player, and other players are shown the same way.
 * <p>
 * <b>Everything breaks it off,</b> because nothing knows of it: a hit, a special, a dodge and a stun play their own
 * clips, a step, a jump and crouching are other motions, and a block or food in the hands is asked for here. It never
 * runs into a series either: the last hit has to be over with its pause and its way back, and whoever goes on
 * fighting has pressed a key long before.
 * <p>
 * Client only: it is drawn and nothing else. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a
 * game client. The setting {@code style.seriesGesture} turns it off.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SeriesGesture {

    public SeriesGesture() {
        EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_BASE.registerEvent(SeriesGesture::onBaseMotion);
    }

    /** Fires for every player this client draws, whenever Epic Fight has picked the motion. */
    private static void onBaseMotion(ModifyPlayerLivingMotionEvent.BaseLayer event) {
        if (event.getMotion() == LivingMotions.IDLE && playsNow(event.getPlayerPatch()) && SorceryConfig.STYLE.seriesGesture.get()) {
            event.setMotion(SorceryGestures.MOTION);
        }
    }

    private static boolean playsNow(AbstractClientPlayerPatch<?> patch) {
        AssetAccessor<? extends StaticAnimation> gesture = patch.getAnimator().getLivingAnimation(SorceryGestures.MOTION, null);
        if (!SorceryGestures.isGesture(gesture)) {
            return false;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        // While Epic Fight blends into the gesture, the gesture counts as the real clip already.
        boolean goesOn = !playing.isEnd() && gesture.equals(playing.getRealAnimation());
        boolean seriesIsOver = playing.isEnd() && SorceryStyleHits.endsASeries(playing.getRealAnimation());
        return (goesOn || seriesIsOver) && !BlowPause.hasBusyHands(patch) && patch.currentCompositeMotion != LivingMotions.BLOCK;
    }
}
