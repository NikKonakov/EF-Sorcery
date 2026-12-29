package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.AnimationManager.AnimationRegistryEvent;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.gameasset.Armatures;

/**
 * The studies: drawings of possible new moves that the author looks at before anything is built from them. No key gives them and no move uses
 * them; a command plays them:
 * {@code /epicfight animator play @s epicfight_sorcery:biped/lab/planted_crossbar}
 * <p>
 * They are here and not in {@code registry/SorceryAnimations} because the built jar must hold none of them: the development runs load this
 * source folder, the jar is made without it. The command finds only what is registered, so the files alone would not do.
 * <p>
 * Each is a plain {@link ActionAnimation}: it takes the player along its way and holds him while it lasts, and it hits nobody.
 */
@Mod(EpicFightSorcery.MOD_ID)
public final class StudyClips {

    /** Seconds the body takes from the stance into the first picture. */
    private static final float BLEND = 0.15F;

    private static final List<AnimationAccessor<ActionAnimation>> ALL = new ArrayList<>();

    /** The last priority: a clip gets its number by its turn, so every clip of the mod keeps the number it has in the built jar. */
    public StudyClips(IEventBus modEventBus) {
        modEventBus.addListener(EventPriority.LOWEST, StudyClips::register);
    }

    /**
     * {@code newBuilder} takes each mod id only once, and the mod itself has used it. The list behind it takes a second builder, and the id has
     * to be the mod's own: a dedicated server looks for the file of a clip in the mod whose id it carries.
     */
    private static void register(AnimationRegistryEvent event) {
        event.getBuilders().add(new AnimationBuilder(EpicFightSorcery.MOD_ID, StudyClips::build));
    }

    private static void build(AnimationBuilder builder) {
        ALL.add(builder.nextAccessor("biped/lab/compact_angle_entry", StudyClips::study));
        ALL.add(builder.nextAccessor("biped/lab/planted_drive", StudyClips::study));
        ALL.add(builder.nextAccessor("biped/lab/planted_crossbar", StudyClips::study));
        ALL.add(builder.nextAccessor("biped/lab/chase_false_line", StudyClips::study));
        ALL.add(builder.nextAccessor("biped/lab/chase_over_line", StudyClips::study));
        ALL.add(builder.nextAccessor("biped/lab/divergent_fist_closed_landing", StudyClips::study));
    }

    private static ActionAnimation study(AnimationAccessor<ActionAnimation> clip) {
        return new ActionAnimation(BLEND, clip, Armatures.BIPED);
    }

    static List<AnimationAccessor<ActionAnimation>> all() {
        return Collections.unmodifiableList(ALL);
    }
}
