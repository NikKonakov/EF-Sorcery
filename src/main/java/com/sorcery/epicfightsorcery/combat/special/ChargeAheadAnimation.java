package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/** A stance and a run in the Zone that nobody steers ({@link ZoneRoller}, {@link ZoneBreach}). Up to the push he turns with the player, and from then on he runs straight on, wherever the player looks. */
public final class ChargeAheadAnimation extends ZoneStanceAnimation {

    private final float setsOut;

    /** @param blend seconds out of the run into its first picture */
    public ChargeAheadAnimation(float blend, AnimationAccessor<? extends ChargeAheadAnimation> accessor, SpecialPhases phases, StancePace pace, float ends) {
        super(blend, accessor, phases, pace, ends, () -> SorceryConfig.SPECIAL.lengths(phases).attack(), pace.setsOut());
        this.setsOut = pace.setsOut();
    }

    @Override
    float faces(PlayerPatch<?> patch) {
        return patch.getYRot();
    }

    /** His own client, which moves him, tells the server once which way he runs: the server knows a look only as it was a moment ago. */
    @Override
    public void tick(LivingEntityPatch<?> patch) {
        super.tick(patch);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(getAccessor());
        if (patch instanceof PlayerPatch<?> player && player.getOriginal().isLocalPlayer() && !playing.getAnimation().get().isLinkAnimation()
                && playing.getPrevElapsedTime() < setsOut && playing.getElapsedTime() >= setsOut) {
            player.setModelYRot(player.getYRot(), true);
        }
    }
}
