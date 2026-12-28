package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.energy.focus.EntryCue;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Armatures;

/**
 * How a fighter of each style gets ready when he enters battle mode with bare hands (the author's words and his yes).
 * The plain style goes down low and lets the cursed energy burst out of his fists. The Brawler loosens his
 * wrists, pulls one arm across his chest and sinks into his stance out of it. The Powerhouse claps, and the Trickster
 * cracks his neck. The Brawler has two of these, one for each arm, and the server draws which one, so that everybody
 * sees the same arm.
 * <p>
 * {@code energy/focus/FocusCharge} begins the stance and holds it at least as long as the clip runs ({@link #ticks}).
 * {@code client/EntryIntoStance} says when the clip is shown. Each clip ends in the first picture of the style's
 * stance ({@code StanceClipsTest}).
 * <p>
 * A clip lies over the stance, the walk and the run, as a block does: standing, it moves the whole body; walking, only
 * the upper half, and the legs walk on. Its file under {@code data/} says so.
 */
public final class SorceryEntries {
    private SorceryEntries() {}

    /** Seconds the body takes to blend into the clip: short, because the clip itself begins in Epic Fight's own standing pose. */
    private static final float BLEND = 0.05F;

    /** The motions of a style's first and second entry. */
    private static final List<LivingMotion> MOTIONS = List.of(SorceryLivingMotions.SORCERY_ENTER_1, SorceryLivingMotions.SORCERY_ENTER_2);

    /**
     * The style's own stance once more, under a name that is not "idle". Whoever has walked in the middle of the clip and
     * stands still again stands under this name until the clip is over: so the clip leaves him his legs, and they come
     * out of the step into the stance without a jerk.
     */
    public static final LivingMotion AFTER_A_STEP = SorceryLivingMotions.SORCERY_ENTER_AFTER_A_STEP;

    private static final Map<FightingStyle, List<AnimationAccessor<StaticAnimation>>> CLIPS = new EnumMap<>(FightingStyle.class);

    /** The clips of a style, in the order of their numbers. Never empty. */
    public static List<AnimationAccessor<StaticAnimation>> of(FightingStyle style) {
        return CLIPS.get(style);
    }

    /** The motion that plays the style's entry with this number, counted from 1. */
    public static LivingMotion motionOf(int number) {
        return MOTIONS.get(number - 1);
    }

    /** How many game ticks the style's entry with this number runs, with its blend. */
    public static int ticks(FightingStyle style, int number) {
        return (int) Math.ceil((BLEND + of(style).get(number - 1).get().getTotalTime()) * 20.0F - 0.01F);
    }

    /** What is heard and seen in the style's entry, read off its clips. The Brawler gets ready without a sound. */
    public static List<EntryCue> cues(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> List.of(new EntryCue(13, EntryCue.Kind.ENERGY));
            case STEP_IN -> List.of();
            case BRACED -> List.of(new EntryCue(9, EntryCue.Kind.CLAP));
            case FOLDING -> List.of(new EntryCue(6, EntryCue.Kind.CRACK), new EntryCue(14, EntryCue.Kind.CRACK));
        };
    }

    /** Puts the entries of a style into its moveset. */
    static Moveset.Builder addTo(Moveset.Builder moveset, FightingStyle style) {
        for (int number = 1; number <= of(style).size(); number++) {
            moveset.addLivingMotionModifier(motionOf(number), of(style).get(number - 1));
        }
        return moveset.addLivingMotionModifier(AFTER_A_STEP, SorceryFightingStyles.living(style).idle());
    }

    /** Called once, from the mod's one animation builder, last, so that no other clip's id moves. */
    static void build(AnimationBuilder builder) {
        for (FightingStyle style : FightingStyle.values()) {
            List<AnimationAccessor<StaticAnimation>> clips = new ArrayList<>();
            for (String end : fileEnds(style)) {
                String clip = "biped/living/" + SorceryStandardMotions.filePrefix(style) + "_b_" + end;
                clips.add(builder.nextAccessor(clip, (accessor) -> new StaticAnimation(BLEND, false, accessor, Armatures.BIPED)));
            }
            CLIPS.put(style, List.copyOf(clips));
        }
    }

    private static List<String> fileEnds(FightingStyle style) {
        return switch (style) {
            case STEP_IN -> List.of("enter_1", "enter_2");
            case DIVERGENT, BRACED, FOLDING -> List.of("enter");
        };
    }
}
