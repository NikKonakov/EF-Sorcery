package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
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

    /**
     * Mobs that never count as an opponent in a real fight (roadmap step 2.2):
     * {@code data/epicfight_sorcery/tags/entity_type/feat_excluded.json}. It ships empty. A
     * modpack adds the mobs of other mods that only stand there and take hits, such as a
     * training dummy. The roadmap calls it {@code sorcery:feat_excluded}.
     */
    public static final TagKey<EntityType<?>> FEAT_EXCLUDED = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "feat_excluded"));

    /**
     * Shots a parry with bare hands does not wave aside ({@code combat/guard/ShotAside}):
     * {@code data/epicfight_sorcery/tags/entity_type/not_waved_aside.json}. What breaks on whom it hits, what is thrown to land
     * somewhere, and the shulker's bullet, which would turn round and come back.
     */
    public static final TagKey<EntityType<?>> NOT_WAVED_ASIDE = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "not_waved_aside"));

    /**
     * What a skill of cursed energy hurts with, for the Ancient Vows ({@code energy/vow/VowDamage}):
     * {@code data/epicfight_sorcery/tags/damage_type/energy_skill.json}. The second impact is not in it: it is a part of the punch.
     */
    public static final TagKey<DamageType> ENERGY_SKILL = TagKey.create(
            Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "energy_skill"));

    private SorceryTags() {
    }
}
