package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.special.TurnRound;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Mahito goes round an enemy and then looks back at him. The player's view goes round with him, over
 * a third of a second, or the next punch would go away from the enemy. It turns over the side on
 * which the enemy is passed, so he stays in the picture as long as possible. The mouse still works
 * meanwhile: this only adds to it. With Epic Fight's lock-on the camera follows the enemy by itself,
 * and only the player is turned here.
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class RoundCamera {

    /** How much of the half circle is done in the clip that plays now, 0 to 1. */
    private static float done;

    public RoundCamera() {
        NeoForge.EVENT_BUS.addListener(RoundCamera::beforeFrame);
    }

    /** In every picture and not in every tick, as the mouse does it: the player's view is not smoothed between ticks. */
    private static void beforeFrame(RenderFrameEvent.Pre event) {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch == null) {
            done = 0.0F;
            return;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        boolean right = playing.getAnimation().get() == SorcerySpecials.CHASE_ROUND_RIGHT.get();
        if (!right && playing.getAnimation().get() != SorcerySpecials.CHASE_ROUND_LEFT.get()) {
            done = 0.0F;
            return;
        }
        float seconds = Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(false), playing.getPrevElapsedTime(), playing.getElapsedTime());
        float now = TurnRound.viewTurned(seconds);
        if (now <= done) {
            return;
        }
        // To the right of the enemy he passes him on his left, so the view goes round to the left.
        float step = (now - done) * (right ? -180.0F : 180.0F);
        done = now;
        LocalPlayer player = patch.getOriginal();
        player.setYRot(player.getYRot() + step);
        player.yRotO += step;
        EpicFightCameraAPI camera = EpicFightCameraAPI.getInstance();
        if (camera.isTPSMode() && !camera.isLockingOnTarget()) {
            camera.setCameraYRot(camera.getCameraYRot() + step);
        }
    }
}
