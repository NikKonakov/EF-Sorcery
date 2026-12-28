package com.sorcery.epicfightsorcery.world.entity;

import javax.annotation.Nullable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * The cursed variant of the zombie. It behaves like a vanilla zombie and
 * adds the shared curse from {@link CurseTraits}.
 * <p>
 * It is its own entity type, not a tagged vanilla zombie: Epic Fight builds a
 * mob's fighting style before saved tags are loaded, so only a separate type
 * is recognised reliably (step 5.2 in docs/plan/steps.md).
 */
public class CursedZombie extends Zombie {

    public CursedZombie(EntityType<? extends CursedZombie> entityType, Level level) {
        super(entityType, level);
    }

    /**
     * Called once when the mob first spawns (egg, natural spawn, a plain /summon), not when it
     * loads from disk. A /summon with NBT after the coordinates, or a mob placed by a structure
     * file, skips this call: such a mob looks cursed and has the relic drop but vanilla strength.
     */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        CurseTraits.applyTo(this);
        return data;
    }

    /** A vanilla zombie turns into a Drowned under water, which would lose the curse. */
    @Override
    protected boolean convertsInWater() {
        return false;
    }
}
