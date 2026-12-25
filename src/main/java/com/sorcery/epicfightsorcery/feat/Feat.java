package com.sorcery.epicfightsorcery.feat;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/**
 * One feat: a single memorable moment in a real fight that a player can have once (design doc
 * section 9). All feats are listed in {@link Feats}.
 * <p>
 * A feat opens exactly one thing: a step of the cursed energy track or a stage of the technique
 * ladder. Its id is the id of what it opens. The name a player sees is its own and says what the
 * player did (the author's wish of 2026-12-22), so that it cannot be mistaken for the step.
 *
 * @param id     the feat's id, for example {@code epicfight_sorcery:ce_guard}. The player data
 *               stores the ids of the feats a player has
 * @param ceStep the CE step this feat opens, if it opens one
 * @param stage  the technique stage this feat opens, if it opens one
 */
public record Feat(ResourceLocation id, Optional<CeStep> ceStep, Optional<TechniqueStage> stage) {

    /** The lang key of the feat's name, for example {@code feat.epicfight_sorcery.ce_guard}. */
    public String nameKey() {
        return nameKey(id);
    }

    /** The lang key of the one line about what the player does for it. */
    public String descriptionKey() {
        return nameKey(id) + ".desc";
    }

    /** The same key from an id alone. The client uses it for a feat it only knows by id. */
    public static String nameKey(ResourceLocation id) {
        return "feat." + id.getNamespace() + "." + id.getPath();
    }
}
