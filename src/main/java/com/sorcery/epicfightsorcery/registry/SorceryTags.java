package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * The mod's tags. A tag is a named list that lives in a data file, so a
 * datapack can add to it without touching the code.
 */
public final class SorceryTags {

    /**
     * Every Cursed mob: {@code data/epicfight_sorcery/tags/entity_type/cursed_mobs.json}.
     * The roadmap calls it {@code sorcery:cursed_mobs}; ids in this mod use the
     * {@code epicfight_sorcery} namespace.
     */
    public static final TagKey<EntityType<?>> CURSED_MOBS = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "cursed_mobs"));

    /**
     * Structures where Cursed mobs are common:
     * {@code data/epicfight_sorcery/tags/worldgen/structure/cursed_grounds.json}.
     */
    public static final TagKey<Structure> CURSED_GROUNDS = TagKey.create(
            Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "cursed_grounds"));

    private SorceryTags() {
    }
}
