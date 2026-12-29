package com.sorcery.epicfightsorcery.combat.stance;

import java.util.Map;
import javax.annotation.Nullable;

/**
 * When a sole comes down in a walk or a run of the fighting styles, in seconds of the clip. The step is heard then
 * ({@code effects/sound/StyleSteps}): the author heard steps that did not fit the legs, because the game plays one for
 * every 1.67 blocks of way, whatever the clip shows.
 * <p>
 * <b>A redrawn walk or run needs new numbers here.</b> {@code FootfallsTest} reads the clips and says which.
 *
 * @param lands seconds at which a foot comes down
 * @param lifts seconds at which a foot leaves the floor. Walking backward plays the clip backward, and there it comes down
 */
public record Footfalls(float[] lands, float[] lifts) {

    /** By the name of the clip file. */
    static final Map<String, Footfalls> OF_THE_CLIPS = Map.of(
        "divergent_fist_b_walk", new Footfalls(new float[] {0.0F, 0.35F}, new float[] {0.217F, 0.567F}),
        "divergent_fist_b_run", new Footfalls(new float[] {0.0F, 0.417F}, new float[] {0.183F, 0.6F}),
        "compact_b_walk", new Footfalls(new float[] {0.0F, 0.317F, 0.633F, 0.95F}, new float[] {0.217F, 0.533F, 0.85F, 1.167F}),
        "compact_b_run", new Footfalls(new float[] {0.0F, 0.35F}, new float[] {0.167F, 0.517F}),
        "planted_b_walk", new Footfalls(new float[] {0.0F, 0.4F, 0.8F, 1.2F}, new float[] {0.25F, 0.65F, 1.05F, 1.45F}),
        "planted_b_run", new Footfalls(new float[] {0.0F, 0.467F}, new float[] {0.2F, 0.667F}),
        "loose_b_walk", new Footfalls(new float[] {0.0F, 0.367F, 0.733F, 1.1F}, new float[] {0.217F, 0.583F, 0.95F, 1.317F}),
        "loose_b_run", new Footfalls(new float[] {0.0F, 0.383F}, new float[] {0.183F, 0.567F}));

    /** Null for every clip that is no walk and no run of a fighting style. */
    @Nullable
    public static Footfalls of(String clip) {
        return OF_THE_CLIPS.get(clip.substring(clip.lastIndexOf('/') + 1));
    }

    /**
     * How many feet came down while the clip went from one moment to another. A loop that began anew in between counts
     * right, and a moment asked about twice counts once.
     *
     * @param length   seconds of the clip
     * @param from     where the clip was at the last look
     * @param to       where it is now
     * @param backward whether it is played backward
     */
    public int between(float length, float from, float to, boolean backward) {
        int count = 0;
        for (float fall : backward ? this.lifts : this.lands) {
            float now = backward ? length - fall : fall;
            if (isPassed(now, backward ? length - from : from, backward ? length - to : to)) {
                count++;
            }
        }
        return count;
    }

    private static boolean isPassed(float moment, float from, float to) {
        return from <= to ? from < moment && moment <= to : from < moment || moment <= to;
    }
}
