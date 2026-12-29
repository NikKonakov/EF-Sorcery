package com.sorcery.epicfightsorcery.combat.special;

import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A stance in which the player does not move from the spot until it is over (the author: "I need the player himself to stand completely, and the field of
 * view not to change with it"). He may still turn. Two things moved him before:
 * <ul>
 *   <li>The sway of the hips in the clip: Epic Fight moves the player along with it, and {@link #staysOnTheSpot} does not. The feet give by as much as
 *       the hips sway, a few hundredths of a block, and up to a fifth in the two widest of the rare stances.</li>
 *   <li>What was left of a run or of a push. A player's own game moves him, so that is stopped there: {@code client/StillInTheStance}.</li>
 * </ul>
 */
public interface StandsStill {

    /** For the constructor of such a clip. */
    static <A extends ActionAnimation & StandsStill> void staysOnTheSpot(A clip) {
        // Not with a way of its own in COORD: then the hips would keep their place in the clip and jump where another clip begins.
        clip.addProperty(ActionAnimationProperty.COORD_GET, (self, patch, sheet, before, now) -> new Vec3f());
    }

    /** Is he in such a stance, or on the way into it, and not free yet? */
    static boolean holds(LivingEntityPatch<?> patch) {
        return patch.getEntityState().movementLocked() && !patch.getAnimator().getPlayerFor(null).isEnd()
            && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof StandsStill;
    }

    /** What is left of this speed: he goes on falling, and nothing else. */
    static Vec3 withoutTheRun(Vec3 speed) {
        return new Vec3(0.0, speed.y, 0.0);
    }
}
