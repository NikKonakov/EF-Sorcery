package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** For how long a skill of cursed energy works, as far as it is seen on the player: until the last blow of its clip is over, or for a moment when it has none. */
final class SkillInUse {

    /** It goes on for so many seconds after the last blow could first meet somebody. */
    private static final float GOES_ON_AFTER = 0.12F;
    /** The word that a skill begins may come so many seconds before its clip. */
    private static final float WAITS = 0.30F;
    /** Seconds for a skill that happens at once and has no blow of its own. */
    private static final float AT_ONCE = 0.45F;

    private final LivingEntityPatch<?> patch;
    /** It was used, and is not yet taken up by a picture. */
    private boolean isNew;
    private boolean hasBlow;
    /** When it began; below 0 = none. */
    private float from = -1.0F;

    SkillInUse(LivingEntityPatch<?> patch) {
        this.patch = patch;
    }

    /** @param hasBlow it comes with a blow of his own */
    void begins(boolean hasBlow) {
        this.isNew = true;
        this.hasBlow = hasBlow;
    }

    /** What was used and is not to be seen yet is not seen at all. */
    void forgetsANewOne() {
        isNew = false;
    }

    /** Asked in every picture. */
    boolean goesOn(float seconds) {
        if (isNew) {
            isNew = false;
            from = seconds;
        }
        if (from < 0.0F) {
            return false;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        boolean goesOn = !hasBlow ? seconds - from < AT_ONCE
            : seconds - from < WAITS || playing.getRealAnimation().get() instanceof AttackAnimation attack && isBefore(playing, attack);
        if (!goesOn) {
            from = -1.0F;
        }
        return goesOn;
    }

    /** Is the last blow of this clip not over yet? */
    static boolean isBefore(AnimationPlayer playing, AttackAnimation attack) {
        // In the struck pose the clip hardly goes on: that is no part of the blow any more.
        float stands = BlowPause.of(attack).map(BlowPause::standsAt).orElse(Float.MAX_VALUE);
        return playing.getAnimation().get().isLinkAnimation() || playing.getElapsedTime() < Math.min(stands, attack.phases[attack.phases.length - 1].contact + GOES_ON_AFTER);
    }
}
