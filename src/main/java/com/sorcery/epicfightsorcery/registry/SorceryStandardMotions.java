package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.EnumMap;
import java.util.Map;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.LongHitAnimation;
import yesman.epicfight.api.animation.types.MovementAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.gameasset.Armatures;

/**
 * The everyday movements of a bare-handed Sorcerer besides standing, walking and running:
 * crouching, a crouched step, a jump, a fall and the landing after a high fall. Each fighting
 * style has its own five (the author's request of 2026-12-23).
 * <p>
 * Why they exist: without them Epic Fight plays its own clips here, made for its own idle. The
 * arms then drop out of the style's guard at every crouch and every jump and snap back after it.
 * Swimming, climbing, riding, flying, eating, drinking and digging stay Epic Fight's: they were
 * looked at next to the four stances and fit.
 * <p>
 * Registered here and not in {@code SorceryAnimations}, because twenty clips that differ only in
 * their name fit one loop. {@code SorceryAnimations.registerAnimations} calls {@link #build} last,
 * so no other clip's id moves. The clips are used by {@code SorceryMovesets} (plain style) and
 * {@code SorceryFightingStyles} (the three character styles).
 */
public final class SorceryStandardMotions {
    private SorceryStandardMotions() {}

    /**
     * One style's five clips.
     *
     * @param kneel   crouching on the spot; Epic Fight calls this motion "kneel"
     * @param sneak   walking while crouched
     * @param jump    from the take-off to just before the feet are down again
     * @param fall    falling faster than a normal jump ends, a loop
     * @param landing after a fall that hurts; the player cannot act while it plays
     */
    public record Motions(AnimationAccessor<StaticAnimation> kneel,
                          AnimationAccessor<MovementAnimation> sneak,
                          AnimationAccessor<StaticAnimation> jump,
                          AnimationAccessor<StaticAnimation> fall,
                          AnimationAccessor<LongHitAnimation> landing) {}

    /** Seconds the body takes to blend into a crouch, a crouched step or a fall. Epic Fight's own default. */
    private static final float LIVING_BLEND = 0.15F;
    /** The jump and the landing start faster. Both numbers are those of Epic Fight's own two clips. */
    private static final float JUMP_BLEND = 0.083F;
    private static final float LANDING_BLEND = 0.03F;

    /**
     * What the game's walk animation speed settles at while a player sneaks: blocks per tick times 4.
     * Walking covers 4.317 blocks per second and sneaking three tenths of that.
     */
    static final float SNEAKING_WALK_SPEED = 4.317F * 0.3F / 20.0F * 4.0F;

    /**
     * Plays the crouched step exactly as fast as the player moves, so the planted foot stays where
     * it is on the ground, also with Swift Sneak. Epic Fight's own rule for walking clips
     * ({@code MovementAnimation.getPlaySpeed}) would play a clip at 0.30 times its speed here: it is
     * made for walking. The clip could be written that much shorter instead, but then it would hold
     * only a third of the key frames for a step the player sees in full.
     * <p>
     * The short blend into the clip counts as playing too and keeps its own length.
     */
    private static final PlaybackSpeedModifier STEP_WITH_THE_GROUND = (self, entitypatch, speed, prevElapsedTime, elapsedTime) ->
        self.isLinkAnimation() ? speed : sneakPlaySpeed(entitypatch.getOriginal().walkAnimation.speed());

    private static final Map<FightingStyle, Motions> MOTIONS = new EnumMap<>(FightingStyle.class);

    /** The five clips of a style. Filled while mods are constructed, long before a moveset is built. */
    public static Motions of(FightingStyle style) {
        return MOTIONS.get(style);
    }

    /** Whether a clip is the landing of one of the four styles. */
    public static boolean isLanding(AssetAccessor<? extends StaticAnimation> clip) {
        return MOTIONS.values().stream().anyMatch(motions -> motions.landing().equals(clip));
    }

    /** 1.0 at the normal sneaking speed, for which the clips are made. */
    public static float sneakPlaySpeed(float walkAnimationSpeed) {
        return walkAnimationSpeed / SNEAKING_WALK_SPEED;
    }

    /** Called once, from the mod's one animation builder. */
    static void build(AnimationBuilder builder) {
        for (FightingStyle style : FightingStyle.values()) {
            String clip = "biped/living/" + filePrefix(style) + "_b_";
            MOTIONS.put(style, new Motions(
                builder.nextAccessor(clip + "kneel", (accessor) ->
                    new StaticAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED)),
                builder.nextAccessor(clip + "sneak", (accessor) -> sneak(accessor)),
                builder.nextAccessor(clip + "jump", (accessor) ->
                    new StaticAnimation(JUMP_BLEND, false, accessor, Armatures.BIPED)),
                builder.nextAccessor(clip + "fall", (accessor) ->
                    new StaticAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED)),
                // The class of Epic Fight's own landing: it locks the player for the whole clip. The clips
                // are as long as Epic Fight's (0.833 s), so a high fall costs a Sorcerer no more than before.
                // Their files under data/ give them the low priority of Epic Fight's landing; without one the
                // class takes the highest and would switch off the arms' layers. Riders: fist/MountedLanding.
                builder.nextAccessor(clip + "landing", (accessor) ->
                    new LongHitAnimation(LANDING_BLEND, accessor, Armatures.BIPED))));
        }
    }

    private static MovementAnimation sneak(AnimationAccessor<MovementAnimation> accessor) {
        MovementAnimation animation = new MovementAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED);
        animation.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, STEP_WITH_THE_GROUND);
        return animation;
    }

    /** The clip files carry the animation side's names of the styles. */
    private static String filePrefix(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> "divergent_fist";
            case STEP_IN -> "compact";
            case BRACED -> "planted";
            case FOLDING -> "loose";
        };
    }
}
