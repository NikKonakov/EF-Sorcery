package com.sorcery.epicfightsorcery.book;

import java.util.List;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.resources.ResourceLocation;

/**
 * The feats the book lists on its Feats tab, in display order.
 * <p>
 * The player data stores only the feats a player has done. The tab also shows
 * the ones not done yet, as "???", so it needs the full list from somewhere.
 * This class is that list until roadmap step 2.3 adds the real feat registry;
 * replace it with the registry then.
 * <p>
 * The seven ids are the v0.1 feats from the design doc (sections 5 and 7),
 * named after what each one unlocks. The lang file has a name and a
 * description for each: {@code feat.epicfight_sorcery.<id>}.
 */
public final class BookFeats {

    public static final List<ResourceLocation> ALL = List.of(
            id("ce_guard"), id("ce_rush"), id("black_flash"),
            id("spark"), id("control"), id("mastery"), id("maximum")
    );

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, path);
    }

    private BookFeats() {
    }
}
