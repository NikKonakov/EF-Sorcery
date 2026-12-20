package com.sorcery.epicfightsorcery.book;

import net.minecraft.resources.ResourceLocation;

/**
 * One line of the Feats tab: a feat's id and whether this player has done it. The ids come
 * from the feat registry, {@code feat/Feats}.
 * The book shows a feat that is not done as "???".
 */
public record BookFeat(ResourceLocation id, boolean done) {

    /** For example "feat.epicfight_sorcery.ce_guard". */
    public String nameKey() {
        return "feat." + this.id.getNamespace() + "." + this.id.getPath();
    }

    public String descriptionKey() {
        return this.nameKey() + ".desc";
    }
}
