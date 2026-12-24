package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.fist.KeptClick;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;

/**
 * Looks at the hit the player is in when a click for the next one comes too early, and says how long
 * the click has to be kept ({@link KeptClick}). Asked by {@code mixin/client/ControlEngineMixin}.
 */
public final class EarlyPunch {
    private EarlyPunch() {}

    /**
     * @param epicFightsTicks how long Epic Fight is about to keep the click; the answer in every other
     *                        case: a weapon, a sprint or air attack, a special, no attack at all
     */
    public static int ticksToKeep(LocalPlayerPatch patch, int epicFightsTicks) {
        if (patch == null) {
            return epicFightsTicks;
        }
        AnimationPlayer playing = patch.getClientAnimator().getPlayerFor(null);
        // "Real animation": while Epic Fight blends into a clip, this is the clip it blends into.
        if (!(playing.getRealAnimation().get() instanceof AttackAnimation hit)
                || !SorceryStyleHits.isGroundHit(playing.getRealAnimation())) {
            return epicFightsTicks;
        }
        DynamicAnimation running = playing.getAnimation().get();
        float next = hit.phases[0].recovery;
        // The blend has a clock of its own; the hit begins when it is over.
        float left = running.isLinkAnimation()
            ? running.getTotalTime() - playing.getElapsedTime() + next
            : next - playing.getElapsedTime();
        return KeptClick.ticks(left, running.getPlaySpeed(patch, running), epicFightsTicks);
    }
}
