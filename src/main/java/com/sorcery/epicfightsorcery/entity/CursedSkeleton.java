package com.sorcery.epicfightsorcery.entity;

import javax.annotation.Nullable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * The cursed variant of the skeleton. Built the same way as
 * {@link CursedZombie}.
 * <p>
 * The damage multiplier of the curse applies to its melee hits. Arrow damage
 * comes from the arrow, not from the mob's attack damage, so its shots are
 * as strong as a vanilla skeleton's.
 */
public class CursedSkeleton extends Skeleton {

    public CursedSkeleton(EntityType<? extends CursedSkeleton> entityType, Level level) {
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

    /** A vanilla skeleton freezes into a Stray in powder snow, which would lose the curse. */
    @Override
    protected void doFreezeConversion() {
        // Left empty on purpose: a Cursed Skeleton never converts.
    }
}
