package com.sorcery.epicfightsorcery.entity;

import javax.annotation.Nullable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * The cursed variant of the spider. Built the same way as
 * {@link CursedZombie}; a spider has no conversion to block.
 */
public class CursedSpider extends Spider {

    public CursedSpider(EntityType<? extends CursedSpider> entityType, Level level) {
        super(entityType, level);
    }

    /** Called once when the mob first spawns, not when it loads from disk. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        CurseTraits.applyTo(this);
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        CurseTraits.tickAura(this);
    }
}
