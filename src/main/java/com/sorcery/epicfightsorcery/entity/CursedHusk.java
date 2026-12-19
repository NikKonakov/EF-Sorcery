package com.sorcery.epicfightsorcery.entity;

import javax.annotation.Nullable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * The cursed variant of the husk, the desert zombie that does not burn in
 * daylight. Built the same way as {@link CursedZombie}.
 */
public class CursedHusk extends Husk {

    public CursedHusk(EntityType<? extends CursedHusk> entityType, Level level) {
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

    /** A vanilla husk turns into a zombie under water, which would lose the curse. */
    @Override
    protected boolean convertsInWater() {
        return false;
    }
}
