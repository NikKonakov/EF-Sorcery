package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.stance.IdleScene;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Armatures;

/**
 * What a fighter of each style does when the player lets him stand (the author's words and his yes of 2026-12-25):
 * two short habits in the guard (the Brawler hops from side to side, the Powerhouse clenches his fists), and another
 * way of standing for a player who is away. Then the plain style folds its arms and waits, the Brawler has his hands
 * behind his head, the Powerhouse his on his belt, and the Trickster squats.
 * <p>
 * Every scene stands in the moveset under a motion of its own ({@link SorceryLivingMotions}), which Epic Fight never
 * names by itself; {@code client/IdleScenes} says when one plays. They are only drawn: nothing on the server knows of
 * them. {@code StanceClipsTest} holds their first and last pictures together.
 */
public final class SorceryIdleScenes {
    private SorceryIdleScenes() {}

    /** Seconds the body takes to blend into a scene. Epic Fight's default for everything that is no attack. */
    private static final float BLEND = 0.15F;

    private static final Map<FightingStyle, Map<IdleScene, AnimationAccessor<StaticAnimation>>> CLIPS = new EnumMap<>(FightingStyle.class);

    /** The clips of a style. Filled while mods are constructed, long before a moveset is built. */
    public static Map<IdleScene, AnimationAccessor<StaticAnimation>> of(FightingStyle style) {
        return CLIPS.get(style);
    }

    /** The motion that plays a scene. */
    public static LivingMotion motionOf(IdleScene scene) {
        return switch (scene) {
            case VARIATION_1 -> SorceryLivingMotions.SORCERY_IDLE_VARIATION_1;
            case VARIATION_2 -> SorceryLivingMotions.SORCERY_IDLE_VARIATION_2;
            case AFK_IN -> SorceryLivingMotions.SORCERY_AFK_IN;
            case AFK_LOOP -> SorceryLivingMotions.SORCERY_AFK_LOOP;
            case AFK_1 -> SorceryLivingMotions.SORCERY_AFK_1;
            case AFK_2 -> SorceryLivingMotions.SORCERY_AFK_2;
            case AFK_OUT -> SorceryLivingMotions.SORCERY_AFK_OUT;
        };
    }

    /** Whether a clip is a scene of one of the four styles; null is none. */
    public static boolean isScene(@Nullable AssetAccessor<? extends StaticAnimation> clip) {
        return clip != null && CLIPS.values().stream().flatMap(scenes -> scenes.values().stream()).anyMatch(scene -> scene.equals(clip));
    }

    /** Puts the scenes of a style into its moveset. */
    static Moveset.Builder addTo(Moveset.Builder moveset, FightingStyle style) {
        of(style).forEach((scene, clip) -> moveset.addLivingMotionModifier(motionOf(scene), clip));
        return moveset;
    }

    /** Called once, from the mod's one animation builder, after the older clips, so that none of their ids moves. */
    static void build(AnimationBuilder builder) {
        for (FightingStyle style : FightingStyle.values()) {
            Map<IdleScene, AnimationAccessor<StaticAnimation>> scenes = new EnumMap<>(IdleScene.class);
            for (IdleScene scene : IdleScene.values()) {
                String clip = "biped/living/" + SorceryStandardMotions.filePrefix(style) + "_b_" + fileEnd(scene);
                scenes.put(scene, builder.nextAccessor(clip, (accessor) -> new StaticAnimation(BLEND, scene.isLoop(), accessor, Armatures.BIPED)));
            }
            CLIPS.put(style, scenes);
        }
    }

    private static String fileEnd(IdleScene scene) {
        return switch (scene) {
            case VARIATION_1 -> "idle_var_1";
            case VARIATION_2 -> "idle_var_2";
            case AFK_IN -> "afk_in";
            case AFK_LOOP -> "afk_loop";
            case AFK_1 -> "afk_1";
            case AFK_2 -> "afk_2";
            case AFK_OUT -> "afk_out";
        };
    }
}
