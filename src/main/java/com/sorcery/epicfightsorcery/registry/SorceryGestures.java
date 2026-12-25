package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.gameasset.Armatures;

/**
 * What a fighter does when his series is over and the player presses nothing: a second in which he is himself (the
 * author's pick of 2026-12-25). Step-in shakes the blow off with two light hops, Braced straightens up, rolls his
 * shoulders and tips his head aside, Plain breathes out and snaps the guard shut, Folding lets the head roll from
 * one shoulder to the other.
 * <p>
 * Each clip begins and ends in the first picture of the style's stance ({@code StanceClipsTest}). It stands in
 * the moveset under a motion that Epic Fight knows and never uses for a player; {@code client/SeriesGesture} says
 * when it plays. It is only drawn: nothing on the server knows of it.
 */
public final class SorceryGestures {
    private SorceryGestures() {}

    /** Epic Fight's piglins dance under this name. No player ever has it. */
    public static final LivingMotion MOTION = LivingMotions.CELEBRATE;

    /** Seconds the body takes to blend out of the blow. Epic Fight's default for everything that is no attack. */
    private static final float BLEND = 0.15F;

    private static final Map<FightingStyle, AnimationAccessor<StaticAnimation>> GESTURES = new EnumMap<>(FightingStyle.class);

    /** Filled while mods are constructed, long before a moveset is built. */
    public static AnimationAccessor<StaticAnimation> of(FightingStyle style) {
        return GESTURES.get(style);
    }

    /** Whether a clip is the gesture of one of the four styles; null is none. */
    public static boolean isGesture(@Nullable AssetAccessor<? extends StaticAnimation> clip) {
        return clip != null && GESTURES.values().stream().anyMatch(gesture -> gesture.equals(clip));
    }

    /** Called once, from the mod's one animation builder, last, so that no other clip's id moves. */
    static void build(AnimationBuilder builder) {
        for (FightingStyle style : FightingStyle.values()) {
            String clip = "biped/living/" + SorceryStandardMotions.filePrefix(style) + "_b_";
            GESTURES.put(style, builder.nextAccessor(clip + "series_end", (accessor) ->
                new StaticAnimation(BLEND, false, accessor, Armatures.BIPED)));
        }
    }
}
