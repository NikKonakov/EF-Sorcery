package com.sorcery.epicfightsorcery.registry;

import static com.sorcery.epicfightsorcery.registry.SpecialParts.BLEND;

import com.sorcery.epicfightsorcery.combat.special.HeavyImpact;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.KnockdownAnimation;
import yesman.epicfight.api.animation.types.LongHitAnimation;
import yesman.epicfight.api.utils.TimePairList;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;

/**
 * The clips of whoever a special move has met: thrown, staggered, folded over, dead.
 * {@link SorcerySpecials} registers them.
 */
final class SpecialFalls {
    private SpecialFalls() {}

    /** In {@link SorcerySpecials#FOLDED_OVER_THE_HOOK}: the pictures over the fist, and he steps back until then. */
    static final float OVER_THE_FIST = 0.050F;
    static final float GIVES_WAY_UNTIL = 0.340F;
    /** In {@link SorcerySpecials#KICKED_OVER_RIGHT}, the other one and {@link SorcerySpecials#KICKED_OFF}: up to here he is folded over the leg. */
    static final float FOLDED_OVER_THE_LEG = 0.240F;
    /** In {@link SorcerySpecials#DRIVEN_INTO_THE_FLOOR}: up to here he hangs at the brow. */
    static final float HANGS_AT_THE_BROW = 0.030F;
    /** In {@link SorcerySpecials#FLIPPED}: up to here he hangs over the arm. */
    private static final float HANGS_OVER_THE_ARM = 0.035F;

    static LongHitAnimation pressedDown(AnimationAccessor<LongHitAnimation> clip) {
        LongHitAnimation pressed = new LongHitAnimation(BLEND, clip, Armatures.BIPED);
        pressed.addProperty(ActionAnimationProperty.COORD_GET, (self, patch, sheet, before, now) -> new Vec3f());
        return pressed;
    }

    /** Over the arm and onto the back; only the push moves him, the way the Powerhouse flies. */
    static <A extends LongHitAnimation> A turnsOverTheArm(A fall) {
        fall.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        fall.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        return HeavyImpact.foldsFirst(staysAtTheFist(fall), HANGS_OVER_THE_ARM, SpecialHit.AIR_LARIAT);
    }

    /** Whoever the leg has met: folded over sideways as long as the impact lasts, then he tips over, lies, and gets up. */
    static KnockdownAnimation kickedOver(AnimationAccessor<KnockdownAnimation> clip) {
        KnockdownAnimation fall = new KnockdownAnimation(BLEND, clip, Armatures.BIPED);
        fall.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        fall.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        return HeavyImpact.foldsFirst(staysAtTheFist(fall), FOLDED_OVER_THE_LEG, SpecialHit.CARTWHEEL_KICK);
    }

    /** Epic Fight stops a falling enemy where he stands, in every tick, so a push would do nothing. */
    static KnockdownAnimation thrown(AnimationAccessor<KnockdownAnimation> clip) {
        KnockdownAnimation thrown = epicFightsKnockdown(clip);
        thrown.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        thrown.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        return thrown;
    }

    /**
     * Epic Fight's long stagger moves whoever plays it 0.9 blocks back by itself and takes every push
     * away. Here it is the other way round, so that the blocks in the config are the blocks he goes.
     */
    static LongHitAnimation staggered(AnimationAccessor<LongHitAnimation> clip) {
        LongHitAnimation staggered = new LongHitAnimation(BLEND, clip, Armatures.BIPED)
            .setResourceLocation(Animations.BIPED_HIT_LONG.registryName().getNamespace(), Animations.BIPED_HIT_LONG.registryName().getPath());
        staggered.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        staggered.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        staggered.addProperty(ActionAnimationProperty.COORD_GET, (self, patch, sheet, before, now) -> new Vec3f());
        return staggered;
    }

    /** A clip of our own for the enemy, with the rules of {@link #staggered}. */
    static LongHitAnimation bounced(AnimationAccessor<LongHitAnimation> clip) {
        LongHitAnimation bounced = new LongHitAnimation(BLEND, clip, Armatures.BIPED);
        bounced.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        bounced.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        return bounced;
    }

    /** Folded over the leg as long as the impact lasts; then the push alone takes him along, until he is on his feet again. */
    static LongHitAnimation kickedOff(AnimationAccessor<LongHitAnimation> clip) {
        return HeavyImpact.foldsFirst(staysAtTheFist(bounced(clip)), FOLDED_OVER_THE_LEG, SpecialHit.AIR_KICK);
    }

    /** Epic Fight's death, which begins like its knockdown, but a push still moves him. */
    static LongHitAnimation diesThrown(AnimationAccessor<LongHitAnimation> clip) {
        return dies(new LongHitAnimation(BLEND, clip, Armatures.BIPED)
            .setResourceLocation(Animations.BIPED_DEATH.registryName().getNamespace(), Animations.BIPED_DEATH.registryName().getPath()));
    }

    /** What makes a clip a death in which only a push moves him. */
    static LongHitAnimation dies(LongHitAnimation dies) {
        dies.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        dies.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        // Or Epic Fight begins its own once more when the news of the death arrives after this.
        dies.addProperty(ActionAnimationProperty.IS_DEATH_ANIMATION, true);
        return dies;
    }

    /**
     * Epic Fight's falls move whoever plays them a block back by themselves, half of it at once. Here only the push moves
     * him. The clip does not even move him by nothing: after such a move the game takes him for somebody in the air, in
     * every tick, and he would glide over the floor on his back as over ice.
     */
    static <A extends LongHitAnimation> A staysAtTheFist(A fall) {
        fall.addProperty(ActionAnimationProperty.MOVE_ON_LINK, false);
        fall.addProperty(ActionAnimationProperty.MOVE_TIME, TimePairList.create());
        return fall;
    }

    /** A second registration of Epic Fight's own knockdown file, read from Epic Fight and not copied. */
    private static KnockdownAnimation epicFightsKnockdown(AnimationAccessor<KnockdownAnimation> clip) {
        return new KnockdownAnimation(BLEND, clip, Armatures.BIPED)
            .setResourceLocation(Animations.BIPED_KNOCKDOWN.registryName().getNamespace(), Animations.BIPED_KNOCKDOWN.registryName().getPath());
    }
}
